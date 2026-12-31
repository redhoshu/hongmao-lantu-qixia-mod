package com.guoman.dimension.volumes.qixia.road;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaDimension;
import com.guoman.dimension.volumes.qixia.QixiaRoads;
import com.guoman.dimension.volumes.qixia.QixiaScenery;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * RoadArchitect（RA）软接入：把七侠次元的路网交给 RA 铺。
 *
 * <p>为什么不走 RA 的"扫结构"：RA 只认 {@code RandomSpreadStructurePlacement} 枚举出来的候选区块，
 * 而七侠次元的 37 座建筑是运行时按设计坐标摆的，不在世界生成表里。所以这里直接往 RA 自己的
 * 路网图（{@code RoadGraphState}：节点 + 边）里登记节点和边——位置就是每座场景正面外 16 格的
 * 落点平台，拓扑沿用 {@link QixiaRoads} 里那张"照资料图量出来的"邻接表。RA 拿到图之后自己算
 * 折线、自己铺路面、自己摆路灯。
 *
 * <p>全程反射：RA 是可选依赖，包里不写死它的类，没装 RA 时这份代码一行都不会跑。
 * 任何一步失败都只写日志，绝不让次元起不来。
 */
public final class QixiaRaLink {

    /** RA 的 modid。 */
    public static final String RA_ID = "roadarchitect";
    /** 我们登记进 RA 图里的节点类型标签。 */
    public static final String NODE_TYPE = "guoman:qixia_scene";
    /** 伪节点：接引台中心。 */
    public static final String HUB = "hub";

    private static final String PKG = "net.oxcodsnet.roadarchitect.";

    private static Boolean loaded;
    private static boolean dimensionPatched;
    private static boolean reported;
    /** 已经同步过的维度，避免每 40 tick 反复读盘。 */
    private static final Set<ResourceKey<Level>> SYNCED = new HashSet<>();

    private QixiaRaLink() {
    }

    // ------------------------------------------------------------------ 开关

    /** RA 在不在。 */
    public static boolean loaded() {
        if (loaded == null) {
            boolean value;
            try {
                value = ModList.get() != null && ModList.get().isLoaded(RA_ID);
            } catch (Throwable t) {
                value = false;
            }
            loaded = value;
            if (value) {
                GuomanMod.LOGGER.info("[七侠] 检测到 RoadArchitect：只用它自己的建筑配套路，七侠主路网由包内按区块铺（默认不交给 RA，需 GUOMAN_RA_LINK=1）");
            }
        }
        return loaded;
    }

    /** 这个维度该不该交给 RA：装了 RA 且是七侠次元。 */
    public static boolean handles(ServerLevel level) {
        return level != null && level.dimension().equals(QixiaDimension.DIMENSION) && loaded();
    }

    // ------------------------------------------------------------------ 入口

    public static void onServerStarted(MinecraftServer server) {
        if (!loaded()) {
            return;
        }
        try {
            ServerLevel level = server.getLevel(QixiaDimension.DIMENSION);
            if (level != null) {
                if ("1".equals(System.getenv("GUOMAN_RA_TEST"))) {
                    // 自检模式：先清掉上次登记的节点，按当前拓扑重登记一遍（节点 id 是随机 UUID，
                    // 不清旧的话折线表里会叠上一层旧 key）
                    patchDimension();
                    int added = sync(level, true);
                    SYNCED.add(level.dimension());
                    GuomanMod.LOGGER.info("[七侠][RA自检] 重登记 {} 个节点 / {} 条边", added,
                            EDGES_FOR_TEST.size());
                } else if ("1".equals(System.getenv("GUOMAN_RA_LINK"))) {
                    tick(level);
                } else {
                    // v16.5：包内路网改成"区块一加载就铺"，已经不缺路了。
                    // RA 那套寻路在实测里把 19 万方块全堆在起点附近一小块，再让它登记只会覆盖我们的路，
                    // 所以默认不把七侠次元交给它；要看 RA 效果就显式开 GUOMAN_RA_LINK=1 / GUOMAN_RA_TEST=1。
                }
                if (!testHook) {
                    testHook = true;
                    testCountdown = "1".equals(System.getenv("GUOMAN_RA_TEST")) ? 900 : 400;
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                            .addListener(QixiaRaLink::onDelayedTick);
                }
            }
        } catch (Throwable t) {
            reportOnce(t);
        }
    }

