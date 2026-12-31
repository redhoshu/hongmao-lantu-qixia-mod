package com.guoman.dimension.volumes.qixia.bestiary;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** The same collection rules apply in survival and creative. */
public class QixiaBestiaryItem extends Item {

    public QixiaBestiaryItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResultHolder.success(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }
        QixiaBestiaryMenu.open(serverPlayer);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.literal("右键翻开 · 每收录五种有额外经验").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("与生灵交互、持册潜行观察或击败它").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("物品入手即留存剪影与记录").withStyle(ChatFormatting.DARK_GRAY));
    }
}