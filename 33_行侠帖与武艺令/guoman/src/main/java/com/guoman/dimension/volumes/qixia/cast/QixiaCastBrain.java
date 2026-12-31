package com.guoman.dimension.volumes.qixia.cast;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.guoman.dimension.volumes.qixia.cast.task.CastAcquireTargetTask;
import com.guoman.dimension.volumes.qixia.cast.task.CastPostDutyTask;
import com.guoman.dimension.volumes.qixia.cast.task.CastRestTask;
import com.guoman.dimension.volumes.qixia.cast.task.CastScheduleTask;
import com.guoman.dimension.volumes.qixia.cast.task.CastStrikeTask;
import com.mojang.datafixers.util.Pair;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.LookAtTargetSink;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.behavior.RandomStroll;
import net.minecraft.world.entity.ai.behavior.SetEntityLookTarget;
import net.minecraft.world.entity.ai.behavior.Swim;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.schedule.Activity;

import java.util.List;

/**
 * 配角的 Brain 装配（车万女仆 {@code MaidBrain} 的简化版）。
 *
 * <p>TLM 那边是一张 {@code brain.addActivity(Activity.X, List<Pair<优先级, 行为>>)} 的表，
 * 外加一套"白班 / 夜班 / 全天"的作息 schedule。这里保留结构、砍掉不需要的部分：
 *
 * <ul>
 *   <li><b>CORE</b>：游泳、看向目标、沿路点走、以及 {@link CastScheduleTask}——它每分钟读一次
 *       当前的时刻，决定这一分钟该在 IDLE、WORK 还是 REST。</li>
 *   <li><b>IDLE</b>：找人、打人、随便走、看玩家。</li>
 *   <li><b>WORK</b>：找人、打人、<b>回岗值守</b>、看玩家。与 IDLE 的差别只有一条"岗位"，
 *       但正是这一条让"站岗的兵"和"路过的兵"是两种东西。</li>
 *   <li><b>REST</b>：站定不动。TLM 的 REST 是上床，配角没有床，就地歇。</li>
 * </ul>
 *
 * <p>作息没有用原版的 {@code Schedule} 注册表：原版那套要往 {@code Registries.SCHEDULE} 里注册，
 * 还得让行为去读 schedule；TLM 自己也是手写了一份 {@code MaidUpdateActivityFromSchedule}。
 * 这里就用一个自写任务算时刻，少一个注册表、少一处容易错位的 id。
 */
public final class QixiaCastBrain {

    private static final ImmutableList<MemoryModuleType<?>> MEMORIES =
            ImmutableList.<MemoryModuleType<?>>of(
                    MemoryModuleType.PATH,
                    MemoryModuleType.DOORS_TO_CLOSE,
                    MemoryModuleType.LOOK_TARGET,
                    MemoryModuleType.WALK_TARGET,
                    MemoryModuleType.ATTACK_TARGET,
                    MemoryModuleType.ATTACK_COOLING_DOWN,
                    MemoryModuleType.HURT_BY,
                    MemoryModuleType.HURT_BY_ENTITY,
                    MemoryModuleType.HOME,
                    MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
                    MemoryModuleType.NEAREST_LIVING_ENTITIES);

    private static final ImmutableList<SensorType<? extends Sensor<? super QixiaCastEntity>>> SENSORS =
            ImmutableList.<SensorType<? extends Sensor<? super QixiaCastEntity>>>of(
                    SensorType.NEAREST_LIVING_ENTITIES,
                    SensorType.HURT_BY);

    private QixiaCastBrain() {
    }

    public static ImmutableList<MemoryModuleType<?>> memories() {
        return MEMORIES;
    }

    public static ImmutableList<SensorType<? extends Sensor<? super QixiaCastEntity>>> sensors() {
        return SENSORS;
    }

    public static void install(Brain<QixiaCastEntity> brain, QixiaCastEntity entity) {
        registerCore(brain);
        registerIdle(brain);
        registerWork(brain);
        registerRest(brain);
        brain.setCoreActivities(ImmutableSet.of(Activity.CORE));
        brain.setDefaultActivity(Activity.IDLE);
        brain.setActiveActivityIfPossible(Activity.IDLE);
    }

    /**
     * 这一分钟该干什么。
     *
     * <p>时刻用 {@code level.getDayTime() % 24000}，与 TLM 的
     * {@code changeActivityAt(0/8000/12000/16000…)} 分段一一对应：
     * 白班 0–12000 干活、12000–16000 闲、16000 以后睡；夜班整体错开 12 小时。
     */
    public static Activity activityFor(QixiaCastRole role, long dayTime) {
        long t = dayTime % 24000L;
        return switch (role.duty()) {
            case ALL_DAY -> Activity.WORK;
            case DAY -> t < 12000L ? Activity.WORK : (t < 16000L ? Activity.IDLE : Activity.REST);
            case NIGHT -> t >= 12000L ? Activity.WORK : (t >= 8000L ? Activity.IDLE : Activity.REST);
        };
    }

    private static void registerCore(Brain<QixiaCastEntity> brain) {
        List<Pair<Integer, ? extends BehaviorControl<? super QixiaCastEntity>>> list = Lists.newArrayList();
        list.add(Pair.of(0, new Swim(0.8F)));
        // Share one combat timer across work/idle/rest. At rest only retaliation is allowed.
        list.add(Pair.of(0, new CastAcquireTargetTask()));
        list.add(Pair.of(1, new CastStrikeTask()));
        list.add(Pair.of(0, new LookAtTargetSink(45, 90)));
        list.add(Pair.of(2, new MoveToTargetSink()));
        list.add(Pair.of(99, new CastScheduleTask()));
        brain.addActivity(Activity.CORE, ImmutableList.copyOf(list));
    }

    private static void registerIdle(Brain<QixiaCastEntity> brain) {
        List<Pair<Integer, ? extends BehaviorControl<? super QixiaCastEntity>>> list = Lists.newArrayList();
        list.add(Pair.of(3, RandomStroll.stroll(0.6F)));
        list.add(Pair.of(4, SetEntityLookTarget.create(EntityType.PLAYER, 8.0F)));
        brain.addActivity(Activity.IDLE, ImmutableList.copyOf(list));
    }

    private static void registerWork(Brain<QixiaCastEntity> brain) {
        List<Pair<Integer, ? extends BehaviorControl<? super QixiaCastEntity>>> list = Lists.newArrayList();
        list.add(Pair.of(2, new CastPostDutyTask(0.55F)));
        list.add(Pair.of(5, SetEntityLookTarget.create(EntityType.PLAYER, 6.0F)));
        brain.addActivity(Activity.WORK, ImmutableList.copyOf(list));
    }

    private static void registerRest(Brain<QixiaCastEntity> brain) {
        List<Pair<Integer, ? extends BehaviorControl<? super QixiaCastEntity>>> list = Lists.newArrayList();
        list.add(Pair.of(0, new CastRestTask()));
        brain.addActivity(Activity.REST, ImmutableList.copyOf(list));
    }
}