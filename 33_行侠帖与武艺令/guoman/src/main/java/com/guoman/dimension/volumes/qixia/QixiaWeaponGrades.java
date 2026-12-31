package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 兵器档位（v16.51）：一套几何、七个料。
 *
 * <p>八把剑 + 奔雷棍 + 酒葫芦，按材质切成七档——木、石、铁、金、钻石、下界合金，
 * 顶上一档叫「真品」，只有下界合金档再往上一步才拿得到，属性也最高一档。
 *
 * <p>为什么这么切：原著里同门剑法是身份，剑本身却有"谁打得过谁"的质感差别；
 * 玩家在服务器里要能一眼看出对面手里那把是铁片还是真品，档位就是那把尺子。
 * 招式限制按"是不是本门兵器"判，不看档位——铁长虹和真品长虹放的都是长虹剑法。
 */
public final class QixiaWeaponGrades {

    /** 档位：id、中文、伤害、攻击速度修正、耐久、稀有度、可开招式的式数上限。 */
    public enum Grade {
        WOOD("wood", "木", 4.5D, -1.9D, 220, Rarity.COMMON, 2),
        STONE("stone", "石", 5.5D, -2.0D, 320, Rarity.COMMON, 3),
        IRON("iron", "铁", 7.0D, -2.2D, 720, Rarity.COMMON, 4),
        GOLD("gold", "金", 6.5D, -1.6D, 300, Rarity.UNCOMMON, 5),
        DIAMOND("diamond", "钻石", 8.5D, -2.2D, 1500, Rarity.UNCOMMON, 6),
        NETHERITE("netherite", "下界合金", 10.0D, -2.3D, 2400, Rarity.RARE, 7),
        TRUE("true", "真品", 13.5D, -2.1D, 4200, Rarity.EPIC, 99);

        private final String id;
        private final String cn;
        private final double damage;
        private final double speed;
        private final int durability;
        private final Rarity rarity;
        private final int slots;

        Grade(String id, String cn, double damage, double speed, int durability, Rarity rarity, int slots) {
            this.id = id;
            this.cn = cn;
            this.damage = damage;
            this.speed = speed;
            this.durability = durability;
            this.rarity = rarity;
            this.slots = slots;
        }

        public String id() {
            return id;
        }

        public String cn() {
            return cn;
        }

        public double damage() {
            return damage;
        }

        public Rarity rarity() {
            return rarity;
        }

        /** 这柄剑能开到第几式：木二、石三、铁四、金五、钻石六、下界合金七、真品全开。 */
        public int slots() {
            return slots;
        }
    }

    /** 八把剑的基名与中文。 */
    private static final String[][] SWORDS = {
            {"qixia_changhong_sword", "长虹剑"},
            {"qixia_bingpo_sword", "冰魄剑"},
            {"qixia_ziyun_sword", "紫云剑"},
            {"qixia_benlei_sword", "奔雷剑"},
            {"qixia_qingguang_sword", "青光剑"},
            {"qixia_yuhua_sword", "雨花剑"},
            {"qixia_xuanfeng_sword", "旋风剑"},
            {"qixia_shexing_sword", "蛇形剑"},
    };

    private static final Map<String, DeferredItem<Item>> ALL = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<Item>> STAFFS = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<Item>> GOURDS = new LinkedHashMap<>();

