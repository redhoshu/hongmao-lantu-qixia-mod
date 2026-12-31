package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.*;
import net.minecraft.world.item.*;
import net.minecraft.server.level.ServerPlayer;
import static net.minecraft.world.InteractionHand.*;
import java.io.File;
import com.guoman.dimension.client.anim.QixiaSwingAnim;

final class Stage14BladeField {
    private static int phase,age,ticks,index,mask;
    private static boolean hidden;
    private static CameraType view;
    private static ItemStack main,off;
    private static volatile boolean restored;
    private static String error;
    private static void next(int n){phase=n;ticks=0;}
    private static Item weapon(){
        return switch(index){
            case 0->QixiaItems.sword(QixiaIdentity.HONGMAO).get();
            case 1->QixiaWeaponGrades.staff(QixiaWeaponGrades.Grade.IRON).get();
            default->QixiaItems.METEOR.get();
        };
    }
    private static void change(ServerPlayer p,Item item){
        p.setItemInHand(MAIN_HAND,new ItemStack(item));
        p.inventoryMenu.broadcastChanges();
    }
    private static void snap(Minecraft mc,String name)throws Exception{
        try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            im.writeToFile(new File(mc.gameDirectory,"blade14-"+name+".png"));
        }
    }
    private static void restore(Minecraft mc,ServerPlayer p){
        mc.options.keyUse.setDown(false);
        if(mc.player.isUsingItem())mc.gameMode.releaseUsingItem(mc.player);
        mc.options.setCameraType(view);mc.options.hideGui=hidden;
        mc.getSingleplayerServer().execute(()->{
            p.stopUsingItem();
            p.setItemInHand(MAIN_HAND,main);p.setItemInHand(OFF_HAND,off);
            p.inventoryMenu.broadcastChanges();
            Stage13AirField.restore(p);
            restored=true;
        });
        next(6);
    }
    static boolean sample(Minecraft mc)throws Exception{
        if(phase==7)return true;
        var host=mc.getSingleplayerServer();
        if(host==null||mc.level==null||mc.player==null||mc.screen!=null||mc.getOverlay()!=null)return false;
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());
        if(p==null)return false;
        if(++age>460 && phase<6){error="blade14 timeout "+phase;restore(mc,p);}
        ticks++;
        switch(phase){
            case 0->{
                view=mc.options.getCameraType();hidden=mc.options.hideGui;
                mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;
                host.execute(()->{
                    main=p.getMainHandItem().copy();off=p.getOffhandItem().copy();
                    Stage13AirField.stage(p);
                    p.teleportTo(p.serverLevel(),p.getX()-2,p.getY()-1,p.getZ()-5,180,1);
                    p.setItemInHand(OFF_HAND,new ItemStack(Items.ARROW,3));
                    change(p,QixiaFoeGear.FOE_BOW.get());
                });
                next(1);
            }
            case 1->{
                if(ticks<44||!mc.player.getMainHandItem().is(QixiaFoeGear.FOE_BOW.get())||!mc.player.getOffhandItem().is(Items.ARROW))return false;
                snap(mc,"bow-idle");
                mc.options.keyUse.setDown(true);mc.gameMode.useItem(mc.player,MAIN_HAND);
                next(2);
            }
            case 2->{
                if(!mc.player.isUsingItem())return false;
                int t=mc.player.getTicksUsingItem();
                if(t>=4&&(mask&1)==0){snap(mc,"bow-draw");mask|=1;}
                if(t>=12&&(mask&2)==0){snap(mc,"bow-half");mask|=2;}
                if(t>=24){snap(mc,"bow-aim");mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.hideGui=true;next(3);}
            }
            case 3->{
                if(ticks<11)return false;
                snap(mc,"bow-third");
                mc.options.keyUse.setDown(false);mc.gameMode.releaseUsingItem(mc.player);
                mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;
                host.execute(()->{p.setItemInHand(OFF_HAND,ItemStack.EMPTY);change(p,weapon());});
                next(4);
            }
            case 4->{
                if(ticks<23||!mc.player.getMainHandItem().is(weapon()))return false;
                snap(mc,"weapon-"+index+"-ready");
                mc.player.swing(MAIN_HAND);
                QixiaSwingAnim.strike(mc.player,7);next(5);
            }
            case 5->{
                if(ticks>=3&&ticks<=10)snap(mc,"weapon-"+index+"-"+ticks);
                if(ticks<17)return false;
                if(++index==3){restore(mc,p);return false;}
                host.execute(()->change(p,weapon()));next(4);
            }
            case 6->{
                if(!restored||ticks<12)return false;
                if(error!=null)throw new AssertionError(error);
                if(!ItemStack.matches(main,mc.player.getMainHandItem())||!ItemStack.matches(off,mc.player.getOffhandItem()))
                    throw new AssertionError("blade14 restore");
                System.out.println("QA06-PASS blade14-real-bow-controlled-weapon-phases");
                next(7);return true;
            }
        }
        return false;
    }
}
