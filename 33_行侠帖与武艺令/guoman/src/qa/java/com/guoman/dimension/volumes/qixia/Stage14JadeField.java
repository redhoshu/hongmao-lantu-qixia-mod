package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.*;
import net.minecraft.world.item.ItemStack;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.io.File;

final class Stage14JadeField {
    private static CameraType view;
    private static boolean hidden;
    private static ItemStack held;
    private static int age,phase,ticks,qi;
    private static volatile boolean restored;
    private static void shot(Minecraft mc,String label)throws Exception{
        try(var img=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            img.writeToFile(new File(mc.gameDirectory,"jade14-"+label+".png"));
        }
    }
    static boolean sample(Minecraft mc)throws Exception{
        if(phase==6)return true;
        if(mc.level==null||mc.player==null||mc.screen!=null||mc.getOverlay()!=null)return false;
        if(++age>240)throw new AssertionError("jade14-timeout "+phase+" "+mc.player.getTicksUsingItem());
        var host=mc.getSingleplayerServer();
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());
        var jade=QixiaItems.JADE.get();
        ticks++;
        switch(phase){
            case 0->{
                view=mc.options.getCameraType();hidden=mc.options.hideGui;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.hideGui=true;
                host.execute(()->{
                    held=p.getMainHandItem().copy();qi=QixiaQi.get(p);
                    Stage13AirField.stage(p);
                    p.teleportTo(p.serverLevel(),p.getX()-2,p.getY()-1,p.getZ()-5,0,-8);
                    p.setItemInHand(MAIN_HAND,new ItemStack(jade));QixiaQi.set(p,3);
                    p.inventoryMenu.broadcastChanges();
                });
                phase=1;ticks=0;
            }
            case 1->{
                if(ticks<25||!mc.player.getMainHandItem().is(jade)||!mc.player.onGround())return false;
                mc.options.keyShift.setDown(true);phase=2;ticks=0;
            }
            case 2->{
                if(ticks<7||!mc.player.isShiftKeyDown())return false;
                mc.options.keyUse.setDown(true);mc.gameMode.useItem(mc.player,MAIN_HAND);
                phase=3;
            }
            case 3->{
                if(mc.player.getTicksUsingItem()<32)return false;
                shot(mc,"seat");mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;
                phase=4;
            }
            case 4->{
                if(mc.player.getTicksUsingItem()<48)return false;
                shot(mc,"hands");mc.options.keyUse.setDown(false);
                mc.gameMode.releaseUsingItem(mc.player);mc.options.keyShift.setDown(false);
                mc.options.setCameraType(view);mc.options.hideGui=hidden;
                host.execute(()->{
                    p.stopUsingItem();p.getCooldowns().removeCooldown(jade);
                    p.setShiftKeyDown(false);QixiaQi.set(p,qi);
                    Stage13AirField.restore(p);p.setItemInHand(MAIN_HAND,held);
                    p.inventoryMenu.broadcastChanges();restored=true;
                });
                phase=5;ticks=0;
            }
            case 5->{
                if(!restored||ticks<12||!ItemStack.matches(held,mc.player.getMainHandItem()))return false;
                System.out.println("QA06-PASS jade14-two-views-release");
                phase=6;return true;
            }
        }
        return false;
    }
}
