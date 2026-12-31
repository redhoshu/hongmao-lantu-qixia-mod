package com.guoman.dimension.volumes.qixia.prologue;

import com.guoman.dimension.volumes.qixia.npc.QixiaElder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import java.util.*;

/** A raised bamboo cottage. Anchor = south step above the selected ground. All wood belongs to the guest. */
public final class BambooHome {
    private BambooHome(){}
    public record Piece(BlockPos p,BlockState state){}
    private static final String PICK="guoman:cottage_site",WHEN="guoman:cottage_proposal";
    private static final ChatFormatting GOLD=ChatFormatting.GOLD, JADE=ChatFormatting.AQUA;
    private static final class Frame {
        final Map<BlockPos,BlockState> list=new LinkedHashMap<>();
        final BlockPos foot;
        Frame(BlockPos foot){this.foot=foot;}
        void set(int x,int y,int z,Block block){set(x,y,z,block.defaultBlockState());}
        void set(int x,int y,int z,BlockState state){list.put(foot.offset(x,y,z),state);}
        void stair(int x,int y,int z,Block stair,Direction uphill){
            set(x,y,z,stair.defaultBlockState().setValue(StairBlock.FACING,uphill));
        }
    }
    public static List<Piece> plan(BlockPos origin){
        Frame f=new Frame(origin);
        for(int z=-7;z<=-1;z++)for(int x=-3;x<=3;x++)
            f.set(x,0,z,Math.abs(x)==3||z==-7||z==-1?Blocks.STRIPPED_BAMBOO_BLOCK:Blocks.BAMBOO_MOSAIC);
        for(int x=-1;x<=1;x++)f.stair(x,0,0,Blocks.BAMBOO_STAIRS,Direction.NORTH);
        for(int y=1;y<=3;y++){
            for(int x=-3;x<=3;x++)for(int z:new int[]{-1,-7}){
                if(z==-1&&Math.abs(x)<=1&&y<=2)continue;
                Block wall=Math.abs(x)==3||Math.abs(x)==1?Blocks.BAMBOO_BLOCK:
                        y==2?Blocks.WHITE_STAINED_GLASS_PANE:y==1?Blocks.BAMBOO_PLANKS:Blocks.BAMBOO_MOSAIC;
                f.set(x,y,z,wall);
            }
            for(int x:new int[]{-3,3})for(int z=-6;z<=-2;z++){
                Block wall=z==-4?Blocks.STRIPPED_BAMBOO_BLOCK:y==2?Blocks.WHITE_STAINED_GLASS_PANE:
                        y==1?Blocks.BAMBOO_PLANKS:Blocks.BAMBOO_MOSAIC;
                f.set(x,y,z,wall);
            }
        }
        for(int z:new int[]{-1,-7}){
            for(int x=-3;x<=3;x++)f.set(x,4,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
            for(int y=5;y<=6;y++)for(int x=y-7;x<=7-y;x++)f.set(x,y,z,x==0?Blocks.BAMBOO_BLOCK:Blocks.BAMBOO_PLANKS);
        }
        for(int z=-8;z<=0;z++){
            for(int side:new int[]{-1,1}){
                for(int r=1;r<=4;r++){
                    int y=7-r+(r==4?1:0);
                    if(r==4&& (z==0||z==-8)){
                        f.set(side*r,4,z,Blocks.DEEPSLATE_TILES);
                        f.stair(side*r,5,z,Blocks.DEEPSLATE_TILE_STAIRS,z==0?Direction.SOUTH:Direction.NORTH);
                    }else f.stair(side*r,y,z,Blocks.DEEPSLATE_TILE_STAIRS,side==1?Direction.WEST:Direction.EAST);
                }
            }
            f.set(0,7,z,Blocks.POLISHED_DEEPSLATE_SLAB);
            if(z==0||z==-8){
                f.set(0,7,z,Blocks.DEEPSLATE_TILE_WALL);
                f.set(0,8,z,Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
            }
        }
        f.set(-2,1,-6,Blocks.CRAFTING_TABLE);
        f.set(-2,1,-5,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.UP));
        f.set(2,1,-6,Blocks.BOOKSHELF);f.set(2,2,-6,Blocks.POTTED_BAMBOO);
        f.set(2,1,-5,Blocks.CARTOGRAPHY_TABLE);
        f.set(-1,1,-4,Blocks.DARK_OAK_SLAB);f.set(0,1,-4,Blocks.DARK_OAK_SLAB);
        f.set(-1,1,-3,Blocks.CYAN_CARPET);f.set(0,1,-3,Blocks.CYAN_CARPET);
        f.set(0,1,-5,Blocks.BLUE_CARPET);
        for(int x:new int[]{2,-2}){
            f.set(x,0,0,Blocks.MOSSY_STONE_BRICKS);f.set(x,1,0,Blocks.BAMBOO_FENCE);
            f.set(x,2,0,Blocks.LANTERN);
            f.set(x,1,-2,Blocks.LANTERN);
        }
        ArrayList<Piece> blocks=new ArrayList<>();
        f.list.forEach((p,s)->blocks.add(new Piece(p,s)));
        blocks.sort(Comparator.comparingInt(a->a.p.getY()));
        return blocks;
    }
    private static boolean vacant(ServerLevel l,BlockPos p){
        var s=l.getBlockState(p);
        return !s.hasBlockEntity()&&s.getFluidState().isEmpty()&&(s.isAir()||s.is(Blocks.SHORT_GRASS)||s.is(Blocks.SNOW));
    }
    private static String room(ServerLevel l,ServerPlayer p,BlockPos a){
        if(a.getY()+9>=l.getMaxBuildHeight()||a.getY()<=l.getMinBuildHeight()||
                !l.hasChunksAt(a.offset(-4,-1,-8),a.offset(4,9,2)))return "请选择已经加载的开阔地面。";
        if(!EndGuest.safe(l,a.south(2)))return "门南两格需有一处安全的落脚点。";
        for(int x=-4;x<=4;x++)for(int z=-8;z<=0;z++){
            var foot=a.offset(x,0,z);
            if(!l.getWorldBorder().isWithinBounds(foot)||!l.mayInteract(p,foot))return "这里不能建屋。";
            var stone=foot.below();
            if(Math.abs(x)<=3&&z>=-7&&!(z==0&&Math.abs(x)>2)&&
                    (!l.getBlockState(stone).isFaceSturdy(l,stone,Direction.UP)||!l.getFluidState(stone).isEmpty()))
                return "竹舍需要平地，请填平 "+EndVow.coords(stone)+" 附近的缺口。";
            for(int y=0;y<=8;y++){
                var next=foot.above(y);
                if(!vacant(l,next))return "这里要保留，屋子会碰到 "+EndVow.coords(next)+" 的方块。";
            }
        }
        return null;
    }
    static void propose(UseOnContext ctx,ServerPlayer p){
        var l=p.serverLevel();var b=EndLedger.get(p.getServer());var e=b.story.get(p.getUUID());
        if(l.dimension()!=Level.OVERWORLD){EndGuest.say(p,"请带青竹帖回主世界，再为白猫选址。",GOLD);return;}
        if(b.house!=null){EndGuest.say(p,"竹舍已选址  ·  "+EndVow.coords(b.house),JADE);return;}
        if(!EndGuest.owner(p,b)||e==null||!e.invited||b.residence==null||p.isSpectator()||!p.mayBuild()){
            EndGuest.say(p,"请先在末地空手潜行右键白猫，邀他同住。",GOLD);return;
        }
        if(ctx.getClickedFace()!=Direction.UP||!p.canInteractWithBlock(ctx.getClickedPos(),0)){
            EndGuest.say(p,"靠近后右键地面的上表面，选定南侧门阶。",GOLD);return;
        }
        var a=ctx.getClickedPos().above();String issue=room(l,p,a);
        if(issue!=null){EndGuest.say(p,issue,GOLD);return;}
        var tag=p.getPersistentData();long now=l.getGameTime();
        if(!tag.contains(PICK)||tag.getLong(PICK)!=a.asLong()||now-tag.getLong(WHEN)>400){
            tag.putLong(PICK,a.asLong());tag.putLong(WHEN,now);
            EndGuest.say(p,"拟建竹舍  ·  南向，宽九格、向北九格。二十秒内再点同一块地确认，换位置可重选。",JADE);
            for(int x=-4;x<=4;x++)for(int z=-8;z<=0;z++)if(Math.abs(x)==4||z==0||z==-8)
                l.sendParticles(ParticleTypes.END_ROD,a.getX()+x+.5,a.getY()+.18,a.getZ()+z+.5,2,.03,.07,.03,.003);
            return;
        }
        if(now-tag.getLong(WHEN)<7)return;
        if(!l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                    AABB.encapsulatingFullBlocks(a.offset(-4,0,-8),a.offset(4,8,0))).isEmpty()){
            EndGuest.say(p,"请让人和动物先离开竹舍范围，再确认选址。",GOLD);return;
        }
        tag.remove(PICK);tag.remove(WHEN);e.invited=false;
        if(!p.isCreative())ctx.getItemInHand().shrink(1);
        EndGuest.move(b,a,a.south(2));EndGuest.maintain(p.getServer(),b);
        l.playSound(null,a,SoundEvents.BAMBOO_WOOD_PLACE,SoundSource.BLOCKS,.87f,.8f);
        EndGuest.say(p,"白猫  ·  青竹作梁，山风作伴。你看，我就在这儿安家了。",JADE);
    }
    static void work(ServerLevel l,EndLedger b,QixiaElder elder){
        if(b.design==null)b.design=plan(b.house);
        if(b.blocksBuilt>=b.design.size())return;
        var owner=l.getServer().getPlayerList().getPlayer(b.host);
        if(owner==null||owner.level()!=l||!owner.isAlive()||!owner.mayBuild()||!b.house.closerToCenterThan(owner.position(),80))return;
        for(int i=0;i<3&&b.blocksBuilt<b.design.size();i++){
            var piece=b.design.get(b.blocksBuilt);BlockPos p=piece.p();
            if(!l.hasChunkAt(p)||!l.mayInteract(owner,p)||!l.getWorldBorder().isWithinBounds(p))return;
            if(!vacant(l,p)||!l.isUnobstructed(piece.state(),p,net.minecraft.world.phys.shapes.CollisionContext.empty())){
                if(l.getGameTime()%100==0)EndGuest.say(owner,"白猫  ·  "+EndVow.coords(p)+" 被挡住了，清出位置我再继续。",GOLD);
                return;
            }
            var snap=BlockSnapshot.create(l.dimension(),l,p);
            var state=Block.updateFromNeighbourShapes(piece.state(),l,p);
            if(state.isAir()||!state.canSurvive(l,p)||!l.setBlock(p,state,Block.UPDATE_ALL))return;
            if(EventHooks.onBlockPlace(owner,snap,Direction.UP)){snap.restore();return;}
            b.blocksBuilt++;b.setDirty();
            if(i==0){
                elder.getLookControl().setLookAt(p.getX()+.5,p.getY()+.5,p.getZ()+.5,40,30);
                if(b.blocksBuilt%9==1){
                    elder.swing(InteractionHand.MAIN_HAND,true);
                    // A short spray from his sleeve to the piece gives the build a visible source.
                    var from=elder.position().add(0,elder.getBbHeight()*.64,0);
                    var to=Vec3.atCenterOf(p);
                    for(int k=1;k<10;k++){
                        double u=k*.1;var w=from.lerp(to,u).add(0,1.76*u*(1-u),0);
                        l.sendParticles(ParticleTypes.WAX_OFF,w.x,w.y,w.z,1,.025,.025,.025,.006);
                    }
                    var sound=state.getSoundType(l,p,elder);
                    l.playSound(null,p,sound.getPlaceSound(),SoundSource.BLOCKS,.59f,.89f+l.random.nextFloat()*.2f);
                }
                l.sendParticles(ParticleTypes.HAPPY_VILLAGER,p.getX()+.5,p.getY()+.83,p.getZ()+.5,2,.22,.19,.22,.03);
            }
        }
        if(b.blocksBuilt==b.design.size()){
            var indoors=b.house.offset(1,1,-3);
            if(EndGuest.safe(l,indoors)){
                b.residence=indoors;b.setDirty();
                elder.restrictTo(indoors,5);
                elder.getNavigation().moveTo(indoors.getX()+.5,indoors.getY(),indoors.getZ()+.5,.8);
            }
            EndGuest.say(owner,"竹舍落成  ·  "+EndVow.coords(b.house)+"。空手右键白猫，可请他疗伤。",GOLD);
            l.playSound(null,b.house,SoundEvents.AMETHYST_BLOCK_RESONATE,SoundSource.PLAYERS,1f,1f);
        }
    }
}