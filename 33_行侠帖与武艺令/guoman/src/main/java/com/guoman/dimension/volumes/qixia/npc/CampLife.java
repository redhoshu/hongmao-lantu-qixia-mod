package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.fx.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.*;
import java.util.*;

/** Short-lived morale states. No entity-wide AI disabling, no forced teleport or spawning allies. */
@EventBusSubscriber(modid="guoman")
public final class CampLife {
    public static final int SIGNAL=24, ENTER=0, CALL=1, AID=2, FLEE=3, PLEA=4, YIELD=5;
    private static final String STAGE="guoman_parasol_duel";
    private static final Map<Mob,State> active=new WeakHashMap<>();
    private static class State {
        int nextCall,nextRun,until,kind;
        UUID threat;
        boolean introduced;
    }
    private static boolean scene(Mob m){
        return m.getTags().contains(STAGE) || m instanceof QixiaHeroEntity h && (h.isDueling()||h.isRescuing())
            || m instanceof HeartTigerEntity boss && boss.isPresiding();
    }
    private static boolean participant(Mob m){
        return EquipmentRules.human(m) && !m.isNoAi() && m.isAlive() && !scene(m);
    }
    private static String title(Mob m){
        if(m instanceof QixiaHeroEntity h)return h.identity().cn()+" · "+h.identity().swordCn();
        if(m instanceof QixiaCastEntity c)return c.role().cn();
        if(m instanceof QixiaFoeEntity f)return f.variant().cn();
        if(m instanceof HeartTigerEntity)return "黑心虎";
        return "武林长老";
    }
    private static int color(Mob m){
        if(m instanceof QixiaHeroEntity h)return h.identity().color();
        return "cult".equals(QixiaFactionRules.factionOf(m))?0xe47987:0xf5ce73;
    }
    private static void say(Mob m,LivingEntity enemy,int phase,int duration,String line){
        Beat.around(SIGNAL,m,enemy,duration,phase,title(m),line);
    }
    public static boolean withdrawing(Mob mob){
        var s=active.get(mob);
        return s!=null && s.until>mob.tickCount && !scene(mob);
    }
    private static boolean kneeling(Mob m){return withdrawing(m) && active.get(m).kind==PLEA;}
    public static float scale(Difficulty d){
        // Minecraft already scales mob attack damage against players.
        return switch(d){case PEACEFUL->0f;case EASY->.9f;case NORMAL->1f;case HARD->1.08f;};
    }
    public static int helpLimit(Difficulty d){
        return switch(d){case PEACEFUL->0;case EASY->1;case NORMAL->2;case HARD->3;};
    }
    @SubscribeEvent public static void retarget(LivingChangeTargetEvent event){
        if(event.getEntity() instanceof Mob unit && !com.guoman.dimension.volumes.qixia.BattleLine.accepts(unit,event.getNewAboutToBeSetTarget())){
            event.setNewAboutToBeSetTarget(null);return;
        }
        if(event.getEntity() instanceof Mob m && m.level() instanceof ServerLevel &&
            event.getNewAboutToBeSetTarget()!=null &&
            (withdrawing(m) || m instanceof NpcStance && event.getNewAboutToBeSetTarget() instanceof Mob other && kneeling(other)))
            event.setNewAboutToBeSetTarget(null);
    }
    @SubscribeEvent public static void incoming(LivingIncomingDamageEvent e){
        if(!(e.getEntity().level() instanceof ServerLevel l)||!(e.getSource().getEntity() instanceof Mob m)
                || !(m instanceof NpcStance))return;
        if(withdrawing(m)||e.getEntity() instanceof Mob foe && kneeling(foe)){
            e.setCanceled(true);return;
        }
        if(e.getEntity() instanceof ServerPlayer
                && !(m instanceof QixiaHeroEntity hero && hero.isDueling())){
            float k=scale(l.getDifficulty());
            if(k==0)e.setCanceled(true);else if(k!=1)e.setAmount(e.getAmount()*k);
        }
    }
    // Only our NPC clips against players. Keep the actual damage, armour
    // reduction and EF guard result if they are already below this ceiling.
    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.LOWEST)
    public static void limitBurst(LivingDamageEvent.Pre e){
        if(!(e.getEntity() instanceof ServerPlayer player) || e.getNewDamage()<=0
                || !(e.getSource() instanceof yesman.epicfight.world.damagesource.EpicFightDamageSource damage)
                || !(damage.getEntity() instanceof Mob m) || !(m instanceof NpcStance))return;
        var clip=com.guoman.dimension.volumes.qixia.epic.SwordSchools.find(damage.getAnimation().get().getRegistryName());
        if(clip==null)return;
        float fraction=clip.load()>=16?.39f:clip.load()<=9?.185f:.25f;
        float mult=switch(player.level().getDifficulty()){
            case PEACEFUL -> 0f; case EASY -> .76f; case NORMAL -> 1f; case HARD -> 1.21f;
        };
        float cap=Math.min(24f,player.getMaxHealth())*fraction*mult;
        if(e.getNewDamage()>cap)e.setNewDamage(cap);
    }
    @SubscribeEvent public static void damage(LivingDamageEvent.Post e){
        if(e.getEntity() instanceof Mob m && m.level() instanceof ServerLevel && m instanceof NpcStance
                && e.getNewDamage()>0){
            LivingEntity attacker=NpcFeud.attacker(e.getSource());
            if(attacker!=null){
                // A direct hit always creates a local personal feud. Faction
                // allies receive the same threat so the canonical CP assists
                // and grudges are visible immediately instead of waiting for
                // the periodic target scan.
                NpcFeud.retaliate(m,attacker);
                wounded(m,attacker);
            }
        }
    }
    public static void wounded(Mob m, LivingEntity enemy){
        if(!(m.level() instanceof ServerLevel level) || !participant(m) || enemy==m || !enemy.isAlive()
                || enemy.level()!=level || enemy.isSpectator() || enemy instanceof Player p && p.isCreative()
                || m.isAlliedTo(enemy) || QixiaFactionRules.friendly(m,enemy)
                || enemy instanceof Mob rival && scene(rival))return;
        var state=active.computeIfAbsent(m,k->new State());
        float ratio=m.getHealth()/m.getMaxHealth();
        if(m.tickCount>=state.nextCall && ratio<=.68f && !withdrawing(m)){
            state.nextCall=m.tickCount+200;
            rally(m,enemy);
        }
        if(withdrawing(m) || m.tickCount<state.nextRun
                || m instanceof HeartTigerEntity || m instanceof QixiaElder)return;
        boolean common=m instanceof QixiaFoeEntity f && !f.variant().isBossLike()
            || m instanceof QixiaCastEntity c && (c.role()==QixiaCastRole.MO_JIAO_XIAOBING || c.role()==QixiaCastRole.HEIHU_GUARD);
        float trigger=level.getDifficulty()==Difficulty.HARD?.17f:level.getDifficulty()==Difficulty.EASY?.32f:.24f;
        if(ratio>trigger || m.isPassenger() || QixiaNpcFlight.flying(m))return;
        state.threat=enemy.getUUID();state.kind=common && ratio<=.13f?PLEA:FLEE;
        state.until=m.tickCount+(state.kind==PLEA?80:40);
        state.nextRun=m.tickCount+260;
        stop(m);
        if(state.kind==PLEA)plead(m,enemy);
        else {
            say(m,enemy,FLEE,40,"先退一步！");
            BladeSignal.shape(level,BladeSignal.FADE,m.position(),m.getEyePosition(),0xb9daff,.82f,11,0);
            flee(m,enemy);
        }
    }
    private static void stop(Mob m){
        m.stopUsingItem();m.setTarget(null);m.setAggressive(false);
        CombatStroke.cancel(m);
        if(m instanceof QixiaCastEntity c){
            c.brain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            c.brain().eraseMemory(MemoryModuleType.WALK_TARGET);
        }
        m.getNavigation().stop();
    }
    private static void plead(Mob m,LivingEntity enemy){
        stop(m);
        if(enemy instanceof Mob attacker && attacker.getTarget()==m)attacker.setTarget(null);
        say(m,enemy,PLEA,80,"手下留情！");
        m.playSound(SoundEvents.VILLAGER_NO,.7f,1.25f);
        BladeSignal.shape((ServerLevel)m.level(),BladeSignal.SEAL,m.position().add(0,.05,0),
            m.position().add(0,.1,0),0xf0d8a2,.96f,17,0);
    }
    private static void backstep(Mob m,LivingEntity enemy){
        if(m.isPassenger() || m.isVehicle() || m.isInWaterOrBubble() || m.isInLava()
            || EpicArts.staggered(m) || m.distanceToSqr(enemy)>12 || m.getDeltaMovement().horizontalDistanceSqr()>.1)return;
        var away=m.position().subtract(enemy.position()).multiply(1,0,1).normalize();
        if(away.lengthSqr()<.01)return;
        var offset=away.scale(.2);
        var step=BlockPos.containing(m.position().add(offset));
        var sweep=m.getBoundingBox().expandTowards(offset);
        if(!m.level().hasChunkAt(step)||!m.isWithinRestriction(step)||!m.level().getWorldBorder().isWithinBounds(sweep)
            || !m.level().getBlockState(step.below()).isFaceSturdy(m.level(),step.below(),net.minecraft.core.Direction.UP)
            || !m.level().getFluidState(step).isEmpty() || !m.level().noCollision(m,sweep))return;
        float yaw=(float)Math.toDegrees(Math.atan2(-away.x,away.z));
        m.setYRot(net.minecraft.util.Mth.approachDegrees(m.getYRot(),yaw,64));
        m.setYHeadRot(m.getYRot());m.setYBodyRot(m.getYRot());
        m.move(MoverType.SELF,offset);
    }
    private static void flee(Mob m,LivingEntity enemy){
        if(!(m instanceof PathfinderMob walker))return;
        var away=m.position().subtract(enemy.position()).multiply(1,0,1).normalize();
        if(away.lengthSqr()<.01)away=m.getForward().multiply(1,0,1).normalize().scale(-1);
        // 先试直退和斜退。狭窄平台上随机目标容易落到悬空的方块外。
        for(int n:new int[]{6,3}){
            for(float turn:new float[]{0,.84f,-.84f}){
                var dst=BlockPos.containing(m.position().add(away.yRot(turn).scale(n)));
                if(!m.level().hasChunkAt(dst) || !m.isWithinRestriction(dst)
                    || !m.level().getBlockState(dst.below()).isFaceSturdy(m.level(),dst.below(),net.minecraft.core.Direction.UP)
                    || !m.level().getFluidState(dst).isEmpty() || !m.getNavigation().isStableDestination(dst))continue;
                var path=m.getNavigation().createPath(dst,0);
                if(path!=null && path.canReach() && m.getNavigation().moveTo(path,1.12)){
                    m.getLookControl().setLookAt(dst.getX()+.5,m.getEyeY(),dst.getZ()+.5,65,40);
                    return;
                }
            }
        }
        var escape=DefaultRandomPos.getPosAway(walker,9,3,enemy.position());
        if(escape!=null && escape.distanceToSqr(enemy.position())>m.distanceToSqr(enemy)
                && m.level().hasChunkAt(BlockPos.containing(escape)))
            m.getNavigation().moveTo(escape.x,escape.y,escape.z,1.15);
    }
    public static int rally(Mob caller,LivingEntity foe){
        if(com.guoman.dimension.volumes.qixia.BattleLine.call(caller,foe))return 0;
        if(!(caller.level() instanceof ServerLevel l)||!participant(caller) || !foe.isAlive() || foe.level()!=l
                || QixiaFactionRules.friendly(caller,foe)||caller.isAlliedTo(foe)
                || foe instanceof Mob other && scene(other))return 0;
        String camp=QixiaFactionRules.factionOf(caller);
        int limit=foe instanceof Player?helpLimit(l.getDifficulty()):2;
        if(camp==null||limit==0)return 0;
        var candidates=l.getEntitiesOfClass(Mob.class,caller.getBoundingBox().inflate(15,6,15),
            a->a!=caller && a!=foe && a instanceof NpcStance && participant(a)
            && !withdrawing(a) && !a.isUsingItem()
            && camp.equals(QixiaFactionRules.factionOf(a))
            && (a.getTarget()==null||a.getTarget()==foe) && a.distanceToSqr(caller)<=225
            && a.distanceToSqr(foe)<400 && a.canAttack(foe)
            && a.hasLineOfSight(caller) && a.hasLineOfSight(foe));
        candidates.sort(Comparator.comparingDouble(a->a.distanceToSqr(caller)));
        int count=0;
        for(Mob ally:candidates){
            var aid=active.computeIfAbsent(ally,k->new State());
            if(aid.nextCall>ally.tickCount)continue;
            ally.setTarget(foe);
            if(ally.getTarget()!=foe)continue;
            aid.nextCall=ally.tickCount+100;
            if(ally instanceof QixiaCastEntity c)c.brain().setMemory(MemoryModuleType.ATTACK_TARGET,foe);
            say(ally,foe,AID,26,"我来掩护！");
            BladeSignal.shape(l,BladeSignal.ARC,ally.getEyePosition(),caller.getBoundingBox().getCenter(),0x74f5cc,.65f,14,0);
            if(++count==limit)break;
        }
        say(caller,foe,CALL,29,count==0?"来人接应！":"同门助我！ ×"+count);
        caller.playSound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(1).value(),.44f,1.4f);
        if(count>0){
            caller.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,40,0,false,false,true));
            BladeSignal.shape(l,BladeSignal.HALO,caller.getBoundingBox().getCenter(),caller.getEyePosition(),0x73efc7,1.4f,22,0);
        }
        return count;
    }
    static boolean tick(Mob m,ServerLevel l){
        if(!EquipmentRules.human(m)||m.isNoAi()||!m.isAlive())return false;
        State s=active.computeIfAbsent(m,k->new State());
        if(!s.introduced && m.tickCount>=4 && m.tickCount%10==4 && !m.isInvisible()
                && !m.isUsingItem() && !m.swinging && m.hurtTime==0 
                 && !withdrawing(m) && l.getNearestPlayer(m,17)!=null){
            s.introduced=true;
            say(m,null,ENTER,30,"");
            BladeSignal.shape(l,BladeSignal.SEAL,m.position().add(0,.08,0),m.position().add(0,.31,0),color(m),.86f,16,0);
        }
        if(!withdrawing(m))return false;
        var e=l.getEntity(s.threat);
        if(!(e instanceof LivingEntity enemy) || !enemy.isAlive() || m.distanceToSqr(enemy)>400 || QixiaFactionRules.friendly(m,enemy)){
            s.until=0;
            say(m,null,YIELD,1,"");
            return false;
        }
        m.setTarget(null);
        if(s.kind==FLEE){
            int elapsed=m.tickCount+40-s.until;
            if(elapsed>=1 && elapsed<=5)backstep(m,enemy);
            if((elapsed==2 || elapsed%10==0) && m.getNavigation().isDone())flee(m,enemy);
            if(m.tickCount+1==s.until && m.distanceToSqr(enemy)<36 && m.getHealth()<=m.getMaxHealth()*.23f
                && (m instanceof QixiaFoeEntity f&&!f.variant().isBossLike() || m instanceof QixiaCastEntity c&&c.role()==QixiaCastRole.MO_JIAO_XIAOBING)){
                s.kind=PLEA;s.until=m.tickCount+80;plead(m,enemy);
            }
        }else{
            m.getNavigation().stop();
            m.setDeltaMovement(0,m.getDeltaMovement().y,0);
            m.getLookControl().setLookAt(enemy,30,30);
        }
        return true;
    }
}
