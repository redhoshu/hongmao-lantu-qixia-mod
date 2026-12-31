package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.Echoes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import com.guoman.dimension.volumes.qixia.fx.QixiaParticles;

/**
 * 蒸馏塔（v16.29）：一座三乘三的宋式甑塔，底下高炉，前面出液口。
 *
 * <p>三步走：投粮投曲（味可省，省下就是浊酒）→ 甑里发六百 tick → 上汽蒸四百 tick，
 * 塔肚里攒出三千 mB 酒，从出液口一滴一滴往前面那个容器里淌。
 *
 * <p>要火：地灶（高炉）得点着。火一灭，甑里的东西不坏，只是停在那儿——回来添把柴接着走。
 *
 * <p>接口：出液口自己是流体容器（能接能抽），每一 tick 朝正前方那个方块推一百 mB。
 * 前面摆酒缸，就是"淌进缸里"；前面接管子，就是"进管道"。
 */
public class QixiaStillBlockEntity extends BlockEntity implements Container {

    /** 0 粮 / 1 曲 / 2 味 / 3 器。 */
    public static final int SLOTS = 4;
    /** 塔肚最多攒四千：比一批多一千，够管子在下一批出来之前抽走。 */
    public static final int OUT_MB = 4000;
    /** 发：六百 tick。 */
    public static final int FERMENT_TICKS = 600;
    /** 蒸：四百 tick。 */
    public static final int DISTILL_TICKS = 400;
    /** 一批出三千 mB：六碗、四瓶。 */
    public static final int BATCH_MB = 3000;
    /** 一次往前面推多少：二百五，两下就是一整碗。 */
    public static final int PUSH_MB = 250;

    /** 0 闲着 / 1 在发 / 2 在蒸。 */
    public static final int IDLE = 0;
    public static final int FERMENTING = 1;
    public static final int DISTILLING = 2;

    private final ItemStack[] slots = new ItemStack[SLOTS];
    private final FluidTank out = new FluidTank(OUT_MB, stack -> QixiaWineFluids.isWine(stack));

