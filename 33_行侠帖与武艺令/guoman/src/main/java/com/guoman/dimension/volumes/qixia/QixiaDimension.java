package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * 七侠次元的维度句柄（方案 4.1 / 11.2）。
 *
 * <p>"一圆七域一宫"：七位侠客的家园按原作地图的罗盘方位各据一方，中央是接引台与玉蟾宫山门。
 * 维度定义仍走数据包（{@code data/guoman/dimension/qixia.json}），这里只负责：
 * 把人送进去、送回来、保证落点有一块人工平台——不做结构生成。
 *
 * <p>锚点高度统一 y=72：低于这个数会被地形埋、高于会悬空摔人，72 是"平原和缓丘都够用"的折中。
 */
public final class QixiaDimension {

    public static final ResourceKey<Level> DIMENSION =
            ResourceKey.create(Registries.DIMENSION,
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia"));

    /** 七侠身份序号保持不变。任务、落地、回程门、路口和山河图共用同一座院前平台。 */
    public static final BlockPos[] ANCHORS = {
            QixiaScenery.plazaOf("qixia_hongmao_villa"),
            QixiaScenery.plazaOf("qixia_yuchan_palace"),
            QixiaScenery.plazaOf("qixia_zixia_cave"),
            QixiaScenery.plazaOf("qixia_benlei_fort"),
            QixiaScenery.plazaOf("qixia_bamboo_shrine"),
            QixiaScenery.plazaOf("qixia_yaowang_valley"),
            QixiaScenery.plazaOf("qixia_xuanfeng_manor"),
            QixiaScenery.plazaOf("qixia_seven_sword_valley")
    };

    /** The final encounter now takes place on the approach to Black Tiger Cliff. */
    public static final BlockPos TIGER_PASS=QixiaScenery.plazaOf("qixia_heihu_ya");

    private QixiaDimension() {
    }

    public static BlockPos anchorOf(QixiaIdentity identity) {
        return ANCHORS[Math.max(0, Math.min(ANCHORS.length - 1, identity.anchorIndex()))];
    }

    public static BlockPos hubAnchor() {
        return ANCHORS[ANCHORS.length - 1];
    }

    /** 持家书或首次来访的玩家在火枫林落地。 */
    public static boolean enter(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return false;
        }
        ServerLevel target = server.getLevel(DIMENSION);
        if (target == null) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "次元未加载：检查 data/guoman/dimension/qixia.json"), true);
            return false;
        }

        QixiaIdentity identity = QixiaPlayerData.identity(player);
        boolean delivering=player.getInventory().contains(s->s.is(QixiaItems.FATHER_NOTE.get()));
        BlockPos anchor = identity==null||delivering ? anchorOf(QixiaIdentity.HONGMAO) : anchorOf(identity);
        if (!teleportToAnchor(player, target, anchor, identity)) {
            return false;
        }
        GuomanMod.LOGGER.info("[七侠] {} 进入次元，落点 {}（{}）", player.getGameProfile().getName(), anchor,
                identity == null ? "未选身份" : identity.id());
        return true;
    }

    /** 传送到某个锚点并保证平台存在。 */
    public static boolean teleportToAnchor(ServerPlayer player, ServerLevel level, BlockPos anchor,
                                           QixiaIdentity identity) {
        CompoundTag data = rememberReturn(player);
        ensurePlatform(level, anchor, identity == null ? null : identity.color());
        // v9.3：落点先扫一遍"脚下方块"，再把人放到实心面上——旧版直接写 y+1，
        // 遇到丘陵或结构台阶就会把人塞进土里/墙里。
        BlockPos stand = safeStand(level, anchor);
        player.teleportTo(level, stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D,
                180.0F, 0.0F);
        QixiaBlocks.QixiaPortalBlock.arrived(player);
        data.putLong("guoman:portal_until", level.getGameTime() + 80);
        return true;
    }

    private static CompoundTag rememberReturn(ServerPlayer player){
        CompoundTag data = player.getPersistentData();
        if (!player.level().dimension().equals(DIMENSION)) {
            data.putString("guoman:return_dim", player.level().dimension().location().toString());
            var at=player.position();
            for(var v:player.serverLevel().getEntitiesOfClass(com.guoman.dimension.volumes.qixia.prologue.EndVisitor.class,
                    player.getBoundingBox().inflate(2),e->e.stage()==com.guoman.dimension.volumes.qixia.prologue.EndVisitor.GATE)){
                if(!v.inside(at,player.getBbHeight(),player.getBbWidth()*.5))continue;
                var a=Math.toRadians(v.bearing());
                at=v.position().add(2*Math.sin(a),0,2*Math.cos(a));break;
            }
            data.putDouble("guoman:return_x", at.x);
            data.putDouble("guoman:return_y", at.y);
            data.putDouble("guoman:return_z", at.z);
        }

        return data;
    }

    /** Use the actual theatre floor, leaving the bell and stage untouched. */
    static boolean toUmbrella(ServerPlayer player,ServerLevel level){
        QixiaScenery.ensureCourt(level);
        BlockPos p=QixiaScenery.UMBRELLA_COURT.offset(0,3,10);
        if(level.getBlockState(p.below()).isAir() || !level.getBlockState(p).getCollisionShape(level,p).isEmpty()
                || !level.getBlockState(p.above()).getCollisionShape(level,p.above()).isEmpty())return false;
        ensurePlatform(level,anchorOf(QixiaIdentity.LANTU),null);
        var data=rememberReturn(player);
        player.teleportTo(level,p.getX()+.5,p.getY(),p.getZ()+.5,180f,-5f);
        data.putLong("guoman:portal_until",level.getGameTime()+80);
        return true;
    }

    /** 自检用：把一个锚点算成"人会站的那一格"。 */
    public static BlockPos debugStand(ServerLevel level, BlockPos anchor) {
        return safeStand(level, anchor);
    }

    /**
     * 找一个能站人的落点：从平台中心往南 6 格，向下找第一个实心面，
     * 并保证脚上方两格是空气。
     */
    private static BlockPos safeStand(ServerLevel level, BlockPos anchor) {
        BlockPos goal=anchor.offset(0,0,6);
        for (int r=0;r<=6;r++) for(int dx=-r;dx<=r;dx++) for(int dz=-r;dz<=r;dz++) {
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
            for(int i=0;i<=16;i++){
                BlockPos feet=goal.offset(dx,(i%2==0?-i/2:(i+1)/2),dz);
                BlockPos floor=feet.below();
                var base=level.getBlockState(floor);
                if(!base.isFaceSturdy(level,floor,net.minecraft.core.Direction.UP)
                  || !base.getFluidState().isEmpty() || base.is(Blocks.MAGMA_BLOCK) || base.is(Blocks.CACTUS))continue;
                if(clearForFeet(level,feet) && clearForFeet(level,feet.above()))return feet;
            }
        }
        // An enclosed landing pad can be built over after the first visit.
        return level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,goal);
    }

    private static boolean clearForFeet(ServerLevel level,BlockPos pos) {
        var s=level.getBlockState(pos);
        return s.getFluidState().isEmpty() && s.getCollisionShape(level,pos).isEmpty()
            && !s.is(net.minecraft.tags.BlockTags.FIRE) && !s.is(Blocks.SWEET_BERRY_BUSH)
            && !s.is(Blocks.POWDER_SNOW);
    }

    public static void moveWithin(ServerPlayer player, ServerLevel level, BlockPos target) {
        ensurePlatform(level, target, null);
        BlockPos stand=safeStand(level,target.offset(0,0,-6));
        player.teleportTo(level, stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D,
                player.getYRot(), 0.0F);
        QixiaBlocks.QixiaPortalBlock.arrived(player);
    }

    private static boolean portal(ServerLevel l,BlockPos p){
        for(var gate:l.getEntitiesOfClass(com.guoman.dimension.volumes.qixia.prologue.EndVisitor.class,
                new net.minecraft.world.phys.AABB(p).inflate(2.3),e->e.stage()==com.guoman.dimension.volumes.qixia.prologue.EndVisitor.GATE)){
            if(gate.inside(net.minecraft.world.phys.Vec3.atBottomCenterOf(p),1.8,.34))return true;
        }
        var b=l.getBlockState(p).getBlock();
        return b instanceof QixiaBlocks.QixiaRiftBlock||b instanceof QixiaBlocks.QixiaPortalBlock||
            b==Blocks.END_PORTAL||b==Blocks.END_GATEWAY||b==Blocks.NETHER_PORTAL;
    }
    private static BlockPos returnFloor(ServerLevel l,BlockPos origin){
        for(int r=1;r<=8;r++)for(int i=0;i<=8;i++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
            if(Math.max(Math.abs(x),Math.abs(z))!=r)continue;
            var p=origin.offset(x,(i%2==0?-i/2:(i+1)/2),z);
            if(!l.getWorldBorder().isWithinBounds(p)||l.isOutsideBuildHeight(p))continue;
            var s=l.getBlockState(p.below());
            if(s.isFaceSturdy(l,p.below(),net.minecraft.core.Direction.UP)&&s.getFluidState().isEmpty()&&
                    !s.is(Blocks.MAGMA_BLOCK)&&!s.is(Blocks.CACTUS)&&!s.is(Blocks.CAMPFIRE)&&!s.is(Blocks.SOUL_CAMPFIRE)
                    &&clearForFeet(l,p)&&clearForFeet(l,p.above())&&!portal(l,p)&&!portal(l,p.above()))return p;
        }
        return null;
    }

    /** 回程：回进来时的坐标；没有记录就回主世界出生点。 */
    public static boolean leave(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return false;
        }
        CompoundTag data = player.getPersistentData();
        String dimId = data.getString("guoman:return_dim");
        ServerLevel target = dimId.isEmpty() ? server.overworld()
                : server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimId)));
        if (target == null) {
            target = server.overworld();
        }
        double x = data.contains("guoman:return_x") ? data.getDouble("guoman:return_x")
                : target.getSharedSpawnPos().getX() + 0.5D;
        double y = data.contains("guoman:return_y") ? data.getDouble("guoman:return_y")
                : target.getSharedSpawnPos().getY() + 1.0D;
        double z = data.contains("guoman:return_z") ? data.getDouble("guoman:return_z")
                : target.getSharedSpawnPos().getZ() + 0.5D;
        // The entry coordinate itself is often inside a still-active purple gate.
        // Land on existing floor alongside it and never change terrain for the return trip.
        BlockPos origin=BlockPos.containing(x,y,z);
        target.getChunk(origin.getX()>>4,origin.getZ()>>4);
        if(portal(target,origin)||portal(target,origin.above())||!clearForFeet(target,origin)
                ||!clearForFeet(target,origin.above())||!target.getBlockState(origin.below()).isFaceSturdy(target,origin.below(),net.minecraft.core.Direction.UP)){
            BlockPos candidate=returnFloor(target,origin);
            if(candidate==null){
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("原路已无安全落脚处，请稍后再试。"),true);
                return false;
            }
            x=candidate.getX()+.5;y=candidate.getY();z=candidate.getZ()+.5;
        }
        player.teleportTo(target, x, y, z, player.getYRot(), 0.0F);
        QixiaBlocks.QixiaPortalBlock.arrived(player);
        data.remove("guoman:return_dim");
        data.remove("guoman:return_x");
        data.remove("guoman:return_y");
        data.remove("guoman:return_z");
        GuomanMod.LOGGER.info("[七侠] {} 离开次元", player.getGameProfile().getName());
        return true;
    }

    /**
     * 落点平台：15×15 石砖台 + 3×3 回程门（贴北侧），中央可选放接引台。
     *
     * <p>幂等：只补缺失方块与空气，已存在的门/台不重建——玩家在次元里搭的东西不会被覆盖。
     */
    public static void ensurePlatform(ServerLevel level, BlockPos anchor, Integer accentColor) {
        level.getChunk(anchor.getX() >> 4, anchor.getZ() >> 4);
        if (QixiaScenery.refs().stream().anyMatch(ref -> anchor.equals(ref.plaza())))clearLegacyFrame(level,anchor);
        QixiaScenery.placeIfAbsent(level, anchor);
        // 台脚：低的一侧填到实底，高的一侧不动（削坡会在山坡上刮出一片梯田）
    }

    // Exact legacy mod frame only. Do not touch other portals or player-built obsidian.
    static boolean clearLegacyFrame(ServerLevel level,BlockPos anchor){
        BlockPos origin=anchor.offset(0,0,-6);
        if(!(level.getBlockState(origin).getBlock() instanceof QixiaBlocks.QixiaPortalBlock))return false;
        for(int x=-2;x<=2;x++)for(int y=-1;y<=3;y++){
            var state=level.getBlockState(origin.offset(x,y,0));
            boolean rim=Math.abs(x)==2 || y==-1 || y==3;
            if(rim?!state.is(Blocks.OBSIDIAN):!(state.getBlock() instanceof QixiaBlocks.QixiaPortalBlock))return false;
        }
        for(int x=-2;x<=2;x++)for(int y=-1;y<=3;y++)
            level.setBlock(origin.offset(x,y,0),(y==-1?Blocks.GRASS_BLOCK:Blocks.AIR).defaultBlockState(),2);
        return true;
    }

    public static boolean inDimension(ServerPlayer player) {
        return player.level().dimension().equals(DIMENSION);
    }
}



