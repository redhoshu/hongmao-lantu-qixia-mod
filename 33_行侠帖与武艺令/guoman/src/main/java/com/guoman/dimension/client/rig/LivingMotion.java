package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.DramaHud;
import com.guoman.dimension.client.fx.BladeLight;
import com.guoman.dimension.client.fx.FormMotion;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;

import java.util.WeakHashMap;

/** Secondary movement in model units. Never changes world motion, facing or combat timing. */
final class LivingMotion {
    private LivingMotion() {}
    private static final WeakHashMap<Mob, Track> tracks = new WeakHashMap<>();
    private static final float RAD = (float)(Math.PI / 180);
    private static final float[] LAND = {.48f,1f,.80f,.39f,.12f,0};
    private static final float[] STOP = {.62f,1f,.80f,.36f,.10f,0};
    private static final String[] TAIL = {"tail_01","tail_02","tail_03","tail_04","tail_05",
            "tail_06","tail_07","tail_08","tail_09"};

    private record Frame(float speed,float air,float rise,float land,float brake,float turn,float lag) {
        static final Frame ZERO = new Frame(0,0,0,0,0,0,0);
    }

    /** Store no entity reference in the value. All render passes in the same tick see one sample. */
    private static final class Track {
        int tick;
        double x,y,z;
        float yaw,peakFall,impact,braking;
        int landAt=-100,stopAt=-100;
        Frame from=Frame.ZERO, to=Frame.ZERO;
        Track(Mob e) { anchor(e); }

        void anchor(Mob e) {
            x=e.getX(); y=e.getY(); z=e.getZ();
            yaw=e.yBodyRot;
            tick=e.tickCount;
        }

        void observe(Mob e) {
            int elapsed=e.tickCount-tick;
            if (elapsed==0) return;
            double dx=e.getX()-x, dz=e.getZ()-z;
            float dy=(float)(e.getY()-y);
            float degrees=Mth.wrapDegrees(e.yBodyRot-yaw);
            anchor(e);
            // Ignore re-entry after culling, large teleports and a timeline reset.
            if (elapsed<1 || elapsed>3 || dx*dx+dz*dz>2.25*elapsed*elapsed || Math.abs(dy)>1.6f*elapsed) {
                from=to=Frame.ZERO;
                peakFall=braking=impact=0;
                return;
            }
            from=to;
            dy/=elapsed;
            float speed=Math.min(1f,(float)Math.hypot(dx,dz)/(.285f*elapsed));
            float turn=Math.clamp(-degrees/(24*elapsed),-1f,1f);
            // Remote mobs interpolate on the client. Require vertical travel to begin a jump.
            boolean air=!e.onGround() && (Math.abs(dy)>.025f || from.air>.01f);
            if (air) {
                peakFall=Math.max(peakFall,-dy);
                impact=0;
            } else if (from.air>.01f) {
                impact=Math.clamp((Math.max(peakFall,-dy)-.05f)/.34f,0f,1f);
                landAt=tick;
                peakFall=0;
            }
            if (!air && from.speed>.42f && speed<from.speed*.40f && tick-stopAt>6) {
                stopAt=tick;
                braking=(from.speed-speed)*(1-impact*.7f);
            }
            float up=air ? Math.clamp(dy/.29f,-1f,1f) : 0;
            to=new Frame(Mth.lerp(.46f,from.speed,speed),air?Math.min(1f,from.air+.5f*elapsed):0,
                    Mth.lerp(.65f,from.rise,up),impact*pulse(LAND,tick-landAt),
                    air?0:braking*pulse(STOP,tick-stopAt),Mth.lerp(.45f,from.turn,turn),
                    Mth.lerp(.32f,from.lag,from.turn));
        }

        private static float pulse(float[] curve,int age) {
            return age>=0 && age<curve.length ? curve[age] : 0;
        }
    }

