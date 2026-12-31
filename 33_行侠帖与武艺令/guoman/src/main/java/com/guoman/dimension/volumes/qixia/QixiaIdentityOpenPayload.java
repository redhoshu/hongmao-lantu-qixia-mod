package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 服务端 → 客户端：把「立身」界面推给玩家。
 *
 * <p>为什么不留一行聊天文本当退路：v14 之前身份轮盘是往左上角纸笺里拍七行"点我"，
 * 纸笺是纯绘制层，没有命中区，玩家点不动——就是那个"莫名其妙、没法交互"的角落。
 * 现在一律走真正的 Screen，文字稿不再出现。
 */
public record QixiaIdentityOpenPayload() implements CustomPacketPayload {

    public static final QixiaIdentityOpenPayload INSTANCE = new QixiaIdentityOpenPayload();

    public static final CustomPacketPayload.Type<QixiaIdentityOpenPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_identity_open"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaIdentityOpenPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
