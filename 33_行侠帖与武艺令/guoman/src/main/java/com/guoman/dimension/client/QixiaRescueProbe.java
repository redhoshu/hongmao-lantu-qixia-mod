package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * 倒地救援自检的客户端半身（{@code GUOMAN_RESCUE_PROBE=1}）。
 *
 * <p>截五个时间点：倒地当刻、侠士接近、被拉起、拉起之后。
 * 时间轴对着 {@link com.guoman.dimension.volumes.qixia.npc.QixiaRescueProbeServer} 的 WARMUP=40。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaRescueProbe {

    private static final int[] SHOTS = {96, 110, 128, 155, 200};
    private static int ticks = -1;

    private QixiaRescueProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_RESCUE_PROBE"))) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            ticks = -1;
            return;
        }
        ticks++;
        if (ticks == 20) {
            mc.options.entityShadows().set(false);
        }
        for (int shot : SHOTS) {
            if (ticks == shot) {
                Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg ->
                        GuomanMod.LOGGER.info("[救援自检] 截图 t+{} {}", shot, msg.getString()));
            }
        }
        if (ticks >= 230) {
            GuomanMod.LOGGER.info("[救援自检] 客户端收工");
            mc.stop();
        }
    }
}



