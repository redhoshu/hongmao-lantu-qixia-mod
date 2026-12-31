package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 七侠锻造台的界面（v16.11）：宣纸底、墨金线的武侠风，每个槽位都标了用途。
 * （v16.16 把原来的墨底换成宣纸底：底色 {@code #F7EFDB}、框线墨金、字一律深色，站在雪地或矿洞里都看得清。）
 *
 * <p>版式：料槽 → 箭头 → 横排四件（身 / 格 / 柄 / 穗），料槽下面是炉火（炉里攒了几份料），
 * 底部三个按钮（投料 / 锻打 / 开刃），最下面一行是开刃预览的四个数。
 *
 * <p>火与箭头用的是自己的 sprite（{@code guoman:qixia_station_fire} / {@code ..._flow}），
 * 它们是从原版熔炉那对 sprite 染成琥珀与金之后存下来的，所以动画节奏还是原版那套，颜色换成了朱与金。
 */
public final class QixiaForgeScreen extends AbstractContainerScreen<QixiaForgeMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("guoman", "textures/gui/container/qixia_forge_station.png");
    private static final ResourceLocation FIRE =
            ResourceLocation.fromNamespaceAndPath("guoman", "qixia_station_fire");
    private static final ResourceLocation FLOW =
            ResourceLocation.fromNamespaceAndPath("guoman", "qixia_station_flow");

    // 宣纸底（v16.16）：底子是纸，所以字、线一律反过来用深色——墨金题名、淡墨标注、朱砂强调
    private static final int GOLD = 0x5A3F14;
    private static final int GOLD_D = 0x7C5C28;
    private static final int BODY = 0x3F3218;
    private static final int MUTE = 0x8A7752;
    private static final int SEAL = 0xB23A22;

    private static final String[] BTN_LABEL = {"投料", "锻打", "开刃"};
    private static final String[] BTN_ACTION = {"feed", "hammer", "assemble"};
    private static final int[] BTN_X = {10, 74, 138};
    private static final int BTN_Y = 76;
    private static final int BTN_W = 52;
    private static final int BTN_H = 18;

    /** 左上角那把锁（v16.17）：一把 16×16 的小锁，锁住鼠标所在的那一格，再点一下解锁。 */
    private static final int LOCK_X = 6;
    private static final int LOCK_Y = 5;
    private static final int LOCK_W = 14;
    private static final int LOCK_H = 14;

    /** 自检截图时关掉悬停提示：探针的鼠标停在屏幕中心，正好压在按钮上。 */
    public static boolean HIDE_TIPS;

    private int mouseX;
    private int mouseY;

    public QixiaForgeScreen(QixiaForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = QixiaForgeMenu.W;
        this.imageHeight = QixiaForgeMenu.H;
        // 题名与"背包"都自己画：这套皮的文字色是金与米，不能吃原版的深灰
        this.titleLabelX = -9999;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        int x = leftPos;
        int y = topPos;
        // 必须走带 textureWidth/textureHeight 的重载：7 参数那版写死了 256×256，
        // 我们这张是 200×222，用它会把整图左上 78% 拉满整框（槽位错位、朱印被裁掉）
        g.blit(TEXTURE, x, y, 0, 0.0F, 0.0F, imageWidth, imageHeight, imageWidth, imageHeight);

        // 炉火：炉里攒了几份料（0–3 份）
        int pending = Mth.clamp(menu.pendingCount(), 0, QixiaForgeBlockEntity.MAX_BATCH);
        if (pending > 0) {
            int h = Mth.ceil(pending / (float) QixiaForgeBlockEntity.MAX_BATCH * 13.0F) + 1;
            g.blitSprite(FIRE, 14, 14, 0, 14 - h,
                    x + QixiaForgeMenu.FLAME_X, y + QixiaForgeMenu.FLAME_Y + 14 - h, 14, h);
        }

        // 箭头：四件齐了几件
        int filled = Mth.clamp(menu.filledCount(), 0, 4);
        if (filled > 0) {
            int w = Mth.ceil(filled / 4.0F * 24.0F);
            g.blitSprite(FLOW, 24, 16, 0, 0, x + QixiaForgeMenu.ARROW_X, y + QixiaForgeMenu.ARROW_Y, w, 16);
        }

        // 三个按钮：纸底墨金边，悬停时底子提亮、边框加深
        for (int i = 0; i < 3; i++) {
            boolean hot = over(BTN_X[i], BTN_Y, BTN_W, BTN_H);
            int bx = x + BTN_X[i];
            int by = y + BTN_Y;
            g.fill(bx, by, bx + BTN_W, by + BTN_H, hot ? 0xFFFBF1D6 : 0xFFE9D8AE);
            g.fill(bx, by, bx + BTN_W, by + 1, hot ? 0xFF5A3F14 : GOLD_D);
            g.fill(bx, by + BTN_H - 1, bx + BTN_W, by + BTN_H, hot ? 0xFF5A3F14 : 0xFF6E5322);
            g.fill(bx, by, bx + 1, by + BTN_H, hot ? 0xFF5A3F14 : GOLD_D);
            g.fill(bx + BTN_W - 1, by, bx + BTN_W, by + BTN_H, hot ? 0xFF5A3F14 : 0xFF6E5322);
            // 内框一道浅线，做出纸牌压边的层次
            g.fill(bx + 2, by + 2, bx + BTN_W - 2, by + 3, hot ? 0xFFFFFBF0 : 0xFFF5E7C4);
        }

        drawLock(g, x, y);
    }

    /** 左上角那把锁 + 被锁格子的朱圈。锁态来自菜单数据槽（服务端同步）。 */
    private void drawLock(GuiGraphics g, int x, int y) {
        boolean locked = menu.lockedSlot() >= 0;
        boolean hot = over(LOCK_X, LOCK_Y, LOCK_W, LOCK_H);
        int lx = x + LOCK_X;
        int ly = y + LOCK_Y;
        int edge = locked ? 0xFF7C241A : 0xFF6B5122;
        int body = locked ? (hot ? 0xFFC9482C : 0xFFB23A22) : (hot ? 0xFFF0DFB4 : 0xFFDFCCA0);

        // 锁梁：锁上时两端都落地；打开时右边只探一小截，中间留口
        if (locked) {
            g.fill(lx + 3, ly, lx + 11, ly + 2, edge);
            g.fill(lx + 3, ly + 2, lx + 5, ly + 6, edge);
            g.fill(lx + 9, ly + 2, lx + 11, ly + 6, edge);
        } else {
            // 开着的锁：拱还在，右边只探一小截，中间留口
            g.fill(lx + 3, ly, lx + 11, ly + 2, edge);
            g.fill(lx + 3, ly + 2, lx + 5, ly + 6, edge);
            g.fill(lx + 9, ly + 2, lx + 11, ly + 4, edge);
        }
        // 锁身
        g.fill(lx + 1, ly + 6, lx + 13, ly + 14, edge);
        g.fill(lx + 2, ly + 7, lx + 12, ly + 13, body);
        // 钥匙孔
        g.fill(lx + 6, ly + 9, lx + 8, ly + 12, edge);
    }

    /**
     * 被锁住的那一格描一圈朱砂。
     *
     * <p>必须画在 {@code renderLabels} 里（槽位与物品之后），画在底图阶段会被物品图标盖住。
     */
    private void drawLockedSlotRing(GuiGraphics g) {
        int lockedIndex = menu.lockedSlot();
        if (lockedIndex < 0 || lockedIndex >= menu.slots.size()) {
            return;
        }
        var slot = menu.slots.get(lockedIndex);
        g.fill(slot.x, slot.y, slot.x + 18, slot.y + 1, 0xFFB23A22);
        g.fill(slot.x, slot.y + 17, slot.x + 18, slot.y + 18, 0xFFB23A22);
        g.fill(slot.x, slot.y, slot.x + 1, slot.y + 18, 0xFFB23A22);
        g.fill(slot.x + 17, slot.y, slot.x + 18, slot.y + 18, 0xFFB23A22);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        // 局部坐标，不要再加 leftPos/topPos
        g.drawString(font, "七侠锻造台", 26, 7, GOLD, false);

        // 槽位标注：这是"哪个位置是干什么的"
        g.drawString(font, "料槽", 28, 43, GOLD_D, false);
        for (int i = 0; i < 4; i++) {
            String name = QixiaForgeParts.Kind.values()[i].cn().replace("剑", "");
            g.drawString(font, name, QixiaForgeMenu.PART_X[i] + 4, 43, GOLD_D, false);
        }
        g.drawString(font, "炉火", 44, 62, GOLD_D, false);

        // 按钮文字
        for (int i = 0; i < 3; i++) {
            String label = BTN_LABEL[i];
            boolean enabled = i != 1 || menu.pendingCount() > 0;
            int color = enabled ? (over(BTN_X[i], BTN_Y, BTN_W, BTN_H) ? 0xFF3A2A10 : GOLD) : 0xFFA08C67;
            g.drawString(font, label, BTN_X[i] + (BTN_W - font.width(label)) / 2, BTN_Y + 5, color, false);
        }

        // 状态与预览
        StringBuilder sub = new StringBuilder("炉中 ").append(menu.pendingCount()).append("/")
                .append(QixiaForgeBlockEntity.MAX_BATCH).append(" 份 · 锤 ")
                .append(menu.hits()).append("/").append(QixiaForgeBlockEntity.HITS_PER_PART);
        if (!menu.pendingMaterialName().isEmpty()) {
            sub.append(" · ").append(menu.pendingMaterialName());
        }
        QixiaForgeParts.Kind kind = menu.pendingKind();
        if (kind != null) {
            sub.append(" → ").append(kind.cn());
        }
        g.drawString(font, sub.toString(), 8, 96, MUTE, false);
        g.drawString(font, "投料 · 三锤 · 开刃", 8, 106, MUTE, false);

        if (menu.previewReady()) {
            g.drawString(font, String.format("伤 %.2f   速 %.2f   耐 %d   气 ×%.2f",
                            menu.previewDamage(), menu.previewSpeed(),
                            menu.previewDurability(), menu.previewBolt()),
                    8, 116, SEAL, false);
        } else {
            g.drawString(font, "身 · 格 · 柄 · 穗", 8, 116, MUTE, false);
        }

        g.drawString(font, "背包", QixiaForgeMenu.INV_X, QixiaForgeMenu.INV_Y - 11, GOLD_D, false);

        drawLockedSlotRing(g);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        this.mouseX = mx;
        this.mouseY = my;
        super.render(g, mx, my, partialTick);
        if (!HIDE_TIPS) {
            this.renderTooltip(g, mx, my);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mx, int my) {
        int gx = mx - leftPos;
        int gy = my - topPos;
        if (inBox(gx, gy, LOCK_X, LOCK_Y, LOCK_W, LOCK_H)) {
            g.renderTooltip(font, Component.literal(menu.lockedSlot() >= 0
                    ? "已锁住一格：这一格的料件拿不出来也塞不进。再点一下解锁。"
                    : "点这里锁住鼠标指着的那一格（料槽或件位），再点一下解锁。"), mx, my);
            return;
        }
        if (inBox(gx, gy, BTN_X[1], BTN_Y, BTN_W, BTN_H)) {
            g.renderTooltip(font, Component.literal(menu.pendingCount() > 0
                    ? "落锤。三锤一件，件会自己归位。件位满了才塞背包。"
                    : "炉里没料：先把料放进「料槽」，再点「投料」。"), mx, my);
            return;
        }
        if (inBox(gx, gy, BTN_X[2], BTN_Y, BTN_W, BTN_H)) {
            g.renderTooltip(font, Component.literal(menu.filledCount() == 4
                    ? "四件齐了：按你的身份与本命剑的公式开刃，招式不变。"
                    : "还缺件。剑身 / 剑格 / 剑柄 / 剑穗各就各位才能开刃。"), mx, my);
            return;
        }
        if (inBox(gx, gy, BTN_X[0], BTN_Y, BTN_W, BTN_H)) {
            g.renderTooltip(font, Component.literal("把料槽里的一份吸进炉里。一炉最多三份，一炉不混料。"), mx, my);
            return;
        }
        if (inBox(gx, gy, QixiaForgeMenu.MATERIAL_X, QixiaForgeMenu.MATERIAL_Y, 18, 18)) {
            g.renderTooltip(font, Component.literal("料槽：放锭、宝石或丝线，点「投料」吸进炉里。"), mx, my);
            return;
        }
        for (int i = 0; i < 4; i++) {
            if (inBox(gx, gy, QixiaForgeMenu.PART_X[i], QixiaForgeMenu.PART_Y[i], 18, 18)) {
                g.renderTooltip(font, Component.literal(
                        QixiaForgeParts.Kind.values()[i].cn() + "：三锤打出，落在这一格。"), mx, my);
                return;
            }
        }
        super.renderTooltip(g, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            // 判定用这次点击的坐标，不用 mouseX/mouseY（那是上一帧渲染时的指针位置）
            int gx = (int) (mx - leftPos);
            int gy = (int) (my - topPos);
            if (inBox(gx, gy, LOCK_X, LOCK_Y, LOCK_W, LOCK_H)) {
                // 已经锁着 → 这一下是解锁；没锁 → 锁鼠标所在的那格（不在机器位上就锁料槽）
                int target = menu.lockedSlot() >= 0 ? -1 : lockTargetUnderMouse();
                PacketDistributor.sendToServer(new QixiaForgeLockPayload(target));
                menu.setLockedSlot(target);
                return true;
            }
            for (int i = 0; i < 3; i++) {
                if (inBox(gx, gy, BTN_X[i], BTN_Y, BTN_W, BTN_H)) {
                    PacketDistributor.sendToServer(new QixiaForgeActionPayload(BTN_ACTION[i]));
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private boolean over(int bx, int by, int bw, int bh) {
        int gx = (int) (mouseX - leftPos);
        int gy = (int) (mouseY - topPos);
        return gx >= bx && gx < bx + bw && gy >= by && gy < by + bh;
    }

    /** 鼠标指着的那一格；不是料槽/件位就退回料槽。 */
    private int lockTargetUnderMouse() {
        var slot = getSlotUnderMouse();
        if (slot != null) {
            int index = menu.slots.indexOf(slot);
            if (index >= 0 && index < QixiaForgeMenu.LOCKABLE_SLOTS) {
                return index;
            }
        }
        return QixiaForgeMenu.SLOT_MATERIAL;
    }

    /** 自检用：点一下左上那把锁，走真 {@code mouseClicked}，连包也真发。 */
    public boolean probeLockClick() {
        return mouseClicked(leftPos + LOCK_X + 8, topPos + LOCK_Y + 8, 0);
    }

    private boolean inBox(int gx, int gy, int bx, int by, int bw, int bh) {
        return gx >= bx && gx < bx + bw && gy >= by && gy < by + bh;
    }
}
