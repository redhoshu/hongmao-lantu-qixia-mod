package com.guoman.dimension.volumes.qixia;
import com.guoman.dimension.volumes.qixia.combat.CombatStroke;


import com.guoman.dimension.volumes.qixia.combat.QixiaArms;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;


/**
 * 终极奥义「七剑合璧」（方案 8.3 的满级出口）。
 *
 * <p>两个前提缺一不可：声望 10 级「侠名远扬」+ 七枚心印（七道剑魂）。
 * 前者是"你在这个世界做过什么"，后者是"你有没有把七个人的故事都走完"——
 * 只靠刷怪刷满声望的人拿不到，只靠收集不走剧情的人也拿不到。
 *
 * <p>效果按"救命"而不是"秒杀"设计：12 格内敌对生物受一次按声望缩放的真实伤害并被击退，
 * 自己回 8 点并获得 10 秒抗性——它是翻盘键，不是无脑清场键。冷却 30 分钟。
 */
public final class QixiaUltimate {

    public static final String COOLDOWN_KEY = "qixia:ultimate_cd";

    private QixiaUltimate() {
    }

    public static boolean ready(ServerPlayer player) {
        return QixiaReputation.level(player) >= QixiaReputation.ULTIMATE_LEVEL
                && QixiaPlayerData.xinyinCount(player) >= 7
                && !QixiaUltimatePerformance.active(player)
                && player.getPersistentData().getInt(COOLDOWN_KEY) <= 0;
    }

    /** 施放。返回 false 时把原因写进聊天栏。 */
    public static boolean cast(ServerPlayer player) {
        if (player==null || !(player.level() instanceof ServerLevel)) {
            return false;
        }
        // v16.41：合璧也得握着自己的那柄剑，空手喊不来七剑
        QixiaIdentity owner = QixiaPlayerData.identity(player);
        if (owner==null || !player.isAlive() || player.isSpectator() || player.isRemoved()) {
            player.displayClientMessage(Component.literal("§7请先选择七侠身份，再使七剑合璧。"),true);
            return false;
        }
        if (!QixiaArms.check(player, QixiaArms.ofSword(owner), "七剑合璧")) {
            return false;
        }
        if (CombatStroke.winding(player)||!com.guoman.dimension.volumes.qixia.combat.EpicArts.free(player)) {
            player.displayClientMessage(Component.literal("§7上一式尚未收势，暂时不能合璧。"),true);
            return false;
        }
        if (QixiaReputation.level(player) < QixiaReputation.ULTIMATE_LEVEL) {
            player.displayClientMessage(Component.literal("合璧需要侠义声望 10 级（当前 "
                    + QixiaReputation.level(player) + " 级）").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        int xinyin = QixiaPlayerData.xinyinCount(player);
        if (xinyin < 7) {
            player.displayClientMessage(Component.literal("七剑不合：心印 " + xinyin + "/7")
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        int cooldown = player.getPersistentData().getInt(COOLDOWN_KEY);
        if (cooldown > 0) {
            player.displayClientMessage(Component.literal("合璧尚需 "
                    + (cooldown / 20) + " 秒冷却").withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        if (QixiaUltimatePerformance.active(player)) {
            player.displayClientMessage(Component.literal("§7七剑合璧正在演出中。"), true);
            return false;
        }
        if (!QixiaUltimatePerformance.canStartAt(player)) {
            player.displayClientMessage(Component.literal("§7合璧地点不对。请前往金鞭溪客栈、奔雷谷、七剑山谷、火枫林、寒冰洞、紫云渡或玉蟾宫。"), true);
            return false;
        }
        if (!QixiaUltimatePerformance.start(player, 7,
                QixiaUltimatePerformance.locationFor(player), false)) return false;
        QixiaNotice.push(player, Component.literal("★ 七剑合璧：七剑归位，蓄势中。")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    /** Called once per server player tick so key-frame damage stays server authoritative. */
    public static void tickPerformance(ServerPlayer player) {
        QixiaUltimatePerformance.tick(player);
    }

    /** 每 tick 递减冷却（由卷装配的玩家 tick 调）。 */
    public static void tickCooldown(ServerPlayer player) {
        int cooldown = player.getPersistentData().getInt(COOLDOWN_KEY);
        if (cooldown > 0) {
            player.getPersistentData().putInt(COOLDOWN_KEY, cooldown - 1);
        }
    }

    public static int remainingSeconds(ServerPlayer player) {
        return player.getPersistentData().getInt(COOLDOWN_KEY) / 20;
    }
}
