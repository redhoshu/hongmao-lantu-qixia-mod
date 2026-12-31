package com.guoman.dimension.volumes.qixia;

import net.minecraft.world.phys.Vec3;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * 七侠被动（方案 5.1 的"特长"一列，全部在这里落地）。
 *
 * <p>被动不做成"每 tick 检查一遍"的散装 if：那会让 7 个身份 × 每 tick 都跑一遍，
 * 而且容易和章节/师承互相打架。这里只挂四个事件钩子：
 * 出手（{@link #onAttack}）、挨打（{@link #onHurt}）、击杀（{@link #onKill}）、
 * 以及只给达达用的低频 tick（{@link #onTick}）。
 *
 * <p>数值都写得保守：被动是"手感差异"，不是"数值碾压"。真正的强度在剑与师承里。
 */
public final class QixiaPassiveSystem {

    private static final String COMBO_KEY = "qixia:combo";
    private static final String BIND_KEY = "qixia:bind";
    private static final String SHIELD_KEY = "qixia:shield_cd";
    private static final String HURT_GRACE_KEY = "qixia:hurt_grace";
    private static final String TIAOTIAO_SNEAK_KEY = "qixia:tiaotiao_sneak";
    /**
     * 大奔霸体的属性修饰符 id。
     *
     * <p>这里只能是"路径"，命名空间由 {@code fromNamespaceAndPath} 补上。
     * 早先写成 {@code "qixia:daben_arbiter"}，拼出来是 {@code guoman:qixia:daben_arbiter}，
     * 两个冒号 —— 玩家一挨打就会抛 {@code ResourceLocationException} 把服务端 tick 打断。
     */
    private static final String KKB_MODIFIER_ID = "daben_arbiter";

    private QixiaPassiveSystem() {
    }

    /** 出手：虹猫连击灼烧、莎丽叠缚、跳跳背刺。 */
    public static boolean backstab(ServerPlayer player, LivingEntity target) {
        return QixiaPlayerData.identity(player)==QixiaIdentity.TIAOTIAO &&
                target.getLookAngle().dot(player.position().subtract(target.position()).normalize()) < -.35;
    }

    public static void onAttack(ServerPlayer player, LivingEntity target) {
        QixiaIdentity identity = QixiaPlayerData.identity(player);
        if (identity == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        switch (identity) {
            case HONGMAO -> {
                int combo = player.getPersistentData().getInt(COMBO_KEY) + 1;
                player.getPersistentData().putInt(COMBO_KEY, combo >= 4 ? 0 : combo);
                if (combo >= 4) {
                    target.igniteForSeconds(3.0F);
                    for (LivingEntity extra : level.getEntitiesOfClass(LivingEntity.class,
                            target.getBoundingBox().inflate(2.5), e -> e != player && e!=target && e.isAlive()
                                && player.canAttack(e) && !player.isAlliedTo(e)
                                && !com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(player,e)
                                && (!(e instanceof net.minecraft.world.entity.TamableAnimal pet) || !pet.isOwnedBy(player)))) {
                        extra.igniteForSeconds(2.0F);
                        extra.hurt(level.damageSources().playerAttack(player), 3.0F);
                    }
                    BladeSignal.shape(level, BladeSignal.SEAL, target.position(), target.position(), identity.color(), 2.5f, 11, player.getId());
                }
            }
            case SHALI -> {
                int bind = target.getPersistentData().getInt(BIND_KEY) + 1;
                target.getPersistentData().putInt(BIND_KEY, bind);
                if (bind >= 4) {
                    target.getPersistentData().putInt(BIND_KEY, 0);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 6));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1));
                    BladeSignal.shape(level, BladeSignal.WALL, target.position(), target.getEyePosition(), identity.color(), .88f, 16, player.getId());
                }
            }
            case TIAOTIAO -> {
                if (backstab(player,target)) {
                    BladeSignal.shape(level, BladeSignal.ARC, player.getEyePosition(), target.getBoundingBox().getCenter(), identity.color(), .8f, 7, player.getId());
                }
            }
            default -> {
            }
        }
    }

    /** 挨打：蓝兔减伤回血、大奔低血霸体。 */
    public static void onHurt(ServerPlayer player, float amount) {
        QixiaIdentity identity = QixiaPlayerData.identity(player);
        if (identity == null) {
            return;
        }
        switch (identity) {
            case LANTU -> {
                // 3 秒减伤 20%：抗性 0 级是 20% 减伤，配合缓慢回血；宽限窗避免反复刷增益。
                player.getPersistentData().putInt(HURT_GRACE_KEY, 60);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
            }
            case DABEN -> {
                if (player.getHealth() / player.getMaxHealth() < 0.3F) {
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 0));
                    applyArbiterKnockback(player, true);
                } else {
                    applyArbiterKnockback(player, false);
                }
            }
            default -> {
            }
        }
    }

    /** 击杀：逗逗的药灵扩散。 */
    public static void onKill(ServerPlayer player, LivingEntity victim) {
        QixiaIdentity identity = QixiaPlayerData.identity(player);
        if (identity != QixiaIdentity.DOUDOU || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        BladeSignal.shape(level, BladeSignal.SEAL, victim.position(), victim.position(), identity.color(), 8f, 16, player.getId());
        for (Player ally : level.getPlayers(p -> p != player && p.distanceToSqr(victim) < 8.0 * 8.0)) {
            ally.heal(4.0F);
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0));
        }
        player.heal(2.0F);
    }

    /** 达达：每 30 秒给 8 格内同伴（含自己）一层护盾。 */
    public static void onTick(ServerPlayer player) {
        if (player.tickCount % 20 != 0) {
            return;
        }
        QixiaIdentity identity = QixiaPlayerData.identity(player);
        if (identity == null) {
            applyArbiterKnockback(player, false);
            return;
        }

        // 跳跳：潜行无脚步声（潜行时静音，起身即恢复）。
        boolean sneaking = player.isShiftKeyDown();
        if (identity == QixiaIdentity.TIAOTIAO) {
            boolean wasSneaking = player.getPersistentData().getBoolean(TIAOTIAO_SNEAK_KEY);
            if (sneaking != wasSneaking) {
                player.getPersistentData().putBoolean(TIAOTIAO_SNEAK_KEY, sneaking);
                player.setSilent(sneaking);
            }
        } else if (player.getPersistentData().getBoolean(TIAOTIAO_SNEAK_KEY)) {
            player.getPersistentData().putBoolean(TIAOTIAO_SNEAK_KEY, false);
            player.setSilent(false);
        }

        // 蓝兔受击宽限窗到期后自然失去抗性；buff 本身有时长，这里只兜底清静音/霸体。
        int grace = player.getPersistentData().getInt(HURT_GRACE_KEY);
        if (grace > 0) {
            player.getPersistentData().putInt(HURT_GRACE_KEY, grace - 1);
        }

        // 大奔霸体：血量回上来就撤掉击退抗性，避免常驻。
        if (identity != QixiaIdentity.DABEN) {
            applyArbiterKnockback(player, false);
        } else if (player.getHealth() / player.getMaxHealth() >= 0.3F) {
            applyArbiterKnockback(player, false);
        }

        if (identity != QixiaIdentity.DADA) {
            return;
        }
        int cooldown = player.getPersistentData().getInt(SHIELD_KEY);
        if (cooldown > 0) {
            player.getPersistentData().putInt(SHIELD_KEY, cooldown - 1);
            return;
        }
        player.getPersistentData().putInt(SHIELD_KEY, 30);
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        for (Player ally : level.getPlayers(p -> p.distanceToSqr(player) < 8.0 * 8.0)) {
            ally.setAbsorptionAmount(Math.max(ally.getAbsorptionAmount(), 6.0F));
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0));
        }
        BladeSignal.shape(level, BladeSignal.WALL, player.position(), player.position(), identity.color(), 8f, 14, player.getId());
        player.displayClientMessage(net.minecraft.network.chat.Component.literal("护盾铺开，八格内的同伴都罩着")
                .withStyle(net.minecraft.ChatFormatting.YELLOW), true);
    }

    /**
     * 大奔低血霸体：把击退抗性拉到 1（免疫击退）；脱离低血或身份被洗时摘掉修饰。
     * 用带固定 id 的属性修饰，反复开关不会叠出第二条。
     */
    private static void applyArbiterKnockback(ServerPlayer player, boolean on) {
        AttributeInstance attr = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (attr == null) {
            return;
        }
        ResourceLocation modId = ResourceLocation.fromNamespaceAndPath(
                com.guoman.dimension.GuomanMod.MOD_ID, KKB_MODIFIER_ID);
        boolean present = attr.getModifier(modId) != null;
        if (on && !present) {
            attr.addPermanentModifier(new AttributeModifier(modId, 1.0D, AttributeModifier.Operation.ADD_VALUE));
        } else if (!on && present) {
            attr.removeModifier(modId);
        }
    }

    /** 七侠残影试炼的落位印记。 */
    public static void echo(ServerLevel level, double x, double y, double z) {
        var at = new Vec3(x, y+.1, z);
        BladeSignal.shape(level, BladeSignal.SEAL, at, at, 0x5ffbea, 1.5f, 12, 0);
    }

    /** 保留给"误伤平民"的声望扣减入口（命令与自检可调）。 */
    public static void penalize(ServerPlayer player, int amount, String reason) {
        QixiaReputation.lose(player, amount, reason);
    }

    private static AABB around(Player player, double radius) {
        return player.getBoundingBox().inflate(radius);
    }
}
