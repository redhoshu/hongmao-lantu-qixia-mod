package com.guoman.dimension.volumes.qixia.cast.task;

import com.google.common.collect.ImmutableMap;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

/**
 * 近战：追到够得着的地方，抬手打一下，然后等冷却。
 *
 * <p>冷却写在实例字段里而不是 {@code ATTACK_COOLING_DOWN} 记忆里——Brain 的行为实例是
 * 每只实体各建一份（{@code makeBrain} 里 new 的），所以字段天然是"这只自己的冷却"，
 * 不需要再为"清冷却"多写一个行为。
 */
public class CastStrikeTask extends Behavior<QixiaCastEntity> {

    private static final double LEASH = 28.0D;

    public CastStrikeTask() {
        super(ImmutableMap.of(
                MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT,
                MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED), Integer.MAX_VALUE);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, QixiaCastEntity entity) {
        LivingEntity target = target(entity);
        return target != null && entity.distanceToSqr(target) <= LEASH * LEASH;
    }

    @Override
    protected boolean canStillUse(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        return checkExtraStartConditions(level, entity);
    }

    @Override
    protected void tick(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        LivingEntity target=target(entity);
        if (target==null) return;
        if (entity.getTarget()!=target) entity.setTarget(target);
        entity.brain().eraseMemory(MemoryModuleType.WALK_TARGET);
    }

    @Override
    protected void stop(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        entity.getNavigation().stop();
        entity.setTarget(null);
        entity.brain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    private static LivingEntity target(QixiaCastEntity entity) {
        LivingEntity target = entity.brain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
        if (target == null || !target.isAlive() || target.isSpectator() || com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(entity,target) || !entity.canAttack(target)) {
            return null;
        }
        return target;
    }
}