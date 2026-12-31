package com.guoman.dimension.volumes.qixia.road;

import com.guoman.dimension.GuomanMod;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * 让 RA 的 prepare / finalize 能在<b>已经生成完</b>的区块上重跑一遍。
 *
 * <p>RA 只在自己那条 biome modifier 的 feature 于区块生成瞬间被调用时才会去读
 * {@code RoadBuilderStorage} 里排好的待铺段；而段是寻路/后处理异步算出来的，
 * 玩家脚下和存档里的区块早就生成过了，队列到达时没人再生成第二遍，路面于是永远铺不出来。
 *
 * <p>这里直接调 RA 的 {@code roadarchitect:road_prepare} + {@code roadarchitect:road_finalize}，
 * 但世界句柄不是真的 {@code WorldGenRegion}（1.21.1 那个构造器要整条 worldgen 管线），
 * 而是一个把写入直接转给 {@link ServerLevel} 的代理——RA 仍用它自己的寻路结果、样式调色板和装饰来铺。
 *
 * <p>RA 铺完会自己删掉队列里的那一段，所以重复调用是安全的。
 */
public final class QixiaRaPainter {

    private static final String PKG = "net.oxcodsnet.roadarchitect.";

    /** 一轮最多补几个区块，别把主线程卡死。 */
    private static final int MAX_CHUNKS_PER_PASS = 8;

    private static Method storageGet;
    private static Method getSegments;

    /** 已经补铺过的区块，避免每 3 秒重铺一遍。 */
    private static final java.util.Set<Long> PAINTED = new java.util.HashSet<>();

    private QixiaRaPainter() {
    }

