package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 锻造台左上那把锁 → 服务端（v16.17）。
 *
 * <p>只发一个"要锁哪一格"的编号：-1 表示解锁，0..4 是料槽与四个件位。
 * 锁的状态不放客户端自己记——锁住了能不能拿、能不能放，得服务端说了算，
 * 否则改个包就能把锁住的件抽走。
 */
public record QixiaForgeLockPayload(int slot) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaForgeLockPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_forge_lock"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaForgeLockPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, QixiaForgeLockPayload::slot,
                    QixiaForgeLockPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
