package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 剑的四个部件 + 锻造锤（v10.3）。
 *
 * <p>"本命剑拆成部件"落到物品上就是四件东西：剑身、剑格、剑柄、剑穗。
 * 每件只用 <b>一个物品 id</b>，具体料子记在组件 {@code guoman:qixia_part_material} 里
 * （存的是当时那件材料的物品 id，不是数值）——所以材料表以后加档、改数值，
 * 仓库里已经锻好的旧部件会跟着一起变，不存在"老部件用老数值"的分叉。
 *
 * <p>四件各管一件事，合起来才是剑：剑身定伤害、剑格定耐久、剑柄定手感、剑穗定内劲。
 */
public final class QixiaForgeParts {

    /** 部件种类：投料份数就是"这件部件吃多少料"。 */
    public enum Kind {
        BLADE("blade", "剑身", 3, "刃管砍多疼：料越锋利越狠"),
        GUARD("guard", "剑格", 2, "格管能扛几下：料越硬越经打"),
        GRIP("grip", "剑柄", 1, "柄管出手快慢：越轻越顺手，越韧越耐用"),
        TASSEL("tassel", "剑穗", 1, "穗管剑气与回气：内劲足，剑就顺");

        private final String id;
        private final String cn;
        private final int cost;
        private final String role;

        Kind(String id, String cn, int cost, String role) {
            this.id = id;
            this.cn = cn;
            this.cost = cost;
            this.role = role;
        }

        public String id() {
            return id;
        }

        public String cn() {
            return cn;
        }

        public int cost() {
            return cost;
        }

        public String role() {
            return role;
        }

        public static Kind byId(String id) {
            for (Kind kind : values()) {
                if (kind.id.equals(id)) {
                    return kind;
                }
            }
            return null;
        }
    }

    /** 部件上的料：材料物品 id（如 {@code minecraft:iron_ingot}）。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> PART_MATERIAL =
            GuomanRegistries.DATA_COMPONENTS.register("qixia_part_material",
                    () -> DataComponentType.<String>builder()
                            .persistent(com.mojang.serialization.Codec.STRING)
                            .build());

    /**
     * 成剑时记的四件料，形如 {@code "minecraft:iron_ingot|minecraft:gold_ingot|...|..."}，
     * 顺序固定 剑身|剑格|剑柄|剑穗。数值不落盘，进游戏现算。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SWORD_FORGED =
            GuomanRegistries.DATA_COMPONENTS.register("qixia_sword_forged",
                    () -> DataComponentType.<String>builder()
                            .persistent(com.mojang.serialization.Codec.STRING)
                            .build());

    private static final Map<Kind, DeferredItem<Item>> PARTS = new LinkedHashMap<>();

    public static final DeferredItem<Item> HAMMER = GuomanRegistries.ITEMS.register("qixia_forge_hammer",
            () -> new Item(new Item.Properties().stacksTo(1).durability(512).rarity(Rarity.UNCOMMON)));

    static {
        for (Kind kind : Kind.values()) {
            PARTS.put(kind, GuomanRegistries.ITEMS.register("qixia_part_" + kind.id(),
                    () -> new QixiaPartItem(kind, new Item.Properties().stacksTo(16)
                            .rarity(Rarity.COMMON))));
        }
    }

    private QixiaForgeParts() {
    }

    public static void init() {
        // 触发静态登记
    }

    public static DeferredItem<Item> part(Kind kind) {
        return PARTS.get(kind);
    }

    public static DeferredItem<Item> hammer() {
        return HAMMER;
    }

    /** 造一件部件（料记在组件里）。 */
    public static ItemStack partStack(Kind kind, QixiaForgeMaterial material) {
        ItemStack stack = new ItemStack(part(kind).get());
        stack.set(PART_MATERIAL, material.id());
        return stack;
    }

    /** 部件上记的料（认不出就是兜底异铁）。 */
    public static QixiaForgeMaterial materialOf(ItemStack stack) {
        String id = stack.get(PART_MATERIAL);
        return QixiaForgeMaterial.resolve(id);
    }

    public static Kind kindOf(ItemStack stack) {
        if (!(stack.getItem() instanceof QixiaPartItem part)) {
            return null;
        }
        return part.kind();
    }

    public static boolean isPart(ItemStack stack) {
        return stack.getItem() instanceof QixiaPartItem;
    }

