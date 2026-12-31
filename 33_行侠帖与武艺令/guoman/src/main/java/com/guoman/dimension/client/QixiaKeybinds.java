package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/**
 * 七剑蓄力键（v16.22）：默认 <b>R</b>。
 *
 * <p>控制设置里显示为「七侠 · 蓄力出招」，与其它模组的 R 冲突时会正常弹提示。
 * 键位归七侠自己所有，不依赖任何外部模块是否存在。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaKeybinds {

    /** 蓄力出招。按住蓄力，松手放招。 */
    public static final KeyMapping SKILL_MAIN = new KeyMapping("key.guoman.qixia_skill",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.guoman");

    private QixiaKeybinds() {
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(SKILL_MAIN);
        GuomanMod.LOGGER.info("[七侠] 蓄力键已注册：{}（默认 R）", SKILL_MAIN.getName());
    }

    /** 每 tick 驱动一次蓄力状态机；手上不是七剑时会把按下的点击排空，不让它漏到别处。 */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            while (SKILL_MAIN.consumeClick()) {
                // 没进世界时吃掉按键
            }
            QixiaSkillKey.reset();
            return;
        }
        if (mc.screen == null && mc.player.isShiftKeyDown() && SKILL_MAIN.consumeClick()) {
            while (SKILL_MAIN.consumeClick()) {
                // 消耗多余点击，防止打开界面后误触发蓄力
            }
            QixiaSkillKey.cancel();
            com.guoman.dimension.client.wuyi.ManualClient.open(false);
            return;
        }
        QixiaSkillKey.handleTick(mc);
    }
}
