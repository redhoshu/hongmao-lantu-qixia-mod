package com.guoman.dimension.volumes.qixia.boss;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * 五类敌方单位（方案 7.3 / 9.2 的数值表）。
 *
 * <p>一个实体类 + 一张变体表：喽啰与影卫是"路上的消耗"，猪无戒是擂台 Boss，
 * 牛旋风与黑小虎是剧情里的硬点。它们的差别全在数值、体型、掉落上，
 * 行为都是"近战追击"——多写五个类只会多五份重复的 registerGoals。
 */
public enum QixiaFoeVariant {

    LOU_LUO("lou_luo", "魔教喽啰", 20.0F, 3.0F, 0.0F, 0.30F, 1.85F, 0.62F, 1.0F),
    YING_WEI("ying_wei", "魔教影卫", 40.0F, 5.0F, 4.0F, 0.32F, 1.95F, 0.64F, 1.0F),
    // 典藏版比例：猪无戒矮壮、牛旋风一头牛的分量、黑小虎介于两者之间
    ZHU_WUJIE("zhu_wujie", "猪无戒", 260.0F, 7.0F, 8.0F, 0.28F, 1.60F, 0.87F, 1.4F),
    NIU_XUANFENG("niu_xuanfeng", "牛旋风", 320.0F, 8.0F, 10.0F, 0.27F, 3.10F, 1.50F, 1.4F),
    HEI_XIAOHU("hei_xiaohu", "黑小虎", 380.0F, 9.0F, 10.0F, 0.29F, 2.00F, 0.84F, 1.5F),
    // v12：蛇蛛双煞。巨蟒是走到半路会被缠住的硬点，七彩蜘蛛是成群的伏兵
    // 设定卡（黄龙洞 · 巨蟒）：身长 800cm = 8 格、额宽 100cm、体重 680kg。
    // 模型本身 47 单位高、全展 115 单位长，按 targetHeight 3.26 缩放后身长约 8.08 格，
    // 碰撞箱同步到 3.26 高 / 1.90 宽（尾巴超出的部分只做视觉，不参与碰撞）。
    JU_MANG("ju_mang", "巨蟒", 300.0F, 9.0F, 6.0F, 0.26F, 3.26F, 1.90F, 1.0F),
    QI_CAI_ZHU("qi_cai_zhu", "七彩蜘蛛", 220.0F, 7.0F, 4.0F, 0.31F, 1.40F, 2.20F, 1.0F),
    // 旗兵共用动作和装备插槽，造型由各自的 tex() 同名模型提供。
    // 白衣那支是正派这边的人手（旗号挂在包上，抽成了独立物品 qixia_banner）
    MO_JIAO_JIN("mo_jiao_jin", "魔教金甲兵", 22.0F, 3.0F, 1.0F, 0.30F, 1.75F, 0.62F, 1.0F),
    MO_JIAO_MU("mo_jiao_mu", "魔教·木旗兵", 22.0F, 3.0F, 1.0F, 0.30F, 1.75F, 0.62F, 1.0F),
    MO_JIAO_SHUI("mo_jiao_shui", "魔教·水旗兵", 22.0F, 3.0F, 1.0F, 0.30F, 1.75F, 0.62F, 1.0F),
    MO_JIAO_HUO("mo_jiao_huo", "魔教·火旗兵", 22.0F, 3.0F, 1.0F, 0.30F, 1.75F, 0.62F, 1.0F),
    MO_JIAO_TU("mo_jiao_tu", "魔教·土旗兵", 22.0F, 3.0F, 1.0F, 0.30F, 1.75F, 0.62F, 1.0F),
    ZHENG_PAI_BING("zheng_pai_bing", "正派白衣兵", 24.0F, 2.5F, 1.0F, 0.30F, 1.75F, 0.62F, 1.0F),
    // v16.59：四类专兵。旗兵之后，魔教才算有了"编制"而不是一堆持刀的杂兵：
    // 弓手压阵、雷手掀阵、医师续命、斥候摸后。武器都是独立的真实物品（QixiaFoeGear），
    // 不是模型里拼出来的方块片。
    GONG_SHOU("gong_shou", "魔教弓手", 18.0F, 2.0F, 0.0F, 0.30F, 1.78F, 0.60F, 1.0F),
    LEI_SHOU("lei_shou", "魔教雷手", 24.0F, 2.5F, 2.0F, 0.29F, 1.80F, 0.62F, 1.0F),
    YI_SHI("yi_shi", "魔教医师", 22.0F, 2.0F, 1.0F, 0.30F, 1.76F, 0.60F, 1.0F),
    MO_JIAO_NV("mo_jiao_nv", "魔教女小兵", 20.0F, 3.0F, 1.0F, 0.32F, 1.68F, 0.60F, 1.0F),
    CHI_HOU("chi_hou", "魔教斥候", 16.0F, 3.5F, 0.0F, 0.36F, 1.74F, 0.58F, 1.0F);

