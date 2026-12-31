package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.client.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import java.io.File;

/** Disposable client fixture. Exercise the real use timer, main hand and off hand. */
@net.neoforged.fml.common.EventBusSubscriber(modid="guoman", value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class Stage13QinField {
    // The server owns the phrase clock. Frame loss during capture must not change its length.
    private static volatile int phrase;
    private static int lastUse;
    @net.neoforged.bus.api.SubscribeEvent public static void track(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
        if(!event.getServer().isSingleplayer() || actor==null || phrase!=1)return;
        if(actor.isUsingItem()){
            lastUse=Math.max(lastUse,actor.getTicksUsingItem());
            return;
        }
        System.out.println("QA13 real use last="+lastUse+" qi="+QixiaNpcCultivation.qi(actor)+" alive="+actor.isAlive());
        phrase=lastUse>=QinItem.LENGTH-1 ? 2:-1;
    }
    private static CameraType camera;
    private static boolean hidden;
    private static ItemStack held;
    private static int qi;
    private static Mob actor;
    private static volatile int id=-1;
    private static volatile boolean restored;
    private static int step,age,wait,count;
    private static String failure;
    private static void snap(Minecraft mc,String name)throws Exception{
        try(var img=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            img.writeToFile(new File(mc.gameDirectory,"qin13-"+name+".png"));
        }
    }
    private static void next(int n){wait=0;step=n;}
    private static void spawn(ServerPlayer p){
        held=p.getMainHandItem().copy();
        qi=QixiaQi.get(p);
        Stage13AirField.stage(p);
        var level=p.serverLevel();
        double x=p.getBlockX()-1.5,y=p.getBlockY()-1,z=p.getZ()-5;
        p.teleportTo(level,x,y,z+2.5,180,16);
        actor=Stage08Probe.mob(level,"hero_dada");
        actor.moveTo(x,y,z,0,0);
        actor.setYBodyRot(0);actor.setYHeadRot(0);
        actor.setNoAi(true);actor.setPersistenceRequired();
        QixiaNpcLoadout.ensure(actor);
        QixiaNpcCultivation.setQi(actor,50);
        if(!level.addFreshEntity(actor))throw new AssertionError("dada not spawned");
        id=actor.getId();
    }
    private static void player(ServerPlayer p){
        actor.discard();
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(QixiaItems.QIN.get()));
        QixiaQi.set(p,70);
        p.inventoryMenu.broadcastChanges();
        p.teleportTo(p.serverLevel(),p.getX(),p.getY(),p.getZ()-2,180,5);
    }
    private static void finish(Minecraft mc,ServerPlayer p){
        mc.options.keyUse.setDown(false);
        if(mc.player.isUsingItem())mc.gameMode.releaseUsingItem(mc.player);
        mc.options.setCameraType(camera);mc.options.hideGui=hidden;
        mc.getSingleplayerServer().execute(()->{
            if(actor!=null)actor.discard();
            p.stopUsingItem();
            p.setItemInHand(InteractionHand.MAIN_HAND,held);
            QixiaQi.set(p,qi);
            p.inventoryMenu.broadcastChanges();
            Stage13AirField.restore(p);
            restored=true;
        });
        next(6);
    }
    static boolean sample(Minecraft mc)throws Exception{
        var host=mc.getSingleplayerServer();
        if(host==null || mc.level==null || mc.player==null || mc.screen!=null || mc.getOverlay()!=null)return false;
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());
        if(p==null)return false;
        if(++age>450 && step<6){
            failure="qin timeout stage="+step+" actor="+id+" notes="+count;
            finish(mc,p);
        }
        wait++;
        switch(step){
            case 0->{
                camera=mc.options.getCameraType();hidden=mc.options.hideGui;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.hideGui=true;
                host.execute(()->spawn(p));
                next(1);
            }
            case 1->{
                if(id<0 || !(mc.level.getEntity(id) instanceof Mob m) || wait<26 || !m.getOffhandItem().is(QixiaItems.QIN.get()))return false;
                snap(mc,"00-idle");
                host.execute(()->{actor.startUsingItem(InteractionHand.OFF_HAND);phrase=1;});
                next(2);
            }
            case 2->{
                if(!(mc.level.getEntity(id) instanceof Mob m))return false;
                if(phrase<0){
                    failure="server ended recital early "+lastUse;
                    finish(mc,p);return false;
                }
                int tick=m.isUsingItem()?m.getTicksUsingItem():0;
                if(tick>0&&tick<QinItem.LENGTH&&tick>count){
                    snap(mc,"npc-"+String.format("%02d",tick));
                    count=tick;
                }
                if(phrase==2 && count>25 && !m.isUsingItem()){
                    System.out.println("QA06-PASS qin-full-server-phrase last="+lastUse+" client="+count);
                    host.execute(()->player(p));
                    mc.options.hideGui=false;
                    next(3);
                }
            }
            case 3->{
                if(wait<68 || !mc.player.getMainHandItem().is(QixiaItems.QIN.get()))return false;
                mc.options.keyUse.setDown(true);
                mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
                next(4);
            }
            case 4->{
                if(!mc.player.isUsingItem()||mc.player.getTicksUsingItem()<14)return false;
                if(mc.player.getTicksUsingItem()<29){
                    snap(mc,"hand-"+mc.player.getTicksUsingItem());
                    return false;
                }
                snap(mc,"player-first");
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                mc.options.hideGui=true;
                next(5);
            }
            case 5->{
                if(!mc.player.isUsingItem())return false;
                if(wait<19){
                    if(wait>3)snap(mc,"third-"+wait);
                    return false;
                }
                snap(mc,"player-front");
                finish(mc,p);
            }
            case 6->{
                if(!restored||wait<10)return false;
                if(failure!=null)throw new AssertionError(failure);
                if(!ItemStack.matches(mc.player.getMainHandItem(),held))throw new AssertionError("qin restore");
                System.out.println("QA06-PASS qin-real-npc-and-player-use tick="+count);
                return true;
            }
        }
        return false;
    }
}
