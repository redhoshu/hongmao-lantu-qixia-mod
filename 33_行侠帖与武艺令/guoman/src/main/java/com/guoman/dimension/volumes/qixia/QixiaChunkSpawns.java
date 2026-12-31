package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.pla.annoyingvillagers.clazz.PersistentPlayerNpc;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * AV 2.0.8 attaches a simulated player synchronously on join. Constructing that player asks
 * for the world's spawn chunks, which may be waiting on this very generation batch.
 * Only filter new population during worldgen in our dimension. Do not touch saved actors,
 * ordinary ticking spawns, villagers, patrols, summons or the goals used by the cult.
 */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class QixiaChunkSpawns {
    private QixiaChunkSpawns(){}

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void generating(FinalizeSpawnEvent event){
        if(event.getSpawnType()==MobSpawnType.CHUNK_GENERATION
                &&event.getEntity() instanceof PersistentPlayerNpc
                &&event.getLevel().getLevel().dimension().equals(QixiaDimension.DIMENSION)){
            event.setSpawnCancelled(true);
        }
    }

    // Protochunks saved before this change can already contain worldgen entities. This event
    // precedes promotion to FULL. Never read blocks, request chunks or run pathfinding here.
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void joining(EntityJoinLevelEvent event){
        if(event.loadedFromDisk()||!(event.getLevel() instanceof ServerLevel level)
                ||!level.dimension().equals(QixiaDimension.DIMENSION)
                ||!(event.getEntity() instanceof Mob mob)||!(mob instanceof PersistentPlayerNpc))return;
        if(mob.getSpawnType()==MobSpawnType.CHUNK_GENERATION
                ||mob.getSpawnType()==null&&!level.areEntitiesLoaded(ChunkPos.asLong(mob.blockPosition()))){
            event.setCanceled(true);
        }
    }
}
