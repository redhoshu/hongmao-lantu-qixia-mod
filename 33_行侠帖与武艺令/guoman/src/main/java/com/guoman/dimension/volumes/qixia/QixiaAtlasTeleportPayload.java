package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 山河图点选传送：客户端只发"我想去哪一座"，能不能去由服务端说了算。
 *
 * <p>校验三项：必须在次元内、目标环的雾障已开、传送冷却已过。
 * 不做客户端预测——否则会出现"图上传过去了、人还站在原地"。
 */
public record QixiaAtlasTeleportPayload(String path) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaAtlasTeleportPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_atlas_tp"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaAtlasTeleportPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, QixiaAtlasTeleportPayload::path,
                    QixiaAtlasTeleportPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
