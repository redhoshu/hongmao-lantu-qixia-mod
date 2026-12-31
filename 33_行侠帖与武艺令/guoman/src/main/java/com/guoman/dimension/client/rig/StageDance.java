package com.guoman.dimension.client.rig;

import net.minecraft.world.entity.Mob;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;

/** Pose offsets are in the authored joint axes, interpolated in the actor's local space. */
final class StageDance {
    enum Step {
        KNEEL(Mood.WEAK,-28,0,69,69,42,42,68,66,100,98,4,18),
        RUN_A(Mood.SURPRISE,-21,13,42,-30,24,39,-32,52,42,10,16,2),
        RUN_B(Mood.SURPRISE,-21,-13,-30,42,39,24,52,-32,10,42,16,2),
        CALL_OUT(Mood.CAST,6,-18,92,34,42,10,12,-10,13,7,27,2),
        // emotion, lean, twist, upper arms, elbows, hips, knees, spread, drop
        WATCH(Mood.ALERT,-3,12,15,23,13,9,8,-5,11,2,11,1),
        SET(Mood.FIGHT,-12,27,32,67,85,30,33,-12,45,8,22,5),
        SINK(Mood.GUARD,-24,14,-30,58,58,39,65,17,88,64,38,12),
        SOAR(Mood.FIGHT,-16,27,-41,78,18,5,61,-43,73,8,49,0),
        TURN(Mood.FIGHT,-7,-33,43,-30,21,10,67,16,78,69,72,0),
        PALM(Mood.FIGHT,-17,-43,103,28,3,86,-19,31,15,37,7,4),
        LEFT(Mood.FIGHT,-10,35,18,90,82,9,32,-14,41,14,9,4),
        GUARD(Mood.GUARD,4,16,79,61,60,56,16,-12,38,4,9,5),
        CLOUD(Mood.GUARD,16,-23,50,105,37,24,-21,58,8,88,37,6),
        KICK(Mood.FIGHT,20,7,12,72,52,22,117,6,5,44,54,1),
        HIT(Mood.HURT,30,-29,8,33,80,35,41,-5,29,31,49,3),
        FALL(Mood.WEAK,-34,14,19,25,13,23,64,17,98,88,19,16),
        ROLL(Mood.SURPRISE,-29,8,45,32,60,75,84,72,120,110,21,0),
        FIRE(Mood.CAST,-11,-25,65,56,51,33,47,18,55,51,33,6),
        LUNGE(Mood.CAST,-21,-5,109,93,3,16,25,-24,34,23,8,5),
        TAKE(Mood.ALERT,-3,4,118,17,20,61,18,6,21,45,13,2),
        SAVE(Mood.GUARD,-13,6,91,94,21,13,39,-10,59,10,16,4),
        DRIFT(Mood.WEAK,21,26,28,-12,8,17,36,16,57,35,24,1);
        final Mood face;
        final int[] angles;
        Step(Mood face,int... angles){this.face=face;this.angles=angles;}
    }
    record Action(Step a,Step b,float mix,float turn,float time){
        float at(int n){return a.angles[n]+(b.angles[n]-a.angles[n])*mix;}
        Mood face(){return (mix<.47f?a:b).face;}
    }
    private static final HashMap<String,RigPins.Pin[]> pins=new HashMap<>();
    private static void rotate(RigPose pose,Integer i,float x,float y,float z){
        if(i==null||i<0)return;
        var r=pose.rot[i];r[0]+=x;r[1]+=y;r[2]+=z;
    }
    static void adjust(Mob m,float p,PoseStack stack,RigModel model,RigPose pose,String rig){
        Action a=UmbrellaPlay.action(m);
        float brace=com.guoman.dimension.client.chord.GatherView.resistance(m,p);
        if(brace>0 && pins.computeIfAbsent(rig,RigPins::of).length>=10){
            // Plant the rear foot, lift both forearms and push against the descending pressure.
            pose.reset(model);
            float u=m.tickCount+p;
            a=brace<.99f?new Action(Step.SET,Step.GUARD,brace,0,u)
                    :new Action(Step.GUARD,Step.SAVE,.39f+.23f*(float)Math.sin(u*.31f),-8,u);
        }
        if(a==null && pins.computeIfAbsent(rig,RigPins::of).length>=10)a=CampGesture.action(m,rig,p);
        if(a==null){
            if(QinPerformance.active(m)) QinPerformance.perform(m,p,model,pose,rig);
            else LivingMotion.adjust(m,p,stack,model,pose);
            return;
        }
        var pin=pins.computeIfAbsent(rig,RigPins::of);
        float h=model.height(),sway=(float)Math.sin(a.time*.16f);
        stack.translate(0,h*(.48f-.01f*a.at(11)),0);
        stack.mulPose(Axis.XP.rotationDegrees(a.turn));
        stack.translate(0,-h*.48f,0);
        float lean=a.at(0)+sway*1.4f, twist=a.at(1);
        rotate(pose,model.indexOf(pin[3].bone()),lean,twist,0);
        rotate(pose,model.indexOf(pin[2].bone()),-lean*.66f,-twist*.78f,sway*2);
        for(int i=0;i<2;i++){
            int sign=pin[i].x()>0?1:-1;
            var upper=model.indexOf(pin[8+i].bone());
            var hand=model.indexOf(pin[i].bone());
            Integer lower=hand;
            for(int k=0;k<6 && lower!=null && lower>=0;k++){
                int next=model.bones()[lower].parent;
                if(next<0 || upper==null || next==upper)break;
                lower=next;
            }
            rotate(pose,upper,a.at(2+i),-sign*6,sign*(a.at(10)+sway*1.6f));
            if(lower!=null && !lower.equals(upper))rotate(pose,lower,a.at(4+i),0,0);
            rotate(pose,model.indexOf(pin[4+i*2].bone()),a.at(6+i),0,sign*10);
            rotate(pose,model.indexOf(pin[5+i*2].bone()),-a.at(8+i),0,0);
        }
        for(String name:new String[]{"cape","cape_root","tail","tail_01","ribbon_l","ribbon_r"})
            rotate(pose,model.indexOf(name),-9+sway*8-a.at(10)*.3f,twist*-.5f,0);
    }
}
