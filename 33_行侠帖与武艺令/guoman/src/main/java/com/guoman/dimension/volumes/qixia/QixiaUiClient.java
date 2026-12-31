package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 客户端界面登记（v10.4）：锻造台、接引台两块板。
 *
 * <p>只在物理客户端挂，服务端不会加载这个类——菜单类型本身在两边都注册，
 * 所以专服开服不需要另外分支。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class QixiaUiClient {

    private QixiaUiClient() {
    }

    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(QixiaForgeMenu.TYPE.get(), QixiaForgeScreen::new);
        event.register(QixiaAltarMenu.TYPE.get(), QixiaAltarScreen::new);
        event.register(QixiaPanelMenu.TYPE.get(), QixiaPanelScreen::new);
        event.register(QixiaBrewMenu.TYPE.get(), QixiaBrewScreen::new);
        event.register(QixiaStillMenu.TYPE.get(), QixiaStillScreen::new);
        event.register(QixiaInscribeMenu.TYPE.get(), QixiaInscribeScreen::new);
        event.register(QixiaDanMenu.TYPE.get(), QixiaDanScreen::new);
        event.register(QixiaDummyMenu.TYPE.get(), QixiaDummyScreen::new);
        event.register(QixiaGuide.MENU.get(), QixiaGuideScreen::new);
    }
}
