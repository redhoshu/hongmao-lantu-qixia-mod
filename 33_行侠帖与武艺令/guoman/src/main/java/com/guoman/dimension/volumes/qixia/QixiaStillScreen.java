package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 蒸馏塔界面（v16.29）。
 *
 * <p>版式照旧：墨线、金饰、朱印。四格从左往右——粮、曲、味，末了是器皿。
 * 中间一条进度分两段：发（暗红）、蒸（铜金）。右边一格是塔肚里攒的酒。
 */
public final class QixiaStillScreen extends AbstractContainerScreen<QixiaStillMenu> {

    private static final int PAPER = 0xFFEADFC4;
    private static final int PAPER_D = 0xFFD6C4A0;
    private static final int INK = 0xFF3E2E1E;
    private static final int INK_SOFT = 0xFF7A6549;
    private static final int GOLD = 0xFFC79A3A;
    private static final int GOLD_D = 0xFF8C6A22;
    private static final int SEAL = 0xFF9B3A2E;
    private static final int STEEL_D = 0xFF474C50;
    private static final int SLOT_BG = 0xFF9A8A6E;

    private static final int BTN_Y = 100;
    private static final int BTN_H = 18;
    private static final int[] BTN_X = {22, 118};
    private static final int[] BTN_W = {86, 86};
    private static final String[] BTN_LABEL = {"灌器", "清料"};
    private static final String[] BTN_ACTION = {"fillout", "clear"};

    private int mouseX;
    private int mouseY;

    public QixiaStillScreen(QixiaStillMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = QixiaStillMenu.W;
        this.imageHeight = QixiaStillMenu.H;
        this.titleLabelX = -9999;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        int x = leftPos;
        int y = topPos;

        g.fill(x, y, x + imageWidth, y + imageHeight, PAPER);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, PAPER_D);
        g.fill(x + 4, y + 4, x + imageWidth - 4, y + imageHeight - 4, PAPER);

        g.fill(x + 4, y + 4, x + imageWidth - 4, y + 24, INK);
        g.fill(x + 4, y + 24, x + imageWidth - 4, y + 25, GOLD);
        g.fill(x + 6, y + 6, x + 26, y + 22, SEAL);
        g.drawString(font, "塔", x + 11, y + 10, 0xFFF3E4C4, false);
        g.drawString(font, "蒸馏塔", x + 32, y + 9, 0xFFF0D68C, false);
        g.drawString(font,menu.reserve()>0?"余火 "+((menu.reserve()+19)/20)+" 秒":"持煤右键出液口",x+109,y+9,0xfff0d68c,false);

        // 塔身轮廓
        g.fill(x + 8, y + 28, x + 208, y + 29, INK);
        g.fill(x + 8, y + 92, x + 208, y + 93, INK);
        g.fill(x + 8, y + 28, x + 9, y + 93, INK);
        g.fill(x + 207, y + 28, x + 208, y + 93, INK);

        for (int i = 0; i < 4; i++) {
            slotFrame(g, x + slotX(i), y + QixiaStillMenu.ROW_Y);
        }

        // 进度：一条横槽
        int barX = x + 22;
        int barY = y + 64;
        int barW = 180;
        g.fill(barX, barY, barX + barW, barY + 8, STEEL_D);
        g.fill(barX, barY, barX + barW, barY + 1, 0xFF2E3236);
        int stage = menu.stage();
        if (stage != 0) {
            int total = Math.max(1, menu.stageTicks());
            float ratio = menu.left() / (float) total;
            int fill = Math.round(barW * (1.0F - ratio));
            if (fill > 0) {
                g.fill(barX, barY, barX + fill, barY + 8, stage == 2 ? 0xFFB98A3A : 0xFF8E3A38);
                g.fill(barX, barY, barX + fill, barY + 2,
                        stage == 2 ? 0xFFE4C070 : 0xFFB96A5E);
            }
        }

