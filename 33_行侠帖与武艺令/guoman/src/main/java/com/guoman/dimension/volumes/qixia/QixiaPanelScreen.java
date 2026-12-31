package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 通用纸界面（v10.5）：一张宣纸，标题条 + 一列"左标签右值" + 底下按钮。
 *
 * <p>按钮只有两种颜色：金=可办，朱=要紧事（请战/开刃那种），灰=办不成。
 * 办不成也画出来但不给点——玩家能看见"差多少"，比一句"声望不够"清楚。
 */
public final class QixiaPanelScreen extends AbstractContainerScreen<QixiaPanelMenu> {

    private static final int PAPER = 0xFFEADFC4;
    private static final int PAPER_D = 0xFFD6C4A0;
    private static final int INK = 0xFF3E2E1E;
    private static final int INK_SOFT = 0xFF7A6549;
    private static final int GOLD = 0xFFC79A3A;
    private static final int GOLD_D = 0xFF8C6A22;
    private static final int SEAL = 0xFF9B3A2E;
    private static final int DISABLED = 0xFF8A7B62;

    private static final int PAD = 12;
    private static final int ROW_H = 14;
    private static final int BTN_H = 20;
    private static final int BTN_GAP = 6;

    private static final QixiaPanelData DATA_FALLBACK = QixiaPanelData.demo();

    private int mouseX;
    private int mouseY;

    public QixiaPanelScreen(QixiaPanelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        QixiaPanelData data = menu.data() == null ? DATA_FALLBACK : menu.data();
        this.imageWidth = QixiaPanelData.W;
        this.imageHeight = data.height();
        this.titleLabelX = -9999;
    }

    private QixiaPanelData data() {
        return menu.data() == null ? DATA_FALLBACK : menu.data();
    }

    private int rowsTop() {
        QixiaPanelData data = data();
        int y = PAD + 26 + 4;
        if (data.subtitle() != null && !data.subtitle().isEmpty()) {
            y += 14;
        }
        return y + 6;
    }

    private int buttonsTop() {
        return rowsTop() + data().rows().size() * ROW_H + 10;
    }

    private int colWidth() {
        int cols = data().columns();
        return (imageWidth - PAD * 2 - BTN_GAP * (cols - 1)) / cols;
    }

    private int btnX(int index) {
        return leftPos + PAD + (index % data().columns()) * (colWidth() + BTN_GAP);
    }

    private int btnY(int index) {
        return topPos + buttonsTop() + (index / data().columns()) * (BTN_H + BTN_GAP);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        int x = leftPos;
        int y = topPos;

        g.fill(x, y, x + imageWidth, y + imageHeight, PAPER);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, PAPER_D);
        g.fill(x + 4, y + 4, x + imageWidth - 4, y + imageHeight - 4, PAPER);

        // 标题条
        g.fill(x + 4, y + 4, x + imageWidth - 4, y + PAD + 26, INK);
        g.fill(x + 4, y + PAD + 26, x + imageWidth - 4, y + PAD + 27, GOLD);
        g.fill(x + 10, y + 8, x + 30, y + 28, SEAL);

        // 分栏线
        g.fill(x + 8, y + rowsTop() - 6, x + imageWidth - 8, y + rowsTop() - 5, 0xFFC8B893);

        // 按钮
        QixiaPanelData data = data();
        for (int i = 0; i < data.buttons().size(); i++) {
            QixiaPanelData.Btn btn = data.buttons().get(i);
            boolean hot = isOverBtn(i);
            int face;
            if (!btn.enabled()) {
                face = DISABLED;
            } else {
                face = btn.action().startsWith("duel") || btn.action().startsWith("art")
                        ? (hot ? 0xFFB0492F : SEAL)
                        : (hot ? 0xFFD9B45A : GOLD);
            }
            g.fill(btnX(i), btnY(i), btnX(i) + colWidth(), btnY(i) + BTN_H, face);
            g.fill(btnX(i) + 1, btnY(i) + 1, btnX(i) + colWidth() - 1, btnY(i) + 3,
                    btn.enabled() ? 0xFFF0D68C : 0xFFB3A489);
            g.fill(btnX(i), btnY(i) + BTN_H - 1, btnX(i) + colWidth(), btnY(i) + BTN_H, GOLD_D);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        this.mouseX = mx;
        this.mouseY = my;
        super.render(g, mx, my, partialTick);

        int x = leftPos;
        int y = topPos;
        QixiaPanelData data = data();

        g.pose().pushPose();
        g.pose().scale(1.25F, 1.25F, 1F);
        g.drawString(font, data.title(), (int) ((x + 36) / 1.25F), (int) ((y + 11) / 1.25F),
                0xFFF0D68C, false);
        g.pose().popPose();

        if (data.subtitle() != null && !data.subtitle().isEmpty()) {
            g.drawString(font, data.subtitle(), x + PAD, y + PAD + 30, INK_SOFT, false);
        }

        int rowY = y + rowsTop();
        for (QixiaPanelData.Row row : data.rows()) {
            g.drawString(font, row.label(), x + PAD, rowY, INK, false);
            int w = font.width(row.value());
            g.drawString(font, row.value(), x + imageWidth - PAD - w, rowY, row.color(), false);
            rowY += ROW_H;
        }

        for (int i = 0; i < data.buttons().size(); i++) {
            QixiaPanelData.Btn btn = data.buttons().get(i);
            int w = font.width(btn.label());
            g.drawString(font, btn.label(),
                    btnX(i) + (colWidth() - w) / 2, btnY(i) + 6,
                    btn.enabled() ? 0xFF2A2014 : 0xFFE8DCC4, false);
        }

        String footer = data.footerText() == null || data.footerText().isEmpty()
                ? "Esc 合上" : data.footerText();
        int avail = imageWidth - PAD * 2;
        float fs = 1.0F;
        int fw = font.width(footer);
        if (fw > avail) {
            fs = Math.max(0.7F, (float) avail / fw);
        }
        if (fs < 0.999F) {
            g.pose().pushPose();
            g.pose().translate(x + PAD, y + imageHeight - 14, 0F);
            g.pose().scale(fs, fs, 1F);
            g.drawString(font, footer, 0, 0, 0xFF9C8862, false);
            g.pose().popPose();
        } else {
            g.drawString(font, footer, x + PAD, y + imageHeight - 14, 0xFF9C8862, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        // 全自绘
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            QixiaPanelData data = data();
            for (int i = 0; i < data.buttons().size(); i++) {
                QixiaPanelData.Btn btn = data.buttons().get(i);
                if (btn.enabled() && isOverBtn(i)) {
                    if ("close".equals(btn.action())) {
                        onClose();
                        return true;
                    }
                    PacketDistributor.sendToServer(new QixiaPanelActionPayload(btn.action()));
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private boolean isOverBtn(int index) {
        int gx = mouseX - btnX(index);
        int gy = mouseY - btnY(index);
        return gx >= 0 && gx < colWidth() && gy >= 0 && gy < BTN_H;
    }
}
