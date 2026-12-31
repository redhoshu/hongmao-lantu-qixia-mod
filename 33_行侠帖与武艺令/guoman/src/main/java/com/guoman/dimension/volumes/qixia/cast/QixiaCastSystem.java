package com.guoman.dimension.volumes.qixia.cast;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * 配角装配点：属性、刷怪放置、生成 API、自检。
 *
 * <p>结构照抄本卷的 {@code GuobaoMobSystem}：注册表在实体类里静态登记，
 * 属性与放置在这里一次性 put 完，刷怪表本身走 datapack 的 biome_modifier（本版还没开，先留放置规则）。
 *
 * <p>配角暂时不进自然刷怪表：它们是要"摆"在场景里的（岗哨、村口、崖口），
 * 自然刷出来会满地图乱跑，反而破坏七侠天下的地标感。要放就 {@code /qixia cast <id>}。
 */
public final class QixiaCastSystem {

    private QixiaCastSystem() {
    }

    public static void init(IEventBus modEventBus) {
        QixiaCastEntities.init();
        modEventBus.addListener(QixiaCastSystem::onEntityAttributes);
        modEventBus.addListener(QixiaCastSystem::onSpawnPlacements);
        NeoForge.EVENT_BUS.addListener(QixiaCastSystem::onServerStarted);
        GuomanMod.LOGGER.info("[配角] 名录 {} 人已登记：{}", QixiaCastRole.values().length,
                String.join(" / ", java.util.Arrays.stream(QixiaCastRole.values())
                        .map(QixiaCastRole::cn).toList()));
    }

    private static void onEntityAttributes(EntityAttributeCreationEvent event) {
        for (QixiaCastRole role : QixiaCastRole.values()) {
            event.put(QixiaCastEntities.type(role), QixiaCastEntity.attributes(role).build());
        }
    }

    private static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        for (QixiaCastRole role : QixiaCastRole.values()) {
            event.register(QixiaCastEntities.type(role),
                    SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Mob::checkMobSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private static void onServerStarted(ServerStartedEvent event) {
        QixiaCastSelfTest.run();
    }

    // ------------------------------------------------------------------ 生成

    /** 在指定坐标放一只配角，并把脚下设成岗位。 */
    public static QixiaCastEntity spawnAt(ServerLevel level, QixiaCastRole role, Vec3 at, float yaw) {
        QixiaCastEntity cast = QixiaCastEntities.type(role).create(level);
        if (cast == null) {
            return null;
        }
        cast.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        cast.setYHeadRot(yaw);
        cast.setDutyPost(BlockPos.containing(at));
        level.addFreshEntity(cast);
        GuomanMod.LOGGER.info("[配角] 生成 {}（{}）@ {} 岗圈={}", role.cn(), role.id(), at, role.postRadius());
        return cast;
    }

    /** 放在玩家正前方四格，验脸用。 */
    public static QixiaCastEntity spawnInFront(ServerPlayer player, QixiaCastRole role) {
        if (!(player.level() instanceof ServerLevel level)) {
            return null;
        }
        Vec3 at = player.position().add(player.getLookAngle().scale(4.0D));
        return spawnAt(level, role, at, player.getYRot() + 180.0F);
    }
}