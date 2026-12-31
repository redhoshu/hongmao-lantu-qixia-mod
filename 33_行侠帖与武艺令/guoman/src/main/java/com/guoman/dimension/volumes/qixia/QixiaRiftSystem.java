package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Structure helper for intentionally placed snow gates. No unsolicited world edits. */
public final class QixiaRiftSystem {
    private QixiaRiftSystem() {}
    public static void buildSnowGate(ServerLevel level, BlockPos stand, Direction right) {
        for (int i = -2; i <= 2; i++) {
            for (int dy = 0; dy <= 5; dy++) {
                level.setBlockAndUpdate(stand.relative(right, i).above(dy),
                        Blocks.SNOW_BLOCK.defaultBlockState());
            }
        }
        for (int i = -2; i <= 2; i++) {
            for (int dy = 1; dy <= 5; dy++) {
                boolean frame = i == -2 || i == 2 || dy == 5;
                BlockPos pos = stand.relative(right, i).above(dy);
                if (frame) {
                    level.setBlockAndUpdate(pos, i == 0 && dy == 5
                            ? Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState()
                            : Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        }
        for (int i = -1; i <= 1; i++) {
            for (int dy = 1; dy <= 4; dy++) {
                level.setBlockAndUpdate(stand.relative(right, i).above(dy),
                        QixiaBlocks.GATE.get().defaultBlockState());
            }
        }
        for (int i = -3; i <= 3; i++) {
            BlockPos floor = stand.relative(right, i);
            level.setBlockAndUpdate(floor, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ 竹林门
}
