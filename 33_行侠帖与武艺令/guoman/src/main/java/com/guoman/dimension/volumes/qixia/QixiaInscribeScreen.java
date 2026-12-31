package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;

/**
 * 铭剑台界面（v11）：左边剑，右边石，右边一栏是剑脊上已经有的字。
 *
 * <p>刻铭这件事没有进度条可言——一按下去字就在那儿了。所以界面把力气都花在"看清"：
 * 五道槽位画满，空槽是虚框，石头能刻几级直接写成"Ⅰ Ⅱ Ⅲ"。
 */
public final class QixiaInscribeScreen extends AbstractContainerScreen<QixiaInscribeMenu> {

    private static final int PAPER = 0xFFEADFC4;
    private static final int PAPER_D = 0xFFD6C4A0;
    private static final int INK = 0xFF3E2E1E;
    private static final int INK_SOFT = 0xFF7A6549;
    private static final int GOLD = 0xFFC79A3A;
    private static final int GOLD_D = 0xFF8C6A22;
    private static final int SEAL = 0xFF9B3A2E;
    private static final int SLOT_BG = 0xFF9A8A6E;
    private static final int EMPTY_SLOT = 0xFFB6A57F;

    private static final int BTN_Y = 88;
    private static final int BTN_H = 22;
    private static final int[] BTN_X = {12, 92, 172};
    private static final int[] BTN_W = {72, 64, 64};
    private static final String[] BTN_LABEL = {"刻铭", "磨平", "清台"};
    private static final String[] BTN_ACTION = {"engrave", "erase", "clear"};

    private int mouseX;
    private int mouseY;

