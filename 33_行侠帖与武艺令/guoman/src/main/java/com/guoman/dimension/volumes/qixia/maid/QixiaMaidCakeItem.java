package com.guoman.dimension.volumes.qixia.maid;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** 玉蟾桂花糕可招募角色，也可对地召唤。 */
public class QixiaMaidCakeItem extends Item {

    public QixiaMaidCakeItem(Properties properties) {
        super(properties);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> lines,
                                         net.minecraft.world.item.TooltipFlag flag){
        lines.add(Component.literal("§6右键马三娘或魔教小兵结伴"));
        lines.add(Component.literal("§a空手右键管理任务与行囊"));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.FAIL;
        if (com.github.tartaricacid.touhoulittlemaid.util.PlaceHelper.notSuitableForPlaceMaid(level, at.below()))
            return InteractionResult.FAIL;
        var model = QixiaMaidModels.byIndex(serverLevel.random.nextInt(QixiaMaidModels.MA_SANNIANG.index()));
        var feet = net.minecraft.world.phys.Vec3.atBottomCenterOf(at);
        if (QixiaMaidSystem.spawnAt(serverLevel, feet, player.getYRot()+180F, model, player) == null)
            return InteractionResult.FAIL;
        player.displayClientMessage(Component.translatable("message.guoman.maid.summon", model.cn()), true);
        ItemStack stack = context.getItemInHand();
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
