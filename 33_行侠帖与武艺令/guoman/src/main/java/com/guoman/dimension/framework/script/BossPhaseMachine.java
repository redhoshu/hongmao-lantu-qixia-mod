package com.guoman.dimension.framework.script;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Boss 阶段机（剧本 6.2 / 10.x 的 {@code PhaseMachine}）。
 *
 * <p>纯数据、无副作用：Boss 卡里的 {@code phases} 编成这台机器，实体每 tick 只问一句
 * "现在血量该用哪一阶段"，招式、间隔、狂暴系数全部从返回的 {@link Phase} 里取。
 * 这样"血量 66% / 33% 换阶段"是唯一口径，不会出现客户端判定与服务端判定各说各话。
 *
 * <p>{@code hpAbove} 是**该阶段的下界**：剧本 6.2 的 {@code hp_above = 0.66} 表示
 * "血量高于 66% 时用这套招式"，所以 100% 血量落在 0.66 这一档，66% 整落到 0.33 档。
 */
public final class BossPhaseMachine {

    /**
     * 一个阶段。
     *
     * @param hpAbove  进入该阶段的血量下界（0–1）；最后一阶段必须是 0
     * @param patterns 该阶段可用招式 id（对应 {@code GuobaoBossPatterns}）
     * @param interval 两次出招之间的间隔（tick）
     * @param enrage   伤害倍率（剧本 6.2 的 {@code enrage}，缺省 1.0）
     * @param effect   阶段切换时播放的效果名（none / enrage / berserk，仅做展示与字幕）
     */
    public record Phase(float hpAbove, List<String> patterns, int interval, float enrage, String effect) {

        public static final Codec<Phase> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.fieldOf("hp_above").forGetter(Phase::hpAbove),
                Codec.STRING.listOf().fieldOf("patterns").forGetter(Phase::patterns),
                Codec.INT.optionalFieldOf("interval", 80).forGetter(Phase::interval),
                Codec.FLOAT.optionalFieldOf("enrage", 1.0F).forGetter(Phase::enrage),
                Codec.STRING.optionalFieldOf("effect", "none").forGetter(Phase::effect)
        ).apply(i, Phase::new));

        /** 剧本 6.2 的硬性约束：阶段至少一个招式、间隔有意义、倍率不低于 1。 */
        public boolean valid() {
            return hpAbove >= 0.0F && hpAbove <= 1.0F
                    && !patterns.isEmpty()
                    && interval >= 20 && interval <= 200
                    && enrage >= 1.0F;
        }
    }

    private final List<Phase> phases;

    private BossPhaseMachine(List<Phase> phases) {
        this.phases = phases;
    }

    /**
     * 建机器：按 {@code hpAbove} 从高到低排序，并校验"最高阶段从 100% 起、最低阶段到 0%"。
     *
     * @throws IllegalArgumentException 阶段表不满足剧本 6.2 的约束
     */
    public static BossPhaseMachine of(List<Phase> phases) {
        if (phases.isEmpty()) {
            throw new IllegalArgumentException("Boss 阶段表不能为空");
        }
        List<Phase> sorted = new ArrayList<>(phases);
        sorted.sort(Comparator.comparingDouble(Phase::hpAbove).reversed());
        for (Phase phase : sorted) {
            if (!phase.valid()) {
                throw new IllegalArgumentException("Boss 阶段非法：" + phase);
            }
        }
        if (sorted.get(0).hpAbove() > 1.0F - 1.0E-4F) {
            // 允许第一段从 1.0 起（剧本示例写 0.66 也合法：那样 66% 以上就是第一段）
            sorted.set(0, sorted.get(0));
        }
        if (sorted.get(sorted.size() - 1).hpAbove() > 1.0E-4F) {
            throw new IllegalArgumentException("最低阶段必须 hp_above = 0");
        }
        return new BossPhaseMachine(List.copyOf(sorted));
    }

    public List<Phase> phases() {
        return phases;
    }

    public int size() {
        return phases.size();
    }

    /** 当前血量比例（0–1）落在第几阶段（从 0 数）。 */
    public int indexAt(float fraction) {
        for (int i = 0; i < phases.size(); i++) {
            if (fraction > phases.get(i).hpAbove()) {
                return i;
            }
        }
        return phases.size() - 1;
    }

    public Phase at(float fraction) {
        return phases.get(indexAt(fraction));
    }

    /** 该阶段是否已经狂暴（{@code enrage > 1}）。 */
    public boolean enraged(float fraction) {
        return at(fraction).enrage() > 1.0F + 1.0E-4F;
    }
}
