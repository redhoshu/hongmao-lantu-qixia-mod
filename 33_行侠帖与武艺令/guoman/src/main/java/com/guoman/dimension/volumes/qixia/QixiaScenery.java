package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.mist.QixiaMistSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 典藏红点投影。+X 向东、+Z 向南，场景坐标是 NBT 体积的西北角。剧情分组不再决定地理位置。
 * 运行 tools/atlas12.py 可从两页红点及工程内结构尺寸重建落位、路网与对照表。
 */
public final class QixiaScenery {

    /** 已经盖过的标记：结构下方四格的基岩。比 persistent data 省事，且跟着存档走。 */
    private static final int MARKER_DEPTH = 4;

    /** 地面高度：环上的场景统一 y=72，核心环的擂台/血月台沿用 y=96。 */
    public static final int GROUND_Y = 72;

    private record Scene(ResourceLocation id, int ox, int oy, int oz,
                         int width, int depth, int height, int ring, String title, boolean mist) {
        Scene(ResourceLocation id, int ox, int oy, int oz, int width, int depth, int height,
              int ring, String title) {
            this(id, ox, oy, oz, width, depth, height, ring, title, false);
        }

        int cx() {
            return ox + width / 2;
        }

        int cz() {
            return oz + depth / 2;
        }

        /** 落点平台：结构正面（+Z）外 16 格。 */
        BlockPos plaza() {
            return new BlockPos(cx(), oy, oz + depth + 16);
        }

        BlockPos origin() {
            return new BlockPos(ox, oy, oz);
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, path);
    }

    private static Scene mapped(String path,String name,int w,int d,int h,int chapter,int x,int z,boolean mist){
        return new Scene(id(path),x-w/2,GROUND_Y,z-d/2,w,d,h,chapter,name,mist);
    }

    // 保留七剑山谷及七座信物剑台，移除旧的中央建筑群。
    private static final Scene SWORD_VALLEY = new Scene(id("qixia_seven_sword_valley"),
            -32, 96, -138, 65, 65, 28, 0, "七剑山谷");

    // atlas12:sites
    private static final Scene VILLA = mapped("qixia_hongmao_villa","火枫林",89,89,23,1,-1090,-632,false);
    private static final Scene GATE = mapped("qixia_jade_gate","玉蟾雪山",45,33,31,1,-3088,482,false);
    private static final Scene PALACE = mapped("qixia_yuchan_palace","玉蟾宫",83,37,47,1,-3088,716,false);
    private static final Scene CAVE = mapped("qixia_zixia_cave","紫云渡",93,93,47,1,645,-1117,false);
    private static final Scene FORT = mapped("qixia_benlei_fort","奔雷谷",97,98,33,1,-441,-1212,false);
    private static final Scene SHRINE = mapped("qixia_bamboo_shrine","青光林",54,41,19,1,-45,-1289,true);
    private static final Scene VALLEY = mapped("qixia_yaowang_valley","雨花药谷",93,93,15,1,1189,416,false);
    private static final Scene MANOR = mapped("qixia_xuanfeng_manor","旋风山庄",89,89,28,1,1253,-136,false);
    private static final Scene SHUILIAN = mapped("qixia_shuilian_cave","水帘洞",90,62,62,2,2544,520,false);
    private static final Scene CLIFF = mapped("qixia_duanhun_cliff","断魂崖",79,79,48,2,1088,1796,false);
    private static final Scene TIANMEN = mapped("qixia_tianmen_cave","天门洞",90,90,58,2,2016,1108,false);
    private static final Scene TIGER = mapped("qixia_heihu_ya","黑虎崖",78,77,47,2,1104,1016,false);
    private static final Scene KUAILELIN = mapped("qixia_kuailelin","快活林",89,89,18,2,488,244,false);
    private static final Scene LINGYUAN = mapped("qixia_lingyuan","陵园",89,89,18,2,560,-144,false);
    private static final Scene YEZHUJIN = mapped("qixia_yezhulin","野猪林",91,92,45,3,1424,-812,false);
    private static final Scene BAOFENGHU = mapped("qixia_baofenghu","宝峰湖",90,89,42,3,532,-732,false);
    private static final Scene HANBING = mapped("qixia_hanbing_cave","寒冰洞",94,94,64,3,2920,-792,false);
    private static final Scene JUEQING = mapped("qixia_jueqing_valley","绝情谷",94,94,53,3,3136,844,false);
    private static final Scene GUDAO = mapped("qixia_gudao","孤岛",50,57,62,4,336,-1056,false);
    private static final Scene ZHAOZEDI = mapped("qixia_zhaozedi","沼泽地",89,89,15,4,1232,-512,false);
    private static final Scene ZHANGQI = mapped("qixia_zhangqi","瘴气地带",89,89,46,4,120,984,false);
    private static final Scene BAOTA_SHAN = mapped("qixia_baota_shan","宝塔山",64,70,88,2,-2164,-1120,false);
    private static final Scene LIUQI_GE = mapped("qixia_liuqi_ge","六奇阁",117,100,55,2,-844,-896,false);
    private static final Scene LONGQUAN_PUBU = mapped("qixia_longquan_pubu","龙泉瀑布",96,88,53,2,-3536,-404,false);
    private static final Scene TAOHUALIN = mapped("qixia_taohualin","桃花林",86,86,32,2,-3008,-412,false);
    private static final Scene HUANGLONG_DONG = mapped("qixia_huanglong_dong","黄龙洞",98,90,65,2,-2024,-216,false);
    private static final Scene CHUANYUN_DONG = mapped("qixia_chuanyun_dong","穿云洞",91,90,51,2,-724,-4,false);
    private static final Scene JINBIANXI_KEZHAN = mapped("qixia_jinbianxi_kezhan","金鞭溪客栈",95,72,42,2,-1512,248,false);
    private static final Scene BAICAO_GU = mapped("qixia_baicao_gu","百草谷",91,88,37,2,-500,384,false);
    private static final Scene DUANBI_SHANDONG = mapped("qixia_duanbi_shandong","断臂山洞",84,80,65,2,-780,856,false);
    private static final Scene DUANBI_SHAN = mapped("qixia_duanbi_shan","断臂山",80,80,44,2,-1008,1004,false);
    private static final Scene SHILI = mapped("qixia_shili_gallery","十里画廊",127,47,14,3,2120,-92,false);
    // atlas12:end

