package com.guoman.dimension.volumes.qixia;
import com.guoman.dimension.client.rig.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.level.block.*;
import java.io.File;

/** The QA world, normal bell packet, production renderer. Freeze only the rehearsal clock for capture. */
final class Stage12Field {
    private static int ticks,ready,frame;
    private static volatile boolean sent,leaving;
    static boolean sample(Minecraft mc) throws Exception {
        if(++ticks>4200)throw new AssertionError("umbrella timeout at "+frame);
        var host=mc.getSingleplayerServer();
        if(host==null||mc.player==null||mc.level==null)return false;
        var id=mc.player.getUUID();
        if(ticks==1){
            mc.options.hideGui=true;
            host.execute(()->{
                var p=host.getPlayerList().getPlayer(id);
                var w=host.getLevel(QixiaDimension.DIMENSION);
                if(!QixiaDimension.toUmbrella(p,w))throw new AssertionError("umbrella-teleport");
                w.setDayTime(1000);
            });
        }
        if(leaving){
            if(mc.level.dimension()==QixiaDimension.DIMENSION || UmbrellaPlay.playing() || mc.getOverlay()!=null || mc.screen!=null)return false;
            mc.options.hideGui=false;
            System.out.println("QA06-PASS umbrella-return-and-cleared");
            return true;
        }
        if(mc.level.dimension()!=QixiaDimension.DIMENSION || mc.getOverlay()!=null || mc.screen!=null)return false;
        if(++ready==70){
            var bp=QixiaScenery.UMBRELLA_COURT.offset(-2,3,10);
            if(!mc.level.getBlockState(bp).is(Blocks.BELL))throw new AssertionError("client bell missing");
            Stage12Lens.frame(0);
            host.execute(()->{
                var w=host.getLevel(QixiaDimension.DIMENSION);
                if(!QixiaScenery.audience(host.getPlayerList().getPlayer(id)))throw new AssertionError("stage bounds");
                System.out.println("QA06-PASS umbrella-court-raid-exclusion");
                sent=((BellBlock)Blocks.BELL).attemptToRing(w,bp,null);
            });
        }
        if(ready<70 || !sent || !UmbrellaPlay.playing() || !Stage12Lens.ready())return false;
        if(mc.player.distanceToSqr(net.minecraft.world.phys.Vec3.atBottomCenterOf(QixiaScenery.UMBRELLA_COURT.offset(0,3,10)))>.12
                || mc.player.hurtTime>0)throw new AssertionError("spectator interrupted at "+frame);
        if(frame%60==0)System.out.println("QA06-PASS umbrella-bell-frame-"+frame);
        try(var shot=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            shot.writeToFile(new File(mc.gameDirectory,"stage12-"+frame+".png"));
        }
        if(++frame<720){Stage12Lens.frame(frame);return false;}
        Stage12Lens.reset();
        System.out.println("QA06-PASS umbrella-720-frames");
        leaving=true;
        host.execute(()->{
            host.tickRateManager().setTickRate(20);
            QixiaDimension.leave(host.getPlayerList().getPlayer(id));
        });
        return false;
    }
}
