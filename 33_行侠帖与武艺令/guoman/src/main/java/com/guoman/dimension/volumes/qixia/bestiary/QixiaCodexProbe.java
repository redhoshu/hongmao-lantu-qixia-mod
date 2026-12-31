package com.guoman.dimension.volumes.qixia.bestiary;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredItem;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 图鉴与合成表自检（{@code GUOMAN_CODEX_TEST=1}）。
 *
 * <p>这一轮补的是"看得到、召得出"，所以量四件事：
 * <ol>
 *   <li>三十三颗蛋全部注册、模型与贴图都在包里；</li>
 *   <li>每颗蛋都**不能**被合成——蛋走创造栏与 {@code /summon}，原版就没有蛋配方，
 *       哪天有人手滑把蛋加进合成表，这一条会立刻报出来；</li>
 *   <li>实体页全部来自七侠显式目录，外部模组与原版实体不会被索引；</li>
 *   <li>书里的合成表页数与真实配方数一致——这是"书和游戏不会各说各话"的唯一硬证据。</li>
 * </ol>
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaCodexProbe {

    private static final String TOME = "/assets/guoman/tome/qixia.json";

    private static boolean done;
    private static final List<String> FAIL = new ArrayList<>();
    private static int pass;

    private QixiaCodexProbe() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (done || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (System.getenv("GUOMAN_CODEX_TEST") == null || level.getGameTime() < 600L) {
            return;
        }
        done = true;
        checkEggs(level);
        checkBestiary(level);
        checkTome(level);
        GuomanMod.LOGGER.info("[自检] 图鉴/合成表：通过 {} 项，失败 {} 项 {}", pass, FAIL.size(),
                FAIL.isEmpty() ? "" : FAIL);
    }

    // ------------------------------------------------------------------ 蛋

    private static void checkEggs(ServerLevel level) {
        Map<String, DeferredItem<Item>> eggs = QixiaItems.EGGS;
        if (eggs.size() != 33) {
            fail("刷怪蛋应为 33 颗，实为 " + eggs.size());
        } else {
            pass++;
        }

        Set<String> craftable = new HashSet<>();
        for (var holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!holder.id().getNamespace().equals(GuomanMod.MOD_ID)) {
                continue;
            }
            ItemStack result = holder.value().getResultItem(level.registryAccess());
            if (!result.isEmpty()) {
                craftable.add(BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
            }
        }

        for (Map.Entry<String, DeferredItem<Item>> entry : eggs.entrySet()) {
            String id = entry.getKey();
            boolean bound = entry.getValue().isBound();
            boolean model = QixiaCodexProbe.class.getResource("/assets/guoman/models/item/" + id + ".json") != null;
            boolean texture = QixiaCodexProbe.class.getResource("/assets/guoman/textures/item/" + id + ".png") != null;
            String full = GuomanMod.MOD_ID + ":" + id;
            boolean hasRecipe = craftable.contains(full);
            if (bound && model && texture && !hasRecipe) {
                pass++;
            } else {
                fail(id + (bound ? "" : "(未注册)") + (model ? "" : "(无模型)")
                        + (texture ? "" : "(无贴图)") + (hasRecipe ? "(不该能合成)" : ""));
            }
        }
    }

    // ------------------------------------------------------------------ 图鉴

    private static void checkBestiary(ServerLevel level) {
        if (QixiaBestiaryCatalog.size() != 33) {
            fail("图鉴应为 33 条，实为 " + QixiaBestiaryCatalog.size());
        } else {
            pass++;
        }
        for (QixiaBestiaryEntry entry : QixiaBestiaryCatalog.all()) {
            if (BuiltInRegistries.ENTITY_TYPE.containsKey(entry.key())) {
                pass++;
            } else {
                fail("图鉴条目对不上实体：" + entry.id());
            }
        }

        // 索引反向检查：任何实体页都必须是显式七侠目录条目，且不能出现外部命名空间。
        Set<String> unexpected = new HashSet<>();
        for (QixiaBestiaryEntry entry : FieldIndex.all()) {
            if (entry.item()) {
                String path = entry.id().startsWith("item/") ? entry.id().substring("item/".length()) : "";
                ResourceLocation key = ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, path);
                if (!BuiltInRegistries.ITEM.containsKey(key)) {
                    unexpected.add(entry.id());
                }
            } else if (QixiaBestiaryCatalog.byId(entry.id()) == null) {
                unexpected.add(entry.id());
            }
        }
        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (key != null && !key.getNamespace().equals(GuomanMod.MOD_ID)
                    && FieldIndex.byType(type) != null) {
                unexpected.add(key.toString());
            }
        }
        if (unexpected.isEmpty()) pass++;
        else fail("图鉴出现非七侠页面：" + unexpected);
    }

    // ------------------------------------------------------------------ 书

    private static void checkTome(ServerLevel level) {
        int pages = 0;
        List<String> bad = new ArrayList<>();
        try (var stream = QixiaCodexProbe.class.getResourceAsStream(TOME)) {
            if (stream == null) {
                fail("全录数据缺失：" + TOME);
                return;
            }
            JsonObject root = JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray chapters = root.getAsJsonArray("chapters");
            for (JsonElement chapterElement : chapters) {
                JsonObject chapter = chapterElement.getAsJsonObject();
                for (JsonElement pageElement : chapter.getAsJsonArray("pages")) {
                    JsonObject page = pageElement.getAsJsonObject();
                    JsonObject recipe = page.getAsJsonObject("recipe");
                    if (recipe == null) {
                        continue;
                    }
                    pages++;
                    String result = recipe.get("result").getAsString();
                    ResourceLocation key = ResourceLocation.tryParse(result);
                    if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) {
                        bad.add(page.get("title").getAsString() + "→" + result);
                    }
                }
            }
        } catch (Exception broken) {
            fail("全录数据读不出来：" + broken);
            return;
        }
        if (bad.isEmpty()) {
            pass++;
        } else {
            fail("书里的成品查不到物品：" + bad);
        }

        int real = 0;
        for (var holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (holder.id().getNamespace().equals(GuomanMod.MOD_ID)) {
                real++;
            }
        }
        GuomanMod.LOGGER.info("[自检] 全录合成表页 {} 页 / 真实配方 {} 张", pages, real);
        if (pages == real) {
            pass++;
        } else {
            fail("书里 " + pages + " 页，游戏里 " + real + " 张，对不上（多半是 make 完没重跑 gen_tome_recipes.py）");
        }

        // 七侠与五行的蛋都该在册上——抽两类核对，避免整体数量对上但内容错位
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            if (QixiaBestiaryCatalog.byId("qixia_hero_" + identity.id()) == null) {
                fail("图鉴缺七侠：" + identity.id());
                return;
            }
        }
        for (QixiaFoeVariant variant : QixiaFoeVariant.values()) {
            if (QixiaBestiaryCatalog.byId("qixia_" + variant.id()) == null) {
                fail("图鉴缺妖物：" + variant.id());
                return;
            }
        }
        pass++;
    }

    private static void fail(String why) {
        FAIL.add(why);
        GuomanMod.LOGGER.warn("[自检] 失败：{}", why);
    }
}
