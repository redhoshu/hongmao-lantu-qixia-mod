package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaIdentityChoosePayload;
import com.guoman.dimension.volumes.qixia.QixiaIdentityService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * 立身界面：一张宣纸，八张卡——七脉新一代弟子，外加投魔教做恶贼帮众。
 *
 * <p>为什么要有这一屏：v14 之前身份是往左上角纸笺里拍七行带"选他"的聊天组件。
 * 纸笺是纯绘制层，没有命中区，玩家点不动，只剩一屏看不懂的灰字。现在改成真正的 Screen：
 * 卡片有命中区、有选中态、有确认键，选完才发一个包回服务端。
 *
 * <p>画法沿用卷二其它纸界面：羊皮纸底 + 墨标题条 + 金线；不读贴图，全部色块与线。
 * 卡片左侧竖条是这一脉的象征色，和剑光、粒子、HUD 用的是同一个色值。
 */
public final class QixiaIdentityScreen extends Screen {

    private static final int W = 452;
    private static final int H = 306;

    private static final int PAPER = 0xFFEADFC4;
    private static final int PAPER_D = 0xFFD6C4A0;
    private static final int CARD = 0xFFF3E7CB;
    private static final int CARD_HOT = 0xFFF8EFDA;
    private static final int CARD_EDGE = 0xFFCBBA96;
    private static final int INK = 0xFF3E2E1E;
    private static final int INK_SOFT = 0xFF7A6549;
    private static final int GOLD = 0xFFC79A3A;
    private static final int GOLD_HOT = 0xFFE0B45C;
    private static final int GOLD_DEEP = 0xFF8C6A22;
    private static final int SEAL = 0xFF9B3A2E;
    private static final int BANDIT = 0xFF8E2A3C;

    private static final int COLS = 4;
    private static final int CARD_W = 100;
    private static final int CARD_H = 92;
    private static final int GAP = 8;
    private static final int ROW_GAP = 10;

    private static final int HEADER_H = 74;
    private static final int BTN_W = 108;
    private static final int BTN_H = 22;

    private final List<Card> cards = build();

    private int selected = -1;
    private int mouseX;
    private int mouseY;

    public QixiaIdentityScreen() {
        super(Component.literal("立身"));
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        // 界面不该在没有角色的情况下跳出来（回主菜单、切维度的一瞬间都可能撞上）
        if (mc.player == null) {
            return;
        }
        mc.setScreen(new QixiaIdentityScreen());
    }

    /** 一张卡的全部内容；key 就是发给服务端的那个 id。 */
    private record Card(String key, String title, String line, String passive, String tag, int color) {
    }

