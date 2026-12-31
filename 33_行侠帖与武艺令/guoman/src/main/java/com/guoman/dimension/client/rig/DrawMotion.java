package com.guoman.dimension.client.rig;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Owned by one entity, never by a shared renderer. Slot contents always stay authoritative. */
final class DrawMotion {
    private final float[] position={1,1},previousTick={-1,-1};
    private final Item[] equipped=new Item[2];
    private final boolean[] wasLeft=new boolean[2];
    static final float RAD=(float)Math.PI/180;
    static float ease(float x,float lo,float hi) {
        float u=Math.clamp((x-lo)/(hi-lo),0f,1f);
        return u*u*(3-2*u);
    }
    float progress(Mob e,ItemStack item,int hand,float time,boolean resting,boolean urgent,boolean wearable) {
        float target=resting?0:1;
        float preview=CastPreview.reachOf(e);
        if(!wearable)target=1;
        boolean mod=DrawHand.accepts(item);
        if(!mod || !e.isAlive() || CastPreview.posed(e) || preview>=0){
            equipped[hand]=item.getItem();
            previousTick[hand]=time;
            position[hand]=target;
            return mod && preview>=0 ? preview : target;
        }
        float dt=time-previousTick[hand];
        boolean stale=previousTick[hand]<0 || dt>14 || dt<0;
        previousTick[hand]=time;
        dt=Math.max(0,dt);
        if(stale || equipped[hand]!=item.getItem() || wasLeft[hand]!=e.isLeftHanded()){
            // On first sight use the true state. At rest a freshly picked up weapon
            // starts in the palm and is stowed, while an alert actor draws it.
            position[hand]=stale||urgent?target:1-target;
            equipped[hand]=item.getItem();
            wasLeft[hand]=e.isLeftHanded();
        }
        float rate=resting&&wearable?1f/8:urgent?1f/1.6f:1f/6;
        position[hand]+=Math.clamp(target-position[hand],-dt*rate,dt*rate);
        return position[hand];
    }
    private static Vector3f pivot(RigModel model,int i){
        float[] p=model.bones()[i].pivot;
        return new Vector3f(p[0],p[1],p[2]);
    }
    static int elbow(RigModel model,int hand,int upper){
        int joint=hand;
        while(joint>=0 && model.bones()[joint].parent!=upper)joint=model.bones()[joint].parent;
        return joint;
    }
    static void mirrorArms(RigModel model,RigPose pose,RigPins.Pin[] pins){
        Integer a=model.indexOf(pins[8].bone()),b=model.indexOf(pins[9].bone());
        Integer h0=model.indexOf(pins[0].bone()),h1=model.indexOf(pins[1].bone());
        if(a==null||b==null||h0==null||h1==null)return;
        mirror(pose.rot[a],pose.rot[b]);
        int l=elbow(model,h0,a),r=elbow(model,h1,b);
        if(l>=0 && r>=0 && l!=h0 && r!=h1)mirror(pose.rot[l],pose.rot[r]);
    }
    private static void mirror(float[] a,float[] b){
        for(int k=0;k<3;k++){
            float x=a[k],s=k==0?1:-1;
            a[k]=s*b[k];b[k]=s*x;
        }
    }
    private static void pose(RigPose pose,int i,Quaternionf q,float weight){
        float[] angles=pose.rot[i];
        if(weight<1f)q=new Quaternionf().rotationZYX(angles[2]*RAD,angles[1]*RAD,angles[0]*RAD).slerp(q,weight);
        Vector3f euler=q.normalize().getEulerAnglesZYX(new Vector3f()).div(RAD);
        if(euler.isFinite()){angles[0]=euler.x;angles[1]=euler.y;angles[2]=euler.z;}
    }
    /** Solve in the authored chest space. Shoulder handedness is measured, not inferred from a name. */
    static void aim(RigModel model,RigPose pose,RigPins.Pin[] pins,int hand,Vector3f goal,float weight){
        if(weight<=0)return;
        var pin=pins[hand];
        Integer shoulder=model.indexOf(pins[8+hand].bone()),end=model.indexOf(pin.bone());
        if(shoulder==null||end==null)return;
        int elbow=elbow(model,end,shoulder);
        if(elbow<0)return;
        Vector3f base=pivot(model,shoulder);
        Vector3f rest=new Vector3f(pin.x(),pin.y(),pin.z());
        Vector3f target=new Vector3f(goal).sub(base);
        if(target.lengthSquared()<.0001f)return;
        Vector3f arm=pivot(model,elbow).sub(base);
        Vector3f fore=new Vector3f(rest).sub(pivot(model,elbow));
        float a=arm.length(),b=fore.length();
        if(a<1f||b<1f){
            // The two single-piece sleeves have no elbow joint. Rotate the intact sleeve.
            pose(pose,shoulder,new Quaternionf().rotationTo(rest.sub(base),target),weight);
            return;
        }
        float d=Math.clamp(target.length(),Math.abs(a-b)+.002f,a+b-.002f);
        float projection=(a*a-b*b+d*d)/(2*d);
        float radius=(float)Math.sqrt(Math.max(0,a*a-projection*projection));
        Vector3f dir=target.normalize();
        float side=pin.x()>pins[3].x()?1:-1;
        Vector3f bend=new Vector3f(.84f*side,-.92f,.1f);
        bend.fma(-bend.dot(dir),dir);
        if(bend.lengthSquared()<.0001f)bend.set(0,0,1).cross(dir);
        Vector3f elbowDir=bend.normalize(radius).fma(projection,dir);
        Vector3f wristDir=dir.mul(d).sub(elbowDir);
        Quaternionf upper=new Quaternionf().rotationTo(arm,elbowDir);
        Quaternionf lower=new Quaternionf().rotationTo(fore,upper.transformInverse(wristDir));
        pose(pose,shoulder,upper,weight);
        pose(pose,elbow,lower,weight);
    }
}
