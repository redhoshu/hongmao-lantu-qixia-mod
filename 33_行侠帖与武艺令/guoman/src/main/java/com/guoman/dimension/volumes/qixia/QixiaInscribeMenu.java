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
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 铭剑台的容器菜单（v11）。两格：剑、石。
 *
 * <p>没有数据槽：剑上的铭就在槽位同步过来的那件 ItemStack 里，
 * 客户端读组件就能画，不必再拿数据槽转一道手。
 */
public final class QixiaInscribeMenu extends AbstractContainerMenu {

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaInscribeMenu>> TYPE =
            GuomanRegistries.MENUS.register("qixia_inscribe_table",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new QixiaInscribeMenu(id, inv, buf)));

    public static final int W = 248;
    public static final int H = 214;

    public static final int INV_X = 16;
    public static final int INV_Y = 118;
    public static final int HOTBAR_Y = 176;

    public static final int SWORD_X = 34;
    public static final int STONE_X = 114;
    public static final int ROW_Y = 40;

    private final Container container;
    private final ContainerData qiData;
    private final BlockPos pos;

    public QixiaInscribeMenu(int id, Inventory inventory, ServerPlayer player, BlockPos pos) {
        super(TYPE.get(), id);
        this.pos = pos;
        BlockEntity be = player.level().getBlockEntity(pos);
        this.container = be instanceof QixiaInscribeTableBlockEntity table ? table
                : new SimpleContainer(QixiaInscribeTableBlockEntity.SLOTS);
        this.qiData = be instanceof QixiaInscribeTableBlockEntity table ? table
                : new SimpleContainerData(2);
        addDataSlots(qiData);
        addSlots(inventory);
    }

    public QixiaInscribeMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(TYPE.get(), id);
        this.pos = buf.readBlockPos();
        this.container = new SimpleContainer(QixiaInscribeTableBlockEntity.SLOTS);
        this.qiData = new SimpleContainerData(2);
        addDataSlots(qiData);
        addSlots(inventory);
    }

    private void addSlots(Inventory inventory) {
        addSlot(new SwordSlot(container, 0, SWORD_X, ROW_Y));
        addSlot(new StoneSlot(container, 1, STONE_X, ROW_Y));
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
        if (!(player.level().getBlockEntity(pos) instanceof QixiaInscribeTableBlockEntity)) {
            return;
        }
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new QixiaInscribeMenu(id, inv, (ServerPlayer) p, pos),
                        Component.literal("铭剑台")),
                buf -> buf.writeBlockPos(pos));
        GuomanMod.LOGGER.debug("[七侠] {} 打开铭剑台 {}", player.getGameProfile().getName(), pos);
    }

    /** 离线样本：界面自检用，剑上先刻好三道铭。 */
    public static QixiaInscribeMenu demo(Inventory inventory) {
        SimpleContainer sample = new SimpleContainer(QixiaInscribeTableBlockEntity.SLOTS);
        ItemStack sword = QixiaForgedSword.forge(QixiaIdentity.HONGMAO,
                QixiaForgeMaterial.FOREIGN.id() + "|" + QixiaForgeMaterial.FOREIGN.id() + "|"
                        + QixiaForgeMaterial.FOREIGN.id() + "|" + QixiaForgeMaterial.FOREIGN.id(),
                QixiaForgeMaterial.FOREIGN, QixiaForgeMaterial.FOREIGN,
                QixiaForgeMaterial.FOREIGN, QixiaForgeMaterial.FOREIGN);
        sword.set(QixiaInscribes.INSCRIPTIONS, "duanjin:2,chengyun:1,yinxue:1");
        sample.setItem(0, sword);
        sample.setItem(1, QixiaInscribes.stone("liehuo"));
        QixiaInscribeMenu menu = new QixiaInscribeMenu(-1, inventory, sample);
        return menu;
    }

    private QixiaInscribeMenu(int id, Inventory inventory, SimpleContainer sample) {
        super(TYPE.get(), id);
        this.pos = BlockPos.ZERO;
        this.container = sample;
        SimpleContainerData demo = new SimpleContainerData(2);
        demo.set(0, 320);
        demo.set(1, QixiaInscribeTableBlockEntity.QI_MAX);
        this.qiData = demo;
        addDataSlots(qiData);
        addSlots(inventory);
    }

    public QixiaInscribeTableBlockEntity table() {
        return container instanceof QixiaInscribeTableBlockEntity table ? table : null;
    }

    /** 池中真气（客户端也能读，靠数据槽同步）。 */
    public int qi() {
        return qiData.get(0);
    }

    public int qiMax() {
        int m = qiData.get(1);
        return m > 0 ? m : QixiaInscribeTableBlockEntity.QI_MAX;
    }

    public BlockPos pos() {
        return pos;
    }

    /** 台上这把剑（客户端也能读到，带组件）。 */
    public ItemStack sword() {
        return container.getItem(0);
    }

    public ItemStack stone() {
        return container.getItem(1);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < QixiaInscribeTableBlockEntity.SLOTS) {
            if (!moveItemStackTo(stack, QixiaInscribeTableBlockEntity.SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            int target = QixiaInscribes.stoneOf(stack) != null ? 1 : 0;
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

    private static final class SwordSlot extends Slot {
        SwordSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return QixiaForgedSword.isForged(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private static final class StoneSlot extends Slot {
        StoneSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return QixiaInscribes.stoneOf(stack) != null;
        }

        @Override
        public int getMaxStackSize() {
            return 3;
        }
    }
}
