package com.guoman.dimension.net;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 真气条：服务端把内力值同步给客户端，画成饱食度那种分段小图标。
 *
 * <p>以前这条是 {@code displayClientMessage} 打的字符条（"██████░░░░"），中屏一行绿块，
 * 既挡视线又不像正文 HUD。现在只传两个数字，画在饱食度上面那一行。
 */
public record QixiaQiPayload(int qi, int max) implements CustomPacketPayload {

    public static final Type<QixiaQiPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_qi"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QixiaQiPayload> STREAM =
            new StreamCodec<>() {
                @Override
                public QixiaQiPayload decode(RegistryFriendlyByteBuf buf) {
                    return new QixiaQiPayload(buf.readVarInt(), buf.readVarInt());
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, QixiaQiPayload payload) {
                    buf.writeVarInt(payload.qi);
                    buf.writeVarInt(payload.max);
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** 注册包（主总线事件）。 */
    @EventBusSubscriber(modid = GuomanMod.MOD_ID)
    public static final class Register {

        private Register() {
        }

        @SubscribeEvent
        public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("3");
            registrar.playToClient(TYPE, STREAM, (payload, context) -> context.enqueueWork(() -> {
                if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
                    com.guoman.dimension.client.QixiaQiHud.accept(payload.qi, payload.max);
                }
            }));
        }
    }
}
