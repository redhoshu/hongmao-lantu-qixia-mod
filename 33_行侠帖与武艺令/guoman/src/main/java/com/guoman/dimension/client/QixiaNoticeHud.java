package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaNoticePayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 纸笺通知条：屏幕左上角一叠宣纸，写字、飘一下、散掉。
 *
 * <p>为什么在左上：右上归原版成就与配方书，左下是聊天栏与快捷栏，正上方是 bossbar。
 * 左上角只有 F3 调试信息，正常玩法里空着。
 *
 * <p>三条规则：
 * <ol>
 *   <li>只飘不记——不进聊天历史，玩家不会被三十行"你投了一份料"淹没；</li>
 *   <li>同一句话合并——连敲三锤都是"锻打中"，只把旧的那条重新点亮，不叠三张；</li>
 *   <li>最多六张——超了丢最旧的，保证屏幕不被纸笺糊死。</li>
 * </ol>
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaNoticeHud {

    public static final ResourceLocation LAYER =
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_notice");

    private static final int PAPER = 0xFFF2E8D2;
    private static final int PAPER_EDGE = 0xFFB99F72;
    private static final int MAX_NOTES = 2;
    private static final int LIFE = 92;        // 4.6 秒
    private static final int FADE_IN = 8;
    private static final int FADE_OUT = 16;
    private static final int MARGIN_X = 8;
    private static final int MARGIN_Y = 8;
    private static final int MAX_WIDTH = 226;
    private static final int LINE_H = 10;

    private static final List<Note> NOTES = new ArrayList<>();

    private QixiaNoticeHud() {
    }

    private record Note(String text, int color, int age) {
    }

    /** 收到一条：同文合并、超限丢旧。 */
    public static void accept(QixiaNoticePayload payload) {
        String text = payload.text();
        for (int i = 0; i < NOTES.size(); i++) {
            if (NOTES.get(i).text().equals(text)) {
                NOTES.set(i, new Note(text, payload.color(), 0));
                return;
            }
        }
        NOTES.add(new Note(text, payload.color(), 0));
        while (NOTES.size() > MAX_NOTES) {
            NOTES.remove(0);
        }
    }

    /** 自检用：直接塞一条，不经过网络。 */
    public static void demo(String text, int color) {
        accept(new QixiaNoticePayload(text, color));
    }

    public static void clear() {
        NOTES.clear();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (NOTES.isEmpty()) {
            return;
        }
        NOTES.removeIf(note -> note.age() >= LIFE);
        for (int i = 0; i < NOTES.size(); i++) {
            Note note = NOTES.get(i);
            NOTES.set(i, new Note(note.text(), note.color(), note.age() + 1));
        }
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER, QixiaNoticeHud::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen!=null || NOTES.isEmpty()) {
            return;
        }

        int y = MARGIN_Y;
        int available=JournalClient.tracking()?g.guiWidth()-JournalClient.width(g.guiWidth())-40:MAX_WIDTH;
        int maxWidth=Math.min(MAX_WIDTH,Math.max(78,available));
        for (Note note : NOTES) {
            float alpha = opacity(note.age());
            if (alpha <= 0.01F) {
                continue;
            }
            List<String> lines = wrap(mc, note.text(), maxWidth);
            int width = 0;
            for (String line : lines) {
                width = Math.max(width, mc.font.width(line));
            }
            width = Math.min(maxWidth, width) + 12;
            int height = lines.size() * LINE_H + 6;

            int base = note.color() & 0xFFFFFF;
            int paper = withAlpha(0xF2E8D2, alpha);
            int edge = withAlpha(base, alpha);
            // 纸 + 左侧色条 + 上下描边
            g.fill(MARGIN_X, y, MARGIN_X + width, y + height, paper);
            g.fill(MARGIN_X, y, MARGIN_X + 3, y + height, edge);
            g.fill(MARGIN_X + 3, y, MARGIN_X + width, y + 1, withAlpha(0xB99F72, alpha));
            g.fill(MARGIN_X + 3, y + height - 1, MARGIN_X + width, y + height, withAlpha(0xB99F72, alpha));

            int textColor = withAlpha(0x183E3D, alpha);
            int ty = y + 3;
            for (String line : lines) {
                g.drawString(mc.font, line, MARGIN_X + 7, ty, textColor, false);
                ty += LINE_H;
            }
            y += height + 4;
            if (y > g.guiHeight() - 20) {
                break;
            }
        }
    }

    private static float opacity(int age) {
        if (age < FADE_IN) {
            return age / (float) FADE_IN;
        }
        if (age > LIFE - FADE_OUT) {
            return Math.max(0F, (LIFE - age) / (float) FADE_OUT);
        }
        return 1F;
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = (int) (255 * Math.max(0F, Math.min(1F, alpha)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    /** 按像素宽度断行：中文一字宽，英文按字宽，最多三行，再多就截。 */
    private static List<String> wrap(Minecraft mc, String text, int maxWidth) {
        List<String> lines = new ArrayList<>(3);
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            current.append(c);
            if (mc.font.width(current.toString()) > maxWidth - 12) {
                current.deleteCharAt(current.length() - 1);
                lines.add(current.toString());
                if (lines.size() >= 3) {
                    return lines;
                }
                current = new StringBuilder();
                current.append(c);
            }
        }
        if (!current.isEmpty() && lines.size() < 3) {
            lines.add(current.toString());
        }
        return lines;
    }
}
