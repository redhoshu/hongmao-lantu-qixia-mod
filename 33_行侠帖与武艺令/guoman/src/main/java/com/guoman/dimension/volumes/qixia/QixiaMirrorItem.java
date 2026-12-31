package com.guoman.dimension.volumes.qixia;


import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/** 同心镜折出一面圆形的裂隙，门面不占用或替换任何方块。 */
public class QixiaMirrorItem extends Item {

    /** 裂缝门 3 宽 3 高，立在身前 3 格。 */
    static final int HALF_WIDTH = 1;
    static final int HEIGHT = 3;
    static final int AHEAD = 3;
    static final int MIN_BLOCKS = 9;
    public static int requiredOpenings(){return MIN_BLOCKS;}
    private static final int COOLDOWN = 160;

    public QixiaMirrorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            cast(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** 对着方块右键也算——森林里几乎不可能点到空气。 */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (!context.getLevel().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            cast(serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }

    private void cast(ServerPlayer player) {
        if (player.getCooldowns().isOnCooldown(this)) {
            return;
        }
        if (QixiaDimension.inDimension(player)) {
            if(QixiaDimension.leave(player))player.getCooldowns().addCooldown(this, COOLDOWN);
            return;
        }
        if (openGate(player)) {
            player.getCooldowns().addCooldown(this, COOLDOWN);
        }
    }

    private static boolean openGate(ServerPlayer p) {
        ServerLevel level=p.serverLevel();
        var plan=QixiaProjection.rift(p);
        if(plan==null)return false;
        if(!QixiaProjection.inspect(level,plan).canBuild()){
            p.displayClientMessage(Component.literal("请在身前留出三格宽、三格高的空处。").withStyle(ChatFormatting.GOLD),true);
            return false;
        }
        if(!com.guoman.dimension.volumes.qixia.prologue.EndVisitor.open(p,plan.origin(),plan.facing())){
            p.displayClientMessage(Component.literal("附近已有镜门，请移步再试。"),true);return false;
        }
        level.playSound(null,plan.origin(),SoundEvents.END_PORTAL_FRAME_FILL,SoundSource.PLAYERS,.89F,.74F);
        level.playSound(null,plan.origin(),SoundEvents.AMETHYST_BLOCK_RESONATE,SoundSource.PLAYERS,1.1F,.87F);
        p.displayClientMessage(Component.literal("同心镜门已开  ·  站入圆心，停留一息半。").withStyle(ChatFormatting.AQUA),true);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("朝空地右键开镜门  ·  在圆心站定 1.5 秒").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("在七侠世界右键可回到来处").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal("末地铸镜  ·  镜门开启二十秒").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
