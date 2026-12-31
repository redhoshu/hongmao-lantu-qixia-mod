package com.guoman.dimension.volumes.qixia.mist;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 竹雾实体的类型与投放口。
 *
 * <p>只在水气重的地方用：竹林秘境落成时放 1 个主雾团（半径 16）加 3 个外围小雾团，
 * 让雾贴着地面走、竹梢不糊。别往玉蟾宫放——那里是雪山，雾会显得脏。
 */
public final class QixiaMistSystem {

    public static final DeferredHolder<EntityType<?>, EntityType<QixiaMistEntity>> TYPE =
            GuomanRegistries.ENTITY_TYPES.register("qixia_mist",
                    () -> EntityType.Builder.<QixiaMistEntity>of(QixiaMistEntity::new, MobCategory.MISC)
                            .sized(0.2F, 0.2F)
                            .clientTrackingRange(10)
                            .updateInterval(20)
                            .build(ResourceLocation.fromNamespaceAndPath(
                                    GuomanMod.MOD_ID, "qixia_mist").toString()));

    private QixiaMistSystem() {
    }

    public static void init() {
        // 触发静态登记
    }

    /** 在 pos 附近投放一圈雾；已有雾就不重复堆。 */
    public static void spawnField(ServerLevel level, BlockPos center, int radius) {
        int placed = 0;
        for (QixiaMistEntity existing : level.getEntitiesOfClass(QixiaMistEntity.class,
                new net.minecraft.world.phys.AABB(center).inflate(radius + 8))) {
            if (existing.isAlive()) {
                placed++;
            }
        }
        if (placed >= 3) {
            return;
        }
        spawn(level, center, radius);
        for (int i = 0; i < 3; i++) {
            double a = i * Math.PI * 2.0 / 3.0 + level.getRandom().nextDouble();
            BlockPos p = center.offset((int) Math.round(Math.cos(a) * (radius - 4)), 1,
                    (int) Math.round(Math.sin(a) * (radius - 4)));
            spawn(level, p, Math.max(6, radius - 6));
        }
        GuomanMod.LOGGER.info("[七侠] 竹雾投放：{} @ {}", placed, center);
    }

    public static QixiaMistEntity spawn(ServerLevel level, BlockPos pos, int radius) {
        QixiaMistEntity mist = TYPE.get().create(level);
        if (mist == null) {
            return null;
        }
        mist.moveTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 0.0F, 0.0F);
        mist.configure(radius);
        level.addFreshEntity(mist);
        return mist;
    }
}
