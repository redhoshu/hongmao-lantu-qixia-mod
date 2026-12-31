package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 剧情信物图鉴（方案 8.2）。
 *
 * <p>21 件 = 7 角色 × 3 类。三条用途拧在一起，这是本卷"收集驱动剧情"的核心：
 * <ul>
 *   <li><b>心印 7 枚</b> → 开玉蟾宫山门（{@link QixiaBlocks.QixiaGateBlock}）；</li>
 *   <li><b>心印 7 枚</b> → 满足七剑合璧的前置（{@link QixiaUltimate}）；</li>
 *   <li><b>21 件全</b> → 隐藏坐骑玉麒麟（{@link #MOUNT_FLAG}）。</li>
 * </ul>
 *
 * <p>去重靠 persistent data 里的布尔位，不靠背包：信物可以丢、可以存箱子、可以被别人捡走，
 * 但"你见过它"这件事一旦成立就不再撤销——图鉴是记录，不是库存。
 */
public final class QixiaCodex {

    public static final String MOUNT_FLAG = "qixia:mount_yulin";
    public static final int TOTAL = 21;

    private QixiaCodex() {
    }

    public static String tokenId(QixiaIdentity identity, String kind) {
        return identity.tokenItemId(kind);
    }

    /**
     * 记一件信物。
     *
     * @param reason 来源描述（"第 3 章结算"/"伏击战利品兑换" 等），直接进提示
     * @return true 表示第一次获得；false 表示早就有，调用方不必再给物品
     */
    public static boolean grant(ServerPlayer player, QixiaIdentity identity, String kind, String reason) {
        String tokenId = tokenId(identity, kind);
        if (!QixiaPlayerData.grantToken(player, tokenId)) {
            return false;
        }
        ItemStack stack = new ItemStack(QixiaItems.token(tokenId).get());
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        String label = kindLabel(kind);
        QixiaNotice.push(player, Component.literal("◇ 信物入册：" + identity.cn() + "·" + label
                + "（" + QixiaPlayerData.tokenCount(player) + "/" + TOTAL + "）"
                + (reason.isEmpty() ? "" : "　来源：" + reason)).withStyle(ChatFormatting.LIGHT_PURPLE));

        if (kind.equals(QixiaItems.KIND_XINYIN)) {
            int xinyin = QixiaPlayerData.xinyinCount(player);
            if (xinyin == 7) {
                QixiaNotice.push(player, Component.literal(
                        "★ 七枚心印共鸣。循山河图去往黑虎崖，与黑心虎决战。")
                        .withStyle(ChatFormatting.GOLD));
            } else {
                QixiaNotice.push(player, Component.literal("　心印 " + xinyin + "/7")
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        checkMount(player);
        return true;
    }

    /**
     * 七侠残影试炼的结算口：给一枚"还缺的心印"，优先给别人的。
     *
     * <p>为什么要有这个口子：一条线走完只能拿到自己的那枚心印，
     * 而山门要七枚、合璧也要七枚——不补这个"残影代授"的机制，
     * 玩家就得把七条线全通两遍才能开门，节奏会烂掉。
     *
     * @return 授予的心印主人；全齐时返回 null（折算成声望）
     */
    public static QixiaIdentity grantAnyMissingXinyin(ServerPlayer player, String reason) {
        QixiaIdentity self = QixiaPlayerData.identity(player);
        List<QixiaIdentity> candidates = new ArrayList<>();
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            if (identity != self && !QixiaPlayerData.hasToken(player, tokenId(identity, QixiaItems.KIND_XINYIN))) {
                candidates.add(identity);
            }
        }
        if (candidates.isEmpty()) {
            for (QixiaIdentity identity : QixiaIdentity.all()) {
                if (!QixiaPlayerData.hasToken(player, tokenId(identity, QixiaItems.KIND_XINYIN))) {
                    candidates.add(identity);
                }
            }
        }
        if (candidates.isEmpty()) {
            QixiaReputation.add(player, 300, "心印齐了");
            return null;
        }
        QixiaIdentity chosen = candidates.get(player.getRandom().nextInt(candidates.size()));
        grant(player, chosen, QixiaItems.KIND_XINYIN, reason);
        return chosen;
    }

    /** 21 件全：解锁玉麒麟，并且只解锁一次。 */
    public static void checkMount(ServerPlayer player) {
        if (QixiaPlayerData.flag(player, MOUNT_FLAG)) {
            return;
        }
        if (QixiaPlayerData.tokenCount(player) < TOTAL) {
            return;
        }
        QixiaPlayerData.setFlag(player, MOUNT_FLAG, true);
        ItemStack whistle = new ItemStack(QixiaItems.YULIN_WHISTLE.get());
        if (!player.getInventory().add(whistle)) {
            player.drop(whistle, false);
        }
        QixiaNotice.push(player, Component.literal(
                "★★ 二十一件信物尽归图鉴——玉麒麟踏月而来，把笛子交到你手里。")
                .withStyle(ChatFormatting.GOLD));
        player.playNotifySound(net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** 还缺哪几件（/qixia codex 用）。 */
    public static List<String> missing(ServerPlayer player) {
        List<String> missing = new ArrayList<>();
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            for (String kind : QixiaItems.TOKEN_KINDS) {
                String tokenId = tokenId(identity, kind);
                if (!QixiaPlayerData.hasToken(player, tokenId)) {
                    missing.add(identity.cn() + "·" + kindLabel(kind));
                }
            }
        }
        return missing;
    }

    private static String kindLabel(String kind) {
        return switch (kind) {
            case QixiaItems.KIND_SUISHEN -> "随身物";
            case QixiaItems.KIND_CANPIAN -> "兵器残片";
            default -> "心印";
        };
    }

    // Numbered exchange slips keep undiscovered names out of the command suggestions.
    public static List<String> slips(){
        return java.util.stream.IntStream.rangeClosed(1,TOTAL).mapToObj(i->"n"+i).toList();
    }
    private static String slipFor(String wanted){
        int i=0;
        for(var who:QixiaIdentity.all())for(String kind:QixiaItems.TOKEN_KINDS){
            i++;
            if(tokenId(who,kind).equals(wanted))return "n"+i;
        }
        return wanted;
    }
    private static String resolveSlip(String slip){
        int i=0;
        for(var who:QixiaIdentity.all())for(String kind:QixiaItems.TOKEN_KINDS)
            if(slip.equals("n"+(++i)))return tokenId(who,kind);
        return slip;
    }
    private static String ownerName(ServerPlayer player,QixiaIdentity who){
        var e=com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryCatalog.ofIdentity(who);
        return com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryCatalog.unlocked(player,e)?who.cn():"未访";
    }

    public static void printMissing(ServerPlayer player) {
        int gaps = missing(player).size();
        if (gaps == 0) {
            player.sendSystemMessage(Component.literal("七侠信物已集齐，图鉴圆满！").withStyle(ChatFormatting.GOLD));
            return;
        }
        player.sendSystemMessage(Component.literal("缺少 " + gaps + " 件信物。点击编号填入兑换命令，每件需 3 个伏击战利品，回车确认。"));
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            var line = Component.empty();
            for (String kind : QixiaItems.TOKEN_KINDS) {
                String id = tokenId(identity, kind);
                if (QixiaPlayerData.hasToken(player, id)) continue;
                line.append(Component.literal("[" + ownerName(player,identity) + "·" + slipFor(id) + "] ").withStyle(style -> style
                        .withColor(ChatFormatting.AQUA).withClickEvent(new net.minecraft.network.chat.ClickEvent(
                                net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND, "/qixia codex redeem " + slipFor(id)))));
            }
            if (!line.getSiblings().isEmpty()) player.sendSystemMessage(line);
        }
    }

    public static void print(ServerPlayer player) {
        QixiaNotice.push(player, Component.literal("─ 剧情信物图鉴 " + QixiaPlayerData.tokenCount(player)
                + "/" + TOTAL + " ─").withStyle(ChatFormatting.LIGHT_PURPLE));
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            StringBuilder line = new StringBuilder("§7" + ownerName(player,identity) + "：");
            for (String kind : QixiaItems.TOKEN_KINDS) {
                boolean owned = QixiaPlayerData.hasToken(player, tokenId(identity, kind));
                line.append(owned ? "§a■" : "§8□");
            }
            line.append("  §7随身物 / 兵器残片 / 心印");
            QixiaNotice.push(player, Component.literal(line.toString()));
        }
        player.sendSystemMessage(Component.literal("心印 " + QixiaPlayerData.xinyinCount(player)
                + "/7　查看缺件与兑换：/qixia codex missing").withStyle(ChatFormatting.YELLOW));
        if (QixiaPlayerData.flag(player, MOUNT_FLAG)) {
            QixiaNotice.push(player, Component.literal("玉麒麟在图鉴末尾留了枚蹄印。")
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    /**
     * 敌方信物兑换（方案 7.3 的伏击战利品出口）。
     *
     * <p>单人不可能靠自己的路线凑齐 21 件——所以他人信物必须有一条"打出来"的路：
     * 3 个伏击战利品换 1 件指定信物，缺哪件换哪件。
     */
    @Nullable
    public static String redeem(ServerPlayer player, String input, int cost) {
        String tokenId=resolveSlip(input);
        if (!QixiaItems.isToken(tokenId)) {
            return "没有这件信物：" + tokenId;
        }
        if (QixiaPlayerData.hasToken(player, tokenId)) {
            return "这件信物早记过了";
        }
        QixiaIdentity owner = QixiaItems.tokenOwner(tokenId);
        String kind = QixiaItems.tokenKind(tokenId);
        if (owner == null || kind.isEmpty() || cost <= 0) {
            return "兑换数据无效：" + tokenId;
        }
        String err=spend(player,cost);
        if(err!=null)return err;
        grant(player, owner, kind, "伏击战利品兑换");
        return "✔ 已兑换 " + owner.cn() + " 的信物";
    }

    public static String restoreWhistle(ServerPlayer p){
        if(!QixiaPlayerData.flag(p,MOUNT_FLAG)||p.getInventory().countItem(QixiaItems.YULIN_WHISTLE.get())>0||
            p.getInventory().getFreeSlot()<0)return "目前不能补领。";
        String err=spend(p,com.guoman.dimension.volumes.qixia.journey.Keepsakes.PRICE);
        if(err!=null)return err;
        p.getInventory().add(QixiaItems.YULIN_WHISTLE.get().getDefaultInstance());
        return "已补领玉麒麟笛。";
    }
    @Nullable
    private static String spend(ServerPlayer player,int cost){
        ItemStack relic = new ItemStack(QixiaItems.AMBUSH_RELIC.get());
        // 先用与扣除相同的组件匹配规则核算所有槽位，不足时绝不改背包。
        int available = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack slot = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(slot, relic)) available += slot.getCount();
        }
        if (available < cost) {
            return "伏击战利品不够：还差 " + (cost - available) + " 个，未扣除材料";
        }
        int need = cost;
        for (int i = 0; i < player.getInventory().getContainerSize() && need > 0; i++) {
            ItemStack slot = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(slot, relic)) {
                int take = Math.min(need, slot.getCount());
                slot.shrink(take);
                need -= take;
            }
        }
        player.getInventory().setChanged();
        return null;
    }
}
