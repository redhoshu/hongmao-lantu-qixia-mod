package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.rig.ReversePose;
import net.minecraft.client.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.InteractionHand.*;
import java.io.File;

final class Stage15ReverseField {
    private static CameraType camera;
    private static boolean hide,learned;
    private static volatile boolean restored;
    private static int step,ticks,age,qi,delay;
    private static long rest,previous;
    private static int frames;
    private static boolean cooling;
    private static ItemStack main,off;
    private static ServerLevel home;
    private static Vec3 pos;
    private static float yaw,pitch;
    private static void next(int n){step=n;ticks=0;}
    private static void snap(Minecraft mc,String name)throws Exception{
        try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            im.writeToFile(new File(mc.gameDirectory,"reverse15-"+name+".png"));
        }
    }
    static boolean sample(Minecraft mc)throws Exception{
        if(step==6)return true;
        var host=mc.getSingleplayerServer();
        if(host==null||mc.player==null||mc.screen!=null||mc.getOverlay()!=null)return false;
        if(++age>420)throw new AssertionError("reverse15 timeout "+step);
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());
        if(p==null)return false;
        var item=QixiaItems.sword(QixiaIdentity.SHALI).get();
        ticks++;
        switch(step){
            case 0->{
                camera=mc.options.getCameraType();hide=mc.options.hideGui;
                mc.options.hideGui=true;mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                host.execute(()->{
                    home=p.serverLevel();pos=p.position();yaw=p.getYRot();pitch=p.getXRot();
                    main=p.getMainHandItem().copy();off=p.getOffhandItem().copy();
                    var tag=p.getPersistentData();learned=tag.getBoolean(ReverseSword.LEARNED);
                    rest=tag.getLong(ReverseSword.REST);delay=tag.getInt(QixiaQi.DELAY_KEY);qi=QixiaQi.get(p);
                    var w=host.getLevel(QixiaDimension.DIMENSION);
                    p.teleportTo(w,8.5,w.getMaxBuildHeight()-24,8.5,0,0);
                    Stage13AirField.stage(p);
                    p.teleportTo(w,p.getX()-2,p.getY()-1,p.getZ()-5,0,0);
                    tag.putBoolean(ReverseSword.LEARNED,true);tag.remove(ReverseSword.REST);
                    p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(OFF_HAND,new ItemStack(item));
                    QixiaQi.set(p,66);p.inventoryMenu.broadcastChanges();
                });
                next(1);
            }
            case 1,3->{
                if(ticks<55||mc.level.dimension()!=QixiaDimension.DIMENSION||!ReverseSword.equipped(mc.player))return false;
                if(mc.player.getCooldowns().isOnCooldown(item)||p.getCooldowns().isOnCooldown(item)
                        ||p.getPersistentData().getLong(ReverseSword.REST)>p.level().getGameTime())return false;
                previous=p.getPersistentData().getLong(ReverseSword.REST);
                frames=0;cooling=false;
                mc.gameMode.useItem(mc.player,OFF_HAND);next(step+1);
            }
            case 2,4->{
                cooling|=mc.player.getCooldowns().isOnCooldown(item);
                if(ReversePose.active(mc.player) && frames<10){
                    snap(mc,(step==2?"third-":"first-")+(4+frames));
                    frames++;
                }
                if(ticks<22)return false;
                long deadline=p.getPersistentData().getLong(ReverseSword.REST);
                if(deadline<=previous||frames==0||!cooling){
                    if(ticks<38)return false;
                    throw new AssertionError("reverse15 cast view="+step+" deadline="+deadline+" was="+previous
                            +" samples="+frames+" cooldown="+cooling+" qi="+QixiaQi.get(p)+" ready="
                            +com.guoman.dimension.volumes.qixia.combat.QixiaActions.free(p));
                }
                System.out.println("QA06-PASS reverse15-animation-"+step+" frames="+frames);
                if(step==2){mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;next(3);return false;}
                mc.options.hideGui=hide;mc.options.setCameraType(camera);
                host.execute(()->{
                    Stage13AirField.restore(p);p.teleportTo(home,pos.x,pos.y,pos.z,yaw,pitch);
                    var tag=p.getPersistentData();
                    if(!learned)tag.remove(ReverseSword.LEARNED);
                    if(rest!=0)tag.putLong(ReverseSword.REST,rest);else tag.remove(ReverseSword.REST);
                    tag.putInt(QixiaQi.DELAY_KEY,delay);QixiaQi.set(p,qi);
                    p.getCooldowns().removeCooldown(item);
                    p.setItemInHand(MAIN_HAND,main);p.setItemInHand(OFF_HAND,off);p.inventoryMenu.broadcastChanges();
                    restored=true;
                });
                next(5);
            }
            case 5->{
                if(!restored||ticks<20||mc.level.dimension()!=home.dimension())return false;
                System.out.println("QA06-PASS reverse15-two-views");next(6);return true;
            }
        }
        return false;
    }
}
