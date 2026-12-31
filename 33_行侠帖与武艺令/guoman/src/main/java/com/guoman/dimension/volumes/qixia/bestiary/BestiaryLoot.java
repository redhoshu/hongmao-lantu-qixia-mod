package com.guoman.dimension.volumes.qixia.bestiary;
// Ported from the supplied Astral Journey r582 bestiary, MC 1.21.1.

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.loot.LootTable;


import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 描述服务器加载的战利品表，不实际掷骰。每行对应一条掉落途径。 */
public final class BestiaryLoot {
    public record Drop(String item, String condition, String probability, String amount) {}
    private record Chance(double base, double looting, String text) {
        static final Chance CERTAIN = new Chance(1, 0, "");
        Chance times(double factor) { return new Chance(base * factor, looting * factor, text); }
        double at(int level) { return Math.max(0, Math.min(1, base + level * looting)); }
    }
    private record Range(int min, int max) {
        @Override public String toString() { return min == max ? Integer.toString(min) : min + "～" + max; }
        double positive() { return atLeast(1); }
        double atLeast(int threshold) {
            return (Math.max(0L, (long) max - Math.max(min, threshold) + 1)) / (double) ((long) max - min + 1);
        }
    }
    private static final int LIMIT = 96;

    public static List<Drop> read(MinecraftServer server, EntityType<?> type, ResourceLocation tableId) {
        Set<Drop> drops = new LinkedHashSet<>();
        if (tableId != null) collect(server, tableId, List.of(), Chance.CERTAIN, new Range(1, 1), List.of(), drops, new LinkedHashSet<>());
        if (type == EntityType.SHEEP) {
            for (DyeColor color : DyeColor.values()) {
                collect(server, ResourceLocation.fromNamespaceAndPath("minecraft", "entities/sheep/" + color.getName()),
                        List.of("羊未剪毛，毛色与羊毛一致"), Chance.CERTAIN, new Range(1, 1), List.of(), drops, new LinkedHashSet<>());
            }
        }
        if (type == EntityType.WITHER) {
            drops.add(new Drop("minecraft:nether_star", "凋灵死亡；不受抢夺影响", "100%", "1 件"));
        } else if (type == EntityType.ENDER_DRAGON) {
            drops.add(new Drop("minecraft:dragon_egg", "世界中首次击败末影龙，生成在返回传送门上", "100%", "1 件"));
        } else if (type == EntityType.TURTLE) {
            drops.add(new Drop("minecraft:turtle_scute", "幼龟长成成年海龟；不是击杀掉落", "100%", "1 件"));
        }
        return drops.stream().limit(LIMIT).toList();
    }