    private static final Scene[] ALL = {SWORD_VALLEY,
            VILLA, GATE, PALACE, CAVE, FORT, SHRINE, VALLEY, MANOR,
            CLIFF, TIGER, SHUILIAN, TIANMEN, KUAILELIN, LINGYUAN,
            HANBING, JUEQING, BAOFENGHU, YEZHUJIN,
            GUDAO, ZHAOZEDI, ZHANGQI,
            BAOTA_SHAN, LIUQI_GE, LONGQUAN_PUBU, TAOHUALIN, HUANGLONG_DONG,
            CHUANYUN_DONG, JINBIANXI_KEZHAN, BAICAO_GU, DUANBI_SHANDONG, DUANBI_SHAN, SHILI};

    /** The viewing stand must exist before the /qixia umbrella teleport packet leaves the server. */
    static void ensureCourt(ServerLevel level){
        if(!isReady(level,PALACE.id().getPath()))place(level,PALACE);
    }

    public static BlockPos plazaOf(String path) {
        for (Scene scene:ALL)if(scene.id().getPath().equals(path))return scene.plaza();
        throw new IllegalArgumentException("Unknown landmark "+path);
    }

    /** Terrain and arrival court belong to the same chapter, even across an old radial boundary. */
    public static final int DISTRICT_RADIUS = 112;
    /** Ground centre of the covered court. Its 32x32 pad is part of the palace, not a new POI. */
    public static final BlockPos UMBRELLA_COURT = new BlockPos(PALACE.cx()+112,GROUND_Y,PALACE.cz()+28);
    /** Ambient rolls are delayed in the courtyard and its approach. No changes to damage or existing fights. */
    public static boolean audience(net.minecraft.server.level.ServerPlayer player){
        if(player.level().dimension()!=QixiaDimension.DIMENSION)return false;
        var c=UMBRELLA_COURT;
        return Math.abs(player.getY()-c.getY())<=24 && player.position().distanceToSqr(
            c.getX()+.5,player.getY(),c.getZ()+.5)<54*54;
    }
    public static boolean inCourt(int x, int z) {
        int dx=x-UMBRELLA_COURT.getX(), dz=z-UMBRELLA_COURT.getZ();
        return (dx>=-19 && dx<=18 && dz>=-19 && dz<=18)
             || (dx>=-112 && dx<-18 && dz>=3 && dz<=11);
    }
    static boolean roadProtected(int x,int z) {
        if (inCourt(x,z))return true;
        for (Scene s:ALL) {
            int dx=Math.abs(x-s.cx());
            if (dx > s.width()/2+8)continue;
            if (Math.abs(z-s.cz())<=s.depth()/2+8)return true;
            if (dx<=10 && Math.abs(z-(s.oz()+s.depth()+16))<=10)return true;
        }
        return false;
    }

