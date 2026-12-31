package com.guoman.dimension.client.fx;

import com.guoman.dimension.client.anim.UltimateKata;
import com.guoman.dimension.volumes.qixia.fx.InkPath;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.Minecraft;
import java.util.WeakHashMap;

/** A charge can reach the hold key but never cross it without a release packet. */
public final class FormMotion {
    public record Pose(InkPath form,float phase,boolean epic) {
        public Pose(InkPath form,float phase){this(form,phase,false);}
    }
    private record Clock(InkPath form,long stamp,int span,float from,boolean charge,boolean epic) {}
    private static final WeakHashMap<LivingEntity,Clock> clocks=new WeakHashMap<>();
    private FormMotion(){}
    static void reset(){clocks.clear();}
    static void cancel(int id){
        clocks.keySet().removeIf(e->e.getId()==id);
    }
    static void start(LivingEntity who, InkPath form,int span,boolean charge){
        start(who,form,span,charge,false);
    }
    static void start(LivingEntity who, InkPath form,int span,boolean charge,boolean epic){
        var prev=clocks.get(who);
        long time=who.level().getGameTime();
        boolean linked=!charge && prev!=null&&prev.charge&&prev.form==form&&time-prev.stamp<=prev.span+5;
        clocks.put(who,new Clock(form,time,Math.max(1,span),linked?.36f:.28f,charge,epic||linked&&prev.epic));
    }
    private static Clock active(LivingEntity e){
        var a=clocks.get(e);
        if(a==null)return null;
        long age=e.level().getGameTime()-a.stamp;
        if(!e.isAlive()||e.isRemoved()||e.level()!=Minecraft.getInstance().level||age<0||age>=a.span+(a.charge?4:0)){
            clocks.remove(e);return null;
        }
        return a;
    }
    private static float progress(LivingEntity e,float partial,Clock a){
        return Math.clamp((e.level().getGameTime()-a.stamp+partial)/a.span,0f,1f);
    }
    public static float chargeProgress(LivingEntity actor,float partial){
        Clock a=active(actor);
        return a!=null && a.epic && a.charge ? progress(actor,partial,a) : -1;
    }
    public static Pose sample(LivingEntity e,float partial){
        Clock a=active(e);
        if(a==null)return null;
        float t=progress(e,partial,a);
        if(a.epic){
            float phase=a.charge?UltimateKata.chargePhase(a.form,t):UltimateKata.HOLD+(1-UltimateKata.HOLD)*t;
            return new Pose(a.form,phase,true);
        }
        if(e instanceof net.minecraft.world.entity.Mob){
            // Sink into a readable held stance. Travel through contact on release, then settle.
            if(a.charge){
                float load=Math.min(1,t/.46f);
                float pose=.256f*load*(2-load)+.018f*(float)Math.sin(7*t)
                        +.14f*Math.clamp((t-.76f)/.24f,0,1);
                return new Pose(a.form,pose);
            }
            float contact=t<.115f?.41f+.083f*(t/.115f):.493f+.507f*(t-.115f)/.885f;
            return new Pose(a.form,contact);
        }
        return new Pose(a.form,a.charge?.36f*t:a.from+(1-a.from)*t);
    }
}
