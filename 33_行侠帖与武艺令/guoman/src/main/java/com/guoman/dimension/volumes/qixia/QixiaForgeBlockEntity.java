package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.Echoes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 锻造台的状态机（v10.3）。原版铁砧的"敲三下成器"借了个神，但规矩是自己定的：
 *
 * <p>一炉只认一种料。投几份定部位：<b>1 份剑柄 / 2 份剑格 / 3 份剑身</b>；
 * 若这一份是丝线、羊毛、皮革、羽毛这类"缠穗的软料"，则为剑穗。
 * 三锤成一件，部件进背包；四件归位后举锤成剑。
 */
public class QixiaForgeBlockEntity extends BlockEntity implements Container {

    /** 一炉最多三份：正好是剑身的量。 */
    public static final int MAX_BATCH = 3;
    /** 成件要三锤，对齐铁砧的节奏。 */
    public static final int HITS_PER_PART = 3;
    /** 容器格数：0 是料槽，1..4 是四件。 */
    public static final int SLOTS = 5;

    private final ItemStack[] parts = new ItemStack[4];
    /** 料槽（v10.4 界面用）：先放料，再由"投料"按钮一份份吸进炉里。 */
    private ItemStack input = ItemStack.EMPTY;
    private String pendingMaterialId = "";
    private int pendingCount;
    private int hits;