    /** 四件料拼成组件值。 */
    public static String encode(ItemStack blade, ItemStack guard, ItemStack grip, ItemStack tassel) {
        return materialIdOf(blade) + "|" + materialIdOf(guard) + "|" + materialIdOf(grip) + "|"
                + materialIdOf(tassel);
    }

    static String materialIdOf(ItemStack stack) {
        String id = stack.get(PART_MATERIAL);
        return id == null || id.isBlank() ? "guoman:foreign" : id;
    }

    /** 拆开组件值 → 四件料的材料物品 id。 */
    public static String[] decode(String forged) {
        if (forged == null || forged.isBlank()) {
            return new String[0];
        }
        return forged.split("\\|");
    }

    /** 组件值 → 四件材料（长度不足时用兜底补）。 */
    public static QixiaForgeMaterial[] resolveAll(String forged) {
        String[] ids = decode(forged);
        QixiaForgeMaterial[] out = new QixiaForgeMaterial[4];
        for (int i = 0; i < 4; i++) {
            out[i] = i < ids.length ? QixiaForgeMaterial.resolve(ids[i]) : QixiaForgeMaterial.FOREIGN;
        }
        return out;
    }

    /**
     * 自检：部件齐不齐、料表能不能认、一把"铁身 + 金格 + 木柄 + 紫水晶穗"的剑数值是否落点。
     * 只跑纯计算，不碰世界——开服日志里就能看出这条链断没断。
     */
    public static String selfTest() {
        int parts = 0;
        for (Kind kind : Kind.values()) {
            if (part(kind).isBound()) {
                parts++;
            }
        }
        int materials = QixiaForgeMaterial.all().size();
        boolean hammer = HAMMER.isBound();
        QixiaForgeMaterial iron = QixiaForgeMaterial.byId("iron");
        QixiaForgeMaterial gold = QixiaForgeMaterial.byId("gold");
        QixiaForgeMaterial wood = QixiaForgeMaterial.byId("wood");
        QixiaForgeMaterial amethyst = QixiaForgeMaterial.byId("amethyst");
        String sample = iron == null || gold == null || wood == null || amethyst == null
                ? "料表缺项"
                : String.format("样剑 伤 %.2f / 速 %.2f / 耐久 %d / 命中加成 +%.2f",
                QixiaForgedSword.damageOf(QixiaIdentity.HONGMAO, iron, gold, wood, amethyst),
                QixiaForgedSword.speedOf(QixiaIdentity.HONGMAO, gold, wood),
                QixiaForgedSword.durabilityOf(gold, wood),
                QixiaForgedSword.boltFactorOf(amethyst));
        return "锻造自检：材料 " + materials + " 档 · 部件 " + parts + "/4 · 锻造锤 "
                + (hammer ? "1/1" : "0/1") + " · " + sample;
    }

    /** 部件物品：tooltip 把"是什么料、管什么用"写清楚。 */
    public static class QixiaPartItem extends Item {

        private final Kind kind;

        public QixiaPartItem(Kind kind, Properties properties) {
            super(properties);
            this.kind = kind;
        }

        public Kind kind() {
            return kind;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> lines,
                                    TooltipFlag flag) {
            QixiaForgeMaterial material = materialOf(stack);
            ChatFormatting color = switch (material.tier()) {
                case 0 -> ChatFormatting.DARK_GRAY;
                case 1, 2 -> ChatFormatting.GRAY;
                case 3 -> ChatFormatting.AQUA;
                default -> ChatFormatting.GOLD;
            };
            lines.add(Component.literal(material.cn() + kind.cn()).withStyle(color));
            lines.add(Component.literal("  " + kind.role()).withStyle(ChatFormatting.GRAY));
            String delta = switch (kind) {
                case BLADE -> String.format("伤害 +%.2f", QixiaForgedSword.bladeDamage(material));
                case GUARD -> String.format("耐久 +%d", QixiaForgedSword.guardDurability(material));
                case GRIP -> String.format("攻速 %+.3f · 耐久 ×%.2f",
                        QixiaForgedSword.gripSpeed(material), QixiaForgedSword.gripDurability(material));
                case TASSEL -> String.format("命中加成 +%.2f · 回气 +%.1f 成",
                        QixiaForgedSword.boltFactorOf(material), QixiaForgedSword.regenBonusOf(material));
            };
            lines.add(Component.literal("  " + material.tierCn() + " · " + delta)
                    .withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.literal("  拿上锻造台，与其余三件合成本命剑")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