    static {
        for (String[] sword : SWORDS) {
            for (Grade grade : Grade.values()) {
                String id = sword[0] + "_" + grade.id();
                String key = sword[0] + "|" + grade.id();
                ALL.put(key, GuomanRegistries.ITEMS.register(id,
                        () -> new Blade(sword[1], grade, new Item.Properties().stacksTo(1)
                                .durability(grade.durability)
                                .rarity(grade.rarity)
                                .attributes(blade(grade)))));
            }
        }
        for (Grade grade : Grade.values()) {
            String id = "qixia_benlei_staff_" + grade.id();
            STAFFS.put(grade.id(), GuomanRegistries.ITEMS.register(id,
                    () -> new Item(new Item.Properties().stacksTo(1)
                            .durability((int) (grade.durability * 1.15))
                            .rarity(grade.rarity)
                            .attributes(blunt(grade)))));
        }
        // 葫芦六档，不设真品：它是器皿，不是兵器
        for (Grade grade : Grade.values()) {
            if (grade == Grade.TRUE) {
                continue;
            }
            String id = "qixia_wine_gourd_" + grade.id();
            String cn = grade.cn() + "酒葫芦";
            GOURDS.put(grade.id(), GuomanRegistries.ITEMS.register(id,
                    () -> new QixiaWineVessels.Gourd(cn, grade.slots(), new Item.Properties().stacksTo(1)
                            .rarity(grade.rarity))));
        }
    }

    private QixiaWeaponGrades() {
    }

    public static void init() {
        // 静态字段已在类加载时登记
    }

    private static ItemAttributeModifiers blade(Grade grade) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                                grade.damage - 1.0D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                                grade.speed, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /**
     * 棍是钝器：同档比剑少半档伤害，但耐久更高、击退更远。
     * 棍身回转半径大于单手剑，不能继续沿用旧的 -0.7 攻速惩罚，否则奔雷棍
     * 在双手横扫动作中会出现明显停顿。保留 -0.25 的份量感，同时能接上下一式。
     */
    static ItemAttributeModifiers blunt(Grade grade) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                                grade.damage - 0.5D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                                grade.speed - 0.25D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_KNOCKBACK,
                        new AttributeModifier(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                                "guoman", "staff_knockback"), 0.6D,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /** 某把剑某档的物品；查不到返回 null。 */
    public static DeferredItem<Item> sword(String baseId, Grade grade) {
        return ALL.get(baseId + "|" + grade.id());
    }

    /** 七侠各自的本命剑，按身份取某档。 */
    public static DeferredItem<Item> swordOf(QixiaIdentity identity, Grade grade) {
        String base = switch (identity) {
            case HONGMAO -> "qixia_changhong_sword";
            case LANTU -> "qixia_bingpo_sword";
            case SHALI -> "qixia_ziyun_sword";
            case DABEN -> "qixia_benlei_sword";
            case TIAOTIAO -> "qixia_qingguang_sword";
            case DOUDOU -> "qixia_yuhua_sword";
            case DADA -> "qixia_xuanfeng_sword";
        };
        return sword(base, grade);
    }

    public static DeferredItem<Item> staff(Grade grade) {
        return STAFFS.get(grade.id());
    }

    public static DeferredItem<Item> gourd(Grade grade) {
        return GOURDS.get(grade.id());
    }

    /** 全部 69 件，给创造栏和调试用。 */
    public static List<ItemStack> allStacks() {
        List<ItemStack> list = new ArrayList<>();
        ALL.values().forEach(i -> list.add(new ItemStack(i.get())));
        STAFFS.values().forEach(i -> list.add(new ItemStack(i.get())));
        GOURDS.values().forEach(i -> list.add(new ItemStack(i.get())));
        return list;
    }

