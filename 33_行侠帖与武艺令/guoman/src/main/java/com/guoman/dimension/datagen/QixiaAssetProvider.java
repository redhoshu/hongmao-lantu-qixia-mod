package com.guoman.dimension.datagen;

import com.google.common.hash.Hashing;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 卷二素材（方案附录 B 的资源清单）。
 *
 * <p>这一版的贴图全部是<b>程序化色块</b>：七把剑按身份色画斜刃、二十一件信物按类别画三种轮廓、
 * 七个身份各一张侠装图层、五张方块、七张实体。目的不是"最终美术"，而是让第一次进游戏时
 * 每件东西都能一眼分清——剑是红的还是青的、这件信物是心印还是残片。
 *
 * <p>同时产出维度与七个群系 JSON：一个"一环七域"的地图不需要复杂地形，
 * 用 {@code multi_noise} 的七个参数点铺满，靠配色区分七域就够了。
 */
public final class QixiaAssetProvider implements DataProvider {

    private static final int[][] BIOME_COLORS = {
            // sky, fog
            {0xFFD9A0, 0xFFE7C4},  // 火枫林
            {0xCFE9F7, 0xEAF6FD},  // 玉蟾雪山
            {0xE3C7E8, 0xF0DFF3},  // 紫云渡
            {0xE8CE8A, 0xF3E2B6},  // 奔雷谷
            {0xC9E8D2, 0xE2F5E8},  // 雨花药谷
            {0xBFD9C4, 0xDDF0E2},  // 青光林
            {0xD8D4EC, 0xEDEAF7}   // 旋风山庄
    };

    private static final String[] BIOME_IDS = {
            "qixia_fire_maple", "qixia_jade_snow", "qixia_purple_crossing", "qixia_thunder_valley",
            "qixia_rain_flora", "qixia_azure_wood", "qixia_whirl_villa"
    };

    /**
     * 七剑 16×16 竖版贴图（对照参考图 IMG_0090.JPG 一比一压形）。
     *
     * <p>每把剑在 16 格内独立定形：刃型（直刃 / 锥刃 / 收腰刃 / 厚背刃）、
     * 护手造型（方回纹 / 月牙嵌宝 / 圆环 / 卷云 / 牛角 / 尖翘十字 / 绿叶十字）、
     * 缠柄配色与柄头形式都按参考图拆分，不再共用一套骨架。
     *
     * <p>每组 11 个色值：刃主 / 刃高光 / 刃中 / 刃暗边 / 刃尖；
     * 护手主 / 护手暗；缠柄主 / 缠柄暗；柄头；护手宝石（0 无）。
     * 造型编号由数组下标外的身份在 {@link #swordTexture} 里分派。
     */
    private static final Map<QixiaIdentity, int[]> SWORD_PALETTE = Map.ofEntries(
            // 长虹剑：橙红直刃，白钢刃口，方回纹护手（左右卷角），黄棕斜缠柄，金圆柄头
            Map.entry(QixiaIdentity.HONGMAO, new int[]{
                    0xE85018, 0xFFF0E8, 0xF88A38, 0x8C2A0C, 0x5C1A08,
                    0xD85A18, 0x7C2E0C, 0xE0B048, 0x8C5E22, 0xE8B830, 0x000000}),
            // 冰魄剑：冰蓝细长锥刃，月牙上挑护手嵌青蓝宝石，蓝紫缠柄圆珠尾
            Map.entry(QixiaIdentity.LANTU, new int[]{
                    0xBEE8F2, 0xF2FCFF, 0x8CC8DC, 0x4E8CA4, 0x2E5C70,
                    0x5A62B0, 0x2E3468, 0x4A5096, 0x262A5C, 0x5A62B0, 0x9CECF0}),
            // 紫云剑：银白紫调直刃，圆环护手（环心粉宝珠），深紫缠柄圆珠尾
            Map.entry(QixiaIdentity.SHALI, new int[]{
                    0xE4DEEE, 0xFFFCFF, 0xC8BEDC, 0x8C74A6, 0x5E4470,
                    0xB8A8D0, 0x6C588C, 0x5C3680, 0x341C4C, 0x5C3680, 0xFF78D2}),
            // 雨花剑：银白直刃近柄微收腰，左右卷云头护手，蓝缠柄圆尾珠
            Map.entry(QixiaIdentity.DOUDOU, new int[]{
                    0xE8EEF2, 0xFCFEFF, 0xC6D6DE, 0x8A9CA6, 0x4E5E68,
                    0x4EA6D2, 0x246890, 0x3E8ABE, 0x1E4E74, 0x4EA6D2, 0x000000}),
            // 奔雷剑：金黄厚背宽刃（中脊橙棕），牛角左右外挑护手，棕缠柄圆尾
            Map.entry(QixiaIdentity.DABEN, new int[]{
                    0xF2C22E, 0xFFE878, 0xC8781E, 0x8A5810, 0x4E3008,
                    0xEAB426, 0x8A5A0C, 0x9A5E26, 0x4E2E10, 0x9A5E26, 0x000000}),
            // 青光剑：冷蓝银直刃近柄收腰，平直十字护手两端上翘，蓝缠柄圆尾
            Map.entry(QixiaIdentity.TIAOTIAO, new int[]{
                    0xD4E2EC, 0xFCFEFF, 0xAEC8DC, 0x6E94AC, 0x3A5E74,
                    0x3E88B0, 0x1E4E6C, 0x3678A0, 0x1A3C58, 0x3678A0, 0x000000}),
            // 旋风剑：银白直刃近柄收腰，绿叶十字护手（柄根菱形绿饰），绿缠柄金圆珠
            Map.entry(QixiaIdentity.DADA, new int[]{
                    0xEAECEE, 0xFFFFFF, 0xC6CCD0, 0x9AA2A6, 0x5E666C,
                    0x4C9246, 0x265024, 0x46803C, 0x22421E, 0xE8C838, 0x000000})
    );

    private final PackOutput output;

