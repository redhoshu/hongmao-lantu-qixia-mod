package com.guoman.dimension.volumes.qixia.prologue;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The client may only finish or skip its own opening reel. The server owns every later stage. */
@EventBusSubscriber(modid="guoman")
public record EndCurtain(int actor,long start) implements CustomPacketPayload {
    public static final Type<EndCurtain> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","end_curtain"));
    private static final StreamCodec<RegistryFriendlyByteBuf,EndCurtain> CODEC=StreamCodec.composite(
        ByteBufCodecs.VAR_INT,EndCurtain::actor,ByteBufCodecs.VAR_LONG,EndCurtain::start,EndCurtain::new);
    @Override public Type<EndCurtain> type(){return TYPE;}
    @SubscribeEvent public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToServer(TYPE,CODEC,(message,context)->{
            if(context.player() instanceof ServerPlayer p)EndVow.next(p,message.actor,message.start);
        });
    }
}