package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.phys.Vec3;

/**
 * 打完回岗位。
 *
 * <p>三件事按顺序：没目标超过四秒 → 记成"脱战"；脱战且离岗超过三格 → 往回走（远就飞，近就走）；
 * 走到两格半以内 → 站住，把寻路清掉，别在原地蹭来蹭去。
 *
 * <p>岗位从哪来，各卷有自己的账本，这里不另记一份：
 * 七侠是 {@code QixiaHeroEntity.home()}（他本来就有巡逻半径），
 * 配角是 Brain 里的 {@code HOME} 记忆（{@code setDutyPost} 写的那个），
 * 女仆认主人，主人站哪儿哪儿就是岗（坐下的那种不归位，它本来就该待着）。
 *
 * <p>四秒这个数不是随手写的：NPC 打一只怪会有一两秒的换目标空档，
 * 太短会在两只怪之间来回抽；太长则打完一架站在战场中央发呆。
 */
public final class QixiaNpcReturn {

    private static final String KEY_IDLE = "guoman:npc_idle";
    private static final String KEY_AWAY = "guoman:npc_away";

    /** 脱战判定：多少 tick 没有目标算打完。 */
    private static final int IDLE_TICKS = 80;
    /** 归位完成：离岗多近算站回去了。 */
    private static final double ARRIVED = 2.5;
    /** 超过这个距离就飞回去，走回去太慢。 */
    private static final double FLY_BACK = 14.0;

    private QixiaNpcReturn() {
    }

    /** 返回该飞向的归位点；不需要归位时返回 null。 */
    public static Vec3 tick(Mob mob, ServerLevel level) {
        LivingEntity target = mob.getTarget();
        var tag = mob.getPersistentData();

        if (target != null && target.isAlive()) {
            tag.putInt(KEY_IDLE, 0);
            tag.putBoolean(KEY_AWAY, false);
            return null;
        }

        int idle = tag.getInt(KEY_IDLE) + 1;
        tag.putInt(KEY_IDLE, idle);
        if (idle < IDLE_TICKS) {
            return null;
        }

        Vec3 home = homeOf(mob, level);
        if (home == null) {
            return null;
        }
        double dist = mob.position().distanceTo(home);
        if (dist <= ARRIVED) {
            if (tag.getBoolean(KEY_AWAY)) {
                tag.putBoolean(KEY_AWAY, false);
                mob.getNavigation().stop();
                if (QixiaNpcFlight.flying(mob)) {
                    QixiaNpcFlight.land(mob, level);
                }
            }
            return null;
        }

        tag.putBoolean(KEY_AWAY, true);
        if (dist > FLY_BACK) {
            // 远了交给自己飞，近处由寻路走过去（飞行那段每 tick 写速度，别和寻路抢）
            return home;
        }
        if (mob.tickCount % 20 == 0) {
            mob.getNavigation().moveTo(home.x, home.y, home.z, 1.15);
        }
        return null;
    }

    public static boolean returning(Mob mob) {
        return mob.getPersistentData().getBoolean(KEY_AWAY);
    }

    private static Vec3 homeOf(Mob mob, ServerLevel level) {
        if (mob instanceof com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity hero) {
            BlockPos home = hero.home();
            return home == null ? null : Vec3.atBottomCenterOf(home);
        }
        if (mob instanceof QixiaCastEntity cast) {
            GlobalPos pos = cast.brain().getMemory(MemoryModuleType.HOME).orElse(null);
            if (pos == null) {
                return null;
            }
            return Vec3.atBottomCenterOf(pos.pos());
        }
        if (mob instanceof TamableAnimal tame) {
            LivingEntity owner = tame.getOwner();
            if (owner == null || !owner.isAlive() || tame.isOrderedToSit()) {
                return null;
            }
            return owner.position();
        }
        return null;
    }
}
