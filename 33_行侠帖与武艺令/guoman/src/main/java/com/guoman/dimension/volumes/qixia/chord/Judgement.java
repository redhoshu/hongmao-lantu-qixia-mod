package com.guoman.dimension.volumes.qixia.chord;

import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.entity.PartEntity;

final class Judgement {
    private Judgement(){}
    static boolean allowed(ServerPlayer from, LivingEntity to) {
        if(to==null || from==to || !to.isAlive() || to.isRemoved() || from.level()!=to.level()
            || to.isSpectator() || to instanceof ArmorStand) return false;
        return !(to instanceof Player player) || !player.isCreative() && from.canHarmPlayer(player);
    }
    /** Lock once, server-side. Corpses, spectators and a wall in front cannot be targeted. */
    static LivingEntity sight(ServerPlayer p) {
        Vec3 eye=p.getEyePosition(),to=eye.add(p.getLookAngle().scale(Chord.RANGE));
        var wall=p.level().clip(new ClipContext(eye,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        double best=eye.distanceToSqr(wall.getLocation())+1.e-6;
        LivingEntity lock=null;
        for(var e:p.level().getEntities(p,new AABB(eye,wall.getLocation()).inflate(1.2))){
            var root=e instanceof PartEntity<?> part?part.getParent():e;
            if(!(root instanceof LivingEntity living) || !allowed(p,living) || !e.isPickable())continue;
            AABB box=e.getBoundingBox().inflate(e.getPickRadius()+.08);
            Vec3 hit=box.contains(eye)?eye:box.clip(eye,to).orElse(null);
            if(hit!=null && eye.distanceToSqr(hit)<best){
                best=eye.distanceToSqr(hit);lock=living;
            }
        }
        return lock;
    }
    static boolean defends(LivingEntity e){
        if(e instanceof QixiaFoeEntity f)return f.variant().isBossLike() && EquipmentRules.human(f);
        if(e instanceof QixiaCastEntity c)return switch(c.role()){
            case MO_JIAO_XIAOBING,HEIHU_GUARD -> false;
            default -> true;
        };
        return e instanceof QixiaHeroEntity || e instanceof QixiaElder || e instanceof HeartTigerEntity;
    }
    static void guard(Mob e,int count){
        double use=QixiaNpcCultivation.maxQi(e)*(.035+.0125*count);
        QixiaNpcCultivation.setQi(e,Math.max(0,QixiaNpcCultivation.qi(e)-use));
        e.getNavigation().stop();
    }
    static boolean single(ServerPlayer p,LivingEntity target){
        if(!allowed(p,target) || !p.canInteractWithEntity(target,0) || sight(p)!=target
            || p.getAttackStrengthScale(.5f)<.9f)return false;
        p.swing(InteractionHand.MAIN_HAND,true);
        p.attack(target);
        return true;
    }
    /** True damage. No secondary AOE, no second hurt call, no timer/armour/totem reduction.
     * Preserve actual killer, loot, dragon death animation and the hero duel's existing win path. */
    static void land(ServerPlayer p, LivingEntity target,int seats){
        int percent=Chord.percent(seats);
        if(percent==0 || !allowed(p,target))return;
        var source=p.damageSources().playerAttack(p);
        float before=target.getHealth();
        float after=percent==100?0:(float)Math.max(0.,before-(double)target.getMaxHealth()*percent/100.);
        target.setLastHurtByPlayer(p);
        target.setLastHurtByMob(p);
        p.setLastHurtMob(target);
        target.getCombatTracker().recordDamage(source,before-after);
        target.setHealth(after);
        target.gameEvent(GameEvent.ENTITY_DAMAGE,p);
        target.hurtTime=target.hurtDuration=10;
        target.level().broadcastDamageEvent(target,source);
        if(after<=0.f)target.die(source);
    }
}
