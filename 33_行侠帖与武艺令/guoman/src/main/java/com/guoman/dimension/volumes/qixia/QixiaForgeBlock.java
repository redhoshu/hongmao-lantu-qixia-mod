package com.guoman.dimension.volumes.qixia;

import com.mojang.serialization.MapCodec;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import javax.annotation.Nullable;

/**
 * 七侠锻造台（v10.3）。
 *
 * <p>一个方块干三件事：投料、锤打、合剑。全程右键，不弹任何界面——
 * 状态靠聊天栏一行字报告，符合这个整合包"实物交互、不做 Screen"的一贯做法。
 *
 * <p>操作顺序（每一行都是"手持某物右键这台子"）：
 * <ol>
 *   <li>投料：手持材料右键，一次一份；投几份决定打什么——1 份剑柄（或丝料=剑穗）、2 份剑格、3 份剑身；</li>
 *   <li>锤打：手持锻造锤右键，三锤成件，部件直接进背包；</li>
 *   <li>装配：手持部件右键，按剑身/剑格/剑柄/剑穗各归其位，四件齐了再举锤，成剑。</li>
 * </ol>
 */
public class QixiaForgeBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public static final DeferredBlock<Block> FORGE = GuomanRegistries.BLOCKS.register("qixia_forge",
            () -> new QixiaForgeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .strength(4.5F)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 7)
                    .sound(SoundType.ANVIL)));

    public static final DeferredItem<Item> FORGE_ITEM = GuomanRegistries.ITEMS.register("qixia_forge",
            () -> new BlockItem(FORGE.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QixiaForgeBlockEntity>> BE =
            GuomanRegistries.BLOCK_ENTITIES.register("qixia_forge",
                    () -> BlockEntityType.Builder.of(QixiaForgeBlockEntity::new, FORGE.get()).build(null));

    public QixiaForgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** 触发静态登记（mod 构造期由 QixiaVolume 调用）。 */
    public static void init() {
        // 静态字段已在类加载时登记；占位格要跟着一起登记，否则 blockstate 找不到方块
        QixiaForgePart.init();
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(QixiaForgeBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /**
     * 台子做成 3x3 格宽、6 格高（模型坐标系 -16..32 / 0..96），碰撞箱按实物外形
     * 拆成五块拼，不多占一点空处：
     * 石座整层、炉体连檐、烟囱、铁砧（含砧面钢板）、淬火槽。
     */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ForgeCells.shape(state.getValue(FACING),4,0);
    }
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state,level,pos,context);
    }
    public static final int SPAN = 1;
    public static final int HEIGHT = 6;

    /** 主块所在的那格（相对偏移 0,0,0）不铺占位格。 */
    private static boolean isCoreCell(int dx, int dz, int v) {
        return dx == 0 && dz == 0 && v == 0;
    }

    /**
     * 铺占位格。
     *
     * <p>为什么非要铺：原版射线拾取（{@code BlockGetter.clip} → {@code traverseBlocks}）是逐 BlockPos
     * 只问"这一格上那个方块的形状"，隔壁格伸过来的几何它不问。3×3×6 只挂一个方块的话，
     * 准心打在炉体、砧面那些外圈格上会直接穿过去——挖不掉、右键也开不了界面。
     *
     * <p>按同一份分块几何获取形状，
     * 碰撞与选中框都跟实物对齐，不会多出看不见的墙。
     */
    static void placeParts(Level level, BlockPos origin, Direction facing) {
        QixiaProjection.fillParts(level,QixiaProjection.plan(QixiaProjection.Kind.FORGE,origin,facing));
    }

    /** 主块没了，占位格一个不留。 */
    static void removeParts(Level level, BlockPos origin) {
        for (int v = 0; v < HEIGHT; v++) {
            for (int dz = -SPAN; dz <= SPAN; dz++) {
                for (int dx = -SPAN; dx <= SPAN; dx++) {
                    if (isCoreCell(dx, dz, v)) {
                        continue;
                    }
                    BlockPos p = origin.offset(dx, v, dz);
                    if (level.getBlockState(p).is(QixiaForgePart.PART.get()) && QixiaForgePart.corePos(p,level.getBlockState(p)).equals(origin)) {
                        level.removeBlock(p, false);
                    }
                }
            }
        }
    }

    /** Only the rotated cells occupied by the model need to be clear. */
    static boolean roomFor(Level level, BlockPos origin, Direction facing) {
        return QixiaProjection.inspect(level,QixiaProjection.plan(QixiaProjection.Kind.FORGE,origin,facing)).canBuild();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos origin = context.getClickedPos();
        if (!roomFor(context.getLevel(), origin,context.getHorizontalDirection().getOpposite())) {
            // 上方 6 格、左右各一格都得空着，放不下就不放，免得把别人的房子戳穿
            return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            placeParts(level, pos, state.getValue(FACING));
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            removeParts(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QixiaForgeBlockEntity(pos, state);
    }

    /** 只挂客户端 tick：炉火粒子全在客户端发，服务端零开销。 */
    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide) {
            return null;
        }
        return (net.minecraft.world.level.block.entity.BlockEntityTicker<T>)
                (net.minecraft.world.level.block.entity.BlockEntityTicker<QixiaForgeBlockEntity>)
                        (lvl, p, st, be) -> QixiaForgeBlockEntity.clientTick(lvl, p, st, be);
    }

    /** 给占位格转调用（protected 跨包不可直呼）。 */
    public ItemInteractionResult handleUseOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
        return useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** 同上，空手右键。 */
    public InteractionResult handleUse(BlockState state, Level level, BlockPos pos, Player player,
                                       BlockHitResult hit) {
        return useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof QixiaForgeBlockEntity forge)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // 结构里摆出来的台子不会走 setPlacedBy，交互时顺手补一遍占位格（幂等，几乎零开销）
        if (!level.isClientSide) {
            placeParts(level, pos, state.getValue(FACING));
        }
        // 空手必须交回给 useWithoutItem：原版对空手也会先问一次 useItemOn，
        // 这里要是顺手回一个 SUCCESS，界面就永远开不出来（v16.14 修的就是这个——
        // v10.4 起"空手右键开界面"其实一次都没生效过，玩家看到的只有四行状态字）。
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (stack.getItem() == QixiaForgeParts.hammer().get()) {
            // Charge only a completed operation. Empty furnaces and failed identity checks cost nothing.
            boolean worked;
            if (forge.canAssemble()) {
                forge.assemble(player);
                worked = !forge.canAssemble();
            } else {
                int before = forge.hits();
                forge.hammer(player);
                worked = before != forge.hits();
            }
            if (worked) stack.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
            return ItemInteractionResult.SUCCESS;
        }
        if (QixiaForgeParts.isPart(stack)) {
            forge.insertPart(stack, player);
            return ItemInteractionResult.SUCCESS;
        }
        if (QixiaForgeMaterial.of(stack) != null) {
            forge.insertMaterial(stack, player);
            return ItemInteractionResult.SUCCESS;
        }
        // 手里拿的是跟锻造八竿子打不着的东西：也开界面（炉中 / 台上 / 还缺哪件，面板里本来就写着），
        // 不再往屏幕上刷那四行字。
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            QixiaForgeMenu.open(serverPlayer, pos);
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        // 空手右键：开界面（v10.4）。手里有料/件/锤时仍走快捷，老玩家不必改习惯。
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            placeParts(level, pos, state.getValue(FACING));
            QixiaForgeMenu.open(serverPlayer, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
