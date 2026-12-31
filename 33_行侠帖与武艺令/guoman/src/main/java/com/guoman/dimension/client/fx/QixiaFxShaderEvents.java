package com.guoman.dimension.client.fx;

import com.guoman.dimension.GuomanMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** Registers the shader-backed sword-light pipeline copied from the trigger-performance package. */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaFxShaderEvents {
    private QixiaFxShaderEvents() {}

    @SubscribeEvent
    public static void shaders(RegisterShadersEvent event) {
        QixiaSwordLight.register(event);
        LastSun.register(event);
    }
}
