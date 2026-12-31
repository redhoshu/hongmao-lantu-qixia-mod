package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntities;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastRole;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * 配角客户端装配：只登记渲染器，模型层复用 {@link QixiaClientEvents#BEAST_LAYER}。
 *
 * <p>独立成一个类而不是塞进 {@code QixiaClientEvents}：配角以后会长（名录表变长、
 * 可能各带一套骨骼），把它和一整卷的渲染注册摊在同一个方法里，改一次要读三百行。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaCastClientEvents {

    private QixiaCastClientEvents() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (QixiaCastRole role : QixiaCastRole.values()) {
            event.registerEntityRenderer(QixiaCastEntities.type(role),
                    context -> new QixiaCastRenderer(context, role));
        }
        GuomanMod.LOGGER.info("[配角] {} 个配角渲染器已注册（骨骼缺位时自动退回方块兽形）",
                QixiaCastRole.values().length);
    }
}