    private static boolean testHook;
    private static int testCountdown = -1;

    /** RA 算折线走异步池，要等一会儿（默认 400 tick ≈ 20 秒）再读结果。 */
    private static void onDelayedTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (testCountdown < 0) {
            return;
        }
        if (testCountdown-- > 0) {
            return;
        }
        testCountdown = -1;
        ServerLevel level = event.getServer().getLevel(QixiaDimension.DIMENSION);
        if (level == null) {
            return;
        }
        if ("1".equals(System.getenv("GUOMAN_RA_TEST"))) {
            selfTest(level);
        }
        publishFallback(level);
    }

    /**
     * 把 RA 没走通的边交回包内自绘。
     *
     * <p>RA 的寻路只走地面：核心环那五条从接引台放射出去的飞桥，节点在 y=96、地面 y=72，
     * 它一律算 FAILED；另外还有几条被建筑挡住/太近的也会失败。这些边退回原来的
     * 石牌坊/栈道/飞桥画法，37 座场景不会有一座落单。
     */
    private static void publishFallback(ServerLevel level) {
        try {
            buildEdgeIndex(level);
            Object paths = pathStorage(level);
            Method statusOf = paths.getClass().getMethod("getStatus", String.class);
            Method pathOf = paths.getClass().getMethod("getPath", String.class);
            List<String[]> back = new ArrayList<>();
            int ready = 0;
            int wet = 0;
            for (String[] edge : EDGES_FOR_TEST) {
                Object status = statusOf.invoke(paths, pathKey(edge[2], edge[3]));
                if (!"READY".equals(String.valueOf(status))) {
                    back.add(new String[]{edge[0], edge[1]});
                    continue;
                }
                // RA 只往陆地上铺：整段泡在水里的路它铺不出东西，这几段仍交给包内栈桥
                List<?> pts = (List<?>) pathOf.invoke(paths, pathKey(edge[2], edge[3]));
                if (pts != null && waterRatio(level, pts) >= 0.55D) {
                    back.add(new String[]{edge[0], edge[1]});
                    wet++;
                    GuomanMod.LOGGER.info("[七侠] {} → {} 大半在水上，交回包内栈桥", edge[0], edge[1]);
                } else {
                    READY_PATHS.add((List<BlockPos>) pts);
                    ready++;
                }
            }
            for (String[] pair : QixiaRoads.topologyOfStyle(QixiaRoads.Style.SKY)) {
                back.add(pair);
            }
            List<String[]> distinct = new ArrayList<>();
            Set<String> seen = new LinkedHashSet<>();
            for (String[] pair : back) {
                String key = pair[0].compareTo(pair[1]) < 0 ? pair[0] + "|" + pair[1]
                        : pair[1] + "|" + pair[0];
                if (seen.add(key)) {
                    distinct.add(pair);
                }
            }
            QixiaRoads.handOverTo(distinct);
            GuomanMod.LOGGER.info("[七侠] RA 走通 {} 条，交回包内自绘 {} 条（其中 {} 条泡在水里，交给栈桥）",
                    ready, distinct.size(), wet);
            GuomanMod.LOGGER.info("[七侠][RA自检] 转发 feature 调用计数：{}", PROXY_CALLS);
        } catch (Throwable t) {
            GuomanMod.LOGGER.warn("[七侠] 回退判定失败（路网全部退回包内自绘）：{}", t.toString());
            QixiaRoads.handOverTo(QixiaRoads.topology());
        }
    }

    /** 折线表 / 区块表都在 {@code PathStorage} 这张 SavedData 里。 */
    private static Object pathStorage(ServerLevel level) throws Exception {
        return Class.forName(PKG + "storage.PathStorage")
                .getMethod("get", ServerLevel.class).invoke(null, level);
    }

    /** 从 RA 的图里反推"场景 → 节点 id"，老存档（上次已经登记过）也能认出来。 */
    private static void buildEdgeIndex(ServerLevel level) throws Exception {
        if (!EDGES_FOR_TEST.isEmpty()) {
            return;
        }
        Map<String, String> byPath = new HashMap<>();
        for (Object node : nodeMap(graphState(level)).values()) {
            if (!NODE_TYPE.equals(nodeType(node))) {
                continue;
            }
            Object pos = node.getClass().getMethod("pos").invoke(node);
            for (String key:QixiaRoads.topologyNodes()) {
                BlockPos plaza = QixiaRoads.nodeOf(key);
                if (plaza != null && plaza.equals(pos)) {
                    byPath.put(key, idOf(node));
                    break;
                }
            }
        }
        if (byPath.isEmpty()) {
            return;
        }
        for (String[] pair : QixiaRoads.topology()) {
            String a = byPath.get(pair[0]);
            String b = byPath.get(pair[1]);
            if (a != null && b != null) {
                EDGES_FOR_TEST.add(new String[]{pair[0], pair[1], a, b});
            }
        }
        for (String orphan : orphans()) {
            String id = byPath.get(orphan);
            if (id == null) {
                continue;
            }
            String nearest = nearestSibling(orphan, byPath.keySet());
            String other = nearest == null ? null : byPath.get(nearest);
            if (other != null) {
                EDGES_FOR_TEST.add(new String[]{orphan, nearest, id, other});
            }
        }
    }

    private static String pathKey(String a, String b) throws Exception {
        return String.valueOf(KeyUtilPathKey.invoke(null, a, b));
    }

    /**
     * 自检（{@code GUOMAN_RA_TEST=1} 时跑）：把折线中点那个区块硬生成出来，
     * 然后沿折线抽十几个点读地面方块——RA 的 prepare/finalize 是在区块生成阶段写方块的，
     * 采到砂砾/石砖/台阶就说明路面真铺进去了。
     */
    private static void selfTest(ServerLevel level) {
        try {
            Object paths = Class.forName(PKG + "storage.PathStorage")
                    .getMethod("get", ServerLevel.class).invoke(null, level);
            Method statusOf = paths.getClass().getMethod("getStatus", String.class);
            Method pathOf = paths.getClass().getMethod("getPath", String.class);
            Map<?, ?> statuses = (Map<?, ?>) paths.getClass().getMethod("allStatuses").invoke(paths);
            GuomanMod.LOGGER.info("[七侠][RA自检] 折线共 {} 条", statuses.size());
            // 逐条报：设计拓扑里的每一条边 RA 认没认
            for (String[] edge : EDGES_FOR_TEST) {
                String key = KeyUtilPathKey.invoke(null, edge[2], edge[3]).toString();
                Object status = statusOf.invoke(paths, key);
                List<?> pts = (List<?>) pathOf.invoke(paths, key);
                GuomanMod.LOGGER.info("[七侠][RA自检] {} → {} : {} （{} 点）",
                        edge[0], edge[1], status, pts == null ? 0 : pts.size());
            }
            // 抽三条"还没生成过"的中段区块：RA 的路面是在区块生成阶段写进去的，
            // 已经生成过的老区块不会再重铺，拿它采样看不出东西
            int sampled = 0;
            for (String[] edge : EDGES_FOR_TEST) {
                String key = KeyUtilPathKey.invoke(null, edge[2], edge[3]).toString();
                List<?> pts = (List<?>) pathOf.invoke(paths, key);
                if (pts == null || pts.size() < 8 || sampled >= 3) {
                    continue;
                }
                BlockPos mid = (BlockPos) pts.get(pts.size() / 2);
                net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos(
                        mid.getX() >> 4, mid.getZ() >> 4);
                if (level.getChunkSource().hasChunk(chunk.x, chunk.z)) {
                    continue;
                }
                int before = queuedSegments(level, chunk);
                level.getChunk(chunk.x, chunk.z);
                int after = queuedSegments(level, chunk);
                String biome = level.getBiome(mid).unwrapKey()
                        .map(k -> k.location().toString()).orElse("?");
                // 只采这个区块范围内的点：RA 是按区块铺的，区块外的点还没铺
                StringBuilder line = new StringBuilder();
                int hits = 0;
                for (Object raw : pts) {
                    BlockPos p = (BlockPos) raw;
                    if ((p.getX() >> 4) != chunk.x || (p.getZ() >> 4) != chunk.z) {
                        continue;
                    }
                    line.append(p.getY()).append(':')
                            .append(blockAt(level, p)).append('/').append(blockAt(level, p.below()))
                            .append(' ');
                    hits++;
                }
                GuomanMod.LOGGER.info("[七侠][RA自检] {} → {} 新区块 ({},{}) 群系 {} 生成完毕，队列段 {}→{}，区块内 {} 点：{}",
                        edge[0], edge[1], chunk.x, chunk.z, biome, before, after, hits, line);
                logFeaturePresence(level, mid, chunk);
                if (QixiaRaPainter.paint(level, chunk)) {
                    StringBuilder after1 = new StringBuilder();
                    for (Object raw : pts) {
                        BlockPos p = (BlockPos) raw;
                        if ((p.getX() >> 4) != chunk.x || (p.getZ() >> 4) != chunk.z) {
                            continue;
                        }
                        after1.append(p.getY()).append(':')
                                .append(blockAt(level, p)).append('/').append(blockAt(level, p.below()))
                                .append(' ');
                    }
                    GuomanMod.LOGGER.info("[七侠][RA自检] 补铺后同区块采样：{}", after1);
                } else {
                    GuomanMod.LOGGER.info("[七侠][RA自检] 补铺失败（区块 ({},{}）队列 {})",
                            chunk.x, chunk.z, queuedSegments(level, chunk));
                }
                sampled++;
            }
        } catch (Throwable t) {
            GuomanMod.LOGGER.warn("[七侠][RA自检] 失败：{}", t.toString());
        }
    }

    /** RA 走通那批折线（补栈桥用）。 */
    private static final List<List<BlockPos>> READY_PATHS = new ArrayList<>();

    /** 给补铺器看的折线表。 */
    public static List<List<BlockPos>> readyPaths() {
        return READY_PATHS;
    }

    /** 折线上有多少点在水中（按取样比例算）。 */
    private static double waterRatio(ServerLevel level, List<?> pts) {
        int wet = 0;
        int total = 0;
        int step = Math.max(1, pts.size() / 24);
        for (int i = 0; i < pts.size(); i += step) {
            BlockPos p = (BlockPos) pts.get(i);
            total++;
            if (!level.getBlockState(p).getFluidState().isEmpty()
                    || !level.getBlockState(p.above()).getFluidState().isEmpty()) {
                wet++;
            }
        }
        return total == 0 ? 0 : (double) wet / total;
    }

    /** 诊断：这个区块的群系特性表里，有没有我们那两条转发 placed_feature。 */
    private static void logFeaturePresence(ServerLevel level, BlockPos pos,
                                          net.minecraft.world.level.ChunkPos chunk) {
        try {
            net.minecraft.world.level.biome.BiomeGenerationSettings settings =
                    level.getBiome(pos).value().getGenerationSettings();
            java.util.List<String> found = new java.util.ArrayList<>();
            for (Object raw : settings.features()) {
                net.minecraft.core.HolderSet<?> set = (net.minecraft.core.HolderSet<?>) raw;
                for (Object h : set) {
                    net.minecraft.core.Holder<?> holder = (net.minecraft.core.Holder<?>) h;
                    String id = holder.unwrapKey().map(k -> k.location().toString()).orElse("?");
                    if (id.contains("qixia_ra_road")) {
                        found.add(id);
                    }
                }
            }
            GuomanMod.LOGGER.info("[七侠][RA自检] 区块 ({},{}) 群系特性表里转发 feature：{}",
                    chunk.x, chunk.z, found.isEmpty() ? "没有！" : found);
        } catch (Throwable t) {
            GuomanMod.LOGGER.info("[七侠][RA自检] 特性表检查失败：{}", t.toString());
        }
    }

    /** 诊断：转发 feature 被调用了多少次（区块生成阶段才有调用）。 */
    private static final Map<String, Integer> PROXY_CALLS = new HashMap<>();

    public static void noteProxyCall(ResourceLocation delegate) {
        if (!"1".equals(System.getenv("GUOMAN_RA_TEST"))) {
            return;
        }
        PROXY_CALLS.merge(delegate.getPath(), 1, Integer::sum);
    }

    /** 诊断：转发 feature 在哪个区块被调、那块是什么群系、排队几段、RA 返回了什么。 */
    public static void proxyDiag(ResourceLocation delegate,
                                 net.minecraft.world.level.levelgen.feature.FeaturePlaceContext<?> context,
                                 String note, boolean result) {
        if (!"1".equals(System.getenv("GUOMAN_RA_TEST"))) {
            return;
        }
        try {
            BlockPos origin = context.origin();
            net.minecraft.world.level.ChunkPos chunk =
                    new net.minecraft.world.level.ChunkPos(origin);
            String biome = context.level().getBiome(origin).unwrapKey()
                    .map(k -> k.location().toString()).orElse("?");
            ServerLevel server = context.level().getLevel();
            GuomanMod.LOGGER.info("[七侠][RA自检] 转发 {} @ 区块 ({},{}) 群系 {} 队列段 {} → {}",
                    delegate.getPath(), chunk.x, chunk.z, biome, queuedSegments(server, chunk), note + "/" + result);
        } catch (Throwable t) {
            GuomanMod.LOGGER.info("[七侠][RA自检] 转发 {} 诊断失败：{}", delegate.getPath(), t.toString());
        }
    }

    /** 诊断用：这个位置的方块短名。 */
    private static String blockAt(ServerLevel level, BlockPos pos) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getKey(level.getBlockState(pos).getBlock()).getPath();
    }

    /** 诊断用：这个区块里 RA 排了几段待铺。 */
    private static int queuedSegments(ServerLevel level, net.minecraft.world.level.ChunkPos chunk) {
        try {
            Object storage = Class.forName(PKG + "storage.RoadBuilderStorage")
                    .getMethod("get", ServerLevel.class).invoke(null, level);
            Object list = storage.getClass()
                    .getMethod("getSegments", net.minecraft.world.level.ChunkPos.class)
                    .invoke(storage, chunk);
            return list instanceof List<?> l ? l.size() : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** 反射拿到 {@code KeyUtil.pathKey}，不用把 RA 写进编译期依赖。 */
    private static final Method KeyUtilPathKey = keyUtilPathKey();

    private static Method keyUtilPathKey() {
        try {
            return Class.forName(PKG + "util.KeyUtil").getMethod("pathKey", String.class, String.class);
        } catch (Throwable t) {
            return null;
        }
    }

    /** 设计拓扑 + 两端节点 id，自检/排错用；{@code [0]起点名 [1]终点名 [2]起点id [3]终点id}。 */
    private static final List<String[]> EDGES_FOR_TEST = new ArrayList<>();

    /** 玩家在次元里走动时调用：第一次进来登记路网，之后每 3 秒补铺一次待铺区块。 */
    public static void tick(ServerLevel level) {
        if (!handles(level)) {
            return;
        }
        if (!SYNCED.contains(level.dimension())) {
            try {
                patchDimension();
                int added = sync(level, false);
                SYNCED.add(level.dimension());
                GuomanMod.LOGGER.info("[七侠] RA 路网已登记：{} 个节点 / {} 条边（新增节点 {}）",
                        QixiaRoads.topologyNodes().size(), QixiaRoads.topology().size(), added);
            } catch (Throwable t) {
                SYNCED.add(level.dimension());
                reportOnce(t);
            }
        }
        // RA 的 feature 只在"区块自己生成那一瞬间"读队列，玩家脚下早生成完了；
        // 队列里的段由这里定期补铺，老存档也能补上
        if (level.getGameTime() % 60 == 0) {
            int paved = QixiaRaPainter.sweep(level, 8);
            if (paved > 0) {
                GuomanMod.LOGGER.debug("[七侠] RA 补铺了 {} 个区块的路面", paved);
            }
        }
    }

    /** 命令入口：把整张路网（不管 RA 走通没走通）都交回包内自绘。 */
    public static String handBackAll() {
        QixiaRoads.handOverTo(QixiaRoads.topology());
        return "[七侠] 已把 " + QixiaRoads.topology().size() + " 条边全部交回包内自绘（RA 仍保留节点）";
    }

    /** 命令入口：就地补铺玩家半径 {@code radius} 区块内还没铺的路（老存档靠它补）。 */
    public static int repave(ServerLevel level, int radius) {
        if (!handles(level)) {
            return 0;
        }
        return QixiaRaPainter.sweep(level, radius);
    }

    /** 命令入口：清掉我们登记的节点/边再重铺一遍（改了 RA 配置或拓扑后用它）。 */
    public static String rebuild(ServerLevel level) {
        if (!handles(level)) {
            return "[七侠] 没装 RoadArchitect，路网仍是包内自绘（/qixia road 只读状态）";
        }
        try {
            patchDimension();
            int cleared = clearOwn(level);
            QixiaRaPainter.forgetPainting();
            int added = sync(level, false);
            return "[七侠] RA 路网重建：清掉旧节点 " + cleared + " 个，重登记 " + added
                    + " 个节点 / " + QixiaRoads.topology().size() + " 条边";
        } catch (Throwable t) {
            return "[七侠] RA 路网重建失败：" + t;
        }
    }

    /** 状态串，给 /qixia road 用。 */
    public static String status(ServerLevel level) {
        String head = loaded() ? "RoadArchitect 已装入" : "RoadArchitect 未安装";
        int ours = 0;
        int edges = 0;
        try {
            Object state = graphState(level);
            ours = countOwn(state);
            Object edgeStorage = edgesOf(state);
            Map<?, ?> all = (Map<?, ?>) edgeStorage.getClass().getMethod("all").invoke(edgeStorage);
            edges = all.size();
        } catch (Throwable ignored) {
            // 没装 RA 时拿不到图，状态就只报"未安装"
        }
        return "[七侠] " + head + "；设计节点 " + QixiaRoads.topologyNodes().size()
                + " 个、设计边 " + QixiaRoads.topology().size() + " 条；RA 图里我方节点 " + ours
                + " 个、总边 " + edges + " 条"
                + (loaded() && level != null && handles(level) ? "" : "（当前维度不归 RA 管）");
    }

    // ------------------------------------------------------------------ 登记

    /**
     * 把拓扑写进 RA 的图。
     *
     * @return 本次新登记的节点数；已经登记齐了返回 0
     */
    private static int sync(ServerLevel level, boolean force) throws Exception {
        Object state = graphState(level);
        int mine = countOwn(state);
        int want = QixiaRoads.topologyNodes().size();
        if (mine >= want && !force) {
            return 0;
        }
        if (mine > 0) {
            clearOwn(level);
            state = graphState(level);
        }

        Object nodeStorage = nodeStorageOf(state);
        Object edgeStorage = edgesOf(state);
        Class<?> nodeClass = Class.forName(PKG + "storage.components.Node");
        Method addNode = nodeStorage.getClass().getMethod("add", BlockPos.class, String.class);
        Method addEdge = edgeStorage.getClass().getMethod("add", nodeClass, nodeClass);

        // 1) 节点：一座场景一个，落在它的落点平台上
        Map<String, Object> nodes = new HashMap<>();
        List<String> wanted = new ArrayList<>(QixiaRoads.topologyNodes());
        for (String orphan : orphans()) {
            if (!wanted.contains(orphan)) {
                wanted.add(orphan);
            }
        }
        for (String path : wanted) {
            BlockPos pos = QixiaRoads.nodeOf(path);
            if (pos == null) {
                continue;
            }
            nodes.put(path, addNode.invoke(nodeStorage, pos, NODE_TYPE));
        }

        // 2) 边：按设计拓扑连，不经过 RA 的"最大连接距离"闸门（这张表是人量出来的）
        Set<String> pairs = new LinkedHashSet<>();
        for (String[] pair : QixiaRoads.topology()) {
            Object a = nodes.get(pair[0]);
            Object b = nodes.get(pair[1]);
            if (a == null || b == null) {
                continue;
            }
            String key = pair[0].compareTo(pair[1]) < 0 ? pair[0] + "|" + pair[1] : pair[1] + "|" + pair[0];
            if (!pairs.add(key)) {
                continue;
            }
            addEdge.invoke(edgeStorage, a, b);
            EDGES_FOR_TEST.add(new String[]{pair[0], pair[1], idOf(a), idOf(b)});
        }

        // 2.5) 漏网的场景（设计表里没点名）：并到同环最近的一座，别留孤岛
        for (String orphan : orphans()) {
            Object self = nodes.get(orphan);
            String nearest = nearestSibling(orphan, nodes.keySet());
            Object other = nearest == null ? null : nodes.get(nearest);
            if (self == null || other == null) {
                continue;
            }
            String key = orphan.compareTo(nearest) < 0 ? orphan + "|" + nearest : nearest + "|" + orphan;
            if (pairs.add(key)) {
                addEdge.invoke(edgeStorage, self, other);
                EDGES_FOR_TEST.add(new String[]{orphan, nearest, idOf(self), idOf(other)});
            }
        }

        setDirty(state);
        // 3) 立刻算折线：RA 的流水线只处理 PENDING 的边，算完就会进建造队列铺路面
        Class<?> finder = Class.forName(PKG + "handlers.PathFinderManager");
        finder.getMethod("computePaths", ServerLevel.class).invoke(null, level);
        return nodes.size();
    }

    /** 把七侠次元塞进 RA 的维度白名单（RA 的整条流水线都按这个集合判断"这维度管不管"）。 */
    private static void patchDimension() throws Exception {
        if (dimensionPatched) {
            return;
        }
        Class<?> controller = Class.forName(PKG + "handlers.RoadPipelineController");
        ResourceLocation id = QixiaDimension.DIMENSION.location();
        for (String name : new String[]{"TARGET_DIMENSION_IDS", "DIMENSION_IDS", "TARGET_DIMENSIONS"}) {
            try {
                Field field = controller.getDeclaredField(name);
                field.setAccessible(true);
                Object raw = field.get(null);
                if (raw instanceof Set<?> set) {
                    @SuppressWarnings("unchecked")
                    Set<ResourceLocation> typed = (Set<ResourceLocation>) set;
                    if (typed.add(id)) {
                        GuomanMod.LOGGER.info("[七侠] 已把 {} 加进 RA 的维度白名单（本次会话生效）", id);
                    }
                    dimensionPatched = true;
                    return;
                }
            } catch (NoSuchFieldException ignored) {
                // 换个字段名再试
            }
        }
        dimensionPatched = true;
        GuomanMod.LOGGER.warn("[七侠] RA 版本里找不到维度白名单字段：请在 config 里把 {} 加进 dimensionSelectors", id);
    }

    // ------------------------------------------------------------------ RA 图反射

    private static Object graphState(ServerLevel level) throws Exception {
        Class<?> type = Class.forName(PKG + "storage.RoadGraphState");
        return type.getMethod("get", ServerLevel.class).invoke(null, level);
    }

    private static Object nodeStorageOf(Object state) throws Exception {
        return state.getClass().getMethod("nodes").invoke(state);
    }

    private static Object edgesOf(Object state) throws Exception {
        return state.getClass().getMethod("edges").invoke(state);
    }

    private static void setDirty(Object state) throws Exception {
        state.getClass().getMethod("setDirty").invoke(state);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> nodeMap(Object state) throws Exception {
        Object storage = nodeStorageOf(state);
        return (Map<String, Object>) storage.getClass().getMethod("all").invoke(storage);
    }

    private static int countOwn(Object state) throws Exception {
        int n = 0;
        for (Object node : nodeMap(state).values()) {
            if (NODE_TYPE.equals(nodeType(node))) {
                n++;
            }
        }
        return n;
    }

    private static int clearOwn(ServerLevel level) throws Exception {
        Object state = graphState(level);
        Map<String, Object> nodes = nodeMap(state);
        List<String> ids = new ArrayList<>();
        for (Map.Entry<String, Object> entry : nodes.entrySet()) {
            if (NODE_TYPE.equals(nodeType(entry.getValue()))) {
                ids.add(entry.getKey());
            }
        }
        Object edgeStorage = edgesOf(state);
        Object nodeStorage = nodeStorageOf(state);
        Method removeEdge = edgeStorage.getClass().getMethod("remove", String.class);
        Method removeNode = nodeStorage.getClass().getMethod("remove", String.class);
        for (String id : ids) {
            removeEdge.invoke(edgeStorage, id);
            removeNode.invoke(nodeStorage, id);
        }
        setDirty(state);
        return ids.size();
    }

    private static String nodeType(Object node) {
        try {
            return (String) node.getClass().getMethod("type").invoke(node);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String idOf(Object node) {
        try {
            return (String) node.getClass().getMethod("id").invoke(node);
        } catch (Throwable t) {
            return "";
        }
    }

    private static void reportOnce(Throwable t) {
        if (reported) {
            return;
        }
        reported = true;
        GuomanMod.LOGGER.warn("[七侠] RA 接入失败（路网退回包内自绘）：{}", t.toString());
    }

    /** 只读快照：给自检/命令看现在 RA 眼里有哪些节点。 */
    public static List<String> describe(ServerLevel level) {
        List<String> out = new ArrayList<>();
        try {
            for (Map.Entry<String, Object> entry : nodeMap(graphState(level)).entrySet()) {
                if (!NODE_TYPE.equals(nodeType(entry.getValue()))) {
                    continue;
                }
                Object pos = entry.getValue().getClass().getMethod("pos").invoke(entry.getValue());
                out.add(entry.getKey().substring(0, Math.min(8, entry.getKey().length())) + "@" + pos);
            }
        } catch (Throwable ignored) {
            // 没装 RA 就是空表
        }
        return out;
    }

    /** 同环里离 {@code path} 最近的候选节点（候选必须在 {@code candidates} 里）。 */
    private static String nearestSibling(String path, Set<String> candidates) {
        QixiaScenery.SceneRef self = ref(path);
        if (self == null) {
            return null;
        }
        String best = null;
        double bestDist = Double.MAX_VALUE;
        for (String other : candidates) {
            if (other.equals(path) || other.equals(HUB)) {
                continue;
            }
            QixiaScenery.SceneRef ref = ref(other);
            if (ref == null || ref.ring() != self.ring()) {
                continue;
            }
            double dist = self.center().distSqr(ref.center());
            if (dist < bestDist) {
                bestDist = dist;
                best = other;
            }
        }
        return best;
    }

    private static QixiaScenery.SceneRef ref(String path) {
        for (QixiaScenery.SceneRef ref : QixiaScenery.refs()) {
            if (ref.path().equals(path)) {
                return ref;
            }
        }
        return null;
    }

    /** 场景链接数（拓扑里出现过几次），做自检用。 */
    public static int degree(String path) {
        int n = 0;
        for (String[] pair : QixiaRoads.topology()) {
            if (pair[0].equals(path) || pair[1].equals(path)) {
                n++;
            }
        }
        return n;
    }

    /** 拓扑里没被点名的场景（用来发现"漏接"的建筑）。 */
    public static List<String> orphans() {
        List<String> out = new ArrayList<>();
        for (QixiaScenery.SceneRef ref : QixiaScenery.refs()) {
            if (!QixiaRoads.topologyNodes().contains(ref.path())) {
                out.add(ref.path());
            }
        }
        return out;
    }
}