    public QixiaInscribeScreen(QixiaInscribeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = QixiaInscribeMenu.W;
        this.imageHeight = QixiaInscribeMenu.H;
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
        g.drawString(font, "铭", x + 11, y + 10, 0xFFF3E4C4, false);

        // 台面：一块青石
        g.fill(x + 8, y + 30, x + imageWidth - 8, y + 31, INK);
        g.fill(x + 8, y + 82, x + imageWidth - 8, y + 83, INK);

        slotFrame(g, x + QixiaInscribeMenu.SWORD_X, y + QixiaInscribeMenu.ROW_Y);
        slotFrame(g, x + QixiaInscribeMenu.STONE_X, y + QixiaInscribeMenu.ROW_Y);

        // 剑与石之间点了两滴墨：落笔的意思，不画实物
        g.fill(x + 76, y + 42, x + 82, y + 43, INK_SOFT);
        g.fill(x + 78, y + 45, x + 80, y + 47, INK_SOFT);

        // 剑脊五道：行首一个小方点，别画横线——线会从字腰穿过去
        for (int i = 0; i < QixiaInscribes.MAX_MARKS; i++) {
            int ry = y + 33 + i * 11;
            g.fill(x + 154, ry + 3, x + 156, ry + 5, EMPTY_SLOT);
        }

        // 三按钮
        for (int i = 0; i < 3; i++) {
            boolean hot = mx >= x + BTN_X[i] && mx < x + BTN_X[i] + BTN_W[i]
                    && my >= y + BTN_Y && my < y + BTN_Y + BTN_H;
            int face = i == 0 ? (hot ? 0xFFB0492F : SEAL) : (hot ? 0xFFD9B45A : GOLD);
            g.fill(x + BTN_X[i], y + BTN_Y, x + BTN_X[i] + BTN_W[i], y + BTN_Y + BTN_H, face);
            g.fill(x + BTN_X[i] + 1, y + BTN_Y + 1, x + BTN_X[i] + BTN_W[i] - 1, y + BTN_Y + 3,
                    i == 0 ? 0xFFD06A4C : 0xFFF0D68C);
            g.fill(x + BTN_X[i], y + BTN_Y + BTN_H - 1, x + BTN_X[i] + BTN_W[i], y + BTN_Y + BTN_H,
                    i == 0 ? 0xFF6E2419 : GOLD_D);
        }

        g.fill(x + 8, y + 113, x + imageWidth - 8, y + 114, INK);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                slotFrame(g, x + QixiaInscribeMenu.INV_X + col * 18,
                        y + QixiaInscribeMenu.INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            slotFrame(g, x + QixiaInscribeMenu.INV_X + col * 18, y + QixiaInscribeMenu.HOTBAR_Y);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        this.mouseX = mx;
        this.mouseY = my;
        super.render(g, mx, my, partialTick);

        int x = leftPos;
        int y = topPos;

        g.pose().pushPose();
        g.pose().scale(1.3F, 1.3F, 1F);
        g.drawString(font, "铭剑台", (int) ((x + 32) / 1.3F), (int) ((y + 8) / 1.3F), 0xFFF0D68C, false);
        g.pose().popPose();

        ItemStack sword = menu.sword();
        ItemStack stone = menu.stone();
        boolean forged = QixiaForgedSword.isForged(sword);
        QixiaInscribes.Mark mark = QixiaInscribes.stoneOf(stone);
        Map<String, Integer> marks = QixiaInscribes.marksOf(sword);

        String sub;
        if (!forged) {
            sub = "";
        } else if (mark == null) {
            sub = "";
        } else {
            sub = mark.cn() + " ×" + stone.getCount();
        }
        if (!sub.isEmpty()) {
            g.drawString(font, sub, x + 140, y + 10, 0xFFE4CFA0, false);
        }

        g.drawString(font, "剑", x + QixiaInscribeMenu.SWORD_X + 4,
                y + QixiaInscribeMenu.ROW_Y - 10, INK_SOFT, false);
        g.drawString(font, "石", x + QixiaInscribeMenu.STONE_X + 4,
                y + QixiaInscribeMenu.ROW_Y - 10, INK_SOFT, false);

        // 剑脊上已刻的字
        int i = 0;
        if (marks.isEmpty()) {
            g.drawString(font, forged ? "剑脊干净，没有字" : "还没有剑", x + 160, y + 33, 0xFF9C8862, false);
        } else {
            for (Map.Entry<String, Integer> entry : marks.entrySet()) {
                QixiaInscribes.Mark m = QixiaInscribes.byId(entry.getKey());
                if (m == null) {
                    continue;
                }
                g.drawString(font, m.cn() + " " + QixiaInscribes.roman(entry.getValue()),
                        x + 160, y + 33 + i * 11, m.color().getColor() == null
                                ? INK : 0xFF000000 | m.color().getColor(), false);
                i++;
            }
        }

        // 石能到几级
        if (!forged) {
            g.drawString(font, "放一把自己锻的剑", x + 12, y + 62, 0xFF9C8862, false);
        } else if (mark == null) {
            g.drawString(font, "放刻石", x + 12, y + 62, 0xFF9C8862, false);
        } else {
            if (!QixiaInscribes.fits(sword, mark)) {
                g.drawString(font, "此铭只刻于 " + mark.swordText(), x + 12, y + 62, 0xFFC05038, false);
            } else {
                int stones = Math.min(3, stone.getCount());
                int have = marks.getOrDefault(mark.id(), 0);
                int target = Math.min(3, have + stones);
                g.drawString(font, "刻成 " + QixiaInscribes.roman(target) + "：" + mark.levelText(target),
                        x + 12, y + 62, INK, false);
            }
        }
        g.drawString(font, "磨平不退石", x + 12, y + 73, 0xFF9C8862, false);

        for (int b = 0; b < 3; b++) {
            boolean shortQi = b == 0 && menu.qi() < Math.min(3, menu.stone().getCount())
                    * QixiaInscribeTableBlockEntity.QI_PER_LEVEL;
            String label = shortQi ? "真气不足" : BTN_LABEL[b];
            int w = font.width(label);
            g.drawString(font, label, x + BTN_X[b] + (BTN_W[b] - w) / 2, y + BTN_Y + 7,
                    shortQi ? 0xFFF0D8C8 : 0xFF2A2014, false);
        }

        // 真气条：标题栏右侧一条，刻字烧的就是它
        int qmax = menu.qiMax();
        int qnow = menu.qi();
        g.drawString(font, "真气", x + 80, y + 10, 0xFFC79A3A, false);
        int qx = x + 100;
        int qy = y + 11;
        int qw = 86;
        int qh = 8;
        g.fill(qx, qy, qx + qw, qy + qh, 0xFF241C14);
        g.fill(qx, qy, qx + qw, qy + 1, 0xFF8C6A22);
        g.fill(qx, qy + qh - 1, qx + qw, qy + qh, 0xFF8C6A22);
        g.fill(qx + qw, qy, qx + qw + 1, qy + qh, 0xFF8C6A22);
        int fillW = Math.round(qw * Math.min(1F, qnow / (float) Math.max(1, qmax)));
        if (fillW > 0) {
            g.fill(qx, qy + 1, qx + fillW, qy + qh - 1, 0xFF2F8C76);
            g.fill(qx, qy + 1, qx + fillW, qy + 3, 0xFF6FD6BA);
        }
        g.drawString(font, qnow + "/" + qmax, x + 192, y + 10, 0xFFA8F0DE, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        // 标签只留格子自己的形状，不写字
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (int i = 0; i < 3; i++) {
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
