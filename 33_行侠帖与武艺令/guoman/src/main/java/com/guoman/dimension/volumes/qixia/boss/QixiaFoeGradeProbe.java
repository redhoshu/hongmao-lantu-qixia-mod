package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaDimension;
import com.guoman.dimension.volumes.qixia.QixiaScenery;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 资质档与随从编制的现场自检（{@code GUOMAN_GRADE_TEST=1}）。
 *
 * <p>三件事必须真跑一遍才算数：
 * <ol>
 *   <li>每只妖物单独摇资质，血/攻/甲/速真的跟着变（transient modifier 有没有挂上、
 *       有没有把整类的基础值改掉）；</li>
 *   <li>头目身边真的排出编制人数，而且随从认了主（UUID 绑定）；</li>
 *   <li>名牌上写着档次，千载难逢以上常显。</li>
 * </ol>
 * 光编译通过证明不了上面任何一条。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaFoeGradeProbe {

    private static int phase;
    private static long phaseAt;
    private static final List<Integer> PASS = new ArrayList<>();
    private static final List<String> FAIL = new ArrayList<>();

    private QixiaFoeGradeProbe() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!level.dimension().equals(QixiaDimension.DIMENSION) || level.getGameTime() % 10 != 0) {
            return;
        }
        if (System.getenv("GUOMAN_GRADE_TEST") == null) {
            return;
        }
        long now = level.getGameTime();
        if (now < 600L) {
            return;
        }
        switch (phase) {
            case 0 -> checkGrades(level, now);
            case 1 -> checkEscorts(level, now);
            case 2 -> finish(level);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ 资质

    /** 七档各放一只，读回真实属性，看是不是按表放大。 */
    private static void checkGrades(ServerLevel level, long now) {
        BlockPos anchor = anchor(level);
        if (anchor == null) {
            fail("找不到擂台台面，资质自检没跑");
            phase = 3;
            return;
        }
        GuomanMod.LOGGER.info("[自检] 资质档位表：");
        for (QixiaFoeGrade grade : QixiaFoeGrade.values()) {
            GuomanMod.LOGGER.info("[自检]   {}", grade.describe());
        }
        QixiaFoeVariant[] kinds = {
                QixiaFoeVariant.LOU_LUO, QixiaFoeVariant.MO_JIAO_HUO, QixiaFoeVariant.ZHENG_PAI_BING,
                QixiaFoeVariant.YING_WEI, QixiaFoeVariant.ZHU_WUJIE, QixiaFoeVariant.HEI_XIAOHU
        };
        int i = 0;
        for (QixiaFoeVariant kind : kinds) {
            QixiaFoeEntity foe = QixiaFoeSystem.spawn(level, kind,
                    anchor.getX() + 0.5D + (i % 3) * 3.0D, anchor.getY(),
                    anchor.getZ() + 0.5D + (i / 3) * 3.0D);
            i++;
            if (foe == null) {
                fail("放不出 " + kind.id());
                continue;
            }
            QixiaFoeGrade g = foe.grade();
            double hp = foe.getAttributeValue(Attributes.MAX_HEALTH);
            double atk = foe.getAttributeValue(Attributes.ATTACK_DAMAGE);
            double armor = foe.getAttributeValue(Attributes.ARMOR);
            double speed = foe.getAttributeValue(Attributes.MOVEMENT_SPEED);
            GuomanMod.LOGGER.info("[自检] {} → 资质 {}　血 {}/{}　攻 {}　甲 {}　速 {}　名 {}（常显 {}）　{}",
                    kind.cn(), g.id(), (int) foe.getHealth(), (int) hp,
                    String.format("%.1f", atk), String.format("%.1f", armor),
                    String.format("%.3f", speed), foe.getName().getString(), foe.isCustomNameVisible(),
                    QixiaFoeAura.describe(foe));
            // 总血 = 血条 + 护体，必须等于"表里的基础值 × 本档系数"，允许 ±1.5 的取整误差
            double shownTotal = QixiaFoeGrade.totalHealth(foe);
            double expect = kind.health() * g.hpMul();
            GuomanMod.LOGGER.info("[自检]   └ 血条 {} + 护体 {} = {}", (int) hp,
                    (int) QixiaFoeGrade.shieldOf(foe), (int) shownTotal);
            if (Math.abs(shownTotal - expect) <= 1.5D) {
                PASS.add(1);
            } else {
                fail(kind.id() + " 总血量没按档放大：实测 " + shownTotal + "，应为 " + expect);
            }
            if (foe.isCustomNameVisible() == g.showsName()) {
                PASS.add(1);
            } else {
                fail(kind.id() + " 名牌显隐与档位不符");
            }
            // v16.58：边框队伍与描边
            String team = "guoman_grade_" + g.id();
            if (QixiaFoeAura.describe(foe).contains("队伍=" + team)) {
                PASS.add(1);
            } else {
                fail(kind.id() + " 边框队伍没挂上：" + QixiaFoeAura.describe(foe));
            }
            boolean wantGlow = g.ordinal() >= QixiaFoeGrade.QIAN_ZAI_NAN_FENG.ordinal();
            if (foe.hasGlowingTag() == wantGlow) {
                PASS.add(1);
            } else {
                fail(kind.id() + " 描边与档位不符：" + QixiaFoeAura.describe(foe));
            }
            // 光效脉冲跑一次，确认七档都不会抛异常
            try {
                QixiaFoeAura.forcePulse(level, foe);
                PASS.add(1);
            } catch (RuntimeException e) {
                fail(kind.id() + " 光效脉冲异常：" + e);
            }
        }
        phase = 1;
        phaseAt = now;
    }

    // ------------------------------------------------------------------ 随从

    /** 三个头目各起一波，数随从、验绑定。 */
    private static void checkEscorts(ServerLevel level, long now) {
        BlockPos anchor = anchor(level);
        if (anchor == null) {
            fail("找不到台面，随从自检没跑");
            phase = 2;
            return;
        }
        QixiaFoeVariant[] bosses = {
                QixiaFoeVariant.ZHU_WUJIE, QixiaFoeVariant.HEI_XIAOHU, QixiaFoeVariant.NIU_XUANFENG
        };
        int row = 0;
        for (QixiaFoeVariant bossKind : bosses) {
            double x = anchor.getX() + 0.5D + row * 12.0D;
            double z = anchor.getZ() + 0.5D + 12.0D;
            LivingEntity boss = QixiaFoeSystem.spawnWithEscorts(level, bossKind,
                    new net.minecraft.world.phys.Vec3(x, anchor.getY(), z), null);
            row++;
            if (boss == null) {
                fail("放不出 " + bossKind.id());
                continue;
            }
            int want = QixiaFoeSystem.escortCount(bossKind);
            List<QixiaFoeEntity> near = level.getEntitiesOfClass(QixiaFoeEntity.class,
                    new AABB(boss.blockPosition()).inflate(20.0D),
                    foe -> foe != boss && QixiaFoeSystem.escortOwner(foe) == boss);
            GuomanMod.LOGGER.info("[自检] {}（{}）随从 {}/{}，实际绑定 {}",
                    bossKind.cn(), QixiaFoeGrade.of((Mob) boss).cn(),
                    near.size(), want, near.size());
            if (want > 0 && near.size() == want) {
                PASS.add(1);
            } else {
                fail(bossKind.id() + " 随从数不对：绑定 " + near.size() + "，应为 " + want);
            }
        }
        phase = 2;
    }

    private static void finish(ServerLevel level) {
        GuomanMod.LOGGER.info("[自检] 资质/随从：通过 {} 项，失败 {} 项 {}", PASS.size(), FAIL.size(),
                FAIL.isEmpty() ? "" : FAIL);
        GuomanMod.LOGGER.info("[自检] 驻守编制：{}", QixiaFoePosts.garrisonReport(level));
        phase = 3;
    }

    // ------------------------------------------------------------------ 工具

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