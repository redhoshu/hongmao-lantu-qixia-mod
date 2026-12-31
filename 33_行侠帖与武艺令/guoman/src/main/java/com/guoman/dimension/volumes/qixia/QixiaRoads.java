package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 资料图里的“路”。
 *
 * <p>原作两幅全景图（{@code IMG_0086} 十三处地标、{@code IMG_0085} 七剑十景）不是一堆孤立的房子：
 * 陵园外有一道绕着台地的弯石道，过 S 形溪时架浅色石桥；快活林到黑虎崖是一段爬崖的石阶；
 * 十里画廊是贴着崖缘的白石栈道；水帘洞是环崖栈道加白色之字阶；天门洞谷底有石阶上到门柱、
 * 再一道石梁桥横跨。这里把这套“路”补进次元生成。
 *
 * <p>三条原则：
 * <ol>
 *   <li>按典藏两页上的近邻连路。道路可走，地标交互仍按章节解锁。</li>
 *   <li><b>顺着山势走</b>——路基取 {@code MOTION_BLOCKING_NO_LEAVES} 的地表高度，
 *       只在两端 12% 的长度里把高度渐变回广场高度，接上落点平台；不铲平山头。</li>
 *   <li><b>懒加载 + 幂等</b>——和场景一样，玩家走到附近才铺那一段；已铺过的段落用“路心方块”
 *       自己认出来，不额外记账，玩家拆了路也只是下次补回来。</li>
 * </ol>
 */
public final class QixiaRoads {

    /** 一段多少格。24 格约等于一个区块半，走到附近一次铺完不卡。 */
    private static final int SEG = 24;
    /** 玩家离某段多近才铺。 */
    private static final int NEAR = 96;
    /** 批量 setBlock 用的 flag：只通知客户端，不做邻居更新（road 是整块，不需要）。 */
    private static final int FLAGS = 2;

    /** 路面样式，对应资料图里三种不同的“路”。 */
    public enum Style {
        /** 家园环山道：夯土路面，两侧碎石。 */
        TRAIL,
        /** 历练环白石栈道：磨制石路面 + 石灯。 */
        JADE,
        /** 核心环飞桥：石砖桥面 + 木栏 + 桥墩落地。 */
        SKY
    }

    private record Edge(String a, String b, Style style, int bow, int seed) {
    }

