package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryEvents;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.jetbrains.annotations.Nullable;

/**
 * 七侠挑战（v10.0）。
 *
 * 试剑胜负独立于师承，传授武艺只通过师父本人。
 *
 * <p>挑战不是"再打一个怪"：开打的一刻，站在你面前那个打不死的剧情 NPC 会转成剑影
 * （{@link QixiaHeroEntity#beginDuel}）——同一具身子、可伤害、会追、会出本门看家本事。
 * 三条失败线：对手下线、跑出剑围 32 格、一炷香（60 秒）烧完。
 *
 * <p>胜利记三层：<b>世界</b>点亮可授艺席位（{@link QixiaSeat}，所有人共享）、
 * <b>玩家</b>记 {@code qixia:trial:<id>}（解锁该侠的书）、<b>声望</b>给一笔（首次 600，重复 80）。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaTrial {

    /** 挑战中玩家的标记，值是身份 id。 */
    public static final String DUEL_KEY = "qixia:duel";
    private static final String TRIAL_KEY = "qixia:trial:";
    /** 一炷香：60 秒。 */
    public static final int DUEL_TICKS = 20 * 60;
    private static final int FIRST_REWARD = 600;
    private static final int REPEAT_REWARD = 80;

    private QixiaTrial() {
    }

    public static boolean beaten(ServerPlayer player, QixiaIdentity identity) {
        return QixiaPlayerData.flag(player, TRIAL_KEY + identity.id());
    }

    public static int beatenCount(ServerPlayer player) {
        int n = 0;
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            if (beaten(player, identity)) {
                n++;
            }
        }
        return n;
    }

    /**
     * 当前在跟谁比剑。
     *
     * <p>玩家身上的 {@code qixia:duel} 只是缓存：剑影可能因为对手下线、换维度、被别的手段收走
     * 而已经散场，这种情况下标记会变成残留。所以每次都以"场上真有一具在等他"为准，
     * 对不上就顺手把残留清掉，免得下一句 /qixia trial 一直报"你正在比剑"。
     */
    @Nullable
    public static QixiaIdentity currentDuel(ServerPlayer player) {
        String id = player.getPersistentData().getString(DUEL_KEY);
        if (id.isEmpty()) {
            return null;
        }
        QixiaIdentity identity = QixiaIdentity.byName(id);
        if (identity == null) {
            player.getPersistentData().putString(DUEL_KEY, "");
            return null;
        }
        if (player.level() instanceof ServerLevel level) {
            for (QixiaHeroEntity hero : level.getEntitiesOfClass(QixiaHeroEntity.class,
                    player.getBoundingBox().inflate(96.0D))) {
                if (hero.identity() == identity && hero.isDueling()
                        && player.getUUID().equals(hero.duelTarget())) {
                    return identity;
                }
            }
            player.getPersistentData().putString(DUEL_KEY, "");
            return null;
        }
        return identity;
    }

    // ------------------------------------------------------------------ 开战

    /**
     * 向某位七侠请教一剑。
     *
     * <p>优先用附近已有的本尊（殿里、他地盘门口都行），近处找不到才在面前现召一位，
     * 这样"在可授艺向他请教"和"跑到玉蟾宫找他"是同一套流程。
     */
    public static boolean start(ServerPlayer player, QixiaIdentity identity) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        QixiaIdentity running = currentDuel(player);
        if (running != null) {
            QixiaNotice.push(player, Component.literal("你正在与「" + running.cn() + "」比剑，先打完再说。")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        QixiaHeroEntity hero = findNearby(level, player, identity);
        if (hero == null) {
            Vec3 look = player.getLookAngle();
            BlockPos guess = player.blockPosition().offset(
                    (int) Math.round(look.x * 5.0), 0, (int) Math.round(look.z * 5.0));
            BlockPos stand=PostFooting.find(level,null,guess,3,3,.94,2.0);
            if(stand!=null)hero=QixiaHeroEntities.spawnAt(level,identity,stand,player.getYRot()+180.0F);
            if(hero!=null) {
                hero.addTag("guoman_trial_echo");
                hero.setCustomName(Component.literal(identity.cn()+" · 试剑之影"));
            }
        }
        if (hero == null) {
            QixiaNotice.push(player, Component.literal("这儿没落脚处。往开阔地站站再请教。")
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        return begin(player, identity, hero);
    }

    /**
     * 对着眼前这一位请教（v10.2 的实物入口：手持试剑帖右键他）。
     *
     * <p>指定实体版本，免得"附近最近的那位"把玩家想打的人换掉。
     */
    public static boolean start(ServerPlayer player, QixiaIdentity identity, QixiaHeroEntity hero) {
        if (!(player.level() instanceof ServerLevel level) || hero.level() != level) {
            return false;
        }
        QixiaIdentity running = currentDuel(player);
        if (running != null) {
            QixiaNotice.push(player, Component.literal("你正在与「" + running.cn() + "」比剑，先打完再说。")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (hero.isDueling() || hero.isRescuing()) {
            QixiaNotice.push(player, Component.literal("他现在腾不出手。")
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        return begin(player, identity, hero);
    }

    private static boolean begin(ServerPlayer player, QixiaIdentity identity, QixiaHeroEntity hero) {
        hero.beginDuel(player, DUEL_TICKS);
        player.getPersistentData().putString(DUEL_KEY, identity.id());

        QixiaNotice.push(player, Component.literal("── 向「" + identity.cn() + "」请教一剑 ──")
                .withStyle(identity.chatColor()));
        QixiaNotice.push(player, Component.literal("　他执" + identity.swordCn() + "，行" + identity.element()
                + "之道。剑影只撑一炷香，六十秒。").withStyle(ChatFormatting.GRAY));
        QixiaNotice.push(player, Component.literal("　剑围之外即算弃剑；倒下亦算。跑了就再来一次。")
                .withStyle(ChatFormatting.DARK_GRAY));
        QixiaNotice.push(player, Component.literal("　§8分出胜负后，持武艺令可向本人请教。")
                .withStyle(ChatFormatting.DARK_GRAY));
        return true;
    }


    /** 先找已经站在附近的本尊，找不到返回 null。 */
    @Nullable
    private static QixiaHeroEntity findNearby(ServerLevel level, ServerPlayer player, QixiaIdentity identity) {
        QixiaHeroEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (QixiaHeroEntity hero : level.getEntitiesOfClass(QixiaHeroEntity.class,
                new AABB(player.blockPosition()).inflate(28.0D))) {
            if (hero.identity() != identity || hero.isDueling() || hero.isRescuing()) {
                continue;
            }
            double d = hero.distanceToSqr(player);
            if (d < bestDist) {
                best = hero;
                bestDist = d;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ 结算

    /** 赢了：点亮席位、记胜负、发声望、把该侠的三门招式开出来。 */
    public static void win(ServerPlayer player, QixiaIdentity identity, QixiaHeroEntity hero) {
        if (hero.duelTarget() == null || !hero.duelTarget().equals(player.getUUID())) {
            hero.endDuel(); // 不是这位挑战者打倒的，只收场不结算
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        boolean first = !beaten(player, identity);
        player.getPersistentData().putString(DUEL_KEY, "");
        hero.endDuel();

        QixiaPlayerData.setFlag(player, TRIAL_KEY + identity.id(), true);
        QixiaSeat.seat(level, identity);
        // 挑战胜利是玩家收益的正式收口。普通观察或入手不会替代这一步。
        QixiaBestiaryEvents.challengeSuccess(player, identity);
        QixiaReputation.add(player, first ? FIRST_REWARD : REPEAT_REWARD,
                (first ? "胜过" : "再次胜过") + identity.cn());

        QixiaNotice.push(player, Component.literal("★ 你胜了「" + identity.cn() + "」").withStyle(identity.chatColor()));

        QixiaFx.core(level, hero.position().add(0.0, 1.2, 0.0), identity.color(), 1.6F);
        level.playSound(null, hero.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                SoundSource.PLAYERS, 1.6F, 1.0F);
        QixiaPanels.openWin(player, identity, first ? FIRST_REWARD : REPEAT_REWARD,
                first, QixiaSeat.seatedCount(level), QixiaTechnique.learnedCount(player, identity));
        GuomanMod.LOGGER.info("[七侠] {} 胜过 {}（第 {} 次）", player.getGameProfile().getName(),
                identity.id(), beaten(player, identity) ? 2 : 1);
    }

    /** 输了（或弃剑）：收场、提示，不给惩罚。 */
    public static void lose(ServerPlayer player, QixiaIdentity identity, QixiaHeroEntity hero, String reason) {
        player.getPersistentData().putString(DUEL_KEY, "");
        hero.endDuel();
        QixiaNotice.push(player, Component.literal("◇ 这一剑没接住：" + reason).withStyle(ChatFormatting.DARK_GRAY));
        QixiaPanels.openLose(player, identity, reason);
        if (player.level() instanceof ServerLevel level) {
            level.playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO,
                    SoundSource.PLAYERS, 0.9F, 1.0F);
        }
    }

    /** 玩家主动认输。 */
    public static boolean abort(ServerPlayer player) {
        QixiaIdentity identity = currentDuel(player);
        if (identity == null || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        for (QixiaHeroEntity hero : level.getEntitiesOfClass(QixiaHeroEntity.class,
                player.getBoundingBox().inflate(64.0D))) {
            if (hero.identity() == identity && hero.isDueling()) {
                lose(player, identity, hero, "自己收了剑");
                return true;
            }
        }
        player.getPersistentData().putString(DUEL_KEY, "");
        return false;
    }

    /** 挑战途中倒下：把剑影收回去，别留一个失去目标的战斗体在野外游荡。 */
    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        QixiaIdentity identity = currentDuel(player);
        if (identity == null) {
            return;
        }
        player.getPersistentData().putString(DUEL_KEY, "");
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        for (QixiaHeroEntity hero : level.getEntitiesOfClass(QixiaHeroEntity.class,
                player.getBoundingBox().inflate(64.0D))) {
            if (hero.identity() == identity && hero.isDueling()) {
                hero.endDuel();
            }
        }
        GuomanMod.LOGGER.info("[七侠] {} 在与 {} 比剑时倒下", player.getGameProfile().getName(), identity.id());
    }

    // ------------------------------------------------------------------ 展示

    /** 挑战清单：一行一位，带"胜没胜过 / 在不授艺里"。 */
    public static void list(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        QixiaNotice.push(player, Component.literal("── 七侠试剑簿 ──").withStyle(ChatFormatting.GOLD));
        QixiaNotice.push(player, Component.literal("　试剑可得声望，武艺需持令当面请教")
                .withStyle(ChatFormatting.DARK_GRAY));
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            boolean won = beaten(player, identity);
            boolean seated = QixiaSeat.isSeated(level, identity);
            int learned = QixiaTechnique.learnedCount(player, identity);
            Component line = Component.literal((won ? "◆ " : "◇ ") + identity.cn() + "　" + identity.swordCn())
                    .withStyle(won ? identity.chatColor() : ChatFormatting.GRAY)
                    .append(Component.literal("　" + (won ? "已胜过" : "未试")
                                    + " / " + (seated ? "授艺" : "未结交")
                                    + " / 招式 " + learned + "/3")
                            .withStyle(ChatFormatting.DARK_GRAY));
            QixiaNotice.push(player, line);
        }
        QixiaNotice.push(player, Component.literal("　手持试剑帖切磋，持武艺令请教。")
                .withStyle(ChatFormatting.DARK_GRAY));
        QixiaNotice.push(player, Component.literal("　共胜 " + beatenCount(player) + "/7 · 殿中 "
                + QixiaSeat.seatedCount(level) + "/7").withStyle(ChatFormatting.YELLOW));
    }

    // ------------------------------------------------------------------ 自检

    /**
     * 无玩家也能跑的检查：21 本书注册齐没、七席是否落在实心地上、本命数值是否与剑法同源。
     *
     * <p>挑战本身要真人才跑得起来，但"书能不能拿到""席位站不站得住"这些是硬错误，
     * 该在开服那一下就报出来，而不是等玩家跑去玉蟾宫才发现坐进墙里。
     */
    public static String selfTest(ServerLevel level) {
        int techs = 0;
        int coreAligned = 0;
        for (QixiaTechnique.Tech tech : QixiaTechnique.Tech.values()) {
            techs++;
            if (tech.tier() == QixiaTechnique.Tier.CORE) {
                var art = QixiaArts.of(tech.identity());
                if (tech.qiCost() == art.qiCost() && tech.cooldownTicks() == art.cooldownTicks()) {
                    coreAligned++;
                }
            }
        }
        int seats = 0;
        int seated = 0;
        StringBuilder bad = new StringBuilder();
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            if (QixiaSeat.isSeated(level, identity)) {
                seated++;
            }
            BlockPos seat = QixiaSeat.posOf(identity);
            if (seat == null) {
                bad.append(" ").append(identity.id()).append("=无席位");
                continue;
            }
            if (!level.isLoaded(seat)) {
                bad.append(" ").append(identity.id()).append("=未加载");
                continue;
            }
            if (level.getBlockState(seat).isAir() && !level.getBlockState(seat.below()).isAir()) {
                seats++;
            } else {
                bad.append(" ").append(identity.id()).append("=")
                        .append(level.getBlockState(seat).getBlock().getName().getString());
            }
        }
        return "[七侠] 挑战体系自检：招式 " + techs + "/21 · 武艺令 " + (QixiaItems.WUYI.isBound()?"1/1":"0/1") + " · 试剑帖 "
                + (QixiaItems.CHALLENGE.isBound() ? "1/1" : "0/1")
                + " · 本命数值同源 " + coreAligned + "/7 · 可站立席位 " + seats + "/7 · 已结交 " + seated + "/7"
                + (bad.isEmpty() ? " · 无异常" : " · 问题:" + bad);
    }
}
