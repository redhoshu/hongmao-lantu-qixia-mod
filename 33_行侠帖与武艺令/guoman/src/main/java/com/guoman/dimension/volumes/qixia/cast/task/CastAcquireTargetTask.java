package com.guoman.dimension.volumes.qixia.cast.task;

import com.google.common.collect.ImmutableMap;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * 选目标：先还手，再找茬。一次判定，判完就退场。
 *
 * <p>两件事按顺序判：
 * <ol>
 *   <li>谁打了它——{@code HURT_BY_ENTITY} 是 {@code SensorType.HURT_BY} 扫出来的，
 *       不打人的配角（大奔干娘）只走这一条，等于"只还手，不主动"。</li>
 *   <li>敌对配角主动找最近的玩家（16 格内）。</li>
 * </ol>
 *
 * <p>不写 {@code NearestAttackableTargetGoal} 的原因：那是 Goal，和 Brain 抢同一套移动控制；
 * 这里只往 {@code ATTACK_TARGET} 里塞一个人，打不打由 {@link CastStrikeTask} 决定。
 *
 * <p>写成"1 tick 的行为"而不是 {@code OneShot}：1.21 的 {@code OneShot} 不收记忆表，
 * 而"目标已存在就别再选"这条前置条件必须声明在记忆里，用 {@code Behavior} 才说得清。
 */
public class CastAcquireTargetTask extends Behavior<QixiaCastEntity> {

    private static final double HUNT_RANGE = 16.0D;

    public CastAcquireTargetTask() {
        super(ImmutableMap.of(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_ABSENT), 1, 1);
    }

    @Override
    protected void start(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        LivingEntity target = pick(level, entity);
        if (target != null) {
            entity.brain().eraseMemory(MemoryModuleType.WALK_TARGET);
            entity.brain().eraseMemory(MemoryModuleType.LOOK_TARGET);
            entity.setTarget(target);
            entity.brain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        }
    }

    @Override
    protected void tick(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        // 没有后续动作：1 tick 的行为，start 里做完就结束
    }

    private static LivingEntity pick(ServerLevel level, QixiaCastEntity entity) {
        LivingEntity assigned=entity.getTarget();
        if (assigned!=null && usable(entity,assigned)) return assigned;
        LivingEntity recent=entity.getLastHurtByMob();
        if (recent!=null && entity.tickCount-entity.getLastHurtByMobTimestamp()<20 && usable(entity,recent)) return recent;
        Optional<LivingEntity> hurtBy = entity.brain().getMemory(MemoryModuleType.HURT_BY_ENTITY);
        if (hurtBy.isPresent() && usable(entity, hurtBy.get())) {
            return hurtBy.get();
        }
        if (entity.brain().isActive(net.minecraft.world.entity.schedule.Activity.REST)) return null;
        return level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(HUNT_RANGE),
                other -> (com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.hostile(entity, other)
                    || entity.role().hostile() && other instanceof Player) && usable(entity, other))
                .stream().min(java.util.Comparator.comparingDouble(e -> entity.distanceToSqr(e))).orElse(null);
    }

    static boolean usable(QixiaCastEntity entity, LivingEntity other) {
        return com.guoman.dimension.volumes.qixia.BattleLine.accepts(entity,other) && other != entity && other.isAlive() && !other.isSpectator()
            && other.level()==entity.level() && entity.distanceToSqr(other)<=28*28 && !entity.isAlliedTo(other)
            && !(other instanceof Player p && p.isCreative()) && entity.canAttack(other)
            && !com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(entity,other) && entity.hasLineOfSight(other);
    }
}
