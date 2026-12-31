package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaDimension;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 七侠分布自检（{@code GUOMAN_HERO_PROBE=1}）。
 *
 * <p>t=60 先看现状；t=200 强制加载七个驻守点；t=230 报每个点有没有人、离点多远；
 * t=260 把玩家放到接引台南侧看虹猫；之后每 20 tick 采一次虹猫坐标，t=560 报"走了多远"。
 *
 * <p>这样一次跑完能同时回答两个问题：人是不是分开了，人是不是会动。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaHeroProbe {

    private static final Map<UUID, Integer> START = new HashMap<>();
    private static final Map<QixiaIdentity, BlockPos> firstSeen = new EnumMap<>(QixiaIdentity.class);
    private static final Map<QixiaIdentity, Double> driftMax = new EnumMap<>(QixiaIdentity.class);
    private static QixiaHeroEntity follow;

    private QixiaHeroProbe() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_HERO_PROBE"))) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!player.level().dimension().equals(QixiaDimension.DIMENSION)) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        int start = START.computeIfAbsent(player.getUUID(), uuid -> player.tickCount);
        int elapsed = player.tickCount - start;

        switch (elapsed) {
            case 60, 260, 620 -> report(level, elapsed);
            case 65 -> dumpAll(level);
            case 200 -> {
                for (QixiaIdentity identity : QixiaIdentity.values()) {
                    BlockPos post = postOf(identity);
                    level.setChunkForced(post.getX() >> 4, post.getZ() >> 4, true);
                    QixiaDimension.ensurePlatform(level, post, null);
                    GuomanMod.LOGGER.info("[七侠分布] 预铺并加载 {} → {}", identity.id(), post);
                }
            }
            case 300 -> frameHero(player, level, QixiaIdentity.HONGMAO, QixiaDimension.hubAnchor(), 7.0D, 1.6D);
            case 305 -> {
                // 跟拍：镜头咬住蓝兔，他自己在玉蟾宫散步，连拍就能看清迈步
                BlockPos plaza = postOf(QixiaIdentity.LANTU);
                follow = firstHero(level, QixiaIdentity.LANTU, plaza);
                GuomanMod.LOGGER.info("[HERO_PROBE] follow {} -> {}", QixiaIdentity.LANTU.id(), follow);
                GuomanMod.LOGGER.info("[HERO_PROBE] camera=hub");
            }
            case 380 -> {
                frameHero(player, level, QixiaIdentity.HONGMAO, QixiaDimension.hubAnchor(), 6.0D, 1.8D);
                GuomanMod.LOGGER.info("[HERO_PROBE] camera=hub2");
            }
            case 520 -> frameHero(player, level, QixiaIdentity.LANTU, QixiaHeroEntities.postOf(QixiaIdentity.LANTU), 7.0D, 1.6D);            case 560 -> GuomanMod.LOGGER.info("[HERO_PROBE] camera=lantu");
            case 690 -> {
                // 高空总览：看接引台与七侠殿是否还悬空/埋在土里
                BlockPos hub = QixiaDimension.hubAnchor();
                player.teleportTo(hub.getX() + 0.5D, hub.getY() + 34.0D, hub.getZ() + 26.5D);
                player.setDeltaMovement(0.0D, 0.0D, 0.0D);
                aimAt(player, hub.getX(), hub.getY() + 2.0D, hub.getZ() - 12.0D);
                GuomanMod.LOGGER.info("[HERO_PROBE] camera=top");
            }
            case 700 -> {
                for (QixiaIdentity identity : QixiaIdentity.values()) {
                    BlockPos post = postOf(identity);
                    level.setChunkForced(post.getX() >> 4, post.getZ() >> 4, false);
                }
                GuomanMod.LOGGER.info("[七侠分布] 强制加载已解除");
            }
            default -> {
            }
        }

        if (follow != null) {
            if (elapsed >= 500) {
                follow = null;
            } else if (elapsed % 4 == 0) {
                followCam(player, level, follow);
            }
        }

        if (elapsed >= 300 && elapsed % 20 == 0) {
            sampleWalk(level, elapsed);
        }
    }

    private static QixiaHeroEntity firstHero(ServerLevel level, QixiaIdentity identity, BlockPos near) {
        List<QixiaHeroEntity> list = level.getEntitiesOfClass(QixiaHeroEntity.class,
                new AABB(near).inflate(30.0D)).stream().filter(h -> h.identity() == identity).toList();
        return list.isEmpty() ? null : list.get(0);
    }

    /** 把玩家视线对准某点（yaw 用水平向量、pitch 用高差反推）。 */
    private static void aimAt(ServerPlayer player, double tx, double ty, double tz) {        double vx = tx - player.getX();
        double vy = ty - (player.getY() + player.getEyeHeight());
        double vz = tz - player.getZ();
        double flat = Math.sqrt(vx * vx + vz * vz);
        player.setYRot((float) (Math.toDegrees(Math.atan2(vz, vx)) - 90.0D));
        player.setXRot((float) -Math.toDegrees(Math.atan2(vy, flat)));
    }

    /** 跟拍机位：绕人一圈试位置，用真实射线挑第一条不被方块挡住的视线。 */
    private static void followCam(ServerPlayer player, ServerLevel level, QixiaHeroEntity hero) {
        double bx = hero.getX();
        double by = hero.getY();
        double bz = hero.getZ();
        double chest = by + 1.2D;
        double[][] dirs = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}, {0.7, 0.7}, {-0.7, 0.7}, {0.7, -0.7}, {-0.7, -0.7}};
        for (double dist : new double[]{7.0D, 5.5D, 9.0D}) {
            for (double[] d : dirs) {
                double cx = bx + d[0] * dist;
                double cz = bz + d[1] * dist;
                double cy = by + 2.4D;
                if (!level.getBlockState(BlockPos.containing(cx, cy, cz)).isAir()) {
                    continue;
                }
                net.minecraft.world.phys.Vec3 from = new net.minecraft.world.phys.Vec3(bx, chest, bz);
                net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(cx, cy, cz);
                var hit = level.clip(new net.minecraft.world.level.ClipContext(from, to,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, hero));
                if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                    continue;
                }
                player.teleportTo(cx, cy, cz);
                player.setDeltaMovement(0.0D, 0.0D, 0.0D);
                aimAt(player, bx, chest, bz);
                return;
            }
        }
    }

    /**
     * 站到某人面前并精确对准他（不靠固定朝向，人走开也照样框在画面正中）。
     * 机位取目标点南侧 dist 格、抬高 yUp，视线用向量反推 yaw/pitch。
     */
    private static void frameHero(ServerPlayer player, ServerLevel level, QixiaIdentity identity,
                                  BlockPos post, double dist, double yUp) {
        List<QixiaHeroEntity> list = level.getEntitiesOfClass(QixiaHeroEntity.class,
                new AABB(post).inflate(30.0D)).stream().filter(h -> h.identity() == identity).toList();
        double tx = post.getX() + 0.5D;
        double ty = post.getY() + 1.0D;
        double tz = post.getZ() + 0.5D;
        if (!list.isEmpty()) {
            QixiaHeroEntity hero = list.get(0);
            tx = hero.getX();
            ty = hero.getY() + 1.2D;
            tz = hero.getZ();
        }
        player.teleportTo(tx, ty + yUp - 1.0D, tz + dist);
        player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        player.setYRot(180.0F);
        double dy = ty - (player.getY() + player.getEyeHeight());
        player.setXRot((float) -Math.toDegrees(Math.atan2(dy, dist)));
        GuomanMod.LOGGER.info("[HERO_PROBE] framed {} at {} {} {} from {} {} {}",
                identity.id(), (int) tx, (int) ty, (int) tz,
                (int) player.getX(), (int) player.getY(), (int) player.getZ());
    }

    private static void dumpAll(ServerLevel level) {
        for (QixiaIdentity identity : QixiaIdentity.values()) {
            var type = QixiaHeroEntities.type(identity);
            GuomanMod.LOGGER.info("[七侠分布] 注册 {} → {} / 类 {}",
                    identity.id(), net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type),
                    type.getBaseClass().getSimpleName());
        }
        int n = 0;
        for (var entity : level.getAllEntities()) {
            if (entity instanceof QixiaHeroEntity hero) {
                n++;
                GuomanMod.LOGGER.info("[七侠分布] 现存 type={} uuid={} name={} @ {} {} {} 家={}",
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(hero.getType()),
                        hero.getUUID(), hero.getCustomName(), (int) hero.getX(), (int) hero.getY(), (int) hero.getZ(), hero.home());
            }
        }
        GuomanMod.LOGGER.info("[七侠分布] 次元内已加载的七侠本体共 {} 只", n);
    }

    private static BlockPos postOf(QixiaIdentity identity) {
        BlockPos post = QixiaHeroEntities.postOf(identity);
        return post == null ? QixiaDimension.hubAnchor() : post;
    }

    private static void report(ServerLevel level, int elapsed) {
        GuomanMod.LOGGER.info("[七侠分布] ===== t={} =====", elapsed);
        for (QixiaIdentity identity : QixiaIdentity.values()) {
            BlockPos post = postOf(identity);
            List<QixiaHeroEntity> list = level.getEntitiesOfClass(QixiaHeroEntity.class,
                    new AABB(post).inflate(40.0D)).stream().filter(h -> h.identity() == identity).toList();
            if (list.isEmpty()) {
                GuomanMod.LOGGER.info("[七侠分布]   {} 缺席 @ {}", identity.id(), post);
                continue;
            }
            for (QixiaHeroEntity hero : list) {
                GuomanMod.LOGGER.info("[七侠分布]   {} @ {} {} {}  离家 {} 格", identity.id(),
                        (int) hero.getX(), (int) hero.getY(), (int) hero.getZ(),
                        (int) Math.sqrt(hero.distanceToSqr(post.getX() + 0.5D, post.getY(), post.getZ() + 0.5D)));
            }
        }
    }

    private static void sampleWalk(ServerLevel level, int elapsed) {
        for (QixiaIdentity identity : QixiaIdentity.values()) {
            BlockPos post = postOf(identity);
            List<QixiaHeroEntity> list = level.getEntitiesOfClass(QixiaHeroEntity.class,
                    new AABB(post).inflate(40.0D)).stream().filter(h -> h.identity() == identity).toList();
            if (list.isEmpty()) {
                continue;
            }
            QixiaHeroEntity hero = list.get(0);
            BlockPos first = firstSeen.computeIfAbsent(identity, k -> hero.blockPosition());
            double drift = Math.sqrt(hero.distanceToSqr(first.getX() + 0.5D, first.getY(), first.getZ() + 0.5D));
            driftMax.merge(identity, drift, Math::max);
        }
        if (elapsed == 620) {
            for (QixiaIdentity identity : QixiaIdentity.values()) {
                double drift = driftMax.getOrDefault(identity, 0.0D);
                GuomanMod.LOGGER.info("[七侠分布] {} 320 tick 内最大位移 {} 格{}", identity.id(),
                        String.format("%.2f", drift), drift > 0.6D ? "（在走）" : "（没动，仍在站桩）");
            }
        }
        if (elapsed == 380) {
            for (QixiaIdentity identity : QixiaIdentity.values()) {
                BlockPos post = postOf(identity);
                List<QixiaHeroEntity> list = level.getEntitiesOfClass(QixiaHeroEntity.class,
                        new AABB(post).inflate(40.0D)).stream().filter(h -> h.identity() == identity).toList();
                if (list.isEmpty()) {
                    continue;
                }
                QixiaHeroEntity hero = list.get(0);
                BlockPos feet = hero.blockPosition();
                String under = blockId(level, feet.below());
                String body = blockId(level, feet);
                String head = blockId(level, feet.above());
                boolean ok = level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()
                        && !level.getBlockState(feet.below()).isAir();
                GuomanMod.LOGGER.info("[七侠分布] 站位 {} @ {} 脚下={} 身={} 头={} 站得住={}",
                        identity.id(), feet, under, body, head, ok);
            }
        }
    }

    private static String blockId(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.isAir() ? "空气"
                : net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
    }
}



