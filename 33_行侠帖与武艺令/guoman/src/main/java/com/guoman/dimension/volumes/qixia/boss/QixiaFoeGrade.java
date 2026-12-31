package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.volumes.qixia.npc.QixiaNpcCultivation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 妖物的天资等级（v16.57）。
 *
 * <p>同一只「魔教·火旗兵」，可以是刚从灶房抓来的杂役，也可以是教主亲点、一场能顶十个人的怪物。
 * 以前同类小兵长得一模一样、打起来也一模一样，玩家扫一眼就知道"这波几刀砍完"，
 * 战场没有悬念；这里给每只单独摇一次资质，血、攻、护甲、移速、经验、掉落、修为段位一起变。
 *
 * <p>七档的名字按"俗语里怎么夸人"排：一无是处 → 十分常见 → 百里挑一 → 千载难逢 →
 * 万众瞩目 → 王者无敌 → 超凡入圣。摇出来的是什么，名字上就写着什么，
 * 千载难逢以上常显名牌，玩家远远看见「王者无敌·魔教影卫」就知道该先集火谁。
 *
 * <p>实现上用 transient modifier 而不是改 base 值：base 是整类共享的
 * {@code AttributeSupplier}，改一只等于改全体；transient 挂在实体自己身上，
 * 存档、跨区块、重生都跟着这只走。
 */
public enum QixiaFoeGrade {

    WU_YI_SHI_CHU("wu_yi_shi_chu", "一无是处", 2.75D, 3.00D, 0.0D, 0.92D, 2.5D, 1, 10, 0x9A9A9A),
    SHI_FEN_CHANG_JIAN("shi_fen_chang_jian", "十分常见", 4.00D, 4.25D, 5.0D, 0.96D, 4.0D, 2, 32, 0xDDE3E6),
    BAI_LI_TIAO_YI("bai_li_tiao_yi", "百里挑一", 5.00D, 5.00D, 10.0D, 1.00D, 5.0D, 3, 26, 0x77D077),
    QIAN_ZAI_NAN_FENG("qian_zai_nan_feng", "千载难逢", 6.75D, 6.00D, 20.0D, 1.04D, 7.0D, 5, 15, 0x5FBCFF),
    WAN_ZHONG_ZHU_MU("wan_zhong_zhu_mu", "万众瞩目", 8.75D, 7.25D, 30.0D, 1.06D, 10.0D, 6, 8, 0xC77DFF),
    WANG_ZHE_WU_DI("wang_zhe_wu_di", "王者无敌", 11.50D, 8.75D, 45.0D, 1.08D, 15.0D, 7, 3, 0xFFB52E),
    CHAO_FAN_RU_SHENG("chao_fan_ru_sheng", "超凡入圣", 16.00D, 10.75D, 65.0D, 1.10D, 25.0D, 9, 1, 0xFF4B3A);

    private static final String KEY = "guoman:foe_grade";
    private static final String KEY_XP_BASE = "guoman:foe_grade_xp_base";
    /** 超过原版血上限那部分，记成"护体"。 */
    private static final String KEY_SHIELD = "guoman:foe_guard";

    /**
     * 原版血上限。
     *
     * <p>{@code Attributes.MAX_HEALTH} 的取值范围是 1~1024，乘五之后猪无戒要到 2275、
     * 黑小虎到 3325，超出的部分灌不进去（会被默默截到 1024，血条直接少一半）。
     * 所以上限之内照常算血，超出的部分记成"护体"——先吃伤害，吃完了才掉真正的血。
     * 这样数值真的按五倍生效，也不必去动原版属性的取值域。
     */
    public static final double VANILLA_HEALTH_CAP = 1024.0D;

    private static final ResourceLocation HP_ID = id("foe_grade_hp");
    private static final ResourceLocation ATK_ID = id("foe_grade_atk");
    private static final ResourceLocation ARMOR_ID = id("foe_grade_armor");
    private static final ResourceLocation SPEED_ID = id("foe_grade_speed");

