package com.guoman.dimension.volumes.qixia.npc;

/** JianghuPosts owns the level ticker; this entry point is kept for callers of the previous mod. */
public final class QixiaHeroPostTicker {
    private QixiaHeroPostTicker(){}
    public static void onLevelTick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event){
        com.guoman.dimension.volumes.qixia.JianghuPosts.onLevel(event);
    }
}
