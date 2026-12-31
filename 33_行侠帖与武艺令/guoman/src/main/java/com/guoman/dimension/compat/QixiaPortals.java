package com.guoman.dimension.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;

/**
 * 沉浸式传送门的"有无检测 + 反射调用"层。
 *
 * <p>本类刻意不 import 任何 {@code qouteall.*} 类型：没装 IP 的玩家启动时，
 * 这些类根本不存在，直接引用会在类加载阶段炸掉。真正干活的
 * {@link QixiaImmersiveBridge} 只在 {@code imm_ptl} 已加载时才被反射载入。
 */
public final class QixiaPortals {

    private static Method opener;
    private static boolean resolved;

    private QixiaPortals() {
    }

    public static boolean available() {
        resolve();
        return opener != null;
    }

    private static synchronized void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        // 不同版本的 IP 注册的 modId 不一样：6.x 是 imm_ptl，老包常见 immersive_portals_core
        if (!ModList.get().isLoaded("imm_ptl")
                && !ModList.get().isLoaded("immersive_portals_core")
                && !ModList.get().isLoaded("immersive_portals")) {
            return;
        }
        try {
            Class<?> bridge = Class.forName("com.guoman.dimension.compat.QixiaImmersiveBridge");
            opener = bridge.getMethod("open", ServerLevel.class, BlockPos.class, ServerPlayer.class);
        } catch (Throwable ignored) {
            opener = null;
        }
    }

    /** @return true = 已开出真正的跨维度门；false = 调用方应退回普通紫光门 */
    public static boolean open(ServerLevel level, BlockPos base, ServerPlayer player) {
        resolve();
        if (opener == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(opener.invoke(null, level, base, player));
        } catch (Throwable t) {
            return false;
        }
    }
}
