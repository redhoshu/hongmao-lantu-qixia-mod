package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaDimension;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaRaidSystem;
import com.guoman.dimension.volumes.qixia.QixiaScenery;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * 驻守与阵营的现场自检（{@code GUOMAN_SCENERY_TEST=1}）。
 *
 * <p>这台机器上能做的三件事：在擂台摆一个七侠与一个喽啰，看两边会不会互相锁定、会不会真掉血；
 * 放三个村民走一遍劫村队形；再点一遍编制表，看每个场景该有几个人、实际几个。
 *
 * <p>为什么放在场景里而不是写在单元测试里：这些行为全靠原版 goals 与实体表，
 * 单测只能证明"代码没报错"，证明不了"它真的动了手"。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaGarrisonProbe {

    /** 0 未开始 / 1 等交战 / 2 等劫村 / 3 等收尾 / 4 完事。 */
    private static int phase;
    private static long phaseAt;

    private QixiaGarrisonProbe() {
    }

    /**
     * 自己按 10 tick 一步推，不跟着驻守巡检的 100 tick 走。
     *
     * <p>跟着巡检走的话，说好 40 tick 取样，实际要等下一个 100 tick 才读到，
     * 那时莎丽已经把 20 血的喽啰打死了，看上去像"七侠没动手"。
     */
    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!level.dimension().equals(QixiaDimension.DIMENSION) || level.getGameTime() % 10 != 0) {
            return;
        }
        tick(level);
    }

    public static void tick(ServerLevel level) {
        if (System.getenv("GUOMAN_SCENERY_TEST") == null) {
            return;
        }
        long now = level.getGameTime();
        if (now < 600L) {
            return;
        }
        switch (phase) {
            case 0 -> startDuel(level, now);
            case 1 -> reportDuel(level, now);
            case 2 -> startRaid(level, now);
            case 3 -> reportRaid(level, now);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ 阵营

    private static void startDuel(ServerLevel level, long now) {
        QixiaScenery.SceneRef ref = QixiaFoePosts.sceneOf("qixia_duel_stage");
        BlockPos heroPos = ref == null ? null : QixiaGarrisonProbe.stand(level, ref, 0, 10);
        BlockPos foePos = ref == null ? null : QixiaGarrisonProbe.stand(level, ref, 0, 4);
        if (heroPos == null || foePos == null) {
            GuomanMod.LOGGER.warn("[七侠] 阵营自检：擂台上找不到两块试验位（hero={} foe={}）", heroPos, foePos);
            phase = 4;
            return;
        }
        QixiaHeroEntity hero = QixiaHeroEntities.spawnAt(level, QixiaIdentity.SHALI, heroPos, 0.0F);
        QixiaFoeEntity foe = QixiaFoeSystem.spawn(level, QixiaFoeVariant.LOU_LUO,
                foePos.getX() + 0.5D, foePos.getY(), foePos.getZ() + 0.5D);
        if (hero == null || foe == null) {
            GuomanMod.LOGGER.warn("[七侠] 阵营自检：放不下对照双方（hero={} foe={}）", hero, foe);
            phase = 4;
            return;
        }
        phase = 1;
        phaseAt = now;
        GuomanMod.LOGGER.info("[七侠] 阵营自检：莎丽 {} 对上喽啰 {}，相距 {} 格",
                heroPos, foePos, (int) Math.round(Math.sqrt(heroPos.distSqr(foePos))));
    }

    private static void reportDuel(ServerLevel level, long now) {
        // 40 tick 取样：莎丽 6 点伤害四下就打死一只 20 血的喽啰，
        // 拖到 80 tick 再读，双方目标刚好清空，看起来像"谁都没动手"
        if (now - phaseAt < 40L) {
            return;
        }
        GuomanMod.LOGGER.info("[七侠] 阵营自检：七侠锁定={} 魔教锁定={}",
                describe(level, QixiaHeroEntity.class), describe(level, QixiaFoeEntity.class));
        phase = 2;
        phaseAt = now;
    }

    // ------------------------------------------------------------------ 劫村

    private static void startRaid(ServerLevel level, long now) {
        QixiaScenery.SceneRef ref = QixiaFoePosts.sceneOf("qixia_duel_stage");
        BlockPos stand = ref == null ? null : QixiaGarrisonProbe.stand(level, ref, 0, 0);
        if (stand == null) {
            GuomanMod.LOGGER.warn("[七侠] 劫村自检：擂台上找不到落脚点");
            phase = 4;
            return;
        }
        for (int i = 0; i < 3; i++) {
            Villager villager = EntityType.VILLAGER.create(level);
            if (villager == null) {
                continue;
            }
            villager.moveTo(stand.getX() + 0.5D + (i - 1) * 2.0D, stand.getY(), stand.getZ() + 0.5D, 0.0F, 0.0F);
            villager.setPersistenceRequired();
            level.addFreshEntity(villager);
        }
        QixiaFoeEntity boss = QixiaRaidSystem.raise(level, stand.offset(0, 0, 14), 0.0D, null);
        if (boss == null) {
            GuomanMod.LOGGER.warn("[七侠] 劫村自检：这一波没起来");
            phase = 4;
            return;
        }
        phase = 3;
        phaseAt = now;
        GuomanMod.LOGGER.info("[七侠] 劫村自检：村民 3 户 → 猪无戒 {}，四周魔教 {}",
                boss.blockPosition(), describe(level, QixiaFoeEntity.class));
    }

    private static void reportRaid(ServerLevel level, long now) {
        if (now - phaseAt < 100L) {
            return;
        }
        GuomanMod.LOGGER.info("[七侠] 劫村自检：5 秒后仍在场 - 魔教 {}", describe(level, QixiaFoeEntity.class));
        GuomanMod.LOGGER.info("[七侠] 驻守自检：{}", QixiaFoePosts.garrisonReport(level));
        phase = 4;
    }

    // ------------------------------------------------------------------ 工具

    /** 场景里离中心 offset 格的位置上找一块能站的台面。 */
    private static BlockPos stand(ServerLevel level, QixiaScenery.SceneRef ref, int dx, int dz) {
        BlockPos center = ref.center().offset(dx, 0, dz);
        level.setChunkForced(center.getX() >> 4, center.getZ() >> 4, true);
        level.getChunkAt(center);
        return QixiaFoePosts.publicStand(level, center);
    }

    /** 把某一类活物的当前目标拼成"名字(血)@坐标→目标"，一眼看出谁打谁。 */
    private static String describe(ServerLevel level, Class<? extends Mob> type) {
        StringBuilder sb = new StringBuilder();
        for (Mob mob : level.getEntitiesOfClass(type,
                new AABB(-96.0D, -64.0D, -96.0D, 160.0D, 320.0D, 160.0D))) {
            LivingEntity target = mob.getTarget();
            if (sb.length() > 0) {
                sb.append('、');
            }
            sb.append(mob.getName().getString()).append('(').append((int) mob.getHealth()).append(')')
                    .append('@').append(mob.blockPosition())
                    .append('→').append(target == null ? "无" : target.getName().getString());
        }
        return sb.length() == 0 ? "（附近没有）" : sb.toString();
    }
}
