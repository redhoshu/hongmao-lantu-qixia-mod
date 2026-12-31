package com.guoman.dimension.volumes.qixia.fx;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Wave lifetimes are evaluated by the viewer. No server tick list. */
public final class QixiaWave {
    private QixiaWave(){}
    public static void groundRing(ServerLevel level,Vec3 c,int rgb,double r,int life,float scale){
        BladeSignal.shape(level,BladeSignal.SEAL,c,c,rgb,(float)r,life,-1);
    }
    public static void verticalRing(ServerLevel level,Vec3 c,int rgb,double r,int life,float scale){
        BladeSignal.shape(level,BladeSignal.RISE,c,c,rgb,(float)r,life,0);
    }
    public static void gather(ServerLevel level,Vec3 c,int rgb,double r,int life,float scale){
        BladeSignal.shape(level,BladeSignal.FOCUS,c,c,rgb,(float)r,life,0);
    }
    public static void cone(ServerLevel level,Vec3 c,Vec3 dir,int rgb,double r,int life,float scale){
        BladeSignal.shape(level,BladeSignal.CAST,c,c.add(dir.normalize().scale(r)),rgb,scale,life,0);
    }
}
