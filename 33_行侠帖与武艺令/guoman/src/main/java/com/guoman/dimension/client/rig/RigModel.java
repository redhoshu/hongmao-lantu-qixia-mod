package com.guoman.dimension.client.rig;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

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
 * 带骨头的角色模型（v12）：读 {@code assets/guoman/rig/<id>.json}。
 *
 * <p>为什么不再走 {@code BedrockGeoModel}：那一份是把骨头摊平成静态盒子，
 * 用来摆机甲、Boss 立像够了，但动不了。这里的每个盒子、每个多边形都还挂在骨头下面，
 * 骨头有 pivot 和 rest 旋转，动画按骨头名逐帧覆盖——所以同一个模型能走、能打、能倒下。
 *
 * <p>坐标系与 Blockbench 一致：1 单位 = 1/16 格、+Y 向上、-Z 为正前方。
 * 贴图 uv 一律存像素坐标，除以 {@link #texWidth()}/{@link #texHeight()} 才是 0–1。
 */
@net.neoforged.fml.common.EventBusSubscriber(modid="guoman",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class RigModel {
    @net.neoforged.bus.api.SubscribeEvent
    public static void onReload(net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)manager->invalidate());
    }

    /** 一个盒子：包围盒 + 每面独立 uv（像素）。 */
    public static final class Cube {
        public final float[] min;
        public final float[] max;
        public final float[] rot;
        public final float[] pivot;
        public final Map<String, float[]> faces;

        Cube(float[] min, float[] max, float[] rot, float[] pivot, Map<String, float[]> faces) {
            this.min = min;
            this.max = max;
            this.rot = rot;
            this.pivot = pivot;
            this.faces = faces;
        }
    }

    /** 一块任意四边形（Blockbench 的 mesh 编辑留下的楔形、斜切面，盒子做不出来）。 */
    public static final class Poly {
        public final float[] v;   // 4 × xyz
        public final float[] uv;  // 4 × uv（像素）

        Poly(float[] v, float[] uv) {
            this.v = v;
            this.uv = uv;
        }
    }

    /** 一根骨头。parent 为 -1 表示根。 */
    public static final class Bone {
        public final String name;
        public final int parent;
        public final float[] pivot;
        public final float[] rot;
        public final List<Cube> cubes = new ArrayList<>();
        public final List<Poly> polys = new ArrayList<>();
        int[] children = new int[0];

        Bone(String name, int parent, float[] pivot, float[] rot) {
            this.name = name;
            this.parent = parent;
            this.pivot = pivot;
            this.rot = rot;
        }
    }

    /** 一条通道（rotation / position / scale）的关键帧。interp：0 平滑、1 直线、2 台阶。 */
    public static final class Channel {
        final float[] time;
        final float[][] val;
        final byte[] interp;

        Channel(float[] time, float[][] val, byte[] interp) {
            this.time = time;
            this.val = val;
            this.interp = interp;
        }

        void sample(float t, float[] out) {
            int n = time.length;
            if (n == 0) {
                out[0] = out[1] = out[2] = 0.0F;
                return;
            }
            if (n == 1 || t <= time[0]) {
                copy(val[0], out);
                return;
            }
            if (t >= time[n - 1]) {
                copy(val[n - 1], out);
                return;
            }
            int i = 0;
            while (i < n - 2 && t >= time[i + 1]) {
                i++;
            }
            float span = time[i + 1] - time[i];
            float w = span <= 0.0001F ? 0.0F : (t - time[i]) / span;
            switch (interp[i]) {
                case 2 -> copy(val[i], out);
                case 1 -> {
                    for (int k = 0; k < 3; k++) {
                        out[k] = val[i][k] + (val[i + 1][k] - val[i][k]) * w;
                    }
                }
                default -> {
                    float[] p0 = val[Math.max(0, i - 1)];
                    float[] p1 = val[i];
                    float[] p2 = val[i + 1];
                    float[] p3 = val[Math.min(n - 1, i + 2)];
                    float w2 = w * w;
                    float w3 = w2 * w;
                    for (int k = 0; k < 3; k++) {
                        out[k] = 0.5F * (2.0F * p1[k]
                                + (-p0[k] + p2[k]) * w
                                + (2.0F * p0[k] - 5.0F * p1[k] + 4.0F * p2[k] - p3[k]) * w2
                                + (-p0[k] + 3.0F * p1[k] - 3.0F * p2[k] + p3[k]) * w3);
                    }
                }
            }
        }

        private static void copy(float[] src, float[] dst) {
            dst[0] = src[0];
            dst[1] = src[1];
            dst[2] = src[2];
        }
    }

    /** 一段动画。bones 里是"骨头下标 → 三条通道"。 */
    public static final class Clip {
        public final String name;
        public final float length;
        public final boolean loop;
        public final boolean hold;
        public final Map<Integer, Channel[]> bones = new HashMap<>();

        Clip(String name, float length, boolean loop, boolean hold) {
            this.name = name;
            this.length = length;
            this.loop = loop;
            this.hold = hold;
        }

        public Channel rotation(int bone) {
            Channel[] c = bones.get(bone);
            return c == null ? null : c[0];
        }

        public Channel position(int bone) {
            Channel[] c = bones.get(bone);
            return c == null ? null : c[1];
        }

        public Channel scale(int bone) {
            Channel[] c = bones.get(bone);
            return c == null ? null : c[2];
        }
    }

    private final Bone[] bones;
    private final Map<String, Integer> index;
    private final Map<String, Clip> clips;
    private final int texWidth;
    private final int texHeight;
    private final float foot;
    private final float height;

    private RigModel(Bone[] bones, Map<String, Integer> index, Map<String, Clip> clips,
                     int texWidth, int texHeight, float foot, float height) {
        this.bones = bones;
        this.index = index;
        this.clips = clips;
        this.texWidth = texWidth;
        this.texHeight = texHeight;
        this.foot = foot;
        this.height = height;
    }

    public Bone[] bones() {
        return bones;
    }

    public Clip clip(String name) {
        return name == null ? null : clips.get(name);
    }

    public boolean has(String name) {
        return name != null && clips.containsKey(name);
    }

    public int texWidth() {
        return texWidth;
    }

    public int texHeight() {
        return texHeight;
    }

    /** 模型最低点相对 0 的偏移（单位），用来把脚踩到地面。 */
    public float foot() {
        return foot;
    }

    /** 模型总高（单位）。渲染器据此算缩放。 */
    public float height() {
        return height;
    }

    @Nullable
    public Integer indexOf(String bone) {
        return index.get(bone);
    }

    // ------------------------------------------------------------------ 加载

    private static final Map<ResourceLocation, Optional<RigModel>> CACHE = new HashMap<>();

    @Nullable
    public static RigModel get(ResourceLocation id) {
        Optional<RigModel> cached = CACHE.get(id);
        if (cached == null) {
            cached = Optional.ofNullable(parse(id));
            CACHE.put(id, cached);
        }
        return cached.orElse(null);
    }

    public static void invalidate() {
        CACHE.clear();
    }

    @Nullable
    private static RigModel parse(ResourceLocation id) {
        try {
            Resource res = Minecraft.getInstance().getResourceManager().getResource(id).orElse(null);
            if (res == null) {
                return null;
            }
            try (Reader reader = new InputStreamReader(res.open(), StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray tw = root.getAsJsonArray("texture");
                int texW = tw.get(0).getAsInt();
                int texH = tw.get(1).getAsInt();
                float foot = root.has("foot") ? root.get("foot").getAsFloat() : 0.0F;
                float height = root.has("height") ? root.get("height").getAsFloat() : 32.0F;

                JsonArray boneArr = root.getAsJsonArray("bones");
                Bone[] bones = new Bone[boneArr.size()];
                Map<String, Integer> index = new LinkedHashMap<>();
                // 父一定在前面（转换器保证），所以两遍就够：先建名表，再挂孩子
                for (int i = 0; i < boneArr.size(); i++) {
                    JsonObject b = boneArr.get(i).getAsJsonObject();
                    index.put(b.get("name").getAsString(), i);
                }
                List<List<Integer>> childList = new ArrayList<>();
                for (int i = 0; i < boneArr.size(); i++) {
                    childList.add(new ArrayList<>());
                }
                for (int i = 0; i < boneArr.size(); i++) {
                    JsonObject b = boneArr.get(i).getAsJsonObject();
                    String parentName = b.has("parent") && !b.get("parent").isJsonNull()
                            ? b.get("parent").getAsString() : null;
                    int parent = parentName == null ? -1 : index.getOrDefault(parentName, -1);
                    Bone bone = new Bone(b.get("name").getAsString(), parent,
                            vec3(b.getAsJsonArray("pivot")), vec3(b.getAsJsonArray("rotation")));
                    bones[i] = bone;
                    if (parent >= 0) {
                        childList.get(parent).add(i);
                    }
                    // "hidden": true 的骨头只当动画节点，不出几何。
                    // 表情层（眼睛/嘴/换脸）就是这种：它是给"按情绪切换"用的叠片，
                    // 常驻画出来只会穿头，交给表情系统自己开。
                    boolean hidden = b.has("hidden") && b.get("hidden").getAsBoolean();
                    if (!hidden && b.has("cubes")) {
                        for (JsonElement ce : b.getAsJsonArray("cubes")) {
                            JsonObject c = ce.getAsJsonObject();
                            Map<String, float[]> faces = new HashMap<>(6);
                            JsonObject fs = c.getAsJsonObject("faces");
                            for (String dir : new String[]{"north", "south", "east", "west", "up", "down"}) {
                                if (fs != null && fs.has(dir)) {
                                    faces.put(dir, vec4(fs.getAsJsonArray(dir)));
                                }
                            }
                            if (c.has("moods")) {
                                JsonObject moods = c.getAsJsonObject("moods");
                                for (Mood mood : Mood.values()) {
                                    if (moods.has(mood.uv)) faces.put(mood.uv, vec4(moods.getAsJsonArray(mood.uv)));
                                }
                            }
                            bone.cubes.add(new Cube(vec3(c.getAsJsonArray("min")), vec3(c.getAsJsonArray("max")),
                                    vec3(c.getAsJsonArray("rot")), vec3(c.getAsJsonArray("pivot")), faces));
                        }
                    }
                    if (!hidden && b.has("tris")) {
                        for (JsonElement te : b.getAsJsonArray("tris")) {
                            JsonObject tr = te.getAsJsonObject();
                            JsonArray vs = tr.getAsJsonArray("v");
                            JsonArray us = tr.getAsJsonArray("uv");
                            float[] v = new float[12];
                            float[] uv = new float[8];
                            for (int k = 0; k < 4; k++) {
                                JsonArray p = vs.get(k).getAsJsonArray();
                                v[k * 3] = p.get(0).getAsFloat();
                                v[k * 3 + 1] = p.get(1).getAsFloat();
                                v[k * 3 + 2] = p.get(2).getAsFloat();
                                JsonArray q = us.get(k).getAsJsonArray();
                                uv[k * 2] = q.get(0).getAsFloat();
                                uv[k * 2 + 1] = q.get(1).getAsFloat();
                            }
                            bone.polys.add(new Poly(v, uv));
                        }
                    }
                }
                for (int i = 0; i < bones.length; i++) {
                    bones[i].children = childList.get(i).stream().mapToInt(Integer::intValue).toArray();
                }

                Map<String, Clip> clips = new HashMap<>();
                JsonObject anims = root.getAsJsonObject("animations");
                if (anims != null) {
                    for (Map.Entry<String, JsonElement> e : anims.entrySet()) {
                        JsonObject a = e.getValue().getAsJsonObject();
                        Clip clip = new Clip(e.getKey(),
                                a.get("length").getAsFloat(),
                                a.get("loop").getAsBoolean(),
                                a.has("hold") && a.get("hold").getAsBoolean());
                        JsonObject bs = a.getAsJsonObject("bones");
                        if (bs != null) {
                            for (Map.Entry<String, JsonElement> be : bs.entrySet()) {
                                Integer bi = index.get(be.getKey());
                                if (bi == null) {
                                    continue;
                                }
                                JsonObject ch = be.getValue().getAsJsonObject();
                                Channel[] trio = new Channel[3];
                                trio[0] = channel(ch, "rotation");
                                trio[1] = channel(ch, "position");
                                trio[2] = channel(ch, "scale");
                                if (trio[0] != null || trio[1] != null || trio[2] != null) {
                                    clip.bones.put(bi, trio);
                                }
                            }
                        }
                        clips.put(clip.name, clip);
                    }
                }
                // foot / height 以真实几何为准，不信 json 里的预估值：
                // 转换器给猪无戒写了 foot=2.39，但它的盒子最低点就在 y=0，照抄会让它悬空。
                float yMin = Float.MAX_VALUE;
                float yMax = -Float.MAX_VALUE;
                for (Bone bone : bones) {
                    for (Cube c : bone.cubes) {
                        yMin = Math.min(yMin, Math.min(c.min[1], c.max[1]));
                        yMax = Math.max(yMax, Math.max(c.min[1], c.max[1]));
                    }
                    for (Poly p : bone.polys) {
                        for (int k = 0; k < 4; k++) {
                            yMin = Math.min(yMin, p.v[k * 3 + 1]);
                            yMax = Math.max(yMax, p.v[k * 3 + 1]);
                        }
                    }
                }
                if (yMin == Float.MAX_VALUE) {
                    yMin = foot;
                    yMax = foot + height;
                } else {
                    foot = yMin;
                    height = yMax - yMin;
                }
                return new RigModel(bones, index, clips, texW, texH, foot, height);
            }
        } catch (Exception ex) {
            return null;
        }
    }

    @Nullable
    private static Channel channel(JsonObject parent, String key) {
        if (!parent.has(key)) {
            return null;
        }
        JsonArray arr = parent.getAsJsonArray(key);
        int n = arr.size();
        float[] time = new float[n];
        float[][] val = new float[n][3];
        byte[] interp = new byte[n];
        for (int i = 0; i < n; i++) {
            JsonArray row = arr.get(i).getAsJsonArray();
            time[i] = row.get(0).getAsFloat();
            val[i][0] = row.get(1).getAsFloat();
            val[i][1] = row.get(2).getAsFloat();
            val[i][2] = row.get(3).getAsFloat();
            interp[i] = (byte) row.get(4).getAsInt();
        }
        return new Channel(time, val, interp);
    }

    private static float[] vec3(JsonArray a) {
        if (a == null) {
            return new float[3];
        }
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    private static float[] vec4(JsonArray a) {
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(),
                a.get(2).getAsFloat(), a.get(3).getAsFloat()};
    }
}
