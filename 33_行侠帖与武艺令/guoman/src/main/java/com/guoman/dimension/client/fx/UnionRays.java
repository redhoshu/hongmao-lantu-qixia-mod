package com.guoman.dimension.client.fx;

import org.joml.Matrix4f;
import com.guoman.dimension.client.rig.UnionTroupe;
import org.joml.Vector3f;
import java.util.Arrays;
import static com.guoman.dimension.client.rig.UnionScore.*;

/** The light geometry follows the palm, the metal tip, and finally the common point, in that order. */
public final class UnionRays {
    private static final int[] INK={0xff5125,0x6eeaff,0xd790ff,0x5392ff,0xffc541,0x47ffaa,0xdcf7ff};
    private final Vector3f[] grip=new Vector3f[7],tip=new Vector3f[7],body=new Vector3f[7];
    // Samples are in formation space. A change in camera, FOV or player movement
    // must never stretch the trail away from the sword tip that produced it.
    private static final int DEPTH=14;
    private final Vector3f[][] trace=new Vector3f[7][DEPTH];
    private final float[][] stamp=new float[7][DEPTH];
    private final int[] write=new int[7];
    public void reset(){Arrays.fill(grip,null);}
    private void remember(int i,float t,Vector3f point){
        int prev=Math.floorMod(write[i]-1,DEPTH);
        if(trace[i][prev]!=null&&t>=stamp[i][prev]&&t-stamp[i][prev]<.29f)return;
        trace[i][write[i]]=new Vector3f(point);stamp[i][write[i]]=t;
        write[i]=(write[i]+1)%DEPTH;
    }
    public void attach(int i,Vector3f palm,Vector3f edge,Vector3f chest){
        grip[i]=palm;tip[i]=edge;body[i]=chest;
    }
    public void paint(Matrix4f base,int detail,float tick,int count){new Pass(base,detail).paint(tick,count);}
    private final class Pass extends ArtGeometry {
        Pass(Matrix4f base,int detail){super(base,detail);}
        void path(int i,float t,float strength){
            Vector3f p=tip[i],inner=mix(p,grip[i],.34f);
            if(strength<.01f)return;
            int n=detail==0?6:DEPTH;
            float old=1;
            for(int j=1;j<=n;j++){
                int at=Math.floorMod(write[i]-j,DEPTH);
                var q=trace[i][at];float life=1-(t-stamp[i][at])/4.2f;
                if(q==null||life<0||life>1||q.distanceSquared(p)>5)break;
                var next=mix(q,grip[i],.3f*life);
                float k=life*life*strength;
                if(p.distanceSquared(q)>.00015f){
                    fx.setView(base);
                    fx.silk(q,next,p,inner,life,old,INK[i],k,.8f*k);
                    line(q,p,.068f*life,INK[i],.89f*k);
                    if(detail>0)line(q,p,.021f*life,0xfff9db,.78f*k);
                }
                inner=next;p=q;old=life;
            }
        }
        /** Each stream enters the central column, then opens outward like a folded fan. */
        void streams(Vector3f center,int count,float t,float intensity){
            int steps=9+detail*5;
            float open=sat((t-54)/22);
            for(int i=0;i<count;i++){
                float phi=PI2*i/count-t*.146f;
                Vector3f last=null,edge=null;
                for(int k=0;k<=steps;k++){
                    float u=k/(float)steps,angle=phi+u*(3.78f+open*2.71f);
                    float radius=.178f+s(Math.PI*u)*(.65f+open*.44f)+u*u*1.31f;
                    float y=u*(2.21f+open*3.45f);
                    var p=off(center,c(angle)*radius,y,s(angle)*radius);
                    float width=.26f*s((.1+u*.9)*Math.PI);
                    var q=off(p,c(angle)*width,-width*.55f,s(angle)*width);
                    float light=intensity*(1-u*u)*(.77f+.21f*s(t*.63f-11*u+i));
                    if(last!=null){
                        fx.setView(base);
                        fx.silk(last,edge,p,q,(k-1f)/steps,u,INK[i],light,light);
                        line(last,p,.072f,INK[i],light);
                        if(detail==2)line(last,p,.015f,0xffffec,.61f*light);
                    }
                    last=p;edge=q;
                }
                float phase=wrap((t-56)*.062f+i*.163f),angle=phi+phase*(3.78f+open*2.71f);
                float radius=.178f+s(Math.PI*phase)*(.65f+open*.44f)+phase*phase*1.31f;
                var spark=off(center,c(angle)*radius,phase*(2.21f+open*3.45f),s(angle)*radius);
                flash(spark,.172f,INK[i],intensity*(1-phase),angle);
            }
        }
        /** The long cut has distinct contacts and counter-shapes. Use the same colours
         * in the arena while keeping every emitter anchored to the moving steel. */
        void excerpt(Vector3f middle,Vector3f floor,float t,int n,float beam,float fade,float joint){
            int tone=switch(n){case 2->0x95d5ff;case 3->0xb88aff;case 4->0x92faff;case 5->0xffc258;default->0x87ffdc;};
            float turn=t*.138f,stamp=sat((t-86)/13);
            float power=joint*fade;
            float bloom=.31f+.284f*beam+.12f*c(t*.763);
            flash(middle,bloom,tone,power,turn);
            mist(middle,.874f,.768f,tone,.588f*power);
            if(t<56)return;
            Vector3f top=v(0,8.46+beam*10,0);
            core(middle,top,.197f,tone,beam);
            core(middle,top,.063f,0xffffff,beam);
            // Emit rings only after contact. In the lower-count duels the colour comes from the two tips.
            int layers=detail==0?1:2;
            for(int j=0;j<layers;j++){
                float z=wrap((t-58)*.041f+j/(float)layers);
                var p=off(middle,0,z*(n==2?.73:2.89),0);
                float radius=.18f+z*(n==2?3.66f:6.58f);
                ground(p,radius,1,n==5?0xffea9f:0x66edff,beam*(1-z),.079f);
                if(detail>0)ground(p,.92f*radius,1,0xfffffb,.52f*(1-z)*beam,.029f);
            }
            if(n==2){
                float cross=s(t*.464);
                for(int i=0;i<2;i++){
                    float phase=turn*(i==0?1:-1)+i*3.14159f;
                    int col=i==0?0xff6743:0x83faff;
                    crescent(middle,1.768f,1.513f,phase,3.95f,.47f+.28f*cross,phase*.613f,.94f,.138f,col,.792f*beam);
                    if(grip[i]!=null&&detail>0){
                        var edge=mix(body[i],tip[i],.51f);
                        ellipse(edge,.773f,.529f,phase,.751f,col,beam*.64f,.067f);
                    }
                }
                if(t>76)helix(off(middle,0,.944,0),-2*turn,1.546f,2.672f,0xff914e,beam*stamp,2,.11f,1.54f);
            }else if(n==3){
                float draw=sat((t-58)/24);
                ellipse(middle,1.91f,1.91f,-turn,1.12f,0xe2a0ff,beam,.093f);
                ellipse(middle,2.291f,2.291f,turn,1.481f,0x96edff,beam,.066f);
                for(int i=0;i<3;i++){
                    float a=i*PI2/3+turn;
                    var p=off(middle,c(a)*(2+draw),.723+draw*3.41,s(a)*(2+draw));
                    bolt(middle,p,57*i+(int)t/3,.616f,.062f,INK[i],beam);
                    if(detail>0)flash(p,.278f,INK[i],beam,a);
                }
            }else if(n==4){
                // Eight sentinels on the outer cells of a three-by-three seal. Leave the eye open.
                float appear=sat((t-68)/13),hit=sat((t-99)/12);
                for(int j=0;j<9&&appear>0;j++)if(j!=4){
                    float u=j%3-1,w=j/3-1,d=2.13f+2.36f*hit;
                    var foot=v(u*d,.031+(1.32+.21f*s(j+t*.29))*appear+hit*(1-hit)*4.5,w*d);
                    var cap=off(foot,0,.58*appear,0);
                    float on=appear*(1-hit)*beam;
                    mist(cap,.339f,.234f,0x9655ff,.435f*on);
                    ground(cap,.337f,1,0xc89aff,on,.117f);
                    if(detail>0)ground(foot,.28f,1,0xff9bff,on,.057f);
                    if(detail>0&&t<99)line(cap,off(cap,0,.277,0),.084f,0xfbacff,.678f*on);
                    if(hit>0)core(middle,cap,.106f,0x8ae4ff,on);
                }
                helix(middle,-turn,1.048f,5.25f,0x82edff,beam*.674f,2,.093f,1.31f);
            }else if(n==5){
                // Five countercurrents close around the gold guard held by Red and Thunder.
                float guard=sat((t-68)/17)*(1-sat((t-100)/12));
                if(guard>0){
                    var hub=off(middle,0,-.509,0);
                    int rows=4+detail*2;
                    for(int j=0;j<rows;j++){
                        float x=(j+.21f)/rows;
                        float radius=guard*2.636f*c(x*1.571);
                        ground(off(hub,0,guard*2.547*s(x*1.571),0),radius,1,0xffcf56,guard*.591f,.096f);
                    }
                    for(int j=0;j<5;j++){
                        float a=j*PI2/5-turn*.417f;
                        var edge=off(hub,c(a)*2.47,guard*.573,s(a)*2.47);
                        var back=off(hub,c(a)*5.042,guard*1.122,s(a)*5.042);
                        core(back,edge,.154f,0xab55ff,guard);
                        flash(edge,.291f,0xffdf66,guard,-a);
                    }
                }
            }else{
                for(int j=0;j<3;j++){
                    float u=wrap((t-56)*.038+j/3.);
                    float a=j*PI2/3-turn;
                    float z=1+u*1.71f;
                    crescent(off(middle,0,4.5*u,0),z,z,a,4.143f,1.41f,.258f,.95f,.137f,
                        j==0?0x73ffcd:0xffe78e,beam*(1-u));
                }
                if(detail>0)streams(middle,n,t,.59f*beam);
            }
            if(n<=4&&t>=61&&t<108){
                float hurt=sat((t-94)/16),live=sat((t-61)/11)*(1-hurt);
                float u=(n==2?43:n==3?139:74)*.01745329f;
                float r=3.46f+1.81f*hurt;
                var guard=v(c(u)*r,1.722+.92*s(Math.PI*hurt),s(u)*r);
                float q=live*(.711f+.289f*s(.831*t));
                float angle=u-turn*.813f;
                if(n==2){
                    crescent(guard,1.266f,.869f,angle,4.47f,.613f,.19f,1.17f,.166f,0xff8045,q);
                }else{
                    for(int j=0;j<2;j++)
                        ellipse(guard,.931f,.817f,j*1.72f+angle,.54f,0xe36dff,q,.057f);
                    bolt(guard,middle,(int)t/3,.3f,.053f,0xcd5dff,q*.821f);
                }
                if(t>=91)core(middle,guard,.127f,tone,q);
            }
            if(t>=88){
                float release=sat((t-88)/21);
                Vector3f foot=mix(middle,off(floor,0,.1,0),release);
                core(middle,foot,.226f,tone,beam*stamp);
                if(detail>0)helix(mix(middle,foot,.5f),turn*2,.661f,middle.y-foot.y,tone,beam*stamp,2,.077f,1.416f);
            }
            if(t<113)return;
            float shock=sat((t-113)/10);
            float r=.36f+(5.34f+.447f*n)*s(Math.sqrt(shock)*1.571);
            flash(off(floor,0,.975,0),1.834f,0xffffe3,fade,turn);
            ground(floor,r,1,tone,fade,.206f);
            ground(floor,r*.821f,1,0xfaffff,fade,.087f);
            for(int i=0;i<n*2;i++){
                float a=i*PI2/(2*n)+.617f;
                var near=off(floor,c(a)*r*.522,.08,s(a)*r*.522);
                var far=off(floor,c(a)*r,.126+s(shock*3.14159f)*.913,s(a)*r);
                core(near,far,.086f,INK[i%n],fade);
                if(detail>0)flash(far,.216f,INK[i%n],fade,turn);
            }
        }
        void paint(float t,int count){
            float open=sat(t/9),joint=sat((t-51)/9),down=sat((t-101)/12),ramp=sat((t-62)/21);
            float fade=1-sat((t-112)/12),raise=sat((t-15)/18);
            float a=t*.151f;
            float factor=.49f+.51f*count/7;
            float beam=sat((t-57)/6)*fade;
            var focus=v(0,count==7?4.56+ramp*1.61-down*4:UnionTroupe.axis(count,t),0);
            var origin=v(0,.096,0);
            float air=sat((t-17)/9)*(1-sat((t-56)/10));
            for(int i=0;i<7;i++)if(grip[i]!=null){
                if(count<7)air=sat((t-UnionTroupe.takeoff(count,i))/6)*(1-sat((t-47)/11));
                int ink=INK[i];
                var point=grip[i];var end=tip[i];
                float k=open*fade;
                path(i,t,k*(.28f+.68f*air+.47f*joint));
                remember(i,t,end);
                core(point,end,.065f,ink,.89f*k);
                flash(end,.182f+.124f*joint,ink,.992f*k,a+i);
                mist(end,.196f,.221f,ink,.461f*k);
                float gather=sat((t-45-i*.39)/7)*(1-sat((t-60)/8));
                if(gather>0){
                    var target=mix(end,focus,sat((t-46-i*.39)/7));
                    core(end,target,.127f,ink,.92f*k*gather);
                    flash(target,.244f,ink,k*gather,t*.104f+i);
                    if(detail>0)bolt(end,target,141*i+(int)t/3,.311f,.032f,ink,.73f*k*gather);
                }
                if(joint>0&&t<110)core(end,focus,.082f,ink,.72f*k*joint);
                ground(v(body[i].x,.086,body[i].z),.511f+.12f*raise,1,ink,.73f*k*(1-joint),.057f);
                if(air>0){
                    var waist=body[i];
                    core(waist,off(waist,waist.z*.319,-air*1.69,-waist.x*.319),.106f,ink,.67f*air);
                    if(detail>0)crescent(waist,1.67f,1.32f,a+i,2.36f,.77f+i*.16f,.402f,1.48f,.122f,ink,.68f*air);
                }
            }
            float ring=sat((t-16)/15f);
            if(ring>0&&ring<1){
                ground(origin,.34f+7.66f*ring,1,0xc8efff,(1-ring)*.91f,.104f);
                ground(origin,.29f+6.66f*ring,1,0xffe9ac,1-ring,.063f);
            }
            if(joint<=0)return;
            if(count<7){
                excerpt(focus,origin,t,count,beam,fade,joint);
                return;
            }
            flash(focus,.823f+beam*.613f,0xffecad,.98f*joint*fade,a);
            mist(focus,1.541f*joint,1.112f,0xd69eff,.502f*joint*fade);
            if(beam>0){
                Vector3f top=v(0,16+beam*9,0);
                streams(focus,count,t,beam*(1-sat((t-97)/14)));
                core(focus,top,.312f*factor,0xffb137,beam);
                core(focus,top,.092f*factor,0xfff9df,.862f*beam);
                for(int i=0;i<2+detail;i++){
                    float cycle=wrap((t-55)*.076f+i/(float)(detail+2));
                    float r=.603f+5.95f*cycle;
                    var p=off(focus,0,cycle*5-.127,0);
                    ground(p,r,1,0x3ae8ff,(1-cycle)*beam,.092f);
                    if(detail>0)ground(p,.94f*r,1,0xd0fffe,.504f*(1-cycle)*beam,.039f);
                }
                float prep=sat((t-72)/13)*(1-sat((t-91)/9));
                if(prep>0){
                    float w=1.83f*prep;
                    ellipse(focus,w,w,-a,.54f,0xee84ff,prep,.127f);
                    ellipse(focus,w*.933f,w,-a,1.962f,0x8ed5ff,prep,.114f);
                    flash(focus,.951f+prep*.41f,0xc565ff,prep,-a);
                    for(int j=0;j<2+detail;j++){
                        float u=j*PI2/(2+detail)-a;
                        bolt(off(focus,3*c(u),1.715,3*s(u)),focus,j+(int)t/4,.684f,.052f,
                            INK[(j+2)%count],.759f*prep);
                    }
                }
            }
            float cyclone=sat((t-89)/12)*fade;
            if(cyclone>.01){
                float radius=1.61f+down*2.46f;
                helix(v(0,focus.y*.5f+.08f,0),-2.35f*a,radius,focus.y,0xff9b27,.82f*cyclone,2+detail,.185f,1.29f);
                for(int n=0;n<3+detail;n++){
                    float y=wrap(-a*.32f+n/(3f+detail));
                    crescent(v(0,.39+focus.y*y,0),radius+.511f*y,radius,a*2+n*2.07f,4.75f,1.48f,.04f,1.27f,
                            .194f,n%2==0?0xffcf62:0xff7421,.603f*cyclone);
                }
                core(focus,origin,.413f,0xffb44b,cyclone);
                for(int i=0;i<count;i++){
                    float phi=i*PI2/count-2.24f*a;
                    var line=off(origin,radius*c(phi),.076f,radius*s(phi));
                    if(detail>0)bolt(focus,line,i*73+(int)t/3,1.1f,.043f,INK[i],.82f*cyclone);
                    flash(line,.241f,INK[i],cyclone,phi);
                }
            }
            // A fully bright blast needs the server release. A cancelled wind never reaches it.
            if(t<113)return;
            float shock=sat((t-113)/10),r=.53f+11.47f*s(Math.sqrt(shock)*1.57);
            flash(v(0,1.26,0),2.71f,0xfffcdf,fade,1.01f);
            ground(origin,r,1,0xffcb69,fade,.304f);
            ground(origin,.928f*r,1,0xfa9c5e,.908f*fade,.136f);
            int n=8+6*detail;
            for(int j=0;j<n;j++){
                float angle=PI2*j/n,roll=noise(131*j+4);
                float x=c(angle),z=s(angle),reach=r*(.5f+roll*.471f);
                var p=v(x*reach,.08+3*s(shock*Math.PI)*(.41+roll),z*reach);
                core(off(p,-.38*x,-.47,-.38*z),p,.065f,INK[j%count],.85f*fade);
                if(j<count){
                    var tail=off(origin,r*.53*c(j*PI2/count),.094,r*.53*s(j*PI2/count));
                    var lead=off(origin,r*c(j*PI2/count),.23f+shock*.47f,r*s(j*PI2/count));
                    core(tail,lead,.114f,INK[j],fade);
                    flash(lead,.258f,INK[j],fade,j+a);
                }
                if(detail>0)chip(p,.057f+roll*.084f,.126f+roll*.214f,a+roll,angle,0xe39955,.849f*fade);
            }
        }
    }
}
