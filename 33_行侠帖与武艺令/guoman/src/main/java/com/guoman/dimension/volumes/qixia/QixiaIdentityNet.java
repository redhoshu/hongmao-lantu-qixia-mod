package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 「立身」界面的两条包：一条推屏幕，一条收选择。
 *
 * <p>客户端只发 id、不收规则；能不能选、选了给什么，全在服务端 {@link QixiaIdentityService} 判。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaIdentityNet {

    private QixiaIdentityNet() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(QixiaIdentityOpenPayload.TYPE,
                QixiaIdentityOpenPayload.STREAM_CODEC, QixiaIdentityNet::handleOpen);
        registrar.playToServer(QixiaIdentityChoosePayload.TYPE,
                QixiaIdentityChoosePayload.STREAM_CODEC, QixiaIdentityNet::handleChoose);
    }

    private static void handleOpen(QixiaIdentityOpenPayload payload, IPayloadContext context) {
        // 只有客户端 JVM 才碰 GUI 类；服务端注册时这段不会被执行，类也不会被解析
        if (FMLEnvironment.dist == Dist.CLIENT) {
            context.enqueueWork(com.guoman.dimension.client.QixiaIdentityScreen::open);
        }
    }

    private static void handleChoose(QixiaIdentityChoosePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        context.enqueueWork(() -> QixiaIdentityService.choose(player, payload.id()));
    }
}
