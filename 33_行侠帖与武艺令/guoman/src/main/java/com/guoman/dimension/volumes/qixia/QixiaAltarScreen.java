package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 行纪碑面板（v10.4）——站在台前看自己走到哪了。
 *
 * <p>版式学碑：碑首刻"行纪碑"，碑身分四栏（身份 / 章节 / 声望 / 信物心印），
 * 全部用色块与刻度，不依赖任何贴图与字体外的资源。
 */
public final class QixiaAltarScreen extends AbstractContainerScreen<QixiaAltarMenu> {

    private static final int PAPER = 0xFFEADFC4;
    private static final int PAPER_D = 0xFFD6C4A0;
    private static final int INK = 0xFF3E2E1E;
    private static final int INK_SOFT = 0xFF7A6549;
    private static final int GOLD = 0xFFC79A3A;
    private static final int GOLD_D = 0xFF8C6A22;
    private static final int SEAL = 0xFF9B3A2E;
    private static final int JADE = 0xFF6CAC92;
    private static final int EMPTY = 0xFFB7A78A;

    public QixiaAltarScreen(QixiaAltarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = QixiaAltarMenu.W;
        this.imageHeight = QixiaAltarMenu.H;
        this.titleLabelX = -9999;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        int x = leftPos;
        int y = topPos;

        g.fill(x, y, x + imageWidth, y + imageHeight, PAPER);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, PAPER_D);
        g.fill(x + 4, y + 4, x + imageWidth - 4, y + imageHeight - 4, PAPER);

        // 碑首
        g.fill(x + 4, y + 4, x + imageWidth - 4, y + 34, INK);
        g.fill(x + 4, y + 34, x + imageWidth - 4, y + 35, GOLD);
        // 碑首两角的云头
        g.fill(x + 4, y + 4, x + 12, y + 10, GOLD_D);
        g.fill(x + imageWidth - 12, y + 4, x + imageWidth - 4, y + 10, GOLD_D);

        // 朱印
        g.fill(x + 10, y + 10, x + 34, y + 30, SEAL);
        g.drawString(font, "引", x + 16, y + 14, 0xFFF3E4C4, false);

        // 身份栏
        section(g, x + 10, y + 40, 216, 44);
        // 章节刻度
        section(g, x + 10, y + 88, 216, 40);
        // 声望条
        section(g, x + 10, y + 132, 216, 44);
        // 信物 / 心印
        section(g, x + 10, y + 180, 216, 40);

        drawChapters(g, x + 18, y + 104);
        drawReputation(g, x + 18, y + 148);
        drawTokens(g, x + 18, y + 200);
        drawXinyin(g, x + 150, y + 196);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);

        int x = leftPos;
        int y = topPos;

        g.pose().pushPose();
        g.pose().scale(1.3F, 1.3F, 1F);
        g.drawString(font, "行纪碑", (int) ((x + 42) / 1.3F), (int) ((y + 12) / 1.3F), 0xFFF0D68C, false);
        g.pose().popPose();

        if (menu.hasIdentity()) {
            g.drawString(font, menu.identityCn() + " · " + menu.identityElement() + " · " + menu.swordCn(),
                    x + 18, y + 48, INK, false);
            g.drawString(font, "被动：" + menu.identityPassive(), x + 18, y + 62, INK_SOFT, false);
            g.drawString(font, "第 " + menu.chapter() + " / " + QixiaAltarMenu.CHAPTER_TOTAL + " 章",
                    x + 168, y + 48, SEAL, false);
        } else {
            g.drawString(font, "尚未认主", x + 18, y + 48, SEAL, false);
            g.drawString(font, "先择一侠", x + 18, y + 62, INK_SOFT, false);
        }

        g.drawString(font, "声望 " + menu.reputation() + " / " + menu.repMax()
                + "　第 " + menu.repLevel() + " 级", x + 18, y + 138, INK, false);
        g.drawString(font, "信物 " + menu.tokens() + " / " + QixiaAltarMenu.TOKEN_TOTAL,
                x + 18, y + 186, INK, false);
        g.drawString(font, "心印 " + menu.xinyin() + " / " + QixiaAltarMenu.XINYIN_TOTAL,
                x + 160, y + 186, INK, false);

        g.drawString(font, "山河图可走 · 七印开山门", x + 18, y + 226,
                0xFF9C8862, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        // 全部自绘
    }

    private void section(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + 1, INK);
        g.fill(x, y + h - 1, x + w, y + h, INK);
        g.fill(x, y, x + 1, y + h, INK);
        g.fill(x + w - 1, y, x + w, y + h, INK);
    }

    private void drawChapters(GuiGraphics g, int x, int y) {
        for (int i = 0; i < QixiaAltarMenu.CHAPTER_TOTAL; i++) {
            int cx = x + i * 26;
            boolean on = i < menu.chapter();
            g.fill(cx, y, cx + 20, y + 12, on ? GOLD : EMPTY);
            if (on) {
                g.fill(cx + 1, y + 1, cx + 19, y + 4, 0xFFF0D68C);
            }
        }
    }

    private void drawReputation(GuiGraphics g, int x, int y) {
        int w = 200;
        g.fill(x, y, x + w, y + 10, EMPTY);
        int fill = menu.repMax() <= 0 ? 0 : (int) ((long) w * menu.reputation() / menu.repMax());
        g.fill(x, y, x + Math.min(w, fill), y + 10, JADE);
        g.fill(x, y, x + Math.min(w, fill), y + 3, 0xFF9ED0B8);
        // 每千点一道刻度
        for (int i = 1; i < 10; i++) {
            int tx = x + w * i / 10;
            g.fill(tx, y, tx + 1, y + 10, 0xFF8F8068);
        }
    }

    private void drawTokens(GuiGraphics g, int x, int y) {
        for (int i = 0; i < QixiaAltarMenu.TOKEN_TOTAL; i++) {
            int tx = x + i * 5;
            boolean on = i < menu.tokens();
            g.fill(tx, y, tx + 3, y + 8, on ? GOLD : EMPTY);
        }
    }

    private void drawXinyin(GuiGraphics g, int x, int y) {
        for (int i = 0; i < QixiaAltarMenu.XINYIN_TOTAL; i++) {
            int tx = x + i * 10;
            boolean on = i < menu.xinyin();
            g.fill(tx, y, tx + 7, y + 8, on ? SEAL : EMPTY);
            if (on) {
                g.fill(tx + 2, y + 2, tx + 5, y + 6, 0xFFE4B090);
            }
        }
    }
}
