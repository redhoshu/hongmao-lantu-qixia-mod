package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.compat.QixiaPortals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 沉浸式传送门自检（{@code GUOMAN_IP_PROBE=1}）。
 *
 * <p>不用键盘、不用鼠标：进世界 2 秒后把人送回主世界出生点，
 * 再把镜子门立在身前 —— 截图脚本只负责按快门，避免"按键进不去窗口"这类误判。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaPortalProbe {

    private static final Map<UUID, Integer> START = new HashMap<>();

    private QixiaPortalProbe() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_IP_PROBE"))) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        int start = START.computeIfAbsent(player.getUUID(), uuid -> player.tickCount);
        int elapsed = player.tickCount - start;

        if (elapsed == 40) {
            ServerLevel overworld = player.server.getLevel(Level.OVERWORLD);
            if (overworld == null) {
                return;
            }
            overworld.setDayTime(1200L);
            BlockPos spawn = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawn.getX() + 0.5D, spawn.getY() + 70.0D, spawn.getZ() + 0.5D, 0.0F, 0.0F);
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            GuomanMod.LOGGER.info("[IP自检] 已送到主世界出生点上空 {} {} {}", spawn.getX(), spawn.getY() + 40, spawn.getZ());
        }

        if (elapsed == 100) {
            ServerLevel level = (ServerLevel) player.level();
            Direction facing = player.getDirection();
            BlockPos base = player.blockPosition().relative(facing, 3);
            boolean ok = QixiaPortals.open(level, base, player);
            GuomanMod.LOGGER.info("[IP自检] 立门结果={} 维度={} base={} IP存在={}",
                    ok, level.dimension().location(), base, QixiaPortals.available());
        }
    }
}
