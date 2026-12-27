package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.combat.HeavyStroke;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;
import static com.guoman.dimension.client.fx.Brush.*;

/** World-space secondary trails. All branches are seeded by a single hit, never by the render frame. */
final class Tempest {
    private static final Vec3 X=new Vec3(1,0,0),Y=new Vec3(0,1,0),Z=new Vec3(0,0,1);
    private static final double TURN=PI*2;
    private Tempest(){}
    private static boolean clear(Vec3 a,Vec3 b){return a.lengthSqr()>.19 && b.lengthSqr()>.19;}
    private static void light(Brush pen,Vec3 a,Vec3 b,double w,double taper,int c,double alpha){
        if(!clear(a,b)||alpha<.01)return;
        var n=a.cross(b).normalize();
        if(n.lengthSqr()<.001)n=X;
        pen.beam(a,b,n,n,w,taper,c,alpha);
    }
    private static void fork(Brush pen,Vec3 a,Vec3 b,double amount,int seed,int c,double alpha,boolean branches){
        var dir=b.subtract(a).normalize();
        Vec3 l=right(dir),u=l.cross(dir),tail=a;
        int n=branches?11:6;
        for(int i=1;i<=n;i++){
            double t=(double)i/n,phase=sin(t*PI);
            Vec3 d=rot(l,u,random(seed+i*29)*TURN);
            Vec3 v=a.lerp(b,t).add(d.scale(phase*amount*(.23+.82*random(seed+i))));
            light(pen,tail,v,.044*(1.21-.71*t),.042*(1.12-.73*t),c,alpha);
            if(branches&&(i==3||i==6)){
                Vec3 q=v.add(d.scale(amount*2.53)).add(dir.scale(amount*.83));
                light(pen,v,q,.021,.008,c,alpha*.72);
                light(pen,q,q.add(dir.scale(amount*1.83)),.009,0,c,alpha*.61);
            }
            tail=v;
        }
    }
    private static void wheel(Brush pen,Vec3 b,Vec3 x,Vec3 z,double radius,double spin,
                              int color,double width,double alpha,int count,int teeth){
        Vec3 last=null,n=null;
        double prior=0;
        for(int i=0;i<=count;i++){
            double t=1.*i/count;
            var dir=rot(x,z,t*TURN+spin);
            double edge=pow(.5-.5*cos(teeth*TURN*t),.43);
            Vec3 q=b.add(dir.scale(radius+width*.66*sin(t*TURN*teeth*2)));
            double w=width*edge;
            if(last!=null&&clear(last,q))pen.beam(last,q,n,dir,prior,w,color,alpha);
            n=dir;last=q;prior=w;
        }
    }
    static void burst(Brush pen,BladeSignal p,Vec3 b,double t,int q){
        int seed=p.variation(),fire=p.color(),spark=p.accent();
        double flash=pow(1-sat(t*2.9),1.8),fade=pow(1-t,1.28),travel=1-pow(1-t,4.3);
        Vec3 core=b.add(0,.15,0);
        Vec3 view=core.normalize(),dx=right(view),dy=dx.cross(view).normalize();
        double radius=p.scale()*(1-pow(1-sat(t*1.86),3));
        int steps=q==0?30:q==1?54:78;
        wheel(pen,core,X,Z,radius,.32+t*.51,fire,.115*fade,fade,steps,6);
        if(q>0){
            wheel(pen,b.add(0,.32+.31*t,0),X,Z,radius*.91,1-t*.75,0xff5126,.043,fade,steps,3);
            wheel(pen,core,dx,dy,radius*.67,1.44-t,spark,.065,fade*.85,steps,6);
            if(q==2)wheel(pen,core,dx,rot(dy,view,.97),radius*.74,.22+t,0xffdc69,.034,fade,steps,6);
        }
        if(t<.48){
            double forkLight=sat(1-t*2.14);
            int count=q==0?3:q==1?6:9;
            for(int j=0;j<count;j++){
                var v=rot(X,Z,TURN*j/count+.12*random(seed+j));
                var dest=core.add(v.scale(radius*(.70+.30*random(seed+j*53))));
                dest=dest.add(0,.21+.48*random(seed+j*32),0);
                fork(pen,core,dest,.35,seed+j*99,spark,forkLight,q>0&&j%2==1);
            }
            // Upward discharge, with a delayed return stroke.
            for(int i=0;i<=(q==2?2:0);i++){
                double k=i==0?1:.55;
                Vec3 top=b.add((i-1)*.64,(3.7+1.8*travel)*k,.13*i);
                fork(pen,top,core,.63,seed+i*617+(t>.21?71:0),i==0?0xd5f6ff:spark,
                        forkLight*(.66+.34*cos(26*t)),true);
            }
        }
        for(int j=0;j<(q==0?14:q==1?34:54);j++){
            double v=random(seed+j*31),w=random(seed+j*23+32);
            Vec3 d=rot(X,Z,j*2.39996+v);
            double rad=(.68+v*2.53)*travel;
            double height=(.55+2.66*w)*travel-t*t*(1.66+2.82*w);
            if(height<0)continue;
            Vec3 head=core.add(d.scale(rad)).add(0,height,0);
            Vec3 tail=head.add(d.scale(-(.29+.59*v)*fade)).add(0,-.77*fade*w+.62*t,0);
            int tint=j%4==1?spark:j%3==0?0xff5420:0xffc33d;
            light(pen,tail,head,.007,(.049+.05*v)*fade,tint,fade);
            if(q>0&&j%3==0)light(pen,head.add(d.scale(-.12)),head.add(d.scale(.13)),.032,.001,0xffe597,fade);
        }
        // Flame tongues are pieces of a rising corona, with clear space between them.
        for(int j=0;j<(q==0?5:12);j++){
            double v=random(seed+j*7),phase=j*2.399963+v;
            Vec3 dir=rot(X,Z,phase+t*.96);
            var base=core.add(dir.scale(.22+travel*1.31));
            double h=(1.24+1.58*v)*fade;
            var mid=base.add(dir.scale(.33*h)).add(0,.49*h,0);
            var top=mid.add(rot(X,Z,phase+.59).scale(.16*h)).add(0,h*.53,0);
            double width=(.13+.17*v)*fade;
            light(pen,base,mid,width*.42,width,0xf84b17,fade*.85);
            light(pen,mid,top,width,0,0xffb62e,fade*.9);
        }
        for(int j=0;j<8&&flash>.02;j++){
            var d=rot(dx,dy,(j+.06)*TURN/8);
            light(pen,core,core.add(d.scale((j%2==0?3.4:1.6)*sqrt(flash))),
                    flash*.29,0,j%2==0?0xffea9c:spark,flash);
        }
    }

