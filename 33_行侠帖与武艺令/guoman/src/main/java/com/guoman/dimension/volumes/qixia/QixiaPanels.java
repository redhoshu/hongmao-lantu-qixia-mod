package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * 四张纸：试剑簿、请教一剑、求艺、战果。
 *
 * <p>它们替掉的是聊天栏里那几屏"列出七行、再说三行怎么操作"的字。
 * 内容还是同一批数，只是排成看得懂的版面，并且把"下一步"做成能点的按钮。
 */
public final class QixiaPanels {

    private QixiaPanels() {
    }

    // ------------------------------------------------------------------ 试剑簿

    /** 试剑簿：谁胜过、谁授艺、各学了几门。 */
    public static void openCodex(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        QixiaPanelData data = new QixiaPanelData("七侠试剑簿",
                "持试剑帖切磋 · 持武艺令请教", null);

        for (QixiaIdentity identity : QixiaIdentity.all()) {
            boolean won = QixiaTrial.beaten(player, identity);
            boolean seated = QixiaSeat.isSeated(level, identity);
            int learned = QixiaTechnique.learnedCount(player, identity);
            data.row((won ? "◆ " : "◇ ") + identity.cn() + "　" + identity.swordCn(),
                    (won ? "已胜过" : "未试") + " / " + (seated ? "授艺" : "未结交")
                            + " / 招式 " + learned + "/3",
                    won ? colorOf(identity.chatColor()) : QixiaPanelData.QUIET);
        }

        data.row("共胜", QixiaTrial.beatenCount(player) + " / 7", QixiaPanelData.GOLD);
        data.row("殿中", QixiaSeat.seatedCount(level) + " / 7", QixiaPanelData.GOLD);
        data.footer("手持试剑帖切磋，持武艺令请教。");
        data.btn("合上", "close", true);

        QixiaPanelMenu.open(player, data);
    }

    // ------------------------------------------------------------------ 请战

    /** 请教一剑：把规则摊开，点了才开打。 */
    public static void openDuel(ServerPlayer player, QixiaIdentity identity) {
        QixiaPanelData data = new QixiaPanelData("请教一剑 · " + identity.cn(),
                "他执" + identity.swordCn() + "，行" + identity.element() + "之道", null);
        data.row("剑围", "32 格 · 出围即弃剑", QixiaPanelData.INK);
        data.row("时限", "一炷香，六十秒", QixiaPanelData.INK);
        data.row("败了", "不罚不扣，随时再来", QixiaPanelData.QUIET);
        data.row("胜了", "声望、结交与试剑记录", QixiaPanelData.GOLD);
        data.row("彩头", QixiaTrial.beaten(player,identity)?"侠义声望 +80":"侠义声望 +600", QixiaPanelData.GOLD);
        data.footer("剑影是本尊分身：同一具身子、会追、会出本门看家本事");
        data.btn("请战", "duel:" + identity.id(), true);
        data.btn("罢手", "close", true);

        QixiaPanelMenu.open(player, data);
    }

    // ------------------------------------------------------------------ 战果

    /** 赢了：一屏看完彩头，不用再翻聊天栏。 */
    public static void openWin(ServerPlayer player, QixiaIdentity identity, int reward,
                               boolean first, int seated, int learned) {
        QixiaPanelData data = new QixiaPanelData("★ 胜了「" + identity.cn() + "」",
                first ? "七席又亮了一位" : "再记一遍剑意", null);
        data.row("侠义声望", "+" + reward, QixiaPanelData.GOLD);
        data.row("可授艺", seated + " / 7 已结交", QixiaPanelData.GOLD);
        data.row("本门剑法", learned + " / 3（本命、进阶、绝学）", QixiaPanelData.JADE);
        data.row("下一步", "手持武艺令，向本人请教", QixiaPanelData.INK);
        data.footer(first ? "书要用声望换：一门一门来，书不消耗" : "赢过他了，这仗只记一遍");
        data.btn("知道了", "close", true);

        QixiaPanelMenu.open(player, data);
    }

    /** 输了：说清为什么，不给惩罚。 */
    public static void openLose(ServerPlayer player, QixiaIdentity identity, String reason) {
        QixiaPanelData data = new QixiaPanelData("◇ 这一剑没接住",
                "「" + identity.cn() + "」仍在原处", null);
        data.row("何故", reason, QixiaPanelData.SEAL);
        data.row("代价", "无。不掉东西、不扣声望", QixiaPanelData.QUIET);
        data.row("再来", "拿试剑帖对他右键，随时重开", QixiaPanelData.INK);
        data.footer("剑围 32 格 · 六十秒 · 倒下都算输");
        data.btn("知道了", "close", true);

        QixiaPanelMenu.open(player, data);
    }

    // ------------------------------------------------------------------ 按钮分发

    static void handle(ServerPlayer player, String action) {
        if (action == null || action.isEmpty()) {
            return;
        }
        if ("close".equals(action)) {
            player.closeContainer();
            return;
        }
        if (action.startsWith("duel:")) {
            QixiaIdentity identity = byId(action.substring(5));
            if (identity != null) {
                player.closeContainer();
                QixiaTrial.start(player, identity);
            }
            return;
        }
    }

    private static QixiaIdentity byId(String id) {
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            if (identity.id().equals(id)) {
                return identity;
            }
        }
        return null;
    }

    /** ChatFormatting → ARGB；没颜色时退回墨色。 */
    public static int colorOf(ChatFormatting format) {
        Integer rgb = format == null ? null : format.getColor();
        return rgb == null ? QixiaPanelData.INK : 0xFF000000 | rgb;
    }
}
