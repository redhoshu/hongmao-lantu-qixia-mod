package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * 铭剑台的石面（v11 / v16.42.7 加真气池）。
 *
 * <p>两格：剑、铭石。刻一道要几块石就是几级，所以"等级"不是一个数字，是你亲手放上去几块。
 * 台子不记等级，只认手上这一堆石头——这样刻完石就没了，不能反复试。
 *
 * <p>刻字要烧真气。砧子里存着一池，池子不会自己满：要么空手潜行按台，把自个儿的
 * 内力灌进去；要么往里丢一颗真气丹。池子空了，石头摆在上面也刻不动。
 *
 * <p>换铭要先擦。擦掉的字回不来，石头也不退：刻上去容易，磨下来难。
 */
public class QixiaInscribeTableBlockEntity extends BlockEntity implements Container, ContainerData {

    /** 0 剑 / 1 铭石。 */
    public static final int SLOTS = 2;

    /** 池子上限。刻满一把剑（五道铭、每道三级）要 750，所以一池不够，中途得再灌。 */
    public static final int QI_MAX = 600;
    /** 每提升一级铭所烧的真气。 */
    public static final int QI_PER_LEVEL = 50;
    /** 一颗真气丹能入池多少。 */
    public static final int QI_PER_PILL = 150;
    /** 一点内力能换几点真气。 */
    public static final int QI_PER_NEILI = 2;

    private final ItemStack[] slots = new ItemStack[SLOTS];
    private int qi = 0;

    public QixiaInscribeTableBlockEntity(BlockPos pos, BlockState state) {
        super(QixiaInscribeTable.BE.get(), pos, state);
        for (int i = 0; i < SLOTS; i++) {
            slots[i] = ItemStack.EMPTY;
        }
    }

    // ------------------------------------------------------------------ 真气池

    public int qi() {
        return qi;
    }

    public int qiMax() {
        return QI_MAX;
    }

    public boolean qiFull() {
        return qi >= QI_MAX;
    }

    public void setQi(int value) {
        int v = Math.max(0, Math.min(QI_MAX, value));
        if (v == qi) {
            return;
        }
        qi = v;
        setChanged();
    }

    /** 加真气，返回实际加进去多少（满了会截断）。 */
    public int addQi(int amount) {
        int before = qi;
        setQi(qi + amount);
        return qi - before;
    }

    /** 扣真气；不够就一点不扣，返回 false。 */
    public boolean spendQi(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (qi < amount) {
            return false;
        }
        setQi(qi - amount);
        return true;
    }

