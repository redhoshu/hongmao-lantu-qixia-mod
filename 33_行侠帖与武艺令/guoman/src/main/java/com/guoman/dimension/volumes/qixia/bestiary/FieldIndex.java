package com.guoman.dimension.volumes.qixia.bestiary;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaTechnique;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 图鉴的唯一页面索引。
 *
 * <p>这里故意不遍历整个实体/物品注册表。遍历注册表会把 Minecraft 原版、
 * 其他模组和仅用于内部逻辑的投射物一起展示出来，破坏「七侠收集册」的范围。
 * 实体页面来自 {@link QixiaBestiaryCatalog}，物品页面来自本文件的原作内容白名单。
 */
public final class FieldIndex {

    private static final String[] TOKEN_KINDS = {"suishen", "canpian", "xinyin"};

    /** 不计入玩家收集进度的调试/工程工具。 */
    private static final Set<String> EXCLUDED_ITEMS = Set.of(
            "qixia_console", "qixia_incite_token", "qixia_still_kit", "qixia_training_dummy",
            "qixia_bestiary", "qixia_mirror_blank", "qixia_mirror", "qixia_dummy", "qixia_display",
            "qixia_arena_core", "qixia_companion", "qixia_foe_bolt", "qixia_foe_bow",
            "qixia_forge_part", "qixia_alchemy_furnace_part", "qixia_gate", "qixia_glow",
            "qixia_mist", "qixia_panel", "qixia_paper_canopy", "qixia_portal",
            "qixia_rift", "qixia_sites", "qixia_sword_bolt", "qixia_tank"
    );

    private static class Pages {
        static final Map<String, QixiaBestiaryEntry> ALL = build();
    }

    private static Map<String, QixiaBestiaryEntry> build() {
        var pages = new LinkedHashMap<String, QixiaBestiaryEntry>();

        // 实体只接受显式目录。由此保证外部模组和 Minecraft 生物永远没有页面。
        for (var entry : QixiaBestiaryCatalog.all()) {
            pages.put(entry.id(), entry);
        }

        // 只收录本卷白名单中的 guoman 物品，包含独立登记的白猫佩剑。
        for (String path : featuredItemPaths()) {
            ResourceLocation key = ResourceLocation.fromNamespaceAndPath("guoman", path);
            if (!BuiltInRegistries.ITEM.containsKey(key)) {
                continue;
            }
            String id = "item/" + path;
            pages.put(id, new QixiaBestiaryEntry(id, "", QixiaBestiaryKind.RARE,
                    "", "", "", ""));
        }
        return Collections.unmodifiableMap(pages);
    }

    private static Set<String> featuredItemPaths() {
        var paths = new LinkedHashSet<String>();
        // 先保留所有七侠物品注册项（丹药、刷怪蛋、章节道具等也属于本 mod 内容）。
        // 只有下面的工程/调试工具会被剔除，避免误把外部物品注册表并入图鉴。
        for (ResourceLocation key : BuiltInRegistries.ITEM.keySet()) {
            if (key.getNamespace().equals("guoman") && key.getPath().startsWith("qixia_")
                    && playerFacing(key.getPath())) {
                paths.add(key.getPath());
            }
        }
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            paths.add(identity.swordItemId());
            paths.add(identity.raimentItemId());
            for (String kind : TOKEN_KINDS) {
                paths.add(identity.tokenItemId(kind));
            }
        }
        paths.add("qixia_wuyi_ling");

        // 原作道具与当前章节/演出系统使用的收集物。
        Collections.addAll(paths,
                "qixia_lingxi_yubi", "qixia_huanhuan_jade", "qixia_water_fire_staff",
                "qixia_left_manual", "qixia_silk_parasol", "qixia_dada_qin",
                "qixia_bajiao_shan", "qixia_zhaohunyin_jieyao", "qixia_zhu_jian", "bai_mao_sword",
                "qixia_liuxing_chui", "qixia_wheel", "qixia_ambush_relic",
                "qixia_challenge", "qixia_yulin_whistle", "qixia_map",
                "qixia_yujian_scroll", "qixia_yujian_talisman");
        paths.removeAll(EXCLUDED_ITEMS);
        return Collections.unmodifiableSet(paths);
    }

    /** 工程零件使用 qixia_ 前缀，但不应占用玩家图鉴页。 */
    private static boolean playerFacing(String path) {
        if (EXCLUDED_ITEMS.contains(path)) return false;
        return !path.startsWith("qixia_part_") && !path.startsWith("qixia_mark_")
                && !path.startsWith("qixia_vat_") && !path.startsWith("qixia_wine_");
    }

    public static Collection<QixiaBestiaryEntry> all() {
        return Pages.ALL.values();
    }

    public static int size() {
        return Pages.ALL.size();
    }

    public static QixiaBestiaryEntry get(String id) {
        return Pages.ALL.get(id);
    }

    /** 不在显式目录中的实体返回 null，包括所有外部模组和原版实体。 */
    public static QixiaBestiaryEntry byType(EntityType<?> type) {
        if (type == null) {
            return null;
        }
        ResourceLocation key = EntityType.getKey(type);
        return key != null && key.getNamespace().equals("guoman") ? get(key.getPath()) : null;
    }

    /** 只有白名单内的 guoman 物品才有收录页。 */
    public static QixiaBestiaryEntry byItem(Item item) {
        if (item == null) {
            return null;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        return key != null && key.getNamespace().equals("guoman")
                ? get("item/" + key.getPath()) : null;
    }

    public static int count(ServerPlayer player) {
        int total = 0;
        for (var entry : all()) {
            if (QixiaBestiaryCatalog.unlocked(player, entry)) {
                total++;
            }
        }
        return total;
    }

    public static int xp(int count) {
        return count <= 0 ? 0 : count % 10 == 0 ? 25 : count % 5 == 0 ? 12 : 3;
    }

    public static String rank(int count) {
        return count >= 100 ? "山河宗师" : count >= 50 ? "万象客" : count >= 25 ? "江湖博闻"
                : count >= 10 ? "识途人" : count >= 5 ? "寻踪客" : "初游";
    }
}
