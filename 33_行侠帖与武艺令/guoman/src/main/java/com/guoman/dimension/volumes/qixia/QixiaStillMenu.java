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
 * 蒸馏塔的菜单（v16.29）。
 *
 * <p>四格：粮、曲、味、器。中间一条进度，分两段走——发、蒸。底下两个按子：灌器、清料。
 * 界面只报状态，怎么摆塔写在书里。
 */
public final class QixiaStillMenu extends AbstractContainerMenu {

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaStillMenu>> TYPE =
            GuomanRegistries.MENUS.register("qixia_still",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new QixiaStillMenu(id, inv, buf)));

    public static final int W = 248;
    public static final int H = 214;

    public static final int INV_X = 16;
    public static final int INV_Y = 122;
    public static final int HOTBAR_Y = 178;

    public static final int GRAIN_X = 22;
    public static final int QU_X = 62;
    public static final int FLAVOR_X = 102;
    public static final int OUT_X = 162;
    public static final int ROW_Y = 40;

    private static final int DATA_SIZE = 8;

    private final Container container;
    private final SimpleContainerData data = new SimpleContainerData(DATA_SIZE);
    private final BlockPos pos;

    public QixiaStillMenu(int id, Inventory inventory, ServerPlayer player, BlockPos pos) {
        super(TYPE.get(), id);
        this.pos = pos;
        BlockEntity be = player.level().getBlockEntity(pos);
        this.container = be instanceof QixiaStillBlockEntity still ? still
                : new SimpleContainer(QixiaStillBlockEntity.SLOTS);
        addSlots(inventory);
        addDataSlots(data);
    }

    public QixiaStillMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(TYPE.get(), id);
        this.pos = buf.readBlockPos();
        this.container = new SimpleContainer(QixiaStillBlockEntity.SLOTS);
        addSlots(inventory);
        addDataSlots(data);
    }

    private void addSlots(Inventory inventory) {
        addSlot(new BatchSlot(0, GRAIN_X));
        addSlot(new BatchSlot(1, QU_X));
        addSlot(new BatchSlot(2, FLAVOR_X));
        addSlot(new VesselSlot(container, 3, OUT_X, ROW_Y));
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

    public static void open(ServerPlayer player, BlockPos pos) {
        if (!(player.level().getBlockEntity(pos) instanceof QixiaStillBlockEntity)) {
            return;
        }
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new QixiaStillMenu(id, inv, (ServerPlayer) p, pos),
                        Component.literal("蒸馏塔")),
                buf -> buf.writeBlockPos(pos));
        GuomanMod.LOGGER.debug("[七侠] {} 打开蒸馏塔 {}", player.getGameProfile().getName(), pos);
    }

    /** 离线样本：界面自检用。 */
    public static QixiaStillMenu demo(Inventory inventory) {
        SimpleContainer sample = new SimpleContainer(QixiaStillBlockEntity.SLOTS);
        sample.setItem(0, new ItemStack(net.minecraft.world.item.Items.WHEAT, 3));
        sample.setItem(1, QixiaWines.qu());
        sample.setItem(2, new ItemStack(net.minecraft.world.item.Items.HONEYCOMB));
        sample.setItem(3, new ItemStack(QixiaWineVessels.BOWL.get(), 2));
        QixiaStillMenu menu = new QixiaStillMenu(-1, inventory, sample);
        menu.data.set(0, 240);
        menu.data.set(1, 2);
        menu.data.set(2, 1800);
        menu.data.set(3, 3);
        menu.data.set(4, 1);
        menu.data.set(5, 0);
        return menu;
    }

    private QixiaStillMenu(int id, Inventory inventory, SimpleContainer sample) {
        super(TYPE.get(), id);
        this.pos = BlockPos.ZERO;
        this.container = sample;
        addSlots(inventory);
        addDataSlots(data);
    }

    public QixiaStillBlockEntity still() {
        return container instanceof QixiaStillBlockEntity still ? still : null;
    }

    public BlockPos pos() {
        return pos;
    }

    @Override
    public void broadcastChanges() {
        QixiaStillBlockEntity still = still();
        if (still != null) {
            data.set(0, still.left());
            data.set(1, still.stage());
            data.set(2, still.outTank().getFluidAmount());
            data.set(3, wineIndex(still.wineId()));
            data.set(4, still.lit() ? 1 : 0);
            data.set(5, faultCode(still.fault()));
            data.set(6,still.reserve());
            data.set(7,still.blocked()?1:0);
        }
        super.broadcastChanges();
    }

    private static int wineIndex(String id) {
        int i = 0;
        for (String key : QixiaWines.all().keySet()) {
            if (key.equals(id)) {
                return i;
            }
            i++;
        }
        return -1;
    }

    private static int faultCode(String fault) {
        if (fault == null || fault.isEmpty()) {
            return 0;
        }
        return switch (fault) {
            case QixiaStillStructure.NO_FURNACE -> 2;
            case QixiaStillStructure.CLOGGED -> 3;
            default -> 1;
        };
    }

    public int left() {
        return data.get(0);
    }

    public int stage() {
        return data.get(1);
    }

    public int stageTicks() {
        return stage() == QixiaStillBlockEntity.DISTILLING
                ? QixiaStillBlockEntity.DISTILL_TICKS : QixiaStillBlockEntity.FERMENT_TICKS;
    }

    public int outAmount() {
        return data.get(2);
    }

    public int outCapacity() {
        return QixiaStillBlockEntity.OUT_MB;
    }

    public int reserve(){ return data.get(6); }
    public boolean blocked(){ return data.get(7)!=0; }
    public boolean lit() {
        return data.get(4) != 0;
    }

    public int fault() {
        return data.get(5);
    }

    /** 这一批出什么酒；空串表示还没定。 */
    public String wineName() {
        int index = data.get(3);
        if (index < 0) {
            return "";
        }
        int i = 0;
        for (QixiaWines.Wine wine : QixiaWines.all().values()) {
            if (i == index) {
                return wine.cn();
            }
            i++;
        }
        return "";
    }

    public int wineColor() {
        int index = data.get(3);
        if (index < 0) {
            return 0xFFB9A476;
        }
        int i = 0;
        for (QixiaWines.Wine wine : QixiaWines.all().values()) {
            if (i == index) {
                return wine.color();
            }
            i++;
        }
        return 0xFFB9A476;
    }

    /** 头三格收粮、曲、味；第四格只收碗和瓶。 */
    private final class BatchSlot extends Slot {
        BatchSlot(int i,int x) { super(QixiaStillMenu.this.container,i,x,ROW_Y); }
        @Override public boolean mayPickup(Player player) { return stage()==0; }
        @Override public boolean mayPlace(ItemStack stack) {
            return stage()==0 && switch(getContainerSlot()) {
                case 0 -> QixiaWines.isGrain(stack);
                case 1 -> stack.is(QixiaWines.QU.get());
                default -> QixiaWines.isFlavor(stack);
            };
        }
    }

    private static final class VesselSlot extends Slot {
        VesselSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return QixiaWineVessels.isEmptyVessel(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 16;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index<0 || index>=slots.size() || (index<3 && stage()!=0)) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < QixiaStillBlockEntity.SLOTS) {
            if (!moveItemStackTo(stack, QixiaStillBlockEntity.SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            int target;
            if (QixiaWines.isGrain(stack)) {
                target = 0;
            } else if (stack.is(QixiaWines.QU.get())) {
                target = 1;
            } else if (QixiaWineVessels.isVessel(stack)) {
                target = 3;
            } else {
                target = 2;
            }
            if (!moveItemStackTo(stack, target, target + 1, false)) {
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
