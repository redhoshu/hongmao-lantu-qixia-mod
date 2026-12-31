package com.guoman.dimension.volumes.qixia.road;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * RA 的铺路 feature 在七侠次元里的"转发器"。
 *
 * <p>RA 靠两条 feature 往地里写路：{@code roadarchitect:road_prepare}（先把路基/树挪开）和
 * {@code roadarchitect:road_finalize}（铺路面、摆路灯），它们只挂了 {@code #minecraft:is_overworld}
 * 的生物群系修改器——七侠的 7 个群系拿不到。这里用自家 id 各注册一个空壳 feature，
 * 数据包把它挂到七侠群系上，真正干活时再按 id 去找 RA 的 configured_feature 代为执行。
 *
 * <p>好处是数据包里引用的永远是我们自己的 id：没装 RA 也能正常加载世界，只是这两条 feature
 * 直接返回 false，什么都不铺。
 */
public final class QixiaRaRoadFeatures {

    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, "guoman");

    /** 路基：对应 RA 的 {@code roadarchitect:road_prepare}。 */
    public static final DeferredHolder<Feature<?>, RoadProxy> PREPARE =
            FEATURES.register("ra_road_prepare", () -> new RoadProxy("roadarchitect:road_prepare"));

    /** 路面：对应 RA 的 {@code roadarchitect:road_finalize}。 */
    public static final DeferredHolder<Feature<?>, RoadProxy> FINALIZE =
            FEATURES.register("ra_road_finalize", () -> new RoadProxy("roadarchitect:road_finalize"));

    private QixiaRaRoadFeatures() {
    }

    public static void init(IEventBus bus) {
        FEATURES.register(bus);
    }

    /** 空壳 feature：RA 在就转给它，不在就当没这回事。 */
    public static final class RoadProxy extends Feature<NoneFeatureConfiguration> {

        private final ResourceLocation delegate;

        RoadProxy(String delegate) {
            super(NoneFeatureConfiguration.CODEC);
            this.delegate = ResourceLocation.parse(delegate);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            QixiaRaLink.noteProxyCall(delegate);
            if (!QixiaRaLink.loaded()) {
                return false;
            }
            Registry<ConfiguredFeature<?, ?>> registry =
                    context.level().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
            ConfiguredFeature<?, ?> real = registry.get(delegate);
            if (real == null) {
                QixiaRaLink.proxyDiag(delegate, context, "找不到 RA 的 configured_feature", false);
                return false;
            }
            boolean done = real.place(context.level(), context.chunkGenerator(), context.random(), context.origin());
            QixiaRaLink.proxyDiag(delegate, context, "转发完成", done);
            return done;
        }
    }
}
