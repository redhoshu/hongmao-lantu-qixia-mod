package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * 对外接口（v16.29）：酒缸与蒸馏塔都是"容器"，别的模组的管子能接。
 *
 * <p>两面都开：流体（酒）与物品（粮曲味、碗瓶）。这一层不加任何限制——
 * 谁能接、接哪一面，交给方块自己的罐子去判断（缸只认酒，塔只认自己的口径）。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class QixiaFluidCaps {

    private QixiaFluidCaps() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, QixiaBrewKeg.BE.get(),
                (be, side) -> be.tank());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, QixiaStillBlock.BE.get(),
                (be, side) -> be.outTank());

        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, QixiaBrewKeg.BE.get(),
                (be, side) -> new InvWrapper(be));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, QixiaStillBlock.BE.get(),
                (be, side) -> new InvWrapper(be));
    }
}
