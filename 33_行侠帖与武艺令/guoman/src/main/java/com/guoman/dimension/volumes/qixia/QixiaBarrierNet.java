package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 光幕包的投递口：服务端算"在不在幕里"，客户端只管画。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaBarrierNet {

    private QixiaBarrierNet() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(QixiaBarrierPayload.TYPE,
                QixiaBarrierPayload.STREAM_CODEC, QixiaBarrierNet::handle);
    }

    private static void handle(QixiaBarrierPayload payload, IPayloadContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            context.enqueueWork(() -> com.guoman.dimension.client.QixiaBarrierHud.update(payload));
        }
    }
}
