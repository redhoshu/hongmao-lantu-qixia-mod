package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.QixiaAtlasScreen;
import net.minecraft.client.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import java.io.File;

final class Stage16LandField {
    private static ServerLevel world;
    private static Vec3 here;
    private static float pitch,yaw;
    private static boolean hidden,flying,may,creative;
    private static long daytime;
    private static CameraType camera;
    private static volatile int step;
    private static int ticks,total;
    private static void snap(Minecraft mc,String file)throws Exception{
        try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            im.writeToFile(new File(mc.gameDirectory,"atlas15-"+file+".png"));
        }
        System.out.println("QA06-PASS atlas15-"+file);
    }
    static boolean sample(Minecraft mc)throws Exception{
        if(step==8)return true;
        var host=mc.getSingleplayerServer();
        if(host==null||mc.player==null||mc.getOverlay()!=null)return false;
        if(++total>1810)throw new AssertionError("atlas15 timeout "+step+" "+mc.screen);
        var p=host.getPlayerList().getPlayer(mc.player.getUUID());if(p==null)return false;
        switch(step){
            case 0->{
                if(mc.screen!=null)return false;
                camera=mc.options.getCameraType();hidden=mc.options.hideGui;
                mc.options.hideGui=true;mc.options.setCameraType(CameraType.FIRST_PERSON);
                step=-1;
                host.execute(()->{
                    world=p.serverLevel();here=p.position();yaw=p.getYRot();pitch=p.getXRot();
                    flying=p.getAbilities().flying;may=p.getAbilities().mayfly;
                    p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();
                    var w=host.getLevel(QixiaDimension.DIMENSION);
                    daytime=w.getDayTime();creative=p.getAbilities().instabuild;w.setDayTime(1800);
                    p.teleportTo(w,-492.5,143,777.5,-6,30);
                    step=1;
                });
            }
            case 1->{
                if(mc.player.level().dimension()!=QixiaDimension.DIMENSION|| ++ticks<240 || (ticks<435 && mc.levelRenderer.countRenderedSections()<50))return false;
                snap(mc,"countryside");ticks=0;step=2;mc.options.hideGui=false;
                host.execute(()->QixiaAtlasMenu.open(p));
            }
            case 2->{
                if(!(mc.screen instanceof QixiaAtlasScreen ui)||++ticks<9)return false;
                snap(mc,"map");
                if(ui.pageIndex()!=0||ui.atlas().entries().size()!=38)throw new AssertionError("atlas map");
                ui.mouseClicked(150,111,1);ui.keyPressed(264,0,0);ui.mouseScrolled(201,121,0,-1);
                ui.keyPressed(77,0,0);ticks=0;step=3;
            }
            case 3->{
                if(!(mc.screen instanceof QixiaAtlasScreen ui)||++ticks<7)return false;
                if(ui.pageIndex()!=0)throw new AssertionError("extra intro pages");
                snap(mc,"filter");mc.player.closeContainer();
                ticks=0;step=4;
            }
            case 4->{
                if(mc.screen!=null||++ticks<6)return false;
                mc.options.hideGui=true;step=-1;
                host.execute(()->{
                    p.getAbilities().instabuild=true;p.onUpdateAbilities();
                    p.teleportTo(p.serverLevel(),2763.5,207,367.5,-89,28);ticks=0;step=9;
                });
            }
            case 9->{
                if(mc.player.getX()<2700||++ticks<215 || ticks<406&&mc.levelRenderer.countRenderedSections()<48)return false;
                snap(mc,"summit");step=-1;
                host.execute(()->{
                    if(QixiaScenery.originOf("qixia_shuilian_cave").getY()!=72)
                        throw new AssertionError("distant cave loaded on mountain");
                    System.out.println("QA06-PASS no-distant-cave-generation");
                    p.teleportTo(p.serverLevel(),-2388.5,156,-779.5,-9,34);ticks=0;step=10;
                });
            }
            case 10->{
                if(mc.player.getX()>-2300||++ticks<215||ticks<406&&mc.levelRenderer.countRenderedSections()<48)return false;
                snap(mc,"spring");mc.options.hideGui=hidden;mc.options.setCameraType(camera);step=5;
                host.execute(()->{
                    p.serverLevel().setDayTime(daytime);p.getAbilities().instabuild=creative;
                    p.teleportTo(world,here.x,here.y,here.z,yaw,pitch);
                    p.getAbilities().mayfly=may;p.getAbilities().flying=flying;p.onUpdateAbilities();step=6;
                });
            }
            case 6->{if(mc.player.level().dimension().equals(world.dimension())&&++ticks>94)step=8;}
        }
        return false;
    }
}
