package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.Echoes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 光幕：暮色森林式的前置未解锁阻挡。
 *
 * <p>旧做法是"越过就传回去"（把人按半径比例拽回边界内 10 格），玩家走一步被弹一步，
 * 创造模式也一样被拽，等于告诉人"这世界不许你碰"。现在换成贴图那一套：
 * <ol>
 *   <li><b>不拽人</b>——想去哪就去哪，脚下自己走、天上自己飞，坐标绝不改；</li>
 *   <li><b>罩一层光幕</b>——进了未解锁的那一重环，屏幕四边泛银，边界上一圈浮游光点把幕墙画出来；</li>
 *   <li><b>幕里不能碰</b>——方块挖不动放不下、人物不能交互、也不能挥刀，全靠
 *       {@link QixiaBarrierEvents} 在事件层拦；</li>
 *   <li><b>创造与旁观完全不设限</b>——{@link #exempt(Player)} 一处判死，本类与事件层共用。</li>
 * </ol>
 *
 * <p>解锁口径仍是章节：本线第 1 章开历练环、第 2 章开幻境环、第 3 章开终末带
 * （{@link QixiaRingGuide#RING_CHAPTER_GATE}），章节只往前不回头，所以"解不开"不会发生；
 * 真要快进，创造模式直接走过去。
 */
public final class QixiaBarrier {

    /** 没有任何光幕罩着。 */
    public static final int NONE = -1;
    /** 越出世界硬边（再往外是未生成的海）。 */
    public static final int EDGE = 5;

    private static final String RING_TAG = "qixia:barrier_ring";

    private QixiaBarrier() {
    }

    /** 创造 / 旁观：整个门槛系统对这两种人不存在。 */
    public static boolean exempt(Player player) {
        return player.isCreative() || player.getAbilities().instabuild || player.isSpectator();
    }

    /** 脚下被哪一重光幕罩住了；{@link #NONE} = 通畅。 */
    public static int lockedRing(ServerPlayer player) {
        if (exempt(player)) {
            return NONE;
        }
        BlockPos pos = player.blockPosition();
        if(QixiaRingGuide.radius(pos)>QixiaRingGuide.OUTER_LIMIT && !ShiliGalleryRuntime.corridor(pos))return EDGE;
        int ring=QixiaRingGuide.ringAt(pos);
        if(ring<=1)return NONE;
        if (ring <= 4 && QixiaRingGuide.unlocked(player, ring)) {
            return NONE;
        }
        return ring;
    }

    /** 事件层用的一句判断：这一刻这人是不是站在幕里。 */
    public static boolean blocked(Player player) {
        return player instanceof ServerPlayer serverPlayer && lockedRing(serverPlayer) != NONE;
    }

    public static String ringName(int ring) {
        return ring == EDGE ? "次元边界" : QixiaRingGuide.RING_NAME[Math.min(ring, 4)];
    }

    /** 幕前那句话（屏幕角标与纸笺共用同一句，避免两处说法不一致）。 */
    public static String line(int ring) {
        if (ring == EDGE) {
            return "光幕 · 次元边界，再往外是未生成的海";
        }
        return "光幕 · " + ringName(ring) + "未开（需本线第 " + QixiaRingGuide.RING_CHAPTER_GATE[Math.min(ring, 4)] + " 章）";
    }

    /** 幕墙半径：这一重环的雾障，或世界硬边。 */
    public static int boundary(int ring) {
        return ring == EDGE ? QixiaRingGuide.OUTER_LIMIT : QixiaRingGuide.FOG_RADIUS[Math.min(ring, 4) - 2];
    }

    // ------------------------------------------------------------------ tick

    public static void tick(ServerPlayer player) {
        int ring = lockedRing(player);
        if (player.tickCount % 20 == 0) {
            PacketDistributor.sendToPlayer(player, new QixiaBarrierPayload(ring != NONE, ring == NONE ? "" : line(ring)));
        }
        int shown = player.getPersistentData().getInt(RING_TAG);
        if (ring != shown) {
            player.getPersistentData().putInt(RING_TAG, ring);
            if (ring != NONE) {
                QixiaNotice.push(player, Component.literal(line(ring)).withStyle(ChatFormatting.AQUA));
            }
        }
        if (ring != NONE) {
            shimmer(player, ring);
        }
    }

    /** 离开次元：撤掉屏幕上的幕与记录的环。 */
    public static void clear(ServerPlayer player) {
        player.getPersistentData().putInt(RING_TAG, NONE);
        PacketDistributor.sendToPlayer(player, new QixiaBarrierPayload(false, ""));
    }

    /** 在玩家正对的那一段幕墙上撒光点：看得到"墙在哪、有多高"，但没有任何推力。 */
    private static void shimmer(ServerPlayer player, int ring) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        var district=QixiaScenery.district(player.blockPosition());
        boolean stream=ShiliGalleryRuntime.corridor(player.blockPosition());
        double cx=stream?player.getX():district==null?0:district.center().getX();
        double cz=stream?ShiliGalleryRuntime.Z_BASE:district==null?0:district.center().getZ();
        double boundary=stream?68:district==null?boundary(ring):QixiaScenery.DISTRICT_RADIUS;
        double ang=Math.atan2(player.getZ()-cz,player.getX()-cx);
        for (int i = 0; i < 16; i++) {
            double a = ang + (level.random.nextDouble() - 0.5) * 1.5;
            double x = cx + Math.cos(a) * boundary;
            double z = cz + Math.sin(a) * boundary;
            double y = player.getY() + level.random.nextDouble() * 7.0 - 1.0;
            Echoes.send(level, ParticleTypes.END_ROD, x, y, z, 1, 0.02, 0.02, 0.02, 0.0);
            if (i % 4 == 0) {
                Echoes.send(level, ParticleTypes.ELECTRIC_SPARK, x, y, z, 1, 0.06, 0.06, 0.06, 0.0);
            }
        }
    }
}
