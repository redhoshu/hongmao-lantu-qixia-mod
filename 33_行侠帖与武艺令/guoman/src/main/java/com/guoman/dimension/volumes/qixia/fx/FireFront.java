package com.guoman.dimension.volumes.qixia.fx;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.UUID;

/** Reliable server -> nearby observers. A negative age cancels this particular cast.
 * The caster doesn't need to be tracked by the client for the canopy to be visible. */
public record FireFront(ResourceLocation dimension, UUID caster, long start, int age, Vec3 eye, Vec3 contact, int charge)
        implements CustomPacketPayload {
    public FireFront(ResourceLocation world,UUID actor,long start,int age,Vec3 origin,Vec3 target){
        this(world,actor,start,age,origin,target,0);
    }
    public static final int VIEW=640;
    public static final Type<FireFront> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","fire_front"));
    @Override public Type<FireFront> type(){return TYPE;}
    public static final StreamCodec<RegistryFriendlyByteBuf,FireFront> CODEC=new StreamCodec<>() {
        @Override public void encode(RegistryFriendlyByteBuf buf,FireFront value){
            buf.writeResourceLocation(value.dimension);
            buf.writeUUID(value.caster);
            buf.writeLong(value.start);
            buf.writeByte(value.age+1);
            buf.writeVec3(value.eye);buf.writeVec3(value.contact);buf.writeByte(value.charge);
        }
        @Override public FireFront decode(RegistryFriendlyByteBuf buf){
            return new FireFront(buf.readResourceLocation(),buf.readUUID(),buf.readLong(),
                    buf.readUnsignedByte()-1,buf.readVec3(),buf.readVec3(),buf.readUnsignedByte());
        }
    };
    public void send(ServerLevel world){
        for(var viewer:world.players()){
            double x=viewer.getX()-eye.x, z=viewer.getZ()-eye.z;
            if(age<0 || x*x+z*z<=VIEW*VIEW)PacketDistributor.sendToPlayer(viewer,this);
        }
    }
}