    public QixiaAssetProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
        Path data = output.getOutputFolder(PackOutput.Target.DATA_PACK);
        try {
            Path itemTex = assets.resolve("guoman/textures/item");
            Path blockTex = assets.resolve("guoman/textures/block");
            Path modelTex = assets.resolve("guoman/textures/models/armor");
            Path entityTex = assets.resolve("guoman/textures/entity/qixia");
            Path itemModel = assets.resolve("guoman/models/item");
            Path blockModel = assets.resolve("guoman/models/block");
            Path blockstate = assets.resolve("guoman/blockstates");
            Path loot = data.resolve("guoman/loot_table/blocks");

            // ---- 七剑 + 21 信物 + 7 侠装图标
            for (QixiaIdentity identity : QixiaIdentity.all()) {
                // v16.1：七剑改用手工 OBJ 模型（neoforge:obj + 128×128 图集），
                // 这里不再生成 16×16 平面图标与 generated 模型，否则 runData 会把它们盖回去。
                writePng(cache, itemTex.resolve(identity.raimentItemId() + ".png"), raimentIcon(identity));
                writeJson(cache, itemModel.resolve(identity.raimentItemId() + ".json"),
                        generated(identity.raimentItemId()));
                writePng(cache, modelTex.resolve(identity.armorMaterialId() + "_layer_1.png"),
                        armorLayer(identity));
                for (String kind : QixiaItems.TOKEN_KINDS) {
                    String id = identity.tokenItemId(kind);
                    writePng(cache, itemTex.resolve(id + ".png"), tokenTexture(identity, kind));
                    writeJson(cache, itemModel.resolve(id + ".json"), generated(id));
                }
            }

            // ---- 通用道具图标
            writePng(cache, itemTex.resolve("qixia_xixin_dan.png"), pillTexture(0xFFF2E3C4, 0xFFB08A5E));
            writeJson(cache, itemModel.resolve("qixia_xixin_dan.json"), generated("qixia_xixin_dan"));
            writePng(cache, itemTex.resolve("qixia_wudao_stone.png"), stoneTexture(0xFFBFD8E8, 0xFF6E8FA8));
            writeJson(cache, itemModel.resolve("qixia_wudao_stone.json"), generated("qixia_wudao_stone"));
            writePng(cache, itemTex.resolve("qixia_ambush_relic.png"), shardTexture(0xFFB04A4A, 0xFF6E2A2A));
            writeJson(cache, itemModel.resolve("qixia_ambush_relic.json"), generated("qixia_ambush_relic"));
            writePng(cache, itemTex.resolve("qixia_wheel.png"), wheelTexture());
            writeJson(cache, itemModel.resolve("qixia_wheel.json"), generated("qixia_wheel"));
            writePng(cache, itemTex.resolve("qixia_yulin_whistle.png"), whistleTexture());
            writeJson(cache, itemModel.resolve("qixia_yulin_whistle.json"), generated("qixia_yulin_whistle"));
            writePng(cache, itemTex.resolve("qixia_map.png"), atlasTexture());
            writeJson(cache, itemModel.resolve("qixia_map.json"), generated("qixia_map"));
            writePng(cache, itemTex.resolve("qixia_mirror.png"), mirrorTexture());
            writeJson(cache, itemModel.resolve("qixia_mirror.json"), generated("qixia_mirror"));

            // ---- 五方块
            // 传送门改成下界门那种"整面紫色薄片"模型 + 32 帧动画贴图，是手写资产，
            // 这里不再生成，否则 runData 会把模型和贴图盖回旧的迷你门方块。
            writeBlock(cache, blockTex, blockModel, blockstate, loot, "qixia_rift", riftTexture(), true);
            writeBlock(cache, blockTex, blockModel, blockstate, loot, "qixia_altar", altarTexture(), false);
            writeBlock(cache, blockTex, blockModel, blockstate, loot, "qixia_gate", gateTexture(), true);
            writeBlock(cache, blockTex, blockModel, blockstate, loot, "qixia_arena_core", arenaTexture(), false);

            // ---- 四个配方：接引台 / 七侠令 / 洗心丹 / 悟道石
            Path recipe = data.resolve("guoman/recipe");
            writeJson(cache, recipe.resolve("qixia_altar.json"), """
                    {
                      "type": "minecraft:crafting_shaped",
                      "pattern": ["GSG", "SES", "GSG"],
                      "key": {
                        "G": { "item": "minecraft:gold_ingot" },
                        "S": { "item": "minecraft:stone_bricks" },
                        "E": { "item": "minecraft:emerald" }
                      },
                      "result": { "id": "guoman:qixia_altar", "count": 1 }
                    }
                    """);
            writeJson(cache, recipe.resolve("qixia_wheel.json"), """
                    {
                      "type": "minecraft:crafting_shapeless",
                      "ingredients": [
                        { "item": "minecraft:compass" },
                        { "item": "minecraft:paper" },
                        { "item": "minecraft:emerald" }
                      ],
                      "result": { "id": "guoman:qixia_wheel", "count": 1 }
                    }
                    """);
            writeJson(cache, recipe.resolve("qixia_xixin_dan.json"), """
                    {
                      "type": "minecraft:crafting_shapeless",
                      "ingredients": [
                        { "item": "minecraft:sugar" },
                        { "item": "minecraft:glowstone_dust" },
                        { "item": "minecraft:amethyst_shard" }
                      ],
                      "result": { "id": "guoman:qixia_xixin_dan", "count": 2 }
                    }
                    """);
            writeJson(cache, recipe.resolve("qixia_wudao_stone.json"), """
                    {
                      "type": "minecraft:crafting_shaped",
                      "pattern": ["CLC", "LAL", "CLC"],
                      "key": {
                        "C": { "item": "minecraft:cobblestone" },
                        "L": { "item": "minecraft:lapis_lazuli" },
                        "A": { "item": "minecraft:amethyst_shard" }
                      },
                      "result": { "id": "guoman:qixia_wudao_stone", "count": 1 }
                    }
                    """);
            writeJson(cache, recipe.resolve("qixia_map.json"), """
                    {
                      "type": "minecraft:crafting_shapeless",
                      "category": "misc",
                      "group": "qixia_atlas",
                      "ingredients": [
                        { "item": "minecraft:paper" },
                        { "item": "minecraft:paper" },
                        { "item": "minecraft:paper" },
                        { "item": "minecraft:ink_sac" },
                        { "item": "minecraft:gold_ingot" },
                        { "item": "minecraft:amethyst_shard" }
                      ],
                      "result": { "id": "guoman:qixia_map", "count": 1 }
                    }
                    """);
            writeJson(cache, recipe.resolve("qixia_mirror.json"), """
                    {
                      "type": "minecraft:crafting_shapeless",
                      "ingredients": [
                        { "item": "minecraft:amethyst_shard" },
                        { "item": "minecraft:amethyst_shard" },
                        { "item": "minecraft:gold_ingot" },
                        { "item": "minecraft:gold_ingot" },
                        { "item": "minecraft:glass" }
                      ],
                      "result": { "id": "guoman:qixia_mirror", "count": 1 }
                    }
                    """);

            // ---- 七张实体贴图
            writePng(cache, entityTex.resolve("qixia_lou_luo.png"), beastTexture(0xFF6E4A3A, 0xFF3A241C));
            writePng(cache, entityTex.resolve("qixia_ying_wei.png"), beastTexture(0xFF3F3F55, 0xFF1C1C2A));
            writePng(cache, entityTex.resolve("qixia_zhu_wujie.png"), beastTexture(0xFFD9A0A0, 0xFF7A3A3A));
            writePng(cache, entityTex.resolve("qixia_niu_xuanfeng.png"), beastTexture(0xFF7A5A3A, 0xFF3A2A18));
            writePng(cache, entityTex.resolve("qixia_hei_xiaohu.png"), beastTexture(0xFF5A5A6E, 0xFF1E1E28));
            writePng(cache, entityTex.resolve("qixia_heart_tiger.png"), beastTexture(0xFF7A1E1E, 0xFF200808));
            writePng(cache, entityTex.resolve("qixia_qilin.png"), beastTexture(0xFFEDE3C8, 0xFFB8A470));

            // ---- 维度与群系
            Path dimensionType = data.resolve("guoman/dimension_type");
            Path dimension = data.resolve("guoman/dimension");
            Path biome = data.resolve("guoman/worldgen/biome");
            writeJson(cache, dimensionType.resolve("qixia.json"), dimensionTypeJson());
            writeJson(cache, dimension.resolve("qixia.json"), dimensionJson());
            for (int i = 0; i < BIOME_IDS.length; i++) {
                writeJson(cache, biome.resolve(BIOME_IDS[i] + ".json"), biomeJson(BIOME_IDS[i], BIOME_COLORS[i]));
            }
        } catch (IOException e) {
            throw new RuntimeException("七侠次元素材生成失败", e);
        }
        GuomanMod.LOGGER.info("[七侠] 已生成 7 剑 / 21 信物 / 7 侠装 / 5 方块 / 7 实体贴图与 1 维度 7 群系");
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public String getName() {
        return "Guoman Qixia Assets";
    }

