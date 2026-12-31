package com.guoman.dimension.volumes.qixia;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** 人物初识跟随玩家，首章交谈只跟随当前路线。只接受服务端 NPC 对话入口。 */
public final class QixiaMeetings {
    public static final String INTRO = "qixia:route_intro";
    private QixiaMeetings() {}

    public static void record(ServerPlayer player, QixiaIdentity npc) {
        String met = "qixia:met_" + npc.id();
        if (!QixiaPlayerData.flag(player, met)) {
            QixiaPlayerData.setFlag(player, met, true);
            QixiaReputation.add(player, 50, "结识" + npc.cn());
            QixiaNotice.push(player, Component.literal("§6你认识了" + npc.cn() + "。"));
        }
        QixiaIdentity mine = QixiaPlayerData.identity(player);
        if (mine == null || QixiaPlayerData.chapterIndex(player) != 0
                || QixiaPlayerData.flag(player, INTRO)
                || !QixiaDimension.DIMENSION.equals(player.level().dimension())) return;
        if (mine == npc) {
            String hint = mine == QixiaIdentity.HONGMAO ? "到玉蟾宫找蓝兔" : "到火枫林猫家庄找虹猫";
            QixiaNotice.push(player, Component.literal("§e" + hint + "，或与另一位侠客交谈。"));
            return;
        }
        QixiaPlayerData.setFlag(player, INTRO, true);
        QixiaNotice.push(player, Component.literal("§a✔ 破局之夜 · 与" + npc.cn() + "交谈"));
    }
}
