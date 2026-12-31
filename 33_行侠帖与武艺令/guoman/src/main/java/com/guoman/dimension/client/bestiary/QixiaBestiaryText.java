package com.guoman.dimension.client.bestiary;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;

/**
 * 条目的"作者补写"：{@code assets/guoman/bestiary/entities/<id>.json}。
 *
 * <p>这套字段格式直接沿用《星幻之旅》的图鉴约定（{@code behavior / story / finding / background}），
 * 好处是：策划改文案、美术换立绘，都不用动 Java，也不用重新编译。
 * 完整字段说明见 {@code 04_设计文档/星幻之旅图鉴_架构学习与七侠异兽录落地.md}。
 *
 * <p>读不到就用 {@link QixiaBestiaryCatalog} 里写死的那份；读到哪一项就用哪一项覆盖。
 * 每次打开条目读一次，不缓存——二十来个小 json，比处理"热重载后缓存过期"便宜得多。
 */
public record QixiaBestiaryText(String behavior, String story, String finding, ResourceLocation background) {

    private static final QixiaBestiaryText EMPTY = new QixiaBestiaryText("", "", "", null);

    /** 空补写（没读到文件时用它兜底，调用方不必处理 null）。 */
    public static QixiaBestiaryText blank() {
        return EMPTY;
    }

    public static QixiaBestiaryText of(QixiaBestiaryEntry entry) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return EMPTY;
        }
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(
                GuomanMod.MOD_ID, "bestiary/entities/" + entry.id() + ".json");
        JsonObject data = new JsonObject();
        var resource = mc.getResourceManager().getResource(file);
        if (resource.isPresent()) {
            try (var reader = resource.get().openAsReader()) {
                data = JsonParser.parseReader(reader).getAsJsonObject();
            } catch (IOException | RuntimeException broken) {
                GuomanMod.LOGGER.warn("[七侠] 异兽录补写读不出来：{}", file, broken);
            }
        }
        ResourceLocation background = null;
        String raw = text(data, "background");
        if (!raw.isEmpty()) {
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id != null && mc.getResourceManager().getResource(id).isPresent()) {
                background = id;
            }
        }
        return new QixiaBestiaryText(text(data, "behavior"), text(data, "story"), text(data, "finding"), background);
    }

    private static String text(JsonObject data, String field) {
        var value = data.get(field);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                ? value.getAsString().strip() : "";
    }

    public String behaviorOr(String fallback) {
        return behavior.isEmpty() ? fallback : behavior;
    }

    public String storyOr(String fallback) {
        return story.isEmpty() ? fallback : story;
    }

    public String findingOr(String fallback) {
        return finding.isEmpty() ? fallback : finding;
    }
}
