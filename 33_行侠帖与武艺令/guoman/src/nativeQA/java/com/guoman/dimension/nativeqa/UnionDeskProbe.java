package com.guoman.dimension.nativeqa;

import com.guoman.dimension.client.console.SwordDesk;
import com.guoman.dimension.client.fx.PlayerPaint;
import com.guoman.dimension.client.rig.UnionField;
import com.guoman.dimension.client.rig.UnionStage;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.QixiaConsole.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import static com.guoman.dimension.nativeqa.UnionProbe.*;

/** Exercises the actual item, request codec, menu, hitboxes and rendering in a local scratch save. */
final class UnionDeskProbe {
    static final boolean SCROLL=mode.startsWith("deskscroll");
    static final String[] STEPS=(SCROLL?"""
        begin use desk shot0 still stage whole pagedown stage check1 nextframe stepped shot1 pagedown stage check2
        pagedown stage check3 pagedown stage check4 pagedown stage check5 pagedown stage check6 pageup stage check5
        lastframe endframe shot2 close desk choose1 shot3 still stage segment1 fullstep close desk
        choose2 still stage segment2 close desk choose3 still stage segment3 close desk choose4 still stage segment4 close desk
        choose5 still stage segment5 close desk choose6 still stage segment6 close desk
        filter rows206 choose3 shot4 still stage cue startframe close desk filter shot5 still stage original close desk
        revfilter revfilter scale3 shot6 scale4 shot7 choose1 shot8 close idle finish
        """:"""
        begin use desk shot0 filter choose3 shot1 cast still stage nextframe stepped shot2 close
        desk tab1 shot3 follow go formation shot4 use desk dismiss dismissed follow
        tab2 shot5 roster album shot32 albumkeys shot33 playalbum motion stopalbum shot35 close desk choose8 mood yaw stance still stage shot6 close desk tab3 shot7 next shot8 prev find shot9 reset
        extra shot10 tone assign assigned shot11 go preview shot12 restored use desk tab3 clear cleared go
        preview restored use desk tab5 shot13 metal go blade shot14 filter go dress filter choose2 go tool shot15
        tab6 shot16 go full choose1 go resetcd shot17 choose2 go atlas shot18 close idle use desk choose3 go guide shot19 close idle
        use desk choose6 go quality choose7 go tab0 revfilter scale3 shot20 tab2 shot21 tab4 shot22 tab5 shot23 tab6 shot24
        scale4 tab0 shot25 tab1 shot26 tab2 shot27 roster album shot34 close desk tab3 shot28 tab4 shot29 tab5 shot30 tab6 shot31
        close idle finish
        """).trim().split("\\s+");
    static float ratio;
    static int step,waited,saveScale,count,filmAt;
    static CameraType saveView;
    static volatile boolean serverReady,blocked,hasBlade,hasDress,hasTool,full,clear;
    static volatile String fail="";
    static ItemStack token(){return new ItemStack(QixiaItems.CONSOLE.get());}
    static void server(ServerPlayer p){
        if(!started||!fail.isEmpty())return;
        if(SCROLL){
            if(!serverReady){
                p.setGameMode(GameType.CREATIVE);p.setItemSlot(EquipmentSlot.MAINHAND,token());
                p.inventoryMenu.broadcastChanges();serverReady=true;
            }
            return;
        }
        if(!serverReady){
            p.getInventory().clearContent();
            boolean violation=QixiaConsole.handle(p,new Request(Action.RECOVER,0));
            p.setItemSlot(EquipmentSlot.MAINHAND,token());p.setGameMode(GameType.SURVIVAL);
            violation|=QixiaConsole.holds(p)||QixiaConsole.handle(p,new Request(Action.PROP,1));
            p.setGameMode(GameType.CREATIVE);
            violation|=QixiaConsole.handle(p,new Request(Action.REHEARSE,8))
                ||QixiaConsole.handle(p,new Request(Action.SWORD,56))
                ||QixiaConsole.handle(p,new Request(Action.OUTFIT,-1))
                ||QixiaConsole.handle(p,new Request(-2,0));
            p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.OFFHAND,token());violation|=!QixiaConsole.holds(p);
            p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.MAINHAND,token());
            QixiaQi.set(p,1);p.getPersistentData().putInt(QixiaUltimate.COOLDOWN_KEY,16000);
            p.inventoryMenu.broadcastChanges();
            blocked=!violation;
            if(!blocked)fail="server eligibility";
            log("guard survival / empty / range / offhand="+blocked);
            serverReady=true;
            return;
        }
        var inv=p.getInventory();var first=QixiaIdentity.values()[0];
        hasBlade=inv.countItem(QixiaWeaponGrades.swordOf(first,QixiaWeaponGrades.Grade.WOOD).get())==1;
        hasDress=inv.countItem(QixiaItems.raiment(first).get())==1;
        hasTool=inv.countItem(QixiaItems.ELDER_SWORD.get())==1;
        full=QixiaQi.get(p)==QixiaQi.max(p);
        clear=QixiaUltimate.remainingSeconds(p)==0;
    }
    static void scale(Minecraft m,int n){m.options.guiScale().set(n);m.resizeDisplay();log("gui "+m.getWindow().getGuiScaledWidth()+"x"+m.getWindow().getGuiScaledHeight());}
    static void finish(Minecraft m,boolean pass,String detail){
        if(m.screen!=null)m.screen.onClose();
        if(saveView!=null){scale(m,saveScale);m.options.setCameraType(saveView);}
        if(SCROLL){end(m,pass,detail+" shots="+count+" scroll desk");return;}
        end(m,pass,detail+" shots="+count+" permissions="+blocked+" awards="+hasBlade+"/"+hasDress+"/"+hasTool+
            " qi="+full+" cooldown="+clear);
    }
    static void client(Minecraft mc){waited++;if(waited>120||!fail.isEmpty())
        finish(mc,false,"step "+step+" "+STEPS[step]+" "+(mc.screen==null?"world":mc.screen.getClass())+" "+fail);}
    static Object get(Object obj,String field)throws ReflectiveOperationException{
        var f=obj.getClass().getDeclaredField(field);f.setAccessible(true);return f.get(obj);
    }
    static void hit(SwordDesk screen,String key,int button)throws ReflectiveOperationException{
        var names=new ArrayList<String>();
        for(var a:(List<?>)get(screen,"areas")){
            String id=(String)get(a,"id");names.add(id);
            if(!id.equals(key))continue;
            int x=(int)get(a,"x")+(int)get(a,"w")/2,y=(int)get(a,"y")+(int)get(a,"h")/2;
            if(!screen.mouseClicked(x,y,button))throw new IllegalStateException("unhandled "+key);
            return;
        }
        throw new IllegalStateException("missing "+key+" in "+names);
    }
    static void frame(Minecraft mc){
        if(!serverReady||waited<5||done||mc.player==null||mc.getOverlay()!=null)return;
        String token=STEPS[step];var scr=mc.screen;
        try{
            if(token.startsWith("shot")){
                shot(mc,Integer.parseInt(token.substring(4)));count++;
            }else switch(token){
                case "begin"->{
                    if(!mc.player.getMainHandItem().is(QixiaItems.CONSOLE.get()))return;
                    saveScale=mc.options.guiScale().get();saveView=mc.options.getCameraType();
                    mc.options.setCameraType(CameraType.FIRST_PERSON);scale(mc,2);
                }
                case "use"->{if(scr!=null)return;mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);}
                case "idle"->{if(scr!=null)return;}
                case "desk"->{if(!(scr instanceof SwordDesk))return;}
                case "stage"->{if(!(scr instanceof UnionStage s)||s.broken()||!s.paused())return;filmAt=s.index();}
                case "pagedown"->scr.keyPressed(GLFW.GLFW_KEY_PAGE_DOWN,0,0);
                case "pageup"->scr.keyPressed(GLFW.GLFW_KEY_PAGE_UP,0,0);
                case "lastframe"->scr.keyPressed(GLFW.GLFW_KEY_END,0,0);
                case "startframe"->scr.keyPressed(GLFW.GLFW_KEY_HOME,0,0);
                case "rows206"->{if(((List<?>)get(scr,"rows")).size()!=206)throw new IllegalStateException("missing cue");}
                case "original"->{if(((UnionStage)scr).isScroll())throw new IllegalStateException("old edition");}
                case "whole","check1","check2","check3","check4","check5","check6","endframe","cue",
                     "segment1","segment2","segment3","segment4","segment5","segment6","fullstep"->{
                    var scene=(UnionStage)scr;int lo=0,hi=7250,want=0;
                    int index=token.charAt(token.length()-1)-'0';
                    int[] marks={0,95,1318,2504,4290,5726,6249,7250};
                    if(token.startsWith("check"))want=marks[index];
                    if(token.startsWith("segment")){want=lo=marks[index];hi=marks[index+1];}
                    if(token.equals("cue")){lo=want=120;hi=156;}
                    if(token.equals("endframe"))want=7249;
                    if(token.equals("fullstep")){
                        lo=95;hi=1318;want=120;scene.keyPressed(GLFW.GLFW_KEY_PERIOD,0,0);
                    }
                    if(!scene.isScroll()||scene.first()!=lo||scene.limit()!=hi||scene.index()!=want||!scene.paused())
                        throw new IllegalStateException("range "+token+" "+scene.first()+".."+scene.limit()+" @"+scene.index());
                }
                case "nextframe"->scr.keyPressed(GLFW.GLFW_KEY_RIGHT_BRACKET,0,0);
                case "stepped"->{if(!(scr instanceof UnionStage s)||s.index()!=filmAt+1||!s.paused())return;}
                case "album"->{
                    if(!(scr instanceof com.guoman.dimension.client.console.RosterScreen r)||!r.available()||r.count()!=33||r.drawn()<1)return;
                }
                case "albumkeys"->{
                    var r=(com.guoman.dimension.client.console.RosterScreen)scr;
                    int start=(int)get(r,"current");
                    r.mouseScrolled(10,10,0,-1);
                    if((int)get(r,"current")!=(start+1)%33)throw new IllegalStateException("scroll");
                    r.keyPressed(GLFW.GLFW_KEY_LEFT,0,0);
                    r.mouseDragged(100,50,0,21,0);
                    if((float)get(r,"yaw")==0)throw new IllegalStateException("turn");
                    for(int key:new int[]{GLFW.GLFW_KEY_R,GLFW.GLFW_KEY_A,GLFW.GLFW_KEY_E,GLFW.GLFW_KEY_Z})r.keyPressed(key,0,0);
                    if((int)get(r,"current")!=start||(float)get(r,"yaw")!=0||(int)get(r,"mood")!=1||(int)get(r,"action")!=1
                        ||!(boolean)get(r,"large")||!r.available())throw new IllegalStateException("gallery controls");
                }
                case "playalbum"->{
                    scr.keyPressed(GLFW.GLFW_KEY_Z,0,0);
                    for(int j=0;j<3;j++)scr.keyPressed(GLFW.GLFW_KEY_A,0,0);
                    if((int)get(scr,"action")!=4)throw new IllegalStateException("pose");
                    scr.keyPressed(GLFW.GLFW_KEY_SPACE,0,0);
                    ratio=(float)get(scr,"fraction");
                }
                case "motion"->{
                    if(!(boolean)get(scr,"playing")||Math.abs((float)get(scr,"fraction")-ratio)<.048f)return;
                }
                case "stopalbum"->{
                    scr.keyPressed(GLFW.GLFW_KEY_SPACE,0,0);float at=(float)get(scr,"fraction");
                    scr.keyPressed(GLFW.GLFW_KEY_RIGHT_BRACKET,0,0);
                    if((boolean)get(scr,"playing")||Math.abs((float)get(scr,"fraction")-at)<.0001f)throw new IllegalStateException("step");
                    scr.keyPressed(GLFW.GLFW_KEY_LEFT_BRACKET,0,0);
                    if(Math.abs((float)get(scr,"fraction")-at)>.00001f)throw new IllegalStateException("reverse step");
                }
                case "close"->scr.onClose();
                case "formation"->{if(UnionField.seats(mc.player.getId())!=7||!UnionField.follow()||!com.guoman.dimension.client.fx.QixiaUnionCamera.tracking()||waited<39)return;}
                case "dismissed"->{if(UnionField.seats(mc.player.getId())!=0||mc.getCameraEntity()!=mc.player||mc.options.getCameraType()!=CameraType.FIRST_PERSON)return;}
                case "find"->{
                    scr.keyPressed(GLFW.GLFW_KEY_F,0,0);for(char ch:"长虹".toCharArray())scr.charTyped(ch,0);
                    scr.keyPressed(GLFW.GLFW_KEY_ENTER,0,0);
                }
                case "reset"->{
                    if(((List<?>)get(scr,"rows")).isEmpty()||((List<?>)get(scr,"rows")).size()>=107)throw new IllegalStateException("search");
                    scr.keyPressed(GLFW.GLFW_KEY_F,0,0);scr.keyPressed(GLFW.GLFW_KEY_END,0,0);
                    for(int i=0;i<3;i++)scr.keyPressed(GLFW.GLFW_KEY_BACKSPACE,0,0);
                    scr.keyPressed(GLFW.GLFW_KEY_ENTER,0,0);
                }
                case "assigned"->{if(PlayerPaint.palette()==null)return;}
                case "cleared"->{if(PlayerPaint.palette()!=null)return;}
                case "preview"->{if(!PlayerPaint.testing()||mc.options.getCameraType()!=CameraType.THIRD_PERSON_FRONT)return;}
                case "restored"->{if(PlayerPaint.testing()||mc.options.getCameraType()!=CameraType.FIRST_PERSON)return;}
                case "blade"->{if(!hasBlade)return;}
                case "dress"->{if(!hasDress)return;}
                case "tool"->{if(!hasTool)return;}
                case "full"->{if(!full)return;}
                case "resetcd"->{if(!clear)return;}
                case "atlas","guide"->{if(scr==null||!scr.getClass().getSimpleName().toLowerCase(Locale.ROOT).contains(token.equals("atlas")?"atlas":"fieldguide"))return;}
                case "quality"->{if(PlayerPaint.cap()!=0)return;}
                case "revfilter"->hit((SwordDesk)scr,"filter",1);
                case "scale3"->scale(mc,3);
                case "scale4"->{org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,720);scale(mc,3);}
                case "finish"->{org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1280,720);finish(mc,true,"desk "+step+" checks");return;}
                default->hit((SwordDesk)scr,token,0);
            }
            waited=0;step++;
        }catch(Exception ex){ex.printStackTrace();finish(mc,false,"step "+step+" "+token+" "+ex);}
    }
}