    /**
     * 一件兵器属于哪一档：按注册名尾巴认。
     *
     * <p>给 NPC 配装与招式判定用——只认"这把是木的还是真品的"，
     * 不关心它是长虹还是冰魄（那是另一个维度，见 {@code QixiaIdentity}）。
     */
    public static Grade gradeOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        for (Grade grade : Grade.values()) {
            if (path.endsWith("_" + grade.id())) {
                return grade;
            }
        }
        return null;
    }

    /**
     * 这把东西是八剑里的哪一柄——档位不影响认门，铁长虹和真品长虹都是长虹。
     *
     * <p>为什么要这个：v16.51 的分档剑是普通 {@code Item}，不是 {@code QixiaSwordItem}，
     * 招式门禁如果只认后者，玩家的铁长虹就会"不认识自己家的剑法"。这里按注册名回溯基名。
     */
    public static QixiaIdentity swordIdentity(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof QixiaItems.QixiaSwordItem sword) {
            return sword.identity();
        }
        if (!(stack.getItem() instanceof Blade)) return null;
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        for (String[] sword : SWORDS) {
            if (path.equals(sword[0]) || path.startsWith(sword[0] + "_")) {
                return identityOf(sword[0]);
            }
        }
        return null;
    }

    /** 注册名基名 → 七侠身份；蛇形剑不在七剑里，返回 null。 */
    private static QixiaIdentity identityOf(String base) {
        return switch (base) {
            case "qixia_changhong_sword" -> QixiaIdentity.HONGMAO;
            case "qixia_bingpo_sword" -> QixiaIdentity.LANTU;
            case "qixia_ziyun_sword" -> QixiaIdentity.SHALI;
            case "qixia_benlei_sword" -> QixiaIdentity.DABEN;
            case "qixia_qingguang_sword" -> QixiaIdentity.TIAOTIAO;
            case "qixia_yuhua_sword" -> QixiaIdentity.DOUDOU;
            case "qixia_xuanfeng_sword" -> QixiaIdentity.DADA;
            default -> null;
        };
    }

    /** 是不是分档剑（含蛇形剑），用来给"任意一把剑"的招式开门。 */
    public static boolean isGradedSword(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof QixiaItems.QixiaSwordItem) {
            return true;
        }
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        for (String[] sword : SWORDS) {
            if (path.equals(sword[0]) || path.startsWith(sword[0] + "_")) {
                return true;
            }
        }
        return false;
    }

    /** 是不是分档奔雷棍。 */
    public static boolean isStaff(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return path.startsWith("qixia_benlei_staff") || stack.is(QixiaItems.WATER_FIRE.get());
    }

    /** 棍类始终是双手武器，供客户端姿态、NPC 配装和后续扩展统一判断。 */
    public static boolean twoHanded(ItemStack stack) {
        return isStaff(stack);
    }

    /**
     * 手里这柄兵器的招式栏位：能开到第几式。
     *
     * <p>七把本命剑（未分档的那批，注册名不带后缀）不设上限——它们本来就是原著里的整本剑法；
     * 分档剑按 {@link Grade#slots()} 逐档递减；手里不是本门兵器返回 0，表示"不归这条规则管"，
     * 免得掌法、棍法被误拦。
     */
    public static int slots(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.getItem() instanceof QixiaItems.QixiaSwordItem) {
            return Integer.MAX_VALUE;
        }
        if (!isGradedSword(stack)) {
            return 0;
        }
        Grade grade = gradeOf(stack);
        return grade == null ? 0 : grade.slots();
    }

    /**
     * 分档剑：同一把剑的七个料，说明书就写在 tip 上。
     *
     * <p>玩家挑剑时要能当场看出「这把只到三式」，不然打完一套以为掉帧、
     * 或者以为剑坏了。tip 三行：这一档开到第几式、剑法全开的特权、只认自己那一路。
     */
    public static final class Blade extends Item {
        private final String cn;
        private final Grade grade;

        public Blade(String cn, Grade grade, Properties props) {
            super(props);
            this.cn = cn;
            this.grade = grade;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context,
                                    List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack, context, lines, flag);
            if (grade == Grade.TRUE) {
                lines.add(Component.literal("§6真品·剑法全开（" + cn + "整套）")
                        .withStyle(ChatFormatting.GOLD));
            } else {
                lines.add(Component.literal("§7" + grade.cn + "质·剑法开至第 " + grade.slots + " 式")
                        .withStyle(ChatFormatting.GRAY));
            }
            lines.add(Component.literal("§8只认「" + cn + "」这一路剑法，别的门派的招式起不了手")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
