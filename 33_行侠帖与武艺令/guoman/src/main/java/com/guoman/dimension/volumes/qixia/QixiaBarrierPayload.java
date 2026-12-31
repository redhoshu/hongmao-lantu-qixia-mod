package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 光幕状态：我这一刻在不在幕里、幕上写的是哪一句话。
 *
 * <p>只给客户端画用，不带任何判定——判定在 {@link QixiaBarrier}，客户端改包也解不开锁。
 */
public record QixiaBarrierPayload(boolean inside, String text) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaBarrierPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_barrier"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaBarrierPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, QixiaBarrierPayload::inside,
                    ByteBufCodecs.STRING_UTF8, QixiaBarrierPayload::text,
                    QixiaBarrierPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
