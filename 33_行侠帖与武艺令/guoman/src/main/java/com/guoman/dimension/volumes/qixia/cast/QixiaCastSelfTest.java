package com.guoman.dimension.volumes.qixia.cast;

import com.guoman.dimension.GuomanMod;

import java.util.HashSet;
import java.util.Set;

/**
 * 配角表自检：只在服务端启动时跑一遍，纯数据检查，不碰世界。
 *
 * <p>查三件事，都是"加一个新配角时最容易忘的"：
 * id 撞车（两个角色同 id 会顶掉注册）、体型倒挂（宽 > 高 通常是填反了）、
 * 作息缺口（三种 Duty 都必须能在 0–24000 里算出活动，不能漏一档）。
 */
public final class QixiaCastSelfTest {

    private QixiaCastSelfTest() {
    }

    public static void run() {
        Set<String> ids = new HashSet<>();
        int problems = 0;
        for (QixiaCastRole role : QixiaCastRole.values()) {
            if (!ids.add(role.id())) {
                GuomanMod.LOGGER.error("[配角] id 重复：{}", role.id());
                problems++;
            }
            if (role.width() <= 0.0F || role.height() <= 0.0F) {
                GuomanMod.LOGGER.error("[配角] {} 体型非正数：{}×{}", role.id(), role.width(), role.height());
                problems++;
            }
            if (role.width() > role.height()) {
                GuomanMod.LOGGER.warn("[配角] {} 宽（{}）大于高（{}），多半是填反了",
                        role.id(), role.width(), role.height());
            }
            for (long t : new long[]{0L, 6000L, 12000L, 16000L, 18000L, 23999L}) {
                if (QixiaCastBrain.activityFor(role, t) == null) {
                    GuomanMod.LOGGER.error("[配角] {} 在 {} 时刻算不出活动", role.id(), t);
                    problems++;
                }
            }
        }
        if (problems == 0) {
            GuomanMod.LOGGER.info("[配角] 自检通过：{} 人，id 唯一、体型合法、作息无缺口", ids.size());
        } else {
            GuomanMod.LOGGER.error("[配角] 自检发现 {} 处问题，见上", problems);
        }
    }
}