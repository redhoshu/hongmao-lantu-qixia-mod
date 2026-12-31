package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.UUID;

/**
 * v16.1 光幕自检：不再拽人、幕里禁交互、创造完全豁免。
 *
 * <p>测四件事，全部拿日志说话：
 * <ol>
 *   <li>没立身的人走进历练环 → 判定"在幕里"，但坐标一格没动（旧版这里会被拽回边界 -10）；</li>
 *   <li>立了身、且推完第 1 章 → 同一位置判定通畅（证明真实游玩解得开，不是死锁）；</li>
 *   <li>同一个人开创造 → 判定通畅（创造模式整类豁免）；</li>
 *   <li>旁观模式 → 同样通畅。</li>
 * </ol>
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaV15Probe {

    private static boolean done;

    private QixiaV15Probe() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (done || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!level.dimension().equals(QixiaDimension.DIMENSION)) {
            return;
        }
        if (System.getenv("GUOMAN_SCENERY_TEST") == null) {
            return;
        }
        if (level.getGameTime() < 60L || level.getGameTime() % 20L != 0L) {
            return;
        }
        done = true;
        FakePlayer player = null;
        try {
            player = FakePlayerFactory.get(level,
                    new GameProfile(UUID.nameUUIDFromBytes("qixia_barrier_probe".getBytes()), "光幕自检"));
            report(level, player);
        } catch (Throwable error) {
            GuomanMod.LOGGER.warn("[七侠] 光幕自检炸了：{}", error.toString());
        } finally {
            if (player != null) {
                player.discard();
            }
        }
    }

    private static void report(ServerLevel level, FakePlayer player) {
        // 落在历练环里、但只差一点就到雾障：旧版会被拽回 1670 格，新版应当原地不动
        int r = QixiaRingGuide.FOG_RADIUS[0] + 40;
        BlockPos spot = new BlockPos(r, 120, 0);

        player.setPos(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
        int ring = QixiaBarrier.lockedRing(player);
        double x0 = player.getX();
        double z0 = player.getZ();
        QixiaBarrier.tick(player);
        double x1 = player.getX();
        double z1 = player.getZ();
        boolean moved = Math.abs(x1 - x0) > 0.001D || Math.abs(z1 - z0) > 0.001D;
        GuomanMod.LOGGER.info("[七侠] 光幕·未立身 @{} 格：罩住的环={} 幕里禁交互={} 被拽动={}（位移 {}+{}）",
                r, ring == QixiaBarrier.NONE ? "无" : QixiaBarrier.ringName(ring),
                QixiaBarrier.blocked(player), moved, fmt(x1 - x0), fmt(z1 - z0));

        // 立身 + 推完第 1 章：同一处应当放行
        QixiaPlayerData.setIdentity(player, QixiaIdentity.HONGMAO);
        QixiaPlayerData.setChapter(player, 1);
        int ringAfter = QixiaBarrier.lockedRing(player);
        GuomanMod.LOGGER.info("[七侠] 光幕·立身并通第 1 章：罩住的环={} 幕里禁交互={}",
                ringAfter == QixiaBarrier.NONE ? "无" : QixiaBarrier.ringName(ringAfter),
                QixiaBarrier.blocked(player));

        // 同一位置、更深一环（终末带）：只通了第 1 章，仍该被罩
        BlockPos deep = new BlockPos(QixiaRingGuide.FOG_RADIUS[2] + 40, 120, 0);
        player.setPos(deep.getX() + 0.5D, deep.getY(), deep.getZ() + 0.5D);
        int ringDeep = QixiaBarrier.lockedRing(player);
        GuomanMod.LOGGER.info("[七侠] 光幕·第 1 章闯终末带：罩住的环={} 幕里禁交互={}（应被罩）",
                ringDeep == QixiaBarrier.NONE ? "无" : QixiaBarrier.ringName(ringDeep),
                QixiaBarrier.blocked(player));

        // 创造：整类豁免（ServerPlayer 的 isCreative 读的是 gameMode，不只是 instabuild）
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        int ringCreative = QixiaBarrier.lockedRing(player);
        GuomanMod.LOGGER.info("[七侠] 光幕·创造模式闯终末带：罩住的环={} 幕里禁交互={}（应为无/false）",
                ringCreative == QixiaBarrier.NONE ? "无" : QixiaBarrier.ringName(ringCreative),
                QixiaBarrier.blocked(player));

        // 旁观模式：同样豁免（旁观的判定不靠 instabuild）
        player.getAbilities().instabuild = false;
        player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        boolean spectatorExempt = QixiaBarrier.exempt(player);
        GuomanMod.LOGGER.info("[七侠] 光幕·旁观模式闯终末带：豁免={}（应为 true）", spectatorExempt);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
    }

    private static String fmt(double v) {
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }
}
