package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 纸界面上的按钮：只上行一个动作字，例如 {@code duel:hongmao}、{@code art:lanmao}。
 *
 * <p>客户端能做的仅此而已——它说"我想请战"，办不办是服务端的事。
 */
public record QixiaPanelActionPayload(String action) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaPanelActionPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_panel_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaPanelActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, QixiaPanelActionPayload::action,
                    QixiaPanelActionPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
