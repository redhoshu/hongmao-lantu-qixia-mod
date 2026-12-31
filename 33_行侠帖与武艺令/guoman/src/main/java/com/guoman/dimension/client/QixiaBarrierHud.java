package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaBarrierPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * 光幕的屏幕表现：站在未解锁的那一重环里，屏幕四边泛银蓝、边界一圈浮游光点，
 * 屏幕下方一行字说明"哪一环没开、差第几章"。
 *
 * <p>这里只画，不做判定；判定全在服务端 {@link com.guoman.dimension.volumes.qixia.QixiaBarrier}。
 * 创造模式根本收不到 inside=true 的包，所以画面与手感都不受任何影响。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaBarrierHud {

    public static final ResourceLocation LAYER =
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_barrier");

    /** 幕里那层极淡的青（ARGB）。 */
    private static final int VEIL = 0x12A9E2FF;
    /** 边晕的基色，alpha 逐段衰减。 */
    private static final int GLOW_RGB = 0xA8DEFF;
    private static final int EDGE_LINE = 0x66D8F6FF;
    private static final int TEXT = 0xFFD6F2FF;

    private static boolean inside;
    private static String text = "";

    private QixiaBarrierHud() {
    }

    public static void update(QixiaBarrierPayload payload) {
        inside = payload.inside();
        text = payload.text();
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER, QixiaBarrierHud::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (!inside || text.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();

        // 1. 全屏一层薄幕：让人一眼知道"我在幕里"，但不遮视线
        g.fill(0, 0, w, h, VEIL);

        // 2. 四边由外向内渐淡的银蓝光晕（10 段 × 4 像素）
        for (int i = 0; i < 10; i++) {
            int a = 0x30 - i * 3;
            if (a <= 0) {
                break;
            }
            int col = (a << 24) | GLOW_RGB;
            int d = i * 4;
            g.fill(0, d, w, d + 4, col);
            g.fill(0, h - d - 4, w, h - d, col);
            g.fill(d, 0, d + 4, h, col);
            g.fill(w - d - 4, 0, w - d, h, col);
        }

        // 3. 贴边一条亮线：幕墙的"实边"
        g.fill(0, 0, w, 1, EDGE_LINE);
        g.fill(0, h - 1, w, h, EDGE_LINE);
        g.fill(0, 0, 1, h, EDGE_LINE);
        g.fill(w - 1, 0, w, h, EDGE_LINE);

        // 4. 说明文字：底边往上 96 像素，避开快捷栏与纸笺
        g.drawCenteredString(mc.font, text, w / 2, h - 96, TEXT);
    }
}
