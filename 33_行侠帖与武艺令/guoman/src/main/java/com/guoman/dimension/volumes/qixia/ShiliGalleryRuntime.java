package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;

import java.util.HashSet;
import java.util.Set;

/**
 * 十里画廊 · 10000 格流式长廊。
 *
 * <p><b>为什么不是结构文件：</b>10000 × 47 的地皮加几万株樱花是千万级方块，
 * 结构方块自身只到 48³，真写成 structure 会有几十 MB，一 place 就把服务端按死。
 * 所以改成"走到哪长到哪"：玩家靠近哪个区块，就用同一套确定性公式把那个区块铺出来，
 * 视觉上是一条连续的十里长廊，内存里只有身边百来格。
 *
 * <p><b>为什么是确定性公式：</b>同一个 (x, z) 永远算出同一个结果，所以
 * 重进世界、区块卸载再加载都不会长出两样的东西，也不需要保存每个方块的生成记录。
 * 只有"这个区块已经铺过、别再动玩家改过的方块"这一件事需要记账，走 {@link Data}。
 *
 * <p>公式与 {@code tools/scenegen/gallery_long.py} 逐行对应，改一边必须改另一边。
 */
public final class ShiliGalleryRuntime {

    /** 长廊总长（格）。 */
    public static final int LENGTH = 10000;
    /** NBT entrance west of the boardwalk. Keep the 10,000-block stream clear of all other sites. */
    public static final String ENTRANCE = "qixia_shili_gallery";
    private static final BlockPos COURT=QixiaScenery.plazaOf(ENTRANCE);
    public static final int X_MIN = (COURT.getX()+144)&~15;
    public static final int X_MAX = X_MIN+LENGTH-1;
    public static final int Z_BASE = QixiaScenery.originOf(ENTRANCE).getZ()+23;

    public static boolean corridor(BlockPos p){
        return p.getX()>=COURT.getX() && p.getX()<=X_MAX+24 && Math.abs(p.getZ()-Z_BASE)<=68;
    }

    /** 地面 y：与锚点 72 一致，削山填沟后是一条平整路基。 */
    public static final int GROUND = 72;

    /** 走廊半宽、外缘过渡带宽度。 */
    private static final int HALF = 22;
    private static final int BANK = 5;

    /** 单次 tick 最多铺几个区块，防止玩家高速飞行时一帧铺十几个区块把服务器拖住。 */
    private static final int CHUNKS_PER_TICK = 1;

    private static final String DATA_NAME = "guoman_shili_gallery";

    private ShiliGalleryRuntime() {
    }

    // ------------------------------------------------------------------ 骨架

    /** 三层正弦叠加，振幅 ±16，永远甩不出走廊。 */
    public static int streamZ(int x) {
        double v = 10.0 * Math.sin(x / 53.0)
                + 4.0 * Math.sin(x / 17.0)
                + 2.0 * Math.sin(x / 5.5);
        return (int) Math.round(v);
    }

    /** 半宽缓慢呼吸，避免两侧像用尺子画的。 */
    public static int halfWidth(int x) {
        double v = 2.0 * Math.sin(x / 29.0) + 1.5 * Math.sin(x / 7.0);
        return HALF + (int) Math.round(v);
    }

    /** 木栈道中心：贴北岸、离溪 8 格，跟着溪一起摆。 */
    public static int walkZ(int x) {
        return streamZ(x) - 8;
    }

    /** 走廊中心线在世界坐标里的 z。 */
    public static int centerZ(int x) {
        return Z_BASE + streamZ(x);
    }

    /** 给定 x 是否落在长廊范围内。 */
    public static boolean inRange(int x) {
        return x >= X_MIN && x <= X_MAX;
    }

    /** 某点是否落在走廊（含过渡带）的 z 范围内。 */
    public static boolean inBand(int x, int z) {
        if (!inRange(x)) {
            return false;
        }
        return Math.abs(z - centerZ(x)) <= halfWidth(x) + BANK;
    }

    /** 长廊起点（给命令传送用）。 */
    public static BlockPos startPos() {
        return new BlockPos(X_MIN, GROUND + 1, Z_BASE + walkZ(X_MIN));
    }

    // ------------------------------------------------------------------ 确定性哈希

    /**
     * 32 位整数哈希，与 Python 的 {@code h32} 逐位对应。
     * 用 long 计算再截断，避免 Java int 溢出语义和 Python 无符号取模对不上。
     */
    public static long h32(long a, long b) {
        long x = (a * 374761393L + b * 668265263L + 1442695040L) & 0xFFFFFFFFL;
        x = ((x ^ (x >>> 13)) * 1274126177L) & 0xFFFFFFFFL;
        return (x ^ (x >>> 16)) & 0xFFFFFFFFL;
    }

    public static int rnd(int a, int b, int n) {
        return (int) (h32(a, b) % n);
    }

    // ------------------------------------------------------------------ tick 入口

