package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.npc.*;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** One 8-note phrase. Neither the use packet nor the renderer gets to choose targets. */
public final class QinItem extends Item {
    public static final int LENGTH=84;
    private static final ResourceLocation NOTE=ResourceLocation.fromNamespaceAndPath("guoman","qin.pluck");
    private static final int[] TUNE={0,7,9,12,7,4,2,0}, REST={12,9,7,4,2,4,7,0};
    private static final int[] SCALE={0,2,4,5,7,9,11,12};
    private static final WeakHashMap<ServerPlayer,Integer> lastPluck=new WeakHashMap<>();
    public static boolean canRecite(Player p){
        return p!=null && p.isAlive() && !p.isSpectator() && !p.isUsingItem() &&
            p.isHolding(QixiaItems.QIN.get());
    }
    // No target lookup or combat state writes. A request contains only a key index.
    public static boolean recite(ServerPlayer p,int key){
        if(key<0 || key>=SCALE.length || !canRecite(p) || p.isRemoved() ||
                lastPluck.getOrDefault(p,-1)==p.tickCount)return false;
        lastPluck.put(p,p.tickCount);
        var w=p.serverLevel();
        float pitch=(float)Math.pow(2,SCALE[key]/12.0);
        w.playSound(null,p.getX(),p.getY()+1,p.getZ(),BuiltInRegistries.SOUND_EVENT.get(NOTE),SoundSource.PLAYERS,.83f,pitch);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersNear(w,p,p.getX(),p.getY(),p.getZ(),16,
                new com.guoman.dimension.volumes.qixia.fx.SongNote.Pluck(p.getId()));
        com.guoman.dimension.volumes.qixia.journey.Echo.realKey(p,key);
        return true;
    }
    public QinItem(){super(new Properties().stacksTo(1).rarity(Rarity.RARE));}
    @Override public int getUseDuration(ItemStack stack,LivingEntity actor){return LENGTH;}
    @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.NONE;}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        lines.add(Component.literal("§e清音  §f").append(Component.keybind("key.guoman.recital"))
            .append(" §7自由演奏 · 不耗真气 · 不伤敌"));
        lines.add(Component.literal("§b天琴神功  §7长按右键，琴波击退前方敌人"));
        lines.add(Component.literal("§a竹林护脉  §7潜行弹奏，护持身边同伴"));
        lines.add(Component.literal("§7八音各耗 3 真气 · 松手即止 · 攻 7 格 / 守 5 格"));
        lines.add(Component.literal("§3"+QixiaItemLedger.recipe("qixia_dada_qin")));
        lines.add(Component.literal("§7手持线右键达达，可请他抚琴"));
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var item=player.getItemInHand(hand);
        if(player instanceof ServerPlayer p){
            if(!EpicArts.free(p)||p.isSpectator()||p.getCooldowns().isOnCooldown(this))
                return InteractionResultHolder.fail(item);
            if(!p.isCreative()&&!QixiaQi.has(p,3)){
                p.displayClientMessage(Component.literal("真气不足 · 起音需 3 点"),true);
                return InteractionResultHolder.fail(item);
            }
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(item);
    }
    private static void rest(LivingEntity e,int ticks){
        if(e instanceof ServerPlayer p)p.getCooldowns().addCooldown(QixiaItems.QIN.get(),ticks);
    }
    @Override public void releaseUsing(ItemStack stack,Level world,LivingEntity e,int left){
        rest(e,Math.clamp((LENGTH-left)/2,6,30));
    }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity e){
        rest(e,36);return stack;
    }
    @Override public void onUseTick(Level level,LivingEntity e,ItemStack item,int left){
        if(!(level instanceof ServerLevel w))return;
        if(!e.isAlive() || e.isSpectator() || EpicArts.staggered(e) || e instanceof QixiaHeroEntity hero
            && (hero.isRescuing() || hero.isDueling() || hero.hurtTime>6 || hero.getTarget()!=null && hero.distanceToSqr(hero.getTarget())<6.25)){
            e.stopUsingItem();return;
        }
        if(e instanceof Mob m){
            m.getNavigation().stop();
            if(m.getTarget()!=null)m.getLookControl().setLookAt(m.getTarget(),30,30);
        }
        int t=LENGTH-left;
        if(t<4||(t-4)%10!=0||t>=84)return;
        if(e instanceof ServerPlayer p&&!p.isCreative()&&!QixiaQi.consume(p,3)
            ||e instanceof Mob m&&!QixiaNpcCultivation.spend(m,3)){
            rest(e,20);e.stopUsingItem();return;
        }
        play(w,e,(t-4)/10,e.isShiftKeyDown()||e instanceof Mob m&&m.getTarget()==null);
    }
    static boolean enemy(LivingEntity source,LivingEntity victim){
        if(!(victim instanceof Mob target)||!QixiaArtHit.permitted(source,victim))return false;
        return target instanceof Enemy || QixiaFactionRules.hostile(source,victim) ||
            target.getTarget()==source || source instanceof Mob m && m.getTarget()==victim;
    }
    private static void guard(ServerLevel w, LivingEntity v, int beat, int hue){
        if(beat%2==0)v.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,35,0,false,false,true));
        if((beat&3)==3){
            v.heal(2);
            BladeSignal.shape(w,BladeSignal.SEAL,v.position().add(0,.13,0),v.position().add(0,.22,0),hue,.91f,13,-1);
        }
    }
    static void play(ServerLevel w,LivingEntity e,int beat,boolean calm){
        Vec3 from=e.position().add(0,e.getBbHeight()*.51,0);
        Vec3 face=e.getLookAngle();
        if(e instanceof Mob m && m.getTarget()!=null)face=m.getTarget().getBoundingBox().getCenter().subtract(from).normalize();
        int hue=calm?0x49d9b3:0x85ed48;
        float pitch=(float)Math.pow(2,(calm?REST:TUNE)[beat]/12.);
        w.playSound(null,from.x,from.y,from.z,BuiltInRegistries.SOUND_EVENT.get(NOTE),SoundSource.PLAYERS,.86f,pitch);
        new BladeSignal(BladeSignal.STRINGS,e.getId(),-1,hue,0xfaf7a4,from,from.add(face.scale(calm?1:6.8)),calm?5:7,13,beat+(calm?16:0)).send(w);
        boolean strong=(beat&3)==3;
        if(calm)guard(w,e,beat,hue);
        int hits=0;
        for(var v:w.getEntitiesOfClass(LivingEntity.class,e.getBoundingBox().inflate(calm?5:7))){
            if(v==e||!v.isAlive()||v.isSpectator()||e.distanceToSqr(v)>(calm?25:49)||!e.hasLineOfSight(v))continue;
            if(calm){
                if((QixiaFactionRules.hostile(e,v)||QixiaFactionRules.hostile(v,e)))continue;
                if(!e.isAlliedTo(v)&&!QixiaFactionRules.friendly(e,v)
                    &&!(e instanceof QixiaHeroEntity && v instanceof Player)
                    &&!(v instanceof TamableAnimal pet&&e.getUUID().equals(pet.getOwnerUUID())))continue;
                if(v instanceof Mob m && m.getTarget()==e)continue;
                guard(w,v,beat,hue);
            }else{
                if(!enemy(e,v))continue;
                Vec3 ray=v.getBoundingBox().getCenter().subtract(from).normalize();
                if(ray.dot(face)<.55||hits>=6)continue;
                if(v.hurt(e instanceof Player p?w.damageSources().playerAttack(p):w.damageSources().mobAttack(e),strong?5f:2f)){
                    hits++;
                    v.knockback(strong?.58:.17,-ray.x,-ray.z);
                    BladeSignal.shape(w,BladeSignal.HIT,from,v.getBoundingBox().getCenter(),hue,strong?.85f:.49f,7,beat);
                }
            }
        }
    }
    @EventBusSubscriber(modid="guoman")
    public static final class Recital {
        private static final String NEXT="guoman:qin_next";
        private static boolean begin(QixiaHeroEntity h){
            if(!(h.level() instanceof ServerLevel w)||!h.isAlive()||h.isNoAi()||h.isDueling()||h.isRescuing()
                || h.isUsingItem()||h.isPassenger()||!h.onGround()||h.hurtTime>0||h.swinging
                ||EpicArts.staggered(h)||QixiaNpcFlight.flying(h)
                ||w.getGameTime()<h.getPersistentData().getLong(NEXT)||QixiaNpcCultivation.qi(h)<24)return false;
            InteractionHand hand=h.getOffhandItem().is(QixiaItems.QIN.get())?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND;
            if(!h.getItemInHand(hand).is(QixiaItems.QIN.get()))return false;
            h.getNavigation().stop();h.startUsingItem(hand);
            if(!h.isUsingItem())return false;
            h.getPersistentData().putLong(NEXT,w.getGameTime()+196);
            return true;
        }
        @SubscribeEvent public static void tick(EntityTickEvent.Post event){
            if(!(event.getEntity() instanceof QixiaHeroEntity h)||h.level().isClientSide||h.identity()!=QixiaIdentity.DADA||h.tickCount%10!=0)return;
            var v=h.getTarget();
            if(v!=null&&v.isAlive()&&h.distanceToSqr(v)>10&&h.distanceToSqr(v)<48&&h.hasLineOfSight(v))begin(h);
        }
        @SubscribeEvent public static void request(PlayerInteractEvent.EntityInteract event){
            if(!(event.getTarget() instanceof QixiaHeroEntity h)||h.identity()!=QixiaIdentity.DADA||
                !event.getItemStack().is(Items.STRING)||h.getTarget()!=null)return;
            var player=event.getEntity();
            if(player instanceof ServerPlayer p && !p.isSpectator() && p.distanceToSqr(h)<=25 && p.hasLineOfSight(h)){
                if(QixiaFactionRules.hostile(h,p)||QixiaFactionRules.hostile(p,h))return;
                boolean missing=!h.getMainHandItem().is(QixiaItems.QIN.get()) && !h.getOffhandItem().is(QixiaItems.QIN.get());
                boolean ok=begin(h);
                p.displayClientMessage(Component.literal(ok?"达达 · 竹林护脉":missing?"达达未带琴，无法弹奏":"待达达收势回气，再请一曲"),true);
            }
            event.setCancellationResult(InteractionResult.SUCCESS);event.setCanceled(true);
        }
    }
}