    static void adjust(Mob entity,float partialTick,PoseStack poseStack,RigModel model,RigPose pose) {
        // Books, character sheets, render probes and scenes control their own poses.
        if (CastPreview.posed(entity) || CastPreview.formOf(entity)!=null || CastPreview.reachOf(entity)>=0
                || entity.level().getEntity(entity.getId())!=entity) return;
        if (!entity.isAlive() || entity.isPassenger() || entity.isSleeping() || entity.isInWaterOrBubble()
                || entity.isInLava() || entity.isNoGravity() || entity.isNoAi()
                || entity instanceof TamableAnimal pet && pet.isInSittingPose()) {
            tracks.remove(entity);
            return;
        }
        Track track=tracks.computeIfAbsent(entity,Track::new);
        track.observe(entity);
        float t=Math.clamp(partialTick,0f,1f);
        Frame a=track.from, b=track.to;
        float run=Mth.lerp(t,a.speed,b.speed), air=Mth.lerp(t,a.air,b.air);
        float lift=Mth.lerp(t,a.rise,b.rise)*air;
        float land=Mth.lerp(t,a.land,b.land), brake=Mth.lerp(t,a.brake,b.brake);
        float turn=Mth.lerp(t,a.turn,b.turn), lag=Mth.lerp(t,a.lag,b.lag);
        float time=entity.tickCount+t+Math.floorMod(entity.getId()*7,29);
        float wave=Mth.sin(time*.18f);
        float snap=turn-lag;
        // Keep the grip, bow sight, execution and sword-form footwork entirely authored.
        boolean busy=entity.hurtTime>0 || entity.swinging || entity.isUsingItem() || entity.isBlocking()
                || entity instanceof QixiaFoeEntity foe && foe.bowSample()!=0
                || BladeLight.latest(entity)<10 || DramaHud.motion(entity)!=null
                || FormMotion.sample(entity,t)!=null;
        float room=busy?.18f:1;
        float drag=room*(run*12+air*7+lift*6-land*4);
        float sway=room*(lag*13+snap*5+wave*(1.4f+run*2.7f));
        // Ribbons and loose hems trail the body. Chain tips travel later than their roots.
        float flutter=room*Mth.sin(time*.32f-.6f)*(.9f+run*2.2f);
        rotate(model,pose,"cape",-drag*.84f,-sway*.52f,sway*.33f);
        rotate(model,pose,"coat_back",-drag*.52f,-sway*.49f,0);
        rotate(model,pose,"skirt_flap",drag*.32f,-sway*.29f,0);
        rotate(model,pose,"sash_end",-drag*.49f,-sway*.7f,flutter);
        rotate(model,pose,"ribbon_long",-drag*.77f,-sway,flutter);
        rotate(model,pose,"ribbon_end",flutter-drag*.32f,-sway*.54f,-flutter);
        rotate(model,pose,"ribbon_short",-drag*.43f,-sway*.52f,flutter);
        rotate(model,pose,"ribbon_l",-drag*.55f,-sway*.62f,flutter);
        rotate(model,pose,"ribbon_r",-drag*.62f,-sway*.66f,-flutter);
        rotate(model,pose,"tail",drag*.32f,-sway,0);
        rotate(model,pose,"tail_base",drag*.25f,-sway*.53f,0);
        rotate(model,pose,"tail_mid",flutter,-sway*.44f,0);
        rotate(model,pose,"tail_tip",flutter,-sway*.38f,0);
        rotate(model,pose,"Shali_tail_base",drag*.45f,-sway*.58f,0);
        rotate(model,pose,"Shali_tail_brush",flutter,-sway*.54f,0);
        rotate(model,pose,"Shali_tail_tip",flutter,-sway*.31f,0);
        if (busy) return;

        // These three rigs have different locomotion and no humanoid hip pair.
        if (model.indexOf("tail_01")!=null) {
            rotate(model,pose,"neck_base",7*land-5*air,7*turn,4*brake);
            rotate(model,pose,"neck_high",-4*land,5*snap,-4*turn);
            for (int i=0;i<TAIL.length;i++)
                rotate(model,pose,TAIL[i],0,run*Mth.sin(time*.30f-i*.63f)*2.1f-lag*1.6f,0);
            return;
        }
        if (model.indexOf("spider")!=null) {
            rotate(model,pose,"abdomen",12*land-7*air,-7*lag,2*turn);
            rotate(model,pose,"fore_r",14*air,-6*turn,9*air-5*land);
            rotate(model,pose,"fore_l",14*air,-6*turn,-9*air+5*land);
            rotate(model,pose,"hind_r",-12*air,0,5*air);
            rotate(model,pose,"hind_l",-12*air,0,-5*air);
            return;
        }
        if (model.indexOf("forehoof_r")!=null) {
            rotate(model,pose,"UpBody",-8*lift+4*land,5*turn,3*turn);
            rotate(model,pose,"RightArm",21*air+6*lift,0,0);
            rotate(model,pose,"LeftArm",17*air+8*lift,0,0);
            rotate(model,pose,"RightForeArm",-38*air,0,0);
            rotate(model,pose,"LeftForeArm",-31*air,0,0);
            rotate(model,pose,"RightLeg",-15*lift+9*land,0,0);
            rotate(model,pose,"LeftLeg",-11*lift+9*land,0,0);
            return;
        }

        float side=(entity.getId()&1)==0?1:-1;
        float brace=Math.min(1f,land+.47f*brake);
        float pitch=11*brace+4*run*air-5*lift;
        float twist=11*turn+side*(9*brake+6*air);
        float bank=(3+3*run)*turn+side*2*brake;
        if (Math.abs(pitch)+Math.abs(twist)+Math.abs(bank)+air+brace<.01f) return;
        String trunk=first(model,"chest","torso","trunk","Shali_chest","Tiaotiao_chest","UpBody","body");
        String head=first(model,"head","Head","Shali_head","Tiaotiao_head");
        rotate(model,pose,trunk,pitch,twist,bank);
        rotate(model,pose,head,-.67f*pitch,-.64f*twist,-.58f*bank);
        // Stagger the knees on ascent, then extend a foot on descent. The drop is
        // computed from the two link lengths on the actual rig, not a fixed offset.
        String right=first(model,"shin_r","Shali_shin_r","Tiaotiao_shin_r","RightLowerLeg");
        String left=first(model,"shin_l","Shali_shin_l","Tiaotiao_shin_l","LeftLowerLeg");
        if (right==null || left==null) {
            rotate(model,pose,"leg_r",9*brace+side*15*air,0,0);
            rotate(model,pose,"leg_l",9*brace-side*15*air,0,0);
            return;
        }
        float r=bend(model,pose,right,side,air,lift,brace);
        float l=bend(model,pose,left,-side,air,lift,brace);
        float drop=Math.min(Math.min(r,l),model.height()*.045f)*(1-air);
        if (drop>0) poseStack.translate(0,-drop,0);
    }

