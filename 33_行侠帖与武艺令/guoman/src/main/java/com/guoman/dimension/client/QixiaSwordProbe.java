package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * 七侠剑自检（只在 {@code GUOMAN_SWORD_PROBE=1} 时动作）。
 *
 * <p>三段：等七把剑进快捷栏 → 开背包截一张（看 7 个图标）→ 关背包拿长虹截一张（看手持模型）→ 退游戏。
 * 图标那张是"贴图真的被加载"的证据，手持那张是"item/handheld 模型姿态正确"的证据。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaSwordProbe {

    private static int ticks = -1;
    private static int phase = 0;

    private QixiaSwordProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_SWORD_PROBE"))) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            ticks = -1;
            phase = 0;
            return;
        }
        ticks++;

        switch (phase) {
            case 0 -> {
                int held = 0;
                for (QixiaIdentity identity : QixiaIdentity.all()) {
                    if (mc.player.getInventory().getItem(identity.ordinal())
                            .is(QixiaItems.sword(identity).get())) {
                        held++;
                    }
                }
                if (held == QixiaIdentity.all().size()) {
                    GuomanMod.LOGGER.info("[七侠] 七侠剑自检：快捷栏 {} 把已就位", held);
                    mc.setScreen(new InventoryScreen(mc.player));
                    phase = 1;
                    ticks = 0;
                } else if (ticks > 200) {
                    GuomanMod.LOGGER.warn("[七侠] 七侠剑自检：没等到 7 把剑（{} 把）", held);
                    mc.stop();
                }
            }
            case 1 -> {
                if (ticks == 30) {
                    Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg ->
                            GuomanMod.LOGGER.info("[七侠] 七侠剑自检：背包截图 {}", msg.getString()));
                } else if (ticks == 40) {
                    mc.setScreen(null);
                    mc.player.getInventory().selected = 0;
                    phase = 2;
                    ticks = 0;
                }
            }
            case 2 -> {
                if (ticks == 25) {
                    Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg ->
                            GuomanMod.LOGGER.info("[七侠] 七侠剑自检：手持截图 {}", msg.getString()));
                } else if (ticks == 80) {
                    GuomanMod.LOGGER.info("[七侠] 七侠剑自检：收工");
                    mc.stop();
                }
            }
            default -> {
            }
        }
    }
}
