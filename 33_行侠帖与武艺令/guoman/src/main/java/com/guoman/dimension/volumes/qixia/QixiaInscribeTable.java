package com.guoman.dimension.volumes.qixia;

import com.mojang.serialization.MapCodec;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 铭剑台（v16.41.1）：一座<b>二格宽、三格高</b>的赤金巨砧，砧面与铭带是冰银。
 *
 * <p>为什么要拆成六个方块：Minecraft 的方块体积只有 16×16×16，
 * 一座 32×48 的砧子放不进一格。硬把模型撑到方块外，相邻面会被剔除、光照也会错，
 * 所以这里按「2 格宽 × 3 格高」切成六份，每份各自一套 0..16 的模型与碰撞箱。
 *
 * <p>六份用一个方块 ID 的 {@code part} 属性区分：{@code part=0} 是主块（带方块实体、能交互、掉落物品），
 * 1..5 是肩、腰、顶五块（无实体、右键转发给主块、破坏时整座一起消失）。
 * 用一个 ID 而不是两个，是为了让老存档里那台单块铭剑台（没有 {@code part}，默认 0）还能照常打开——
 * 玩家把它拆掉重放，就会长出完整的巨砧。
 *
 * <p>碰撞箱不approximate：每一份的形状直接从该份的模型元素裁出来，再按朝向旋转，
 * 所以砧腰凹进去的地方、砧角包出来的地方，手感和眼睛看到的是同一件事。
 */
