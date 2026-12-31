package com.guoman.dimension.volumes.qixia.combat;

/** 双端只共享时间数据。客户端不决定生效时刻，服务端不依赖模型类。 */
public record QixiaMotion(Style style, float duration, int chainWindow, int chainLength, int pressure,
                          int contactTick) {
    /** 普通攻击、重击仍沿用原来的接触帧。 */
    public QixiaMotion(Style style, float duration, int chainWindow, int chainLength, int pressure) {
        this(style, duration, chainWindow, chainLength, pressure, Math.round(CONTACT * duration));
    }
    public enum Style { SPIN, OVERHEAD, RISING, THRUST, PUSH }

    public static final float CONTACT = 0.46F;
    public static QixiaMotion of(int identity) {
        return switch (identity) {
            case 1 -> new QixiaMotion(Style.THRUST, 14, 36, 3, 32);
            case 2 -> new QixiaMotion(Style.RISING, 20, 40, 3, 35);
            case 3 -> new QixiaMotion(Style.OVERHEAD, 22, 52, 2, 50);
            case 4 -> new QixiaMotion(Style.THRUST, 14 * .82F, 32, 3, 32);
            case 5 -> new QixiaMotion(Style.PUSH, 24, 46, 2, 40);
            default -> new QixiaMotion(Style.SPIN, 26, 48, 3, 36);
        };
    }
    /**
     * 大招按视频中的六段节奏读招。前几版只有 30--40 tick，角色刚摆出姿势
     * 就已经结算，正面看起来像普通挥剑。现在把预备、蓄力、最高点停顿、
     * 释放和收势分开，命中仍只发生在 contactTick。
     */
    public static QixiaMotion ultimate(int identity) {
        return switch (identity) {
            // 虹猫：低姿拔剑、举剑锁定后斜劈
            case 0 -> ultimate(Style.SPIN, 56, 68, 48);
            // 蓝兔：张臂聚水、青光轮稳定后释放
            case 1 -> ultimate(Style.RISING, 52, 66, 50);
            // 莎丽：侧身收剑、紫气凝核后直刺
            case 2 -> ultimate(Style.OVERHEAD, 50, 62, 54);
            // 大奔：双臂蓄势、重心下压再爆发
            case 3 -> ultimate(Style.OVERHEAD, 58, 70, 56);
            // 跳跳：短促定身、剑尖锁定后突进
            case 4 -> ultimate(Style.THRUST, 46, 58, 44);
            // 逗逗：环绕蓄力、上抬后释放
            case 5 -> ultimate(Style.PUSH, 50, 64, 46);
            // 达达：旋风起势、最高点停顿后落剑
            case 6 -> ultimate(Style.SPIN, 60, 72, 52);
            default -> ultimate(Style.SPIN, 54, 66, 44);
        };
    }
    private static QixiaMotion ultimate(Style style, int windup, int chainWindow, int pressure) {
        return new QixiaMotion(style, windup + 18, chainWindow, 1, pressure, windup);
    }
    public int recoveryTick() { return (int)Math.ceil(duration); }
    public int cost(int tier, int momentum) { return 14 + Math.clamp(tier,1,8)*3 - Math.clamp(momentum,0,4)*2; }
    public int next(int previous, long gap) {
        return gap >= 0 && gap <= chainWindow && previous < chainLength ? previous+1 : 1;
    }
}
