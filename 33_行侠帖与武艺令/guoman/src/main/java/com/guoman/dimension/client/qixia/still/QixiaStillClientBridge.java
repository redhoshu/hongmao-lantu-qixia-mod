package com.guoman.dimension.client.qixia.still;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * 服务端代码碰不得客户端类，走这一道门。
 *
 * <p>摆塔那几处判断在 common 里，{@code level.isClientSide} 为真时才进来。
 */
public final class QixiaStillClientBridge {

    private QixiaStillClientBridge() {
    }

    public static void preview(com.guoman.dimension.volumes.qixia.QixiaProjection.Plan plan) {
        QixiaStillHologram.preview(plan);
    }

    public static void show(BlockPos spout, Direction facing) {
        QixiaStillHologram.show(spout, facing);
    }
}
