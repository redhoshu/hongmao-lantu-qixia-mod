package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v8.4 室内陈设：功能方块 / 装饰方块 / 奖励箱。
 *
 * <p>表来自 {@code data/guoman/qixia_interior.txt}（由 {@code tools/scenegen/furnish.py}
 * 解析 26 份结构 NBT 后自动生成：先找"有顶的室内地面格"，再按风格挑靠墙、散开的点）。
 * 坐标是结构内局部坐标，随 {@link QixiaScenery#place} 落位后一起摆，不参与结构 NBT，
 * 所以改世界尺度、换落位都不需要重新生成陈设。
 *
 * <p>箱子里不写死物品，只挂战利品表（{@code guoman:chests/<场景名>}），
 * 第一次开箱才按表摇物品，多人服各自按种子生成。
 */
public final class QixiaInterior {

    /** 一件陈设：局部坐标 + 方块 id + 战利品表（无则 null）+ 是否吊挂。 */
    public record Prop(int x, int y, int z, String block, String loot, boolean hang) {
    }

    private static final Map<String, List<Prop>> TABLE = new HashMap<>();
    private static boolean loaded;
    private static int totalProps;
    private static int totalChests;

    private QixiaInterior() {
    }

    private static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        InputStream in = QixiaInterior.class.getResourceAsStream("/data/guoman/qixia_interior.txt");
        if (in == null) {
            GuomanMod.LOGGER.error("[七侠] 陈设表缺失：data/guoman/qixia_interior.txt");
            return;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.trim().split(" ");
                if (f.length < 6) {
                    continue;
                }
                String scene = f[0];
                int x = Integer.parseInt(f[1]);
                int y = Integer.parseInt(f[2]);
                int z = Integer.parseInt(f[3]);
                String block = f[4];
                String loot = "-".equals(f[5]) ? null : f[5];
                boolean hang = "hang".equals(f[5]);
                if (hang) {
                    loot = null;
                }
                TABLE.computeIfAbsent(scene, k -> new ArrayList<>())
                        .add(new Prop(x, y, z, block, loot, hang));
                totalProps++;
                if (loot != null) {
                    totalChests++;
                }
            }
        } catch (IOException e) {
            GuomanMod.LOGGER.error("[七侠] 陈设表读取失败：{}", e.getMessage());
        }
        GuomanMod.LOGGER.info("[七侠] 陈设表：{} 座场景 / {} 件 / 奖励箱 {} 个", TABLE.size(), totalProps, totalChests);
    }

    public static int totalProps() {
        load();
        return totalProps;
    }

    public static int totalChests() {
        load();
        return totalChests;
    }

    public static int propCount(String scenePath) {
        load();
        return TABLE.getOrDefault(scenePath, List.of()).size();
    }

    /** 把某座场景的陈设摆到已落成的结构上；返回摆成功件数。 */
    /** 落地物件看脚下、挂件看头上：没有实块撑着的就不摆，免得方块飘在半空。 */
    private static boolean hasSupport(ServerLevel level, BlockPos pos, boolean hang) {
        BlockState base = level.getBlockState(hang ? pos.above() : pos.below());
        return !base.isAir() && !base.canBeReplaced() && base.getFluidState().isEmpty();
    }

    public static int apply(ServerLevel level, String scenePath, BlockPos origin) {
        load();
        List<Prop> props = TABLE.get(scenePath);
        if (props == null || props.isEmpty()) {
            return 0;
        }
        int placed = 0;
        for (Prop p : props) {
            BlockPos pos = origin.offset(p.x(), p.y(), p.z());
            Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse(p.block()));
            if (block == Blocks.AIR) {
                continue;
            }
            BlockState state = block.defaultBlockState();
            if (p.hang()) {
                state = hangState(block, state);
            }
            // v16.3：陈设表是按旧建筑量的坐标，换成新结构以后不少点落在半空里
            // （桶、箱子、挂灯凭空悬在台面上方十几格），看着就是"建筑全悬空了"。
            // 这里先验支撑：落地物件要脚下有实块、挂件要头上有实块，没有就跳过。
            if (!hasSupport(level, pos, p.hang())) {
                if (p.loot() == null) {
                    continue;
                }
                BlockPos near = findChestSpot(level, pos);
                if (near == null) {
                    continue;
                }
                pos = near;
            }
            // 只在空气处补，别把建筑原有方块顶掉；但奖励箱是"保证要有"的东西，
            // 若原位被结构/平台占了，就在同层就近找一格空位补上（v9.3 接引台加宽后
            // 血坛那只箱子就被平台边缘压掉了）。
            if (!level.getBlockState(pos).isAir() && !level.getBlockState(pos).canBeReplaced()) {
                if (p.loot() == null) {
                    continue;
                }
                BlockPos near = findChestSpot(level, pos);
                if (near == null) {
                    continue;
                }
                pos = near;
            }
            level.setBlockAndUpdate(pos, state);
            if (p.loot() != null) {
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof RandomizableContainerBlockEntity container) {
                    container.setLootTable(net.minecraft.resources.ResourceKey.create(
                                    net.minecraft.core.registries.Registries.LOOT_TABLE,
                                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, p.loot())),
                            level.getRandom().nextLong());
                }
            }
            placed++;
        }
        return placed;
    }

    /** 校验用：原位或四邻里找到那只箱子。 */
    private static BlockPos findChestNear(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).is(Blocks.CHEST)) {
            return pos;
        }
        int[][] offsets = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};
        for (int[] o : offsets) {
            BlockPos p = pos.offset(o[0], o[1], o[2]);
            if (level.getBlockState(p).is(Blocks.CHEST)) {
                return p;
            }
        }
        return null;
    }

    /** 箱子原位被占时的就近空位：先在同层四邻找有支撑的，再退而求其次找任意空位。 */
    private static BlockPos findChestSpot(ServerLevel level, BlockPos pos) {
        int[][] offsets = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, 0, 0},
                {1, 1, 0}, {-1, 1, 0}, {0, 1, 1}, {0, 1, -1}};
        for (int[] o : offsets) {
            BlockPos p = pos.offset(o[0], o[1], o[2]);
            if (level.getBlockState(p).canBeReplaced() && !level.getBlockState(p.below()).isAir()) {
                return p;
            }
        }
        for (int[] o : offsets) {
            BlockPos p = pos.offset(o[0], o[1], o[2]);
            if (level.getBlockState(p).canBeReplaced()) {
                return p;
            }
        }
        return null;
    }

    /**
     * 已经落成的老存档自愈：把缺掉的奖励箱补回去（原位被建筑/平台占了就就近挪一格）。
     *
     * <p>只在场景已存在、不再重建时调用；新场景走 {@link #apply}。
     */
    public static int ensureChests(ServerLevel level, String scenePath, BlockPos origin) {
        load();
        List<Prop> props = TABLE.getOrDefault(scenePath, List.of());
        int fixed = 0;
        for (Prop p : props) {
            if (p.loot() == null) {
                continue;
            }
            BlockPos pos = origin.offset(p.x(), p.y(), p.z());
            if (findChestNear(level, pos) != null) {
                continue;
            }
            BlockPos spot = findChestSpot(level, pos);
            if (spot == null) {
                continue;
            }
            level.setBlockAndUpdate(spot, Blocks.CHEST.defaultBlockState());
            BlockEntity be = level.getBlockEntity(spot);
            if (be instanceof RandomizableContainerBlockEntity container) {
                container.setLootTable(net.minecraft.resources.ResourceKey.create(
                                net.minecraft.core.registries.Registries.LOOT_TABLE,
                                ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, p.loot())),
                        level.getRandom().nextLong());
            }
            fixed++;
        }
        return fixed;
    }

    /** 灯笼/锁链挂到顶上：hanging=true，部分方块用 waterlogged=false 兜底。 */
    private static BlockState hangState(Block block, BlockState state) {
        if (state.hasProperty(net.minecraft.world.level.block.LanternBlock.HANGING)) {
            return state.setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true);
        }
        if (state.hasProperty(net.minecraft.world.level.block.ChainBlock.AXIS)) {
            return state.setValue(net.minecraft.world.level.block.ChainBlock.AXIS,
                    net.minecraft.core.Direction.Axis.Y);
        }
        return state;
    }

    /**
     * 奖励箱落地核验：按陈设表找每座场景的箱子格，数"箱体存在"与"带战利品表"各多少。
     * 返回 {@code [存在, 带表]}。
     */
    public static int[] verifyChests(ServerLevel level, String scenePath, BlockPos origin) {
        load();
        List<Prop> props = TABLE.getOrDefault(scenePath, List.of());
        int found = 0;
        int withLoot = 0;
        int expected = 0;
        for (Prop p : props) {
            if (p.loot() == null) {
                continue;
            }
            expected++;
            BlockPos pos = origin.offset(p.x(), p.y(), p.z());
            pos = findChestNear(level, pos);
            if (pos == null) {
                GuomanMod.LOGGER.warn("[七侠] 奖励箱缺位 {} @ 局部({},{},{}) 世界{}",
                        scenePath, p.x(), p.y(), p.z(), origin.offset(p.x(), p.y(), p.z()));
                continue;
            }
            found++;
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null && be.saveWithFullMetadata(level.registryAccess())
                    .contains("LootTable", net.minecraft.nbt.Tag.TAG_STRING)) {
                withLoot++;
            }
        }
        if (found != expected) {
            GuomanMod.LOGGER.warn("[七侠] 奖励箱对不上 {}：期望 {} / 实到 {}", scenePath, expected, found);
        }
        return new int[]{found, withLoot};
    }

    /** 自检：数一下 26 座场景一共落了多少件、多少个箱子（只在 GUOMAN_SCENERY_TEST 时调用）。 */
    public static String summarize(ServerLevel level) {
        load();
        int scenes = 0;
        int props = 0;
        for (QixiaScenery.SceneRef ref : QixiaScenery.refs()) {
            int n = propCount(ref.path());
            if (n > 0) {
                scenes++;
            }
            props += n;
        }
        int okTables = 0;
        for (String scene : TABLE.keySet()) {
            var key = net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.LOOT_TABLE,
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "chests/" + scene));
            var table = level.getServer().reloadableRegistries().getLootTable(key);
            if (table != net.minecraft.world.level.storage.loot.LootTable.EMPTY) {
                okTables++;
            } else {
                GuomanMod.LOGGER.error("[七侠] 战利品表缺失：{}", key.location());
            }
        }
        return "[七侠] 陈设自检：" + scenes + " 座有陈设 / 共 " + props + " 件 / 奖励箱 " + totalChests
                + " 个 / 战利品表可用 " + okTables + "/" + TABLE.size();
    }
}

