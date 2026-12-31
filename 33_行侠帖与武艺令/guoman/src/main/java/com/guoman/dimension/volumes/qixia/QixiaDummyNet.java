package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 木桩面板的服务端落点（v16.49）。
 *
 * <p>两道门：人得是服务端玩家、当前打开的菜单得是木桩面板。都过了才动桩子——
 * 客户端改包也切不了别人的木桩。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaDummyNet {

    private QixiaDummyNet() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(QixiaDummyModePayload.TYPE,
                QixiaDummyModePayload.STREAM_CODEC, QixiaDummyNet::handleMode);
    }

    private static void handleMode(QixiaDummyModePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.containerMenu instanceof QixiaDummyMenu menu)) {
            return;
        }
        context.enqueueWork(() -> {
            QixiaTrainingDummy dummy = menu.dummy();
            if (dummy == null || !dummy.isAlive() || player.distanceToSqr(dummy) > 64.0D) {
                return;
            }
            dummy.setCounterMode(payload.counter());
        });
    }
}