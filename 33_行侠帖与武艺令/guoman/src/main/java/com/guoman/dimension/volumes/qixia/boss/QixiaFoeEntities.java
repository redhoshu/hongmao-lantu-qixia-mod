package com.guoman.dimension.volumes.qixia.boss;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * 敌方单位实体类型（五个类型、一个类）。
 *
 * <p>类型名统一 {@code qixia_<变体>}，与章节表里的 {@code Objective.foe("lou_luo", ...)} 一一对应——
 * 改 id 要同时改表，两处都在本卷内，不会漏。
 */
public final class QixiaFoeEntities {

    private static final Map<QixiaFoeVariant, DeferredHolder<EntityType<?>, EntityType<QixiaFoeEntity>>> TYPES =
            new EnumMap<>(QixiaFoeVariant.class);

    static {
        for (QixiaFoeVariant variant : QixiaFoeVariant.values()) {
            TYPES.put(variant, register(variant));
        }
    }

    private QixiaFoeEntities() {
    }

    private static DeferredHolder<EntityType<?>, EntityType<QixiaFoeEntity>> register(QixiaFoeVariant variant) {
        return com.guoman.dimension.framework.registry.GuomanRegistries.ENTITY_TYPES.register(
                "qixia_" + variant.id(),
                () -> EntityType.Builder.<QixiaFoeEntity>of(QixiaFoeEntity::new, MobCategory.MONSTER)
                        .sized(variant.width(), variant.height())
                        .eyeHeight(variant.height() * 0.8F)
                        .clientTrackingRange(10)
                        .updateInterval(3)
                        .build(ResourceLocation.fromNamespaceAndPath(
                                com.guoman.dimension.GuomanMod.MOD_ID, "qixia_" + variant.id()).toString()));
    }

    public static void init() {
        // 触发静态登记
    }

    public static Map<QixiaFoeVariant, DeferredHolder<EntityType<?>, EntityType<QixiaFoeEntity>>> types() {
        return Collections.unmodifiableMap(TYPES);
    }

    public static EntityType<QixiaFoeEntity> type(QixiaFoeVariant variant) {
        return TYPES.get(variant).get();
    }

    /** 类型 → 变体；路径被手改坏时回落到喽啰（不崩服）。 */
    public static QixiaFoeVariant variantOf(EntityType<?> type) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (key == null) {
            return QixiaFoeVariant.LOU_LUO;
        }
        String path = key.getPath();
        QixiaFoeVariant variant = QixiaFoeVariant.byId(
                path.startsWith("qixia_") ? path.substring("qixia_".length()) : path);
        return variant == null ? QixiaFoeVariant.LOU_LUO : variant;
    }
}
