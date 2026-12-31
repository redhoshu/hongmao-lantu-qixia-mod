package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 锻造台界面按钮 → 服务端。
 *
 * <p>只发一个动作名（feed / hammer / assemble / take），不带物品、不带坐标：
 * 服务端从玩家当前打开的菜单里拿方块实体，坐标与料件都以服务端那份为准。
 */
public record QixiaForgeActionPayload(String action) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaForgeActionPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_forge_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaForgeActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, QixiaForgeActionPayload::action,
                    QixiaForgeActionPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
