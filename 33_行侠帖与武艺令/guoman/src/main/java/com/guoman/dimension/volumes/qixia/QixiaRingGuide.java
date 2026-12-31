package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * 典藏版地图的章节门禁与路标。地标本体、院前和十里画廊按剧情组判定；
 * 远离地标的野外继续使用三道雾障。第 1、2、3 章依次解锁历练、幻境和终末。
 */
public final class QixiaRingGuide {

    /** 野外保留原雾障尺度。红点建筑按典藏图的位置独立排布。 */
    public static final int SCALE = 3;
    public static final int[] RING_RADIUS = {192, 560*SCALE, 850*SCALE, 1110*SCALE, 1300*SCALE};
    /** 相邻两环之间的雾障半径（3 道关隘）。 */
    public static final int[] FOG_RADIUS = {560 * SCALE, 850 * SCALE, 1110 * SCALE};
    /** 进第 n 环所需的本线章节数。 */
    public static final int[] RING_CHAPTER_GATE = {0, 0, 1, 2, 3};
    /** 世界硬边：再往外就是未生成的海，走不过去。 */
    public static final int OUTER_LIMIT = 1300 * SCALE;

    public static final String[] RING_NAME = {"核心环", "家园环", "历练环", "幻境环", "终末带"};

    private static final String SEEN = "qixia:seen:";
    private static final String GATE_MARK = "guoman:ring_gate:";

    private QixiaRingGuide() {
    }

    // ------------------------------------------------------------------ 环判定

    public static int radius(BlockPos pos) {
        return (int) Math.round(Math.sqrt((double) pos.getX() * pos.getX() + (double) pos.getZ() * pos.getZ()));
    }

    public static int ringAt(BlockPos pos) {
        if (ShiliGalleryRuntime.corridor(pos))return 3;
        var district=QixiaScenery.district(pos);
        if(district!=null)return district.ring();
        int r=radius(pos);
        if (r<=RING_RADIUS[0])return 0;
        for(int b=0;b<FOG_RADIUS.length;b++) if(r<=FOG_RADIUS[b])return b+1;
        return 4;
    }

    public static boolean unlocked(ServerPlayer player, int ring) {
        if (ring <= 1) {
            return true;
        }
        if (QixiaPlayerData.identity(player) == null) {
            return false;
        }
        return QixiaPlayerData.chapterIndex(player) >= RING_CHAPTER_GATE[Math.min(ring, 4)];
    }

    // ------------------------------------------------------------------ 环门

    /** 三道雾障各在四个正方向留一座门：门额写环名，门柱刻"第几章开启"。 */
    public static void buildGates(ServerLevel level) {
        for (int b = 0; b < FOG_RADIUS.length; b++) {
            int r = FOG_RADIUS[b];
            int ring = b + 2;
            for (int deg = 0; deg < 360; deg += 90) {
                double th = Math.toRadians(deg);
                int x = (int) Math.round(r * Math.cos(th));
                int z = (int) Math.round(r * Math.sin(th));
                buildGate(level, x, z, ring, deg);
            }
        }
    }

