package com.guoman.dimension.volumes.qixia;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public record FlightState(int entity, int blade) implements CustomPacketPayload {
    public static final Type<FlightState> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","flight_state"));
    public Type<FlightState> type(){return TYPE;}
    public static final StreamCodec<RegistryFriendlyByteBuf,FlightState> CODEC=StreamCodec.composite(
            ByteBufCodecs.VAR_INT,FlightState::entity,ByteBufCodecs.VAR_INT,FlightState::blade,FlightState::new);
    public static FlightState of(ServerPlayer p){
        var who=QixiaPlayerData.identity(p);
        return new FlightState(p.getId(),QixiaSwordFlight.flying(p)?(who==null?0:who.ordinal()):-1);
    }
    public static void sync(ServerPlayer p) {
        if (p.connection!=null) PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,of(p));
    }
}
