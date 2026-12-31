package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 锻造台按钮的服务端落点。
 *
 * <p>三重校验：人得是服务端玩家、当前打开的菜单得是锻造台、台子得够得着。
 * 都过了才执行——客户端改包也没法隔空锻剑。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaForgeNet {

    private QixiaForgeNet() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(QixiaForgeActionPayload.TYPE,
                QixiaForgeActionPayload.STREAM_CODEC, QixiaForgeNet::handle);
        registrar.playToServer(QixiaForgeLockPayload.TYPE,
                QixiaForgeLockPayload.STREAM_CODEC, QixiaForgeNet::handleLock);
    }

    private static void handleLock(QixiaForgeLockPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.containerMenu instanceof QixiaForgeMenu menu)) {
            return;
        }
        context.enqueueWork(() -> menu.setLockedSlot(payload.slot()));
    }

    private static void handle(QixiaForgeActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.containerMenu instanceof QixiaForgeMenu menu)) {
            return;
        }
        context.enqueueWork(() -> {
            QixiaForgeBlockEntity forge = menu.forge();
            if (forge == null || !forge.stillValid(player)) {
                return;
            }
            // 锁住的那一格，台子自己也不动它：料槽锁着就不许「投料」，件位锁着就不许「开刃」。
            // 不然锁只挡住玩家这半边，一点按钮料还是被吸走，锁就成了摆设。
            int lock = menu.lockedSlot();
            String action = payload.action();
            if ((lock == 0 && "feed".equals(action)) || (lock > 0 && "assemble".equals(action))) {
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal("那一格锁着，先点左上那把锁解开。"), true);
                return;
            }
            forge.action(action, player);
        });
    }
}
