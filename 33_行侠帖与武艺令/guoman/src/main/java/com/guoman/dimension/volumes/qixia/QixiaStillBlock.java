package com.guoman.dimension.volumes.qixia;

import com.mojang.serialization.MapCodec;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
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
 * 出液口（v16.29）：蒸馏塔唯一自己的一块砖。
 *
 * <p>它不单独存在——放下来只是"这一个铜嘴"，塔身要用泥砖和高炉按图摆。
 * 塔成形、灶上有火，它才滴酒；塔不成形，右键会说出缺哪一样。
 *
 * <p>正面朝外：那一面就是酒淌出去的方向，前面摆酒缸接。
 */
public class QixiaStillBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public static final DeferredBlock<Block> STILL = GuomanRegistries.BLOCKS.register("qixia_still",
            () -> new QixiaStillBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(3.2F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .lightLevel(state -> 2)));

    public static final DeferredItem<Item> STILL_ITEM = GuomanRegistries.ITEMS.register("qixia_still",
            () -> new QixiaStillItem(STILL.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QixiaStillBlockEntity>> BE =
            GuomanRegistries.BLOCK_ENTITIES.register("qixia_still",
                    () -> BlockEntityType.Builder.of(QixiaStillBlockEntity::new, STILL.get()).build(null));

    public QixiaStillBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public static void init() {
        // 静态字段已在类加载时登记
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(QixiaStillBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** 出液口是个缩一圈的铜件，嘴朝 FACING。 */
    private static final VoxelShape[] SHAPES =
            QixiaShapes.fourWays(Block.box(1.0D, 0.0D, 0.0D, 15.0D, 15.0D, 15.0D));

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return QixiaShapes.pick(SHAPES, state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // 正面朝外：玩家放下时，嘴对着自己
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /**
     * 拆塔不许丢酒（v16.29.1）：塔肚里的酒与走到哪一步都写进掉落的出液口。
     * 料是实物，由方块实体照常掉出来；已经蒸出来的那点液体跟着方块走。
     */
    @Override
    public java.util.List<ItemStack> getDrops(BlockState state,
                                              net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        net.minecraft.world.level.block.entity.BlockEntity be =
                params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);
        if (be instanceof QixiaStillBlockEntity still) {
            ItemStack saved = QixiaTankTag.withStill(QixiaTankTag.of(STILL_ITEM.get(), "", 0),
                    still.outWineId(), still.outTank().getFluidAmount(), still.stage(), still.left());
            return java.util.List.of(saved);
        }
        return java.util.List.of(new ItemStack(STILL_ITEM.get()));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QixiaStillBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof QixiaStillBlockEntity still) {
                still.tick();
            }
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof QixiaStillBlockEntity still)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (QixiaStillBlockEntity.isHeat(stack)) {
            if(!level.isClientSide)still.stoke(stack,player);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (QixiaWineVessels.isEmptyVessel(stack) || stack.getItem() instanceof QixiaWineVessels.Gourd) {
            if (!level.isClientSide) {
                still.useVessel(stack, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (QixiaWines.isGrain(stack) || stack.is(QixiaWines.QU.get()) || QixiaWines.isFlavor(stack)) {
            if (!level.isClientSide) {
                still.put(stack, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        // 潜行右键已放好的塔：把结构投影摊出来（v16.32）。两端都拦，别顺手把界面开了。
        if (player.isShiftKeyDown()) {
            if (level.isClientSide) {
                com.guoman.dimension.client.qixia.still.QixiaStillClientBridge.show(
                        pos, state.getValue(FACING));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            if (!(level.getBlockEntity(pos) instanceof QixiaStillBlockEntity still)) {
                return InteractionResult.PASS;
            }
            String fault = still.fault();
            if (!fault.isEmpty()) {
                QixiaNotice.push(serverPlayer,
                        net.minecraft.network.chat.Component.literal(fault)
                                .withStyle(net.minecraft.ChatFormatting.RED));
                return InteractionResult.SUCCESS;
            }
            QixiaStillMenu.open(serverPlayer, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
