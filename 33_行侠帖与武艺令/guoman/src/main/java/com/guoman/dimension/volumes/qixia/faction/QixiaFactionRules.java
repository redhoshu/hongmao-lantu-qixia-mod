package com.guoman.dimension.volumes.qixia.faction;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 阵营规则表（v13.0）。
 *
 * <p>v12.x 的阵营是三行 if：七侠打魔教、魔教打七侠、别人不打。够用，但改不动——
 * 想让"山贼"也恨七侠、想让魔教顺手打村民，都得回来改 Java 再编译。
 * 这里把它拆成《进阶仇恨》那类模组的做法：<b>一张成员表 + 一张关系表</b>，
 * 内置一份默认值保证开箱即用，数据包 {@code data/<ns>/qixia_factions/*.json} 可以在上面盖被子。
 *
 * <p>三条设计取舍：
 * <ul>
 *   <li><b>成员按实体类型与实体类型标签认人</b>，不按 Java 类——数据包作者看得懂
 *       {@code guoman:qixia_zhu_wujie}，看不懂 {@code QixiaFoeEntity}。</li>
 *   <li><b>关系只有三种</b>：敌对 / 友好 / 中立。同阵营默认友好，未列出的组合默认中立，
 *       所以"加一个新阵营"不会意外把全场变成敌人。</li>
 *   <li><b>坐镇的黑心虎不属于任何阵营</b>：他人在血月台，但没下场，谁也别去打他。</li>
 * </ul>
 */
public final class QixiaFactionRules extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {

    public static final String DIRECTORY = "qixia_factions";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** 关系三档。 */
    public enum Relation {
        HOSTILE("敌对"),
        FRIENDLY("友好"),
        NEUTRAL("中立");

        private final String cn;

        Relation(String cn) {
            this.cn = cn;
        }

        public String cn() {
            return cn;
        }

        public static Relation byName(String raw) {
            String norm = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
            return switch (norm) {
                case "hostile", "enemy", "敌对" -> HOSTILE;
                case "friendly", "ally", "友好" -> FRIENDLY;
                default -> NEUTRAL;
            };
        }
    }

    /** 一个阵营：id、中文名、颜色，以及成员（实体类型 id 或 {@code #标签}）。 */
    public record Faction(String id, String cn, String color,
                          Set<String> members, Set<String> tags) {
    }

    private static final Map<String, Faction> FACTIONS = new LinkedHashMap<>();
    private static final Map<String, Map<String, Relation>> RELATIONS = new LinkedHashMap<>();
    /** 实体类型 id → 阵营 id 的快查表；标签匹配再单独过一遍。 */
    private static final Map<String, String> BY_TYPE = new HashMap<>();
    private static final Map<String, String> BY_TAG = new LinkedHashMap<>();
    /** 数据包盖的那层被子；{@code /reload} 时整层换掉。 */
    private static final Map<String, Faction> OVERLAY = new LinkedHashMap<>();
    private static int dataVersion;

    static {
        reset();
    }

    public QixiaFactionRules() {
    }

    // ------------------------------------------------------------------ 内置默认

    /** 回到出厂设置：七侠、魔教、灵兽三家，只有七侠与魔教互敌。 */
    public static void reset() {
        FACTIONS.clear();
        RELATIONS.clear();
        OVERLAY.clear();

        faction("hero", "七侠", "#E8B44A",
                List.of("guoman:qixia_hero_hongmao", "guoman:qixia_hero_lantu", "guoman:qixia_hero_shali",
                        "guoman:qixia_hero_daben", "guoman:qixia_hero_tiaotiao", "guoman:qixia_hero_doudou",
                        "guoman:qixia_hero_dada", "guoman:qixia_elder", "guoman:qixia_zheng_pai_bing",
                        "guoman:qixia_cast_da_ben_ganniang", "guoman:qixia_cast_zi_tu_shinv"),
                List.of());
        faction("cult", "魔教", "#8E2A3C",
                List.of("guoman:qixia_lou_luo", "guoman:qixia_ying_wei", "guoman:qixia_zhu_wujie",
                        "guoman:qixia_niu_xuanfeng", "guoman:qixia_hei_xiaohu", "guoman:qixia_heart_tiger",
                        "guoman:qixia_cast_ma_sanniang", "guoman:qixia_cast_heihu_guard",
                        "guoman:qixia_cast_mo_jiao_xiaobing", "guoman:qixia_mo_jiao_jin", "guoman:qixia_mo_jiao_nv",
                        "guoman:qixia_mo_jiao_mu", "guoman:qixia_mo_jiao_shui", "guoman:qixia_mo_jiao_huo",
                        "guoman:qixia_mo_jiao_tu", "guoman:qixia_gong_shou", "guoman:qixia_lei_shou",
                        "guoman:qixia_yi_shi", "guoman:qixia_chi_hou"), List.of());
        faction("wild", "山野凶兽", "#C98144",
                List.of("guoman:qixia_ju_mang", "guoman:qixia_qi_cai_zhu"), List.of());
        relate("wild", "hero", Relation.HOSTILE);
        relate("wild", "cult", Relation.HOSTILE);
        relate("beast", "hero", Relation.FRIENDLY);
        relate("beast", "cult", Relation.HOSTILE);
        faction("beast", "灵兽", "#7FB7C9",
                List.of("guoman:qixia_qilin"), List.of());

        relate("hero", "cult", Relation.HOSTILE);
        rebuildIndex();
    }

    private static void faction(String id, String cn, String color, List<String> members, List<String> tags) {
        Set<String> m = new LinkedHashSet<>(members);
        Set<String> t = new LinkedHashSet<>(tags);
        FACTIONS.put(id, new Faction(id, cn, color, m, t));
    }

    private static void relate(String a, String b, Relation relation) {
        RELATIONS.computeIfAbsent(a, k -> new LinkedHashMap<>()).put(b, relation);
        RELATIONS.computeIfAbsent(b, k -> new LinkedHashMap<>()).put(a, relation);
    }

    private static void rebuildIndex() {
        BY_TYPE.clear();
        BY_TAG.clear();
        for (Faction faction : FACTIONS.values()) {
            for (String member : faction.members()) {
                if (member == null || member.isBlank()) {
                    continue;
                }
                if (member.startsWith("#")) {
                    BY_TAG.put(member.substring(1).trim(), faction.id());
                } else {
                    String previous = BY_TYPE.put(member.trim().toLowerCase(Locale.ROOT), faction.id());
                    if (previous != null && !previous.equals(faction.id())) {
                        GuomanMod.LOGGER.warn("[七侠] 实体 {} 同时属于 {} 与 {}，以 {} 为准",
                                member, previous, faction.id(), faction.id());
                    }
                }
            }
        }
        dataVersion++;
    }

    // ------------------------------------------------------------------ 查询

    /** 这只活物属于哪一家；null = 无阵营（旁观、坐镇中的教主、没登记的生物）。 */
    public static String factionOf(Entity entity) {
        if (entity == null) {
            return null;
        }
        // 坐镇态只是不主动索敌，仍然属于魔教。玩家直接攻击时由受击事件
        // 唤醒战斗态，这样黑心虎不会因为站在血月台上而获得永久保护。
        if (entity instanceof HeartTigerEntity) {
            return "cult";
        }
        // 玩家：投了恶贼帮的算魔教，其余照旧"无阵营"（挑战者，谁也不主动打他）
        if (entity instanceof net.minecraft.world.entity.player.Player player
                && com.guoman.dimension.volumes.qixia.QixiaPlayerData.FACTION_CULT.equals(
                player.getPersistentData().getString(com.guoman.dimension.volumes.qixia.QixiaPlayerData.FACTION))) {
            return "cult";
        }
        if (entity instanceof net.minecraft.server.level.ServerPlayer p &&
                com.guoman.dimension.volumes.qixia.QixiaPlayerData.hasIdentity(p)) return "hero";
        if (entity instanceof com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid m && m.isTame()
                && m.getPersistentData().getBoolean("guoman:qixia_ally")) {
            if (m.getOwner() instanceof net.minecraft.server.level.ServerPlayer owner)
                m.getPersistentData().putBoolean("qixia:master_cult", "cult".equals(factionOf(owner)));
            return m.getPersistentData().getBoolean("qixia:master_cult") ? "cult" : "hero";
        }
        ResourceLocation typeId = EntityType.getKey(entity.getType());
        String byId = BY_TYPE.get(typeId.toString().toLowerCase(Locale.ROOT));
        if (byId != null) {
            return byId;
        }
        if (!BY_TAG.isEmpty()) {
            for (Map.Entry<String, String> entry : BY_TAG.entrySet()) {
                ResourceLocation tagId = ResourceLocation.tryParse(entry.getKey());
                if (tagId == null) {
                    continue;
                }
                TagKey<EntityType<?>> key = TagKey.create(Registries.ENTITY_TYPE, tagId);
                if (entity.getType().builtInRegistryHolder().is(key)) {
                    return entry.getValue();
                }
            }
        }
        return null;
    }

    public static Faction faction(String id) {
        return id == null ? null : FACTIONS.get(id);
    }

    public static Map<String, Faction> factions() {
        return Collections.unmodifiableMap(FACTIONS);
    }

    /** 两家之间的关系；同阵营友好、未登记中立。 */
    public static Relation relation(String a, String b) {
        if (a == null || b == null) {
            return Relation.NEUTRAL;
        }
        if (a.equals(b)) {
            return Relation.FRIENDLY;
        }
        Map<String, Relation> row = RELATIONS.get(a);
        Relation relation = row == null ? null : row.get(b);
        return relation == null ? Relation.NEUTRAL : relation;
    }

    public static Relation relation(Entity a, Entity b) {
        if(a!=null && b!=null && a.level()==b.level() && !a.level().isClientSide &&
            ((a instanceof com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity h && h.rival(b))
            || (b instanceof com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity k && k.rival(a))
            || com.guoman.dimension.volumes.qixia.incite.QixiaInciteRuntime.opposed(a,b)))
            return Relation.HOSTILE;
        return relation(factionOf(a), factionOf(b));
    }

    /** 该不该动手：只有"敌对"才打；中立不主动、也不挨打。 */
    public static boolean hostile(Entity a, Entity b) {
        return relation(a, b) == Relation.HOSTILE;
    }

    public static boolean friendly(Entity a, Entity b) {
        return relation(a, b) == Relation.FRIENDLY;
    }

    /** 调试/自检用：一家一行。 */
    public static List<String> describe() {
        List<String> lines = new ArrayList<>();
        for (Faction faction : FACTIONS.values()) {
            List<String> enemies = new ArrayList<>();
            for (Map.Entry<String, Relation> entry : RELATIONS.getOrDefault(faction.id(), Map.of()).entrySet()) {
                if (entry.getValue() == Relation.HOSTILE) {
                    Faction other = FACTIONS.get(entry.getKey());
                    enemies.add(other == null ? entry.getKey() : other.cn());
                }
            }
            lines.add(faction.cn() + "(" + faction.id() + ") 成员 " + faction.members().size()
                    + " · 敌对 " + (enemies.isEmpty() ? "无" : String.join("、", enemies)));
        }
        return lines;
    }

    /** 规则表的版本号；改一次加一，自检里拿来确认数据包真的生效了。 */
    public static int version() {
        return dataVersion;
    }

    // ------------------------------------------------------------------ 数据包覆盖

    @Override
    protected Map<ResourceLocation, JsonElement> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonElement> out = new HashMap<>();
        manager.listResources(DIRECTORY, path -> path.getPath().endsWith(".json")).forEach((id, resource) -> {
            try (BufferedReader reader = resource.openAsReader()) {
                out.put(id, JsonParser.parseReader(reader));
            } catch (Exception error) {
                GuomanMod.LOGGER.error("[七侠] 阵营表 {} 读不出来：{}", id, error.getMessage());
            }
        });
        return out;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        reset();
        int relations = 0;
        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            try {
                JsonObject root = entry.getValue().getAsJsonObject();
                if (root.has("factions")) {
                    JsonArray array = root.getAsJsonArray("factions");
                    for (JsonElement element : array) {
                        merge(element.getAsJsonObject());
                    }
                }
                if (root.has("relations")) {
                    JsonArray array = root.getAsJsonArray("relations");
                    for (JsonElement element : array) {
                        JsonObject row = element.getAsJsonObject();
                        String a = string(row, "a");
                        String b = string(row, "b");
                        if (a == null || b == null) {
                            continue;
                        }
                        relate(a, b, Relation.byName(string(row, "relation")));
                        relations++;
                    }
                }
            } catch (Exception error) {
                GuomanMod.LOGGER.error("[七侠] 阵营表 {} 解析失败：{}", entry.getKey(), error.getMessage());
            }
        }
        rebuildIndex();
        GuomanMod.LOGGER.info("[七侠] 阵营表：数据包覆盖 {} 家 / 新增关系 {} 条，共 {} 家（规则版本 v{}）",
                OVERLAY.size(), relations, FACTIONS.size(), dataVersion);
    }

    /** 合并一条阵营定义：同 id 加成员、换名字，新 id 直接加一家。 */
    private static boolean merge(JsonObject row) {
        String id = string(row, "id");
        if (id == null) {
            return false;
        }
        Set<String> members = new LinkedHashSet<>();
        Set<String> tags = new LinkedHashSet<>();
        Faction current = FACTIONS.get(id);
        if (current != null) {
            members.addAll(current.members());
            tags.addAll(current.tags());
        }
        if (row.has("members")) {
            for (JsonElement member : row.getAsJsonArray("members")) {
                String value = member.getAsString();
                if (value.startsWith("#")) {
                    tags.add(value);
                } else {
                    members.add(value);
                }
            }
        }
        if (row.has("tags")) {
            for (JsonElement tag : row.getAsJsonArray("tags")) {
                String value = tag.getAsString();
                tags.add(value.startsWith("#") ? value : "#" + value);
            }
        }
        String cn = string(row, "cn");
        String color = string(row, "color");
        Faction merged = new Faction(id,
                cn == null ? (current == null ? id : current.cn()) : cn,
                color == null ? (current == null ? "#FFFFFF" : current.color()) : color,
                members, tags);
        FACTIONS.put(id, merged);
        OVERLAY.put(id, merged);
        return true;
    }

    private static String string(JsonObject row, String key) {
        return row.has(key) && !row.get(key).isJsonNull() ? row.get(key).getAsString() : null;
    }

    /** 供客户端/HUD 用的颜色。 */
    public static String colorOf(Entity entity) {
        Faction faction = FACTIONS.get(factionOf(entity));
        return faction == null ? "#9AA0A6" : faction.color();
    }

    /** 这只活物能不能被 {@code hunter} 锁定（含"活着"与"不是自己"两条基本检查）。 */
    public static boolean shouldHunt(LivingEntity hunter, LivingEntity candidate) {
        return hunter != candidate && candidate.isAlive() && !candidate.isSpectator() && hostile(hunter, candidate);
    }
}