    public static SceneRef district(BlockPos p){
        for(Scene s:ALL){
            if(s.ring()==0)continue;
            double dx=p.getX()-s.cx(),dz=p.getZ()-s.cz();
            if(dx*dx+dz*dz <= DISTRICT_RADIUS*DISTRICT_RADIUS || (s==PALACE && inCourt(p.getX(),p.getZ())))
                return new SceneRef(s.id().getPath(),s.title(),s.ring(),new BlockPos(s.cx(),s.oy(),s.cz()),s.width(),s.depth());
        }
        return null;
    }

    /** 导出用包围盒：与落位表同源，不再单独维护一份坐标。 */
    public record Box(String path, int ox, int oy, int oz, int w, int d, int h) {
    }

    public static Box[] boxes() {
        Box[] out = new Box[ALL.length];
        for (int i = 0; i < ALL.length; i++) {
            Scene s = ALL[i];
            out[i] = new Box(s.id().getPath(), s.ox(), s.oy(), s.oz(), s.width(), s.depth(), s.height());
        }
        return out;
    }

    private QixiaScenery() {
    }

    public static Scene[] all() {
        return ALL;
    }

    /** 各剧情组的全部场景（0..4）。 */
    public static List<SceneRef> ofRing(int ring) {
        List<SceneRef> out = new ArrayList<>();
        for (SceneRef ref : refs()) {
            if (ref.ring() == ring) {
                out.add(ref);
            }
        }
        return out;
    }

    /** 对外只读的场景摘要：地图、提示、命令都读它，不暴露内部落位细节。 */
    public static List<SceneRef> refs() {
        List<SceneRef> out = new ArrayList<>(ALL.length);
        for (Scene scene : ALL) {
            BlockPos origin = originOf(scene.id().getPath());
            out.add(new SceneRef(scene.id().getPath(), scene.title(), scene.ring(),
                    origin.offset(scene.width() / 2, 0, scene.depth() / 2), scene.width(), scene.depth()));
        }
        return out;
    }

    /** 供引导层使用的只读摘要。 */
    public record SceneRef(String path, String title, int ring, BlockPos center, int w, int d) {
        public BlockPos plaza() {return plazaOf(path);}

        public int distance(BlockPos from) {
            return (int) Math.round(Math.sqrt(center.distSqr(from)));
        }
    }

    public static String titleOf(String path) {
        for (Scene scene : ALL) {
            if (scene.id().getPath().equals(path)) {
                return scene.title();
            }
        }
        return path;
    }

