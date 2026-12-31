package com.guoman.dimension.volumes.qixia.fx;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class QixiaFx {

    private QixiaFx() {
    }

    public static void interrupt(ServerPlayer player) {
        PacketDistributor.sendToPlayersNear(player.serverLevel(),null,player.getX(),player.getY(),player.getZ(),64.0,
                new QixiaFxPayload(player.getId(),-1,0));
    }

    public static void cast(ServerLevel level, ServerPlayer player, QixiaIdentity identity, float charge) {
        level.playSound(null,player.getX(),player.getY(),player.getZ(),SoundEvents.PLAYER_ATTACK_SWEEP,
            SoundSource.PLAYERS,.72f,.92f+.24f*charge);
        PacketDistributor.sendToPlayersNear(level,null,player.getX(),player.getY(),player.getZ(),48,
            new QixiaFxPayload(player.getId(),identity.ordinal(),charge));
    }
    public static void core(ServerLevel level,Vec3 at,int color,float scale){
        BladeSignal.shape(level,BladeSignal.HALO,at,at,color,scale,9,0);
    }
    public static void arc(ServerLevel level,Vec3 eye,Vec3 look,int color,float scale){
        var from=eye.add(0,-.36,0);
        BladeSignal.shape(level,BladeSignal.ARC,from,from.add(look.normalize().scale(1.46)),color,scale,8,4);
    }
    public static void impact(ServerLevel level,Vec3 at,int color,float strength){
        BladeSignal.shape(level,BladeSignal.HIT,at,at,color,strength,10,1);
    }
    public static void ring(ServerLevel level,Vec3 center,double radius,int count,int color,double y,float scale){
        Vec3 at=new Vec3(center.x,y,center.z);
        BladeSignal.shape(level,BladeSignal.SEAL,at,at,color,(float)radius,10,count);
    }
    public static void wall(ServerLevel level,Vec3 center,double radius,int count,int color,float scale){
        BladeSignal.shape(level,BladeSignal.WALL,center,center,color,(float)radius,14,count);
    }
}
