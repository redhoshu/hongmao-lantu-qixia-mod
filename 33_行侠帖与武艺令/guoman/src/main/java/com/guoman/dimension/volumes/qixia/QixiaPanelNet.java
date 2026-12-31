package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 纸界面的按钮入口：两道校验后再交给 {@link QixiaPanels}。
 *
 * <p>校验一：当前开着的真的是纸界面（防止别处伪造一个包白拿书）；
 * 校验二：动作字只认前缀白名单，不认的一律丢掉。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaPanelNet {

    private QixiaPanelNet() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(QixiaPanelActionPayload.TYPE,
                QixiaPanelActionPayload.STREAM_CODEC, QixiaPanelNet::handle);
    }

    private static void handle(QixiaPanelActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        context.enqueueWork(() -> {
            if (!(player.containerMenu instanceof QixiaPanelMenu)) {
                return;
            }
            QixiaPanels.handle(player, payload.action());
        });
    }
}
