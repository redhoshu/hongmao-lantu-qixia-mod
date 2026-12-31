package com.guoman.dimension.volumes.qixia;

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

/**
 * 七侠山河图：拿在手上右键，展开成一册同心环地图。
 *
 * <p>对应暮色森林那本「魔法地图」——地图不是命令，是一件能传阅的物件：
 * 谁拿着都能看，画的是同一张图，只有"我踏足过哪几座"逐人不同。
 */
public class QixiaMapItem extends Item {

    public QixiaMapItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            QixiaAtlasMenu.open(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("右键展开：五环地标、雾障关隘、我在何处")
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("走过一座，图上就多一枚金点").withStyle(ChatFormatting.DARK_GRAY));
    }
}