    /** 玩家半径内、队列里还有待铺段的区块挨个补铺。返回这一轮补成功的个数。 */
    public static int sweep(ServerLevel level, int radius) {
        if (!QixiaRaLink.loaded()) {
            return 0;
        }
        List<ChunkPos> pending = new ArrayList<>();
        for (var player : level.players()) {
            ChunkPos center = player.chunkPosition();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (pending.size() >= MAX_CHUNKS_PER_PASS * 4) {
                        break;
                    }
                    ChunkPos chunk = new ChunkPos(center.x + dx, center.z + dz);
                    if (!pending.contains(chunk) && queued(level, chunk) > 0) {
                        pending.add(chunk);
                    }
                }
            }
        }
        pending.sort((a, b) -> 0); // 稳定顺序：先到先铺
        int done = 0;
        for (ChunkPos chunk : pending) {
            if (done >= MAX_CHUNKS_PER_PASS) {
                break;
            }
            if (paint(level, chunk)) {
                done++;
            }
        }
        return done;
    }

    /** 在指定区块上跑一遍 RA 的那两步；返回是否铺下了东西。 */
    public static boolean paint(ServerLevel level, ChunkPos chunk) {
        if (!QixiaRaLink.loaded() || queued(level, chunk) <= 0) {
            return false;
        }
        if (PAINTED.contains(chunk.toLong())) {
            return false;
        }
        try {
            Registry<ConfiguredFeature<?, ?>> registry =
                    level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
            ConfiguredFeature<?, ?> prepare =
                    registry.get(ResourceLocation.parse("roadarchitect:road_prepare"));
            ConfiguredFeature<?, ?> finalize =
                    registry.get(ResourceLocation.parse("roadarchitect:road_finalize"));
            if (prepare == null || finalize == null) {
                return false;
            }
            // 3×3 先载进来，RA 查相邻列高度时不会引起连锁生成
            ChunkAccess center = level.getChunk(chunk.x, chunk.z);
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    level.getChunk(chunk.x + dx, chunk.z + dz);
                }
            }
            WorldGenLevel proxy = (WorldGenLevel) Proxy.newProxyInstance(
                    WorldGenLevel.class.getClassLoader(),
                    new Class<?>[]{WorldGenLevel.class},
                    new WriteThrough(level, center));
            BlockPos origin = chunk.getMiddleBlockPosition(64);
            RandomSource random = RandomSource.create(chunk.toLong() ^ 0x5A17L);
            int beforePrepare = queued(level, chunk);
            String[] snapshot = snapshot(level, chunk);
            boolean p = prepare.place(proxy, level.getChunkSource().getGenerator(), random, origin);
            int prepWrites = ((WriteThrough) Proxy.getInvocationHandler(proxy)).writes;
            int afterPrepare = queued(level, chunk);
            boolean f = finalize.place(proxy, level.getChunkSource().getGenerator(), random, origin);
            int finWrites = ((WriteThrough) Proxy.getInvocationHandler(proxy)).writes - prepWrites;
            WriteThrough wt = (WriteThrough) Proxy.getInvocationHandler(proxy);
            boolean paved = p || f;
            if ("1".equals(System.getenv("GUOMAN_RA_TEST"))) {
                String[] after = snapshot(level, chunk);
                int changed = 0;
                List<String> samples = new ArrayList<>();
                for (int i = 0; i < snapshot.length; i++) {
                    if (!snapshot[i].equals(after[i])) {
                        changed++;
                        if (samples.size() < 6) {
                            samples.add(snapshot[i] + "→" + after[i]);
                        }
                    }
                }
                GuomanMod.LOGGER.info("[七侠][RA自检] 补铺 ({},{}) prepare={} 写{}，finalize={} 写{}，实变 {} 块，基岩 {}→{}：{}",
                        chunk.x, chunk.z, p, prepWrites, f, finWrites, changed,
                        countBedrock(snapshot), countBedrock(after), samples);
            }
            if (paved) {
                PAINTED.add(chunk.toLong());
                int planks = bridge(level, chunk);
                GuomanMod.LOGGER.debug("[七侠] RA 补铺区块 ({},{}) 完成{}", chunk.x, chunk.z,
                        planks > 0 ? "，水段补了 " + planks + " 块栈桥板" : "");
            }
            return paved;
        } catch (Throwable t) {
            GuomanMod.LOGGER.warn("[七侠] RA 补铺区块 ({},{}) 失败：{}", chunk.x, chunk.z, t.toString());
            return false;
        }
    }

    /**
     * RA 不造桥：折线落在水面的那几段，这里补一条 3 格宽的木栈桥，下方的水里再插几根桩。
     * 只碰水面列，不动的陆地一律不管。
     */
    private static int bridge(ServerLevel level, ChunkPos chunk) {
        int placed = 0;
        for (List<BlockPos> path : QixiaRaLink.readyPaths()) {
            for (int i = 0; i < path.size() - 1; i++) {
                BlockPos p = path.get(i);
                if ((p.getX() >> 4) != chunk.x || (p.getZ() >> 4) != chunk.z) {
                    continue;
                }
                boolean waterHere = !level.getBlockState(p).getFluidState().isEmpty();
                boolean waterBelow = !level.getBlockState(p.below()).getFluidState().isEmpty();
                if (!waterHere && !waterBelow) {
                    continue;
                }
                int y = (waterHere ? p.getY() : p.getY() - 1) + 1;
                BlockPos next = path.get(i + 1);
                int dx = Integer.signum(next.getX() - p.getX());
                int dz = Integer.signum(next.getZ() - p.getZ());
                // 垂直于走向的两个方向，凑成 3 格宽
                int nx = dz == 0 ? 1 : 0;
                int nz = dx == 0 ? 1 : 0;
                if (dx != 0 && dz != 0) {
                    nx = 1;
                    nz = 0;
                }
                for (int off = -1; off <= 1; off++) {
                    BlockPos deck = new BlockPos(p.getX() + nx * off, y, p.getZ() + nz * off);
                    if (level.getBlockState(deck).getFluidState().isEmpty()
                            && !level.getBlockState(deck).isAir()) {
                        continue;
                    }
                    level.setBlock(deck, net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS
                            .defaultBlockState(), 3);
                    placed++;
                }
                // 每 6 格插一根桩，插到水底
                if (i % 6 == 0) {
                    for (int depth = 1; depth <= 6; depth++) {
                        BlockPos pile = new BlockPos(p.getX(), y - depth, p.getZ());
                        if (!level.getBlockState(pile).getFluidState().isEmpty()) {
                            level.setBlock(pile, net.minecraft.world.level.block.Blocks.OAK_LOG
                                    .defaultBlockState(), 3);
                        } else {
                            break;
                        }
                    }
                }
            }
        }
        return placed;
    }

    /** 快照里有多少格是基岩——RA 的 prepare 会先插基岩当记号，finalize 必须把它还原。 */
    private static int countBedrock(String[] states) {
        int count = 0;
        for (String state : states) {
            if (state.contains("minecraft:bedrock")) {
                count++;
            }
        }
        return count;
    }

    /** 区块里的方块快照（只取 y=40..110，够覆盖这一带路面），用于和补铺之后对比。 */
    private static String[] snapshot(ServerLevel level, ChunkPos chunk) {
        String[] states = new String[16 * 16 * 71];
        int index = 0;
        for (int y = 40; y <= 110; y++) {
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    states[index++] = level.getBlockState(
                            new BlockPos(chunk.getMinBlockX() + dx, y, chunk.getMinBlockZ() + dz)).toString();
                }
            }
        }
        return states;
    }

    /** 重建路网后忘掉"补过"的记录，让新拓扑重新补一遍。 */
    public static void forgetPainting() {
        PAINTED.clear();
    }

    /** 这个区块队列里还排着几段（RA 没装返回 -1）。 */
    public static int queued(ServerLevel level, ChunkPos chunk) {
        try {
            if (storageGet == null) {
                Class<?> type = Class.forName(PKG + "storage.RoadBuilderStorage");
                storageGet = type.getMethod("get", ServerLevel.class);
                getSegments = type.getMethod("getSegments", ChunkPos.class);
            }
            Object storage = storageGet.invoke(null, level);
            Object list = getSegments.invoke(storage, chunk);
            return list instanceof List<?> l ? l.size() : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** 把 WorldGenLevel 的调用全部转给 ServerLevel：写入是真的写进世界，查询照常查。 */
    private static final class WriteThrough implements InvocationHandler {

        private final ServerLevel level;
        private final ChunkAccess center;
        int writes;
        int minY = 999;
        int maxY = -999;
        String first = "-";

        WriteThrough(ServerLevel level, ChunkAccess center) {
            this.level = level;
            this.center = center;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            switch (method.getName()) {
                case "getLevel":
                    return level;
                case "ensureCanWrite":
                    return true;
                case "setCurrentlyGenerating":
                    return null;
                case "toString":
                    return "QixiaRaWriteThrough[" + level.dimension().location() + "]";
                case "hashCode":
                    return System.identityHashCode(proxy);
                case "equals":
                    return proxy == args[0];
                default:
                    break;
            }
            if (args != null && args.length > 0 && args[0] instanceof BlockPos p) {
                if ("setBlock".equals(method.getName()) || "setBlockAndUpdate".equals(method.getName())) {
                    writes++;
                    minY = Math.min(minY, p.getY());
                    maxY = Math.max(maxY, p.getY());
                    if (first.equals("-")) {
                        first = p.getX() + "," + p.getY() + "," + p.getZ() + "="
                                + (args.length > 1 && args[1] instanceof net.minecraft.world.level.block.state.BlockState s
                                ? s.getBlock().getName().getString() : "?");
                    }
                }
            }
            if ("getChunk".equals(method.getName()) && args != null && args.length >= 2
                    && args[0] instanceof Integer x && args[1] instanceof Integer z) {
                // 没载进来的相邻区块别让 ServerLevel 去生成，直接给中心区块顶着
                if (!level.getChunkSource().hasChunk(x, z)) {
                    return center;
                }
            }
            // 其余一律转给 ServerLevel 上同名同参的方法
            try {
                Method target = level.getClass().getMethod(method.getName(), method.getParameterTypes());
                target.setAccessible(true);
                return target.invoke(level, args);
            } catch (NoSuchMethodException ignored) {
                return defaultValue(method.getReturnType());
            }
        }

        private static Object defaultValue(Class<?> type) {
            if (!type.isPrimitive()) {
                return null;
            }
            if (type == boolean.class) {
                return false;
            }
            if (type == long.class) {
                return 0L;
            }
            if (type == double.class) {
                return 0.0D;
            }
            if (type == float.class) {
                return 0.0F;
            }
            if (type == byte.class) {
                return (byte) 0;
            }
            if (type == short.class) {
                return (short) 0;
            }
            return 0;
        }
    }
}
