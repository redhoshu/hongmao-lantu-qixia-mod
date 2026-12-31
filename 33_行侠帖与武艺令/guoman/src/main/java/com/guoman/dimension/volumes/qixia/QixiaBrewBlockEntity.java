package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.Echoes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import com.guoman.dimension.volumes.qixia.fx.QixiaParticles;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcCultivation;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcMind;

/**
 * 酒缸（v16.29 起只做容器）。
 *
 * <p>以前它是"坛子"：投粮投曲，封上，等它自己发。现在发酒这步搬到蒸馏塔上去了，
 * 缸只剩三件事——盛酒、开坛散味、被管子接。
 *
 * <p>容量 9000 mB：十八碗、十二瓶。坛口敞开就散味，十六格内没在动手的自己人会来讨一碗，
 * 喝完少 500 mB。这条是缸唯一"会自己少酒"的地方，合上就不散。
 */
public class QixiaBrewBlockEntity extends BlockEntity implements Container {

    /** 缸里只有一格：放碗或瓶，界面上的"灌／倾"就动它。 */
    public static final int SLOTS = 1;
    /** 老陶缸的容量：十八碗。别的缸按级数各自更大。 */
    public static final int TANK_MB = QixiaWineFluids.VAT_MB;

    private final ItemStack[] slots = new ItemStack[SLOTS];
    private final FluidTank tank;
    /** 这口缸是哪一级：石、铜、铁、金、钻石、下界合金，或者老陶缸。 */
    private final QixiaVatTier tier;
    /** 坛口敞着：散味、招人。 */
    private boolean open;
    /** 酒在缸里陈了多久（tick）。满了算精酿。 */
    private int ageTicks;
    /** 老存档迁过来的粮、曲、旧酒：读档时不能动世界，攒着等第一个 tick 落到地上。 */
    private final java.util.List<ItemStack> legacySpill = new java.util.ArrayList<>();
    /** 这次读档是从旧坛子迁过来的（只为日志说一句）。 */
    private boolean migrated;

    public QixiaBrewBlockEntity(BlockPos pos, BlockState state) {
        super(QixiaBrewKeg.BE.get(), pos, state);
        this.tier = QixiaVatTier.of(state.getBlock());
        this.tank = new FluidTank(tier.capacityMb(), QixiaWineFluids::isWine) {
            @Override public int fill(FluidStack resource, IFluidHandler.FluidAction action) {
                int before=getFluidAmount();
                int added=super.fill(resource,action);
                if (added>0 && action.execute()) {
                    ageTicks=(int)((long)Math.min(ageTicks,tier.ageTicks())*before/(before+added));
                    QixiaBrewBlockEntity.this.setChanged();
                }
                return added;
            }
            @Override protected void onContentsChanged() {
                if (isEmpty()) { ageTicks=0; open=false; }
                QixiaBrewBlockEntity.this.setChanged();
            }
        };
        slots[0] = ItemStack.EMPTY;
    }

    // ------------------------------------------------------------------ 罐

    public FluidTank tank() {
        return tank;
    }

    public QixiaVatTier tier() {
        return tier;
    }

    public int capacity() {
        return tier.capacityMb();
    }

    public int amount() {
        return tank.getFluidAmount();
    }

    /** 陈了多久。 */
    public int ageTicks() {
        return ageTicks;
    }

    /** 精酿了没有。 */
    public boolean refined() {
        return ageTicks >= tier.ageTicks();
    }

    /** 精酿还剩多少 tick；已经精酿给 0。 */
    public int ageLeft() {
        return Math.max(0, tier.ageTicks() - ageTicks);
    }

    /** 这口缸里的酒是几级；新酒给 0。 */
    public int grade() {
        return refined() ? tier.grade() : 0;
    }

    /** 方块物品放回来时把年份找回来。 */
    public void restoreAge(int age, boolean refined) {
        this.ageTicks = refined ? Math.max(age, tier.ageTicks()) : Math.max(0, age);
        setChanged();
    }

    public String wineId() {
        String id = QixiaWineFluids.wineOf(tank.getFluid());
        return id == null ? "" : id;
    }

    public boolean isOpen() {
        return open;
    }

    /** 管子往里灌：只认酒，不认水和别的东西。 */
    public int fillFromPipe(FluidStack stack) {
        int filled = tank.fill(stack, IFluidHandler.FluidAction.EXECUTE);
        if (filled > 0) {
            setChanged();
        }
        return filled;
    }

