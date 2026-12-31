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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import javax.annotation.Nullable;

/**
 * 七侠酒坊（v11）：一口陶坛，底下能烧火。
 *
 * <p>手里有粮、曲、果子就往里丢，空手一按看坛子，开后盖才起酒。
 * 坛子不催人：封上就可以走，二十天后回来，酒在里头等着。
 */
public class QixiaBrewKeg extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    /**
     * 碰撞形状照模型一层层收：底裙、下腹、鼓出去的腰、收口、口沿。
     *
     * <p>不是一整个方块——玩家撞上去会被这五段挡住，俯身看是台阶状轮廓，
     * 跟铁砧那种"外形就是这个东西"的算法一样。模型包络是
     * x 0.48~15.52、y 0~11.72、z 1.71~14.29。
     */
    private static final VoxelShape[] SHAPES = QixiaShapes.fourWays(Shapes.or(
            Block.box(2.32D, 0.0D, 3.05D, 13.68D, 2.92D, 13.21D),
            Block.box(0.96D, 2.92D, 2.61D, 15.04D, 5.60D, 13.65D),
            Block.box(0.48D, 5.60D, 1.71D, 15.52D, 9.52D, 14.29D),
            Block.box(1.24D, 9.52D, 3.41D, 14.76D, 11.07D, 12.85D),
            Block.box(1.76D, 11.07D, 2.03D, 14.24D, 11.72D, 14.22D)));

    /** 六级酒缸共用同一套模型，形状也从这儿取。 */
    public static VoxelShape shapeFor(BlockState state) {
        return QixiaShapes.pick(SHAPES, state.getValue(FACING));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    public static final DeferredBlock<Block> KEG = GuomanRegistries.BLOCKS.register("qixia_brew_keg",
            () -> new QixiaBrewKeg(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .noOcclusion()
                    .strength(2.6F)
                    .sound(SoundType.WOOD)
                    .lightLevel(state -> 4)));

    public static final DeferredItem<Item> KEG_ITEM = GuomanRegistries.ITEMS.register("qixia_brew_keg",
            () -> new QixiaKegItem(KEG.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QixiaBrewBlockEntity>> BE =
            GuomanRegistries.BLOCK_ENTITIES.register("qixia_brew_keg",
                    () -> {
                        java.util.List<Block> blocks = new java.util.ArrayList<>();
                        blocks.add(KEG.get());
                        blocks.addAll(java.util.Arrays.asList(QixiaVatBlock.allBlocks()));
                        return BlockEntityType.Builder.of(QixiaBrewBlockEntity::new,
                                blocks.toArray(new Block[0])).build(null);
                    });

    public QixiaBrewKeg(Properties properties) {
        super(properties);
        QixiaVatTier.bind(this, QixiaVatTier.CLAY);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public static void init() {
        // 静态字段已在类加载时登记
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(QixiaBrewKeg::new);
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
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /**
     * 拆缸不许丢酒（v16.29.1）：掉落时从方块实体把"哪一味、多少 mB"写进缸本身。
     * 走掉落表这一条路，玩家拆、炸掉、活塞推，都还是那个装了酒的缸。
     */
    @Override
    public java.util.List<ItemStack> getDrops(BlockState state,
                                              net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        net.minecraft.world.level.block.entity.BlockEntity be =
                params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);
        if (be instanceof QixiaBrewBlockEntity keg) {
            return java.util.List.of(QixiaTankTag.of(KEG_ITEM.get(), keg.wineId(), keg.amount(),
                    keg.ageTicks(), keg.refined()));
        }
        return java.util.List.of(new ItemStack(KEG_ITEM.get()));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QixiaBrewBlockEntity(pos, state);
    }

    /** 只有服务端要走发酵：客户端那一份坛子不该自己数天数。 */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof QixiaBrewBlockEntity keg) {
                keg.tick();
            }
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof QixiaBrewBlockEntity keg)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return QixiaWineVessels.isVessel(stack)
                    ? ItemInteractionResult.SUCCESS
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (QixiaWineVessels.isVessel(stack)) {
            keg.useVessel(stack, player);
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            QixiaBrewMenu.open(serverPlayer, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
