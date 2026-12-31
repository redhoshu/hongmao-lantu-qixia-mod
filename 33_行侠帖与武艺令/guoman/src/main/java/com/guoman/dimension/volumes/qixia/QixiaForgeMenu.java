package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 锻造台的容器菜单（v10.4）。
 *
 * <p>v10.3 那版是全右键聊天栏报告：投一份料刷一行字、敲一锤刷一行字。
 * 单打一把剑要刷十几行，玩家记不住自己投了几份。改成界面后：
 * 左边料槽放料，中间四个件位，右边一栏是"四件齐了会是什么样"的预览。
 *
 * <p>三个按钮只发一个字符串上来，扣料、进件、写组件全部在这条服务端链路里重算——
 * 客户端能做的只有"摆样子"，不能凭改包白拿一把剑。
 */
public final class QixiaForgeMenu extends AbstractContainerMenu {

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaForgeMenu>> TYPE =
            GuomanRegistries.MENUS.register("qixia_forge",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new QixiaForgeMenu(id, inv, buf)));

    /** 界面尺寸（Screen 与槽位坐标共用）。v16.11 换成武侠风的 200×222 面板。 */
    public static final int W = 200;
    public static final int H = 222;

    /** 背包 27 格与快捷栏 9 格的左上原点（Screen 画底框也用这两个值）。 */
    public static final int INV_X = 20;
    public static final int INV_Y = 140;
    public static final int HOTBAR_Y = 198;

    public static final int SLOT_MATERIAL = 0;
    /** 料槽：左边一格。 */
    public static final int MATERIAL_X = 28;
    public static final int MATERIAL_Y = 24;
    /** 四件位：横排一列，身 / 格 / 柄 / 穗。 */
    public static final int[] PART_X = {100, 122, 144, 166};
    public static final int[] PART_Y = {24, 24, 24, 24};

    /** 炉火与箭头的落点（和底图上画的火/箭位置对齐）。 */
    public static final int FLAME_X = 28;
    public static final int FLAME_Y = 58;
    public static final int ARROW_X = 64;
    public static final int ARROW_Y = 30;

    // 数据槽：0 炉中份数 / 1 已锤次数 / 2 材料序号 / 3 已上件数 / 4..7 预览 / 8 锁住的格子（-1 没锁）
    private static final int DATA_SIZE = 9;
    private static final int DATA_LOCK = 8;

    /** 能上锁的格子：料槽 0 + 四个件位 1..4。背包格不上锁。 */
    public static final int LOCKABLE_SLOTS = 5;

    private final Container container;
    private final SimpleContainerData data = new SimpleContainerData(DATA_SIZE);
    private final BlockPos pos;
    private final QixiaIdentity identity;

    /** 服务端：绑到方块实体上。 */
    public QixiaForgeMenu(int id, Inventory inventory, ServerPlayer player, BlockPos pos) {
        super(TYPE.get(), id);
        this.pos = pos;
        BlockEntity be = player.level().getBlockEntity(pos);
        this.container = be instanceof QixiaForgeBlockEntity forge ? forge
                : new SimpleContainer(QixiaForgeBlockEntity.SLOTS);
        this.identity = QixiaPlayerData.identity(player);
        addSlots(inventory);
        addDataSlots(data);
        // 数据槽默认是 0，可 0 偏偏是「料槽锁住」——不先填 -1，一开界面料槽就自带一道朱圈
        data.set(DATA_LOCK, -1);
    }

    /** 客户端：容器只是个接同步的空壳，真数据在方块实体那边。 */
    public QixiaForgeMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(TYPE.get(), id);
        this.pos = buf.readBlockPos();
        this.container = new SimpleContainer(QixiaForgeBlockEntity.SLOTS);
        this.identity = null;
        addSlots(inventory);
        addDataSlots(data);
        // 数据槽默认是 0，可 0 偏偏是「料槽锁住」——不先填 -1，一开界面料槽就自带一道朱圈
        data.set(DATA_LOCK, -1);
    }

    private void addSlots(Inventory inventory) {
        addSlot(new MaterialSlot(container, 0, MATERIAL_X, MATERIAL_Y));
        for (int i = 0; i < 4; i++) {
            addSlot(new PartSlot(container, 1 + i, PART_X[i], PART_Y[i],
                    QixiaForgeParts.Kind.values()[i]));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9,
                        INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INV_X + col * 18, HOTBAR_Y));
        }
    }

    public static void init() {
    }

    /** 离线样本：界面自检用，不连方块实体。 */
    public static QixiaForgeMenu demo(Inventory inventory) {
        SimpleContainer sample = new SimpleContainer(QixiaForgeBlockEntity.SLOTS);
        sample.setItem(0, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 2));
        for (int i = 0; i < 4; i++) {
            sample.setItem(1 + i, QixiaForgeParts.partStack(
                    QixiaForgeParts.Kind.values()[i], QixiaForgeMaterial.FOREIGN));
        }
        QixiaForgeMenu menu = new QixiaForgeMenu(-1, inventory, sample);
        menu.data.set(0, 2);
        menu.data.set(1, 2);
        menu.data.set(2, 1);
        menu.data.set(3, 4);
        menu.data.set(4, 816);
        menu.data.set(5, 390);
        menu.data.set(6, 1309);
        menu.data.set(7, 91);
        return menu;
    }

    /** demo 专用：容器只是一个摆满样本的箱子。 */
    private QixiaForgeMenu(int id, Inventory inventory, SimpleContainer sample) {
        super(TYPE.get(), id);
        this.pos = BlockPos.ZERO;
        this.container = sample;
        this.identity = null;
        addSlots(inventory);
        addDataSlots(data);
        // 数据槽默认是 0，可 0 偏偏是「料槽锁住」——不先填 -1，一开界面料槽就自带一道朱圈
        data.set(DATA_LOCK, -1);
    }

    /** 打开界面。 */
    public static void open(ServerPlayer player, BlockPos pos) {
        if (!(player.level().getBlockEntity(pos) instanceof QixiaForgeBlockEntity)) {
            return;
        }
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new QixiaForgeMenu(id, inv, (ServerPlayer) p, pos),
                        Component.literal("七侠锻造台")),
                buf -> buf.writeBlockPos(pos));
        GuomanMod.LOGGER.debug("[七侠] {} 打开锻造台界面 {}", player.getGameProfile().getName(), pos);
    }

    public BlockPos pos() {
        return pos;
    }

    /**
     * 当前锁住的格子编号，-1 表示没锁。
     *
     * <p>读的是数据槽而不是本地字段：服务端与客户端拿到的必须是同一个数，
     * 锁住之后客户端也得画得出来、也得拿不动。
     */
    public int lockedSlot() {
        return data.get(DATA_LOCK);
    }

    /** 服务端收到锁包后落到这里：编号越界就当成解锁。 */
    public void setLockedSlot(int slot) {
        int value = (slot >= 0 && slot < LOCKABLE_SLOTS) ? slot : -1;
        data.set(DATA_LOCK, value);
    }

    public boolean isLocked(int index) {
        return lockedSlot() == index;
    }

    public QixiaForgeBlockEntity forge() {
        return container instanceof QixiaForgeBlockEntity forge ? forge : null;
    }

    // ------------------------------------------------------------------ 同步

    /**
     * 每 tick 由原版调用：先把状态灌进数据槽，再让父类把变化推给客户端。
     *
     * <p>为什么不用自定义包：菜单数据槽是原版自带的双向同步，断线、跨维度、重连都替我们处理了；
     * 自己发包反而要额外处理"界面开着但方块被拆了"这类边界。
     */
    @Override
    public void broadcastChanges() {
        QixiaForgeBlockEntity forge = forge();
        if (forge != null) {
            refresh(forge);
        }
        super.broadcastChanges();
    }

    private void refresh(QixiaForgeBlockEntity forge) {
        data.set(0, forge.pendingCount());
        data.set(1, forge.hits());
        data.set(2, forge.materialOrdinal());
        data.set(3, forge.filledCountPublic());

        QixiaForgeMaterial[] mats = new QixiaForgeMaterial[4];
        boolean full = true;
        for (int i = 0; i < 4; i++) {
            ItemStack stack = forge.partCopy(i);
            mats[i] = stack.isEmpty() ? null : QixiaForgeParts.materialOf(stack);
            if (mats[i] == null) {
                full = false;
            }
        }
        if (full && identity != null) {
            data.set(4, Math.round(QixiaForgedSword.damageOf(identity, mats[0], mats[1], mats[2], mats[3])
                    * 100F));
            // 攻速是负值（−1.x），加 5 抬成正数再过数据槽，客户端读的时候减回去
            data.set(5, Math.round((QixiaForgedSword.speedOf(identity, mats[1], mats[2]) + 5F) * 100F));
            data.set(6, QixiaForgedSword.durabilityOf(mats[1], mats[2]));
            data.set(7, Math.round(QixiaForgedSword.boltFactorOf(mats[3]) * 100F));
        } else {
            for (int i = 4; i < DATA_LOCK; i++) {
                data.set(i, 0);
            }
        }
    }

    public int pendingCount() {
        return data.get(0);
    }

    public int hits() {
        return data.get(1);
    }

    public int filledCount() {
        return data.get(3);
    }

    public boolean previewReady() {
        return data.get(6) > 0;
    }

    public float previewDamage() {
        return data.get(4) / 100F;
    }

    public float previewSpeed() {
        return data.get(5) / 100F - 5F;
    }

    public int previewDurability() {
        return data.get(6);
    }

    public float previewBolt() {
        return data.get(7) / 100F;
    }

    /** 炉中料的中文名；空炉返回空串。客户端靠同一份静态材料表反查。 */
    public String pendingMaterialName() {
        int ordinal = data.get(2);
        if (ordinal < 0) {
            return "";
        }
        int i = 0;
        for (QixiaForgeMaterial material : QixiaForgeMaterial.all().values()) {
            if (i == ordinal) {
                return material.cn();
            }
            i++;
        }
        return "异铁";
    }

    /** 炉中这几份料能打出什么。 */
    public QixiaForgeParts.Kind pendingKind() {
        int ordinal = data.get(2);
        if (ordinal < 0) {
            return null;
        }
        int i = 0;
        QixiaForgeMaterial material = QixiaForgeMaterial.FOREIGN;
        for (QixiaForgeMaterial m : QixiaForgeMaterial.all().values()) {
            if (i == ordinal) {
                material = m;
                break;
            }
            i++;
        }
        return QixiaForgeBlockEntity.kindFor(material, pendingCount());
    }

    // ------------------------------------------------------------------ 槽位规则

    private final class MaterialSlot extends Slot {
        MaterialSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !isLocked(SLOT_MATERIAL) && QixiaForgeMaterial.of(stack) != null;
        }

        @Override
        public boolean mayPickup(Player player) {
            return !isLocked(SLOT_MATERIAL);
        }

        /** v16.17：料槽按玩家要求放到 64 一叠（原来卡在 8），一次「投料」仍只吸一份。 */
        @Override
        public int getMaxStackSize() {
            return 64;
        }
    }

    private final class PartSlot extends Slot {
        private final QixiaForgeParts.Kind kind;
        private final int index;

        PartSlot(Container container, int index, int x, int y, QixiaForgeParts.Kind kind) {
            super(container, index, x, y);
            this.kind = kind;
            this.index = index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !isLocked(index) && QixiaForgeParts.kindOf(stack) == kind;
        }

        @Override
        public boolean mayPickup(Player player) {
            return !isLocked(index);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        // 锁住的格子不许被 shift 抽走（mayPickup 只管鼠标那一手，连点搬移是另一条路）
        if (isLocked(index)) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < QixiaForgeBlockEntity.SLOTS) {
            if (!moveItemStackTo(stack, QixiaForgeBlockEntity.SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            QixiaForgeParts.Kind kind = QixiaForgeParts.kindOf(stack);
            if (kind != null) {
                int seat = 1 + kind.ordinal();
                if (!moveItemStackTo(stack, seat, seat + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (QixiaForgeMaterial.of(stack) != null) {
                if (!moveItemStackTo(stack, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
