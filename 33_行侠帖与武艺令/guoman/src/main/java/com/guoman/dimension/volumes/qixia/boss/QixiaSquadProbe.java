package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaDimension;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.QixiaScenery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 专兵自检（{@code GUOMAN_SQUAD_TEST=1}）。
 *
 * <p>要亲手量四件事，不然"加了四个兵种"就只是四行枚举：
 * <ol>
 *   <li>每类专兵的主手是不是那一件真兵器（而不是空手或拿错）；</li>
 *   <li>兵器、贴图、模型、配方四样都在包里——少一样游戏里就是紫黑格；</li>
 *   <li>抛射物真的能生成、能按种类取到对应物品；</li>
 *   <li>地界判定：七侠世界放行、主世界一律拒绝（这是本轮最容易漏的一条）。</li>
 * </ol>
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaSquadProbe {

    private static int phase;
    private static final List<Integer> PASS = new ArrayList<>();
    private static final List<String> FAIL = new ArrayList<>();

    private QixiaSquadProbe() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!level.dimension().equals(QixiaDimension.DIMENSION) || level.getGameTime() % 10 != 0) {
            return;
        }
        if (System.getenv("GUOMAN_SQUAD_TEST") == null || level.getGameTime() < 600L) {
            return;
        }
        switch (phase) {
            case 0 -> checkLoadouts(level);
            case 1 -> checkBolts(level);
            case 2 -> checkTerritory(level);
            case 3 -> finish();
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ 主手与资源

    /** 五类专兵 + 三类老小兵各放一只，读回主手物品，再逐件核对资源与配方。 */
    private static void checkLoadouts(ServerLevel level) {
        BlockPos anchor = anchor(level);
        if (anchor == null) {
            fail("找不到擂台台面，专兵自检没跑");
            phase = 4;
            return;
        }
        Map<QixiaFoeVariant, String> want = new LinkedHashMap<>();
        want.put(QixiaFoeVariant.GONG_SHOU, "guoman:qixia_foe_bow");
        want.put(QixiaFoeVariant.LEI_SHOU, "guoman:qixia_thunder_bomb");
        want.put(QixiaFoeVariant.YI_SHI, "guoman:qixia_medic_pouch");
        want.put(QixiaFoeVariant.CHI_HOU, "guoman:qixia_fei_dao");
        want.put(QixiaFoeVariant.LOU_LUO, "guoman:qixia_mo_dao");
        want.put(QixiaFoeVariant.YING_WEI, "guoman:qixia_mo_dao");
        want.put(QixiaFoeVariant.MO_JIAO_HUO, "guoman:qixia_mo_dao");
        want.put(QixiaFoeVariant.ZHENG_PAI_BING, "minecraft:iron_sword");

        int i = 0;
        for (Map.Entry<QixiaFoeVariant, String> entry : want.entrySet()) {
            QixiaFoeVariant kind = entry.getKey();
            QixiaFoeEntity foe = QixiaFoeSystem.spawn(level, kind,
                    anchor.getX() + 0.5D + (i % 3) * 3.0D, anchor.getY(),
                    anchor.getZ() + 0.5D + 8.0D + (i / 3) * 3.0D);
            i++;
            if (foe == null) {
                fail(kind.id() + " 放不出来");
                continue;
            }
            ItemStack held = foe.getItemBySlot(EquipmentSlot.MAINHAND);
            String id = held.isEmpty() ? "空手" : String.valueOf(BuiltInRegistries.ITEM.getKey(held.getItem()));
            GuomanMod.LOGGER.info("[自检] 专兵 {} 主手={} 资质={}", kind.cn(), id, foe.grade().id());
            if (id.equals(entry.getValue())) {
                PASS.add(1);
            } else {
                fail(kind.id() + " 主手不对：实测 " + id + "，应为 " + entry.getValue());
            }
            // 小兵那几张皮必须真的在包里，否则渲染出来是一身紫黑
            String tex = "/assets/guoman/textures/entity/qixia/" + kind.tex() + ".png";
            if (QixiaSquadProbe.class.getResource(tex) != null) {
                PASS.add(1);
            } else {
                fail(kind.id() + " 缺贴图 " + tex);
            }
            foe.discard();
        }

        // 兵器：物品 + 模型 + 贴图 + 配方，四样都数
        String[] weapons = {"qixia_mo_dao", "qixia_foe_bow", "qixia_thunder_bomb",
                "qixia_medic_pouch", "qixia_fei_dao"};
        for (String weapon : weapons) {
            boolean item = BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(
                    GuomanMod.MOD_ID, weapon));
            boolean model = QixiaSquadProbe.class.getResource("/assets/guoman/models/item/" + weapon + ".json") != null;
            boolean texture = QixiaSquadProbe.class.getResource("/assets/guoman/textures/item/" + weapon + ".png") != null;
            boolean recipe = level.getServer().getRecipeManager()
                    .byKey(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, weapon)).isPresent();
            if (item && model && texture && recipe) {
                PASS.add(1);
            } else {
                fail(weapon + " 资源不全：物品=" + item + " 模型=" + model + " 贴图=" + texture + " 配方=" + recipe);
            }
        }

        // 刷怪蛋：物品 + 模型 + 贴图
        for (String egg : new String[]{"qixia_egg_gong_shou", "qixia_egg_lei_shou",
                "qixia_egg_yi_shi", "qixia_egg_chi_hou"}) {
            boolean item = QixiaItems.EGGS.containsKey(egg) && QixiaItems.EGGS.get(egg).isBound();
            boolean model = QixiaSquadProbe.class.getResource("/assets/guoman/models/item/" + egg + ".json") != null;
            boolean texture = QixiaSquadProbe.class.getResource("/assets/guoman/textures/item/" + egg + ".png") != null;
            if (item && model && texture) {
                PASS.add(1);
            } else {
                fail(egg + " 资源不全：物品=" + item + " 模型=" + model + " 贴图=" + texture);
            }
        }
        phase = 1;
    }

    // ------------------------------------------------------------------ 抛射物

    /** 三种弹体各放一颗，核对类型与"手里拿的是什么"。 */
    private static void checkBolts(ServerLevel level) {
        BlockPos anchor = anchor(level);
        if (anchor == null) {
            fail("找不到台面，弹体自检没跑");
            phase = 2;
            return;
        }
        Map<QixiaFoeBolt.Kind, String> want = new LinkedHashMap<>();
        want.put(QixiaFoeBolt.Kind.ARROW, "minecraft:arrow");
        want.put(QixiaFoeBolt.Kind.THUNDER, "guoman:qixia_thunder_bomb");
        want.put(QixiaFoeBolt.Kind.KNIFE, "guoman:qixia_fei_dao");
        double dx = 0.0D;
        for (Map.Entry<QixiaFoeBolt.Kind, String> entry : want.entrySet()) {
            QixiaFoeBolt bolt = new QixiaFoeBolt(level, null, entry.getKey());
            // owner 为空时构造器走的是 type 路径，这里只为验"能生成 + 能取物品"
            bolt.setPos(anchor.getX() + 0.5D + dx, anchor.getY() + 1.0D, anchor.getZ() + 0.5D);
            level.addFreshEntity(bolt);
            dx += 1.5D;
            String id = String.valueOf(BuiltInRegistries.ITEM.getKey(bolt.getItem().getItem()));
            if (id.equals(entry.getValue())) {
                PASS.add(1);
            } else {
                fail("弹体 " + entry.getKey() + " 取到 " + id + "，应为 " + entry.getValue());
            }
            bolt.discard();
        }
        if (EntityType.getKey(QixiaFoeBolt.TYPE.get()).getPath().equals("qixia_foe_bolt")) {
            PASS.add(1);
        } else {
            fail("弹体类型没登记正确");
        }
        phase = 2;
    }

    // ------------------------------------------------------------------ 地界

    /** 七侠世界放行、主世界拒绝——四条刷怪线共用一句判定。 */
    private static void checkTerritory(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        if (QixiaFoeSystem.isFoeTerritory(level)) {
            PASS.add(1);
        } else {
            fail("七侠世界被判成不允许出妖");
        }
        if (!QixiaFoeSystem.isFoeTerritory(overworld)) {
            PASS.add(1);
        } else {
            fail("主世界仍被允许出妖（这一轮的核心规矩没生效）");
        }
        GuomanMod.LOGGER.info("[自检] 地界：七侠={} 主世界={}",
                QixiaFoeSystem.isFoeTerritory(level), QixiaFoeSystem.isFoeTerritory(overworld));
        phase = 3;
    }

    private static void finish() {
        GuomanMod.LOGGER.info("[自检] 专兵/兵器：通过 {} 项，失败 {} 项 {}", PASS.size(), FAIL.size(),
                FAIL.isEmpty() ? "" : FAIL);
        phase = 4;
    }

    private static BlockPos anchor(ServerLevel level) {
        QixiaScenery.SceneRef ref = QixiaFoePosts.sceneOf("qixia_duel_stage");
        if (ref == null) {
            return null;
        }
        BlockPos center = ref.center();
        level.setChunkForced(center.getX() >> 4, center.getZ() >> 4, true);
        level.getChunkAt(center);
        return QixiaFoePosts.publicStand(level, center);
    }

    private static void fail(String why) {
        FAIL.add(why);
        GuomanMod.LOGGER.warn("[自检] 失败：{}", why);
    }
}