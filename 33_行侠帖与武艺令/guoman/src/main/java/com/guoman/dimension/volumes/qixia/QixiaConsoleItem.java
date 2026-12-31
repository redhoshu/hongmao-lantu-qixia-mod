package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

/** The client waits for a status reply. The server checks the held item for every action. */
public final class QixiaConsoleItem extends Item {
    public QixiaConsoleItem(){super(new Properties().stacksTo(1).rarity(Rarity.EPIC));}
    @Override public InteractionResultHolder<ItemStack> use(Level world,Player user,InteractionHand hand){
        var stack=user.getItemInHand(hand);
        if(!QixiaConsole.holds(user)){
            if(!world.isClientSide())user.displayClientMessage(Component.literal("天机令仅限创造模式使用"),true);
            return InteractionResultHolder.fail(stack);
        }
        if(user instanceof ServerPlayer p)QixiaConsole.open(p);
        return InteractionResultHolder.sidedSuccess(stack,world.isClientSide());
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        lines.add(Component.literal("创造专用 · 右键展开演武台").withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal("七剑合璧　角色试镜　招式特效　演武调配").withStyle(ChatFormatting.GRAY));
    }
}
