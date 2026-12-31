package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 御剑按键包（v16.20）：客户端按下「御剑」键 → 服务端起 / 收。
 *
 * <p>只发送起剑或收剑意向，状态全在服务端，谁也没法打包票说自己学会了。
 */
public record QixiaFlightPayload(boolean requested) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaFlightPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,
                    "qixia_flight"));

    public static final StreamCodec<ByteBuf, QixiaFlightPayload> STREAM_CODEC =
            net.minecraft.network.codec.ByteBufCodecs.BOOL.map(QixiaFlightPayload::new,QixiaFlightPayload::requested);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
