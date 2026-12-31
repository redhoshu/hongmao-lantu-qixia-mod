package com.guoman.dimension.enchant;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 附魔自检（v16.8）：只在 {@code GUOMAN_ENCHANT_TEST=1} 时跑。
 *
 * <p>验的是"配置有没有接上"，不是"手感好不好"——手感得进游戏。这里能客观量的是：
 * <ol>
 *   <li>十条剑铭在 {@code Registries.ENCHANTMENT} 里真的存在（JSON 编解码过了）；</li>
 *   <li>自定义物品标签解析成了几件（七剑 7、甲 11）；</li>
 *   <li>原版 {@code #minecraft:swords} / {@code #minecraft:chest_armor} 认不认我们的东西；</li>
 *   <li>附魔台 30 级真的摇得出这些剑铭（{@code getAvailableEnchantmentResults} 连摇 20 次并集）。</li>
 * </ol>
 */
public final class GuomanEnchantProbe {

    private static final int ROLLS = 20;
    private static final int TABLE_LEVEL = 30;

    private GuomanEnchantProbe() {
    }

    public static void onServerStarted(ServerStartedEvent event) {
        Registry<Enchantment> enchants = event.getServer().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        Registry<Item> items = event.getServer().registryAccess().registryOrThrow(Registries.ITEM);
        StringBuilder out = new StringBuilder();
        out.append("===== 附魔自检 v16.8 =====\n");

        // 1) 十条剑铭在不在
        int present = 0;
        for (GuomanEnchantments.Sig sig : GuomanEnchantments.sigs().values()) {
            ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT,
                    ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, sig.id()));
            Enchantment value = enchants.get(key);
            boolean ok = value != null;
            if (ok) {
                present++;
            }
            out.append("  剑铭 ").append(sig.id()).append("（").append(sig.cn()).append("）: ")
                    .append(ok ? "已注册，最大 " + value.getMaxLevel() + " 级" : "缺失")
                    .append('\n');
        }
        out.append("  合计：").append(present).append("/").append(GuomanEnchantments.sigs().size()).append('\n');

        // 2) 自定义标签
        List<ItemStack> swords = tagItems(items, "qixia_swords", out);
        List<ItemStack> armors = tagItems(items, "guoman_armor", out);

        // 3) 原版标签认不认
        int swordHit = 0;
        for (ItemStack stack : swords) {
            if (stack.is(ItemTags.SWORDS)) {
                swordHit++;
            }
        }
        out.append("  原版 #minecraft:swords 命中：").append(swordHit).append("/").append(swords.size()).append('\n');
        int chestHit = 0;
        for (ItemStack stack : armors) {
            if (stack.is(ItemTags.CHEST_ARMOR)) {
                chestHit++;
            }
        }
        out.append("  原版 #minecraft:chest_armor 命中：").append(chestHit).append("/").append(armors.size())
                .append("（七件侠装 + 果宝胸甲）\n");
        out.append("  附魔值：");
        for (ItemStack stack : swords) {
            out.append(stack.getItem().builtInRegistryHolder().getRegisteredName().replace("guoman:", ""))
                    .append('=').append(stack.getEnchantmentValue()).append("  ");
        }
        out.append('\n');

        // 4) 附魔台能不能摇出来
        java.util.Optional<HolderSet.Named<Enchantment>> namedTable = enchants.getTag(EnchantmentTags.IN_ENCHANTING_TABLE);
        HolderSet<Enchantment> tableSet = namedTable.isPresent() ? namedTable.get() : HolderSet.empty();
        if (tableSet.size() == 0) {
            out.append("  <<< #minecraft:in_enchanting_table 解析为空，附魔台摇不出任何东西\n");
        }
        for (ItemStack stack : swords) {
            roll(out, stack, tableSet);
        }
        for (ItemStack stack : armors) {
            roll(out, stack, tableSet);
        }

        // 5) 反面：不在这套标签里的东西摇不出剑铭
        ItemStack plainStone = new ItemStack(net.minecraft.world.item.Items.STONE);
        Set<String> stoneRolls = new LinkedHashSet<>();
        for (int i = 0; i < ROLLS; i++) {
            for (EnchantmentInstance instance : EnchantmentHelper.getAvailableEnchantmentResults(
                    TABLE_LEVEL, plainStone, tableSet.stream())) {
                stoneRolls.add(instance.enchantment.unwrapKey()
                        .map(k -> k.location().getPath()).orElse("?"));
            }
        }
        out.append("  对照（石头）能摇到：").append(stoneRolls.isEmpty() ? "无" : String.join("、", stoneRolls)).append('\n');
        out.append("===== 附魔自检结束 =====\n");

        GuomanMod.LOGGER.info(out.toString());
    }

    /** 附魔台 30 级连摇 20 次，把这件东西能摇出来的全列出来（并集，跟随机种子无关）。 */
    private static void roll(StringBuilder out, ItemStack stack, HolderSet<Enchantment> tableSet) {
        Set<String> rolled = new LinkedHashSet<>();
        for (int i = 0; i < ROLLS; i++) {
            List<EnchantmentInstance> list = EnchantmentHelper.getAvailableEnchantmentResults(
                    TABLE_LEVEL, stack, tableSet.stream());
            for (EnchantmentInstance instance : list) {
                String id = instance.enchantment.unwrapKey()
                        .map(k -> k.location().toString()).orElse("?");
                rolled.add(id.replace("guoman:", "").replace("minecraft:", "") + " " + roman(instance.level));
            }
        }
        out.append("  附魔台 30 级 ×").append(ROLLS).append("（")
                .append(stack.getItem().builtInRegistryHolder().getRegisteredName().replace("guoman:", ""))
                .append("）：").append(String.join("、", rolled)).append('\n');
    }

    /** 从自定义标签里取物品，顺带把"解析成几件"写进报告。 */
    private static List<ItemStack> tagItems(Registry<Item> items, String path, StringBuilder out) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, path));
        java.util.Optional<HolderSet.Named<Item>> named = items.getTag(tag);
        HolderSet<Item> set = named.isPresent() ? named.get() : HolderSet.empty();
        List<ItemStack> stacks = new ArrayList<>();
        for (Holder<Item> holder : set) {
            stacks.add(new ItemStack(holder.value()));
        }
        out.append("  标签 #guoman:").append(path).append("：").append(stacks.size()).append(" 件");
        if (stacks.isEmpty()) {
            out.append("  <<< 空标签，附魔会全部失效");
        }
        out.append('\n');
        return stacks;
    }

    private static String roman(int lv) {
        return switch (lv) {
            case 1 -> "Ⅰ";
            case 2 -> "Ⅱ";
            case 3 -> "Ⅲ";
            case 4 -> "Ⅳ";
            default -> "Ⅴ";
        };
    }
}
