package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import com.mojang.serialization.MapCodec;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import javax.annotation.Nullable;

/**
 * 九窍金丹炉（v14.0）：摆在地上的炼丹炉，四品，越用越老、越老越深。
 *
 * <p>模型来自作者给的 {@code jiuqiao_jin_dan_lu.bbmodel}，40 个方块、64×64 贴图，原样转成方块模型。
 * 品级不改模型，只换贴图：赤铜（新打的）→ 斑铜（起锈）→ 青铜（铜绿）→ 玄铜（深墨绿），
 * 正好是铜在世上放久了的颜色次序，颜色越深品级越高。
 *
 * <p>为什么做成方块而不是实体：它要能放、能挖、能搬，还要进箱子；实体那套掉落、碰撞、区块加载
 * 全要自己兜，收益不抵复杂度。炉子里在炼什么、炼到几分、攒了几炉，都放在方块实体里存盘。
 */
public class QixiaAlchemyFurnace extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** 品级 1–4。 */
    public static final IntegerProperty GRADE = IntegerProperty.create("grade", 1, 4);
    /** 炉膛里有没有火。 */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** 炉身：底座 15 格宽，顶上两根柱子，碰撞按方块走，不让人卡进把手。 */
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    public static final DeferredBlock<Block> FURNACE = GuomanRegistries.BLOCKS.register("qixia_alchemy_furnace",
            () -> new QixiaAlchemyFurnace(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .noOcclusion()
                    .strength(3.5F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(LIT) ? 13 : 3)));

    public static final DeferredItem<Item> FURNACE_ITEM = GuomanRegistries.ITEMS.register("qixia_alchemy_furnace",
            () -> new BlockItem(FURNACE.get(), new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    /**
     * 炉身占位格（3×3×3 的其余 26 格）。
     *
     * <p>为什么非要这些隐形方块：模型放大到三格高以后，原版射线拾取（{@code BlockGetter.clip} →
     * {@code traverseBlocks}）是逐 BlockPos 只问"这一格上的方块形状"，不会去问隔壁格子伸过来的形状。
     * 只放一个方块、把 shape 写成 3×3×3，掰头两截根本点不到、也挖不到。所以把炉体铺成真正的多格结构：
     * 每格一个隐形方块，各自提供一个整格碰撞体，点哪一格都能转给中间的炉芯。
     *
     * <p>它们没有物品、渲染形状是 INVISIBLE，只会随炉芯生随炉芯灭。
     */
    public static final DeferredBlock<Block> PART = GuomanRegistries.BLOCKS.register("qixia_alchemy_furnace_part",
            () -> new Part(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .noOcclusion()
                    .strength(3.5F)
                    .sound(SoundType.METAL)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QixiaAlchemyFurnaceEntity>> BE =
            GuomanRegistries.BLOCK_ENTITIES.register("qixia_alchemy_furnace",
                    () -> BlockEntityType.Builder.of(QixiaAlchemyFurnaceEntity::new, FURNACE.get()).build(null));

    public QixiaAlchemyFurnace(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(GRADE, 1)
                .setValue(LIT, false));
    }

    public static void init() {
        // 静态字段已在类加载时登记
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(QixiaAlchemyFurnace::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, GRADE, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing=context.getHorizontalDirection().getOpposite();
        var plan=QixiaProjection.plan(QixiaProjection.Kind.ALCHEMY,context.getClickedPos(),facing);
        return QixiaProjection.inspect(context.getLevel(),plan).canBuild()
                ? defaultBlockState().setValue(FACING,facing) : null;
    }

    @Override
    public void setPlacedBy(Level level,BlockPos pos,BlockState state,
                            @Nullable net.minecraft.world.entity.LivingEntity placer,ItemStack stack){
        super.setPlacedBy(level,pos,state,placer,stack);
        if(!level.isClientSide)ensureParts(level,pos);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** 拆炉子只吐炉子本身；炉里存着的料与丹由方块实体在半路塞回来（见 BE#onRemoved）。 */
    @Override
    public java.util.List<ItemStack> getDrops(BlockState state,
                                              net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return java.util.List.of(new ItemStack(FURNACE_ITEM.get()));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QixiaAlchemyFurnaceEntity(pos, state);
    }

    /** 拆炉子前把炉里的料与丹吐回世界（不然它们随方块一起没了）。 */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof QixiaAlchemyFurnaceEntity furnace) {
                // 用这条链上的 level/pos，别让方块实体自己去猜：拆的时候它可能已经摘出区块了
                furnace.dropContents(level, pos);
            }
            // 炉芯一走，另外 26 个占位格也要跟着收干净，不能在地上留一圈摸不着、看不见的实心方块
            removeParts(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof QixiaAlchemyFurnaceEntity furnace) {
                furnace.tick();
            }
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof QixiaAlchemyFurnaceEntity furnace)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        return furnace.put(stack, player)
                ? ItemInteractionResult.SUCCESS
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        // v16.10 起空手右键是开界面（熔炉式槽位），不再往聊天栏刷炉况
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            QixiaDanMenu.open(serverPlayer, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ------------------------------------------------------------------ 3×3×3 炉体

    /** 炉芯相对于自己的占地：横竖各 ±1 格，往上三格（模型按 3 倍放大后正好占满 3×3×3）。 */
    public static final int RADIUS = 1;
    public static final int HEIGHT = 3;

    /** 把炉芯周围缺的占位格补上；已经有东西的格（墙、箱子、别的炉子）不硬塞。 */
    public static void ensureParts(Level level, BlockPos corePos) {
        var state=level.getBlockState(corePos);
        if(!state.is(FURNACE.get()))return;
        var plan=QixiaProjection.plan(QixiaProjection.Kind.ALCHEMY,corePos,state.getValue(FACING));
        QixiaProjection.fillParts(level,plan);
    }

    /** 把炉芯周围的占位格全部收掉（拆炉、炉芯被爆掉时用）。 */
    public static void removeParts(Level level, BlockPos corePos) {
        for (int dy = 0; dy < HEIGHT; dy++) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos p = corePos.offset(dx, dy, dz);
                    if (level.getBlockState(p).is(PART.get())) {
                        level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    /** 拆整座炉子：先吐炉里的料与丹，再收炉芯（掉落炉具），最后把占位格清干净。 */
    public static void dismantle(Level level, BlockPos anyPos, @Nullable Player player) {
        BlockPos core = level.getBlockState(anyPos).is(FURNACE.get()) ? anyPos : findCore(level, anyPos);
        if (core == null) {
            core = anyPos;
        }
        if (level.getBlockState(core).is(FURNACE.get())) {
            // 先把炉膛里的东西吐出来，再拆方块：拆到 onRemove 那一步时方块实体多半已经从区块里摘掉了，
            // 再去找它只会拿到 null，那一炉的料就静默没了
            if (level.getBlockEntity(core) instanceof QixiaAlchemyFurnaceEntity furnace) {
                furnace.dropContents(level, core);
            }
            level.destroyBlock(core, true, player);
        }
        removeParts(level, core);
    }

    /** 从任意一个占位格倒推炉芯在哪一格。 */
    @Nullable
    public static BlockPos findCore(BlockGetter level, BlockPos partPos) {
        for (int dy = 1-HEIGHT; dy <= 0; dy++) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    BlockPos p = partPos.offset(dx, dy, dz);
                    if (level.getBlockState(p).is(FURNACE.get())) {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    /** 数一个炉子眼下占了几个格（自检用）。 */
    public static int countParts(BlockGetter level, BlockPos corePos) {
        int n = 0;
        for (int dy = 0; dy < HEIGHT; dy++) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    if (level.getBlockState(corePos.offset(dx, dy, dz)).is(PART.get())) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    /**
     * 炉体占位格：看不见、不掉东西、点一下就转给炉芯。
     *
     * <p>它的全部意义只有两个：给玩家一个能站住、能点中的实体体积，以及把"挖这一格"
     * 变成"拆整座炉子"。
     */
    public static class Part extends Block {

        public Part(Properties properties) {
            super(properties);
        }

        @Override
        public RenderShape getRenderShape(BlockState state) {
            return RenderShape.INVISIBLE;
        }

        /** 占位格不掉东西，整座炉子只在炉芯那里掉一次。 */
        @Override
        public java.util.List<ItemStack> getDrops(BlockState state,
                                                  net.minecraft.world.level.storage.loot.LootParams.Builder params) {
            return java.util.List.of();
        }

        /** 挖掉任何一格 = 拆掉整座炉子：先收炉芯（掉落炉具、吐出炉里的料与丹），再清剩下的格子。 */
        @Override
        public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            if (!level.isClientSide) {
                dismantle(level, pos, player);
            }
            return super.playerWillDestroy(level, pos, state, player);
        }

        /** 往炉身里塞料：转给炉芯那格去处理。 */
        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hit) {
            BlockPos core = findCore(level, pos);
            if (core == null || !(level.getBlockEntity(core) instanceof QixiaAlchemyFurnaceEntity furnace)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (level.isClientSide) {
                return ItemInteractionResult.SUCCESS;
            }
            return furnace.put(stack, player)
                    ? ItemInteractionResult.SUCCESS
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        /** 空手右键炉身：开界面，同样走炉芯。 */
        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                                   BlockHitResult hit) {
            if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                BlockPos core = findCore(level, pos);
                if (core != null) {
                    QixiaDanMenu.open(serverPlayer, core);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
