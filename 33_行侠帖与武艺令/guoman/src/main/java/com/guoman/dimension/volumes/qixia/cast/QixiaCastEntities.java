package com.guoman.dimension.volumes.qixia.cast;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * 配角实体类型：一类实体、N 个类型。
 *
 * <p>与 {@code QixiaFoeEntities} 同构，getId 规则也沿用"前缀 + 表里的 id"：
 * {@code qixia_cast_ma_sanniang}。这样 {@code /summon} 能盲打出来，命令补全也不用另写一张表。
 */
public final class QixiaCastEntities {

    private static final String PREFIX = "qixia_cast_";

    private static final Map<QixiaCastRole, DeferredHolder<EntityType<?>, EntityType<QixiaCastEntity>>> TYPES =
            new EnumMap<>(QixiaCastRole.class);

    static {
        for (QixiaCastRole role : QixiaCastRole.values()) {
            TYPES.put(role, register(role));
        }
    }

    private QixiaCastEntities() {
    }

    private static DeferredHolder<EntityType<?>, EntityType<QixiaCastEntity>> register(QixiaCastRole role) {
        String path = PREFIX + role.id();
        return GuomanRegistries.ENTITY_TYPES.register(path,
                () -> EntityType.Builder.<QixiaCastEntity>of(QixiaCastEntity::new, role.category())
                        .sized(role.width(), role.height())
                        .eyeHeight(role.height() * 0.85F)
                        .clientTrackingRange(10)
                        .updateInterval(3)
                        .build(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, path).toString()));
    }

    public static void init() {
        // 触发静态登记
    }

    public static Map<QixiaCastRole, DeferredHolder<EntityType<?>, EntityType<QixiaCastEntity>>> types() {
        return Collections.unmodifiableMap(TYPES);
    }

    public static EntityType<QixiaCastEntity> type(QixiaCastRole role) {
        return TYPES.get(role).get();
    }

    /** 类型 → 角色；路径被手改坏时回落到第一个（不崩服）。 */
    public static QixiaCastRole roleOf(EntityType<?> type) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (key != null) {
            String path = key.getPath();
            String raw = path.startsWith(PREFIX) ? path.substring(PREFIX.length()) : path;
            QixiaCastRole role = QixiaCastRole.byId(raw);
            if (role != null) {
                return role;
            }
        }
        return QixiaCastRole.values()[0];
    }
}