    private static void buildGate(ServerLevel level, int x, int z, int ring, int deg) {
        BlockPos markPos = new BlockPos(x, QixiaScenery.GROUND_Y - 6, z);
        BlockPos chunkPos = new BlockPos(x, QixiaScenery.GROUND_Y, z);
        level.getChunk(chunkPos.getX() >> 4, chunkPos.getZ() >> 4);
        if (level.getBlockState(markPos).is(Blocks.BEDROCK)) {
            return;
        }
        int y = QixiaScenery.GROUND_Y;
        int half = 6;
        boolean alongX = deg % 180 == 0;            // 门朝东西时，门柱沿 z 排
        for (int i = -half; i <= half; i++) {
            int px = alongX ? x : x + i;
            int pz = alongX ? z + i : z;
            boolean pillar = Math.abs(i) >= half - 1;
            for (int dy = 0; dy <= 8; dy++) {
                BlockPos pos = new BlockPos(px, y + dy, pz);
                if (dy == 8 || pillar) {
                    level.setBlockAndUpdate(pos, Blocks.QUARTZ_BLOCK.defaultBlockState());
                } else if (!level.getBlockState(pos).isAir()) {
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
            for (int dy = 1; dy <= 3; dy++) {
                BlockPos floor = new BlockPos(px, y - dy, pz);
                if (level.getBlockState(floor).isAir()) {
                    level.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
                }
            }
        }
        // 门额：朱红横梁，两头金饰
        for (int i = -half; i <= half; i++) {
            int px = alongX ? x : x + i;
            int pz = alongX ? z + i : z;
            level.setBlockAndUpdate(new BlockPos(px, y + 9, pz),
                    (Math.abs(i) >= half - 1 ? Blocks.GOLD_BLOCK : Blocks.RED_CONCRETE).defaultBlockState());
        }
        BlockPos s1 = new BlockPos(alongX ? x : x - half + 1, y + 6, alongX ? z - half + 1 : z);
        BlockPos s2 = new BlockPos(alongX ? x : x + half - 1, y + 6, alongX ? z + half - 1 : z);
        sign(level, s1, "「" + RING_NAME[Math.min(ring, 4)] + "」", "由此向前", "光幕之后", "越走越险");
        sign(level, s2, "第 " + RING_CHAPTER_GATE[Math.min(ring, 4)] + " 章开启", "先回去推剧情", "章节到了幕自散", "");
        level.setBlockAndUpdate(markPos, Blocks.BEDROCK.defaultBlockState());
        GuomanMod.LOGGER.debug("[七侠] 环门 {} @ {},{}", RING_NAME[Math.min(ring, 4)], x, z);
    }

    private static void sign(ServerLevel level, BlockPos pos, String l1, String l2, String l3, String l4) {
        level.setBlockAndUpdate(pos, Blocks.OAK_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.ROTATION_16, 8));
        if (level.getBlockEntity(pos) instanceof SignBlockEntity be) {
            Component[] lines = {Component.literal(l1), Component.literal(l2),
                    Component.literal(l3), Component.literal(l4)};
            be.setText(new net.minecraft.world.level.block.entity.SignText(
                    lines, lines, net.minecraft.world.item.DyeColor.BLACK, false), true);
            be.setChanged();
        }
    }

    // ------------------------------------------------------------------ tick

    public static void tick(ServerPlayer player) {
        if (!QixiaDimension.inDimension(player)) {
            return;
        }
        // 雾障不再拽人：门口那层幕交给 QixiaBarrier（光幕笼罩 + 幕里禁交互），
        // 这里只管"到了就记一笔"和"下一站往哪走"。
        if (player.tickCount % 60 == 0) {
            markSeen(player);
            hint(player);
        }
    }

    /** 旧版的"越过就拽回"已删除：见 {@link QixiaBarrier}。留着注释是给后来的人看清楚为什么不能加回来。 */

    /** 走近 40 格就算"到了"，记进 persistent data，供地图与提示用。 */
    private static void markSeen(ServerPlayer player) {
        for (QixiaScenery.SceneRef ref : QixiaScenery.refs()) {
            BlockPos at=player.blockPosition();
            if (at.distSqr(ref.center())>40*40 && at.distSqr(ref.plaza())>22*22
                    && !(ShiliGalleryRuntime.ENTRANCE.equals(ref.path()) && ShiliGalleryRuntime.corridor(at))) {
                continue;
            }
            String key = SEEN + ref.path();
            if (QixiaPlayerData.flag(player, key)) {
                continue;
            }
            QixiaPlayerData.setFlag(player, key, true);
            QixiaNotice.push(player, Component.literal("　✦ 踏足 " + ref.title()).withStyle(ChatFormatting.AQUA));
            player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.4F);
        }
    }

    /** 下一目标：本环里最近的一座没踏足的场景；本环走完了就指下一环最近的一座。 */
    private static void hint(ServerPlayer player) {
        BlockPos pos = player.blockPosition();
        int ring = ringAt(pos);
        QixiaScenery.SceneRef best=nearest(player,pos,ring,true);
        if(best==null)best=nearest(player,pos,-1,true);
        if (best == null) {
            return;
        }
        int dist = (int) Math.round(Math.sqrt(best.center().distSqr(pos)));
        player.displayClientMessage(Component.literal("▸ " + best.title() + " · "
                + compass(pos, best.center()) + " " + dist + " 格").withStyle(ChatFormatting.GRAY), true);
    }

