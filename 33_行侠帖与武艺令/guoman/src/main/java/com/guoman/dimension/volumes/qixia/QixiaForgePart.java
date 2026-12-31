package com.guoman.dimension.volumes.qixia;

import com.mojang.serialization.MapCodec;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 铸剑台的占位格（v16.44）。
 *
 * <p>台子是 3 格宽、6 格高的单方块，模型只有主块那一格在渲染，可原版射线拾取是逐 BlockPos
 * 只问"这一格上那个方块的形状"——隔壁格伸过来的几何它不问。结果就是准心打在炉体、砧面、
 * 淬火槽这些外圈位置上会直接穿过去：挖不掉，右键也开不了锻造界面。
 *
 * <p>所以把其余 53 格铺成这种隐形占位格，各干三件事：
 * <ul>
 *   <li>形状：从主块形状里裁出自己那一格（{@link QixiaShapes#slice}），选中框和点击范围跟实物对齐；</li>
 *   <li>交互：右键转给主块，锤打、投料、开界面全都照旧；</li>
 *   <li>拆除：挖任意一格都挖掉整个台子，主块再把 53 格收干净。</li>
 * </ul>
 *
 * <p>按当前朝向选取本格内的实心部分，烟火和水面不挡路。
 */
public class QixiaForgePart extends Block {

    /** 水平九格：{@code h = 3 * (dz + 1) + (dx + 1)}，dx / dz 都取 -1..1。 */
    public static final IntegerProperty H = IntegerProperty.create("h", 0, 8);
    /** 竖直六层。 */
    public static final IntegerProperty V = IntegerProperty.create("v", 0, 5);
    /** 朝向：跟主块一致，整段模型跟着转。 */
    public static final DirectionProperty FACING = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;

    public static final MapCodec<QixiaForgePart> CODEC = simpleCodec(QixiaForgePart::new);

    public static final DeferredBlock<Block> PART = GuomanRegistries.BLOCKS.register("qixia_forge_part",
            () -> new QixiaForgePart(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .dynamicShape()
                    .noOcclusion()
                    .strength(4.5F, 3600000.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.ANVIL)));

    public static void init() {
        // 静态字段已在类加载时登记
    }

    public QixiaForgePart(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(H, 4).setValue(V, 0)
                .setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(H, V, FACING);
    }

    // ------------------------------------------------------------------ 坐标

    static BlockState stateFor(int dx, int dz, int v, net.minecraft.core.Direction facing) {
        return PART.get().defaultBlockState()
                .setValue(H, Math.max(0, Math.min(8, 3 * (dz + 1) + (dx + 1))))
                .setValue(V, Math.max(0, Math.min(5, v)))
                .setValue(FACING, facing);
    }

    static BlockPos corePos(BlockPos pos, BlockState state) {
        int h = state.getValue(H);
        int dx = h % 3 - 1;
        int dz = h / 3 - 1;
        return pos.offset(-dx, -state.getValue(V), -dz);
    }

    // ------------------------------------------------------------------ 形状

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ForgeCells.shape(state.getValue(FACING),state.getValue(H),state.getValue(V));
    }
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state,level,pos,context);
    }
    @Override
    public RenderShape getRenderShape(BlockState state) {
        // v16.50：整模按格切成 54 段，占位格从此自己画自己那一格
        //（原来主块一口气渲染 3×3×6，模型元素跑到 y=96 越界，MC 直接拒载）
        return RenderShape.MODEL;
    }

    // ------------------------------------------------------------------ 右键转给主块

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos core = corePos(pos, state);
        BlockState coreState = level.getBlockState(core);
        if (coreState.is(QixiaForgeBlock.FORGE.get())) {
            return ((QixiaForgeBlock) QixiaForgeBlock.FORGE.get()).handleUseOn(stack, coreState, level, core, player, hand, hit);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        BlockPos core = corePos(pos, state);
        BlockState coreState = level.getBlockState(core);
        if (coreState.is(QixiaForgeBlock.FORGE.get())) {
            return ((QixiaForgeBlock) QixiaForgeBlock.FORGE.get()).handleUse(coreState, level, core, player, hit);
        }
        return InteractionResult.PASS;
    }

    // ------------------------------------------------------------------ 拆除与存活

    /** 挖任意一格都算挖台子：先把主块拆了，主块再把 53 格收干净。 */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            BlockPos core = corePos(pos, state);
            if (level.getBlockState(core).is(QixiaForgeBlock.FORGE.get())) {
                level.destroyBlock(core, !player.isCreative() && player.hasCorrectToolForDrops(level.getBlockState(core)), player);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(corePos(pos, state)).is(QixiaForgeBlock.FORGE.get());
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   BlockPos neighborPos, boolean movedByPiston) {
        // 主块被 /setblock 抹掉或者被炸飞时，占位格不能单独留在世界里
        if (!level.isClientSide && !canSurvive(state, level, pos)) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public java.util.List<ItemStack> getDrops(BlockState state,
                                              net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return java.util.List.of();
    }
}