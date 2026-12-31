package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.volumes.qixia.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Commands and probes share the same posts as the game. */
public final class QixiaFoePosts {
    private QixiaFoePosts(){}
    public static QixiaScenery.SceneRef sceneOf(String path) {
        return QixiaScenery.refs().stream().filter(r->r.path().equals(path)).findFirst().orElse(null);
    }
    public static BlockPos publicStand(ServerLevel level,BlockPos guess) {
        return PostFooting.find(level,null,guess,3,12);
    }
    public static String garrisonReport(ServerLevel level){return JianghuPosts.report(level);}
    public static boolean tick(ServerLevel level){return JianghuPosts.refresh(level);}
}
