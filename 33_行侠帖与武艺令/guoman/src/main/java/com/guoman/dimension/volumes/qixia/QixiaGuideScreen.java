package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * 七侠行纪的翻页界面（v11）：摊开的一本书，左一页右一页。
 *
 * <p>不画插图，不画边框花活——纸就是纸，字就是字。翻页只认两个地方：
 * 左右半页各点一下，或者键盘 A / D。
 */
public final class QixiaGuideScreen extends AbstractContainerScreen<QixiaGuide.QixiaGuideMenu> {

    private static final int PAPER = 0xFFEDE2C8;
    private static final int PAPER_D = 0xFFD8C8A4;
    private static final int INK = 0xFF3A2C1C;
    private static final int INK_SOFT = 0xFF7C6647;
    private static final int SEAL = 0xFF9B3A2E;
    private static final int GOLD = 0xFFB08A3C;

    private static final int W = 360;
    private static final int H = 210;
    private static final int LEFT_X = 14;
    private static final int RIGHT_X = 188;
    private static final int PAGE_W = 158;
    private static final int HEAD_Y = 18;
    private static final int BODY_Y = 34;
    private static final int LINE_H = 10;

    /** 一次翻一屏，一屏两页。 */
    private int spread;

    public QixiaGuideScreen(QixiaGuide.QixiaGuideMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = W;
        this.imageHeight = H;
        this.titleLabelX = -9999;
    }

    private int spreads() {
        return (QixiaGuide.PAGES.size() + 1) / 2;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        int x = leftPos;
        int y = topPos;

        g.fill(x, y, x + W, y + H, 0xFF6E5A3E);
        g.fill(x + 2, y + 2, x + W - 2, y + H - 2, PAPER_D);
        g.fill(x + 5, y + 5, x + W - 5, y + H - 5, PAPER);
        // 中缝
        g.fill(x + W / 2 - 5, y + 5, x + W / 2 + 5, y + H - 5, PAPER_D);
        g.fill(x + W / 2 - 1, y + 8, x + W / 2 + 1, y + H - 8, 0xFFC4B28C);

        // 页角折痕
        g.fill(x + W - 18, y + 5, x + W - 5, y + 8, PAPER_D);

        // 翻页小三角：不垫色块，字本身就是箭头，浅的是翻到头了
        boolean canBack = spread > 0;
        boolean canNext = spread < spreads() - 1;
        g.drawString(font, "◀", x + 12, y + H - 18, canBack ? GOLD : 0xFFBFAE8C, false);
        g.drawString(font, "▶", x + W - 22, y + H - 18, canNext ? GOLD : 0xFFBFAE8C, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        int x = leftPos;
        int y = topPos;

        int a = spread * 2;
        int b = a + 1;
        drawPage(g, x + LEFT_X, y + HEAD_Y, a);
        if (b < QixiaGuide.PAGES.size()) {
            drawPage(g, x + RIGHT_X, y + HEAD_Y, b);
        } else {
            drawPage(g, x + RIGHT_X, y + HEAD_Y, -1);
        }

        String page = (a + 1) + " / " + QixiaGuide.PAGES.size();
        int pw = font.width(page);
        g.drawString(font, page, x + (W - pw) / 2, y + H - 15, INK_SOFT, false);
    }

    private void drawPage(GuiGraphics g, int x, int y, int index) {
        if (index < 0) {
            g.drawString(font, "（这一页空着）", x, y + 20, 0xFFB0A084, false);
            return;
        }
        QixiaGuide.Page page = QixiaGuide.PAGES.get(index);

        g.fill(x, y + 8, x + 12, y + 9, SEAL);
        g.drawString(font, page.head(), x + 16, y, INK, false);
        g.fill(x, y + 13, x + PAGE_W, y + 14, 0xFFCBB894);

        int lineY = y + 20;
        for (String line : page.lines()) {
            for (FormattedCharSequence seq : font.split(Component.literal(line), PAGE_W)) {
                if (lineY > y + 140) {
                    break;
                }
                g.drawString(font, seq, x, lineY, INK, false);
                lineY += LINE_H;
            }
            lineY += 3;
        }
        g.drawString(font, String.valueOf(index + 1), x + PAGE_W - 12, y + 148, 0xFFB0A084, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int gx = (int) mx;
        int gy = (int) my;
        int x = leftPos;
        int y = topPos;
        if (button == 0 && gy >= y + H - 26 && gy < y + H - 4) {
            if (gx < x + W / 2) {
                spread = Math.max(0, spread - 1);
                return true;
            }
            spread = Math.min(spreads() - 1, spread + 1);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // A / ← 往回，D / → 往前
        if (keyCode == 65 || keyCode == 263) {
            spread = Math.max(0, spread - 1);
            return true;
        }
        if (keyCode == 68 || keyCode == 262) {
            spread = Math.min(spreads() - 1, spread + 1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
