package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/** Keep the seven local climates at their story sites and use the overworld climate sampler in the countryside. */
public final class QixiaBiomeSource extends BiomeSource {

    public static final MapCodec<QixiaBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(MultiNoiseBiomeSource.CODEC.fieldOf("fallback")
                            .forGetter(source -> source.fallback),
                    MultiNoiseBiomeSource.CODEC.codec().optionalFieldOf("wilds").forGetter(source -> source.wilds))
                    .apply(instance, QixiaBiomeSource::new));

    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, GuomanMod.MOD_ID);

    private final MultiNoiseBiomeSource fallback;
    /** 群系 key → 持有者，第一次用到时从 {@code possibleBiomes()} 里按 key 认领。 */
    private final Map<ResourceKey<Biome>, Holder<Biome>> byKey = new HashMap<>();
    private volatile boolean claimed;
    private final java.util.Optional<MultiNoiseBiomeSource> wilds;

    public QixiaBiomeSource(MultiNoiseBiomeSource fallback, java.util.Optional<MultiNoiseBiomeSource> wilds) {
        this.wilds = wilds;
        this.fallback = fallback;
    }

    public static void register(IEventBus modEventBus) {
        BIOME_SOURCES.register("qixia_sites", () -> CODEC);
        BIOME_SOURCES.register(modEventBus);
        QixiaLandform.register(modEventBus);
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(fallback.possibleBiomes().stream(),
                wilds.stream().flatMap(b -> b.possibleBiomes().stream())).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        QixiaSites.Site site = QixiaSites.biomeSiteAt(x * 4, z * 4);
        if (site != null) {
            Holder<Biome> holder = holderOf(site.biomeId());
            if (holder != null) {
                return holder;
            }
        }
        return wilds.orElse(fallback).getNoiseBiome(x, y, z, sampler);
    }

    @Override
    public void addDebugInfo(java.util.List<String> info, net.minecraft.core.BlockPos pos, Climate.Sampler sampler) {
        QixiaSites.Site site = QixiaSites.biomeSiteAt(pos.getX(), pos.getZ());
        info.add("qixia_sites: " + (site == null ? "pass" : "site=" + site.path() + "/" + site.biomeId()));
        fallback.addDebugInfo(info, pos, sampler);
    }

    /** 按 key 从 {@code possibleBiomes()} 里挑出持有者；找不到就返回 null（退回噪声群系）。 */
    private Holder<Biome> holderOf(String biomeId) {
        ResourceKey<Biome> key = QixiaSites.biomeKey(biomeId);
        if (!claimed) {
            claim();
        }
        return byKey.get(key);
    }

    private synchronized void claim() {
        if (claimed) {
            return;
        }
        for (Holder<Biome> holder : possibleBiomes()) {
            holder.unwrapKey().ifPresent(key -> byKey.put(key, holder));
        }
        claimed = true;
    }
}
