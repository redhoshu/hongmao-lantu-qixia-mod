package com.guoman.dimension.client.bedrock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Bedrock {@code .geo.json} 的运行时加载与绘制。
 *
 * <p>这不是 ModelPart：引擎导出的是 per-face UV（每面独立的 uv / uv_size），
 * 而原版 {@code Cube} 只吃 box UV，所以这里绕开 ModelPart，直接按面出四边形。
 *
 * <p>坐标：geo 单位 1/16 方块、+Y 向上、-Z 为正前方、-X 为角色右手。
 * 绘制时由调用方负责 {@code scale(1/16)} 与朝向，本类只吐模型空间顶点。
 */
public final class BedrockGeoModel {

    /** 一个面的贴图矩形，单位是像素。 */
    public record Face(float u0, float v0, float u1, float v1) {
    }

    /** 一个盒体的 8 角包围盒 + 6 面贴图。 */
    public record Box(float x0, float y0, float z0, float x1, float y1, float z1,
                      Map<String, Face> faces) {
    }

    private record Cube(Box box, Matrix4f transform) {
    }

    private static final String[] DIRS = {"north", "south", "east", "west", "up", "down"};

    private final List<Cube> cubes;
    private final int texW;
    private final int texH;

    private BedrockGeoModel(List<Cube> cubes, int texW, int texH) {
        this.cubes = cubes;
        this.texW = texW;
        this.texH = texH;
    }

    /** 已加载缓存的模型表，key 为 geo 的 ResourceLocation。 */
    private static final Map<ResourceLocation, Optional<BedrockGeoModel>> CACHE = new HashMap<>();

    /** 取模型；资源缺失或解析失败时返回 null（不抛，避免整帧崩掉）。 */
    @Nullable
    public static BedrockGeoModel get(ResourceLocation geoId) {
        Optional<BedrockGeoModel> cached = CACHE.get(geoId);
        if (cached == null) {
            cached = Optional.ofNullable(parse(geoId));
            CACHE.put(geoId, cached);
        }
        return cached.orElse(null);
    }

    /** 清缓存，资源重载（F3+T）时调用。 */
    public static void invalidate() {
        CACHE.clear();
    }

