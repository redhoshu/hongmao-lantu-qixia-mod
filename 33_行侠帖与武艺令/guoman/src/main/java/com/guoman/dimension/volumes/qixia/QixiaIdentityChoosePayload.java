package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 客户端 → 服务端：玩家在「立身」界面里点了哪一张卡。
 *
 * <p>只带一个 id，能选什么、选了给什么，全在 {@link QixiaIdentityService} 里定：
 * 客户端不长脑子，改规则不用重发客户端。{@code bandit} 是"投恶贼帮众"那张卡。
 */
public record QixiaIdentityChoosePayload(String id) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaIdentityChoosePayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_identity_choose"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaIdentityChoosePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, QixiaIdentityChoosePayload::id,
                    QixiaIdentityChoosePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
