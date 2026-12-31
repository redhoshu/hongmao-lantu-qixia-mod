package com.guoman.dimension.volumes.qixia.chord;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class SwordPackets {
    private SwordPackets(){}
    /** The client cannot send positions, target IDs, counts, health, time or sword data. */
    public record Intent(byte action,int group) implements CustomPacketPayload {
        static final Type<Intent> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,"chord_key"));
        public Type<Intent> type(){return TYPE;}
        public static final StreamCodec<RegistryFriendlyByteBuf,Intent> CODEC=StreamCodec.composite(
            ByteBufCodecs.BYTE,Intent::action, ByteBufCodecs.VAR_INT,Intent::group,Intent::new);
    }
    public record Seat(int actor,int sword,Vec3 from, Vec3 feet){}
    public record Frame(ResourceLocation world,byte kind,int group,int age,int target,String name,
                        Vec3 aim, Vec3 sky, float heading, boolean guarding, List<Seat> seats) implements CustomPacketPayload {
        static final Type<Frame> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,"chord_ring"));
        public Type<Frame> type(){return TYPE;}
        public int index(int actor){
            for(int i=0;i<seats.size();i++)if(seats.get(i).actor()==actor)return i;
            return -1;
        }
        public static final StreamCodec<RegistryFriendlyByteBuf,Frame> CODEC=new StreamCodec<>(){
            public void encode(RegistryFriendlyByteBuf b,Frame f) {
                b.writeResourceLocation(f.world); b.writeByte(f.kind);b.writeVarInt(f.group);b.writeVarInt(f.age);
                b.writeVarInt(f.target); b.writeUtf(f.name,128);b.writeVec3(f.aim);b.writeVec3(f.sky);
                b.writeFloat(f.heading); b.writeBoolean(f.guarding);
                b.writeByte(f.seats.size());
                for(Seat p:f.seats){
                    b.writeVarInt(p.actor);b.writeByte(p.sword);b.writeVec3(p.from);b.writeVec3(p.feet);
                }
            }
            public Frame decode(RegistryFriendlyByteBuf b) {
                var id=b.readResourceLocation();byte kind=b.readByte();int group=b.readVarInt(), age=b.readVarInt();
                int target=b.readVarInt(); String name=b.readUtf(128);Vec3 aim=b.readVec3(),sky=b.readVec3();
                float heading=b.readFloat();boolean guard=b.readBoolean();int count=b.readUnsignedByte();
                if(count>Chord.LIMIT)throw new IllegalArgumentException("Too many sword seats");
                List<Seat> seats=new ArrayList<>(count);
                for(int i=0;i<count;i++)seats.add(new Seat(b.readVarInt(),b.readUnsignedByte(),b.readVec3(),b.readVec3()));
                return new Frame(id,kind,group,age,target,name,aim,sky,heading,guard,List.copyOf(seats));
            }
        };
    }
    @SubscribeEvent public static void network(RegisterPayloadHandlersEvent event){
        var registrar=event.registrar("1");
        registrar.playToServer(Intent.TYPE,Intent.CODEC,(msg,ctx)->{
            if(ctx.player() instanceof ServerPlayer p)ctx.enqueueWork(()->Gathering.key(p,msg));
        });
        registrar.playToClient(Frame.TYPE,Frame.CODEC,(msg,ctx)->{
            if(FMLEnvironment.dist==Dist.CLIENT)ctx.enqueueWork(()->com.guoman.dimension.client.chord.GatherView.receive(msg));
        });
    }
}
