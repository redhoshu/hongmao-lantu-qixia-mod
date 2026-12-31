package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.Footwork;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.combat.QixiaArms;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import net.minecraft.ChatFormatting;
import com.guoman.dimension.volumes.qixia.combat.EpicArts;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtHit;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/**
 * 七侠招式谱（v10.0 挑战体系的产出层）。
 *
 * <p>每位七侠三门：<b>本命</b>（就是 {@link QixiaArts.Art} 那一门，不重复写数值）、
 * <b>进阶</b>、<b>绝学</b>。21 门全部取原著剑法体系里的招式名，不自己编——
 * 长虹贯日、冰魄寒光、紫云漫天、奔雷破、青光幻影、雨花纷纷、旋风斩这一路，
 * 都是"这套剑法里该有、但原作只描了一笔"的招式，补的是层次，不是新设定。
 *
 * <p>规矩和本命剑法一致：剑不认主也能放，但他侠的招只有六成威力、且多耗两成内力。
 * 师承与装配由武艺令统一管理。
 */
public final class QixiaTechnique {

    private static final String CD_PREFIX = "qixia:techcd:";
    private static final float MIN_CHARGE = 0.4F;

    /** 招式层级：决定价格与解锁门槛。 */
    public enum Tier {
        CORE("本命"), ADVANCED("进阶"), ULTIMATE("绝学");

        private final String cn;
        Tier(String cn) { this.cn=cn; }

        public String cn() {
            return cn;
        }

    }

    /** 施放形态：只有这几类，不在每门招式里各写一套重复代码。 */
    private enum Shape {
        /** 交给 {@link QixiaArts} 的原生实现。 */
        CORE,
        /** 沿视线一道贯穿剑气。 */
        LINE,
        /** 以自身为中心一圈。 */
        RING,
        /** 视线锥。 */
        CONE,
        /** 向前突进。 */
        DASH,
        /** 治疗与净化。 */
        HEAL
    }

    /** 一门招式。 */
    public enum Tech {

        // ------------------------------------------------------------------ 虹猫
        HONGMAO_CORE(QixiaIdentity.HONGMAO, "hongmao_core", "火舞旋风", Tier.CORE, Shape.CORE,
                "长虹剑法", "身前卷起火焰旋风：范围灼烧、掀翻并点燃敌手"),
        HONGMAO_ADV(QixiaIdentity.HONGMAO, "hongmao_adv", "长虹贯日", Tier.ADVANCED, Shape.LINE,
                26, 160, 9.0F, 13.0F, "长虹剑法", "一道火色剑气笔直贯穿：沿途尽数点燃并掀翻"),
        HONGMAO_ULT(QixiaIdentity.HONGMAO, "hongmao_ult", "烈焰焚天", Tier.ULTIMATE, Shape.RING,
                42, 280, 14.0F, 20.0F, "长虹剑法", "脚下升腾七格火环：两段结算，第二段是余烬复燃"),

        // ------------------------------------------------------------------ 蓝兔
        LANTU_CORE(QixiaIdentity.LANTU, "lantu_core", "冰天雪地", Tier.CORE, Shape.CORE,
                "冰魄剑法", "寒气铺开一片雪地：冻结、迟缓、削弱范围内的敌手"),
        LANTU_ADV(QixiaIdentity.LANTU, "lantu_adv", "冰魄寒光", Tier.ADVANCED, Shape.LINE,
                24, 150, 7.0F, 11.0F, "冰魄剑法", "一道冰锥直线钉出：命中者冻在原地三秒"),
        LANTU_ULT(QixiaIdentity.LANTU, "lantu_ult", "冰冻三尺", Tier.ULTIMATE, Shape.RING,
                40, 260, 10.0F, 16.0F, "冰魄剑法", "六格内全部上冻：深度迟缓，行动迟滞近半"),

