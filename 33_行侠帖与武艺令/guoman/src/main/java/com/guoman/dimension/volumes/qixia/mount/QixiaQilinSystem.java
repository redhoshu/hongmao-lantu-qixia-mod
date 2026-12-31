package com.guoman.dimension.volumes.qixia.mount;

import com.guoman.dimension.volumes.qixia.fx.Echoes;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 玉麒麟的实体类型与召唤口。
 */
public final class QixiaQilinSystem {

    public static final DeferredHolder<EntityType<?>, EntityType<QixiaQilinEntity>> TYPE =
            GuomanRegistries.ENTITY_TYPES.register("qixia_qilin",
                    () -> EntityType.Builder.<QixiaQilinEntity>of(QixiaQilinEntity::new, MobCategory.CREATURE)
                            .sized(1.70F, 2.30F)
                            .eyeHeight(1.90F)
                            .clientTrackingRange(10)
                            .updateInterval(3)
                            .build(ResourceLocation.fromNamespaceAndPath(
                                    com.guoman.dimension.GuomanMod.MOD_ID, "qixia_qilin").toString()));

    private QixiaQilinSystem() {
    }

    public static void init() {
        // 触发静态登记
    }

    public static QixiaQilinEntity spawn(ServerLevel level, BlockPos pos) {
        QixiaQilinEntity qilin = TYPE.get().create(level);
        if (qilin == null) {
            return null;
        }
        qilin.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        if(!level.addFreshEntity(qilin))return null;
        Echoes.send(level, net.minecraft.core.particles.ParticleTypes.END_ROD,
                pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 40, 0.8, 1.2, 0.8, 0.05);
        return qilin;
    }
}
