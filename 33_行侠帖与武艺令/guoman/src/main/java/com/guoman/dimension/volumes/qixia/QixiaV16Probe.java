package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * v16.2 场地台地自检：台面平不平、裙边降不降得下来、群系认没认对。
 *
 * <p>三个问题都要拿真世界说话：
 * <ol>
 *   <li>围绕建筑外沿一圈取样，高度应当全是 {@code padY}（差 0~1 格）；</li>
 *   <li>从台边往外 +8/+16/+24/+32/+40 取样，应当单调往天然高度落；</li>
 *   <li>{@code level.getBiome(建筑中心)} 应当是这座建筑自己的群系，走出 400 格才是噪声群系。</li>
 * </ol>
 *
 * <p>顺手把玉蟾宫周围 240×240 的真实地表高度导出成 txt，交给 {@code tools/builder_pack/preview_shelf.py}
 * 画成等高图——图上那块方形平地就是台面。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaV16Probe {

    private static boolean done;
    private static final java.util.Set<String> REPORTED = new java.util.HashSet<>();
    private static boolean dumped;

    private QixiaV16Probe() {
    }

    /** 自检对象的四座建筑。裙边各自铺完时逐座报，四座齐了再导高度图。 */
    public static final String[] WATCHED = {"qixia_hongmao_villa", "qixia_yuchan_palace",
            "qixia_hanbing_cave", "qixia_heihu_ya"};

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (done || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!level.dimension().equals(QixiaDimension.DIMENSION)) {
            return;
        }
        if (System.getenv("GUOMAN_SCENERY_TEST") == null) {
            return;
        }
        if (level.getGameTime() < 260L) {
            return;
        }
        check(level);
    }

    /** 某座建筑的裙边铺完了，就报它一条；四座齐了导出高度图。 */
    public static void checkSite(ServerLevel level, String path) {
        if (System.getenv("GUOMAN_SCENERY_TEST") == null) {
            return;
        }
        try {
            report(level, path);
            REPORTED.add(path);
            if (REPORTED.size() >= WATCHED.length && !dumped) {
                dumped = true;
                dump(level, "qixia_yuchan_palace");
                dump(level, "qixia_seven_hall");
            }
        } catch (Throwable error) {
            GuomanMod.LOGGER.warn("[七侠] 台地自检炸了：{}", error.toString());
        }
    }

    /** 一次性把四座全报一遍。 */
    public static void check(ServerLevel level) {
        if (done || System.getenv("GUOMAN_SCENERY_TEST") == null) {
            return;
        }
        done = true;
        try {
            for (String path : WATCHED) {
                report(level, path);
            }
            dump(level, "qixia_yuchan_palace");
            dump(level, "qixia_seven_hall");
        } catch (Throwable error) {
            GuomanMod.LOGGER.warn("[七侠] 台地自检炸了：{}", error.toString());
        }
    }

    private static void report(ServerLevel level, String path) {
        QixiaSites.Site site = QixiaSites.of(path);
        if (site == null) {
            return;
        }
        BlockPos origin = QixiaScenery.originOf(path);
        int padY = site.padY();

        // 1) 台面：贴着建筑外沿再外 3 格的一圈，逐边取 9 点
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        int n = 0;
        int air = 0;
        for (int i = 0; i <= 8; i++) {
            int fx = site.x0() - 3 + (site.w() + 5) * i / 8;
            int fz = site.z0() - 3 + (site.d() + 5) * i / 8;
            int[][] pts = {{fx, site.z0() - 3}, {fx, site.z0() + site.d() + 2},
                    {site.x0() - 3, fz}, {site.x0() + site.w() + 2, fz}};
            for (int[] p : pts) {
                int h = surface(level, p[0], p[1]);
                if (h == Integer.MIN_VALUE) {
                    air++;
                    continue;
                }
                min = Math.min(min, h);
                max = Math.max(max, h);
                n++;
            }
        }

        // 2) 裙边：从台边沿 +X 往外走，看高度是不是往天然落
        StringBuilder apron = new StringBuilder();
        int last = padY;
        for (int d = 8; d <= 48; d += 8) {
            int h = surface(level, site.x0() + site.w() - 1 + QixiaSites.PAD + d, site.cz());
            apron.append(d).append("格:").append(h == Integer.MIN_VALUE ? "空" : h)
                    .append("(Δ").append(h == Integer.MIN_VALUE ? "?" : (h - last)).append(") ");
            if (h != Integer.MIN_VALUE) {
                last = h;
            }
        }

        // 3) 群系：中心 vs 走出 400 格
        String here = level.getBiome(new BlockPos(site.cx(), padY + 2, site.cz()))
                .unwrapKey().map(k -> k.location().toString()).orElse("?");
        String away = level.getBiome(new BlockPos(site.cx() + 420, padY + 2, site.cz()))
                .unwrapKey().map(k -> k.location().toString()).orElse("?");

        GuomanMod.LOGGER.info("[七侠] 台地 {}：台面 y={} 实测 {}~{}（差 {}）取样 {} 点 / 空 {} 点｜建筑脚 {}",
                site.title(), padY, min, max, max - min, n, air, origin);
        GuomanMod.LOGGER.info("[七侠] 裙边 {}：{}｜群系 近={} 远={}（{}）",
                site.title(), apron, here, away, here.equals(away) ? "同色，未生效" : "已按建筑改群系");
        GuomanMod.LOGGER.info("[七侠] 群系核 {}：该有={}，400 格外={}",
                site.title(), site.biomeId(), away);
    }

    /**
     * v16.6 全量落地审计：36 座逐座量台面高差、裙边落点、悬空/埋入列数，
     * 写 {@code run/audit_siting.txt}，返回一行汇总。只在自检模式跑。
     */
    public static String reportAll(ServerLevel level) {
        StringBuilder sb = new StringBuilder();
        int floating = 0;
        int buried = 0;
        int cliff = 0;
        int missing = 0;
        for (QixiaSites.Site site : QixiaSites.all()) {
            int padY = site.padY();
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            int n = 0;
            int air = 0;
            int f = 0;
            int b = 0;
            for (int i = 0; i <= 4; i++) {
                int fx = site.x0() - 3 + (site.w() + 5) * i / 4;
                int fz = site.z0() - 3 + (site.d() + 5) * i / 4;
                int[][] pts = {{fx, site.z0() - 3}, {fx, site.z0() + site.d() + 2},
                        {site.x0() - 3, fz}, {site.x0() + site.w() + 2, fz}};
                for (int[] p : pts) {
                    int h = surface(level, p[0], p[1]);
                    if (h == Integer.MIN_VALUE) {
                        air++;
                        continue;
                    }
                    min = Math.min(min, h);
                    max = Math.max(max, h);
                    n++;
                    if (padY - h > 2) {
                        f++;
                    }
                    if (h - padY > 1) {
                        b++;
                    }
                }
            }
            StringBuilder apron = new StringBuilder();
            int prev = padY;
            int cliffDrop = 0;
            for (int d = 8; d <= 40; d += 8) {
                int h = surface(level, site.x0() + site.w() - 1 + QixiaSites.PAD + d, site.cz());
                apron.append(d).append(':').append(h == Integer.MIN_VALUE ? "空" : h);
                if (h != Integer.MIN_VALUE) {
                    cliffDrop = Math.max(cliffDrop, prev - h);
                    prev = h;
                }
            }
            if (f >= 2) {
                floating++;
            }
            if (b >= 2) {
                buried++;
            }
            if (cliffDrop > 6) {
                cliff++;
            }
            if (n == 0) {
                missing++;
            }
            sb.append(String.format("%-8s %-26s padY=%d 台面 %s~%s 中位? 悬空列%d 埋入列%d 近裙边落差%d｜裙边 %s%n",
                    site.title(), site.path(), padY,
                    n == 0 ? "空" : min, n == 0 ? "空" : max, f, b, cliffDrop, apron));
        }
        try {
            Path file = Path.of("run", "audit_siting.txt");
            Files.createDirectories(file.getParent());
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // 自检而已
        }
        return String.format("[七侠] 全量落地审计：悬空 %d / 埋入 %d / 近裙边陡坡 %d / 无样本 %d（明细 run/audit_siting.txt）",
                floating, buried, cliff, missing);
    }

    /** 导出真实地表：玉蟾宫四周 240×240，给等高图用。 */
    private static void dump(ServerLevel level, String path) {
        QixiaSites.Site site = QixiaSites.of(path);
        if (site == null) {
            return;
        }
        int size = 240;
        int x0 = site.cx() - size / 2;
        int z0 = site.cz() - size / 2;
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(path).append(" x0=").append(x0).append(" z0=").append(z0)
                .append(" size=").append(size).append(" padY=").append(site.padY())
                .append(" rect=").append(site.x0() - QixiaSites.PAD).append(',')
                .append(site.z0() - QixiaSites.PAD).append(',')
                .append(site.w() + QixiaSites.PAD * 2).append(',').append(site.d() + QixiaSites.PAD * 2)
                .append('\n');
        for (int dz = 0; dz < size; dz++) {
            StringBuilder row = new StringBuilder();
            for (int dx = 0; dx < size; dx++) {
                int h = surface(level, x0 + dx, z0 + dz);
                row.append(h == Integer.MIN_VALUE ? -1 : h).append(dx == size - 1 ? "" : ",");
            }
            sb.append(row).append('\n');
        }
        Path file = Path.of("run", "shelf_" + path + ".txt");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
            GuomanMod.LOGGER.info("[七侠] 台地导出 {} → {}", path, file.toAbsolutePath());
        } catch (IOException error) {
            GuomanMod.LOGGER.warn("[七侠] 台地导出失败 {}：{}", path, error.toString());
        }
    }

    /** 该列地表：从 200 往下找第一块实心非草木。 */
    private static int surface(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = 200; y >= -20; y--) {
            pos.set(x, y, z);
            var state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) {
                continue;
            }
            if (state.is(net.minecraft.tags.BlockTags.LEAVES)
                    || state.is(net.minecraft.tags.BlockTags.LOGS) || !state.canOcclude()) {
                continue;
            }
            return y;
        }
        return Integer.MIN_VALUE;
    }

}
