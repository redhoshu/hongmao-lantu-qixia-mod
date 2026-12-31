package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.HashMap;
import java.util.Map;

/** Non-entity armature. The exact same timed poses can be shot in the viewfinder or in the world.
 * A sword originates at the posed palm, including the four legacy rigs with reversed right and left labels.
 * None of these doubles have hit boxes, XP, equipment slots or AI. */
final class UnionActor {
    static final int RED=0,ICE=1,PURPLE=2,RAIN=3,THUNDER=4,GREEN=5,WIND=6,TIGER=7,ELDER=9;
    static final int PIG=10,YOUNG=11,OX=12,SCOUT=13,GUARD=14,METAL=15,WOOD=16,WATER=17,FIRE=18,EARTH=19;
    static final String[] RIG={"hongmao","lantu","ma_sanniang","doudou","daben","tiaotiao","dada","hei_xinhu","shali","bai_mao",
        "zhu_wujie","hei_xiaohu","niu_xuanfeng","mo_jiao_xiaobing","mo_jiao_bing","mo_jiao_jin",
        "mo_jiao_bing_mu","mo_jiao_bing_shui","mo_jiao_bing_huo","mo_jiao_bing_tu"};
    static final float[] HEIGHT={1.75f,2,1.7f,1.60f,1.9f,1.85f,1.65f,2.50f,1.65f,1.95f,
        1.60f,2,2.12f,1.85f,1.75f,1.75f,1.75f,1.75f,1.75f,1.75f};
    static final float DEG=Mth.DEG_TO_RAD;
    private static final Map<String,Skin> CACHE=new HashMap<>();
    private static final class Skin {
        final RigModel model;
        final RigPose pose;
        final RigMesh mesh=new RigMesh();
        final ResourceLocation texture;
        final RigPins.Pin[] pins;
        final int[] joints=new int[12];
        final boolean flip;
        final float axis;
        Skin(String id,RigModel data){
            model=data;
            pose=new RigPose(model.bones().length);
            texture=ResourceLocation.fromNamespaceAndPath("guoman",RigProfiles.texture(id));
            pins=RigPins.of(id.startsWith("mo_jiao_bing_")?"mo_jiao_bing":id);
            axis=pins[2].x();
            flip=pins[0].x()<pins[1].x();
            for(int i=0;i<10;i++){
                int ix=i;
                if(flip&&i<2)ix^=1;
                if(flip&&i>=4&&i<=7)ix^=2;
                if(flip&&i>=8)ix^=1;
                joints[i]=model.indexOf(pins[ix].bone());
            }
            for(int h=0;h<2;++h){
                int idAt=joints[h];
                while(idAt>=0&&model.bones()[idAt].parent!=joints[8+h])idAt=model.bones()[idAt].parent;
                joints[10+h]=idAt;
            }
        }
    }
    static Skin skin(int slot){
        String key=RIG[slot];
        var data=RigModel.get(ResourceLocation.fromNamespaceAndPath("guoman","rig/"+key+".json"));
        if(data==null)return null;
        Skin skin=CACHE.get(key);
        if(skin==null||skin.model!=data)CACHE.put(key,skin=new Skin(key,data));
        return skin;
    }
    final int role,identity;
    final Vector3f grip=new Vector3f(),left=new Vector3f(),tip=new Vector3f(),face=new Vector3f(),heart=new Vector3f();
    private final Vector3f direction=new Vector3f(-.42f,.89f,-.1f);
    private final Vector3f target=new Vector3f();
    private final Skin s;
    private final float t;
    private boolean anchorLength,anchor;
    private float gx,gy;
    private float aperture=4f/3f;
    private int followJoint;
    private int armShot=-1;
    UnionActor armsOnly(int side){armShot=side;return this;}
    private boolean showBone(int bone){
        if(armShot<0)return true;
        for(int i=bone;i>=0;i=s.model.bones()[i].parent)if(i==s.joints[8+armShot])return true;
        return false;
    }
    private boolean screenTip;
    private Matrix4f staggerHead;
    UnionActor stunned(){staggerHead=new Matrix4f();return this;}
    private float tx,ty,bladeDepth;
    UnionActor wide(){aperture=RiverScroll.WIDE;return this;}
    UnionActor pinFace(float x,float y){followJoint=2;anchor=true;gx=x;gy=y;return this;}
    UnionActor pinLeft(float x,float y){followJoint=1;anchor=true;gx=x;gy=y;return this;}
    /** Normalized target of the tip on the cinematographer's gate, at an independent depth.
     * Meeting blades can share the exact same point though the fighters are on different planes. */
    UnionActor meet(float x,float y,float z){
        screenTip=true;visible=true;tx=x;ty=y;bladeDepth=z;return this;
    }
    private boolean spinning;
    private float airborneX,airborneY,apparent;
    /** The sword briefly spins clear of the fingers. The hands retain their own IK trajectory.
     * The guard and the visible length are measured in aperture units. */
    UnionActor freeBlade(float guardX,float guardY,float extent){
        spinning=true;airborneX=guardX;airborneY=guardY;apparent=extent;
        return this;
    }
    private float pitch,yaw,roll,bend,twist,cant,gaze,turn,tilt,swing,flare;
    private float length=.73f,width=1.0f,bladeRoll;
    private boolean point,visible=true;
    private Mood look=Mood.FIGHT;
    private int light=LightTexture.FULL_BRIGHT;
    private float rr=40,rl=22,rp=28,lr=-8,ll=22,lp=26;
    private float leg=22,knee=27,lLeg=-3,lKnee=9,stance=14;
    private final Vector3f aimR=new Vector3f(),aimL=new Vector3f();
    private boolean reachingR,reachingL;
    UnionActor(int role,boolean shali,float frame){
        this.role=role;this.identity=role==PURPLE&&shali?8:role;t=frame;s=skin(identity);
        if(role==TIGER||role>=PIG)visible=false;
        if(role==THUNDER)width=1.13f;
    }
    UnionActor body(float yaw,float pitch,float roll){this.pitch=pitch;this.yaw=yaw;this.roll=roll;return this;}
    UnionActor chest(float bend,float twist,float cant){this.bend=bend;this.twist=twist;this.cant=cant;return this;}
    UnionActor head(float up,float side,float lean){gaze=up;turn=side;tilt=lean;return this;}
    UnionActor face(Mood m){look=m;return this;}
    UnionActor light(int l){light=l;return this;}
    /** Upper arm forward, outward and elbow curl; positive spread means away from the spine on either side. */
    UnionActor right(float forward,float out,float curl){rr=forward;rl=out;rp=curl;reachingR=false;return this;}
    UnionActor off(float forward,float out,float curl){lr=forward;ll=out;lp=curl;reachingL=false;return this;}
    UnionActor reach(boolean right,float x,float y,float z){
        if(right){reachingR=true;aimR.set(x,y,z);}else{reachingL=true;aimL.set(x,y,z);}
        return this;
    }
    UnionActor legs(float lead,float curl,float trail,float back,float open){
        leg=lead;knee=curl;lLeg=trail;lKnee=back;stance=open;return this;
    }
    UnionActor air(float speed,float wave){swing=speed;flare=wave;return this;}
    UnionActor sword(float x,float y,float z){direction.set(x,y,z);visible=true;point=false;return this;}
    UnionActor lock(){anchorLength=true;return this;}
    UnionActor join(float x,float y,float z){target.set(x,y,z);visible=true;point=true;return this;}
    UnionActor steel(float l,float w,float r){length=l;width=w;bladeRoll=r;return this;}
    UnionActor pinGrip(float x,float y){followJoint=0;anchor=true;gx=x;gy=y;return this;}
    UnionActor bare(){visible=false;return this;}
    boolean armed(){return visible&&(role<7||role==ELDER);}
    private void set(int id,float x,float y,float z){
        if(id<0)return;
        float[] r=s.pose.rot[id];r[0]=x;r[1]=y;r[2]=z;
    }
    private void shift(String bone,float x,float y,float z){
        var ix=s.model.indexOf(bone);
        if(ix==null)return;
        float[] r=s.pose.rot[ix];r[0]+=x;r[1]+=y;r[2]+=z;
    }
    private void quat(int id,Quaternionf q){
        Vector3f r=q.getEulerAnglesZYX(new Vector3f()).mul(Mth.RAD_TO_DEG);
        set(id,r.x,r.y,r.z);
    }
    private static Vector3f at(float[] a){return new Vector3f(a[0],a[1],a[2]);}
    /** Two-bone reach in chest space. A low, lateral elbow pole keeps the wrist out of the muzzle.
     * Span is specified in upper+lower arm lengths, relative to the shoulder. */
    private void arm(int hand,float f,float spread,float curl,boolean reach,Vector3f goal){
        int shoulder=s.joints[8+hand],elbow=s.joints[10+hand];
        float side=hand==0?1:-1;
        if(!reach||elbow<0){
            quat(shoulder,new Quaternionf().rotationX(f*DEG).rotateZ(side*spread*DEG));
            set(elbow,curl,0,0);return;
        }
        var bones=s.model.bones();
        var pin=s.pins[s.flip?1-hand:hand];
        Vector3f a=at(bones[shoulder].pivot),b=at(bones[elbow].pivot),c=new Vector3f(pin.x(),pin.y(),pin.z());
        Vector3f src1=b.sub(a,new Vector3f()),src2=c.sub(b,new Vector3f());
        float l=src1.length(),m=src2.length();
        float span=Mth.clamp(goal.length()*(l+m),Math.abs(l-m)+.01f,l+m-.01f);
        Vector3f aim=new Vector3f(goal.x,goal.y,-goal.z);
        if(aim.lengthSquared()<.001f)aim.set(0,-1,0);
        aim.normalize();
        Vector3f pole=new Vector3f(side*.73f,-1,.25f);
        pole.fma(-pole.dot(aim),aim);
        if(pole.lengthSquared()<.001f)pole.set(0,0,1).cross(aim);
        float along=(l*l-m*m+span*span)/(2*span);
        Vector3f reach1=new Vector3f(aim).mul(along).fma(Mth.sqrt(Math.max(0,l*l-along*along)),pole.normalize());
        Vector3f reach2=new Vector3f(aim).mul(span).sub(reach1);
        Quaternionf upper=new Quaternionf().rotationTo(src1,reach1);
        quat(shoulder,upper);
        quat(elbow,upper.conjugate().mul(new Quaternionf().rotationTo(src2,reach2)));
    }
    private float lotus;
    UnionActor lotus(float amount){lotus=Mth.clamp(amount,0,1);return this;}
    /** Fold each shin medially in a separate plane. Child rotations are relative to the hip. */
    private void lotusLeg(int thigh,int shin){
        if(thigh<0||shin<0||lotus<=0)return;
        float side=s.model.bones()[thigh].pivot[0]<s.axis?-1:1;
        Vector3f upper=new Vector3f(side*.84f,side<0?-.16f:.18f,-.54f).normalize();
        Vector3f lower=new Vector3f(-side*.943f,side<0?-.003f:.116f,side<0?-.329f:-.45f).normalize();
        var a=new Quaternionf().rotationTo(new Vector3f(0,-1,0),upper);
        var b=new Quaternionf().rotationTo(new Vector3f(0,-1,0),lower);
        var child=new Quaternionf(a).invert().mul(b);
        var hip=s.pose.rot[thigh];var knee=s.pose.rot[shin];
        quat(thigh,new Quaternionf().rotationZYX(hip[2]*DEG,hip[1]*DEG,hip[0]*DEG).slerp(a,lotus));
        quat(shin,new Quaternionf().rotationZYX(knee[2]*DEG,knee[1]*DEG,knee[0]*DEG).slerp(child,lotus));
    }
    private void pose(){
        s.pose.reset(s.model);
        s.mesh.portrait=look;
        int[] j=s.joints;
        set(j[3],bend,twist,cant);
        set(j[2],gaze,turn,tilt);
        arm(0,rr,rl,rp,reachingR,aimR);arm(1,lr,ll,lp,reachingL,aimL);
        set(j[4],leg,stance*.28f,stance);set(j[5],-knee,0,0);
        set(j[6],lLeg,-stance*.28f,-stance);set(j[7],-lKnee,0,0);
        if(lotus>0){lotusLeg(j[4],j[5]);lotusLeg(j[6],j[7]);}
        float wave=Mth.sin(t*.32f+role*2.3f)*flare;
        float slow=Mth.sin(t*.134f+role);
        shift("tail",-10-swing*19,17*slow+wave*18,5);
        shift("tail_mid",wave*12,slow*12,6);
        shift("ribbon_long",-swing*46,slow*14,14*wave);
        shift("ribbon_end",17*wave,8*slow,0);
        shift("ribbon_short",-swing*38,-slow*14,10*wave);
        shift("coat_r",-swing*12-leg*.13f,6*wave,2*flare);
        shift("coat_l",-swing*14-lLeg*.12f,-7*wave,-3*flare);
        shift("coat_skirt",-swing*11,0,4*wave);
        shift("Shali_tail_base",9*wave-swing*22,18*slow,8*wave);
        shift("Shali_tail_brush",8*wave,9*slow,-8*wave);
        shift("Shali_tail_tip",wave*9,0,7*wave);
        if(role==ICE||identity==PURPLE){
            shift("ear_l",swing*21+wave*11,0,6*wave);
            shift("ear_r",swing*27+wave*8,0,-3*wave);
        }
        if(role==YOUNG){
            shift("cape",-swing*28,slow*7,wave*6);
            shift("train",-swing*15,slow*11,wave*12);
        }
        if(role==TIGER){
            shift("train",swing*-29,0,slow*wave*13);
            shift("mantle",swing*-13,6*slow,5*wave);
            shift("jaw",look==Mood.TALK?18+11*wave:look==Mood.CAST?11:look==Mood.FRIENDLY?24:0,0,0);
        }
        shift("ribbon_l",-39*swing+9*wave,8*slow,-7*wave);
        shift("ribbon_r",-43*swing+7*wave,8*slow,6*wave);
    }
    private Vector3f posePin(int hand){
        var pin=s.pins[hand<2&&s.flip?1-hand:hand];
        var v=new Vector3f(pin.x(),pin.y(),pin.z());
        for(int i=s.joints[hand];i>=0;i=s.model.bones()[i].parent){
            float[] p=s.model.bones()[i].pivot;
            float[] r=s.pose.rot[i];
            v.sub(p[0],p[1],p[2]).rotate(new Quaternionf().rotationZYX(r[2]*DEG,r[1]*DEG,r[0]*DEG))
                .add(p[0],p[1],p[2]);
        }
        return v;
    }
    /** origin is the centre of the character at rest. Forward to the lens is +Z in stage coordinates. */
    void draw(PoseStack stack,MultiBufferSource buffer,float x,float y,float z,float height){
        if(s==null||height<=.001f)return;
        pose();
        float unit=height/s.model.height();
        Matrix4f stage=new Matrix4f(stack.last().pose());
        stack.pushPose();
        var orientation=new Quaternionf().rotationZYX(roll*DEG,(180+yaw)*DEG,pitch*DEG);
        if(anchor){
            Vector3f wrist=posePin(followJoint).sub(s.axis,s.model.foot()+s.model.height()*.5f,0).mul(unit).rotate(orientation);
            float distance=-(z+wrist.z)/UnionShots.D;
            x=(gx-.5f)*distance*aperture-wrist.x;
            y=(.5f-gy)*distance-wrist.y;
        }
        stack.translate(x,y,z);
        stack.mulPose(orientation);
        stack.scale(unit,unit,unit);
        stack.translate(-s.axis,-s.model.foot()-s.model.height()*.5f,0);
        VertexConsumer out=buffer.getBuffer(RenderType.entityCutoutNoCull(s.texture));
        for(int i=0;i<s.model.bones().length;++i)if(s.model.bones()[i].parent<0)bone(stack,out,i);
        stack.popPose();
        if(staggerHead!=null)ScrollProps.stagger(buffer,staggerHead,t);
        if(!armed())return;
        Vector3f axis=point?stage.transformPosition(target,new Vector3f()).sub(grip)
                :stage.transformDirection(direction,new Vector3f());
        if(screenTip){
            float plane=Math.max(.03f,-grip.z/UnionShots.D-bladeDepth*height/UnionShots.D);
            axis.set((tx-.5f)*aperture*plane,(.5f-ty)*plane,-UnionShots.D*plane).sub(grip);
        }
        float remain=screenTip?axis.length():point?anchorLength?axis.length():Math.min(axis.length(),height*1.09f):height*length;
        if(axis.lengthSquared()<.0000001f)return;
        axis.normalize();
        int steel=role==ELDER?SevenBlade.ELDER:role;
        float tipHeight=SevenBlade.tip(steel);
        if(spinning){
            float distance=Math.min(-z*.69f,-grip.z*.93f)/UnionShots.D;
            remain=apparent*distance;
            grip.set((airborneX-.5f)*aperture*distance,(.5f-airborneY)*distance,-UnionShots.D*distance);
            grip.fma(-.13f*remain,axis);
        }
        float l=remain/tipHeight;
        Vector3f normal=stage.transformDirection(new Vector3f(0,0,1));
        Vector3f cross=axis.cross(normal,new Vector3f());
        if(cross.lengthSquared()<.0001f)cross.set(1,0,0);
        cross.normalize();
        normal=cross.cross(axis,new Vector3f()).normalize();
        float w=width*(spinning?remain:height)*.025f;
        Matrix4f blade=new Matrix4f().translation(grip)
            .m00(cross.x).m01(cross.y).m02(cross.z)
            .m10(axis.x).m11(axis.y).m12(axis.z)
            .m20(normal.x).m21(normal.y).m22(normal.z)
            .rotateY(bladeRoll*DEG).scale(w,l,w);
        blade.transformPosition(0,tipHeight,0,tip);
        SevenBlade.sword(buffer,blade,steel,light);
    }
    private void bone(PoseStack stack,VertexConsumer out,int at){
        var b=s.model.bones()[at];
        var a=s.pose.rot[at];
        float[] p=b.pivot;
        boolean moved=a[0]!=0||a[1]!=0||a[2]!=0;
        if(moved){
            stack.pushPose();stack.translate(p[0],p[1],p[2]);
            stack.mulPose(new Quaternionf().rotationZYX(a[2]*DEG,a[1]*DEG,a[0]*DEG));
            stack.translate(-p[0],-p[1],-p[2]);
        }
        for(int k=0;k<4;++k)if(s.joints[k]==at){
            RigPins.Pin pin=s.pins[k<2&&s.flip?1-k:k];
            stack.last().pose().transformPosition(pin.x(),pin.y(),pin.z(),switch(k){
                case 0->grip;case 1->left;case 2->face;default->heart;
            });
        }
        int o=OverlayTexture.NO_OVERLAY;
        if(showBone(at)){
            if(staggerHead!=null&&at==s.joints[2])staggerHead.set(stack.last().pose());
            int tone=staggerHead==null?255:27;
            for(var cube:b.cubes)s.mesh.drawCube(s.model,cube,stack,out,light,o,tone,tone,tone);
            for(var poly:b.polys)s.mesh.drawPoly(s.model,poly,stack,out,light,o,tone,tone,tone);
        }
        for(int j:b.children)bone(stack,out,j);
        if(moved)stack.popPose();
    }
}