    static void strike(Brush pen,BladeSignal p,Vec3 a,Vec3 b,Vec3 f,Vec3 r,Vec3 u,double t,int q){
        var move=HeavyStroke.forClip(p.variation());
        if(move==null)return;
        double length=a.distanceTo(b);
        if(length<.16)return;
        double travel=1-pow(1-t,3.4),fade=pow(1-t,1.4);
        int main=p.color(),second=mix(main,0xfff1ad,.60);
        boolean thrust=move.motion.style()==com.guoman.dimension.volumes.qixia.combat.QixiaMotion.Style.THRUST;
        boolean plunge=move==HeavyStroke.Move.POLE||move==HeavyStroke.Move.AXE||move==HeavyStroke.Move.BOLT;
        if(thrust||move==HeavyStroke.Move.METEOR){
            Vec3 end=a.lerp(b,sat(.81+1.4*t));
            for(int i=0;i<(q==0?1:3);i++){
                double theta=TURN*i/3+t*PI;
                Vec3 last=null;
                for(int j=0;j<=19;j++){
                    double v=j/19d;
                    var dir=rot(r,u,theta+v*5.6);
                    var h=a.lerp(end,.21+.79*v).add(dir.scale((.13+.19*travel)*sin(v*PI)));
                    if(last!=null)light(pen,last,h,.032*fade,.029*fade,i==0?second:main,fade);
                    last=h;
                }
            }
            wheel(pen,end,r,u,.21+.66*travel,2*t,main,.074*fade,fade,30,3);
            if(!thrust&&q>0)for(int i=0;i<5;i++)
                light(pen,b,b.add(rot(r,u,i*TURN/5+.2).scale(1.16*travel)),.066*fade,0,0xff9255,fade);
            return;
        }
        double bank=switch(move){
            case STAFF->.065;case WIND->-.2;case VIOLET->-.91;case RAIN->.19;case CRIMSON->.62;
            case AXE->1.14;case SABER->-.6;default->PI*.5;
        };
        double span=plunge?1.83:move==HeavyStroke.Move.STAFF||move==HeavyStroke.Move.WIND?2.94:2.15;
        Vec3 across=rot(r,u,bank);
        int trails=q==0?1:q==1?2:3;
        int count=q==0?14:32;
        for(int j=0;j<trails;j++){
            Vec3 prev=null,normal=null;
            double width=0;
            for(int k=0;k<=count;k++){
                double v=k/(double)count,theta=(.54-v)*span-.10*travel;
                var n=rot(f,across,theta);
                double rad=length*(.62+.32*travel-.085*j);
                Vec3 point=a.add(n.scale(rad)).add(u.scale((j-1)*.082+.09*sin(v*TAU)));
                double w=(j==0?.19:.051)*pow(sin(PI*v),.67)*fade;
                if(prev!=null&&clear(prev,point)){
                    pen.beam(prev,point,normal,n,width,w,j==1?second:main,fade);
                    if(j==0&&k%3==1)light(pen,point,point.add(n.scale(w*2.66)).add(u.scale(.15)),w*.28,0,second,fade);
                }
                width=w;normal=n;prev=point;
            }
        }
        if(plunge){
            Vec3 floor=a.lerp(b,.83).add(0,-1.06,0);
            wheel(pen,floor,X,Z,1.34*travel,.62+t,second,.065*fade,fade,36,6);
            for(int k=0;k<(q==0?2:5);k++){
                var top=floor.add(rot(X,Z,TURN*k/5+.31).scale(.97)).add(0,travel*(1.38+random(k)*1.82),0);
                if(move==HeavyStroke.Move.BOLT)fork(pen,top,floor,.33,k,main,fade,false);
                else light(pen,floor,top,.11*fade,0,main,fade);
            }
        }
    }

