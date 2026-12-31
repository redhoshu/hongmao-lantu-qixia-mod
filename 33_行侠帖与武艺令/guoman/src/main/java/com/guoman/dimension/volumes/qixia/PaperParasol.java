package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class PaperParasol extends Block {
    private static final IntegerProperty SILK=IntegerProperty.create("silk",0,4);
    private static final DeferredBlock<PaperParasol> CANOPY =
        GuomanRegistries.BLOCKS.register("qixia_paper_canopy",PaperParasol::new);
    // The flat central cap is exactly one block above the supporting pole.
    private static final VoxelShape SHAPE=Shapes.or(
        box(-14,2,-3,30,5,19),box(-3,2,-14,19,5,30),box(-9,2,-9,25,6,25),
        box(-5,5,-5,21,10,21),box(0,9,0,16,16,16));
    private PaperParasol() {
        super(Properties.of().noOcclusion().strength(.5f).sound(SoundType.BAMBOO_WOOD));
        registerDefaultState(stateDefinition.any().setValue(SILK,0));
    }
    public static void init() {}
    public static BlockState silk(int color){return CANOPY.get().defaultBlockState().setValue(SILK,color);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(SILK);}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return SHAPE;}
}
