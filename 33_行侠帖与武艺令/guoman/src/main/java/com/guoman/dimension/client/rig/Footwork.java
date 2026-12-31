package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.anim.UltimateKata;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.entity.Mob;
import static com.guoman.dimension.client.rig.DrawMotion.*;

/** Render-only stance. The feet follow the same timebase as the edge without moving hitboxes. */
final class Footwork {
    private float spin,lift,forward,lateral,pitch,roll;
    void tumble(Mob who,com.guoman.dimension.volumes.qixia.epic.SwordSchools.Strike move,float clock){
        if(move==null||clock>=move.load()||who.hurtTime>0)return;
        var arc=com.guoman.dimension.client.ClientRise.jump(who,move.id());
        if(arc==null)return;
        float t=Math.min(1,clock/move.load());
        var style=com.guoman.dimension.volumes.qixia.epic.Qinggong.profile(move.motion());
        if(style==null)return;
        float side=Math.copySign(1,style.side());
        float wave=(float)Math.sin(Math.PI*ease(t,.09f,.94f));
        roll=-side*wave*12;
        if(arc.height()<1.48 || t<.23f)return;
        float wheel=360*ease(t,.23f,.84f);
        switch(move.motion()){
            case "swallow_dive","fire_wheel","demon_palm","both_axes" -> pitch=-wheel;
            case "cold_silk","rain_drop" -> pitch=wheel;
            case "moon_cross","bamboo_bend","cape_cut","orbit" -> roll+=side*wheel;
            case "cloud_hammer" -> pitch=-wheel+12*wave;
            case "black_sun","eclipse" -> pitch=-19*wave;
        }
    }
    void spin(float degrees){spin=degrees;}
    float spin(){return spin;}
    void reset(){spin=lift=forward=lateral=pitch=roll=0;}
    void step(PoseStack ps,float height){
        if(lift!=0 || forward!=0 || lateral!=0)ps.translate(lateral*height,lift*height,-forward*height);
        if(pitch!=0||roll!=0){
            ps.translate(0,height*.50f,0);
            ps.mulPose(Axis.ZP.rotationDegrees(roll));
            ps.mulPose(Axis.XP.rotationDegrees(pitch));
            ps.translate(0,-height*.50f,0);
        }
        if(spin!=0)ps.mulPose(Axis.YP.rotationDegrees(spin));
    }
    private static float blend(float a,float b,float weight){return a+(b-a)*weight;}
    private static void orient(float[] r,float x,float y,float z,float w){
        r[0]=blend(r[0],x,w);r[1]=blend(r[1],y,w);r[2]=blend(r[2],z,w);
    }
    private static void follow(RigModel model,RigPose pose,String name,float bend,float yaw,float swing){
        Integer i=model.indexOf(name);
        if(i!=null){
            pose.rot[i][0]+=bend;
            pose.rot[i][1]+=yaw;
            pose.rot[i][2]+=swing;
        }
    }
    private static float reach(RigModel model,RigPose pose,RigPins.Pin[] pins,int leg,float x,float flex,float width,float weight){
        int upper=model.indexOf(pins[leg].bone()),shin=model.indexOf(pins[leg+1].bone());
        float side=pins[leg].x()>pins[3].x()?1:-1;
        float y=model.bones()[upper].pivot[1];
        float kneeY=upper==shin?model.foot():model.bones()[shin].pivot[1];
        float a=Math.max(0,y-kneeY),b=Math.max(0,kneeY-model.foot());
        float hip=upper==shin?x*.5f:x;
        orient(pose.rot[upper],hip,-side*width*.45f,side*width,weight);
        if(upper!=shin)orient(pose.rot[shin],flex,0,-side*width*.44f,weight);
        // Approximate the lowering at the hip caused by bending each half of the leg.
        double drop=a*(1-Math.cos(hip*RAD)*Math.cos(width*RAD))
                +b*(1-Math.cos((hip+flex)*RAD)*Math.cos(width*.56f*RAD));
        return Math.clamp((float)drop/model.height(),0f,.09f);
    }
    // Source rigs have different names (and sometimes inverted left/right labels).
    // Pose the measured positive-X chain, swapping it once for left handed actors.
    void school(RigModel model,RigPose pose,RigPins.Pin[] pins,Mob e,UltimateKata.Frame key,
                boolean left,float w){
        float side=left?-1:1;
        spin=key.spin()*side;
        forward=key.step();
        for(int n=0;n<model.bones().length;n++){
            var bone=model.bones()[n];
            if(bone.parent<0){
                for(int j=0;j<3;j++){
                    pose.pos[n][j]*=1-w;
                    pose.rot[n][j]=blend(pose.rot[n][j],bone.rot[j],w);
                }
            }
        }
        var torso=key.body();
        orient(pose.rot[model.indexOf(pins[3].bone())],torso.x(),side*torso.y(),side*torso.z(),w);
        orient(pose.rot[model.indexOf(pins[2].bone())],-.78f*torso.x(),-.77f*side*torso.y(),-.65f*side*torso.z(),w);
        for(int i=0;i<2;i++){
            boolean primary=(pins[i].x()<pins[3].x())==left;
            int arm=model.indexOf(pins[8+i].bone());
            int elbow=DrawMotion.elbow(model,model.indexOf(pins[i].bone()),arm);
            var a=primary?key.sword():key.palm();
            // school_* stores offsets from the lead rig's authored rest rotations.
            // The equivalent Blue Rabbit/Daben clips compensate for these in their
            // keys. Reconstruct the absolute angles once, independent of skin bind.
            float bend=primary?19+key.elbow():7+key.freeElbow();
            boolean segmented=elbow>=0 && !model.bones()[elbow].name.contains("_box");
            orient(pose.rot[arm],a.x()+(segmented?0:.53f*bend),side*a.y(),side*(a.z()+(primary?16:-13)),w);
            if(segmented){
                orient(pose.rot[elbow],bend,0,0,w);
            }
        }
        if(!e.isPassenger()){
            boolean lead=(pins[4].x()<pins[3].x())==left;
            float frontDrop=reach(model,pose,pins,lead?4:6,key.knee(),-key.knee()*(.94f+key.lift()),key.width(),w);
            float rearDrop=reach(model,pose,pins,lead?6:4,key.rear(),-Math.max(6,key.rear()+18),key.width(),w);
            lift=key.lift()-Math.min(frontDrop,rearDrop)*w*(1-Math.min(1,key.lift()*9));
        }
        float drag=-torso.y()*side*w*.61f;
        follow(model,pose,"ribbon_long",torso.x()*.48f*w,drag,0);
        follow(model,pose,"tail",torso.x()*.48f*w,drag,0);
        follow(model,pose,"ribbon_l",11*w,drag,6*w);
        follow(model,pose,"ribbon_r",11*w,drag,-6*w);
    }
    void apply(RigModel model,RigPose pose,RigPins.Pin[] pins,Mob e,SwordForms form,
               boolean left,boolean turn,float t){
        if(form==null && !(t>0 && t<1))return;
        float side=left?-1:1;
        float load=ease(t,0,.20f)*(1-ease(t,.20f,.45f));
        float hit=ease(t,.20f,.45f)*(1-ease(t,.45f,.70f));
        float pass=ease(t,.45f,.70f)*(1-ease(t,.70f,1));
        float weight=form!=null?form.weight:load+hit+pass;
        int chest=model.indexOf(pins[3].bone());
        int head=model.indexOf(pins[2].bone());
        float[] waist=pose.rot[chest];
        float twist,bank,lean,width,knee,trail,air;
        if(form!=null){
            spin=form.spin();
            air=form.jump();
            forward=form.step();
            twist=form.twist();lean=form.lean();bank=form.bank();
            width=form.splay();knee=form.thigh(true);trail=form.thigh(false);
            lateral=side*.017f*(float)Math.sin(form.phase*Math.PI*2)*weight;
            orient(waist,lean,twist,bank,weight);
            orient(pose.rot[head],-.66f*lean,-.65f*twist,-.63f*bank,weight);
            // The charging clips can contain their own displacement. The form replaces that track.
            for(int n=0;n<model.bones().length;n++){
                if(model.bones()[n].parent<0){
                    for(int j=0;j<3;j++)pose.pos[n][j]*=1-weight;
                }
            }
        }else{
            // Keep each character's original keyed torso accents, time the supporting leg
            // to impact rather than the end of the arm rotation.
            float cross=side*(turn?-1:1);
            twist=cross*(-39*load+29*hit+44*pass);
            lean=-6*load-23*hit-14*pass;
            bank=cross*(-9*load+9*hit+12*pass);
            width=13*load+17*hit+12*pass;
            knee=32*load+52*hit+36*pass;
            trail=20*load-11*hit+6*pass;
            air=0;
            forward=-.023f*load+.067f*hit+.048f*pass;
            lateral=cross*(.028f*load-.018f*hit-.021f*pass);
            orient(waist,lean,twist,bank,.53f*weight);
            orient(pose.rot[head],-.5f*lean,-.57f*twist,-.34f*bank,.44f*weight);
        }
        if(!e.isPassenger()){
            boolean near=(pins[4].x()>pins[3].x())==(side>0);
            int lead=near?4:6,rear=near?6:4;
            float tuck=Math.min(1f,air*8);
            float frontDrop=reach(model,pose,pins,lead,knee,-knee*(.96f+.35f*tuck),width,weight);
            float rearDrop=reach(model,pose,pins,rear,trail,-Math.max(10f*weight,trail+16f*weight+21f*tuck),width*.94f,weight);
            lift=air-Math.min(frontDrop,rearDrop)*weight*(1-tuck);
        }
        // Hair, ears, ribbons and tails counter-rotate after the waist changes direction.
        float follow=weight*(form!=null?(float)Math.sin((form.phase-.08f)*Math.PI*2):load-pass);
        follow(model,pose,"ribbon_long",-20*follow,-twist*.45f,7*follow);
        follow(model,pose,"ribbon_end",-13*follow,-twist*.32f,5*follow);
        follow(model,pose,"tail",9*follow,-twist*.38f,0);
        follow(model,pose,"tail_tip",13*follow,-twist*.43f,0);
        follow(model,pose,"Shali_tail_brush",11*follow,-twist*.28f,-bank*.42f);
        follow(model,pose,"ribbon_l",17*follow,-twist*.48f,8*weight);
        follow(model,pose,"ribbon_r",19*follow,-twist*.48f,-8*weight);
        follow(model,pose,"ear_l",13*follow,0,7*weight);
        follow(model,pose,"ear_r",10*follow,0,-7*weight);
        if(form!=null && weight>.45f){
            var clip=model.clip("face_stern");
            if(clip!=null)for(String id:new String[]{"face_stern","stern"}){
                Integer index=model.indexOf(id);
                if(index!=null && clip.position(index)!=null)
                    clip.position(index).sample(clip.length*.4f,pose.pos[index]);
            }
        }
    }
}
