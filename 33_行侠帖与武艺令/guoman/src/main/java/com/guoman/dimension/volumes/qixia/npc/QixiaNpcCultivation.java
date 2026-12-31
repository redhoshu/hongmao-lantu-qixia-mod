package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * NPC 的修为：真气池 + 段位。
 *
 * <p>这套东西只为"本卷自己的人"服务——七侠、配角、女仆。妖物与教主不走这里：
 * 那两类的数值是血条与阶段机在管，再叠一层成长会把 Boss 血线打乱。
 *
 * <p>真气不是玩家那套 {@code QixiaPlayerData}。NPC 不带玩家数据，也不能碰存档里的那张表，
 * 所以这里把三个数（真气、段位、经验）塞进实体自己的 {@code persistentData}：
 * 死亡掉落、区块卸载、退出重进都跟着实体走，不需要额外的 attachment 注册。
 *
 * <p>段位只加三样：血、攻、真气上限。不加移速——飞起来之后移速是单独给的，
 * 两处一起加会让高段位 NPC 快得像抽帧。
 */
public final class QixiaNpcCultivation {

    public static final int MAX_LEVEL = 9;

    private static final String KEY_QI = "guoman:npc_qi";
    private static final String KEY_LV = "guoman:npc_lv";
    private static final String KEY_EXP = "guoman:npc_exp";
    private static final String KEY_APPLIED = "guoman:npc_lv_applied";

    private static final ResourceLocation HP_ID =
            ResourceLocation.fromNamespaceAndPath("guoman", "npc_growth_hp");
    private static final ResourceLocation ATK_ID =
            ResourceLocation.fromNamespaceAndPath("guoman", "npc_growth_atk");

    private QixiaNpcCultivation() {
    }

    public static int level(Mob mob) {
        int lv = mob.getPersistentData().getInt(KEY_LV);
        return lv <= 0 ? 1 : Math.min(MAX_LEVEL, lv);
    }

    public static int exp(Mob mob) {
        return Math.max(0, mob.getPersistentData().getInt(KEY_EXP));
    }

    /**
     * 直接把段位按到某个数（离间令的调参面板走这里，正常成长仍走 {@link #gainExp}）。
     *
     * <p>写完之后立刻 {@link #apply}：段位只是记在实体身上的一个整数，属性和真气上限
     * 都由 apply 往里灌，只改数字不 apply 的话，面板上写着 7 段、打起来还是 1 段。
     * 真气按新上限重新夹一遍，免得降段之后顶着一个超出上限的旧值。
     */
    public static void setLevel(Mob mob, int lv) {
        if (mob == null || mob.level().isClientSide) {
            return;
        }
        int clamped = Math.max(1, Math.min(MAX_LEVEL, lv));
        mob.getPersistentData().putInt(KEY_LV, clamped);
        mob.getPersistentData().putInt(KEY_APPLIED, -1);
        apply(mob);
    }

    public static int expToNext(Mob mob) {
        return 40 + 30 * level(mob);
    }

    /** 真气上限：一段 30，往上每段 8。 */
    public static double maxQi(Mob mob) {
        return 30.0 + 8.0 * (level(mob) - 1);
    }

    public static double qi(Mob mob) {
        CompoundTag tag = mob.getPersistentData();
        if (!tag.contains(KEY_QI)) {
            return maxQi(mob);
        }
        return Math.max(0.0, Math.min(maxQi(mob), tag.getDouble(KEY_QI)));
    }

    public static void setQi(Mob mob, double value) {
        mob.getPersistentData().putDouble(KEY_QI, Math.max(0.0, Math.min(maxQi(mob), value)));
    }

    public static boolean spend(Mob mob, double cost) {
        double have = qi(mob);
        if (have < cost) {
            return false;
        }
        setQi(mob, have - cost);
        return true;
    }

    /** 每 tick 调一次；二十 tick 回一点真气，飞着的时候回得慢一半。 */
    public static void tickRegen(Mob mob, boolean flying) {
        boolean fatigued = mob.getPersistentData().getBoolean("guoman:tactic_fatigued");
        int interval = fatigued ? (flying ? 20 : 10) : (flying ? 40 : 20);
        if (mob.tickCount % interval != 0) {
            return;
        }
        setQi(mob, qi(mob) + (fatigued ? 2.0 : 1.0));
    }

    /** 记经验，够数就升一段。返回 true 表示这一下升级了。 */
    public static boolean gainExp(Mob mob, int amount) {
        if (amount <= 0 || mob.level().isClientSide) {
            return false;
        }
        CompoundTag tag = mob.getPersistentData();
        int lv = level(mob);
        if (lv >= MAX_LEVEL) {
            return false;
        }
        int next = exp(mob) + amount;
        if (next < expToNext(mob)) {
            tag.putInt(KEY_EXP, next);
            return false;
        }
        tag.putInt(KEY_EXP, next - expToNext(mob));
        tag.putInt(KEY_LV, lv + 1);
        apply(mob);
        levelUpFx(mob);
        return true;
    }

    /**
     * 把段位换成属性修正。
     *
     * <p>用 transient modifier 而不是改 base value：基础值是共享的 {@code AttributeSupplier}，
     * 改一个就等于改所有同类；transient 挂在实体自己身上，死了、换了都跟着实体走。
     */
    public static void apply(Mob mob) {
        int lv = level(mob);
        mob.getPersistentData().putInt(KEY_APPLIED, lv);
        // v16.45：妖物（喽啰、影卫、猪无戒、牛旋风、黑小虎、巨蟒、七彩蜘蛛）只借段位来解锁招式与真气，
        // 血攻一律按 QixiaFoeVariant 那张血条表走——成长再叠上去，本来是调好的仗会直接崩。
        boolean beast = mob instanceof com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
        AttributeInstance hp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (!beast && hp != null) {
            hp.removeModifier(HP_ID);
            if (lv > 1) {
                hp.addOrUpdateTransientModifier(new AttributeModifier(
                        HP_ID, 0.12 * (lv - 1), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
        AttributeInstance atk = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (!beast && atk != null) {
            atk.removeModifier(ATK_ID);
            if (lv > 1) {
                atk.addOrUpdateTransientModifier(new AttributeModifier(
                        ATK_ID, 0.12 * (lv - 1), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
        setQi(mob, qi(mob));
    }

    /** 首次 tick 或存档搬过来时把属性补上（不是每 tick 都加，看标记）。 */
    public static void ensureApplied(Mob mob) {
        if (mob.getPersistentData().getInt(KEY_APPLIED) != level(mob)) {
            apply(mob);
        }
    }

    private static void levelUpFx(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        QixiaFx.ring(level, mob.position(), 2.2, 24, 0xFFE8C96A, mob.getY()+0.08, 1.4F);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.9F, 1.35F);
    }

    /** 一行摘要，给命令看。 */
    public static String describe(Mob mob) {
        return String.format("%s　%d 段　真气 %.0f/%.0f　经验 %d/%d",
                mob.getName().getString(), level(mob), qi(mob), maxQi(mob),
                exp(mob), expToNext(mob));
    }
}
