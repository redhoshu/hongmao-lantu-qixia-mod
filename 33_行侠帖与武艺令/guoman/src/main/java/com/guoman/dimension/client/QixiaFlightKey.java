package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaFlightPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * 御剑键（v16.20）：默认 <b>J</b>，按一下起剑、再按一下收剑。
 *
 * <p>客户端只负责"我按了"；能不能飞、给不给 mayfly 全在服务端判定，
 * 所以改键、连点、断线重连都不会出现"客户端以为自己会飞"的错位。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaFlightKey {

    public static final KeyMapping FLIGHT = new KeyMapping("key.guoman.qixia_flight",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.guoman");

    private QixiaFlightKey() {
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(FLIGHT);
        GuomanMod.LOGGER.info("[七侠] 御剑键已注册：{}（默认 J）", FLIGHT.getName());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen!=null) {
            while (FLIGHT.consumeClick()) {
                // 没进世界就把按键吃掉，免得下次进来误触发
            }
            return;
        }
        if (FLIGHT.consumeClick()) {
            while (FLIGHT.consumeClick()) {}
            PacketDistributor.sendToServer(new QixiaFlightPayload(!CloudStep.riding(mc.player.getId())));
        }
    }
}
