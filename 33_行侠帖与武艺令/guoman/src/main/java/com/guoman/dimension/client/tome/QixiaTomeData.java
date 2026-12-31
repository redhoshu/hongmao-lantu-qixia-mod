package com.guoman.dimension.client.tome;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.guoman.dimension.GuomanMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 「七侠全录」的数据层：{@code assets/guoman/tome/qixia.json}。
 *
 * <p>为什么把整本书搬进 JSON 而不是写成一堆 Java 常量：这本书是**文案**，
 * 不是逻辑。策划要改一句话、加一页"这个版本改了啥"，都不该重新编译；
 * 而且 59 页写进 Java 会让那个类变成一个谁也不敢动的巨石。
 *
 * <p>代价是读取失败时页面为空——所以 {@link #chapters()} 读不到会回一份兜底页
 * （"书页没读出来"），而不是抛异常让界面崩掉。读一次就缓存：书是静态资源，
 * 没必要逐帧去问资源管理器。
 *
 * <p>正文行有四个前缀，解析放在界面里（那边才知道版面宽度）：
 * {@code "## "} 小标题、{@code "- "} 条目、{@code ""} 分段、其余为正文。
 */
public final class QixiaTomeData {

    /**
     * 合成表页的数据。
     *
     * <p>{@code shaped} 为真时看 {@code grid}（九格，空串是空格）；为假时看 {@code items}
     * （无序摆放的几样材料）。两套都只存物品 id，图标在界面里现场查注册表——
     * 这样书里写的是"配方"，不是"某张贴图"，换材质包也跟着变。
     */
    public record Recipe(String result, int count, boolean shaped, List<String> grid, List<String> items) {
    }

    /** 正文一页。{@code entity} 非空时这一页是图鉴条目；{@code recipe} 非空时是合成表。 */
    public record Page(String id, String title, String entity, List<String> body, Recipe recipe) {
        public Page(String id, String title, String entity, List<String> body) {
            this(id, title, entity, body, null);
        }

        public boolean isEntity() {
            return !entity.isEmpty();
        }

        public boolean isRecipe() {
            return recipe != null;
        }
    }

    /** 一章（一个页签）。{@code color} 已展开成 0xAARRGGBB。 */
    public record Chapter(String id, String cn, int color, List<Page> pages) {
    }

    private static final ResourceLocation FILE =
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "tome/qixia.json");

    private static List<Chapter> cached;
    private static String title = "七侠全录";
    private static String subtitle = "";

    private QixiaTomeData() {
    }

    public static List<Chapter> chapters() {
        if (cached == null) {
            load();
        }
        return cached;
    }

    public static String title() {
        if (cached == null) {
            load();
        }
        return title;
    }

    public static String subtitle() {
        if (cached == null) {
            load();
        }
        return subtitle;
    }

    /** 资源包重载（F3+T）之后要重新读——不然玩家改了 json 看不见效果。 */
    public static void invalidate() {
        cached = null;
    }

    private static void load() {
        List<Chapter> list = new ArrayList<>();
        subtitle = "";
        title = "七侠全录";
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            cached = List.of(fallback());
            return;
        }
        var resource = mc.getResourceManager().getResource(FILE);
        if (resource.isEmpty()) {
            GuomanMod.LOGGER.warn("[七侠] 全录数据缺失：{}", FILE);
            cached = List.of(fallback());
            return;
        }
        try (var reader = resource.get().openAsReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            title = str(root, "title").isEmpty() ? "七侠全录" : str(root, "title");
            subtitle = str(root, "subtitle");
            JsonArray chapters = root.getAsJsonArray("chapters");
            if (chapters != null) {
                for (JsonElement element : chapters) {
                    if (!element.isJsonObject()) {
                        continue;
                    }
                    JsonObject chapter = element.getAsJsonObject();
                    List<Page> pages = new ArrayList<>();
                    JsonArray raw = chapter.getAsJsonArray("pages");
                    if (raw != null) {
                        for (JsonElement pageElement : raw) {
                            if (!pageElement.isJsonObject()) {
                                continue;
                            }
                            JsonObject page = pageElement.getAsJsonObject();
                            List<String> body = new ArrayList<>();
                            JsonArray lines = page.getAsJsonArray("body");
                            if (lines != null) {
                                for (JsonElement line : lines) {
                                    body.add(line.isJsonPrimitive() ? line.getAsString() : "");
                                }
                            }
                            pages.add(new Page(str(page, "id"), str(page, "title"), str(page, "entity"), body,
                                    recipe(page.getAsJsonObject("recipe"))));
                        }
                    }
                    if (pages.isEmpty()) {
                        continue;
                    }
                    list.add(new Chapter(str(chapter, "id"), str(chapter, "cn"),
                            color(str(chapter, "color")), List.copyOf(pages)));
                }
            }
        } catch (IOException | RuntimeException broken) {
            GuomanMod.LOGGER.warn("[七侠] 全录数据读不出来：{}", FILE, broken);
        }
        cached = list.isEmpty() ? List.of(fallback()) : List.copyOf(list);
    }

    private static Chapter fallback() {
        return new Chapter("broken", "缺页", 0xFF9B3A2E, List.of(new Page(
                "broken_page", "书页没读出来",
                "",
                List.of("tome/qixia.json 缺失或格式有误。",
                        "看看日志里的「[七侠] 全录数据」那一行。"))));
    }

    private static String str(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    /** 解析一页的合成表；没有这一段就返回 null（普通文字页）。 */
    private static Recipe recipe(JsonObject data) {
        if (data == null) {
            return null;
        }
        String result = str(data, "result");
        if (result.isEmpty()) {
            return null;
        }
        int count = 1;
        JsonElement rawCount = data.get("count");
        if (rawCount != null && rawCount.isJsonPrimitive()) {
            count = Math.max(1, rawCount.getAsInt());
        }
        List<String> grid = strings(data.getAsJsonArray("grid"));
        List<String> items = strings(data.getAsJsonArray("items"));
        boolean shaped = grid.size() == 9;
        return new Recipe(result, count, shaped, grid, items);
    }

    private static List<String> strings(JsonArray array) {
        List<String> out = new ArrayList<>();
        if (array == null) {
            return out;
        }
        for (JsonElement element : array) {
            out.add(element != null && element.isJsonPrimitive() ? element.getAsString() : "");
        }
        return List.copyOf(out);
    }

    /** {@code "#9B3A2E"} → {@code 0xFF9B3A2E}；写坏了就用默认朱红。 */
    private static int color(String raw) {
        String hex = raw.startsWith("#") ? raw.substring(1) : raw;
        try {
            return 0xFF000000 | Integer.parseInt(hex, 16);
        } catch (NumberFormatException ignored) {
            return 0xFF9B3A2E;
        }
    }
}