    /** 丢一颗真气丹进池。 */
    public void chargeByPill(ItemStack pill, Player player) {
        if (qiFull()) {
            say(player, "池中真气已满，丹放进去也是白烧。", ChatFormatting.GRAY);
            return;
        }
        int gain = addQi(QI_PER_PILL);
        if (!player.getAbilities().instabuild) {
            pill.shrink(1);
        }
        if (level != null && !level.isClientSide) {
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.4F);
        }
        say(player, "真气丹入池 ＋" + gain + "，现 " + qi + " / " + QI_MAX + "。", ChatFormatting.AQUA);
    }

    /** 把自己丹田里的内力全灌进池子。 */
    public void chargeByNeili(net.minecraft.server.level.ServerPlayer player) {
        int mine = QixiaQi.get(player);
        if (mine <= 0) {
            say(player, "丹田空了，无气可灌。", ChatFormatting.GRAY);
            return;
        }
        if (qiFull()) {
            say(player, "池中真气已满。", ChatFormatting.GRAY);
            return;
        }
        QixiaQi.set(player, 0);
        int gain = addQi(mine * QI_PER_NEILI);
        if (level != null && !level.isClientSide) {
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.CONDUIT_ACTIVATE,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 1.6F);
        }
        say(player, "内力尽注：丹田 " + mine + " → 池 ＋" + gain + "，现 "
                + qi + " / " + QI_MAX + "。", ChatFormatting.AQUA);
    }

    // ------------------------------------------------------------------ 放置

    public void putSword(ItemStack held, Player player) {
        if (!slots[0].isEmpty()) {
            give(player, slots[0]);
            slots[0] = ItemStack.EMPTY;
            setChanged();
        }
        ItemStack one = held.copyWithCount(1);
        slots[0] = one;
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        setChanged();
    }

    public void putStone(ItemStack held, Player player) {
        QixiaInscribes.Mark mark = QixiaInscribes.stoneOf(held);
        if (mark == null) {
            return;
        }
        if (!slots[1].isEmpty() && QixiaInscribes.stoneOf(slots[1]) != mark) {
            give(player, slots[1]);
            slots[1] = ItemStack.EMPTY;
        }
        ItemStack one = held.copyWithCount(1);
        if (slots[1].isEmpty()) {
            slots[1] = one;
        } else {
            slots[1].grow(1);
        }
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        setChanged();
        say(player, "放上刻石：此石刻「" + mark.cn() + "」，够 " + slots[1].getCount() + " 级。",
                ChatFormatting.GRAY);
    }

    // ------------------------------------------------------------------ 按钮

    public void action(String key, Player player) {
        switch (key) {
            case "engrave" -> engrave(player);
            case "erase" -> erase(player);
            case "clear" -> clear(player);
            default -> {
            }
        }
    }

    private void engrave(Player player) {
        ItemStack sword = slots[0];
        if (!QixiaForgedSword.isForged(sword)) {
            say(player, "需自锻之剑。", ChatFormatting.RED);
            return;
        }
        QixiaInscribes.Mark mark = QixiaInscribes.stoneOf(slots[1]);
        if (mark == null || slots[1].isEmpty()) {
            say(player, "右格空着。", ChatFormatting.RED);
            return;
        }
        int stones = Math.min(3, slots[1].getCount());
        // v16.41：字认剑。刻错了字，字不认剑，不给刻。
        if (!QixiaInscribes.fits(sword, mark)) {
            say(player, "「" + mark.cn() + "」只刻于 " + mark.swordText() + "，这把是 "
                    + (QixiaInscribes.identityOf(sword) == null ? "无名剑"
                    : QixiaInscribes.identityOf(sword).swordCn()) + "。", ChatFormatting.RED);
            return;
        }
        Map<String, Integer> marks = QixiaInscribes.marksOf(sword);
        int have = marks.getOrDefault(mark.id(), 0);
        if (have >= QixiaInscribes.MAX_LEVEL) {
            say(player, "「" + mark.cn() + "」刻满了，再刻伤剑。", ChatFormatting.GOLD);
            return;
        }
        if (have == 0 && marks.size() >= QixiaInscribes.MAX_MARKS) {
            say(player, "五道已满。", ChatFormatting.RED);
            return;
        }
        int target = Math.min(QixiaInscribes.MAX_LEVEL, have + stones);
        int used = target - have;
        // 刻字烧真气：所有校验都过了才扣，失败一分不烧
        int cost = used * QI_PER_LEVEL;
        if (!spendQi(cost)) {
            say(player, "真气不足：「" + mark.cn() + "」这一笔要 " + cost
                    + "，池中只有 " + qi + "。潜行空手按台灌内力，或投一颗真气丹。", ChatFormatting.RED);
            return;
        }
        marks.put(mark.id(), target);
        sword.set(QixiaInscribes.INSCRIPTIONS, QixiaInscribes.raw(marks));
        slots[1].shrink(used);
        if (slots[1].isEmpty()) {
            slots[1] = ItemStack.EMPTY;
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.9F, 0.85F);
        }
        say(player, "刻「" + mark.cn() + "」" + QixiaInscribes.roman(target)
                + "：" + mark.levelText(target) + "　§b-" + cost + " 真气", mark.color());
    }

    private void erase(Player player) {
        ItemStack sword = slots[0];
        if (!QixiaForgedSword.isForged(sword)) {
            say(player, "没有剑可磨。", ChatFormatting.GRAY);
            return;
        }
        if (sword.get(QixiaInscribes.INSCRIPTIONS) == null
                || sword.get(QixiaInscribes.INSCRIPTIONS).isBlank()) {
            say(player, "剑脊上本来就没字。", ChatFormatting.GRAY);
            return;
        }
        sword.remove(QixiaInscribes.INSCRIPTIONS);
        setChanged();
        if (level != null && !level.isClientSide) {
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.GRINDSTONE_USE,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.9F, 0.9F);
        }
        say(player, "磨平。", ChatFormatting.DARK_GRAY);
    }

    private void clear(Player player) {
        boolean any = false;
        for (int i = 0; i < SLOTS; i++) {
            if (!slots[i].isEmpty()) {
                give(player, slots[i]);
                slots[i] = ItemStack.EMPTY;
                any = true;
            }
        }
        setChanged();
        if (!any) {
            say(player, "台面上空的。", ChatFormatting.GRAY);
        }
    }

    // ------------------------------------------------------------------ 给菜单读

    /** 台上这把剑上刻了几道，以及剑本身是不是锻剑。 */
    public ItemStack sword() {
        return slots[0];
    }

    public ItemStack stone() {
        return slots[1];
    }

    public int stoneCount() {
        return slots[1].isEmpty() ? 0 : slots[1].getCount();
    }

    public String stoneMarkId() {
        QixiaInscribes.Mark mark = QixiaInscribes.stoneOf(slots[1]);
        return mark == null ? "" : mark.id();
    }

    // ------------------------------------------------------------------ Container

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return slots[0].isEmpty() && slots[1].isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < SLOTS ? slots[slot] : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = stack.split(amount);
        if (stack.isEmpty()) {
            slots[slot] = ItemStack.EMPTY;
        }
        setChanged();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        slots[slot] = ItemStack.EMPTY;
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot >= 0 && slot < SLOTS) {
            slots[slot] = stack;
        }
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        if (level == null || level.getBlockEntity(worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr(worldPosition.getX() + 0.5,
                worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < SLOTS; i++) {
            slots[i] = ItemStack.EMPTY;
        }
        setChanged();
    }

    private void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private void say(Player player, String text, ChatFormatting color) {
        if (player instanceof net.minecraft.server.level.ServerPlayer server) {
            QixiaNotice.push(server, Component.literal(text).withStyle(color));
        }
    }

    // ------------------------------------------------------------------ ContainerData（真气条）
    // 0 号是当前真气，1 号是池子上限；菜单用 addDataSlots 挂上去，客户端就能画条。
    // set 是空实现：真气只能由服务端扣，客户端不改。

    @Override
    public int getCount() {
        return 2;
    }

    @Override
    public int get(int index) {
        return index == 0 ? qi : QI_MAX;
    }

    @Override
    public void set(int index, int value) {
    }

    // ------------------------------------------------------------------ 存档

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("qi", qi);
        for (int i = 0; i < SLOTS; i++) {
            if (!slots[i].isEmpty()) {
                tag.put("slot" + i, slots[i].save(registries));
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        qi = Math.max(0, Math.min(QI_MAX, tag.getInt("qi")));
        for (int i = 0; i < SLOTS; i++) {
            slots[i] = tag.contains("slot" + i)
                    ? ItemStack.parseOptional(registries, tag.getCompound("slot" + i))
                    : ItemStack.EMPTY;
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) {
            for (ItemStack stack : slots) {
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(level, worldPosition.getX() + 0.5,
                            worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, stack);
                }
            }
        }
        super.setRemoved();
    }
}
