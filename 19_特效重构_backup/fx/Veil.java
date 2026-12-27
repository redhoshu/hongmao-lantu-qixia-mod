package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.fx.*;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;
import static com.guoman.dimension.client.fx.Brush.*;

/** Local-space sword forms. All geometry is ephemeral; summoned blades cannot damage or drop. */
final class Veil {
    private final Brush brush;
    private final Vec3 a,b,f,r,u,axis;
    private final int q,seed;
    private final boolean coil,near;
    private final double t,s,fade,front,tail,angle;
    private final InkPath form;
    private static final int[] SPECTRUM={0xff5126,0x43caff,0xc866ff,0x93f8fd,0xffae28,0x4e79ff,0x85ef35};
    private static final InkPath[] FORMS=InkPath.values();
    private static final double TAU=2*PI;
    static InkPath resolve(int rgb){
        for(var v:FORMS)if(v.tint==rgb)return v;
        return InkPath.CHORUS;
    }
    Veil(Brush brush,BladeSignal signal,Vec3 start,Vec3 end,Vec3 forward,Vec3 side,Vec3 up,double time,int quality){
        this.brush=brush;a=start;b=end;axis=b.subtract(a);f=forward;r=side;u=up;
        near=a.lengthSqr()<1.08;
        coil=signal.kind()==BladeSignal.FOCUS;
        form=resolve(signal.color()&0xffffff);seed=signal.variation();
        q=b.lengthSqr()>576?0:quality;
        t=sat(time);angle=(seed&31)*.19635;
        s=Math.clamp(signal.scale(),.72,1.23)*(near?.71:1);
        fade=(coil?.28+.72*t:1-smooth(.52,1,t))*(near?.82:1);
        front=coil?0:1-pow(1-sat(t*2.25+.018),2);
        tail=coil?0:smooth(.26,.98,t);
    }
    private static double smooth(double x,double y,double t){
        double w=sat((t-x)/(y-x));return w*w*(3-2*w);
    }
    private Vec3 at(double v){return a.add(axis.scale(v));}
    private Vec3 side(Vec3 p,Vec3 dir){
        Vec3 n=p.cross(dir);return n.lengthSqr()<1.e-7?r:n.normalize();
    }
    private void stroke(Vec3 x,Vec3 y,double w,double v,int color,double opacity){
        if(opacity<=.003||min(x.lengthSqr(),y.lengthSqr())<.36||x.dot(y)<0)return;
        Vec3 n=side(x,y.subtract(x));
        brush.beam(x,y,n,n,s*w,s*v,color,opacity*fade);
    }
    private void solid(Vec3 x,Vec3 y,Vec3 n,double w,double v,int color,double alpha){
        if(min(x.lengthSqr(),y.lengthSqr())<.36||x.dot(y)<0)return;
        brush.strip(x,y,n,n,w*s,v*s,color,alpha*fade);
    }
    // A soft stepped nimbus fades to the scene instead of washing out the whole display.
    private void nimbus(Vec3 center,double radius,int color,double gain){
        if(q==0||center.lengthSqr()<1.7)return;
        Vec3 x=right(center.normalize()),y=x.cross(center.normalize()).normalize();
        int n=q==1?3:6;
        for(int j=0;j<n;j++){
            double h=(1-j/(double)n)*radius*s;
            for(int k=0;k<10;k++){
                double w=(k+.5)*TAU/10;
                Vec3 d=rot(x,y,w),e=rot(x,y,w+PI/2);
                brush.strip(center,center.add(d.scale(h)),e,e,0,h*.326,color,(9+6*j)*gain*fade);
            }
        }
    }
    private void star(Vec3 p,double size,int color){
        if(p.lengthSqr()<.72)return;
        Vec3 x=right(p.normalize()),y=x.cross(p.normalize()).normalize();
        for(int j=0;j<4;j++){
            Vec3 d=rot(x,y,.27+j*PI*.5);
            stroke(p,p.add(d.scale(size*s*(j%2==0?1:.63))),size*.141,0,color,1);
        }
    }
    private void curve(Vec3 center,Vec3 x,Vec3 y,double radius,double start,double span,int tint,double width,double value){
        int count=8+q*6;
        Vec3 p=null,normal=null;double w=0;
        for(int i=0;i<=count;i++){
            double v=i/(double)count;
            var head=center.add(rot(x,y,start+span*v).scale(s*radius*(.69+.31*v)));
            double next=width*pow(max(0,sin(PI*v)),.68)*(.43+.76*v);
            Vec3 tangent=rot(x,y,start+span*v+PI/2).scale((.69+.31*v)*span)
                    .add(rot(x,y,start+span*v).scale(.31));
            Vec3 n=side(head,tangent);
            if(normal!=null && n.dot(normal)<0)n=n.scale(-1);
            if(i>0&&min(p.lengthSqr(),head.lengthSqr())>.36&&p.dot(head)>0)
                brush.beam(p,head,normal,n,w*s,next*s,tint,value*fade);
            p=head;w=next;normal=n;
        }
    }
    void draw(){
        if(fade<.005)return;
        if(coil&&!near){
            nimbus(a.add(u.scale(.38)),1.26,form.tint,.48+t*.23);
            for(int i=0;i<4+q*5;i++){
                double v=(t*1.6+random(i+seed))%1;
                Vec3 ray=rot(r,f,i*2.4+v*1.8);
                Vec3 pos=a.add(ray.scale((1.35-v)*s)).add(u.scale((v-.46)*2.1));
                stroke(pos,pos.add(u.scale(.14)).subtract(ray.scale(.15)),.003,.024,form.light,sin(PI*v));
            }
        }
        switch(form){
            case FIRE -> phoenix();
            case ICE -> blossom();
            case PURPLE -> violet();
            case THUNDER -> hammer();
            case RAIN -> swords();
            case FLASH -> lightning();
            case WIND -> music();
            case SHADOW -> eclipse();
            case CHORUS -> union();
        }
        if(!coil&&front>.15&&t<.69){
            Vec3 p=at(front);
            nimbus(p,.8,form.light,.68);
            if(q>0)star(p,.27*(1-t),form.light);
        }
    }

