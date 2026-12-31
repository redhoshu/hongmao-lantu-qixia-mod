package com.guoman.dimension.volumes.qixia.prologue;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

public final class MirrorBlankItem extends Item {
    public MirrorBlankItem(){super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand){
        if(p instanceof ServerPlayer sp)EndVow.recall(sp,true);
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand),level.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        lines.add(Component.literal("镜中无光  ·  尚缺一道末地星痕").withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal("击败末影龙，救下白猫，在他所指的星阵铸镜。").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("右键查看进度与坐标").withStyle(ChatFormatting.GOLD));
    }
}
