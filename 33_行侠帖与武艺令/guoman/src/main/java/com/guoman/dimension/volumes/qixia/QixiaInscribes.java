package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 剑铭（v11）：十二个字，刻在剑脊上。
 *
 * <p>这不是附魔台那套。附魔是给"任何一件东西"加个通用属性，剑铭只认本命剑——
 * 一把剑最多刻五道，每道三级。刻得越多，这道剑就越像"你的"剑，不像货架上拿的。
 *
 * <p>铭文靠三样东西走：铭石（刻一道要几块就是几级）、墨（不消耗，台子自己磨）、
 * 还有剑本身——剑得是锻出来的，白给的那把素剑不给刻，因为它不是你的手打的。
 *
 * <p>数值全部按"级"算，不按"块"算；三块同铭就是三级。换铭要先把旧铭擦掉，
 * 擦掉不退石——字刻上去容易，磨下来难。
 */
public final class QixiaInscribes {

    private QixiaInscribes() {
    }

    /** 十二道铭与十二种刻石都在静态块里登记完了，这里只保证类被加载，并把"字认哪把剑"打进日志。 */
    public static void init() {
        StringBuilder sb = new StringBuilder();
        for (QixiaIdentity id : QixiaIdentity.all()) {
            if (!sb.isEmpty()) {
                sb.append("；");
            }
            sb.append(id.swordCn()).append("：");
            boolean first = true;
            for (Mark mark : TABLE.values()) {
                if (mark.fits(id)) {
                    if (!first) {
                        sb.append(' ');
                    }
                    sb.append(mark.cn());
                    first = false;
                }
            }
        }
        com.guoman.dimension.GuomanMod.LOGGER.info("[七侠] 剑铭口径（字认剑）：{}", sb);
    }

    /**
     * 一道铭：id、字、一句说明、三级各是什么，以及<b>认哪几柄剑</b>。
     *
     * <p>v16.41：十二道铭不再"哪把剑都能刻"。剑有剑的性子——长虹属火，
     * 烈火只认它；冰魄属寒，玄冰只认它。刻错了字，字不认剑，一点效果都不给。
     */
    public record Mark(String id, String cn, String line, String[] levels, ChatFormatting color,
                       List<QixiaIdentity> swords) {

        public String levelText(int lv) {
            int i = Math.max(1, Math.min(3, lv)) - 1;
            return levels[i];
        }

        /** 这把剑能不能刻这道铭。 */
        public boolean fits(QixiaIdentity identity) {
            return identity != null && swords.contains(identity);
        }

        /** "长虹剑 · 紫云剑 · 奔雷剑"，给提示与 tooltip 用。 */
        public String swordText() {
            StringBuilder sb = new StringBuilder();
            for (QixiaIdentity id : swords) {
                if (!sb.isEmpty()) {
                    sb.append(" · ");
                }
                sb.append(id.swordCn());
            }
            return sb.toString();
        }
    }