public class QixiaInscribeTable extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    /** 0 主块（左下），1 右，2 上，3 右上，4 顶，5 顶右。 */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);

    public static final int PARTS = 6;
    public static final int WIDTH = 2;
    public static final int HEIGHT = 3;

    public static final DeferredBlock<Block> TABLE = GuomanRegistries.BLOCKS.register("qixia_inscribe_table",
            () -> new QixiaInscribeTable(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .noOcclusion()
                    .strength(4.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 4)));

    public static final DeferredItem<Item> TABLE_ITEM = GuomanRegistries.ITEMS.register("qixia_inscribe_table",
            () -> new BlockItem(TABLE.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QixiaInscribeTableBlockEntity>> BE =
            GuomanRegistries.BLOCK_ENTITIES.register("qixia_inscribe_table",
                    () -> BlockEntityType.Builder.of(QixiaInscribeTableBlockEntity::new, TABLE.get()).build(null));

    public QixiaInscribeTable(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    public static void init() {
        // 静态字段已在类加载时登记
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(QixiaInscribeTable::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    // ------------------------------------------------------------------ 结构几何

    /**
     * 宽度方向：模型在 {@code facing=north} 时沿 +X 铺开，blockstate 每转 90° 跟着转，
     * 所以第二格永远落在 {@link Direction#getClockWise()} 那一侧。
     */
    public static Direction widthAxis(Direction facing) {
        return facing.getClockWise();
    }

    /** 六格里第 part 格相对主块的偏移。 */
    public static BlockPos offsetOf(BlockPos origin, Direction facing, int part) {
        return origin.relative(widthAxis(facing), part % WIDTH).above(part / WIDTH);
    }

    /** 从任意一格反推主块（左下）的位置。 */
    public static BlockPos originOf(BlockPos pos, BlockState state) {
        int part = state.getValue(PART);
        return pos.relative(widthAxis(state.getValue(FACING)), -(part % WIDTH)).below(part / WIDTH);
    }

    // ------------------------------------------------------------------ 碰撞箱

    /** 六份的模型元素，单位是 1/16 格；与 JSON 模型逐条对应，改模型必须同步改这里。 */
    private static final double[][][] BOXES = {
        // part0 左下 (x 0..16, y 0..16)
        { {1, 2, 2, 16, 8, 14}, {3, 9, 2, 16, 12, 14}, {6, 12, 1, 16, 16, 15} },
        // part1 右下 (x 16..32, y 0..16)
        { {0, 2, 2, 15, 8, 14}, {0, 9, 2, 13, 12, 14}, {0, 12, 1, 10, 16, 15} },
        // part2 左中 (x 0..16, y 16..32)
        { {6, 0, 1, 16, 13, 15}, {2, 14, 1, 16, 16, 15} },
        // part3 右中 (x 16..32, y 16..32)
        { {0, 0, 1, 10, 13, 15}, {0, 14, 1, 14, 16, 15} },
        // part4 左上 (x 0..16, y 32..48)
        { {2, 0, 1, 16, 8, 15}, {3, 8, 2, 16, 11, 14}, {5, 14, 4, 16, 15, 12} },
        // part5 右上 (x 16..32, y 32..48)
        { {0, 0, 1, 14, 8, 15}, {0, 8, 2, 13, 11, 14}, {0, 14, 4, 11, 15, 12} },
    };

    private static final Map<String, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    private static VoxelShape shapeOf(Direction facing, int part) {
        int p = Math.max(0, Math.min(PARTS - 1, part));
        return SHAPES.computeIfAbsent(facing.getSerializedName() + "#" + p, key -> buildShape(facing, p));
    }

    /** 把这一份的元素按朝向转一遍再拼起来：不管朝哪儿，手感都贴着砧子。 */
    private static VoxelShape buildShape(Direction facing, int part) {
        int yaw = switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        VoxelShape shape = Shapes.empty();
        for (double[] b : BOXES[part]) {
            double x1 = b[0], y1 = b[1], z1 = b[2], x2 = b[3], y2 = b[4], z2 = b[5];
            double nx1, nz1, nx2, nz2;
            switch (yaw) {
                case 90 -> {
                    nx1 = 16 - z2;
                    nz1 = x1;
                    nx2 = 16 - z1;
                    nz2 = x2;
                }
                case 180 -> {
                    nx1 = 16 - x2;
                    nz1 = 16 - z2;
                    nx2 = 16 - x1;
                    nz2 = 16 - z1;
                }
                case 270 -> {
                    nx1 = z1;
                    nz1 = 16 - x2;
                    nx2 = z2;
                    nz2 = 16 - x1;
                }
                default -> {
                    nx1 = x1;
                    nz1 = z1;
                    nx2 = x2;
                    nz2 = z2;
                }
            }
            shape = Shapes.or(shape, Block.box(nx1, y1, nz1, nx2, y2, nz2));
        }
        return shape;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeOf(state.getValue(FACING), state.getValue(PART));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return shapeOf(state.getValue(FACING), state.getValue(PART));
    }

    // ------------------------------------------------------------------ 放置与拆除

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction facing = context.getHorizontalDirection().getOpposite();
        var plan=QixiaProjection.plan(QixiaProjection.Kind.INSCRIBE,pos,facing);
        if(!QixiaProjection.inspect(level,plan).canBuild())return null;
        return defaultBlockState().setValue(FACING, facing).setValue(PART, 0);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if(!level.isClientSide)ensureParts(level,pos,state.getValue(FACING));
    }

    /**
     * 挖掉任意一份，整座跟着散。
     *
     * <p>只在这里处理而不放 {@code onRemove}：拆的时候要把"主块掉落一次、其余静默移除"做干净，
     * 放进 {@code onRemove} 会跟连锁移除打架，变成无限递归。
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            dismantle(level, pos, state, player.isCreative());
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    private static void dismantle(Level level, BlockPos pos, BlockState state, boolean creative) {
        Direction facing = state.getValue(FACING);
        BlockPos origin = originOf(pos, state);
        BlockState head = level.getBlockState(origin);
        boolean hasHead = head.getBlock() == TABLE.get() && head.getValue(PART) == 0
                && head.getValue(FACING) == facing;
        if (!hasHead) {
            // 主块已经不在了（老存档、被别的方式拆过）：只把自己清掉
            level.removeBlock(pos, false);
            return;
        }
        boolean dropped = false;
        for (int part = 0; part < PARTS; part++) {
            BlockPos p = offsetOf(origin, facing, part);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() != TABLE.get() || s.getValue(FACING) != facing || s.getValue(PART) != part) {
                continue;
            }
            if (part == 0 && !dropped && !creative) {
                Block.popResource(level, p, new ItemStack(TABLE_ITEM.get()));
                dropped = true;
            }
            level.removeBlock(p, false);
        }
    }

    /**
     * 老存档自愈：v16.41.1 之前那台只有一个方块，缺五份。
     * 第一次打开时若周围空得下，就把另外五份补上，不用玩家拆了重放。
     */
    public static void ensureParts(Level level, BlockPos origin, Direction facing) {
        var core=level.getBlockState(origin);
        if(!core.is(TABLE.get()) || core.getValue(PART)!=0 || core.getValue(FACING)!=facing)return;
        QixiaProjection.fillParts(level,QixiaProjection.plan(QixiaProjection.Kind.INSCRIBE,origin,facing));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** 只有主块给物品；其余五份拆下来什么也不掉（整座已经在 {@link #dismantle} 里结过账）。 */
    @Override
    public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return state.getValue(PART) == 0 ? List.of(new ItemStack(TABLE_ITEM.get())) : List.of();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new QixiaInscribeTableBlockEntity(pos, state) : null;
    }

    // ------------------------------------------------------------------ 交互

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos origin = originOf(pos, state);
        if (!(level.getBlockEntity(origin) instanceof QixiaInscribeTableBlockEntity table)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            ensureParts(level, origin, state.getValue(FACING));
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (QixiaPills.ZHENQI_DAN.get() == stack.getItem()) {
            table.chargeByPill(stack, player);
            return ItemInteractionResult.SUCCESS;
        }
        if (QixiaInscribes.stoneOf(stack) != null) {
            table.putStone(stack, player);
            return ItemInteractionResult.SUCCESS;
        }
        if (QixiaForgedSword.isForged(stack)) {
            table.putSword(stack, player);
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        BlockPos origin = originOf(pos, state);
        if (!level.isClientSide) {
            ensureParts(level, origin, state.getValue(FACING));
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                // 潜行空手 = 灌内力，不开口子；站着空手才是开台
                if (player.isShiftKeyDown()) {
                    if (level.getBlockEntity(origin) instanceof QixiaInscribeTableBlockEntity table) {
                        table.chargeByNeili(serverPlayer);
                    }
                } else {
                    QixiaInscribeMenu.open(serverPlayer, origin);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** 砧子里不能塞方块，省得有人把整座结构顶坏。 */
    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return false;
    }
}