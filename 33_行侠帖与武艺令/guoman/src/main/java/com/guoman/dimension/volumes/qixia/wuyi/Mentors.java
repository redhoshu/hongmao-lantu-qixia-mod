package com.guoman.dimension.volumes.qixia.wuyi;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import java.util.*;

/** A lesson is tied to the UUID of the NPC that was actually addressed. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class Mentors {
    private Mentors(){}
    private record Visit(UUID teacher,long until){}
    private static final Map<ServerPlayer,Visit> visits=new WeakHashMap<>();
    public static String name(Entity e){
        if(e instanceof QixiaHeroEntity hero)return hero.identity().cn();
        if(e instanceof HeartTigerEntity)return "黑心虎";
        if(e instanceof QixiaFoeEntity foe)return switch(foe.variant()){
            case HEI_XIAOHU,NIU_XUANFENG,ZHU_WUJIE -> foe.variant().cn();
            default -> "";
        };
        if(e instanceof QixiaCastEntity cast&&cast.role()==QixiaCastRole.MA_SANNIANG)return "马三娘";
        return "";
    }
    /**
     * Present the seal before entering aggro range. It cannot end an existing
     * duel, a partner's revenge or a pursuit, or protect a player who attacks.
     */
    private static boolean atPeace(Mob npc,net.minecraft.world.entity.LivingEntity candidate){
        if(!(candidate instanceof ServerPlayer p) || name(npc).isEmpty()
                || p.level()!=npc.level() || !p.isAlive() || p.isSpectator()
                || npc.getTarget()!=null && npc.getTarget().isAlive()
                || npc.getPersistentData().getLong("guoman:cp_hate_until")>npc.level().getGameTime()
                || npc.hurtTime>0 || p.hurtTime>0 || p.isUsingItem())return false;
        if((p.getLastHurtMob()!=null && p.tickCount-p.getLastHurtMobTimestamp()<200)
                || (npc.getLastHurtByMob()!=null && npc.tickCount-npc.getLastHurtByMobTimestamp()<200)
                || (p.getLastHurtByMob()!=null && p.tickCount-p.getLastHurtByMobTimestamp()<160))return false;
        if(com.guoman.dimension.volumes.qixia.combat.EpicArts.casting(p)
                || QixiaSkillNet.charging(p) || com.guoman.dimension.volumes.qixia.chord.Gathering.bound(p))return false;
        return true;
    }
    public static boolean approaching(Mob npc,net.minecraft.world.entity.LivingEntity candidate){
        if(!(candidate instanceof ServerPlayer p)||!atPeace(npc,p))return false;
        if(Manual.token(p.getMainHandItem()) ||
                p.getMainHandItem().isEmpty() && Manual.token(p.getOffhandItem()))return true;
        if(!Manual.worn(p)||!p.getMainHandItem().isEmpty()||!p.getOffhandItem().isEmpty())return false;
        Visit visit=visits.get(p);
        return p.isShiftKeyDown() || (visit!=null && visit.teacher.equals(npc.getUUID())
                && visit.until>=p.level().getGameTime() && p.distanceToSqr(npc)<25);
    }
    public static boolean available(ServerPlayer p,Mob npc){
        if(npc==null||!npc.isAlive()||npc.isRemoved()||npc.level()!=p.level()||name(npc).isEmpty()
                || p.distanceToSqr(npc)>25 || !p.hasLineOfSight(npc) || p.hurtTime>0 || npc.hurtTime>0)return false;
        if(npc instanceof QixiaHeroEntity hero&&(hero.isDueling()||hero.isRescuing()||hero.getTags().contains("guoman_trial_echo")))return false;
        if(npc instanceof HeartTigerEntity tiger&&tiger.combatLocked())return false;
        return atPeace(npc,p);
    }
    public static void met(ServerPlayer p,Mob npc){
        visits.put(p,new Visit(npc.getUUID(),p.level().getGameTime()+2400L));
    }
    private static Mob visited(ServerPlayer p){
        Visit v=visits.get(p);
        return v!=null&&v.until>=p.level().getGameTime()&&p.serverLevel().getEntity(v.teacher) instanceof Mob m?m:null;
    }
    public static Mob near(ServerPlayer p){
        Mob npc=visited(p);
        return npc!=null&&available(p,npc)?npc:null;
    }
    static String unavailable(ServerPlayer p){
        Mob npc=visited(p);
        if(npc==null||!npc.isAlive()||npc.isRemoved())return "请持令再与师父交谈。";
        if(p.distanceToSqr(npc)>25)return "相距太远，请走到师父五格内。";
        if(!p.hasLineOfSight(npc))return "请绕开遮挡，面对师父。";
        if(npc.getTarget()!=null&&npc.getTarget().isAlive())return "师父正在交手，请等战斗结束。";
        return "请先收招，双方脱战十秒后再来。";
    }
    private static boolean ask(Player player,InteractionHand hand,Entity e){
        if(!(e instanceof Mob m)||name(e).isEmpty()||player.isSpectator())return false;
        boolean show=Manual.token(player.getItemInHand(hand)) || hand==InteractionHand.MAIN_HAND
                &&player.getMainHandItem().isEmpty()&&Manual.token(player.getOffhandItem());
        boolean empty=hand==InteractionHand.MAIN_HAND&&player.isShiftKeyDown()&&player.getMainHandItem().isEmpty()
                &&player.getOffhandItem().isEmpty() && (player instanceof ServerPlayer p?Manual.worn(p):
                net.neoforged.fml.loading.FMLEnvironment.dist.isClient()&&com.guoman.dimension.client.wuyi.ManualClient.worn());
        if(!show&&!empty)return false;
        if(player instanceof ServerPlayer p){
            if(!available(p,m)||!Manual.editable(p))p.displayClientMessage(Component.literal("请在双方收招后，走近师父再请教。"),true);
            else{
                if(m instanceof QixiaHeroEntity h)QixiaMeetings.record(p,h.identity());
                met(p,m);
                Letters.open(p,m);
            }
        }
        return true;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onSpecific(PlayerInteractEvent.EntityInteractSpecific e){
        if(ask(e.getEntity(),e.getHand(),e.getTarget())){
            e.setCancellationResult(InteractionResult.SUCCESS);
            e.setCanceled(true);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onEntity(PlayerInteractEvent.EntityInteract e){
        if(ask(e.getEntity(),e.getHand(),e.getTarget())){
            e.setCancellationResult(InteractionResult.SUCCESS);
            e.setCanceled(true);
        }
    }
}
