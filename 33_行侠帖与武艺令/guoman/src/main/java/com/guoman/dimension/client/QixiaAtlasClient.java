package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaAtlasMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 把山河图的菜单接到它的书页界面上。
 *
 * <p>只在客户端加载（{@link Dist#CLIENT}）：专用服务器不认识 Screen，
 * 但菜单本身是 common 的，服务端照样知道"玩家打开了哪个容器"。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class QixiaAtlasClient {

    private QixiaAtlasClient() {
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(QixiaAtlasMenu.TYPE.get(), QixiaAtlasScreen::new);
    }
}