    private static void collect(MinecraftServer server, ResourceLocation id, List<String> requirements,
                                Chance chance, Range parentRolls, List<JsonObject> inherited,
                                Set<Drop> result, Set<ResourceLocation> visiting) {
        if (result.size() >= LIMIT || visiting.size() >= 12 || !visiting.add(id)) return;
        try {
            LootTable table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE,id));
            if (table == LootTable.EMPTY) return;
            JsonObject root = LootTable.DIRECT_CODEC.encodeStart(server.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),table).getOrThrow().getAsJsonObject();
            for (JsonObject pool : objects(root, "pools")) {
                var conditions = new ArrayList<>(requirements);
                Chance pooled = conditions(pool, conditions, chance);
                Range rolls = range(pool.get("rolls"), new Range(1, 1));
                if (rolls == null || parentRolls.min != 1 || parentRolls.max != 1) {
                    pooled = new Chance(pooled.base, pooled.looting, "由战利品池的抽取次数决定");
                    if (rolls == null) rolls = new Range(1, 1);
                }
                var functions = new ArrayList<>(objects(pool, "functions"));
                functions.addAll(objects(root, "functions"));
                functions.addAll(inherited);
                List<JsonObject> entries = objects(pool, "entries");
                boolean fixedWeights = entries.stream().allMatch(e -> objects(e, "conditions").isEmpty()
                        && !e.has("children") && integer(e, "quality", 0) == 0 && !kind(e, "type").equals("tag"));
                int totalWeight = entries.stream().mapToInt(e -> Math.max(0, integer(e, "weight", 1))).sum();
                for (JsonObject entry : entries) {
                    Chance choice = pooled;
                    if (entries.size() > 1 && !isExclusiveVanillaPool(id, entries)) {
                        choice = fixedWeights && totalWeight > 0 ? pooled.times(Math.max(0, integer(entry, "weight", 1)) / (double) totalWeight)
                                : new Chance(pooled.base, pooled.looting, "按符合条件的条目权重抽取");
                    }
                    entry(server, entry, conditions, choice, rolls, functions, result, visiting);
                }
            }
        } catch (RuntimeException ex) {
            LogUtils.getLogger().warn("Unable to index bestiary loot table {}", id, ex);
        } finally {
            visiting.remove(id);
        }
    }

    private static boolean isExclusiveVanillaPool(ResourceLocation id, List<JsonObject> entries) {
        if (!id.getNamespace().equals("minecraft")) return false;
        var path = id.getPath();
        return (path.equals("entities/slime") && entries.size() == 2 || path.equals("entities/magma_cube") && entries.size() == 4)
                && entries.stream().allMatch(e -> objects(e, "conditions").stream().anyMatch(c -> {
                    String clause = c.toString();
                    return clause.contains("minecraft:damage_source_properties") && clause.contains("minecraft:frog");
                }));
    }

    private static void entry(MinecraftServer server, JsonObject entry, List<String> parentConditions, Chance inherited,
                              Range rolls, List<JsonObject> parentFunctions, Set<Drop> result, Set<ResourceLocation> visiting) {
        if (result.size() >= LIMIT) return;
        List<String> requirements = new ArrayList<>(parentConditions);
        Chance chance = conditions(entry, requirements, inherited);
        List<JsonObject> functions = new ArrayList<>(objects(entry, "functions"));
        functions.addAll(parentFunctions);
        String name = string(entry, "name");
        switch (kind(entry, "type")) {
            case "item" -> add(name, requirements, chance, rolls, functions, result);
            case "loot_table" -> {
                ResourceLocation table = ResourceLocation.tryParse(entry.has("value") ? string(entry,"value") : name);
                if (table != null) collect(server, table, requirements, chance, rolls, functions, result, visiting);
            }
            case "tag" -> {
                ResourceLocation tag = ResourceLocation.tryParse(name);
                if (tag == null) return;
                var items = BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, tag)).stream().flatMap(set->set.stream()).map(h->h.value()).toList();
                Chance perItem = bool(entry, "expand") && !items.isEmpty() ? chance.times(1.0 / items.size()) : chance;
                for (var item : items) {
                    var key = BuiltInRegistries.ITEM.getKey(item);
                    if (key != null) add(key.toString(), requirements, perItem, rolls, functions, result);
                }
            }
            case "alternatives", "sequence", "group" -> {
                String type = kind(entry, "type");
                for (JsonObject child : objects(entry, "children")) {
                    entry(server, child, requirements, chance, rolls, functions, result, visiting);
                    var childRules = objects(child, "conditions");
                    if (type.equals("alternatives")) {
                        if (childRules.isEmpty() && !child.has("children")) break;
                        if (childRules.size() == 1 && kind(childRules.get(0), "condition").equals("random_chance")) {
                            chance = chance.times(1 - number(childRules.get(0), "chance", 0));
                        } else if (!childRules.isEmpty()) {
                            requirements.add("前一选项未满足（" + String.join("、", childRules.stream().map(BestiaryLoot::describe).toList()) + "）");
                        } else {
                            requirements.add("前一组合未成功");
                        }
                    } else if (type.equals("sequence") && !childRules.isEmpty()) {
                        chance = conditions(child, requirements, chance);
                    }
                }
            }
        }
    }

    private static void add(String id, List<String> requirements, Chance chance, Range rolls,
                            List<JsonObject> functions, Set<Drop> result) {
        if (ResourceLocation.tryParse(id) == null || result.size() >= LIMIT) return;
        Range count = new Range(1, 1);
        Range bonus = null;
        List<String> countNotes = new ArrayList<>();
        JsonObject smelt = null;
        for (JsonObject function : functions) {
            var gates = objects(function, "conditions");
            String when = gates.isEmpty() ? "" : "（" + String.join("、", gates.stream().map(BestiaryLoot::describe).toList()) + "）";
            switch (kind(function, "function")) {
                case "set_count" -> {
                    Range value = range(function.get("count"), null);
                    if (value == null) countNotes.add("数量由战利品表的数值提供器决定" + when);
                    else if (!gates.isEmpty()) countNotes.add("条件满足时" + (bool(function, "add") ? "增加 " : "为 ") + value + " 件" + when);
                    else count = bool(function, "add") ? new Range(count.min + value.min, count.max + value.max) : value;
                }
                case "looting_enchant", "enchanted_count_increase" -> {
                    Range value = range(function.get("count"), null);
                    if (value != null && gates.isEmpty()) bonus = value;
                    if (value != null) countNotes.add("每级抢夺额外 " + value + " 件" + when
                            + (integer(function, "limit", 0) > 0 ? "，上限 " + integer(function, "limit", 0) + " 件" : ""));
                }
                case "furnace_smelt" -> smelt = function;
                case "limit_count" -> countNotes.add("受战利品表的数量上限或下限约束" + when);
            }
        }
        if (count.max <= 0 && bonus == null && countNotes.isEmpty()) return;
        Range shown = rolls.max > 1 ? new Range(Math.max(1, count.min), Math.max(1, count.max) * rolls.max)
                : new Range(Math.max(1, count.min), Math.max(1, count.max));
        String amount = (count.max <= 0 ? "抢夺加成后有机会掉落" : shown + " 件")
                + (rolls.max != 1 ? "（抽取 " + rolls + " 次）" : "")
                + (countNotes.isEmpty() ? "" : "。" + String.join("；", countNotes));
        String probability = probability(chance, count, bonus, rolls);
        String cooked = smelt == null ? "" : cooked(id);
        if (cooked.isEmpty()) {
            result.add(new Drop(id, requirement(requirements), probability, amount));
            return;
        }
        List<JsonObject> smeltRules = objects(smelt, "conditions");
        String smeltWhen = String.join("、", smeltRules.stream().map(BestiaryLoot::describe).toList());
        var cookedRequirements = new ArrayList<>(requirements);
        if (!smeltWhen.isEmpty()) {
            cookedRequirements.add(smeltWhen);
            var raw = new ArrayList<>(requirements);
            raw.add("未满足熟制条件（" + smeltWhen + "）");
            result.add(new Drop(id, requirement(raw), probability, amount));
        }
        if (result.size() < LIMIT) result.add(new Drop(cooked, requirement(cookedRequirements), probability, amount));
    }

    private static String probability(Chance chance, Range count, Range bonus, Range rolls) {
        if (!chance.text.isEmpty()) return chance.text;
        double base = atLeastOne(chance.at(0) * count.positive(), rolls);
        if (chance.looting == 0 && (bonus == null || count.min > 0)) return percent(base);
        List<String> values = new ArrayList<>();
        values.add("无抢夺 " + percent(base));
        for (int level = 1; level <= 3; level++) {
            double positive = count.positive();
            if (bonus != null && count.min <= 0 && (long) count.max - count.min < 1000) {
                // 每个基础件数分别与连续均匀分布的抢夺加成叠加。
                positive = 0;
                for (int n = count.min; n <= count.max; n++) {
                    double required = (.5 - n) / level;
                    positive += bonus.max == bonus.min ? (bonus.min >= required ? 1 : 0)
                            : Math.max(0, Math.min(1, (bonus.max - required) / (bonus.max - bonus.min)));
                }
                positive /= count.max - count.min + 1;
            }
            values.add("抢夺 " + level + " " + percent(atLeastOne(chance.at(level) * positive, rolls)));
        }
        return String.join("，", values);
    }

    private static double atLeastOne(double chance, Range rolls) {
        if (rolls.max - rolls.min > 100) return 1 - Math.pow(1 - chance, rolls.min);
        double misses = 0;
        for (int i = Math.max(0, rolls.min); i <= rolls.max; i++) misses += Math.pow(1 - chance, i);
        return 1 - misses / Math.max(1, rolls.max - Math.max(0, rolls.min) + 1);
    }

    private static String percent(double fraction) {
        return String.format(Locale.ROOT, "%.2f", fraction * 100).replaceFirst("\\.?0+$", "") + "%";
    }

    private static Chance conditions(JsonObject node, List<String> requirements, Chance inherited) {
        Chance chance = inherited;
        for (JsonObject condition : objects(node, "conditions")) {
            switch (kind(condition, "condition")) {
                case "random_chance" -> chance = chance.times(number(condition, "chance", 0));
                case "random_chance_with_enchanted_bonus" -> {
                    var bonus=condition.get("enchanted_chance");
                    double base=number(condition,"unenchanted_chance",0);
                    if(bonus instanceof JsonObject b && kind(b,"type").equals("linear") &&
                       string(condition,"enchantment").endsWith("looting") && chance.looting==0 &&
                       Math.abs(number(b,"base",0)-number(b,"per_level_above_first",0)-base)<.00001)
                        chance=new Chance(chance.base*base,chance.base*number(b,"per_level_above_first",0),chance.text);
                    else chance=new Chance(chance.base*base,0,"无附魔约 "+percent(chance.base*base)+"，附魔会改变概率");
                }
                case "random_chance_with_looting" -> {
                    double base = number(condition, "chance", 0), bonus = number(condition, "looting_multiplier", 0);
                    chance = chance.looting == 0 ? new Chance(chance.base * base, chance.base * bonus, chance.text)
                            : new Chance(chance.base * base, 0, "由多重抢夺概率共同决定");
                }
                default -> requirements.add(describe(condition));
            }
        }
        return chance;
    }

    private static String describe(JsonObject rule) {
        return switch (kind(rule, "condition")) {
            case "killed_by_player" -> "由玩家击杀或取得玩家击杀归属";
            case "entity_properties" -> describeEntity(rule);
            case "inverted" -> rule.has("term") && rule.get("term").isJsonObject() ? "排除「" + describe(rule.getAsJsonObject("term")) + "」" : "反向条件";
            case "any_of", "alternative", "all_of" -> "（" + String.join(kind(rule, "condition").equals("all_of") ? "且" : "或",
                    objects(rule, "terms").stream().map(BestiaryLoot::describe).toList()) + "）";
            case "random_chance" -> "随机判定 " + percent(number(rule, "chance", 0));
            case "damage_source_properties" -> describeDamage(rule);
            case "match_tool" -> "使用符合条件的工具" + (rule.has("predicate") ? "（" + rule.get("predicate") + "）" : "");
            case "entity_scores" -> "满足实体计分板条件";
            case "survives_explosion" -> "物品未被爆炸摧毁";
            default -> "满足「" + string(rule, "condition") + "」";
        };
    }

    private static String describeDamage(JsonObject rule) {
        if (rule.get("predicate") instanceof JsonObject p) {
            if (p.get("source_entity") instanceof JsonObject source && string(source, "type").equals("minecraft:frog")) {
                if (source.get("type_specific") instanceof JsonObject animal) {
                    return switch (kind(animal, "variant")) {
                        case "warm" -> "被温暖型青蛙吞食";
                        case "cold" -> "被寒冷型青蛙吞食";
                        case "temperate" -> "被温带型青蛙吞食";
                        default -> "被青蛙吞食";
                    };
                }
                return "被青蛙吞食";
            }
            for (JsonObject tag : objects(p, "tags")) {
                if (string(tag, "id").equals("minecraft:is_lightning") && bool(tag, "expected")) return "被雷击致死";
            }
            return "受特定来源伤害";
        }
        return "符合指定伤害来源";
    }

    private static String describeEntity(JsonObject rule) {
        if (rule.get("predicate") instanceof JsonObject p) {
            if (p.get("flags") instanceof JsonObject flags) {
                if (flags.has("is_on_fire")) return bool(flags, "is_on_fire") ? "死亡时处于燃烧状态" : "死亡时未燃烧";
                if (flags.has("is_baby")) return bool(flags, "is_baby") ? "幼体" : "成年个体";
            }
            if (p.get("type_specific") instanceof JsonObject specific && kind(specific, "type").equals("slime")) {
                var size = specific.get("size");
                if (size != null && size.isJsonPrimitive() && size.getAsInt() == 1) return "仅小型个体";
                if (size instanceof JsonObject bounds && integer(bounds, "min", 0) == 2 && !bounds.has("max")) return "仅中型或大型个体";
            }
            if (p.has("type") && p.get("type").isJsonPrimitive()) {
                String type = p.get("type").getAsString();
                if (type.equals("#minecraft:skeletons") && string(rule, "entity").contains("killer")) return "被骷髅类生物击杀";
                return (string(rule, "entity").contains("killer") ? "击杀者类型为 " : "实体类型为 ") + type;
            }
            if (p.has("nbt")) return "特殊个体";
            if (p.toString().contains("smelts_loot"))return "击杀者带有烧炼掉落物的附魔";
            if (p.has("equipment"))return "装备满足条件";
            if (p.size()>0) return "需满足特殊实体状态";
        }
        return "存在指定实体「" + string(rule, "entity") + "」";
    }

    private static String requirement(List<String> terms) {
        return terms.isEmpty() ? "普通死亡即可参与抽取" : String.join("；", new LinkedHashSet<>(terms));
    }

    private static String cooked(String item) {
        return switch (item) {
            case "minecraft:beef", "minecraft:porkchop", "minecraft:chicken", "minecraft:mutton",
                    "minecraft:rabbit", "minecraft:cod", "minecraft:salmon" -> item.replace(":", ":cooked_");
            default -> "";
        };
    }

    private static Range range(JsonElement value, Range fallback) {
        if (value == null) return fallback;
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) return new Range(value.getAsInt(), value.getAsInt());
        if (value instanceof JsonObject provider) {
            if (kind(provider, "type").equals("constant")) return range(provider.get("value"), fallback);
            if (kind(provider, "type").equals("uniform") || !provider.has("type")) {
                Range min = range(provider.get("min"), null), max = range(provider.get("max"), null);
                if (min != null && max != null && min.min == min.max && max.min == max.max) return new Range(min.min, max.max);
            }
        }
        return fallback;
    }

    private static List<JsonObject> objects(JsonObject owner, String field) {
        if (!(owner.get(field) instanceof JsonArray array)) return List.of();
        List<JsonObject> result = new ArrayList<>();
        for (JsonElement value : array) if (value instanceof JsonObject object) result.add(object);
        return result;
    }
    private static String kind(JsonObject object, String field) { return string(object, field).replace("minecraft:", ""); }
    private static String string(JsonObject object, String field) { return object.has(field) && object.get(field).isJsonPrimitive() ? object.get(field).getAsString() : ""; }
    private static double number(JsonObject object, String field, double fallback) { return object.has(field) ? object.get(field).getAsDouble() : fallback; }
    private static int integer(JsonObject object, String field, int fallback) { return (int) number(object, field, fallback); }
    private static boolean bool(JsonObject object, String field) { return object.has(field) && object.get(field).getAsBoolean(); }
    private BestiaryLoot() {}
}
