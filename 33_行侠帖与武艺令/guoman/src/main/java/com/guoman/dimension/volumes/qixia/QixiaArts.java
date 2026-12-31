package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.Footwork;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.combat.QixiaArms;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import net.minecraft.ChatFormatting;
import com.guoman.dimension.volumes.qixia.combat.EpicArts;
import com.guoman.dimension.volumes.qixia.combat.QixiaMotion;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtHit;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * 七侠本命剑法（方案 8.7）。
 *
 * <p>骨架对着《小翔的修仙世界》的"功法 + 法术"两层：
 * <ul>
 *   <li><b>真气</b>：{@link QixiaQi} 一管一百点，脱战回充，施法扣、扣完进回气真空；</li>
 *   <li><b>蓄力</b>：按住蓄力，威力/范围/消耗都随蓄力时长线性放大（对着它的 Supreme 蓄力法术）；</li>
 *   <li><b>元素</b>：每人一门属性——火/冰/紫霞/雷/风/木——决定粒子、音效与命中附加效果；</li>
 *   <li><b>境界</b>：侠义声望每级 +2% 剑法伤害，刷满 10 级是 +20%，和修仙那边"境界加成法术强度"同构。</li>
 * </ul>
 *
 * <p>招式名全部取原著剑法表里的真名，不自己编：
 * 虹猫「火舞旋风」、蓝兔「冰天雪地」、莎丽「紫气东来」、大奔「雷霆万钧」、
 * 跳跳「风驰电掣」、逗逗「水漫金山」、达达「天旋地转」。
 *
 * <p>v16.41 之前剑不认主也能放，只是六成威力——那套软惩罚已经废掉：
 * 现在<b>手里不是这一门的那柄剑就放不出来</b>，与原著"剑法是剑的路数"对齐。
 *
 * <p>兵器口径统一在 {@link QixiaArms}，本类只负责七门本命大招的结算。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaArts {

    private static final String CD_PREFIX = "qixia:artcd:";
    private static final float MIN_CHARGE = 0.4F;
    /** 蓄力满所需 tick（和剑物品的 40 tick 对齐）。 */
    public static final int FULL_CHARGE_TICKS = 40;

    /** 一门本命剑法。 */
    public enum Art {
        HONGMAO(QixiaIdentity.HONGMAO, "长虹剑法", "火舞旋风",
                30, 200, 8.0F, 14.0F,
                "身前卷起火焰旋风：范围灼烧、掀翻并点燃敌手"),
        LANTU(QixiaIdentity.LANTU, "冰魄剑法", "冰天雪地",
                28, 180, 6.0F, 10.0F,
                "寒气铺开一片雪地：冻结、迟缓、削弱范围内的敌手"),
        SHALI(QixiaIdentity.SHALI, "紫云剑法", "紫气东来",
                26, 160, 8.0F, 12.0F,
                "紫气如台风推出：锥形重击，致盲并震退一线之敌"),
        DABEN(QixiaIdentity.DABEN, "奔雷剑法", "雷霆万钧",
                34, 240, 9.0F, 7.0F,
                "唤下数道落雷：每道独立结算，雷火交加、击退并点燃"),
        TIAOTIAO(QixiaIdentity.TIAOTIAO, "青光剑法", "风驰电掣",
                24, 140, 10.0F, 12.0F,
                "化青光前冲：掠过的敌手尽数受创，落地后疾行一段"),
        DOUDOU(QixiaIdentity.DOUDOU, "雨花剑法", "水漫金山",
                30, 220, 6.0F, 8.0F,
                "水幕漫开：同伴回血解毒，敌手中毒迟滞"),
        DADA(QixiaIdentity.DADA, "旋风剑法", "天旋地转",
                32, 260, 4.0F, 4.0F,
                "三段旋风领域：每段把敌手往中心拽，末段震开并给同伴护盾");

        private final QixiaIdentity identity;
        private final String school;
        private final String move;
        private final int qiCost;
        private final int cooldownTicks;
        private final float baseDamage;
        private final float chargeDamage;
        private final String desc;

        Art(QixiaIdentity identity, String school, String move, int qiCost, int cooldownTicks,
            float baseDamage, float chargeDamage, String desc) {
            this.identity = identity;
            this.school = school;
            this.move = move;
            this.qiCost = qiCost;
            this.cooldownTicks = cooldownTicks;
            this.baseDamage = baseDamage;
            this.chargeDamage = chargeDamage;
            this.desc = desc;
        }

        public QixiaIdentity identity() {
            return identity;
        }

        public String school() {
            return school;
        }

        public String move() {
            return move;
        }

        public int qiCost() {
            return qiCost;
        }

        public int cooldownTicks() {
            return cooldownTicks;
        }

        public float baseDamage() {
            return baseDamage;
        }

        public float chargeDamage() {
            return chargeDamage;
        }

        public String desc() {
            return desc;
        }

        /** 最省的一档（最小蓄力）要多少内力，用来判断"放不放得出"。 */
        public int minCost() {
            return Math.max(1, Math.round(qiCost * MIN_CHARGE));
        }

        public String cn() {
            return school + "·「" + move + "」";
        }
    }

    private QixiaArts() {
    }

    public static Art of(QixiaIdentity identity) {
        for (Art art : Art.values()) {
            if (art.identity == identity) {
                return art;
            }
        }
        return Art.HONGMAO;
    }

    // ------------------------------------------------------------------ 冷却

    private static String cdKey(Art art) {
        return CD_PREFIX + art.identity.id();
    }

    public static int cooldownTicks(ServerPlayer player, Art art) {
        return player.getPersistentData().getInt(cdKey(art));
    }

    public static void clearCooldown(ServerPlayer player, Art art) {
        player.getPersistentData().putInt(cdKey(art), 0);
    }

    public static void tickCooldowns(ServerPlayer player) {
        for (Art art : Art.values()) {
            int cd = cooldownTicks(player, art);
            if (cd > 0) {
                player.getPersistentData().putInt(cdKey(art), cd - 1);
            }
        }
    }

    // ------------------------------------------------------------------ 施放

    /**
     * 放剑法。
     *
     * @param charge 0..1 的蓄力比例，{@code 0} 视为点按（按最小档算）
     * @return 是否真的放出去了
     */
    public static boolean cast(ServerPlayer player, Art art, float charge) {
        if(player!=null && com.guoman.dimension.volumes.qixia.chord.Gathering.bound(player))return false;
        if(art==null||!com.guoman.dimension.volumes.qixia.wuyi.Manual.ready(player,art.identity().id()+"_core"))return false;
        if(!EpicArts.classicReady(player,charge))return false;
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        // v16.41：剑法认剑。手里不是这一门的那柄剑，招式根本起不来，真气一点不扣。
        if (!QixiaArms.check(player, QixiaArms.ofSword(art.identity), art.cn())) {
            return false;
        }
        float c = Math.max(MIN_CHARGE, Math.min(1.0F, charge));

        int cd = cooldownTicks(player, art);
        if (cd > 0) {
            player.displayClientMessage(Component.literal("「" + art.move() + "」尚需 "
                    + String.format("%.1f", cd / 20.0F) + " 秒").withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        QixiaIdentity own = QixiaPlayerData.identity(player);
        boolean nativeSword = own == art.identity;
        int cost = Math.max(1, Math.round(art.qiCost * c * (nativeSword ? 1.0F : 1.2F)));
        if (!QixiaQi.consume(player, cost)) {
            player.displayClientMessage(Component.literal("内力不足：要 " + cost + "，现有 "
                    + QixiaQi.get(player)).withStyle(ChatFormatting.RED), true);
            return false;
        }

        int rep = QixiaReputation.level(player);
        // 熟练度：本命剑法也认这一套——每 20 点 +8% 伤害，满熟练 +40%，冷却同时线性削短
        String techId = art.identity.id();
        float power = (art.baseDamage + art.chargeDamage * c)
                * (nativeSword ? 1.0F : 0.6F)
                * (1.0F + rep * 0.02F)
                * QixiaProficiency.damageFactor(player, techId);
        int cdTicks = QixiaProficiency.scaledCooldown(player, techId, art.cooldownTicks());
        player.getPersistentData().putInt(cdKey(art), cdTicks);
        QixiaProficiency.add(player, techId, QixiaProficiency.PER_CAST);

        EpicArts.classic(player,art.identity(),art.identity().id()+"_core",c,()->{
        switch (art) {
            case HONGMAO -> hongmao(player, level, c, power);
            case LANTU -> lantu(player, level, c, power);
            case SHALI -> shali(player, level, c, power);
            case DABEN -> daben(player, level, c, power);
            case TIAOTIAO -> tiaotiao(player, level, c, power);
            case DOUDOU -> doudou(player, level, c, power);
            case DADA -> dada(player, level, c, power);
        }
        });

        // 读招末尾踏步，下一刻由 CLASSIC 统一结算。
        if(Footwork.path(player)==null)lunge(player, level, art, c);
        player.displayClientMessage(Component.literal(art.cn() + "  §7-" + cost + " 内力 · "
                + QixiaProficiency.label(player, techId))
                .withStyle(art.identity.chatColor()), true);
        GuomanMod.LOGGER.info("[七侠] {} 施放 {}（蓄力 {}%，消耗 {} 内力）",
                player.getGameProfile().getName(), art.cn(), Math.round(c * 100), cost);
        return true;
    }

    // ------------------------------------------------------------------ 七门剑法

    /** 虹猫·火舞旋风：身周火旋，三段视觉 + 一次主伤 + 两次余波。 */
    private static void hongmao(ServerPlayer player, ServerLevel level, float c, float power) {
        double radius = 3.0 + 2.5 * c;
        QixiaFx.ring(level, player.position(), radius, 26, QixiaIdentity.HONGMAO.color(),
                player.getY() + 0.55, 0.75F);

        for (LivingEntity victim : around(player, level, radius, true)) {
            victim.hurt(level.damageSources().playerAttack(player), power);
            victim.igniteForSeconds(5.0F);
            push(victim, player.position(), 1.1, 0.45);
            QixiaFx.impact(level, victim.position().add(0.0, 1.0, 0.0), QixiaIdentity.HONGMAO.color(), 1.0F);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 1.3F, 0.7F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GHAST_SHOOT,
                SoundSource.PLAYERS, 0.9F, 1.4F);

        // 余波：每 6 tick 一圈火，伤害递减（只打一次主伤，余波是 40%）
        for (int i = 1; i <= 2; i++) {
            final int step = i;
            schedule(player, level, i * 6, () -> {
                QixiaFx.ring(level, player.position(), radius * 1.2, step,
                        QixiaIdentity.HONGMAO.color(), player.getY() + .18, 1f);
                for (LivingEntity victim : around(player, level, radius * 1.2, true)) {
                    victim.hurt(level.damageSources().playerAttack(player), power * 0.4F);
                    victim.igniteForSeconds(2.0F);
                }
            });
        }
    }

    /** 蓝兔·冰天雪地：一片雪地，冻结 + 迟缓 + 虚弱。 */
    private static void lantu(ServerPlayer player, ServerLevel level, float c, float power) {
        double radius = 4.0 + 3.0 * c;
        QixiaFx.ring(level, player.position(), radius * 0.9, 24, QixiaIdentity.LANTU.color(),
                player.getY() + 0.5, 0.8F);
        for (LivingEntity victim : around(player, level, radius, true)) {
            victim.hurt(level.damageSources().playerAttack(player), power);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3), player);
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0), player);
            victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 240));
            QixiaFx.impact(level, victim.position().add(0.0, 1.0, 0.0), QixiaIdentity.LANTU.color(), 0.9F);
        }
        // 雪地留痕：再飘两阵雪
        for (int i = 1; i <= 2; i++) {
            final int step = i;
            schedule(player, level, i * 8, () -> QixiaFx.ring(level, player.position(),
                    radius * (1.0 - step * .15), step, QixiaIdentity.LANTU.color(), player.getY() + .24, 1f));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK,
                SoundSource.PLAYERS, 1.1F, 0.6F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_HURT_FREEZE,
                SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    /** 莎丽·紫气东来：锥形紫气，致盲 + 震退。 */
    private static void shali(ServerPlayer player, ServerLevel level, float c, float power) {
        double range = 7.0 + 4.0 * c;
        QixiaArtHit.arcWave(level, player, range, Math.toDegrees(Math.acos(.62)), QixiaIdentity.SHALI.color());
        for (LivingEntity victim : cone(player, level, range, 0.62)) {
            victim.hurt(level.damageSources().playerAttack(player), power);
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0), player);
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 0), player);
            push(victim, player.position(), 1.6, 0.3);
            QixiaFx.impact(level, victim.position().add(0.0, 1.0, 0.0), QixiaIdentity.SHALI.color(), 1.0F);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL,
                SoundSource.PLAYERS, 1.0F, 0.8F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.2F, 0.7F);
    }

    /** 大奔·雷霆万钧：3–7 道错时落雷，先砸最近的敌手，多出来的雷随机撒在身前。 */
    private static void daben(ServerPlayer player, ServerLevel level, float c, float power) {
        int strikes = 3 + Math.round(4 * c);
        Vec3 look = Footwork.aim(player);
        Vec3 center = player.position().add(look.scale(5.0));

        // 落点：最近的敌手优先，雷追着人走（原著里这招是"万钧压顶"，不是撒豆子）
        List<Mob> targets = new ArrayList<>(level.getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(9.0), mob->QixiaArtHit.permitted(player,mob)));
        targets.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i < strikes; i++) {
            if (i < targets.size()) {
                points.add(targets.get(i).position());
            } else {
                double angle = Math.random() * Math.PI * 2.0;
                double r = 2.0 + Math.random() * 4.0;
                points.add(center.add(Math.cos(angle) * r, 0, Math.sin(angle) * r));
            }
        }
        dabenStrike(player, level, points.get(0), power, 0);
        for (int i = 1; i < points.size(); i++) {
            final int index = i;
            final Vec3 point = points.get(i);
            schedule(player, level, i * 3, () -> dabenStrike(player, level, point, power, index));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.PLAYERS, 1.0F, 1.3F);
    }

    private static void dabenStrike(ServerPlayer player, ServerLevel level, Vec3 point, float power, int index) {
        double x = point.x;
        double z = point.z;
        Vec3 strike = new Vec3(x, player.getY() + .2, z);
        BladeSignal.shape(level, BladeSignal.THUNDERBOMB, strike.add(0, 4.8, 0), strike,
                QixiaIdentity.DABEN.color(), 1.2f, 12, index);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(x - 2.2, player.getY() - 2.0, z - 2.2, x + 2.2, player.getY() + 2.6, z + 2.2),
                e -> QixiaArtHit.permitted(player,e))) {
            victim.hurt(level.damageSources().playerAttack(player), power * (index == 0 ? 1.15F : 1.0F));
            victim.igniteForSeconds(2.0F);
            push(victim, new Vec3(x, player.getY(), z), 0.9, 0.3);
        }
        level.playSound(null, x, player.getY(), z, SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.PLAYERS, 1.2F, 1.0F + index * 0.05F);
    }

    /** 跳跳·风驰电掣：青光突进，掠过者全中，落地疾行。 */
    private static void tiaotiao(ServerPlayer player, ServerLevel level, float c, float power) {
        for (LivingEntity victim : Footwork.sweep(player,1.25,QixiaIdentity.TIAOTIAO.color())) {
            if (!(victim instanceof Mob))continue;
            victim.hurt(level.damageSources().playerAttack(player), power);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), player);
            QixiaFx.impact(level, victim.position().add(0.0, 1.0, 0.0), QixiaIdentity.TIAOTIAO.color(), 0.9F);
        }

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, 120, 0));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS, 0.8F, 1.6F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW,
                SoundSource.PLAYERS, 0.9F, 1.7F);
    }

    /** 逗逗·水漫金山：水幕救人、药毒并用。 */
    private static void doudou(ServerPlayer player, ServerLevel level, float c, float power) {
        double radius = 6.0 + 3.0 * c;
        QixiaFx.wall(level, player.position(), radius * 0.92, 24, QixiaIdentity.DOUDOU.color(), 0.7F);

        float heal = 8.0F + 8.0F * c;
        for (Player ally : level.getPlayers(p -> p.distanceToSqr(player) <= radius * radius)) {
            ally.heal(heal);
            ally.removeEffect(MobEffects.POISON);
            ally.removeEffect(MobEffects.WITHER);
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1));
            // 自己脚下那颗会正对镜头，糊成一块绿方块——只给同伴播
            if (ally != player) {
                BladeSignal.shape(level, BladeSignal.RISE, ally.position(), ally.getEyePosition(),
                        0x68ffbb, .58f, 15, ally.getId());
            }
        }
        for (LivingEntity victim : around(player, level, radius, true)) {
            victim.hurt(level.damageSources().indirectMagic(player, player), power);
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 1), player);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0), player);
            QixiaFx.impact(level, victim.position().add(0.0, 1.0, 0.0), QixiaIdentity.DOUDOU.color(), 0.8F);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_SPLASH,
                SoundSource.PLAYERS, 1.4F, 0.8F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREWING_STAND_BREW,
                SoundSource.PLAYERS, 1.0F, 0.9F);
    }

    /** 达达·天旋地转：三段漩涡，首段当帧、后两段错时，拽人、末段震开、同伴护盾。 */
    private static void dada(ServerPlayer player, ServerLevel level, float c, float power) {
        double radius = 5.0 + 3.0 * c;
        dadaPulse(player, level, power, radius, 0);
        for (int pulse = 1; pulse < 3; pulse++) {
            final int index = pulse;
            schedule(player, level, pulse * 8, () -> dadaPulse(player, level, power, radius, index));
        }
        // 同伴护盾
        for (Player ally : level.getPlayers(p -> p.distanceToSqr(player) <= radius * radius)) {
            ally.setAbsorptionAmount(Math.max(ally.getAbsorptionAmount(), 6.0F));
        }
    }

    private static void dadaPulse(ServerPlayer player, ServerLevel level, float power, double radius, int index) {
        Vec3 at = player.position().add(0, .25 + index * .25, 0);
        BladeSignal.shape(level, index == 2 ? BladeSignal.SEAL : BladeSignal.WALL,
                at, at.add(0, 1.1, 0), QixiaIdentity.DADA.color(), (float) radius, 9, index);
        for (LivingEntity victim : around(player, level, radius, true)) {
            victim.hurt(level.damageSources().playerAttack(player), power);
            if (index < 2) {
                push(victim, player.position(), -0.35, 0.12);   // 往中心拽
            } else {
                push(victim, player.position(), 1.8, 0.5);      // 末段震开
            }
            QixiaFx.impact(level, victim.position().add(0.0, 1.0, 0.0), QixiaIdentity.DADA.color(),
                    index == 2 ? 1.1F : 0.7F);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                index == 2 ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.BREEZE_SHOOT,
                SoundSource.PLAYERS, 1.0F, 0.8F + index * 0.15F);
    }

    // ------------------------------------------------------------------ 工具

    /** 半径内活体；{@code hostileOnly} 时只挑 Mob，避免误伤队友和自家灵鸽。 */
    static List<LivingEntity> around(ServerPlayer player, ServerLevel level, double radius,
                                             boolean hostileOnly) {
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                e -> (hostileOnly?QixiaArtHit.permitted(player,e):e!=player && e.isAlive() && !com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.hostile(player,e)) && e.distanceToSqr(player) <= radius * radius
                        && (!hostileOnly || e instanceof Mob));
    }

    /** 视线锥：{@code cosThreshold} 约 0.62 ≈ 左右各 51°。 */
    static List<LivingEntity> cone(ServerPlayer player, ServerLevel level, double range,
                                           double cosThreshold) {
        Vec3 look = Footwork.aim(player).normalize();
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> {
                    if (!QixiaArtHit.permitted(player,e)) {
                        return false;
                    }
                    Vec3 d = e.position().subtract(player.position());
                    if (d.length() > range || d.lengthSqr() < 0.01) {
                        return false;
                    }
                    return d.normalize().dot(look) >= cosThreshold;
                });
    }

    static void push(LivingEntity entity, Vec3 center, double strength, double up) {
        Vec3 d = entity.position().subtract(center);
        double len = Math.max(0.001, Math.sqrt(d.x * d.x + d.z * d.z));
        entity.push(d.x / len * strength, up, d.z / len * strength);
        entity.hurtMarked = true;
    }

    // ------------------------------------------------------------------ 延时脉冲

    private record Pulse(ServerPlayer caster, ServerLevel level, long due, int slot,
                         net.minecraft.world.item.Item held, Runnable action) {}
    private static final List<Pulse> PULSES=new ArrayList<>();
    public static void cancelPulses(ServerPlayer p){PULSES.removeIf(job->job.caster==p);}
    public static void clearPulses(){PULSES.clear();}
    static void schedule(ServerPlayer player,ServerLevel level,int delayTicks,Runnable action) {
        PULSES.add(new Pulse(player,level,level.getGameTime()+delayTicks,player.getInventory().selected,
                player.getMainHandItem().getItem(),action));
    }
    @SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if(PULSES.isEmpty())return;
        for(var task:List.copyOf(PULSES)){
            var p=task.caster;
            if (p.level()!=task.level || !p.isAlive() || p.isRemoved() || p.isSpectator() ||
                    EpicArts.staggered(p) || task.held!=p.getMainHandItem().getItem() ||
                    task.slot!=p.getInventory().selected) { PULSES.remove(task);continue; }
            if(task.level.getGameTime()>=task.due && PULSES.remove(task)){
                try{task.action.run();}catch(RuntimeException ex){GuomanMod.LOGGER.warn("招式延时效果失败",ex);}
            }
        }
    }

    /**
     * 挥剑时往前踏半步。
     *
     * <p>纯动作没有位移，看着像"原地比划"；这里按招式给一个很小的水平推力，
     * 在本命剑接触帧前一刻迈步，与角色的蓄力时长同步。
     *
     * <p>三条保险：只在地面、前方 0.9 格要能站人（脚位空 + 脚下实心）才踏；
     * 飞行、坐骑、旁观都不踏。宁可少踏半步，也不能把人送下悬崖。
     */
    private static void lunge(ServerPlayer player, ServerLevel level, Art art, float c) {
        float power = switch (art) {
            case LANTU, TIAOTIAO -> 0.26F;
            case DABEN -> 0.24F;
            case SHALI -> 0.20F;
            case DOUDOU -> 0.17F;
            default -> 0.13F;
        };
        int delay = QixiaMotion.ultimate(art.identity().ordinal()).contactTick() - 1;
        float push = power * (0.85F + 0.15F * c);
        schedule(player, level, delay, () -> stepForward(player, push));
    }

    private static void stepForward(ServerPlayer player, float power) {
        // v10：原来要求"推的这一刻恰好 onGround + 正前方 0.9 格脚下实心"，
        // 台阶、半砖、斜坡、下坡都会漏判，火舞旋风在半数地形上像没位移。
        // 改成：只要没在飞、没在急坠，就探一个 ±25° 的扇面，1.4 格内任一格通得过就推。
        boolean ok = player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && !player.getAbilities().flying && player.getDeltaMovement().y > -0.5;
        if (!ok) {
            return;
        }
        Vec3 look = Footwork.aim(player);
        double len = Math.sqrt(look.x * look.x + look.z * look.z);
        double dx = len < 1.0E-4 ? 0.0 : look.x / len;
        double dz = len < 1.0E-4 ? 0.0 : look.z / len;
        ServerLevel level = player.serverLevel();
        boolean clear = false;
        for (int s = -1; s <= 1 && !clear; s++) {
            double a = s * 0.44;                      // ≈ ±25°
            double ca = Math.cos(a);
            double sa = Math.sin(a);
            double ux = dx * ca - dz * sa;
            double uz = dx * sa + dz * ca;
            for (double dist : new double[]{0.9, 1.4}) {
                BlockPos p = BlockPos.containing(player.getX() + ux * dist,
                        player.getY() + 0.5, player.getZ() + uz * dist);
                BlockPos up = p.above();
                boolean bodyFree = level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                        && level.getBlockState(up).getCollisionShape(level, up).isEmpty();
                boolean floor = false;
                for (int d = 1; d <= 2 && !floor; d++) {
                    BlockPos b = p.below(d);
                    floor = !level.getBlockState(b).getCollisionShape(level, b).isEmpty();
                }
                if (bodyFree && floor) {
                    clear = true;
                    break;
                }
            }
        }
        if (!clear) {
            return;
        }
        player.push(dx * power, 0.02, dz * power);
        player.hurtMarked = true;
        // 玩家不是普通实体：服务端改 deltaMovement 会被客户端下一帧的位置包冲掉，
        // 必须显式把"这一下速度"推给客户端，让它用自己的物理把半步走完
        player.connection.send(
                new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
        player.fallDistance = 0.0F;
    }
}