    /**
     * 剑上的铭：形如 {@code "duanjin:2,yinxue:1"}。
     *
     * <p>存字符串不存结构化表：铭文是"字"，不是数据；这样存档里人也能看懂，
     * 以后加铭文只改解析，不迁移存档。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> INSCRIPTIONS =
            GuomanRegistries.DATA_COMPONENTS.register("qixia_inscriptions",
                    () -> DataComponentType.<String>builder()
                            .persistent(com.mojang.serialization.Codec.STRING)
                            .build());

    public static final int MAX_MARKS = 5;
    public static final int MAX_LEVEL = 3;

    private static final Map<String, Mark> TABLE = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<Item>> STONES = new LinkedHashMap<>();

    static {
        mark("duanjin", "断金", "刃口吃得住硬东西，砍在甲上也像砍在木头上",
                new String[]{"伤害 +1", "伤害 +2", "伤害 +3"}, ChatFormatting.RED,
                QixiaIdentity.HONGMAO, QixiaIdentity.SHALI, QixiaIdentity.DABEN);
        mark("yinxue", "饮血", "见血就回气，杀得越多，站得越稳",
                new String[]{"击杀回 1 血", "回 2 血", "回 4 血"}, ChatFormatting.DARK_RED,
                QixiaIdentity.HONGMAO, QixiaIdentity.DABEN, QixiaIdentity.DADA);
        mark("chengyun", "乘云", "脚下轻，跑起来像踩在云上",
                new String[]{"移速 +5%", "+10%", "+18%"}, ChatFormatting.AQUA,
                QixiaIdentity.SHALI, QixiaIdentity.TIAOTIAO, QixiaIdentity.DADA);
        mark("rufeng", "如风", "剑走轻灵，出手比对手快半拍",
                new String[]{"攻速 +0.1", "+0.2", "+0.3"}, ChatFormatting.WHITE,
                QixiaIdentity.SHALI, QixiaIdentity.TIAOTIAO, QixiaIdentity.DADA);
        mark("guiyuan", "归元", "内息自转，收剑回气更快",
                new String[]{"回气 +10%", "+20%", "+35%"}, ChatFormatting.GREEN,
                QixiaIdentity.LANTU, QixiaIdentity.DOUDOU, QixiaIdentity.TIAOTIAO, QixiaIdentity.DADA);
        mark("suxin", "素心", "心里干净，气就长",
                new String[]{"内力上限 +10", "+20", "+35"}, ChatFormatting.BLUE,
                QixiaIdentity.LANTU, QixiaIdentity.DOUDOU, QixiaIdentity.HONGMAO);
        mark("zhenhun", "镇魂", "专克不干净的活物",
                new String[]{"对亡灵 +2", "+4", "+7"}, ChatFormatting.LIGHT_PURPLE,
                QixiaIdentity.LANTU, QixiaIdentity.DOUDOU, QixiaIdentity.DABEN);
        mark("yingfeng", "迎锋", "挨打的时候，刃口替你挡一下",
                new String[]{"受伤反弹 10%", "20%", "35%"}, ChatFormatting.GOLD,
                QixiaIdentity.HONGMAO, QixiaIdentity.SHALI, QixiaIdentity.DADA);
        mark("liehuo", "烈火", "剑上带火，挨着的烧起来",
                new String[]{"点燃 3 秒", "5 秒", "8 秒"}, ChatFormatting.YELLOW,
                QixiaIdentity.HONGMAO);
        mark("xuanbing", "玄冰", "寒从刃出，中了的人脚底发滞",
                new String[]{"减速 4 秒", "7 秒", "10 秒"}, ChatFormatting.DARK_AQUA,
                QixiaIdentity.LANTU);
        mark("mingjing", "明镜", "杀得明白，学得也快",
                new String[]{"击杀经验 +15%", "30%", "50%"}, ChatFormatting.DARK_GREEN,
                QixiaIdentity.DOUDOU, QixiaIdentity.TIAOTIAO);
        mark("poji", "破疾", "一剑破势，对手抬手会慢下来",
                new String[]{"破甲 2 秒", "4 秒", "6 秒"}, ChatFormatting.DARK_GRAY,
                QixiaIdentity.DABEN, QixiaIdentity.SHALI);
    }

    private static void mark(String id, String cn, String line, String[] levels, ChatFormatting color,
                             QixiaIdentity... swords) {
        TABLE.put(id, new Mark(id, cn, line, levels, color, List.of(swords)));
        STONES.put(id, GuomanRegistries.ITEMS.register("qixia_mark_" + id,
                () -> new MarkStone(TABLE.get(id), new Item.Properties().stacksTo(16))));
    }

    public static Mark byId(String id) {
        return TABLE.get(id);
    }

    /** 这把剑是哪一柄（不是七侠剑返回 null）。 */
    public static QixiaIdentity identityOf(ItemStack sword) {
        return sword.getItem() instanceof QixiaItems.QixiaSwordItem item ? item.identity() : null;
    }

    /** 这道铭认不认这把剑。 */
    public static boolean fits(ItemStack sword, Mark mark) {
        return mark != null && mark.fits(identityOf(sword));
    }

    /** 这道铭认不认这把剑（按 id）。 */
    public static boolean fits(ItemStack sword, String markId) {
        return fits(sword, TABLE.get(markId));
    }

    /** 这一柄剑能刻的铭，按登记顺序。 */
    public static List<Mark> marksFor(ItemStack sword) {
        QixiaIdentity id = identityOf(sword);
        List<Mark> out = new ArrayList<>();
        if (id == null) {
            return out;
        }
        for (Mark mark : TABLE.values()) {
            if (mark.fits(id)) {
                out.add(mark);
            }
        }
        return out;
    }

