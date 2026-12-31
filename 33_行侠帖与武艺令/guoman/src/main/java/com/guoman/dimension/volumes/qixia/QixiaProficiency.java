package com.guoman.dimension.volumes.qixia;

import net.minecraft.server.level.ServerPlayer;

/**
 * 招式熟练度（v16.19）。
 *
 * <p>一门招式每放出去一次就长一分熟练，满 {@link #MAX} 分那一招就没有间隔可等了——
 * 这是"练出来的快"，不是"氪出来的快"：只有真在场上放，熟练才涨；冷却本身照旧要等，
 * 只是每分熟练把这段冷却按下 1% 削短。
 *
 * <p>本命剑法与其余招式各记各的：键是 {@code qixia:prof:<招式 id>}，和真气同一个存法
 * （persistentData 整数键），换身份、死亡重生都不丢。
 */
public final class QixiaProficiency {

    public static final String PREFIX = "qixia:prof:";

    /** 满熟练要放多少次。 */
    public static final int MAX = 100;

    /** 每放一次涨多少。 */
    public static final int PER_CAST = 1;

    /** 满熟练时伤害加多少：+40%（分五档，每档 8%）。 */
    public static final float DAMAGE_AT_FULL = 0.40F;

    /** 一档多少点熟练。 */
    public static final int STAGE_SIZE = 20;

    /** 五档的名字：0–19 初学 … 80–100 圆满。 */
    private static final String[] STAGES = {"初学", "初通", "娴熟", "精纯", "圆满"};

    private QixiaProficiency() {
    }

    public static int get(ServerPlayer player, String techId) {
        return Math.max(0, Math.min(MAX, player.getPersistentData().getInt(PREFIX + techId)));
    }

    public static void set(ServerPlayer player, String techId, int value) {
        player.getPersistentData().putInt(PREFIX + techId, Math.max(0, Math.min(MAX, value)));
    }

    /** 涨熟练，返回涨完之后的值。 */
    public static int add(ServerPlayer player, String techId, int amount) {
        int next = Math.max(0, Math.min(MAX, get(player, techId) + amount));
        set(player, techId, next);
        return next;
    }

    public static boolean mastered(ServerPlayer player, String techId) {
        return get(player, techId) >= MAX;
    }

    /**
     * 这一招现在的冷却倍率：满熟练是 0（放了就能再放），没练过是 1。
     */
    public static float cooldownFactor(ServerPlayer player, String techId) {
        return 1.0F - get(player, techId) / (float) MAX;
    }

    /** 按熟练折过之后的冷却 tick。满熟练直接 0。 */
    public static int scaledCooldown(ServerPlayer player, String techId, int baseTicks) {
        if (baseTicks <= 0) {
            return 0;
        }
        int ticks = Math.round(baseTicks * cooldownFactor(player, techId));
        return Math.max(0, ticks);
    }

    // ------------------------------------------------------------------ 伤害（v16.21）

    /**
     * 这一招现在的伤害倍率：没练过 1.0，每 20 点加 8%，满熟练 1.4。
     *
     * <p>线性，不是台阶：熟练涨到哪，伤害就落在哪两条线之间，档名只是给人看的刻度。
     */
    public static float damageFactor(ServerPlayer player, String techId) {
        return damageFactor(get(player, techId));
    }

    public static float damageFactor(int prof) {
        int clamped = Math.max(0, Math.min(MAX, prof));
        return 1.0F + DAMAGE_AT_FULL * clamped / (float) MAX;
    }

    /** 第几档（0..4）。 */
    public static int stageIndex(int prof) {
        int clamped = Math.max(0, Math.min(MAX, prof));
        return Math.min(STAGES.length - 1, clamped / STAGE_SIZE);
    }

    /** 档名：初学 / 初通 / 娴熟 / 精纯 / 圆满。 */
    public static String stageName(int prof) {
        return STAGES[stageIndex(prof)];
    }

    /** 伤害加成的短句：{@code +18%}。 */
    public static String damageLabel(int prof) {
        return "+" + Math.round(DAMAGE_AT_FULL * Math.max(0, Math.min(MAX, prof)) * 100.0F / MAX) + "%";
    }

    /** 屏幕上那一行：{@code 熟练 45/100 · 娴熟 · 伤害 +18%}。 */
    public static String label(ServerPlayer player, String techId) {
        return label(get(player, techId));
    }

    public static String label(int now) {
        int clamped = Math.max(0, Math.min(MAX, now));
        String head = clamped >= MAX ? "熟练圆满·无间隔" : "熟练 " + clamped + "/" + MAX;
        return head + " · " + stageName(clamped) + " · 伤害 " + damageLabel(clamped);
    }
}
