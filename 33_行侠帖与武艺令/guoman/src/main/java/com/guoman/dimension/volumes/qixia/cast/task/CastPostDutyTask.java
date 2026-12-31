package com.guoman.dimension.volumes.qixia.cast.task;

import com.google.common.collect.ImmutableMap;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.phys.Vec3;

/**
 * 值守：出了圈就往回走，圈里就随便踱两步，别像罚站。
 *
 * <p>岗位存在 {@code HOME} 记忆里（{@link QixiaCastEntity#setDutyPost}），
 * 所以"这只兵守的是哪一格"是<b>数据</b>，不是写死的坐标——
 * 场景一挪、NPC 一换地方，只要重新设一次岗就行。
 *
 * <p>和 {@link CastStrikeTask} 的分工用记忆声明清楚：本行为要求 {@code ATTACK_TARGET} 为空，
 * 一旦有人塞了目标，它就自己让位，不需要互相判断"是不是在打架"。
 */
public class CastPostDutyTask extends Behavior<QixiaCastEntity> {

    private final float speed;
    private long nextWander;

    public CastPostDutyTask(float speed) {
        super(ImmutableMap.of(
                MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED,
                MemoryModuleType.HOME, MemoryStatus.REGISTERED,
                MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_ABSENT), Integer.MAX_VALUE);
        this.speed = speed;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, QixiaCastEntity entity) {
        return post(entity) != null && !entity.brain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET);
    }

    @Override
    protected boolean canStillUse(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        return post(entity) != null && !entity.brain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET);
    }

    @Override
    protected void tick(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        BlockPos post = post(entity);
        if (post == null) {
            return;
        }
        double radius = entity.role().postRadius();
        if (entity.distanceToSqr(Vec3.atCenterOf(post)) > radius * radius) {
            BehaviorUtils.setWalkAndLookTargetMemories(entity, post, speed, 2);
            return;
        }
        if (gameTime < nextWander || !entity.getNavigation().isDone()) {
            return;
        }
        nextWander = gameTime + 60L + entity.getRandom().nextInt(80);
        BlockPos wander = post.offset(entity.getRandom().nextInt(9) - 4, 0, entity.getRandom().nextInt(9) - 4);
        BlockPos stand = findStand(level, wander);
        if (stand != null) {
            BehaviorUtils.setWalkAndLookTargetMemories(entity, stand, speed, 1);
        }
    }

    private static BlockPos post(QixiaCastEntity entity) {
        return entity.brain().getMemory(MemoryModuleType.HOME).map(GlobalPos::pos).orElse(null);
    }

    /** 找一块能站的格子：脚与头都是空气、下面一格实心。找不到就不走，别往墙里塞。 */
    private static BlockPos findStand(ServerLevel level, BlockPos guess) {
        for (int dy = 2; dy >= -4; dy--) {
            BlockPos feet = guess.offset(0, dy, 0);
            if (level.getBlockState(feet).isAir()
                    && level.getBlockState(feet.above()).isAir()
                    && !level.getBlockState(feet.below()).isAir()) {
                return feet;
            }
        }
        return null;
    }
}