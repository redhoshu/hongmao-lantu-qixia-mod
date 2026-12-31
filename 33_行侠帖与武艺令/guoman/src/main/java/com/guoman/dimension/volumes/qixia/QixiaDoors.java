package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v16 真门：建筑包里的 36 座场景都是"壳"——室内是封闭盒子，墙上没有洞，
 * 门外看着像门，其实进不去（离线审计：259 个室内站立连通块，开门前可走进去 0 个）。
 *
 * <p>门位不在运行时算，而是在离线用 {@code tools/scenegen/door_plan.py} 在
 * "结构 NBT + 模组落位时铺的外围地基"这份虚拟世界里算通、再逐个门位复灌验证，
 * 最后落到 {@code data/guoman/qixia_doors.txt}。运行时只做搬运：
 * <ol>
 *   <li>{@code air}：清成空气（凿门洞、门口落脚空间）；</li>
 *   <li>{@code blk}：补石砖（门台、台阶、栈道踩面）；</li>
 *   <li>{@code lad}：贴墙立梯子（高层台地宫殿的门，从地面直通门楣）；</li>
 * </ol>
 * 坐标都是结构局部坐标，运行时加到 origin 上。老存档同样执行一遍即可，
 * 反复执行只是把同样的方块再写一次，没有副作用。
 */
public final class QixiaDoors {

    private static final String TABLE = "/data/guoman/qixia_doors.txt";
    /** v17 修墙表：把 v16 假门缝当时写坏的格子按原结构方块补回去。 */
    private static final String FIX_TABLE = "/data/guoman/qixia_doors_repair.txt";
    private static final BlockState STEP = Blocks.STONE_BRICKS.defaultBlockState();
    private static final Direction[] HORIZ = {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private static Map<String, List<Op>> cache;
    private static Map<String, List<Fix>> fixCache;

    private QixiaDoors() {
    }

    /**
     * v17：修补老存档。v16 那份门表里混进了一批“台阶钻”——同一 x 上每升一格、z 就退一格，
     * 一路斜穿整栋楼，于是在正立面上留下一条从地面到屋脊的灰石砖缝，还把墙凿穿过。
     * 新表里这些条目已删除，但老存档的方块已经被改过了，必须按原结构方块写回。
     *
     * @return 实际回填的格数
     */
    public static int repair(ServerLevel level, String scene, BlockPos origin) {
        List<Fix> ops = loadFix().get(scene);
        if (ops == null || ops.isEmpty()) {
            return 0;
        }
        int fixed = 0;
        for (Fix op : ops) {
            BlockPos pos = origin.offset(op.x, op.y, op.z);
            BlockState target = op.block;
            if (level.getBlockState(pos) == target) {
                continue;
            }
            level.setBlock(pos, target, 3);
            fixed++;
        }
        if (fixed > 0) {
            GuomanMod.LOGGER.info("[七侠] 修墙 {}：回填 {} 格（清掉 v16 的假门缝）", scene, fixed);
        }
        return fixed;
    }

    /** 执行该场景的门方案：返回 {门格数, 场景门数, 0, 0, 0}。 */
    public static int[] apply(ServerLevel level, String scene, BlockPos origin, int w, int h, int d) {
        List<Op> ops = load().get(scene);
        if (ops == null || ops.isEmpty()) {
            return new int[]{0, 0, 0, 0, 0};
        }
        int air = 0;
        int blk = 0;
        int lad = 0;
        for (Op op : ops) {
            BlockPos pos = origin.offset(op.x, op.y, op.z);
            switch (op.kind) {
                case 'a' -> {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    air++;
                }
                case 'b' -> {
                    level.setBlock(pos, STEP, 3);
                    blk++;
                }
                case 'l' -> {
                    level.setBlock(pos, ladderState(level, pos), 3);
                    lad++;
                }
                default -> {
                }
            }
        }
        GuomanMod.LOGGER.info("[七侠] 开门 {}：清 {} 格 / 补台 {} 格 / 立梯 {} 格",
                scene, air, blk, lad);
        return new int[]{ops.size(), 1, 0, 0, 0};
    }

    /** 梯子要贴着实心方块：找四个方向里第一个实心的，朝向它。 */
    private static BlockState ladderState(ServerLevel level, BlockPos pos) {
        for (Direction dir : HORIZ) {
            BlockState behind = level.getBlockState(pos.relative(dir));
            if (!behind.isAir() && behind.isSolid()) {
                return Blocks.LADDER.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            }
        }
        return Blocks.LADDER.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
    }

    private static Map<String, List<Op>> load() {
        if (cache != null) {
            return cache;
        }
        Map<String, List<Op>> map = new HashMap<>();
        try (InputStream in = QixiaDoors.class.getResourceAsStream(TABLE)) {
            if (in == null) {
                GuomanMod.LOGGER.warn("[七侠] 找不到门方案表 {}", TABLE);
                cache = map;
                return cache;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            int total = 0;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] p = line.split(" ");
                if (p.length < 5) {
                    continue;
                }
                char kind = switch (p[1]) {
                    case "air" -> 'a';
                    case "blk" -> 'b';
                    case "lad" -> 'l';
                    default -> 0;
                };
                if (kind == 0) {
                    continue;
                }
                try {
                    int x = Integer.parseInt(p[2]);
                    int y = Integer.parseInt(p[3]);
                    int z = Integer.parseInt(p[4]);
                    map.computeIfAbsent(p[0], k -> new ArrayList<>()).add(new Op(kind, x, y, z));
                    total++;
                } catch (NumberFormatException ignored) {
                    // 坏行跳过
                }
            }
            GuomanMod.LOGGER.info("[七侠] 门方案表已载入：{} 格，{} 座场景", total, map.size());
        } catch (Exception e) {
            GuomanMod.LOGGER.warn("[七侠] 门方案表读取失败：{}", e.toString());
        }
        cache = map;
        return cache;
    }

    private record Op(char kind, int x, int y, int z) {
    }

    private record Fix(int x, int y, int z, BlockState block) {
    }

    private static Map<String, List<Fix>> loadFix() {
        if (fixCache != null) {
            return fixCache;
        }
        Map<String, List<Fix>> map = new HashMap<>();
        try (InputStream in = QixiaDoors.class.getResourceAsStream(FIX_TABLE)) {
            if (in == null) {
                fixCache = map;
                return fixCache;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            int total = 0;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] p = line.split(" ");
                if (p.length < 5) {
                    continue;
                }
                try {
                    int x = Integer.parseInt(p[2]);
                    int y = Integer.parseInt(p[3]);
                    int z = Integer.parseInt(p[4]);
                    BlockState st;
                    if ("blk".equals(p[1]) && p.length > 5) {
                        ResourceLocation id = ResourceLocation.parse(p[5]);
                        st = BuiltInRegistries.BLOCK.get(id).defaultBlockState();
                    } else {
                        st = Blocks.AIR.defaultBlockState();
                    }
                    map.computeIfAbsent(p[0], k -> new ArrayList<>()).add(new Fix(x, y, z, st));
                    total++;
                } catch (Exception ignored) {
                    // 坏行跳过
                }
            }
            GuomanMod.LOGGER.info("[七侠] 修墙表已载入：{} 格，{} 座场景", total, map.size());
        } catch (Exception e) {
            GuomanMod.LOGGER.warn("[七侠] 修墙表读取失败：{}", e.toString());
        }
        fixCache = map;
        return fixCache;
    }
}
