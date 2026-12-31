package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/**
 * 建筑与地形融合，思路照抄社区三件套（StructBlend / SGI / YUNG's 地形适配）。
 *
 * <p>原来的做法是：把一个长方体挖空、底下垫三层石砖、四周退两圈做台阶。
 * 次元用的是原版噪声地形（有山有谷有湖），固定高度一放，山里的被埋、谷里的悬空，
 * 台阶又像方锥土堆。这里改成：
 *
 * <ol>
 *   <li><b>先取样</b>：在建筑还没落地之前，把建筑周围（含外扩区）每一列的地表高度和地表方块记下来，
 *       地表方块就是该列群系本来铺的草/沙/雪/石，用它回填，颜色天然跟群系一致；</li>
 *   <li><b>再削平</b>：建筑体积内的山体削掉（这一段仍由落位流程做），外圈按核（kernel）把坡削出来；</li>
 *   <li><b>补空</b>：建筑下方有空就垫到地基面，石头在下、土在上，不再悬空；</li>
 *   <li><b>缓坡外扩</b>：从台面往外 reach 格，用 smootherstep 把高度从台面过渡到天然地表，
 *       中途叠三层值噪声起伏，不是死板的圆锥；陡的地方露石，缓的地方铺草；</li>
 *   <li><b>留水</b>：天然是水面的列整列跳过，不往湖里填土。</li>
 * </ol>
 *
 * <p>全部基于 {@link ServerLevel} 的方块读写，不依赖任何外部模组。
 */
public final class QixiaTerrainBlend {

    /** 默认外扩半径（StructBlend 用的也是 16）。 */
    public static final int DEFAULT_REACH = 16;
    /** 取样外扩上限：按高度差自动放大到 24，够处理陡坡。 */
    private static final int SAMPLE_REACH = 26;
    private static final int SCAN_ABOVE = 72;
    private static final int SCAN_BELOW = 44;

    /** 可以当"地表"用的天然方块；其余（砖、木板、台阶）一律视为人造物，不往外铺。 */
    private static final Set<Block> NATURAL_SURFACE = Set.of(
            Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL,
            Blocks.MYCELIUM, Blocks.MOSS_BLOCK, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL,
            Blocks.CLAY, Blocks.MUD, Blocks.SNOW_BLOCK, Blocks.SNOW, Blocks.STONE,
            Blocks.ANDESITE, Blocks.GRANITE, Blocks.DIORITE, Blocks.TUFF, Blocks.CALCITE,
            Blocks.DEEPSLATE, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.NETHERRACK,
            Blocks.BLACKSTONE, Blocks.BASALT, Blocks.MAGMA_BLOCK, Blocks.SCULK);

    private QixiaTerrainBlend() {
    }

    /** 取样结果：天然地表高度 / 地表方块 / 混合目标高度。 */
    public static final class Field {
        final int x0;
        final int z0;
        final int w;
        final int d;
        final int insetX;
        final int insetZ;
        final int fw;
        final int fd;
        final int[] natural;
        final BlockState[] surface;
        final float[] target;
        final int reach;

        Field(int x0, int z0, int w, int d, int insetX, int insetZ, int fw, int fd,
              int[] natural, BlockState[] surface, float[] target, int reach) {
            this.x0 = x0;
            this.z0 = z0;
            this.w = w;
            this.d = d;
            this.insetX = insetX;
            this.insetZ = insetZ;
            this.fw = fw;
            this.fd = fd;
            this.natural = natural;
            this.surface = surface;
            this.target = target;
            this.reach = reach;
        }
    }

    /**
     * 取样 + 算目标高度。<b>必须在建筑落地之前调用</b>，否则读到的是建筑自己的方块。
     *
     * @param x0    建筑占地最小角 x
     * @param z0    建筑占地最小角 z
     * @param w     建筑占地宽（x 方向）
     * @param d     建筑占地深（z 方向）
     * @param baseY 台面高度（地表那一格）
     */
    public static Field sample(ServerLevel level, int x0, int z0, int w, int d, int baseY) {
        return sample(level, x0, z0, w, d, baseY, SAMPLE_REACH - 2);
    }

