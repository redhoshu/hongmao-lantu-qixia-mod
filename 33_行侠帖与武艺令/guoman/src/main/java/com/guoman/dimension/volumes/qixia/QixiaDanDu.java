package com.guoman.dimension.volumes.qixia;

import net.minecraft.server.level.ServerPlayer;

/**
 * 丹毒（v16.18）。
 *
 * <p>凡是丹药，服一颗积一分丹毒——丹药是"以药力强推"，推得多了就留在经脉里。
 * 洗脉丹是把这笔账往回抹的那一味：一颗洗去 {@link #CLEAR_PER_PILL} 点。
 *
 * <p>和真气同一个存法：走 persistentData 的整数键，不落 capability，死亡重生、换身份都不丢。
 */
public final class QixiaDanDu {

    public static final String KEY = "qixia:dan_du";

    /** 每服一颗丹积多少丹毒。 */
    public static final int PER_PILL = 1;

    /** 一颗洗脉丹洗掉多少。 */
    public static final int CLEAR_PER_PILL = 100;

    private QixiaDanDu() {
    }

    public static int get(ServerPlayer player) {
        return Math.max(0, player.getPersistentData().getInt(KEY));
    }

    public static void set(ServerPlayer player, int value) {
        player.getPersistentData().putInt(KEY, Math.max(0, value));
    }

    /** 服丹记一笔，返回记完之后的值。 */
    public static int add(ServerPlayer player, int amount) {
        int next = Math.max(0, get(player) + amount);
        set(player, next);
        return next;
    }

    /** 洗脉：洗掉 amount 点，见底为止，返回洗完之后的值。 */
    public static int clear(ServerPlayer player, int amount) {
        int now = get(player);
        int next = Math.max(0, now - Math.max(0, amount));
        set(player, next);
        return next;
    }
}