    private int stage = IDLE;
    private int left;
    private String wineId = "";
    private String fault = QixiaStillStructure.OK;
    private int checkTimer;
    private int reserve;
    public int reserve(){return reserve;}
    public boolean blocked(){
        return (stage==IDLE && charged() && !canAccept(QixiaWines.resolveWine(slots[0],slots[2])))
                || (stage==DISTILLING && left==0 && !canAccept(wineId));
    }
    public static boolean isHeat(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.COAL) || stack.is(net.minecraft.world.item.Items.CHARCOAL)
                || stack.is(net.minecraft.world.item.Items.COAL_BLOCK) || stack.is(net.minecraft.world.item.Items.BLAZE_ROD);
    }
    public boolean stoke(ItemStack stack, Player player){
        if(level==null || level.isClientSide || !isHeat(stack))return false;
        if(!QixiaStillStructure.check(level,worldPosition,facing()).isEmpty()){
            say(player,"先按图搭好蒸馏塔。",ChatFormatting.RED);return false;
        }
        int heat=QixiaAlchemyFurnaceEntity.fuelTicks(stack);
        if(reserve+heat>24000){say(player,"余火充足，稍后再添。",ChatFormatting.GRAY);return false;}
        if(!player.getAbilities().instabuild)stack.shrink(1);
        reserve+=heat;setChanged();
        say(player,"塔内余火 "+reserve/20+" 秒。",ChatFormatting.GOLD);return true;
    }

    public QixiaStillBlockEntity(BlockPos pos, BlockState state) {
        super(QixiaStillBlock.BE.get(), pos, state);
        for (int i = 0; i < SLOTS; i++) {
            slots[i] = ItemStack.EMPTY;
        }
    }

    // ------------------------------------------------------------------ 主循环

    public void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        Direction facing = facing();
        if (--checkTimer <= 0) {
            checkTimer = 40;
            String now = QixiaStillStructure.check(level, worldPosition, facing);
            if (!now.equals(fault)) {
                fault = now;
                if (!fault.isEmpty() && stage != IDLE) {
                    // 塔被拆了：停在原地，不吞料
                    setChanged();
                }
            }
        }
        if (!fault.isEmpty()) {
            return;
        }
        if (level.getGameTime() % 10 == 0) {
            pushOut(facing);
            steam();
        }
        boolean external=QixiaStillStructure.lit(level,worldPosition,facing);
        boolean lit=external || reserve>0;
        switch (stage) {
            case IDLE -> {
                if (lit && charged() && canAccept(QixiaWines.resolveWine(slots[0],slots[2]))) {
                    stage = FERMENTING;
                    left = FERMENT_TICKS;
                    wineId = QixiaWines.resolveWine(slots[0], slots[2]);
                    setChanged();
                }
            }
            case FERMENTING -> {
                if (!charged() || !wineId.equals(QixiaWines.resolveWine(slots[0],slots[2]))) {
                    stage=IDLE; left=0; wineId=""; setChanged(); return;
                }
                if (left%20==0) setChanged();
                if (!lit) {
                    return;
                }
                if(!external)reserve--;
                if (--left <= 0) {
                    consume();
                    stage = DISTILLING;
                    left = DISTILL_TICKS;
                    setChanged();
                }
            }
            case DISTILLING -> {
                if (left>0 && left%20==0) setChanged();
                if (left > 0) {
                    if(!lit)return;
                    if(!external)reserve--;
                    left--;
                }
                if (left <= 0 && brew()) {
                    stage = IDLE;
                    wineId = "";
                    setChanged();
                }
            }
            default -> stage = IDLE;
        }
    }

    private Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(QixiaStillBlock.FACING)
                ? state.getValue(QixiaStillBlock.FACING) : Direction.NORTH;
    }

    /** 料齐不齐：粮和曲缺一不可，味可以没有。 */
    public boolean charged() {
        return !slots[0].isEmpty() && QixiaWines.isGrain(slots[0])
                && !slots[1].isEmpty() && slots[1].is(QixiaWines.QU.get()) && (slots[2].isEmpty() || QixiaWines.isFlavor(slots[2]));
    }

    private void consume() {
        for (int i = 0; i < 3; i++) {
            if (!slots[i].isEmpty()) {
                if (slots[i].is(net.minecraft.world.item.Items.HONEY_BOTTLE) && level!=null)
                    net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+0.5,worldPosition.getY()+1,worldPosition.getZ()+0.5,
                            new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE));
                slots[i].shrink(1);
                if (slots[i].isEmpty()) {
                    slots[i] = ItemStack.EMPTY;
                }
            }
        }
    }

    /** 出酒：塔肚里有地方、而且不是另一味（不混酒）才灌进去。 */
    private boolean brew() {
        if (!canAccept(wineId)) {
            return false;
        }
        int filled = out.fill(QixiaWineFluids.stack(wineId, BATCH_MB), IFluidHandler.FluidAction.EXECUTE);
        if (filled < BATCH_MB) {
            out.drain(filled, IFluidHandler.FluidAction.EXECUTE);
            return false;
        }
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW,
                    SoundSource.BLOCKS, 1.0F, 0.8F);
            level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH,
                    SoundSource.BLOCKS, 0.4F, 1.6F);
        }
        return true;
    }

    private boolean canAccept(String id) {
        if (id.isEmpty()) {
            return false;
        }
        if (out.isEmpty()) {
            return out.getCapacity() >= BATCH_MB;
        }
        return id.equals(QixiaWineFluids.wineOf(out.getFluid()))
                && out.getCapacity() - out.getFluidAmount() >= BATCH_MB;
    }

    /** 往正前方推一百 mB：缸、管道、别的模组的罐子都吃这一口。 */
    private void pushOut(Direction facing) {
        if (out.isEmpty()) {
            return;
        }
        BlockPos target = worldPosition.relative(facing);
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, target, facing.getOpposite());
        if (handler == null) {
            return;
        }
        FluidStack offer = out.getFluid().copy();
        offer.setAmount(Math.min(PUSH_MB, offer.getAmount()));
        int accepted = handler.fill(offer, IFluidHandler.FluidAction.EXECUTE);
        if (accepted > 0) {
            out.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
            setChanged();
        }
    }

    /** 塔顶的白汽与灶口的火星。 */
    private void steam() {
        if (!(level instanceof ServerLevel server) || !(stage == FERMENTING || stage == DISTILLING)) {
            return;
        }
        BlockPos crown = QixiaStillStructure.crown(worldPosition, facing());
        Vec3 c = Vec3.atCenterOf(crown).add(0, 0.1, 0);
        Echoes.send(server, new QixiaParticles.GlowOption(0xFFEFE6D6, 0.5F, 40),
                c.x, c.y, c.z, 4, 0.28, 0.05, 0.28, 0.01);
        if (level.getGameTime() % 40 == 0) {
            Vec3 mouth = Vec3.atCenterOf(worldPosition.relative(facing())).add(0, 0.55, 0);
            Echoes.send(server, new QixiaParticles.GlowOption(0xFFD8843C, 0.6F, 12),
                    mouth.x, mouth.y, mouth.z, 3, 0.2, 0.1, 0.2, 0.0);
        }
    }

    // ------------------------------------------------------------------ 对外读数

    public FluidTank outTank() {
        return out;
    }

    public int stage() {
        return stage;
    }

    public int left() {
        return left;
    }

    public int stageTicks() {
        return stage == DISTILLING ? DISTILL_TICKS : FERMENT_TICKS;
    }

    /** 这一批会出什么酒：塔上贴的封条写的就是这个。 */
    public String wineId() {
        if (!wineId.isEmpty()) {
            return wineId;
        }
        String now = QixiaWineFluids.wineOf(out.getFluid());
        if (now != null && !now.isEmpty()) {
            return now;
        }
        return charged() || !slots[2].isEmpty() ? QixiaWines.resolveWine(slots[0], slots[2]) : "";
    }

    public String fault() {
        return fault;
    }

    /** 塔肚里现在装的是哪一味；空给空串。 */
    public String outWineId() {
        String id = QixiaWineFluids.wineOf(out.getFluid());
        return id == null ? "" : id;
    }

    /** 方块物品放回去时把进度找回来。 */
    public void restoreProgress(String wine, int stage, int left) {
        this.wineId = wine == null ? "" : wine;
        this.stage = stage;
        this.left = Math.max(1, left);
        setChanged();
    }

    public boolean lit() {
        return reserve>0 || (level!=null && QixiaStillStructure.lit(level, worldPosition, facing()));
    }

    /** 手持料右键直接丢进去：粮进 0，曲进 1，其余进 2。 */
    public void put(ItemStack held, Player player) {
        if (stage != IDLE) {
            say(player, "正走着，等这一批。", ChatFormatting.RED);
            return;
        }
        int slot;
        if (QixiaWines.isGrain(held)) {
            slot = 0;
        } else if (held.is(QixiaWines.QU.get())) {
            slot = 1;
        } else {
            slot = 2;
        }
        if (!canPlaceItem(slot,held) || (!slots[slot].isEmpty() && (slots[slot].getCount()>=slots[slot].getMaxStackSize()
                || !ItemStack.isSameItemSameComponents(slots[slot], held)))) {
            say(player, "这格满了。", ChatFormatting.RED);
            return;
        }
        ItemStack one = held.copyWithCount(1);
        if (slots[slot].isEmpty()) {
            slots[slot] = one;
        } else {
            slots[slot].grow(1);
        }
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        setChanged();
    }

    // ------------------------------------------------------------------ 按钮

    public void action(String key, Player player) {
        switch (key) {
            case "fillout" -> fillVessel(player);
            case "clear" -> clearInputs(player);
            default -> {
            }
        }
    }

    /** 塔肚里的酒灌进那一格里的空碗／空瓶。 */
    private void fillVessel(Player player) {
        ItemStack vessel = slots[3];
        if (!QixiaWineVessels.isEmptyVessel(vessel)) {
            say(player, "格里没有空碗或空瓶。", ChatFormatting.RED);
            return;
        }
        if (out.isEmpty()) {
            say(player, "塔里没酒。", ChatFormatting.GRAY);
            return;
        }
        if (out.getFluidAmount() < QixiaWineVessels.servingOf(vessel)) {
            say(player, "不够一份。", ChatFormatting.RED);
            return;
        }
        ItemStack filled = QixiaWineVessels.fillFrom(vessel, out);
        if (filled.isEmpty()) {
            return;
        }
        slots[3].shrink(1);
        if (slots[3].isEmpty()) {
            slots[3] = ItemStack.EMPTY;
        }
        if (!player.getInventory().add(filled)) {
            player.drop(filled, false);
        }
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.1F);
    }

    private void clearInputs(Player player) {
        if (stage != IDLE) {
            say(player, "正走着，别动料。", ChatFormatting.RED);
            return;
        }
        boolean any = false;
        for (int i = 0; i < 3; i++) {
            if (!slots[i].isEmpty()) {
                if (!player.getInventory().add(slots[i])) {
                    player.drop(slots[i], false);
                }
                slots[i] = ItemStack.EMPTY;
                any = true;
            }
        }
        setChanged();
        if (!any) {
            say(player, "料槽空着。", ChatFormatting.GRAY);
        }
    }

    /** 手持空碗／空瓶直接从塔肚接一份。 */
    public void useVessel(ItemStack held, Player player) {
        if(held.getItem() instanceof QixiaWineVessels.Gourd){
            boolean refill=true;
            boolean pour=!refill && QixiaWineVessels.isFilledVessel(held);
            if(QixiaWineVessels.transferGourd(held,out,0,refill)){
                setChanged();
                level.playSound(null,worldPosition,pour?SoundEvents.BOTTLE_EMPTY:SoundEvents.BOTTLE_FILL,SoundSource.BLOCKS,.8f,1f);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("葫芦 · "+QixiaWineVessels.amountOf(held)+" / "+QixiaWineVessels.capacityOf(held)+" mB"),true);
            }else say(player,pour?"缸内酒种不同或余量不足。":"需同种同品的酒，且至少要够一份。",ChatFormatting.GRAY);
            return;
        }
        if (!QixiaWineVessels.isEmptyVessel(held)) {
            return;
        }
        if (out.isEmpty()) {
            say(player, "塔里没酒。", ChatFormatting.GRAY);
            return;
        }
        if (out.getFluidAmount() < QixiaWineVessels.servingOf(held)) {
            say(player, "不够一份。", ChatFormatting.RED);
            return;
        }
        ItemStack filled = QixiaWineVessels.fillFrom(held, out);
        if (filled.isEmpty()) {
            return;
        }
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        if (!player.getInventory().add(filled)) {
            player.drop(filled, false);
        }
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.1F);
    }

    private void say(Player player, String text, ChatFormatting color) {
        if (player instanceof net.minecraft.server.level.ServerPlayer server) {
            QixiaNotice.push(server, Component.literal(text).withStyle(color));
        }
    }

    // ------------------------------------------------------------------ Container

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : slots) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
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
    public boolean canPlaceItem(int index,ItemStack stack) {
        return index==3 ? QixiaWineVessels.isEmptyVessel(stack) : stage==IDLE && switch(index) {
            case 0 -> QixiaWines.isGrain(stack);
            case 1 -> stack.is(QixiaWines.QU.get());
            case 2 -> QixiaWines.isFlavor(stack);
            default -> false;
        };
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

    // ------------------------------------------------------------------ 存档

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        for (int i = 0; i < SLOTS; i++) {
            if (!slots[i].isEmpty()) {
                tag.put("slot" + i, slots[i].save(registries));
            }
        }
        tag.put("out", out.writeToNBT(registries, new CompoundTag()));
        tag.putInt("stage", stage);
        tag.putInt("reserve",reserve);
        tag.putInt("left", left);
        tag.putString("wine", wineId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int i = 0; i < SLOTS; i++) {
            slots[i] = tag.contains("slot" + i)
                    ? ItemStack.parseOptional(registries, tag.getCompound("slot" + i))
                    : ItemStack.EMPTY;
        }
        if (tag.contains("out")) {
            out.readFromNBT(registries, tag.getCompound("out"));
        }
        stage = tag.getInt("stage");
        reserve=Math.clamp(tag.getInt("reserve"),0,24000);
        left = tag.getInt("left");
        wineId = tag.getString("wine");
    }

    /** 拆塔：料与器皿是实物，掉出来；塔肚的酒写在掉落的出液口上（{@link QixiaStillBlock#getDrops}）。 */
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
