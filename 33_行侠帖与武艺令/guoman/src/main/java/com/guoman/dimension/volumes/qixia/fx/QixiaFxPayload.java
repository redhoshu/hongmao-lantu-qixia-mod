package com.guoman.dimension.volumes.qixia.fx;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 剑光包：服务端判完"这一招放出去了"，才让客户端画弧光与镜头冲击。
 *
 * <p>不在客户端自己预测，是因为冷却和内力都在服务端——预测会出现"明明没放出去却闪了一道剑光"。
 */
public record QixiaFxPayload(int entityId, int identity, float charge) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaFxPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_fx"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaFxPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, QixiaFxPayload::entityId,
                    ByteBufCodecs.VAR_INT, QixiaFxPayload::identity,
                    ByteBufCodecs.FLOAT, QixiaFxPayload::charge,
                    QixiaFxPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
