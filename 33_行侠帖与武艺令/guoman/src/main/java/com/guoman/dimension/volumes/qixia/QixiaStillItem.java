package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * 出液口的方块物品（v16.29.1）：拆下来的塔带着塔肚里的酒和走到哪一步。
 *
 * <p>放回去接着走——甑里的东西在拆的时候已经不在了（料是实物，掉出来给你），
 * 但已经蒸出来的那点酒不会白费。
 */
public class QixiaStillItem extends BlockItem {

    public QixiaStillItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, Player player, ItemStack stack,
                                                 BlockState state) {
        boolean handled = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
        return restore(level, pos, stack) || handled;
    }

    /** 把账读回塔里。 */
    public static boolean restore(Level level, BlockPos pos, ItemStack stack) {
        boolean any = false;
        if (level.getBlockEntity(pos) instanceof QixiaStillBlockEntity still) {
            String wine = QixiaTankTag.wine(stack);
            int mb = QixiaTankTag.amount(stack);
            if (!wine.isEmpty() && mb > 0) {
                still.outTank().setFluid(QixiaWineFluids.stack(wine, Math.min(mb, QixiaStillBlockEntity.OUT_MB)));
                any = true;
            }
            int stage = QixiaTankTag.stage(stack);
            int left = QixiaTankTag.left(stack);
            if (stage > 0 && left > 0) {
                still.restoreProgress(QixiaTankTag.wine(stack), stage, left);
                any = true;
            }
            if (any) {
                still.setChanged();
            }
        }
        return any;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                TooltipFlag flag) {
        lines.add(Component.literal("成塔后持煤右键出液口添火").withStyle(ChatFormatting.GOLD));
        String wine = QixiaTankTag.wine(stack);
        int mb = QixiaTankTag.amount(stack);
        if (!wine.isEmpty() && mb > 0) {
            lines.add(Component.literal(QixiaWines.name(wine) + " · " + mb + " mB")
                    .withStyle(ChatFormatting.GOLD));
        }
        if (QixiaTankTag.stage(stack) > 0) {
            lines.add(Component.literal(QixiaTankTag.stage(stack) == 2 ? "蒸到一半" : "发到一半")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
