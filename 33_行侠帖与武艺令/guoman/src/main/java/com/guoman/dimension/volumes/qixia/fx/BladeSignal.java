package com.guoman.dimension.volumes.qixia.fx;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Describes a world-space stroke, never an authority to hurt an actor. */
public record BladeSignal(int kind,int actor,int target,int color,int accent,Vec3 start,Vec3 end,
                          float scale,int life,int variation) implements CustomPacketPayload {
    public static final int CUT=1,HIT=2,BIND=3,BLOCK=4,CRUSH=5,HALO=6,SEAL=7,WALL=8,
        FOCUS=9,FADE=10,RISE=11,CAST=12,ARC=13,STRINGS=14,REVERSE=15,HEAVY=16,THUNDERBOMB=17;
    public static final Type<BladeSignal> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","blade_light"));
    public Type<BladeSignal> type(){return TYPE;}
    public static final StreamCodec<RegistryFriendlyByteBuf,BladeSignal> CODEC=new StreamCodec<>(){
        public void encode(RegistryFriendlyByteBuf b,BladeSignal m){
            b.writeByte(m.kind);b.writeVarInt(m.actor);b.writeVarInt(m.target);b.writeInt(m.color);b.writeInt(m.accent);
            b.writeVec3(m.start);b.writeVec3(m.end);b.writeFloat(m.scale);b.writeVarInt(m.life);b.writeInt(m.variation);
        }
        public BladeSignal decode(RegistryFriendlyByteBuf b){
            return new BladeSignal(b.readUnsignedByte(),b.readVarInt(),b.readVarInt(),b.readInt(),b.readInt(),
                b.readVec3(),b.readVec3(),b.readFloat(),b.readVarInt(),b.readInt());
        }
    };
    public static int color(ItemStack item){
        String id=BuiltInRegistries.ITEM.getKey(item.getItem()).getPath();
        if(id.equals("qixia_xuanfeng_axe"))return 0xffaa3a;
        if(id.contains("changhong"))return InkPath.FIRE.tint;
        if(id.contains("bingpo"))return InkPath.ICE.tint;
        if(id.contains("yuhua"))return InkPath.RAIN.tint;
        if(id.contains("ziyun"))return InkPath.PURPLE.tint;
        if(id.contains("benlei"))return InkPath.THUNDER.tint;
        if(id.contains("qingguang"))return InkPath.FLASH.tint;
        if(id.contains("xuanfeng")||id.contains("zhu_jian"))return InkPath.WIND.tint;
        if(id.contains("shexing")||id.contains("mo_dao"))return InkPath.SHADOW.tint;
        if(id.contains("liuxing")||item.getItem() instanceof MaceItem)return 0xff8446;
        if(item.getItem() instanceof AxeItem)return 0xffb443;
        if(item.getItem() instanceof ProjectileWeaponItem||id.contains("bow"))return 0x5ddcaa;
        return 0x72baff;
    }
    public static int typeOf(ItemStack item){
        String name=BuiltInRegistries.ITEM.getKey(item.getItem()).getPath();
        if(name.contains("staff"))return 1;
        if(name.contains("liuxing")||item.getItem() instanceof MaceItem)return 2;
        if(name.contains("bow")||item.getItem() instanceof ProjectileWeaponItem)return 3;
        if(item.getItem() instanceof AxeItem||name.contains("mo_dao"))return 4;
        if(name.contains("fei_dao")||item.getItem() instanceof TridentItem)return 5;
        return 0;
    }
    public static void emit(LivingEntity source,LivingEntity target,int kind){
        if(!(source.level() instanceof ServerLevel level))return;
        if(target!=null&&target.level()!=level)return;
        var held=source.getMainHandItem();
        if(source.swinging&&source.swingingArm!=null)held=source.getItemInHand(source.swingingArm);
        if(held.isEmpty())held=source.getOffhandItem();
        Vec3 base=source.position().add(0,source.getBbHeight()*.55,0);
        Vec3 facing=source.getLookAngle().normalize();
        Vec3 aim=target==null?base.add(facing.scale(1.55)):target.position().add(0,target.getBbHeight()*.56,0);
        Vec3 dir=aim.subtract(base).normalize();
        if(dir.lengthSqr()<.01)dir=facing;
        int hue=color(held);
        double range=Math.clamp(aim.distanceTo(base),.8,2.8);
        boolean bind=kind==BIND||kind==BLOCK;
        Vec3 point=kind==CUT?base.add(dir.scale(Math.clamp(range*.82,1.03,1.89))):
            bind?base.lerp(aim,kind==BIND?.5:.65):aim.subtract(dir.scale(target==null?.08:target.getBbWidth()*.31));
        int contrast=target!=null&&bind?color(target.getMainHandItem()):0xffc155;
        if(contrast==hue)contrast=0xffbe50;
        int seed=(source.getId()*31+(int)level.getGameTime())*8+typeOf(held);
        float radius=Math.clamp(source.getBbHeight()/1.76f,.72f,1.3f);
        new BladeSignal(kind,source.getId(),target==null?-1:target.getId(),hue,contrast,base,point,radius,
                kind==CUT?8:kind==HIT?9:13,seed).send(level);
    }
    public static void shape(ServerLevel level,int kind,Vec3 a,Vec3 b,int rgb,float scale,int ticks,int variation){
        new BladeSignal(kind,-1,-1,rgb&0xffffff,0xffdf96,a,b,Math.clamp(scale,.08f,32f),Math.clamp(ticks,2,60),variation).send(level);
    }
    public void send(ServerLevel level){
        if(!Double.isFinite(start.lengthSqr()+end.lengthSqr())||!Float.isFinite(scale))return;
        PacketDistributor.sendToPlayersNear(level,null,end.x,end.y,end.z,48+Math.min(12,scale),this);
    }
}
