package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaNotice;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * 黑小虎不定期骚扰（v16.57）。
 *
 * <p>原著里这位少主不是守着山门的：他带人堵路、截镖、追着七侠打，来得毫无预告。
 * 所以不做"走到某个坐标才遇到"，而是隔一段时间自己找上门——玩家正在砍怪、正在赶路，
 * 号角一响，黑小虎领三个影卫从背后压上来，这一场打完再等下一场。
 *
 * <p>两条线，都按玩家算：
 * <ul>
 *   <li>全局节拍 5~9 分钟随机一次，避免所有玩家同时被围；</li>
 *   <li>单个玩家 6 分钟内最多被盯一次，被追的人可以先喘口气。</li>
 * </ul>
 * 场地不挑：只要玩家身边 48 格没有另一只黑小虎，就在 24~30 格外落地。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaBossRaids {

    /** 巡检 10 秒一次。 */
    private static final int INTERVAL = 200;
    /** 两场骚扰之间的最短、最长间隔（5~9 分钟）。 */
    private static final long MIN_GAP = 5L * 60L * 20L;
    private static final long MAX_GAP = 9L * 60L * 20L;
    /** 同一个人多久能被再盯上一次（6 分钟）。 */
    private static final long PER_PLAYER_GAP = 6L * 60L * 20L;
    /** 身边已经有黑小虎就不重复刷。 */
    private static final double NEAR_RADIUS = 48.0D;

    /** 下一场的时间点；-1 表示还没排过。 */
    private static long nextAt = -1L;
    /** 上一次实际出手的维度，避免同一 tick 多个维度一起刷。 */
    private static long lastFired = Long.MIN_VALUE;

    private static final Map<UUID, Long> LAST = new WeakHashMap<>();

    private QixiaBossRaids() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        // v16.59：黑小虎只在七侠世界伏人；主世界不进人，也不会被堵路
        if (!QixiaFoeSystem.isFoeTerritory(level)) {
            return;
        }
        if (level.players().isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        if (now % INTERVAL != 0L) {
            return;
        }
        if (nextAt < 0L) {
            nextAt = now + MIN_GAP;
            return;
        }
        if (now < nextAt || lastFired == now) {
            return;
        }
        ServerPlayer victim = pickVictim(level, now);
        if (victim == null) {
            // 没合适的人：半小时内再试，不要把节拍一直占着
            nextAt = now + MIN_GAP;
            return;
        }
        if (com.guoman.dimension.volumes.qixia.FieldPatrol.send(level,victim,com.guoman.dimension.volumes.qixia.FieldPatrol.Kind.NIGHT)) {
            lastFired = now;
            long span = MAX_GAP - MIN_GAP;
            nextAt = now + MIN_GAP + (long) (level.getRandom().nextDouble() * span);
            LAST.put(victim.getUUID(), now);
        } else {
            nextAt = now + 1200L;
        }
    }

    /** 挑一个可以下手的人：冷却过了、身边没有黑小虎、还活着。 */
    private static ServerPlayer pickVictim(ServerLevel level, long now) {
        List<ServerPlayer> pool = level.players().stream()
                .filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator())
                .filter(p -> !com.guoman.dimension.volumes.qixia.QixiaScenery.audience(p))
                .filter(p -> {
                    Long last = LAST.get(p.getUUID());
                    return last == null || now - last >= PER_PLAYER_GAP;
                })
                .filter(p -> level.getEntitiesOfClass(QixiaFoeEntity.class,
                        p.getBoundingBox().inflate(NEAR_RADIUS),
                        foe -> foe.variant() == QixiaFoeVariant.HEI_XIAOHU).isEmpty())
                .toList();
        if (pool.isEmpty()) {
            return null;
        }
        return pool.get(level.getRandom().nextInt(pool.size()));
    }

    /**
     * 出手一次：黑小虎 + 三名影卫，落在玩家侧后方 24~30 格。
     *
     * <p>落点先按"能站人的地面"修正；偏得太远（掉崖、卡山）就当这一趟没堵上，下次再来。
     */
    public static boolean strike(ServerLevel level, ServerPlayer player) {
        if (!QixiaFoeSystem.isFoeTerritory(level)) {
            return false;
        }
        Vec3 look = player.getLookAngle();
        double angle = Math.atan2(look.z, look.x) + Math.PI
                + (level.getRandom().nextDouble() - 0.5) * 1.4;
        double distance = 24.0D + level.getRandom().nextDouble() * 6.0D;
        BlockPos raw = BlockPos.containing(
                player.getX() + Math.cos(angle) * distance,
                player.getY(),
                player.getZ() + Math.sin(angle) * distance);
        BlockPos stand = QixiaHeroEntities.standAt(level, raw);
        if (stand.distSqr(raw) > 100.0D) {
            return false;
        }
        Vec3 at = new Vec3(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D);
        QixiaFoeEntity boss = QixiaFoeSystem.spawnWithEscorts(level, QixiaFoeVariant.HEI_XIAOHU, at, player);
        if (boss == null) {
            return false;
        }
        BladeSignal.shape(level, BladeSignal.RISE, at, boss.getEyePosition(), 0xb36aff, 1.6f, 16, boss.getId());
        level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(),
                SoundSource.HOSTILE, 1.2F, 0.7F);
        QixiaNotice.push(player, Component.literal("！黑虎崖的少主动了——黑小虎带着影卫压过来了。")
                .withStyle(ChatFormatting.RED));
        GuomanMod.LOGGER.info("[七侠] 黑小虎骚扰 {} @ {}（{} 格外）",
                level.getGameTime(), stand, Math.round(Math.sqrt(player.distanceToSqr(at))));
        return true;
    }

    /** 命令/自检用：立刻来一场，不看节拍。 */
    public static boolean force(ServerLevel level, ServerPlayer player) {
        boolean ok = strike(level, player);
        if (ok) {
            LAST.put(player.getUUID(), level.getGameTime());
        }
        return ok;
    }
}
