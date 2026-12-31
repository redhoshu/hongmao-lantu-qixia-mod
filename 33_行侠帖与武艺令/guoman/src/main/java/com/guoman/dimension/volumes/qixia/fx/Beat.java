package com.guoman.dimension.volumes.qixia.fx;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server -> client only. A beat is a visual cue, never an authority to damage or grant rewards. */
public record Beat(int kind,int actor,int target,int ticks,int value,String label,String line) implements CustomPacketPayload {
    public static final int HIT=0, BREAK=1, BEGIN=2, END=3, STOP=4, WIND=5, RELAX=6, SCENE=7, GUARD=8, READY=9, ART=10, FORMATION=11;
    public static final Type<Beat> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","combat_beat"));
    public Type<Beat> type(){return TYPE;}
    public static final StreamCodec<RegistryFriendlyByteBuf,Beat> CODEC=new StreamCodec<>(){
        public void encode(RegistryFriendlyByteBuf b,Beat v){
            b.writeVarInt(v.kind);b.writeVarInt(v.actor);b.writeVarInt(v.target);
            b.writeVarInt(v.ticks);b.writeVarInt(v.value);b.writeUtf(v.label,96);b.writeUtf(v.line,180);
        }
        public Beat decode(RegistryFriendlyByteBuf b){
            return new Beat(b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readUtf(96),b.readUtf(180));
        }
    };
    public static void around(int kind,Entity src,Entity dst,int time,int value,String title,String line){
        if(src.level() instanceof ServerLevel level)
            PacketDistributor.sendToPlayersNear(level,null,src.getX(),src.getY(),src.getZ(),42,
                new Beat(kind,src.getId(),dst==null?-1:dst.getId(),time,value,title,line));
    }
    public static void tell(ServerPlayer p,int kind,Entity target,int time,int value,String title,String line){
        if(!(p instanceof net.neoforged.neoforge.common.util.FakePlayer) && !p.isRemoved())
            PacketDistributor.sendToPlayer(p,new Beat(kind,p.getId(),target==null?-1:target.getId(),time,value,title,line));
    }
}
