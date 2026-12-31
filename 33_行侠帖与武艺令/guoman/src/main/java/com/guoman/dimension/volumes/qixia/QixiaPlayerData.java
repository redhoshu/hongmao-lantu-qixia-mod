package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 七侠玩家数据（方案 11.3）。
 *
 * <p>真值全部放在服务端 persistent data，键统一 {@code qixia:} 前缀，不新增 AttachmentType——
 * 与卷一番外 {@code guoman:return_*} 的口径一致，卸载模组只是留一堆没人读的键，不崩档。
 *
 * <p>这一层只管"读/写/校验"，不含任何玩法判定：章节推进在 {@link QixiaChapterSystem}、
 * 声望等级在 {@link QixiaReputation}、图鉴在 {@link QixiaCodex}，避免三处各改一份数值。
 */
public final class QixiaPlayerData {

    public static final String IDENTITY = "qixia:identity";
    /** 玩家自己选的阵营：目前只有"投了恶贼帮众"这一种取值；空 = 按身份走。 */
    public static final String FACTION = "qixia:faction";
    public static final String FACTION_CULT = "cult";
    public static final String CHAPTER = "qixia:chapter";
    public static final String REP = "qixia:rep";
    public static final String TOKENS = "qixia:tokens";
    public static final String TITLE = "qixia:title";
    public static final String GATE_OPEN = "qixia:gate_open";
    public static final String ARENA_WIN = "qixia:arena_win";
    public static final String AMBUSH_CD = "qixia:ambush_cd";

    private QixiaPlayerData() {
    }

    // ------------------------------------------------------------------ 身份

    @Nullable
    public static QixiaIdentity identity(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(IDENTITY)) {
            return null;
        }
        return QixiaIdentity.byName(data.getString(IDENTITY));
    }

    public static boolean hasIdentity(ServerPlayer player) {
        return identity(player) != null;
    }

    /**
     * 写入身份。章节归零、清空目标计数，但**保留**声望、图鉴、师承——
     * 这是方案 5.2 第 4 条"洗心丹只重置身份与专属进度"的落地位置。
     */
    public static void setIdentity(ServerPlayer player, QixiaIdentity identity) {
        CompoundTag data = player.getPersistentData();
        data.putString(IDENTITY, identity.id());
        data.putInt(CHAPTER, 0);
        clearChapterObjectives(data);
        if(com.guoman.dimension.volumes.qixia.prologue.EndGuest.hasDelivered(player)){
            setFlag(player,QixiaMeetings.INTRO,true);
        }
        QixiaNotice.push(player, Component.literal("★ 你成为了「" + identity.cn() + "」，执" + identity.swordCn()
                + "，行" + identity.element() + "之道。").withStyle(identity.chatColor()));
        QixiaNotice.push(player, Component.literal("　" + identity.passive()).withStyle(ChatFormatting.GRAY));
    }

    /** 洗心丹：清身份（也清掉恶贼的阵营标记），保留声望/图鉴/师承。 */
    public static void clearIdentity(ServerPlayer player) {
        com.guoman.dimension.volumes.qixia.journey.Journey.resetRoute(player);
        CompoundTag data = player.getPersistentData();
        data.remove(IDENTITY);
        data.remove(FACTION);
        data.remove(CHAPTER);
        clearChapterObjectives(data);
        QixiaNotice.push(player, Component.literal("洗心丹起效。身份和专属进度清了，声望图鉴留着。")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** 有没有入恶贼帮（玩家自选阵营，只有一个取值）。 */
    public static boolean isBandit(ServerPlayer player) {
        return FACTION_CULT.equals(player.getPersistentData().getString(FACTION));
    }

    public static void setBandit(ServerPlayer player, boolean bandit) {
        CompoundTag data = player.getPersistentData();
        if (bandit) {
            data.putString(FACTION, FACTION_CULT);
        } else {
            data.remove(FACTION);
        }
    }

    private static void clearChapterObjectives(CompoundTag data) {
        List<String> stale = new ArrayList<>();
        for (String key : data.getAllKeys()) {
            if (key.startsWith("qixia:obj:")) {
                stale.add(key);
            }
        }
        stale.forEach(data::remove);
        QixiaChapterSystem.clearRouteFlags(data, 0);
    }

    // ------------------------------------------------------------------ 章节

    /** 当前章序号；{@code 8} 表示本线八章全通（方案 6.1 的 5+3 矩阵）。 */
    public static int chapterIndex(ServerPlayer player) {
        return Math.max(0, Math.min(8, player.getPersistentData().getInt(CHAPTER)));
    }

    public static void setChapter(ServerPlayer player, int index) {
        player.getPersistentData().putInt(CHAPTER, Math.max(0, Math.min(8, index)));
    }

    public static int objective(ServerPlayer player, String chapterId, int index) {
        return player.getPersistentData().getInt(objKey(chapterId, index));
    }

    public static int addObjective(ServerPlayer player, String chapterId, int index, int amount) {
        CompoundTag data = player.getPersistentData();
        String key = objKey(chapterId, index);
        int now = data.getInt(key) + amount;
        data.putInt(key, now);
        return now;
    }

    public static void resetObjective(ServerPlayer player, String chapterId, int index) {
        player.getPersistentData().remove(objKey(chapterId, index));
    }

    public static String objKey(String chapterId, int index) {
        return "qixia:obj:" + chapterId + ":" + index;
    }

    // ------------------------------------------------------------------ 声望

    public static int reputation(ServerPlayer player) {
        return Math.max(0, Math.min(QixiaReputation.MAX, player.getPersistentData().getInt(REP)));
    }

    public static void setReputation(ServerPlayer player, int value) {
        player.getPersistentData().putInt(REP, Math.max(0, Math.min(QixiaReputation.MAX, value)));
    }


    // ------------------------------------------------------------------ 图鉴

    public static CompoundTag tokens(ServerPlayer player) {
        return player.getPersistentData().getCompound(TOKENS);
    }

    public static boolean hasToken(ServerPlayer player, String tokenId) {
        return tokens(player).getBoolean(tokenId);
    }

    /** 记一件信物；已经有的返回 false（调用方据此决定要不要发物品）。 */
    public static boolean grantToken(ServerPlayer player, String tokenId) {
        CompoundTag bag = tokens(player);
        if (bag.getBoolean(tokenId)) {
            return false;
        }
        bag.putBoolean(tokenId, true);
        player.getPersistentData().put(TOKENS, bag);
        return true;
    }

    public static int tokenCount(ServerPlayer player) {
        CompoundTag bag = tokens(player);
        int n = 0;
        for (String key : bag.getAllKeys()) {
            if (bag.getBoolean(key)) {
                n++;
            }
        }
        return n;
    }

    public static int xinyinCount(ServerPlayer player) {
        CompoundTag bag = tokens(player);
        int n = 0;
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            if (bag.getBoolean(identity.tokenItemId("xinyin"))) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ 称号 / 一次性标记

    public static String title(ServerPlayer player) {
        return player.getPersistentData().getString(TITLE);
    }

    public static void setTitle(ServerPlayer player, String title) {
        player.getPersistentData().putString(TITLE, title);
    }

    public static boolean flag(ServerPlayer player, String key) {
        return player.getPersistentData().getBoolean(key);
    }

    public static void setFlag(ServerPlayer player, String key, boolean value) {
        player.getPersistentData().putBoolean(key, value);
    }
}
