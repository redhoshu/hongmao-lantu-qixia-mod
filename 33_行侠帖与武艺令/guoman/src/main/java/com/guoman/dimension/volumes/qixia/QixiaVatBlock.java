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
import net.neoforged.neoforge.registries.DeferredItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 六级酒缸（v16.30）：石、铜、铁、金、钻石、下界合金。
 *
 * <p>形制与老陶缸同一套模型，只换贴图。差别全在数据上：装多少、精酿要多久、精酿之后多给什么。
 * 方块实体仍是同一个 {@link QixiaBrewBlockEntity}，靠"是哪块缸"取级数——这样存档里
 * 缸换来换去不会多出一种方块实体。
 */
public class QixiaVatBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private static final Map<String, DeferredBlock<Block>> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<Item>> ITEMS = new LinkedHashMap<>();

    static {
        for (QixiaVatTier tier : QixiaVatTier.six()) {
            DeferredBlock<Block> block = GuomanRegistries.BLOCKS.register("qixia_vat_" + tier.id(),
                    () -> new QixiaVatBlock(tier, BlockBehaviour.Properties.of()
                            .mapColor(tier == QixiaVatTier.NETHERITE ? MapColor.COLOR_BLACK : MapColor.METAL)
                            .noOcclusion()
                            .strength(3.2F, 6.0F)
                            .sound(tier == QixiaVatTier.STONE ? SoundType.STONE : SoundType.METAL)
                            .lightLevel(state -> tier.grade() >= 4 ? 5 : 0)));
            BLOCKS.put(tier.id(), block);
            ITEMS.put(tier.id(), GuomanRegistries.ITEMS.register("qixia_vat_" + tier.id(),
                    () -> new QixiaKegItem(block.get(), new Item.Properties())));
        }
    }

    private final QixiaVatTier tier;

    public QixiaVatBlock(QixiaVatTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        QixiaVatTier.bind(this, tier);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public static void init() {
        // 静态块已在类加载时登记
    }

    /** 给方块实体类型登记用：六口缸一起报上去。 */
    public static Block[] allBlocks() {
        List<Block> list = new ArrayList<>();
        for (DeferredBlock<Block> block : BLOCKS.values()) {
            list.add(block.get());
        }
        return list.toArray(new Block[0]);
    }

    public static DeferredItem<Item> item(QixiaVatTier tier) {
        return ITEMS.get(tier.id());
    }

    /** 创造栏用：六口缸按石、铜、铁、金、钻石、下界合金的次序。 */
    public static java.util.Collection<DeferredItem<Item>> items() {
        return ITEMS.values();
    }

    public static DeferredBlock<Block> block(QixiaVatTier tier) {
        return BLOCKS.get(tier.id());
    }

    public QixiaVatTier tier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(properties -> new QixiaVatBlock(tier, properties));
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

    /** 六级缸与老陶缸同一套模型，碰撞形状也用同一套。 */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return QixiaBrewKeg.shapeFor(state);
    }

    /** 拆缸不许丢酒：账写在掉落物上。 */
    @Override
    public java.util.List<ItemStack> getDrops(BlockState state,
                                              net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        net.minecraft.world.level.block.entity.BlockEntity be =
                params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);
        if (be instanceof QixiaBrewBlockEntity keg) {
            return java.util.List.of(QixiaTankTag.of(ITEMS.get(tier.id()).get(), keg.wineId(),
                    keg.amount(), keg.ageTicks(), keg.refined()));
        }
        return java.util.List.of(new ItemStack(ITEMS.get(tier.id()).get()));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QixiaBrewBlockEntity(pos, state);
    }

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
        if (!QixiaWineVessels.isVessel(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            keg.useVessel(stack, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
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