        // 两按
        for (int i = 0; i < BTN_LABEL.length; i++) {
            boolean hot = mx >= x + BTN_X[i] && mx < x + BTN_X[i] + BTN_W[i]
                    && my >= y + BTN_Y && my < y + BTN_Y + BTN_H;
            int face = hot ? 0xFFD9B45A : GOLD;
            g.fill(x + BTN_X[i], y + BTN_Y, x + BTN_X[i] + BTN_W[i], y + BTN_Y + BTN_H, face);
            g.fill(x + BTN_X[i] + 1, y + BTN_Y + 1, x + BTN_X[i] + BTN_W[i] - 1, y + BTN_Y + 3,
                    0xFFF0D68C);
            g.fill(x + BTN_X[i], y + BTN_Y + BTN_H - 1, x + BTN_X[i] + BTN_W[i],
                    y + BTN_Y + BTN_H, GOLD_D);
        }

        g.fill(x + 8, y + 113, x + imageWidth - 8, y + 114, INK);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                slotFrame(g, x + QixiaStillMenu.INV_X + col * 18,
                        y + QixiaStillMenu.INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            slotFrame(g, x + QixiaStillMenu.INV_X + col * 18, y + QixiaStillMenu.HOTBAR_Y);
        }
    }

    private int slotX(int i) {
        return switch (i) {
            case 0 -> QixiaStillMenu.GRAIN_X;
            case 1 -> QixiaStillMenu.QU_X;
            case 2 -> QixiaStillMenu.FLAVOR_X;
            default -> QixiaStillMenu.OUT_X;
        };
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        this.mouseX = mx;
        this.mouseY = my;
        super.render(g, mx, my, partialTick);

        int x = leftPos;
        int y = topPos;

        g.drawString(font, "粮", x + QixiaStillMenu.GRAIN_X + 4, y + QixiaStillMenu.ROW_Y - 10, INK_SOFT, false);
        g.drawString(font, "曲", x + QixiaStillMenu.QU_X + 4, y + QixiaStillMenu.ROW_Y - 10, INK_SOFT, false);
        g.drawString(font, "味", x + QixiaStillMenu.FLAVOR_X + 4, y + QixiaStillMenu.ROW_Y - 10, INK_SOFT, false);
        g.drawString(font, "器", x + QixiaStillMenu.OUT_X + 4, y + QixiaStillMenu.ROW_Y - 10, SEAL, false);

        // 状态：一句话，只报现在
        String state;
        if (menu.fault() != 0) {
            state = switch (menu.fault()) {
                case 2 -> "缺高炉";
                case 3 -> "甑堵了";
                default -> "缺泥砖";
            };
        } else if(menu.blocked()) {
            state="请先排空出液口";
        } else if (!menu.lit()) {
            state=menu.stage()==0?"持煤添火":"缺火 · 进度保留";
        } else if (menu.stage() == 1) {
            state = "发 · " + (menu.left() / 20) + " 秒";
        } else if (menu.stage() == 2) {
            state = "蒸 · " + (menu.left() / 20) + " 秒";

        } else {
            state = "待料";
        }
        g.drawString(font, state, x + 22, y + 74, menu.fault() != 0 ? SEAL : INK, false);

        String wine = menu.wineName();
        g.drawString(font, wine.isEmpty() ? "—" : wine, x + 120, y + 74,
                wine.isEmpty() ? INK_SOFT : SEAL, false);
        g.drawString(font, menu.outAmount() + " / " + menu.outCapacity() + " mB", x + 22, y + 86, INK_SOFT, false);
        g.drawString(font, menu.lit() ? "火 · 旺" : "火 · 灭", x + 150, y + 86,
                menu.lit() ? 0xFFB5432A : INK_SOFT, false);

        // 塔肚里的酒面：右下角一小条
        int gaugeH = 26;
        int gx = x + 212;
        int gy = y + 34;
        g.fill(gx, gy, gx + 8, gy + gaugeH, 0xFF2E2A24);
        int cap = Math.max(1, menu.outCapacity());
        int h = Math.round(gaugeH * (menu.outAmount() / (float) cap));
        if (h > 0) {
            g.fill(gx, gy + gaugeH - h, gx + 8, gy + gaugeH, menu.wineColor());
        }

        for (int i = 0; i < BTN_LABEL.length; i++) {
            int w = font.width(BTN_LABEL[i]);
            g.drawString(font, BTN_LABEL[i], x + BTN_X[i] + (BTN_W[i] - w) / 2, y + BTN_Y + 5,
                    0xFF2A2014, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        // 格子自己会说话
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