    /** 玩家走进某范围时把附近的场景补上（结构是懒加载的，不整张图一次铺）。 */
    private static int lookAhead(ServerLevel w){
        // 以实际建筑外缘计，最小半径保证低视距玩家在门前能看见整座建筑。
        return Math.clamp(w.getServer().getPlayerList().getViewDistance()*16+8,64,154);
    }
    private static int distance2(Scene s,BlockPos p){
        int dx=Math.max(0,Math.abs(p.getX()-s.cx())-s.width()/2);
        int dz=Math.max(0,Math.abs(p.getZ()-s.cz())-s.depth()/2);
        return dx>500||dz>500 ? Integer.MAX_VALUE : dx*dx+dz*dz;
    }
    private static boolean approaching(Scene s,BlockPos p,int radius){
        int d=distance2(s,p);
        return d<=radius*radius && (d<=24*24||p.getY()<s.oy()+s.height()+38);
    }
    public static void placeNear(ServerLevel level,BlockPos pos,int radius){
        int range=Math.min(lookAhead(level),radius);
        java.util.Arrays.stream(ALL).filter(s->!BLENDED.contains(s.id().getPath())&&approaching(s,pos,range))
            .sorted(java.util.Comparator.comparingInt(s->distance2(s,pos)))
            .forEach(s->{if(QUEUED.add(s.id()))PENDING.add(s);});
    }
    // 仅一座场景在预载。同一批票每次最多增加四个区块，用完立刻撤销，异常退出也会自行到期。
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> SITE_TICKET =
        net.minecraft.server.level.TicketType.create("guoman:site",java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong),100);
    private static final class Survey {
        final Scene scene;
        final java.util.ArrayList<net.minecraft.world.level.ChunkPos> area=new java.util.ArrayList<>();
        int opened,ticks;
        Survey(Scene s){
            scene=s;
            int margin=QixiaSites.PAD+3;
            int x0=s.ox()-margin,x1=s.ox()+s.width()+margin;
            int z0=s.oz()-margin,z1=s.oz()+s.depth()+margin;
            if(s==PALACE){x1=UMBRELLA_COURT.getX()+22;z1=UMBRELLA_COURT.getZ()+22;}
            for(int x=x0>>4;x<=x1>>4;x++)for(int z=z0>>4;z<=z1>>4;z++)
                area.add(new net.minecraft.world.level.ChunkPos(x,z));
        }
        boolean ready(ServerLevel w){
            var chunks=w.getChunkSource();ticks++;
            int start=ticks%40==0?0:opened;
            opened=Math.min(area.size(),opened+4);
            for(int i=start;i<opened;i++){
                var pos=area.get(i);chunks.addRegionTicket(SITE_TICKET,pos,0,pos);
            }
            if(opened<area.size())return false;
            for(var p:area)if(chunks.getChunkNow(p.x,p.z)==null)return false;
            return true;
        }
        void close(ServerLevel level){
            for(int i=0;i<opened;i++){
                var p=area.get(i);level.getChunkSource().removeRegionTicket(SITE_TICKET,p,0,p);
            }
            QUEUED.remove(scene.id());
        }
    }
    private static Survey warming;
    public static void tick(ServerLevel level){
        if(warming==null){
            var scene=PENDING.poll();
            if(scene==null)return;
            warming=new Survey(scene);
        }
        var job=warming;
        var scene=job.scene;
        // 有人在场才继续短时预载，离开不会在远方反复补块。
        if(job.ticks>480||BLENDED.contains(scene.id().getPath())||
          level.players().stream().noneMatch(p->approaching(scene,p.blockPosition(),lookAhead(level)+28))){
            job.close(level);warming=null;return;
        }
        if(!job.ready(level))return;
        try{
            place(level,scene);
        }finally{
            job.close(level);warming=null;
        }
    }

    public static void placeAll(ServerLevel level) {
        for (Scene scene : ALL) {
            place(level, scene);
        }
    }

    /** 兼容旧调用：按锚点周围补场景。 */
    public static void placeIfAbsent(ServerLevel level, BlockPos anchor) {
        placeNear(level, anchor, 260);
    }

    /** 每个场景实际落成的 origin（高度按当地地形定，不再是写死的 72/96）。 */
    private static final java.util.Map<String, BlockPos> PLACED = new java.util.HashMap<>();

    /** 某场景当前的落点：已落成用实际高度，没落成用名义落点。 */
    public static BlockPos originOf(String path) {
        BlockPos placed = PLACED.get(path);
        if (placed != null) {
            return placed;
        }
        for (Scene scene : ALL) {
            if (scene.id().getPath().equals(path)) {
                return scene.origin();
            }
        }
        return BlockPos.ZERO;
    }

    /** 某场景是否已经落成（底下有基岩标记）。没落成时别往里放 NPC，会掉坑。 */
    public static boolean isReady(ServerLevel level, String path) {
        return level.getBlockState(originOf(path).below(MARKER_DEPTH)).is(Blocks.BEDROCK);
    }

    private static void place(ServerLevel level, Scene scene) {
        String path = scene.id().getPath();
        BlockPos nominal = scene.origin();
        BlockPos origin = originOf(path);
        BlockPos marker = origin.below(MARKER_DEPTH);
        level.getChunk(nominal.getX() >> 4, nominal.getZ() >> 4);
        // On a fresh server PLACED is empty. New templates stand one block above their earth pad.
        if(origin.equals(nominal) && level.getBlockState(marker.above()).is(Blocks.BEDROCK)){
            origin=nominal.above();
            PLACED.put(path,origin);
            marker=origin.below(MARKER_DEPTH);
        }
        if (level.getBlockState(marker).is(Blocks.BEDROCK)) {
            JianghuPosts.built(level,path,origin);
            // 老存档：场景不再重建，但奖励箱可能被后来加宽的平台压掉，这里补回去
            int fixed = QixiaInterior.ensureChests(level, path, origin);
            if (fixed > 0) {
                GuomanMod.LOGGER.info("[七侠] 奖励箱补回：{} @ {} 共 {} 个", path, origin, fixed);
            }
            // 老存档也把"假门"开成真门：只清方块，反复执行也没副作用
            if (DOORS_DONE.add(path)) {
                final BlockPos zero = origin;
                QixiaDoors.repair(level, path, zero);
                level.getStructureManager().get(scene.id()).ifPresent(tpl -> {
                    var s = tpl.getSize();
                    QixiaDoors.apply(level, path, zero, s.getX(), s.getY(), s.getZ());
                });
            }
            // 老存档不动结构：只把底下能补的空补掉，不重做坡（重做会把旧台阶削成梯田）
            if (BLENDED.add(path) && origin.equals(nominal)) {
                QixiaTerrainBlend.Field field = QixiaTerrainBlend.sample(level,
                        origin.getX() - 1, origin.getZ() - 1, scene.width() + 2, scene.depth() + 2,
                        origin.getY() - 1);
                int filled = QixiaTerrainBlend.fillUnder(level, field, origin.getY() - 1);
                if (filled > 0) {
                    GuomanMod.LOGGER.info("[七侠] 地基补空 {}（老存档）：{} 块", path, filled);
                }
                // 兜底：取样在已建成的建筑上量，很容易被草木或屋顶提前 break，
                // 台脚就漏一段、整座台子看着悬空。这里按列逐格补实。
                QixiaTerrainBlend.solidifyBase(level, origin.getX(), origin.getZ(),
                        scene.width(), scene.depth(), origin.getY());
            }
            return;
        }
        Optional<StructureTemplate> template = level.getStructureManager().get(scene.id());
        boolean proceduralValley = path.equals("qixia_seven_sword_valley");
        if (template.isEmpty() && !proceduralValley) {
            GuomanMod.LOGGER.warn("[七侠] 结构缺失：{}（检查 data/guoman/structure/*.nbt）", scene.id());
            return;
        }
        QixiaTerrainBlend.Field field = null;
        if (level.getBlockState(nominal.below(MARKER_DEPTH)).is(Blocks.BEDROCK)) {
            // 标记还压在名义落点上（旧版 72/96 的存档），保持原位，别把建筑搬走
            PLACED.put(path, nominal);
            origin = nominal;
            field = QixiaTerrainBlend.sample(level, origin.getX() - 1, origin.getZ() - 1,
                    scene.width() + 2, scene.depth() + 2, origin.getY() - 1);
        } else {
            // v16.2：不再"把建筑挪到地形上"，而是先把地形改成建筑该有的高度——
            // 台面降到 72/96，外圈按高差铺 24~72 格裙边。这样建筑、锚点平台、路面、
            // 长卷全部还在 72/96 上，谁也不跟谁错位。
            QixiaSites.Site site = QixiaSites.of(path);
            int padY = site == null ? nominal.getY() : QixiaSiteShelf.raisePad(level, site);
            origin = new BlockPos(nominal.getX(), padY + 1, nominal.getZ());
            marker = origin.below(MARKER_DEPTH);
            level.getChunk(origin.getX() >> 4, origin.getZ() >> 4);
        }
        prepareGround(level, origin, scene, field);
        boolean ok;
        if (proceduralValley) {
            buildSevenSwordValley(level, origin);
            ok = true;
        } else {
            StructurePlaceSettings settings = new StructurePlaceSettings()
                    .setRotation(Rotation.NONE)
                    .setIgnoreEntities(false);
            ok = template.get().placeInWorld(level, origin, origin, settings, level.getRandom(), 2);
        }
        if (ok) {
            PLACED.put(path, origin);
            level.setBlockAndUpdate(marker, Blocks.BEDROCK.defaultBlockState());
            // 建筑包里的室内都是封闭盒：落地后按真实方块开一次门（假门 → 真门）
            if (template.isPresent()) {
                var tplSize = template.get().getSize();
                DOORS_DONE.add(path);
                QixiaDoors.repair(level, path, origin);
                QixiaDoors.apply(level, path, origin, tplSize.getX(), tplSize.getY(), tplSize.getZ());
            }
            int furn = template.isPresent() ? QixiaInterior.apply(level, path, origin) : 0;
            GuomanMod.LOGGER.info("[七侠] 场景落成：{} @ {} ({}×{}×{}，{}环) 陈设 {} 件", path, origin,
                    scene.width(), scene.depth(), scene.height(), scene.ring(), furn);
            // 建筑落稳之后补台脚：低的一侧填到实底，别让屋檐下面透空
            BLENDED.add(path);
            if (field != null) {
                int filled = QixiaTerrainBlend.fillUnder(level, field, origin.getY() - 1);
                if (filled > 0) {
                    GuomanMod.LOGGER.info("[七侠] 地基补空 {}：{} 块", path, filled);
                }
                // 逐列兜底垫实，杜绝"台面浮在半空"
                QixiaTerrainBlend.solidifyBase(level, origin.getX(), origin.getZ(),
                        scene.width(), scene.depth(), origin.getY());
            } else {
                // 新流程：台面已经由 QixiaSiteShelf 削平垫实，这里只补裙边缓坡
                QixiaSites.Site site = QixiaSites.of(path);
                if (site != null) {
                    QixiaSiteShelf.queueApron(level, site);
                }
            }
            // Record the adjusted template height. Spawning waits for live entity sections.
            JianghuPosts.built(level,path,origin);
            if (scene.mist()) {
                QixiaMistSystem.spawnField(level,
                        origin.offset(scene.width() / 2, 1, scene.depth() / 2), 16);
            }
        }
    }

    /**
     * 程序生成的七剑山谷。七剑信物仍由 QixiaIdentity/QixiaSwordAltars 注册，
     * 这里仅提供七个剑台、中央接引台和可走的山谷地形，不复制七侠殿的建筑模板。
     */
    private static void buildSevenSwordValley(ServerLevel level, BlockPos origin) {
        final int center = 32;
        final int[][] plinths = new int[7][2];
        final net.minecraft.world.level.block.Block[] colors = {
                Blocks.RED_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.MAGENTA_TERRACOTTA,
                Blocks.YELLOW_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA,
                Blocks.ORANGE_TERRACOTTA
        };
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        // 谷底留出一条南北主路，外圈用自然起伏的石壁收拢视线，避免平原感。
        for (int x = 0; x < 65; x++) {
            for (int z = 0; z < 65; z++) {
                int dx = x - center;
                int dz = z - center;
                int edge = Math.max(Math.abs(dx), Math.abs(dz));
                cursor.set(origin.getX() + x, origin.getY(), origin.getZ() + z);
                level.setBlock(cursor, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                if (edge >= 25) {
                    int wobble = Math.abs((x * 31 + z * 17) % 4);
                    int wallHeight = 4 + wobble + (edge - 25) / 3;
                    for (int y = 1; y <= wallHeight; y++) {
                        cursor.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                        level.setBlock(cursor, y == wallHeight ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                                : Blocks.STONE.defaultBlockState(), 2);
                    }
                } else if ((Math.abs(dx) <= 2 && Math.abs(dz) < 26)
                        || (Math.abs(dz) <= 2 && Math.abs(dx) < 26)) {
                    cursor.set(origin.getX() + x, origin.getY() + 1, origin.getZ() + z);
                    level.setBlock(cursor, Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
                }
            }
        }

        // 七个有颜色的石台围绕中央台，顺时针对应七侠身份表顺序。
        for (int i = 0; i < 7; i++) {
            double a = -Math.PI / 2.0D + i * Math.PI * 2.0D / 7.0D;
            int px = center + (int) Math.round(Math.cos(a) * 14.0D);
            int pz = center + (int) Math.round(Math.sin(a) * 14.0D);
            plinths[i][0] = px;
            plinths[i][1] = pz;
            for (int ox = -1; ox <= 1; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    for (int y = 1; y <= 3; y++) {
                        cursor.set(origin.getX() + px + ox, origin.getY() + y, origin.getZ() + pz + oz);
                        level.setBlock(cursor, y == 3 ? colors[i].defaultBlockState()
                                : Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
                    }
                }
            }
            cursor.set(origin.getX() + px, origin.getY() + 4, origin.getZ() + pz);
            var altar = QixiaSwordAltars.altar(QixiaIdentity.all().get(i));
            if (altar != null) {
                level.setBlock(cursor, altar.get().defaultBlockState(), 2);
            }
            for (int step = 4; step <= 13; step++) {
                int sx = center + (int) Math.round((px - center) * step / 14.0D);
                int sz = center + (int) Math.round((pz - center) * step / 14.0D);
                cursor.set(origin.getX() + sx, origin.getY() + 1, origin.getZ() + sz);
                level.setBlock(cursor, Blocks.COBBLESTONE.defaultBlockState(), 2);
            }
        }

        // 中央圆台与七剑合璧站位。
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (dx * dx + dz * dz > 36) continue;
                cursor.set(origin.getX() + center + dx, origin.getY() + 1,
                        origin.getZ() + center + dz);
                level.setBlock(cursor, Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 2);
            }
        }
        cursor.set(origin.getX() + center, origin.getY() + 2, origin.getZ() + center);
        level.setBlock(cursor, Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 2);
        for (int i = 0; i < 7; i++) {
            int px = plinths[i][0], pz = plinths[i][1];
            cursor.set(origin.getX() + px, origin.getY() + 5, origin.getZ() + pz);
            level.setBlock(cursor, Blocks.LANTERN.defaultBlockState(), 2);
        }
    }

    /** 本局已经做过地形融合的场景，避免老存档每次靠近都重算一遍。 */
    private static final java.util.Set<String> BLENDED = new java.util.HashSet<>();
    /** 本局已经开过门的场景（老存档不重建结构，只补门）。 */
    private static final java.util.Set<String> DOORS_DONE = new java.util.HashSet<>();
    /** 排队等落位的场景；进范围先入队，逐 tick 落一座。 */
    private static final java.util.ArrayDeque<Scene> PENDING = new java.util.ArrayDeque<>();
    private static final java.util.Set<net.minecraft.resources.ResourceLocation> QUEUED = new java.util.HashSet<>();

    /**
     * 清出建筑体积、垫上地基。取样已在落位前做过（{@code field} 直接沿用，不重复扫图）。
     */
    private static void prepareGround(ServerLevel level, BlockPos origin, Scene scene,
                                      QixiaTerrainBlend.Field field) {
        int x0 = origin.getX() - 1;
        int x1 = origin.getX() + scene.width() + 1;
        int z0 = origin.getZ() - 1;
        int z1 = origin.getZ() + scene.depth() + 1;
        level.getChunk(x0 >> 4, z0 >> 4);
        level.getChunk(x1 >> 4, z1 >> 4);

        var cursor=new BlockPos.MutableBlockPos();
        for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++){
            int ceiling=Math.min(origin.getY()+scene.height(),
                level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,x,z)-1);
            for(int y=origin.getY();y<=ceiling;y++){
                cursor.set(x,y,z);
                if(!level.getBlockState(cursor).isAir())level.setBlock(cursor,Blocks.AIR.defaultBlockState(),2);
            }
            for(int dy=1;dy<=MARKER_DEPTH;dy++){
                cursor.set(x,origin.getY()-dy,z);
                var current=level.getBlockState(cursor);
                var material=dy<=2?Blocks.DIRT:Blocks.STONE;
                if(!current.is(Blocks.BEDROCK)&&!current.is(material))level.setBlock(cursor,material.defaultBlockState(),2);
            }
        }
    }

    /**
     * 真实落地自检：把全部场景盖一遍，再按 2 格步长扫描体积里的非空气方块。
     *
     * <p>只在 {@code GUOMAN_SCENERY_TEST=1} 时由 {@link QixiaVolume} 调用，正常开服不跑。
     */
    public static void worldTest(MinecraftServer server) {
        ServerLevel level = server.getLevel(QixiaDimension.DIMENSION);
        if (level == null) {
            GuomanMod.LOGGER.error("[七侠] 场景落地自检：次元未加载");
            return;
        }
        // 七个家园的落点平台先铺好（身份出生点）
        for (BlockPos anchor : QixiaDimension.ANCHORS) {
            QixiaDimension.ensurePlatform(level, anchor, null);
        }
        // v9.3：落点自检——每个锚点算一次"人会站在哪"，验证脚下一格实心、脚上两格空气
        int badStand = 0;
        for (int i = 0; i < QixiaDimension.ANCHORS.length; i++) {
            BlockPos anchor = QixiaDimension.ANCHORS[i];
            BlockPos stand = QixiaDimension.debugStand(level, anchor);
            boolean floorOk = !level.getBlockState(stand.below()).isAir()
                    && level.getBlockState(stand.below()).getFluidState().isEmpty();
            boolean headOk = level.getBlockState(stand).isAir() && level.getBlockState(stand.above()).isAir();
            if (!floorOk || !headOk) {
                badStand++;
            }
            GuomanMod.LOGGER.info("[七侠] 落点自检 {} 锚点{} → 站 {}｜脚下={}｜头两格空气={}",
                    i == QixiaDimension.ANCHORS.length - 1 ? "seven_sword_valley" : "anchor" + i, i, stand,
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(
                            level.getBlockState(stand.below()).getBlock()),
                    headOk);
        }
        GuomanMod.LOGGER.info("[七侠] 落点自检：{} 个锚点，{} 个异常", QixiaDimension.ANCHORS.length, badStand);
        placeAll(level);
        int placed = 0;
        int solid = 0;
        int empty = 0;
        for (Scene scene : ALL) {
            // v10：原来扫的是名义落点 scene.origin()，0 环那五座写死在 y=96，
            // 实际落地高度是 65..84（按当地地形定），扫描窗口整个错开，
            // 于是七侠殿/擂台/血坛/熔岩裂谷明明落成了却报"体积 0"。
            BlockPos origin = originOf(scene.id().getPath());
            int hits = 0;
            for (int fx = 0; fx < scene.width(); fx += 2) {
                for (int fz = 0; fz < scene.depth(); fz += 2) {
                    for (int fy = 1; fy < scene.height(); fy++) {
                        if (!level.getBlockState(origin.offset(fx, fy, fz)).isAir()) {
                            hits++;
                        }
                    }
                }
            }
            placed++;
            if (hits > 0) {
                solid++;
            } else {
                empty++;
            }
            GuomanMod.LOGGER.info("[七侠] 落地自检 {} @ {} 体积扫描 {} 个非空气方块（{}环）",
                    scene.id().getPath(), origin, hits, scene.ring());
        }
        int mist = level.getEntitiesOfClass(
                com.guoman.dimension.volumes.qixia.mist.QixiaMistEntity.class,
                new net.minecraft.world.phys.AABB(QixiaDimension.ANCHORS[4]).inflate(64)).size();
        GuomanMod.LOGGER.info("[七侠] 落地自检：{} 座落成 / {} 座体积有方块 / {} 座空 / 竹雾实体 {} 个",
                placed, solid, empty, mist);
        int chestFound = 0;
        int chestLoot = 0;
        for (Scene scene : ALL) {
            int[] c = QixiaInterior.verifyChests(level, scene.id().getPath(), originOf(scene.id().getPath()));
            chestFound += c[0];
            chestLoot += c[1];
        }
        GuomanMod.LOGGER.info("[七侠] 奖励箱自检：{} 个箱体落成 / {} 个带战利品表", chestFound, chestLoot);
        GuomanMod.LOGGER.info(QixiaInterior.summarize(level));
        // v9.2：路网自检——先报里程，实际铺设交给 onServerTick 每 tick 几段（一次铺完会撞看门狗）
        GuomanMod.LOGGER.info(QixiaRoads.summary());
        QixiaRoads.reset();
    }

    /**
     * 把某座场景在存档里真实落成的方块导成文本（{@code x y z block} 一行一个）。
     *
     * <p>只在 {@code GUOMAN_SCENERY_TEST=1} 时调用，正常开服不跑。
     */
    /**
     * 按场景 id 导出真实落成的方块，窗口取自<b>实际落点</b>与结构自身尺寸。
     *
     * <p>v10 之前导出用的是 {@code DUMPS} 里写死的 v8 同心环坐标，而 v9.3 起落点高度
     * 跟着地形走（同一座在不同存档会差几十格），窗口整体错位，导出的图其实是旁边
     * 的原生地形——"真块对图"这一步一直是失效的。这里改成现取 {@link #originOf}。
     */
    public static String dumpScene(ServerLevel level, String path, String file) {
        for (Scene scene : ALL) {
            if (scene.id().getPath().equals(path)) {
                BlockPos o = originOf(path);
                return dump(level, scene.id(), o.getX(), o.getY(), o.getZ(),
                        scene.width(), scene.depth(), scene.height(), file);
            }
        }
        return "[七侠] 场景导出失败：无此场景 " + path;
    }

    public static String dump(ServerLevel level, ResourceLocation id, int ox, int oy, int oz,
                              int width, int depth, int height, String file) {
        BlockPos origin = new BlockPos(ox, oy, oz);
        StringBuilder sb = new StringBuilder();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int n = 0;
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                for (int y = 0; y < height; y++) {
                    pos.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    var state = level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    sb.append(origin.getX() + x).append(' ')
                            .append(origin.getY() + y).append(' ')
                            .append(origin.getZ() + z).append(' ')
                            .append(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                                    .getKey(state.getBlock()))
                            .append('\n');
                    n++;
                }
            }
        }
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of(file), sb.toString());
        } catch (java.io.IOException e) {
            return "[七侠] 场景导出失败：" + id.getPath() + " / " + e.getMessage();
        }
        return "[七侠] 场景导出：" + id.getPath() + " " + n + " 个方块 → " + file;
    }

    /** 玩家走进次元后按近邻补场景（每 40 tick 一次，每次只做近邻筛选）。 */
    public static void tickPlayer(ServerLevel level, ServerPlayer player) {
        if (player.tickCount % 40 != 0) {
            return;
        }
        placeNear(level, player.blockPosition(), 220);
        // v9.2：身边的道路段一起补上（资料图里的石道/栈道/石阶）
        QixiaRoads.tick(level, player.blockPosition());
    }

    static void resetSession() {
        PLACED.clear();
        DOORS_DONE.clear();
        BLENDED.clear();
        QUEUED.clear();
        PENDING.clear();
        warming=null;
    }

    /** 启动自检：按游戏实际读取的三轴尺寸核对场景。 */
    public static void selftest(MinecraftServer server) {
        int ok = 0;
        for (Scene scene : ALL) {
            // 七剑山谷是程序生成的圣地，不依赖外部 NBT 结构文件。
            if (scene.id().getPath().equals("qixia_seven_sword_valley")) {
                ok++;
                continue;
            }
            Optional<StructureTemplate> template = server.getStructureManager().get(scene.id());
            if (template.isPresent()) {
                var size = template.get().getSize();
                boolean match = size.getX() == scene.width() && size.getY() == scene.height()
                        && size.getZ() == scene.depth();
                if (match) {
                    ok++;
                } else {
                    GuomanMod.LOGGER.error("[七侠] 场景 {} 尺寸 {}x{}x{}（声明 {}x{}x{}）← 不一致", scene.id().getPath(),
                            size.getX(), size.getY(), size.getZ(),
                            scene.width(), scene.height(), scene.depth());
                }
            } else {
                GuomanMod.LOGGER.error("[七侠] 场景结构读不到：{}", scene.id());
            }
        }
        GuomanMod.LOGGER.info("[七侠] 场景自检：{}/{} 结构可用", ok, ALL.length);
    }
}