        // ------------------------------------------------------------------ 莎丽
        SHALI_CORE(QixiaIdentity.SHALI, "shali_core", "紫气东来", Tier.CORE, Shape.CORE,
                "紫云剑法", "紫气如台风推出：锥形重击，致盲并震退一线之敌"),
        SHALI_ADV(QixiaIdentity.SHALI, "shali_adv", "紫云漫天", Tier.ADVANCED, Shape.CONE,
                24, 150, 6.0F, 10.0F, "紫云剑法", "紫雾罩住锥形一线：致盲四秒，谁也看不清谁"),
        SHALI_ULT(QixiaIdentity.SHALI, "shali_ult", "紫云剑舞", Tier.ULTIMATE, Shape.RING,
                40, 250, 9.0F, 15.0F, "紫云剑法", "三段缠斗：每段把敌手往中心拽，一次比一次重"),

        // ------------------------------------------------------------------ 大奔
        DABEN_CORE(QixiaIdentity.DABEN, "daben_core", "雷霆万钧", Tier.CORE, Shape.CORE,
                "奔雷剑法", "唤下数道落雷：每道独立结算，雷火交加、击退并点燃"),
        DABEN_ADV(QixiaIdentity.DABEN, "daben_adv", "奔雷破", Tier.ADVANCED, Shape.LINE,
                30, 200, 12.0F, 16.0F, "奔雷剑法", "一剑破空直贯：命中的同时再劈三道雷在近旁"),
        DABEN_ULT(QixiaIdentity.DABEN, "daben_ult", "地裂天崩", Tier.ULTIMATE, Shape.RING,
                44, 300, 13.0F, 18.0F, "奔雷剑法", "重剑砸地：七格内全体震退，脚下迟滞如陷泥"),

        // ------------------------------------------------------------------ 跳跳
        TIAOTIAO_CORE(QixiaIdentity.TIAOTIAO, "tiaotiao_core", "风驰电掣", Tier.CORE, Shape.CORE,
                "青光剑法", "化青光前冲：掠过的敌手尽数受创，落地后疾行一段"),
        TIAOTIAO_ADV(QixiaIdentity.TIAOTIAO, "tiaotiao_adv", "青光幻影", Tier.ADVANCED, Shape.DASH,
                22, 130, 9.0F, 12.0F, "青光剑法", "身化青光前闪八格：掠过者受创，随后隐去身形三秒"),
        TIAOTIAO_ULT(QixiaIdentity.TIAOTIAO, "tiaotiao_ult", "青影无踪", Tier.ULTIMATE, Shape.DASH,
                38, 240, 11.0F, 15.0F, "青光剑法", "三连闪：连续三次青光突进，每一次都带走一路人"),

        // ------------------------------------------------------------------ 逗逗
        DOUDOU_CORE(QixiaIdentity.DOUDOU, "doudou_core", "水漫金山", Tier.CORE, Shape.CORE,
                "雨花剑法", "水幕漫开：同伴回血解毒，敌手中毒迟滞"),
        DOUDOU_ADV(QixiaIdentity.DOUDOU, "doudou_adv", "雨花纷纷", Tier.ADVANCED, Shape.CONE,
                26, 170, 5.0F, 8.0F, "雨花剑法", "针雨罩向锥形一线：三段穿刺，中毒六秒"),
        DOUDOU_ULT(QixiaIdentity.DOUDOU, "doudou_ult", "妙手回春", Tier.ULTIMATE, Shape.HEAL,
                36, 240, 0.0F, 0.0F, "雨花剑法", "八格内同伴尽数回血解毒，并挂上一层再生"),

        // ------------------------------------------------------------------ 达达
        DADA_CORE(QixiaIdentity.DADA, "dada_core", "天旋地转", Tier.CORE, Shape.CORE,
                "旋风剑法", "三段旋风领域：每段把敌手往中心拽，末段震开并给同伴护盾"),
        DADA_ADV(QixiaIdentity.DADA, "dada_adv", "旋风斩", Tier.ADVANCED, Shape.RING,
                26, 180, 7.0F, 10.0F, "旋风剑法", "贴身回旋两段斩：近身者来不及退"),
        DADA_ULT(QixiaIdentity.DADA, "dada_ult", "风卷残云", Tier.ULTIMATE, Shape.RING,
                42, 280, 8.0F, 12.0F, "旋风剑法", "八格风场三连：前两段往中心吸，末段整片掀开");