    private final String id;
    private final String cn;
    private final float health;
    private final float damage;
    private final float armor;
    private final float speed;
    private final float height;
    private final float width;
    private final float scale;

    QixiaFoeVariant(String id, String cn, float health, float damage, float armor, float speed,
                    float height, float width, float scale) {
        this.id = id;
        this.cn = cn;
        this.health = health;
        this.damage = damage;
        this.armor = armor;
        this.speed = speed;
        this.height = height;
        this.width = width;
        this.scale = scale;
    }

    public String id() {
        return id;
    }

    public String cn() {
        return cn;
    }

    public float health() {
        return health;
    }

    public float damage() {
        return damage;
    }

    public float armor() {
        return armor;
    }

    public float speed() {
        return speed;
    }

    public float height() {
        return height;
    }

    public float width() {
        return width;
    }

    public float scale() {
        return scale;
    }

    /** 远程兵种：贴身之前先把手里的东西放出去。 */
    public boolean isRanged() {
        return this == GONG_SHOU || this == LEI_SHOU || this == CHI_HOU;
    }

    /** 辅助兵种：不冲阵，只给同伙续命。 */
    public boolean isSupport() {
        return this == YI_SHI;
    }

    public boolean isBossLike() {
        return this == ZHU_WUJIE || this == NIU_XUANFENG || this == HEI_XIAOHU || this == JU_MANG;
    }

    /**
     * 会不会主动找玩家：只有猪无戒是劫掠做派，别人不管玩家。
     *
     * <p>其余反派只认七侠阵营——路上遇见七侠就掐，见你只是路过。
     */
    public boolean huntsPlayers() {
        return this == ZHU_WUJIE;
    }

    public String post() {
        return com.guoman.dimension.volumes.qixia.JianghuRoster.first(id);
    }

    @Nullable
    public String rig() {
        return switch (this) {
            case ZHU_WUJIE -> "zhu_wujie";
            case NIU_XUANFENG -> "niu_xuanfeng";
            case HEI_XIAOHU -> "hei_xiaohu";
            case JU_MANG -> "ju_mang";
            case QI_CAI_ZHU -> "qi_cai_zhu";
            case MO_JIAO_JIN, GONG_SHOU, MO_JIAO_NV -> id;
            case LOU_LUO, MO_JIAO_MU, MO_JIAO_SHUI, MO_JIAO_HUO, MO_JIAO_TU,
                 ZHENG_PAI_BING, LEI_SHOU, YI_SHI, CHI_HOU -> "mo_jiao_bing";
            // 影卫借通用反派那副 82 元素的骨架，压暗当近卫
            case YING_WEI -> "fan_pai_base";
        };
    }

    /** 客户端分支模型和贴图名。rig() 仍指向动作与持物配置。 */
    public String tex() {
        return switch (this) {
            case LOU_LUO -> "mo_jiao_bing";
            case MO_JIAO_JIN -> id;
            case MO_JIAO_MU -> "mo_jiao_bing_mu";
            case MO_JIAO_SHUI -> "mo_jiao_bing_shui";
            case MO_JIAO_HUO -> "mo_jiao_bing_huo";
            case MO_JIAO_TU -> "mo_jiao_bing_tu";
            case ZHENG_PAI_BING -> "mo_jiao_bing_bai";
            case GONG_SHOU -> id;
            case LEI_SHOU -> "mo_jiao_bing_lei";
            case YI_SHI -> "mo_jiao_bing_yi";
            case CHI_HOU -> "mo_jiao_bing_chi";
            default -> rig() == null ? id : rig();
        };
    }

    @Nullable
    public static QixiaFoeVariant byId(String raw) {
        String norm = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        for (QixiaFoeVariant variant : values()) {
            if (variant.id.equals(norm) || variant.cn.equals(raw)) {
                return variant;
            }
        }
        return null;
    }
}
