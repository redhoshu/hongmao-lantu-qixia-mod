package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

/**
 * NPC 御气飞行（照小翔修仙那套"女仆也能御剑"的分层拆的骨架，实现是本工程自己写的）。
 *
 * <p>那边拆成两块：一块判断"飞不飞得起来"（有剑吗、有真气吗、主人还在不在、有没有禁飞旗），
 * 一块是"怎么飞"（每 tick 写速度、什么时候落）。这里同样分两层，只是把"有剑"换成了"有真气"——
 * 本卷的 NPC 手里不一定有剑，紫兔侍女连剑都不带，但谁体内都有真气。
 *
 * <p>两种飞行：追人，和回岗。追人看目标的高度差与距离，回岗看离岗位多远；
 * 落地的判据各一条：追人时真气见底或目标没了，回岗时离岗位不到两格半。
 *
 * <p>实现上不碰 {@code MoveControl}：那玩意儿跟 Goal/Brain 抢 MOVE 旗，抢输了就原地抖。
 * 这里直接把每 tick 的速度写进去，同时停掉寻路——飞的时候地面路线是错的，留着只会拽它往回走。
 */
public final class QixiaNpcFlight {

    private static final String KEY_FLYING = "guoman:npc_flying";
    /** 起飞门槛：低于这个数不抬人。 */
    private static final double TAKEOFF_QI = 8.0;
    /** 低于这个数自动落。 */
    private static final double LAND_QI = 3.0;
    /** 回岗时要飞的最低真气：飞到家门口没气了掉下来更难看。 */
    private static final double RETURN_QI = 12.0;

    private QixiaNpcFlight() {
    }

    public static boolean flying(Mob mob) {
        return mob.getPersistentData().getBoolean(KEY_FLYING);
    }

    public static void tick(Mob mob, ServerLevel level, Vec3 homePoint) {
        if(mob.isNoAi() || mob.isUsingItem() || com.guoman.dimension.volumes.qixia.combat.EpicArts.staggered(mob)){
            if(flying(mob))land(mob,level);
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target != null && target.isAlive()) {
            if (!wantsToFly(mob, target) || !mob.hasLineOfSight(target) || mob.horizontalCollision) {
                if (flying(mob)) {
                    land(mob, level);
                }
                return;
            }
            if (!flying(mob)) {
                if (!QixiaNpcCultivation.spend(mob, TAKEOFF_QI)) {
                    return;
                }
                begin(mob, level);
            }
            steerTo(mob, aimAtTarget(target));
            drain(mob, level, 10);
            return;
        }

        if (homePoint != null && mob.position().distanceTo(homePoint) > 2.5
                && QixiaNpcCultivation.qi(mob) >= RETURN_QI
                && QixiaNpcCultivation.level(mob) >= 2) {
            if (!flying(mob)) {
                if (!QixiaNpcCultivation.spend(mob, TAKEOFF_QI)) {
                    return;
                }
                begin(mob, level);
            }
            if(mob.horizontalCollision){land(mob,level);return;}
            steerTo(mob, homePoint.add(0.0, 0.6, 0.0));
            drain(mob,level,10);
            if (mob.position().distanceTo(homePoint) < 3.0) {
                land(mob, level);
            }
            return;
        }

        if (flying(mob)) {
            land(mob, level);
        }
    }

    private static Vec3 aimAtTarget(LivingEntity target) {
        // Close to a reachable height, leaving the final approach to grounded footwork.
        return target.position()
                .add(target.getDeltaMovement().scale(3.0))
                .add(0.0, .55, 0.0);
    }

    private static boolean wantsToFly(Mob mob, LivingEntity target) {
        if (!target.isAlive()) {
            return false;
        }
        if (mob.isPassenger() || mob.isVehicle()) {
            return false;
        }
        if (mob.isInWater() || mob.isInLava()) {
            return false;
        }
        if (mob instanceof TamableAnimal tame && tame.isOrderedToSit()) {
            return false;
        }
        if (QixiaNpcCultivation.level(mob) < 2) {
            return false;
        }
        if (QixiaNpcCultivation.qi(mob) < LAND_QI) {
            return false;
        }
        double dy = target.getY() - mob.getY();
        double flat = mob.position().distanceTo(target.position());
        // 目标在头上三尺以上，或者被拉开到五格开外：这两件事靠两条腿追不回来
        if(target instanceof Mob other && other.getTarget()==mob && EquipmentRules.human(other)
                && Math.abs(dy)<1 && flat<8)return false;
        return dy > 2.5 || flat > 5.0;
    }

    private static void begin(Mob mob, ServerLevel level) {
        mob.getPersistentData().putBoolean(KEY_FLYING, true);
        mob.setNoGravity(true);
        mob.fallDistance = 0.0F;
        mob.getNavigation().stop();
        Vec3 p = mob.position();
        QixiaFx.ring(level, p, 1.6, 18, 0xFFB6E3FF, p.y+0.1, 1.1F);
        level.playSound(null, p.x, p.y, p.z, SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.NEUTRAL, 0.55F, 1.7F);
    }

    public static void land(Mob mob, ServerLevel level) {
        mob.getPersistentData().putBoolean(KEY_FLYING, false);
        mob.setNoGravity(false);
        mob.fallDistance = 0.0F;
        Vec3 p = mob.position();
        QixiaFx.ring(level, p, 1.2, 14, 0xFFD8D2C0, p.y+0.06, 0.9F);
    }

    private static void drain(Mob mob, ServerLevel level, int every) {
        if (mob.tickCount % every == 0) {
            QixiaNpcCultivation.setQi(mob, QixiaNpcCultivation.qi(mob) - 1.0);
            if (QixiaNpcCultivation.qi(mob) <= LAND_QI) {
                land(mob, level);
            }
        }
    }

    private static void steerTo(Mob mob, Vec3 aim) {
        mob.setNoGravity(true);
        mob.fallDistance = 0.0F;
        mob.getNavigation().stop();

        Vec3 to = aim.subtract(mob.position());
        double dist = to.length();
        double speed = Math.min(0.42, 0.14 + dist * 0.02);
        Vec3 dir = dist < 0.01 ? Vec3.ZERO : to.scale(speed / dist);
        Vec3 now = mob.getDeltaMovement();
        // 0.7 的惯性：急停会像撞墙，太快又会画出抛物线
        mob.setDeltaMovement(now.x * 0.3 + dir.x, now.y * 0.3 + dir.y + 0.01, now.z * 0.3 + dir.z);

        if (mob.tickCount % 6 == 0 && mob.level() instanceof ServerLevel level) {
            Vec3 trail = mob.position().add(0.0, mob.getBbHeight() * 0.35, 0.0);
            if (dir.lengthSqr() > .01) BladeSignal.shape(level, BladeSignal.ARC,
                    trail.subtract(dir.scale(6)), trail, 0xbfe6ff, .32f, 8, mob.getId());
        }
    }
}
