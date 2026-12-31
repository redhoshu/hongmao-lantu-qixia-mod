package com.guoman.dimension.volumes.qixia.prologue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

/** Locate an actual shelf of End stone. Never fill a void, touch the exit fountain or request new chunks. */
final class EndSites {
    private EndSites(){}
    static float facing(BlockPos pos,ServerPlayer p){
        return (float)toDegrees(atan2(p.getX()-pos.getX()-.5,p.getZ()-pos.getZ()-.5));
    }
    static boolean clear(ServerLevel l,BlockPos feet,int r,boolean checkBase) {
        if(!l.getWorldBorder().isWithinBounds(feet) || feet.getY()+27>=l.getMaxBuildHeight())return false;
        if(!l.hasChunksAt(feet.offset(-r,0,-r),feet.offset(r,0,r)))return false;
        for(int i=-r;i<=r;i++)for(int j=-r;j<=r;j++){
            BlockPos p=feet.offset(i,0,j),under=p.below();
            if(checkBase&&i==0&&j==0&&!l.getBlockState(under).is(Blocks.END_STONE))return false;
            if(!l.getBlockState(under).isFaceSturdy(l,under,Direction.UP)||
                !l.getBlockState(p).isAir()||!l.getBlockState(p.above()).isAir()||!l.getBlockState(p.above(2)).isAir())return false;
            if(l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.getX(),p.getZ())>feet.getY())return false;
        }
        return true;
    }
    static BlockPos choose(ServerLevel l,Vec3 center,double yaw,boolean stage,boolean preview){
        double initial=toRadians(yaw);
        int[] distances=stage?new int[]{10,13,8,16,20,25,6}:new int[]{13,16,11,20,9,23};
        for(int radius=stage?2:1;radius>=1;--radius){
            for(int dist:distances)for(int turn=0;turn<28;turn++){
                double a=initial+((turn+1)/2)*(turn%2==1?1:-1)*PI/14;
                int x=(int)floor(center.x-sin(a)*dist),z=(int)floor(center.z+cos(a)*dist);
                if(!preview && (x*x+z*z<81||x*x+z*z>74*74))continue;
                if(!l.hasChunkAt(new BlockPos(x,0,z)))continue;
                int y=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
                if(abs(center.y-y)>(stage?10:5))continue;
                BlockPos candidate=new BlockPos(x,y,z);
                if(!clear(l,candidate,radius,!preview))continue;
                if(!l.getEntitiesOfClass(EndVisitor.class,new net.minecraft.world.phys.AABB(candidate).inflate(4)).isEmpty())continue;
                if(stage){
                    var target=Vec3.atBottomCenterOf(candidate).add(0,1,0);
                    if(l.clip(new net.minecraft.world.level.ClipContext(center.add(0,1.6,0),target,
                            net.minecraft.world.level.ClipContext.Block.COLLIDER,
                            net.minecraft.world.level.ClipContext.Fluid.NONE,
                            net.minecraft.world.phys.shapes.CollisionContext.empty())).getType()!=net.minecraft.world.phys.HitResult.Type.MISS)continue;
                }
                return candidate;
            }
        }
        return null;
    }
}
