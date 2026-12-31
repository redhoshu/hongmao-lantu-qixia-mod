package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import static com.guoman.dimension.client.rig.FirePose.*;

/** Both original heads have a rigid muzzle. Build a stepped, recessed mouth in head space.
 * Moving the whiskers is independent of moving the chin. No replacement skin or screen decal. */
final class WhiteSpeech {
    private WhiteSpeech(){}
    static float open(Cue cue){
        if(cue==null)return 0;
        float f=cue.f(),v=cue.voice();
        if(cue.duelAge()>=0 && v>.017f)return .07f+.88f*v;
        if(cue.role()==CAT){
            if(f>=2096&&f<2135)return .14f+.86f*ramp(f,2102,2110)*(.87f+.13f*v);
            if(f>=2279&&f<2304)return .66f+.71f*ramp(f,2281,2285)+.15f*v;
            return speaking(cue)?.07f+.78f*v:0;
        }
        if(cue.role()==TIGER){
            if(f>=2008&&f<2025||f>=2188&&f<2204)return .73f+.19f*v;
            if(f>=1219&&f<1230)return .7f+.19f*v;
            return speaking(cue)?.06f+.89f*v:0;
        }
        return 0;
    }
    static void startle(RigModel model,RigPose pose,float f){
        float peak=Math.max(pulse(f,2007,2012,2020,2026),pulse(f,2187,2192,2201,2208));
        float lift=.57f+.43f*peak;
        for(int side=-1;side<=1;side+=2){
            var brow=model.indexOf(side>0?"brow_r":"brow_l");
            if(brow!=null){
                pose.rot[brow][2]=-side*(21+13*lift);
                pose.pos[brow][1]+=1.21f*lift;
                pose.pos[brow][2]-=.18f;
                pose.scl[brow][1]=.81f;
            }
            var eye=model.indexOf(side>0?"eye_r":"eye_l");
            if(eye!=null){
                pose.rot[eye][2]=-side*11;
                pose.pos[eye][1]+=.64f*lift;
                pose.pos[eye][2]-=.23f;
                pose.scl[eye][0]=1+.126f*lift;
                pose.scl[eye][1]=1+.342f*lift;
            }
        }
    }
    static boolean eyeShot(Cue cue){
        if(cue==null||cue.role()!=CAT)return false;
        float f=cue.f();
        return f>=310&&f<325||f>=2096&&f<2135;
    }
    static void eyes(RigModel model,PoseStack ps,VertexConsumer out,Cue cue,int light,int overlay){
        // Sample unpainted white in both the expanded atlas and legacy resource packs.
        boolean wide=model.texWidth()>=1024;
        float f=cue.f(),v=wide?.998f:.0009765625f,u=wide?.999f:.044921875f;
        boolean cry=f>=2096;
        float blink=cry?ramp(f,2102,2106):0;
        float alert=cry?1:ramp(f,312,317);
        // Top lids descend from the inner corner as he focuses. At the cry the two
        // lids squeeze shut before we move below the nose.
        for(int s=-1;s<=1;s+=2){
            for(int i=0;i<6;i++){
                float x=(1.26f+i*.927f)*s-(s<0?.93f:0);
                float top=36.21f+(.124f*i)+alert*(i*.159f-.81f)+(cry?1.58f:0);
                float bottom=34.08f+.19f*Math.max(0,Math.abs(i-2.5f)-1);
                float h=(top-bottom)*(1-blink);
                if(h>.014f)block(out,ps,u,v,light,overlay,x,bottom,-5.695f,.932f,h,.24f,0xe3f2ff);
                float lid=bottom+h;
                block(out,ps,u,v,light,overlay,x,lid,-5.766f,.93f,.157f+.084f*alert,.18f,0x444361);
                if(!cry&&i<5)block(out,ps,u,v,light,overlay,x,lid+.23f,-5.97f,.934f,.42f,.457f,0xf9f9ff);
                if(i==2&&h>.35f){
                    float ph=Math.min(h-.09f,cry?2.23f:1.05f);
                    block(out,ps,u,v,light,overlay,x-.123f,lid-ph,-5.791f,1.146f,ph,.19f,0x171327);
                    if(ph>.68f)block(out,ps,u,v,light,overlay,x+.548f,lid-.46f,-5.82f,.249f,.235f,.15f,0xf4ffff);
                }
            }
        }
    }
    /** The two close passes of the guards. Eyes and mask travel with their head. */
    static void recoil(RigModel model,PoseStack ps,VertexConsumer out,Cue cue,String rig,int light,int overlay){
        float f=cue.f();
        if(!cue.theatre()||!FireTheatre.inTake()||!(f>=2307&&f<2323||f>=2495&&f<2524))return;
        boolean hood=rig.equals("fan_pai_base");
        if(!hood&&!rig.equals("mo_jiao_bing"))return;
        boolean wide=model.texWidth()>=1024;
        float u=wide?.999f:hood?.35546875f:.02734375f,v=wide?.998f:hood?.330078125f:.017578125f;
        float y=hood?33:29.25f,z=hood?-5.385f:-6.045f;
        float widen=hood?1.94f:2.98f;
        float radius=hood?1.78f:2.66f;
        boolean flinch=f<2323&&cue.ordinal()==0;
        for(int s=-1;s<=1;s+=2){
            float x=s*widen;
            if(flinch){
                for(int i=0;i<6;i++){
                    float a=radius/3;
                    block(out,ps,u,v,light,overlay,x-radius+i*a,y-.42f+(i-2.5f)*.27f*s,
                            z-.14f,a+.01f,1.26f,.34f,0xff9079);
                }
            }else{
                float drift=(float)Math.sin(f*.56f+s)*.115f;
                for(int j=-3;j<=3;j++){
                    float r=radius*(j==3||j==-3?.48f:Math.abs(j)==2?.836f:1);
                    float h=radius*.298f;
                    block(out,ps,u,v,light,overlay,x-r,y+(j-.5f)*h,z-.21f,2*r,h+.015f,.465f,0xffffff);
                }
                block(out,ps,u,v,light,overlay,x-.37f+drift,y-.397f,z-.356f,.694f,.781f,.25f,0x1b1014);
            }
        }
        if(flinch){
            block(out,ps,u,v,light,overlay,-3.64f,21.87f,-9.76f,7.28f,3.41f,.47f,0xffbcce);
            block(out,ps,u,v,light,overlay,-2.859f,21.43f,-9.83f,5.69f,1.04f,.49f,0xf296ac);
        }
    }
    static void mouth(RigModel model,PoseStack ps,VertexConsumer out,float open,boolean tiger,int light,int overlay){
        if(open<=.01f)return;
        // Sample uncoloured texels of the original two skins, keeping the same shader / light.
        boolean wide=model.texWidth()>=1024;
        float u=wide?.999f:tiger?.76953125f:.044921875f,v=wide?.998f:tiger?.740234375f:.0009765625f;
        float top=tiger?42.95f:31.93f;
        float h=(tiger?3.31f:3.69f)*open+(tiger?.66f:.25f);
        float z=tiger?-10.08f:-9.12f;
        float w=tiger?3.22f-.92f*open:1.71f-.29f*open;
        float bottom=top-h;
        // Each tier has thickness, so a shout still reads in a three-quarter view.
        block(out,ps,u,v,light,overlay,-w*.784f,top-.29f*h,z,1.568f*w,.29f*h,.44f,0x37121c);
        block(out,ps,u,v,light,overlay,-w*.902f,top-.584f*h,z,1.804f*w,.298f*h,.45f,0x501526);
        block(out,ps,u,v,light,overlay,-w*.93f,bottom,z,w*1.86f,h*.47f,.597f,0x661126);
        if(open>.22f){
            block(out,ps,u,v,light,overlay,-w*.78f,bottom,z-.036f,1.44f*w,.24f*h,.1f,0xb83e56);
            block(out,ps,u,v,light,overlay,-w*.56f,bottom+.23f*h,z-.035f,.724f*w,.081f*h,.1f,0xeb7483);
            if(tiger){
                for(float x:new float[]{-.86f*w,.62f*w})
                    block(out,ps,u,v,light,overlay,x,top-h*.225f,z-.028f,.26f*w,.225f*h,.09f,0xffe4aa);
            }
        }
        if(!tiger)block(out,ps,u,v,light,overlay,-w,bottom-.37f,z+.013f,2*w,.37f,.51f,0xc1c8d7);
    }
    private static final int[] CORNERS={0,2,3,1, 4,5,7,6, 0,1,5,4, 2,6,7,3, 0,4,6,2, 1,3,7,5};
    private static void block(VertexConsumer out,PoseStack ps,float u,float v,int light,int overlay,
                              float x,float y,float z,float w,float h,float d,int col){
        for(int i:CORNERS)
            out.addVertex(ps.last().pose(),x+(i&1)*w,y+((i>>1)&1)*h,z+((i>>2)&1)*d)
                .setColor((col>>16)&255,(col>>8)&255,col&255,255)
                .setUv(u,v).setOverlay(overlay).setLight(light).setNormal(0,1,0);
    }
}
