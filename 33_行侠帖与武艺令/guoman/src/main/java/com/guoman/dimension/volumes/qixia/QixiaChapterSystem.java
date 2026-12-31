package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 章节推进器（方案 6.2）。
 *
 * <p>每 20 tick 扫一次全部在线玩家：本章目标是否满足 → 结算 → 下一章开场。
 * 不做事件驱动的理由很实际——56 章里有一半目标（"站到某处""图鉴里有某件"）
 * 根本没有天然事件；再给它们各挂一个钩子，代码量翻倍，收益是省下每 20 tick 的一次比较。
 *
 * <p>幂等：结算前先看 {@code qixia:chapter_done:<章号>}，重复 tick 不会发两份奖励。
 */
public final class QixiaChapterSystem {

    public static final int SCAN_INTERVAL = 20;
    private static final String ANNOUNCED = "qixia:announced:";
    private static final String DONE = "qixia:chapter_done:";

    private QixiaChapterSystem() {
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % SCAN_INTERVAL != 0) {
            return;
        }
        QixiaIdentity identity = QixiaPlayerData.identity(player);
        if (identity == null) {
            return;
        }
        int index = QixiaPlayerData.chapterIndex(player);
        List<QixiaChapters.Chapter> chapters = QixiaChapters.of(identity);
        if (index >= chapters.size()) {
            return;
        }
        QixiaChapters.Chapter chapter = chapters.get(index);
        // 正常结算会同步推进章号。当前章已完成只会出现在旧版换线残留的存档中。
        if (QixiaPlayerData.flag(player, DONE + index)) {
            QixiaPlayerData.setChapter(player, index + 1);
            return;
        }
        announce(player, chapter, index);
        tickVisit(player, chapter, index);
        if (allDone(player, chapter, index)) {
            complete(player, identity, chapter, index);
        }
    }

    static void clearRouteFlags(net.minecraft.nbt.CompoundTag data, int from) {
        for (int i = from; i < 8; i++) {
            data.remove(ANNOUNCED + i);
            data.remove(DONE + i);
        }
        if (from <= 0) data.remove(QixiaMeetings.INTRO);
        if (from <= 3) data.remove(QixiaPlayerData.ARENA_WIN);
        data.remove(com.guoman.dimension.volumes.qixia.boss.HeartTigerSystem.TIGER_DOWN);
        data.remove(QixiaPlayerData.AMBUSH_CD);
    }

    private static void announce(ServerPlayer player, QixiaChapters.Chapter chapter, int index) {
        if (QixiaPlayerData.flag(player, ANNOUNCED + index)) {
            return;
        }
        QixiaPlayerData.setFlag(player, ANNOUNCED + index, true);
        BattleStory.chapter(player,chapter,index,false);
        QixiaNotice.push(player, Component.literal("── 第 " + (index + 1) + " 章　" + chapter.title() + " ──")
                .withStyle(ChatFormatting.GOLD));
        QixiaNotice.push(player, Component.literal(chapter.brief()).withStyle(ChatFormatting.GRAY));
        for (QixiaChapters.Objective objective : chapter.goals()) {
            QixiaNotice.push(player, Component.literal("　□ " + objective.desc()).withStyle(ChatFormatting.DARK_GRAY));
        }
        player.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(),
                net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    /** 到点类目标：站进 16 格就算（不做精确踩点，避免"差一格不触发"的烦人感）。 */
    private static void tickVisit(ServerPlayer player, QixiaChapters.Chapter chapter, int index) {
        if (!QixiaDimension.inDimension(player)) {
            return;
        }
        for (int i = 0; i < chapter.goals().size(); i++) {
            QixiaChapters.Objective objective = chapter.goals().get(i);
            if (objective.kind() != QixiaChapters.Kind.VISIT) {
                continue;
            }
            if (QixiaPlayerData.objective(player, chapter.id(), i) >= 1) {
                continue;
            }
            int anchorIndex = Integer.parseInt(objective.key());
            Vec3 target = QixiaDimension.ANCHORS[anchorIndex].getCenter();
            // The printed compass and map measure horizontal distance. Ignore modest slopes at the gate.
            double dx=player.getX()-target.x,dz=player.getZ()-target.z;
            if (dx*dx+dz*dz<=16.0*16.0 && Math.abs(player.getY()-target.y)<=40.0) {
                QixiaPlayerData.addObjective(player, chapter.id(), i, 1);
                QixiaNotice.push(player, Component.literal("　✔ " + objective.desc())
                        .withStyle(ChatFormatting.GREEN));
            }
        }
    }

    private static boolean allDone(ServerPlayer player, QixiaChapters.Chapter chapter, int index) {
        for (int i = 0; i < chapter.goals().size(); i++) {
            QixiaChapters.Objective objective = chapter.goals().get(i);
            if (QixiaChapters.progress(player, chapter.id(), i, objective) < objective.count()) {
                return false;
            }
        }
        return true;
    }

    private static void complete(ServerPlayer player, QixiaIdentity identity, QixiaChapters.Chapter chapter,
                                 int index) {
        QixiaPlayerData.setFlag(player, DONE + index, true);
        BattleStory.chapter(player,chapter,index,true);
        QixiaPlayerData.setChapter(player, index + 1);

        QixiaReputation.add(player, 600, "第 " + (index + 1) + " 章·" + chapter.title());
        QixiaNotice.push(player, Component.literal("§6◆ 第 " + (index + 1) + " 章「" + chapter.title()
                + "」收势　+600 声望").withStyle(ChatFormatting.GOLD));
        player.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);

        if (QixiaChapters.REWARD_XINYIN_ANY.equals(chapter.reward())) {
            QixiaCodex.grantAnyMissingXinyin(player, "第 " + (index + 1) + " 章·七侠残影");
        } else if (chapter.reward() != null) {
            QixiaCodex.grant(player, identity, chapter.reward(), "第 " + (index + 1) + " 章结算");
        }

        if (index + 1 >= QixiaChapters.of(identity).size()) {
            QixiaNotice.push(player, Component.literal(
                    "八章已毕。打开行侠帖查看守谷进度，守住山谷后回去向白猫报平安。")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            QixiaPlayerData.setFlag(player, ANNOUNCED + (index + 1), false);
            QixiaNotice.push(player, Component.literal("下一章已开，在行侠帖查看路引。")
                    .withStyle(ChatFormatting.YELLOW));
        }
    }

    /** 击杀上报：只加给"当前章正好要这种怪"的玩家，避免全服计数。 */
    public static void onFoeKilled(ServerPlayer player, String variantId) {
        QixiaIdentity identity = QixiaPlayerData.identity(player);
        if (identity == null) {
            return;
        }
        int index = QixiaPlayerData.chapterIndex(player);
        List<QixiaChapters.Chapter> chapters = QixiaChapters.of(identity);
        if (index >= chapters.size()) {
            return;
        }
        QixiaChapters.Chapter chapter = chapters.get(index);
        for (int i = 0; i < chapter.goals().size(); i++) {
            QixiaChapters.Objective objective = chapter.goals().get(i);
            if (objective.kind() == QixiaChapters.Kind.FOE && objective.key().equals(variantId)) {
                if(QixiaPlayerData.objective(player,chapter.id(),i)>=objective.count())continue;
                int now = QixiaPlayerData.addObjective(player, chapter.id(), i, 1);
                if(now==objective.count())BattleStory.milestone(player,variantId);
                player.displayClientMessage(Component.literal("　" + objective.desc() + "　"
                        + Math.min(now, objective.count()) + "/" + objective.count())
                        .withStyle(ChatFormatting.GRAY), true);
            }
        }
    }

    /** /qixia chapter：当前章与逐条进度。 */
    public static void print(ServerPlayer player) {
        QixiaIdentity identity = QixiaPlayerData.identity(player);
        if (identity == null) {
            QixiaNotice.push(player, Component.literal("还没有身份。使用七侠令或七侠行纪碑选择身份")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        int index = QixiaPlayerData.chapterIndex(player);
        List<QixiaChapters.Chapter> chapters = QixiaChapters.of(identity);
        if (index >= chapters.size()) {
            QixiaNotice.push(player, Component.literal("★ " + identity.cn() + "线八章全通。")
                    .withStyle(ChatFormatting.GOLD));
            return;
        }
        QixiaChapters.Chapter chapter = chapters.get(index);
        QixiaNotice.push(player, Component.literal("第 " + (index + 1) + "/8 章　" + chapter.title())
                .withStyle(ChatFormatting.GOLD));
        for (int i = 0; i < chapter.goals().size(); i++) {
            QixiaChapters.Objective objective = chapter.goals().get(i);
            int now = Math.min(QixiaChapters.progress(player, chapter.id(), i, objective), objective.count());
            boolean done = now >= objective.count();
            QixiaNotice.push(player, Component.literal((done ? "　✔ " : "　□ ") + objective.desc()
                    + "　" + now + "/" + objective.count())
                    .withStyle(done ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
    }

    /** 自检用：直接跳到某章（不结算奖励）。 */
    public static void forceChapter(ServerPlayer player, int index) {
        QixiaPlayerData.setChapter(player, index);
        QixiaPlayerData.setFlag(player, ANNOUNCED + index, false);
    }
}