        private final QixiaIdentity identity;
        private final String id;
        private final String cn;
        private final Tier tier;
        private final Shape shape;
        private final String school;
        private final String desc;
        /** 小于 0 表示"跟本命剑法同值"，避免两处写同一组数字。 */
        private final int qiCost;
        private final int cooldownTicks;
        private final float baseDamage;
        private final float chargeDamage;

        Tech(QixiaIdentity identity, String id, String cn, Tier tier, Shape shape,
             String school, String desc) {
            this(identity, id, cn, tier, shape, school, desc, -1, -1, -1.0F, -1.0F);
        }

        Tech(QixiaIdentity identity, String id, String cn, Tier tier, Shape shape,
             int qiCost, int cooldownTicks, float baseDamage, float chargeDamage,
             String school, String desc) {
            this(identity, id, cn, tier, shape, school, desc,
                    qiCost, cooldownTicks, baseDamage, chargeDamage);
        }

        private Tech(QixiaIdentity identity, String id, String cn, Tier tier, Shape shape,
                     String school, String desc, int qiCost, int cooldownTicks,
                     float baseDamage, float chargeDamage) {
            this.identity = identity;
            this.id = id;
            this.cn = cn;
            this.tier = tier;
            this.shape = shape;
            this.school = school;
            this.desc = desc;
            this.qiCost = qiCost;
            this.cooldownTicks = cooldownTicks;
            this.baseDamage = baseDamage;
            this.chargeDamage = chargeDamage;
        }

        public QixiaIdentity identity() {
            return identity;
        }

        public String id() {
            return id;
        }

        public String cn() {
            return cn;
        }

        public Tier tier() {
            return tier;
        }

        public String school() {
            return school;
        }

        public String desc() {
            return desc;
        }

        public int qiCost() {
            return qiCost < 0 ? QixiaArts.of(identity).qiCost() : qiCost;
        }

        public int cooldownTicks() {
            return cooldownTicks < 0 ? QixiaArts.of(identity).cooldownTicks() : cooldownTicks;
        }

        public float baseDamage() {
            return baseDamage < 0 ? QixiaArts.of(identity).baseDamage() : baseDamage;
        }

        public float chargeDamage() {
            return chargeDamage < 0 ? QixiaArts.of(identity).chargeDamage() : chargeDamage;
        }

        public int minCost() {
            return Math.max(1, Math.round(qiCost() * MIN_CHARGE));
        }

        public String cnFull() {
            return school + "·「" + cn + "」";
        }


        public static Tech byId(String raw) {
            String norm = raw == null ? "" : raw.trim().toLowerCase(java.util.Locale.ROOT);
            for (Tech tech : values()) {
                if (tech.id.equals(norm) || tech.cn.equals(raw)) {
                    return tech;
                }
            }
            return null;
        }

        public static List<Tech> of(QixiaIdentity identity) {
            List<Tech> out = new ArrayList<>();
            for (Tech tech : values()) {
                if (tech.identity == identity) {
                    out.add(tech);
                }
            }
            return out;
        }
    }

    private QixiaTechnique() {
    }

    public static boolean learned(ServerPlayer player, Tech tech) {
        return com.guoman.dimension.volumes.qixia.wuyi.Manual.knows(player,tech.id());
    }

    public static int learnedCount(ServerPlayer player, QixiaIdentity identity) {
        int n = 0;
        for (Tech tech : Tech.of(identity)) {
            if (learned(player, tech)) {
                n++;
            }
        }
        return n;
    }

