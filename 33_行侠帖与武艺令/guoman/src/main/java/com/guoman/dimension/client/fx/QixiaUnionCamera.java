package com.guoman.dimension.client.fx;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaUltimatePerformance;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.lwjgl.glfw.GLFW;

/** An opt-in local camera. Only a creative rehearsal can borrow the view from the player.
 * A real attack never detaches the player's eye or changes where they aim on the server. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class QixiaUnionCamera {
    private QixiaUnionCamera(){}
    private static final int TOTAL=QixiaUltimatePerformance.TOTAL;
    // ticks, unwrapped azimuth, distance, height, aim height, vertical FOV, bank.
    private static final double[][] TRACK={
        {0,  23, 8.5,3.0,1.26,48,0}, {17, 2,8.3,1.95,1.46,49,-1.0},
        {28,-20, 9.4,2.9,2.34,52,-3.1},{42,-42,9.8,4.95,3.46,52,.8},
        {53,-70, 9.3,7.2,3.61,54,1.9},{63,-97,6.5,8.7,4.23,51,2.1},
        {72,-143,5.6,6.6,5.05,50,1.3},{92,-211,6.1,4.5,5.64,54,-1.6},
        {101,-234,7.4,3.1,5.27,55,-1.9},{110,-245,9.6,2.7,2.86,53,0},
        {113,-247,10,3.52,2.33,65,1.6},{118,-249,10.9,4.1,2.09,63,-.6},
        {124,-250,11.9,4.75,1.64,59,0}
    };
    private static ClientLevel level;
    private static int casterId=-1;
    private static long start;
    private static Vec3 anchor=Vec3.ZERO;
    private static Entity lens;
    private static CameraType previous;
    private static float field,roll;
    private static double bearing,reach;
    private static boolean demo;

    private static int castSize=7;
    public static void start(int caster,Vec3 target,boolean rehearsal,int size){
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.player.getId()!=caster||mc.getCameraEntity()!=mc.player)return;
        stop(-1);
        castSize=size;level=mc.level;casterId=caster;start=level.getGameTime();anchor=target;demo=rehearsal;
        if(!rehearsal)return;
        if(mc.screen!=null||!mc.player.isCreative()){stop(-1);return;}
        bearing=mc.player.getYRot();
        // Prefer the open side of a forest courtyard. No chunks are requested for this test.
        double best=-1,offset=0;
        for(int d:new int[]{0,90,-90,180,45,-45,135,-135}){
            double score=0;
            for(int index:new int[]{0,1,3,5,7,9,11}){
                var row=TRACK[index];
                var dir=trackDirection(bearing+d+row[1],row[2],row[3]-row[4]);
                score+=available(anchor.add(0,row[4],0),dir);
            }
            if(score>best){best=score;offset=d;}
        }
        bearing+=offset;
        lens=EntityType.MARKER.create(level);
        if(lens==null){stop(-1);return;}
        previous=mc.options.getCameraType();
        reach=TRACK[0][2];
        position(0);
        if(lens!=null){
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.setCameraEntity(lens);
        }
    }
    public static void stop(int caster){
        if(caster>=0&&casterId!=caster)return;
        var mc=Minecraft.getInstance();
        if(lens!=null&&mc.getCameraEntity()==lens){
            if(mc.player!=null)mc.setCameraEntity(mc.player);
            if(previous!=null&&mc.options.getCameraType()==CameraType.FIRST_PERSON)mc.options.setCameraType(previous);
        }
        previous=null;lens=null;level=null;casterId=-1;demo=false;anchor=Vec3.ZERO;
    }
    public static boolean active(){return level!=null&&casterId>=0;}
    public static boolean tracking(){return lens!=null&&Minecraft.getInstance().getCameraEntity()==lens;}
    private static boolean valid(Minecraft mc){
        return level!=null&&mc.level==level&&mc.player!=null&&mc.player.getId()==casterId&&mc.player.isAlive()&&
            mc.player.distanceToSqr(anchor)<24*24&&(!demo||mc.player.isCreative()&&mc.screen==null&&
            mc.getCameraEntity()==lens&&mc.options.getCameraType()==CameraType.FIRST_PERSON);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(!active())return;
        if(!valid(Minecraft.getInstance())||level.getGameTime()-start>=TOTAL||level.getGameTime()<start)stop(-1);
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){stop(-1);}
    @SubscribeEvent public static void key(InputEvent.Key e){
        if(tracking()&&e.getAction()==GLFW.GLFW_PRESS&&e.getKey()==GLFW.GLFW_KEY_BACKSPACE)stop(-1);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void hands(RenderHandEvent e){if(tracking())e.setCanceled(true);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Pre e){
        if(lens==null)return;
        var mc=Minecraft.getInstance();
        if(!valid(mc)){stop(-1);return;}
        position(time(mc.getTimer().getGameTimeDeltaPartialTick(false)));
    }
    private static float time(float part){return Mth.clamp((float)(level.getGameTime()-start)+part,0,TOTAL);}
    private static double sample(int field,double t){
        for(int i=1;i<TRACK.length;i++)if(t<=TRACK[i][0]){
            var a=TRACK[i-1];var b=TRACK[i];
            double u=(t-a[0])/(b[0]-a[0]);
            u=Mth.lerp(.55,u,u*u*(3-2*u));
            return Mth.lerp(u,a[field],b[field]);
        }
        return TRACK[TRACK.length-1][field];
    }
    private static Vec3 trackDirection(double degrees,double radius,double height){
        double theta=Math.toRadians(degrees);
        return new Vec3(-Math.sin(theta)*radius,height,Math.cos(theta)*radius);
    }
    private static double available(Vec3 target,Vec3 direction){
        var eye=target.add(direction);
        var hit=level.clip(new ClipContext(target,eye,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,Minecraft.getInstance().player));
        return hit.getType()==HitResult.Type.MISS?direction.length():Math.max(0,target.distanceTo(hit.getLocation())-.46);
    }
    private static void position(float t){
        double aim=sample(4,t),az=bearing+sample(1,t);
        double y=sample(3,t),r=sample(2,t),optical=sample(5,t);
        if(castSize<7){
            double lock=Math.min(1,Math.max(0,(t-38)/21))*Math.min(1,Math.max(0,(115-t)/12));
            double plateau=Math.min(1,Math.max(0,(t-53)/10))*Math.min(1,Math.max(0,(105-t)/11));
            double focus=com.guoman.dimension.client.rig.UnionTroupe.axis(castSize,t);
            double k=castSize==2?.653:castSize==3?.746:castSize==4?.856:castSize==5?.99:.876;
            double lead=castSize==4?-1.076:castSize==5?-.143:-.124;
            aim+=(focus+lead-aim)*lock;
            r*=1+plateau*(k-1);
            y+=lock*(focus-5.31);
            if(castSize==2){
                // Track the opposed swords broadside while they cross and turn upside down.
                double theta=t<55?343:t<62?343+(t-55)*15/7:t<75?358+(t-62)*21/13:
                    t<87?379+(t-75)*140/12:t<99?519+(t-87)*162/12:681+(t-99)*27/12;
                double target=theta-360;
                // Take one continuous 180-degree equivalent view; do not flip on wrap.
                az=bearing+sample(1,t)+Math.min(1,Math.max(0,(t-36)/26))*(target-180-sample(1,t));
                optical-=plateau*4.51;
            }else if(castSize==4)y+=2.26*plateau;
            else if(castSize==5)y+=1.486*plateau;
        }
        Vec3 center=anchor.add(0,aim,0);
        var direction=trackDirection(az,r,y-aim);
        double edge=available(center,direction);
        if(edge<2.4){stop(-1);return;}
        // Inward movement is immediate to keep the near plane outside walls.
        reach=Math.min(edge,reach+.29);
        Vec3 eye=center.add(direction.normalize().scale(reach));
        float pitch=(float)Math.toDegrees(Math.atan2(direction.y,direction.horizontalDistance()));
        field=(float)Math.min(87,Math.toDegrees(2*Math.atan(Math.tan(Math.toRadians(optical*.5))*direction.length()/reach)));
        roll=(float)sample(6,t);
        lens.setPos(eye.x,eye.y-lens.getEyeHeight(),eye.z);
        lens.xOld=lens.xo=lens.getX();lens.yOld=lens.yo=lens.getY();lens.zOld=lens.zo=lens.getZ();
        lens.yRotO=(float)az+180;lens.xRotO=pitch;
        lens.setYRot(lens.yRotO);lens.setXRot(pitch);
    }
    @SubscribeEvent public static void angles(ViewportEvent.ComputeCameraAngles event){
        if(!active()||!valid(Minecraft.getInstance()))return;
        if(tracking()){event.setRoll(event.getRoll()+roll);return;}
        float t=time((float)event.getPartialTick());
        event.setRoll(event.getRoll()+(float)sample(6,t)*.56f);
    }
    @SubscribeEvent public static void zoom(ViewportEvent.ComputeFov e){
        if(!active()||!valid(Minecraft.getInstance())||!e.usedConfiguredFov())return;
        if(tracking()){e.setFOV(field);return;}
        float t=time((float)e.getPartialTick());
        double gain=Math.min(Math.min(t/16,(TOTAL-t)/11),1);
        e.setFOV(e.getFOV()*(1+gain*(sample(5,t)-53)*.009));
    }
}
