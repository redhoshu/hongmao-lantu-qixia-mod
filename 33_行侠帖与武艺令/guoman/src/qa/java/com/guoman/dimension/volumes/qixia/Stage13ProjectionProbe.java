package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.QixiaProjection.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;
import static com.guoman.dimension.volumes.qixia.QixiaProjection.*;

public final class Stage13ProjectionProbe {
    private Stage13ProjectionProbe(){}
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static Cell first(Plan plan,Role r){
        return plan.cells().stream().filter(c->c.role()==r).findFirst().orElseThrow();
    }
    private static void clear(ServerLevel level,Plan plan){
        level.removeBlock(plan.origin(),false);
        for(var c:plan.cells())level.removeBlock(c.pos(),false);
    }
    public static void run(ServerLevel level){
        var p=new BlockPos(39,level.getMaxBuildHeight()-16,39);
        var user=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"JiangZuo"));
        user.setPos(p.getCenter().add(0,0,-4));
        level.getChunkAt(p);
        // Refuse to alter a non-empty location. Probe worlds have an empty sky at this height.
        for(var pos:BlockPos.betweenClosed(p.offset(-3,-1,-3),p.offset(3,6,3)))
            if(!level.getBlockState(pos).isAir())throw new AssertionError("occupied projection probe sky "+pos);
        for(Direction d:Direction.Plane.HORIZONTAL){
            user.setYRot(d.getOpposite().toYRot());
            for(Kind k:List.of(Kind.FORGE,Kind.ALCHEMY,Kind.INSCRIBE)){
                Plan expected=plan(k,p,d);
                var block=first(expected,Role.CORE).wanted().getBlock();
                var stack=new ItemStack(block);
                user.setItemInHand(HAND,stack);
                var support=p.below();
                level.setBlock(support,Blocks.STONE.defaultBlockState(),3);
                var hit=new BlockHitResult(Vec3.atCenterOf(support).add(0,.5,0),Direction.UP,support,false);
                var ctx=new BlockPlaceContext(user,HAND,stack,hit);
                var real=fromItem(ctx);
                if(!expected.equals(real) || !inspect(level,real).canBuild())throw new AssertionError("plan orientation "+k+" "+d);
                if(k==Kind.FORGE){
                    if(real.cells().size()!=39)throw new AssertionError("unexpected forge occupancy");
                    for(int h=0;h<9;h++)for(int v=0;v<6;v++){
                        var pos=p.offset(h%3-1,v,h/3-1);
                        if(real.cells().stream().anyMatch(c->c.pos().equals(pos))==ForgeCells.shape(d,h,v).isEmpty())
                            throw new AssertionError("forge cell "+d+" "+h+" "+v);
                    }
                }else if(real.cells().size()!=(k==Kind.ALCHEMY ? 27:6))throw new AssertionError(k);
                BlockPos edge=first(real,Role.PART).pos();
                level.setBlock(edge,Blocks.STONE.defaultBlockState(),Block.UPDATE_CLIENTS);
                if(inspect(level,real).wrong()!=1 || block.getStateForPlacement(ctx)!=null)
                    throw new AssertionError("nonreplaceable obstruction "+k);
                level.removeBlock(edge,false);
                user.setShiftKeyDown(true);
                var e=new PlayerInteractEvent.RightClickBlock(user,HAND,support,hit);
                QixiaProjectionEvents.block(e);
                if(!e.isCanceled() || !level.getBlockState(p).isAir() || stack.getCount()!=1)
                    throw new AssertionError("preview changed world or stack "+k);
                user.setShiftKeyDown(false);
                var state=Objects.requireNonNull(block.getStateForPlacement(ctx));
                level.setBlock(p,state,3);
                block.setPlacedBy(level,p,state,user,stack);
                if(!inspect(level,real).complete() || !real.equals(existing(level,edge)))
                    throw new AssertionError("placement/part lookup "+k+" "+d);
                verify(true,"projection-"+k+"-"+d+"-"+real.cells().size()+"-exact-cells");
                clear(level,real);
                level.removeBlock(support,false);
            }
            Plan tower=plan(Kind.STILL,p,d);
            for(var c:tower.cells())if(c.role()!=Role.CORE)level.setBlock(c.pos(),c.wanted(),3);
            if(inspect(level,tower).missing()!=1 || QixiaStillStructure.check(level,p,d).isEmpty())
                throw new AssertionError("missing outlet");
            var spout=first(tower,Role.CORE).wanted();
            level.setBlock(p,spout.setValue(QixiaStillBlock.FACING,d.getOpposite()),3);
            if(inspect(level,tower).wrong()!=1 || QixiaStillStructure.check(level,p,d).isEmpty())
                throw new AssertionError("reversed outlet");
            level.setBlock(p,spout,3);
            var heat=first(tower,Role.HEAT);
            level.setBlock(heat.pos(),heat.wanted().setValue(BlockStateProperties.HORIZONTAL_FACING,d.getOpposite()),3);
            verify(inspect(level,tower).complete() && QixiaStillStructure.check(level,p,d).isEmpty(),
                    "projection-still-"+d+"-32-bricks-outlet-blast-furnace");
            for(var c:tower.cells())if(c.role()==Role.AIR){
                level.setBlock(c.pos(),Blocks.STONE.defaultBlockState(),3);
                if(inspect(level,tower).wrong()!=1 || !QixiaStillStructure.CLOGGED.equals(QixiaStillStructure.check(level,p,d)))
                    throw new AssertionError("clogged still "+d);
                level.removeBlock(c.pos(),false);
            }
            clear(level,tower);
        }
        Direction d=Direction.NORTH;
        Plan kit=plan(Kind.KIT,p,d);
        verify(inspect(level,kit).wrong()==9,"projection-kit-supports");
        for(Cell c:kit.cells())if(c.role()==Role.FOUNDATION)level.setBlock(c.pos(),c.wanted(),3);
        user.getInventory().clearContent();
        user.getInventory().add(new ItemStack(Blocks.MUD_BRICKS,32));
        user.getInventory().add(new ItemStack(Blocks.BLAST_FURNACE));
        user.getInventory().add(new ItemStack(QixiaStillBlock.STILL_ITEM.get()));
        var obstruction=first(kit,Role.AIR).pos();
        level.setBlock(obstruction,Blocks.STONE.defaultBlockState(),3);
        QixiaStillKitItem.build(level,user,p,d);
        verify(!inspect(level,kit).canBuild() && QixiaStillKitItem.count(user,Blocks.MUD_BRICKS.asItem())==32
                && level.getBlockState(p).isAir(),"projection-kit-reject-no-loss");
        level.removeBlock(obstruction,false);
        if(!inspect(level,kit).canBuild())throw new AssertionError("kit expected clear");
        QixiaStillKitItem.build(level,user,p,d);
        verify(inspect(level,plan(Kind.STILL,p,d)).complete() && QixiaStillKitItem.count(user,Blocks.MUD_BRICKS.asItem())==0,
                "projection-kit-build-consume-once");
        clear(level,kit);
        Plan portal=plan(Kind.RIFT,p,d);
        for(int i=0;i<4;i++)level.setBlock(portal.cells().get(i).pos(),Blocks.STONE.defaultBlockState(),3);
        if(!inspect(level,portal).canBuild())throw new AssertionError("5 free portal");
        level.setBlock(portal.cells().get(4).pos(),Blocks.STONE.defaultBlockState(),3);
        verify(!inspect(level,portal).canBuild(),"projection-mirror-5-of-9");
        clear(level,portal);
        var anchor=p.atY(level.getMaxBuildHeight()-1);
        for(var k:List.of(Kind.ALCHEMY,Kind.INSCRIBE,Kind.FORGE,Kind.STILL,Kind.KIT)){
            var r=inspect(level,plan(k,anchor,d));
            if(r.samples().stream().noneMatch(s->s.mark()==Mark.BOUNDARY) || r.canBuild())
                throw new AssertionError("ceiling "+k);
        }
        var hitPos=p.west();
        level.setBlock(hitPos,Blocks.STONE.defaultBlockState(),3);
        var hit=new BlockHitResult(Vec3.atCenterOf(hitPos).add(.5,0,0),Direction.EAST,hitPos,false);
        var vessels=new ArrayList<>(List.of(QixiaBrewKeg.KEG.get()));
        vessels.addAll(List.of(QixiaVatBlock.allBlocks()));
        for(Block b:vessels){
            var ctx=new BlockPlaceContext(user,HAND,new ItemStack(b),hit);
            Plan q=fromItem(ctx);
            if(!q.origin().equals(p) || !inspect(level,q).canBuild() || q.cells().size()!=1
                    || q.cells().getFirst().wanted()!=b.getStateForPlacement(ctx))throw new AssertionError("vessel "+b);
        }
        level.removeBlock(hitPos,false);
        verify(vessels.size()==7,"projection-vessels-side-face-and-height");
    }
}
