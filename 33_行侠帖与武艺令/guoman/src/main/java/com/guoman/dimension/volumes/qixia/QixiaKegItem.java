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
 * 酒缸的方块物品（v16.29.1）：拆下来的缸带着酒。
 *
 * <p>放回去时把组件里的"哪一味、多少 mB"读回罐子；拆的时候由方块那边写好这份账。
 */
public class QixiaKegItem extends BlockItem {

    public QixiaKegItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, Player player, ItemStack stack,
                                                 BlockState state) {
        boolean handled = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
        return restore(level, pos, stack) || handled;
    }

    /** 把账读回罐子。抽出来是为了能单独验。 */
    public static boolean restore(Level level, BlockPos pos, ItemStack stack) {
        String wine = QixiaTankTag.wine(stack);
        int mb = QixiaTankTag.amount(stack);
        if (wine.isEmpty() || mb <= 0) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof QixiaBrewBlockEntity keg)) {
            return false;
        }
        keg.tank().setFluid(QixiaWineFluids.stack(wine, Math.min(mb, keg.capacity())));
        keg.restoreAge(QixiaTankTag.age(stack), QixiaTankTag.refined(stack));
        keg.setChanged();
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                TooltipFlag flag) {
        String wine = QixiaTankTag.wine(stack);
        int mb = QixiaTankTag.amount(stack);
        if (!wine.isEmpty() && mb > 0) {
            lines.add(Component.literal(QixiaWines.name(wine) + " · " + mb + " mB · ≈"
                            + (mb / QixiaWineFluids.BOWL_MB) + " 碗")
                    .withStyle(ChatFormatting.GOLD));
            if (QixiaTankTag.refined(stack)) {
                lines.add(Component.literal("已精酿").withStyle(ChatFormatting.YELLOW));
            }
        }
    }
}
