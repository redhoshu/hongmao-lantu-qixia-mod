package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.fx.QixiaFxPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * 客户端收到剑光包的落点：找到施法者，交给统一的剑光渲染器。
 */
public final class QixiaFxClient {

    private QixiaFxClient() {
    }

    public static void accept(QixiaFxPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity caster = mc.level.getEntity(payload.entityId());
        if (caster == null) {
            return;
        }
        QixiaIdentity[] all = QixiaIdentity.values();
        int index = payload.identity();
        if (index == -1) {
            InkTrail.cancel(payload.entityId());
            return;
        }
        if (index < 0 || index >= all.length) {
            return;
        }
        BladeLight.classic(caster, all[index].color(), payload.charge());
        // 同一包顺带起一段玩家自身的挥剑动作（第三人称可见）
    }
}