    private static float bend(RigModel model,RigPose pose,String name,float side,float air,float lift,float brace) {
        int lower=model.indexOf(name);
        int upper=model.bones()[lower].parent;
        if (upper<0) return 0;
        float thighLen=Math.max(0,model.bones()[upper].pivot[1]-model.bones()[lower].pivot[1]);
        float shinLen=Math.max(0,model.bones()[lower].pivot[1]-model.foot());
        float knee=side>0?38*air+13*lift:7*air-8*lift;
        float lowerAngle=side>0?-39*air-14*lift:-30*air-7*lift;
        float weight=Math.min(1,air+brace*.8f);
        float hip=knee+27*brace;
        float ankle=lowerAngle-27*brace-17*brace*Math.min(1,thighLen/Math.max(1,shinLen));
        pose.rot[upper][0]=pose.rot[upper][0]*(1-weight)+hip;
        pose.rot[lower][0]=pose.rot[lower][0]*(1-weight)+ankle;
        return thighLen*(1-Mth.cos(hip*RAD))+shinLen*(1-Mth.cos((hip+ankle)*RAD));
    }

    private static String first(RigModel model,String... names) {
        for(String name:names) if(model.indexOf(name)!=null) return name;
        return null;
    }
    private static void rotate(RigModel model,RigPose pose,String name,float pitch,float yaw,float roll) {
        if(name==null) return;
        Integer i=model.indexOf(name);
        if(i==null) return;
        pose.rot[i][0]+=pitch;
        pose.rot[i][1]+=yaw;
        pose.rot[i][2]+=roll;
    }
}
