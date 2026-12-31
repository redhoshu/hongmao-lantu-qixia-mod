package com.guoman.dimension.volumes.qixia;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 泥土 + 水桶 = 泥巴（v16.37.1）。合成台和背包 2×2 都吃。
 *
 * <p>麻烦在"水桶不消耗"。原版对水桶走"容器返还"：材料结算时把水桶格子直接换成空桶——
 * 那不是不消耗，那是把水倒了。
 *
 * <p>{@code ItemCraftedEvent} 在材料结算之前发出，此时合成矩阵里水桶还在原位。
 * 把那桶水从格子撤走，再给玩家补一整个满桶，结算时就当这格本来是空的，
 * 既不产生空桶，也不白送桶。
 */
@EventBusSubscriber(modid = "guoman")
public final class QixiaMudCraft {

    private QixiaMudCraft() {
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!event.getCrafting().is(Blocks.MUD.asItem())) {
            return;
        }
        var matrix = event.getInventory();
        for (int i = 0; i < matrix.getContainerSize(); i++) {
            if (!matrix.getItem(i).is(Items.WATER_BUCKET)) {
                continue;
            }
            matrix.setItem(i, ItemStack.EMPTY);
            ItemStack back = new ItemStack(Items.WATER_BUCKET);
            if (!event.getEntity().getInventory().add(back)) {
                event.getEntity().drop(back, false);
            }
            return;
        }
    }
}
