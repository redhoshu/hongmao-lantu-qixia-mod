package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import com.guoman.dimension.volumes.qixia.maid.*;
import net.minecraft.client.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.util.*;

/** Integrated, disposable fixture only. Actual owner menu, packet clicks and server-generated signals. */
public final class Stage14AlliesField {
    private static final List<Mob> cast=new ArrayList<>();
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static int step,age,t;
    private static volatile int ready;
    private static volatile Throwable issue;
    private static UUID viewer;
    private static boolean hidden,shift,stage;
    private static CameraType camera;
    private static Vec3 centre;
    private static ItemStack held;
    private static Mob enemy,caller,assistant;
    private static QixiaMaidEntity partner;
    private static void expect(boolean ok,String label){if(!ok)throw new AssertionError("allies "+label);}
    private static void shot(Minecraft mc,String name)throws Exception{
        try(var frame=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            frame.writeToFile(new File(mc.gameDirectory,"allies14-"+name+".png"));
        }
        System.out.println("QA06-PASS allies14-"+name);
    }
    private static Mob actor(ServerLevel level,String role,double dx,double dz,float yaw) {
        var a=Stage08Probe.mob(level,role);
        a.setNoAi(true);a.setNoGravity(false);a.setPersistenceRequired();
        a.moveTo(centre.x+dx,centre.y,centre.z+dz,yaw,0);
        a.setYBodyRot(yaw);a.setYHeadRot(yaw);
        QixiaNpcLoadout.ensure(a);
        expect(level.addFreshEntity(a),"spawn "+role);
        cast.add(a);
        return a;
    }
    private static void setup(ServerPlayer p){
        var l=p.serverLevel();
        held=p.getMainHandItem().copy();shift=p.isShiftKeyDown();
        Stage13AirField.stage(p);stage=true;
        centre=p.position().add(-2,-1,-5);
        p.teleportTo(l,centre.x,centre.y,centre.z+2.46,180,14);
        var m=(QixiaCastEntity)actor(l,"cast_ma_sanniang",0,0,0);
        p.setItemInHand(HAND,new ItemStack(QixiaMaidItems.CAKE.get()));
        expect(m.mobInteract(p,HAND).consumesAction() && m.isRemoved(),"cake");
        partner=l.getEntitiesOfClass(QixiaMaidEntity.class,p.getBoundingBox().inflate(3),a->a.isOwnedBy(p)).getFirst();
        cast.add(partner);
        partner.setYRot(0);partner.setYHeadRot(0);partner.setYBodyRot(0);
        partner.bag().setItem(0,new ItemStack(Items.BAMBOO,9));
        partner.bag().setItem(1,new ItemStack(Items.APPLE,3));
        partner.bag().setItem(2,new ItemStack(Items.IRON_INGOT,4));
        partner.bag().setItem(3,new ItemStack(Items.PAPER,2));
        p.setItemInHand(HAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();
    }
    private static void open(ServerPlayer p){
        partner.setNoAi(true);
        p.setShiftKeyDown(true);
        try{partner.mobInteract(p,HAND);}finally{p.setShiftKeyDown(shift);}
        expect(p.containerMenu instanceof CompanionMenu,"opening orders");
    }
    private static void field(ServerPlayer p){
        expect(partner.order()==QixiaMaidEntity.Order.GUARD,"guard click");
        if(p.containerMenu instanceof CompanionMenu)p.closeContainer();
        partner.discard();
        var l=p.serverLevel();
        p.teleportTo(l,centre.x,centre.y,centre.z+4,180,9);
        enemy=actor(l,"hero_hongmao",-2.2,.1,-65);
        caller=actor(l,"lou_luo",-.34,.48,60);
        assistant=actor(l,"ying_wei",2.2,-1.0,48);
    }
    private static void call(){
        caller.setNoAi(false);assistant.setNoAi(false);
        expect(CampLife.rally(caller,enemy)==1 && assistant.getTarget()==enemy,"answered");
        caller.setNoAi(true);assistant.setNoAi(true);
    }
    private static void run(){
        caller.setNoAi(false);
        caller.setHealth(caller.getMaxHealth()*.16f);
        CampLife.wounded(caller,enemy);
        expect(CampLife.withdrawing(caller),"flee");
    }
    private static void kneel(){
        expect(caller.distanceToSqr(enemy)>5,"retreat gains distance");
        assistant.setNoAi(false);
        assistant.setHealth(1);
        CampLife.wounded(assistant,enemy);
        expect(CampLife.withdrawing(assistant)&&assistant.getTarget()==null,"surrender");
    }
    private static void schedule(Minecraft mc,int number,java.util.function.Consumer<ServerPlayer> task){
        var host=mc.getSingleplayerServer();
        step=number;t=0;
        host.execute(()->{
            try{task.accept(host.getPlayerList().getPlayer(viewer));}
            catch(Throwable e){issue=e;}
            finally{ready=number;}
        });
    }
    private static void cleanup(Minecraft mc){
        mc.options.hideGui=hidden;mc.options.setCameraType(camera);
        if(mc.screen!=null && mc.player!=null)mc.player.closeContainer();
        schedule(mc,9,p->{
            for(var a:cast)if(!a.isRemoved()){if(a instanceof QixiaMaidEntity mate)mate.bag().clearContent();a.discard();}
            cast.clear();
            if(p!=null && held!=null){
                if(p.containerMenu instanceof CompanionMenu)p.closeContainer();
                p.setItemInHand(HAND,held);
                p.setShiftKeyDown(shift);
                p.inventoryMenu.broadcastChanges();
                if(stage)Stage13AirField.restore(p);
            }
        });
    }
    public static boolean sample(Minecraft mc)throws Exception{
        var host=mc.getSingleplayerServer();
        if(host==null||mc.player==null||mc.level==null)return false;
        if(++age>380 && step<9 && issue==null)issue=new AssertionError("ally timeout "+step);
        if(issue!=null && step<9){cleanup(mc);return false;}
        if(ready!=step || mc.getOverlay()!=null)return false;
        t++;
        try{
            switch(step){
                case 0->{
                    if(mc.screen!=null)return false;
                    expect(host.isSingleplayer()&&host.getPlayerCount()==1&&mc.level.dimension()==Level.OVERWORLD,"isolated world");
                    viewer=mc.player.getUUID();
                    hidden=mc.options.hideGui;camera=mc.options.getCameraType();
                    mc.options.hideGui=false;mc.options.setCameraType(CameraType.FIRST_PERSON);
                    schedule(mc,1,Stage14AlliesField::setup);
                }
                case 1->{
                    if(t<15)return false;
                    shot(mc,"01-recruit");
                    schedule(mc,2,Stage14AlliesField::open);
                }
                case 2->{
                    if(t<12 || !(mc.player.containerMenu instanceof CompanionMenu menu)
                        || !menu.getSlot(1).getItem().is(Items.SHIELD))return false;
                    mc.gameMode.handleInventoryMouseClick(menu.containerId,1,0,ClickType.PICKUP,mc.player);
                    ready=step=3;t=0;
                }
                case 3->{
                    if(t<10 || mc.screen==null || !mc.player.containerMenu.getCarried().isEmpty()
                            || !(mc.player.containerMenu instanceof CompanionMenu)
                            || !mc.player.containerMenu.getSlot(1).getItem().hasFoil())return false;
                    shot(mc,"02-orders");
                    mc.player.closeContainer();
                    schedule(mc,4,Stage14AlliesField::field);
                }
                case 4->{if(t>=20)schedule(mc,5,p->call());}
                case 5->{
                    if(t<9)return false;
                    shot(mc,"03-call");
                    schedule(mc,6,p->run());
                }
                case 6->{
                    if(t<12)return false;
                    shot(mc,"04-flee");
                    schedule(mc,7,p->kneel());
                }
                case 7->{
                    if(t<16)return false;
                    shot(mc,"05-plea");
                    cleanup(mc);
                }
                case 9->{
                    if(t<9)return false;
                    if(issue!=null)throw new AssertionError("allies14",issue);
                    expect(ItemStack.matches(mc.player.getMainHandItem(),held),"restore");
                    System.out.println("QA06-PASS allies14-owner-and-restoration");
                    return true;
                }
            }
        }catch(Throwable trouble){
            if(step==9)throw trouble;
            issue=trouble;cleanup(mc);
        }
        return false;
    }
}