    private static QixiaScenery.SceneRef nearest(ServerPlayer player, BlockPos pos, int ring, boolean skipSeen) {
        QixiaScenery.SceneRef best = null;
        double bestD = Double.MAX_VALUE;
        for (QixiaScenery.SceneRef ref : QixiaScenery.refs()) {
            if ((ring>=0 && ref.ring()!=ring) || !player.isCreative() && !unlocked(player,ref.ring())) {
                continue;
            }
            if (ring > 4 || (skipSeen && QixiaPlayerData.flag(player, SEEN + ref.path()))) {
                continue;
            }
            double d = ref.center().distSqr(pos);
            if (d < bestD) {
                bestD = d;
                best = ref;
            }
        }
        return best;
    }

    public static String compass(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        double deg = Math.toDegrees(Math.atan2(dz, dx));
        String[] names = {"东", "东南", "南", "西南", "西", "西北", "北", "东北"};
        int idx = (int) Math.round(((deg + 360) % 360) / 45.0) % 8;
        return names[idx];
    }

    // ------------------------------------------------------------------ 地图

    public static void printMap(ServerPlayer player) {
        BlockPos pos = player.blockPosition();
        int ring = QixiaDimension.inDimension(player) ? ringAt(pos) : -1;
        QixiaNotice.push(player, Component.literal("── 七侠次元 · 七剑平魔图 ──").withStyle(ChatFormatting.GOLD));
        QixiaNotice.push(player, Component.literal("地标按剧情解锁，未通行时可以走近，不能在幕里动手。")
                .withStyle(ChatFormatting.DARK_GRAY));
        for (int r = 0; r < RING_NAME.length; r++) {
            boolean open = unlocked(player, r);
            String head = (r == ring ? "▶ " : "  ") + r + ". " + RING_NAME[r]
                    + (open ? "　[通行]" : "　[需第 " + RING_CHAPTER_GATE[r] + " 章]");
            QixiaNotice.push(player, Component.literal(head)
                    .withStyle(r == ring ? ChatFormatting.YELLOW : (open ? ChatFormatting.GRAY : ChatFormatting.DARK_RED)));
            StringBuilder sb = new StringBuilder("     ");
            for (QixiaScenery.SceneRef ref : QixiaScenery.refs()) {
                if (ref.ring() != r) {
                    continue;
                }
                boolean seen = QixiaPlayerData.flag(player, SEEN + ref.path());
                sb.append(seen ? "✔" : "□").append(ref.title());
                if (QixiaDimension.inDimension(player)) {
                    sb.append('(').append(compass(pos, ref.center())).append(' ').append(ref.distance(pos)).append(")");
                }
                sb.append("  ");
            }
            QixiaNotice.push(player, Component.literal(sb.toString())
                    .withStyle(r == ring ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY));
        }
        QixiaNotice.push(player, Component.literal("长卷：十里画廊 10000 格，沿 z=" + ShiliGalleryRuntime.Z_BASE + " 从东岸向东延伸。")
                .withStyle(ChatFormatting.DARK_AQUA));
        QixiaNotice.push(player, Component.literal("脚下每 3 秒会自动提示下一座没去过的地标。")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /** /qixia ring：我在哪一环、本环有哪些地标。 */
    public static void printHere(ServerPlayer player) {
        if (!QixiaDimension.inDimension(player)) {
            QixiaNotice.push(player, Component.literal("你不在次元里。").withStyle(ChatFormatting.GRAY));
            return;
        }
        BlockPos pos = player.blockPosition();
        int ring = ringAt(pos);
        QixiaNotice.push(player, Component.literal("当前：" + RING_NAME[ring] + "　距圆心 " + radius(pos) + " 格")
                .withStyle(ChatFormatting.GOLD));
        if (ring >= 2) {
            QixiaNotice.push(player, Component.literal("同级野外雾障：" + FOG_RADIUS[ring - 2] + " 格处")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        for (QixiaScenery.SceneRef ref : QixiaScenery.refs()) {
            if (ref.ring() != ring) {
                continue;
            }
            boolean seen = QixiaPlayerData.flag(player, SEEN + ref.path());
            QixiaNotice.push(player, Component.literal("　" + (seen ? "✔ " : "□ ") + ref.title()
                    + "　" + compass(pos, ref.center()) + " " + ref.distance(pos) + " 格")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** 开服时把环门铺一次；没有次元就跳过。 */
    public static void onServerStarted(net.minecraft.server.MinecraftServer server) {
        ServerLevel level = server.getLevel(QixiaDimension.DIMENSION);
        if (level == null) {
            return;
        }
        buildGates(level);
        GuomanMod.LOGGER.info("[七侠] 环门已铺：{} 道雾障 × 4 座", FOG_RADIUS.length);
    }
}

