package com.guoman.dimension.volumes.qixia;

import java.io.File;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.*;
import net.minecraft.core.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;

/** A single volunteer in a disposable world. No changes to players outside of the QA source set. */
final class Stage14CourtField {
    private static int step,age,wait,last=-1;
    private static boolean hidden,shifting;
    private static CameraType camera;
    private static volatile String error;
    private static volatile boolean started,restored;
    private static ItemStack hand;
    private static int slot;
    private static int captured=-1;
    private static final java.util.concurrent.Semaphore frames=new java.util.concurrent.Semaphore(3);
    private static void film(Minecraft mc,int t){
        if(t<0||t==captured||t>689||!frames.tryAcquire())return;
        captured=t;
        var im=Screenshot.takeScreenshot(mc.getMainRenderTarget());
        var file=new File(mc.gameDirectory,"court14-motion-"+t+".png");
        java.util.concurrent.CompletableFuture.runAsync(()->{
            try(im){im.writeToFile(file);}
            catch(Exception ex){error="capture error "+ex;}
            finally{frames.release();}
        });
    }
    private static final Set<String> saved=new HashSet<>();
    private static void shot(Minecraft mc,String key)throws Exception{
        if(!saved.add(key))return;
        try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            im.writeToFile(new File(mc.gameDirectory,"silk14-"+key+".png"));
        }
    }
    private static void next(int n){step=n;wait=0;}
    private static void begin(ServerPlayer p){
        var l=p.serverLevel();var b=ParasolCourt.BELL;
        var hit=new BlockHitResult(b.getCenter(),Direction.EAST,b,false);
        var event=new PlayerInteractEvent.RightClickBlock(p,InteractionHand.MAIN_HAND,b,hit);
        ParasolCourt.bell(event);
        if(!event.isCanceled()||ParasolCourt.frame(l)<0)error="missing bell event "+l.getDifficulty();
        else started=true;
    }
    private static void aim(ServerPlayer p){
        Vec3 v=CourtPath.ORIGIN.add(3,1,0).subtract(p.getEyePosition());
        p.teleportTo(p.serverLevel(),p.getX(),p.getY(),p.getZ(),(float)Math.toDegrees(Math.atan2(-v.x,v.z)),
                (float)Math.toDegrees(Math.atan2(-v.y,v.horizontalDistance()))-3.4f);
    }
    static boolean sample(Minecraft mc)throws Exception{
        var host=mc.getSingleplayerServer();
        if(host==null||mc.level==null||mc.player==null||mc.screen!=null||mc.getOverlay()!=null)return false;
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());
        if(p==null)return false;
        var l=host.getLevel(QixiaDimension.DIMENSION);
        if(++age>1200)throw new AssertionError("parasol timeout "+step+" "+last);
        if(error!=null)throw new AssertionError(error);
        if(started && step>=2 && step<=9)film(mc,ParasolCourt.frame(l));
        ++wait;
        switch(step){
            case 0->{
                hidden=mc.options.hideGui;camera=mc.options.getCameraType();shifting=mc.options.keyShift.isDown();
                mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;
                host.execute(()->{
                    hand=p.getMainHandItem().copy();slot=p.getInventory().selected;
                    p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    p.inventoryMenu.broadcastChanges();
                    if(!QixiaDimension.toUmbrella(p,l))error="missing stand";
                    l.setDayTime(1000);
                });next(1);
            }
            case 1->{
                if(wait<57||mc.level.dimension()!=QixiaDimension.DIMENSION||mc.player.distanceToSqr(CourtPath.ORIGIN)>150)return false;
                host.execute(()->begin(p));next(2);
            }
            case 2->{
                if(!started)return false;
                int t=ParasolCourt.frame(l);
                if(t<0)throw new AssertionError("parasol early exit "+last);
                if(t>40&&t<60){
                    if(mc.level.getEntitiesOfClass(Mob.class,new AABB(CourtPath.ORIGIN,CourtPath.ORIGIN).inflate(10),
                            m->m instanceof NpcStance n && n.carryMode()<0).size()>=2)shot(mc,"01-stance");
                }
                if(t>=55&&t<128)mc.options.keyShift.setDown(true);
                if(t>=74&&t<89)shot(mc,"02-brace");
                if(t>=94&&t<=112){
                    var a=mc.level.getEntitiesOfClass(ParasolFlight.class,new AABB(CourtPath.ORIGIN,CourtPath.ORIGIN).inflate(16));
                    if(!a.isEmpty()){shot(mc,"flight-"+t);if(t>=99)shot(mc,"03-cast");}
                }
                if(t>119&&mc.player.getMainHandItem().is(QixiaItems.PARASOL.get())){
                    shot(mc,"04-catch");mc.options.keyShift.setDown(false);
                    host.execute(()->aim(p));next(3);
                }
                if(t>=170)throw new AssertionError("catch did not transfer to hand "+mc.player.getMainHandItem()+" shots="+saved);
                last=t;
            }
            case 3->{
                if(wait<10||mc.player.isShiftKeyDown())return false;
                int t=ParasolCourt.frame(l);
                if(t<135)return false;
                mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
                next(4);
            }
            case 4->{
                if(wait==5)shot(mc,"05-return");
                if(ParasolCourt.progress(l)>0&&wait>15){
                    shot(mc,"06-contact");
                    System.out.println("QA06-PASS silk14-counter-hit score="+ParasolCourt.progress(l));
                    if(!saved.contains("01-stance")||!saved.contains("03-cast"))throw new AssertionError("no tracked actor or flight");
                    next(l.getDifficulty()==Difficulty.EASY?7:5);
                }else if(wait>52)throw new AssertionError("counter missed t="+ParasolCourt.frame(l)+" item="+mc.player.getMainHandItem());
            }
            case 7->{
                int t=ParasolCourt.frame(l);
                if(t<0||t>329)throw new AssertionError("second catch missed "+t);
                if(t>=218)mc.options.keyShift.setDown(true);
                if(t>=304&&mc.player.getMainHandItem().is(QixiaItems.PARASOL.get())){
                    shot(mc,"07-second");
                    mc.options.keyShift.setDown(false);
                    next(8);
                }
            }
            case 8->{
                if(ParasolCourt.frame(l)<319||mc.player.isShiftKeyDown())return false;
                mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
                next(9);
            }
            case 9->{
                int t=ParasolCourt.frame(l);
                if(t>358&&t<531)throw new AssertionError("second throw missed "+t);
                if(t>=553&&t<572)shot(mc,"08-rescue");
                if(t>=632&&t<656)shot(mc,"09-departure");
                if(t<0){
                    if(!p.getPersistentData().getBoolean("qixia:silk_victory")||
                        !saved.contains("08-rescue"))throw new AssertionError("no rescue or reward");
                    System.out.println("QA06-PASS silk14-second-catch-victory-rescue-reward");
                    next(5);
                }
            }
            case 5->{
                if(wait<12)return false;
                mc.options.keyShift.setDown(shifting);
                mc.options.setCameraType(camera);mc.options.hideGui=hidden;
                host.execute(()->{
                    p.getInventory().selected=slot;
                    p.setItemInHand(InteractionHand.MAIN_HAND,hand);
                    p.inventoryMenu.broadcastChanges();
                    if(!QixiaDimension.leave(p))error="leave court failed";
                    restored=true;
                });next(6);
            }
            case 6->{
                if(frames.availablePermits()!=3||!restored||wait<15||mc.level.dimension()==QixiaDimension.DIMENSION)return false;
                if(!ItemStack.matches(mc.player.getMainHandItem(),hand)||ParasolCourt.frame(l)>=0)throw new AssertionError("silk14 cleanup");
                System.out.println("QA06-PASS silk14-real-cast-catch-throw-cleanup");
                return true;
            }
        }
        return false;
    }
}
