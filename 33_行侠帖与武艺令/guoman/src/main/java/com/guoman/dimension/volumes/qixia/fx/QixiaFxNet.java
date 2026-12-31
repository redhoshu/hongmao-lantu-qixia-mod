package com.guoman.dimension.volumes.qixia.fx;

import com.guoman.dimension.GuomanMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import com.guoman.dimension.volumes.qixia.QixiaConsole;
import com.guoman.dimension.volumes.qixia.QixiaUnionMemory;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 剑光与交互消息的收发登记。版本号 {@code 1}。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaFxNet {

    private QixiaFxNet() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(FireCut.TYPE,FireCut.CODEC,(cut,ctx)->{
            if(FMLEnvironment.dist==Dist.CLIENT)
                ctx.enqueueWork(()->com.guoman.dimension.client.fx.Pyre.receive(cut));
        });
        registrar.playToClient(QixiaUnionMemory.Cue.TYPE,QixiaUnionMemory.Cue.CODEC,(cue,ctx)->{
            if(FMLEnvironment.dist==Dist.CLIENT)
                ctx.enqueueWork(()->com.guoman.dimension.client.rig.UnionStage.memory(cue));
        });
        registrar.playToServer(QixiaConsole.Request.TYPE,QixiaConsole.Request.CODEC,(request,ctx)->{
            if(ctx.player() instanceof net.minecraft.server.level.ServerPlayer p)
                ctx.enqueueWork(()->QixiaConsole.handle(p,request));
        });
        registrar.playToClient(QixiaConsole.Snapshot.TYPE,QixiaConsole.Snapshot.CODEC,(status,ctx)->{
            if(FMLEnvironment.dist==Dist.CLIENT)
                ctx.enqueueWork(()->com.guoman.dimension.client.console.SwordDesk.receive(status));
        });
        registrar.playToServer(SongNote.TYPE,SongNote.CODEC,(note,ctx)->{
            if(ctx.player() instanceof net.minecraft.server.level.ServerPlayer p)
                ctx.enqueueWork(()->{com.guoman.dimension.volumes.qixia.QinItem.recite(p,note.index());});
        });
        registrar.playToClient(SongNote.Pluck.TYPE,SongNote.Pluck.CODEC,(pluck,ctx)->{
            if(FMLEnvironment.dist==Dist.CLIENT)
                ctx.enqueueWork(()->com.guoman.dimension.client.rig.QinPerformance.listen(pluck.player()));
        });
        registrar.playToClient(RiseSignal.TYPE,RiseSignal.CODEC,(p,ctx)->{
            if(FMLEnvironment.dist==Dist.CLIENT)ctx.enqueueWork(()->com.guoman.dimension.client.ClientRise.receive(p));
        });
        event.registrar("2").playToClient(FireFront.TYPE,FireFront.CODEC,(p,ctx)->{
            if(FMLEnvironment.dist==Dist.CLIENT)ctx.enqueueWork(()->com.guoman.dimension.client.fx.FireSky.receive(p));
        });
        registrar.playToClient(BladeSignal.TYPE,BladeSignal.CODEC,(p,ctx)->{
            if(FMLEnvironment.dist==Dist.CLIENT)ctx.enqueueWork(()->com.guoman.dimension.client.fx.BladeLight.accept(p));
        });
        registrar.playToClient(com.guoman.dimension.volumes.qixia.FlightState.TYPE,com.guoman.dimension.volumes.qixia.FlightState.CODEC,
                (p,ctx)->{ if(FMLEnvironment.dist==Dist.CLIENT) ctx.enqueueWork(()->com.guoman.dimension.client.CloudStep.accept(p)); });
        registrar.playToClient(com.guoman.dimension.volumes.qixia.bestiary.BestiaryDetails.Page.TYPE,
                com.guoman.dimension.volumes.qixia.bestiary.BestiaryDetails.Page.CODEC,
                (p,ctx)->{ if(FMLEnvironment.dist==Dist.CLIENT) ctx.enqueueWork(()->com.guoman.dimension.client.bestiary.FieldGuideScreen.receive(p)); });
        registrar.playToClient(Beat.TYPE,Beat.CODEC,(payload,ctx)->{
            if(FMLEnvironment.dist==Dist.CLIENT)ctx.enqueueWork(()->com.guoman.dimension.client.DramaHud.accept(payload));
        });
        registrar.playToClient(StrokePayload.TYPE,StrokePayload.CODEC,(payload,context)->{
            if(FMLEnvironment.dist==Dist.CLIENT)context.enqueueWork(()->com.guoman.dimension.client.fx.InkTrail.receive(payload));
        });
        registrar.playToClient(QixiaFxPayload.TYPE, QixiaFxPayload.STREAM_CODEC, QixiaFxNet::handle);
        // v16.19：木桩报数（伤害数字）
        registrar.playToClient(com.guoman.dimension.volumes.qixia.QixiaHitPayload.TYPE,
                com.guoman.dimension.volumes.qixia.QixiaHitPayload.STREAM_CODEC, QixiaFxNet::handleHit);
        // v16.20：御剑按键（客户端 → 服务端，起 / 收）
        registrar.playToServer(com.guoman.dimension.volumes.qixia.QixiaFlightPayload.TYPE,
                com.guoman.dimension.volumes.qixia.QixiaFlightPayload.STREAM_CODEC, QixiaFxNet::handleFlight);
    }

    private static void handleFlight(com.guoman.dimension.volumes.qixia.QixiaFlightPayload payload,
                                     IPayloadContext context) {
        if (!(context.player() instanceof net.minecraft.server.level.ServerPlayer player)) {
            return;
        }
        context.enqueueWork(() -> com.guoman.dimension.volumes.qixia.QixiaSwordFlight.request(player,payload.requested()));
    }

    private static void handleHit(com.guoman.dimension.volumes.qixia.QixiaHitPayload payload,
                                  IPayloadContext context) {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        context.enqueueWork(() -> com.guoman.dimension.client.fx.QixiaHitNumbers.accept(payload));
    }

    private static void handle(QixiaFxPayload payload, IPayloadContext context) {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        context.enqueueWork(() -> com.guoman.dimension.client.fx.QixiaFxClient.accept(payload));
    }
}