    private final String id;
    private final String cn;
    private final double hpMul;
    private final double atkMul;
    private final double armorAdd;
    private final double speedMul;
    private final double xpMul;
    private final int stage;
    private final int weight;
    private final int color;

    QixiaFoeGrade(String id, String cn, double hpMul, double atkMul, double armorAdd,
                  double speedMul, double xpMul, int stage, int weight, int color) {
        this.id = id;
        this.cn = cn;
        this.hpMul = hpMul;
        this.atkMul = atkMul;
        this.armorAdd = armorAdd;
        this.speedMul = speedMul;
        this.xpMul = xpMul;
        this.stage = stage;
        this.weight = weight;
        this.color = color;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("guoman", path);
    }

    public String id() {
        return id;
    }

    public String cn() {
        return cn;
    }

    public double hpMul() {
        return hpMul;
    }

    public double atkMul() {
        return atkMul;
    }

    public double xpMul() {
        return xpMul;
    }

    public int color() {
        return color;
    }

    /** 这只的修为段位：资质越好，真气池越深、能放的招越靠后。 */
    public int stage() {
        return stage;
    }

    /** 名牌常显：千载难逢往上才配挂名字，杂兵挂满屏反而挡住视线。 */
    public boolean showsName() {
        return ordinal() >= QIAN_ZAI_NAN_FENG.ordinal();
    }

    // ------------------------------------------------------------------ 摇资质

    /** 按权重摇一档。 */
    public static QixiaFoeGrade roll(RandomSource random) {
        int total = 0;
        for (QixiaFoeGrade grade : values()) {
            total += grade.weight;
        }
        int pick = random.nextInt(total);
        for (QixiaFoeGrade grade : values()) {
            pick -= grade.weight;
            if (pick < 0) {
                return grade;
            }
        }
        return BAI_LI_TIAO_YI;
    }

    /** 带下限的摇：头目不许摇成杂鱼，至少给到 floor。 */
    public static QixiaFoeGrade roll(RandomSource random, QixiaFoeGrade floor) {
        QixiaFoeGrade rolled = roll(random);
        if (floor != null && rolled.ordinal() < floor.ordinal()) {
            // 不是直接抬到 floor——那样头目全是同一个值；在下限之上重新摇一次，保留随机感
            QixiaFoeGrade again = roll(random);
            return again.ordinal() < floor.ordinal() ? floor : again;
        }
        return rolled;
    }

    // ------------------------------------------------------------------ 套用

    /** 这只现在是什么资质；没套过就当"百里挑一"（基准 1.0）。 */
    public static QixiaFoeGrade of(Mob mob) {
        String raw = mob.getPersistentData().getString(KEY);
        for (QixiaFoeGrade grade : values()) {
            if (grade.id.equals(raw)) {
                return grade;
            }
        }
        return BAI_LI_TIAO_YI;
    }

    /** 这只还剩多少护体（超过原版血上限的那部分血量）。 */
    public static double shieldOf(Mob mob) {
        return Math.max(0.0D, mob.getPersistentData().getDouble(KEY_SHIELD));
    }

    public static void setShield(Mob mob, double value) {
        mob.getPersistentData().putDouble(KEY_SHIELD, Math.max(0.0D, value));
    }

    /** 这只的"总血量"：血条上的 + 护体，给自检与提示用。 */
    public static double totalHealth(Mob mob) {
        return mob.getMaxHealth() + shieldOf(mob);
    }

