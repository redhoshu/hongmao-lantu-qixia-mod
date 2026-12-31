package com.guoman.dimension.client.chord;

import com.guoman.dimension.GuomanMod;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import static com.guoman.dimension.volumes.qixia.chord.Chord.*;

/** Local to a participant. Observers keep their own camera and all other casts keep their own tracks. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class SkyLens {
    private SkyLens(){}
    static int group;
    private static int skipped;
    private static Entity lens;
    private static CameraType previous;
    private static float roll,zoom;
    static void open(GatherView.Ring ring){
        var mc=Minecraft.getInstance();
        if(group!=0 || skipped==ring.f.group() || mc.player==null || mc.level==null
                || mc.getCameraEntity()!=mc.player || mc.screen!=null)return;
        lens=EntityType.MARKER.create(mc.level);
        if(lens==null)return;
        group=ring.f.group();previous=mc.options.getCameraType();
        place(ring,ring.f.age(),0);
        mc.options.setCameraType(CameraType.FIRST_PERSON);mc.setCameraEntity(lens);
    }
    static void stop(){
        if(lens==null)return;
        var mc=Minecraft.getInstance();
        if(mc.getCameraEntity()==lens){
            mc.setCameraEntity(mc.player);
            if(previous!=null && mc.options.getCameraType()==CameraType.FIRST_PERSON)
                mc.options.setCameraType(previous);
        }
        lens=null;previous=null;group=0;
    }
    static void reset(){stop();skipped=0;}
    @SubscribeEvent public static void frame(RenderFrameEvent.Pre e){
        if(lens==null)return;
        var mc=Minecraft.getInstance();
        var r=GatherView.rings.get(group);
        if(r==null || r.local()<0 || mc.player==null || mc.level!=GatherView.level
                || mc.getCameraEntity()!=lens || mc.options.getCameraType()!=CameraType.FIRST_PERSON){
            skipped=group;stop();return;
        }
        float part=mc.getTimer().getGameTimeDeltaPartialTick(false);
        place(r,r.time(part),part);
    }
    static double range;
    public static boolean watching(){return lens!=null;}
    /** Short cuts use a player's actual position. The entire banking manoeuvre is one uninterrupted shot. */
    private static void place(GatherView.Ring r,float time,float part){
        var f=r.f;
        int i=r.local(),n=f.seats().size();
        if(i<0 || lens==null || n<2)return;
        double t=Math.min(END,time),yaw=f.heading(),a=angle(t,n,i,yaw);
        Vec3 hit=r.point(part),sky=f.sky();
        Vec3 hero=route(f.seats().get(i).from(),sky,hit,t,n,i,yaw).feet().add(0,1.20,0);
        Vec3 head=focus(sky,hit,t,yaw);
        var nose=guide(sky,hit,t,yaw);
        Vec3 focus,eye;
        double rollDeg,degree;
        if(t<14){
            // Hand on the hilt, eyes above it. Track the local sword even for a late, distant joiner.
            double k=ease(t/15);
            focus=hero.add(0,.08+.14*k,0).subtract(radial(a).scale(.21));
            eye=focus.add(radial(a+Math.PI-.73+.41*k).scale(2.66+1.1*k)).add(0,.10-1.42*k,0);
            degree=43+4*k;rollDeg=3-7*k;
        }else if(t<30){
            double k=ease((t-13)/18);
            focus=hero.add(0,.08,0).lerp(sky.add(0,1.2,0),k*k*.72);
            eye=focus.add(radial(a-.64+k*.92).scale(4.3+5.3*k)).add(0,-2.66-1.85*k,0);
            degree=54+9*k;rollDeg=-6+5*k;
        }else if(t<50){
            // A high-angle view makes the different two to seven point constellations legible.
            double k=ease((t-29)/23),distance=(radius(t,n)+.82)*(2.47-.22*k);
            focus=sky.add(0,1.43,0);
            double angle=.19+.38*k;
            eye=focus.add(radial(yaw+.57+k*.76).scale(distance*Math.sin(angle))).add(0,distance*Math.cos(angle),0);
            degree=54;rollDeg=5-8*k;
        }else if(t<63){
            double k=ease((t-49)/15);
            Vec3 inward=head.subtract(hero).normalize();
            focus=hero.add(inward.scale(.35)).add(0,.18,0).add(radial(a+Math.PI/2).scale(.08));
            eye=focus.add(radial(a+Math.PI/2+.34+.18*k).scale(3.23-.61*k)).add(0,.34-.91*k,0);
            degree=46;rollDeg=-5.5+9*k;
        }else if(t<110){
            double pull=ease((t-62)/14),turn=ease((t-79)/26);
            double across=Math.sin(Math.PI*turn);
            double az=yaw+Math.PI*.5+.49*(1-pull)+.24-.59*turn;
            focus=head.subtract(nose.axis().scale(1.95+1.16*pull+.17*across));
            double dist=11.14+(1-pull)*(.54*n+1.1)-1.74*across;
            eye=focus.add(radial(az).scale(dist)).add(0,-3.1*(1-pull)+.39+1.64*turn,0);
            degree=55-7*pull+6*turn;
            rollDeg=2-7.5*across+2*turn;
        }else if(t<121){
            // Reverse past the leader's shoulder. Look down the line towards the real, moving target.
            double k=ease((t-109)/13);
            var side=nose.right().normalize();
            focus=head.subtract(nose.axis().scale(3.08)).lerp(hit,.01+.044*k);
            eye=head.subtract(nose.axis().scale(11.5-.55*k)).add(side.scale(6.6-1.35*k)).add(0,1.65,0);
            rollDeg=5-11*k;degree=57-3*k;
        }else{
            double blast=ease((t-125)/11),fall=ease((t-120)/6);
            double shake=Math.exp(-Math.max(0,t-126)*.32)*(t>=126?.18:0);
            double gap=head.distanceTo(hit);
            focus=hit.lerp(head,.53).add(0,1.01+(1.42+1.21*(1-fall))*(1-blast),0);
            eye=hit.add(radial(yaw+1.84-.39*blast).scale(Math.max(8.45+blast*(2.47+.34*n),gap*1.19+7.0)))
                    .add(Math.cos(t*3.6)*shake,.72+3.52*blast+shake*Math.sin(t*2.66),0);
            rollDeg=-3*(1-blast)+shake*6;degree=60+4*blast;
        }
        var clip=GatherView.level.clip(new ClipContext(focus,eye,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,lens));
        if(clip.getType()!=HitResult.Type.MISS){
            double gap=focus.distanceTo(clip.getLocation());
            if(gap>1.82){degree=Math.min(84,degree*eye.distanceTo(focus)/gap);eye=clip.getLocation().lerp(focus,.09);}
            else eye=focus.add(radial(a+.43).scale(2.4)).add(0,3.5,0);
        }
        Vec3 d=focus.subtract(eye);
        range=d.length();
        roll=(float)rollDeg;
        double aspect=Minecraft.getInstance().getWindow().getWidth()/(double)Math.max(1,Minecraft.getInstance().getWindow().getHeight());
        zoom=(float)Math.min(90,degree*Math.max(1,Math.sqrt(1.38/aspect)));
        lens.setPos(eye.x,eye.y-lens.getEyeHeight(),eye.z);
        lens.xOld=lens.xo=lens.getX();lens.yOld=lens.yo=lens.getY();lens.zOld=lens.zo=lens.getZ();
        lens.yRotO=(float)Math.toDegrees(Math.atan2(-d.x,d.z));
        lens.xRotO=(float)Math.toDegrees(Math.atan2(-d.y,d.horizontalDistance()));
        lens.setYRot(lens.yRotO);lens.setXRot(lens.xRotO);
    }
    @SubscribeEvent public static void cameraRoll(ViewportEvent.ComputeCameraAngles e){
        if(lens!=null && e.getCamera().getEntity()==lens)e.setRoll(roll);
    }
    @SubscribeEvent public static void zoom(ViewportEvent.ComputeFov e){
        if(lens!=null && e.getCamera().getEntity()==lens && e.usedConfiguredFov())e.setFOV(zoom);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void hands(RenderHandEvent e){
        if(lens!=null)e.setCanceled(true);
    }
}
