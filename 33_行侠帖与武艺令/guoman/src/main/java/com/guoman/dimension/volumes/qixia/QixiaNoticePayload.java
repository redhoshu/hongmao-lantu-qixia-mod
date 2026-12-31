package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 一条纸笺通知：只带"写什么"与"按什么颜色写"。
 *
 * <p>为什么不做成聊天消息：聊天栏是全局的、会留底、会被刷走，玩家打一场剑要看十几行。
 * 通知条是在屏幕左上角飘一下的纸笺，看过就散，不占聊天历史。
 *
 * <p>文案与颜色都在服务端算好，客户端只负责画——客户端改包也伪造不出"你赢了"。
 */
public record QixiaNoticePayload(String text, int color) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaNoticePayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_notice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaNoticePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, QixiaNoticePayload::text,
                    ByteBufCodecs.VAR_INT, QixiaNoticePayload::color,
                    QixiaNoticePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
