package com.guoman.dimension.volumes.qixia.wuyi;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

public final class Pendant extends Item {
    public Pendant(){super(new Properties().stacksTo(1).rarity(Rarity.RARE));}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        if(player instanceof ServerPlayer p) Letters.open(p,null);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> tips,TooltipFlag flag){
        tips.add(Component.literal("§6持令右键请教师父，右键空处配招"));
        tips.add(Component.literal("§7在背包的令位佩戴，主动与心法共七格"));
        tips.add(Component.literal("§7佩令后空手潜行右键也可请教"));
        tips.add(Component.literal("§7拜访魔教请先主手亮令，交战时无效"));
    }
}
