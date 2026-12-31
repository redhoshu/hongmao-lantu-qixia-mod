package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 站台按钮的服务端落点（v11）：认门、认人、认台子。
 *
 * <p>三道都过才动手：当前开的菜单得是这台台子、人得在台子够得着的地方、
 * 动作字得是这台台子认的。客户端改包只能换来一次"什么都没发生"。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaStationNet {

    private QixiaStationNet() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(QixiaStationActionPayload.TYPE,
                QixiaStationActionPayload.STREAM_CODEC, QixiaStationNet::handle);
        registrar.playToServer(QixiaDanLockPayload.TYPE,
                QixiaDanLockPayload.STREAM_CODEC, QixiaStationNet::handleLock);
    }

    private static void handleLock(QixiaDanLockPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.containerMenu instanceof QixiaDanMenu menu)) {
            return;
        }
        context.enqueueWork(() -> menu.setLockedSlot(payload.slot()));
    }

    private static void handle(QixiaStationActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        context.enqueueWork(() -> {
            String action = payload.action();
            if (action == null || action.isEmpty()) {
                return;
            }
            if (player.containerMenu instanceof QixiaBrewMenu menu) {
                QixiaBrewBlockEntity keg = menu.keg();
                if (keg != null && keg.stillValid(player)) {
                    keg.action(action, player);
                }
                return;
            }
            if (player.containerMenu instanceof QixiaStillMenu menu) {
                QixiaStillBlockEntity still = menu.still();
                if (still != null && still.stillValid(player)) {
                    still.action(action, player);
                }
                return;
            }
            if (player.containerMenu instanceof QixiaInscribeMenu menu) {
                QixiaInscribeTableBlockEntity table = menu.table();
                if (table != null && table.stillValid(player)) {
                    table.action(action, player);
                }
            }
        });
    }
}
