package com.guoman.dimension.volumes.qixia.fx;

import com.guoman.dimension.volumes.qixia.combat.BladePath;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** One server-signed-off footwork plan per skill. No client-provided coordinates, hit or damage. */
public record RiseSignal(ResourceLocation world,long start,int caster,String art,Vec3 feet,Vec3 forward,
                         float height,int ticks,List<Mark> marks) implements CustomPacketPayload {
    public record Mark(int id,Vec3 start){}
    public static final Type<RiseSignal> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","blade_path"));
    @Override public Type<RiseSignal> type(){return TYPE;}
    public static final StreamCodec<RegistryFriendlyByteBuf,RiseSignal> CODEC=new StreamCodec<>() {
        public void encode(RegistryFriendlyByteBuf b,RiseSignal v){
            b.writeResourceLocation(v.world);b.writeLong(v.start);b.writeVarInt(v.caster);b.writeUtf(v.art,96);
            b.writeVec3(v.feet);b.writeVec3(v.forward);b.writeFloat(v.height);b.writeVarInt(v.ticks);
            b.writeByte(v.marks.size());
            for(var mark:v.marks){b.writeVarInt(mark.id);b.writeVec3(mark.start);}
        }
        public RiseSignal decode(RegistryFriendlyByteBuf b){
            var world=b.readResourceLocation();long start=b.readLong();int actor=b.readVarInt();String id=b.readUtf(96);
            Vec3 feet=b.readVec3(),forward=b.readVec3();float height=b.readFloat();int ticks=b.readVarInt();
            int n=b.readUnsignedByte();
            if(n>5)throw new IllegalArgumentException("Too many targets");
            var points=new java.util.ArrayList<Mark>(n);
            for(int i=0;i<n;i++)points.add(new Mark(b.readVarInt(),b.readVec3()));
            return new RiseSignal(world,start,actor,id,feet,forward,height,ticks,List.copyOf(points));
        }
    };
    public RiseSignal cancel(){return new RiseSignal(world,start,caster,art,feet,forward,0,0,List.of());}
    public LivingEntity target(int index,LivingEntity p){
        if(marks.isEmpty())return null;
        int id=marks.get(index%marks.size()).id;
        if(id<0||!(p.level().getEntity(id) instanceof LivingEntity e)||!e.isAlive()||e.isSpectator()||
                e.distanceToSqr(p)>19*19)return null;
        return e;
    }
    public Vec3 spot(int index,LivingEntity p){
        var enemy=target(index,p);
        var origin=marks.get(index%marks.size()).start;
        if(enemy==null)return origin;
        return origin.add(BladePath.capped(enemy.position().subtract(origin),2.4));
    }
}