    // ------------------------------------------------------------------ 方块

    private static void writeBlock(CachedOutput cache, Path blockTex, Path blockModel, Path blockstate,
                                   Path loot, String id, BufferedImage texture, boolean noLoot)
            throws IOException {
        writePng(cache, blockTex.resolve(id + ".png"), texture);
        writeJson(cache, blockModel.resolve(id + ".json"), """
                {
                  "parent": "minecraft:block/cube_all",
                  "textures": { "all": "guoman:block/%s" }
                }
                """.formatted(id));
        writeJson(cache, blockstate.resolve(id + ".json"), """
                { "variants": { "": { "model": "guoman:block/%s" } } }
                """.formatted(id));
        if (!noLoot && !id.contains("portal") && !id.contains("rift")) {
            writeJson(cache, loot.resolve(id + ".json"), selfLoot(id));
        }
    }

    // ------------------------------------------------------------------ 贴图

    /**
     * 竖版剑贴图：按身份逐剑定形，16×16 内对照参考图压轮廓。
     *
     * <p>行位约定：y=0 剑尖；y=1~9 刃身；y=10~11 护手；y=12~14 缠柄；y=15 柄头。
     * 每把剑的刃宽、收腰位置、护手横臂跨度、尖角/卷云/圆环形式都单独画。
     */
    private static BufferedImage swordTexture(QixiaIdentity identity) {
        int[] c = SWORD_PALETTE.get(identity);
        int blade = 0xFF000000 | c[0];
        int shine = 0xFF000000 | c[1];
        int mid = 0xFF000000 | c[2];
        int edge = 0xFF000000 | c[3];
        int tip = 0xFF000000 | c[4];
        int guard = 0xFF000000 | c[5];
        int guardD = 0xFF000000 | c[6];
        int grip = 0xFF000000 | c[7];
        int gripD = 0xFF000000 | c[8];
        int pommel = 0xFF000000 | c[9];
        int gem = c[10];
        int outline = 0xFF181818;

        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        switch (identity) {
            case HONGMAO -> drawChanghong(img, outline, tip, shine, mid, blade, edge, guard, guardD, grip, gripD, pommel);
            case LANTU -> drawBingpo(img, outline, tip, shine, mid, blade, edge, guard, guardD, grip, gripD, pommel, gem);
            case SHALI  -> drawZiyun(img, outline, tip, shine, mid, blade, edge, guard, guardD, grip, gripD, pommel, gem);
            case DOUDOU -> drawYuhua(img, outline, tip, shine, mid, blade, edge, guard, guardD, grip, gripD, pommel);
            case DABEN  -> drawBenlei(img, outline, tip, shine, mid, blade, edge, guard, guardD, grip, gripD, pommel);
            case TIAOTIAO -> drawQingguang(img, outline, tip, shine, mid, blade, edge, guard, guardD, grip, gripD, pommel);
            case DADA   -> drawXuanfeng(img, outline, tip, shine, mid, blade, edge, guard, guardD, grip, gripD, pommel);
        }
        return img;
    }

