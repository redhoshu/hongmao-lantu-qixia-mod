package com.guoman.dimension.volumes.qixia;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * 六级酒缸（v16.30）：石、铜、铁、金、钻石、下界合金。
 *
 * <p>六口缸的形制一模一样，只换材质——这事在酒坊里本来就成立：坛子大小差不多，
 * 差别在"这口缸里放得住多久、放久了酒认不认它"。
 *
 * <p>三样东西随级往上：装得多、精酿得快、精酿之后多一味药。
 * 老陶缸留着当第 0 级，旧存档里的缸还是缸。
 */
public enum QixiaVatTier {

    CLAY("clay", "陶缸", 9000, 12000, 1, List.of(),
            new int[]{0x5A3620, 0x855536, 0x8F5F40}),
    STONE("stone", "石缸", 9000, 12000, 1, List.of(),
            new int[]{0x3C3C3E, 0x808082, 0xB0B0B2}),
    COPPER("copper", "铜缸", 12000, 9600, 2,
            List.of(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0)),
            new int[]{0x563020, 0xB86A40, 0xE29660}),
    IRON("iron", "铁缸", 15000, 7200, 3,
            List.of(new MobEffectInstance(MobEffects.REGENERATION, 400, 0)),
            new int[]{0x565A5E, 0xB0B4B8, 0xDEE2E6}),
    GOLD("gold", "金缸", 18000, 4800, 4,
            List.of(new MobEffectInstance(MobEffects.LUCK, 1200, 0),
                    new MobEffectInstance(MobEffects.SATURATION, 20, 0)),
            new int[]{0x78561A, 0xE0B030, 0xFAE078}),
    DIAMOND("diamond", "钻石缸", 21000, 3600, 5,
            List.of(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1)),
            new int[]{0x186060, 0x56C4BE, 0xB0F0E8}),
    NETHERITE("netherite", "下界合金缸", 24000, 1800, 6,
            List.of(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0),
                    new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 1)),
            new int[]{0x1A1618, 0x423A3C, 0x6E6260});

    private final String id;
    private final String cn;
    private final int capacityMb;
    private final int ageTicks;
    private final int grade;
    private final List<MobEffectInstance> extra;
    private final int[] palette;

    QixiaVatTier(String id, String cn, int capacityMb, int ageTicks, int grade,
                 List<MobEffectInstance> extra, int[] palette) {
        this.id = id;
        this.cn = cn;
        this.capacityMb = capacityMb;
        this.ageTicks = ageTicks;
        this.grade = grade;
        this.extra = extra;
        this.palette = palette;
    }

    public String id() {
        return id;
    }

    public String cn() {
        return cn;
    }

    /** 装多少 mB。 */
    public int capacityMb() {
        return capacityMb;
    }

    /** 放多久算精酿。 */
    public int ageTicks() {
        return ageTicks;
    }

    /** 精酿之后酒的级数；0 是新酒。 */
    public int grade() {
        return grade;
    }

    /** 精酿之后多给的那味药。 */
    public List<MobEffectInstance> extra() {
        return extra;
    }

    /** 贴图用的三段色：暗、中、亮。 */
    public int[] palette() {
        return palette;
    }

    /** 精酿酒的时长倍率：石 1.20 起，每级加 0.05。 */
    public static float agedMul(int grade) {
        return grade <= 0 ? 1.0F : 1.15F + 0.05F * grade;
    }

    public static QixiaVatTier byGrade(int grade) {
        for (QixiaVatTier tier : values()) {
            if (tier.grade == grade) {
                return tier;
            }
        }
        return STONE;
    }

    private static java.util.Map<Block, QixiaVatTier> BY_BLOCK = new java.util.HashMap<>();

    public static void bind(Block block, QixiaVatTier tier) {
        BY_BLOCK.put(block, tier);
    }

    /** 这块缸是哪一级；不认识的算陶缸。 */
    public static QixiaVatTier of(Block block) {
        QixiaVatTier tier = BY_BLOCK.get(block);
        return tier == null ? CLAY : tier;
    }

    /** 六级缸（不含老陶缸）。 */
    public static List<QixiaVatTier> six() {
        return List.of(STONE, COPPER, IRON, GOLD, DIAMOND, NETHERITE);
    }
}
