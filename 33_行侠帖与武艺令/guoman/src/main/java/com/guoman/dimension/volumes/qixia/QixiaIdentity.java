package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * 七侠身份（方案 5.1）。
 *
 * <p>这里是**唯一的身份真值表**：剑、象征色、剑的伤害/攻速、锚点序号、被动说明全部只写一次。
 * 物品注册、侠装调色、章节表、轮盘菜单、粒子配色都从这张表派生，改一个数字不会有第二处对不上。
 *
 * <p>剑的数值直接取方案 5.1 的「初始武器」一列（虹猫 +7 伤/-2.4 速 这类），
 * 单位就是原版的攻击伤害与攻击速度，不做二次换算。
 */
public enum QixiaIdentity {

    HONGMAO("hongmao", "虹猫", "长虹剑", 0xEB5E0E, 7.0F, -2.4F, "火", 0,
            "连击第 4 段附带范围灼烧"),
    LANTU("lantu", "蓝兔", "冰魄剑", 0x4FAFC4, 6.0F, -2.2F, "冰", 1,
            "受击后 3 秒减伤 20% 并缓慢回血"),
    SHALI("shali", "莎丽", "紫云剑", 0xC64BA0, 6.0F, -1.8F, "紫霞", 2,
            "命中叠「缚」，4 层定身 1.5 秒"),
    DABEN("daben", "大奔", "奔雷剑", 0xE0A32A, 9.0F, -3.0F, "雷", 3,
            "血量低于 30% 获霸体，击退抗性拉满"),
    TIAOTIAO("tiaotiao", "跳跳", "青光剑", 0xA5794E, 5.0F, -1.6F, "风", 4,
            "潜行无脚步声，背刺伤害 ×1.8"),
    DOUDOU("doudou", "逗逗", "雨花剑", 0x7FB6D8, 5.0F, -2.0F, "木", 5,
            "击杀后药灵扩散，治疗附近同伴"),
    DADA("dada", "达达", "旋风剑", 0xE8E4F2, 6.0F, -2.2F, "风", 6,
            "每 30 秒给自己与 8 格内同伴一层护盾");

    /** 持久数据里的字符串值，也是 /qixia choose 的参数。 */
    private final String id;
    private final String cn;
    private final String swordCn;
    private final int color;
    private final float swordDamage;
    private final float swordSpeed;
    private final String element;
    private final int anchorIndex;
    private final String passive;

    QixiaIdentity(String id, String cn, String swordCn, int color,
                  float swordDamage, float swordSpeed, String element, int anchorIndex, String passive) {
        this.id = id;
        this.cn = cn;
        this.swordCn = swordCn;
        this.color = color;
        this.swordDamage = swordDamage;
        this.swordSpeed = swordSpeed;
        this.element = element;
        this.anchorIndex = anchorIndex;
        this.passive = passive;
    }

    public String id() {
        return id;
    }

    public String cn() {
        return cn;
    }

    public String swordCn() {
        return swordCn;
    }

    public int color() {
        return color;
    }

    public float swordDamage() {
        return swordDamage;
    }

    public float swordSpeed() {
        return swordSpeed;
    }

    public String element() {
        return element;
    }

    public int anchorIndex() {
        return anchorIndex;
    }

    public String passive() {
        return passive;
    }

    /** 物品注册名：qixia_changhong_sword 这类固定写法，跟方案附 A 对齐。 */
    public String swordItemId() {
        return "qixia_" + swordKey() + "_sword";
    }

    public String raimentItemId() {
        return "qixia_raiment_" + id;
    }

    public String armorMaterialId() {
        return "qixia_raiment_" + id;
    }

    /** 侠装给移速的加成：轻功见长的加得多，力士系几乎为零。 */
    public double raimentSpeed() {
        return switch (this) {
            case HONGMAO -> 0.04D;
            case LANTU -> 0.02D;
            case SHALI -> 0.03D;
            case DABEN -> 0.0D;
            case TIAOTIAO -> 0.05D;
            case DOUDOU -> 0.01D;
            case DADA -> 0.0D;
        };
    }

    public String tokenItemId(String kind) {
        return "qixia_token_" + id + "_" + kind;
    }

    private String swordKey() {
        return switch (this) {
            case HONGMAO -> "changhong";
            case LANTU -> "bingpo";
            case SHALI -> "ziyun";
            case DABEN -> "benlei";
            case TIAOTIAO -> "qingguang";
            case DOUDOU -> "yuhua";
            case DADA -> "xuanfeng";
        };
    }

    public ChatFormatting chatColor() {
        return switch (this) {
            case HONGMAO -> ChatFormatting.RED;
            case LANTU -> ChatFormatting.AQUA;
            case SHALI -> ChatFormatting.LIGHT_PURPLE;
            case DABEN -> ChatFormatting.GOLD;
            case TIAOTIAO -> ChatFormatting.GREEN;
            case DOUDOU -> ChatFormatting.BLUE;
            case DADA -> ChatFormatting.YELLOW;
        };
    }

    /** 轮盘里的一张卡：三行，全部用字面中文，不走翻译键（与卷一的支线标题同口径）。 */
    public Component wheelCard() {
        return Component.literal("【" + cn + "】" + swordCn)
                .withStyle(chatColor())
                .append(Component.literal("  " + element + " · " + passive).withStyle(ChatFormatting.GRAY));
    }

    public static List<QixiaIdentity> all() {
        return List.of(values());
    }

    @Nullable
    public static QixiaIdentity byName(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (QixiaIdentity identity : values()) {
            if (identity.id.equals(norm) || identity.cn.equals(raw.trim())) {
                return identity;
            }
        }
        return null;
    }
}
