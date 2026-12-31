package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaAtlasMenu;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * 山河图的界面自检（只在 {@code GUOMAN_ATLAS_PROBE=1} 时动作）。
 *
 * <p>配合 {@code -PquickPlay=probe} 直接进测试存档：等服务端把图塞到手上 → 按原版右键路径发包
 * → 确认书页真的开了 → 截一张图 → 自己退出。全程不点鼠标，但走的是和玩家完全一样的那条链。
 *
 * <p>正式游玩时它在第一个 tick 就返回，不产生任何行为。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaAtlasProbe {

    private static int ticks = -1;
    private static int phase = 0;

    private QixiaAtlasProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_ATLAS_PROBE"))) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameMode == null) {
            ticks = -1;
            phase = 0;
            return;
        }
        ticks++;

        if (phase == 0) {
            if (mc.player.getMainHandItem().is(QixiaItems.MAP.get())) {
                phase = 1;
                ticks = 0;
                GuomanMod.LOGGER.info("[七侠] 山河图自检：图已到手");
            }
        } else if (phase == 1) {
            if (ticks == 20) {
                var result = mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                GuomanMod.LOGGER.info("[七侠] 山河图自检：右键={}", result);
            } else if (ticks == 50) {
                boolean opened = mc.screen instanceof QixiaAtlasScreen;
                int n = opened ? ((QixiaAtlasScreen) mc.screen).atlas().entries().size() : -1;
                GuomanMod.LOGGER.info("[七侠] 山河图自检：界面={} 地标={}", opened ? "已开" : "未开", n);
                Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg ->
                        GuomanMod.LOGGER.info("[七侠] 山河图自检：截图 {}", msg.getString()));
                phase = 2;
                ticks = 0;
            }
        } else if (phase == 2) {
            if (ticks == 50) {
                GuomanMod.LOGGER.info("[七侠] 山河图自检：收工");
                mc.stop();
            }
        }
    }
}
