package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.fx.StrokePayload;

/** Read-only witness of the payload actually broadcast by the server. */
public final class Stage19StrokeProbe {
    private Stage19StrokeProbe() {}
    public static StrokePayload latest() { return CombatStroke.latest(); }
}
