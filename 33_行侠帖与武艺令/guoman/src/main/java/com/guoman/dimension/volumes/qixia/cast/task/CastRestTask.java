package com.guoman.dimension.volumes.qixia.cast.task;

import com.google.common.collect.ImmutableMap;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

/**
 * 歇息：站定，把"要走"和"要看"两条记忆清掉。
 *
 * <p>REST 活动里只有这一个行为，执行完就没人再给这只配角下指令了——
 * 原地不动，天亮了再由 {@link CastScheduleTask} 整表切回 WORK。
 *
 * <p>TLM 的女仆是"上床"（{@code MaidBedTask}），配角没有家也没有床，
 * 站着打盹就够表达"这个点他不干活"。
 */
public class CastRestTask extends Behavior<QixiaCastEntity> {

    public CastRestTask() {
        super(ImmutableMap.of(
                MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED,
                MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_ABSENT), 1, 1);
    }

    @Override
    protected void start(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        entity.getNavigation().stop();
        entity.brain().eraseMemory(MemoryModuleType.WALK_TARGET);
        entity.brain().eraseMemory(MemoryModuleType.LOOK_TARGET);
    }

    @Override
    protected void tick(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        // 1 tick 的行为：start 里停步、清记忆，然后自己结束
    }
}