    // A vertical coil opens into a hollow, advancing gold and vermilion helix.
    private void phoenix(){
        double turn=(coil?t-1:t*1.56)*TAU+angle;
        if(!near){
            Vec3 mid=a.add(u.scale(.18*s));
            for(int i=0;i<=q;i++){
                curve(mid,rot(r,f,.38*i),u,1.17+.16*i,turn+2.3*i,4.66,
                    i==0?0xff6822:0xffcc44,.080-i*.014,coil?.40+.48*t:max(0,1-2.45*t));
            }
            if(coil)star(mid.add(u.scale(1.16*s)),.24+.19*t,0xffdc70);
        }
        if(coil)return;
        for(int j=0;j<2+q;j++){
            Vec3 old=null;double w=0;Vec3 norm=null;
            int n=13+q*8;
            for(int i=0;i<=n;i++){
                double z=i/(double)n,v=tail+(front-tail)*z;
                double th=turn+2.4*PI*v+TAU*j/(2+q);
                double rad=(.12+pow(1-z,.75)*.77+.34*sin(PI*z))*s;
                Vec3 p=at(v).add(rot(r,u,th).scale(rad)).add(f.scale(.38*(1-z)));
                double h=(.01+.105*sin(PI*z))*(j==0?1:.66);
                Vec3 nrm=side(p,axis.add(rot(r,u,th+PI/2).scale(rad*2.4*PI)));
                if(norm!=null&&norm.dot(nrm)<0)nrm=nrm.scale(-1);
                if(i>0&&min(old.lengthSqr(),p.lengthSqr())>.36&&old.dot(p)>0)
                    brush.beam(old,p,norm,nrm,w*s,h*s,j==0?0xff4612:j==1?0xffc11d:0xff8621,fade);
                norm=nrm;
                if(q==2&&i%4==0)stroke(p,p.add(rot(r,u,th+.36).scale(.24)).subtract(f.scale(.34)),.044,0,0xffd14e,.85);
                old=p;w=h;
            }
        }
    }
    private void leaf(Vec3 p,double phi,double size,int tint){
        Vec3 x=right(p.normalize()),y=x.cross(p.normalize()).normalize();
        Vec3 d=rot(x,y,phi),n=rot(x,y,phi+PI/2);
        Vec3 tail=p.subtract(d.scale(size*.84)),tip=p.add(d.scale(size*.91)).add(n.scale(size*.18));
        solid(tail,p,n,0,size*.52,tint,242);
        solid(p,tip,n,size*.52,.04*size,mix(tint,0xfff7f3,.44),250);
        if(q==2)solid(tail,tip,n,.08*size,0,0xffedf8,216);
    }
    private void blossom(){
        double clock=coil?t-1:t*1.6;
        int count=coil?10+q*9:16+q*28;
        for(int j=0;j<count;j++){
            double z=random(j*13+seed),h=random(j*17+seed);
            double v=tail+(front-tail)*z;
            double theta=clock*5+j%2*PI+z*PI*1.25;
            double dist=coil?1.32-.45*t:.13+sin(PI*z)*.55;
            Vec3 p=at(v).add(rot(r,u,theta).scale(dist*s)).add(rot(r,f,j*2.4).scale((h-.5)*.94*s))
                .add(u.scale((coil?z*1.75-.63:.6*(h-.46)+.95*pow(z,4)-t*t*.6)*s));
            if(j%6==2&&q==2)star(p,.092,0xffdbef);
            else leaf(p,theta+5*h+clock*4,(.07+.104*h)*s,j%3==0?0xff579a:j%3==1?0xffb5db:0xff8bbf);
        }
        if(coil)return;
        for(int j=0;j<2;j++){
            Vec3 p=at(tail);
            for(int i=1;i<=18;i++){
                double z=i/18.;
                Vec3 h=at(tail+(front-tail)*z).add(rot(r,u,clock*5+j*PI+z*PI*1.25).scale(.6*sin(PI*z)*s));
                stroke(p,h,.023,.019,j==0?0x48eefe:0xff85c6,.85);
                p=h;
            }
        }
        Vec3 head=at(front);
        for(int k=-1;k<=1;k+=2){
            for(int i=0;i<3+q;i++){
                Vec3 wing=r.scale(k*(.85-i*.114)).add(u.scale(.64+.25*sin(9*t)-.21*i));
                Vec3 tip=head.add(wing.scale(s)).subtract(f.scale(.41+.094*i));
                stroke(head,tip,.074,0,i%2==0?0xff69b1:0xffbdda,1);
                leaf(tip,k*1.14,.104,0xff87c9);
            }
        }
    }
    private void violet(){
        double theta=coil?-.13:.18+smooth(0,.43,t)*2.43;
        Vec3 hand=a.add(u.scale(.31)),edge=rot(u,f,theta),tip=hand.add(edge.scale(s*1.85));
        if(!near){
            stroke(hand,tip,.13,.012,0x9d38ff,1);
            star(tip,.39,0xffa8ff);
            for(int j=0;j<2+q*2;j++){
                Vec3 x=rot(r,f,TAU*j/(2+q*2)+t*2);
                Vec3 p=hand.add(x.scale(1.07));
                for(int i=1;i<=9;i++){
                    double z=i/9.;
                    Vec3 h=hand.add(edge.scale(z*1.85*s)).add(x.scale((1-z)*(1-z)*1.07));
                    stroke(p,h,.013,.027,0xe385ff,.82);
                    p=h;
                }
            }
        }
        if(coil)return;
        // Release the overhand cut into the crescent, leaving a taper from the sword tip.
        stroke(tip,at(front),.019,.071,0xd284ff,.72);
        for(int i=-1;i<=1;i++){
            Vec3 center=at(front).subtract(f.scale(.45));
            curve(center.add(r.scale(i*.17)),u,f,1.6,.14+t*1.53,2.26,i==0?0xd546ff:0x7038ea,i==0?.168:.044,1);
        }
        for(int j=0;j<5+q*4;j++){
            double h=random(seed+j);
            Vec3 p=at(tail+(front-tail)*h).add(rot(u,r,j*2.4).scale(.19+.65*h));
            stroke(p,p.subtract(f.scale(.26+.91*h)),.03,0,0xe086ff,.8);
        }
    }
    private void hammer(){
        double v=coil?0:front;
        Vec3 center=at(v).add(u.scale((coil?.12+.86*t:1.4*(1-v)-.58*v)*s));
        for(int i=0;i<2+q;i++){
            Vec3 side=rot(f,r,.3*(i-1));
            curve(center,side,u,1.1+.094*i,1.7-(coil?t-1:t*3)*3+i*.15,-3.58,
                i%2==0?0xff8b0e:0xffc529,.11-i*.015,1);
        }
        if(coil)return;
        for(int j=-1;j<=1;j++){
            Vec3 base=a.add(u.scale(.43+j*.13));
            stroke(base,center,.007,.041,0xffac23,.81);
        }
        if(t<.26)return;
        double dt=(t-.26)/.74,force=1-pow(1-dt,4);
        Vec3 ground=b.add(0,-.65,0);
        for(int j=0;j<=q;j++)
            curve(ground.add(0,.08*j,0),r,f,(.45+force*1.85)*(1-.19*j),angle+j,5.82,
                j%2==0?0xffbc46:0xff7511,.085,1-dt);
        for(int j=0;j<8+q*7;j++){
            double h=random(j+seed);
            Vec3 n=rot(r,f,j*2.4);
            Vec3 pos=ground.add(n.scale(force*(.38+h*1.46))).add(0,dt*(1-dt)*(2+3.7*h),0);
            solid(pos,pos.add(n.scale(.089)).add(0,.12,0),rot(n,u,dt*6),.083,.05,0x92603e,231);
            stroke(pos,pos.subtract(n.scale(.31)).add(0,-.24,0),.04,0,0xffb21a,.84);
        }
    }

