package com.guoman.dimension.volumes.qixia.maid;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** 七侠同行的四套车万女仆模型。修改外观后运行 node src/tools/build_tlm_skins.mjs。 */
public enum QixiaMaidModels {

    ZI_TU_SHINV("zi_tu_shi_nv", "紫兔侍女", 0.66F, 2.15F),
    MO_JIAO_XIAOBING("mo_jiao_xiaobing", "魔教小兵", 0.62F, 1.85F),
    DA_BEN_GANNIAN("da_ben_ganniang", "大奔干娘", 0.90F, 1.90F),
    MA_SANNIANG("ma_sanniang", "马三娘", 0.80F, 1.70F);

    private final String rig;
    private final String cn;
    private final float width;
    private final float height;

    QixiaMaidModels(String rig, String cn, float width, float height) {
        this.rig = rig;
        this.cn = cn;
        this.width = width;
        this.height = height;
    }

    /** 骨骼名，对应 {@code assets/guoman/rig/<rig>.json}。 */
    public String rig() {
        return rig;
    }

    public String cn() {
        return cn;
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    /** 骨骼缺位时的兜底贴图（{@code textures/entity/qixia/<name>.png}）。 */
    public String beastTexture() {
        return rig;
    }

    public static int count() {
        return values().length;
    }

    /** 索引归一：存档被人手改坏、跨版本删过形态，都不会抛越界。 */
    public static QixiaMaidModels byIndex(int index) {
        QixiaMaidModels[] all = values();
        int i = Math.floorMod(index, all.length);
        return all[i];
    }

    /** 下一个形态，用来做"换一身皮"。 */
    public QixiaMaidModels next() {
        return byIndex(ordinal() + 1);
    }

    public int index() {
        return ordinal();
    }

    @Nullable
    public static QixiaMaidModels byRig(String raw) {
        String norm = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        for (QixiaMaidModels model : values()) {
            if (model.rig.equals(norm) || model.cn.equals(raw)) {
                return model;
            }
        }
        return null;
    }
}
