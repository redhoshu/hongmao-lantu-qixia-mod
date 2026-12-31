package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 木桩报数包（v16.19）：服务端判完这一下，才让客户端在桩顶飘那个数字。
 *
 * <p>只发给出手的那个人——别人打桩不需要看见你的伤害，省得场上飘一片字。
 */
public record QixiaHitPayload(float x, float y, float z, float damage) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaHitPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_hit"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaHitPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT, QixiaHitPayload::x,
                    ByteBufCodecs.FLOAT, QixiaHitPayload::y,
                    ByteBufCodecs.FLOAT, QixiaHitPayload::z,
                    ByteBufCodecs.FLOAT, QixiaHitPayload::damage,
                    QixiaHitPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
