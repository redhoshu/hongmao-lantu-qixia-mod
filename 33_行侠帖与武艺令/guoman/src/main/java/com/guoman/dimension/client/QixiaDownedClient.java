package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcEffects;
import com.guoman.dimension.volumes.qixia.npc.QixiaRescue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * 倒地时的镜头表现（v8.9）。
 *
 * <p>人倒下以后不是"站在原地不能动"，而是视角歪着、贴地、微微起伏——
 * 这是 {@code PlayerRevive} 唯一值得抄的一点（它也是靠锁视角表达倒地）。
 * 状态从 {@link QixiaNpcEffects#DOWNED} 读，天然随网络同步，不需要额外发包。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaDownedClient {

    private QixiaDownedClient() {
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        MobEffectInstance downed = player.getEffect(QixiaNpcEffects.DOWNED);
        if (downed == null) {
            return;
        }
        // 0.6 s 内歪到位，别一帧翻过去
        float elapsed = QixiaRescue.downTotal() - downed.getDuration();
        float k = Mth.clamp(elapsed / 12.0F, 0.0F, 1.0F);
        float breath = Mth.sin(player.tickCount * 0.12F) * 1.5F;

        event.setRoll(event.getRoll() - 13.0F * k + breath * 0.35F);
        event.setPitch(event.getPitch() + 12.0F * k + breath * 0.2F);
    }
}


