package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.*;
import net.minecraft.world.item.ItemStack;
import java.io.File;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

/** Test an actual local player's held guard and descent in a copy of the save. */
final class Stage14GlideField {
    private static int phase,age,t;
    private static volatile boolean restored;
    private static ItemStack before;
    private static boolean hidden;
    private static CameraType camera;
    private static float health;
    private static void shot(Minecraft mc,String key)throws Exception{
        try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            im.writeToFile(new File(mc.gameDirectory,"glide14-"+key+".png"));
        }
    }
    static boolean sample(Minecraft mc)throws Exception{
        if(mc.level==null||mc.player==null||mc.screen!=null||mc.getOverlay()!=null)return false;
        var host=mc.getSingleplayerServer();
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());
        if(p==null)return false;
        if(++age>260)throw new AssertionError("glide timeout "+phase+" y="+mc.player.getY()+" use="+mc.player.getTicksUsingItem());
        ++t;
        switch(phase){
            case 0->{
                camera=mc.options.getCameraType();hidden=mc.options.hideGui;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.hideGui=true;
                host.execute(()->{
                    health=p.getHealth();before=p.getMainHandItem().copy();
                    Stage13AirField.stage(p);
                    p.teleportTo(p.serverLevel(),p.getX()-2,p.getY()-1,p.getZ()-5,0,-7);
                    p.setItemInHand(MAIN_HAND,new ItemStack(QixiaItems.PARASOL.get()));
                    p.inventoryMenu.broadcastChanges();
                });
                phase=1;t=0;
            }
            case 1->{
                if(t<28||!mc.player.getMainHandItem().is(QixiaItems.PARASOL.get())||!mc.player.onGround())return false;
                mc.options.keyShift.setDown(true);phase=2;t=0;
            }
            case 2->{
                if(t<6||!mc.player.isShiftKeyDown())return false;
                mc.options.keyUse.setDown(true);mc.gameMode.useItem(mc.player,MAIN_HAND);phase=3;t=0;
            }
            case 3->{
                if(mc.player.getTicksUsingItem()<7){t=6;return false;}
                if(t<12){
                    if(t==7){shot(mc,"block");mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;}
                    return false;
                }
                shot(mc,"guard");mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.hideGui=true;
                host.execute(()->p.teleportTo(p.serverLevel(),p.getX(),p.getY()+6.6,p.getZ(),0,-6));
                phase=4;t=0;
            }
            case 4->{
                if(t<15||!SilkParasol.drifting(mc.player))return false;
                shot(mc,"wind");mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;
                phase=5;t=0;
            }
            case 5->{
                if(t<5)return false;
                shot(mc,"hand");phase=6;t=0;
            }
            case 6->{
                if(!mc.player.onGround()||t<7)return false;
                if(p.getHealth()<health||!mc.player.isUsingItem())throw new AssertionError("unsafe landing");
                mc.options.keyUse.setDown(false);mc.options.keyShift.setDown(false);mc.gameMode.releaseUsingItem(mc.player);
                mc.options.setCameraType(camera);mc.options.hideGui=hidden;
                host.execute(()->{
                    p.stopUsingItem();p.getCooldowns().removeCooldown(QixiaItems.PARASOL.get());
                    p.setShiftKeyDown(false);Stage13AirField.restore(p);
                    p.setItemInHand(MAIN_HAND,before);p.inventoryMenu.broadcastChanges();restored=true;
                });
                phase=7;t=0;
            }
            case 7->{
                if(t<14||!restored)return false;
                System.out.println("QA06-PASS glide14-landing-and-restore");return true;
            }
        }
        return false;
    }
}
