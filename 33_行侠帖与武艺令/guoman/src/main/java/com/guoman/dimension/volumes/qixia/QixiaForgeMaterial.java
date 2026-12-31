package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 锻造材料表（v10.3）——"适配各种材料、跟别的模组联动"的唯一真值表。
 *
 * <p>五个维度抄匠魂（Tinkers' Construct）的分工，但换算成武侠剑的语言：
 * <ul>
 *   <li>{@code edge} 锋利 → 剑身：决定攻击伤害；</li>
 *   <li>{@code hard} 硬度 → 剑格：决定耐久上限；</li>
 *   <li>{@code weight} 重量 → 剑柄：越重越慢，也越吃手；</li>
 *   <li>{@code flex} 韧度 → 剑柄：耐久倍率（越韧越不容易崩口）；</li>
 *   <li>{@code qi} 内劲 → 剑穗：剑气威力与回气速度。</li>
 * </ul>
 *
 * <p><b>联动怎么做的</b>：不写死任何模组的物品注册名，而是按 <em>物品路径里的词根</em> 匹配
 * （{@code mekanism:ingot_steel}、{@code thermal:steel_ingot} 都会命中 {@code steel}），
 * 所以多一个模组的钢锭、青铜锭不用改代码；再加一层 {@code c:ingots} / {@code c:gems} 兜底，
 * 任何模组的锭只要进了通用标签，就能拿来锻造，走"异铁"档。
 * 真正认不出的（泥巴、腐肉）直接拒绝——不是所有东西都能进炉。
 */