    public QixiaForgeBlockEntity(BlockPos pos, BlockState state) {
        super(QixiaForgeBlock.BE.get(), pos, state);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = ItemStack.EMPTY;
        }
    }

    // ------------------------------------------------------------------ 炉火

    /**
     * 炉子常燃：炉口吐火苗 + 零星火星，烟囱冒烟。
     *
     * <p>纯客户端，服务端一个包都不发；粒子量按 1/2、1/12、1/26 的
     * 概率摊开，满屏炉子也不会掉帧。
     */
    public static void clientTick(Level level, BlockPos pos, BlockState state, QixiaForgeBlockEntity be) {
        RandomSource rnd = level.random;
        Direction facing = state.getValue(QixiaForgeBlock.FACING);

        // 炉口：模型本地（3x3x6 尺度）x -10..-2、y 22..44、口面 z -6.5
        if (rnd.nextInt(2) == 0) {
            double lx = -9.0 + rnd.nextDouble() * 6.6;
            double ly = 22.0 + rnd.nextDouble() * 21.0;
            double[] w = local(facing, lx / 16.0, ly / 16.0, -6.5 / 16.0);
            double[] out = normal(facing);
            Echoes.local(level, ParticleTypes.FLAME,
                    pos.getX() + w[0], pos.getY() + w[1], pos.getZ() + w[2],
                    out[0] * 0.02 + (rnd.nextDouble() - 0.5) * 0.018,
                    0.042 + rnd.nextDouble() * 0.018,
                    out[1] * 0.02 + (rnd.nextDouble() - 0.5) * 0.018);
        }
        if (rnd.nextInt(12) == 0) {
            double lx = -8.0 + rnd.nextDouble() * 5.0;
            double ly = 22.0 + rnd.nextDouble() * 18.0;
            double[] w = local(facing, lx / 16.0, ly / 16.0, -6.5 / 16.0);
            Echoes.local(level, ParticleTypes.LAVA,
                    pos.getX() + w[0], pos.getY() + w[1], pos.getZ() + w[2],
                    0.0D, 0.0D, 0.0D);
        }
        // 烟囱井口：模型本地 x -11..-1、z 1..11、口面 y 95.5
        if (rnd.nextInt(26) == 0) {
            double lx = -10.0 + rnd.nextDouble() * 8.0;
            double lz = 2.0 + rnd.nextDouble() * 8.0;
            double[] w = local(facing, lx / 16.0, 95.5 / 16.0, lz / 16.0);
            Echoes.local(level, ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    pos.getX() + w[0], pos.getY() + w[1], pos.getZ() + w[2],
                    0.0D, 0.018D, 0.0D);
        }
    }

    /** 模型本地坐标 → 方块内世界偏移（绕 y 按 facing 转）。 */
    private static double[] local(Direction facing, double lx, double ly, double lz) {
        double dx = lx - 0.5D;
        double dz = lz - 0.5D;
        double rx;
        double rz;
        switch (facing) {
            case EAST -> { rx = -dz; rz = dx; }
            case SOUTH -> { rx = -dx; rz = -dz; }
            case WEST -> { rx = dz; rz = -dx; }
            default -> { rx = dx; rz = dz; }
        }
        return new double[]{rx + 0.5D, ly, rz + 0.5D};
    }

    /** 模型正面（-z）在世界里的方向。 */
    private static double[] normal(Direction facing) {
        return switch (facing) {
            case EAST -> new double[]{1.0D, 0.0D};
            case SOUTH -> new double[]{0.0D, 1.0D};
            case WEST -> new double[]{-1.0D, 0.0D};
            default -> new double[]{0.0D, -1.0D};
        };
    }

    // ------------------------------------------------------------------ 投料

    public void insertMaterial(ItemStack held, Player player) {
        if (absorb(held, player) && !player.getAbilities().instabuild) {
            held.shrink(1);
        }
    }

    /**
     * 把一份料吸进炉里（不碰手持物）。
     *
     * @return 真的吸进去了才 true——调用方据此决定要不要扣手上那一份
     */
    private boolean absorb(ItemStack sample, Player player) {
        QixiaForgeMaterial material = QixiaForgeMaterial.of(sample);
        if (material == null) {
            say(player, "这料入不了炉。", ChatFormatting.GRAY);
            return false;
        }
        if (hits > 0) {
            say(player, "炉里上了锤，先打完。", ChatFormatting.RED);
            return false;
        }
        if (!pendingMaterialId.isEmpty() && !pendingMaterialId.equals(material.id())) {
            QixiaForgeMaterial pending = QixiaForgeMaterial.byId(pendingMaterialId);
            say(player, "炉里已是" + (pending == null ? "别的料" : pending.cn()) + "，一炉不混料。"
                    + "先打完这一炉，或者把料取出来。", ChatFormatting.RED);
            return false;
        }
        int cap = material.isThread() ? 1 : MAX_BATCH;
        if (pendingCount >= cap) {
            say(player, material.isThread()
                    ? "穗只用一缕丝，多了也没用。举锤吧。"
                    : "三份料齐了，举锤。", ChatFormatting.GOLD);
            return false;
        }
        pendingMaterialId = material.id();
        pendingCount++;
        setChanged();
        QixiaForgeParts.Kind kind = kindFor(material, pendingCount);
        say(player, "投入 " + material.cn() + " 第 " + pendingCount + " 份"
                + (kind == null ? "（料已足）" : "（够打「" + kind.cn() + "」还需 "
                + Math.max(0, kind.cost() - pendingCount) + " 份）"), ChatFormatting.GRAY);
        return true;
    }

    // ------------------------------------------------------------------ 界面动作

    /**
     * 界面上三个按钮的入口，统一在服务端执行。
     *
     * <p>为什么按钮不走"客户端算好再发包"：这条链上每一步都会改世界（扣料、进件、写组件），
     * 客户端一被改就能白拿剑。这里只收一个字符串动作名，其余全在服务端重算。
     */
    public void action(String key, Player player) {
        switch (key) {
            case "feed" -> feed(player);
            case "hammer" -> hammer(player);
            case "assemble" -> assemble(player);
            case "take" -> takeAll(player);
            default -> {
            }
        }
    }

    /** 从料槽取一份吸进炉里。 */
    private void feed(Player player) {
        if (input.isEmpty()) {
            say(player, "料槽空着。", ChatFormatting.GRAY);
            return;
        }
        ItemStack one = input.copyWithCount(1);
        if (absorb(one, player)) {
            input.shrink(1);
            if (input.isEmpty()) {
                input = ItemStack.EMPTY;
            }
            setChanged();
        }
    }

    /** 把台上四件与料槽一并退回背包（换料、换件时用）。 */
    private void takeAll(Player player) {
        boolean any = !input.isEmpty();
        if (any) {
            give(player, input);
            input = ItemStack.EMPTY;
        }
        for (int i = 0; i < 4; i++) {
            if (!parts[i].isEmpty()) {
                give(player, parts[i]);
                parts[i] = ItemStack.EMPTY;
                any = true;
            }
        }
        if (!any) {
            say(player, "台上台下都是空的。", ChatFormatting.GRAY);
            return;
        }
        setChanged();
        say(player, "料和件都回背包了。", ChatFormatting.GRAY);
    }

    // ------------------------------------------------------------------ Container

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        if (!input.isEmpty()) {
            return false;
        }
        for (ItemStack part : parts) {
            if (!part.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot == 0) {
            return input;
        }
        return slot >= 1 && slot < SLOTS ? parts[slot - 1] : ItemStack.EMPTY;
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
    public void setItem(int slot, ItemStack stack) {
        if (slot == 0) {
            input = stack;
        } else if (slot >= 1 && slot < SLOTS) {
            parts[slot - 1] = stack;
        }
        // 台上一换件，预览就得重算；服务端菜单每 tick 会来读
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
        if (level != null && !level.isClientSide) {
            for (int i = 0; i < SLOTS; i++) {
                ItemStack stack = getItem(i);
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(level, worldPosition.getX() + 0.5,
                            worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, stack);
                }
            }
        }
        input = ItemStack.EMPTY;
        for (int i = 0; i < 4; i++) {
            parts[i] = ItemStack.EMPTY;
        }
        setChanged();
    }

    // ------------------------------------------------------------------ 给菜单读的状态

    public int pendingCount() {
        return pendingCount;
    }

    public int hits() {
        return hits;
    }

    public String pendingMaterialId() {
        return pendingMaterialId;
    }

    /** 炉中料在材料表里的序号；空炉为 -1。客户端拿它反查中文名。 */
    public int materialOrdinal() {
        if (pendingMaterialId.isEmpty()) {
            return -1;
        }
        int i = 0;
        for (String key : QixiaForgeMaterial.all().keySet()) {
            if (key.equals(pendingMaterialId)) {
                return i;
            }
            i++;
        }
        return -1;
    }

    public int filledCountPublic() {
        return filledCount();
    }

    public ItemStack partCopy(int ordinal) {
        return ordinal >= 0 && ordinal < 4 ? parts[ordinal] : ItemStack.EMPTY;
    }

    // ------------------------------------------------------------------ 存档

    // ------------------------------------------------------------------ 锤打

    public void hammer(Player player) {
        if (pendingCount <= 0) {
            say(player, "炉里没料。", ChatFormatting.GRAY);
            return;
        }
        QixiaForgeMaterial material = QixiaForgeMaterial.byId(pendingMaterialId);
        if (material == null) {
            material = QixiaForgeMaterial.FOREIGN;
        }
        QixiaForgeParts.Kind kind = kindFor(material, pendingCount);
        if (kind == null || pendingCount < kind.cost()) {
            QixiaForgeParts.Kind reach = kindFor(material, Math.max(1, pendingCount));
            say(player, "料不够一打的数。眼下这炉能出"
                    + (reach == null ? "件小玩意" : "「" + reach.cn() + "」")
                    + "；想打剑身就投满三份。接着投，或者就这一锤。", ChatFormatting.GOLD);
            // 仍然允许成件：料少就只能出小件，这是"省料省出个短剑"的代价
        }
        if (kind == null) {
            kind = QixiaForgeParts.Kind.GRIP;
        }
        hits++;
        playAnvil(player, 0.9F + 0.1F * hits);
        if (hits < HITS_PER_PART) {
            say(player, "第 " + hits + "/" + HITS_PER_PART + " 锤。", ChatFormatting.DARK_GRAY);
            setChanged();
            return;
        }
        ItemStack part = QixiaForgeParts.partStack(kind, material);
        // 界面在场时直接落进对应件位；那个位已经占了才塞背包
        int seat = kind.ordinal();
        if (parts[seat].isEmpty()) {
            parts[seat] = part;
        } else {
            give(player, part);
        }
        say(player, "✧ 成了：" + material.cn() + kind.cn() + "。", ChatFormatting.GOLD);
        partsResetPending();
        if (level != null && !level.isClientSide) {
            level.playSound(null, worldPosition, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.8F, 1.3F);
        }
        setChanged();
    }

    // ------------------------------------------------------------------ 装配

    public void insertPart(ItemStack held, Player player) {
        QixiaForgeParts.Kind kind = QixiaForgeParts.kindOf(held);
        if (kind == null) {
            return;
        }
        int idx = kind.ordinal();
        ItemStack old = parts[idx];
        if (!old.isEmpty()) {
            give(player, old);
        }
        parts[idx] = held.copyWithCount(1);
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        setChanged();
        int have = filledCount();
        say(player, kind.cn() + "已上台（" + have + "/4）。"
                + (have == 4 ? "四件齐了，举锤成剑。" : "还缺：" + missingNames()), ChatFormatting.GRAY);
        if (level != null && !level.isClientSide) {
            level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_IRON.value(),
                    SoundSource.BLOCKS, 0.6F, 1.1F);
        }
    }

    public boolean canAssemble() {
        return filledCount() == 4;
    }

    public void assemble(Player player) {
        if (!canAssemble()) {
            say(player, "还缺：" + missingNames() + "。", ChatFormatting.GRAY);
            return;
        }
        QixiaIdentity identity = player instanceof net.minecraft.server.level.ServerPlayer server
                ? QixiaPlayerData.identity(server) : null;
        if (identity == null) {
            say(player, "未立身。", ChatFormatting.RED);
            return;
        }
        QixiaForgeMaterial[] mats = new QixiaForgeMaterial[4];
        for (int i = 0; i < 4; i++) {
            mats[i] = QixiaForgeParts.materialOf(parts[i]);
        }
        String forged = QixiaForgeParts.encode(parts[0], parts[1], parts[2], parts[3]);
        ItemStack sword = QixiaForgedSword.forge(identity, forged, mats[0], mats[1], mats[2], mats[3]);
        give(player, sword);
        for (int i = 0; i < 4; i++) {
            parts[i] = ItemStack.EMPTY;
        }
        hits = 0;
        pendingCount = 0;
        pendingMaterialId = "";
        setChanged();
        if (level != null && !level.isClientSide) {
            level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 0.9F);
            level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7F, 1.4F);
        }
        say(player, "⚔ 开刃：" + sword.getHoverName().getString(), ChatFormatting.GOLD);
        say(player, String.format("  伤 %.2f · 速 %.2f · 耐久 %d · 命中加成 +%.2f",
                QixiaForgedSword.damageOf(identity, mats[0], mats[1], mats[2], mats[3]),
                QixiaForgedSword.speedOf(identity, mats[1], mats[2]),
                QixiaForgedSword.durabilityOf(mats[1], mats[2]),
                QixiaForgedSword.boltFactorOf(mats[3])), ChatFormatting.GRAY);
    }

    // ------------------------------------------------------------------ 报告

    public void showStatus(Player player) {
        int have = filledCount();
        say(player, "── 七侠锻造台 ──", ChatFormatting.GOLD);
        if (pendingCount > 0) {
            QixiaForgeMaterial material = QixiaForgeMaterial.byId(pendingMaterialId);
            QixiaForgeParts.Kind kind = kindFor(
                    material == null ? QixiaForgeMaterial.FOREIGN : material, pendingCount);
            say(player, "炉中：" + (material == null ? "异铁" : material.cn()) + " " + pendingCount
                    + " 份 · 三锤成件" + (kind == null ? "" : " · 将出「" + kind.cn() + "」")
                    + " · 已 " + hits + "/" + HITS_PER_PART + " 锤", ChatFormatting.GRAY);
        } else {
            say(player, "炉里空着。材料右键投料。",
                    ChatFormatting.GRAY);
        }
        say(player, "台上：" + (have == 0 ? "空" : partsSummary()), ChatFormatting.GRAY);
        if (have < 4) {
            say(player, "还缺：" + missingNames(), ChatFormatting.DARK_GRAY);
        } else {
            say(player, "四件齐了，手持锻造锤右键开刃。", ChatFormatting.GOLD);
        }
    }

    // ------------------------------------------------------------------ 内部

    /** 投几份 + 是不是丝料，决定打什么。 */
    public static QixiaForgeParts.Kind kindFor(QixiaForgeMaterial material, int count) {
        if (material != null && material.isThread()) {
            return count >= 1 ? QixiaForgeParts.Kind.TASSEL : null;
        }
        return switch (count) {
            case 1 -> QixiaForgeParts.Kind.GRIP;
            case 2 -> QixiaForgeParts.Kind.GUARD;
            case 3 -> QixiaForgeParts.Kind.BLADE;
            default -> null;
        };
    }

    private void partsResetPending() {
        pendingCount = 0;
        pendingMaterialId = "";
        hits = 0;
    }

    private int filledCount() {
        int n = 0;
        for (ItemStack part : parts) {
            if (!part.isEmpty()) {
                n++;
            }
        }
        return n;
    }

    private String partsSummary() {
        StringBuilder sb = new StringBuilder();
        QixiaForgeParts.Kind[] kinds = QixiaForgeParts.Kind.values();
        for (int i = 0; i < 4; i++) {
            if (parts[i].isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("、");
            }
            sb.append(QixiaForgeParts.materialOf(parts[i]).cn()).append(kinds[i].cn());
        }
        return sb.toString();
    }

    private String missingNames() {
        StringBuilder sb = new StringBuilder();
        QixiaForgeParts.Kind[] kinds = QixiaForgeParts.Kind.values();
        for (int i = 0; i < 4; i++) {
            if (!parts[i].isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("、");
            }
            sb.append(kinds[i].cn());
        }
        return sb.toString();
    }

    private void give(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private void playAnvil(Player player, float pitch) {
        if (level != null && !level.isClientSide) {
            level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.7F, pitch);
        }
    }

    private static void say(Player player, String text, ChatFormatting color) {
        QixiaNotice.push(player, Component.literal(text).withStyle(color));
    }

    // ------------------------------------------------------------------ 存档

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!input.isEmpty()) {
            tag.put("input", input.save(registries));
        }
        for (int i = 0; i < 4; i++) {
            if (!parts[i].isEmpty()) {
                tag.put("part" + i, parts[i].save(registries));
            }
        }
        tag.putString("material", pendingMaterialId);
        tag.putInt("count", pendingCount);
        tag.putInt("hits", hits);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        input = tag.contains("input")
                ? ItemStack.parseOptional(registries, tag.getCompound("input"))
                : ItemStack.EMPTY;
        for (int i = 0; i < 4; i++) {
            parts[i] = tag.contains("part" + i)
                    ? ItemStack.parseOptional(registries, tag.getCompound("part" + i))
                    : ItemStack.EMPTY;
        }
        pendingMaterialId = tag.getString("material");
        pendingCount = tag.getInt("count");
        hits = tag.getInt("hits");
    }

    /**
     * 老存档里已经摆好的台子没有占位格（v16.44 才有），区块加载时补一遍。
     * 排到当前 tick 之后执行：区块加载中途改方块容易踩到邻块同步。
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level == null || level.isClientSide) {
            return;
        }
        Level lvl = level;
        BlockPos origin = worldPosition.immutable();
        net.minecraft.server.MinecraftServer server = lvl.getServer();
        if (server != null) {
            server.execute(() -> {
                BlockState st = lvl.getBlockState(origin);
                if (st.is(QixiaForgeBlock.FORGE.get())) {
                    QixiaForgeBlock.placeParts(lvl, origin, st.getValue(QixiaForgeBlock.FACING));
                }
            });
        }
    }

    /** 拆台子时把台上的四件和炉里的料都吐出来，别让玩家拆个家具连带丢了铸好的剑身。 */
    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) {
            if (!input.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX() + 0.5,
                        worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, input);
            }
            for (ItemStack part : parts) {
                if (!part.isEmpty()) {
                    Containers.dropItemStack(level, worldPosition.getX() + 0.5,
                            worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, part);
                }
            }
        }
        super.setRemoved();
    }
}
