package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 丹方（v14.0）：炼丹炉认得的那几味。
 *
 * <p>为什么不用原版配方表：炉子要的是"把材料一味一味丢进去、凑齐了自己起火"，
 * 原版有序/无序合成表达不了"炉子里暂存一半"这件事；而且品级会影响出丹数量与火候，
 * 这些都得在炉子里算。所以丹方写成一张代码表，和酒坊的酒谱同一个路子。
 *
 * <p>三味药都取原版常见物：紫水晶（养丹田）、蜜脾（粘气）、发光浆果（活络）、糖（引子）。
 * 不引新药材，是为了让"炼丹"这条线一装就能玩，不必先跑一遍采集链。
 */
public final class QixiaDanFang {

    /** 一味料：物品 + 要几份。 */
    public record Part(Item item, int count) {
    }

    /** 一张丹方。 */
    public record Dan(String id, String cn, List<Part> parts, net.neoforged.neoforge.registries.DeferredItem<Item> output, int baseTicks) {
        /** 出丹的那件东西。Deferred 在注册完成前不能 get()，所以表里只存持有者。 */
        public Item item() {
            return output.get();
        }

        public int totalParts() {
            return parts.stream().mapToInt(Part::count).sum();
        }
    }

    public static final List<Dan> ALL = new ArrayList<>();

    /** 真气丹：常服扩丹田，上限不封顶（每颗 +5）。 */
    public static final Dan ZHENQI = add(new Dan("zhenqi_dan", "真气丹", List.of(
            new Part(Items.AMETHYST_SHARD, 1),
            new Part(Items.HONEYCOMB, 1),
            new Part(Items.GLOW_BERRIES, 1)
    ), QixiaPills.ZHENQI_DAN, 1200));

    /** 回气丹：服下数秒内真气尽复（不吃饱食）。 */
    public static final Dan HUIQI = add(new Dan("huiqi_dan", "回气丹", List.of(
            new Part(Items.GLOW_BERRIES, 2),
            new Part(Items.SUGAR, 1)
    ), QixiaPills.HUIQI_DAN, 600));

    /** 洗脉丹（v16.18）：洗去丹毒 100 点。三味药各一味，和上面两张凑不出同一炉。 */
    public static final Dan XIMAI = add(new Dan("ximai_dan", "洗脉丹", List.of(
            new Part(Items.GLOW_BERRIES, 1),
            new Part(Items.SUGAR, 1),
            new Part(Items.HONEYCOMB, 1)
    ), QixiaPills.XIMAI_DAN, 900));

    private QixiaDanFang() {
    }

    private static Dan add(Dan dan) {
        ALL.add(dan);
        return dan;
    }

    public static void init() {
        // 静态表已在类加载时填好
    }

    public static Dan byId(String id) {
        for (Dan dan : ALL) {
            if (dan.id().equals(id)) {
                return dan;
            }
        }
        return null;
    }

    /**
     * 炉里的料能不能起这一炉：每一味都够，且炉里没有别的杂物。
     *
     * <p>"没有杂物"这条是有意的——丢错了料应该看得出来，而不是被默默吞掉。
     */
    public static Dan match(List<ItemStack> slots) {
        for (Dan dan : ALL) {
            if (fits(dan, slots)) {
                return dan;
            }
        }
        return null;
    }

    private static boolean fits(Dan dan, List<ItemStack> slots) {
        int total = 0;
        for (ItemStack stack : slots) {
            if (!stack.isEmpty()) {
                total += stack.getCount();
            }
        }
        if (total != dan.totalParts()) {
            return false;
        }
        for (Part part : dan.parts()) {
            int have = 0;
            for (ItemStack stack : slots) {
                if (!stack.isEmpty() && stack.getItem() == part.item()) {
                    have += stack.getCount();
                }
            }
            if (have < part.count()) {
                return false;
            }
        }
        return true;
    }

