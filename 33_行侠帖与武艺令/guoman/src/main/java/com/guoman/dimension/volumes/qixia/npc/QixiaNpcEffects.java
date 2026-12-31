package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 七侠次元专用的状态效果。
 *
 * <p>只要一条：{@link #DOWNED}「倒地」。做成 MobEffect 而不是自己存 persistentData，
 * 是因为它需要三边同时知道——服务端判定不会再死、客户端拿它做镜头倾倒、
 * 属性系统自动把移速压到 5%。一个效果三处用，且天然随网络同步。
 */
public final class QixiaNpcEffects {

    /** 倒地：移速 -95%，无粒子、无图标闪烁，纯状态。 */
    public static final DeferredHolder<MobEffect, MobEffect> DOWNED = GuomanRegistries.MOB_EFFECTS.register(
            "qixia_downed",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8C1B1B) {
                {
                    this.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "downed_slow"),
                            -0.95D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                }
            });

    private QixiaNpcEffects() {
    }

    public static void init() {
        // 触发静态登记
    }
}