    private void flyingBlade(Vec3 p,Vec3 d,double length,int tint){
        Vec3 x=side(p,d);
        Vec3 pommel=p.subtract(d.scale(.26*length)),tip=p.add(d.scale(length));
        Vec3 base=tip.subtract(d.scale(.26*length));
        solid(pommel,p,x,.027,.036,0x272446,255);
        solid(p,p.add(d.scale(.07)),x,.17,.13,0xffbc56,250);
        solid(p.add(d.scale(.04)),base,x,.074,.058,0x7cf9ff,247);
        solid(base,tip,x,.058,0,0xfdfaff,255);
        stroke(p.add(d.scale(.05)),tip,.034,.009,tint,1);
        if(q>0)star(pommel,.098,tint);
    }
    private void swords(){
        int n=q==0?3:7;
        Vec3 center=a.subtract(f.scale(.24)).add(u.scale(.06));
        // Tilt the fan toward a side view as well, so the handles remain legible in a duel.
        Vec3 wide=near?r:right(new Vec3(a.x,0,a.z).normalize());
        if(wide.dot(r)<0)wide=wide.scale(-1);
        for(int j=0;j<n;j++){
            double x=2.*j/(n-1)-1;
            Vec3 out=rot(u,wide,1.13*x);
            double z=coil?0:smooth(.087*abs(x),.43+.18*abs(x),t);
            Vec3 origin=center.add(out.scale((1.67+.10*cos(t*5+x*3))*s));
            Vec3 tip=b.add(r.scale(x*.38)).add(u.scale(.21*abs(x)));
            Vec3 mid=origin.lerp(tip,z).add(u.scale(0.84*sin(PI*z)));
            Vec3 d=out.scale(z-1).add(f.scale(z*1.4)).add(u.scale(-pow(z,2)*.7)).normalize();
            if(z<.99&&(!near||z>.13)){
                nimbus(mid,.36,0x7498ff,.71);
                flyingBlade(mid,d,.91*s,0x62deff);
            }
            if(z>.01){
                double v=max(0,z-.38);
                Vec3 last=origin.lerp(tip,v).add(u.scale(0.84*sin(PI*v)));
                stroke(last,mid,.003,.038,0x81ddff,.95);
                if(z>.74)star(tip,.23,0x87e9ff);
            }
        }
        if(!near&&t<.6){
            curve(center,wide,u,1.8,.21,2.72,0xd9a2ff,.029,.77);
            curve(center,wide,u,1.66,.47,2.22,0x55caff,.021,.65);
        }
    }
    private void bolt(Vec3 p,Vec3 h,int pieces,int key,double w,int tint){
        Vec3 old=p;
        for(int k=1;k<=pieces;k++){
            double v=k/(double)pieces;
            Vec3 next=p.lerp(h,v);
            if(k!=pieces){
                double dy=(random(key+k*17)-.5)*.52;
                next=next.add(r.scale(dy)).add(u.scale((random(key+k*59)-.5)*.35))
                        .add(f.scale((random(key+k*7)-.5)*.3));
            }
            stroke(old,next,w*(1-.42*v),w*(1-.53*v),tint,1);
            if(q>0&&k%4==2){
                Vec3 tip=next.add(r.scale(random(key+k)-.5)).add(u.scale(.34));
                stroke(next,tip,.017,.011,tint,.87);
                stroke(tip,tip.add(f.scale(.31)).add(u.scale(.21)),.011,0,0x61b3ff,.84);
            }
            old=next;
        }
    }
    private void lightning(){
        int key=seed+(int)(t*9)*311;
        if(!near){
            int n=3+q*2;
            for(int i=0;i<n;i++){
                Vec3 top=a.add(rot(r,f,i*2.4+angle).scale(.65+random(seed+i)*1.73))
                           .add(0,1.9+random(i+seed*2)*1.44,0);
                bolt(a.add(u.scale(.27)),top,6,key+i*59,i%2==0?.049:.027,0x315aff);
            }
            curve(a,r,f,.85,5*t,4.51,0x437aff,.046,.89);
        }
        if(coil)return;
        for(int j=0;j<=q;j++){
            Vec3 shift=rot(r,u,j*2.4).scale(.36);
            bolt(at(tail).add(shift),at(front),11+q*3,key+j*71,j==0?.081:.031,j==0?0x355eff:0x538dff);
        }
        if(front>.83){
            bolt(b.add(0,3.84,0),b,11,key+61,.075,0x346aff);
            star(b,.77,0xabf9ff);
        }
    }
    private void music(){
        if(!near){
            Vec3 x=rot(r,f,.52),height=a.add(u.scale(-.12+.06*sin(7*t))).add(f.scale(.46));
            Vec3 l=height.add(x.scale(-.95)),h=height.add(x.scale(.95));
            solid(l,h,u,.116,.1,0x153d37,226);
            solid(l.subtract(x.scale(.014)),l.add(x.scale(.086)),u,.16,.16,0xf0bf5a,248);
            solid(h.subtract(x.scale(.086)),h,u,.15,.15,0xf0bf5a,248);
            for(int i=-3;i<=3;i++){
                Vec3 shift=u.scale(i*.027);
                stroke(l.add(shift),h.add(shift),.004,.004,0xf6ffc2,.91);
            }
        }
        int n=coil?2:3+q;
        for(int j=0;j<n;j++){
            double v=coil?0:tail+(front-tail)*j/(n-1.);
            double phi=(coil?t-1:t*1.34)*TAU+angle+j*1.17;
            double rad=(coil?.98:.73+.54*v)+.15*cos(phi);
            curve(at(v),rot(r,f,.39*sin(phi)),u,rad,phi,5.13,
                j%2==0?0x87e332:0xc8ff72,j%2==0?.072:.037,.96);
        }
        for(int i=0;i<4+q*7;i++){
            double z=random(seed+i);
            Vec3 p=at(tail+(front-tail)*z).add(rot(r,u,8*t+2.4*i).scale((.83+.6*z)*s));
            leaf(p,2.4*i+8*t,.113,i%2==0?0x68bd31:0xc6f746);
        }
    }
    private void eclipse(){
        double spin=angle+TAU*(coil?t-1:t);
        for(int j=0;j<3;j++){
            Vec3 p=at(j==0?front:j==1?(tail+front)*.5:tail);
            double phi=spin+j*TAU/3;
            curve(p,r,u,1.27,phi,2.86,0x53114d,.176,1);
            curve(p,r,u,1.41,phi,2.95,0xff235f,.056,1);
            for(int k=0;k<2+q;k++){
                Vec3 d=rot(r,u,phi+k*.39);
                Vec3 pos=p.add(d.scale(1.28*s));
                stroke(pos,pos.add(d.scale(.34)).add(f.scale(.43)),.095,0,0xfa2576,.91);
            }
        }
        if(!coil)bolt(at(tail),at(front),12,seed+(int)(t*7),.064,0xb048ed);
    }
    private void union(){
        for(int j=0;j<7;j++){
            double y=j*TAU/7+angle;
            Vec3 dir=rot(r,u,y+3*t);
            if(!near&&t<.57)flyingBlade(a.add(dir.scale(1.1*s)),dir,.55,SPECTRUM[j]);
            if(coil)continue;
            Vec3 old=null;
            for(int i=0;i<=10+q*4;i++){
                double z=i/(10.+q*4);
                Vec3 pos=at(tail+(front-tail)*z).add(rot(r,u,y+3*t+z*3.1).scale((1-z)*1.04*s));
                if(old!=null)stroke(old,pos,.035,.045,SPECTRUM[j],1);
                old=pos;
            }
        }
        if(!coil)stroke(at(tail),at(front),.06,.115,0xffd875,1);
    }