    // ------------------------------------------------------------------ 计时

    public void tick() {
        spillLegacy();
        if (tank.isEmpty()) {
            if (ageTicks != 0 || open) {
                open=false;
                ageTicks = 0;
                setChanged();
            }
            return;
        }
        // 陈：缸里有酒就记时辰，满了就叫精酿。开坛散味不影响陈，只影响招人。
        if (!open && ageTicks < tier.ageTicks()) {
            ageTicks++;
            if (ageTicks == tier.ageTicks()) {
                setChanged();
                if (level instanceof net.minecraft.server.level.ServerLevel server) {
                    Vec3 c = Vec3.atCenterOf(worldPosition);
                    Echoes.send(server, new QixiaParticles.GlowOption(0xFFE8C878, 0.7F, 24),
                            c.x, c.y + 0.8, c.z, 6, 0.3, 0.2, 0.3, 0.0);
                }
            } else if (ageTicks % 200 == 0) {
                setChanged();
            }
        }
        if (open) {
            aromaTick();
        }
    }

    /**
     * 酒气：开着的缸每二十 tick 招呼一次附近的自己人。
     *
     * <p>只招呼"没在打架"的：正在追人的 NPC 被一口酒勾走，玩家会觉得 AI 坏了。
     * 走到缸边两格半以内喝掉一碗，酒见底坛口自己合上。
     */
    private void aromaTick() {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) {
            return;
        }
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        Vec3 center = Vec3.atCenterOf(worldPosition);
        java.util.List<Mob> guests = level.getEntitiesOfClass(Mob.class,
                new AABB(worldPosition).inflate(16.0), QixiaNpcMind::isPatron);
        boolean any = false;
        for (Mob mob : guests) {
            if (mob.getTarget() != null || mob.getPersistentData().getLong("qixia:next_drink")>level.getGameTime()
                    || (mob instanceof net.minecraft.world.entity.TamableAnimal tame && tame.isOrderedToSit())) {
                continue;
            }
            any = true;
            double dist = mob.position().distanceTo(center);
            if (dist < 2.4) {
                drink(mob);
                if (!open) {
                    break;
                }
            } else {
                mob.getNavigation().moveTo(worldPosition.getX() + 0.5,
                        worldPosition.getY() + 1, worldPosition.getZ() + 0.5, 1.1);
            }
        }
        if (!any && level.getGameTime() % 100 == 0) {
            Echoes.send(server, new QixiaParticles.GlowOption(0xFFE0B96A, 0.8F, 30),
                    center.x, center.y + 0.9, center.z, 2, 0.25, 0.15, 0.25, 0.0);
        }
    }

    /** 谁来喝一碗：烈酒壮胆加力，浊酒上头削人。 */
    private void drink(Mob mob) {
        String id = wineId();
        QixiaWines.Wine wine = QixiaWines.byId(id);
        if (wine == null) {
            open = false;
            return;
        }
        if (amount()<QixiaWineFluids.BOWL_MB) {open=false;setChanged();return;}
        FluidStack drained = tank.drain(QixiaWineFluids.BOWL_MB, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) {
            open = false;
            setChanged();
            return;
        }
        mob.getPersistentData().putLong("qixia:next_drink",level.getGameTime()+600);
        boolean rotgut = "zhuojiu".equals(id);
        if (rotgut) {
            mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 0));
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 0));
            QixiaNpcCultivation.setQi(mob, QixiaNpcCultivation.qi(mob) - 8.0);
        } else {
            for (MobEffectInstance effect : wine.effects()) {
                mob.addEffect(new MobEffectInstance(effect.getEffect(),
                        effect.getDuration() * 2, effect.getAmplifier()));
            }
            mob.heal(4.0F);
            QixiaNpcCultivation.setQi(mob, QixiaNpcCultivation.qi(mob) + 10.0);
        }
        if (tank.isEmpty()) {
            open = false;
        }
        setChanged();
        Vec3 p = mob.position();
        level.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_DRINK,
                SoundSource.NEUTRAL, 0.7F, 0.95F);
        Echoes.send(((net.minecraft.server.level.ServerLevel) level), 
                new QixiaParticles.GlowOption(0xFFE0B96A, 0.6F, 12),
                p.x, p.y + mob.getBbHeight() * 0.7, p.z, 4, 0.15, 0.15, 0.15, 0.0);
    }

    // ------------------------------------------------------------------ 器皿

    /** 界面按钮。 */
    public void action(String key, Player player) {
        switch (key) {
            case "fill" -> fillVessel(player);
            case "pour" -> pourVessel(player);
            case "open" -> toggleOpen(player);
            default -> {
            }
        }
    }

    /** 缸里的酒灌进那一格里的空碗／空瓶。 */
    private void fillVessel(Player player) {
        ItemStack vessel = slots[0];
        if (!QixiaWineVessels.isEmptyVessel(vessel)) {
            say(player, "格里没有空碗或空瓶。", ChatFormatting.RED);
            return;
        }
        if (wineId().isEmpty()) {
            say(player, "缸里没酒。", ChatFormatting.GRAY);
            return;
        }
        if (tank.getFluidAmount() < QixiaWineVessels.servingOf(vessel)) {
            say(player, "不够一份。", ChatFormatting.RED);
            return;
        }
        ItemStack filled = QixiaWineVessels.fillFrom(vessel, tank, grade());
        if (filled.isEmpty()) {
            return;
        }
        slots[0].shrink(1);
        if (slots[0].isEmpty()) {
            slots[0] = ItemStack.EMPTY;
        }
        give(player, filled);
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.BOTTLE_FILL,
                SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    /** 那一格里的酒倒回缸里。 */
    private void pourVessel(Player player) {
        ItemStack vessel = slots[0];
        if (!QixiaWineVessels.isFilledVessel(vessel)) {
            say(player, "格里没有盛酒的器皿。", ChatFormatting.RED);
            return;
        }
        if (!QixiaWineVessels.pourInto(vessel, tank)) {
            say(player, "缸里装不下。", ChatFormatting.RED);
            return;
        }
        ItemStack empty = QixiaWineVessels.emptyOf(vessel);
        slots[0].shrink(1);
        if (slots[0].isEmpty()) {
            slots[0] = ItemStack.EMPTY;
        }
        give(player, empty);
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.BOTTLE_EMPTY,
                SoundSource.BLOCKS, 0.8F, 0.9F);
    }

    /** 开坛／合坛：开着的缸才散酒气，才招得来人。 */
    private void toggleOpen(Player player) {
        if (tank.isEmpty()) {
            say(player, "缸里没酒。", ChatFormatting.GRAY);
            return;
        }
        open = !open;
        setChanged();
        say(player, open ? "开坛。" : "合坛。", open ? ChatFormatting.GOLD : ChatFormatting.GRAY);
    }

    /** 手上那件器皿直接接酒／倒回：不占界面。 */
    public void useVessel(ItemStack held, Player player) {
        if(held.getItem() instanceof QixiaWineVessels.Gourd){
            boolean refill=player.isShiftKeyDown();
            boolean pour=!refill && QixiaWineVessels.isFilledVessel(held);
            if(QixiaWineVessels.transferGourd(held,tank,grade(),refill)){
                setChanged();
                level.playSound(null,worldPosition,pour?SoundEvents.BOTTLE_EMPTY:SoundEvents.BOTTLE_FILL,SoundSource.BLOCKS,.8f,1f);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("葫芦 · "+QixiaWineVessels.amountOf(held)+" / "+QixiaWineVessels.capacityOf(held)+" mB"),true);
            }else say(player,pour?"缸内酒种不同或余量不足。":"需同种同品的酒，且至少要够一份。",ChatFormatting.GRAY);
            return;
        }
        if (QixiaWineVessels.isEmptyVessel(held)) {
            if (wineId().isEmpty()) {
                say(player, "缸里没酒。", ChatFormatting.GRAY);
                return;
            }
            if (tank.getFluidAmount() < QixiaWineVessels.servingOf(held)) {
                say(player, "不够一份。", ChatFormatting.RED);
                return;
            }
            ItemStack filled = QixiaWineVessels.fillFrom(held, tank, grade());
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
            level.playSound(null, worldPosition, SoundEvents.BOTTLE_FILL,
                    SoundSource.BLOCKS, 0.8F, 1.0F);
            return;
        }
        if (QixiaWineVessels.isFilledVessel(held)) {
            if (!QixiaWineVessels.pourInto(held, tank)) {
                say(player, "缸里装不下。", ChatFormatting.RED);
                return;
            }
            ItemStack empty = QixiaWineVessels.emptyOf(held);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            if (!player.getInventory().add(empty)) {
                player.drop(empty, false);
            }
            setChanged();
            level.playSound(null, worldPosition, SoundEvents.BOTTLE_EMPTY,
                    SoundSource.BLOCKS, 0.8F, 0.9F);
        }
    }

    // ------------------------------------------------------------------ Container

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return slots[0].isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? slots[0] : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = stack.split(amount);
        if (stack.isEmpty()) {
            slots[0] = ItemStack.EMPTY;
        }
        setChanged();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        slots[0] = ItemStack.EMPTY;
        return stack;
    }

    @Override
    public boolean canPlaceItem(int index,ItemStack stack) { return index==0 && QixiaWineVessels.isVessel(stack); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == 0) {
            slots[0] = stack;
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
        slots[0] = ItemStack.EMPTY;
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

    // ------------------------------------------------------------------ 存档

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!slots[0].isEmpty()) {
            tag.put("vessel", slots[0].save(registries));
        }
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putBoolean("open", open);
        tag.putInt("age", ageTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        slots[0] = tag.contains("vessel")
                ? ItemStack.parseOptional(registries, tag.getCompound("vessel"))
                : ItemStack.EMPTY;
        if (tag.contains("tank")) {
            tank.readFromNBT(registries, tag.getCompound("tank"));
        }
        open = tag.getBoolean("open");
        ageTicks = tag.getInt("age");
        if (!tag.contains("tank")) {
            migrateOldKeg(tag, registries);
        }
    }

    /**
     * 老坛子搬家（v16.31）。
     *
     * <p>v16.29 之前的坛子是四格：粮、曲、水、成品。读档只认 {@code tank}，那些格子就凭空没了——
     * 存的酒和投进去的粮一起消失。这里补一条：把"份数"折成 mB 灌进新罐，剩下的实物攒到第一个
     * tick 时落地（读档那会儿世界还没准备好，不能往地上丢东西）。
     *
     * <p>份数按一碗 500 mB 算，与旧版"一碗就是一份"对齐；超过缸量的部分同样落地，不吞。
     */
    private void migrateOldKeg(CompoundTag tag, HolderLookup.Provider registries) {
        boolean looked = tag.contains("slot0") || tag.contains("slot1") || tag.contains("slot2")
                || tag.contains("slot3") || tag.contains("wine") || tag.contains("servings");
        if (!looked) {
            return;
        }
        String wine = tag.getString("wine");
        int servings = tag.getInt("servings");
        if (!wine.isEmpty() && servings > 0 && QixiaWines.byId(wine) != null) {
            int mb = Math.min(servings * QixiaWineFluids.BOWL_MB, capacity());
            tank.setFluid(QixiaWineFluids.stack(wine, mb));
            int over = servings * QixiaWineFluids.BOWL_MB - mb;
            // 灌不下的部分折成碗，别让存档里的酒凭空少掉
            for (int i = 0; i < over / QixiaWineFluids.BOWL_MB; i++) {
                ItemStack bowl = QixiaWineVessels.bowl(wine);
                if (!bowl.isEmpty()) {
                    legacySpill.add(bowl);
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            String key = "slot" + i;
            if (!tag.contains(key)) {
                continue;
            }
            ItemStack old = ItemStack.parseOptional(registries, tag.getCompound(key));
            if (!old.isEmpty() && !(i == 3 && !QixiaWineVessels.wineOf(old).isEmpty())) {
                legacySpill.add(old);
            }
        }
        migrated = true;
        setChanged();
        com.guoman.dimension.GuomanMod.LOGGER.info("[酒缸] {} 是老坛存档，已迁：酒 {} 份 → {} mB，余料 {} 件等落地",
                worldPosition, servings, tank.getFluidAmount(), legacySpill.size());
    }

    /** 老坛迁出来的实物，第一个 tick 落到缸边。 */
    private void spillLegacy() {
        if (!migrated || legacySpill.isEmpty()) {
            return;
        }
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) {
            return;
        }
        for (ItemStack stack : legacySpill) {
            net.minecraft.world.Containers.dropItemStack(server, worldPosition.getX() + 0.5,
                    worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, stack);
        }
        legacySpill.clear();
        migrated = false;
        setChanged();
    }

    /** 拆缸：缸里那一格器皿掉出来。酒不在这里处理——它写在掉落的缸上（{@link QixiaBrewKeg#getDrops}）。 */
    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) {
            if (!slots[0].isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX() + 0.5,
                        worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, slots[0]);
            }
        }
        super.setRemoved();
    }
}
