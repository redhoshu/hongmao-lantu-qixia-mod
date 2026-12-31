package com.guoman.dimension.volumes.qixia;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Claim the preview gesture on both sides so a preview cannot place or consume a block.
 * Empty-hand machine interactions (e.g. charging the inscribing table) stay untouched. */
@EventBusSubscriber(modid="guoman")
public final class QixiaProjectionEvents {
    private QixiaProjectionEvents() {}

    @SubscribeEvent
    public static void block(PlayerInteractEvent.RightClickBlock event) {
        var p=event.getEntity();
        if(!p.isShiftKeyDown() || p.isSpectator() || !QixiaProjection.supported(event.getItemStack()))return;
        if(event.getItemStack().getItem() instanceof QixiaMirrorItem
                && p.level().dimension().equals(QixiaDimension.DIMENSION))return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(p.level().isClientSide));
        if(p.level().isClientSide){
            var context=new BlockPlaceContext(p,event.getHand(),event.getItemStack(),event.getHitVec());
            com.guoman.dimension.client.qixia.still.QixiaStillClientBridge.preview(QixiaProjection.fromItem(context));
        }
    }

    @SubscribeEvent
    public static void mirror(PlayerInteractEvent.RightClickItem event){
        var p=event.getEntity();
        if(!p.isShiftKeyDown() || p.isSpectator() || !(event.getItemStack().getItem() instanceof QixiaMirrorItem)
                || p.level().dimension().equals(QixiaDimension.DIMENSION))return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(p.level().isClientSide));
        if(p.level().isClientSide)
            com.guoman.dimension.client.qixia.still.QixiaStillClientBridge.preview(QixiaProjection.rift(p));
    }
}
