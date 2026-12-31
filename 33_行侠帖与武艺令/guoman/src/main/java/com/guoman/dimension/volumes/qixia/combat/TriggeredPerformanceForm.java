package com.guoman.dimension.volumes.qixia.combat;

/**
 * Normalised combat forms adapted from the Triggered Performance package.
 * The values are gameplay profiles only. Video frames are intentionally not
 * referenced by the runtime.
 */
public enum TriggeredPerformanceForm {
    REST(0, 0, 0, 0, 0, 0xffd7c19a, "combat.step"),
    GUARD(8, 0, 0, 8, 0, 0x9fc9d8, "combat.block"),
    PARRY(7, 0, 0, 7, 0, 0xffe5bd6e, "combat.parry"),
    STAGGER(10, 0, 0, 12, 0, 0xb56e6e, "combat.shatter"),
    STEP(6, 0, 0, 4, 2, 0x9bc9a7, "combat.step"),
    CUT(8, 1, 1, 6, 16, 0xf4cb73, "combat.cut"),
    RETURN(9, 1, 1, 8, 14, 0xd9b5df, "combat.cut"),
    THRUST(7, 1, 1, 6, 12, 0xb6e7ef, "combat.thrust"),
    BREAK(10, 2, 2, 11, 10, 0xff9b52, "combat.smash"),
    RIPOSTE(9, 2, 1, 9, 13, 0xf5e8af, "combat.parry"),
    ART(14, 2, 3, 14, 18, 0xc992ff, "combat.windup"),
    UNION(18, 3, 4, 18, 22, 0xffd86a, "blade.union"),
    SUN(17, 3, 3, 16, 20, 0xff8c3b, "blade.changhong"),
    FROST(13, 2, 2, 13, 18, 0x8fe7ff, "blade.bingpo"),
    VIOLET(16, 3, 3, 15, 19, 0xc982ff, "blade.ziyun"),
    RAIN(15, 2, 2, 14, 18, 0x72b8ff, "blade.yuhua"),
    THUNDER(21, 3, 4, 20, 23, 0xffcf4d, "blade.benlei"),
    FLASH(12, 2, 2, 12, 17, 0xc9ffff, "blade.qingguang"),
    GALE(18, 3, 3, 17, 21, 0x8bffc2, "blade.xuanfeng");

    private final int windup;
    private final int tier;
    private final int cost;
    private final int recovery;
    private final int reach;
    private final int color;
    private final String sound;

    TriggeredPerformanceForm(int windup, int tier, int cost, int recovery,
                             int reach, int color, String sound) {
        this.windup = windup;
        this.tier = tier;
        this.cost = cost;
        this.recovery = recovery;
        this.reach = reach;
        this.color = color;
        this.sound = sound;
    }

    public int windup() { return windup; }
    public int tier() { return tier; }
    public int cost() { return cost; }
    public int recovery() { return recovery; }
    public int reach() { return reach; }
    public int color() { return color; }
    public String sound() { return sound; }


    public static TriggeredPerformanceForm fromIdentity(int identity) {
        return switch (identity) {
            case 0 -> SUN;
            case 1 -> FROST;
            case 2 -> VIOLET;
            case 3 -> THUNDER;
            case 4 -> FLASH;
            case 5 -> RAIN;
            case 6 -> GALE;
            default -> ART;
        };
    }
}