    /** "断金 · 饮血 · 素心"——给剑的 tooltip 用，一眼看出这柄剑认哪些字。 */
    public static String swordMarksText(ItemStack sword) {
        StringBuilder sb = new StringBuilder();
        for (Mark mark : marksFor(sword)) {
            if (!sb.isEmpty()) {
                sb.append(" · ");
            }
            sb.append(mark.cn());
        }
        return sb.toString();
    }

    public static Mark stoneOf(ItemStack stack) {
        return stack.getItem() instanceof MarkStone stone ? stone.mark : null;
    }

    public static ItemStack stone(String id) {
        DeferredItem<Item> item = STONES.get(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item.get());
    }

    public static Map<String, Mark> all() {
        return TABLE;
    }

    // ------------------------------------------------------------------ 读铭

    /** 剑上的铭，按 id:级 解析成表；没有铭就是空表。 */
    public static Map<String, Integer> marksOf(ItemStack sword) {
        Map<String, Integer> out = new LinkedHashMap<>();
        String raw = sword.get(INSCRIPTIONS);
        if (raw == null || raw.isBlank()) {
            return out;
        }
        for (String part : raw.split(",")) {
            String[] pair = part.split(":");
            if (pair.length != 2) {
                continue;
            }
            try {
                out.put(pair[0], Integer.parseInt(pair[1]));
            } catch (NumberFormatException ignored) {
                // 存档里被人手改坏了，当没这道铭
            }
        }
        return out;
    }