    // A deliberately small, family-specific accent on each ordinary melee swing.
    static void accent(Brush brush,Vec3 pos,Vec3 normal,Vec3 axis,int tint,int step,double t,double w,int seed){
        if(w<.028||pos.lengthSqr()<.63)return;
        InkPath path=resolve(tint);
        double z=random(seed+step*9);
        Vec3 p=pos.add(normal.scale(.11+.14*z));
        Vec3 x=right(p.normalize()),y=x.cross(p.normalize()).normalize();
        double alpha=204*(1-t);
        if(path==InkPath.ICE||path==InkPath.WIND){
            Vec3 d=rot(x,y,z*6+t*3).scale(.079),n=rot(x,y,z*6+t*3+PI/2);
            brush.strip(p.subtract(d),p,n,n,0,.046,path==InkPath.ICE?0xff86c4:0x97e741,alpha);
            brush.strip(p,p.add(d),n,n,.046,0,path==InkPath.ICE?0xffdae7:0xdeff95,alpha);
        }else if(path==InkPath.FLASH){
            Vec3 knee=p.add(axis.scale(.11)).add(normal.scale(.14));
            brush.beam(pos,knee,x,x,.016,.014,tint,1-t);
            brush.beam(knee,p.add(normal.scale(.22)),x,x,.014,0,tint,1-t);
        }else{
            brush.beam(p,p.add(normal.scale(.13+.13*z)).add(axis.scale(.12)),x,x,.028,0,path.light,1-t);
        }
    }
}
