package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.fx.InkPath;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.Minecraft;
import java.util.WeakHashMap;

/** The same normalized interval drives the model and the world-space flourish.
 * Charge only coils to .36; no release pose is inferred from a missed/cancelled packet. */
public final class FormMotion {
    public record Pose(InkPath form,float phase) {}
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
        boolean linked=prev!=null&&prev.charge&&prev.form==form&&time-prev.stamp<=prev.span+5;
        float carry=linked?(prev.epic?.44f:.36f):.28f;
        clocks.put(who,new Clock(form,time,Math.max(1,span),charge?0f:carry,charge,epic||linked&&prev.epic));
    }
    public static Pose sample(LivingEntity e,float partial){
        var a=clocks.get(e);
        if(a==null)return null;
        long age=e.level().getGameTime()-a.stamp;
        if(!e.isAlive()||e.isRemoved()||e.level()!=Minecraft.getInstance().level||age<0||age>=a.span+(a.charge?4:0)){
            clocks.remove(e);return null;
        }
        float t=Math.clamp((age+partial)/a.span,0f,1f);
        if(e instanceof net.minecraft.world.entity.Mob){
            // Sink into a readable held stance. Travel through contact on release, then settle.
            if(a.charge){
                float load=Math.min(1,t/(a.epic?.64f:.46f));
                float pose=(a.epic?.44f:.256f)*load*(2-load)
                        + (a.epic?.035f:.018f)*(float)Math.sin((a.epic?11:7)*t)
                        + (a.epic?.22f:.14f)*Math.clamp((t-(a.epic?.80f:.76f))/(a.epic?.20f:.24f),0,1);
                return new Pose(a.form,pose);
            }
            float contact=t<.115f?.41f+.083f*(t/.115f):.493f+.507f*(t-.115f)/.885f;
            return new Pose(a.form,contact);
        }
        return new Pose(a.form,a.charge?.36f*t:a.from+(1-a.from)*t);
    }
}