    public static String raw(Map<String, Integer> marks) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> entry : marks.entrySet()) {
            if (!TABLE.containsKey(entry.getKey())) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(',');
            }
            sb.append(entry.getKey()).append(':').append(Math.max(1, Math.min(MAX_LEVEL, entry.getValue())));
        }
        return sb.toString();
    }

    public static int levelOf(ItemStack sword, String id) {
        return marksOf(sword).getOrDefault(id, 0);
    }

    /**
     * 真正生效的铭级：字不认这把剑就是 0。
     *
     * <p>这样旧存档里"冰魄剑上刻着烈火"不会一夜之间变成废数据——字还在剑脊上，
     * 只是烧不起来。想用就磨掉重刻。
     */
    public static int effectiveLevel(ItemStack sword, String id) {
        Mark mark = TABLE.get(id);
        if (mark == null || !mark.fits(identityOf(sword))) {
            return 0;
        }
        return levelOf(sword, id);
    }

    public static void appendLines(ItemStack stack, List<Component> lines) {
        Map<String, Integer> marks = marksOf(stack);
        if (marks.isEmpty()) {
            return;
        }
        QixiaIdentity identity = identityOf(stack);
        lines.add(Component.literal("剑铭").withStyle(ChatFormatting.GOLD));
        for (Map.Entry<String, Integer> entry : marks.entrySet()) {
            Mark mark = TABLE.get(entry.getKey());
            if (mark == null) {
                continue;
            }
            boolean fit = mark.fits(identity);
            lines.add(Component.literal("  " + mark.cn() + " " + roman(entry.getValue())
                            + "　" + mark.levelText(entry.getValue())
                            + (fit ? "" : "　（此铭不认此剑，无效）"))
                    .withStyle(fit ? mark.color() : ChatFormatting.DARK_GRAY));
        }
        String able = swordMarksText(stack);
        if (!able.isEmpty()) {
            lines.add(Component.literal("此剑可刻：" + able).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static String roman(int lv) {
        return switch (lv) {
            case 2 -> "Ⅱ";
            case 3 -> "Ⅲ";
            default -> "Ⅰ";
        };
    }

    // ------------------------------------------------------------------ 效果

    /** 攻击命中：十二条铭文各管一摊，都在这里结算。 */
    public static float hitBonus(ServerPlayer player, LivingEntity target) {
        var sword=player.getMainHandItem();
        if(!QixiaForgedSword.isForged(sword))return 0;
        float extra=effectiveLevel(sword,"duanjin");
        if(target.getType().builtInRegistryHolder().is(net.minecraft.tags.EntityTypeTags.SENSITIVE_TO_SMITE))
            extra+=effectiveLevel(sword,"zhenhun")*2F;
        return extra;
    }

    public static void onAttack(ServerPlayer player, LivingEntity target) {
        ItemStack sword = player.getMainHandItem();
        if (!QixiaForgedSword.isForged(sword)) {
            return;
        }
        Map<String, Integer> marks = marksOf(sword);
        if (marks.isEmpty()) {
            return;
        }
        if (effectiveLevel(sword, "liehuo") > 0) {
            target.igniteForSeconds(effectiveLevel(sword, "liehuo") * 3F);
        }
        if (effectiveLevel(sword, "xuanbing") > 0) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    effectiveLevel(sword, "xuanbing") * 80, 0));
        }
        if (effectiveLevel(sword, "poji") > 0) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,
                    effectiveLevel(sword, "poji") * 40, 0));
        }
    }

    /** 击杀：饮血、明镜在这里结账。 */
    public static void onKill(ServerPlayer player, LivingEntity victim) {
        ItemStack sword = player.getMainHandItem();
        if (!QixiaForgedSword.isForged(sword)) {
            return;
        }
        int yinxue = effectiveLevel(sword, "yinxue");
        if (yinxue > 0) {
            player.heal(yinxue == 1 ? 1F : yinxue == 2 ? 2F : 4F);
        }
        int mingjing = effectiveLevel(sword, "mingjing");
        if (mingjing > 0) {
            int xp = victim.getExperienceReward(player.serverLevel(), player);
            float mul = mingjing == 1 ? 0.15F : mingjing == 2 ? 0.30F : 0.50F;
            player.giveExperiencePoints(Math.round(xp * mul));
        }
    }

    /** 受伤：迎锋反震。 */
    public static void onHurt(ServerPlayer player, LivingEntity attacker, float amount) {
        ItemStack sword = player.getMainHandItem();
        if (attacker == null || !QixiaForgedSword.isForged(sword)) {
            return;
        }
        int lv = effectiveLevel(sword, "yingfeng");
        if (lv <= 0) {
            return;
        }
        float ratio = lv == 1 ? 0.10F : lv == 2 ? 0.20F : 0.35F;
        attacker.hurt(player.damageSources().thorns(player), amount * ratio);
    }

    private static final net.minecraft.resources.ResourceLocation CHENGYUN_ID =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    com.guoman.dimension.GuomanMod.MOD_ID, "mark_chengyun");
    private static final net.minecraft.resources.ResourceLocation RUFENG_ID =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    com.guoman.dimension.GuomanMod.MOD_ID, "mark_rufeng");

    /**
     * 持剑时的移速与攻速加成。
     *
     * <p>这里有个坑：transient modifier 不会自己消失，每 tick 无脑 {@code add} 会叠成天文数字。
     * 所以先摘同名再挂，且每二十 tick 才做一次——够用，也不至于把属性包刷成瀑布。
     */
    public static void tickPassive(ServerPlayer player) {
        if (player.tickCount % 20 != 0) {
            return;
        }
        ItemStack sword = player.getMainHandItem();
        int chengyun = QixiaForgedSword.isForged(sword) ? effectiveLevel(sword, "chengyun") : 0;
        int rufeng = QixiaForgedSword.isForged(sword) ? effectiveLevel(sword, "rufeng") : 0;

        var speed = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(CHENGYUN_ID);
            if (chengyun > 0) {
                float mul = chengyun == 1 ? 0.05F : chengyun == 2 ? 0.10F : 0.18F;
                speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        CHENGYUN_ID, mul,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
        var atk = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
        if (atk != null) {
            atk.removeModifier(RUFENG_ID);
            if (rufeng > 0) {
                float add = rufeng == 1 ? 0.10F : rufeng == 2 ? 0.20F : 0.30F;
                atk.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        RUFENG_ID, add,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }

    /** 铭石。刻一道要几块就是几级，所以这东西按块数算，不按名字算。 */
    public static final class MarkStone extends Item {

        private final Mark mark;

        MarkStone(Mark mark, Properties properties) {
            super(properties);
            this.mark = mark;
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines,
                                    TooltipFlag flag) {
            lines.add(Component.literal(mark.line()).withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("Ⅲ 级：" + mark.levelText(3)).withStyle(mark.color()));
            lines.add(Component.literal("只刻于：" + mark.swordText()).withStyle(ChatFormatting.DARK_AQUA));
            lines.add(Component.literal("刻石一块 = 一级，三块到顶").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** 剑上还能刻几道；已达上限返回 0。 */
    public static int slotsLeft(ItemStack sword) {
        return Math.max(0, MAX_MARKS - marksOf(sword).size());
    }

    public static List<String> allIds() {
        List<String> ids = new ArrayList<>(TABLE.keySet());
        return ids;
    }
}
