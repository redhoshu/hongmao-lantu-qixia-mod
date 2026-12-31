package com.guoman.dimension.volumes.qixia;

import net.minecraft.nbt.CompoundTag;

/** Standalone regression checks using real Minecraft NBT. Run via gradle routeRegression. */
public final class RouteRegression {
    public static void main(String[] args) {
        for (int from = 0; from < 8; from++) {
            CompoundTag data = new CompoundTag();
            data.putInt(QixiaPlayerData.REP, 1234);
            data.putBoolean("qixia:taught:lantu_core", true);
            data.putString("qixia:wuyi_slot:6","lantu_core");
            data.putBoolean(QixiaPlayerData.ARENA_WIN, true);
            data.putBoolean("qixia:tiger_down", true);
            data.putInt(QixiaPlayerData.AMBUSH_CD, 500);
            CompoundTag tokens = new CompoundTag();
            tokens.putBoolean("qixia_token_lantu_suishen", true);
            data.put(QixiaPlayerData.TOKENS, tokens);
            for (int i = 0; i < 8; i++) {
                data.putBoolean("qixia:chapter_done:" + i, true);
                data.putBoolean("qixia:announced:" + i, true);
            }
            QixiaChapterSystem.clearRouteFlags(data, from);
            for (int i = 0; i < 8; i++) {
                check(data.getBoolean("qixia:chapter_done:" + i) == (i < from));
                check(data.getBoolean("qixia:announced:" + i) == (i < from));
            }
            check(data.getBoolean(QixiaPlayerData.ARENA_WIN) == (from > 3));
            check(!data.contains("qixia:tiger_down") && !data.contains(QixiaPlayerData.AMBUSH_CD));
            check(data.getInt(QixiaPlayerData.REP) == 1234 && data.getBoolean("qixia:taught:lantu_core")
                    && data.getString("qixia:wuyi_slot:6").equals("lantu_core"));
            check(data.getCompound(QixiaPlayerData.TOKENS).getBoolean("qixia_token_lantu_suishen"));
        }
        System.out.println("Route regression: 8/8 passed");
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Incorrect route migration");
    }
}
