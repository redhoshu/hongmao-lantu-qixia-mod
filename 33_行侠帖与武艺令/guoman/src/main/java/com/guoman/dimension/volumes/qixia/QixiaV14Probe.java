package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.UUID;

/**
 * v14.0 的现场自检：两味丹、饱食换真气、炼丹炉的四品升阶。
 *
 * <p>为什么都要现场跑：真气上限是存在玩家身上的、回气丹是逐 tick 推的、
 * 炼丹炉要真的放进世界才有方块实体。这三件事在单测里都只能"假装"。
 *
 * <p>时机放在 120 tick（早于 v13 的 200 tick 与驻守的 600 tick），
 * 测完把假玩家丢掉、把试炉的方块换回空气，不留痕迹。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaV14Probe {

    private static boolean done;

    private QixiaV14Probe() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (done || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!level.dimension().equals(QixiaDimension.DIMENSION)) {
            return;
        }
        if (System.getenv("GUOMAN_SCENERY_TEST") == null) {
            return;
        }
        if (level.getGameTime() < 120L || level.getGameTime() % 20L != 0L) {
            return;
        }
        done = true;
        FakePlayer player = null;
        try {
            player = FakePlayerFactory.get(level,
                    new GameProfile(UUID.nameUUIDFromBytes("qixia_dan_probe".getBytes()), "丹道自检"));
            player.setPos(0.5D, 120.0D, 0.5D);
            reportQi(player);
            reportHunger(player);
            reportFurnace(level, player);
            reportAssets(level);
        } catch (Throwable error) {
            GuomanMod.LOGGER.warn("[七侠] 丹道自检炸了：{}", error.toString());
        } finally {
            if (player != null) {
                player.discard();
            }
        }
    }

    // ------------------------------------------------------------------ 真气丹

    private static void reportQi(FakePlayer player) {
        int max0 = QixiaQi.max(player);
        QixiaQi.set(player, 60);
        int qi0 = QixiaQi.get(player);

        QixiaQi.addMax(player, QixiaPills.ZHENQI_GAIN);
        int max1 = QixiaQi.max(player);
        int qi1 = QixiaQi.get(player);
        // 连吃十颗：验证"没有上限"不是一句口号
        for (int i = 0; i < 10; i++) {
            QixiaQi.addMax(player, QixiaPills.ZHENQI_GAIN);
        }
        int max12 = QixiaQi.max(player);

        // 回气丹：0 真气起步，推 100 tick 的丹力，看能不能补满
        QixiaQi.set(player, 0);
        QixiaQi.startPill(player);
        for (int i = 0; i < QixiaQi.PILL_TICKS; i++) {
            QixiaQi.onPlayerTick(new PlayerTickEvent.Post(player));
        }
        int afterPill = QixiaQi.get(player);
        boolean pillDone = !QixiaQi.onPill(player);

        GuomanMod.LOGGER.info("[七侠] 丹道自检：真气丹 上限 {}→{}（真气 {}→{}）· 连吃十一颗 上限 {}"
                        + " · 回气丹 0→{}/{} 丹力已尽={}",
                max0, max1, qi0, qi1, max12, afterPill, QixiaQi.max(player), pillDone);
    }

    // ------------------------------------------------------------------ 饱食换气

    private static void reportHunger(FakePlayer player) {
        // 吃饱：应回气，且掉饱食消耗
        QixiaQi.set(player, 0);
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(20.0F);
        float exhaust0 = player.getFoodData().getExhaustionLevel();
        player.tickCount = 8;
        int regen = 0;
        for (int i = 0; i < 40; i++) {
            player.tickCount += 8;
            int before = QixiaQi.get(player);
            QixiaQi.onPlayerTick(new PlayerTickEvent.Post(player));
            regen += Math.max(0, QixiaQi.get(player) - before);
        }
        float exhaust1 = player.getFoodData().getExhaustionLevel();

        // 饿着：应一点不回
        QixiaQi.set(player, 0);
        player.getFoodData().setFoodLevel(3);
        int hungryRegen = 0;
        for (int i = 0; i < 40; i++) {
            player.tickCount += 8;
            int before = QixiaQi.get(player);
            QixiaQi.onPlayerTick(new PlayerTickEvent.Post(player));
            hungryRegen += Math.max(0, QixiaQi.get(player) - before);
        }

        GuomanMod.LOGGER.info("[七侠] 丹道自检：饱食 20 回气 {} 点（饱食消耗 {}+{}）· 饱食 3 回气 {} 点",
                regen, exhaust0, exhaust1, hungryRegen);
    }

    // ------------------------------------------------------------------ 炼丹炉

    private static void reportFurnace(ServerLevel level, FakePlayer player) {
        BlockPos pos = new BlockPos(4, 120, 4);
        level.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
        level.getChunkAt(pos);
        level.setBlockAndUpdate(pos, QixiaAlchemyFurnace.FURNACE.get().defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof QixiaAlchemyFurnaceEntity furnace)) {
            GuomanMod.LOGGER.warn("[七侠] 丹道自检：炉子放下去没有方块实体");
            return;
        }

        // 3×3×3 炉身：炉芯周围应该自动铺满 26 格隐形占位格（不然上半截点不到）
        QixiaAlchemyFurnace.ensureParts(level, pos);
        BlockPos partPos = pos.offset(1, 1, 1);
        int partCount = QixiaAlchemyFurnace.countParts(level, pos);
        GuomanMod.LOGGER.info("[七侠] 丹道自检：炉身 3×3×3 铺开 {} 格（顶角 +1,+1,+1 = {}）",
                partCount, level.getBlockState(partPos).is(QixiaAlchemyFurnace.PART.get()) ? "@" : "缺");

        // 一炉真气丹：三味料进药槽，炭进炭槽，凑齐自动起火
        String start = furnace.describe();
        light(furnace, player);
        brew(furnace, player, Items.AMETHYST_SHARD, 1);
        brew(furnace, player, Items.HONEYCOMB, 1);
        brew(furnace, player, Items.GLOW_BERRIES, 1);
        boolean lit = furnace.busy();
        int ticks = furnace.describe().contains("空闲") ? 0 : 0;
        // 直接推火候到成丹
        for (int i = 0; i < 2000 && furnace.busy(); i++) {
            furnace.tick();
        }
        boolean outputReady = furnace.hasOutput();
        String afterOne = furnace.describe();

        // 再炼两炉真气丹，第三炉成时应升二品
        for (int round = 0; round < 2; round++) {
            light(furnace, player);
            brew(furnace, player, Items.AMETHYST_SHARD, 1);
            brew(furnace, player, Items.HONEYCOMB, 1);
            brew(furnace, player, Items.GLOW_BERRIES, 1);
            for (int i = 0; i < 2000 && furnace.busy(); i++) {
                furnace.tick();
            }
        }
        int gradeAfter = furnace.grade();

        // 一路炼到四品，看火候是不是在缩、出丹是不是在涨
        int guards = 0;
        while (furnace.grade() < 4 && guards++ < 40) {
            light(furnace, player);
            brew(furnace, player, Items.GLOW_BERRIES, 1);
            brew(furnace, player, Items.GLOW_BERRIES, 1);
            brew(furnace, player, Items.SUGAR, 1);
            for (int i = 0; i < 2000 && furnace.busy(); i++) {
                furnace.tick();
            }
        }

        GuomanMod.LOGGER.info("[七侠] 丹道自检：炉初 {} · 起火={} · 首炉 {} 成丹={} · 三炉后 {} 品 · 顶到 {} 品",
                start, lit, afterOne, outputReady, gradeAfter, furnace.grade());
        GuomanMod.LOGGER.info("[七侠] 丹道自检：炉况 {}", furnace.describe());
        for (String line : QixiaDanFang.describe()) {
            GuomanMod.LOGGER.info("[七侠] 丹方：{}", line);
        }

        // 拆炉：挖掉炉身的任意一格 = 拆整座炉子。炉芯应连占位格一起消失，
        // 炉里的余丹、炉具本身应各自吐到地上，不能随方块没了
        net.minecraft.world.level.block.state.BlockState partState = level.getBlockState(partPos);
        QixiaAlchemyFurnace.dismantle(level, partPos, player);
        level.removeBlock(partPos, false);
        boolean coreGone = !level.getBlockState(pos).is(QixiaAlchemyFurnace.FURNACE.get());
        int partsLeft = QixiaAlchemyFurnace.countParts(level, pos);
        int loose = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(12.0D)).size();
        GuomanMod.LOGGER.info("[七侠] 丹道自检：挖炉身一格后 炉芯已拆={} 余格={} 地上掉落 {} 件",
                coreGone, partsLeft, loose);
        if (ticks != 0) {
            GuomanMod.LOGGER.info("[七侠] 丹道自检：火候读数 {}", ticks);
        }
    }

    private static void brew(QixiaAlchemyFurnaceEntity furnace, FakePlayer player,
                             net.minecraft.world.item.Item item, int count) {
        for (int i = 0; i < count; i++) {
            furnace.put(new ItemStack(item, 1), player);
        }
    }

    /** 往炭槽塞一锭煤：v16.10 起炉子要火才炼（一锭煤 1600 息，够一炉真气丹）。 */
    private static void light(QixiaAlchemyFurnaceEntity furnace, FakePlayer player) {
        furnace.put(new ItemStack(Items.COAL, 1), player);
    }

    // ------------------------------------------------------------------ 资源

    private static void reportAssets(ServerLevel level) {
        StringBuilder sb = new StringBuilder();
        sb.append("贴图 ");
        for (String g : new String[]{"g1", "g2", "g3", "g4"}) {
            sb.append(g).append('=').append(asset("/assets/guoman/textures/block/qixia_alchemy_furnace_" + g + ".png")).append(' ');
        }
        sb.append("· 模型 ");
        for (String g : new String[]{"g1", "g2", "g3", "g4"}) {
            sb.append(g).append('=').append(asset("/assets/guoman/models/block/qixia_alchemy_furnace_" + g + ".json")).append(' ');
        }
        sb.append("· 方块状态 ").append(asset("/assets/guoman/blockstates/qixia_alchemy_furnace.json"));
        sb.append(" · 丹图 ")
                .append(asset("/assets/guoman/textures/item/qixia_zhenqi_dan.png")).append(' ')
                .append(asset("/assets/guoman/textures/item/qixia_huiqi_dan.png"));
        sb.append(" · 炉配方 ").append(level.getRecipeManager()
                .byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("guoman", "qixia_alchemy_furnace"))
                .isPresent() ? "@" : "缺");
        GuomanMod.LOGGER.info("[七侠] 丹道资源：{}", sb);
    }

    private static String asset(String path) {
        java.io.InputStream in = QixiaV14Probe.class.getResourceAsStream(path);
        if (in == null) {
            return "缺";
        }
        try {
            in.close();
        } catch (Exception ignored) {
            // 关不掉不影响结论
        }
        return "@";
    }
}