    /** 同上，但限制外扩半径：小平台只需要一圈紧凑的台脚，拉太远像土堆。 */
    public static Field sample(ServerLevel level, int x0, int z0, int w, int d, int baseY, int reachCap) {
        int ex0 = x0 - SAMPLE_REACH;
        int ez0 = z0 - SAMPLE_REACH;
        int ew = w + SAMPLE_REACH * 2;
        int ed = d + SAMPLE_REACH * 2;
        int[] natural = new int[ew * ed];
        BlockState[] surface = new BlockState[ew * ed];

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int j = 0; j < ed; j++) {
            int z = ez0 + j;
            for (int i = 0; i < ew; i++) {
                int x = ex0 + i;
                level.getChunk(x >> 4, z >> 4);
                int idx = j * ew + i;
                int found = baseY - SCAN_BELOW;
                BlockState top = Blocks.STONE.defaultBlockState();
                boolean hit = false;
                for (int y = baseY + SCAN_ABOVE; y >= baseY - SCAN_BELOW; y--) {
                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || !state.getFluidState().isEmpty()) {
                        continue;
                    }
                    // 树冠、树干、草丛不算地表，继续往下找真正的地面
                    if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || !state.canOcclude()) {
                        continue;
                    }
                    found = y;
                    top = state;
                    hit = true;
                    break;
                }
                natural[idx] = hit ? found : baseY - 8;
                surface[idx] = top;
            }
        }

        // 高度差决定坡度够不够缓：差得越多，外扩越远
        int maxDelta = 0;
        for (int j = 0; j < d; j++) {
            for (int i = 0; i < w; i++) {
                int idx = (j + SAMPLE_REACH) * ew + (i + SAMPLE_REACH);
                maxDelta = Math.max(maxDelta, Math.abs(natural[idx] - baseY));
            }
        }
        int reach = Math.max(DEFAULT_REACH, Math.min(reachCap, maxDelta * 2));
        return compute(level, ex0, ez0, ew, ed, SAMPLE_REACH, SAMPLE_REACH, w, d, baseY, reach, natural, surface);
    }

    /**
     * 建筑该落在多高：占地内天然地表的中位数。
     *
     * <p>原来场景的 y 是写死的（72 / 96），谷里悬空、山里全埋。落位前先量一遍，
     * 把整座建筑搬到这个高度，四周只差几格，缓坡才做得自然。
     */
    public static int suggestedBase(Field f) {
        int total = f.fw * f.fd;
        int[] heights = new int[total];
        int n = 0;
        for (int j = f.insetZ; j < f.insetZ + f.fd; j++) {
            for (int i = f.insetX; i < f.insetX + f.fw; i++) {
                heights[n++] = f.natural[j * f.w + i];
            }
        }
        java.util.Arrays.sort(heights);
        // 取 85% 分位：宁可靠近高处落，低的一侧用石砌台脚填平，也别把半个建筑埋进山里
        return n == 0 ? 72 : heights[Math.min(n - 1, n * 85 / 100)];
    }

    /** 换了台面高度之后重算目标高度场（取样数据不变，省一次全图扫描）。 */
    public static Field rebase(Field f, int baseY) {
        int maxDelta = 0;
        for (int j = f.insetZ; j < f.insetZ + f.fd; j++) {
            for (int i = f.insetX; i < f.insetX + f.fw; i++) {
                maxDelta = Math.max(maxDelta, Math.abs(f.natural[j * f.w + i] - baseY));
            }
        }
        int reach = Math.max(DEFAULT_REACH, Math.min(SAMPLE_REACH - 2, maxDelta * 2));
        return compute(null, f.x0, f.z0, f.w, f.d, f.insetX, f.insetZ, f.fw, f.fd,
                baseY, reach, f.natural, f.surface);
    }

    /** 台面已经存在时（老存档修补）重新算一遍目标高度。 */
    private static Field compute(ServerLevel level, int ex0, int ez0, int ew, int ed,                                 int insetX, int insetZ, int w, int d, int baseY, int reach,
                                 int[] natural, BlockState[] surface) {
        // 1) 天然高度场先抹一遍（5×5 均值 ×3），避免单棵树、单块石头把坡拽歪
        int[] smooth = natural.clone();
        for (int pass = 0; pass < 3; pass++) {
            int[] src = smooth.clone();
            for (int j = 0; j < ed; j++) {
                for (int i = 0; i < ew; i++) {
                    if (src[j * ew + i] < 0) {
                        continue;
                    }
                    int sum = 0;
                    int n = 0;
                    for (int dj = -2; dj <= 2; dj++) {
                        for (int di = -2; di <= 2; di++) {
                            int ii = i + di;
                            int jj = j + dj;
                            if (ii < 0 || jj < 0 || ii >= ew || jj >= ed) {
                                continue;
                            }
                            sum += src[jj * ew + ii];
                            n++;
                        }
                    }
                    smooth[j * ew + i] = n == 0 ? src[j * ew + i] : Math.round(sum / (float) n);
                }
            }
        }

        // 2) 每列目标高度 = 台面 → 天然地表，smootherstep 过渡，中途叠噪声起伏
        float[] target = new float[ew * ed];
        for (int j = 0; j < ed; j++) {
            for (int i = 0; i < ew; i++) {
                int x = ex0 + i;
                int z = ez0 + j;
                int dx = Math.max(0, Math.max(insetX - i, i - (insetX + w - 1)));
                int dz = Math.max(0, Math.max(insetZ - j, j - (insetZ + d - 1)));
                double dist = Math.sqrt((double) dx * dx + (double) dz * dz);
                double t = Math.min(1.0D, dist / reach);
                double s = t * t * t * (t * (t * 6.0D - 15.0D) + 10.0D);
                double hn = smooth[j * ew + i];
                double hump = fbm(x * 0.035D, z * 0.035D) * 2.2D * s * (1.0D - s) * 4.0D;
                double h = baseY + (hn - baseY) * s + hump;
                double lo = Math.min(baseY, hn) - 1.5D;
                double hi = Math.max(baseY, hn) + 1.5D;
                target[j * ew + i] = (float) Math.max(lo, Math.min(hi, h));
            }
        }

        // 3) 平缓化：外圈做几遍拉普拉斯平滑，把台阶磨成坡；台面固定不动
        for (int pass = 0; pass < 4; pass++) {
            float[] src = target.clone();
            for (int j = 0; j < ed; j++) {
                for (int i = 0; i < ew; i++) {
                    int dx = Math.max(0, Math.max(insetX - i, i - (insetX + w - 1)));
                    int dz = Math.max(0, Math.max(insetZ - j, j - (insetZ + d - 1)));
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    float sum = src[j * ew + i];
                    int n = 1;
                    for (int dj = -1; dj <= 1; dj++) {
                        for (int di = -1; di <= 1; di++) {
                            if (di == 0 && dj == 0) {
                                continue;
                            }
                            int ii = i + di;
                            int jj = j + dj;
                            if (ii < 0 || jj < 0 || ii >= ew || jj >= ed) {
                                continue;
                            }
                            sum += src[jj * ew + ii];
                            n++;
                        }
                    }
                    target[j * ew + i] = sum / n;
                }
            }
        }
        return new Field(ex0, ez0, ew, ed, insetX, insetZ, w, d, natural, surface, target, reach);
    }

    // ------------------------------------------------------------ 排队铺坡

    /** 待铺的缓坡；每 tick 只改一小片，避免一次几万块卡死主线程。 */
    static void resetSession() { JOBS.clear(); }
    private static final java.util.List<Job> JOBS = new java.util.ArrayList<>();
    /** 每 tick 处理的列数上限。 */
    private static final int COLUMNS_PER_TICK = 900;

    /**
     * 补掉建筑下方的空洞（悬空就往下垫到实底），外圈缓坡排进队列逐 tick 铺。
     */
    public static void apply(ServerLevel level, Field f, int baseY, String label) {
        int filled = fillUnder(level, f, baseY);
        if (filled > 0) {
            GuomanMod.LOGGER.info("[七侠] 地基补空 {}：{} 块", label, filled);
        }
        JOBS.add(new Job(f, baseY, label));
    }

    /** 逐 tick 推进缓坡。由 QixiaVolume 的 ServerTickEvent.Post 调用。 */
    public static void tick(ServerLevel level) {
        int budget = COLUMNS_PER_TICK;
        while (budget > 0 && !JOBS.isEmpty()) {
            Job job = JOBS.get(0);
            budget = job.step(level, budget);
            if (!job.done) {
                break;
            }
            JOBS.remove(0);
        }
    }

    /** 建筑占地内：从台面往下扫，遇到空气就垫，直到碰到实底（最多 64 格）。 */
    public static int fillUnder(ServerLevel level, Field f, int baseY) {
        int filled = 0;
        for (int j = f.insetZ; j < f.insetZ + f.fd; j++) {
            for (int i = f.insetX; i < f.insetX + f.fw; i++) {
                int x = f.x0 + i;
                int z = f.z0 + j;
                for (int y = baseY - 1; y >= baseY - 64; y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(p);
                    if (!state.isAir()) {
                        if (state.getFluidState().isEmpty()) {
                            break;
                        }
                        put(level, x, y, z, Blocks.STONE.defaultBlockState());
                        filled++;
                        continue;
                    }
                    put(level, x, y, z, baseY - y <= 3 ? Blocks.DIRT.defaultBlockState()
                            : Blocks.STONE.defaultBlockState());
                    filled++;
                }
            }
        }
        return filled;
    }

    /**
     * 兜底台脚：不管上面那套取样怎么算，占地范围内凡是"建筑底面和天然地表之间还有空气"的列，
     * 一律垫实（上两层石砖、下面石头，最底两层土），免得整座台子悬在半空。
     *
     * <p>fillUnder 依赖取样场，老存档里取样会把建筑自己当成"地表"、或者中途被草木挡住提前 break，
     * 台脚就漏了一段——玩家看到的正是"平台浮着、底下是空的"。
     *
     * @param topY 建筑最底下一格实块的 y（从这一格往下垫）
     */
    public static int solidifyBase(ServerLevel level, int x0, int z0, int w, int d, int topY) {
        int filled = 0;
        for (int x = x0; x < x0 + w; x++) {
            for (int z = z0; z < z0 + d; z++) {
                int y = topY - 1;
                BlockState here = level.getBlockState(new BlockPos(x, y, z));
                if (!here.isAir()) {
                    continue;
                }
                int ground = -1;
                for (int dy = 0; dy < 96; dy++) {
                    BlockState s = level.getBlockState(new BlockPos(x, y - dy, z));
                    if (!s.isAir() && s.getFluidState().isEmpty()) {
                        ground = y - dy;
                        break;
                    }
                }
                if (ground < 0) {
                    continue;
                }
                for (int yy = y; yy > ground; yy--) {
                    int depth = y - yy;
                    BlockState fill;
                    if (depth < 2) {
                        fill = Blocks.STONE_BRICKS.defaultBlockState();
                    } else if (yy - ground <= 2) {
                        fill = Blocks.DIRT.defaultBlockState();
                    } else {
                        fill = Blocks.STONE.defaultBlockState();
                    }
                    put(level, x, yy, z, fill);
                    filled++;
                }
            }
        }
        if (filled > 0) {
            GuomanMod.LOGGER.info("[七侠] 台脚垫实 {}：{} 块", new BlockPos(x0, topY, z0), filled);
        }
        return filled;
    }

    /** 直接写区块，不走 Level#setBlock 的推送/光照链路——几万块时快一个量级。 */
    private static void put(ServerLevel level, int x, int y, int z, BlockState state) {
        net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
        chunk.setBlockState(new BlockPos(x, y, z), state, false);
        chunk.setUnsaved(true);
    }

    /** 一段缓坡的分片任务。 */
    private static final class Job {
        private final Field f;
        private final int baseY;
        private final String label;
        private int cursor;
        private int raised;
        private int carved;
        private int touched;
        private boolean done;

        Job(Field f, int baseY, String label) {
            this.f = f;
            this.baseY = baseY;
            this.label = label;
        }

        /** @return 这一 tick 还剩的列预算 */
        int step(ServerLevel level, int budget) {
            int total = f.w * f.d;
            while (cursor < total && budget > 0) {
                int idx = cursor++;
                budget--;
                int i = idx % f.w;
                int j = idx / f.w;
                int x = f.x0 + i;
                int z = f.z0 + j;
                boolean inside = i >= f.insetX && i < f.insetX + f.fw
                        && j >= f.insetZ && j < f.insetZ + f.fd;
                if (inside) {
                    continue;
                }
                int nat = f.natural[idx];
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
                pos.set(x, nat + 1, z);
                // 天然是水面：整列不动，别把湖填成岛
                if (!level.getBlockState(pos).getFluidState().isEmpty()) {
                    continue;
                }

                int tg = Math.round(f.target[idx]);
                int cur = scanSurface(level, x, z, baseY);
                if (cur == Integer.MIN_VALUE) {
                    continue;
                }

                if (cur > tg) {
                    // 削坡：只削天然方块，人造物（路、台、桥）不碰
                    for (int y = tg + 1; y <= cur; y++) {
                        pos.set(x, y, z);
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir() || !state.getFluidState().isEmpty() || !isNatural(state)) {
                            continue;
                        }
                        put(level, x, y, z, Blocks.AIR.defaultBlockState());
                        touched++;
                    }
                    carved++;
                } else if (cur < tg) {
                    // 垫坡：面上一格铺群系地表，下面三层土，再往深石头
                    int slope = slopeAt(f, i, j);
                    BlockState top = surfaceFor(f.surface[idx], slope);
                    for (int y = cur + 1; y <= tg; y++) {
                        pos.set(x, y, z);
                        if (!level.getBlockState(pos).isAir()) {
                            continue;
                        }
                        BlockState place;
                        if (y == tg) {
                            place = top;
                        } else if (y >= tg - 3) {
                            place = Blocks.DIRT.defaultBlockState();
                        } else {
                            place = Blocks.STONE.defaultBlockState();
                        }
                        put(level, x, y, z, place);
                        touched++;
                    }
                    raised++;
                }
            }
            if (cursor >= total) {
                done = true;
                if (touched > 0) {
                    GuomanMod.LOGGER.info("[七侠] 地形融合 {}：外扩 {} 格，垫高 {} 列 / 削坡 {} 列，共 {} 块",
                            label, f.reach, raised, carved, touched);
                }
            }
            return budget;
        }
    }

    /** 找当前地表：从台面以上往下的第一块"实心"方块。 */
    private static int scanSurface(ServerLevel level, int x, int z, int baseY) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = baseY + SCAN_ABOVE; y >= baseY - SCAN_BELOW; y--) {
            pos.set(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) {
                continue;
            }
            if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || !state.canOcclude()) {
                continue;
            }
            return y;
        }
        return Integer.MIN_VALUE;
    }

    /** 天然方块（草/土/沙/石/雪…）才算"可以削的坡"；砖、木板、台阶、传送门这些都算人造物，碰不得。 */
    public static boolean isNatural(BlockState state) {
        Block block = state.getBlock();
        if (NATURAL_SURFACE.contains(block)) {
            return true;
        }
        // 草、花、雪片、藤这类"覆盖物"也算天然，可以一起削掉
        return state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.SNOW) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN) || state.is(Blocks.VINE)
                || state.is(Blocks.DEAD_BUSH) || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS);
    }

    private static BlockState surfaceFor(BlockState sampled, int slope) {
        if (slope >= 3) {
            // 陡坡露岩：优先本列本来就有的石类方块
            Block b = sampled.getBlock();
            if (b == Blocks.STONE || b == Blocks.ANDESITE || b == Blocks.GRANITE || b == Blocks.DIORITE
                    || b == Blocks.TUFF || b == Blocks.DEEPSLATE || b == Blocks.CALCITE) {
                return sampled;
            }
            return Blocks.STONE.defaultBlockState();
        }
        if (sampled != null && NATURAL_SURFACE.contains(sampled.getBlock())) {
            return sampled;
        }
        return Blocks.GRASS_BLOCK.defaultBlockState();
    }

    private static int slopeAt(Field f, int i, int j) {
        int idx = j * f.w + i;
        int best = 0;
        if (i > 0) {
            best = Math.max(best, Math.abs((int) f.target[idx] - (int) f.target[idx - 1]));
        }
        if (i + 1 < f.w) {
            best = Math.max(best, Math.abs((int) f.target[idx] - (int) f.target[idx + 1]));
        }
        if (j > 0) {
            best = Math.max(best, Math.abs((int) f.target[idx] - (int) f.target[idx - f.w]));
        }
        if (j + 1 < f.d) {
            best = Math.max(best, Math.abs((int) f.target[idx] - (int) f.target[idx + f.w]));
        }
        return best;
    }

    // ---------------------------------------------------------------- 值噪声

    /** 三层值噪声，范围约 [-1, 1]，用来给缓坡起伏，不出现整齐的台阶。 */
    private static double fbm(double x, double z) {
        double sum = 0.0D;
        double amp = 1.0D;
        double freq = 1.0D;
        double norm = 0.0D;
        for (int octave = 0; octave < 3; octave++) {
            sum += amp * valueNoise(x * freq, z * freq);
            norm += amp;
            amp *= 0.5D;
            freq *= 2.05D;
        }
        return norm == 0.0D ? 0.0D : sum / norm;
    }

    private static double valueNoise(double x, double z) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double u = fx * fx * (3.0D - 2.0D * fx);
        double v = fz * fz * (3.0D - 2.0D * fz);
        double a = hash(ix, iz);
        double b = hash(ix + 1, iz);
        double c = hash(ix, iz + 1);
        double d = hash(ix + 1, iz + 1);
        return (a * (1.0D - u) + b * u) * (1.0D - v) + (c * (1.0D - u) + d * u) * v;
    }

    private static double hash(int x, int z) {
        int n = x * 374761393 + z * 668265263;
        n = (n ^ (n >> 13)) * 1274126177;
        n = n ^ (n >> 16);
        return ((n & 0x7FFFFFFF) / (double) 0x7FFFFFFF) * 2.0D - 1.0D;
    }
}



