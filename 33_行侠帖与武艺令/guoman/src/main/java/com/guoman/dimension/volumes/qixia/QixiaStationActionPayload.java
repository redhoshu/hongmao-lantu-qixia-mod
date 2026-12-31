package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 酒坊与铭剑台共用的按钮包（v11）。
 *
 * <p>只上行一个动作字。开的是哪张界面，由服务端从 {@code containerMenu} 上认，
 * 所以一张包能伺候几台不同的台子，客户端不必知道自己在点谁。
 */
public record QixiaStationActionPayload(String action) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaStationActionPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_station_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaStationActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, QixiaStationActionPayload::action,
                    QixiaStationActionPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
