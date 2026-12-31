package com.guoman.dimension.volumes.qixia.journey;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import java.util.*;

/** Short-lived encounters. Never take ownership of a resident, a player's summon or a different run.
 * A discharged fighter slot is persisted; actors themselves never survive an abandoned encounter. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class RoadBattle {
    private RoadBattle(){}
    private static final String OWNER="guoman:road_challenge";
    public static boolean challenger(QixiaFoeEntity actor){return actor.getPersistentData().hasUUID(OWNER);}
    public static UUID owner(QixiaFoeEntity actor){return actor.getPersistentData().getUUID(OWNER);}
    private record Fight(ServerLevel level,BlockPos start,int page,int leg,Map<UUID,Integer> slots){}
    private static final Map<UUID,Fight> live=new HashMap<>();
    public static boolean active(ServerPlayer p){return live.containsKey(p.getUUID());}
    static void halt(ServerPlayer p){halt(p.getUUID());}
    private static void halt(UUID id){
        var f=live.remove(id);
        if(f==null)return;
        for(UUID key:f.slots.keySet()){
            if(f.level.getEntity(key) instanceof QixiaFoeEntity e&&e.isAlive())e.discard();
        }
    }
    @SubscribeEvent public static void end(ServerStoppedEvent e){live.clear();}
    @SubscribeEvent public static void unload(EntityTickEvent.Pre event){
        if(!(event.getEntity() instanceof QixiaFoeEntity foe)||foe.level().isClientSide||!foe.isAlive())return;
        var tag=foe.getPersistentData();if(!tag.hasUUID(OWNER))return;
        var f=live.get(tag.getUUID(OWNER));
        if(f==null||f.level!=foe.level()||!f.slots.containsKey(foe.getUUID()))foe.discard();
    }
    // Friendly patrols can help thin out an encounter, but cannot steal a personal
    // objective. Never convert an ally hit into player credit. Another player, a
    // hostile actor or an environmental kill still leaves that slot to replay.
    private static boolean helping(QixiaFoeEntity foe,DamageSource source){
        return !foe.level().isClientSide && challenger(foe)
                && source.getEntity() instanceof net.minecraft.world.entity.Mob ally
                && QixiaFactions.isHero(ally);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void holdStrike(LivingIncomingDamageEvent e){
        if(e.getEntity() instanceof QixiaFoeEntity foe && foe.getHealth()<=1f && helping(foe,e.getSource()))
            e.setCanceled(true); // no recurring hurt immunity while the player lines up their hit
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void spare(LivingDamageEvent.Pre e){
        if(e.getEntity() instanceof QixiaFoeEntity foe && e.getNewDamage()>0f
                && e.getNewDamage()>=foe.getHealth()-1f && helping(foe,e.getSource()))
            e.setNewDamage(Math.max(0f,foe.getHealth()-1f));
    }
    static double health(QixiaFoeVariant variant,int round){
        double hp=switch(variant){
            case LOU_LUO -> 12;
            case YING_WEI -> 24;
            default -> variant.health();
        };
        return hp*(1+.10*Math.clamp(round,0,3));
    }
    // Scale the equipped blade as well as the unarmed attribute. A scout with a saber
    // should be an opening skirmish, not three simultaneous boss attacks.
    static void prepare(QixiaFoeEntity foe,int round){
        var type=foe.variant();
        var hp=foe.getAttribute(Attributes.MAX_HEALTH);
        if(hp!=null)hp.setBaseValue(health(type,round));
        foe.setHealth(foe.getMaxHealth());
        var attack=foe.getAttribute(Attributes.ATTACK_DAMAGE);
        if(attack==null||type.isBossLike()||type.isRanged())return;
        double scale=switch(type){case LOU_LUO -> .45;case YING_WEI -> .60;default -> .74;};
        attack.addOrUpdateTransientModifier(new AttributeModifier(
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,"contract_weapon"),scale-1,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }
    static String start(ServerPlayer p,int page,int leg,List<QixiaFoeVariant> wave,int cleared,int rank){
        if(active(p))return "这一阵还未打完。";
        var level=p.serverLevel();
        if(level.getDifficulty()==Difficulty.PEACEFUL)return "和平难度没有追兵。可以先接采药、追风或听琴的行笺。";
        if(!Journey.grounded(p))return "先在开阔处落地，再发战帖。";
        if(live.values().stream().anyMatch(f->f.level==level&&f.start.closerToCenterThan(p.position(),25)))
            return "附近有同道正在迎战，稍远一些再试。";
        if(wave.isEmpty()||wave.size()>6)return "没有可迎战的对手。";
        var f=new Fight(level,p.blockPosition(),page,leg,new LinkedHashMap<>());
        live.put(p.getUUID(),f);
        int total=wave.size();
        for(int i=0;i<total;i++){
            if((cleared&(1<<i))!=0)continue;
            QixiaFoeVariant variant=wave.get(i);
            double angle=Math.toRadians(p.getYRot()+(i-(total-1)*.5)*26);
            QixiaFoeEntity foe=null;
            // A newly placed courtyard wall can hide most of the preferred ring. Fan
            // inward before giving up. Reject occluded cells before creating any mobs.
            for(int attempt=0;attempt<18&&foe==null;attempt++){
                double r=attempt<6?(variant==QixiaFoeVariant.GONG_SHOU?10:variant.isBossLike()?9:7)+(attempt%2):
                        attempt<12?6.5:5.1;
                double turn=angle+attempt*1.04719755+(attempt/6)*.42;
                BlockPos mark=BlockPos.containing(p.position().add(-Math.sin(turn)*r,0,Math.cos(turn)*r));
                if(!PostFooting.loaded(level,mark))continue;
                var spot=PostFooting.find(level,null,mark,attempt<6?2:1,2);
                if(spot==null)continue;
                var feet=Vec3.atBottomCenterOf(spot);
                if(p.position().subtract(feet).horizontalDistanceSqr()<16||level.clip(new ClipContext(
                        p.getEyePosition(),feet.add(0,1.25,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p))
                        .getType()!=HitResult.Type.MISS)continue;
                foe=QixiaFoeSystem.spawnChallenger(level,variant,feet,p);
                if(foe!=null&&(!foe.hasLineOfSight(p)||foe.distanceToSqr(p)<12)){
                    foe.discard();foe=null;
                }
            }
            if(foe==null){halt(p);return "周围没有足够空地。换到宽阔处，再点迎战。";}
            foe.getPersistentData().putUUID(OWNER,p.getUUID());
            f.slots.put(foe.getUUID(),i);
            if(variant==QixiaFoeVariant.ZHU_WUJIE)foe.getPersistentData().putUUID(QixiaFoeSystem.RING,p.getUUID());
            if(variant.isBossLike())foe.setCustomName(Component.literal(variant.cn()+" · 战影"));
            prepare(foe,rank);
        }
        if(f.slots.isEmpty()){halt(p);return "此处已经肃清。";}
        return "";
    }
    static int aid(ServerPlayer p,QixiaFoeEntity foe){
        var f=live.get(p.getUUID());
        if(f==null||f.page!=LettersRoad.FINALE||f.level!=p.level()||f.level!=foe.level()
                ||!f.slots.containsKey(foe.getUUID()))return 0;
        return ValleyAid.choice(Journey.data(p).getInt(ValleyAid.KEY),f.leg);
    }
    static void chill(ServerPlayer p){
        var f=live.get(p.getUUID());
        if(f!=null&&f.page==LettersRoad.FINALE)for(UUID slot:f.slots.keySet())
            if(f.level.getEntity(slot) instanceof QixiaFoeEntity foe)
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,160,1));
    }
    static BlockPos nearest(ServerPlayer p){
        var f=live.get(p.getUUID());
        if(f==null)return null;
        BlockPos dest=null;double dist=Double.POSITIVE_INFINITY;
        for(var id:f.slots.keySet()){
            var e=f.level.getEntity(id);
            if(e==null||!e.isAlive())continue;
            if(e.distanceToSqr(p)<dist){dest=e.blockPosition();dist=e.distanceToSqr(p);}
        }
        return dest;
    }
    static int remaining(ServerPlayer p){var f=live.get(p.getUUID());return f==null?0:f.slots.size();}
    static void tick(ServerPlayer p){
        var f=live.get(p.getUUID());if(f==null)return;
        if(f.level!=p.level()||!p.isAlive()||!f.start.closerToCenterThan(p.position(),58)||p.isSpectator()
                ||f.page!=Journey.active(p)||f.leg!=Journey.leg(p)){
            halt(p);Journey.breakOff(p,"已脱离战阵，可回原地继续。");return;
        }
        if(f.slots.keySet().stream().anyMatch(id->{
            var e=f.level.getEntity(id);
            return e==null||!e.isAlive()||!f.start.closerToCenterThan(e.position(),64);
        })){
            halt(p);Journey.breakOff(p,"敌手已离阵，请在原地补战。");
        }
    }
    /** Called before vanilla mod rewards. Only the tagged player's own final hit advances their letter. */
    public static boolean settle(QixiaFoeEntity foe,DamageSource source){
        var tag=foe.getPersistentData();
        if(!tag.hasUUID(OWNER))return true;
        var id=tag.getUUID(OWNER);var f=live.get(id);
        if(f==null||f.level!=foe.level())return false;
        var index=f.slots.remove(foe.getUUID());
        if(index==null)return false;
        var p=f.level.getServer().getPlayerList().getPlayer(id);
        if(p==null||p.level()!=f.level||!p.isAlive()||p.isSpectator()||Journey.active(p)!=f.page||
                Journey.leg(p)!=f.leg||!f.start.closerToCenterThan(p.position(),58)){
            halt(id);return false;
        }
        if(f.slots.isEmpty())live.remove(id);
        if(source.getEntity()!=p){
            Journey.missed(p);
            return false;
        }
        Journey.winSlot(p,index);
        return true;
    }
}
