package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeSystem;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.UUID;

/**
 * v13.0 的两件东西的现场自检：<b>阵营表</b>与<b>御剑</b>。
 *
 * <p>为什么不写在单测里：阵营要靠实体真的进世界、真的被 {@code factionOf} 认出来；
 * 御剑改的是玩家能力位，得有一个能调 {@code onUpdateAbilities()} 的 ServerPlayer。
 * 所以用一个 {@link FakePlayer} 走一遍"学 → 起 → 扣 → 落"，再用真实体对一遍关系。
 *
 * <p>时机卡在 200 tick：比驻守自检（600 tick）早，测完把临时实体 {@code discard()} 掉，
 * 不会污染编制表的 1/1、2/2、3/3 计数。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaV13Probe {

    private static boolean done;

    private QixiaV13Probe() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (done || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!level.dimension().equals(QixiaDimension.DIMENSION)) {
            return;
        }
        if (level.getGameTime() < 200L || level.getGameTime() % 20L != 0L) {
            return;
        }
        if (System.getenv("GUOMAN_SCENERY_TEST") == null) {
            return;
        }
        done = true;
        reportFactions(level);
        reportFlight(level);
        reportAssets(level);
    }

    // ------------------------------------------------------------------ 阵营

    private static void reportFactions(ServerLevel level) {
        try {
            for (String line : QixiaFactionRules.describe()) {
                GuomanMod.LOGGER.info("[七侠] 阵营表：{}", line);
            }
            BlockPos at = new BlockPos(0, 120, 0);
            level.setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
            level.getChunkAt(at);

            QixiaHeroEntity hero = QixiaHeroEntities.spawnAt(level, QixiaIdentity.SHALI, at, 0.0F);
            QixiaFoeEntity foe = QixiaFoeSystem.spawn(level, QixiaFoeVariant.LOU_LUO,
                    at.getX() + 2.5D, at.getY(), at.getZ() + 0.5D);
            Villager villager = EntityType.VILLAGER.create(level);
            if (villager != null) {
                villager.moveTo(at.getX() - 2.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);
                level.addFreshEntity(villager);
            }
            if (hero == null || foe == null || villager == null) {
                GuomanMod.LOGGER.warn("[七侠] 阵营表自检：对照组没放全（hero={} foe={} villager={}）",
                        hero, foe, villager);
                return;
            }
            GuomanMod.LOGGER.info("[七侠] 阵营归属：莎丽={} 喽啰={} 村民={}",
                    QixiaFactionRules.factionOf(hero), QixiaFactionRules.factionOf(foe),
                    QixiaFactionRules.factionOf(villager));
            GuomanMod.LOGGER.info("[七侠] 关系实测：七侠↔魔教 {} · 魔教↔村民 {} · 七侠↔村民 {}",
                    QixiaFactionRules.relation(hero, foe),
                    QixiaFactionRules.relation(foe, villager),
                    QixiaFactionRules.relation(hero, villager));
            GuomanMod.LOGGER.info("[七侠] 索敌判定：喽啰猎七侠={} 喽啰猎村民={} 七侠猎喽啰={}",
                    QixiaFactionRules.shouldHunt(foe, hero),
                    QixiaFactionRules.shouldHunt(foe, villager),
                    QixiaFactionRules.shouldHunt(hero, foe));

            // 「立身」界面里投恶贼帮众那张卡：只给玩家打一个 cult 标记，七侠就该把他当敌人
            FakePlayer bandit = FakePlayerFactory.get(level,
                    new GameProfile(UUID.nameUUIDFromBytes("qixia_bandit_probe".getBytes()), "恶贼自检"));
            bandit.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
            QixiaPlayerData.setBandit(bandit, true);
            FakePlayer plain = FakePlayerFactory.get(level,
                    new GameProfile(UUID.nameUUIDFromBytes("qixia_plain_probe".getBytes()), "路人"));
            plain.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
            GuomanMod.LOGGER.info("[七侠] 立身阵营：恶贼玩家={} 七侠猎他={} 他猎七侠={} · 未立身玩家={} 七侠猎他={}",
                    QixiaFactionRules.factionOf(bandit),
                    QixiaFactionRules.shouldHunt(hero, bandit),
                    QixiaFactionRules.shouldHunt(bandit, hero),
                    QixiaFactionRules.factionOf(plain),
                    QixiaFactionRules.shouldHunt(hero, plain));
            bandit.discard();
            plain.discard();

            hero.discard();
            foe.discard();
            villager.discard();
        } catch (Throwable error) {
            GuomanMod.LOGGER.warn("[七侠] 阵营表自检炸了：{}", error.toString());
        }
    }

    // ------------------------------------------------------------------ 御剑

    private static void reportFlight(ServerLevel level) {
        FakePlayer player = null;
        try {
            // 假名固定，读日志时能一眼认出这一只不是真人
            player = FakePlayerFactory.get(level,
                    new GameProfile(UUID.nameUUIDFromBytes("qixia_yujian_probe".getBytes()), "御剑自检"));
            player.setPos(0.5D, 120.0D, 0.5D);

            QixiaQi.set(player, QixiaQi.MAX);
            ItemStack sword = new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get());
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);

            // v16.20 口径：没学过 → 拒；学过 → 按一下就飞；不扣真气、不必握剑
            boolean learnedBefore = QixiaSwordFlight.learned(player);
            boolean startedWithoutLearn = QixiaSwordFlight.start(player);

            boolean learned = QixiaSwordFlight.learn(player);
            boolean started = QixiaSwordFlight.start(player);
            boolean mayflyOn = player.getAbilities().mayfly && player.getAbilities().flying;
            int qiAfterStart = QixiaQi.get(player);

            QixiaSwordFlight.stop(player, "自检收剑");
            boolean mayflyOff = !player.getAbilities().mayfly;

            // 真气清零 + 双手空空：照样能起（这就是"不设其他限制"）
            QixiaQi.set(player, 0);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            boolean brokeRulesStart = QixiaSwordFlight.start(player);
            boolean flyingEmptyHanded = QixiaSwordFlight.flying(player);
            int qiAfterBrokeRules = QixiaQi.get(player);

            GuomanMod.LOGGER.info(
                    "[七侠] 御剑自检：学之前 learned={} 未学就起={} | 学={} 起={} mayfly={} 真气 {}→{}"
                            + " | 收剑 mayfly=false {} | 真气0+空手 起={} 在飞={} 真气={}",
                    learnedBefore, startedWithoutLearn, learned, started, mayflyOn,
                    QixiaQi.MAX, qiAfterStart, mayflyOff,
                    brokeRulesStart, flyingEmptyHanded, qiAfterBrokeRules);
            GuomanMod.LOGGER.info("[七侠] 御剑自检：{}", QixiaSwordFlight.describe(player));
        } catch (Throwable error) {
            GuomanMod.LOGGER.warn("[七侠] 御剑自检炸了：{}", error.toString());
        } finally {
            if (player != null) {
                try {
                    QixiaSwordFlight.stop(player, "自检清场");
                    player.discard();
                } catch (Throwable ignored) {
                    // 清场失败不影响结论
                }
            }
        }
    }

    // ------------------------------------------------------------------ 资源

    private static void reportAssets(ServerLevel level) {
        try {
            String scroll = asset("/assets/guoman/textures/item/qixia_yujian_scroll.png");
            String talisman = asset("/assets/guoman/textures/item/qixia_yujian_talisman.png");
            String scrollModel = asset("/assets/guoman/models/item/qixia_yujian_scroll.json");
            String talismanModel = asset("/assets/guoman/models/item/qixia_yujian_talisman.json");
            String recipeScroll = recipe(level, "qixia_yujian_scroll");
            String recipeTalisman = recipe(level, "qixia_yujian_talisman");
            GuomanMod.LOGGER.info("[七侠] 御剑资源：贴图 {} · {} · 模型 {} · {} · 配方 {} · {}",
                    scroll, talisman, scrollModel, talismanModel, recipeScroll, recipeTalisman);
        } catch (Throwable error) {
            GuomanMod.LOGGER.warn("[七侠] 御剑资源自检炸了：{}", error.toString());
        }
    }

    private static String asset(String path) {
        try (var in = QixiaV13Probe.class.getResourceAsStream(path)) {
            return in != null ? "@" : "缺";
        } catch (Exception e) {
            return "缺";
        }
    }

    private static String recipe(ServerLevel level, String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("guoman", name);
        return level.getRecipeManager().byKey(id).isPresent() ? "@" : "缺";
    }
}
