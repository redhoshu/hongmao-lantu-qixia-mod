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
 * 炼丹炉的容器菜单（v16.10）：照熔炉的版式——三味药、下面的炭、右边成丹，
 * 中间一条火候箭头、炭槽旁边一簇火。
 *
 * <p>为什么要改成槽位：v14 那版是"右键一味一味丢"，炉里有什么、还差哪味全靠聊天栏刷字，
 * 丢错一味还得把整个炉子拆了才能拿回来。槽位化以后能看、能取、能换，跟原版熔炉一个手感。
 */
public final class QixiaDanMenu extends AbstractContainerMenu {

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaDanMenu>> TYPE =
            GuomanRegistries.MENUS.register("qixia_dan",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new QixiaDanMenu(id, inv, buf)));

    /** 界面尺寸与三处槽位坐标（Screen 与容器共用一份）。v16.11 换成 200×222 的武侠风面板。 */
    public static final int W = 200;
    public static final int H = 222;
    public static final int INV_X = 20;
    public static final int INV_Y = 140;
    public static final int HOTBAR_Y = 198;

    public static final int[] MED_X = {28, 50, 72};
    public static final int[] MED_Y = {22, 22, 22};
    public static final int FUEL_X = 28;
    public static final int FUEL_Y = 54;
    public static final int OUT_X = 132;
    public static final int OUT_Y = 24;

    /** 火与箭头的落点，跟底图上画的火/箭对齐。 */
    public static final int FLAME_X = 52;
    public static final int FLAME_Y = 56;
    public static final int ARROW_X = 96;
    public static final int ARROW_Y = 26;

    // 数据槽：0 火候千分 / 1 火剩余 / 2 火总量 / 3 品级 / 4 已成炉数 / 5 升品所需
    //        6 在炼丹方序号 / 7 是否在炼 / 8 药齐了但没炭
    private static final int DATA_SIZE = 10;
    private static final int DATA_LOCK = 9;
    /** 能上锁的格子：三味药 0..2 + 炭槽 3（成丹槽不锁）。 */
    public static final int LOCKABLE_SLOTS = 4;

    private final Container container;
    private final SimpleContainerData data = new SimpleContainerData(DATA_SIZE);
    private final BlockPos pos;

    /** 服务端：绑到方块实体上。 */
    public QixiaDanMenu(int id, Inventory inventory, ServerPlayer player, BlockPos pos) {
        super(TYPE.get(), id);
        this.pos = pos;
        BlockEntity be = player.level().getBlockEntity(pos);
        this.container = be instanceof QixiaAlchemyFurnaceEntity furnace
                ? furnace : new SimpleContainer(QixiaAlchemyFurnaceEntity.SLOTS);
        addSlots(inventory);
        addDataSlots(data);
        // 数据槽默认 0 是「三味药第一格锁住」，先填 -1 才是「都没锁」
        data.set(DATA_LOCK, -1);
    }

    /** 客户端：容器只是接同步的空壳。 */
    public QixiaDanMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(TYPE.get(), id);
        this.pos = buf.readBlockPos();
        this.container = new SimpleContainer(QixiaAlchemyFurnaceEntity.SLOTS);
        addSlots(inventory);
        addDataSlots(data);
        // 数据槽默认 0 是「三味药第一格锁住」，先填 -1 才是「都没锁」
        data.set(DATA_LOCK, -1);
    }

    /** 离线样本：界面自检用。 */
    private QixiaDanMenu(int id, Inventory inventory, SimpleContainer sample) {
        super(TYPE.get(), id);
        this.pos = BlockPos.ZERO;
        this.container = sample;
        addSlots(inventory);
        addDataSlots(data);
        // 数据槽默认 0 是「三味药第一格锁住」，先填 -1 才是「都没锁」
        data.set(DATA_LOCK, -1);
    }

    public static QixiaDanMenu demo(Inventory inventory) {
        SimpleContainer sample = new SimpleContainer(QixiaAlchemyFurnaceEntity.SLOTS);
        sample.setItem(0, new ItemStack(net.minecraft.world.item.Items.AMETHYST_SHARD, 1));
        sample.setItem(1, new ItemStack(net.minecraft.world.item.Items.HONEYCOMB, 1));
        sample.setItem(2, new ItemStack(net.minecraft.world.item.Items.GLOW_BERRIES, 1));
        sample.setItem(QixiaAlchemyFurnaceEntity.SLOT_FUEL, new ItemStack(net.minecraft.world.item.Items.COAL, 3));
        sample.setItem(QixiaAlchemyFurnaceEntity.SLOT_OUT,
                new ItemStack(QixiaPills.ZHENQI_DAN.get(), 2));
        QixiaDanMenu menu = new QixiaDanMenu(-1, inventory, sample);
        menu.data.set(0, 460);
        menu.data.set(1, 900);
        menu.data.set(2, 1600);
        menu.data.set(3, 2);
        menu.data.set(4, 4);
        menu.data.set(5, 6);
        menu.data.set(6, 0);
        menu.data.set(7, 1);
        return menu;
    }

    public static void init() {
    }

    private void addSlots(Inventory inventory) {
        for (int i = 0; i < 3; i++) {
            addSlot(new MedSlot(container, i, MED_X[i], MED_Y[i]));
        }
        addSlot(new FuelSlot(container, QixiaAlchemyFurnaceEntity.SLOT_FUEL, FUEL_X, FUEL_Y));
        addSlot(new OutputSlot(container, QixiaAlchemyFurnaceEntity.SLOT_OUT, OUT_X, OUT_Y));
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

    /** 打开界面。 */
    public static void open(ServerPlayer player, BlockPos pos) {
        if (!(player.level().getBlockEntity(pos) instanceof QixiaAlchemyFurnaceEntity)) {
            return;
        }
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new QixiaDanMenu(id, inv, (ServerPlayer) p, pos),
                        Component.literal("九窍金丹炉")),
                buf -> buf.writeBlockPos(pos));
        GuomanMod.LOGGER.debug("[七侠] {} 打开丹炉界面 {}", player.getGameProfile().getName(), pos);
    }

    public BlockPos pos() {
        return pos;
    }

    /** 当前锁住的格子，-1 表示没锁。锁态走数据槽，服务端与客户端同一个数。 */
    public int lockedSlot() {
        return data.get(DATA_LOCK);
    }

    public void setLockedSlot(int slot) {
        int value = (slot >= 0 && slot < LOCKABLE_SLOTS) ? slot : -1;
        data.set(DATA_LOCK, value);
    }

    public boolean isLocked(int index) {
        return lockedSlot() == index;
    }

    // ------------------------------------------------------------------ 同步

    @Override
    public void broadcastChanges() {
        QixiaAlchemyFurnaceEntity furnace = furnace();
        if (furnace != null) {
            data.set(0, furnace.progressPermille());
            data.set(1, furnace.burnLeft());
            data.set(2, furnace.burnTotal());
            data.set(3, furnace.grade());
            data.set(4, furnace.doneCount());
            data.set(5, furnace.toNext());
            data.set(6, furnace.danOrdinal());
            data.set(7, furnace.busy() ? 1 : 0);
            data.set(8, furnace.readyNoFuel() ? 1 : 0);
        }
        super.broadcastChanges();
    }

    public QixiaAlchemyFurnaceEntity furnace() {
        return container instanceof QixiaAlchemyFurnaceEntity furnace ? furnace : null;
    }

    // ------------------------------------------------------------------ 读数

    public float progress() {
        return data.get(0) / 1000.0F;
    }

    public float burnProgress() {
        int total = data.get(2);
        return total <= 0 ? 0F : Math.min(1F, data.get(1) / (float) total);
    }

    public boolean burning() {
        return data.get(1) > 0;
    }

    public boolean active() {
        return data.get(7) != 0;
    }

    public int grade() {
        return data.get(3);
    }

    public int done() {
        return data.get(4);
    }

    public int toNext() {
        return data.get(5);
    }

    /** 在炼的丹名；没在炼返回空串。 */
    public String danName() {
        int ordinal = data.get(6);
        return ordinal >= 0 && ordinal < QixiaDanFang.ALL.size()
                ? QixiaDanFang.ALL.get(ordinal).cn() : "";
    }

    /** 药齐了但没炭。 */
    public boolean readyNoFuel() {
        return data.get(8) != 0;
    }

    /** 炭槽空了没有（界面用来提示"缺炭"）。 */
    public boolean fuelEmpty() {
        return slots.get(3).getItem().isEmpty();
    }

    // ------------------------------------------------------------------ 槽位规则

    private final class MedSlot extends Slot {
        private final int index;

        MedSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.index = index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !isLocked(index) && QixiaDanFang.materialOf(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return !isLocked(index);
        }

        /** v16.17：药槽按玩家要求放到 64 一叠（原来卡在 8）。 */
        @Override
        public int getMaxStackSize() {
            return 64;
        }
    }

    private final class FuelSlot extends Slot {
        private final int index;

        FuelSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.index = index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !isLocked(index) && QixiaAlchemyFurnaceEntity.fuelTicks(stack) > 0;
        }

        @Override
        public boolean mayPickup(Player player) {
            return !isLocked(index);
        }

        /** 炭槽同理放到 64（原来卡在 4）。 */
        @Override
        public int getMaxStackSize() {
            return 64;
        }
    }

    private static final class OutputSlot extends Slot {
        OutputSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        // 锁住的格子不许被 shift 搬走
        if (isLocked(index)) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int machineSlots = QixiaAlchemyFurnaceEntity.SLOTS;
        if (index < machineSlots) {
            if (!moveItemStackTo(stack, machineSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (QixiaDanFang.materialOf(stack)) {
            if (!moveItemStackTo(stack, 0, 3, false)) {
                return ItemStack.EMPTY;
            }
        } else if (QixiaAlchemyFurnaceEntity.fuelTicks(stack) > 0) {
            if (!moveItemStackTo(stack, 3, 4, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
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
