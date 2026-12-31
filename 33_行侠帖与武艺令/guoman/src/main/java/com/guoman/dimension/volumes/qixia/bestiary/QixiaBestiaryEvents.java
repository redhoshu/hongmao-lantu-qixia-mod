package com.guoman.dimension.volumes.qixia.bestiary;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.QixiaNotice;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Server-only first discovery. Proximity, browsing a chest and opening a recipe do not count. */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaBestiaryEvents {

    private QixiaBestiaryEvents() {
    }

    public static boolean acquire(ServerPlayer player,ItemStack stack){
        if(player.isSpectator() || stack.isEmpty())return false;
        var entry=FieldIndex.byItem(stack.getItem());
        if(!QixiaBestiaryCatalog.unlock(player,entry))return false;
        announce(player,entry,"入手");
        return true;
    }
    public static void scan(ServerPlayer player){
        if(player.isSpectator())return;
        var inv=player.getInventory();
        for(int i=0;i<inv.getContainerSize();i++)acquire(player,inv.getItem(i));
        if(player.containerMenu!=null)acquire(player,player.containerMenu.getCarried());
    }
    @SubscribeEvent public static void inventory(PlayerTickEvent.Post event){
        if(event.getEntity() instanceof ServerPlayer p && p.tickCount%5==0)scan(p);
    }
    @SubscribeEvent public static void picked(ItemEntityPickupEvent.Post event){
        if(event.getPlayer() instanceof ServerPlayer p && event.getCurrentStack().getCount()<event.getOriginalStack().getCount())
            acquire(p,event.getOriginalStack());
    }
    @SubscribeEvent public static void crafted(PlayerEvent.ItemCraftedEvent event){
        if(event.getEntity() instanceof ServerPlayer p)acquire(p,event.getCrafting());
    }
    @SubscribeEvent public static void smelted(PlayerEvent.ItemSmeltedEvent event){
        if(event.getEntity() instanceof ServerPlayer p)acquire(p,event.getSmelting());
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isSpectator() || event.getEntity() == player) {
            return;
        }
        QixiaBestiaryEntry entry = FieldIndex.byType(event.getEntity().getType());
        // 普通喽啰、野兽和协助击杀不产生图鉴收益。只有玩家亲自造成最后一击的
        // 命名 Boss 才进入「击败」记录，避免把队友/环境伤害误算到玩家名下。
        if (!isBoss(entry)) {
            return;
        }
        if (QixiaBestiaryCatalog.unlock(player, entry)) {
            announce(player, entry, "击败");
        }
    }

    /** 挑战结算的唯一图鉴收口。挑战胜利由 {@link com.guoman.dimension.volumes.qixia.QixiaTrial} 调用。 */
    public static boolean challengeSuccess(ServerPlayer player, QixiaIdentity identity) {
        if (player == null || identity == null || player.isSpectator()) {
            return false;
        }
        QixiaBestiaryEntry entry = QixiaBestiaryCatalog.ofIdentity(identity);
        if (entry == null) {
            return false;
        }
        // 结识过七侠以后仍然要把挑战成功算作本人的收益。收录状态与结算奖励分开，
        // 否则玩家先右键认识 NPC，再完成试剑时会被错误地判成“没有新收益”。
        boolean first = QixiaBestiaryCatalog.unlock(player, entry);
        announce(player, entry, "挑战成功");
        return first;
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onObserve(PlayerInteractEvent.EntityInteract event) {
        if (observe(event, event.getTarget())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onObserveSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (observe(event, event.getTarget())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    /** @return true 表示这次交互已经被图鉴吃掉，调用方负责取消事件 */
    private static boolean observe(PlayerInteractEvent event, Entity target) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return false;
        }
        if(player.isSpectator() || !player.isAlive() || !target.isAlive() || player.level()!=target.level()
                || !player.canInteractWithEntity(target,0) || !player.hasLineOfSight(target))return false;
        // Let ordinary right clicks continue to dialogue, trade, tame or feed.
        if(!player.isShiftKeyDown() || !player.getItemInHand(event.getHand()).is(QixiaItems.BESTIARY.get())){
            if(event instanceof PlayerInteractEvent.EntityInteract){
                var entry=FieldIndex.byType(target.getType());
                if(isEncounterable(entry) && QixiaBestiaryCatalog.unlock(player,entry))announce(player,entry,"结识");
            }
            return false;
        }
        // Only consume the dedicated observation gesture.
        QixiaBestiaryEntry entry = FieldIndex.byType(target.getType());
        if (entry == null || !isEncounterable(entry) || !target.isAlive()) {
            return false;
        }
        if (QixiaBestiaryCatalog.unlock(player, entry)) {
            announce(player, entry, "观察到");
        } else {
            QixiaNotice.push(player, Component.literal("《").append(entry.title()).append("》已在录中。")
                    .withStyle(ChatFormatting.GRAY));
        }
        // 吃掉这次交互：否则潜行右键会顺带打开箱子、给动物喂食、把村民叫成交易界面
        return true;
    }

    private static void announce(ServerPlayer player, QixiaBestiaryEntry entry, String how) {
        int n = FieldIndex.count(player);
        player.getPersistentData().putString("qixia:last_seen",entry.id());
        // 结识和入手只记录收藏进度，不发经验收益。收益只来自 Boss 最后一击或挑战胜利。
        boolean reward = "击败".equals(how) || "挑战成功".equals(how);
        int xp=player.isCreative() || !reward ? 0 : FieldIndex.xp(n);
        if (xp>0) player.giveExperiencePoints(xp);
        player.playNotifySound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
                net.minecraft.sounds.SoundSource.PLAYERS,.55f,n%5==0?1.45f:1.1f);
        player.displayClientMessage(Component.literal("§6"+FieldIndex.rank(n)+"  §f"+how+"《")
                .append(entry.title())
                .append("》  §e"+n+"/"+FieldIndex.size()+(xp==0?"":"  §a+"+xp+" 经验")),true);
    }

    private static boolean isEncounterable(QixiaBestiaryEntry entry) {
        if (entry == null || entry.item() || isBoss(entry)) {
            return false;
        }
        // 乡亲、七侠和有明确剧情身份的魔教 NPC 可以通过结识/观察收录。
        return entry.kind() != QixiaBestiaryKind.BEAST && entry.kind() != QixiaBestiaryKind.RARE;
    }

    private static boolean isBoss(QixiaBestiaryEntry entry) {
        if (entry == null || entry.item()) {
            return false;
        }
        return switch (entry.id()) {
            case "qixia_heart_tiger", "qixia_zhu_wujie", "qixia_niu_xuanfeng",
                    "qixia_hei_xiaohu", "qixia_ju_mang" -> true;
            default -> false;
        };
    }

}
