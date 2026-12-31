package com.guoman.dimension.volumes.qixia.combat;
import net.minecraft.world.entity.LivingEntity;

import com.guoman.dimension.GuomanMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import com.guoman.dimension.volumes.qixia.fx.QixiaSkillFx;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 战斗层的服务端心跳。
 *
 * <p>领域、阵法、封印这三样都是「有寿命的东西」，必须每 tick 推进一次；
 * 集中在一个订阅里，比每个类各自挂 {@code ServerTickEvent} 更省事，
 * 也保证三者的执行顺序不会因为注册顺序漂移（先判封印、再判阵法、最后推领域）。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaCombatEvents {

    private QixiaCombatEvents() {
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) { EpicArts.cancel(p);QixiaArtGates.cancel(p.getUUID()); }
    }
    @SubscribeEvent
    public static void changeLevel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) { EpicArts.cancel(p);QixiaArtGates.cancel(p.getUUID()); }
    }
    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) { EpicArts.cancel(p);QixiaArtGates.cancel(p.getUUID()); }
        else CombatStroke.cancel(event.getEntity());
    }
    @SubscribeEvent
    public static void leave(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof LivingEntity actor)
            CombatStroke.cancel(actor);
    }
    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        CombatStroke.clear();
        QixiaArtGates.clear();com.guoman.dimension.volumes.qixia.QixiaArts.clearPulses();
        EpicArts.clear();ArtSequences.clear();Footwork.clear();QixiaCataclysm.clear();
        com.guoman.dimension.volumes.qixia.QixiaRoads.clearPending();
    }
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            EpicArts.tick(p,p.level().getGameTime());
            ArtSequences.tick(p);
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            ArtSequences.resetTargets(level);
            QixiaArtGates.tick(level);
            QixiaFormations.tick(level);
            QixiaDomains.tick(level);
            QixiaCataclysm.tick(level);
        }
    }
}