    private static final Edge[] EDGES = {
        // 七剑山谷直接与周边山道相接。
        // atlas12:roads
        new Edge("qixia_longquan_pubu", "qixia_taohualin", Style.JADE, -21, 101),
        new Edge("qixia_taohualin", "qixia_baota_shan", Style.TRAIL, -4, 102),
        new Edge("qixia_baota_shan", "qixia_hongmao_villa", Style.TRAIL, 13, 103),
        new Edge("qixia_hongmao_villa", "qixia_liuqi_ge", Style.TRAIL, -13, 104),
        new Edge("qixia_liuqi_ge", "qixia_benlei_fort", Style.JADE, 4, 105),
        new Edge("qixia_benlei_fort", "qixia_bamboo_shrine", Style.JADE, 21, 106),
        new Edge("qixia_bamboo_shrine", "qixia_zixia_cave", Style.JADE, -5, 107),
        new Edge("qixia_zixia_cave", "qixia_yezhulin", Style.JADE, 12, 108),
        new Edge("qixia_taohualin", "qixia_jade_gate", Style.TRAIL, -14, 109),
        new Edge("qixia_jade_gate", "qixia_yuchan_palace", Style.JADE, 3, 110),
        new Edge("qixia_baota_shan", "qixia_huanglong_dong", Style.TRAIL, 20, 111),
        new Edge("qixia_huanglong_dong", "qixia_taohualin", Style.JADE, -6, 112),
        new Edge("qixia_jade_gate", "qixia_huanglong_dong", Style.JADE, 11, 113),
        new Edge("qixia_huanglong_dong", "qixia_jinbianxi_kezhan", Style.JADE, -15, 114),
        new Edge("qixia_jinbianxi_kezhan", "qixia_hongmao_villa", Style.JADE, 2, 115),
        new Edge("qixia_jinbianxi_kezhan", "qixia_duanbi_shan", Style.JADE, 19, 116),
        new Edge("qixia_duanbi_shan", "qixia_duanbi_shandong", Style.JADE, -7, 117),
        new Edge("qixia_duanbi_shandong", "qixia_baicao_gu", Style.JADE, 10, 118),
        new Edge("qixia_baicao_gu", "qixia_chuanyun_dong", Style.JADE, -16, 119),
        new Edge("qixia_chuanyun_dong", "qixia_hongmao_villa", Style.JADE, 1, 120),
        new Edge("qixia_liuqi_ge", "qixia_chuanyun_dong", Style.JADE, 18, 121),
        new Edge("qixia_chuanyun_dong", "qixia_jinbianxi_kezhan", Style.JADE, -8, 122),
        new Edge("qixia_seven_sword_valley", "qixia_chuanyun_dong", Style.TRAIL, 9, 123),
        new Edge("qixia_seven_sword_valley", "qixia_baicao_gu", Style.TRAIL, -17, 124),
        new Edge("qixia_seven_sword_valley", "qixia_lingyuan", Style.TRAIL, 0, 125),
        new Edge("qixia_lingyuan", "qixia_baofenghu", Style.TRAIL, 17, 126),
        new Edge("qixia_baofenghu", "qixia_gudao", Style.TRAIL, -9, 127),
        new Edge("qixia_gudao", "qixia_bamboo_shrine", Style.JADE, 8, 128),
        new Edge("qixia_zixia_cave", "qixia_gudao", Style.JADE, -18, 129),
        new Edge("qixia_baofenghu", "qixia_zhaozedi", Style.TRAIL, -1, 130),
        new Edge("qixia_zhaozedi", "qixia_yezhulin", Style.TRAIL, 16, 131),
        new Edge("qixia_yezhulin", "qixia_hanbing_cave", Style.TRAIL, -10, 132),
        new Edge("qixia_hanbing_cave", "qixia_shili_gallery", Style.JADE, 7, 133),
        new Edge("qixia_lingyuan", "qixia_kuailelin", Style.TRAIL, -19, 134),
        new Edge("qixia_kuailelin", "qixia_yaowang_valley", Style.TRAIL, -2, 135),
        new Edge("qixia_yaowang_valley", "qixia_xuanfeng_manor", Style.TRAIL, 15, 136),
        new Edge("qixia_xuanfeng_manor", "qixia_zhaozedi", Style.TRAIL, -11, 137),
        new Edge("qixia_xuanfeng_manor", "qixia_lingyuan", Style.TRAIL, 6, 138),
        new Edge("qixia_xuanfeng_manor", "qixia_shili_gallery", Style.TRAIL, -20, 139),
        new Edge("qixia_shili_gallery", "qixia_shuilian_cave", Style.JADE, -3, 140),
        new Edge("qixia_shuilian_cave", "qixia_jueqing_valley", Style.JADE, 14, 141),
        new Edge("qixia_jueqing_valley", "qixia_tianmen_cave", Style.JADE, -12, 142),
        new Edge("qixia_tianmen_cave", "qixia_heihu_ya", Style.JADE, 5, 143),
        new Edge("qixia_heihu_ya", "qixia_duanhun_cliff", Style.JADE, -21, 144),
        new Edge("qixia_kuailelin", "qixia_zhangqi", Style.TRAIL, -4, 145),
        new Edge("qixia_zhangqi", "qixia_duanbi_shandong", Style.JADE, 13, 146),
        new Edge("qixia_zhangqi", "qixia_heihu_ya", Style.JADE, -13, 147),
        new Edge("qixia_heihu_ya", "qixia_yaowang_valley", Style.JADE, 4, 148),
        new Edge("qixia_yaowang_valley", "qixia_shili_gallery", Style.TRAIL, 21, 149),
        new Edge("qixia_shili_gallery", "gallery_walk", Style.JADE, 0, 150),
        new Edge("qixia_shuilian_cave", "qixia_tianmen_cave", Style.JADE, 12, 151),
        new Edge("qixia_yezhulin", "qixia_shili_gallery", Style.TRAIL, -14, 152),
        new Edge("qixia_seven_sword_valley", "qixia_kuailelin", Style.TRAIL, 3, 153),
        // atlas12:end
    };

    /** Explicit local links avoid the long chords produced by the former radius-based sort. */
    private static Edge[] edges() {return EDGES;}

