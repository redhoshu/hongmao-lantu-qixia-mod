package com.guoman.dimension.volumes.qixia.cast.task;

import com.google.common.collect.ImmutableMap;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastBrain;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.schedule.Activity;

/**
 * 作息：每分钟把"现在该干什么"翻到对应的活动上。
 *
 * <p>TLM 里这一步叫 {@code MaidUpdateActivityFromSchedule}，也是个优先级 99 的常驻行为。
 * 原版 {@code Schedule} 那套也能干这件事，但那要把时刻表注册进 {@code Registries.SCHEDULE}，
 * 而且原版只知道 CORE/IDLE/WORK——配角的"夜班行刺"不是原版语义，自己算更直白。
 */
public class CastScheduleTask extends Behavior<QixiaCastEntity> {

    public CastScheduleTask() {
        super(ImmutableMap.of(), Integer.MAX_VALUE);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, QixiaCastEntity entity) {
        return true;
    }

    @Override
    protected boolean canStillUse(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        return true;
    }

    @Override
    protected void start(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        switchActivity(level, entity);
    }

    @Override
    protected void tick(ServerLevel level, QixiaCastEntity entity, long gameTime) {
        switchActivity(level, entity);
    }

    private static void switchActivity(ServerLevel level, QixiaCastEntity entity) {
        Brain<QixiaCastEntity> brain = entity.brain();
        Activity want = QixiaCastBrain.activityFor(entity.role(), level.getDayTime());
        if (brain.getActiveNonCoreActivity().orElse(null) != want) {
            brain.setActiveActivityIfPossible(want);
        }
    }
}