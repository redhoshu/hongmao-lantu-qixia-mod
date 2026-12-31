package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 传送规则自检（{@code GUOMAN_RULE_PROBE=1}）。
 *
 * <p>两条规则各走一遍：生存模式点一个没踏足的点必须被拒；
 * 切成创造模式后同一个点必须能落下去。日志里对比前后坐标，不靠肉眼看。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaRuleProbe {

    private static final String TARGET = "qixia_qilin_terrace";
    private static final Map<UUID, Integer> START = new HashMap<>();

    private QixiaRuleProbe() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_RULE_PROBE"))) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        int start = START.computeIfAbsent(player.getUUID(), uuid -> player.tickCount);
        int elapsed = player.tickCount - start;

        if (elapsed == 40) {
            // 先把这个点的"已踏足"清掉，否则旧存档早就点亮过，测不出规则
            QixiaPlayerData.setFlag(player, "qixia:seen:" + TARGET, false);
            player.setGameMode(GameType.SURVIVAL);
            GuomanMod.LOGGER.info("[规则自检] 生存模式，已清掉 {} 的点亮标记，起点 {} {} {} 维度 {}",
                    TARGET, (int) player.getX(), (int) player.getY(), (int) player.getZ(),
                    player.level().dimension().location());
            QixiaAtlasNet.travel(player, TARGET);
        }

        if (elapsed == 80) {
            GuomanMod.LOGGER.info("[规则自检] 生存点完未踏足的点，位置 {} {} {} 维度 {}（应原地不动）",
                    (int) player.getX(), (int) player.getY(), (int) player.getZ(),
                    player.level().dimension().location());
        }

        if (elapsed == 150) {
            player.setGameMode(GameType.CREATIVE);
            GuomanMod.LOGGER.info("[规则自检] 切创造（冷却已过 110 tick），再点同一个点");
            QixiaAtlasNet.travel(player, TARGET);
        }

        if (elapsed == 180) {
            GuomanMod.LOGGER.info("[规则自检] 创造点完，位置 {} {} {} 维度 {}（应已到麒麟石台门前）",
                    (int) player.getX(), (int) player.getY(), (int) player.getZ(),
                    player.level().dimension().location());
        }
    }
}
