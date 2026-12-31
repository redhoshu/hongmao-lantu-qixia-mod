package com.guoman.dimension.volumes.qixia;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 七剑剑台（v16.1）。
 *
 * <p>OBJ 薄壳几何直接立在方块中央，剑身占满 0..16 的一格高。因为几何只有一层壳，
 * 属性里必须带 {@code noOcclusion()}：否则原版遮挡剔除会把相邻面剔掉，站台边能看见"缺一块"。
 *
 * <p>水平四向朝向，跟包里导出的 blockstate 四个 facing 变体一一对应；
 * 1.20.5 起方块要自带 codec，否则 datapack 序列化和调试指令会炸。
 */
public class QixiaSwordAltarBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<QixiaSwordAltarBlock> CODEC = simpleCodec(QixiaSwordAltarBlock::new);

    /**
     * 剑身碰撞（v16.44 修空气墙）。
     *
     * <p>七个台子的几何只是一把插在方块中央的剑：OBJ 量出来最宽那把也只占
     * {@code x 6.16..9.84}、{@code z 7.62..8.38}、{@code y 0..15.2}（单位 1/16 格），
     * 不发 {@code getShape} 就会退回整格 16×16×16——旁边全是看不见的墙，
     * 贴着台子走会被卡住。这里按剑身收进来，并且取"比最宽的剑再窄一点"，
     * 宁可碰撞小于模型也不让它比模型大。
     */
    private static final VoxelShape SHAFT = Block.box(6.5D, 0.0D, 7.3D, 9.5D, 15.2D, 8.7D);
    private static final VoxelShape[] SHAFTS = QixiaShapes.fourWays(SHAFT);

    public QixiaSwordAltarBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return QixiaShapes.pick(SHAFTS, state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return QixiaShapes.pick(SHAFTS, state.getValue(FACING));
    }
}
