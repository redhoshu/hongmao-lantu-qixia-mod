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
 * 酒缸的容器菜单（v16.29）。
 *
 * <p>缸里不再有粮、曲、味：那些进了蒸馏塔。这里只有一格——放碗或瓶，
 * 加一条读数（还剩多少 mB、哪一味）。按子三个：灌、倾、开坛。
 */
public final class QixiaBrewMenu extends AbstractContainerMenu {

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaBrewMenu>> TYPE =
            GuomanRegistries.MENUS.register("qixia_brew_keg",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new QixiaBrewMenu(id, inv, buf)));

    public static final int W = 248;
    public static final int H = 214;

    public static final int INV_X = 16;
    public static final int INV_Y = 122;
    public static final int HOTBAR_Y = 178;

    public static final int VESSEL_X = 112;
    public static final int ROW_Y = 40;

    private static final int DATA_SIZE = 6;

    private final Container container;
    private final SimpleContainerData data = new SimpleContainerData(DATA_SIZE);
    private final BlockPos pos;

    public QixiaBrewMenu(int id, Inventory inventory, ServerPlayer player, BlockPos pos) {
        super(TYPE.get(), id);
        this.pos = pos;
        BlockEntity be = player.level().getBlockEntity(pos);
        this.container = be instanceof QixiaBrewBlockEntity keg ? keg
                : new SimpleContainer(QixiaBrewBlockEntity.SLOTS);
        addSlots(inventory);
        addDataSlots(data);
    }

    public QixiaBrewMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(TYPE.get(), id);
        this.pos = buf.readBlockPos();
        this.container = new SimpleContainer(QixiaBrewBlockEntity.SLOTS);
        addSlots(inventory);
        addDataSlots(data);
    }

    private void addSlots(Inventory inventory) {
        addSlot(new VesselSlot(container, 0, VESSEL_X, ROW_Y));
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
        if (!(player.level().getBlockEntity(pos) instanceof QixiaBrewBlockEntity)) {
            return;
        }
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new QixiaBrewMenu(id, inv, (ServerPlayer) p, pos),
                        Component.literal("酒缸")),
                buf -> buf.writeBlockPos(pos));
        GuomanMod.LOGGER.debug("[七侠] {} 打开酒缸 {}", player.getGameProfile().getName(), pos);
    }

    /** 离线样本：界面自检用。 */
    public static QixiaBrewMenu demo(Inventory inventory) {
        SimpleContainer sample = new SimpleContainer(QixiaBrewBlockEntity.SLOTS);
        sample.setItem(0, new ItemStack(net.minecraft.world.item.Items.BOWL, 2));
        QixiaBrewMenu menu = new QixiaBrewMenu(-1, inventory, sample);
        menu.data.set(0, 6000);
        menu.data.set(1, 0);
        menu.data.set(2, 1);
        return menu;
    }

    private QixiaBrewMenu(int id, Inventory inventory, SimpleContainer sample) {
        super(TYPE.get(), id);
        this.pos = BlockPos.ZERO;
        this.container = sample;
        addSlots(inventory);
        addDataSlots(data);
    }

    public QixiaBrewBlockEntity keg() {
        return container instanceof QixiaBrewBlockEntity keg ? keg : null;
    }

    public BlockPos pos() {
        return pos;
    }

    @Override
    public void broadcastChanges() {
        QixiaBrewBlockEntity keg = keg();
        if (keg != null) {
            data.set(0, keg.amount());
            data.set(1, wineIndex(keg.wineId()));
            data.set(2, keg.isOpen() ? 1 : 0);
            data.set(3, keg.tier().ordinal());
            data.set(4, keg.ageLeft());
            data.set(5, keg.refined() ? 1 : 0);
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

    /** 缸里还剩多少 mB。 */
    public int amount() {
        return data.get(0);
    }

    /** 这口缸装多少：按级数算，客户端不需要另传。 */
    public int capacity() {
        return tier().capacityMb();
    }

    public QixiaVatTier tier() {
        int ordinal = data.get(3);
        QixiaVatTier[] all = QixiaVatTier.values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : QixiaVatTier.CLAY;
    }

    /** 精酿还剩多少 tick；已精酿为 0。 */
    public int ageLeft() {
        return data.get(4);
    }

    public boolean refined() {
        return data.get(5) != 0;
    }

    public boolean open() {
        return data.get(2) != 0;
    }

    /** 缸里那味酒的中文名；空缸返回空串。 */
    public String wineName() {
        int index = data.get(1);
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

    /** 缸里那味酒的色；空缸给浊酒色。 */
    public int wineColor() {
        int index = data.get(1);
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

    /** 这一格只收碗和瓶。 */
    private static final class VesselSlot extends Slot {
        VesselSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return QixiaWineVessels.isVessel(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 16;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < QixiaBrewBlockEntity.SLOTS) {
            if (!moveItemStackTo(stack, QixiaBrewBlockEntity.SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, 1, false)) {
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