    static void gather(Brush pen,Vec3 center,Vec3 r,double t,int tint,int light,double scale,int q){
        double fade=sat(t*5), pulse=.71+.22*cos(t*PI*5);
        var b=center.add(0,-.80,0);
        wheel(pen,b,X,Z,(.81+.39*t)*scale,2*t,tint,.023+.018*pulse,fade,36,6);
        if(q>0)wheel(pen,b.add(0,.05,0),X,Z,.70*scale,-2.6*t,light,.013,fade*.71,30,3);
        int n=q==0?2:q==1?3:5;
        for(int i=0;i<n;i++){
            Vec3 last=null;
            for(int j=0;j<=14;j++){
                double v=j/14.,u=(v+t*1.7+i*.32)%1;
                double theta=i*TURN/n+3.9*v+5.1*t;
                var axis=rot(X,Z,theta);
                double radius=(.85-.61*v)*scale*(1.17-t*.26);
                Vec3 next=b.add(axis.scale(radius)).add(0,.04+v*(1.64-.42*t),0);
                if(last!=null)light(pen,last,next,.014*(1-u),.036*pow(sin(v*PI),.84),
                        i%2==0?tint:light,fade*(.40+.60*t));
                last=next;
            }
        }
        // Pressing inward at the last beat distinguishes an impending release from recovery.
        if(t>.55)for(int i=0;i<7;i++){
            var dir=rot(r,Y,TURN*i/7+.24*t);
            double d=.18+(1-t)*2.5;
            light(pen,center.add(dir.scale(d+.35)),center.add(dir.scale(d)),0,.028,light,sat((t-.55)*3));
        }
    }
}