    /** 这件东西能不能进药槽（任一丹方用到的都算）。 */
    public static boolean materialOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (Dan dan : ALL) {
            for (Part part : dan.parts()) {
                if (stack.getItem() == part.item()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 槽位版匹配（v16.10）：允许药槽里"多出几味同款"，只要这一炉每味都够、
     * 且没有丹方之外的杂物，就起火。多出来的料留在槽里，接着炼下一炉。
     */
    public static Dan matchLoose(List<ItemStack> slots) {
        for (Dan dan : ALL) {
            if (fitsLoose(dan, slots)) {
                return dan;
            }
        }
        return null;
    }

    private static boolean fitsLoose(Dan dan, List<ItemStack> slots) {
        int total = 0;
        for (ItemStack stack : slots) {
            if (stack.isEmpty()) {
                continue;
            }
            total += stack.getCount();
            boolean known = false;
            for (Part part : dan.parts()) {
                if (stack.getItem() == part.item()) {
                    known = true;
                    break;
                }
            }
            if (!known) {
                return false;
            }
        }
        if (total < dan.totalParts()) {
            return false;
        }
        for (Part part : dan.parts()) {
            int have = 0;
            for (ItemStack stack : slots) {
                if (!stack.isEmpty() && stack.getItem() == part.item()) {
                    have += stack.getCount();
                }
            }
            if (have < part.count()) {
                return false;
            }
        }
        return true;
    }

    /** 从这个炉子里把某一炉的料扣掉。 */
    public static void consume(Dan dan, List<ItemStack> slots) {
        for (Part part : dan.parts()) {
            int need = part.count();
            for (ItemStack stack : slots) {
                if (need <= 0) {
                    break;
                }
                if (!stack.isEmpty() && stack.getItem() == part.item()) {
                    int take = Math.min(need, stack.getCount());
                    stack.shrink(take);
                    need -= take;
                }
            }
        }
    }

    // ------------------------------------------------------------------ 品级

    /**
     * 品级：一赤铜、二斑铜、三青铜、四玄铜。越深越高，也越"熟"。
     *
     * <p>品级不入配方、只决定两件事：火候（炼制时长）与出丹数。这样升级的动力是"省时间多出丹"，
     * 而不是"低品炼不出"，不至于让人对着空炉子干等。
     */
    public record Grade(int level, String cn, String color, float timeFactor, int extraAt, float extraChance) {
    }

    private static final Grade[] GRADES = {
            new Grade(1, "赤铜", "§6", 1.00F, 0, 0.00F),
            new Grade(2, "斑铜", "§e", 0.80F, 1, 0.25F),
            new Grade(3, "青铜", "§2", 0.65F, 1, 0.60F),
            new Grade(4, "玄铜", "§8", 0.50F, 1, 1.00F),
    };

    public static Grade grade(int level) {
        return GRADES[Math.max(1, Math.min(4, level)) - 1];
    }

    /** 从这一品炼多少炉才升下一品；已是四品返回 0。 */
    public static int toNext(int level) {
        return switch (level) {
            case 1 -> 3;
            case 2 -> 6;
            case 3 -> 10;
            default -> 0;
        };
    }

    public static int ticksFor(Dan dan, int level) {
        return Math.max(100, Math.round(dan.baseTicks() * grade(level).timeFactor()));
    }

    /** 这一炉出几颗（含品级加成）。 */
    public static int yield(Dan dan, int level, net.minecraft.util.RandomSource random) {
        Grade g = grade(level);
        int base = 1;
        if (g.extraChance() > 0 && random.nextFloat() < g.extraChance()) {
            base += g.extraAt();
        }
        return base;
    }

    /** 自检用：把四品与两张丹方摊成几行字。 */
    public static List<String> describe() {
        List<String> lines = new ArrayList<>();
        for (Grade g : GRADES) {
            lines.add("品级 " + g.level() + " · " + g.cn() + "：火候 ×" + g.timeFactor()
                    + "，出丹 " + (1 + (g.extraChance() >= 1.0F ? g.extraAt() : 0))
                    + (g.extraChance() > 0 && g.extraChance() < 1.0F
                    ? "（" + Math.round(g.extraChance() * 100) + "% 多一颗）" : ""));
        }
        for (Dan dan : ALL) {
            StringBuilder sb = new StringBuilder("丹方 " + dan.cn() + "：");
            for (Part part : dan.parts()) {
                sb.append(name(part.item())).append("×").append(part.count()).append(" ");
            }
            sb.append("→ ").append(dan.output().getId());
            lines.add(sb.toString());
        }
        return lines;
    }

    private static String name(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    /** 兜底：把一张丹方的材料写成 id → 数量，供文档与自检用。 */
    public static Map<String, Integer> plainParts(Dan dan) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (Part part : dan.parts()) {
            map.merge(BuiltInRegistries.ITEM.getKey(part.item()).toString(), part.count(), Integer::sum);
        }
        return map;
    }
}

