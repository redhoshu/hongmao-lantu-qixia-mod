package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Local-only. Never load a chunk in order to test a spawn, a patrol turn or a retreat. */
public final class PostFooting {
    private PostFooting() {}
    public static boolean loaded(ServerLevel w,BlockPos p){
        return w.getChunkSource().hasChunk(p.getX()>>4,p.getZ()>>4)
            && w.areEntitiesLoaded(ChunkPos.asLong(p));
    }
    public static boolean clear(ServerLevel w, @Nullable Mob mob, BlockPos p, double width, double height) {
        double r=width*.5;
        var box=new AABB(p.getX()+.5-r,p.getY(),p.getZ()+.5-r,p.getX()+.5+r,p.getY()+height,p.getZ()+.5+r);
        if (box.minY<=w.getMinBuildHeight() || box.maxY>=w.getMaxBuildHeight()
                || !w.getWorldBorder().isWithinBounds(p))return false;
        int edge=Math.max(0,(int)Math.ceil(r-.5));
        for(int x=-edge;x<=edge;x++)for(int z=-edge;z<=edge;z++){
            var q=p.offset(x,0,z);
            if(!loaded(w,q))return false;
            var below=q.below();
            var b=w.getBlockState(below);
            if(!b.getFluidState().isEmpty() || b.is(BlockTags.LEAVES) || b.is(Blocks.MAGMA_BLOCK)
                    || b.is(Blocks.CACTUS) || b.is(Blocks.POWDER_SNOW) || b.is(Blocks.WITHER_ROSE)
                    || b.is(Blocks.CAMPFIRE) || b.is(Blocks.SOUL_CAMPFIRE))return false;
            if(x==0 && z==0 && !b.isFaceSturdy(w,below,Direction.UP))return false;
            if((x!=0||z!=0) && !b.isFaceSturdy(w,below,Direction.UP)
                    && !w.getBlockState(below.below()).isFaceSturdy(w,below.below(),Direction.UP))return false;
            for(int i=0;i<height;i++){
                var s=w.getBlockState(q.above(i));
                if(!s.getFluidState().isEmpty()||s.is(BlockTags.FIRE)||s.is(Blocks.SWEET_BERRY_BUSH)
                        ||s.is(Blocks.COBWEB)||s.is(Blocks.POWDER_SNOW)||s.is(Blocks.WITHER_ROSE)
                        ||s.is(Blocks.CACTUS)||s.is(Blocks.NETHER_PORTAL))return false;
            }
        }
        return w.noCollision(mob,box) && w.getEntitiesOfClass(LivingEntity.class,box.inflate(.16,.01,.16),
                a->a!=mob&&a.isAlive()&&!a.isSpectator()).isEmpty();
    }
    @Nullable public static BlockPos find(ServerLevel level, @Nullable Mob mob, BlockPos origin,int radius,int rise){
        return find(level,mob,origin,radius,rise,mob==null?.78:mob.getBbWidth(),mob==null?2.0:mob.getBbHeight());
    }
    @Nullable public static BlockPos find(ServerLevel w,@Nullable Mob mob,BlockPos origin,int radius,int rise,
                                          double width,double height){
        if(!loaded(w,origin))return null;
        for(int ring=0;ring<=radius;ring++){
            for (int i=0;i<=rise*2;i++){
                int dy=(i%2==1?1:-1)*((i+1)/2);
                for(int dz=-ring;dz<=ring;dz++)for(int dx=-ring;dx<=ring;dx++){
                    if(Math.max(Math.abs(dx),Math.abs(dz))!=ring)continue;
                    BlockPos p=origin.offset(dx,dy,dz);
                    if(clear(w,mob,p,width,height)) return p;
                }
            }
        }
        return null;
    }
}
