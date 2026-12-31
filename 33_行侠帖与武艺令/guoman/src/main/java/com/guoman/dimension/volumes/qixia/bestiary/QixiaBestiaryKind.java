package com.guoman.dimension.volumes.qixia.bestiary;

/**
 * 异兽录的分卷：一册书按"谁和谁一伙"分成五卷。
 *
 * <p>为什么按阵营分而不按实力分：玩家翻图鉴时想找的是"这东西是不是敌人"，
 * 不是"它打不打得过我"——后者在详情页里用数值说话就够了。
 */
public enum QixiaBestiaryKind {

    HERO("七侠", 0xFFC79A3A),
    ALLY("乡亲", 0xFF4E7A4A),
    CULT("魔教", 0xFF9B3A2E),
    BEAST("妖兽", 0xFF6B4F9E),
    RARE("异兽", 0xFF2E5E8A);

    private final String cn;
    private final int color;

    QixiaBestiaryKind(String cn, int color) {
        this.cn = cn;
        this.color = color;
    }

    public String cn() {
        return cn;
    }

    /** 卷首色：目录里的色块、详情页的分类条都用它，一册书只有这一套配色。 */
    public int color() {
        return color;
    }
}