package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 木桩面板上那个「练习 / 反击」开关 → 服务端（v16.49）。
 *
 * <p>只传一个布尔：true 是要它反击。防不了隔空点——服务端收到后先看玩家手上打开的
 * 到底是不是木桩面板，不是就丢掉。
 */
public record QixiaDummyModePayload(boolean counter) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaDummyModePayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_dummy_mode"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaDummyModePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, QixiaDummyModePayload::counter,
                    QixiaDummyModePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}