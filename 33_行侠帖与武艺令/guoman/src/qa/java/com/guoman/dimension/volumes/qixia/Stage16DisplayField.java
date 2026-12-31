package com.guoman.dimension.volumes.qixia;

import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.io.File;

final class Stage16DisplayField {
    private static CameraType camera;
    private static boolean hide,done;
    private static volatile boolean ready;
    private static int step,ticks,total;
    private static ServerLevel home;
    private static Vec3 pos,base;
    private static float yaw,pitch;
    private static final List<BlockPos> places=new ArrayList<>();
    private static void next(int n){step=n;ticks=0;}
    private static void snap(Minecraft mc,String name)throws Exception{
        try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            im.writeToFile(new File(mc.gameDirectory,"table15-"+name+".png"));
        }
    }
    private static void arrange(ServerLevel w){
        int i=0;
        for(ItemStack s:Stage16DisplayProbe.pieces()){
            int x=i<7?i-3:i<14?i-10:(i-14)%8-4;
            int z=i<7?-2:i<14?0:i<22?2:3;
            var b=BlockPos.containing(base).offset(x,i<7?1:0,z);
            if(i<7)w.setBlockAndUpdate(b.below(),Blocks.SPRUCE_PLANKS.defaultBlockState());
            var state=Showpiece.pose(Showpiece.form(s),Direction.SOUTH);
            if(!w.isEmptyBlock(b)||!w.setBlockAndUpdate(b,state))throw new AssertionError("table15 occupied "+b);
            ((Showpiece.Stand)w.getBlockEntity(b)).store(s.copy());
            w.sendBlockUpdated(b,state,state,3);
            places.add(b);i++;
        }
    }
    static boolean sample(Minecraft mc)throws Exception{
        if(done)return true;
        var host=mc.getSingleplayerServer();
        if(host==null||mc.player==null||mc.screen!=null||mc.getOverlay()!=null)return false;
        if(++total>680)throw new AssertionError("table15 timeout "+step);
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());if(p==null)return false;
        ticks++;
        switch(step){
            case 0->{
                camera=mc.options.getCameraType();hide=mc.options.hideGui;
                mc.options.hideGui=true;mc.options.setCameraType(CameraType.FIRST_PERSON);
                host.execute(()->{
                    home=p.serverLevel();pos=p.position();yaw=p.getYRot();pitch=p.getXRot();
                    var w=host.getLevel(QixiaDimension.DIMENSION);
                    p.teleportTo(w,-148.5,w.getMaxBuildHeight()-24,197.5,0,0);
                    Stage13AirField.stage(p);base=p.position().add(-2,-1,-5);
                    arrange(w);
                    p.teleportTo(w,base.x,base.y,base.z+1.34,180,3);ready=true;
                });next(1);
            }
            case 1->{
                if(!ready||ticks<74||mc.level.dimension()!=QixiaDimension.DIMENSION)return false;
                int num=0;
                for(var b:places)if(mc.level.getBlockEntity(b) instanceof Showpiece.Stand j&&!j.held().isEmpty())num++;
                if(num<30){
                    if(ticks>185)throw new AssertionError("display-sync "+num);
                    return false;
                }
                snap(mc,"gourd");
                host.execute(()->p.teleportTo(p.serverLevel(),base.x,base.y,base.z+1.43,180,39));next(2);
            }
            case 2->{
                if(ticks<28||Math.abs(mc.player.getXRot()-39)>1)return false;
                snap(mc,"jade");
                host.execute(()->p.teleportTo(p.serverLevel(),base.x-2.5,base.y,base.z+1.31,180,43));next(3);
            }
            case 3->{
                if(ticks<29||Math.abs(mc.player.getXRot()-43)>1)return false;
                snap(mc,"music");
                host.execute(()->p.teleportTo(p.serverLevel(),base.x-.5,base.y,base.z+4.28,180,33));next(4);
            }
            case 4->{
                if(ticks<27||Math.abs(mc.player.getXRot()-33)>1)return false;
                snap(mc,"cups");
                host.execute(()->p.teleportTo(p.serverLevel(),base.x+1.35,base.y,base.z+4.29,180,46));next(5);
            }
            case 5->{
                if(ticks<27||Math.abs(mc.player.getXRot()-46)>1)return false;
                snap(mc,"wine");ready=false;mc.options.hideGui=hide;mc.options.setCameraType(camera);
                host.execute(()->{
                    int j=0;
                    for(var b:places){
                        var w=p.serverLevel();
                        if(w.getBlockEntity(b) instanceof Showpiece.Stand stand){
                            stand.store(ItemStack.EMPTY);w.removeBlock(b,false);
                        }
                        if(j++<7)w.removeBlock(b.below(),false);
                    }
                    Stage13AirField.restore(p);p.teleportTo(home,pos.x,pos.y,pos.z,yaw,pitch);ready=true;
                });next(6);
            }
            case 6->{
                if(!ready||ticks<23||mc.level.dimension()!=home.dimension())return false;
                System.out.println("QA06-PASS table15-display-30-synced");done=true;return true;
            }
        }
        return false;
    }
}
