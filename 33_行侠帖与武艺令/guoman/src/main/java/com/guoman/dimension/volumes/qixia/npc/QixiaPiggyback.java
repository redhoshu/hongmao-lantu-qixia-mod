package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastRole;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 跳跳背莎莉（v16.50）。
 *
 * <p>原著里莎莉跟马三娘有一段血仇，打不过时跳跳会把她背走。这里落成一条明确的判定：
 * 莎莉当前的目标（或最近伤她的人）是马三娘、且血量掉到三成半以下，附近 12 格内有跳跳，
 * 就把莎莉挂到跳跳背上、由跳跳朝远离马三娘的方向跑，跑到 24 格外或莎莉缓过来为止。
 *
 * <p>三角关系在代码里只认一条：只要莎莉还骑着，马三娘就找不到她的人（见 {@link #tick} 的
 * 摘目标那一段），否则两人会隔着跳跳的背继续互砍，动画看着像在打空气。
 */
public final class QixiaPiggyback {

    private static final String KEY_CARRY_UNTIL = "qixia:carry_until";
    /** 血量低于这个比例才算"残血"。 */
    private static final float DOWN_RATIO = 0.35F;
    private static final float SAFE_RATIO = 0.60F;
    /** 背起来最多跑这么久（30 秒），到点放下来自己处理。 */
    private static final int CARRY_TICKS = 600;
    private static final double FLEE_DISTANCE = 18.0D;

    private QixiaPiggyback() {
    }

    public static void tick(ServerLevel level, QixiaHeroEntity hero) {
        QixiaIdentity self = hero.identity();
        if (self == QixiaIdentity.SHALI) {
            maybeClimbOn(level, hero);
        } else if (self == QixiaIdentity.TIAOTIAO) {
            carryTick(level, hero);
        }
    }

    /** 莎莉那一侧：残血就找跳跳。 */
    private static void maybeClimbOn(ServerLevel level, QixiaHeroEntity shali) {
        if (shali.isPassenger() || shali.getVehicle() instanceof QixiaHeroEntity) {
            return;
        }
        float hp = shali.getMaxHealth() <= 0.0F ? 1.0F : shali.getHealth() / shali.getMaxHealth();
        if (hp > DOWN_RATIO) {
            return;
        }
        if (!foughtMaSanniang(shali)) {
            return;
        }
        QixiaHeroEntity tiaotiao = nearestTiaotiao(level, shali);
        if (tiaotiao == null) {
            return;
        }
        // 跳跳自己得还有力气、也没在背别人
        if (tiaotiao.isVehicle() || tiaotiao.getHealth() < tiaotiao.getMaxHealth() * 0.2F) {
            return;
        }
        shali.stopRiding();
        shali.setTarget(null);
        shali.setDeltaMovement(Vec3.ZERO);
        if (!shali.startRiding(tiaotiao, true)) {
            return;
        }
        tiaotiao.getPersistentData().putInt(KEY_CARRY_UNTIL, tiaotiao.tickCount + CARRY_TICKS);
        level.broadcastEntityEvent(shali, (byte) 60);
        com.guoman.dimension.GuomanMod.LOGGER.debug("[背人] 跳跳背起莎莉，莎莉血量 {}", shali.getHealth());
    }

    /** 跳跳那一侧：背着人就不还手，朝反方向跑。 */
    private static void carryTick(ServerLevel level, QixiaHeroEntity tiaotiao) {
        int until = tiaotiao.getPersistentData().getInt(KEY_CARRY_UNTIL);
        if (until <= 0) {
            return;
        }
        LivingEntity rider = tiaotiao.getFirstPassenger() instanceof LivingEntity living ? living : null;
        boolean expired = tiaotiao.tickCount > until;
        boolean healed = rider != null && rider.getMaxHealth() > 0.0F
                && rider.getHealth() / rider.getMaxHealth() > SAFE_RATIO;
        if (rider == null || expired || healed) {
            tiaotiao.getPersistentData().putInt(KEY_CARRY_UNTIL, 0);
            if (rider instanceof QixiaHeroEntity shali) {
                shali.stopRiding();
                // 落地就给个位移，避免跟跳跳叠在同一个方块里
                shali.setPos(tiaotiao.getX() + 0.7, tiaotiao.getY(), tiaotiao.getZ() + 0.7);
            }
            return;
        }
        // 背着人时不还手：目标一律摘掉
        tiaotiao.setTarget(null);
        if (rider instanceof Mob mob) {
            mob.setTarget(null);
        }
        Vec3 away = fleeVector(level, tiaotiao);
        if (away != null) {
            Vec3 goal = tiaotiao.position().add(away.scale(FLEE_DISTANCE));
            BlockPos pos = BlockPos.containing(goal.x, goal.y, goal.z);
            tiaotiao.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.45D);
            // 每 10 tick 再补一次，防止寻路在树后断了以后原地站着
            if (tiaotiao.getNavigation().isDone() && tiaotiao.tickCount % 20 == 0) {
                tiaotiao.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.45D);
            }
        }
    }

    /** 背离最近那台马三娘（或她那一伙）的水平方向。 */
    private static Vec3 fleeVector(ServerLevel level, QixiaHeroEntity tiaotiao) {
        LivingEntity threat = nearestMaSanniang(level, tiaotiao);
        if (threat == null) {
            return null;
        }
        Vec3 diff = tiaotiao.position().subtract(threat.position());
        Vec3 flat = new Vec3(diff.x, 0.0D, diff.z);
        return flat.lengthSqr() < 0.01D ? new Vec3(1.0D, 0.0D, 0.0D) : flat.normalize();
    }

    private static boolean foughtMaSanniang(QixiaHeroEntity shali) {
        LivingEntity target = shali.getTarget();
        if (isMaSanniang(target)) {
            return true;
        }
        return shali.getLastHurtByMob() != null && isMaSanniang(shali.getLastHurtByMob());
    }

    private static boolean isMaSanniang(LivingEntity entity) {
        return entity instanceof QixiaCastEntity cast && cast.role() == QixiaCastRole.MA_SANNIANG;
    }

    private static QixiaHeroEntity nearestTiaotiao(ServerLevel level, QixiaHeroEntity shali) {
        AABB box = shali.getBoundingBox().inflate(12.0D);
        List<QixiaHeroEntity> list = level.getEntitiesOfClass(QixiaHeroEntity.class, box,
                e -> e.identity() == QixiaIdentity.TIAOTIAO && e.isAlive());
        return list.isEmpty() ? null : list.get(0);
    }

    private static LivingEntity nearestMaSanniang(ServerLevel level, QixiaHeroEntity tiaotiao) {
        AABB box = tiaotiao.getBoundingBox().inflate(24.0D);
        List<QixiaCastEntity> list = level.getEntitiesOfClass(QixiaCastEntity.class, box,
                e -> e.role() == QixiaCastRole.MA_SANNIANG && e.isAlive());
        return list.isEmpty() ? null : list.get(0);
    }
}