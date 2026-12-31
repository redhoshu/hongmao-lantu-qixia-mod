package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 练功木桩的面板（v16.49）。
 *
 * <p>原来穿装备靠"手持东西右键"，一次只能穿一件，也看不见身上已经有什么。
 * 这块板把六个槽一次摆开：主手、副手、头、胸、腿、脚，Shift 点一下就往合适的地方去；
 * 右边三行是实时数值——护甲、攻击力、已经还手过多少次；中间一个开关切练习 / 反击。
 *
 * <p>槽位不是另存一份容器，而是直接读写桩子身上的装备槽：面板里放进去，桩子立刻就穿着，
 * 关了面板也不会有"背包里有一份、身上又一份"的对不上。
 */
public final class QixiaDummyMenu extends AbstractContainerMenu {

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaDummyMenu>> TYPE =
            GuomanRegistries.MENUS.register("qixia_dummy",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new QixiaDummyMenu(id, inv, buf)));

    public static final int W = 208;
    public static final int H = 188;

    /** 六个装备槽，顺序与面板上的排列一致。 */
    public static final EquipmentSlot[] GEAR = {
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static final int[] SLOT_X = {10, 32, 10, 32, 10, 32};
    public static final int[] SLOT_Y = {20, 20, 42, 42, 64, 64};

    /** 背包左上角与快捷栏。 */
    public static final int INV_X = 23;
    public static final int INV_Y = 104;
    public static final int HOTBAR_Y = 162;

    /** 数据槽：0 模式、1 护甲、2 攻击力（×100）、3 还手次数。 */
    public static final int DATA_MODE = 0;
    public static final int DATA_ARMOR = 1;
    public static final int DATA_ATTACK = 2;
    public static final int DATA_COUNTER = 3;

    private final QixiaTrainingDummy dummy;
    private final SimpleContainerData data = new SimpleContainerData(4);

    /** 服务端：直接挂在实体身上。 */
    public QixiaDummyMenu(int id, Inventory inventory, QixiaTrainingDummy dummy) {
        super(TYPE.get(), id);
        this.dummy = dummy;
        addGearSlots(new GearContainer(dummy));
        addPlayerSlots(inventory);
        addDataSlots(data);
        refresh();
    }

    /** 客户端：内容由服务端下发，本地的容器只是占位。 */
    public QixiaDummyMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(TYPE.get(), id);
        this.dummy = null;
        addGearSlots(new SimpleContainer(GEAR.length));
        addPlayerSlots(inventory);
        addDataSlots(data);
    }

    public static void init() {
    }

    private void write(RegistryFriendlyByteBuf buf) {
        // 面板内容全靠槽位与数据槽同步，打开时不需要附言
    }

    public static void open(ServerPlayer player, QixiaTrainingDummy dummy) {
        QixiaDummyMenu menu = new QixiaDummyMenu(0, player.getInventory(), dummy);
        player.openMenu(new SimpleMenuProvider(
                (win, inv, p) -> new QixiaDummyMenu(win, inv, dummy),
                Component.literal("练功木桩")), menu::write);
        GuomanMod.LOGGER.debug("[七侠] {} 打开木桩面板", player.getGameProfile().getName());
    }

    // ------------------------------------------------------------------ 槽位

    private void addGearSlots(Container container) {
        for (int i = 0; i < GEAR.length; i++) {
            addSlot(new GearSlot(container, i, SLOT_X[i], SLOT_Y[i], GEAR[i]));
        }
    }

    private void addPlayerSlots(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INV_X + col * 18, HOTBAR_Y));
        }
    }

    /** 槽位按类型卡：头只能放头盔、脚只能放靴子，手槽只收单件。 */
    private static final class GearSlot extends Slot {

        private final EquipmentSlot gear;

        private GearSlot(Container container, int index, int x, int y, EquipmentSlot gear) {
            super(container, index, x, y);
            this.gear = gear;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            if (stack.getItem() instanceof ArmorItem armor) {
                return armor.getEquipmentSlot() == gear;
            }
            // 主副手：兵器、盾、单件工具；甲胄不许塞进手里
            if (gear == EquipmentSlot.MAINHAND || gear == EquipmentSlot.OFFHAND) {
                return stack.getMaxStackSize() == 1 || stack.getItem() instanceof ShieldItem;
            }
            return false;
        }
    }

    /** 把六个装备槽包装成一个容器，读写直接落到实体。 */
    private static final class GearContainer implements Container {

        private final QixiaTrainingDummy dummy;

        private GearContainer(QixiaTrainingDummy dummy) {
            this.dummy = dummy;
        }

        @Override
        public int getContainerSize() {
            return GEAR.length;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < GEAR.length; i++) {
                if (!getItem(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int index) {
            return dummy.getItemBySlot(GEAR[index]);
        }

        @Override
        public ItemStack removeItem(int index, int count) {
            ItemStack stack = getItem(index);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack out = stack.split(count);
            dummy.setItemSlot(GEAR[index], stack);
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            ItemStack stack = getItem(index);
            dummy.setItemSlot(GEAR[index], ItemStack.EMPTY);
            return stack;
        }

        @Override
        public void setItem(int index, ItemStack stack) {
            dummy.setItemSlot(GEAR[index], stack);
            dummy.setDropChance(GEAR[index], 0.0F);
        }

        @Override
        public void setChanged() {
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < GEAR.length; i++) {
                dummy.setItemSlot(GEAR[i], ItemStack.EMPTY);
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return dummy.isAlive() && player.distanceToSqr(dummy) < 64.0D;
        }
    }

    // ------------------------------------------------------------------ 数值

    private void refresh() {
        if (dummy == null) {
            return;
        }
        data.set(DATA_MODE, dummy.counterMode() ? 1 : 0);
        data.set(DATA_ARMOR, (int) Math.round(dummy.armorValue()));
        data.set(DATA_ATTACK, (int) Math.round(dummy.attackValue() * 100.0D));
        data.set(DATA_COUNTER, QixiaTrainingDummy.COUNTER_COUNT);
    }

    @Override
    public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    public boolean counterMode() {
        return data.get(DATA_MODE) == 1;
    }

    public int armor() {
        return data.get(DATA_ARMOR);
    }

    public float attack() {
        return data.get(DATA_ATTACK) / 100.0F;
    }

    public int counterCount() {
        return data.get(DATA_COUNTER);
    }

    public QixiaTrainingDummy dummy() {
        return dummy;
    }

    /** 客户端点了模式开关 → 服务端落地。 */
    public void toggleMode() {
        if (dummy != null) {
            dummy.setCounterMode(!dummy.counterMode());
            refresh();
        }
    }

    // ------------------------------------------------------------------ 搬运

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        int gearCount = GEAR.length;
        if (index < gearCount) {
            // 从身上脱下来 → 进背包
            if (!moveItemStackTo(stack, gearCount, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // 从背包往身上穿 → 找第一个收得下的槽
            int target = -1;
            for (int i = 0; i < gearCount; i++) {
                if (slots.get(i).mayPlace(stack) && !slots.get(i).hasItem()) {
                    target = i;
                    break;
                }
            }
            if (target < 0) {
                return ItemStack.EMPTY;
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
        return dummy != null && dummy.isAlive() && player.distanceToSqr(dummy) < 64.0D;
    }
}