package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 兵器谱（v16.41）：一门武功认一件兵器，不认就不给放。
 *
 * <p>原著里从来没有"拿着冰魄剑打长虹剑法"这回事——剑法是剑的路数，换了兵器，
 * 招式就不成立。所以这里把 v16.40 之前"不认主也能放、只是六成威力"的软惩罚，
 * 换成<b>硬门禁</b>：手不对，招式根本起不来，真气一点不扣。
 *
 * <p>七类握法：
 * <ul>
 *   <li>{@link Grip#BARE} 空手：掌法、拳法、擒拿、身法与医术（黑心煞掌、分筋错骨手、梯云纵、百宝箱）；</li>
 *   <li>{@link Grip#SEVEN_SWORD} 本命七剑：七门剑法与合璧技，可指定"只认某一柄"或"七柄之一"；</li>
 *   <li>{@link Grip#SWORD} 任意剑：马三娘的蛇形剑这类"不是七剑但仍是剑"的武功；</li>
 *   <li>{@link Grip#AXE} 斧：牛旋风四式；</li>
 *   <li>{@link Grip#STAFF} 棍：太极八卦连环棍；</li>
 *   <li>{@link Grip#WHIP} 鞭：青光鞭法；</li>
 *   <li>{@link Grip#LUTE} 琴：旋风琴功。</li>
 * </ul>
 *
 * <p>棍、鞭、琴三样原版没有专属兵器，只能按"能当这东西使的物件"给白名单，
 * 提示语里会把该拿什么写清楚，玩家不用猜。
 */
public final class QixiaArms {

    /** 七类握法。 */
    public enum Grip {
        BARE("空手"),
        SEVEN_SWORD("七侠剑"),
        SWORD("剑"),
        AXE("斧"),
        STAFF("棍"),
        WHIP("鞭"),
        LUTE("琴");

        private final String cn;

        Grip(String cn) {
            this.cn = cn;
        }

        public String cn() {
            return cn;
        }
    }

    /** 一条兵器要求：握法 + 限定的剑（空表示不限）。 */
    public record Req(Grip grip, List<QixiaIdentity> swords, String cn) {

        public boolean bare() {
            return grip == Grip.BARE;
        }

        /** 手上这件东西合不合这门武功的路数。 */
        public boolean matches(ItemStack stack) {
            return switch (grip) {
                case BARE -> stack.isEmpty();
                case SEVEN_SWORD -> {
                    // v16.52：分档剑也是这把剑——铁长虹、真品长虹都放长虹剑法
                    QixiaIdentity held = QixiaWeaponGrades.swordIdentity(stack);
                    if (held == null) {
                        yield false;
                    }
                    yield swords.isEmpty() || swords.contains(held);
                }
                case SWORD -> stack.is(ItemTags.SWORDS) || QixiaWeaponGrades.swordIdentity(stack)!=null;
                case AXE -> stack.is(ItemTags.AXES)||stack.is(com.guoman.dimension.volumes.qixia.QixiaFoeGear.NIU_AXE.get());
                case STAFF -> STAFF_ITEMS.contains(stack.getItem()) || QixiaWeaponGrades.isStaff(stack);
                case WHIP -> WHIP_ITEMS.contains(stack.getItem()) || stack.is(QixiaItems.METEOR.get());
                case LUTE -> LUTE_ITEMS.contains(stack.getItem()) || stack.is(QixiaItems.QIN.get());
            };
        }
    }

    private static final Set<Item> STAFF_ITEMS = new LinkedHashSet<>(List.of(
            Items.STICK, Items.BAMBOO, Items.BLAZE_ROD, Items.BREEZE_ROD, Items.END_ROD, Items.MACE));

    private static final Set<Item> WHIP_ITEMS = new LinkedHashSet<>(List.of(
            Items.LEAD, Items.STRING));

    private static final Set<Item> LUTE_ITEMS = new LinkedHashSet<>(List.of(
            Items.NOTE_BLOCK, Items.JUKEBOX, Items.GOAT_HORN));

    public static final Req BARE = new Req(Grip.BARE, List.of(), "空手");

    private QixiaArms() {
    }

    // ------------------------------------------------------------------ 取要求

    /** 某一柄本命剑的剑法。 */
    public static Req ofSword(QixiaIdentity identity) {
        return new Req(Grip.SEVEN_SWORD, List.of(identity), identity.swordCn());
    }

    /** 七柄任取其一（合璧技的兜底口径）。 */
    public static Req anySevenSword() {
        return new Req(Grip.SEVEN_SWORD, List.of(), "任意一柄七侠剑");
    }

    public static Req of(QixiaIdentity... identities) {
        List<QixiaIdentity> list = List.of(identities);
        if (list.size() == 1) {
            return ofSword(list.get(0));
        }
        StringBuilder sb = new StringBuilder();
        for (QixiaIdentity id : list) {
            if (!sb.isEmpty()) {
                sb.append("或");
            }
            sb.append(id.swordCn());
        }
        return new Req(Grip.SEVEN_SWORD, list, sb.toString());
    }

    /**
     * 从数据里的一条招式取兵器要求。
     *
     * <p>先认 {@code weapon} 字段（arts.json 明写，最准）；没写才按门派名回退推导，
     * 所以老数据、老存档里的招式也不会因为缺字段就变成"什么都能放"。
     */
    public static Req of(ArtSpec spec) {
        String weapon = spec.weapon() == null ? "" : spec.weapon().trim().toLowerCase(Locale.ROOT);
        if (!weapon.isEmpty()) {
            Req explicit = parse(weapon);
            if (explicit != null) {
                return explicit;
            }
        }
        return derive(spec.school(), spec.category(), spec.owner());
    }

    /** 招式的最小信息面，免得这里反向依赖 ArtDef / Tech。 */
    public record ArtSpec(String weapon, String school, String category, String owner) {
    }

    private static Req parse(String weapon) {
        if (weapon.equals("bare")) {
            return BARE;
        }
        if (weapon.equals("sevensword")) {
            return anySevenSword();
        }
        if (weapon.equals("any_sword")) {
            return new Req(Grip.SWORD, List.of(), "任意一把剑");
        }
        if (weapon.equals("axe")) {
            return new Req(Grip.AXE, List.of(), "斧");
        }
        if (weapon.equals("staff")) {
            return new Req(Grip.STAFF, List.of(), "棍（木棍 / 竹 / 烈焰棒 / 重锤）");
        }
        if (weapon.equals("whip")) {
            return new Req(Grip.WHIP, List.of(), "鞭（流星锤 / 拴绳 / 线）");
        }
        if (weapon.equals("lute")) {
            return new Req(Grip.LUTE, List.of(), "琴（竹林七弦琴 / 音符盒 / 唱片机 / 山羊角）");
        }
        if (weapon.startsWith("sword:")) {
            QixiaIdentity id = resolve(weapon.substring(6));
            return id == null ? null : ofSword(id);
        }
        if (weapon.startsWith("swordset:")) {
            Set<QixiaIdentity> ids = new LinkedHashSet<>();
            for (String part : weapon.substring(9).split("[+,]")) {
                QixiaIdentity id = resolve(part.trim());
                if (id != null) {
                    ids.add(id);
                }
            }
            return ids.isEmpty() ? anySevenSword() : of(ids.toArray(new QixiaIdentity[0]));
        }
        return null;
    }

    /** 门派名 → 兵器。顺序有讲究：先判"不是剑"的门派，再落到七剑。 */
    private static Req derive(String school, String category, String owner) {
        String s = school == null ? "" : school;
        String c = category == null ? "" : category;
        if (s.contains("掌") || s.contains("拳")) {
            return BARE;
        }
        if (s.contains("牛旋风")) {
            return new Req(Grip.AXE, List.of(), "斧");
        }
        if (s.contains("马三娘")) {
            return c.startsWith("COMBO_SNAKE") ? new Req(Grip.SWORD, List.of(), "任意一把剑") : BARE;
        }
        if (s.contains("医术") || s.contains("身法") || s.contains("邪功") || s.contains("猪无戒")) {
            return BARE;
        }
        if (s.contains("棍")) {
            return new Req(Grip.STAFF, List.of(), "棍（木棍 / 竹 / 烈焰棒 / 重锤）");
        }
        if (s.contains("鞭")) {
            return new Req(Grip.WHIP, List.of(), "鞭（流星锤 / 拴绳 / 线）");
        }
        if (s.contains("琴")) {
            return new Req(Grip.LUTE, List.of(), "琴（竹林七弦琴 / 音符盒 / 唱片机 / 山羊角）");
        }
        if (s.contains("合璧")) {
            Set<QixiaIdentity> ids = new LinkedHashSet<>();
            if (owner != null) {
                for (String part : owner.split("[+/、,，]")) {
                    QixiaIdentity id = QixiaIdentity.byName(part.trim());
                    if (id != null) {
                        ids.add(id);
                    }
                }
            }
            return ids.isEmpty() ? anySevenSword() : of(ids.toArray(new QixiaIdentity[0]));
        }
        for (QixiaIdentity id : QixiaIdentity.all()) {
            String schoolName = schoolName(id);
            if (!schoolName.isEmpty() && s.contains(schoolName.replace("剑法", ""))) {
                return ofSword(id);
            }
        }
        return anySevenSword();
    }

    /** 剑的注册名（changhong / bingpo …）与中文剑名都能认，写成数据也方便。 */
    private static QixiaIdentity resolve(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String k = key.trim().toLowerCase(Locale.ROOT);
        for (QixiaIdentity id : QixiaIdentity.all()) {
            if (id.id().equals(k) || id.swordCn().toLowerCase(Locale.ROOT).equals(k)) {
                return id;
            }
        }
        return switch (k) {
            case "changhong", "长虹", "虹猫" -> QixiaIdentity.HONGMAO;
            case "bingpo", "冰魄", "蓝兔" -> QixiaIdentity.LANTU;
            case "ziyun", "紫云", "莎丽" -> QixiaIdentity.SHALI;
            case "benlei", "奔雷", "大奔" -> QixiaIdentity.DABEN;
            case "qingguang", "青光", "跳跳" -> QixiaIdentity.TIAOTIAO;
            case "yuhua", "雨花", "逗逗" -> QixiaIdentity.DOUDOU;
            case "xuanfeng", "旋风", "达达" -> QixiaIdentity.DADA;
            default -> QixiaIdentity.byName(key);
        };
    }

    /** 这一柄剑对应的门派名。 */
    private static String schoolName(QixiaIdentity id) {
        return switch (id) {
            case HONGMAO -> "长虹剑法";
            case LANTU -> "冰魄剑法";
            case SHALI -> "紫云剑法";
            case DABEN -> "奔雷剑法";
            case TIAOTIAO -> "青光剑法";
            case DOUDOU -> "雨花剑法";
            case DADA -> "旋风剑法";
        };
    }

    // ------------------------------------------------------------------ 判定

    /** 通过了才算能起手；没过就直接给玩家一句人话。 */
    public static boolean check(ServerPlayer player, Req req, String moveName) {
        ItemStack stack = player.getMainHandItem();
        if (req.matches(stack)) {
            return true;
        }
        player.displayClientMessage(Component.literal(
                        "§c「" + moveName + "」须" + req.cn() + "，你手里是" + describe(stack))
                .withStyle(ChatFormatting.RED), true);
        return false;
    }

    /**
     * 招式栏位（v16.56）：这柄剑开得到第几式。
     *
     * <p>同一门剑法里，招式按 {@code tier} 排成一套：一档先给起手与轻招，往上逐档放开重手，
     * 真品才整套给全。手里是木剑就只有第一式，想放「万佛朝宗」得先换一柄撑得住的剑。
     *
     * <p>只拦分档剑；七把本命剑与空手功夫（掌、拳、身法、棍、鞭、琴）不受这条限制。
     */
    public static boolean checkSlot(ServerPlayer player, int tier, String moveName) {
        int cap = QixiaWeaponGrades.slots(player.getMainHandItem());
        if (cap <= 0 || tier <= cap) {
            return true;
        }
        String grade = gradeName(player.getMainHandItem());
        player.displayClientMessage(Component.literal(
                        "§c「" + moveName + "」是第 " + tier + " 式，" + grade + "只开到第 " + cap + " 式")
                .withStyle(ChatFormatting.RED), true);
        return false;
    }

    /** 手上这柄分档剑是哪一档的中文名。 */
    private static String gradeName(ItemStack stack) {
        QixiaWeaponGrades.Grade grade = QixiaWeaponGrades.gradeOf(stack);
        return grade == null ? "这柄剑" : grade.cn() + "剑";
    }

    /** 手上这件东西怎么称呼——空手 / 剑名 / 物品名。 */
    public static String describe(ItemStack stack) {
        if (stack.isEmpty()) {
            return "空手";
        }
        QixiaIdentity held = QixiaWeaponGrades.swordIdentity(stack);
        if (held != null) {
            return held.swordCn();
        }
        return stack.getHoverName().getString();
    }

    /** 启动自检用：把一张"招式 → 兵器"统计打出来，方便一眼看出有没有漏配。 */
    public static String audit(java.util.Collection<Req> reqs) {
        java.util.Map<String, Integer> count = new java.util.TreeMap<>();
        for (Req req : reqs) {
            count.merge(req.cn(), 1, Integer::sum);
        }
        StringBuilder sb = new StringBuilder();
        for (var entry : count.entrySet()) {
            if (!sb.isEmpty()) {
                sb.append(" · ");
            }
            sb.append(entry.getKey()).append(' ').append(entry.getValue());
        }
        return sb.toString();
    }
}