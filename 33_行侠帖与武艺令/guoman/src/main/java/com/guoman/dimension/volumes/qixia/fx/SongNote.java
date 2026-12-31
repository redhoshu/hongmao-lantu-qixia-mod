package com.guoman.dimension.volumes.qixia.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SongNote(int index) implements CustomPacketPayload {
    public static final Type<SongNote> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","recital_note"));
    public static final StreamCodec<ByteBuf,SongNote> CODEC=ByteBufCodecs.VAR_INT.map(SongNote::new,SongNote::index);
    @Override public Type<SongNote> type(){return TYPE;}

    public record Pluck(int player) implements CustomPacketPayload {
        public static final Type<Pluck> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","recital_pluck"));
        public static final StreamCodec<ByteBuf,Pluck> CODEC=ByteBufCodecs.VAR_INT.map(Pluck::new,Pluck::player);
        @Override public Type<Pluck> type(){return TYPE;}
    }
}
