package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.fx.MartialLibrary;
import com.guoman.dimension.volumes.qixia.epic.ArtScore;
import com.guoman.dimension.volumes.qixia.epic.SwordSchools;
import com.guoman.dimension.volumes.qixia.epic.EpicNpcPatches;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import static com.guoman.dimension.client.rig.DrawMotion.RAD;
import static com.guoman.dimension.volumes.qixia.epic.ArtScore.ramp;
import static java.lang.Math.*;

/** Retarget a recorded gesture onto measured joints. Physical contact blends through the
 * same EF wrist pose used by the server, even when the photograph cuts before impact. */
record ArtPose(ArtScore.Sample key,float tick,boolean stage) {
    static ArtPose sample(Mob e,float partial){
        var reel=SevenStage.current(e);
        if(reel!=null)return reel;
        if(!(e instanceof QixiaHeroEntity)||!e.isAlive()||e.isSleeping()||CastPreview.posed(e)||QinPerformance.active(e)
                ||UmbrellaPlay.action(e)!=null)return null;
        var patch=EpicFightCapabilities.getEntityPatch(e,EpicNpcPatches.Patch.class);
        if(patch==null || patch.getAnimator()==null)return null;
        var player=patch.getAnimator().getPlayerFor(null);
        if(player==null || !(player.getRealAnimation().get() instanceof AttackAnimation attack))return null;
        var track=ArtScore.match(SwordSchools.find(attack.getRegistryName()));
        if(track==null)return null;
        float t=20*Mth.lerp(partial,player.getPrevElapsedTime(),player.getElapsedTime());
        if(t<0 || t>=track.ticks())return null;
        return new ArtPose(track.sample(track.frame(t)),t,false);
    }
    boolean hide(boolean off){
        String id=key.track().key();
        if(id.equals("piper") || id.equals("rain")&&key.f()>=537&&key.f()<804)return true;
        if(id.equals("wind")&&(stage||tick<key.track().load()-3))return true;
        return off&&stage&& !id.equals("guard");
    }
    Mood face(){
        return switch(key.expression()){
            case "B" -> Mood.BLINK;
            case "A" -> Mood.ALERT;
            case "C" -> Mood.CAST;
            case "G" -> Mood.GUARD;
            case "T" -> Mood.TALK;
            default -> Mood.FIGHT;
        };
    }
    private static void joint(RigModel m,RigPose p,String bone,float x,float y,float z){
        Integer i=m.indexOf(bone);
        if(i==null)return;
        float[] a=p.rot[i];a[0]=x;a[1]=y;a[2]=z;
    }
    private float amount(){
        if(stage)return 1;
        var a=key.track();
        float intro=ramp(tick,0,2.6f),recover=1-ramp(tick,a.ticks()-7,a.ticks()-1);
        // Aerial cuts end on impact in play. Never jump back to an airborne silhouette
        // after contact. Palm techniques and the upright purple stance have a visible follow-through.
        if(a.key().equals("rain"))return intro*recover;
        float release=ramp(tick,a.load()-3.3f,a.load()+.35f);
        if(a.key().equals("purple")||a.key().equals("purple_dive")||a.key().equals("changhong"))
            release*=1-ramp(tick,a.load()+a.active()-.4f,a.load()+a.active()+4.1f);
        if(a.key().equals("thunder"))return intro*(1-ramp(tick,a.load()-3.35f,a.load()+.16f));
        if(a.key().equals("wind")||a.key().equals("lightning"))return intro*(1-ramp(tick,a.load()-4.1f,a.load()+.27f));
        return intro*recover*(1-release);
    }
    /** The moving origin is midway up the body, so a somersault keeps feet clear of the ground. */
    void place(PoseStack ps,float height,float realSpin,boolean mirrored){
        float side=mirrored?-1:1,weight=amount();
        var q=new Quaternionf().rotationZ(key.component(2)*RAD*side)
                .rotateX(key.component(1)*RAD).rotateY(key.component(0)*RAD*side);
        ps.translate(0,height*.51f,0);
        ps.mulPose(new Quaternionf().rotationY(realSpin*RAD).slerp(q,weight));
        ps.translate(0,-height*.51f,0);
    }
    private float gesture(boolean main,String which){
        return ((main?key.a().a():key.a().b()).equals(which)?1-key.weight():0)
              +((main?key.b().a():key.b().b()).equals(which)?key.weight():0);
    }
    // A lifted shoulder takes the sleeve around the outside of the head. Keep the wrist on
    // the forearm, and keep the weapon socket on the wrist, including asymmetric rigs.
    private static void raise(RigPose p,int id,float dx,float dy,float dz,float stretch){
        var r=p.rot[id];
        Vector3f a=new Vector3f(dx,dy,dz);
        new Quaternionf().rotationZYX(r[2]*RAD,r[1]*RAD,r[0]*RAD).transformInverse(a);
        p.scl[id][1]=stretch;
        p.pos[id][0]=a.x;p.pos[id][1]=a.y/stretch;p.pos[id][2]=a.z;
    }
    float air(Mob e){
        if(stage)return max(0,key.height()*key.track().peak());
        if(e.onGround())return 0;
        var column=e.getBoundingBox().deflate(.06,0,.06).expandTowards(0,-3,0);
        double room=3;
        for(var shape:e.level().getBlockCollisions(e,column))
            if(!shape.isEmpty())room=min(room,e.getY()-shape.max(net.minecraft.core.Direction.Axis.Y));
        return (float)max(0,room);
    }
    // The photographed leading edge cuts down across the frame, then turns over the head.
    // Solve in the caster's yaw frame so the arm and the tilted torso don't add a second turn.
    void orient(Mob actor,PoseStack ps,org.joml.Matrix4f feetInverse){
        float f=ArtScore.cel(key.f()),w=amount();
        if(w<=0)return;
        Vector3f axis;
        if(key.track().key().equals("changhong")&&f>=278&&f<300){
            // Foreshorten the plunging blade, keeping its bright edge to the free side of the muzzle.
            axis=new Vector3f(-.42f,-.81f,.57f);
            w*=ramp(f,278,287)*(1-ramp(f,297,300));
        }else if(key.track().key().equals("ice")&&f>=401){
            float a=(-200+198*ramp(f,405,417)+176*ramp(f,417,428)+4*ramp(f,428,440))*RAD;
            axis=new Vector3f((float)cos(a),(float)sin(a),.16f+.29f*(float)sin(PI*ramp(f,411,427)));
            w*=ramp(f,401,406);
        }else if(key.track().key().equals("purple")&&f>=822&&f<839){
            // Keep the point below the tilted body on the first overhead cut.
            axis=new Vector3f(.01f,-.91f,.52f);w*=ramp(f,822,825)*(1-ramp(f,831,839));
        }else if(key.track().key().equals("purple")&&f>=834&&f<881){
            // Left-handed: an outward sweep, a brief low guard and a rising half-circle.
            float a=(54-26*ramp(f,839,845)-35*ramp(f,845,849)
                    -93*ramp(f,855,859)+94*ramp(f,859,861)+39*ramp(f,861,862)
                    +32*ramp(f,864,867)+24*ramp(f,867,868)+47*ramp(f,870,874))*RAD;
            float foreshorten=.49f+1.06f*ramp(f,856,862)*(1-ramp(f,876,881));
            axis=new Vector3f(-(float)cos(a),(float)sin(a),foreshorten);
            w*=ramp(f,834,839)*(1-ramp(f,875,881));
        }else if(key.track().key().equals("purple")&&f>=938){
            axis=new Vector3f(.017f,1,.07f);w*=ramp(f,938,945);
        }else if(key.track().key().equals("purple_dive")&&f<1006){
            axis=new Vector3f(-1,.08f,.15f);w*=1-ramp(f,994,1006);
        }else if(key.track().key().equals("lightning")&&f>=1231){
            float a=154*ramp(f,1243,1247)-72;
            axis=new Vector3f(.034f,(float)sin(a*RAD),(float)cos(a*RAD));
            w*=ramp(f,1231,1237);
        }else if(key.track().key().equals("changhong")&&f>=99&&f<121){
            axis=new Vector3f(-.89f,.45f,-.11f);w*=ramp(f,99,104)*(1-ramp(f,110,121));
        }else if(key.track().key().equals("changhong")&&f>199&&f<242){
            axis=new Vector3f(-.035f,1,.09f);w*=ramp(f,199,204)*(1-ramp(f,232,242));
        }else return;
        if(actor.getMainArm()==HumanoidArm.LEFT)axis.x=-axis.x;
        axis.rotateY(-actor.yBodyRot*RAD);
        new org.joml.Matrix4f(feetInverse).mul(ps.last().pose()).invert().transformDirection(axis).normalize();
        if(axis.isFinite()&&w>.001f)ps.mulPose(new Quaternionf().slerp(new Quaternionf().rotationTo(0,1,0,axis.x,axis.y,axis.z),w));
    }
    void apply(Mob e,RigModel model,RigPose pose,RigPins.Pin[] pins,WeaponFrame[] frames,
               boolean[] weapons,float[] take,Footwork legs,RigPose work){
        if(pins.length<10)return;
        var t=key.track();boolean mirrored=e.getMainArm()==HumanoidArm.LEFT;
        float side=mirrored?-1:1,lean=key.component(3);
        float w=amount();
        work.reset(model);
        float counter=(float)sin(key.component(0)*RAD);
        float twist=-13*side*counter, tilt=key.component(2)%360;
        joint(model,work,pins[3].bone(),-lean,twist,2*counter);
        joint(model,work,pins[2].bone(),lean*.6f+max(-18,min(18,-key.component(1)%360*.12f)),
              side*counter*17,-5*(float)sin(tilt*RAD));
        if(face()==Mood.TALK)joint(model,work,"jaw",6+2*(float)sin(key.f()*.89),0,0);
        for(int i=0;i<2;i++){
            boolean left=pins[i].x()<pins[3].x(),main=left==mirrored;
            float sign=left?-1:1;
            Integer arm=model.indexOf(pins[8+i].bone());
            if(arm!=null){
                Vector3f org=new Vector3f(model.bones()[arm].pivot);
                float len=org.distance(pins[i].x(),pins[i].y(),pins[i].z());
                var dir=new Vector3f(sign*key.hand(main,0),key.hand(main,1),-key.hand(main,2)).mul(.01f);
                boolean paired=key.a().a().equals("CAP") || key.a().a().equals("JOIN");
                boolean pairedNext=key.b().a().equals("CAP")||key.b().a().equals("JOIN");
                float together=(paired?1-key.weight():0)+(pairedNext?key.weight():0);
                if(together>0 && len>.001f){
                    dir.x=Mth.lerp(together,dir.x,(pins[3].x()-org.x)/len+sign*.075f);
                    if(!main)dir.y-=.105f*together;
                }
                float tall=gesture(main,"TALL"),cap=t.key().equals("purple")?0:gesture(main,"CAP");
                float raise=cap+tall;
                float stretch=1+.41f*cap+.13f*tall;
                if(cap>.0001f){
                    float dx=(pins[3].x()-org.x)/max(.001f,len*stretch)+sign*.053f;
                    dir.lerp(new Vector3f(dx,main?.89f:.826f,-.239f),cap);
                }
                if(tall>.0001f)dir.lerp(new Vector3f(sign*.39f,.88f,-.248f),tall);
                if(dir.lengthSquared()>.99f)dir.normalize(.995f);
                DrawMotion.aim(model,work,pins,i,org.fma(len,dir),1);
                if(raise>.001f){
                    float h=model.height();
                    raise(work,arm,sign*h*.012f*tall,h*(cap*.076f+tall*.042f),-h*(.094f*cap+.043f*tall),stretch);
                }
                if(weapons[i]){
                    float yaw=key.hand(main,3),elev=key.hand(main,4),wrist=key.hand(main,5);
                    var blade=new Quaternionf().rotationY(-yaw*sign*RAD)
                            .rotateX((elev-90)*RAD).rotateY(wrist*sign*RAD);
                    take[i]=1;
                    frames[i].authored(blade,w);
                }
            }
            int j=4+i*2;
            float legSign=pins[j].x()>pins[3].x()?1:-1;
            boolean lead=(legSign>0)!=mirrored;
            float thigh=key.component(lead?4:5);
            float knee=-min(123f,abs(thigh)*.95f+max(0,thigh)*.24f+key.height()*9);
            float spread=7+min(19,abs(thigh)*.15f)+key.height()*4;
            if(t.key().equals("thunder")&&key.f()>1177&&key.f()<1198){
                float broaden=ramp(key.f(),1177,1180)*(1-ramp(key.f(),1195,1198));
                knee=Mth.lerp(broaden,knee,-12);spread=Mth.lerp(broaden,spread,34);
            }
            if(t.key().equals("changhong")&&key.f()>=203&&key.f()<228)spread=2;
            if(t.key().equals("lightning")&&key.f()>=1246){spread=3;knee=-4;}
            joint(model,work,pins[j].bone(),thigh,-legSign*6,legSign*spread);
            if(!pins[j].bone().equals(pins[j+1].bone()))
                joint(model,work,pins[j+1].bone(),knee,0,-legSign*4);
        }
        for(int i=0;i<pose.rot.length;i++)for(int j=0;j<3;j++){
            pose.rot[i][j]=w>=1?work.rot[i][j]:Mth.rotLerp(w,pose.rot[i][j],work.rot[i][j]);
            pose.scl[i][j]=Mth.lerp(w,pose.scl[i][j],work.scl[i][j]);
            pose.pos[i][j]=Mth.lerp(w,pose.pos[i][j],work.pos[i][j]);
        }
        float intensity=stage?1:ramp(tick,0,1.5f)*(1-ramp(tick,t.ticks()-8,t.ticks()-1));
        MartialLibrary.submit(e,key,tick,intensity,stage);
    }
}
