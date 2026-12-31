package com.guoman.dimension.client.rig;

import net.minecraft.world.entity.Mob;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Project the current posed equipment into the same lens as the actors. No previous
 * frame is needed. The kick uses whichever toe leads, even when the legs exchange. */
final class FireContact {
    private FireContact(){}
    private static final float D=2*(float)Math.tan(ForestShots.FOV*.5);
    private static final float gate=896f/720f;
    private record Point(float x,float y){}
    private record Segment(Point a,Point b){}
    private static Point toe;
    private static Segment sword,axeA,axeB;
    static void clear(){toe=null;sword=axeA=axeB=null;}
    private static Point project(Vector3f p){
        float d=-p.z*D;
        return !p.isFinite()||d<.001f?null:new Point(.5f+p.x/(d*gate),.5f-p.y/d);
    }
    static void boots(RigPins.Pin[] pins,String name,Matrix4f pose){
        if(pins.length<8)return;
        for(int i=5;i<8;i+=2){
            var pin=pins[i];
            if(!pin.bone().equals(name))continue;
            var pt=project(pose.transformPosition(pin.x(),pin.y()-.39f*pin.h(),pin.z()-.42f*pin.d(),new Vector3f()));
            if(pt!=null&&(toe==null||pt.x>toe.x))toe=pt;
        }
    }
    static void steel(Mob mob,Matrix4f at,float length){
        var c=FireTheatre.current(mob);
        if(c==null||c.f()<75||c.f()>=95||!(length>0))return;
        Point org=project(at.transformPosition(0,0,0,new Vector3f()));
        Point end=project(at.transformPosition(0,length,0,new Vector3f()));
        if(org==null||end==null)return;
        var seg=new Segment(org,end);
        if(c.role()==FirePose.CAT)sword=seg;
        if(c.role()==FirePose.BULL){if(axeA==null)axeA=seg;else axeB=seg;}
    }
    private static Point cross(Segment blade,Segment axe){
        if(blade==null||axe==null)return null;
        float ax=blade.b.x-blade.a.x,ay=blade.b.y-blade.a.y;
        float bx=axe.b.x-axe.a.x,by=axe.b.y-axe.a.y;
        float dx=axe.a.x-blade.a.x,dy=axe.a.y-blade.a.y;
        float d=ax*by-ay*bx;
        if(Math.abs(d)<.00001f)return null;
        float t=(dx*by-dy*bx)/d,u=(dx*ay-dy*ax)/d;
        if(t<.04f||t>1||u<-.06f||u>1.09f)return null;
        return new Point(blade.a.x+t*ax,blade.a.y+t*ay);
    }
    static float x(){return toe==null?-1:toe.x;}
    static float y(){return toe==null?-1:toe.y;}
    static void send(net.minecraft.client.renderer.ShaderInstance shader){
        var a=cross(sword,axeA);var b=cross(sword,axeB);
        if(a==null||b!=null&&Math.abs(b.y-.45)<Math.abs(a.y-.45))a=b;
        shader.safeGetUniform("Contact").set(x(),y(),a==null?-1:a.x,a==null?-1:a.y);
    }
}
