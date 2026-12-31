package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.Echoes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 炼丹炉的炉膛（v14.0，v16.10 改成熔炉式槽位）。
 *
 * <p>v14 那版是"右键一味一味往里丢、凑齐自己起火"，玩家看不见炉里到底有哪几味、还差什么，
 * 也没法把料拿出来改。v16.10 换成熔炉那套：三味药槽 + 炭槽 + 成丹槽，火候进度条与炉火图标，
 * 一看就知道缺什么——缺药、缺炭、还是就差最后一息。
 *
 * <p>状态量：<b>品级</b>（1–4，炼成几炉往上涨）、<b>三味药</b>（槽里的料）、<b>炭</b>（烧完就熄火，
 * 火熄了火候停住不会倒退）、<b>这一炉的火候</b>、<b>已成的丹</b>（放在成丹槽等人取）。
 */
public class QixiaAlchemyFurnaceEntity extends BlockEntity implements Container {

    /** 0/1/2 = 三味药，3 = 炭，4 = 成丹。 */
    public static final int SLOTS = 5;
    public static final int SLOT_MED = 0;
    public static final int SLOT_FUEL = 3;
    public static final int SLOT_OUT = 4;

    private static final String NBT_GRADE = "Grade";
    private static final String NBT_DONE = "Done";
    private static final String NBT_PROGRESS = "Progress";
    private static final String NBT_TOTAL = "Total";
    private static final String NBT_DAN = "Dan";
    private static final String NBT_MEDS = "Meds";
    private static final String NBT_FUEL = "Fuel";
    private static final String NBT_OUTPUT = "Output";
    private static final String NBT_BURN = "Burn";
    private static final String NBT_BURN_TOTAL = "BurnTotal";
    /** v14 的旧存档：八格混装料，读档时并进三味药槽。 */
    private static final String NBT_LEGACY_SLOTS = "Slots";

    private int grade = 1;
    /** 当前品级下已炼成几炉。 */
    private int done;
    private int progress;
    private int total;
    @Nullable
    private String danId;
    private final NonNullList<ItemStack> meds = NonNullList.withSize(3, ItemStack.EMPTY);
    private ItemStack fuel = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private int burn;
    private int burnTotal;

    public QixiaAlchemyFurnaceEntity(BlockPos pos, BlockState state) {
        super(QixiaAlchemyFurnace.BE.get(), pos, state);
    }

    // ------------------------------------------------------------------ 对外

    public int grade() {
        return grade;
    }

    public boolean busy() {
        return danId != null;
    }

    public boolean hasOutput() {
        return !output.isEmpty();
    }

    /** 火还烧着没有；界面上那簇火苗按它画。 */
    public boolean burning() {
        return burn > 0;
    }

    public int burnLeft() {
        return burn;
    }

    public int burnTotal() {
        return burnTotal;
    }

    /** 这一炉炼到几分（0–1000，千分制，数据槽是整数）。 */
    public int progressPermille() {
        return total <= 0 ? 0 : Math.min(1000, Math.round(progress * 1000.0F / total));
    }

    public int doneCount() {
        return done;
    }

    public int toNext() {
        return QixiaDanFang.toNext(grade);
    }

    /** 药齐了但炭槽空着：界面据此提示"缺炭"。 */
    public boolean readyNoFuel() {
        return danId == null && QixiaDanFang.matchLoose(meds) != null && burn<=0 && fuelTicks(fuel) <= 0;
    }

