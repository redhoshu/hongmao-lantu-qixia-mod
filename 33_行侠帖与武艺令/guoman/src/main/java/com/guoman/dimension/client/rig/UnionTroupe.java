package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.fx.UnionRays;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionMoves.*;
import static com.guoman.dimension.client.rig.UnionScore.*;
import static com.guoman.dimension.client.rig.ScrollProps.*;

/** Stage the two through six sword cuts around a real player. The 124-tick server clock
 * cannot be stretched to the length of the film. Keep the onsets, group order, contacts
 * and release of each excerpt. All coordinates are in the yawed formation's local frame. */
public final class UnionTroupe {
    private UnionTroupe(){}
    private static final int[][] RING={
        {},{}, {RED,ICE}, {RED,PURPLE,ICE}, {RED,RAIN,PURPLE,ICE},
        {RED,THUNDER,ICE,RAIN,PURPLE}, {RED,THUNDER,GREEN,ICE,RAIN,PURPLE}
    };
    private static final int[][] LEAP={
        {},{},{13,18},{15,19,22},{12,18,28,23},{32,13,24,13,24},{33,13,23,13,23,23}
    };
    public static float takeoff(int n,int i){return LEAP[n][i];}
    /** One height curve shared by the sword targets and all light emitters. */
    public static float axis(int n,float t){
        float h=4.42f+1.24f*ease(t,54,78)-3.9f*ease(t,102,114);
        if(n==2)return h+k(t,54,0,61,.27f,66,-.54f,71,.53f,75,-.77f,79,.19f,87,.438f,94,-.91f,101,-.311f,110,0);
        if(n==3)return h+.69f*ease(t,60,84)-.55f*ease(t,91,110);
        if(n==4)return h+.28f*sin((t-54)*11)*ease(t,54,68);
        if(n==5)return h-.77f*ease(t,70,96)+.41f*ease(t,95,106);
        return h+1.018f*ease(t,61,81)-.83f*ease(t,96,112);
    }
    // Counter-shots live in the same local space. No extra entities, item drops or hitboxes.
    private static void opponents(int n,float t,PoseStack stack,MultiBufferSource.BufferSource buf){
        if(n==6||t<43||t>=111)return;
        var base=stack.last().pose();
        if(n==4){
            float up=ease(t,68,81),kick=ease(t,99,111);
            if(up>.01f)for(int k=0;k<9;k++)if(k!=4){
                float d=2.13f+2.36f*kick;
                float y=.031f+(1.32f+.21f*sin(57.29578f*k+t*16.616f))*up+kick*(1-kick)*4.5f;
                float h=.959f*up*(1-kick*kick);
                ScrollProps.draw(buf,CENSER,base,(k%3-1)*d,y+.271f,(k/3-1)*d,h,kick*229,13*(k-3)+kick*112,kick*53);
            }
        }
        if(n==5){
            float stride=ease(t,48,70),shield=ease(t,67,85),breakUp=ease(t,95,110);
            for(int j=0;j<5;j++){
                float enter=ease(t,48+j*2,56+j*2);
                float height=HEIGHT[METAL+j]*enter*(1-breakUp*breakUp);
                if(height<.012f)continue;
                float theta=j*72-t*3.297f;
                float r=6.17f-1.16f*stride+1.03f*breakUp;
                float rise=shield*(axis(n,t)-.287f)+.41f*sin(180*breakUp);
                var b=new UnionActor(METAL+j,false,t).body(-90-theta,-17+45*shield-11*breakUp,61*breakUp)
                    .chest(-14+18*shield,5,0).head(11,3,4)
                    .reach(true,-.445f,.16f+.321f*shield,.898f).off(46+47*shield,19,37)
                    .legs(27+44*stride,38+36*stride,-13,23,19)
                    .air(1,.66f).face(breakUp>.14f?Mood.HURT:Mood.GUARD);
                b.draw(stack,buf,r*cos(theta),height*.51f+rise,r*sin(theta),height);
                float yaw=-90-theta;
                ScrollProps.draw(buf,BARRIER,base,(r-.59f)*cos(theta),height*.573f+rise,(r-.59f)*sin(theta),
                    height*.91f,-23*shield+134*breakUp,yaw,8+84*breakUp);
            }
            return;
        }
        float up=ease(t,43,55),push=ease(t,66,80),fling=ease(t,94,110),hit=sin(fling*180);
        float angle=n==2?43:n==3?139:74;
        float r=4.18f-.72f*up+1.81f*fling;
        float h=(n==2?1.65f:1.963f)*up*(1-fling*fling);
        if(h<=.031f)return;
        if(n==2){
            var b=new UnionActor(PIG,false,t).body(-90-angle+48*sin(t*15),18+23*push,32*fling)
                .chest(-13+22*push,23*sin(t*15),0).head(25,3,1)
                .right(107+55*sin(t*27),33,18).off(112-51*sin(t*27),43,24)
                .legs(49,62,-4,34,27).face(fling>.05f?Mood.SURPRISE:Mood.FIGHT);
            b.draw(stack,buf,r*cos(angle),.56f*h+.877f*hit,r*sin(angle),h);
            for(int j=-1;j<=1;j+=2){
                Vector3f w=j<0?b.grip:b.left;
                ScrollProps.draw(buf,MACE,w.x,w.y,w.z,h*.398f,11,-24*j,27*j);
            }
        }else{
            var b=new UnionActor(YOUNG,false,t).body(-90-angle,13+17*push+25*hit,19*fling)
                .head(19,0,-3).chest(-11+16*push,-6,2)
                .reach(true,.511f,.53f,.754f).reach(false,-.426f,.467f,.71f)
                .legs(46,53,18,27,21).air(1,.611f).face(fling>.1f?Mood.HURT:Mood.CAST);
            b.draw(stack,buf,r*cos(angle),h*.51f+hit*1.06f,r*sin(angle),h);
        }
    }
    static void draw(int n,float t,PoseStack stack,MultiBufferSource.BufferSource buffer,UnionRays rays){
        var inverse=new Matrix4f(stack.last().pose()).invert();
        opponents(n,t,stack,buffer);
        float focus=axis(n,t);
        float arrive=ease(t,42,58),peak=ease(t,58,84),release=ease(t,97,113);
        float turn=switch(n){
            case 2->k(t,0,0,19,22,31,134,43,278,55,343,62,358,75,379,87,519,99,681,111,708);
            case 3->k(t,0,0,21,52,41,287,56,324,65,359,92,544,110,690);
            case 4->k(t,0,0,14,3,39,-182,55,-293,63,-316,89,-462,110,-664);
            case 5->k(t,0,0,21,17,38,101,58,228,69,257,89,338,98,357,112,367);
            default->k(t,0,0,18,-8,35,-61,56,-182,66,-211,94,-423,111,-531);
        };
        for(int seat=0;seat<n;seat++){
            int i=RING[n][seat];
            float start=takeoff(n,i);
            float enter=ease(t,seat*.72f,6+seat*.71f);
            float up=ease(t,start,Math.min(start+18,49));
            float fly=sin(up*180);
            float shrink=ease(t,99+seat*.47f,111+seat*.14f);
            float h=HEIGHT[i]*enter*(1-.86f*shrink);
            if(h<.036f||shrink>.989f)continue;
            float theta=seat*360f/n+turn;
            if(n==5||n==6)theta+=((i==RAIN||i==ICE)?28:-13)*(1-arrive);
            float side=cos(theta),deep=sin(theta);
            float phase=ease(t,start+6,52);
            float rise=up*(2.54f+.327f*sin(2*theta+i*83)+.45f*phase)+.526f*fly;
            float r=3.07f+.836f*up-.359f*phase;
            float close=1.558f+.081f*sin(46*i+t*5)-.45f*release;
            float y=rise+.502f*h;
            float pitch=-5-17*fly, bank=-16*fly, yaw=-90-theta;
            float align=arrive;
            float joined=focus-.338f*h;
            var a=new UnionActor(i,false,t*1.52f+i*16.3f);
            if(t<start){
                float q=ease(t,1,start);
                salute(a,q,.21f+.69f*sin(q*180)).sword(-side*(1-.721f*q),.23f+q,-deep*(1-.721f*q));
                yaw+=28*(1-q);
            }else if(up<1){
                launch(a,up);
                float whip=up*360+SPREAD[i],angle=theta-57;
                a.sword(-cos(angle)*cos(whip),.289f+sin(whip),-sin(angle)*cos(whip));
                if(n==4){
                    if(i==RAIN){pitch-=59*fly;bank-=383*up;}
                    if(i==ICE)yaw+=360*up;
                    if(i==PURPLE)bank+=360*up;
                    if(i==RED)pitch-=39*fly;
                }else if(n==2){bank+=i==ICE?-360*up:360*up;}
                else if(n==3){yaw+=i==PURPLE?-360*up:360*up;}
                else if(i==RED){pitch-=21*fly;bank-=360*up;}
                else yaw+=i==RAIN||i==THUNDER?360*up:-360*up;
            }else if(t<48){
                circle(a,theta,.614f).sword(-side,.72f,-deep);
                pitch-=33*phase;
            }else{
                float tighten=ease(t,48,58),elbow=1-tighten;
                float open=i==RAIN?79:i==THUNDER?55:38;
                pitch=-24-16*tighten+11*peak;
                bank=SPREAD[i]*.73f+10*sin(theta);
                a.chest(-16+12*tighten,17*elbow,-5).head(21,-4,3)
                    .reach(true,.074f+.24f*elbow,.612f+.135f*elbow,.788f)
                    .off(-42+16*elbow,open+11*peak,19+17*elbow)
                    .legs(47-37*tighten+SPREAD[i],47-21*tighten,-25,18+17*elbow,13)
                    .air(1.19f,1.08f).face(Mood.CAST);
                if(n==2){
                    // Alternating high/low crosses, then the mirror handstand in the second pass.
                    float high=(i==RED?1:-1)*sin(27*(t-54))*ease(t,54,62)*(1-ease(t,77,83));
                    float invert=ease(t,75,86)-ease(t,94,104);
                    joined+=high*.394f+invert*(.41f+.11f*deep);
                    pitch+=19*high-92*invert;
                    bank+=invert*(i==RED?16:-16);
                    close+=.15f*invert;
                    a.reach(false,-.641f,.34f+.21f*high,.219f)
                        .legs(41+35*invert,56,-12-26*invert,27,18);
                }else if(n==3){
                    joined+=i==PURPLE?.267f:-.097f;
                    if(i==PURPLE)a.off(9,82,9);
                }else if(n==4){
                    pitch-=15*peak;bank+=15*sin(theta+66);
                    joined+=.278f*sin(2*theta);
                }else if(n==5){
                    float shield=ease(t,72,87)*(1-release);
                    if(i==RED||i==THUNDER){
                        a.reach(false,-.26f,.94f,.423f);
                        pitch+=24*shield;joined+=.343f*shield;
                    }else joined-=.201f*shield;
                }else{
                    pitch-=21*peak;
                    joined+=.169f*sin(theta-71);
                }
                a.join(0,focus,0);
            }
            r=(1-align)*r+close*align;
            y=(1-align)*y+joined*align;
            float x=r*side,z=r*deep;
            a.body(yaw,pitch,bank).draw(stack,buffer,x,y,z,h);
            rays.attach(i,inverse.transformPosition(a.grip,new Vector3f()),
                inverse.transformPosition(a.tip,new Vector3f()),new Vector3f(x,y,z));
        }
    }
}