    /** 每个服务端 tick 调一次：给每个在长廊附近的玩家，补铺他脚下的区块。 */
    public static void tick(ServerLevel level) {
        if (!level.dimension().equals(QixiaDimension.DIMENSION)) {
            return;
        }
        Data data = data(level);
        int budget = CHUNKS_PER_TICK;
        for (ServerPlayer player : level.players()) {
            if (budget <= 0) {
                break;
            }
            // 离走廊中心线太远的玩家不管：长廊只贴着那条基准带
            if (Math.abs(player.getZ() - Z_BASE) > 90) {
                continue;
            }
            int pcx = player.chunkPosition().x;
            int pcz = player.chunkPosition().z;
            // 从近到远：先脚下，再前后各一圈
            for (int ring = 0; ring <= 2 && budget > 0; ring++) {
                for (int dx = -ring; dx <= ring && budget > 0; dx++) {
                    for (int dz = -ring; dz <= ring && budget > 0; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
                            continue;
                        }
                        int cx = pcx + dx;
                        int cz = pcz + dz;
                        if (!chunkTouchesBand(cx, cz)) {
                            continue;
                        }
                        if (data.done.contains(key(cx, cz))) {
                            continue;
                        }
                        decorateChunk(level, cx, cz);
                        data.done.add(key(cx, cz));
                        data.setDirty();
                        budget--;
                    }
                }
            }
        }
    }

    /** 这个区块的 z 范围是否和走廊带相交（用 x 中点的带宽近似即可）。 */
    private static boolean chunkTouchesBand(int cx, int cz) {
        int midX = cx * 16 + 8;
        if (!inRange(midX)) {
            return false;
        }
        int zLo = cz * 16;
        int zHi = zLo + 15;
        int c = centerZ(clamp(midX, X_MIN, X_MAX));
        int hw = halfWidth(clamp(midX, X_MIN, X_MAX)) + BANK;
        return zHi >= c - hw && zLo <= c + hw;
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
    }

    // ------------------------------------------------------------------ 铺一个区块

    private static void decorateChunk(ServerLevel level, int cx, int cz) {
        int x0 = cx * 16;
        int z0 = cz * 16;

        // 1) 地形：只写本区块内的列，跨界的交给邻区块自己处理
        for (int lx = 0; lx < 16; lx++) {
            int x = x0 + lx;
            if (!inRange(x)) {
                continue;
            }
            for (int lz = 0; lz < 16; lz++) {
                int z = z0 + lz;
                if (!inBand(x, z)) {
                    continue;
                }
                terrain(level, x, z);
            }
        }

        // 2) 木栈道 + 两侧石柱峰林
        for (int lx = 0; lx < 16; lx++) {
            int x = x0 + lx;
            if (inRange(x)) {
                walkway(level, x);
                pillars(level, x);
            }
        }

        // 3) 樱花：只由"树心所在区块"种，避免邻区块重复种一遍
        for (int tx = x0 - 4; tx <= x0 + 19; tx++) {
            if ((tx >> 4) != cx || !inRange(tx)) {
                continue;
            }
            plantTreesAt(level, tx);
        }

        // 4) 歇脚亭：每 84 格一座，落在南岸
        for (int tx = x0 - 5; tx <= x0 + 20; tx++) {
            if ((tx >> 4) != cx || !inRange(tx) || Math.floorMod(tx, 84) != 42) {
                continue;
            }
            pavilion(level, tx, centerZ(tx) + 9);
        }

        // 5) 牌坊：起点 x=X_MIN 与之后每 960 格一座
        for (int tx = x0 - 6; tx <= x0 + 21; tx++) {
            if ((tx >> 4) != cx || !inRange(tx) || Math.floorMod(tx-X_MIN, 960) != 0) {
                continue;
            }
            archway(level, tx, Z_BASE + walkZ(tx) - 4);
        }

        // 6) 红瓦楼阁（南岸台缘）+ 白石灯塔（北岸），大瀑布，跨谷索桥
        for (int tx = x0 - 10; tx <= x0 + 25; tx++) {
            if ((tx >> 4) != cx || !inRange(tx)) {
                continue;
            }
            int m = Math.floorMod(tx-X_MIN, 960);
            if (m == 480) {
                int c = centerZ(tx);
                pagoda(level, tx, c + halfWidth(tx) - 4);
                lighthouse(level, tx + 14, c - halfWidth(tx) + 6);
            }
            if (m == 720) {
                cascade(level, tx);
            }
            // 三层重檐大殿：在每 960 格的后段，落在北岸（与红瓦楼阁隔河相望）
            if (m == 600) {
                int c = centerZ(tx);
                greatHall(level, tx, c - halfWidth(tx) + 10);
            }
            if (Math.floorMod(tx-X_MIN, 480) == 240) {
                ropeBridge(level, tx);
            }
        }
    }

    // ------------------------------------------------------------------ 地形

    private static void terrain(ServerLevel level, int x, int z) {
        int c = centerZ(x);
        int hw = halfWidth(x);
        int d = Math.abs(z - c);

        // 先把地面以上清空：山体让路，形成一条被切开的山路。只在首次铺区块时做。
        clearColumn(level, x, z);

        if (d <= 2) {
            // 溪：溪床下沉一格，水面与地面齐平
            set(level, x, GROUND - 2, z, Blocks.STONE);
            set(level, x, GROUND - 1, z, Blocks.GRAVEL);
            set(level, x, GROUND, z, Blocks.WATER);
            return;
        }

        if (d <= 3) {
            set(level, x, GROUND - 1, z, Blocks.GRAVEL);
            set(level, x, GROUND, z, rnd(x, z, 3) == 0
                    ? Blocks.MOSSY_COBBLESTONE : Blocks.GRAVEL);
            if (rnd(x, z, 11) == 0) {
                set(level, x, GROUND + 1, z, Blocks.MOSSY_COBBLESTONE);
            }
            return;
        }

        if (d > hw) {
            // 过渡带：草压到低一格，按噪声缺格，形成齿状坡脚而不是镶边
            if (rnd(x, z, 5) < 3) {
                return;
            }
            set(level, x, GROUND - 1, z, Blocks.GRASS_BLOCK);
            if (rnd(x, z, 7) == 0) {
                set(level, x, GROUND, z, Blocks.SHORT_GRASS);
            }
            return;
        }

        // 走廊内的草地
        set(level, x, GROUND - 2, z, Blocks.STONE);
        set(level, x, GROUND - 1, z, Blocks.DIRT);
        set(level, x, GROUND, z, Blocks.GRASS_BLOCK);

        int r = rnd(x, z, 101);
        if (r < 7) {
            set(level, x, GROUND + 1, z, Blocks.SHORT_GRASS);
        } else if (r < 10) {
            set(level, x, GROUND + 1, z, Blocks.FERN);
        } else if (r == 10 && d > 8) {
            set(level, x, GROUND + 1, z, Blocks.PINK_PETALS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.PinkPetalsBlock.AMOUNT, rnd(x, z, 4) + 1)
                    .setValue(net.minecraft.world.level.block.PinkPetalsBlock.FACING, Direction.NORTH));
        } else if (r == 11) {
            set(level, x, GROUND + 1, z, rnd(x, z, 2) == 0
                    ? Blocks.OXEYE_DAISY : Blocks.DANDELION);
        }
    }

    /** 清掉地面以上的方块，只清到 GROUND+18，别把天上的东西也削了。 */
    private static void clearColumn(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = GROUND + 1; y <= GROUND + 18; y++) {
            pos.set(x, y, z);
            BlockState s = level.getBlockState(pos);
            if (!s.isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    // ------------------------------------------------------------------ 木栈长廊

    private static void walkway(ServerLevel level, int x) {
        int wz = Z_BASE + walkZ(x);
        // 走廊带外不铺
        if (Math.abs(wz - centerZ(x)) > halfWidth(x)) {
            return;
        }
        // 原作是白石栈道，不是木栈：三格宽，中间走人，两侧压边
        for (int dz = -1; dz <= 1; dz++) {
            Block stone = (dz == 0) ? Blocks.SMOOTH_STONE : Blocks.POLISHED_DIORITE;
            set(level, x, GROUND + 1, wz + dz, stone);
        }
        if (Math.floorMod(x, 3) == 0) {
            for (int dz = -1; dz <= 1; dz += 2) {
                set(level, x, GROUND, wz + dz, Blocks.STONE_BRICKS);
                set(level, x, GROUND - 1, wz + dz, Blocks.STONE_BRICKS);
            }
        }
        // 石栏：短柱 + 偶尔一段横杆
        for (int dz = -2; dz <= 2; dz += 4) {
            set(level, x, GROUND + 2, wz + dz, Blocks.STONE_BRICK_WALL);
            if (Math.floorMod(x, 4) == 0) {
                set(level, x, GROUND + 3, wz + dz, Blocks.STONE_BRICK_WALL);
                set(level, x, GROUND + 4, wz + dz, Blocks.SMOOTH_STONE_SLAB);
            }
        }
    }

    // ------------------------------------------------------------------ 喀斯特石柱

    /**
     * 两侧竖直石柱峰林——这才是张家界十里画廊的本体。
     * 原作全景地图上，溪谷两侧是近乎垂直的柱状岩壁，半山有楼阁，不是缓坡草地。
     */
    private static void pillars(ServerLevel level, int x) {
        int c = centerZ(x);
        int hw = halfWidth(x);
        int mx = Math.floorMod(x-X_MIN, 960);
        if (mx < 7 || mx >= 953 || (mx >= 466 && mx <= 502)) {
            return;                         // 牌坊、楼阁、灯塔前后不长柱
        }
        for (int side = -1; side <= 1; side += 2) {
            int phase = side < 0 ? 0 : 5;
            if (Math.floorMod(x, 17) != phase) {
                continue;
            }
            int cz = c + side * (hw - 7 + rnd(x, side * 11, 4) - 1);
            if (Math.abs(cz - (Z_BASE + walkZ(x))) <= 4) {
                continue;
            }
            int r = 2 + rnd(x, side * 13, 2);
            int h = 18 + rnd(x, side * 17, 21);
            boolean sharp = rnd(x, side * 29, 10) >= 7;   // 三成灰白尖柱，其余覆苔
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 > r * r) {
                        continue;
                    }
                    int px = x + dx;
                    int pz = cz + dz;
                    for (int y = 1; y <= h; y++) {
                        double t = (double) y / h;
                        Block mat;
                        if (sharp) {
                            int rr = t < 0.55 ? r : (t < 0.85 ? r - 1 : 0);
                            if (d2 > rr * rr) {
                                continue;
                            }
                            if (t < 0.30) {
                                mat = Blocks.STONE;
                            } else if (t < 0.70) {
                                mat = rnd(px, y, 3) == 0 ? Blocks.DIORITE : Blocks.CALCITE;
                            } else {
                                mat = rnd(px + y, pz, 4) == 0
                                        ? Blocks.CALCITE : Blocks.SMOOTH_STONE;
                            }
                        } else {
                            if (y > h * 0.72 && d2 > (r - 1) * (r - 1)) {
                                continue;
                            }
                            if (t < 0.16) {
                                mat = Blocks.TUFF;
                            } else if (t < 0.38) {
                                mat = rnd(px, y, 3) == 0
                                        ? Blocks.MOSSY_COBBLESTONE : Blocks.TUFF;
                            } else {
                                mat = rnd(px + y, pz, 3) == 0
                                        ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE;
                            }
                        }
                        set(level, px, GROUND - 1 + y, pz, mat);
                    }
                    // 柱顶：苔柱铺苔草，尖柱只留白岩
                    if (!sharp) {
                        set(level, px, GROUND + h, pz,
                                rnd(px, pz, 3) == 0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
                    }
                    // 柱脚碎石，别是拔地而起的圆柱
                    if (d2 > (r - 1) * (r - 1) && rnd(px + 5, pz + 2, 3) == 0) {
                        set(level, px, GROUND + 1, pz, Blocks.MOSSY_COBBLESTONE);
                    }
                }
            }
            // 柱顶樱花：三成柱子一株就够，密了连成粉云
            if (rnd(x, side * 23, 3) == 0) {
                sakuraOnTop(level, x, cz, GROUND + h + 1, x * 5 + side * 7);
            }
        }
    }

    /** 柱顶的樱花：比谷底小一号，冠照样是扁盘 + 裙边。 */
    private static void sakuraOnTop(ServerLevel level, int x, int z, int ground, int seed) {
        BlockState logY = Blocks.CHERRY_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState logX = Blocks.CHERRY_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState logZ = Blocks.CHERRY_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState leaf = Blocks.CHERRY_LEAVES.defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, Boolean.TRUE)
                .setValue(LeavesBlock.DISTANCE, 1);

        int h = 4 + rnd(seed, 1, 3);
        for (int i = 0; i < h; i++) {
            set(level, x, ground + i, z, logY);
        }
        int top = ground + h;
        int[][] canopy = new int[3][3];
        canopy[0][0] = x;
        canopy[0][1] = top;
        canopy[0][2] = z;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int b = 0; b < 2; b++) {
            int[] d = dirs[(b + rnd(seed, 10, 4)) % 4];
            int bx = x;
            int by = top - 2;
            int bz = z;
            for (int s = 0; s < 2; s++) {
                bx += d[0];
                bz += d[1];
                if (s > 0) {
                    by++;
                }
                set(level, bx, by, bz, d[0] != 0 ? logX : logZ);
            }
            canopy[b + 1][0] = bx;
            canopy[b + 1][1] = by + 1;
            canopy[b + 1][2] = bz;
        }
        for (int[] cp : canopy) {
            int cx = cp[0];
            int cy = cp[1];
            int cz = cp[2];
            int r = 2;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz > r * r) {
                        continue;
                    }
                    if (rnd(cx + dx, cz + dz, 9) == 0) {
                        continue;
                    }
                    set(level, cx + dx, cy, cz + dz, leaf);
                }
            }
            int rs = r + 1;
            for (int dx = -rs; dx <= rs; dx++) {
                for (int dz = -rs; dz <= rs; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 <= r * r || d2 > rs * rs) {
                        continue;
                    }
                    if (rnd(cx + dx + 4, cz + dz + 6, 4) > 1) {
                        continue;
                    }
                    set(level, cx + dx, cy - 1, cz + dz, leaf);
                }
            }
        }
    }

    // ------------------------------------------------------------------ 樱花树

    private static void plantTreesAt(ServerLevel level, int x) {
        int c = centerZ(x);
        int hw = halfWidth(x);
        // 注意：Java 的 % 对负数返回负值，这里必须 floorMod，否则 x<0 的每一列
        // 都会被误判成"靠近亭子/牌坊"而跳过种树（Python 的 % 是正数语义，预览图看不出这个问题）。
        int m84 = Math.floorMod(x, 84);
        int m960 = Math.floorMod(x-X_MIN, 960);
        boolean nearPav = m84 <= 6 || m84 >= 78;
        boolean nearArch = m960 <= 9 || m960 >= 951;

        for (int side = -1; side <= 1; side += 2) {
            int phase = side < 0 ? 1 : 7;
            if (Math.floorMod(x, 22) != phase) {
                continue;
            }
            if (side > 0 && (nearPav || nearArch)) {
                continue;
            }
            if (side < 0 && nearArch) {
                continue;
            }
            int bandLo = 10;
            int bandHi = hw - 6;
            if (bandHi <= bandLo) {
                continue;
            }
            int z = c + side * (bandLo + rnd(x, side * 77, bandHi - bandLo + 1));
            if (Math.abs(z - (Z_BASE + walkZ(x))) <= 4) {
                continue;
            }
            int h = 8 + rnd(x, side * 31, 5);
            sakura(level, x, z, h, x * 7 + side * 13);
        }
    }

    private static void sakura(ServerLevel level, int x, int z, int h, int seed) {
        BlockState logY = Blocks.CHERRY_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState logX = Blocks.CHERRY_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState logZ = Blocks.CHERRY_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState leaf = Blocks.CHERRY_LEAVES.defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, Boolean.TRUE)
                .setValue(LeavesBlock.DISTANCE, 1);

        int g = GROUND;
        // 板根：地面上斜出去一两格
        for (int i = 0; i < 2; i++) {
            int dx = rnd(seed, 90 + i, 2) == 0 ? -1 : 1;
            int dz = rnd(seed, 95 + i, 2) == 0 ? -1 : 1;
            set(level, x + dx, g, z + dz, Blocks.CHERRY_LOG);
        }
        for (int i = 1; i <= h; i++) {
            set(level, x, g + i, z, logY);
        }
        int top = g + h;

        // 斜枝：3 根，向外 2~3 格、末端抬 1 格；记录冠心
        int[][] canopy = new int[4][3];
        canopy[0][0] = x;
        canopy[0][1] = top + 1;
        canopy[0][2] = z;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int b = 0; b < 3; b++) {
            int[] d = dirs[(b + rnd(seed, 10, 4)) % 4];
            int bx = x;
            int by = top - 3 + rnd(seed, 20 + b, 2);
            int bz = z;
            int steps = 2 + rnd(seed, 30 + b, 2);
            for (int s = 0; s < steps; s++) {
                bx += d[0];
                bz += d[1];
                if (s > 0) {
                    by++;
                }
                set(level, bx, by, bz, d[0] != 0 ? logX : logZ);
            }
            canopy[b + 1][0] = bx;
            canopy[b + 1][1] = by + 1;
            canopy[b + 1][2] = bz;
        }

        // 冠：半径 3 的扁盘（主层 + 三成上层）+ 半径 4 低一格的裙边
        for (int[] cp : canopy) {
            int cx = cp[0];
            int cy = cp[1];
            int cz = cp[2];
            int r = 3;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 > r * r) {
                        continue;
                    }
                    if (rnd(cx + dx, cz + dz, 17) == 0) {
                        continue;
                    }
                    set(level, cx + dx, cy, cz + dz, leaf);
                    if (d2 <= (r - 1) * (r - 1) && rnd(cx + dx, cz + dz, 5) < 2) {
                        set(level, cx + dx, cy + 1, cz + dz, leaf);
                    }
                }
            }
            int rs = r + 1;
            for (int dx = -rs; dx <= rs; dx++) {
                for (int dz = -rs; dz <= rs; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 <= r * r || d2 > rs * rs) {
                        continue;
                    }
                    if (rnd(cx + dx + 5, cz + dz + 9, 5) > 1) {
                        continue;
                    }
                    set(level, cx + dx, cy - 1, cz + dz, leaf);
                }
            }
        }

        // 树下落英
        for (int i = 0; i < 9 + rnd(seed, 40, 6); i++) {
            int px = x + rnd(seed, 50 + i, 11) - 5;
            int pz = z + rnd(seed, 60 + i, 11) - 5;
            set(level, px, g + 1, pz, Blocks.PINK_PETALS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.PinkPetalsBlock.AMOUNT, rnd(seed, 70 + i, 4) + 1)
                    .setValue(net.minecraft.world.level.block.PinkPetalsBlock.FACING, Direction.NORTH));
        }
    }

    // ------------------------------------------------------------------ 歇脚亭

    private static void pavilion(ServerLevel level, int cx, int cz) {
        int y = GROUND + 1;
        // 台基 7×7
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                set(level, cx + dx, y - 1, cz + dz, Blocks.STONE_BRICKS);
                if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                    set(level, cx + dx, y, cz + dz, Blocks.SMOOTH_STONE_SLAB
                            .defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }
        // 四柱 + 柱础
        for (int dx = -2; dx <= 2; dx += 4) {
            for (int dz = -2; dz <= 2; dz += 4) {
                set(level, cx + dx, y, cz + dz, Blocks.STONE_BRICK_WALL);
                for (int i = 1; i <= 4; i++) {
                    set(level, cx + dx, y + i, cz + dz, Blocks.CHERRY_LOG);
                }
            }
        }
        // 坐凳栏杆
        for (int dx = -2; dx <= 2; dx++) {
            set(level, cx + dx, y + 1, cz - 2, Blocks.CHERRY_FENCE);
            set(level, cx + dx, y + 1, cz + 2, Blocks.CHERRY_FENCE);
        }
        for (int dz = -1; dz <= 1; dz++) {
            set(level, cx - 2, y + 1, cz + dz, Blocks.CHERRY_FENCE);
            set(level, cx + 2, y + 1, cz + dz, Blocks.CHERRY_FENCE);
        }
        // 额枋
        for (int dx = -2; dx <= 2; dx++) {
            set(level, cx + dx, y + 5, cz - 2, Blocks.CHERRY_PLANKS);
            set(level, cx + dx, y + 5, cz + 2, Blocks.CHERRY_PLANKS);
        }
        for (int dz = -1; dz <= 1; dz++) {
            set(level, cx - 2, y + 5, cz + dz, Blocks.CHERRY_PLANKS);
            set(level, cx + 2, y + 5, cz + dz, Blocks.CHERRY_PLANKS);
        }
        // 三叠翘檐：逐层外扩 2 格，每层上收 1 格
        roof(level, cx - 2, cx + 2, cz - 2, cz + 2, y + 6, 3, 2);
        // 檐下吊灯
        set(level, cx, y + 5, cz, Blocks.LANTERN);
    }

    /** 简化翘檐：每叠比下一叠外扩 expand、高 1，顶上一圈脊。 */
    private static void roof(ServerLevel level, int x0, int x1, int z0, int z1, int y,
                             int tiers, int expand) {
        int a0 = x0;
        int a1 = x1;
        int b0 = z0;
        int b1 = z1;
        for (int t = 0; t < tiers; t++) {
            for (int x = a0 - expand; x <= a1 + expand; x++) {
                for (int z = b0 - expand; z <= b1 + expand; z++) {
                    boolean edge = x <= a0 - expand + 1 || x >= a1 + expand - 1
                            || z <= b0 - expand + 1 || z >= b1 + expand - 1;
                    Block mat;
                    if (edge) {
                        mat = Blocks.DEEPSLATE_TILES;
                    } else if (x == a0 - expand || x == a1 + expand
                            || z == b0 - expand || z == b1 + expand) {
                        mat = Blocks.POLISHED_DEEPSLATE;
                    } else {
                        mat = (t % 2 == 0) ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE;
                    }
                    set(level, x, y + t, z, mat);
                }
            }
            a0 += 2;
            a1 -= 2;
            b0 += 2;
            b1 -= 2;
            if (a0 > a1 || b0 > b1) {
                break;
            }
        }
        // 脊
        for (int x = a0; x <= a1; x++) {
            set(level, x, y + tiers, (b0 + b1) / 2, Blocks.CHERRY_LOG);
        }
    }

    // ------------------------------------------------------------------ 木牌坊

    private static void archway(ServerLevel level, int cx, int cz) {
        int y = GROUND + 1;
        // 四柱两跨，柱脚垫石
        for (int dx : new int[]{-4, -1, 1, 4}) {
            for (int i = 0; i <= 5; i++) {
                set(level, cx + dx, y + i, cz, Blocks.CHERRY_LOG);
            }
            set(level, cx + dx, y - 1, cz, Blocks.STONE_BRICKS);
        }
        // 横梁
        for (int dx = -5; dx <= 5; dx++) {
            set(level, cx + dx, y + 5, cz, Blocks.CHERRY_PLANKS);
            if (Math.abs(dx) <= 4) {
                set(level, cx + dx, y + 6, cz, Blocks.CHERRY_PLANKS);
            }
        }
        // 檐
        roof(level, cx - 4, cx + 4, cz - 1, cz + 1, y + 7, 2, 2);
        // 两盏宫灯
        for (int dx : new int[]{-2, 2}) {
            set(level, cx + dx, y + 3, cz, Blocks.LANTERN);
        }
    }

    // ------------------------------------------------------------------ 红瓦楼阁 / 白石灯塔

    /** 清一片圆形空腔，楼阁和灯塔要占住这块地，不然被柱子和坡土埋掉。 */
    private static void clearArea(ServerLevel level, int cx, int cz, int r, int top) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                for (int y = GROUND - 4; y <= top; y++) {
                    set(level, cx + dx, y, cz + dz, Blocks.AIR);
                }
            }
        }
    }

    /** 台基下的石砌基础，别让楼阁悬空。 */
    private static void footing(ServerLevel level, int cx, int cz, int r, Block cap) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                for (int y = GROUND - 8; y < GROUND; y++) {
                    set(level, cx + dx, y, cz + dz,
                            (Math.floorMod(y, 3) == 0) ? Blocks.MOSSY_COBBLESTONE : cap);
                }
            }
        }
    }

    /** 单色翘檐，红瓦顶用。脊上压金。 */
    private static void roofColored(ServerLevel level, int x0, int x1, int z0, int z1, int y,
                                    int tiers, int expand, Block tile, Block ridge) {
        int a0 = x0, a1 = x1, b0 = z0, b1 = z1;
        for (int t = 0; t < tiers; t++) {
            for (int x = a0 - expand; x <= a1 + expand; x++) {
                for (int z = b0 - expand; z <= b1 + expand; z++) {
                    boolean rim = x == a0 - expand || x == a1 + expand
                            || z == b0 - expand || z == b1 + expand;
                    set(level, x, y + t, z, rim ? ridge : tile);
                }
            }
            a0 += 2;
            a1 -= 2;
            b0 += 2;
            b1 -= 2;
            if (a0 > a1 || b0 > b1) {
                break;
            }
        }
        for (int x = a0; x <= a1; x++) {
            set(level, x, y + tiers, (b0 + b1) / 2, Blocks.GOLD_BLOCK);
        }
    }

    private static int curveHeight(int d, int D, int T) {
        if (D <= 0) {
            return T;
        }
        double t = Math.min(1.0, (double) d / D);
        return (int) Math.round(T * Math.pow(t, 0.55));
    }

    /**
     * 曲面屋顶（庑殿 / 歇山）：檐口一整圈平压边，瓦面按高度场起坡，
     * 四角连续起翘，屋面从檐口实心填到高度场。对应 Python 端 guzhu.eave_roof。
     */
    private static int eaveRoof(ServerLevel level, int x0, int x1, int z0, int z1, int y,
                                int T, int over, Block tile, Block tile2,
                                Block eave, boolean hip) {
        int ex0 = x0 - over;
        int ex1 = x1 + over;
        int ez0 = z0 - over;
        int ez1 = z1 + over;
        int D = Math.min((ex1 - ex0) / 2, (ez1 - ez0) / 2);
        for (int x = ex0; x <= ex1; x++) {
            for (int z = ez0; z <= ez1; z++) {
                int dx = Math.min(x - ex0, ex1 - x);
                int dz = Math.min(z - ez0, ez1 - z);
                int dist = Math.min(dx, dz);
                int h = curveHeight(dist, D, T);
                if (hip && dx < 2) {
                    h = Math.min(h, Math.max(1, T - 2));
                }
                if (dx <= 2 && dz <= 2) {
                    h += Math.max(0, 2 - Math.max(dx, dz));
                }
                h = Math.max(1, h);
                if (dist == 0) {
                    set(level, x, y, z, eave);
                }
                for (int yy = y + 1; yy <= y + h; yy++) {
                    set(level, x, yy, z, (Math.floorMod(x, 3) == 0) ? tile2 : tile);
                }
            }
        }
        return y + T;
    }

    /** 正脊：朱红走脊 + 两端金鸱吻 + 中央宝顶。 */
    private static void ridgeFinial(ServerLevel level, int cx, int cz, int y, int half,
                                    Block ridge, Block finial) {
        for (int x = cx - half; x <= cx + half; x++) {
            set(level, x, y, cz, ridge);
        }
        set(level, cx - half, y + 1, cz, finial);
        set(level, cx + half, y + 1, cz, finial);
        set(level, cx, y + 1, cz, finial);
    }

    /**
     * 红墙红瓦两层重檐楼阁——原作十里画廊台缘那一座。
     * 台基 → 一层殿身 → 腰檐 → 平座栏杆 → 二层 → 大顶檐 → 红脊金吻。
     */
    private static void pagoda(ServerLevel level, int cx, int cz) {
        clearArea(level, cx, cz, 9, GROUND + 30);
        footing(level, cx, cz, 7, Blocks.STONE_BRICKS);
        int y = GROUND + 1;
        // 台基：13x13 下压边 + 11x11 台面
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                set(level, cx + dx, y - 1, cz + dz,
                        (Math.abs(dx) == 6 || Math.abs(dz) == 6) ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS);
                if (Math.abs(dx) <= 5 && Math.abs(dz) <= 5) {
                    set(level, cx + dx, y, cz + dz,
                            (Math.abs(dx) == 5 || Math.abs(dz) == 5)
                                    ? Blocks.POLISHED_DIORITE : Blocks.STONE_BRICKS);
                }
            }
        }
        int b = y + 1;
        // 一层殿身 9x9，高 7：黄褐槛墙 + 朱红角柱 + 深红额枋 + 木格窗
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean edgeX = Math.abs(dx) == 4;
                boolean edgeZ = Math.abs(dz) == 4;
                if (!edgeX && !edgeZ) {
                    continue;
                }
                for (int i = 0; i < 7; i++) {
                    set(level, cx + dx, b + i, cz + dz, Blocks.ORANGE_TERRACOTTA);
                }
            }
        }
        // 角柱 + 檐柱
        for (int k = 0; k <= 3; k++) {
            int px = cx - 4 + (8 * k) / 3;
            for (int dz : new int[]{-4, 4}) {
                for (int i = 0; i < 7; i++) {
                    set(level, px, b + i, cz + dz, Blocks.RED_NETHER_BRICKS);
                }
            }
        }
        for (int k = 0; k <= 1; k++) {
            int pz = cz - 4 + 8 * k;
            for (int dx : new int[]{-4, 4}) {
                for (int i = 0; i < 7; i++) {
                    set(level, cx + dx, b + i, pz, Blocks.RED_NETHER_BRICKS);
                }
            }
        }
        // 额枋一圈
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz : new int[]{-4, 4}) {
                set(level, cx + dx, b + 6, cz + dz, Blocks.RED_TERRACOTTA);
            }
        }
        for (int dz = -4; dz <= 4; dz++) {
            for (int dx : new int[]{-4, 4}) {
                set(level, cx + dx, b + 6, cz + dz, Blocks.RED_TERRACOTTA);
            }
        }
        // 木格窗（每间中心两格高）
        for (int k = 0; k < 3; k++) {
            int wx = cx - 4 + (8 * k + 4) / 3;
            for (int dz : new int[]{-4, 4}) {
                set(level, wx, b + 2, cz + dz, Blocks.DARK_OAK_PLANKS);
                set(level, wx, b + 3, cz + dz, Blocks.DARK_OAK_PLANKS);
            }
        }
        // 南北门洞
        for (int dy = 1; dy <= 3; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                set(level, cx + dx, b + dy, cz + 4, Blocks.AIR);
                set(level, cx + dx, b + dy, cz - 4, Blocks.AIR);
            }
        }
        // 腰檐：出挑 2，扁屋顶
        int y2 = b + 6;
        eaveRoof(level, cx - 4, cx + 4, cz - 4, cz + 4, y2, 3, 2,
                Blocks.RED_TERRACOTTA, Blocks.RED_NETHER_BRICKS, Blocks.RED_CONCRETE, true);
        // 平座栏杆：二层内收 2 格
        int r = 5;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz : new int[]{-r, r}) {
                set(level, cx + dx, y2 + 4, cz + dz, Blocks.STRIPPED_OAK_LOG);
                if (Math.floorMod(dx, 3) == 0) {
                    set(level, cx + dx, y2 + 5, cz + dz, Blocks.DARK_OAK_PLANKS);
                }
            }
        }
        for (int dz = -r; dz <= r; dz++) {
            for (int dx : new int[]{-r, r}) {
                set(level, cx + dx, y2 + 4, cz + dz, Blocks.STRIPPED_OAK_LOG);
                if (Math.floorMod(dz, 3) == 0) {
                    set(level, cx + dx, y2 + 5, cz + dz, Blocks.DARK_OAK_PLANKS);
                }
            }
        }
        // 二层 5x5，高 4
        int b2 = y2 + 4;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                    boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                    for (int i = 0; i < 4; i++) {
                        set(level, cx + dx, b2 + i, cz + dz,
                                corner ? Blocks.RED_NETHER_BRICKS : Blocks.ORANGE_TERRACOTTA);
                    }
                }
            }
        }
        // 大顶檐
        int top = eaveRoof(level, cx - 2, cx + 2, cz - 2, cz + 2, b2 + 3, 6, 2,
                Blocks.RED_TERRACOTTA, Blocks.RED_NETHER_BRICKS, Blocks.RED_CONCRETE, true);
        ridgeFinial(level, cx, cz, top + 1, 4, Blocks.RED_TERRACOTTA, Blocks.GOLD_BLOCK);
        // 檐下宫灯
        set(level, cx - 5, b + 5, cz, Blocks.LANTERN);
        set(level, cx + 5, b + 5, cz, Blocks.LANTERN);
    }

    /**
     * 红墙蓝瓦三层重檐大殿——原作画廊东段那一座（map_r2c3）。
     * 台基 → 一层 15×11 → 腰檐 → 二层 11×7 → 腰檐 → 三层 7×5 → 大顶檐 → 朱红脊 + 金鸱吻。
     */
    private static void greatHall(ServerLevel level, int cx, int cz) {
        clearArea(level, cx, cz, 12, GROUND + 38);
        footing(level, cx, cz, 10, Blocks.STONE_BRICKS);
        int y = GROUND + 1;

        // 台基 17×13：外圈压边 + 台面
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                set(level, cx + dx, y - 1, cz + dz,
                        (Math.abs(dx) == 8 || Math.abs(dz) == 6) ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS);
                if (Math.abs(dx) <= 7 && Math.abs(dz) <= 5) {
                    set(level, cx + dx, y, cz + dz,
                            (Math.abs(dx) == 7 || Math.abs(dz) == 5)
                                    ? Blocks.POLISHED_DIORITE : Blocks.STONE_BRICKS);
                }
            }
        }

        // 一层殿身 15×11，高 7
        int b = y + 1;
        storeyShell(level, cx, cz, 7, 5, b, 7, 3, true);

        // 腰檐一：蓝灰瓦 + 朱红檐口，四角起翘
        int e1 = eaveRoof(level, cx - 7, cx + 7, cz - 5, cz + 5, b + 6, 3, 2,
                Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.WHITE_TERRACOTTA,
                Blocks.RED_CONCRETE, true);

        // 平座：二层座落在腰檐顶面上，腰檐较薄不做栏杆，免得栏杆浮在坡面上
        // 二层 11×7，高 5
        int b2 = e1 + 1;
        storeyShell(level, cx, cz, 5, 3, b2, 5, 2, false);
        int e2 = eaveRoof(level, cx - 5, cx + 5, cz - 3, cz + 3, b2 + 4, 3, 2,
                Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.WHITE_TERRACOTTA,
                Blocks.RED_CONCRETE, true);

        // 三层 7×5，高 4
        int b3 = e2 + 1;
        storeyShell(level, cx, cz, 3, 2, b3, 4, 1, false);
        int top = eaveRoof(level, cx - 3, cx + 3, cz - 2, cz + 2, b3 + 3, 6, 3,
                Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.WHITE_TERRACOTTA,
                Blocks.RED_CONCRETE, true);
        ridgeFinial(level, cx, cz, top + 1, 5, Blocks.RED_TERRACOTTA, Blocks.GOLD_BLOCK);

        // 檐下宫灯
        set(level, cx - 8, b + 5, cz, Blocks.LANTERN);
        set(level, cx + 8, b + 5, cz, Blocks.LANTERN);
        set(level, cx, b + 5, cz - 6, Blocks.LANTERN);
    }

    /** 屋身壳：墙 + 角柱 + 额枋 + 木格窗 + 正面门洞。hw/hd 是半宽/半深。 */
    private static void storeyShell(ServerLevel level, int cx, int cz, int hw, int hd,
                                    int y, int h, int bays, boolean door) {
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz = -hd; dz <= hd; dz++) {
                boolean edgeX = Math.abs(dx) == hw;
                boolean edgeZ = Math.abs(dz) == hd;
                if (!edgeX && !edgeZ) {
                    continue;
                }
                for (int i = 0; i < h; i++) {
                    set(level, cx + dx, y + i, cz + dz, Blocks.ORANGE_TERRACOTTA);
                }
            }
        }
        // 角柱
        for (int sx : new int[]{-hw, hw}) {
            for (int sz : new int[]{-hd, hd}) {
                for (int i = 0; i < h; i++) {
                    set(level, cx + sx, y + i, cz + sz, Blocks.RED_NETHER_BRICKS);
                }
            }
        }
        // 檐柱（按开间分柱）
        int spanX = 2 * hw;
        for (int k = 0; k <= bays; k++) {
            int px = cx - hw + (int) Math.round((double) spanX * k / bays);
            for (int sz : new int[]{-hd, hd}) {
                for (int i = 0; i < h; i++) {
                    set(level, px, y + i, cz + sz, Blocks.RED_NETHER_BRICKS);
                }
            }
        }
        // 额枋一圈
        for (int dx = -hw; dx <= hw; dx++) {
            for (int dz : new int[]{-hd, hd}) {
                set(level, cx + dx, y + h - 1, cz + dz, Blocks.RED_TERRACOTTA);
            }
        }
        for (int dz = -hd; dz <= hd; dz++) {
            for (int dx : new int[]{-hw, hw}) {
                set(level, cx + dx, y + h - 1, cz + dz, Blocks.RED_TERRACOTTA);
            }
        }
        // 木格窗：每间中心两格
        for (int k = 0; k < bays; k++) {
            int wx = cx - hw + (int) Math.round((double) spanX * (k + 0.5) / bays);
            for (int sz : new int[]{-hd, hd}) {
                set(level, wx, y + 1, cz + sz, Blocks.DARK_OAK_PLANKS);
                set(level, wx, y + 2, cz + sz, Blocks.DARK_OAK_PLANKS);
            }
        }
        // 正面（+z）当心间开门
        if (door) {
            for (int dy = 1; dy <= 3; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    set(level, cx + dx, y + dy, cz + hd, Blocks.AIR);
                }
            }
        }
    }

    /** 白石灯塔——原作画廊里瀑布旁那座，红顶灯室 + 金尖。 */
    private static void lighthouse(ServerLevel level, int cx, int cz) {
        clearArea(level, cx, cz, 5, GROUND + 26);
        footing(level, cx, cz, 4, Blocks.POLISHED_DIORITE);
        int y = GROUND + 1;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 4) {
                    set(level, cx + dx, y, cz + dz, Blocks.POLISHED_DIORITE);
                }
            }
        }
        for (int i = 1; i <= 18; i++) {
            int rr = i < 13 ? 2 : 1;
            for (int dx = -rr; dx <= rr; dx++) {
                for (int dz = -rr; dz <= rr; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) > rr + 1) {
                        continue;
                    }
                    if (Math.abs(dx) == rr || Math.abs(dz) == rr || rr == 1) {
                        set(level, cx + dx, y + i, cz + dz,
                                (i % 5 == 0) ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.QUARTZ_BLOCK);
                    }
                }
            }
        }
        // 灯室：红顶 + 灯芯 + 金尖
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, cx + dx, y + 19, cz + dz, Blocks.RED_TERRACOTTA);
            }
        }
        set(level, cx, y + 18, cz, Blocks.LANTERN);
        set(level, cx, y + 20, cz, Blocks.GOLD_BLOCK);
        set(level, cx, y + 21, cz, Blocks.GOLD_BLOCK);
    }

    /** 贴崖壁直落谷底的大瀑布：先掏竖井再灌水，水才是从崖面上下来的。 */
    private static void cascade(ServerLevel level, int x) {
        int z = centerZ(x) - halfWidth(x) + 1;
        for (int dx = -4; dx <= 4; dx++) {
            for (int yy = GROUND; yy <= GROUND + 23; yy++) {
                set(level, x + dx, yy, z, Blocks.AIR);
                set(level, x + dx, yy, z + 1, Blocks.AIR);
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            if (Math.abs(dx) == 4) {
                continue;
            }
            for (int yy = GROUND + 1; yy <= GROUND + 21; yy++) {
                set(level, x + dx, yy, z, Blocks.WATER);
                if (Math.abs(dx) <= 1) {
                    set(level, x + dx, yy, z + 1, Blocks.WATER);
                }
            }
        }
        // 崖顶檐口
        for (int dx = -4; dx <= 4; dx++) {
            set(level, x + dx, GROUND + 22, z, Blocks.STONE_BRICKS);
        }
        // 落点白雾与溅石
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = 0; dz <= 3; dz++) {
                if (rnd(x + dx, dz + 9, 3) == 0) {
                    set(level, x + dx, GROUND, z + dz, Blocks.WHITE_CONCRETE);
                }
            }
        }
        for (int dx : new int[]{-4, -3, 3, 4}) {
            set(level, x + dx, GROUND + 1, z, Blocks.MOSSY_COBBLESTONE);
            set(level, x + dx, GROUND + 2, z, Blocks.MOSSY_COBBLESTONE);
        }
    }

    /** 横跨深谷的索桥：木板 + 栏杆 + 两端桥墩。 */
    private static void ropeBridge(ServerLevel level, int x) {
        int c = centerZ(x);
        int hw = halfWidth(x);
        int y = GROUND + 8;
        int z0 = c - hw + 1;
        int z1 = c + hw - 1;
        for (int z = z0; z <= z1; z++) {
            set(level, x, y, z, Blocks.SPRUCE_PLANKS);
            if (Math.floorMod(z, 4) == 0) {
                set(level, x, y + 1, z, Blocks.SPRUCE_FENCE);
            }
        }
        for (int z : new int[]{z0, z1}) {
            for (int yy = GROUND; yy < y; yy++) {
                set(level, x, yy, z, Blocks.SPRUCE_LOG);
            }
            set(level, x, y + 1, z, Blocks.SPRUCE_FENCE);
        }
    }

    // ------------------------------------------------------------------ 工具

    private static void set(ServerLevel level, int x, int y, int z, Block block) {
        set(level, x, y, z, block.defaultBlockState());
    }

    private static void set(ServerLevel level, int x, int y, int z, BlockState state) {
        if (y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) {
            return;
        }
        level.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    // ------------------------------------------------------------------ 记账

    private static Data data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(Data::new, Data::load, null), DATA_NAME);
    }

    /** 已铺区块记录：只为了"别把玩家改过的方块再削一遍"，不是生成数据。 */
    public static final class Data extends SavedData {
        final Set<Long> done = new HashSet<>();

        static Data load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            Data d = new Data();
            ListTag list = tag.getList("done", LongTag.TAG_LONG);
            for (int i = 0; i < list.size(); i++) {
                net.minecraft.nbt.Tag t = list.get(i);
                if (t instanceof LongTag lt) {
                    d.done.add(lt.getAsLong());
                }
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            for (long k : done) {
                list.add(LongTag.valueOf(k));
            }
            tag.put("done", list);
            return tag;
        }
    }

    /** 自检用：报告某个 x 段的地形是否可铺、溪/栈道是否算得出来。 */
    public static String describe(int x) {
        int c = centerZ(x);
        return String.format("x=%d 中心 z=%d 半宽=%d 栈道 z=%d",
                x, c, halfWidth(x), Z_BASE + walkZ(x));
    }

    /** 自检用：不依赖玩家，强制铺一段并统计方块，证明"走到哪长到哪"真的会铺。 */
    public static String selfTest(ServerLevel level) {
        int from = X_MIN;
        int to = X_MIN + 96;
        int chunks = forceBuild(level, from, to);
        int grass = 0, water = 0, leaf = 0, plank = 0, petal = 0, fence = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = from; x <= to; x += 2) {
            int c = centerZ(x);
            for (int z = c - 30; z <= c + 30; z++) {
                for (int y = GROUND - 1; y <= GROUND + 13; y++) {
                    pos.set(x, y, z);
                    Block b = level.getBlockState(pos).getBlock();
                    if (b == Blocks.GRASS_BLOCK) {
                        grass++;
                    } else if (b == Blocks.WATER) {
                        water++;
                    } else if (b == Blocks.CHERRY_LEAVES) {
                        leaf++;
                    } else if (b == Blocks.SPRUCE_PLANKS || b == Blocks.CHERRY_PLANKS) {
                        plank++;
                    } else if (b == Blocks.PINK_PETALS) {
                        petal++;
                    } else if (b == Blocks.SPRUCE_FENCE) {
                        fence++;
                    }
                }
            }
        }
        return String.format(
                "[七侠] 十里画廊自检：新铺 %d 区块（x %d..%d）/ 草地 %d / 水面 %d / 樱花叶 %d / 栈道板 %d / 栏杆 %d / 落英 %d",
                chunks, from, to, grass, water, leaf, plank, fence, petal);
    }

    /**
     * 把已经铺好的真实方块导出成文本（x y z block，一行一个），给离线软渲染看。
     * 这不是生成数据，只是自检证据：证明 Java 现场铺出来的和公式预览是同一件东西。
     */
    public static String export(ServerLevel level, int xFrom, int xTo) {
        return exportTo(level, xFrom, xTo, "gallery_export.txt");
    }

    /** 同 {@link #export}，但写到另一个文件，用来单独对图楼阁/灯塔/瀑布那一段。 */
    public static String export2(ServerLevel level, int xFrom, int xTo) {
        return exportTo(level, xFrom, xTo,
                "gallery_export_" + xFrom + ".txt");
    }

    private static String exportTo(ServerLevel level, int xFrom, int xTo, String file) {
        StringBuilder sb = new StringBuilder();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int count = 0;
        for (int x = xFrom; x <= xTo; x++) {
            int c = centerZ(x);
            for (int z = c - 30; z <= c + 30; z++) {
                for (int y = GROUND - 2; y <= GROUND + 34; y++) {
                    pos.set(x, y, z);
                    BlockState s = level.getBlockState(pos);
                    if (s.isAir()) {
                        continue;
                    }
                    sb.append(x).append(' ').append(y).append(' ').append(z).append(' ')
                            .append(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                                    .getKey(s.getBlock()))
                            .append('\n');
                    count++;
                }
            }
        }
        try {
            java.nio.file.Files.writeString(
                    java.nio.file.Path.of(file), sb.toString());
        } catch (java.io.IOException e) {
            return "[七侠] 十里画廊导出失败：" + e.getMessage();
        }
        return "[七侠] 十里画廊导出：" + count + " 个方块（x " + xFrom + ".." + xTo + "）→ " + file;
    }

    /** 强制铺某 x 区间的区块（自检 / 管理用），返回新铺的区块数。 */
    public static int forceBuild(ServerLevel level, int xFrom, int xTo) {
        Data data = data(level);
        int n = 0;
        int cz0 = (Z_BASE - 45) >> 4;
        int cz1 = (Z_BASE + 45) >> 4;
        for (int cx = (xFrom >> 4) - 1; cx <= (xTo >> 4) + 1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                if (!chunkTouchesBand(cx, cz)) {
                    continue;
                }
                if (data.done.contains(key(cx, cz))) {
                    continue;
                }
                decorateChunk(level, cx, cz);
                data.done.add(key(cx, cz));
                n++;
            }
        }
        data.setDirty();
        return n;
    }

    static {
        GuomanMod.LOGGER.info("[七侠] 十里画廊流式长廊就绪：{} 格（x {}..{}，z {}），按区块生成",
                LENGTH, X_MIN, X_MAX, Z_BASE);
    }
}







