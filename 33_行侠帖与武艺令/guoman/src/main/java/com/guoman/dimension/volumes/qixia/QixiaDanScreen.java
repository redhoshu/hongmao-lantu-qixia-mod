package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * 九窍金丹炉的界面（v16.11）：宣纸底、墨金线的武侠风，每个槽位都标了用途。
 * （v16.16 换成宣纸底：底 {@code #F7EFDB}、框线墨金、字深色，不再是墨底金线。）
 *
 * <p>版式：左边并排三味药，下面炭槽，炭旁一簇炉火，中间金色指甲箭头（火候走到哪），右边成丹。
 * 底部三行字：品级与升品、丹名与火候、玩法说明。
 *
 * <p>火与箭头用 {@code guoman:qixia_station_fire} / {@code ..._flow} ——
 * 这对 sprite 在 v16.16 重画过：背景透明（原来是不透明的铜色块，换纸底后会成补丁），火苗暖色、箭头朱砂。
 */
public final class QixiaDanScreen extends AbstractContainerScreen<QixiaDanMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("guoman", "textures/gui/container/qixia_dan_furnace.png");

    // 宣纸底（v16.16）：字与线全部改用深色，朱砂只留给强调
    private static final int GOLD = 0x5A3F14;
    private static final int GOLD_D = 0x7C5C28;
    private static final int BODY = 0x3F3218;
    private static final int MUTE = 0x8A7752;
    private static final int SEAL = 0xB23A22;
    private static final int BLOOD = 0xA8321C;

    // 火与箭头改成直接拿矩形画（v16.64）：sprite 只在燃烧/有进度时才画，
    // 一炉空的就什么都不显示，玩家看到的是"炉火""箭头"两处空洞。
    private static final int COLD_OUT = 0xA08A63;
    private static final int COLD_IN = 0xC9B78F;
    private static final int FIRE_OUT = 0xC2501E;
    private static final int FIRE_IN = 0xE8A93A;
    private static final int FLOW_OUT = 0x7C5C28;
    private static final int FLOW_IN = 0xC9B78F;
    private static final int FLOW_HOT = 0xB23A22;

    /** 自检截图时关掉悬停提示。 */
    public static boolean HIDE_TIPS;

    /** 左上角那把锁（v16.17）：锁住鼠标所在的那一格（三味药或炭槽），再点一下解锁。 */
    private static final int LOCK_X = 6;
    private static final int LOCK_Y = 5;
    private static final int LOCK_W = 14;
    private static final int LOCK_H = 14;

    private int mouseX;
    private int mouseY;

    public QixiaDanScreen(QixiaDanMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = QixiaDanMenu.W;
        this.imageHeight = QixiaDanMenu.H;
        // 题名自己画（金），不吃原版的深灰与标题栏位置
        this.titleLabelX = -9999;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mx, int my) {
        int x = leftPos;
        int y = topPos;
        // 带 textureWidth/textureHeight 的重载：底图是 200×222，不是 256×256
        g.blit(TEXTURE, x, y, 0, 0.0F, 0.0F, imageWidth, imageHeight, imageWidth, imageHeight);

        // 炉火：常驻一支没点着的炭色火苗，烧起来之后再从下往上覆橙色
        drawFlame(g, x + QixiaDanMenu.FLAME_X, y + QixiaDanMenu.FLAME_Y,
                menu.burning() ? menu.burnProgress() : 0.0F);

        // 火候箭头：常驻纸色箭头，有进度再从右往左填朱砂
        drawFlow(g, x + QixiaDanMenu.ARROW_X, y + QixiaDanMenu.ARROW_Y, menu.progress());

        drawLock(g, x, y);
    }

    /** 14×14 的火苗：底下一团炭灰轮廓 + 内芯；{@code frac} 是烧到几分，0 = 没点着。 */
    private void drawFlame(GuiGraphics g, int fx, int fy, float frac) {
        // 轮廓（三段，从下往上收）
        g.fill(fx + 2, fy + 8, fx + 12, fy + 14, COLD_OUT);
        g.fill(fx + 3, fy + 4, fx + 11, fy + 8, COLD_OUT);
        g.fill(fx + 5, fy + 1, fx + 9, fy + 4, COLD_OUT);
        // 内芯
        g.fill(fx + 3, fy + 9, fx + 11, fy + 13, COLD_IN);
        g.fill(fx + 4, fy + 5, fx + 10, fy + 9, COLD_IN);
        g.fill(fx + 6, fy + 2, fx + 8, fy + 5, COLD_IN);

        int h = Math.round(frac * 13.0F);
        if (h <= 0) {
            return;
        }
        // 只让最下面 h 像素是"烧着的"
        g.enableScissor(fx, fy + 14 - h, fx + 14, fy + 14);
        g.fill(fx + 2, fy + 8, fx + 12, fy + 14, FIRE_OUT);
        g.fill(fx + 3, fy + 4, fx + 11, fy + 8, FIRE_OUT);
        g.fill(fx + 5, fy + 1, fx + 9, fy + 4, FIRE_OUT);
        g.fill(fx + 3, fy + 9, fx + 11, fy + 13, FIRE_IN);
        g.fill(fx + 4, fy + 5, fx + 10, fy + 9, FIRE_IN);
        g.fill(fx + 6, fy + 2, fx + 8, fy + 5, FIRE_IN);
        g.disableScissor();
    }

    /** 24×16 的箭头：箭杆 + 箭头常驻，{@code frac} 是火候，填在箭杆里。 */
    private void drawFlow(GuiGraphics g, int fx, int fy, float frac) {
        // 箭杆
        g.fill(fx + 2, fy + 6, fx + 18, fy + 10, FLOW_OUT);
        g.fill(fx + 3, fy + 7, fx + 17, fy + 9, FLOW_IN);
        // 箭头（菱形，往右指）
        for (int i = 0; i < 8; i++) {
            int d = Math.min(i + 1, 8 - i) * 2;
            g.fill(fx + 16, fy + i * 2, fx + 16 + d, fy + i * 2 + 2, FLOW_OUT);
        }
        int w = Math.round(frac * 16.0F);
        if (w <= 0) {
            return;
        }
        g.enableScissor(fx + 2, fy + 6, fx + 2 + w, fy + 10);
        g.fill(fx + 3, fy + 7, fx + 17, fy + 9, FLOW_HOT);
        g.disableScissor();
    }

    /** 左上角那把锁：锁上时锁梁两端都落地、锁身朱砂；打开时只挂右边、锁身纸色。 */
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

    /** 被锁住的那一格描一圈朱砂；画在 {@code renderLabels} 里，否则会被物品图标盖住。 */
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
        g.drawString(font, "九窍金丹炉", 26, 7, GOLD, false);

        // 槽位标注：哪个位置是干什么的
        g.drawString(font, "三味药", 28, 41, GOLD_D, false);
        g.drawString(font, "炭", 28, 73, GOLD_D, false);
        g.drawString(font, "炉火", 68, 60, GOLD_D, false);
        g.drawString(font, "成丹", 132, 43, GOLD_D, false);

        QixiaDanFang.Grade grade = QixiaDanFang.grade(menu.grade());
        int next = menu.toNext();
        g.drawString(font, grade.level() + " 品 · " + grade.cn()
                + (next == 0 ? " · 炉火纯青" : " · 升品 " + menu.done() + "/" + next),
                8, 88, BODY, false);

        if (menu.active()) {
            String tail = menu.burning() ? "" : (menu.fuelEmpty() ? " · 缺炭" : "");
            g.drawString(font, menu.danName() + " · 火候 " + (int) (menu.progress() * 100) + "%" + tail,
                    8, 100, tail.isEmpty() ? GOLD : BLOOD, false);
        } else if (menu.readyNoFuel()) {
            g.drawString(font, "药齐了 · 缺炭", 8, 100, BLOOD, false);
        } else {
            g.drawString(font, menu.getSlot(4).hasItem() ? "成丹待取 · 余火留炉" : "请按丹方放入药材", 8, 100, MUTE, false);
        }

        g.drawString(font, "每次耗一份燃料 · 余火可续", 8, 112, MUTE, false);

        g.drawString(font, "背包", QixiaDanMenu.INV_X, QixiaDanMenu.INV_Y - 11, GOLD_D, false);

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
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            int gx = (int) (mx - leftPos);
            int gy = (int) (my - topPos);
            if (gx >= LOCK_X && gx < LOCK_X + LOCK_W && gy >= LOCK_Y && gy < LOCK_Y + LOCK_H) {
                int target = menu.lockedSlot() >= 0 ? -1 : lockTargetUnderMouse();
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new QixiaDanLockPayload(target));
                menu.setLockedSlot(target);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private boolean over(int bx, int by, int bw, int bh) {
        int gx = (int) (mouseX - leftPos);
        int gy = (int) (mouseY - topPos);
        return gx >= bx && gx < bx + bw && gy >= by && gy < by + bh;
    }

    /** 鼠标指着的那一格；不在药/炭槽上就退回第一味药。 */
    private int lockTargetUnderMouse() {
        var slot = getSlotUnderMouse();
        if (slot != null) {
            int index = menu.slots.indexOf(slot);
            if (index >= 0 && index < QixiaDanMenu.LOCKABLE_SLOTS) {
                return index;
            }
        }
        return 0;
    }

    /** 自检用：点一下左上那把锁。 */
    public boolean probeLockClick() {
        return mouseClicked(leftPos + LOCK_X + 8, topPos + LOCK_Y + 8, 0);
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mx, int my) {
        int gx = mx - leftPos;
        int gy = my - topPos;
        if (gx >= LOCK_X && gx < LOCK_X + LOCK_W && gy >= LOCK_Y && gy < LOCK_Y + LOCK_H) {
            g.renderTooltip(font, Component.literal(menu.lockedSlot() >= 0
                    ? "已锁住一格：这一格的药炭拿不出来也塞不进。再点一下解锁。"
                    : "点这里锁住鼠标指着的那一格（三味药或炭槽），再点一下解锁。"), mx, my);
            return;
        }
        // 炭槽：说清楚能烧什么、火熄了会怎样
        if (inBox(gx, gy, QixiaDanMenu.FUEL_X, QixiaDanMenu.FUEL_Y)) {
            g.renderTooltip(font, Component.literal("炭槽：煤、木炭、烈焰棒、木板都能烧。\n火烧完火候不会倒退，只会停在那里等炭。"),
                    mx, my);
            return;
        }
        if (inBox(gx, gy, QixiaDanMenu.OUT_X, QixiaDanMenu.OUT_Y)) {
            g.renderTooltip(font, Component.literal("成丹槽：火候满了自己跳出来，直接拿走。"), mx, my);
            return;
        }
        // 药槽不再挂"哪炉丹要哪三味"的长提示（v16.14 按玩家反馈去掉）：
        // 丹方本来就写在丹书里，面板下方也有"每次耗一份燃料 · 余火可续"一行，悬停再压一大段配方只会挡视线。
        super.renderTooltip(g, mx, my);
    }

    private boolean inBox(int gx, int gy, int sx, int sy) {
        return gx >= sx - 1 && gx < sx + 17 && gy >= sy - 1 && gy < sy + 17;
    }}
