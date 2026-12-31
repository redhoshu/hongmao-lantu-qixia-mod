package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 酒缸界面（v16.29）。
 *
 * <p>左边一条竖槽就是缸里的酒面，画成酒色；右边一格放碗或瓶，三个按子：灌、倾、开坛。
 * 只报状态，不写劝告——怎么用写在书里。
 */
public final class QixiaBrewScreen extends AbstractContainerScreen<QixiaBrewMenu> {

    private static final int PAPER = 0xFFEADFC4;
    private static final int PAPER_D = 0xFFD6C4A0;
    private static final int INK = 0xFF3E2E1E;
    private static final int INK_SOFT = 0xFF7A6549;
    private static final int GOLD = 0xFFC79A3A;
    private static final int GOLD_D = 0xFF8C6A22;
    private static final int SEAL = 0xFF9B3A2E;
    private static final int SLOT_BG = 0xFF9A8A6E;

    private static final int BTN_Y = 86;
    private static final int BTN_H = 20;
    private static final int[] BTN_X = {112, 160, 208};
    private static final int[] BTN_W = {44, 44, 32};
    private static final String[] BTN_LABEL = {"灌", "倾", "开坛"};
    private static final String[] BTN_ACTION = {"fill", "pour", "open"};

    private static final int GAUGE_X = 24;
    private static final int GAUGE_Y = 34;
    private static final int GAUGE_W = 24;
    private static final int GAUGE_H = 70;

    private int mouseX;
    private int mouseY;

    public QixiaBrewScreen(QixiaBrewMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = QixiaBrewMenu.W;
        this.imageHeight = QixiaBrewMenu.H;
        this.titleLabelX = -9999;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        int x = leftPos;
        int y = topPos;

        g.fill(x, y, x + imageWidth, y + imageHeight, PAPER);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, PAPER_D);
        g.fill(x + 4, y + 4, x + imageWidth - 4, y + imageHeight - 4, PAPER);

        // 标题条
        g.fill(x + 4, y + 4, x + imageWidth - 4, y + 24, INK);
        g.fill(x + 4, y + 24, x + imageWidth - 4, y + 25, GOLD);
        g.fill(x + 6, y + 6, x + 26, y + 22, SEAL);
        g.drawString(font, "酒", x + 11, y + 10, 0xFFF3E4C4, false);
        g.drawString(font, menu.tier().cn(), x + 32, y + 9, 0xFFF0D68C, false);

        // 陈到哪一步：条子右头，一眼看得见
        String aged = menu.amount() <= 0 ? "空"
                : menu.refined() ? "已精酿"
                : menu.open() ? "开坛 · 停陈" : "余 " + ((menu.ageLeft()+19)/20) + " 秒";
        g.drawString(font, aged, x + imageWidth - 10 - font.width(aged), y + 9,
                menu.refined() ? 0xFFE8C878 : 0xFF8C7C60, false);

        // 酒面：竖槽里从底下往上长
        g.fill(x + GAUGE_X - 1, y + GAUGE_Y - 1, x + GAUGE_X + GAUGE_W + 1,
                y + GAUGE_Y + GAUGE_H + 1, INK);
        g.fill(x + GAUGE_X, y + GAUGE_Y, x + GAUGE_X + GAUGE_W, y + GAUGE_Y + GAUGE_H, 0xFF2E2A24);
        int amount = menu.amount();
        int cap = Math.max(1, menu.capacity());
        int h = Math.round(GAUGE_H * (amount / (float) cap));
        if (h > 0) {
            int color = menu.wineColor();
            g.fill(x + GAUGE_X, y + GAUGE_Y + GAUGE_H - h, x + GAUGE_X + GAUGE_W,
                    y + GAUGE_Y + GAUGE_H, color);
            g.fill(x + GAUGE_X, y + GAUGE_Y + GAUGE_H - h, x + GAUGE_X + GAUGE_W,
                    y + GAUGE_Y + GAUGE_H - h + 2, 0x80FFFFFF);
        }

