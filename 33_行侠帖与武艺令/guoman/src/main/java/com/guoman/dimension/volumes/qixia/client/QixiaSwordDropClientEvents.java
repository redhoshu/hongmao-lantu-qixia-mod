package com.guoman.dimension.volumes.qixia.client;

import com.guoman.dimension.GuomanMod;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * 把掉落物实体的渲染换成七剑专用版（v16.1）。
 *
 * <p>ITEM 是原版实体类型，这里直接覆盖它的渲染器：
 * {@code EntityRenderers.register} 在 NeoForge 里是 put 语义，重复注册就是替换，不会抛异常。
 *
 * <p>顺手先注册一次原版 {@link ItemEntityRenderer}，作用是逼 {@code EntityRenderers} 的静态块先跑完
 * （原版在静态块里登记 ITEM），这样后面那次 put 一定落在静态块之后，不会被原版反盖回去。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaSwordDropClientEvents {

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        EntityRenderers.register(EntityType.ITEM, ItemEntityRenderer::new);
        event.registerEntityRenderer(EntityType.ITEM, QixiaSwordDropRenderer::new);
    }

    private QixiaSwordDropClientEvents() {
    }
}
