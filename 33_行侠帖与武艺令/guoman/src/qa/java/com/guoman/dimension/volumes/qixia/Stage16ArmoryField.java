package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.*;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout;
import com.guoman.dimension.volumes.qixia.combat.HeavyStroke;
import com.guoman.dimension.client.fx.BladeLight;
import net.minecraft.client.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.InteractionHand.*;
import java.io.File;
import java.util.*;

final class Stage16ArmoryField {
    private static CameraType camera;
    private static boolean hide,done;
    private static volatile boolean ready;
    private static int step,ticks,total,index,frames;
    private static final String[] N={"xuanfeng","changhong","benlei","gun","shuihuo","liuxing","shuangfu","throw","meteor-side","staff-side","meteor-front"};
    private static final ArrayList<ItemEntity> drops=new ArrayList<>();
    private static Mob bull;
    private static ItemStack main,off;
    private static ServerLevel home;
    private static Vec3 pos,base;
    private static float yaw,pitch;
    private static long stamina,energy,rest;
    private static final boolean FILM="1".equals(System.getenv("GUOMAN_MOTION15"));
    private static void next(int n){step=n;ticks=0;}
    private static void snap(Minecraft mc,String name)throws Exception{
        try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            im.writeToFile(new File(mc.gameDirectory,"armory15-"+name+".png"));
        }
    }
    private static Item weapon(int n){
        return switch(n){
            case 0->QixiaItems.sword(QixiaIdentity.DADA).get();
            case 1->QixiaItems.sword(QixiaIdentity.HONGMAO).get();
            case 2->QixiaItems.sword(QixiaIdentity.DABEN).get();
            case 3,9->QixiaWeaponGrades.staff(QixiaWeaponGrades.Grade.DIAMOND).get();
            case 4->QixiaItems.WATER_FIRE.get();
            case 5,8,10->QixiaItems.METEOR.get();
            case 6->QixiaFoeGear.NIU_AXE.get();
            default->QixiaFoeGear.THUNDER_BOMB.get();
        };
    }
    private static void sideView(Minecraft mc){
        // 独立观察位，仅客户端 QA 使用，不把相机实体塞进世界、也不替换玩家。
        var view=new net.minecraft.world.entity.decoration.ArmorStand(mc.level,base.x+4.72,base.y+.47,base.z+2.26);
        view.moveTo(base.x+4.72,base.y+.47,base.z+2.26,90,12);
        view.yRotO=90;view.xRotO=12;
        view.setYHeadRot(90);view.yHeadRotO=90;
        view.xOld=view.getX();view.yOld=view.getY();view.zOld=view.getZ();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(view);
    }
    private static void equip(ServerPlayer p){
        var item=weapon(index);
        p.setItemInHand(MAIN_HAND,new ItemStack(item,index==7?2:1));
        p.getCooldowns().removeCooldown(item);
        var tag=p.getPersistentData();
        tag.putInt("qixia:energy",100);tag.remove("qixia:heavy_until");
        p.teleportTo(p.serverLevel(),base.x,base.y,base.z+(index<8?3.5:0),index<8?180:0,index==7?12:3);
        p.inventoryMenu.broadcastChanges();ready=true;
    }
    private static void turn(float yaw,boolean attack){
        bull.setYRot(yaw);bull.yRotO=yaw;bull.setYHeadRot(yaw);bull.yHeadRotO=yaw;
        bull.setYBodyRot(yaw);bull.yBodyRotO=yaw;bull.setAggressive(attack);
    }
    static boolean sample(Minecraft mc)throws Exception{
        if(done)return true;
        var host=mc.getSingleplayerServer();
        if(host==null||mc.player==null||mc.screen!=null||mc.getOverlay()!=null)return false;
        if(++total>1650)throw new AssertionError("armory timeout "+step+" "+index);
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());if(p==null)return false;
        ticks++;
        switch(step){
            case 0->{
                camera=mc.options.getCameraType();hide=mc.options.hideGui;
                mc.options.hideGui=true;mc.options.setCameraType(CameraType.FIRST_PERSON);
                host.execute(()->{
                    home=p.serverLevel();pos=p.position();yaw=p.getYRot();pitch=p.getXRot();
                    main=p.getMainHandItem().copy();off=p.getOffhandItem().copy();
                    var tag=p.getPersistentData();
                    energy=tag.contains("qixia:energy")?tag.getInt("qixia:energy"):-1;
                    stamina=tag.getLong("qixia:rest_at");rest=tag.getLong("qixia:heavy_until");
                    var w=host.getLevel(QixiaDimension.DIMENSION);
                    p.teleportTo(w,-148.5,w.getMaxBuildHeight()-24,197.5,0,0);
                    Stage13AirField.stage(p);
                    base=p.position().add(-2,-1,-5);
                    // Extend the disposable set to the side of the action camera.
                    w.removeBlock(net.minecraft.core.BlockPos.containing(base).offset(2,0,5),false);
                    for (int x=-8;x<=8;x++) for (int z=5;z<=10;z++)
                        Stage13AirField.put(w,x,-1,z,Math.abs(x)==4?Blocks.POLISHED_ANDESITE:Blocks.SMOOTH_STONE);
                    for (int z=-3;z<=10;z++) for(int y=0;y<=6;y++)
                        Stage13AirField.put(w,-7,y,z,y==6?Blocks.DEEPSLATE_TILES:
                                z==-2||z==6?Blocks.STRIPPED_DARK_OAK_LOG:
                                y==0?Blocks.DEEPSLATE_BRICKS:y==5?Blocks.DARK_OAK_PLANKS:Blocks.CYAN_TERRACOTTA);
                    for(int z:new int[]{-2,6})for(int y=1;y<=5;y++)
                        Stage13AirField.put(w,-6,y,z,y==1?Blocks.OAK_FENCE:y==3?Blocks.SHROOMLIGHT:y==5?Blocks.DARK_OAK_PLANKS:Blocks.RED_WOOL);
                    p.teleportTo(w,base.x,base.y,base.z+3.75,180,10);
                    p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(OFF_HAND,ItemStack.EMPTY);
                    p.inventoryMenu.broadcastChanges();
                    int dx=-2;
                    for(Item item:new Item[]{weapon(4),weapon(3),weapon(0),weapon(1),weapon(2)}){
                        var drop=new ItemEntity(w,base.x+dx++,base.y+.8,base.z,new ItemStack(item));
                        drop.setDeltaMovement(Vec3.ZERO);w.addFreshEntity(drop);drops.add(drop);
                    }
                    ready=true;
                });next(1);
            }
            case 1->{
                if(!ready||ticks<88||mc.level.dimension()!=QixiaDimension.DIMENSION)return false;
                snap(mc,"ground");ready=false;
                host.execute(()->{
                    drops.forEach(ItemEntity::discard);drops.clear();
                    bull=Stage08Probe.mob(p.serverLevel(),"niu_xuanfeng");
                    bull.moveTo(base.x,base.y,base.z,151,0);bull.setNoAi(true);
                    QixiaNpcLoadout.ensure(bull);p.serverLevel().addFreshEntity(bull);turn(151,false);
                    ready=true;
                });next(2);
            }
            case 2->{
                if(!ready||ticks<35)return false;
                snap(mc,"back");host.execute(()->turn(-19,true));next(3);
            }
            case 3->{
                if(ticks<24)return false;
                snap(mc,"bull");mc.options.hideGui=false;ready=false;
                host.execute(()->{bull.discard();equip(p);});next(4);
            }
            case 4->{
                if(!ready||ticks<18||!mc.player.getMainHandItem().is(weapon(index)))return false;
                snap(mc,N[index]+"-rest");
                mc.gameMode.useItem(mc.player,MAIN_HAND);
                frames=0;next(5);
            }
            case 5->{
                int length=index==7?34:HeavyStroke.of(new ItemStack(weapon(index))).motion.recoveryTick();
                if((FILM||ticks==3||ticks==6||ticks==8||ticks==10||ticks==12||ticks==15||ticks==18||ticks==22)
                        &&ticks<=length+3){
                    snap(mc,N[index]+"-"+String.format(Locale.ROOT,"%02d",ticks));frames++;
                }
                if(ticks<length+17)return false;
                if(index!=7&&p.getPersistentData().getLong("qixia:heavy_until")<=0)
                    throw new AssertionError("use item failed "+N[index]);
                System.out.println("QA06-PASS armory15-use-"+N[index]+" frames="+frames);
                if(++index<N.length){
                    if(index==8){mc.options.hideGui=true;sideView(mc);}
                    if(index==10){mc.setCameraEntity(mc.player);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);}
                    ready=false;host.execute(()->equip(p));next(4);return false;
                }
                mc.setCameraEntity(mc.player);mc.options.hideGui=hide;mc.options.setCameraType(camera);
                ready=false;
                host.execute(()->{
                    Stage13AirField.restore(p);p.teleportTo(home,pos.x,pos.y,pos.z,yaw,pitch);
                    var tag=p.getPersistentData();
                    if(energy<0)tag.remove("qixia:energy");else tag.putInt("qixia:energy",(int)energy);
                    tag.putLong("qixia:rest_at",stamina);tag.putLong("qixia:heavy_until",rest);
                    p.setItemInHand(MAIN_HAND,main);p.setItemInHand(OFF_HAND,off);p.inventoryMenu.broadcastChanges();
                    ready=true;
                });next(6);
            }
            case 6->{
                if(!ready||ticks<20||mc.level.dimension()!=home.dimension())return false;
                System.out.println("QA06-PASS armory15-clean");done=true;return true;
            }
        }
        return false;
    }
}
