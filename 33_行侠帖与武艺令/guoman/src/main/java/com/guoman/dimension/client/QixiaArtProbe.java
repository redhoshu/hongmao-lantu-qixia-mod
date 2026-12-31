package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * 剑法特效自检的客户端半身（{@code GUOMAN_ART_PROBE=1}）。
 *
 * <p>服务端每 30 tick 放一门，这里在第 12–14 tick 截一张——正好是粒子上来、还没散掉的那一刻。
 * 七张图对应七门剑法，最后自动退出。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaArtProbe {

    private static int ticks = -1;
    /** 待截图数量：在渲染线程的 AFTER_LEVEL 阶段真正抓帧，才能带上第一人称的手。 */
    private static int pendingGrab;
    private static String pendingTag = "";

    private QixiaArtProbe() {
    }

    @SubscribeEvent
    public static void onStage(net.neoforged.neoforge.client.event.RenderLevelStageEvent event) {
        if (pendingGrab <= 0
                || event.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        pendingGrab--;
        Minecraft mc = Minecraft.getInstance();
        String tag = pendingTag;
        Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg ->
                GuomanMod.LOGGER.info("[七侠] 截图 {} {}", tag, msg.getString()));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_ART_PROBE"))) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            ticks = -1;
            return;
        }
        ticks++;
        // 挥剑动作在第三人称才看得见，进世界第 30 tick 切到背后视角
        if (ticks == 30) {
            mc.options.setCameraType("1".equals(System.getenv("GUOMAN_FP_PROBE"))
                    ? net.minecraft.client.CameraType.FIRST_PERSON
                    : net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        }
        // 服务端 WARMUP=40 之后每 30 tick 一门；截图窗口 = 每门第 41 + 30k + 12 tick
        int phase = (ticks - 40) % 30;
        if (ticks > 40 && phase == 6) {
            int index = (ticks - 40) / 30;
            // 截前清一次聊天栏：前面章节/自检的提示会把整屏糊住
            mc.gui.getChat().clearMessages(true);
            grab("剑法特效#" + (index + 1));
        }
        if (ticks > 40 && phase == 10) {
            int index = (ticks - 40) / 30;
            grab("挥剑动作#" + (index + 1));
        }
        if (ticks > 40 && phase == 5) {
            mc.gui.getChat().clearMessages(true);
        }
        if (ticks > 40 + 30 * 7 + 30) {
            GuomanMod.LOGGER.info("[七侠] 剑法特效自检收工");
            mc.stop();
        }
    }

    private static void grab(String tag) {
        pendingTag = tag;
        pendingGrab++;
    }
}