    /** 连通分量自检：BFS 数全网几个分量，列出孤岛。 */
    public static String connectivityReport() {
        Edge[] all = edges();
        Map<String, Set<String>> adj = new HashMap<>();
        Set<String> nodes = new java.util.LinkedHashSet<>();
        for (Edge e : all) {
            adj.computeIfAbsent(e.a(), k -> new java.util.HashSet<>()).add(e.b());
            adj.computeIfAbsent(e.b(), k -> new java.util.HashSet<>()).add(e.a());
            nodes.add(e.a());
            nodes.add(e.b());
        }
        List<Set<String>> comps = new ArrayList<>();
        Set<String> seen = new java.util.HashSet<>();
        for (String n : nodes) {
            if (!seen.add(n)) {
                continue;
            }
            Set<String> comp = new java.util.HashSet<>();
            java.util.ArrayDeque<String> q = new java.util.ArrayDeque<>();
            q.add(n);
            while (!q.isEmpty()) {
                String x = q.poll();
                comp.add(x);
                for (String m : adj.getOrDefault(x, Set.of())) {
                    if (seen.add(m)) {
                        q.add(m);
                    }
                }
            }
            comps.add(comp);
        }
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("[七侠] 路网连通性：%d 节点 / %d 边 / %d 个连通分量%n",
                nodes.size(), all.length, comps.size()));
        for (Set<String> c : comps) {
            sb.append("  分量 ").append(c.size()).append(" 座：");
            for (String n : c) {
                sb.append(title(n)).append(' ');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private QixiaRoads() {
    }

    // ------------------------------------------------------------------ 对外只读拓扑（RoadArchitect 接入用）

    /** 设计拓扑的边：{@code [起点路径, 终点路径]}，{@code "hub"} 是接引台中心伪节点。 */
    public static List<String[]> topology() {
        List<String[]> out = new ArrayList<>(edges().length);
        for (Edge edge : edges()) {
            out.add(new String[]{edge.a(), edge.b()});
        }
        return out;
    }

    /** 设计拓扑点名过的全部节点（含 {@code "hub"}）。 */
    public static List<String> topologyNodes() {
        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<>();

        for (Edge edge : edges()) {
            out.add(edge.a());
            out.add(edge.b());
        }
        return new ArrayList<>(out);
    }

    /** 单个节点的世界坐标（{@code "hub"} 走接引台中心，其余走落点平台）。 */
    public static BlockPos nodeOf(String path) {
        return node(path);
    }

    /** 指定样式的全部边（RA 接管后，核心环的飞桥仍由包内自绘）。 */
    public static List<String[]> topologyOfStyle(Style style) {
        List<String[]> out = new ArrayList<>();
        for (Edge edge : edges()) {
            if (edge.style() == style) {
                out.add(new String[]{edge.a(), edge.b()});
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ RA 混合模式

    /** true = 只铺 {@link #HAND_BACK} 里的边（RA 没走通 / 悬空飞桥）；false = 全铺。 */
    private static boolean hybrid;
    private static final Set<String> HAND_BACK = new java.util.HashSet<>();

    /**
     * RA 算完折线之后调用：把"它没走通"的边交回包内自绘。
     *
     * <p>RA 的寻路只走地面（节点悬在 y=96 的核心环飞桥它过不去），这些边退回原来那套
     * 石牌坊/栈道/飞桥画法，保证 38 座场景没有一座变成孤岛。
     */
    public static void handOverTo(List<String[]> pairs) {
        HAND_BACK.clear();
        for (String[] pair : pairs) {
            HAND_BACK.add(edgeKey(pair[0], pair[1]));
        }
        hybrid = true;
    }

    /** 查询：这条边归不归包内自绘。 */
    public static boolean handBack(String a, String b) {
        return !hybrid || HAND_BACK.contains(edgeKey(a, b));
    }

    private static String edgeKey(String a, String b) {
        return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
    }

    // ------------------------------------------------------------------ 节点与折线

    private static BlockPos node(String path) {
        if ("gallery_walk".equals(path)) return ShiliGalleryRuntime.startPos().below();
        for(var ref:QixiaScenery.refs())if(ref.path().equals(path))return ref.plaza();
        return null;
    }

    private static List<int[]> polyline(BlockPos a, BlockPos b, int bow, int seed) {
        int len = (int) Math.round(Math.sqrt(a.distSqr(b)));
        int n = Math.max(10, len) + 1;
        double dx = b.getX() - a.getX();
        double dz = b.getZ() - a.getZ();
        double l = Math.max(1.0, Math.hypot(dx, dz));
        double px = -dz / l;
        double pz = dx / l;
        List<int[]> pts = new ArrayList<>(n);
        // 摆幅随路长走：短道小摆、长道大摆，抄图上那种“绕一下再上”的山道
        double sway = Math.min(34.0, 6.0 + len * 0.045);
        double waves = 2 + (seed & 1);
        for (int i = 0; i < n; i++) {
            double t = (double) i / (n - 1);
            double s = Math.sin(Math.PI * t);
            double off = bow * s
                    + sway * Math.sin(t * Math.PI * 2.0 * waves + seed) * s
                    + 5.0 * Math.sin(t * Math.PI * 14 + seed * 0.7) * s;
            pts.add(new int[]{
                    (int) Math.round(a.getX() + dx * t + px * off),
                    (int) Math.round(a.getZ() + dz * t + pz * off)
            });
        }
        return pts;
    }

    private record Line(Edge edge, List<int[]> pts, BlockPos a, BlockPos b) {
    }

    private static Line[] lines;

    private static Line[] lines() {
        if (lines != null) {
            return lines;
        }
        List<Line> out = new ArrayList<>(edges().length);
        for (Edge e : edges()) {
            BlockPos a = node(e.a());
            BlockPos b = node(e.b());
            if (a == null || b == null) {
                GuomanMod.LOGGER.warn("[七侠] 路网节点缺失：{} → {}", e.a(), e.b());
                continue;
            }
            out.add(new Line(e, polyline(a, b, e.bow(), e.seed()), a, b));
        }
        lines = out.toArray(new Line[0]);
        return lines;
    }

    /** 一段：某条路的第 s 段（按 24 格切）。 */
    private record Seg(Line line, int from, int to) {
    }

    private static Seg[] segs;

    private static Seg[] segs() {
        if (segs != null) {
            return segs;
        }
        List<Seg> out = new ArrayList<>();
        for (Line ln : lines()) {
            int n = ln.pts().size();
            for (int from = 0; from < n; from += SEG) {
                out.add(new Seg(ln, from, Math.min(n, from + SEG)));
            }
        }
        segs = out.toArray(new Seg[0]);
        return segs;
    }

    // ------------------------------------------------------------------ 区块驱动铺设（v16.5）

    /** 区块 → 落在它里面的折线点 {段号, 点号}。整张网 2 万来点，第一次用到时算一遍。 */
    private static Map<Long, List<int[]>> chunkIndex;

    private static Map<Long, List<int[]>> chunkIndex() {
        if (chunkIndex != null) {
            return chunkIndex;
        }
        Map<Long, List<int[]>> out = new HashMap<>();
        Seg[] all = segs();
        for (int s = 0; s < all.length; s++) {
            Line ln = all[s].line();
            for (int i = all[s].from(); i < all[s].to(); i++) {
                int[] p = ln.pts().get(i);
                long key = ChunkPos.asLong(p[0] >> 4, p[1] >> 4);
                out.computeIfAbsent(key, k -> new ArrayList<>()).add(new int[]{s, i});
            }
        }
        chunkIndex = out;
        return out;
    }

    /**
     * 区块一加载就把落在它里面的路面铺好（v16.5）。
     *
     * <p>原来那套"服务端一开就整网铺一遍"在真存档里根本跑不完：28 条边铺满 3300 格的圈，
     * 每一格都强制把远端的区块生成出来，玩家还没走两步服务端就卡在那儿了，退出世界就一无所有
     * （实测用户存档里只剩 36 个 dirt_path —— 也就是只铺完了核心环那几座飞桥）。
     * 改成跟着区块走：玩家走到哪、那一格的路就在这个区块写进去，跟着区块一起存盘、一起发给客户端。
     *
     * <p><b>不能在这里直接铺</b>：{@code ChunkEvent.Load} 是在区块生成线程上发的，
     * 在这个线程里碰 {@code level.getBlockState} 会去等主线程，而主线程正等着这个区块 —— 直接死锁
     * （v45 实测线程栈就卡在 {@code ServerChunkCache.getChunk}）。所以这里只登记，主线程 tick 里再铺。
     */
    public static void onChunkLoad(LevelChunk chunk) {
        PENDING.add(new int[]{chunk.getPos().x, chunk.getPos().z});
    }

    private static final java.util.concurrent.ConcurrentLinkedQueue<int[]> PENDING
            = new java.util.concurrent.ConcurrentLinkedQueue<>();

    /** 等着铺路的区块数。 */
    public static int pending() {
        return PENDING.size();
    }

    public static void clearPending() { PENDING.clear(); }

    /** 主线程：把排队等着铺路的区块处理掉，每 tick 最多 budget 个。 */
    public static int drain(ServerLevel level, int budget) {
        int n = 0;
        int[] pos;
        while (n < budget && (pos = PENDING.poll()) != null) {
            // Old load notifications may outlive a dimension hop. Never force them back into memory.
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos[0], pos[1]);
            n++;
            if(chunk!=null)paintChunk(level, chunk, true);
        }
        return n;
    }

    /** 主线程调用：把落在某个区块里的折线点全铺好。 */
    public static int paintChunk(ServerLevel level, LevelChunk chunk, boolean notify) {
        List<int[]> list = chunkIndex().get(ChunkPos.asLong(chunk.getPos().x, chunk.getPos().z));
        if (list == null || list.isEmpty()) {
            return 0;
        }
        Seg[] all = segs();
        int n = 0;
        for (int[] e : list) {
            Seg sg = all[e[0]];
            int[] p = sg.line().pts().get(e[1]);
            if (skip(p[0], p[1])) {
                continue;
            }
            buildAt(level, sg.line(), e[1], notify);
            n++;
        }
        if (n > 0) {
            chunk.setUnsaved(true);
            paintedChunks++;
        }
        return n;
    }

    private static int paintedChunks;

    /** 已按"区块驱动"铺过多少区块的路面（自检用）。 */
    public static int paintedChunks() {
        return paintedChunks;
    }

    // ------------------------------------------------------------------ 铺设

    private static int cursor;
    private static int placed;
    private static boolean done;

    /** 每 40 tick 由 {@link QixiaScenery#tickPlayer} 调用：只铺玩家身边那几段。 */
    public static void tick(ServerLevel level, BlockPos player) {
        // v17：装了 RoadArchitect 就交给它铺地面路；这里只补它走不通的边（悬空飞桥等），
        // 折线还没算完之前（hybrid=false）一段都不铺，免得两套路叠在一起
        boolean ra = false;   // v16.3：包内路网自己铺，不再让 RA 抢走（RA 那边只留它自己的建筑配套路
        for (Seg sg : segs()) {
            if (ra) {
                Edge edge = sg.line().edge();
                if (!handBack(edge.a(), edge.b())) {
                    continue;
                }
            }
            int[] mid = sg.line().pts().get(Math.min(sg.to() - 1, sg.from() + SEG / 2));
            if (Math.abs(mid[0] - player.getX()) > NEAR || Math.abs(mid[1] - player.getZ()) > NEAR) {
                continue;
            }
            if(level.getChunkSource().getChunkNow(mid[0]>>4,mid[1]>>4)==null)continue;
            if (built(level, sg)) {
                continue;
            }
            // 玩家身边的补铺要同步给客户端，否则客户端看到的是改造前的老区块
            repair(level, sg);
        }
    }

    /** 重铺一段，并把这几个方块的改动推给客户端。 */
    private static void repair(ServerLevel level, Seg sg) {
        Line ln = sg.line();
        for (int i = sg.from(); i < sg.to(); i++) {
            buildAt(level, ln, i, true);
        }
    }

    /** 自检/预热：清游标，从头按预算一段段铺（每 tick 铺几段，别让看门狗掐掉）。 */
    public static void reset() {
        cursor = 0;
        placed = 0;
        done = false;
    }

    /** 铺 {@code budget} 段，返回还没铺的段数。0 = 整张路网铺完。 */
    public static int step(ServerLevel level, int budget) {
        Seg[] all = segs();
        for (int n = 0; n < budget && cursor < all.length; n++) {
            build(level, all[cursor]);
            verify(level, all[cursor]);
            cursor++;
        }
        done = cursor >= all.length;
        return all.length - cursor;
    }

    private static int verifyFails;
    private static final StringBuilder VERIFY_LOG = new StringBuilder();

    /** 铺完立刻回读一次：写进去的方块还在不在，不在就把坐标和前三个方块打出来。 */
    private static void verify(ServerLevel level, Seg sg) {
        Line ln = sg.line();
        List<int[]> pts = ln.pts();
        int i = sg.from();
        int[] p = pts.get(i);
        if (skip(p[0], p[1])) {
            return;
        }
        int top = topAt(level, p[0], p[1]);
        BlockState s = level.getBlockState(new BlockPos(p[0], top, p[1]));
        if (s.is(surface(ln.edge().style()).getBlock())) {
            return;
        }
        verifyFails++;
        if (VERIFY_LOG.length() < 1200) {
            VERIFY_LOG.append(String.format("  (%d,%d) top=%d 顶=%s / %s / %s%n", p[0], p[1], top,
                    s.getBlock(),
                    level.getBlockState(new BlockPos(p[0], top - 1, p[1])).getBlock(),
                    level.getBlockState(new BlockPos(p[0], top - 2, p[1])).getBlock()));
        }
        if (verifyFails == 1) {
            GuomanMod.LOGGER.warn("[七侠] 路面写不进去：{} → {}，段起点 ({},{})", ln.edge().a(), ln.edge().b(), p[0], p[1]);
        }
    }

    /** 铺完回读的汇总。 */
    public static String verifyReport() {
        return "[七侠] 路面回读：失败 " + verifyFails + " 段" + (verifyFails > 0 ? "\n" + VERIFY_LOG : "");
    }

    public static boolean done() {
        return done;
    }

    public static int placed() {
        return placed;
    }

    public static int totalSegments() {
        return segs().length;
    }

    private static void build(ServerLevel level, Seg sg) {
        Line ln = sg.line();
        for (int i = sg.from(); i < sg.to(); i++) {
            buildAt(level, ln, i, false);
        }
    }

    /** 铺折线上的一个点（连同路宽、石灯、跨水桥、飞桥墩）。notify=true 时把改动同步给客户端。 */
    private static void buildAt(ServerLevel level, Line ln, int i, boolean notify) {
        Style style = ln.edge().style();
        List<int[]> pts = ln.pts();
        int n = pts.size();
        // 主方向：路沿长边走，宽度落在短边，避免斜向锯齿
        boolean alongX = Math.abs(ln.b().getX() - ln.a().getX()) >= Math.abs(ln.b().getZ() - ln.a().getZ());

        int[] p = pts.get(i);
        int cx = p[0];
        int cz = p[1];
        if (notify && (level.getChunkSource().getChunkNow(cx>>4,cz>>4)==null
            || level.getChunkSource().getChunkNow((cx-2)>>4,(cz-2)>>4)==null
            || level.getChunkSource().getChunkNow((cx+2)>>4,(cz+2)>>4)==null))return;
        if (skip(cx, cz)) {
            return;
        }
        double t = (double) i / (Math.max(1, n - 1));
        int top = topAt(level, cx, cz) + 1;
        boolean water = level.getBlockState(new BlockPos(cx, top - 1, cz)).is(Blocks.WATER);
        int terrainY = water ? top : top - 1;   // 水面就铺到水面上，当石梁桥
        int plazaY = t < 0.5 ? ln.a().getY() : ln.b().getY();

        // A roof or elevated player build is not a ridge. Do not hang a bridge off it.
        var support=level.getBlockState(new BlockPos(cx,top-1,cz));
        if (support.hasBlockEntity() || support.is(Blocks.LAVA)
                || (!workable(support) && !water && !support.is(surface(style).getBlock()))
                || style==Style.SKY && terrainY>plazaY+38) return;
        int y;
        if (style == Style.SKY) {
            y = Math.max(terrainY,plazaY);                      // 核心环整条 96，桥墩落地
        } else {
            // v16.6：中段贴地走，两端 12% 缓坡抬回落点平台高度，免得路口一截台阶悬空或埋进坡里
            y = blend(plazaY, terrainY, t);
        }
        // 路宽：山道/栈道 3 格，飞桥 5 格（中间 3 格走人，两侧 2 格放栏）
        int half = style == Style.SKY ? 2 : 1;
        for (int k = -half; k <= half; k++) {
            int x = alongX ? cx : cx + k;
            int z = alongX ? cz + k : cz;
            if (skip(x, z)) {
                continue;
            }
            lay(level, style, x, z, y, terrainY, notify);
        }
        // 石灯：每 14 格一盏，摆在前进方向的右手边（飞桥不摆，与栏冲突）
        int lx = alongX ? cx : cx + 2;
        int lz = alongX ? cz + 2 : cz;
        if (style != Style.SKY && !water && i % 22 == 7 && !skip(lx, lz)
                && level.getBlockState(new BlockPos(lx,y,lz)).isSolid()
                && level.getBlockState(new BlockPos(lx,y+1,lz)).canBeReplaced()
                && level.getBlockState(new BlockPos(lx,y+2,lz)).canBeReplaced()) {
            put(level, lx, y + 1, lz, Blocks.STONE_BRICK_WALL.defaultBlockState(), notify);
            put(level, lx, y + 2, lz, Blocks.LANTERN.defaultBlockState(), notify);
        }
        // v10 跨水：原来只是把桥面平铺在水面上，读成"水里一条石板"。
        // 这里补成真桥——两侧连续石栏 + 每 4 格一根落到河床的桥墩。
        if (water && style != Style.SKY) {
            for (int k = -half; k <= half; k += 2 * half) {
                int x = alongX ? cx : cx + k;
                int z = alongX ? cz + k : cz;
                if (!skip(x, z)) {
                    put(level, x, y + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState(), notify);
                    put(level, x, y, z, Blocks.POLISHED_DIORITE.defaultBlockState(), notify);
                }
            }
            if (i % 4 == 0) {
                for (int yy = y - 2; yy < y; yy++) {
                    put(level, cx, yy, cz, Blocks.STONE_BRICKS.defaultBlockState(), notify);
                }
            }
        }
        // 飞桥：桥墩落地 + 两侧连续石栏
        if (style == Style.SKY) {
            if (i % 6 == 0 && y - terrainY > 3) {
                for (int yy = terrainY + 1; yy < y; yy++) {
                    put(level, cx, yy, cz, Blocks.STONE_BRICKS.defaultBlockState(), notify);
                }
            }
            // v9.3：原来的 oak_fence 是单根独立方块，在坡道上既不连也悬空，
            // 远看像"一堆乱码立在路上"；改成石砖矮墙，按格连续、且只在桥面边缘立。
            for (int k = -2; k <= 2; k += 4) {
                int x = alongX ? cx : cx + k;
                int z = alongX ? cz + k : cz;
                if (!skip(x, z)) {
                    put(level, x, y + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState(), notify);
                }
            }
        }
    }

    /**
     * 这一列的最上面那个非空方块（-1 = 整列空）。
     *
     * <p>v16.5 起不再用 {@code level.getHeight(...)}：区块刚加载那会儿高度图还没刷好，
     * 远端会返回 -64，照它铺路会把路埋到地底。直接扫 y 112 往下，慢一点但一定对。
     */
    // Query actual terrain. A canopy, a lamp or the rail of a bridge is not its road bed.
    private static int topAt(ServerLevel level,int x,int z) {
        var chunk=level.getChunk(x>>4,z>>4);
        int top=chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x&15,z&15);
        if(top<level.getMinBuildHeight())top=level.getMaxBuildHeight()-1;
        BlockPos.MutableBlockPos p=new BlockPos.MutableBlockPos();
        for(int y=top;y>level.getMinBuildHeight();y--){
            var s=chunk.getBlockState(p.set(x,y,z));
            if(s.isAir()||s.is(net.minecraft.tags.BlockTags.LOGS)||s.is(net.minecraft.tags.BlockTags.LEAVES)
               ||s.is(Blocks.LANTERN)||s.is(Blocks.STONE_BRICK_WALL))continue;
            if(!s.getFluidState().isEmpty() || s.is(Blocks.DIRT_PATH) || s.blocksMotion())return y;
        }
        return level.getSeaLevel();
    }

    private static int blend(int plazaY, int terrainY, double t) {
        double r = Math.min(1.0, Math.min(t, 1-t)/0.035);
        double ease = r*r*(3-2*r);
        return terrainY+Math.clamp((int)Math.round((plazaY-terrainY)*(1-ease)),-2,2);
    }
    private static boolean workable(BlockState s){
        return !s.hasBlockEntity() && (s.isAir() || s.canBeReplaced() || QixiaTerrainBlend.isNatural(s)
            || s.is(Blocks.DIRT_PATH) || s.is(net.minecraft.tags.BlockTags.LEAVES)
            || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.SMOOTH_STONE));
    }
    private static void lay(ServerLevel level, Style style, int x,int z,int y,int terrainY,boolean notify){
        var pos=new BlockPos(x,y,z);
        var at=level.getBlockState(pos);
        if(!workable(at) || at.is(Blocks.LAVA))return;
        for(int dy=1;dy<=3;dy++)if(!workable(level.getBlockState(pos.above(dy))))return;
        put(level,x,y,z,surface(style),notify);
        placed++;
        // A modest verge may need two retaining blocks. Never fill a whole valley below a bridge.
        if(style!=Style.SKY && terrainY<=y && level.getBlockState(pos.below()).isAir())
            for(int yy=y-1;yy>=y-4 && level.getBlockState(new BlockPos(x,yy,z)).isAir();yy--)
                put(level,x,yy,z,style==Style.JADE?Blocks.ANDESITE.defaultBlockState():Blocks.DIRT.defaultBlockState(),notify);
        for(int dy=1;dy<=3;dy++){
            var s=level.getBlockState(pos.above(dy));
            if(!s.isAir() && s.getFluidState().isEmpty())put(level,x,y+dy,z,Blocks.AIR.defaultBlockState(),notify);
        }
    }

    private static void put(ServerLevel level, int x, int y, int z, BlockState state, boolean notify) {
        if (y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight() - 1) {
            return;
        }
        BlockPos pos = new BlockPos(x, y, z);
        BlockState existing=level.getBlockState(pos);
        if (existing.hasBlockEntity() || existing.is(Blocks.LAVA)) return;
        if (!workable(existing) && !existing.is(Blocks.STONE_BRICKS) && !existing.is(Blocks.STONE_BRICK_WALL))return;
        if (state.is(Blocks.STONE_BRICK_WALL) && !existing.canBeReplaced())return;
        if (!existing.equals(state)) {
            if (notify) {
                level.setBlock(pos, state, 2);
            } else {
                net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunk(
                        net.minecraft.core.SectionPos.blockToSectionCoord(x),
                        net.minecraft.core.SectionPos.blockToSectionCoord(z));
                chunk.setBlockState(pos, state, false);
                chunk.setUnsaved(true);
            }
        }
    }

    private static BlockState surface(Style style) {
        return switch (style) {
            case TRAIL -> Blocks.DIRT_PATH.defaultBlockState();
            case JADE -> Blocks.SMOOTH_STONE.defaultBlockState();
            case SKY -> Blocks.STONE_BRICKS.defaultBlockState();
        };
    }

    /** 已铺过没有：看这一段中点的路心方块。 */
    private static boolean built(ServerLevel level, Seg sg) {
        Line ln = sg.line();
        int i = Math.min(ln.pts().size() - 1, sg.from() + (sg.to() - sg.from()) / 2);
        int[] p = ln.pts().get(i);
        if (skip(p[0],p[1])) return true;
        int top = topAt(level, p[0], p[1]);
        return level.getBlockState(new BlockPos(p[0], top, p[1]).immutable())
                .is(surface(sg.line().edge().style()).getBlock());
    }

    /** 场景本体与落点平台范围内不铺：结构自己带地面，别把人家台阶盖掉。 */
    private static boolean skip(int x, int z) {
        if (QixiaScenery.roadProtected(x,z))return true;
        return ShiliGalleryRuntime.inRange(x) && Math.abs(z-ShiliGalleryRuntime.centerZ(x))<=42;
    }

    // ------------------------------------------------------------------ 自检

    /**
     * 区块驱动自铺的硬检查（v16.5）：每条边沿折线每 200 格取一个点，
     * 主动 {@code level.getChunk} 把那个区块拉起来（等于玩家走过去），
     * 然后立刻回读这一列顶部是不是路面。
     *
     * <p>这是"存档里为什么一条路都没有"的正面回答：只要区块被加载，路就在这个区块里铺好，
     * 不依赖服务端开局整网硬铺。
     */
    public static String probeChunkPaint(ServerLevel level) {
        StringBuilder dump = new StringBuilder();
        StringBuilder miss = new StringBuilder();
        int hit = 0;
        int gap = 0;
        List<int[]> samples = new ArrayList<>();
        List<Style> styles = new ArrayList<>();
        for (Line ln : lines()) {
            List<int[]> pts = ln.pts();
            for (int i = 0; i < pts.size(); i += 200) {
                int[] p = pts.get(i);
                if (skip(p[0], p[1])) {
                    continue;
                }
                level.getChunk(p[0] >> 4, p[1] >> 4);        // 拉区块（只登记，主线程 tick 里铺）
                samples.add(p);
                styles.add(ln.edge().style());
            }
        }
        int painted = 0;
        while (pending() > 0) {
            painted += drain(level, 256);               // 主线程把这批区块的路铺完
        }
        for (int k = 0; k < samples.size(); k++) {
            int[] p = samples.get(k);
            Style style = styles.get(k);
            int top = topAt(level, p[0], p[1]);
            boolean ok = level.getBlockState(new BlockPos(p[0], top, p[1]))
                    .is(surface(style).getBlock());
            if (ok) {
                hit++;
            } else {
                gap++;
                if (miss.length() < 600) {
                    miss.append(String.format("  (%d,%d) top=%d 顶=%s%n", p[0], p[1], top,
                            level.getBlockState(new BlockPos(p[0], top, p[1])).getBlock()));
                }
            }
            dump.append(p[0]).append(' ').append(p[1]).append(' ').append(ok ? 1 : 0).append('\n');
        }
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of("road_chunk_probe.txt"), dump.toString());
        } catch (java.io.IOException ignored) {
            // 自检而已
        }
        return String.format("[七侠] 区块驱动自铺：探点 %d，路面在 %d / 缺 %d，处理区块 %d（累计 %d）%n%s明细见 road_chunk_probe.txt",
                hit + gap, hit, gap, painted, paintedChunks,
                gap > 0 ? "缺口样本：\n" + miss : "");
    }