    /** 全部 21 门里会了几门；本命七门开局自带，所以起步就是 7。 */
    public static int learnedCount(ServerPlayer player) {
        int n = 0;
        for (Tech tech : Tech.values()) {
            if (learned(player, tech)) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ 冷却

    public static int cooldownTicks(ServerPlayer player, Tech tech) {
        return player.getPersistentData().getInt(CD_PREFIX + tech.id);
    }

    public static void tickCooldowns(ServerPlayer player) {
        for (Tech tech : Tech.values()) {
            int cd = player.getPersistentData().getInt(CD_PREFIX + tech.id);
            if (cd > 0) {
                player.getPersistentData().putInt(CD_PREFIX + tech.id, cd - 1);
            }
        }
    }

    /**
     * 还剩多少冷却。
     *
     * <p>本命招式的冷却归 {@link QixiaArts} 管（还是原来那把剑的 200 tick 那一套），
     * 这里只是把两条计时线合成一个对外口径，免得剑那边要判断"这一招属于哪一套"。
     */
    public static int remaining(ServerPlayer player, Tech tech) {
        return tech.tier() == Tier.CORE
                ? QixiaArts.cooldownTicks(player, QixiaArts.of(tech.identity))
                : cooldownTicks(player, tech);
    }

    // ------------------------------------------------------------------ 施放

    public static boolean cast(ServerPlayer player, Tech tech, float charge) {
        if(player!=null && com.guoman.dimension.volumes.qixia.chord.Gathering.bound(player))return false;
        if(tech==null||!com.guoman.dimension.volumes.qixia.wuyi.Manual.ready(player,tech.id()))return false;
        if (tech.shape == Shape.CORE) {
            // 本命剑法仍走原实现，冷却与内力都由那边管，不在这里再扣一遍
            return QixiaArts.cast(player, QixiaArts.of(tech.identity), charge);
        }
        if(!EpicArts.classicReady(player,charge))return false;
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        // v16.41：进阶招式同样认剑——二十一式全是七门剑法里的，手里不是那一柄就不给放
        if (!QixiaArms.check(player, QixiaArms.ofSword(tech.identity), tech.cn())) {
            return false;
        }
        // v16.56：栏位——本命一式、进阶二式、绝学三式，低档剑开不到后两式
        if (!QixiaArms.checkSlot(player, tech.tier.ordinal() + 1, tech.cn())) {
            return false;
        }
        if (!learned(player, tech)) {
            player.displayClientMessage(Component.literal("「" + tech.cn() + "」尚未学会")
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        float c = Math.max(MIN_CHARGE, Math.min(1.0F, charge));

        int cd = cooldownTicks(player, tech);
        if (cd > 0) {
            player.displayClientMessage(Component.literal("「" + tech.cn() + "」尚需 "
                    + String.format("%.1f", cd / 20.0F) + " 秒").withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        QixiaIdentity own = QixiaPlayerData.identity(player);
        boolean nativeSword = own == tech.identity;
        int cost = Math.max(1, Math.round(tech.qiCost() * c * (nativeSword ? 1.0F : 1.2F)));
        if (!QixiaQi.consume(player, cost)) {
            player.displayClientMessage(Component.literal("内力不足：要 " + cost + "，现有 "
                    + QixiaQi.get(player)).withStyle(ChatFormatting.RED), true);
            return false;
        }

        int rep = QixiaReputation.level(player);
        float power = (tech.baseDamage() + tech.chargeDamage() * c)
                * (nativeSword ? 1.0F : 0.6F)
                * (1.0F + rep * 0.02F)
                // 熟练度：每 20 点 +8%，满熟练 +40%（线性，跟着熟练一起涨）
                * QixiaProficiency.damageFactor(player, tech.id);
        // 熟练度：放一次涨一分，冷却按熟练折短，满熟练直接没有间隔
        int cdTicks = QixiaProficiency.scaledCooldown(player, tech.id, tech.cooldownTicks());
        player.getPersistentData().putInt(CD_PREFIX + tech.id, cdTicks);
        int prof = QixiaProficiency.add(player, tech.id, QixiaProficiency.PER_CAST);

        EpicArts.classic(player,tech.identity,tech.id(),c,()->{
        switch (tech) {
            case HONGMAO_ADV -> longLine(player, level, c, power, 14.0, 1.2, tech, true);
            case LANTU_ADV -> longLine(player, level, c, power, 15.0, 1.0, tech, false);
            case DABEN_ADV -> longLine(player, level, c, power, 13.0, 1.4, tech, false);
            case SHALI_ADV -> violetCone(player, level, c, power);
            case DOUDOU_ADV -> needleRain(player, level, c, power);
            case HONGMAO_ULT -> flameRing(player, level, c, power);
            case LANTU_ULT -> frostRing(player, level, c, power);
            case DABEN_ULT -> quakeRing(player, level, c, power);
            case SHALI_ULT -> violetDance(player, level, c, power);
            case DADA_ADV -> whirlSlash(player, level, c, power);
            case DADA_ULT -> tempestField(player, level, c, power);
            case TIAOTIAO_ADV -> blink(player, level, c, power, 8.0, false);
            case TIAOTIAO_ULT -> blinkChain(player, level, c, power);
            case DOUDOU_ULT -> heal(player, level, c);
            default -> {
            }
        }
        });

        player.displayClientMessage(Component.literal(tech.cnFull() + "  §7-" + cost + " 内力 · "
                        + QixiaProficiency.label(player, tech.id))
                .withStyle(tech.identity.chatColor()), true);
        return true;
    }

    // ------------------------------------------------------------------ 各形态

    /** 贯穿剑气：沿视线一条线，{@code ignite} 决定是否点燃。 */
    private static void longLine(ServerPlayer player, ServerLevel level, float c, float power,
                                 double length, double width,
                                 Tech tech, boolean ignite) {
        Vec3 eye = player.getEyePosition();
        Vec3 dir = Footwork.aim(player).normalize();
        double len = length * (0.7 + 0.3 * c);
        QixiaArtHit.trail(level, eye, player.pick(len, 1, false).getLocation(), tech.identity.color(), .45);

        for (LivingEntity victim : line(player, level, len, width)) {
            victim.hurt(level.damageSources().playerAttack(player), power);
            if (ignite) {
                victim.igniteForSeconds(6.0F);
            } else if (tech == Tech.LANTU_ADV) {
                victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 140));
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
            } else if (tech == Tech.DABEN_ADV) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            }
            QixiaArts.push(victim, player.position(), 0.7, 0.3);
            QixiaFx.impact(level, victim.position().add(0.0, 1.0, 0.0), tech.identity.color(), 1.0F);
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                switch (tech) {
                    case HONGMAO_ADV -> SoundEvents.GHAST_SHOOT;
                    case LANTU_ADV -> SoundEvents.GLASS_BREAK;
                    default -> SoundEvents.LIGHTNING_BOLT_THUNDER;
                }, SoundSource.PLAYERS, 1.0F, 1.1F);

        // 奔雷破：命中点附近再补三道小雷
        if (tech == Tech.DABEN_ADV) {
            for (int i = 0; i < 3; i++) {
                final int idx = i;
                int delay = idx * 4;
                QixiaArts.schedule(player, level, delay, () -> {
                    Vec3 at = player.getEyePosition().add(dir.scale(len * (0.3 + idx * 0.25)));
                    BladeSignal.shape(level, BladeSignal.THUNDERBOMB, at.add(0, 2, 0), at,
                            tech.identity.color(), 1.1f, 10, idx);
                    for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                            player.getBoundingBox().inflate(len + 2.0D), e -> QixiaArtHit.permitted(player,e)
                                    && e.distanceToSqr(at) <= 9.0D && e instanceof Mob)) {
                        victim.hurt(level.damageSources().playerAttack(player), power * 0.45F);
                        victim.igniteForSeconds(3.0F);
                    }
                });
            }
        }
    }

    private static void violetCone(ServerPlayer player, ServerLevel level, float c, float power) {
        double range = 9.0 + 3.0 * c;
        QixiaArtHit.arcWave(level, player, range, Math.toDegrees(Math.acos(.62)), QixiaIdentity.SHALI.color());

        for (LivingEntity victim : QixiaArts.cone(player, level, range, 0.62)) {
            victim.hurt(level.damageSources().playerAttack(player), power);
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            QixiaArts.push(victim, player.position(), 1.2, 0.35);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 0.8F);
    }

    private static void needleRain(ServerPlayer player, ServerLevel level, float c, float power) {
        double range = 10.0 + 2.0 * c;
        QixiaArtHit.trail(level, player.getEyePosition(), player.pick(range, 1, false).getLocation(),
                QixiaIdentity.DOUDOU.color(), .3);
        List<LivingEntity> hit = QixiaArts.cone(player, level, range, 0.55);
        for (LivingEntity victim : hit) {
            victim.hurt(level.damageSources().playerAttack(player), power * 0.55F);
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
        }
        // 三段穿刺：隔 4 tick 再落两波，只打同一批人，伤害递减
        for (int wave = 1; wave <= 2; wave++) {
            int delay = wave * 4;
            float mul = wave == 1 ? 0.35F : 0.2F;
            QixiaArts.schedule(player, level, delay, () -> {
                for (LivingEntity victim : hit) {
                    if (QixiaArtHit.permitted(player,victim)) {
                        victim.hurt(level.damageSources().playerAttack(player), power * mul);
                        QixiaFx.impact(level, victim.position().add(0.0, 1.2, 0.0),
                                QixiaIdentity.DOUDOU.color(), 0.7F);
                    }
                }
            });
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1.0F, 1.3F);
    }

    private static void flameRing(ServerPlayer player, ServerLevel level, float c, float power) {
        double radius = 6.0 + 1.5 * c;
        ringVisual(level, player, radius, QixiaIdentity.HONGMAO.color());
        for (LivingEntity victim : QixiaArts.around(player, level, radius, true)) {
            victim.hurt(level.damageSources().playerAttack(player), power);
            victim.igniteForSeconds(8.0F);
            QixiaArts.push(victim, player.position(), 1.3, 0.5);
        }
        // 余烬复燃：10 tick 后再烧一次，六成力
        QixiaArts.schedule(player, level, 10, () -> {
            ringVisual(level, player, radius * 0.85, QixiaIdentity.HONGMAO.color());
            for (LivingEntity victim : QixiaArts.around(player, level, radius * 0.9, true)) {
                victim.hurt(level.damageSources().playerAttack(player), power * 0.6F);
                victim.igniteForSeconds(4.0F);
            }
        });
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.5F, 0.6F);
    }