    /** 长虹剑：橙红直刃，白钢刃口；方回纹护手左右卷角；黄棕斜缠柄；金圆柄头。 */
    private static void drawChanghong(BufferedImage img, int outline, int tip, int shine, int mid,
                                      int blade, int edge, int guard, int guardD, int grip, int gripD, int pommel) {
        // 刃身 y=0..9，中心 x=8，刃宽三列（7,8,9）
        img.setRGB(8, 0, tip);
        img.setRGB(7, 1, outline); img.setRGB(8, 1, shine); img.setRGB(9, 1, outline);
        for (int y = 2; y <= 9; y++) {
            img.setRGB(6, y, outline);
            img.setRGB(7, y, shine);    // 左白钢刃口高光
            img.setRGB(8, y, blade);     // 橙红刃身
            img.setRGB(9, y, mid);       // 右渐亮
            img.setRGB(10, y, outline);
        }
        // 护手 y=10：方形横臂，左右各出一格卷角；y=11 中央护根
        img.setRGB(4, 10, guard); img.setRGB(5, 10, guardD); img.setRGB(6, 10, guard);
        img.setRGB(7, 10, guard); img.setRGB(8, 10, guardD); img.setRGB(9, 10, guard);
        img.setRGB(10, 10, guardD); img.setRGB(11, 10, guard);
        img.setRGB(5, 11, guard); img.setRGB(6, 11, guardD); img.setRGB(7, 11, guard);
        img.setRGB(8, 11, guard); img.setRGB(9, 11, guardD); img.setRGB(10, 11, guard);
        // 斜缠柄 y=12..14
        img.setRGB(7, 12, gripD); img.setRGB(8, 12, grip);
        img.setRGB(7, 13, grip);  img.setRGB(8, 13, gripD);
        img.setRGB(7, 14, gripD); img.setRGB(8, 14, grip);
        // 金圆柄头
        img.setRGB(7, 15, pommel); img.setRGB(8, 15, pommel);
    }

    /** 冰魄剑：冰蓝细长锥刃；月牙上挑护手嵌青蓝宝石；蓝紫缠柄圆珠尾。 */
    private static void drawBingpo(BufferedImage img, int outline, int tip, int shine, int mid,
                                   int blade, int edge, int guard, int guardD, int grip, int gripD, int pommel, int gem) {
        // 锥刃：y=0 单点，y=1..2 两列，y=3..9 三列但整体偏窄
        img.setRGB(8, 0, tip);
        img.setRGB(8, 1, shine);
        img.setRGB(7, 2, outline); img.setRGB(8, 2, shine); img.setRGB(9, 2, outline);
        for (int y = 3; y <= 9; y++) {
            img.setRGB(7, y, outline);
            img.setRGB(7, y, shine);
            img.setRGB(8, y, blade);
            img.setRGB(9, y, mid);
            img.setRGB(10, y, outline);
        }
        // 月牙护手：左右翼在 y=10 上挑（5,10 / 10,10），翼根 y=11 外扩
        img.setRGB(4, 11, guard); img.setRGB(5, 10, guard); img.setRGB(6, 10, guardD);
        img.setRGB(9, 10, guardD); img.setRGB(10, 10, guard); img.setRGB(11, 11, guard);
        img.setRGB(6, 11, guard); img.setRGB(7, 11, guard);
        img.setRGB(9, 11, guard); img.setRGB(10, 11, guard);
        img.setRGB(8, 11, 0xFF000000 | gem); // 中央嵌宝
        // 缠柄
        img.setRGB(7, 12, gripD); img.setRGB(8, 12, grip);
        img.setRGB(7, 13, grip);  img.setRGB(8, 13, gripD);
        img.setRGB(7, 14, gripD); img.setRGB(8, 14, grip);
        img.setRGB(7, 15, pommel); img.setRGB(8, 15, pommel);
    }

    /** 紫云剑：银白紫调直刃；圆环护手（环心粉宝珠）；深紫缠柄圆珠尾。 */
    private static void drawZiyun(BufferedImage img, int outline, int tip, int shine, int mid,
                                  int blade, int edge, int guard, int guardD, int grip, int gripD, int pommel, int gem) {
        img.setRGB(8, 0, tip);
        img.setRGB(7, 1, outline); img.setRGB(8, 1, shine); img.setRGB(9, 1, outline);
        for (int y = 2; y <= 9; y++) {
            img.setRGB(6, y, outline);
            img.setRGB(7, y, shine);
            img.setRGB(8, y, blade);
            img.setRGB(9, y, mid);
            img.setRGB(10, y, outline);
        }
        // 圆环护手：外圈 y=10 左右环肩，y=11 左右环底，中央留环心嵌宝珠
        img.setRGB(4, 10, guard); img.setRGB(5, 10, guardD);
        img.setRGB(10, 10, guardD); img.setRGB(11, 10, guard);
        img.setRGB(4, 11, guard); img.setRGB(5, 11, guard);
        img.setRGB(10, 11, guard); img.setRGB(11, 11, guard);
        img.setRGB(6, 11, guardD); img.setRGB(7, 11, guardD);
        img.setRGB(9, 11, guardD);
        img.setRGB(8, 11, 0xFF000000 | gem);
        // 缠柄
        img.setRGB(7, 12, gripD); img.setRGB(8, 12, grip);
        img.setRGB(7, 13, grip);  img.setRGB(8, 13, gripD);
        img.setRGB(7, 14, gripD); img.setRGB(8, 14, grip);
        img.setRGB(7, 15, pommel); img.setRGB(8, 15, pommel);
    }

    /** 雨花剑：银白直刃近柄微收腰；左右卷云头护手；蓝缠柄圆尾珠。 */
    private static void drawYuhua(BufferedImage img, int outline, int tip, int shine, int mid,
                                 int blade, int edge, int guard, int guardD, int grip, int gripD, int pommel) {
        img.setRGB(8, 0, tip);
        img.setRGB(7, 1, outline); img.setRGB(8, 1, shine); img.setRGB(9, 1, outline);
        for (int y = 2; y <= 8; y++) {
            img.setRGB(6, y, outline);
            img.setRGB(7, y, shine);
            img.setRGB(8, y, blade);
            img.setRGB(9, y, mid);
            img.setRGB(10, y, outline);
        }
        // 近柄收腰：y=9 刃身向内收一列
        img.setRGB(7, 9, outline); img.setRGB(8, 9, blade); img.setRGB(9, 9, outline);
        // 卷云护手：y=10 横臂，y=11 左右卷云头外扩
        img.setRGB(5, 10, guard); img.setRGB(6, 10, guardD); img.setRGB(7, 10, guard);
        img.setRGB(8, 10, guard); img.setRGB(9, 10, guardD); img.setRGB(10, 10, guard);
        img.setRGB(4, 11, guard); img.setRGB(5, 11, guardD);
        img.setRGB(10, 11, guardD); img.setRGB(11, 11, guard);
        img.setRGB(6, 11, guard); img.setRGB(9, 11, guard);
        // 缠柄
        img.setRGB(7, 12, gripD); img.setRGB(8, 12, grip);
        img.setRGB(7, 13, grip);  img.setRGB(8, 13, gripD);
        img.setRGB(7, 14, gripD); img.setRGB(8, 14, grip);
        img.setRGB(7, 15, pommel); img.setRGB(8, 15, pommel);
    }