    /**
     * 把资质灌到这只身上：血、攻、护甲、移速四个属性 + 经验 + 修为段位 + 名牌。
     *
     * <p>可重复调用（重进存档、被调参面板改过都会再走一遍），先摘旧 modifier 再加新的，
     * 不会一层层叠上去。
     */
    public void apply(Mob mob) {
        net.minecraft.nbt.CompoundTag tag = mob.getPersistentData();
        String prevGrade = tag.getString(KEY);
        tag.putString(KEY, id);

        AttributeInstance hp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            // 先摘掉旧档的系数，再按"基础值 × 本档系数"重算：上限截到 1024，余量转护体
            hp.removeModifier(HP_ID);
            double base = hp.getBaseValue();
            double want = base * hpMul;
            double shown = Math.min(VANILLA_HEALTH_CAP, want);
            hp.addOrUpdateTransientModifier(new AttributeModifier(
                    HP_ID, shown / Math.max(1.0D, base) - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            double shield = Math.max(0.0D, want - shown);
            // 只有第一次套档（或换档）才把护体灌满；重进存档、重复 apply 不该帮它回血
            boolean sameGrade = id.equals(prevGrade);
            if (!sameGrade || !tag.contains(KEY_SHIELD)) {
                tag.putDouble(KEY_SHIELD, shield);
            } else {
                tag.putDouble(KEY_SHIELD, Math.min(shield, tag.getDouble(KEY_SHIELD)));
            }
        }
        AttributeInstance atk = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) {
            atk.removeModifier(ATK_ID);
            atk.addOrUpdateTransientModifier(new AttributeModifier(
                    ATK_ID, atkMul - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        AttributeInstance armor = mob.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.removeModifier(ARMOR_ID);
            if (armorAdd > 0.0D) {
                armor.addOrUpdateTransientModifier(new AttributeModifier(
                        ARMOR_ID, armorAdd, AttributeModifier.Operation.ADD_VALUE));
            }
        }
        AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SPEED_ID);
            speed.addOrUpdateTransientModifier(new AttributeModifier(
                    SPEED_ID, speedMul - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }

        mob.setHealth(mob.getMaxHealth());

        // 经验按资质放大：打一只「王者无敌」的影卫，抵得上四五只杂兵
        // （xpReward 是 protected，只能由实体自己写，所以借两个小口子）
        if (mob instanceof QixiaFoeEntity foe) {
            int base = foe.baseXpReward();
            foe.applyXpReward((int) Math.round(base * xpMul));
        }

        // 修为段位：妖物的血攻不跟段位走（QixiaNpcCultivation 里有 beast 分支挡着），
        // 借段位只为拿真气池与招式解锁
        QixiaNpcCultivation.setLevel(mob, stage);

        QixiaFoeVariant variant = mob instanceof QixiaFoeEntity foe
                ? foe.variant() : null;
        String base = variant == null ? mob.getName().getString() : variant.cn();
        mob.setCustomName(Component.literal(cn + "·" + base)
                .withStyle(style -> style.withColor(color)));
        mob.setCustomNameVisible(showsName());

        // v16.58：边框与光效跟着档位走（队伍染色描边 + 分层光环）
        QixiaFoeAura.dress(mob, this);
    }

    /** 一行摘要，给命令与自检看。 */
    public String describe() {
        return String.format("%s（血 ×%.2f　攻 ×%.2f　甲 +%.0f　速 ×%.2f　经验 ×%.2f　段位 %d）",
                cn, hpMul, atkMul, armorAdd, speedMul, xpMul, stage);
    }

    /** 聊天栏里用的颜色。 */
    public ChatFormatting chat() {
        return switch (this) {
            case WU_YI_SHI_CHU -> ChatFormatting.DARK_GRAY;
            case SHI_FEN_CHANG_JIAN -> ChatFormatting.GRAY;
            case BAI_LI_TIAO_YI -> ChatFormatting.GREEN;
            case QIAN_ZAI_NAN_FENG -> ChatFormatting.AQUA;
            case WAN_ZHONG_ZHU_MU -> ChatFormatting.LIGHT_PURPLE;
            case WANG_ZHE_WU_DI -> ChatFormatting.GOLD;
            case CHAO_FAN_RU_SHENG -> ChatFormatting.RED;
        };
    }
}