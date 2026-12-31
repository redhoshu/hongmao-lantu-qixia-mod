package com.guoman.dimension.volumes.qixia.combat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.guoman.dimension.GuomanMod;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 七侠招式谱（数据驱动层）。
 *
 * <p>数据来自 {@code /data/guoman/qixia/arts.json}，共 91 条：七剑剑法、合璧、魔教武功与五套阵法。
 * 这里只做「查表 + 归类」，不写任何结算逻辑——结算在 {@link QixiaArtCast}。
 *
 * <p>为什么不全塞进 {@code QixiaArts.Art} 枚举：那套是「一人一门本命大招」，
 * 只有一个 {@code qiCost/cooldown/damage} 三元组；而原著里同一把剑有十几式，
 * 数值与形态都不同，硬塞枚举会把那七门大招的表结构污染掉。
 */
public final class QixiaArtBook {

    /**
     * 一条招式。字段名与 arts.json 一一对应。
     *
     * <p>{@code weapon} 是 v16.41 起的兵器口径（{@code sword:hongmao} / {@code bare} / {@code axe} …），
     * 明写比按门派名猜更准；老数据没写就回退到 {@link QixiaArms#of(QixiaArms.ArtSpec)} 的推导。
     */
    public record ArtDef(String id, String name, String school, String owner, String element,
                         String category, String cast, int qi, int cd, float dmg, int tier,
                         String desc, String extra, String weapon) {

        /** 兵器要求。 */
        public QixiaArms.Req arms() {
            return QixiaArms.of(new QixiaArms.ArtSpec(weapon, school, category, owner));
        }

        /** 冷却秒数，给提示文案用。 */
        public float cdSeconds() {
            return cd / 20.0F;
        }

        /** 是不是被动/成长类（不能直接施放）。 */
        public boolean passive() {
            return category.startsWith("PASSIVE") || category.equals("SCALING_PASSIVE");
        }
    }

    private static final String RESOURCE = "/data/guoman/qixia/arts.json";
    private static final Map<String, ArtDef> BY_ID = new LinkedHashMap<>();
    private static boolean loaded;

    private QixiaArtBook() {
    }

    /** 首次访问时读一次 jar 内资源；缺失只记日志，不抛（缺数据不该让游戏起不来）。 */
    public static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        try (InputStream in = QixiaArtBook.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                GuomanMod.LOGGER.warn("[七侠] 招式谱缺失：{}（招式仍可放，只是查不到名目）", RESOURCE);
                return;
            }
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();
            JsonArray skills = root.getAsJsonArray("skills");
            if (skills == null) {
                return;
            }
            for (JsonElement element : skills) {
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject o = element.getAsJsonObject();
                ArtDef def = new ArtDef(
                        str(o, "id", ""),
                        str(o, "name", "无名"),
                        str(o, "school", ""),
                        str(o, "owner", ""),
                        str(o, "element", ""),
                        str(o, "category", "ARC"),
                        str(o, "cast", "instant"),
                        num(o, "qi", 10),
                        num(o, "cd", 200),
                        (float) dbl(o, "dmg", 1.0),
                        num(o, "tier", 1),
                        str(o, "desc", ""),
                        str(o, "extra", ""),
                        str(o, "weapon", ""));
                if (!def.id().isEmpty()) {
                    BY_ID.put(def.id(), def);
                }
            }
            GuomanMod.LOGGER.info("[七侠] 招式谱载入 {} 条", BY_ID.size());
            GuomanMod.LOGGER.info("[七侠] 兵器口径：{}", QixiaArms.audit(
                    BY_ID.values().stream().map(ArtDef::arms).toList()));
        } catch (Exception e) {
            GuomanMod.LOGGER.warn("[七侠] 招式谱解析失败：{}", e.toString());
        }
    }

    private static String str(JsonObject o, String key, String fallback) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? fallback : e.getAsString();
    }

    private static int num(JsonObject o, String key, int fallback) {
        JsonElement e = o.get(key);
        try {
            return e == null || e.isJsonNull() ? fallback : e.getAsInt();
        } catch (Exception ex) {
            return fallback;
        }
    }

    /** dmg 是小数（1.0 / 2.4 / 0.6），必须按 double 读，用 getAsInt 会被截成 0 或 1。 */
    private static double dbl(JsonObject o, String key, double fallback) {
        JsonElement e = o.get(key);
        try {
            return e == null || e.isJsonNull() ? fallback : e.getAsDouble();
        } catch (Exception ex) {
            return fallback;
        }
    }

    public static ArtDef get(String id) {
        ensureLoaded();
        return BY_ID.get(id);
    }

    public static boolean has(String id) {
        ensureLoaded();
        return BY_ID.containsKey(id);
    }

    public static Collection<ArtDef> all() {
        ensureLoaded();
        return BY_ID.values();
    }

    public static List<String> ids() {
        ensureLoaded();
        return new ArrayList<>(BY_ID.keySet());
    }

    /** 按剑主过滤：虹猫 / 蓝兔 / …… / 七侠（合璧）/ 魔教。 */
    public static List<ArtDef> byOwner(String owner) {
        ensureLoaded();
        List<ArtDef> out = new ArrayList<>();
        for (ArtDef def : BY_ID.values()) {
            if (def.owner().contains(owner)) {
                out.add(def);
            }
        }
        return out;
    }

    /**
     * 招式属性色。七剑按「红蓝紫绿橙青黄」定色，魔功统一走暗红，
     * 这样即使数据里没写 hex，粒子也不会全白。
     */
    public static int colorOf(ArtDef def) {
        String e = def.element();
        String owner = def.owner();
        if (e.contains("雪") || e.contains("冰")) {
            return 0x4FB8E8;
        }
        if (e.contains("云")) {
            return 0x8C5BD6;
        }
        if (e.contains("雨")) {
            return 0x3FA34D;
        }
        if (e.contains("雷")) {
            return 0xF08A24;
        }
        if (e.contains("电")) {
            return 0x2FA9A0;
        }
        if (e.contains("风")) {
            return 0xE8C63A;
        }
        if (e.contains("魔") || owner.contains("黑心") || owner.contains("猪无戒")
                || owner.contains("牛旋风") || owner.contains("马三娘")) {
            return 0x8B1A1A;
        }
        return 0xE8322A;
    }
}