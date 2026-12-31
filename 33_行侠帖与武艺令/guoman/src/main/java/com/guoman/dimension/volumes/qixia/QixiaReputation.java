package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * 侠义声望（方案 8.3）。
 *
 * <p>0–10000，每 1000 一级共 10 级。等级只做三件事：
 * <ul>
 *   <li>3 级开商店初级区、7 级开高级区；</li>
 *   <li>10 级「侠名远扬」解锁终极奥义（{@link QixiaUltimate}）。</li>
 * </ul>
 *
 */
public final class QixiaReputation {

    public static final int MAX = 10_000;
    public static final int PER_LEVEL = 1_000;
    public static final int SHOP_BASIC_LEVEL = 3;
    public static final int SHOP_ADVANCED_LEVEL = 7;
    public static final int ULTIMATE_LEVEL = 10;

    private QixiaReputation() {
    }

    public static int level(ServerPlayer player) {
        return Math.min(10, QixiaPlayerData.reputation(player) / PER_LEVEL);
    }

    public static int level(int reputation) {
        return Math.min(10, Math.max(0, reputation) / PER_LEVEL);
    }

    /** 加声望，并处理跨级奖励。 */
    public static void add(ServerPlayer player, int amount, String reason) {
        if (amount == 0) {
            return;
        }
        int before = QixiaPlayerData.reputation(player);
        int after = Math.max(0, Math.min(MAX, before + amount));
        QixiaPlayerData.setReputation(player, after);
        player.displayClientMessage(Component.literal((amount > 0 ? "+" : "") + amount + " 侠义声望"
                + (reason.isEmpty() ? "" : "（" + reason + "）")
                + "  当前 " + after + "/" + MAX).withStyle(amount > 0 ? ChatFormatting.GOLD : ChatFormatting.DARK_RED),
                true);

        int from = level(before);
        int to = level(after);
        for (int lv = from + 1; lv <= to; lv++) {
            onLevelUp(player, lv);
        }
        for (int lv = to + 1; lv <= from; lv++) {
            QixiaNotice.push(player, Component.literal("声望跌落至 " + (lv - 1) + " 级")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static void onLevelUp(ServerPlayer player, int level) {
        QixiaNotice.push(player, Component.literal("◆ 侠义声望升至 " + level + " 级").withStyle(ChatFormatting.GOLD));
        player.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.2F + level * 0.04F);
        if (level == SHOP_BASIC_LEVEL) {
            QixiaNotice.push(player, Component.literal("　声望商店开了初级区：/qixia shop")
                    .withStyle(ChatFormatting.GREEN));
        }
        if (level == SHOP_ADVANCED_LEVEL) {
            QixiaNotice.push(player, Component.literal("　声望商店开了高级区，兵器残片能换东西")
                    .withStyle(ChatFormatting.GREEN));
        }
        if (level == ULTIMATE_LEVEL) {
            QixiaNotice.push(player, Component.literal("★ 侠名远扬。终极奥义开了：/qixia ultimate")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** 误伤平民 / 死亡惩罚用。 */
    public static void lose(ServerPlayer player, int amount, String reason) {
        add(player, -Math.abs(amount), reason);
    }

    public static int ultimateCooldownTicks() {
        return 20 * 60 * 30;
    }
}