    private static void frostRing(ServerPlayer player, ServerLevel level, float c, float power) {
        double radius = 5.0 + 1.5 * c;
        ringVisual(level, player, radius, QixiaIdentity.LANTU.color());
        for (LivingEntity victim : QixiaArts.around(player, level, radius, true)) {
            victim.hurt(level.damageSources().playerAttack(player), power);
            victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 200));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
            QixiaFx.impact(level, victim.position().add(0.0, 1.0, 0.0), QixiaIdentity.LANTU.color(), 1.0F);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.2F, 1.4F);
    }

    private static void quakeRing(ServerPlayer player, ServerLevel level, float c, float power) {
        double radius = 6.5 + 1.5 * c;
        ringVisual(level, player, radius, QixiaIdentity.DABEN.color());
        for (LivingEntity victim : QixiaArts.around(player, level, radius, true)) {
            victim.hurt(level.damageSources().playerAttack(player), power);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 1));
            QixiaArts.push(victim, player.position(), 2.2, 0.2);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4F, 0.7F);
    }

    private static void violetDance(ServerPlayer player, ServerLevel level, float c, float power) {
        double radius = 4.0 + 2.0 * c;
        for (int wave = 0; wave < 3; wave++) {
            final int idx = wave;
            int delay = wave * 6;
            float mul = 1.0F - wave * 0.28F;
            QixiaArts.schedule(player, level, delay, () -> {
                ringVisual(level, player, radius, QixiaIdentity.SHALI.color());
                for (LivingEntity victim : QixiaArts.around(player, level, radius, true)) {
                    victim.hurt(level.damageSources().playerAttack(player), power * mul);
                    if (idx < 2) {
                        // 前两段往中心拽
                        Vec3 d = player.position().subtract(victim.position());
                        victim.push(d.x * 0.09, 0.15, d.z * 0.09);
                        victim.hurtMarked = true;
                    } else {
                        QixiaArts.push(victim, player.position(), 1.4, 0.4);
                    }
                }
            });
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.2F, 0.9F);
    }

    private static void whirlSlash(ServerPlayer player, ServerLevel level, float c, float power) {
        double radius = 3.5 + 1.5 * c;
        for (int wave = 0; wave < 2; wave++) {
            int delay = wave * 5;
            float mul = wave == 0 ? 1.0F : 0.7F;
            QixiaArts.schedule(player, level, delay, () -> {
                ringVisual(level, player, radius, QixiaIdentity.DADA.color());
                for (LivingEntity victim : QixiaArts.around(player, level, radius, true)) {
                    victim.hurt(level.damageSources().playerAttack(player), power * mul);
                    QixiaArts.push(victim, player.position(), 0.9, 0.25);
                }
            });
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 1.1F, 1.0F);
    }

    private static void tempestField(ServerPlayer player, ServerLevel level, float c, float power) {
        double radius = 7.0 + 1.5 * c;
        for (int wave = 0; wave < 3; wave++) {
            int delay = wave * 8;
            float mul = wave == 2 ? 1.25F : 0.6F;
            boolean last = wave == 2;
            QixiaArts.schedule(player, level, delay, () -> {
                ringVisual(level, player, radius, QixiaIdentity.DADA.color());
                for (LivingEntity victim : QixiaArts.around(player, level, radius, true)) {
                    victim.hurt(level.damageSources().playerAttack(player), power * mul);
                    if (last) {
                        QixiaArts.push(victim, player.position(), 1.8, 0.55);
                    } else {
                        Vec3 d = player.position().subtract(victim.position());
                        victim.push(d.x * 0.11, 0.2, d.z * 0.11);
                        victim.hurtMarked = true;
                    }
                }
            });
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BREEZE_DEATH, SoundSource.PLAYERS, 1.3F, 0.9F);
    }

    /** 青光突进：顺着视线闪到前方，路径上的人受创；{@code chain} 由连突复用。 */
    private static void blink(ServerPlayer player, ServerLevel level, float c, float power,
                              double distance, boolean invisible) {
        Vec3 dir = Footwork.aim(player).normalize();
        Vec3 from=player.position();
        for (LivingEntity victim : Footwork.sweep(player,1.1,QixiaIdentity.TIAOTIAO.color())) {
            if(victim.getLastHurtByMob()==player)victim.invulnerableTime=0;
            victim.hurt(level.damageSources().playerAttack(player), power);
            QixiaFx.impact(level, victim.position().add(0.0, 1.0, 0.0),
                    QixiaIdentity.TIAOTIAO.color(), 1.0F);
        }
        level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 0.9F, 1.5F);
        if (invisible) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
        }
    }

    private static void blinkChain(ServerPlayer player, ServerLevel level, float c, float power) {
        QixiaArts.schedule(player, level, 0, () -> blink(player, level, c, power, 4.0, true));
        QixiaArts.schedule(player, level, 8, () -> blink(player, level, c, power * 0.85F, 4.0, false));
        QixiaArts.schedule(player, level, 16, () -> blink(player, level, c, power * 0.7F, 4.0, false));
    }

    private static void heal(ServerPlayer player, ServerLevel level, float c) {
        double radius = 6.0 + 2.0 * c;
        float amount = 8.0F + 10.0F * c;
        ringVisual(level, player, radius, QixiaIdentity.DOUDOU.color());
        player.heal(amount);
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));

        for (LivingEntity ally : QixiaArts.around(player, level, radius, false)) {
            if (ally instanceof Mob && !com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(player,ally)) {
                continue;
            }
            ally.heal(amount * 0.8F);
            ally.removeEffect(MobEffects.POISON);
            BladeSignal.shape(level, BladeSignal.RISE, ally.position(), ally.getEyePosition(),
                    0x68ffbb, .6f, 15, ally.getId());
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9F, 1.5F);
    }

    // ------------------------------------------------------------------ 工具

    /** 沿视线取一条"柱状"命中区：点到射线距离 ≤ width。 */
    private static List<LivingEntity> line(ServerPlayer player, ServerLevel level, double length, double width) {
        Vec3 eye = player.getEyePosition();
        Vec3 dir = Footwork.aim(player).normalize();
        List<LivingEntity> hits = new ArrayList<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(length), x -> QixiaArtHit.permitted(player,x) && x instanceof Mob)) {
            Vec3 d = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0).subtract(eye);
            double t = d.dot(dir);
            if (t < 0 || t > length) {
                continue;
            }
            double perp = d.subtract(dir.scale(t)).length();
            if (perp <= width + e.getBbWidth() * 0.5) {
                hits.add(e);
            }
        }
        return hits;
    }

    /** 绝学范围与实际判定半径共用同一个值。 */
    private static void ringVisual(ServerLevel level, ServerPlayer player, double radius, int color) {
        QixiaFx.ring(level, player.position(), radius, 30, color, player.getY() + 0.5, 0.9F);
    }
}