        // 器皿格
        slotFrame(g, x + QixiaBrewMenu.VESSEL_X, y + QixiaBrewMenu.ROW_Y);

        // 按钮
        for (int i = 0; i < BTN_LABEL.length; i++) {
            boolean hot = mx >= x + BTN_X[i] && mx < x + BTN_X[i] + BTN_W[i]
                    && my >= y + BTN_Y && my < y + BTN_Y + BTN_H;
            boolean primary = i == 0;
            int face = primary ? (hot ? 0xFFB0492F : SEAL) : (hot ? 0xFFD9B45A : GOLD);
            g.fill(x + BTN_X[i], y + BTN_Y, x + BTN_X[i] + BTN_W[i], y + BTN_Y + BTN_H, face);
            g.fill(x + BTN_X[i] + 1, y + BTN_Y + 1, x + BTN_X[i] + BTN_W[i] - 1, y + BTN_Y + 3,
                    primary ? 0xFFD06A4C : 0xFFF0D68C);
            g.fill(x + BTN_X[i], y + BTN_Y + BTN_H - 1, x + BTN_X[i] + BTN_W[i],
                    y + BTN_Y + BTN_H, primary ? 0xFF6E2419 : GOLD_D);
        }

        // 背包底框
        g.fill(x + 8, y + 113, x + imageWidth - 8, y + 114, INK);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                slotFrame(g, x + QixiaBrewMenu.INV_X + col * 18,
                        y + QixiaBrewMenu.INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            slotFrame(g, x + QixiaBrewMenu.INV_X + col * 18, y + QixiaBrewMenu.HOTBAR_Y);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        this.mouseX = mx;
        this.mouseY = my;
        super.render(g, mx, my, partialTick);

        int x = leftPos;
        int y = topPos;
        int amount = menu.amount();
        String wine = menu.wineName();

        g.drawString(font, "器", x + QixiaBrewMenu.VESSEL_X + 4,
                y + QixiaBrewMenu.ROW_Y - 10, INK_SOFT, false);
        g.drawString(font, wine.isEmpty() ? "空" : wine, x + 140, y + 42, wine.isEmpty() ? INK_SOFT : SEAL, false);
        g.drawString(font, amount + " / " + menu.capacity() + " mB", x + 140, y + 54, INK, false);
        g.drawString(font, "≈ " + (amount / QixiaWineFluids.BOWL_MB) + " 碗 / "
                + (amount / QixiaWineFluids.BOTTLE_MB) + " 瓶", x + 140, y + 66, INK_SOFT, false);
        g.drawString(font, menu.open() ? "开坛" : "封坛", x + 140, y + 78,
                menu.open() ? 0xFF9B3A2E : INK_SOFT, false);

        for (int i = 0; i < BTN_LABEL.length; i++) {
            String label = i == 2 && menu.open() ? "合坛" : BTN_LABEL[i];
            int w = font.width(label);
            g.drawString(font, label, x + BTN_X[i] + (BTN_W[i] - w) / 2, y + BTN_Y + 6,
                    0xFF2A2014, false);
        }
        // 按钮上的量：这一按会动多少
        g.drawString(font, "500", x + 112, y + 108, INK_SOFT, false);
        g.drawString(font, "750", x + 160, y + 108, INK_SOFT, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        // 不写"背包"：格子自己会说话
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (int i = 0; i < BTN_ACTION.length; i++) {
                if (isOver(BTN_X[i], BTN_Y, BTN_W[i], BTN_H)) {
                    PacketDistributor.sendToServer(new QixiaStationActionPayload(BTN_ACTION[i]));
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private boolean isOver(int x, int y, int w, int h) {
        int gx = (int) (mouseX - leftPos);
        int gy = (int) (mouseY - topPos);
        return gx >= x && gx < x + w && gy >= y && gy < y + h;
    }

    private void slotFrame(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, INK);
        g.fill(x, y, x + 16, y + 16, SLOT_BG);
        g.fill(x, y, x + 16, y + 1, 0xFFB6A57F);
    }
}
