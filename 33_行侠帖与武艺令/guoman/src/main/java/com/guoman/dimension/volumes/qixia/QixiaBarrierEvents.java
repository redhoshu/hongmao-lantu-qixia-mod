package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * 幕里的"碰不得"：方块、人物、手里的刀，全在这一层拦。
 *
 * <p>为什么不在 tick 里写"不许"：原版对左键长按、右键连点、右键喂食都有各自入口，
 * 只在 tick 里拦会漏（比如长按挖掘的进度是自己算的）。这里按事件逐个堵：
 * <ol>
 *   <li>敲方块 / 放方块 → {@code PlayerInteractEvent.LeftClickBlock / RightClickBlock}；</li>
 *   <li>方块真碎了 → {@code BlockEvent.BreakEvent}（长按的进度在客户端算，这里兜最后一刀）；</li>
 *   <li>碰人物、动物、箱子船 → {@code EntityInteract / EntityInteractSpecific}；</li>
 *   <li>动刀 → {@code AttackEntityEvent}（创造与旁观整类不拦，见 {@link QixiaBarrier#exempt}）；</li>
 *   <li>离开次元就把屏幕上的幕撤掉。</li>
 * </ol>
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaBarrierEvents {

    private QixiaBarrierEvents() {
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!QixiaBarrier.blocked(event.getEntity())) {
            return;
        }
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && QixiaBarrier.blocked(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!QixiaBarrier.blocked(event.getEntity())) {
            return;
        }
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (QixiaBarrier.blocked(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (QixiaBarrier.blocked(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (QixiaBarrier.blocked(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            QixiaBarrier.clear(player);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getPersistentData().putInt("qixia:barrier_ring", QixiaBarrier.NONE);
        }
    }
}
