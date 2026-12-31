package com.guoman.dimension.volumes.qixia;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

import com.guoman.dimension.GuomanMod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 38 座场景的"场地档"：一座场景该占多大地方、该被哪种群系罩着。
 *
 * <p>这是暮色森林那套"为建筑改造周边生成规则"的落地处——暮色森林里没有"随便一块地形上硬塞
 * 一座城堡"，而是先有一片被设计过的林地/雪原，建筑再长在那片地上。这里同理：
 * <ol>
 *   <li>{@link #PAD}：建筑脚下那圈平地（占地外扩 6 格），高度就取建筑自己的 {@code oy}（72 / 96）；</li>
 *   <li>{@link #APRON}：裙边缓坡的宽度上限，按高差自动算 16~44 格；</li>
 *   <li>{@link #biome()}：这座建筑所处群系，{@link QixiaBiomeSource} 按"建筑核心 + 参差边缘"
 *       覆盖掉噪声群系，于是雪山宫不会被生成在沼泽里。</li>
 * </ol>
 *
 * <p>坐标只有一份来源：{@link QixiaScenery#boxes()}（名义落位），改落位表这里自动跟着走。
 */
public final class QixiaSites {

    /** 台地外扩（建筑占地之外还平整 6 格，给台阶、门廊、花坛留地）。 */
    public static final int PAD = 6;
    /** 裙边缓坡：最小 / 最大宽度。 */
    public static final int APRON_MIN = 16;
    public static final int APRON_MAX = 64;

    /** 群系核心半径之外再"参差"出去这么多格，边界才不是一圈整齐的圆。 */
    private static final int FRINGE = 28;

    /** 一座场地。 */
    public record Site(String path, String title, int x0, int z0, int w, int d,
                       int padY, String biomeId) {

        public int cx() {
            return x0 + w / 2;
        }

        public int cz() {
            return z0 + d / 2;
        }

        /** 场地的"核心半径"：建筑对角线一半 + {@link #FRINGE}。 */
        public int coreRadius() {
            return Math.max(w, d) / 2 + 8 + 40;
        }
    }

    /** 该建筑所处群系：按地名与剧情归属分成七域（与 biome JSON 的 7 个 id 同名）。 */
    private static final Map<String, String> BIOMES = Map.ofEntries(
            // ---- 核心环：玉蟾宫地界
            // 七剑山谷：接引台正北的圣地山谷，保留雪山石壁与七剑台的清冷基调
            Map.entry("qixia_seven_sword_valley", "qixia_jade_snow"),
            // ---- 家园环：七侠自家地界
            Map.entry("qixia_hongmao_villa", "qixia_fire_maple"),
            Map.entry("qixia_jade_gate", "qixia_jade_snow"),
            Map.entry("qixia_yuchan_palace", "qixia_jade_snow"),
            Map.entry("qixia_zixia_cave", "qixia_purple_crossing"),
            Map.entry("qixia_benlei_fort", "qixia_thunder_valley"),
            Map.entry("qixia_bamboo_shrine", "qixia_azure_wood"),
            Map.entry("qixia_yaowang_valley", "qixia_rain_flora"),
            Map.entry("qixia_xuanfeng_manor", "qixia_whirl_villa"),
            // ---- 历练环
            Map.entry("qixia_shuilian_cave", "qixia_rain_flora"),
            Map.entry("qixia_shili_gallery", "qixia_rain_flora"),
            Map.entry("qixia_duanhun_cliff", "qixia_thunder_valley"),
            Map.entry("qixia_tianmen_cave", "qixia_azure_wood"),
            Map.entry("qixia_heihu_ya", "qixia_thunder_valley"),
            Map.entry("qixia_kuailelin", "qixia_azure_wood"),
            Map.entry("qixia_lingyuan", "qixia_purple_crossing"),
            // ---- 幻境环
            Map.entry("qixia_yezhulin", "qixia_fire_maple"),
            Map.entry("qixia_baofenghu", "qixia_rain_flora"),
            Map.entry("qixia_hanbing_cave", "qixia_jade_snow"),
            Map.entry("qixia_jueqing_valley", "qixia_purple_crossing"),
            // ---- 终末带
            Map.entry("qixia_gudao", "qixia_rain_flora"),
            Map.entry("qixia_zhaozedi", "qixia_purple_crossing"),
            Map.entry("qixia_zhangqi", "qixia_purple_crossing"),
            // ---- 建筑包补全的十座
            Map.entry("qixia_baota_shan", "qixia_whirl_villa"),
            Map.entry("qixia_liuqi_ge", "qixia_whirl_villa"),
            Map.entry("qixia_longquan_pubu", "qixia_rain_flora"),
            Map.entry("qixia_taohualin", "qixia_rain_flora"),
            Map.entry("qixia_huanglong_dong", "qixia_thunder_valley"),
            Map.entry("qixia_chuanyun_dong", "qixia_azure_wood"),
            Map.entry("qixia_jinbianxi_kezhan", "qixia_azure_wood"),
            Map.entry("qixia_baicao_gu", "qixia_rain_flora"),
            Map.entry("qixia_duanbi_shandong", "qixia_thunder_valley"),
            Map.entry("qixia_duanbi_shan", "qixia_thunder_valley"));

    private static final String DEFAULT_BIOME = "qixia_whirl_villa";

    private static final List<Site> SITES = new ArrayList<>();
    /** 512 格一格的稀疏索引：群系采样是热路径，不能每次都扫全部场景。 */
    private static final Map<Long, List<Site>> GRID = new HashMap<>();

    static {
        for (QixiaScenery.Box box : QixiaScenery.boxes()) {
            String biome = BIOMES.getOrDefault(box.path(), DEFAULT_BIOME);
            Site site = new Site(box.path(), QixiaScenery.titleOf(box.path()),
                    box.ox(), box.oz(), box.w(), box.d(), box.oy(), biome);
            SITES.add(site);
            int reach = site.coreRadius() + FRINGE + 8;
            int cell = 512;
            for (int gx = (site.cx() - reach) >> 9; gx <= (site.cx() + reach) >> 9; gx++) {
                for (int gz = (site.cz() - reach) >> 9; gz <= (site.cz() + reach) >> 9; gz++) {
                    GRID.computeIfAbsent(key(gx, gz), k -> new ArrayList<>()).add(site);
                }
            }
        }
    }

    private QixiaSites() {
    }

    public static List<Site> all() {
        return SITES;
    }

    public static Site of(String path) {
        for (Site site : SITES) {
            if (site.path().equals(path)) {
                return site;
            }
        }
        return null;
    }

    /** 这一列（方块坐标）落在哪座场地的群系核心里；出了核心返回 null（交给噪声群系）。 */
    public static Site biomeSiteAt(int x, int z) {
        List<Site> bucket = GRID.get(key(Math.floorDiv(x, 512), Math.floorDiv(z, 512)));
        if (bucket == null) {
            return null;
        }
        Site best = null;
        double bestD = Double.MAX_VALUE;
        for (Site site : bucket) {
            double dx = x - site.cx();
            double dz = z - site.cz();
            double d = Math.sqrt(dx * dx + dz * dz);
            // 参差边缘：按格点哈希抖动 ±FRINGE，边界就不像圆规画的
            double radius = site.coreRadius() + jitter(x, z) * FRINGE;
            if (d <= radius && d < bestD) {
                bestD = d;
                best = site;
            }
        }
        return best;
    }

    /** 场地在 (x,z) 列上的"应该多高"：台面上是 padY，裙边按 smootherstep 落到天然高度。 */
    public static double targetHeight(Site site, int x, int z, double natural) {
        int dx = Math.max(0, Math.max(site.x0() - PAD - x, x - (site.x0() + site.w() - 1 + PAD)));
        int dz = Math.max(0, Math.max(site.z0() - PAD - z, z - (site.z0() + site.d() - 1 + PAD)));
        double dist = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (dist <= 0.0D) {
            return site.padY();
        }
        double delta = Math.abs(natural - site.padY());
        int reach = (int) Math.max(APRON_MIN, Math.min(APRON_MAX, Math.ceil(delta * 2.0D)));
        if (dist >= reach) {
            return Double.NaN;      // 出了裙边：这一列不归我们管
        }
        double t = dist / reach;
        double s = t * t * t * (t * (t * 6.0D - 15.0D) + 10.0D);
        double hump = fbm(x * 0.028D, z * 0.028D) * 2.6D * s * (1.0D - s) * 4.0D;
        return site.padY() + (natural - site.padY()) * s + hump;
    }

    /** 裙边半径（给日志与自检看）。 */
    public static int apron(Site site, double natural) {
        return (int) Math.max(APRON_MIN, Math.min(APRON_MAX, Math.ceil(Math.abs(natural - site.padY()) * 2.0D)));
    }

    public static ResourceKey<Biome> biomeKey(String biomeId) {
        return ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
                ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, biomeId));
    }

    private static long key(int gx, int gz) {
        return ((long) gx << 32) ^ (gz & 0xFFFFFFFFL);
    }

    private static double jitter(int x, int z) {
        int n = x * 73856093 ^ z * 19349663;
        n = (n ^ (n >>> 13)) * 1274126177;
        n = n ^ (n >>> 16);
        return ((n & 0xFFFF) / 65535.0D) * 2.0D - 1.0D;
    }

    private static double fbm(double x, double z) {
        double sum = 0.0D;
        double amp = 1.0D;
        double freq = 1.0D;
        double norm = 0.0D;
        for (int octave = 0; octave < 3; octave++) {
            sum += amp * valueNoise(x * freq, z * freq);
            norm += amp;
            amp *= 0.5D;
            freq *= 2.03D;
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