    /** 把某块区域的真方块导成文本，交给 {@code tools/scenegen/render_export.py} 软渲染对图。 */
    public static String export(ServerLevel level, int x0, int x1, int z0, int z1, int y0, int y1, String file) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) {
                    pos.set(x, y, z);
                    BlockState s = level.getBlockState(pos);
                    if (s.isAir()) {
                        continue;
                    }
                    sb.append(x).append(' ').append(y).append(' ').append(z).append(' ')
                            .append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()))
                            .append('\n');
                    n++;
                }
            }
        }
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of(file), sb.toString());
        } catch (java.io.IOException e) {
            return "[七侠] 路网导出失败：" + e.getMessage();
        }
        return "[七侠] 路网导出：" + n + " 个方块 → " + file;
    }

    /**
     * 路到底有没有露在地表：每条边每隔 8 个折线点查一次，
     * 记「露着（顶面就是路面） / 被埋（这一列有路面方块但不在顶上） / 缺失（整列没有路面方块）」，
     * 顺手把每个采样点写进 run/road_survey.txt，交给 tools/builder_pack/road_survey_map.py 画图。
     */
    public static String survey(ServerLevel level) {
        StringBuilder dump = new StringBuilder();
        StringBuilder report = new StringBuilder();
        int[] total = new int[3];
        for (Line ln : lines()) {
            Style style = ln.edge().style();
            List<int[]> pts = ln.pts();
            int[] cnt = new int[3];
            for (int i = 0; i < pts.size(); i += 8) {
                int[] p = pts.get(i);
                if (skip(p[0], p[1])) {
                    continue;
                }
                // 不用高度图：远端未点亮的区块 getHeight 会给 -64，读出来全是"缺"。
                // 直接扫这一列（55~110），记最高非空方块和最高路面方块。
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
                int top = 54;
                int roadY = Integer.MIN_VALUE;
                for (int y = 110; y >= 55; y--) {
                    BlockState s = level.getBlockState(pos.set(p[0], y, p[1]));
                    if (s.isAir()) {
                        continue;
                    }
                    if (top == 54) {
                        top = y;
                    }
                    if (s.is(surface(style).getBlock())) {
                        roadY = y;
                        break;
                    }
                }
                int kind = roadY == Integer.MIN_VALUE ? 2 : (roadY >= top - 1 ? 0 : 1);
                cnt[kind]++;
                total[kind]++;
                dump.append(title(ln.edge().a())).append(' ').append(title(ln.edge().b()))
                        .append(' ').append(p[0]).append(' ').append(p[1]).append(' ')
                        .append(top).append(' ').append(style).append(' ').append(kind).append('\n');
            }
            report.append(String.format("  %s → %s %s：露 %d / 埋 %d / 缺 %d%n",
                    title(ln.edge().a()), title(ln.edge().b()), style, cnt[0], cnt[1], cnt[2]));
        }
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of("road_survey.txt"), dump.toString());
        } catch (java.io.IOException ignored) {
            // 自检而已，写不出来不致命
        }
        return String.format("[七侠] 路网落地面：露 %d / 被埋 %d / 缺失 %d（采样 %d 点，明细见 road_survey.txt）%n%s",
                total[0], total[1], total[2], total[0] + total[1] + total[2], report);
    }

    /** 路网规模（自检日志用）。 */
    public static String summary() {        int total = 0;
        int segs = 0;
        StringBuilder sb = new StringBuilder();
        for (Line ln : lines()) {
            int len = ln.pts().size();
            total += len;
            segs += (len + SEG - 1) / SEG;
            sb.append(String.format("  %s → %s %s %d 格%n",
                    title(ln.edge().a()), title(ln.edge().b()), ln.edge().style(), len));
        }
        return String.format("[七侠] 路网：%d 条 / %d 段 / 总长 %d 格%n%s",
                lines().length, segs, total, sb);
    }

    private static String title(String path) {
        return "gallery_walk".equals(path)?"十里画廊东栈道":QixiaScenery.titleOf(path);
    }
}
