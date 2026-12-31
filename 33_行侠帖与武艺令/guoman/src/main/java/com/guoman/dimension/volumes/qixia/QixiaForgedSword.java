package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * 锻造剑的数值公式（v10.3）——<b>全模组只有这一份</b>。
 *
 * <p>部件 tooltip、成剑属性、剑气倍率、回气速度、自检日志全部从这里算，
 * 所以"铁剑身"在 tooltip 里写 +5.70、成剑后属性也是 +5.70，不会出现两处对不上。
 *
 * <p>分工（与 {@link QixiaForgeParts.Kind} 一一对应）：
 * <pre>
 *   伤害   = 0.95  × 剑身锋利 + 0.30 × 身份本命伤 + 0.10 × 剑格硬度
 *   攻速   = 0.40  × 身份本命速 − 0.04 × 剑柄重量
 *   耐久   = (800 + 130 × 剑格硬度) × (0.85 + 0.05 × 剑柄韧度)
 *   剑气   = 0.55  + 0.045 × 剑穗内劲
 *   回气   = 0.25  × 剑穗内劲（换算成 tick 提前）
 * </pre>
 *
 * <p>身份系数只保留三成/四成，是为了让"选了谁"仍有味道，但真正决定这把剑强不强的是你打了什么料——
 * 否则锻造就只是换皮。铁身铁格铁柄的一把剑略高于入门包送的素剑，钻石/下界/龙钢才明显越级。
 */
public final class QixiaForgedSword {

    private QixiaForgedSword() {
    }

    public static float bladeDamage(QixiaForgeMaterial blade) {
        return blade.edge() * 0.95F;
    }

    public static int guardDurability(QixiaForgeMaterial guard) {
        return Math.round(guard.hard() * 130.0F);
    }

    public static float gripSpeed(QixiaForgeMaterial grip) {
        return -grip.weight() * 0.04F;
    }

    public static float gripDurability(QixiaForgeMaterial grip) {
        return 0.85F + grip.flex() * 0.05F;
    }

    public static float boltFactorOf(QixiaForgeMaterial tassel) {
        return 0.55F + tassel.qi() * 0.045F;
    }

    public static float regenBonusOf(QixiaForgeMaterial tassel) {
        return tassel.qi() * 0.100F;
    }

    /** 成剑的攻击伤害（原版口径：这是"相对空手 1 伤"的绝对值，写组件时要减 1）。 */
    public static float damageOf(QixiaIdentity identity,
                                 QixiaForgeMaterial blade, QixiaForgeMaterial guard,
                                 QixiaForgeMaterial grip, QixiaForgeMaterial tassel) {
        return bladeDamage(blade)
                + identity.swordDamage() * 0.30F
                + guard.hard() * 0.10F
                + tassel.flex() * 0.02F;
    }

    /** 成剑的攻击速度（同样是绝对值，组件里要写成相对空手 4.0 的增量）。 */
    public static float speedOf(QixiaIdentity identity,
                                QixiaForgeMaterial guard, QixiaForgeMaterial grip) {
        return identity.swordSpeed() * 0.40F + gripSpeed(grip) - guard.weight() * 0.01F;
    }

    /** 成剑耐久。 */
    public static int durabilityOf(QixiaForgeMaterial guard, QixiaForgeMaterial grip) {
        return Math.max(200, Math.round((800.0F + guardDurability(guard)) * gripDurability(grip)));
    }

    /** 这把剑读出来的四件料（顺序：剑身|剑格|剑柄|剑穗）；不是锻造剑返回 null。 */
    public static QixiaForgeMaterial[] materialsOf(ItemStack stack) {
        String forged = stack.get(QixiaForgeParts.SWORD_FORGED);
        if (forged == null || forged.isBlank()) {
            return null;
        }
        return QixiaForgeParts.resolveAll(forged);
    }

    public static boolean isForged(ItemStack stack) {
        String forged = stack.get(QixiaForgeParts.SWORD_FORGED);
        return forged != null && !forged.isBlank();
    }

    /**
     * 把四件料打成一把剑：写属性组件、耐久、名字、稀有度，并把"用了什么料"记进组件。
     *
     * <p>名字不覆盖原剑名，而是加前缀：{@code 玄铁·长虹剑}。玩家一眼看出这是自己打的，
     * 也一眼看出打的什么料——工具提示里还能翻到四件明细。
     */
    public static ItemStack forge(QixiaIdentity identity, String forged,
                                  QixiaForgeMaterial blade, QixiaForgeMaterial guard,
                                  QixiaForgeMaterial grip, QixiaForgeMaterial tassel) {
        ItemStack stack = new ItemStack(QixiaItems.sword(identity).get());
        stack.set(QixiaForgeParts.SWORD_FORGED, forged);

        float damage = damageOf(identity, blade, guard, grip, tassel);
        float speed = speedOf(identity, guard, grip);
        ItemAttributeModifiers mods = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage - 1.0D,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, mods);
        stack.set(DataComponents.MAX_DAMAGE, durabilityOf(guard, grip));
        stack.set(DataComponents.DAMAGE, 0);
        stack.set(DataComponents.RARITY, Rarity.EPIC);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(blade.cn() + "·" + identity.swordCn())
                .withStyle(ChatFormatting.GOLD));
        return stack;
    }

    /** 剑上的四件料明细（给 tooltip 用）。 */
    public static void appendForgedLines(ItemStack stack, java.util.List<Component> lines) {
        QixiaForgeMaterial[] mats = materialsOf(stack);
        if (mats == null) {
            return;
        }
        lines.add(Component.literal("天工锻造 · 四件料").withStyle(ChatFormatting.GOLD));
        QixiaForgeParts.Kind[] kinds = QixiaForgeParts.Kind.values();
        for (int i = 0; i < 4 && i < mats.length; i++) {
            lines.add(Component.literal("  " + kinds[i].cn() + "：" + mats[i].cn()
                            + "（" + mats[i].tierCn() + "）")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
