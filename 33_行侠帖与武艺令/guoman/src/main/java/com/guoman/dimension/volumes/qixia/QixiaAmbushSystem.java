package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.boss.QixiaFoeSystem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * 中途伏击（方案 7.3）。
 *
 * <p>触发条件有意写得"不讲道理"：在次元里、章节 2–6 之间、每 10 秒掷一次骰子、
 * 掷中就有影卫从背后摸上来，冷却 5 分钟。剧情节点是固定的，伏击是活的——
 * 这样每一遍走同一条线，节奏也不完全一样。
 *
 * <p>不做"必打"设计：掷骰失败就继续赶路，玩家不会因为运气差被卡在伏击里。
 */
public final class QixiaAmbushSystem {

    private static final int CHECK_INTERVAL = 200;
    private static final int COOLDOWN_TICKS = 20 * 60 * 5;
    private static final float CHANCE = 0.12F;

    private QixiaAmbushSystem() {
    }

    public static void tick(ServerPlayer player) {
        if (player.isCreative()||player.isSpectator()||!player.isAlive()||player.tickCount % CHECK_INTERVAL != 0) {
            return;
        }
        if (!QixiaDimension.inDimension(player)) {
            return;
        }
        if (QixiaPlayerData.identity(player) == null) {
            return;
        }
        int chapter = QixiaPlayerData.chapterIndex(player);
        if (chapter < 1 || chapter > 6) {
            return;
        }
        int cooldown = player.getPersistentData().getInt(QixiaPlayerData.AMBUSH_CD);
        if (cooldown > 0) {
            player.getPersistentData().putInt(QixiaPlayerData.AMBUSH_CD, Math.max(0, cooldown - CHECK_INTERVAL));
            return;
        }
        if (QixiaScenery.audience(player)||com.guoman.dimension.volumes.qixia.journey.RoadBattle.active(player))return;
        if (player.getRandom().nextFloat() > CHANCE) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if(!FieldPatrol.send(level,player,FieldPatrol.Kind.SHADOW))return;
        player.getPersistentData().putInt(QixiaPlayerData.AMBUSH_CD, COOLDOWN_TICKS);
        QixiaReputation.add(player, 20, "遇袭不退");
    }
}
