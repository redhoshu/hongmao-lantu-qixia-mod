package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.prologue.EndVisitor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import static com.guoman.dimension.client.rig.UnionScore.*;
import static com.guoman.dimension.client.rig.EndScore.*;
import static com.guoman.dimension.volumes.qixia.prologue.EndVisitor.*;
import static java.lang.Math.*;

/** Shot/reverse shot, high tracking, then the player's own view. No server rotation or teleport. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class EndLens {
    private EndLens(){}
    private static final WeakHashMap<EndVisitor,Long> visited=new WeakHashMap<>();
    private static ClientLevel world;
    private static Entity lens;
    private static EndVisitor actor,waypoint;
    private static CameraType was;
    private static int scene;
    private static long since;
    private static float fov,roll;
    public static boolean active(){return lens!=null&&Minecraft.getInstance().getCameraEntity()==lens;}
    public static void release(){
        var mc=Minecraft.getInstance();
        if(lens!=null&&mc.getCameraEntity()==lens){
            if(mc.player!=null)mc.setCameraEntity(mc.player);
            if(was!=null&&mc.options.getCameraType()==CameraType.FIRST_PERSON)mc.options.setCameraType(was);
        }
        lens=null;actor=null;was=null;roll=0;
    }
    private static boolean usable(Minecraft mc){
        return mc.level!=null&&world==mc.level&&mc.player!=null&&mc.player.isAlive()&&mc.player.hurtTime<=0&&
            !mc.player.isSpectator()&&mc.screen==null&&!mc.player.isPassenger()&&mc.getOverlay()==null;
    }
    private static boolean valid(Minecraft mc){
        return usable(mc)&&actor!=null&&!actor.isRemoved()&&actor.level()==mc.level&&actor.stage()==scene&&
                actor.start()==since&&actor.belongs(mc.player)&&actor.distanceToSqr(mc.player)<32*32&&
                mc.options.getCameraType()==CameraType.FIRST_PERSON&&active();
    }
    private static void enter(Minecraft mc,EndVisitor source){
        lens=EntityType.MARKER.create(world);
        if(lens==null)return;
        actor=source;scene=actor.stage();since=actor.start();
        was=mc.options.getCameraType();
        if(!place(actor.sceneTime(0))){release();return;}
        mc.options.setCameraType(CameraType.FIRST_PERSON);mc.setCameraEntity(lens);
    }
    // Both tick subscribers may fire in either order. Do the camera handoff before the next draw.
    static void afterReel(Minecraft mc,EndVisitor source){
        if(!usable(mc)||source.level()!=world||!source.belongs(mc.player)||mc.getCameraEntity()!=mc.player||
                source.distanceToSqr(mc.player)>=30*30||source.age(0)>27||mc.player.isFallFlying())return;
        long token=source.start()*8+FALL;
        if(Objects.equals(visited.get(source),token))return;
        visited.put(source,token);
        enter(mc,source);
    }
    @SubscribeEvent public static void reset(ClientPlayerNetworkEvent.LoggingOut event){release();visited.clear();world=null;waypoint=null;}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        waypoint=null;
        if(world!=mc.level){release();visited.clear();world=mc.level;}
        if(lens!=null&&!valid(mc))release();
        if(lens!=null||!usable(mc)||mc.getCameraEntity()!=mc.player||mc.level.dimension()!=net.minecraft.world.level.Level.END)return;
        for(var e:mc.level.entitiesForRendering()){
            if(!(e instanceof EndVisitor v)||!v.belongs(mc.player)||v.isRemoved())continue;
            if(v.stage()==PLAY){
                if(v.start()>world.getGameTime()||v.distanceToSqr(mc.player)>32*32||mc.player.isFallFlying())continue;
                if(!FireTheatre.rescuing())FireTheatre.rescue(v);
                break;
            }
            if(v.stage()==WOUNDED||v.stage()==SITE){waypoint=v;continue;}
            if(!v.inScene())continue;
            long token=v.start()*8+v.stage();
            if(Objects.equals(visited.get(v),token)||v.distanceToSqr(mc.player)>30*30)continue;
            visited.put(v,token);
            if(v.age(0)>27||mc.player.isFallFlying()||mc.player.isUsingItem())continue;
            enter(mc,v);break;
        }
    }
    @SubscribeEvent public static void pre(RenderFrameEvent.Pre e){
        if(lens==null)return;
        var mc=Minecraft.getInstance();
        if(!valid(mc)||!place(actor.sceneTime(mc.getTimer().getGameTimeDeltaPartialTick(false))))release();
    }
    @SubscribeEvent public static void key(InputEvent.Key e){
        if(!active()||e.getAction()!=GLFW.GLFW_PRESS)return;
        var o=Minecraft.getInstance().options;
        int k=e.getKey();int scan=e.getScanCode();
        if(k==GLFW.GLFW_KEY_BACKSPACE||k==GLFW.GLFW_KEY_ESCAPE||o.keyUp.matches(k,scan)||
            o.keyDown.matches(k,scan)||o.keyLeft.matches(k,scan)||o.keyRight.matches(k,scan)||o.keyJump.matches(k,scan))release();
    }
    @SubscribeEvent public static void fov(ViewportEvent.ComputeFov event){
        if(active()&&event.usedConfiguredFov())event.setFOV(fov);
    }
    @SubscribeEvent public static void angles(ViewportEvent.ComputeCameraAngles event){
        if(active())event.setRoll(event.getRoll()+roll);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void hand(RenderHandEvent event){if(active())event.setCanceled(true);}
    @SubscribeEvent public static void body(RenderPlayerEvent.Pre event){
        if(active()&&event.getEntity()==Minecraft.getInstance().player)event.setCanceled(true);
    }
    private static boolean place(float t){
        if(scene==FALL&&t>=LANDED||scene==FORGING&&t>=POLISHED||scene==EATING&&t>=HEALED)return false;
        double x=0,z=0,y=0,az,reach,lift;
        roll=0;
        if(scene==FALL){
            var p=white(t);
            x=p.x;z=p.z;y=p.y+h(t,0,0,51,0,69,.22f,102,.23f);
            az=h(t,0,-6,18,5,33,24,50,66,63,54,81,33,99,21,112,12);
            reach=h(t,0,6.1f,13,5.55f,23,4.73f,35,4.33f,48,5.34f,61,5.3f,70,5.8f,91,3.86f,112,3.2f);
            lift=h(t,0,1.8f,12,4.6f,20,7.3f,32,10.28f,42,12.26f,52,10.29f,62,5.1f,69,1.22f,76,.91f,107,1.04f);
            fov=h(t,0,68,12,52,29,42,44,43,59,49,69,59,90,39,112,37);
            roll=h(t,0,1,10,4,23,-4,37,-7,55,4,69,0);
            float n=t-(t<69?12:69);
            if(n>=0&&n<8){
                float shake=(1-n/8)*(t>=69?1.22f:.53f);
                roll+=shake*sin(n*3.17);lift+=shake*.085f*cos(n*2.39);
            }
        }else if(scene==EATING){
            y=h(t,0,.55f,23,.86f,50,.88f,69,.70f,126,.69f,152,1.07f,185,1.04f);
            z=h(t,0,.48f,23,.37f,50,.31f,76,.03f,109,.08f,151,0);
            az=h(t,0,12,27,-27,49,-27,77,3,99,14,121,-10,136,-42,154,-30,185,6);
            reach=h(t,0,3.12f,23,2.58f,41,2.51f,59,2.91f,73,3.64f,109,3.24f,133,4.22f,166,3.46f,185,3.82f);
            lift=h(t,0,1.03f,19,1.13f,53,1.06f,79,1.61f,105,1.78f,124,1.41f,151,1.58f,185,1.5f);
            fov=h(t,0,40,23,38,50,37,76,38,99,39,126,44,173,43);
        }else{
            y=h(t,0,.82f,35,1.24f,68,1.03f,90,.97f);az=h(t,0,-21,49,27,81,5,104,1);
            lift=h(t,0,2.4f,38,2.07f,73,1.36f,104,1.46f);reach=h(t,0,4,34,3.35f,79,2.64f,105,3.42f);
            fov=h(t,0,43,66,41,91,36);
        }
        double bearing=toRadians(actor.bearing()),theta=toRadians(az)+bearing;
        Vec3 aim=actor.position().add(x*cos(bearing)+z*sin(bearing),y,z*cos(bearing)-x*sin(bearing));
        Vec3 off=new Vec3(sin(theta)*reach,lift-y,cos(theta)*reach);
        var hit=world.clip(new ClipContext(aim,aim.add(off),ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,Minecraft.getInstance().player));
        if(hit.getType()!=HitResult.Type.MISS){
            double len=aim.distanceTo(hit.getLocation())-.25;
            if(len<1.15)return false;
            fov=(float)min(88,toDegrees(2*atan(tan(toRadians(fov*.5))*off.length()/len)));
            off=off.normalize().scale(len);
        }
        Vec3 pos=aim.add(off);
        lens.setPos(pos.x,pos.y-lens.getEyeHeight(),pos.z);
        lens.xOld=lens.xo=lens.getX();lens.yOld=lens.yo=lens.getY();lens.zOld=lens.zo=lens.getZ();
        lens.yRotO=(float)toDegrees(atan2(off.x,-off.z));
        lens.xRotO=(float)toDegrees(atan2(off.y,off.horizontalDistance()));
        lens.setYRot(lens.yRotO);lens.setXRot(lens.xRotO);
        return true;
    }

    // Keep the route readable even when chat is disabled or the altar is behind the player.
    @SubscribeEvent public static void find(RenderGuiEvent.Post event){
        var v=waypoint;
        if(v==null||v.isRemoved()||active()||v.inScene())return;
        var mc=Minecraft.getInstance();
        if(!usable(mc)||mc.options.hideGui||mc.getDebugOverlay().showDebugScreen()||mc.getCameraEntity()!=mc.player)return;
        var g=event.getGuiGraphics();
        var target=v.position().subtract(mc.player.position());
        double yaw=toDegrees(atan2(-target.x,target.z))-mc.gameRenderer.getMainCamera().getYRot();
        double turn=net.minecraft.util.Mth.wrapDegrees(yaw);
        boolean care=v.stage()==WOUNDED,near=mc.player.canInteractWithEntity(v,0)&&mc.player.hasLineOfSight(v);
        int glow=care?0xffefbf72:0xff77ddd9;
        var pos=v.blockPosition();
        int center=g.guiWidth()/2;
        int y=v.preview()?33:10;
        String text=(v.preview()?"试演 · ":"")+(care?"白猫":"铸镜星位")+"   ";
        if(near)text+=care?"手持金苹果右键":"手持金锭或镜坯右键";
        else text+=pos.getX()+"  "+pos.getY()+"  "+pos.getZ()+"    "+(int)ceil(target.length())+" 格";
        int half=mc.font.width(text)/2+16;
        if(half>center-3)return;
        g.fill(center-half,y-4,center+half,y+13,0xd1101824);
        g.fill(center-half,y-4,center-half+1,y+13,glow);
        g.fill(center+half-1,y-4,center+half,y+13,glow);
        g.drawCenteredString(mc.font,text,center,y,0xffffedca);
        if(!near){
            int x=center+net.minecraft.util.Mth.clamp((int)(turn/65*(half-5)),5-half,half-5);
            g.fill(center-half,y+13,center+half,y+14,0x97567680);
            for(int k=0;k<4;k++)g.fill(x-3+k,y+13+k,x+4-k,y+14+k,glow);
            int sign=turn<0?-1:1;
            if(abs(turn)>12){
                int tip=center+sign*(half-5);
                for(int k=0;k<4;k++)g.fill(tip-k*sign,y+4-k,tip-k*sign+1,y+5+k,glow);
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void matte(RenderGuiEvent.Pre event){
        if(!active())return;
        event.setCanceled(true);
        var mc=Minecraft.getInstance();
        if(mc.options.hideGui||!valid(mc))return;
        GuiGraphics g=event.getGuiGraphics();
        int w=g.guiWidth(),h=g.guiHeight(),stripe=max(15,h/15);
        float t=actor.sceneTime(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        int tint=0xffffd896;
        String line="",title="末地  ·  剑落异乡";
        if(scene==FALL){
            if(t<35)line="烈焰散尽。末地上空，忽然传来一声剑鸣。";
            else if(t>86)line="他还活着……快去看看。";
        }else if(scene==EATING){
            title="末地  ·  一果相救";
            if(t<22)line=actor.enchanted()?"白猫接过了附魔金苹果。":"白猫接过了金苹果。";
            if(t>=60&&t<114)line="白猫盘膝坐定，缓缓运气。";
            if(t>=122&&t<152){line="白猫   「多谢小侠相救！」";tint=0xffbbf3ed;}
            if(t>=152){line="白猫   「循星痕铸镜，替我给虹儿送封信吧。」";tint=0xffbbf3ed;}
        }else{
            title="末地  ·  同心铸镜";
            line=t<32?"金作骨，晶作心。":t<72?"七色同辉，两界相照。":"七侠同心镜";
        }
        if(scene==FALL&&t<6)g.fill(0,0,w,h,(int)(220*(1-t/6))<<24|0x291410);
        g.fill(0,0,w,stripe,0xf3060b17);g.fill(0,h-stripe,w,h,0xf3060b17);
        g.fill(w/2-14,stripe-1,w/2+14,stripe,0xffc69353);
        g.drawString(mc.font,title,8,(stripe-8)/2,0xffffd497,false);
        String exit=actor.preview()?"试演  ·  退格退出镜头":"退格退出镜头";
        if(w>235)g.drawString(mc.font,exit,w-8-mc.font.width(exit),(stripe-8)/2,0xffbed6de,false);
        if(!line.isEmpty())g.drawCenteredString(mc.font,line,w/2,h-stripe+(stripe-8)/2,tint);
    }
}
