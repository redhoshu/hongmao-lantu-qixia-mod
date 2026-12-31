package com.guoman.dimension.volumes.qixia.fx;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** One release, one impact. Range exceeds entity tracking, so observers don't need the caster loaded. */
public record FireCut(ResourceLocation dimension, int actor, long strike, int travel, Vec3 blade, Vec3 target,
                      boolean impact) implements CustomPacketPayload {
    public static final Type<FireCut> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","last_sun"));
    public Type<FireCut> type(){return TYPE;}
    public static final StreamCodec<RegistryFriendlyByteBuf,FireCut> CODEC=new StreamCodec<>(){
        @Override public void encode(RegistryFriendlyByteBuf b, FireCut p){
            b.writeResourceLocation(p.dimension);b.writeVarInt(p.actor);b.writeLong(p.strike);b.writeVarInt(p.travel);
            b.writeVec3(p.blade);b.writeVec3(p.target);b.writeBoolean(p.impact);
        }
        @Override public FireCut decode(RegistryFriendlyByteBuf b){
            return new FireCut(b.readResourceLocation(),b.readVarInt(),b.readLong(),b.readVarInt(),
                    b.readVec3(),b.readVec3(),b.readBoolean());
        }
    };
    public void broadcast(ServerLevel level){
        PacketDistributor.sendToPlayersNear(level,null,target.x,target.y,target.z,224,this);
    }
}
