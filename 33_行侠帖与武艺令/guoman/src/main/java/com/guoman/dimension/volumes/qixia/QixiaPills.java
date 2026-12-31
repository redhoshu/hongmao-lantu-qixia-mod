package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredItem;
import java.util.List;

/**
 * 丹药（v14.0 起，v16.18 添洗脉丹）。
 *
 * <p>真气丹扩丹田：每颗 +{@link #ZHENQI_GAIN} 点上限——吃得越多，能连的招越多，
 * 但招式消耗是绝对值，所以它带来的是"续航"而不是"伤害"。
 *
 * <p>回气丹补现状：服下后几秒内把真气推满（按十段走，看得见涨），
 * 这段丹力不吃饱食、也不受施法后的回气真空限制。
 *
 * <p>洗脉丹（v16.18）洗丹毒：凡服一丹积一分丹毒（{@link QixiaDanDu}），
 * 这颗一次洗掉 {@link QixiaDanDu#CLEAR_PER_PILL} 点。
 *
 * <p>报数只说"服下之后是多少"，不解释上限有没有顶——玩家要的是手感，不是公式。
 */
public final class QixiaPills {

    /** 一颗真气丹扩多少上限。 */
    public static final int ZHENQI_GAIN = 5;

    public static final DeferredItem<Item> ZHENQI_DAN = GuomanRegistries.ITEMS.register("qixia_zhenqi_dan",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (!level.isClientSide() && player instanceof ServerPlayer server) {
                        int before = QixiaQi.max(server);
                        int after = QixiaQi.addMax(server, ZHENQI_GAIN);
                        if (!server.isCreative()) {
                            stack.shrink(1);
                        }
                        server.getCooldowns().addCooldown(this, 20);
                        int du = QixiaDanDu.add(server, QixiaDanDu.PER_PILL);
                        QixiaNotice.push(server, Component.literal(
                                "服真气丹 · 丹田 " + before + " → " + after + " · 丹毒 " + du)
                                .withStyle(ChatFormatting.GOLD));
                        if (level instanceof ServerLevel serverLevel) {
                            BladeSignal.shape(serverLevel, BladeSignal.RISE, server.position(), server.getEyePosition(), 0xffde83, .72f, 14, server.getId());
                            serverLevel.playSound(null, server.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                                    SoundSource.PLAYERS, 0.8F, 1.2F);
                        }
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }

                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                            TooltipFlag flag) {
                    lines.add(Component.literal("服之扩丹田：真气上限 +" + ZHENQI_GAIN)
                            .withStyle(ChatFormatting.GOLD));
                    lines.add(Component.literal("  丹田越大，一次能连的招越多").withStyle(ChatFormatting.GRAY));
                    lines.add(Component.literal("  凡服一丹，丹毒 +" + QixiaDanDu.PER_PILL)
                            .withStyle(ChatFormatting.DARK_GRAY));
                    lines.add(Component.literal("  炼自 · 紫水晶 / 蜜脾 / 发光浆果").withStyle(ChatFormatting.DARK_GRAY));
                }
            });

    public static final DeferredItem<Item> HUIQI_DAN = GuomanRegistries.ITEMS.register("qixia_huiqi_dan",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (!level.isClientSide() && player instanceof ServerPlayer server) {
                        QixiaQi.startPill(server);
                        if (!server.isCreative()) {
                            stack.shrink(1);
                        }
                        server.getCooldowns().addCooldown(this, 40);
                        int du = QixiaDanDu.add(server, QixiaDanDu.PER_PILL);
                        QixiaNotice.push(server, Component.literal(
                                "服回气丹 · 五息之内真气尽复 · 丹毒 " + du)
                                .withStyle(ChatFormatting.LIGHT_PURPLE));
                        if (level instanceof ServerLevel serverLevel) {
                            BladeSignal.shape(serverLevel, BladeSignal.RISE, server.position(), server.getEyePosition(), 0xe195ff, .72f, 14, server.getId());
                            serverLevel.playSound(null, server.blockPosition(), SoundEvents.BREWING_STAND_BREW,
                                    SoundSource.PLAYERS, 0.9F, 1.1F);
                        }
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }

                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                            TooltipFlag flag) {
                    lines.add(Component.literal("服之回气：五息内补满整管真气")
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                    lines.add(Component.literal("  丹力回气不吃饱食，也不受回气真空限制")
                            .withStyle(ChatFormatting.GRAY));
                    lines.add(Component.literal("  凡服一丹，丹毒 +" + QixiaDanDu.PER_PILL)
                            .withStyle(ChatFormatting.DARK_GRAY));
                    lines.add(Component.literal("  炼自 · 发光浆果 / 糖").withStyle(ChatFormatting.DARK_GRAY));
                }
            });

    /** 洗脉丹（v16.18）：把经脉里积下的丹毒洗掉一截。 */
    public static final DeferredItem<Item> XIMAI_DAN = GuomanRegistries.ITEMS.register("qixia_ximai_dan",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (!level.isClientSide() && player instanceof ServerPlayer server) {
                        int before = QixiaDanDu.add(server, QixiaDanDu.PER_PILL);
                        int after = QixiaDanDu.clear(server, QixiaDanDu.CLEAR_PER_PILL);
                        if (!server.isCreative()) {
                            stack.shrink(1);
                        }
                        server.getCooldowns().addCooldown(this, 40);
                        QixiaNotice.push(server, Component.literal(
                                "服洗脉丹 · 洗去丹毒 " + (before - after) + " · 尚余 " + after)
                                .withStyle(ChatFormatting.GREEN));
                        if (level instanceof ServerLevel serverLevel) {
                            BladeSignal.shape(serverLevel, BladeSignal.RISE, server.position(), server.getEyePosition(), 0x6cf9a4, .72f, 14, server.getId());
                            serverLevel.playSound(null, server.blockPosition(), SoundEvents.BREWING_STAND_BREW,
                                    SoundSource.PLAYERS, 0.7F, 0.9F);
                        }
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }

                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                            TooltipFlag flag) {
                    lines.add(Component.literal("服之洗脉：洗去丹毒 " + QixiaDanDu.CLEAR_PER_PILL + " 点")
                            .withStyle(ChatFormatting.GREEN));
                    lines.add(Component.literal("  丹药服多了会积丹毒，这一味专门往回抹")
                            .withStyle(ChatFormatting.GRAY));
                    lines.add(Component.literal("  炼自 · 发光浆果 / 糖 / 蜜脾").withStyle(ChatFormatting.DARK_GRAY));
                }
            });

    private QixiaPills() {
    }

    public static void init() {
        // 静态字段已在类加载时登记
    }
}