    private static List<Card> build() {
        List<Card> list = new ArrayList<>();
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            list.add(new Card(identity.id(), identity.swordCn(),
                    identity.cn() + "一脉 · " + identity.element(), identity.passive(),
                    "七侠弟子 · 新一代", identity.color()));
        }
        list.add(new Card(QixiaIdentityService.BANDIT, "恶贼帮众", "魔教 · 帮众",
                "与七侠为敌，落草为寇；七侠见你就拔剑。", "魔教 · 敌对阵营", BANDIT));
        return List.copyOf(list);
    }

    /** 达达那脉的象征色近乎白，直接当字色会看不见——亮色一律落墨。 */
    private static int readable(int color) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        return (r * 299 + g * 587 + b * 114) / 1000 > 170 ? INK : color;
    }

    // ------------------------------------------------------------------ 布局

    private int left() {
        return (this.width - W) / 2;
    }

    private int top() {
        return (this.height - H) / 2;
    }

    private int gridLeft() {
        int total = COLS * CARD_W + (COLS - 1) * GAP;
        return left() + (W - total) / 2;
    }

    private int gridTop() {
        return top() + HEADER_H + 6;
    }

    private int cardX(int i) {
        return gridLeft() + (i % COLS) * (CARD_W + GAP);
    }

    private int cardY(int i) {
        return gridTop() + (i / COLS) * (CARD_H + ROW_GAP);
    }

    private int btnY() {
        return top() + H - 12 - BTN_H;
    }

    private int confirmX() {
        return left() + W - 14 - BTN_W;
    }

    private int cancelX() {
        return confirmX() - 8 - BTN_W;
    }

    private int cardAt(double mx, double my) {
        for (int i = 0; i < cards.size(); i++) {
            if (inRect(mx, my, cardX(i), cardY(i), CARD_W, CARD_H)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------------ 绘制

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xA8141418);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        this.mouseX = mx;
        this.mouseY = my;
        super.render(g, mx, my, partialTick);

        int x = left();
        int y = top();
        g.fill(x, y, x + W, y + H, PAPER);
        g.fill(x + 1, y + 1, x + W - 1, y + H - 1, PAPER_D);
        g.fill(x + 5, y + 5, x + W - 5, y + H - 5, PAPER);

        // 标题条
        g.fill(x + 5, y + 5, x + W - 5, y + 44, INK);
        g.fill(x + 5, y + 44, x + W - 5, y + 45, GOLD);
        g.fill(x + 14, y + 12, x + 38, y + 36, SEAL);
        g.drawString(font, "侠", x + 20, y + 20, 0xFFF0D68C, false);

        g.pose().pushPose();
        g.pose().scale(1.4F, 1.4F, 1F);
        g.drawString(font, "立身 · 择一脉或投恶贼", (int) ((x + 50) / 1.4F), (int) ((y + 14) / 1.4F),
                0xFFF0D68C, false);
        g.pose().popPose();

        g.drawString(font, "七脉择一 · 亦可投魔教",
                x + 50, y + 34, 0xFFBCA986, false);

        for (int i = 0; i < cards.size(); i++) {
            drawCard(g, i);
        }

        drawFooter(g);
    }

    private void drawCard(GuiGraphics g, int index) {
        Card card = cards.get(index);
        int x = cardX(index);
        int y = cardY(index);
        boolean hot = inRect(mouseX, mouseY, x, y, CARD_W, CARD_H);
        boolean chosen = index == selected;

        g.fill(x, y, x + CARD_W, y + CARD_H, chosen ? CARD_HOT : (hot ? CARD_HOT : CARD));
        g.fill(x, y, x + 4, y + CARD_H, card.color());
        g.fill(x + CARD_W - 1, y, x + CARD_W, y + CARD_H, CARD_EDGE);
        g.fill(x + 4, y + CARD_H - 1, x + CARD_W, y + CARD_H, CARD_EDGE);

        int border = chosen ? GOLD : (hot ? 0xFFB99B62 : CARD_EDGE);
        g.fill(x, y, x + CARD_W, y + 1, border);
        g.fill(x, y, x + 1, y + CARD_H, border);
        if (chosen) {
            // 选中的卡描双金边，远看也知道点的是哪一张
            g.fill(x + 1, y + 1, x + CARD_W - 1, y + 2, GOLD_HOT);
            g.fill(x + CARD_W - 2, y + 1, x + CARD_W - 1, y + CARD_H - 1, GOLD_HOT);
            g.fill(x + 1, y + CARD_H - 2, x + CARD_W - 1, y + CARD_H - 1, GOLD_HOT);
        }

        g.drawString(font, card.title(), x + 9, y + 7, readable(card.color()), false);
        g.drawString(font, card.line(), x + 9, y + 19, INK_SOFT, false);

        int lineY = y + 32;
        for (String line : wrap(card.passive(), CARD_W - 14)) {
            if (lineY > y + CARD_H - 22) {
                break;
            }
            g.drawString(font, line, x + 9, lineY, INK, false);
            lineY += 10;
        }
        // 卡底一行身份标签：弟子还是恶贼，一眼分清
        if (lineY <= y + CARD_H - 12) {
            g.drawString(font, card.tag(), x + 9, y + CARD_H - 13, 0xFFB3A489, false);
        }
    }

    private void drawFooter(GuiGraphics g) {
        int x = left();
        int y = top();

        String hint;
        int hintColor;
        if (selected < 0) {
            hint = "点一张卡选中，再按右边「就此立身」。";
            hintColor = INK_SOFT;
        } else {
            Card card = cards.get(selected);
            hint = "已选：" + card.title() + "（" + card.line() + "）—— 定了就只此一次。";
            hintColor = readable(card.color());
        }
        g.drawString(font, hint, x + 16, btnY() + 7, hintColor, false);

        // 就此立身
        boolean can = selected >= 0;
        boolean hot = can && inRect(mouseX, mouseY, confirmX(), btnY(), BTN_W, BTN_H);
        g.fill(confirmX(), btnY(), confirmX() + BTN_W, btnY() + BTN_H,
                can ? (hot ? 0xFFD9B45A : GOLD) : 0xFF8A7B62);
        g.fill(confirmX() + 1, btnY() + 1, confirmX() + BTN_W - 1, btnY() + 3,
                can ? 0xFFF0D68C : 0xFFB3A489);
        g.fill(confirmX(), btnY() + BTN_H - 1, confirmX() + BTN_W, btnY() + BTN_H, GOLD_DEEP);
        g.drawCenteredString(font, "就此立身", confirmX() + BTN_W / 2, btnY() + 7,
                can ? 0xFF2E2417 : 0xFF4A4238);

        // 再想想
        boolean hotCancel = inRect(mouseX, mouseY, cancelX(), btnY(), BTN_W, BTN_H);
        g.fill(cancelX(), btnY(), cancelX() + BTN_W, btnY() + BTN_H, hotCancel ? 0xFFD8CBAE : 0xFFCFC2A4);
        g.fill(cancelX(), btnY() + BTN_H - 1, cancelX() + BTN_W, btnY() + BTN_H, 0xFF9C8E70);
        g.drawCenteredString(font, "再想想", cancelX() + BTN_W / 2, btnY() + 7, INK);
    }

    /** 中文没有空格，按字宽逐字断行。 */
    private List<String> wrap(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (font.width(line.toString() + c) > maxWidth && !line.isEmpty()) {
                lines.add(line.toString());
                line.setLength(0);
            }
            line.append(c);
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    // ------------------------------------------------------------------ 交互

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            int index = cardAt(mx, my);
            if (index >= 0) {
                this.selected = index;
                return true;
            }
            if (selected >= 0 && inRect(mx, my, confirmX(), btnY(), BTN_W, BTN_H)) {
                commit();
                return true;
            }
            if (inRect(mx, my, cancelX(), btnY(), BTN_W, BTN_H)) {
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if(!cards.isEmpty() && (keyCode==258 || (keyCode>=262 && keyCode<=265))) {
            int step=(keyCode==263 || keyCode==265 || (keyCode==258 && (modifiers&1)!=0))?-1:1;
            selected=selected<0?0:Math.floorMod(selected+step,cards.size());
            return true;
        }
        // 回车 = 确认；没选就不动，别让手滑直接定身份
        if ((keyCode == 257 || keyCode == 335) && selected >= 0) {
            commit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void commit() {
        if (selected < 0) {
            return;
        }
        PacketDistributor.sendToServer(new QixiaIdentityChoosePayload(cards.get(selected).key()));
        onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
