package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.bestiary.*;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The mountain tomb and the reverse stroke are episode 58 motifs.
 *  The three sight directions and learning by invitation are game mechanics.
 *  No world edits or shared puzzle switches. */
@EventBusSubscriber(modid="guoman")
public final class SwordTomb extends Item {
    static final String STEP="qixia:tomb_step",FACING="qixia:tomb_facing",UNTIL="qixia:tomb_deadline";
    static final String CAVE="qixia_duanbi_shandong",PEAK="qixia_duanbi_shan";
    public SwordTomb(){super(new Properties().stacksTo(1).rarity(Rarity.RARE));}
    static boolean purple(ItemStack s){
        return !s.isEmpty() && "guoman".equals(BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace())
                && QixiaWeaponGrades.swordIdentity(s)==QixiaIdentity.SHALI;
    }
    private static boolean eligible(ServerPlayer p){
        return p.isAlive()&&!p.isSpectator()&&p.level().dimension()==QixiaDimension.DIMENSION&&!QixiaBarrier.blocked(p);
    }
    private static void tell(ServerPlayer p,String msg){
        p.sendSystemMessage(Component.literal("§d【断臂山 · 剑冢】 §f"+msg));
    }
    private static int stage(ServerPlayer p){
        return p.getPersistentData().getInt(STEP);
    }
    static boolean at(ServerPlayer p,String site){
        var area=QixiaScenery.district(p.blockPosition());
        return area!=null && site.equals(area.path()) && Math.abs(p.getY()-area.center().getY())<=80
                && (QixiaBarrier.exempt(p)||QixiaRingGuide.unlocked(p,area.ring()));
    }
    private static void cue(ServerPlayer p,int step){
        var eye=p.getEyePosition();
        var goal=eye.add(p.getLookAngle().scale(1.7));
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.83f,.68f+step*.19f);
        BladeSignal.shape(p.serverLevel(),step==5?BladeSignal.HALO:BladeSignal.ARC,
                eye.add(0,-.42,0),goal,step==5?0xffce82:0xcf8dff,step==5?1.4f:.68f,12,step);
        p.serverLevel().sendParticles(p,ParticleTypes.END_ROD,true,goal.x,goal.y,goal.z,8,.18,.2,.18,.02);
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void teacher(PlayerInteractEvent.EntityInteract e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!eligible(p)||e.getHand()!=InteractionHand.MAIN_HAND
                ||!(e.getTarget() instanceof QixiaHeroEntity h)||h.identity()!=QixiaIdentity.SHALI
                ||!h.isAlive()||h.level()!=p.level()||h.isDueling()||h.isRescuing()||h.getTarget()!=null
                ||!p.canInteractWithEntity(h,0)||!p.hasLineOfSight(h)||QixiaFactionRules.hostile(p,h)
                ||QixiaFactionRules.hostile(h,p)||p.getPersistentData().getBoolean(ReverseSword.LEARNED))return;
        var held=p.getMainHandItem();
        boolean replace=stage(p)>0 && held.is(Items.BOOK);
        if(!replace&&!purple(held))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        boolean owns=p.getInventory().contains(new ItemStack(QixiaItems.LEFT_MANUAL.get()));
        if(stage(p)>0 && !owns && !replace){tell(p,"谱若遗失，拿一本普通的书给我补录。");return;}
        if(!owns){
            var scroll=new ItemStack(QixiaItems.LEFT_MANUAL.get());
            if(replace&&!p.isCreative()&&held.getCount()==1)p.setItemInHand(InteractionHand.MAIN_HAND,scroll);
            else {
                if(!p.getInventory().add(scroll)){tell(p,"行囊满了，先腾一格再来。");return;}
                if(replace&&!p.isCreative())held.shrink(1);
            }
            p.inventoryMenu.broadcastChanges();
        }
        if(stage(p)==0){
            p.getPersistentData().putInt(STEP,1);
            QixiaMeetings.record(p,QixiaIdentity.SHALI);
            QixiaBestiaryCatalog.unlock(p,FieldIndex.byType(h.getType()));
            tell(p,"莎丽　换只手，眼前的路也会不同。带上这卷谱，去断臂山洞。");
        }
        tell(p,"主手拿谱，副手握紫云剑。循手中提示，在剑冢右键读谱。");
        guide(p);
    }
    private static void guide(ServerPlayer p){
        int n=stage(p);
        String s;
        if(p.getPersistentData().getBoolean(ReverseSword.LEARNED))s="反手剑已悟 · 收起剑谱，主手留空，副手紫云剑右键出招";
        else if(n<1)s="主手持紫云剑潜行右键莎丽";
        else if(!QixiaBarrier.exempt(p)&&!QixiaRingGuide.unlocked(p,2))s="选择七侠身份，走到本线第一章";
        else if(!at(p,n==1?CAVE:PEAK)){
            var pos=QixiaScenery.plazaOf(n==1?CAVE:PEAK);
            int dist=(int)Math.hypot(p.getX()-pos.getX(),p.getZ()-pos.getZ());
            s=(n==1?"断臂山洞":"断臂山")+" · "+dist+" 格   X "+pos.getX()+"   Z "+pos.getZ();
        }else if(!purple(p.getOffhandItem()))s="主手持谱，副手持任意品质紫云剑";
        else s=switch(n){
            case 1->"剑冢在此 · 右键读谱";
            case 2->"一式 探地 · 低头看地，右键";
            case 3->"二式 挑月 · 抬头望天，右键";
            default->"三式 回锋 · 转身朝后，平视右键";
        };
        if(n>=3&&n<=4)s+="  §f"+Math.max(0,(p.getPersistentData().getLong(UNTIL)-p.level().getGameTime()+19)/20)+" 秒";
        p.displayClientMessage(Component.literal("§d"+s),true);
    }
    private static void reset(ServerPlayer p){
        var data=p.getPersistentData();
        data.putInt(STEP,2);data.remove(UNTIL);data.remove(FACING);
    }
    private static void timeout(ServerPlayer p){
        if(stage(p)>=3&&stage(p)<=4 && (!at(p,PEAK)||p.level().getGameTime()>p.getPersistentData().getLong(UNTIL))){
            reset(p);tell(p,"剑势散去。谱中已有剑诀，回到断臂山从探地起手。");
        }
    }
    @SubscribeEvent public static void track(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p)||p.tickCount%10!=0)return;
        if(stage(p)>=3&&stage(p)<=4)timeout(p);
        if(p.getMainHandItem().is(QixiaItems.LEFT_MANUAL.get())&&eligible(p))guide(p);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player user,InteractionHand hand){
        var stack=user.getItemInHand(hand);
        if(hand!=InteractionHand.MAIN_HAND||!stack.is(this)||level.dimension()!=QixiaDimension.DIMENSION)
            return InteractionResultHolder.pass(stack);
        if(user instanceof ServerPlayer p && eligible(p)){
            timeout(p);
            int n=stage(p);
            var data=p.getPersistentData();
            if(n>=1&&n<=4&&!data.getBoolean(ReverseSword.LEARNED)&&purple(p.getOffhandItem())&&at(p,n==1?CAVE:PEAK)){
                boolean valid=switch(n){
                    case 1->true;
                    case 2->p.getXRot()>=30;
                    case 3->p.getXRot()<=-25;
                    default->Math.abs(p.getXRot())<=22&&Math.abs(Mth.wrapDegrees(p.getYRot()-data.getFloat(FACING)))>=125;
                };
                if(valid){
                    data.putInt(STEP,n+1);
                    if(n==1)tell(p,"剑冢残章显现。去断臂山练三式，每式右键一次。");
                    if(n==2){data.putLong(UNTIL,level.getGameTime()+300);data.putFloat(FACING,p.getYRot());}
                    if(n==4){
                        data.putBoolean(ReverseSword.LEARNED,true);
                        data.remove(UNTIL);data.remove(FACING);
                        QixiaReputation.add(p,120,"剑冢悟道");
                        tell(p,"悟得反手剑。主手空着，副手持紫云剑，右键朝前斜挑。");
                    }
                    cue(p,n+1);
                }
            }
            guide(p);
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
