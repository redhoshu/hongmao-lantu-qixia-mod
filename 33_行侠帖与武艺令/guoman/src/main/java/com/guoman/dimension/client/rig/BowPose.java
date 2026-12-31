package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeSquadGoals.Archer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.InteractionHand;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.WeakHashMap;
import static com.guoman.dimension.client.rig.DrawMotion.*;

/** A shot is animated from the server's actual draw counter, never an inferred attack swing. */
public final class BowPose {
    private static final WeakHashMap<Mob,Float> PREVIEW=new WeakHashMap<>();
    public static void preview(Mob mob,float t){
        if(t<0 || !Float.isFinite(t))PREVIEW.remove(mob);
        else PREVIEW.put(mob,Math.min(t,1)* (Archer.DRAW+Archer.RECOVERY));
    }
    static BowPose sample(Mob e,float partial){
        if(!e.isAlive())return null;
        boolean main=Archer.bow(e.getMainHandItem());
        if(!(main && e.getOffhandItem().isEmpty() || Archer.bow(e.getOffhandItem()) && e.getMainHandItem().isEmpty()))return null;
        Float preview=PREVIEW.get(e);
        int data=e instanceof QixiaFoeEntity f?f.bowSample():0;
        if(preview==null && data==0)return null;
        float tick=preview!=null?preview:Archer.age(data)-1+Math.clamp(partial,0f,.999f);
        float yaw=preview!=null?0:Mth.wrapDegrees(Mth.rotLerp(partial,e.yBodyRotO,e.yBodyRot)-Archer.yaw(data));
        return new BowPose(tick,yaw,preview!=null?3:Archer.pitch(data),main);
    }

    final InteractionHand hand;
    private final float tick,weight,extension,recoil,heading,elevation;
    final float tension;
    BowPose(float tick,float yaw,float pitch,boolean main){
        this.tick=tick;
        hand=main?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
        float release=tick-Archer.DRAW;
        weight=ease(tick,0,5)*(1-ease(release,2,Archer.RECOVERY));
        extension=ease(tick,5,15);
        recoil=ease(release,0,1.6f)*(1-ease(release,1.6f,5));
        heading=Math.clamp(yaw,-75,75);
        elevation=Math.clamp(pitch,-55,55)*extension-12*(1-extension)+6*recoil;
        // Hold the string until the server has added the projectile. Snap it back before lowering.
        tension=Math.round(extension*(1-ease(release,0,1.65f))*48)/48f;
    }
    boolean gripReady(){return tick>=4.5f;}
    boolean nocked(){return gripReady() && tick<Archer.DRAW;}
    float nock(){return -.2340625f-.23f*tension;}

    private static void orient(RigModel model,RigPose pose,String name,float x,float y,float z,float weight){
        Integer i=model.indexOf(name);
        if(i==null)return;
        float[] r=pose.rot[i];
        r[0]+=weight*(x-r[0]);
        r[1]+=weight*(y-r[1]);
        r[2]+=weight*(z-r[2]);
    }
    void stand(RigModel model,RigPose pose,RigPins.Pin[] pins,int i){
        float side=pins[i].x()>=pins[3].x()?1:-1;
        float twist=(40+28*extension+4*recoil)*side;
        // Open the shoulders and counter-turn the head. Keep walking leg keys during approach.
        orient(model,pose,"root",0,0,0,weight);
        orient(model,pose,"hips",0,0,0,weight);
        orient(model,pose,pins[3].bone(),0,twist,0,weight);
        orient(model,pose,pins[2].bone(),elevation*.68f,-twist+heading,side*4,weight);
        for(int k=4;k<=6;k+=2){
            float sign=pins[k].x()>pins[3].x()?1:-1;
            orient(model,pose,pins[k].bone(),side*sign*13+6,-sign*9,sign*11,weight);
            orient(model,pose,pins[k+1].bone(),-12,0,-sign*5,weight);
        }
    }
    void aim(RigModel model,RigPose pose,RigPins.Pin[] pins,int i,float unit,float side,Quaternionf stable,
             Vector3f goal,Quaternionf held,float size){
        Quaternionf flight=new Quaternionf().rotationY((90+heading)*RAD).rotateZ(elevation*RAD);
        Vector3f palm=new Vector3f(-side*(.16f+.074f*extension),.19f+.08f*extension+.024f*recoil,
                -.39f-.10f*extension+.035f*recoil);
        // The aim point and the string use the identical model-to-chest transform.
        Vector3f nock=flight.transform(new Vector3f(-.2340625f-.23f*extension-.10f*recoil,.055f,-side*.055f))
                .mul(size).add(palm);
        stable.transform(palm);
        stable.transform(nock);
        goal.lerp(palm,weight);
        held.slerp(new Quaternionf(stable).mul(flight),weight);
        var body=pins[3];
        nock.div(unit).add(body.x(),body.y(),body.z());
        DrawMotion.aim(model,pose,pins,1-i,nock,weight);
    }
}
