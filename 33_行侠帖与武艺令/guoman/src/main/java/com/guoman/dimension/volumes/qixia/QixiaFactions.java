package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.Relation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * 阵营（v13.0：改读规则表）。
 *
 * <p>这条规则只回答一个问题：<b>它该打谁</b>。答案不再写死在本类里，
 * 而是来自 {@link QixiaFactionRules}：内置"七侠—魔教互敌"的默认表，
 * 数据包可以加阵营、加成员、改关系（敌对 / 友好 / 中立）。
 *
 * <p>{@link Camp} 这一层留着只是为了兼容旧调用点与 UI 文案（英雄/魔教/旁观三档），
 * 它现在由阵营 id 换算而来；真正判定"打不打"的是 {@link #relation(Entity, Entity)}。
 */
public final class QixiaFactions {

    public enum Camp {
        /** 七侠：虹猫蓝兔那七位。 */
        HERO,
        /** 魔教：猪无戒、牛旋风、黑小虎、黑心虎、巨蟒、七彩蜘蛛、喽啰、影卫。 */
        FOE,
        /** 旁观：白猫、玉麒麟这些不下场的。 */
        OTHER
    }

    /** 规则表里"英雄"与"魔教"两家的 id；换 id 就等于换默认的敌我。 */
    public static final String HERO_ID = "hero";
    public static final String CULT_ID = "cult";

    private QixiaFactions() {
    }

    public static Camp campOf(Entity entity) {
        String faction = QixiaFactionRules.factionOf(entity);
        if (HERO_ID.equals(faction)) {
            return Camp.HERO;
        }
        if (CULT_ID.equals(faction)) {
            return Camp.FOE;
        }
        return Camp.OTHER;
    }

    public static boolean isHero(Entity entity) {
        return campOf(entity) == Camp.HERO;
    }

    public static boolean isFoe(Entity entity) {
        return campOf(entity) == Camp.FOE;
    }

    /** 两家什么关系：敌对 / 友好 / 中立。 */
    public static Relation relation(Entity a, Entity b) {
        return QixiaFactionRules.relation(a, b);
    }

    /** 两方是否该动手：规则表说敌对才打；中立与友好都不打。 */
    public static boolean hostile(Entity a, Entity b) {
        return QixiaFactionRules.hostile(a, b);
    }

    /**
     * 这只怪此刻是不是在跟敌对阵营交手（用来决定"能不能搭话"）。
     */
    public static boolean inFactionFight(LivingEntity entity) {
        LivingEntity target = entity instanceof Mob mob ? mob.getTarget() : null;
        return target != null && hostile(entity, target);
    }
}