    /** 当前在炼的丹在丹方表里的序号；没在炼返 -1。 */
    public int danOrdinal() {
        if (danId == null) {
            return -1;
        }
        for (int i = 0; i < QixiaDanFang.ALL.size(); i++) {
            if (QixiaDanFang.ALL.get(i).id().equals(danId)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 手里这件东西丢进炉子（右键直接投料的老路子还留着，方便不开界面时补最后的料）。
     *
     * @return 收下了没有（假 = 这件既不是丹料也不是炭）
     */
    public boolean put(ItemStack held, net.minecraft.world.entity.player.Player player) {
        if (held.isEmpty()) {
            return false;
        }
        if (fuelTicks(held) > 0 && fuel.isEmpty()) {
            fuel = held.copyWithCount(1);
            if (!player.isCreative()) {
                held.shrink(1);
            }
            setChanged();
            checkStart();
            return true;
        }
        if (!isDanMaterial(held)) {
            return false;
        }
        if (!addToMeds(held)) {
            if (player instanceof ServerPlayer sp) {
                QixiaNotice.push(sp, net.minecraft.network.chat.Component.literal("三味槽都满了，先取出来。")
                        .withStyle(net.minecraft.ChatFormatting.RED));
            }
            return true;
        }
        if (!player.isCreative()) {
            held.shrink(1);
        }
        setChanged();
        checkStart();
        return true;
    }

    /** 空手右键：开界面看炉况（v16.10 起不再往聊天栏刷字）。 */
    public void interact(ServerPlayer player) {
        QixiaDanMenu.open(player, getBlockPos());
    }

    // ------------------------------------------------------------------ 火候

    /** 三味齐了、炭也有、炉子空着，就起火。 */
    private void checkStart() {
        if (danId != null) {
            return;
        }
        QixiaDanFang.Dan dan = QixiaDanFang.matchLoose(meds);
        if (dan == null || (burn<=0 && fuelTicks(fuel)<=0)) return;
        int cap=1+QixiaDanFang.grade(grade).extraAt();
        if (!output.isEmpty() && (!ItemStack.isSameItemSameComponents(output,new ItemStack(dan.item()))
                || output.getCount()+cap>output.getMaxStackSize())) {
            return;
        }
        QixiaDanFang.consume(dan, meds);
        for (int i = 0; i < meds.size(); i++) {
            if (meds.get(i).isEmpty()) {
                meds.set(i, ItemStack.EMPTY);
            }
        }
        if (burn<=0) startBurn();
        danId = dan.id();
        total = QixiaDanFang.ticksFor(dan, grade);
        progress = 0;
        setLit(true);
        setChanged();
    }

    private void startBurn() {
        int ticks = fuelTicks(fuel);
        if (ticks <= 0) {
            return;
        }
        burnTotal = ticks;
        burn = ticks;
        boolean bucket=fuel.is(Items.LAVA_BUCKET);
        fuel.shrink(1);
        if (bucket) popOut(new ItemStack(Items.BUCKET));
        if (fuel.isEmpty()) fuel=ItemStack.EMPTY;
    }

    public void tick() {
        Level level = this.level;
        if (level == null || level.isClientSide) {
            return;
        }
        // 每秒核一次炉身：世界被改过、占位格被别的方块顶掉，都要补回来
        if (level.getGameTime() % 20L == 0L) {
            QixiaAlchemyFurnace.ensureParts(level, worldPosition);
        }
        if (danId == null) {
            checkStart();
            if (danId == null) {
                // 闲置时封火，余温留给下一炉。
                return;
            }
        }

        if (burn <= 0) {
            // 火熄了：火候停在这儿等炭，不倒退；补上炭接着烧
            if (fuelTicks(fuel) > 0) {
                startBurn();
                setLit(true);
            } else {
                setLit(false);
                setChanged();
                return;
            }
        }
        burn--;
        progress++;
        if (burn <= 0 && fuelTicks(fuel) <= 0) {
            setLit(false);
        }
        if (level instanceof ServerLevel serverLevel && progress % 4 == 0) {
            double x = worldPosition.getX() + 0.5D;
            double y = worldPosition.getY() + 0.95D;
            double z = worldPosition.getZ() + 0.5D;
            Echoes.send(serverLevel, ParticleTypes.FLAME, x, y, z, 1, 0.22D, 0.05D, 0.22D, 0.0D);
            if (progress % 20 == 0) {
                Echoes.send(serverLevel, ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.35D, z,
                        1, 0.12D, 0.25D, 0.12D, 0.01D);
            }
        }
        if (progress < total) {
            setChanged();
            return;
        }
        finish();
    }

    private void finish() {
        QixiaDanFang.Dan dan = QixiaDanFang.byId(danId);
        danId = null;
        progress = 0;
        total = 0;
        setLit(false);
        if (dan == null) {
            return;
        }
        RandomSource random = level == null ? RandomSource.create() : level.random;
        int count = QixiaDanFang.yield(dan, grade, random);
        ItemStack product = new ItemStack(dan.item(), count);
        // 成丹槽里已有同款就叠上去，不叠就把旧的弹出（少见，但别吞东西）
        if (output.isEmpty()) {
            output = product;
        } else if (output.getItem() == product.getItem()
                && output.getCount() + product.getCount() <= output.getMaxStackSize()) {
            output.grow(product.getCount());
        } else {
            popOut(product);
        }

        done++;
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW,
                    SoundSource.BLOCKS, 1.0F, 0.9F);
            Echoes.send(serverLevel, ParticleTypes.END_ROD, worldPosition.getX() + 0.5D,
                    worldPosition.getY() + 1.05D, worldPosition.getZ() + 0.5D, 14,
                    0.3D, 0.3D, 0.3D, 0.02D);
        }

        int need = QixiaDanFang.toNext(grade);
        if (need > 0 && done >= need) {
            upgrade();
        }
        setChanged();
    }

    private void upgrade() {
        int from = grade;
        grade = Math.min(4, grade + 1);
        done = 0;
        if (level != null) {
            BlockState state = getBlockState();
            if (state.hasProperty(QixiaAlchemyFurnace.GRADE)) {
                level.setBlock(worldPosition,
                        state.setValue(QixiaAlchemyFurnace.GRADE, grade), 3);
            }
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, worldPosition, SoundEvents.ANVIL_USE,
                        SoundSource.BLOCKS, 0.8F, 1.4F);
                Echoes.send(serverLevel, ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5D,
                        worldPosition.getY() + 1.2D, worldPosition.getZ() + 0.5D, 24,
                        0.4D, 0.5D, 0.4D, 0.05D);
            }
            QixiaDanFang.Grade g = QixiaDanFang.grade(grade);
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class,
                    new net.minecraft.world.phys.AABB(worldPosition).inflate(12.0D))) {
                QixiaNotice.push(player, net.minecraft.network.chat.Component.literal(
                                "炉成 " + from + " 品 → " + grade + " 品 · " + g.cn())
                        .withStyle(net.minecraft.ChatFormatting.GOLD));
            }
        }
    }

    private void popOut(ItemStack stack) {
        popOut(level, worldPosition, stack);
    }

    private static void popOut(Level level, BlockPos pos, ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return;
        }
        net.minecraft.world.entity.item.ItemEntity entity = new net.minecraft.world.entity.item.ItemEntity(
                level, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D, stack.copy());
        level.addFreshEntity(entity);
    }

    /**
     * 把炉里的料、炭、丹都吐到地上。
     *
     * <p>level/pos 由方块那边传进来，而不是用 {@code this.level}：拆方块时方块实体可能已经从
     * 区块里摘掉了，再走自己的字段会静默失败——这一炉的料就凭空消失（自检里那行"地上掉落 0 件"
     * 就是这么来的）。
     */
    public void dropContents(Level level, BlockPos pos) {
        if (level == null) {
            return;
        }
        int stacks = 0;
        if (danId!=null) {
            var recipe=QixiaDanFang.byId(danId);
            if (recipe!=null) for (var part:recipe.parts()) popOut(level,pos,new ItemStack(part.item(),part.count()));
            danId=null; progress=0; total=0;
        }
        for (ItemStack stack : meds) {
            if (!stack.isEmpty()) {
                popOut(level, pos, stack);
                stacks++;
            }
        }
        meds.clear();
        if (!fuel.isEmpty()) {
            popOut(level, pos, fuel);
            fuel = ItemStack.EMPTY;
            stacks++;
        }
        if (!output.isEmpty()) {
            popOut(level, pos, output);
            output = ItemStack.EMPTY;
            stacks++;
        }
        if (stacks > 0) {
            com.guoman.dimension.GuomanMod.LOGGER.debug("[七侠] 炉膛吐料 {} 摞 @ {}", stacks, pos);
        }
        setChanged();
    }

    /** 炉子被拆：把料、炭和丹还给世界（方块实体自己还挂着 level 时走这条）。 */
    public void onRemoved() {
        dropContents(level, worldPosition);
    }

    // ------------------------------------------------------------------ 料

    private boolean isDanMaterial(ItemStack stack) {
        for (QixiaDanFang.Dan dan : QixiaDanFang.ALL) {
            for (QixiaDanFang.Part part : dan.parts()) {
                if (stack.getItem() == part.item()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 一件燃料能烧多久（tick）。
     *
     * <p>没用 {@code level.fuelValues()}：那张表是按配方类型和物品标签在服务端组装的，
     * 方块实体里拿它要把客户端/服务端两条路分开处理；我们只要常见的几样，列清楚更省事。
     */
    public static int fuelTicks(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        Item item = stack.getItem();
        if (item == Items.COAL || item == Items.CHARCOAL) {
            return 1600;
        }
        if (item == Items.COAL_BLOCK) {
            return 16000;
        }
        if (item == Items.BLAZE_ROD) {
            return 2400;
        }
        if (item == Items.LAVA_BUCKET) {
            return 20000;
        }
        if (item == Items.DRIED_KELP_BLOCK) {
            return 2000;
        }
        if (item == Items.STICK) {
            return 100;
        }
        if (item == Items.BAMBOO) {
            return 50;
        }
        if (stack.is(ItemTags.PLANKS)) {
            return 300;
        }
        if (stack.is(ItemTags.LOGS)) {
            return 300;
        }
        if (stack.is(ItemTags.WOODEN_SLABS)) {
            return 150;
        }
        if (stack.is(ItemTags.SAPLINGS)) {
            return 100;
        }
        return 0;
    }

    private boolean addToMeds(ItemStack held) {
        for (ItemStack stack : meds) {
            if (!stack.isEmpty() && stack.getItem() == held.getItem()
                    && stack.getCount() < stack.getMaxStackSize()) {
                stack.grow(1);
                return true;
            }
        }
        for (int i = 0; i < meds.size(); i++) {
            if (meds.get(i).isEmpty()) {
                meds.set(i, new ItemStack(held.getItem(), 1));
                return true;
            }
        }
        return false;
    }

    private void setLit(boolean lit) {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(QixiaAlchemyFurnace.LIT) && state.getValue(QixiaAlchemyFurnace.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(QixiaAlchemyFurnace.LIT, lit), 3);
        }
    }

    // ------------------------------------------------------------------ Container

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : meds) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return fuel.isEmpty() && output.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return switch (slot) {
            case 0, 1, 2 -> meds.get(slot);
            case SLOT_FUEL -> fuel;
            case SLOT_OUT -> output;
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = stack.split(amount);
        if (stack.isEmpty()) {
            setItem(slot, ItemStack.EMPTY);
        }
        setChanged();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot==SLOT_FUEL ? fuelTicks(stack)>0 : slot>=0 && slot<SLOT_FUEL && QixiaDanFang.materialOf(stack);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        switch (slot) {
            case 0, 1, 2 -> meds.set(slot, stack);
            case SLOT_FUEL -> fuel = stack;
            case SLOT_OUT -> output = stack;
            default -> {
            }
        }
        setChanged();
        // 由服务端下一拍统一扣料，避免快捷移入过程中改写槽位。
    }

    @Override
    public boolean stillValid(net.minecraft.world.entity.player.Player player) {
        if (level == null || level.getBlockEntity(worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr(worldPosition.getX() + 0.5,
                worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        meds.clear();
        fuel = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
        setChanged();
    }

    // ------------------------------------------------------------------ 存盘

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(NBT_GRADE, grade);
        tag.putInt(NBT_DONE, done);
        tag.putInt(NBT_PROGRESS, progress);
        tag.putInt(NBT_TOTAL, total);
        tag.putInt(NBT_BURN, burn);
        tag.putInt(NBT_BURN_TOTAL, burnTotal);
        if (danId != null) {
            tag.putString(NBT_DAN, danId);
        }
        ListTag list = new ListTag();
        for (ItemStack stack : meds) {
            if (!stack.isEmpty()) {
                CompoundTag item = new CompoundTag();
                item.put("Item", stack.save(registries));
                list.add(item);
            }
        }
        tag.put(NBT_MEDS, list);
        if (!fuel.isEmpty()) {
            tag.put(NBT_FUEL, fuel.save(registries));
        }
        if (!output.isEmpty()) {
            tag.put(NBT_OUTPUT, output.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        grade = Math.max(1, Math.min(4, tag.getInt(NBT_GRADE)));
        done = tag.getInt(NBT_DONE);
        progress = tag.getInt(NBT_PROGRESS);
        total = tag.getInt(NBT_TOTAL);
        burn = tag.getInt(NBT_BURN);
        burnTotal = tag.getInt(NBT_BURN_TOTAL);
        danId = tag.contains(NBT_DAN) ? tag.getString(NBT_DAN) : null;
        meds.clear();
        ListTag list = tag.getList(NBT_MEDS, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), meds.size()); i++) {
            meds.set(i, ItemStack.parseOptional(registries, list.getCompound(i).getCompound("Item")));
        }
        fuel = tag.contains(NBT_FUEL)
                ? ItemStack.parseOptional(registries, tag.getCompound(NBT_FUEL))
                : ItemStack.EMPTY;
        output = tag.contains(NBT_OUTPUT)
                ? ItemStack.parseOptional(registries, tag.getCompound(NBT_OUTPUT))
                : ItemStack.EMPTY;
        // 老存档（八格混装）并进三味槽：同款摞一起，塞不下的弹到地上
        ListTag legacy = tag.getList(NBT_LEGACY_SLOTS, Tag.TAG_COMPOUND);
        for (int i = 0; i < legacy.size(); i++) {
            ItemStack old = ItemStack.parseOptional(registries, legacy.getCompound(i).getCompound("Item"));
            if (old.isEmpty()) {
                continue;
            }
            for (int n = 0; n < old.getCount(); n++) {
                if (!addToMeds(old)) {
                    popOut(old.copyWithCount(1));
                }
            }
        }
    }

    /** 自检/文档用：一行炉况。 */
    public String describe() {
        return "炉 " + grade + " 品/" + QixiaDanFang.grade(grade).cn()
                + " 已成 " + done + " 炉 炼 " + (danId == null ? "空闲" : danId)
                + " 药 " + medSummary() + " 炭 " + (fuel.isEmpty() ? "无" : fuel.getCount())
                + " 火候 " + progressPermille() / 10 + "%"
                + " 丹 " + (output.isEmpty() ? "无" : output.getCount());
    }

    private String medSummary() {
        int n = 0;
        for (ItemStack stack : meds) {
            n += stack.isEmpty() ? 0 : stack.getCount();
        }
        if (n == 0) {
            return "空";
        }
        StringBuilder sb = new StringBuilder();
        for (ItemStack stack : meds) {
            if (stack.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('、');
            }
            sb.append(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()).append('×')
                    .append(stack.getCount());
        }
        return sb.toString();
    }
}
