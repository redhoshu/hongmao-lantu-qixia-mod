package com.guoman.dimension.client.bestiary;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.tome.QixiaTomeScreen;
import com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 把「七侠全录」的菜单接到它的书页界面上（与山河图同一套写法）。
 *
 * <p>只在客户端加载：专用服务器不认识 Screen，菜单本身留在 common，
 * 服务端照样知道"这位玩家翻开了哪本书"。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class QixiaBestiaryClient {

    private QixiaBestiaryClient() {
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(QixiaBestiaryMenu.TYPE.get(), FieldGuideScreen::new);
    }
}
