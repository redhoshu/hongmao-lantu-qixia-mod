package com.guoman.dimension.volumes.qixia.fx;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * One stroke per accepted move. ticks > 0 = windup, 0 = release, -1 = cancel,
 * -2 = ordinary strike animation only. On release a negative power means a cast
 * without a confirmed hit (use abs(power) for intensity). Wire layout unchanged.
 */
public record StrokePayload(int caster,String art,int owner,float power,int ticks,Vec3 end) implements CustomPacketPayload {
    public static final Type<StrokePayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","qixia_stroke"));
    public Type<StrokePayload> type(){ return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf,StrokePayload> CODEC=new StreamCodec<>(){
        public void encode(RegistryFriendlyByteBuf b,StrokePayload p){
            b.writeVarInt(p.caster);b.writeUtf(p.art,96);b.writeVarInt(p.owner);b.writeFloat(p.power);
            b.writeVarInt(p.ticks);b.writeDouble(p.end.x);b.writeDouble(p.end.y);b.writeDouble(p.end.z);
        }
        public StrokePayload decode(RegistryFriendlyByteBuf b){
            return new StrokePayload(b.readVarInt(),b.readUtf(96),b.readVarInt(),b.readFloat(),b.readVarInt(),
                new Vec3(b.readDouble(),b.readDouble(),b.readDouble()));
        }
    };
    public static void send(ServerPlayer player,String skill,int owner,float charge,int ticks,Vec3 pos){
        new StrokePayload(player.getId(),skill,owner,charge,ticks,pos).broadcast(player.serverLevel(),player.position());
    }

    public void broadcast(ServerLevel level,Vec3 center){
        PacketDistributor.sendToPlayersNear(level,null,center.x,center.y,center.z,48,this);
    }
}
