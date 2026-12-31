package com.guoman.dimension.volumes.qixia.epic;

import com.guoman.dimension.volumes.qixia.combat.BladePath;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import static com.guoman.dimension.volumes.qixia.combat.BladePath.*;
import static java.lang.Math.*;

/** Local hip pivot. Invert the biped with bent knees at the crest, extend before contact.
 * Camera, weapon transforms and the server hurt box are not spun around the feet. */
final class BodyTurn {
    private BodyTurn(){}
    private static final float TAU=(float)(2*PI);
    private static void add(Pose pose,String name,float x,float y,float z){
        if(pose.hasTransform(name))pose.get(name).rotation().rotateXYZ(x,y,z);
    }
    static void player(LivingEntity who,Pose pose,float time){
        var active=com.guoman.dimension.client.ClientRise.active(who);
        if(active==null)return;
        var path=active.plan();var form=active.form();
        double t=time*20/max(1,path.ticks()-2);
        double dy=who.getY()-path.feet().y;
        float high=(float)min(1,path.height()/1.62);
        if(dy<.34&&t>.18&&t<.88)high=0;
        pose(pose,form.turn(),t,copySign(1,(float)form.side()),high,form.overturn()&&path.height()>1.48&&high>.3);
    }
    static void pose(Pose pose,Turn axis,double t,float side,float high,boolean invert){
        if(t<=0||t>=1.08||!pose.hasTransform("Root"))return;
        float sweep=(float)sin(PI*smooth(.045,1,t));
        float arc=(float)(smooth(.12,.37,t)*(1-smooth(.65,.92,t)));
        float coil=(float)(smooth(.08,.27,t)*(1-smooth(.26,.56,t)));
        float bank=(float)(sin(t*PI*2)*sweep);
        float twist=0,pitch=0,roll=-side*bank*.17f;
        if(invert){
            float angle=(float)smooth(.205,.85,t)*TAU;
            switch(axis){
                case PIKE,FRONT -> pitch=-angle;
                case BACK -> pitch=angle;
                case CART -> roll+=side*angle;
                case SIDE -> {roll+=side*angle;pitch-=.43f*arc;}
                case CORK -> {pitch=-angle;twist=side*(float)smooth(.16,.84,t)*TAU;}
                default -> {}
            }
        }
        if(axis==Turn.LOWER)pitch-=.32f*sweep;
        if(axis==Turn.LUNGE)pitch-=.22f*sweep;
        if(axis==Turn.BANK)roll-=side*.33f*sweep;
        if(axis==Turn.OPEN)twist+=side*.47f*bank;
        if(axis==Turn.PIKE)pitch+=.3f*coil;
        var spin=new Quaternionf().rotateYXZ(twist,pitch,roll);
        pose.get("Root").rotation().premul(spin).normalize();
        float leg=arc*high;
        for(String suffix:new String[]{"_R","_L"}){
            boolean lead=(side>0)==suffix.equals("_R");
            float hand=lead?side:-side;
            if(invert){
                float knee=axis==Turn.CART?(lead?1.27f:-.64f):lead?1.12f:.58f;
                add(pose,"Thigh"+suffix,knee*leg,.09f*hand*leg,hand*(axis==Turn.SIDE?.48f:.22f)*leg);
                add(pose,"Leg"+suffix,-(axis==Turn.CART?.32f:lead?1.29f:1.01f)*leg,0,0);
            }else{
                float stride=(float)(sin(PI*3*t)*sweep)*(.53f-.18f*high);
                add(pose,"Thigh"+suffix,hand*stride+(lead?.61f:-.21f)*leg,0,.15f*leg*hand);
                add(pose,"Leg"+suffix,-max(0,hand*stride)*1.13f-.51f*leg,0,0);
            }
        }
        if(invert){
            add(pose,"Torso",-.23f*arc,.12f*side*arc,0);
            add(pose,"Head",-.3f*arc,0,-side*.16f*arc);
        }
    }
}
