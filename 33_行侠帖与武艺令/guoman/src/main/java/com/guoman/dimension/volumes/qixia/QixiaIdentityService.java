package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * 「立身」的唯一裁决处：七脉弟子，或者投魔教做恶贼帮众。
 *
 * <p>两条路互斥且只走一次：定了弟子身份就不能再当恶贼，反过来也一样；
 * 要反悔得吃洗心丹（{@link QixiaPlayerData#clearIdentity}）。
 *
 * <p>弟子这一条完全复用 {@code /qixia choose} 的流程（身份 + 随身物 + 图鉴 + 师承），
 * 免得同一个"开局"在两处逐渐长歪；恶贼这一条只落一个阵营标记，
 * 让 {@code QixiaFactionRules} 的七侠把他当敌人看，没有本命剑、也走不了七侠章回。
 */
public final class QixiaIdentityService {

    /** 恶贼那张卡的 id，与任何 {@link QixiaIdentity#id()} 都不冲突。 */
    public static final String BANDIT = "bandit";

    private QixiaIdentityService() {
    }

    /** 玩家现在是不是"已经定过"（弟子或恶贼都算）。 */
    public static boolean settled(ServerPlayer player) {
        return QixiaPlayerData.hasIdentity(player) || QixiaPlayerData.isBandit(player);
    }

    public static void choose(ServerPlayer player, String rawId) {
        if (player == null || rawId == null) {
            return;
        }
        if (QixiaPlayerData.hasIdentity(player)) {
            QixiaNotice.push(player, Component.literal("你已经有身份了。想换，先用洗心丹。")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        if (QixiaPlayerData.isBandit(player)) {
            QixiaNotice.push(player, Component.literal("你已经在恶贼帮里了。想回头，先用洗心丹。")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        if (BANDIT.equalsIgnoreCase(rawId)) {
            QixiaPlayerData.setBandit(player, true);
            QixiaNotice.push(player, Component.literal("★ 你投了魔教，做了一名恶贼帮众。")
                    .withStyle(ChatFormatting.DARK_RED));
            QixiaNotice.push(player, Component.literal("　七侠弟子见你就拔剑；你没有本命剑，也走不了七侠章回。")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        QixiaIdentity identity = QixiaIdentity.byName(rawId);
        if (identity == null) {
            QixiaNotice.push(player, Component.literal("没有这个身份：" + rawId)
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        QixiaPlayerData.setIdentity(player, identity);
        QixiaItems.giveStarterKit(player, identity);
        QixiaCodex.grant(player, identity, QixiaItems.KIND_SUISHEN, "开局随身物");
        QixiaNotice.push(player, Component.literal("按 N 看江湖志与行侠帖。装备武艺令，找七侠学艺。").withStyle(ChatFormatting.GOLD));
    }
}
