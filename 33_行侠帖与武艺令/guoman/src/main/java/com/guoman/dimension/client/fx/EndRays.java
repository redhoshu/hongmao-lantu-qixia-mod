package com.guoman.dimension.client.fx;
import com.guoman.dimension.client.rig.EndScore;
import com.guoman.dimension.volumes.qixia.prologue.EndVisitor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.*;
import static java.lang.Math.*;
import static com.guoman.dimension.volumes.qixia.prologue.EndVisitor.*;

/** World-space lights, batched through the ordinary sword-effect pass. */
public final class EndRays extends ArtGeometry {
    public static final class Pose {
        final EndVisitor actor;
        final int mode;
        final float t;
        public Vector3f hand,edge,head,apple;
        public boolean enchanted(){return actor.enchanted();}
        public Pose(EndVisitor actor,float tick){this.actor=actor;mode=actor.stage();t=tick;}
    }
    private static final Map<EndVisitor,Pose> poses=new IdentityHashMap<>();
    private static final int[] COLORS={0xff6848,0x6adfff,0xd079ff,0x6894ff,0xffc13a,0x62ffb8,0xd5fff1};
    private static final int AQUA=0x64eaf9, GOLD=0xffb043, ROSE=0xed476e, ICE=0xb4bfff, SKY=0x7951fe;
    public static void queue(Pose p){if(poses.size()<24)poses.put(p.actor,p);}
    public static void clear(){poses.clear();}
    public static boolean pending(){return !poses.isEmpty();}
    public static void paint(Vec3 eye,Matrix4f camera,int detail){
        try{
            for(var f:poses.values()){
                var e=f.actor;
                if(e.level()!=Minecraft.getInstance().level||e.isRemoved())continue;
                Vec3 rel=e.position().subtract(eye);
                if(rel.lengthSqr()>96*96)continue;
                var matrix=new Matrix4f(camera).translate((float)rel.x,(float)rel.y,(float)rel.z)
                    .rotateY((float)toRadians(e.bearing()));
                new EndRays(matrix,rel.lengthSqr()>38*38?0:detail).scene(f);
            }
        }finally{clear();}
    }
    private EndRays(Matrix4f base,int detail){super(base,detail);}
    private static float soft(float t,float a,float b){float u=sat((t-a)/(b-a));return u*u*(3-2*u);}
    private static float bell(float t,float start,float span){return soft(t,start,start+span*.16f)*(1-soft(t,start+span*.16f,start+span));}
    private void scene(Pose f){
        float t=f.t;
        if(f.mode==GATE)tear(t,true);
        else if(f.mode==FALL){
            if(t<50)tear(t,false);
            if(t<IMPACT)dive(f);
            else impact(t-IMPACT);
        }else if(f.mode==WOUNDED){
            float life=.4f+.16f*s(t*.144);
            if(f.head!=null){
                var p=off(f.head,0,.61+.043*s(t*.09),0);
                flash(p,.112f,0xffcf7b,life,.62f);mist(p,.188f,.158f,GOLD,life*.37f);
            }
        }else if(f.mode==EATING)apple(f);
        else if(f.mode==SITE||f.mode==FORGING)forge(t,f.mode==FORGING);
    }
    private void tear(float t,boolean gate){
        float open=EndScore.split(t,gate);
        if(open<.012f)return;
        final int n=EndScore.N;
        float r=EndScore.radius(gate);
        var center=EndScore.plane(0,0,0,gate);
        var last=EndScore.edge(0,t,gate);
        float shock=bell(t,2,15)+(gate?bell(t,386,14):bell(t,33,13));
        float strength=.8f*open+.2f;
        for(int i=1;i<=n;i++){
            var next=EndScore.edge(i,t,gate);
            float k=strength*(.71f+.21f*s(t*.33+i*.39)+.08f*s(i*.08-t*.52));
            int tint=i<27||i>=n*3/4?AQUA:0xf89bff;
            line(last,next,r*.119f,SKY,.41f*k);
            core(last,next,r*.023f,tint,k);
            line(last,next,r*.009f,0xfff5ff,k);
            if(i%5==1){
                mist(next,r*.142f,r*.11f,SKY,.52f*k);
                flash(next,r*(.038f+.052f*shock),tint,k*.61f,.032f*t+i);
            }
            if(i%9==3){
                float a=i*PI2/n,ext=r*(open+.14f+.34f*noise(i*873+3));
                var branch=EndScore.plane(c(a)*ext,s(a)*ext,.083f*r,gate);
                float flicker=(.48f+.41f*s(t*.18+i*.81f))+shock*.75f;
                bolt(next,branch,i*29+(int)t/5,.12f*r,.007f*r,tint,k*flicker);
            }
            last=next;
        }
        for(int i=0;i<3;i++){
            Vector3f p=null;
            for(int j=0;j<=25;j++){
                float a=i*PI2/3+t*.057f+j*.059f,u=j/25f;
                float rr=r*open*(1.052f+.078f*s(3*a+t*.14f+i));
                Vector3f q=EndScore.plane(c(a)*rr,s(a)*rr,.037f*r*c(2*a),gate);
                if(p!=null)line(p,q,r*(.002f+.014f*u),i==1?GOLD:ICE,strength*u*.77f);
                if(j==25)flash(q,r*.082f,0xfff2c8,strength*.86f,a);
                p=q;
            }
        }
        if(shock>.001f){
            mist(center,r*1.17f,r*.7f,0x8f65fa,shock*.76f);
            flash(center,r*.84f,AQUA,shock,.32f);
            line(off(center,-1.36*r,.07*r,.07*r),off(center,1.36*r,-.07*r,.07*r),r*.017f,ICE,shock*.88f);
        }
        for(int i=0;i<15+7*detail;i++){
            float a=noise(i+71)*PI2;
            float u=wrap(t*(.013+.009*noise(88+i))+noise(i*7));
            float rr=r*(.89f*open+.53f*u);
            var p=EndScore.plane(c(a)*rr,s(a)*rr,(.23f*u)*r,gate);
            float life=s(PI*u)*strength;
            line(p,off(p,.023*r*c(a),.036*r*s(a),0),r*.008f,i%3==0?GOLD:ICE,life*.91f);
        }
    }
    private void dive(Pose f){
        float t=f.t;
        if(t<10)return;
        var p=EndScore.white(t);
        float glow=soft(t,10,15)*(1-soft(t,31,55));
        if(glow>0){
            mist(p,1.42f,1.52f,0xf6501c,glow*.58f);
            flash(off(p,0,-.96,0),.81f,GOLD,glow*.79f,t*.15f);
            var end=EndScore.white(max(13,t-17));
            line(off(p,0,.4,0),end,1.25f,0xfd4117,glow*.44f);
            core(off(p,0,.79,0),end,.38f,GOLD,glow*.87f);
        }
        float k=soft(t,12,20)*(1-soft(t,57,70));
        if(f.edge!=null)flash(f.edge,.132f,ICE,.72f*k,.149f*t);
        for(int i=0;i<7;i++){
            Vector3f prev=null;
            float a=t*.28f+i*PI2/7;
            for(int j=0;j<=16;j++){
                float u=j/16f,r=.42f+.3f*u+.043f*s(t*.6+i);
                var q=off(EndScore.white(max(13,t-14*u)),c(a-u*2)*r,.4*u,s(a-u*2)*r);
                if(prev!=null)line(prev,q,(.105f-.091f*u)*(1-.42f*soft(t,31,53)),i%3==0?GOLD:
                            t<34?0xff6733:ICE,k*.79f*(1-u));
                prev=q;
            }
        }
        for(int j=0;j<14+detail*8;j++){
            float u=wrap(t*.095+noise(51+j)),a=noise(22+j)*PI2;
            double r=.39+u*.69;
            var q=off(p,c(a)*r,3.72*u,s(a)*r);
            line(q,off(q,0,.21+.31*u,0),.027f,j%3==0?0xffffd2:GOLD,s(PI*u)*k*.76f);
        }
    }
    private void impact(float t){
        float u=sat(t/26);
        float life=1-soft(t,2,28);
        if(life<=0)return;
        Vector3f p=v(.13,.098,-.30);
        ground(p,.23f+3.7f*(1-(1-u)*(1-u)),1,0xffdc94,life,.065f);
        flash(off(p,0,.31,0),1.62f,ICE,1-soft(t,1,7),.17f);
        for(int i=0;i<19+12*detail;i++){
            float a=i*2.39996f;
            float f=sat(t/(11+noise(77+i)*16));
            float r=.32f+(.93f+2.38f*noise(i))*(1-(1-f)*(1-f));
            float h=(.33f+noise(i+29)*.88f)*4*f*(1-f);
            var pos=off(p,c(a)*r,h,s(a)*r);
            line(pos,off(pos,-c(a)*.154,.078,-s(a)*.153),.038f,0xffd28d,life*(1-f));
            if(i%2==0)mist(pos,.27f,.22f,0xebb384,.23f*life);
        }
    }
    private void apple(Pose f){
        float t=f.t;
        if(f.apple!=null){
            mist(f.apple,.36f,.27f,GOLD,.32f);
            for(int bite=28;bite<=48;bite+=10){
                float u=sat((t-bite)/10f);
                if(u<=0||u>=1)continue;
                for(int i=0;i<9;i++){
                    float a=2.39f*i;
                    var p=off(f.apple,c(a)*.33*u,.27*s(a)*u-.28*u*u,.2*u);
                    line(p,off(p,.027,.032,0),.026f,i%2==0?0xffae36:0xffeda3,1-u);
                }
            }
        }
        float aura=soft(t,48,77)*(1-soft(t,112,139)),exit=soft(t,115,123)*(1-soft(t,123,140));
        float power=aura+.9f*exit;
        if(power<.001f)return;
        var p=v(0,.045,0);
        float breath=.5f+.5f*s((t-67)*.175);
        ground(p,1.32f*power,1,GOLD,.7f*power,.03f);
        ground(p,(.29f+.39f*breath)*power,1,AQUA,.81f*power,.023f);
        var chi=off(p,0,.62f+.17f*breath,.44f);
        mist(chi,.30f,.25f,GOLD,power*.66f);
        flash(chi,.125f+.06f*breath,0xfffdea,power*.81f,t*.043f);
        for(int j=0;j<17+detail*6;j++){
            float u=wrap(t*.025+j*.38197);
            float r=.47f+noise(j+4)*.47f-.22f*u;
            float a=t*.115f+j*2.4f;
            var star=off(p,c(a)*r,2.32f*u,s(a)*r);
            float k=s(PI*u)*power;
            line(star,off(star,-s(a)*.058,.107,c(a)*.058),.027f,GOLD,k);
            if(j%3==0)flash(star,.13f,0xffeba6,k,.61f);
        }
        for(int i=0;i<3;i++)helix(off(p,0,1,0),t*.133f+i*PI2/3,.81f,1.94f,i==1?AQUA:GOLD,power*.39f,1,.092f,1.07f);
        if(f.head!=null)mist(f.head,.52f,.55f,GOLD,aura*.193f);
        if(exit>.01f){
            mist(v(0,1,0),1.17f,1.42f,AQUA,exit*.72f);
            ground(p,.45f+1.65f*soft(t,116,139),1,AQUA,exit*.7f,.047f);
            flash(v(0,1.26,0),.97f,GOLD,exit,.1f);
        }
    }
    private void forge(float age,boolean active){
        float t=active?age:0;
        float u=soft(t,0,16),seal=soft(t,47,83),flash=bell(t,69,28);
        var p=v(0,.063,0);
        float y=.91f+.094f*s(.112f*age)+.49f*u-.36f*soft(t,26,74);
        var focus=v(0,y,0);
        ground(p,1.34f,1,AQUA,.76f,.031f);
        ground(p,1.21f,1,GOLD,.46f,.021f);
        ground(p,.74f+.07f*s(age*.083),1,AQUA,.54f,.018f);
        Vector3f[] points=new Vector3f[7];
        for(int k=0;k<7;k++){
            float a=age*(active?.069f:.012f)+k*PI2/7;
            float r=1.17f-.78f*seal;
            var node=points[k]=off(p,c(a)*r,.027,s(a)*r);
            int color=COLORS[k];mist(node,.175f,.14f,color,.56f);
            flash(node,.12f,color,.84f,.3f);
            if(active){
                var top=off(node,0,y*.67,0);
                core(node,top,.037f,color,u*.57f);
                line(top,focus,.033f,color,u*.56f);
            }
        }
        for(int i=0;i<7;++i)line(points[i],points[(i+3)%7],.017f,COLORS[i],.54f);
        if(!active){
            core(off(p,0,1.56,0),off(p,0,6.46,0),.047f,AQUA,.57f);
            flash(off(p,0,3.23,0),.32f,ICE,.59f,.72f);
        }
        for(int i=0;i<20;i++){
            float q=wrap(age*.012f+noise(i+41));
            float a=age*.041f+PI2*noise(i);
            var star=off(p,c(a)*1.06,q*(active?2.63:2.1),s(a)*1.06);
            line(star,off(star,0,.066,0),.018f,i%2==0?AQUA:GOLD,s(PI*q)*.82f);
        }
        for(int impact:new int[]{16,35,52})if(t>=impact&&t<impact+11)
            flash(focus,.92f,GOLD,bell(t,impact-1,11),.58f);
        if(flash>0){
            mist(focus,1.11f,.94f,AQUA,flash*.64f);
            flash(focus,1.57f,0xfff6ac,flash,.34f);
            ellipse(focus,.4f+.68f*flash,.4f+.68f*flash,0,0,GOLD,flash,.056f);
        }
    }
}
