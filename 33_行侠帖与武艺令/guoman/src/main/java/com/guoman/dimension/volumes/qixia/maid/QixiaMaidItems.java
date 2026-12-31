package com.guoman.dimension.volumes.qixia.maid;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;

/** 玉蟾桂花糕可招募指定角色或在空地召唤一位随从，控制权归车万女仆。 */
public final class QixiaMaidItems {

    public static final DeferredItem<Item> CAKE = GuomanRegistries.ITEMS.register("qixia_maid_cake",
            () -> new QixiaMaidCakeItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    private QixiaMaidItems() {
    }

    public static void init() {
        GuomanMod.LOGGER.info("[女仆] 桂花糕已登记（qixia_maid_cake）");
    }
}
