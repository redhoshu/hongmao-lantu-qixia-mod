package com.guoman.dimension.volumes.qixia.bestiary;
// Ported from the supplied Astral Journey r582 bestiary, MC 1.21.1.

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** 反查世界中由群系和结构配置的刷怪条目（包括 Forge 群系修改器）。 */
final class BestiaryHabitats {
    private final Map<EntityType<?>, List<BestiaryDetails.Spawn>> spawns = new IdentityHashMap<>();

    BestiaryHabitats(MinecraftServer server) {
        var biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        // 优先展示实际出现在当前存档维度生成器中的群系；其余仍标明仅有注册数据。
        var generated = new java.util.HashSet<ResourceLocation>();
        for (var level : server.getAllLevels()) {
            level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes().forEach(holder ->
                    holder.unwrapKey().ifPresent(key -> generated.add(key.location())));
        }
        var order = java.util.Comparator.<ResourceLocation, Boolean>comparing(key -> !generated.contains(key))
                .thenComparing(java.util.Comparator.naturalOrder());
        for (var biomeId : biomes.keySet().stream().sorted(order).toList()) {
            var biome = biomes.get(biomeId);
            if (biome == null) continue;
            for (MobCategory category : MobCategory.values()) {
                for (var entry : biome.getMobSettings().getMobs(category).unwrap()) {
                    add(entry, new BestiaryDetails.Spawn(biomeId.toString(), false, generated.contains(biomeId),
                            entry.getWeight().asInt(), entry.minCount, entry.maxCount));
                }
            }
        }
        var structures = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var key : structures.keySet().stream().sorted().toList()) {
            var structure = structures.get(key);
            if (structure == null) continue;
            for (var override : structure.spawnOverrides().values()) {
                for (var entry : override.spawns().unwrap()) {
                    add(entry, new BestiaryDetails.Spawn(key.toString(), true, true,
                            entry.getWeight().asInt(), entry.minCount, entry.maxCount));
                }
            }
        }
    }

    private void add(MobSpawnSettings.SpawnerData entry, BestiaryDetails.Spawn spawn) {
        spawns.computeIfAbsent(entry.type, ignored -> new ArrayList<>()).add(spawn);
    }

    List<BestiaryDetails.Spawn> forType(EntityType<?> type) {
        return spawns.getOrDefault(type, List.of());
    }
}
