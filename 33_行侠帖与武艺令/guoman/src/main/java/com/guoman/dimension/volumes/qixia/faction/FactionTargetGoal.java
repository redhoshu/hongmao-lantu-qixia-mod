package com.guoman.dimension.volumes.qixia.faction;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;

/**
 * 按阵营规则索敌（v13.0）。
 *
 * <p>替代原来写死的 {@code NearestAttackableTargetGoal<QixiaFoeEntity>}：
 * 那种写法的坏处是"能打谁"钉死在 Java 类上——数据包给某个原版生物打了"魔教"标签，
 * 七侠也不会去理它。这里改成每 5–8 tick 扫一遍视野内的活物，交给
 * {@link QixiaFactionRules#hostile} 判一次。
 *
 * <p>开销可控：扫描有冷却、只在本体当前目标为空时才进行，且扫描半径就是 FOLLOW_RANGE；
 * 服务器上十来个驻守妖物同时跑这套也不成问题。
 */
public class FactionTargetGoal extends TargetGoal {

    private final boolean mustSee;
    private int nextScan;
    private LivingEntity candidate;

    public FactionTargetGoal(Mob mob, boolean mustSee) {
        super(mob, mustSee);
        this.mustSee = mustSee;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        LivingEntity current = this.mob.getTarget();
        if (current != null && current.isAlive()) {
            return false;
        }
        // GoalSelector does not run canUse every tick. Use a real tick deadline.
        LivingEntity recent=mob.getLastHurtByMob();
        if (recent!=null && mob.tickCount-mob.getLastHurtByMobTimestamp()<20
                && mob.distanceToSqr(recent)<=getFollowDistance()*getFollowDistance() && valid(recent)) {
            this.candidate=recent;
            this.targetMob=recent;
            return true;
        }
        if (this.mob.tickCount < this.nextScan) return false;
        this.nextScan = this.mob.tickCount + 5 + this.mob.getRandom().nextInt(4);
        this.candidate = findTarget();
        if (this.candidate == null) {
            return false;
        }
        this.targetMob = this.candidate;
        return true;
    }

    private LivingEntity findTarget() {
        double range = Math.max(10.0D, this.mob.getAttributeValue(Attributes.FOLLOW_RANGE));
        AABB box = this.mob.getBoundingBox().inflate(range, range * 0.6D, range);
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity other : this.mob.level().getEntitiesOfClass(LivingEntity.class, box, this::valid)) {
            double distance = this.mob.distanceToSqr(other);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = other;
            }
        }
        return best;
    }

    private boolean valid(LivingEntity other) {
        if (!QixiaFactionRules.shouldHunt(this.mob, other)) {
            return false;
        }
        if (this.mob.isAlliedTo(other) || !this.mob.canAttack(other)) {
            return false;
        }
        return !this.mustSee || this.mob.getSensing().hasLineOfSight(other);
    }

    @Override
    public void start() {
        this.mob.setTarget(this.targetMob);
        super.start();
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.mob.getTarget();
        return super.canContinueToUse() && target != null && target.isAlive() && QixiaFactionRules.hostile(this.mob, target);
    }

    @Override
    public void stop() {
        this.nextScan = this.mob.tickCount;
        this.candidate = null;
        this.targetMob = null;
        super.stop();
    }
}
