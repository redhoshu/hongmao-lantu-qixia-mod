package com.guoman.dimension.volumes.qixia.cast;

import net.minecraft.world.entity.MobCategory;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * 配角名录（v18 储备）：一张表定住"谁、什么体型、什么脾气、几点上岗"。
 *
 * <p>这一层的写法是从车万女仆（TouhouLittleMaid）借的：TLM 的女仆只有一个实体类，
 * 长相、作息、职业全是从数据里查出来的；本卷已有的 {@code QixiaFoeVariant} 也是同一路子。
 * 区别在于配角要的不是"五个数值"，而是<b>一套作息</b>——白天站岗、夜里行刺、白日劳作，
 * 所以才有了 {@link Duty} 这一维。
 *
 * <p>{@code rig()} 返回的是<b>计划中的</b>骨骼名，不是"已存在"的骨骼名：
 * 美术没到位时客户端 {@code RigProfiles.of()} 会拿到 null，自动退回方块兽形；
 * 哪一天 {@code assets/guoman/rig/ma_sanniang.json} 落地，渲染器自己就切过去了，本表一个字都不用改。
 */
public enum QixiaCastRole {

    // 马三娘：替身入七侠的刺客。白天是"温顺的莎丽"，夜里才动刀——夜班是她的性格，不是排班
    MA_SANNIANG("ma_sanniang", "马三娘", Duty.NIGHT, true, MobCategory.MONSTER,
            0.80F, 1.70F, 120.0F, 8.0F, 4.0F, 0.31F, 0.9F, 10, "qixia_jinbianxi_kezhan"),

    // 大奔干娘：民间配角，不打人。白天在奔雷谷门口转，天黑回屋
    DA_BEN_GANNIAN("da_ben_ganniang", "大奔干娘", Duty.DAY, false, MobCategory.CREATURE,
            0.90F, 1.90F, 40.0F, 1.0F, 0.0F, 0.28F, 1.0F, 8, "qixia_kuailelin"),

    // 魔教小兵：群演。全天值守，谁进血坛范围就打谁
    MO_JIAO_XIAOBING("mo_jiao_xiaobing", "魔教小兵", Duty.ALL_DAY, true, MobCategory.MONSTER,
            0.62F, 1.85F, 24.0F, 4.0F, 2.0F, 0.30F, 0.85F, 9, "qixia_yuchan_palace"),

    // 黑虎崖亲兵：黑小虎的贴身编制，比小兵硬一档，只守崖口不出圈
    HEIHU_GUARD("heihu_guard", "黑虎崖亲兵", Duty.ALL_DAY, true, MobCategory.MONSTER,
            0.66F, 2.00F, 44.0F, 6.0F, 6.0F, 0.31F, 0.9F, 7, "qixia_heihu_ya"),

    // 紫兔侍女：玉蟾宫里的服侍女官，不打人，白天在殿前走动。
    // v19 起用的是车万女仆包里那套 zi_tu_shi_nv 骨骼（idle/walk/salute/craft/carry 十二段动画）
    // v19.1：体型从 0.58×1.72 抬到 0.66×2.15。原来 1.72 是"连兔耳"的总高，
    // 身体只占 0..35/47.6，站小兵旁边矮一截；抬到 2.15 后身体约 1.55，接近正常人高。
    ZI_TU_SHINV("zi_tu_shinv", "紫兔侍女", Duty.DAY, false, MobCategory.CREATURE,
            0.66F, 2.15F, 30.0F, 1.0F, 0.0F, 0.30F, 0.85F, 6, "qixia_yuchan_palace");

    /** 作息档：决定 brain 里 WORK / IDLE / REST 怎么切。 */
    public enum Duty {
        /** 白班：0–12000 干活，12000–16000 闲逛，16000 以后睡。 */
        DAY,
        /** 夜班：0–8000 睡，8000–12000 闲逛，12000 以后干活。 */
        NIGHT,
        /** 全天：没有歇息，永远在班。 */
        ALL_DAY
    }

    private final String id;
    private final String cn;
    private final Duty duty;
    private final boolean hostile;
    private final MobCategory category;
    private final float width;
    private final float height;
    private final float health;
    private final float damage;
    private final float armor;
    private final float speed;
    private final float beastScale;
    private final int postRadius;
    private final String scene;

    QixiaCastRole(String id, String cn, Duty duty, boolean hostile, MobCategory category,
                  float width, float height, float health, float damage, float armor, float speed,
                  float beastScale, int postRadius, String scene) {
        this.id = id;
        this.cn = cn;
        this.duty = duty;
        this.hostile = hostile;
        this.category = category;
        this.width = width;
        this.height = height;
        this.health = health;
        this.damage = damage;
        this.armor = armor;
        this.speed = speed;
        this.beastScale = beastScale;
        this.postRadius = postRadius;
        this.scene = scene;
    }

    public String id() {
        return id;
    }

    public String cn() {
        return cn;
    }

    public Duty duty() {
        return duty;
    }

    /** 会不会主动打人。不打人的配角只在自己挨打时还手。 */
    public boolean hostile() {
        return hostile;
    }

    public MobCategory category() {
        return category;
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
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

    /** 方块兽形（rig 缺位时的兜底）整体缩放。 */
    public float beastScale() {
        return beastScale;
    }

    /** 值守圈半径：出了这个圈就往回走，圈内随机踱步。 */
    public int postRadius() {
        return postRadius;
    }

    /** 原著常驻地（场景 id），只用于日志与摆位，不参与刷怪。 */
    public String scene() {
        return scene;
    }

    /**
     * 计划中的骨骼名（对应 {@code assets/guoman/rig/<rig>.json}）。
     *
     * <p>现在四张都还没出，文件不存在时客户端自动退回方块兽形——
     * 名字先占好，是为了让"美术到位"这件事不需要改代码。
     */
    @Nullable
    public String rig() {
        return switch (this) {
            case MA_SANNIANG -> "ma_sanniang";
            case DA_BEN_GANNIAN -> "da_ben_ganniang";
            case MO_JIAO_XIAOBING -> "mo_jiao_xiaobing";
            case HEIHU_GUARD -> "heihu_guard";
            case ZI_TU_SHINV -> "zi_tu_shi_nv";
        };
    }

    /** 兜底贴图名（{@code textures/entity/qixia/<name>.png}）。 */
    public String texture() {
        return "qixia_cast_" + id;
    }

    @Nullable
    public static QixiaCastRole byId(String raw) {
        String norm = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        for (QixiaCastRole role : values()) {
            if (role.id.equals(norm) || role.cn.equals(raw)) {
                return role;
            }
        }
        return null;
    }
}