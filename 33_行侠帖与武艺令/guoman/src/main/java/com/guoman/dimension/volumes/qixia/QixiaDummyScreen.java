package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 练功木桩的面板（v16.49）：宣纸底、墨金线，与丹炉、锻造台同一套纸。
 *
 * <p>左栏六个装备槽（手两格、甲四格），中栏是桩子的简笔与模式开关，右栏三行实时数：
 * 护甲、攻击、还手几次。底部玩家背包。槽位上悬停会说明这一格收什么。
 */
public final class QixiaDummyScreen extends AbstractContainerScreen<QixiaDummyMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("guoman", "textures/gui/container/qixia_dummy.png");

    private static final int GOLD = 0x5A3F14;
    private static final int GOLD_D = 0x7C5C28;
    private static final int BODY = 0x3F3218;
    private static final int MUTE = 0x8A7752;
    private static final int SEAL = 0xB23A22;
    private static final int WOOD = 0x8A6A3E;
    private static final int WOOD_D = 0x6B4F2A;

    /** 自检截图时关掉悬停提示。 */
    public static boolean HIDE_TIPS;

    private static final int BTN_X = 60;
    private static final int BTN_Y = 20;
    private static final int BTN_W = 62;
    private static final int BTN_H = 18;

    /** 简笔木桩的位置与尺寸。 */
    private static final int POST_X = 64;
    private static final int POST_Y = 52;
    private static final int POST_W = 42;
    private static final int POST_H = 34;

    /** 右栏数值。 */
    private static final int NUM_X = 126;
    private static final int NUM_VX = 158;

    private Button modeButton;

    public QixiaDummyScreen(QixiaDummyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = QixiaDummyMenu.W;
        this.imageHeight = QixiaDummyMenu.H;
        this.titleLabelX = -9999;
    }

    @Override
    protected void init() {
        super.init();
        modeButton = Button.builder(Component.literal("练习"),
                        b -> PacketDistributor.sendToServer(new QixiaDummyModePayload(!menu.counterMode())))
                .bounds(leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                        "练习：只报伤害，不还手。\n反击：谁打它，它拿手里的兵器打回去。")))
                .build();
        addRenderableWidget(modeButton);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        g.blit(TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, imageWidth, imageHeight);
        drawPost(g, leftPos, topPos);
    }

    /** 桩子简笔：竖身、底座、两根横臂；反击模式下右臂末端挂一记朱砂。 */
    private void drawPost(GuiGraphics g, int x, int y) {
        int px = x + POST_X;
        int py = y + POST_Y;
        int mid = px + POST_W / 2;

        g.fill(px + 8, py + POST_H - 3, px + POST_W - 8, py + POST_H - 1, 0x33000000);
        g.fill(px + 12, py + POST_H - 7, px + POST_W - 12, py + POST_H - 3, WOOD_D);
        g.fill(mid - 5, py + 4, mid + 5, py + POST_H - 7, WOOD);
        g.fill(mid + 3, py + 4, mid + 5, py + POST_H - 7, WOOD_D);
        g.fill(mid - 7, py, mid + 7, py + 6, WOOD);
        g.fill(px + 4, py + 11, px + POST_W - 4, py + 16, WOOD);
        g.fill(px + 8, py + 21, px + POST_W - 8, py + 26, WOOD);

        if (menu.counterMode()) {
            g.fill(px + POST_W - 7, py + 9, px + POST_W - 3, py + 18, SEAL);
            g.fill(px + POST_W - 9, py + 11, px + POST_W - 1, py + 16, SEAL);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, "练功木桩", 10, 7, GOLD, false);

        // 右栏三行数
        g.drawString(font, "护甲", NUM_X, 22, GOLD_D, false);
        g.drawString(font, String.valueOf(menu.armor()), NUM_VX, 22, BODY, false);
        g.drawString(font, "攻击", NUM_X, 38, GOLD_D, false);
        g.drawString(font, String.format("%.1f", menu.attack()), NUM_VX, 38, BODY, false);
        g.drawString(font, "还手", NUM_X, 54, GOLD_D, false);
        g.drawString(font, menu.counterCount() + " 次", NUM_VX, 54, BODY, false);
        g.drawString(font, "潜行全脱", NUM_X, 72, MUTE, false);

        // 模式说明
        String tip = menu.counterMode() ? "见招还手" : "只挨打";
        g.drawString(font, tip, BTN_X, BTN_Y + BTN_H + 6, menu.counterMode() ? SEAL : MUTE, false);

        g.drawString(font, "背包", QixiaDummyMenu.INV_X, QixiaDummyMenu.INV_Y - 12, GOLD_D, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        if (modeButton != null) {
            modeButton.setMessage(Component.literal(menu.counterMode() ? "§c反击模式" : "§a练习模式"));
        }
        super.render(g, mx, my, partialTick);
        if (!HIDE_TIPS) {
            this.renderTooltip(g, mx, my);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mx, int my) {
        int gx = mx - leftPos;
        int gy = my - topPos;
        for (int i = 0; i < QixiaDummyMenu.GEAR.length; i++) {
            int sx = QixiaDummyMenu.SLOT_X[i];
            int sy = QixiaDummyMenu.SLOT_Y[i];
            if (gx >= sx - 1 && gx < sx + 17 && gy >= sy - 1 && gy < sy + 17) {
                g.renderTooltip(font, Component.literal(slotHint(i)), mx, my);
                return;
            }
        }
        super.renderTooltip(g, mx, my);
    }

    private static String slotHint(int index) {
        return switch (QixiaDummyMenu.GEAR[index]) {
            case MAINHAND -> "主手：兵器挂这里，反击时按这把的伤害算。";
            case OFFHAND -> "副手：盾、副兵器都行。";
            case HEAD -> "头：只收头盔。";
            case CHEST -> "胸：只收胸甲。";
            case LEGS -> "腿：只收护腿。";
            case FEET -> "脚：只收靴子。";
            default -> "";
        };
    }
}