    /** 奔雷剑：金黄厚背宽刃，中脊橙棕；牛角左右外挑护手；棕缠柄圆尾。 */
    private static void drawBenlei(BufferedImage img, int outline, int tip, int shine, int mid,
                                   int blade, int edge, int guard, int guardD, int grip, int gripD, int pommel) {
        // 厚背宽刃：y=0 尖，y=1 三列，y=2..9 五列（6..10）
        img.setRGB(8, 0, tip);
        img.setRGB(7, 1, outline); img.setRGB(8, 1, shine); img.setRGB(9, 1, outline);
        for (int y = 2; y <= 9; y++) {
            img.setRGB(5, y, outline);
            img.setRGB(6, y, shine);    // 左金高光
            img.setRGB(7, y, edge);     // 中脊暗橙棕
            img.setRGB(8, y, edge);
            img.setRGB(9, y, blade);    // 右金刃
            img.setRGB(10, y, outline);
        }
        // 牛角护手：y=10 牛角尖外挑到 4/11，y=11 横臂内收
        img.setRGB(4, 10, guard); img.setRGB(5, 10, guardD);
        img.setRGB(10, 10, guardD); img.setRGB(11, 10, guard);
        img.setRGB(5, 11, guard); img.setRGB(6, 11, guard);
        img.setRGB(9, 11, guard); img.setRGB(10, 11, guard);
        img.setRGB(7, 11, guardD); img.setRGB(8, 11, guardD);
        // 缠柄
        img.setRGB(7, 12, gripD); img.setRGB(8, 12, grip);
        img.setRGB(7, 13, grip);  img.setRGB(8, 13, gripD);
        img.setRGB(7, 14, gripD); img.setRGB(8, 14, grip);
        img.setRGB(7, 15, pommel); img.setRGB(8, 15, pommel);
    }

    /** 青光剑：冷蓝银直刃近柄收腰；平直十字护手两端上翘；蓝缠柄圆尾。 */
    private static void drawQingguang(BufferedImage img, int outline, int tip, int shine, int mid,
                                      int blade, int edge, int guard, int guardD, int grip, int gripD, int pommel) {
        img.setRGB(8, 0, tip);
        img.setRGB(7, 1, outline); img.setRGB(8, 1, shine); img.setRGB(9, 1, outline);
        for (int y = 2; y <= 8; y++) {
            img.setRGB(6, y, outline);
            img.setRGB(7, y, shine);
            img.setRGB(8, y, blade);
            img.setRGB(9, y, mid);
            img.setRGB(10, y, outline);
        }
        img.setRGB(7, 9, outline); img.setRGB(8, 9, blade); img.setRGB(9, 9, outline);
        // 十字护手：y=10 横臂两端上翘（5,10 / 10,10 尖），y=11 平直横臂
        img.setRGB(5, 10, guard); img.setRGB(6, 10, guard); img.setRGB(7, 10, guardD);
        img.setRGB(8, 10, guardD); img.setRGB(9, 10, guard); img.setRGB(10, 10, guard);
        img.setRGB(5, 11, guardD); img.setRGB(6, 11, guard); img.setRGB(7, 11, guard);
        img.setRGB(8, 11, guard); img.setRGB(9, 11, guard); img.setRGB(10, 11, guardD);
        // 缠柄
        img.setRGB(7, 12, gripD); img.setRGB(8, 12, grip);
        img.setRGB(7, 13, grip);  img.setRGB(8, 13, gripD);
        img.setRGB(7, 14, gripD); img.setRGB(8, 14, grip);
        img.setRGB(7, 15, pommel); img.setRGB(8, 15, pommel);
    }

    /** 旋风剑：银白直刃近柄收腰；绿叶十字护手（柄根菱形绿饰）；绿缠柄金圆珠。 */
    private static void drawXuanfeng(BufferedImage img, int outline, int tip, int shine, int mid,
                                    int blade, int edge, int guard, int guardD, int grip, int gripD, int pommel) {
        img.setRGB(8, 0, tip);
        img.setRGB(7, 1, outline); img.setRGB(8, 1, shine); img.setRGB(9, 1, outline);
        for (int y = 2; y <= 8; y++) {
            img.setRGB(6, y, outline);
            img.setRGB(7, y, shine);
            img.setRGB(8, y, blade);
            img.setRGB(9, y, mid);
            img.setRGB(10, y, outline);
        }
        img.setRGB(7, 9, outline); img.setRGB(8, 9, blade); img.setRGB(9, 9, outline);
        // 柄根菱形绿饰（y=9 与护手之间）
        img.setRGB(8, 9, guard);
        // 绿叶十字护手：y=10 菱形尖 + 横臂，y=11 平直横臂
        img.setRGB(7, 10, guardD); img.setRGB(8, 10, guard); img.setRGB(9, 10, guardD);
        img.setRGB(5, 11, guard); img.setRGB(6, 11, guard); img.setRGB(7, 11, guardD);
        img.setRGB(8, 11, guardD); img.setRGB(9, 11, guard); img.setRGB(10, 11, guard);
        // 缠柄
        img.setRGB(7, 12, gripD); img.setRGB(8, 12, grip);
        img.setRGB(7, 13, grip);  img.setRGB(8, 13, gripD);
        img.setRGB(7, 14, gripD); img.setRGB(8, 14, grip);
        // 金圆珠柄头
        img.setRGB(7, 15, pommel); img.setRGB(8, 15, pommel);
    }

