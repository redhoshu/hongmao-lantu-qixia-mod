package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 金丹炉左上那把锁 → 服务端（v16.17）。
 *
 * <p>和锻造台那把是两套：丹炉能锁的是三味药与炭槽（0..3），成丹槽不锁——出了丹就该拿走。
 * 锁态同样落成菜单数据槽，服务端说了算。
 */
public record QixiaDanLockPayload(int slot) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<QixiaDanLockPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_dan_lock"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaDanLockPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, QixiaDanLockPayload::slot,
                    QixiaDanLockPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