public record QixiaForgeMaterial(String id, String cn,
                                 float edge, float hard, float weight, float flex, float qi,
                                 int tier) {

    /** 通用材料标签：任何模组的锭 / 宝石 / 粒，进炉走兜底档。 */
    private static final TagKey<Item> C_INGOTS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "ingots"));
    private static final TagKey<Item> C_GEMS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "gems"));
    private static final TagKey<Item> C_NUGGETS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "nuggets"));
    private static final TagKey<Item> GUOMAN_FORGE_MATERIALS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("guoman", "forge_materials"));

    /** 关键字 → 材料。匹配按"具体在前、通用在后"，见 {@link #of(ItemStack)}。 */
    private static final Map<String, QixiaForgeMaterial> BY_WORD = new LinkedHashMap<>();
    /** 完整 id → 材料。只用于词根会误伤的个例。 */
    private static final Map<String, QixiaForgeMaterial> BY_ID = new LinkedHashMap<>();
    /** 只用于匹配的别名（丝、线、羊毛），不算独立材料档，自检统计时排除。 */
    private static final java.util.Set<String> ALIASES = new java.util.LinkedHashSet<>();

    /** 兜底档：认得出是锭、但不在词表里（别的模组的自有合金）。 */
    public static final QixiaForgeMaterial FOREIGN = add(new QixiaForgeMaterial("foreign", "异铁", 6, 5, 5, 5, 2, 2));

    /**
     * 缠穗的软料（线、羊毛、皮革、羽毛、蛛丝）。
     * 锋利与硬度几乎为零，但韧度和内劲拉满——它只用来做剑穗，投进别的部位就是自找难看。
     */
    public static final QixiaForgeMaterial THREAD = add(
            new QixiaForgeMaterial("thread", "丝", 1, 1, 1, 9, 6, 2));

    static {
        // ---- 顶级
        add(new QixiaForgeMaterial("dragonsteel", "龙钢", 11, 10, 6, 5, 6, 5));
        add(new QixiaForgeMaterial("netherite", "下界合金", 10, 9, 7, 5, 4, 5));
        add(new QixiaForgeMaterial("refined_obsidian", "精炼黑曜石", 9, 10, 8, 3, 4, 4));
        add(new QixiaForgeMaterial("terrasteel", "泰拉钢", 9, 8, 5, 6, 9, 5));
        add(new QixiaForgeMaterial("diamond", "钻石", 9, 8, 3, 4, 3, 4));
        add(new QixiaForgeMaterial("cobalt", "钴蓝", 8, 5, 5, 5, 4, 4));
        add(new QixiaForgeMaterial("obsidian", "黑曜石", 8, 9, 8, 2, 3, 3));
        add(new QixiaForgeMaterial("osmium", "锇", 8, 8, 7, 3, 1, 4));
        add(new QixiaForgeMaterial("enderium", "末影合金", 8, 7, 5, 4, 6, 4));
        // ---- 中上
        add(new QixiaForgeMaterial("manasteel", "魔钢", 7, 6, 4, 6, 8, 4));
        add(new QixiaForgeMaterial("elementium", "源质钢", 7, 6, 4, 6, 9, 4));
        add(new QixiaForgeMaterial("steel", "钢", 7, 6, 5, 5, 2, 3));
        add(new QixiaForgeMaterial("emerald", "绿宝石", 7, 6, 3, 5, 4, 3));
        add(new QixiaForgeMaterial("uranium", "铀", 7, 6, 8, 4, 5, 3));
        // ---- 中
        add(new QixiaForgeMaterial("iron", "铁", 6, 5, 5, 4, 1, 2));
        add(new QixiaForgeMaterial("nickel", "镍", 6, 5, 5, 4, 1, 2));
        add(new QixiaForgeMaterial("invar", "殷钢", 6, 6, 6, 4, 2, 3));
        add(new QixiaForgeMaterial("signalum", "信素", 6, 5, 5, 5, 5, 3));
        add(new QixiaForgeMaterial("amethyst", "紫水晶", 6, 6, 2, 3, 8, 3));
        // ---- 中下
        add(new QixiaForgeMaterial("bronze", "青铜", 5, 5, 5, 5, 2, 2));
        add(new QixiaForgeMaterial("constantan", "康铜", 5, 5, 5, 6, 3, 2));
        add(new QixiaForgeMaterial("lumium", "流明", 5, 5, 4, 6, 7, 3));
        add(new QixiaForgeMaterial("quartz", "石英", 5, 4, 2, 3, 5, 2));
        // ---- 轻灵档
        add(new QixiaForgeMaterial("gold", "金", 4, 3, 6, 8, 6, 2));
        add(new QixiaForgeMaterial("electrum", "琥珀金", 4, 3, 6, 8, 6, 2));
        add(new QixiaForgeMaterial("silver", "银", 4, 3, 5, 6, 5, 2));
        add(new QixiaForgeMaterial("copper", "铜", 4, 4, 4, 6, 2, 1));
        add(new QixiaForgeMaterial("lapis", "青金石", 4, 3, 2, 3, 7, 2));
        add(new QixiaForgeMaterial("redstone", "红石", 4, 3, 2, 2, 6, 2));
        add(new QixiaForgeMaterial("lead", "铅", 4, 3, 9, 7, 1, 1));
        add(new QixiaForgeMaterial("stone", "石", 4, 4, 3, 3, 0, 0));
        // ---- 最底
        add(new QixiaForgeMaterial("tin", "锡", 3, 3, 4, 6, 2, 1));
        add(new QixiaForgeMaterial("zinc", "锌", 3, 3, 4, 5, 2, 1));
        add(new QixiaForgeMaterial("aluminum", "铝", 3, 3, 3, 6, 2, 1));
        add(new QixiaForgeMaterial("wood", "木", 3, 2, 2, 5, 1, 0));

        // 只对个例单独指认：aurichalcum 含 "chal" 之类容易被误伤的名称，不放词表
        BY_ID.put("minecraft:netherite_ingot", BY_WORD.get("netherite"));
        BY_ID.put("minecraft:netherite_scrap", BY_WORD.get("netherite"));
        BY_ID.put("minecraft:diamond", BY_WORD.get("diamond"));
        BY_ID.put("minecraft:emerald", BY_WORD.get("emerald"));
        BY_ID.put("minecraft:amethyst_shard", BY_WORD.get("amethyst"));
        BY_ID.put("minecraft:quartz", BY_WORD.get("quartz"));
        BY_ID.put("minecraft:lapis_lazuli", BY_WORD.get("lapis"));
        BY_ID.put("minecraft:redstone", BY_WORD.get("redstone"));
        BY_ID.put("minecraft:gold_ingot", BY_WORD.get("gold"));
        BY_ID.put("minecraft:iron_ingot", BY_WORD.get("iron"));
        BY_ID.put("minecraft:copper_ingot", BY_WORD.get("copper"));
        BY_ID.put("minecraft:obsidian", BY_WORD.get("obsidian"));
        BY_ID.put("minecraft:cobblestone", BY_WORD.get("stone"));
        BY_ID.put("minecraft:stone", BY_WORD.get("stone"));
        BY_ID.put("minecraft:oak_planks", BY_WORD.get("wood"));
        BY_ID.put("minecraft:stick", BY_WORD.get("wood"));

        // 软料别名：词表里的这些词都指向同一个"丝"档
        for (String alias : new String[]{"silk", "thread", "string", "wool", "leather", "feather", "web"}) {
            BY_WORD.put(alias, THREAD);
            ALIASES.add(alias);
        }
    }

    private static QixiaForgeMaterial add(QixiaForgeMaterial material) {
        BY_WORD.put(material.id(), material);
        return material;
    }

    /** 按关键字的呈现顺序：长的、具体的词先试，避免 "netherite" 被 "iron" 之类抢先。 */
    private static final String[] WORDS = {
            "dragonsteel", "netherite", "refined_obsidian", "refinedobsidian",
            "terrasteel", "elementium", "manasteel", "enderium", "signalum", "lumium",
            "electrum", "constantan", "invar", "bronze", "steel", "cobalt",
            "amethyst", "emerald", "diamond", "quartz", "lapis", "redstone",
            "obsidian", "osmium", "uranium", "lead", "silver", "nickel", "copper",
            "aluminum", "aluminium", "zinc", "tin", "gold", "iron",
            "planks", "wood", "cobblestone", "stone",
            // 软料：只用来做穗，所以放在词表最后，避免抢了金属的前缀
            "silk", "thread", "string", "wool", "leather", "feather", "web"
    };

    /**
     * 解析一件物品是什么料。认不出返回 {@code null}（锻造台会拒绝投料）。
     *
     * <p>判定顺序：完整 id 特例 → 词根 → 通用标签兜底 → 自建 {@code guoman:forge_materials} 标签。
     * 最后一条是留给整合包作者的：把自己的材料写进那个 tag，就能进炉（按异铁档）。
     */
    public static QixiaForgeMaterial of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        if (item == Items.AIR) {
            return null;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        QixiaForgeMaterial exact = BY_ID.get(key.toString());
        if (exact != null) {
            return exact;
        }
        String path = key.getPath().toLowerCase(Locale.ROOT);
        for (String word : WORDS) {
            if (path.contains(word)) {
                QixiaForgeMaterial material = BY_WORD.get(word);
                if (material != null) {
                    return material;
                }
            }
        }
        if (stack.is(C_INGOTS) || stack.is(C_GEMS) || stack.is(C_NUGGETS)
                || stack.is(GUOMAN_FORGE_MATERIALS)) {
            return FOREIGN;
        }
        return null;
    }

    public static QixiaForgeMaterial byId(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return BY_WORD.get(id);
    }

    /** 部件上记的是物品 id，这里按"当时的物品 id"重新解析一次料性。 */
    public static QixiaForgeMaterial resolve(String materialId) {
        if (materialId == null || materialId.isBlank()) {
            return FOREIGN;
        }
        QixiaForgeMaterial direct = byId(materialId);
        if (direct != null) {
            return direct;
        }
        ResourceLocation rl = ResourceLocation.tryParse(materialId);
        if (rl == null) {
            return FOREIGN;
        }
        Item item = BuiltInRegistries.ITEM.get(rl);
        if (item == Items.AIR) {
            return FOREIGN;
        }
        QixiaForgeMaterial material = of(new ItemStack(item));
        return material == null ? FOREIGN : material;
    }

    /** 是不是缠穗的软料。 */
    public boolean isThread() {
        return "thread".equals(id);
    }

    public static Map<String, QixiaForgeMaterial> all() {
        Map<String, QixiaForgeMaterial> out = new LinkedHashMap<>();
        BY_WORD.forEach((key, value) -> {
            if (!ALIASES.contains(key)) {
                out.put(key, value);
            }
        });
        return Map.copyOf(out);
    }

    /** 材料档位：0 勉强、1–2 寻常、3 上品、4–5 神兵。用于 tooltip 颜色与自检统计。 */
    public int tier() {
        return tier;
    }

    public String tierCn() {
        return switch (tier) {
            case 0 -> "粗料";
            case 1, 2 -> "寻常";
            case 3 -> "上品";
            default -> "神兵";
        };
    }
}
