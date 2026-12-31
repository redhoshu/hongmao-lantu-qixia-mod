package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.GuomanMod;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.util.List;

/**
 * 资质的边框光效（v16.58）。
 *
 * <p>七档不能只靠名牌区分——远看一眼，得知道那边那只是杂鱼还是硬骨头。这里做两层：
 * <ul>
 *   <li><b>边框</b>：按档位给队伍颜色，千载难逢往上开描边（原版 glowing 会吃队伍色，
 *       所以描边是蓝的、紫的、金的、红的，不是一片白）。低三档不开描边——
 *       描边能透墙看见，杂兵要是也透墙，山头上的伏击就白布了。</li>
 *   <li><b>光效</b>：脚下的流光、光环、阵印和护壁按档位变化。
 *       角色招式前摇期间暂停，避免盖过预警。</li>
 * </ul>
 *
 * <p>每 tick 扫全维度太贵：只处理"玩家 48 格内的妖物"，而且每只按自己的 id 错开相位，
 * 一波妖物不会在同一帧一起亮。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaFoeAura {

    /** 相位错开的步长。 */
    private static final int STRIDE = 3;
    /** 只给玩家身边的妖物做光效。 */
    private static final double NEAR = 48.0D;

    private static final String TEAM_PREFIX = "guoman_grade_";

    private QixiaFoeAura() {
    }

    // ------------------------------------------------------------------ 边框

    /**
     * 给这只挂上它那一档的边框：队伍颜色 + 高档描边。
     *
     * <p>重复调用是安全的（重生、重进存档都会再走一遍）：同一个队伍反复 add 不会叠，
     * 队伍只在第一次建。
     */
    public static void dress(Mob mob, QixiaFoeGrade grade) {
        if (!(mob.level() instanceof ServerLevel level) || level.isClientSide()) {
            return;
        }
        ServerScoreboard board = level.getServer().getScoreboard();
        String teamName = TEAM_PREFIX + grade.id();
        PlayerTeam team = board.getPlayerTeam(teamName);
        if (team == null) {
            team = board.addPlayerTeam(teamName);
            team.setColor(grade.chat());
            // 名牌自己带档位，队伍色只用来染描边，别再往名字前面加东西
            team.setDisplayName(net.minecraft.network.chat.Component.literal(grade.cn()));
        }
        if (board.getPlayersTeam(mob.getScoreboardName()) != team) {
            board.addPlayerToTeam(mob.getScoreboardName(), team);
        }
        // 描边会透墙：只给千载难逢以上，杂兵保留"藏在林子里"的余地
        boolean outline = grade.ordinal() >= QixiaFoeGrade.QIAN_ZAI_NAN_FENG.ordinal();
        mob.setGlowingTag(outline);
    }

    // ------------------------------------------------------------------ 光效

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        // v16.59：妖物已经收回七侠世界，光效也只在这一个维度里跑，
        // 主世界不必每秒扫一遍 48 格找不存在的东西
        if (!QixiaFoeSystem.isFoeTerritory(level)) {
            return;
        }
        if (level.players().isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        if (now % STRIDE != 0L) {
            return;
        }
        var seen=new java.util.HashSet<Integer>();
        for (ServerPlayer player : level.players()) {
            AABB box = player.getBoundingBox().inflate(NEAR);
            List<QixiaFoeEntity> near = level.getEntitiesOfClass(QixiaFoeEntity.class, box,
                    foe -> foe.isAlive());
            for (QixiaFoeEntity foe : near) {
                QixiaFoeGrade grade = QixiaFoeGrade.of(foe);
                int period = period(grade);
                if (((now / STRIDE) + foe.getId() * 7L) % ((period+STRIDE-1)/STRIDE) != 0L || !seen.add(foe.getId())) {
                    continue;
                }
                pulse(level, foe, grade, now);
            }
        }
    }

    /** 多少 tick 亮一次：越强越密。 */
    private static int period(QixiaFoeGrade grade) {
        return switch (grade) {
            case WU_YI_SHI_CHU -> 48;
            case SHI_FEN_CHANG_JIAN -> 36;
            case BAI_LI_TIAO_YI -> 26;
            case QIAN_ZAI_NAN_FENG -> 18;
            case WAN_ZHONG_ZHU_MU -> 15;
            case WANG_ZHE_WU_DI -> 12;
            case CHAO_FAN_RU_SHENG -> 9;
        };
    }

    /** 一次脉冲：每档的光都不一样，别让人只看颜色。 */
    private static void pulse(ServerLevel level, QixiaFoeEntity foe, QixiaFoeGrade grade, long now) {
        Vec3 at = foe.position().add(0,.06,0);
        int kind = switch (grade) {
            case WU_YI_SHI_CHU -> BladeSignal.FADE;
            case SHI_FEN_CHANG_JIAN, BAI_LI_TIAO_YI -> BladeSignal.HALO;
            case QIAN_ZAI_NAN_FENG, WAN_ZHONG_ZHU_MU -> BladeSignal.SEAL;
            case WANG_ZHE_WU_DI, CHAO_FAN_RU_SHENG -> BladeSignal.WALL;
        };
        if (VillainGoals.ready(foe)) {
            BladeSignal.shape(level, kind, at, at.add(0, foe.getBbHeight()*.5, 0),
                    grade.color(), .35f + .12f*grade.ordinal(), 8, foe.getId());
        }
        if (grade == QixiaFoeGrade.CHAO_FAN_RU_SHENG && now % 60L == 0L) {
            level.playSound(null, foe.blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_AMBIENT,
                    net.minecraft.sounds.SoundSource.HOSTILE, .35f, 1.6f);
        }
    }

    /** 自检：这只现在挂在哪支队伍、描边开没开。 */
    public static String describe(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return "客户端";
        }
        PlayerTeam team = level.getServer().getScoreboard().getPlayersTeam(mob.getScoreboardName());
        return "队伍=" + (team == null ? "无" : team.getName()) + " 描边=" + mob.hasGlowingTag();
    }

    /** 自检用：立刻脉冲一次。 */
    public static void forcePulse(ServerLevel level, QixiaFoeEntity foe) {
        pulse(level, foe, QixiaFoeGrade.of(foe), level.getGameTime());
    }

    static {
        // 只为让 IDE 记住这个类是被 event bus 用的
        GuomanMod.LOGGER.debug("[七侠] 资质光效已挂载");
    }
}
