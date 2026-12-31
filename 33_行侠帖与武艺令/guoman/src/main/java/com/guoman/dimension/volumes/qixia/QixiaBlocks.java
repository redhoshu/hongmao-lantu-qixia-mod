package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.Echoes;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 卷二方块（方案 3 / 4.2 的三个入口 + 两座门 + 擂台）。
 *
 * <p>职责分离是这一卷最关键的取舍，写在这里以免后面改乱：
 * <ul>
 *   <li>{@link #PORTAL} 竹林门：主世界唯一稳定入口，站 1.5 秒即进；</li>
 *   <li>{@link #RIFT} 临时裂缝：只由同心镜在玩家身前撑开，20 秒自灭，主世界不再随机刷；</li>
 *   <li>{@link #GATE} 玉蟾宫山门：次元内进度门，七枚心印才开，开了直送血月台；</li>
 *   <li>{@link #ALTAR} 接引台：没身份时开轮盘，有身份时给进度摘要；</li>
 *   <li>{@link #ARENA_CORE} 擂台基石：召猪无戒单挑，胜利给称号。</li>
 * </ul>
 */
public final class QixiaBlocks {

    public static final DeferredBlock<Block> PORTAL = GuomanRegistries.BLOCKS.register("qixia_portal",
            () -> new QixiaPortalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .noCollission()
                    .noOcclusion()
                    .strength(-1.0F)
                    .lightLevel(state -> 11)
                    .sound(SoundType.GLASS)));

    public static final DeferredBlock<Block> RIFT = GuomanRegistries.BLOCKS.register("qixia_rift",
            () -> new QixiaRiftBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_MAGENTA)
                    .noCollission()
                    .strength(-1.0F)
                    .lightLevel(state -> 9)
                    .sound(SoundType.GLASS)));

    public static final DeferredBlock<Block> ALTAR = GuomanRegistries.BLOCKS.register("qixia_altar",
            () -> new QixiaAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .noOcclusion()
                    .strength(6.0F)
                    .lightLevel(state -> 10)
                    .sound(SoundType.STONE)));

    public static final DeferredBlock<Block> GATE = GuomanRegistries.BLOCKS.register("qixia_gate",
            () -> new QixiaGateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(-1.0F)
                    .lightLevel(state -> 8)
                    .sound(SoundType.STONE)));

    public static final DeferredBlock<Block> ARENA_CORE = GuomanRegistries.BLOCKS.register("qixia_arena_core",
            () -> new QixiaArenaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(8.0F)
                    .lightLevel(state -> 6)
                    .sound(SoundType.STONE)));

    public static final DeferredItem<net.minecraft.world.item.Item> ALTAR_ITEM =
            GuomanRegistries.ITEMS.register("qixia_altar",
                    () -> new net.minecraft.world.item.BlockItem(ALTAR.get(),
                            new net.minecraft.world.item.Item.Properties()));

    public static final DeferredItem<net.minecraft.world.item.Item> ARENA_ITEM =
            GuomanRegistries.ITEMS.register("qixia_arena_core",
                    () -> new net.minecraft.world.item.BlockItem(ARENA_CORE.get(),
                            new net.minecraft.world.item.Item.Properties()));

    private QixiaBlocks() {
    }

    public static void init() {
        // 触发静态登记
    }

    // ------------------------------------------------------------------ 竹林门

    /** 次元门：主世界踩门进、次元里踩门出；30 tick 蓄力 + 80 tick 冷却。
     *  外观是下界门那种整面薄片（模型只留一层半透明门面片），朝向由 FACING 决定，
     *  贴着墙放才能看出来是一扇门而不是一块砖。 */
    public static class QixiaPortalBlock extends HorizontalDirectionalBlock {

        private static final int CHARGE_TICKS = 30;
        private static final String TICKS_KEY = "qixia:portal_ticks";
        private static final String CONTACT = "qixia:portal_touch";
        private static final String LOCK = "qixia:portal_arrival";
        private static final String REENTER = "qixia:portal_clear_after";

        static void arrived(ServerPlayer player) {
            var data=player.getPersistentData();
            long now=player.level().getGameTime();
            data.putLong(CONTACT,now);
            data.putBoolean(LOCK,true);
            data.putLong(REENTER,now+80);
            data.putInt(TICKS_KEY,0);
        }

        public QixiaPortalBlock(Properties properties) {
            super(properties);
            registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return simpleCodec(QixiaPortalBlock::new);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            // 门面朝玩家：薄片法线对着放下它的那个人
            return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            portalCheck(level, entity);
        }

        /** 进门逻辑抽出来，裂缝也要用同一套，但它不带 FACING 省得状态对不上。 */
        public static void portalCheck(Level level, Entity entity) {
            if (level.isClientSide() || !(entity instanceof ServerPlayer player)) {
                return;
            }
            CompoundTag data = player.getPersistentData();
            long now=level.getGameTime(),last=data.getLong(CONTACT);
            // Feet, torso and adjacent gate blocks can all fire in the same tick.
            if(data.contains(CONTACT)&&last==now)return;
            boolean continuous=last==now-1;
            data.putLong(CONTACT,now);
            if(!continuous)data.remove(LOCK);
            if(now<data.getLong(REENTER)||data.getBoolean(LOCK)){
                data.putInt(TICKS_KEY,0);
                return;
            }
            int ticks=continuous?data.getInt(TICKS_KEY)+1:1;
            if (ticks < CHARGE_TICKS) {
                data.putInt(TICKS_KEY, ticks);
                return;
            }
            data.putInt(TICKS_KEY, 0);
            if (QixiaDimension.inDimension(player)) {
                QixiaDimension.leave(player);
            } else {
                QixiaDimension.enter(player);
            }
        }
    }

    // ------------------------------------------------------------------ 临时裂缝

    /** 临时裂缝：进门逻辑同竹林门，20 秒后自灭。
     *  不带 FACING：它由同心镜就地撑开，没有"贴墙朝向"这回事。
     *  v16.7 起主世界不再随机生成这种裂缝，它只作为玩家自己开的门存在。 */
    public static class QixiaRiftBlock extends Block {

        public static final int LIFETIME_TICKS = 400;

        public QixiaRiftBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            QixiaPortalBlock.portalCheck(level, entity);
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                               boolean movedByPiston) {
            super.onPlace(state, level, pos, oldState, movedByPiston);
            if (!level.isClientSide()) {
                level.scheduleTick(pos, this, LIFETIME_TICKS);
            }
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
            if (level.getBlockState(pos).getBlock() instanceof QixiaRiftBlock) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    // ------------------------------------------------------------------ 接引台

    public static class QixiaAltarBlock extends Block {

        /** 台面比一格矮一截：撞到的是台阶本身，不是整个方块。 */
        private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 13.5D, 16.0D);

        public QixiaAltarBlock(Properties properties) {
            super(properties);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }
            QixiaIdentity identity = QixiaPlayerData.identity(serverPlayer);
            if (identity == null) {
                QixiaWheelItem.QixiaWheel.open(serverPlayer);
                return InteractionResult.CONSUME;
            }
            // v10.4：四行聊天栏改成一块碑面板——站在台前能一次看全，不用翻记录
            QixiaAltarMenu.open(serverPlayer);
            return InteractionResult.CONSUME;
        }
    }

    // ------------------------------------------------------------------ 玉蟾宫山门

    /** 山门：七枚心印开启，直送血月台并召黑心虎（方案 4.2 的"进度门"）。 */
    public static class QixiaGateBlock extends Block {

        /** 门板只占中间那一条，两侧留空——照着石门模型来。 */
        private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 3.6D, 16.0D, 16.0D, 12.4D);

        public QixiaGateBlock(Properties properties) {
            super(properties);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }
            int xinyin = QixiaPlayerData.xinyinCount(serverPlayer);
            if (xinyin < 7) {
                serverPlayer.displayClientMessage(Component.literal(
                        "山门纹丝不动：心印 " + xinyin + "/7。七枚心印即七道剑魂，缺一不可。")
                        .withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            if (!(level instanceof ServerLevel serverLevel)) {
                return InteractionResult.CONSUME;
            }
            // 主世界雪山石门：同样七枚心印，开的是"进次元"这道门，不是血月擂台
            if (!QixiaDimension.inDimension(serverPlayer)) {
                QixiaPlayerData.setFlag(serverPlayer, QixiaPlayerData.GATE_OPEN, true);
                QixiaNotice.push(serverPlayer, Component.literal("七枚心印同时亮起，雪山石门洞开——门后是另一片天。")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.END_PORTAL_SPAWN,
                        net.minecraft.sounds.SoundSource.BLOCKS, 1.2F, 1.0F);
                Echoes.send(((ServerLevel) level), net.minecraft.core.particles.ParticleTypes.END_ROD,
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 40, 0.6, 0.8, 0.6, 0.05);
                QixiaDimension.enter(serverPlayer);
                return InteractionResult.CONSUME;
            }
            QixiaPlayerData.setFlag(serverPlayer, QixiaPlayerData.GATE_OPEN, true);
            QixiaNotice.push(serverPlayer, Component.literal("七枚心印同时亮起，山门轰然洞开——血月在等你。")
                    .withStyle(ChatFormatting.RED));
            QixiaDimension.moveWithin(serverPlayer, serverLevel, QixiaDimension.TIGER_PASS);
            com.guoman.dimension.volumes.qixia.boss.HeartTigerSystem.summon(serverLevel, serverPlayer);
            return InteractionResult.CONSUME;
        }
    }

    // ------------------------------------------------------------------ 擂台基石

    /** 擂台：召猪无戒单挑；同场只允许一个，打赢给「擂台魁首」。 */
    public static class QixiaArenaBlock extends Block {

        /** 基石四周各收进一格，模型是块缩一圈的方台。 */
        private static final VoxelShape SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 15.0D, 15.0D);

        public QixiaArenaBlock(Properties properties) {
            super(properties);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)
                    || !(level instanceof ServerLevel serverLevel)) {
                return InteractionResult.SUCCESS;
            }
            if (QixiaPlayerData.flag(serverPlayer, QixiaPlayerData.ARENA_WIN)) {
                serverPlayer.displayClientMessage(Component.literal("擂台服你了。")
                        .withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            if (!serverLevel.getEntitiesOfClass(
                    com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity.class,
                    new net.minecraft.world.phys.AABB(pos).inflate(24.0)).isEmpty()) {
                serverPlayer.displayClientMessage(Component.literal("擂台上还有人没倒下。")
                        .withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            if(com.guoman.dimension.volumes.qixia.boss.QixiaFoeSystem.spawnZhuWujie(serverLevel,
                    pos.above().getCenter(), serverPlayer)==null) {
                serverPlayer.displayClientMessage(Component.literal(serverLevel.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL?
                        "和平难度下无法开擂":"台上无处落脚，清空擂台后再试。"),true);
                return InteractionResult.CONSUME;
            }
            QixiaNotice.push(serverPlayer, Component.literal("猪无戒跃上擂台："
                    + "「哪来的野小子，敢抢本大爷的亲事！」").withStyle(ChatFormatting.GOLD));
            return InteractionResult.CONSUME;
        }
    }

    /** 擂台围栏：临时屏障，防止把 Boss 拉出场地。 */
    public static void buildArenaRing(ServerLevel level, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                boolean edge = Math.abs(dx) == radius || Math.abs(dz) == radius;
                if (!edge) {
                    continue;
                }
                for (int dy = 0; dy <= 4; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (level.getBlockState(pos).isAir()) {
                        level.setBlockAndUpdate(pos, Blocks.BARRIER.defaultBlockState());
                    }
                }
            }
        }
        // 地面一层石砖，保证有落脚点
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos floor = center.offset(dx, -1, dz);
                if (level.getBlockState(floor).isAir()) {
                    level.setBlockAndUpdate(floor, Blocks.POLISHED_ANDESITE.defaultBlockState());
                }
            }
        }
    }

    /** 擂台围栏拆除：只拆屏障，不碰玩家自己搭的方块。 */
    public static void clearArenaRing(ServerLevel level, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                boolean edge = Math.abs(dx) == radius || Math.abs(dz) == radius;
                if (!edge) {
                    continue;
                }
                for (int dy = 0; dy <= 4; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (level.getBlockState(pos).is(Blocks.BARRIER)) {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    /** 擂台外沿方向的辅助：把玩家从场地中心推到南侧入口。 */
    public static void eject(ServerPlayer player, BlockPos center, int radius) {
        player.teleportTo((ServerLevel) player.level(), center.getX() + 0.5D, center.getY() + 1.0D,
                center.getZ() + radius + 1.5D, player.getYRot(), 0.0F);
    }

    public static Direction facing(Player player) {
        return player.getDirection();
    }
}