    private static BufferedImage tokenTexture(QixiaIdentity identity, String kind) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int base = 0xFF000000 | identity.color();
        int light = lighten(identity.color(), 0.5);
        int dark = darken(identity.color(), 0.4);
        switch (kind) {
            case QixiaItems.KIND_SUISHEN -> {
                // 圆佩：随身物
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        double d = Math.sqrt((x - 7.5) * (x - 7.5) + (y - 7.5) * (y - 7.5));
                        if (d < 5.0) {
                            img.setRGB(x, y, d < 2.2 ? light : base);
                        } else if (d < 6.0) {
                            img.setRGB(x, y, dark);
                        }
                    }
                }
            }
            case QixiaItems.KIND_CANPIAN -> {
                // 断刃：兵器残片
                for (int i = 1; i <= 9; i++) {
                    img.setRGB(4 + i, 13 - i, base);
                    img.setRGB(5 + i, 13 - i, light);
                }
                img.setRGB(4, 12, dark);
                img.setRGB(5, 13, dark);
            }
            default -> {
                // 心印：菱形宝石 + 内芯
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        int d = Math.abs(x - 8) + Math.abs(y - 8);
                        if (d <= 5) {
                            img.setRGB(x, y, d <= 2 ? light : base);
                        } else if (d == 6) {
                            img.setRGB(x, y, dark);
                        }
                    }
                }
            }
        }
        return img;
    }

    private static BufferedImage raimentIcon(QixiaIdentity identity) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int base = 0xFF000000 | identity.color();
        int light = lighten(identity.color(), 0.35);
        int dark = darken(identity.color(), 0.45);
        for (int y = 3; y <= 14; y++) {
            int left = 3 + Math.max(0, (y - 3) / 3);
            int right = 12 - Math.max(0, (y - 3) / 3);
            for (int x = left; x <= right; x++) {
                img.setRGB(x, y, (x == left || x == right) ? dark : base);
            }
        }
        // 前襟
        for (int y = 4; y <= 12; y++) {
            img.setRGB(8, y, light);
            img.setRGB(9, y, light);
        }
        return img;
    }

    /**
     * 人形护甲层（64×32）。旧版把整张图全部涂成同一个色，穿上去就是"一块色橡皮",
     * 看不出领口、袖子、腰带。现在按 vanilla 人形 UV 分区画：
     * 头 0..32/0..16（脸部留空）、身 16..40/16..32、右臂 40..56/16..32、右腿 0..16/16..32，
     * 其余全透明；再压深色前襟、金线腰带、袖口与云纹，远看是件衣裳而不是色块。
     */
    private static BufferedImage armorLayer(QixiaIdentity identity) {
        BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        int base = 0xFF000000 | identity.color();
        int light = lighten(identity.color(), 0.3);
        int dark = darken(identity.color(), 0.35);
        int deep = darken(identity.color(), 0.55);
        int gold = 0xFFC79A3A;

        // 头：只画"帽壳"，脸（8..16, 8..16）留空露出皮肤
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 32; x++) {
                boolean face = x >= 8 && x < 16 && y >= 8 && y < 16;
                if (face) {
                    continue;
                }
                int color = base;
                if (y == 0 || y == 7) {
                    color = light;
                } else if (y >= 12 && y < 15) {
                    color = dark;
                }
                img.setRGB(x, y, color);
            }
        }

        // 身：16..40 横向是四张面（左/前/右/后），前胸在 20..28
        for (int y = 16; y < 32; y++) {
            for (int x = 16; x < 40; x++) {
                int color = base;
                int front = x - 20;
                if (y == 16) {
                    color = light;                 // 肩线
                } else if (y == 30 || y == 31) {
                    color = deep;                  // 下摆
                } else if (front >= 3 && front <= 4) {
                    color = y >= 26 ? gold : dark; // 前襟竖条，腰间转金
                } else if (y == 24) {
                    color = gold;                  // 腰带
                } else if ((x + y) % 11 == 0) {
                    color = light;                 // 云纹点缀
                }
                img.setRGB(x, y, color);
            }
        }

        // 右臂：40..56，左右臂共用这张 UV
        for (int y = 16; y < 32; y++) {
            for (int x = 40; x < 56; x++) {
                int color = base;
                if (y <= 17) {
                    color = light;                 // 肩头
                } else if (y >= 28) {
                    color = deep;                  // 袖口
                } else if (y == 27) {
                    color = gold;                  // 袖缘
                }
                img.setRGB(x, y, color);
            }
        }

        // 右腿：0..16（与身体左半共处一张图，靠 UV 区分）
        for (int y = 16; y < 32; y++) {
            for (int x = 0; x < 16; x++) {
                int color = base;
                if (y >= 29) {
                    color = deep;                  // 靴口
                } else if (y == 28) {
                    color = gold;
                }
                img.setRGB(x, y, color);
            }
        }
        return img;
    }

    private static BufferedImage portalTexture() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                double cx = x - 7.5;
                double cy = y - 7.5;
                double d = Math.sqrt(cx * cx + cy * cy);
                double a = Math.atan2(cy, cx);
                int color;
                if (d > 7.2) {
                    color = 0;
                } else if (((int) Math.floor((a + Math.PI) / (Math.PI / 5)) % 2) == 0) {
                    color = d < 3.0 ? 0xFFE0C6FF : 0xFF9A5AE0;
                } else {
                    color = d < 3.0 ? 0xFF9A5AE0 : 0xFF4A1E80;
                }
                img.setRGB(x, y, color);
            }
        }
        return img;
    }

    private static BufferedImage riftTexture() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int dx = Math.abs(x - 8);
                int color = 0;
                if (dx < 2) {
                    color = dx == 0 ? 0xFFF0C6FF : 0xFFB04AE0;
                } else if (dx < 4) {
                    color = 0xCC7A2AA0;
                } else if (dx < 6 && (x + y) % 3 == 0) {
                    color = 0x99C060F0;
                }
                img.setRGB(x, y, color);
            }
        }
        return img;
    }

    private static BufferedImage altarTexture() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean border = x == 0 || y == 0 || x == 15 || y == 15;
                int color = border ? 0xFF6E4A10 : (y % 4 == 0 ? 0xFFFFD870 : 0xFFC89A30);
                img.setRGB(x, y, color);
            }
        }
        for (int i = 4; i <= 11; i++) {
            img.setRGB(i, 8, 0xFFFFF0B0);
            img.setRGB(8, i, 0xFFFFF0B0);
        }
        return img;
    }

    private static BufferedImage gateTexture() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean frame = x < 2 || x > 13 || y < 2 || y > 13;
                img.setRGB(x, y, frame ? 0xFF2A3A5A : 0xFF5A7AB0);
            }
        }
        for (int i = 3; i <= 12; i++) {
            img.setRGB(8, i, 0xFFB0D0F0);
        }
        return img;
    }

    private static BufferedImage arenaTexture() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean border = x <= 1 || y <= 1 || x >= 14 || y >= 14;
                img.setRGB(x, y, border ? 0xFF3A0A0A : ((x + y) % 5 == 0 ? 0xFFD04A4A : 0xFF8A2A2A));
            }
        }
        return img;
    }

    private static BufferedImage pillTexture(int base, int edge) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 4; y <= 12; y++) {
            for (int x = 4; x <= 12; x++) {
                double d = Math.sqrt((x - 8) * (x - 8) + (y - 8) * (y - 8));
                if (d <= 4.2) {
                    img.setRGB(x, y, d > 3.2 ? edge : base);
                }
            }
        }
        return img;
    }

    private static BufferedImage stoneTexture(int light, int dark) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 3; y <= 13; y++) {
            for (int x = 3; x <= 13; x++) {
                img.setRGB(x, y, (x + y) % 4 == 0 ? dark : light);
            }
        }
        return img;
    }

    private static BufferedImage shardTexture(int base, int dark) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int i = 1; i <= 9; i++) {
            img.setRGB(3 + i, 13 - i, base);
            if (i % 3 == 0) {
                img.setRGB(4 + i, 13 - i, dark);
            }
        }
        return img;
    }

    private static BufferedImage wheelTexture() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                double d = Math.sqrt((x - 7.5) * (x - 7.5) + (y - 7.5) * (y - 7.5));
                if (d > 6.5 && d < 7.4) {
                    img.setRGB(x, y, 0xFFD8B040);
                }
            }
        }
        int[] colors = {0xFFE05A1E, 0xFF4FAFC4, 0xFFC64BA0, 0xFFE0A32A, 0xFFA5794E, 0xFF7FB6D8, 0xFFE8E4F2};
        for (int i = 0; i < 7; i++) {
            double angle = Math.PI * 2.0 * i / 7.0 - Math.PI / 2.0;
            int x = (int) Math.round(7.5 + Math.cos(angle) * 4.5);
            int y = (int) Math.round(7.5 + Math.sin(angle) * 4.5);
            img.setRGB(x, y, colors[i]);
            img.setRGB(x + 1, y, colors[i]);
            img.setRGB(x, y + 1, colors[i]);
        }
        return img;
    }

    private static BufferedImage whistleTexture() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int x = 3; x <= 11; x++) {
            img.setRGB(x, 9, 0xFFE8D8A0);
            img.setRGB(x, 10, 0xFFB8A470);
        }
        for (int y = 5; y <= 8; y++) {
            img.setRGB(11, y, 0xFFB8A470);
            img.setRGB(12, y, 0xFFE8D8A0);
        }
        img.setRGB(4, 8, 0xFF6E5A2A);
        return img;
    }

    /**
     * 山河图的物品图标：一幅摊开的卷轴，卷心画着同心环。
     *
     * <p>不画"书"：16×16 里书本只能分出两页，读者认不出是哪本书；
     * 卷轴 + 同心环才是这张图自己的符号——它画的本来就是五环世界。
     */
    private static BufferedImage atlasTexture() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);

        // 卷轴两端轴头（深棕），端面一点金
        for (int x = 1; x <= 14; x++) {
            img.setRGB(x, 1, 0xFF3A2A1C);
            img.setRGB(x, 2, 0xFF5A422E);
            img.setRGB(x, 13, 0xFF5A422E);
            img.setRGB(x, 14, 0xFF3A2A1C);
        }
        img.setRGB(1, 1, 0xFFC79A3A);
        img.setRGB(14, 1, 0xFFC79A3A);
        img.setRGB(1, 14, 0xFFC79A3A);
        img.setRGB(14, 14, 0xFFC79A3A);

        // 卷面，左右各压一道暗边读作微卷
        for (int y = 3; y <= 12; y++) {
            for (int x = 2; x <= 13; x++) {
                img.setRGB(x, y, 0xFFEADFC4);
            }
            img.setRGB(2, y, 0xFFD8C9A4);
            img.setRGB(13, y, 0xFFD8C9A4);
        }

        // 外环（环界）与内环（雾障）
        for (int a = 0; a < 360; a += 7) {
            double th = Math.toRadians(a);
            int px = 8 + (int) Math.round(4.2 * Math.cos(th));
            int py = 8 + (int) Math.round(4.2 * Math.sin(th));
            img.setRGB(clamp(px, 3, 12), clamp(py, 4, 12), 0xFF8A6420);
        }
        for (int a = 0; a < 360; a += 11) {
            double th = Math.toRadians(a);
            int px = 8 + (int) Math.round(2.3 * Math.cos(th));
            int py = 8 + (int) Math.round(2.3 * Math.sin(th));
            img.setRGB(clamp(px, 3, 12), clamp(py, 4, 12), 0xFF6B4F9E);
        }
        // 圆心：朱红印
        img.setRGB(8, 8, 0xFF9B3A2E);
        img.setRGB(7, 8, 0xFFC79A3A);
        img.setRGB(9, 8, 0xFFC79A3A);
        img.setRGB(8, 7, 0xFFC79A3A);
        img.setRGB(8, 9, 0xFFC79A3A);
        return img;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /**
     * 同心镜的物品图标：一把立着的手镜，镜面里是一汪紫色漩涡。
     *
     * <p>16×16 只够画三样东西：金框（圆）、紫镜面（旋）、镜柄（竖条）。
     * 镜面里点两粒亮紫当"另一边的天光"，读起来就是"照得见别处"。
     */
    private static BufferedImage mirrorTexture() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int frame = 0xFFC0912E;
        int frameHi = 0xFFE8C86A;
        int frameDk = 0xFF7E5A18;
        int glass = 0xFF3B2A6E;
        int glassDk = 0xFF241748;
        int swirl = 0xFF8A6AE0;
        int spark = 0xFFD9C8FF;

        // 镜柄：x=7..8，y=9..14，右暗左亮
        for (int y = 9; y <= 14; y++) {
            img.setRGB(7, y, y >= 13 ? frameDk : frameHi);
            img.setRGB(8, y, frameDk);
        }
        img.setRGB(7, 15, frameDk);
        img.setRGB(8, 15, frameDk);

        // 镜框：以 (8,5) 为心的圆环，r 4.9 画框、r 3.6 以内是镜面
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 16; x++) {
                double d = Math.hypot(x - 7.5, y - 4.5);
                if (d > 4.9 || d < 0.5) {
                    continue;
                }
                if (d >= 3.6) {
                    int c = d >= 4.3 ? frameDk : frame;
                    // 左上受光
                    if (x < 7 && y < 5) {
                        c = frameHi;
                    }
                    img.setRGB(x, y, c);
                }
            }
        }
        // 镜面：内圆填紫
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 16; x++) {
                double d = Math.hypot(x - 7.5, y - 4.5);
                if (d < 3.4) {
                    img.setRGB(x, y, d > 2.6 ? glassDk : glass);
                }
            }
        }
        // 漩涡：两道斜向弧
        for (int t = 0; t < 22; t++) {
            double a = Math.toRadians(t * 16.0);
            double rr = 3.0 - t * 0.11;
            int px = (int) Math.round(7.5 + rr * Math.cos(a));
            int py = (int) Math.round(4.5 + rr * Math.sin(a) * 0.8);
            if (Math.hypot(px - 7.5, py - 4.5) < 3.3) {
                img.setRGB(clamp(px, 0, 15), clamp(py, 0, 9), swirl);
            }
        }
        // 两粒反光
        img.setRGB(6, 3, spark);
        img.setRGB(9, 5, spark);
        img.setRGB(5, 5, swirl);
        return img;
    }

    private static BufferedImage beastTexture(int base, int dark) {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                img.setRGB(x, y, base);
            }
        }
        // 头部区（0–28 行）压暗，读作"有脸的那一端"
        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 64; x++) {
                img.setRGB(x, y, dark);
            }
        }
        // 两只眼
        for (int y = 8; y < 12; y++) {
            for (int x = 12; x < 20; x++) {
                img.setRGB(x, y, 0xFFFFF0A0);
                img.setRGB(x + 32, y, 0xFFFFF0A0);
            }
        }
        return img;
    }

    // ------------------------------------------------------------------ 维度 / 群系

    private static String dimensionTypeJson() {
        return """
                {
                  "ultrawarm": false,
                  "natural": true,
                  "piglin_safe": false,
                  "respawn_anchor_works": false,
                  "has_skylight": true,
                  "has_ceiling": false,
                  "coordinate_scale": 1.0,
                  "bed_works": true,
                  "has_raids": false,
                  "effects": "minecraft:overworld",
                  "min_y": -64,
                  "height": 384,
                  "logical_height": 384,
                  "infiniburn": "#minecraft:infiniburn_overworld",
                  "ambient_light": 0.08,
                  "monster_spawn_block_light_limit": 0,
                  "monster_spawn_light_level": { "type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7 }
                }
                """;
    }

    private static String dimensionJson() {
        StringBuilder entries = new StringBuilder();
        for (int i = 0; i < BIOME_IDS.length; i++) {
            entries.append("      { \"biome\": \"guoman:").append(BIOME_IDS[i]).append("\", \"parameters\": {")
                    .append("\"temperature\": ").append(0.8F - i * 0.1F).append(", ")
                    .append("\"humidity\": ").append(0.3F + i * 0.08F).append(", ")
                    .append("\"continentalness\": 0.0, \"erosion\": 0.0, \"depth\": 0.0, ")
                    .append("\"weirdness\": ").append(-0.6F + i * 0.2F).append(", \"offset\": 0.0 } }");
            if (i < BIOME_IDS.length - 1) {
                entries.append(",");
            }
            entries.append("\n");
        }
        return """
                {
                  "type": "guoman:qixia",
                  "generator": {
                    "type": "minecraft:noise",
                    "settings": "guoman:qixia_terrain",
                    "biome_source": {
                      "type": "guoman:qixia_sites",
                      "wilds": {"type":"minecraft:multi_noise","preset":"minecraft:overworld"},
                      "fallback": {
                        "type": "minecraft:multi_noise",
                        "biomes": [
                %s        ]
                      }
                    }
                  }
                }
                """.formatted(entries.toString());
    }

    private static String biomeJson(String id, int[] colors) {
        return """
                {
                  "has_precipitation": false,
                  "temperature": 0.6,
                  "downfall": 0.3,
                  "effects": {
                    "sky_color": %d,
                    "fog_color": %d,
                    "water_color": 4159204,
                    "water_fog_color": 329011
                  },
                  "spawners": {},
                  "spawn_costs": {},
                  "carvers": {},
                  "features": []
                }
                """.formatted(colors[0], colors[1]);
    }

    // ------------------------------------------------------------------ 小工具

    private static int lighten(int rgb, double amount) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        r = (int) Math.min(255, r + (255 - r) * amount);
        g = (int) Math.min(255, g + (255 - g) * amount);
        b = (int) Math.min(255, b + (255 - b) * amount);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int darken(int rgb, double amount) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        r = (int) (r * (1.0 - amount));
        g = (int) (g * (1.0 - amount));
        b = (int) (b * (1.0 - amount));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static String generated(String texture) {
        return """
                {
                  "parent": "minecraft:item/generated",
                  "textures": { "layer0": "guoman:item/%s" }
                }
                """.formatted(texture);
    }

    private static String selfLoot(String block) {
        return """
                {
                  "type": "minecraft:block",
                  "pools": [
                    {
                      "rolls": 1,
                      "entries": [ { "type": "minecraft:item", "name": "guoman:%s" } ],
                      "conditions": [ { "condition": "minecraft:survives_explosion" } ]
                    }
                  ]
                }
                """.formatted(block);
    }

    private static void writePng(CachedOutput cache, Path path, BufferedImage img) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        byte[] bytes = out.toByteArray();
        cache.writeIfNeeded(path, bytes, Hashing.sha1().hashBytes(bytes));
    }

    private static void writeJson(CachedOutput cache, Path path, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        cache.writeIfNeeded(path, bytes, Hashing.sha1().hashBytes(bytes));
    }
}
