package com.guoman.dimension.client.fx;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaHitPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 木桩伤害数字（v16.19）。
 *
 * <p>数字不挂在实体身上，而是客户端自己记一小串：桩上起字、往上飘、700 毫秒淡掉。
 * 这样同一秒连砍三剑就是三行字，谁先谁后都不会互相顶掉。
 *
 * <p>真正的画由 {@code QixiaDummyRenderer} 借原版名牌那套姿势完成——同一个 poseStack、
 * 同一个 MultiBufferSource，深度、光照、相机朝向都是原版已经调好的，不另起炉灶。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaHitNumbers {

    /** 一条飘字：落点、伤害、出生时刻。 */
    public record Hit(double x, double y, double z, float damage, long born) {
    }

    /** 存活时长（毫秒）。 */
    public static final long LIFE_MS = 780L;

    private static final List<Hit> HITS = new ArrayList<>();

    private QixiaHitNumbers() {
    }

    /** 收到服务端的报数包。 */
    public static void accept(QixiaHitPayload payload) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        synchronized (HITS) {
            HITS.add(new Hit(payload.x(), payload.y(), payload.z(), payload.damage(),
                    System.currentTimeMillis()));
            // 一次连击最多留 12 条，别让一个疯子把帧数打没
            while (HITS.size() > 12) {
                HITS.remove(0);
            }
        }
    }

    /** 取某点附近的飘字（渲染器按这个挑自己的那几条）。 */
    public static List<Hit> near(double x, double y, double z, double radius) {
        long now = System.currentTimeMillis();
        List<Hit> picked = new ArrayList<>(4);
        synchronized (HITS) {
            for (Hit hit : HITS) {
                if (now - hit.born() > LIFE_MS) {
                    continue;
                }
                double dx = hit.x() - x;
                double dy = hit.y() - y;
                double dz = hit.z() - z;
                if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                    picked.add(hit);
                }
            }
        }
        return picked;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        long now = System.currentTimeMillis();
        synchronized (HITS) {
            Iterator<Hit> it = HITS.iterator();
            while (it.hasNext()) {
                if (now - it.next().born() > LIFE_MS) {
                    it.remove();
                }
            }
        }
    }
}
