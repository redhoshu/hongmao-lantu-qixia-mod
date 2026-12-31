package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 七把剑的剑台方块（v16.1）：OBJ 模型上架用的那一格。
 *
 * <p>id 由剑的物品名推出来——{@code qixia_changhong_sword} 对应的台子是
 * {@code qixia_changhong_altar}，跟资源包里 {@code <name>_altar} 的资产名对齐。
 * 七个台子共用同一份 obj（几何只有一份），方块模型和物品模型都指向
 * {@code models/item/qixia_<name>_sword.obj}，不再额外占一份网格。
 */
public final class QixiaSwordAltars {

    private static final Map<String, DeferredBlock<QixiaSwordAltarBlock>> ALTARS = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<Item>> ITEMS = new LinkedHashMap<>();

    static {
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            String id = altarId(identity);
            DeferredBlock<QixiaSwordAltarBlock> block = GuomanRegistries.BLOCKS.register(id,
                    () -> new QixiaSwordAltarBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            // OBJ 是薄壳，必须关遮挡剔除，否则贴着台子会被剔成半截
                            .noOcclusion()
                            .strength(2.0F, 6.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL)));
            ALTARS.put(id, block);
            DeferredItem<Item> item = GuomanRegistries.ITEMS.register(id,
                    () -> new BlockItem(block.get(), new Item.Properties()));
            ITEMS.put(id, item);
        }
    }

    private QixiaSwordAltars() {
    }

    /** 提前触发静态登记（在 {@link QixiaItems#init()} 里调一次）。 */
    public static void init() {
    }

    public static String altarId(QixiaIdentity identity) {
        return identity.swordItemId().replace("_sword", "_altar");
    }

    public static DeferredBlock<QixiaSwordAltarBlock> altar(QixiaIdentity identity) {
        return ALTARS.get(altarId(identity));
    }

    public static DeferredItem<Item> item(QixiaIdentity identity) {
        return ITEMS.get(altarId(identity));
    }

    public static Collection<DeferredItem<Item>> items() {
        return ITEMS.values();
    }
}
