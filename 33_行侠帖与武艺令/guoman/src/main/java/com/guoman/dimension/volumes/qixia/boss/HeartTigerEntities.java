package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 黑心虎实体类型。单独一个文件是因为它在渲染、属性、Boss 血条上都是特例，
 * 混进 {@link QixiaFoeEntities} 会让"小怪五个类型共用一个类"的简洁性消失。
 */
public final class HeartTigerEntities {

    public static final DeferredHolder<EntityType<?>, EntityType<HeartTigerEntity>> TYPE =
            GuomanRegistries.ENTITY_TYPES.register("qixia_heart_tiger",
                    () -> EntityType.Builder.<HeartTigerEntity>of(HeartTigerEntity::new, MobCategory.MONSTER)
                            .sized(1.32F, 2.50F)
                            .eyeHeight(2.03F)
                            .clientTrackingRange(12)
                            .updateInterval(2)
                            .build(ResourceLocation.fromNamespaceAndPath(
                                    com.guoman.dimension.GuomanMod.MOD_ID, "qixia_heart_tiger").toString()));

    private HeartTigerEntities() {
    }

    public static void init() {
        // 触发静态登记
    }

    public static EntityType<HeartTigerEntity> type() {
        return TYPE.get();
    }
}
