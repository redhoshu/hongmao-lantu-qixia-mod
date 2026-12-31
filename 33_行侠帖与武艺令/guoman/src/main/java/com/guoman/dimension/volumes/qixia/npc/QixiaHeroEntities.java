package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaScenery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 七侠 NPC 的实体类型与"接引台列阵"落位。
 *
 * <p>七个类型，一个类。类型名 {@code qixia_hero_<身份 id>}，与 {@link QixiaIdentity#id()} 同源，
 * 渲染器、贴图、模型层全部按同一个 id 派生，所以加人不需要改三处。
 *
 * <p>落位是<b>幂等</b>的：每次玩家进次元都会调一次，但已在场的身份会跳过。
 * 这样既不会每次进门叠一群人，也不会因为一次异常把整列阵清空。
 */
public final class QixiaHeroEntities {

    private static final Map<QixiaIdentity, DeferredHolder<EntityType<?>, EntityType<QixiaHeroEntity>>> TYPES =
            new EnumMap<>(QixiaIdentity.class);

    static {
        for (QixiaIdentity identity : QixiaIdentity.values()) {
            TYPES.put(identity, register(identity));
        }
    }

    public static float height(QixiaIdentity id) {
        return switch (id) {
            case HONGMAO -> 1.75F;
            case LANTU -> 2.00F;
            case DOUDOU -> 1.60F;
            case SHALI, DADA -> 1.65F;
            case DABEN -> 1.90F;
            case TIAOTIAO -> 1.85F;
        };
    }

    private QixiaHeroEntities() {
    }

    private static DeferredHolder<EntityType<?>, EntityType<QixiaHeroEntity>> register(QixiaIdentity identity) {
        String path = "qixia_hero_" + identity.id();
        return GuomanRegistries.ENTITY_TYPES.register(path,
                () -> EntityType.Builder.<QixiaHeroEntity>of(QixiaHeroEntity::new, MobCategory.CREATURE)
                        .sized(identity==QixiaIdentity.DABEN?.90F:.74F, height(identity))
                        .eyeHeight(height(identity) * (identity==QixiaIdentity.LANTU?.635F:.816F))
                        .clientTrackingRange(12)
                        .updateInterval(3)
                        .build(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, path).toString()));
    }

    public static void init() {
        // 触发静态登记
    }

    public static Map<QixiaIdentity, DeferredHolder<EntityType<?>, EntityType<QixiaHeroEntity>>> types() {
        return Collections.unmodifiableMap(TYPES);
    }

    public static EntityType<QixiaHeroEntity> type(QixiaIdentity identity) {
        return TYPES.get(identity).get();
    }

    /** 类型 → 身份；路径被手改坏时回落到虹猫（不崩服）。 */
    public static QixiaIdentity identityOf(EntityType<?> type) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (key == null) {
            return QixiaIdentity.HONGMAO;
        }
        String path = key.getPath();
        String raw = path.startsWith("qixia_hero_") ? path.substring("qixia_hero_".length()) : path;
        for (QixiaIdentity identity : QixiaIdentity.values()) {
            if (identity.id().equals(raw)) {
                return identity;
            }
        }
        return QixiaIdentity.HONGMAO;
    }

    public static String postPath(QixiaIdentity identity) {
        return com.guoman.dimension.volumes.qixia.JianghuRoster.hero(identity).site();
    }
    public static BlockPos postOf(QixiaIdentity identity) {
        return com.guoman.dimension.volumes.qixia.JianghuRoster.hero(identity).guess();
    }

    public static BlockPos standAt(ServerLevel level, BlockPos guess) {
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int r = 0; r <= 11; r++) {
            int cells = 0;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    cells++;
                    for (int dy = 2; dy >= -8; dy--) {
                        BlockPos feet = guess.offset(dx, dy, dz);
                        if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()) {
                            continue;
                        }
                        BlockPos below = feet.below();
                        if (level.getBlockState(below).isAir()
                                || !level.getBlockState(below).getFluidState().isEmpty()) {
                            continue;
                        }
                        // 四面至少有一格能迈出去，否则挪过去也是站桩
                        int open = 0;
                        for (BlockPos side : new BlockPos[]{feet.north(), feet.south(), feet.east(), feet.west()}) {
                            if (level.getBlockState(side).isAir()) {
                                open++;
                            }
                        }
                        if (open < 2) {
                            continue;
                        }
                        double score = dx * dx + dz * dz + dy * dy * 3.0;
                        if (score < bestScore) {
                            bestScore = score;
                            best = feet;
                        }
                        break;
                    }
                }
            }
            if (best != null && r >= 2) {
                break;
            }
        }
        return best == null ? guess : best;
    }

    public static QixiaHeroEntity spawnAt(ServerLevel level, QixiaIdentity identity, BlockPos pos, float yaw) {
        QixiaHeroEntity hero = type(identity).create(level);
        if (hero == null) {
            return null;
        }
        hero.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, yaw, 0.0F);
        hero.setYHeadRot(yaw);
        hero.setHome(pos);
        if(!level.addFreshEntity(hero))return null;
        GuomanMod.LOGGER.info("[七侠] 生成 {} 类型={} 落点={} uuid={}", identity.id(),
                BuiltInRegistries.ENTITY_TYPE.getKey(hero.getType()), pos, hero.getUUID());
        return hero;
    }

    public static int spawnOnPlatform(ServerLevel level,BlockPos center){
        return tickPosts(level,center)?1:0;
    }
    public static boolean tickPosts(ServerLevel level, BlockPos hub) {
        return com.guoman.dimension.volumes.qixia.JianghuPosts.refresh(level);
    }

    public static List<String> ids() {
        List<String> out = new ArrayList<>();
        for (QixiaIdentity identity : QixiaIdentity.values()) {
            out.add("qixia_hero_" + identity.id());
        }
        return out;
    }
}

