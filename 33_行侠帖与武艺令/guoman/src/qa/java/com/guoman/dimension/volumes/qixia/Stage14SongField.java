package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.rig.RecitalScreen;
import com.guoman.dimension.client.rig.QinPerformance;
import net.minecraft.client.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import java.io.File;

final class Stage14SongField {
    private static CameraType camera;
    private static boolean hidden;
    private static int step,age,ticks;
    private static ItemStack held;
    private static volatile boolean restored;
    private static void shot(Minecraft mc,String name)throws Exception{
        try(var image=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            image.writeToFile(new File(mc.gameDirectory,"song14-"+name+".png"));
        }
    }
    static boolean sample(Minecraft mc)throws Exception{
        if(step==5)return true;
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return false;
        if(++age>240)throw new AssertionError("song14 timeout "+step+" screen "+mc.screen);
        var host=mc.getSingleplayerServer();
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());
        ticks++;
        switch(step){
            case 0->{
                if(mc.screen!=null)return false;
                camera=mc.options.getCameraType();hidden=mc.options.hideGui;
                mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;
                host.execute(()->{
                    held=p.getMainHandItem().copy();
                    Stage13AirField.stage(p);
                    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(QixiaItems.QIN.get()));
                    p.inventoryMenu.broadcastChanges();
                });
                step=1;ticks=0;
            }
            case 1->{
                if(ticks<26||!QinItem.canRecite(mc.player))return false;
                KeyMapping.click(RecitalScreen.Keys.OPEN.getKey());
                step=2;ticks=0;
            }
            case 2->{
                if(ticks<5||!(mc.screen instanceof RecitalScreen s))return false;
                if(s.isPauseScreen() || !QinPerformance.active(mc.player))throw new AssertionError("song14 pose");
                s.keyPressed('K',0,0);s.keyReleased('K',0,0);
                step=3;ticks=0;
            }
            case 3->{
                if(ticks==3)shot(mc,"free");
                if(ticks==6){mc.screen.keyPressed(262,0,0);mc.screen.keyPressed('A',0,0);mc.screen.keyReleased('A',0,0);}
                if(ticks==14)mc.screen.mouseClicked(mc.screen.width/2-48,Math.max(6,Math.min(32,mc.screen.height/12))+54,0);
                if(ticks==17)shot(mc,"score");
                if(ticks<20)return false;
                mc.screen.keyPressed(256,0,0);
                if(mc.screen!=null||QinPerformance.active(mc.player))throw new AssertionError("song14 close");
                mc.options.hideGui=hidden;mc.options.setCameraType(camera);
                host.execute(()->{
                    Stage13AirField.restore(p);
                    p.setItemInHand(InteractionHand.MAIN_HAND,held);
                    p.inventoryMenu.broadcastChanges();restored=true;
                });
                step=4;ticks=0;
            }
            case 4->{
                if(!restored||ticks<8||!ItemStack.matches(held,mc.player.getMainHandItem()))return false;
                System.out.println("QA06-PASS song14-open-free-guide-close");
                step=5;return true;
            }
        }
        return false;
    }
}
