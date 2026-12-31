package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static com.guoman.dimension.client.rig.UnionActor.DEG;

/** Small three-dimensional props shared by the inserts and the in-world formations, in units of their visual height. */
final class ScrollProps {
    private ScrollProps(){}
    static final int MACE=1,KNIFE=2,STAR=3,LOG=4,ROCK=5,CENSER=6,BARRIER=7,AXE=8,HALBERD=9,BRANCH=10,IRON=11;
    static final int SWORD=20;
    private static final ResourceLocation STAIN=ResourceLocation.fromNamespaceAndPath("guoman","textures/union/grain.png");
    private static final int[] FACES={0,1,3,2, 5,4,6,7, 4,0,2,6, 1,5,7,3, 2,3,7,6, 0,4,5,1};
    private static final float[] VALUE={.67f,.93f,.56f,.73f,1,.45f};
    private static void block(VertexConsumer buf,Matrix4f m,float x,float y,float z,float w,float h,float d,int ink){
        for(int i=0;i<24;i++){
            int j=FACES[i];
            float v=VALUE[i>>2];
            buf.addVertex(m,x+((j&1)-.5f)*w,y+(((j>>1)&1)-.5f)*h,z+(((j>>2)&1)-.5f)*d)
                .setColor((int)(v*(ink>>16&255)),(int)(v*(ink>>8&255)),(int)(v*(ink&255)),255)
                .setUv(i%4==0||i%4==3?0:1,i%4<2?1:0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0,1,0);
        }
    }
    /** Hand-animated comic eye spirals, rigidly attached to the spinning scout's head. */
    static void stagger(MultiBufferSource buf,Matrix4f head,float frame){
        var b=buf.getBuffer(RenderType.entityCutoutNoCull(STAIN));
        block(b,head,0,28.686f,-6.207f,15.28f,4.71f,.107f,0xf18149);
        block(b,head,0,31.021f,-6.29f,15.5f,.36f,.187f,0x250e34);
        block(b,head,0,26.351f,-6.29f,15.55f,.236f,.193f,0x260f26);
        for(int side=-1;side<=1;side+=2){
            float angle=side*(frame-4244)*.31f;
            for(int i=1;i<=52;i++){
                float u=i/52f,a=angle+15.71f*u;
                float x=side*3.51f+2.43f*u*(float)Math.cos(a);
                float y=28.59f+1.982f*u*(float)Math.sin(a);
                var seg=new Matrix4f(head).translate(x,y,-6.313f).rotateZ(a);
                block(b,seg,0,0,0,.162f,.14f+.66f*u,.03f,0x943927);
            }
        }
    }
    static void grip(MultiBufferSource buf,UnionActor a,int which,float tilt,float height){
        if(which==MACE){
            for(int s:new int[]{-1,1}){
                Vector3f p=s<0?a.grip:a.left;
                draw(buf,MACE,p.x,p.y,p.z,height*.48f,44,-s*18,s*tilt);
            }
        }else{
            var p=a.grip;
            draw(buf,which,p.x,p.y,p.z,height*(which==BARRIER?1.09f:.78f),11,21,tilt);
        }
    }
    static void draw(MultiBufferSource buf,int which,float x,float y,float z,float h,float pitch,float yaw,float roll){
        draw(buf,which,new Matrix4f(),x,y,z,h,pitch,yaw,roll);
    }
    static void draw(MultiBufferSource buf,int which,Matrix4f base,float x,float y,float z,float h,float pitch,float yaw,float roll){
        Matrix4f m=new Matrix4f(base).translate(x,y,z).rotateZYX(roll*DEG,yaw*DEG,pitch*DEG).scale(h);
        if(which>=SWORD){
            int i=which-SWORD;
            SevenBlade.sword(buf,m.scale(.04f,1/SevenBlade.tip(i),.04f),i,LightTexture.FULL_BRIGHT);return;
        }
        var b=buf.getBuffer(RenderType.entityCutoutNoCull(STAIN));
        final int jade=0x3287d5,blue=0x26488d,gold=0xffbf45,white=0xeefbff,wood=0x8a3622;
        switch(which){
            case MACE->{
                block(b,m,0,.06f,0,.081f,.63f,.08f,0x654579);
                block(b,m,0,.23f,0,.137f,.07f,.137f,gold);
                for(int i=-2;i<=2;i++){
                    float w=.628f-.075f*i*i;
                    block(b,m,0,.553f+.123f*i,0,w,.13f,w,i==0?0x264385:i>0?jade:blue);
                }
                for(int i=-1;i<=1;i+=2){
                    block(b,m,.32f*i,.55f,0,.083f,.196f,.176f,jade);
                    block(b,m,0,.55f,.32f*i,.176f,.196f,.083f,0x4cb8fc);
                }
            }
            case KNIFE,IRON->{
                block(b,m,0,0,0,.049f,.419f,.047f,0x843447);
                block(b,m,0,-.177f,0,.077f,.052f,.072f,gold);
                block(b,m,0,.127f,0,.211f,.057f,.062f,gold);
                for(int i=0;i<12;i++){
                    float dx=which==KNIFE?.00098f*i*i:0;
                    float w=.091f+.004f*i-.026f*Math.max(0,i-7);
                    block(b,m,dx,.16f+.053f*i,0,w,.058f,.02f,0xaae5ec);
                    block(b,m,dx+w*.5f,.16f+.053f*i,0,.018f,.058f,.026f,white);
                }
            }
            case STAR->{
                for(int j=0;j<4;j++){
                    m.rotateZ(90*DEG);
                    for(int i=0;i<6;i++)block(b,m,0,.146f+.057f*i,0,.231f-i*.034f,.067f,.06f,white);
                }
                block(b,m,0,0,0,.154f,.154f,.086f,0x5f82b0);
            }
            case LOG,BRANCH->{
                block(b,m,0,0,0,.28f,1,.296f,0x803b2e);
                block(b,m,0,0,0,.19f,1.014f,.346f,wood);
                block(b,m,0,0,0,.349f,1.014f,.195f,0x5b2525);
                for(int i:new int[]{-1,1}){
                    block(b,m,0,.51f*i,0,.237f,.013f,.233f,0xe4925b);
                    block(b,m,0,.52f*i,0,.146f,.013f,.149f,0xa05235);
                    if(which==BRANCH)block(b,new Matrix4f(m).rotateZ(i*.82f),i*.1f,.21f,0,.096f,.47f,.117f,wood);
                }
            }
            case ROCK->{
                block(b,m,0,0,0,1,.74f,.65f,0x464165);
                block(b,m,.041f,0,0,.801f,.942f,.793f,0x5a5475);
                block(b,m,-.071f,.107f,.03f,.647f,.581f,.868f,0x81758c);
                block(b,m,.114f,.488f,0,.452f,.067f,.654f,0x877e95);
            }
            case CENSER->{
                block(b,m,0,0,0,.782f,.524f,.705f,0x7a3639);
                for(int i:new int[]{-1,1}){
                    block(b,m,0,i*.23f,0,.911f,.072f,.794f,0xbd5e43);
                    block(b,m,0,.11f*i,.362f,.677f,.034f,.025f,0xffb34f);
                    for(int j:new int[]{-1,1}){
                        block(b,m,.361f*i,-.311f,.31f*j,.108f,.28f,.103f,0x914440);
                        block(b,m,.393f*i,-.432f,.31f*j,.179f,.066f,.152f,0xf7a851);
                    }
                    block(b,m,.445f*i,.235f,0,.115f,.302f,.322f,0xd57943);
                    block(b,m,.503f*i,.388f,0,.214f,.093f,.393f,0xf4904c);
                    block(b,m,.589f*i,.349f,0,.082f,.091f,.383f,0xb95538);
                    block(b,m,.306f*i,.018f,.373f,.076f,.39f,.041f,0xe8914e);
                }
                block(b,new Matrix4f(m).rotateZ(.7854f),0,0,.384f,.16f,.16f,.024f,gold);
                block(b,m,0,.26f,0,.691f,.018f,.616f,0x361e41);
            }
            case BARRIER->{
                block(b,m,0,0,.117f,.471f,.787f,.106f,0x53155a);
                block(b,m,0,0,.12f,.327f,.949f,.096f,0x8b256c);
                for(int i:new int[]{-1,1}){
                    block(b,m,i*.208f,0,.17f,.033f,.793f,.06f,0xffb940);
                    block(b,m,i*.244f,.389f,.154f,.086f,.187f,.09f,0xac6c52);
                    block(b,m,i*.195f,.479f,.154f,.163f,.05f,.09f,gold);
                }
                block(b,new Matrix4f(m).rotateZ(.7854f),0,0,.185f,.226f,.226f,.057f,0xffbe56);
                block(b,m,0,0,.221f,.081f,.415f,.018f,0xfffa81);
            }
            case AXE,HALBERD->{
                block(b,m,0,.258f,0,.047f,1,.044f,wood);
                block(b,m,0,.587f,0,.082f,.261f,.08f,gold);
                for(int i=0;i<4;i++)block(b,m,.066f*i,.564f,0,.087f,.159f+i*.046f,.034f,i<3?0x6196b0:white);
                if(which==HALBERD)block(b,m,0,.799f,0,.041f,.344f,.04f,white);
            }
        }
    }
}
