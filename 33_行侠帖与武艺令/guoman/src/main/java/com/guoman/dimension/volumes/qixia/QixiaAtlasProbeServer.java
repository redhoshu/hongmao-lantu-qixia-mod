package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 自检的服务端半身：山河图（{@code GUOMAN_ATLAS_PROBE=1}）与同心镜（{@code GUOMAN_MIRROR_PROBE=1}）。
 *
 * <p>验收要把"拿着物件右键"整条链路跑一遍，但测试存档没开作弊、命令发不出物品，
 * 客户端手里永远是空气。所以由服务端在玩家第一次 tick 时直接把物件塞到主手，
 * 客户端那边再按原版右键路径发包。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaAtlasProbeServer {

    private static final Set<UUID> GIVEN = new HashSet<>();

    private QixiaAtlasProbeServer() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        boolean atlas = "1".equals(System.getenv("GUOMAN_ATLAS_PROBE"));
        boolean mirror = "1".equals(System.getenv("GUOMAN_MIRROR_PROBE"));
        if (!atlas && !mirror) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !GIVEN.add(player.getUUID())) {
            return;
        }
        if (mirror) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(QixiaItems.MIRROR.get()));
            QixiaNotice.push(player, Component.literal("[自检] 七侠同心镜已放到手上，请右键"));
            GuomanMod.LOGGER.info("[七侠] 同心镜自检：服务端已发镜给 {}", player.getGameProfile().getName());
            return;
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(QixiaItems.MAP.get()));
        QixiaNotice.push(player, Component.literal("[自检] 山河图已放到手上，请右键"));
        GuomanMod.LOGGER.info("[七侠] 山河图自检：服务端已发图给 {}", player.getGameProfile().getName());
    }
}