    @Nullable
    private static BedrockGeoModel parse(ResourceLocation geoId) {
        try {
            Resource res = Minecraft.getInstance().getResourceManager().getResource(geoId).orElse(null);
            if (res == null) {
                return null;
            }
            try (Reader r = new InputStreamReader(res.open(), StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
                JsonArray geos = root.getAsJsonArray("minecraft:geometry");
                if (geos == null || geos.isEmpty()) {
                    return null;
                }
                JsonObject geo = geos.get(0).getAsJsonObject();
                JsonObject desc = geo.getAsJsonObject("description");
                int tw = desc != null && desc.has("texture_width") ? desc.get("texture_width").getAsInt() : 64;
                int th = desc != null && desc.has("texture_height") ? desc.get("texture_height").getAsInt() : 64;

                Map<String, JsonObject> bones = new LinkedHashMap<>();
                JsonArray boneArr = geo.getAsJsonArray("bones");
                if (boneArr != null) {
                    for (JsonElement e : boneArr) {
                        JsonObject b = e.getAsJsonObject();
                        bones.put(b.get("name").getAsString(), b);
                    }
                }

                List<Cube> cubes = new ArrayList<>();
                for (JsonObject bone : bones.values()) {
                    JsonArray cs = bone.getAsJsonArray("cubes");
                    if (cs == null) {
                        continue;
                    }
                    Matrix4f boneMat = chainMatrix(bone, bones);
                    for (JsonElement ce : cs) {
                        Cube c = toCube(ce.getAsJsonObject(), boneMat, geo);
                        if (c != null) {
                            cubes.add(c);
                        }
                    }
                }
                return new BedrockGeoModel(cubes, tw, th);
            }
        } catch (Exception ex) {
            return null;
        }
    }

    /** 把 bone 及其所有祖先的 pivot/rotation 叠成一个矩阵（绕各自 pivot 旋转）。 */
    private static Matrix4f chainMatrix(JsonObject bone, Map<String, JsonObject> bones) {
        // 收集 root → 自己 的链
        List<JsonObject> chain = new ArrayList<>();
        JsonObject cur = bone;
        int guard = 0;
        while (cur != null && guard++ < 32) {
            chain.add(0, cur);
            cur = cur.has("parent") ? bones.get(cur.get("parent").getAsString()) : null;
        }
        Matrix4f m = new Matrix4f();
        for (JsonObject b : chain) {
            applyPivotRotation(m, b);
        }
        return m;
    }

    private static void applyPivotRotation(Matrix4f m, JsonObject node) {
        float[] pivot = vec3(node, "pivot", 0, 0, 0);
        float[] rot = vec3(node, "rotation", 0, 0, 0);
        m.translate(pivot[0], pivot[1], pivot[2]);
        if (rot[0] != 0 || rot[1] != 0 || rot[2] != 0) {
            m.rotateZYX((float) Math.toRadians(rot[2]), (float) Math.toRadians(rot[1]),
                    (float) Math.toRadians(rot[0]));
        }
        m.translate(-pivot[0], -pivot[1], -pivot[2]);
    }

    @Nullable
    private static Cube toCube(JsonObject cube, Matrix4f boneMat, JsonObject geo) {
        float[] o = vec3(cube, "origin", 0, 0, 0);
        float[] s = vec3(cube, "size", 0, 0, 0);
        float inflate = cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0.0F;

        float x0 = Math.min(o[0], o[0] + s[0]) - inflate;
        float y0 = Math.min(o[1], o[1] + s[1]) - inflate;
        float z0 = Math.min(o[2], o[2] + s[2]) - inflate;
        float x1 = Math.max(o[0], o[0] + s[0]) + inflate;
        float y1 = Math.max(o[1], o[1] + s[1]) + inflate;
        float z1 = Math.max(o[2], o[2] + s[2]) + inflate;

        Map<String, Face> faces = readFaces(cube);
        if (faces.isEmpty()) {
            return null;
        }

        Matrix4f m = new Matrix4f(boneMat);
        if (cube.has("rotation")) {
            // cube 级旋转绕自己的 pivot；没写 pivot 就用盒体中心
            float[] pv = cube.has("pivot") ? vec3(cube, "pivot", 0, 0, 0)
                    : new float[]{(x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2};
            float[] rot = vec3(cube, "rotation", 0, 0, 0);
            m.translate(pv[0], pv[1], pv[2]);
            m.rotateZYX((float) Math.toRadians(rot[2]), (float) Math.toRadians(rot[1]),
                    (float) Math.toRadians(rot[0]));
            m.translate(-pv[0], -pv[1], -pv[2]);
        }
        return new Cube(new Box(x0, y0, z0, x1, y1, z1, faces), m);
    }

    private static Map<String, Face> readFaces(JsonObject cube) {
        Map<String, Face> out = new HashMap<>(6);
        JsonObject uv = cube.getAsJsonObject("uv");
        if (uv == null) {
            return out;
        }
        for (String dir : DIRS) {
            JsonObject f = uv.getAsJsonObject(dir);
            if (f == null) {
                continue;
            }
            JsonArray a = f.getAsJsonArray("uv");
            JsonArray sz = f.getAsJsonArray("uv_size");
            if (a == null || sz == null) {
                continue;
            }
            float u = a.get(0).getAsFloat();
            float v = a.get(1).getAsFloat();
            float dw = sz.get(0).getAsFloat();
            float dh = sz.get(1).getAsFloat();
            out.put(dir, new Face(Math.min(u, u + dw), Math.min(v, v + dh),
                    Math.max(u, u + dw), Math.max(v, v + dh)));
        }
        return out;
    }

    private static float[] vec3(JsonObject o, String key, float dx, float dy, float dz) {
        if (!o.has(key)) {
            return new float[]{dx, dy, dz};
        }
        JsonArray a = o.getAsJsonArray(key);
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    /** 按面绘制整个模型。调用方已完成朝向与 1/16 缩放。 */
    public void render(PoseStack poseStack, VertexConsumer vc, int packedLight) {
        for (Cube c : cubes) {
            poseStack.pushPose();
            poseStack.last().pose().mul(c.transform);
            emitBox(poseStack.last(), vc, packedLight, c.box);
            poseStack.popPose();
        }
    }

    private void emitBox(PoseStack.Pose pose, VertexConsumer vc, int light, Box b) {
        float x0 = b.x0, y0 = b.y0, z0 = b.z0, x1 = b.x1, y1 = b.y1, z1 = b.z1;
        // north (-Z)
        quad(pose, vc, light, b.faces.get("north"),
                x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, 0, 0, -1);
        // south (+Z)
        quad(pose, vc, light, b.faces.get("south"),
                x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, 0, 0, 1);
        // east (+X)
        quad(pose, vc, light, b.faces.get("east"),
                x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, 1, 0, 0);
        // west (-X)
        quad(pose, vc, light, b.faces.get("west"),
                x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, -1, 0, 0);
        // up (+Y) —— 顶点顺序与 ysm 引擎渲染器逐字对齐，否则贴图会转 90°
        quad(pose, vc, light, b.faces.get("up"),
                x1, y1, z1, x0, y1, z1, x0, y1, z0, x1, y1, z0, 0, 1, 0);
        // down (-Y)
        quad(pose, vc, light, b.faces.get("down"),
                x1, y0, z0, x0, y0, z0, x0, y0, z1, x1, y0, z1, 0, -1, 0);
    }

    private void quad(PoseStack.Pose pose, VertexConsumer vc, int light, @Nullable Face f,
                      float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float dx, float dy, float dz,
                      float nx, float ny, float nz) {
        if (f == null) {
            return;
        }
        float u0 = f.u0 / texW;
        float u1 = f.u1 / texW;
        float v0 = f.v0 / texH;
        float v1 = f.v1 / texH;
        vert(pose, vc, light, ax, ay, az, u0, v0, nx, ny, nz);
        vert(pose, vc, light, bx, by, bz, u1, v0, nx, ny, nz);
        vert(pose, vc, light, cx, cy, cz, u1, v1, nx, ny, nz);
        vert(pose, vc, light, dx, dy, dz, u0, v1, nx, ny, nz);
    }

    private static void vert(PoseStack.Pose pose, VertexConsumer vc, int light,
                             float x, float y, float z, float u, float v,
                             float nx, float ny, float nz) {
        vc.addVertex(pose.pose(), x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setUv1(OverlayTexture.NO_OVERLAY & 0xFFFF, (OverlayTexture.NO_OVERLAY >> 16) & 0xFFFF)
                .setUv2(light & 0xFFFF, (light >> 16) & 0xFFFF)
                .setNormal(nx, ny, nz);
    }

    /** 诊断用：盒体数量 / 贴图尺寸。 */
    public String describe() {
        return "BedrockGeoModel[" + cubes.size() + " boxes, " + texW + "x" + texH + "]";
    }
}
