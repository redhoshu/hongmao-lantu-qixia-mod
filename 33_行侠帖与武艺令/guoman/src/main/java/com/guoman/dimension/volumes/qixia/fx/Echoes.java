package com.guoman.dimension.volumes.qixia.fx;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import com.guoman.dimension.volumes.qixia.fx.QixiaParticles.GlowOption;
import com.guoman.dimension.volumes.qixia.fx.QixiaParticles.ShardOption;

/** Converts secondary world cues to tinted glints and chips. No actors or damage logic. */
public final class Echoes {
    private Echoes(){}
    private static final class Budget {
        long tick=Long.MIN_VALUE;
        int packets, count;
        int take(long now,int wanted){
            if(tick!=now){ tick=now; packets=96; count=240; }
            if(packets<=0||count<=0)return 0;
            int actual=Math.min(wanted,count);
            packets--; count-=actual;
            return actual;
        }
    }
    // Only accessed on the logical server thread. Budgets don't retain closed worlds.
    private static final Map<ServerLevel,Budget> budgets=new WeakHashMap<>();

    public static void send(ServerLevel level,ParticleOptions shape,double x,double y,double z,
                            int count,double dx,double dy,double dz,double speed){
        if(level.players().isEmpty()||count<0)return;
        boolean near=false;
        for(var p:level.players())if(p.distanceToSqr(x,y,z)<=34*34){near=true;break;}
        if(!near)return;
        int wanted=count<=3?Math.max(1,count):Math.min(15,2+(count+1)/2);
        int allowed=budgets.computeIfAbsent(level,k->new Budget()).take(level.getGameTime(),wanted);
        if(allowed==0)return;
        // Zero is Minecraft's single directed particle, with dx/y/z as velocity.
        level.sendParticles(style(shape),x,y,z,count==0?0:allowed,dx,dy,dz,speed);
    }
    public static void local(Level level,ParticleOptions shape,double x,double y,double z,
                             double vx,double vy,double vz){
        if(level.isClientSide())level.addParticle(style(shape),x,y,z,vx,vy,vz);
    }

    // Existing particle kinds provide the semantic key only. None reach the particle manager.
    private static ParticleOptions style(ParticleOptions shape){
        if(shape instanceof GlowOption || shape instanceof ShardOption)return shape;
        var p=shape.getType();
        if(p==ParticleTypes.SPORE_BLOSSOM_AIR)return new GlowOption(0x9de6c8,.145f,33);
        if(p==ParticleTypes.CAMPFIRE_COSY_SMOKE)return new GlowOption(0xc1d5c6,.42f,39);
        if(p==ParticleTypes.FLAME || p==ParticleTypes.SMALL_FLAME)return new GlowOption(0xff6936,.16f,10);
        if(p==ParticleTypes.LAVA)return new ShardOption(0xffaf49,.16f);
        if(p==ParticleTypes.ELECTRIC_SPARK)return new ShardOption(0x8cdaff,.175f);
        if(p==ParticleTypes.PORTAL || p==ParticleTypes.ENCHANT)return new GlowOption(0x9f9bff,.16f,17);
        if(p==ParticleTypes.SPLASH || p==ParticleTypes.FALLING_WATER)return new GlowOption(0x65caff,.125f,15);
        return new GlowOption(0xffedb2,.135f,14);
    }
}
