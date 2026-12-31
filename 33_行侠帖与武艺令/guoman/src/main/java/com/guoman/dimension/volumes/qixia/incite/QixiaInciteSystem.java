package com.guoman.dimension.volumes.qixia.incite;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 离间令的装配点：把 {@link QixiaInciteRuntime#tick} 挂到服务端 tick 上。
 *
 * <p>为什么单独一个类、由卷的 {@code register} 调 {@link #init(IEventBus)}：
 * 本工程每卷一个装配点（{@code QixiaVolume.register}），物品表只管登记物品，
 * 不在静态初始化里偷偷往游戏总线上挂监听——那样一旦有人只引用 {@code QixiaItems} 的常量
 * 就会连带注册事件，排查起来无迹可循。
 */
public final class QixiaInciteSystem {

    private QixiaInciteSystem() {
    }

    public static void init(IEventBus modEventBus) {
        // 游戏总线（不是 mod 总线）：tick 事件在 NeoForge.EVENT_BUS 上
        NeoForge.EVENT_BUS.addListener(QixiaInciteSystem::onServerTick);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGH,QixiaInciteSystem::select);
        NeoForge.EVENT_BUS.addListener(QixiaInciteSystem::stop);
    }

    private static void stop(net.neoforged.neoforge.event.server.ServerStoppedEvent event){QixiaInciteRuntime.reset();}
    private static void select(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract event){
        if(!(event.getItemStack().getItem() instanceof QixiaInciteStaffItem) || event.getEntity().isSpectator())return;
        QixiaInciteStaffItem.choose(event.getEntity(),event.getItemStack(),event.getTarget());
        event.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }
    private static void onServerTick(ServerTickEvent.Post event) {
        // 表空时直接返回：绝大多数 tick 不会进这个函数体
        if (!QixiaInciteRuntime.hasOrders()) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            QixiaInciteRuntime.tick(level);
        }
    }

    /** 自检：给指令/日志用，答"现在有几条离间指令在跑"。 */
    public static String probe() {
        return "[七侠] 离间令：在册 " + QixiaInciteRuntime.activeCount() + " 条";
    }
}