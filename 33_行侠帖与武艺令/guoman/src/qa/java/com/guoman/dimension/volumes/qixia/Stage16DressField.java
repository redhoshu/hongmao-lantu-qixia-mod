package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.fx.SkillScroll;
import com.guoman.dimension.volumes.qixia.fx.*;
import com.guoman.dimension.volumes.qixia.combat.CombatStroke;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.client.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.InteractionHand.*;
import java.io.File;

final class Stage16DressField {
    private static CameraType camera;
    private static boolean hide,done;
    private static volatile boolean ready;
    private static int step,ticks,total,index,seen;
    private static final Mob[] actors=new Mob[3];
    private static ItemStack main,off,armor;
    private static ServerLevel home;
    private static Vec3 pos,base;
    private static float yaw,pitch;
    private static void next(int n){step=n;ticks=0;}
    private static void snap(Minecraft mc,String name)throws Exception{
        try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            im.writeToFile(new File(mc.gameDirectory,"silk15-"+name+".png"));
        }
    }
    private static void dress(ServerPlayer p){
        p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(QixiaItems.raiment(QixiaIdentity.values()[index]).get()));
        p.inventoryMenu.broadcastChanges();ready=true;
    }
    private static void cast(ServerPlayer p){
        p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();
        p.teleportTo(p.serverLevel(),base.x,base.y,base.z+4.16,180,6);
        for(int i=0;i<3;i++){
            var m=Stage08Probe.mob(p.serverLevel(),new String[]{"hero_hongmao","hero_lantu","hero_daben"}[i]);
            actors[i]=m;
            m.moveTo(base.x+(i-1)*2.57,base.y,base.z-.85,0,0);
            m.setYBodyRot(0);m.setYHeadRot(0);m.setNoAi(true);m.setAggressive(true);
            QixiaNpcLoadout.ensure(m);
            p.serverLevel().addFreshEntity(m);
        }
        ready=true;
    }
    private static void signal(boolean start){
        for(var mob:actors){
            var hero=(QixiaHeroEntity)mob;
            var id=hero.identity();
            var end=hero.position().add(0,1.1,1.52);
            if(start){
                CombatStroke.wind(hero,CombatStroke.id(id,"trial"),-1,1f,26,end);
                Beat.around(Beat.ART,hero,null,26,7,QixiaArts.of(id).move(),"");
            }else CombatStroke.resolve(hero,end,()->{});
        }
    }
    static boolean sample(Minecraft mc)throws Exception{
        if(done)return true;
        var host=mc.getSingleplayerServer();
        if(host==null||mc.player==null||mc.screen!=null||mc.getOverlay()!=null)return false;
        if(++total>860)throw new AssertionError("silk15 timeout "+step+" "+index);
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());if(p==null)return false;
        ticks++;
        switch(step){
            case 0->{
                camera=mc.options.getCameraType();hide=mc.options.hideGui;
                mc.options.hideGui=true;mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                host.execute(()->{
                    home=p.serverLevel();pos=p.position();yaw=p.getYRot();pitch=p.getXRot();
                    main=p.getMainHandItem().copy();off=p.getOffhandItem().copy();armor=p.getItemBySlot(EquipmentSlot.CHEST).copy();
                    var w=host.getLevel(QixiaDimension.DIMENSION);
                    p.teleportTo(w,-148.5,w.getMaxBuildHeight()-24,197.5,0,0);Stage13AirField.stage(p);
                    base=p.position().add(-2,-1,-5);
                    p.teleportTo(w,base.x,base.y,base.z,-11,-6);
                    p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(OFF_HAND,ItemStack.EMPTY);dress(p);
                });next(1);
            }
            case 1->{
                if(!ready||ticks<(index==0?75:12)||mc.player.level().dimension()!=QixiaDimension.DIMENSION||
                    !mc.player.getItemBySlot(EquipmentSlot.CHEST).is(QixiaItems.raiment(QixiaIdentity.values()[index]).get()))return false;
                snap(mc,QixiaIdentity.values()[index].id());
                if(index==5){mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);next(2);return false;}
                if(index<6){index++;ready=false;host.execute(()->dress(p));ticks=0;return false;}
                mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;
                host.execute(()->{
                    p.teleportTo(p.serverLevel(),base.x,base.y,base.z+3.5,180,4);
                    p.setItemInHand(MAIN_HAND,new ItemStack(QixiaItems.sword(QixiaIdentity.DADA).get()));p.inventoryMenu.broadcastChanges();
                });next(3);
            }
            case 2->{
                if(ticks<9)return false;
                snap(mc,"taiji");index++;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);ready=false;host.execute(()->dress(p));next(1);
            }
            case 3->{
                if(ticks<29)return false;
                snap(mc,"sleeve");ready=false;host.execute(()->cast(p));next(4);
            }
            case 4->{
                if(!ready||ticks<29)return false;
                host.execute(()->signal(true));next(5);
            }
            case 5->{
                for(Mob mob:actors)if(mc.level.getEntity(mob.getId()) instanceof Mob e && SkillScroll.active(e))seen++;
                if("1".equals(System.getenv("GUOMAN_MOTION15"))||ticks==7||ticks==14||ticks==19||ticks==23)snap(mc,"gather-"+ticks);
                if(ticks>=26){
                    if(seen<12)throw new AssertionError("skill scroll unseen "+seen);
                    host.execute(()->signal(false));next(6);
                }
            }
            case 6->{
                if("1".equals(System.getenv("GUOMAN_MOTION15"))||ticks==3||ticks==6||ticks==9||ticks==14)snap(mc,"release-"+ticks);
                if(ticks<29)return false;
                snap(mc,"clear");mc.options.hideGui=hide;mc.options.setCameraType(camera);ready=false;
                host.execute(()->{
                    for(var m:actors)m.discard();
                    Stage13AirField.restore(p);p.teleportTo(home,pos.x,pos.y,pos.z,yaw,pitch);
                    p.setItemInHand(MAIN_HAND,main);p.setItemInHand(OFF_HAND,off);p.setItemSlot(EquipmentSlot.CHEST,armor);p.inventoryMenu.broadcastChanges();
                    ready=true;
                });next(7);
            }
            case 7->{
                if(!ready||ticks<20||mc.level.dimension()!=home.dimension())return false;
                System.out.println("QA06-PASS silk15-robes-and-titles "+seen);done=true;return true;
            }
        }
        return false;
    }
}
