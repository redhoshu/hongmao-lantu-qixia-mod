package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.fx.*;
import static com.guoman.dimension.volumes.qixia.fx.BladeSignal.*;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import static java.lang.Math.*;

/** Tapered coloured strips, split-tip sparks and angular flying brush strokes.
 * Inputs are projected only after subtracting the eye, to retain precision far from spawn. */
public final class Brush {
    private static final Vec3 Y=new Vec3(0,1,0), X=new Vec3(1,0,0), Z=new Vec3(0,0,1);
    private static final double TAU=PI*2;
    private final VertexConsumer out;
    private final Matrix4f matrix;
    private final Vec3 camera;
    private final int quality;
    private final double intensity;
    private int vertices;
    public Brush(VertexConsumer out,Matrix4f matrix,Vec3 camera,int quality){
        this.out=out;this.matrix=matrix;this.camera=camera;
        this.quality=quality;intensity=quality==0?.64:quality==1?.85:1;
    }
    public int vertices(){return vertices;}
    static double sat(double x){return min(1,max(0,x));}
    static int mix(int a,int b,double t){
        int r=(int)(((a>>>16)&255)*(1-t)+((b>>>16)&255)*t);
        int g=(int)(((a>>>8)&255)*(1-t)+((b>>>8)&255)*t);
        return (r<<16)|(g<<8)|(int)((a&255)*(1-t)+(b&255)*t);
    }
    private void pt(Vec3 p,Vec3 n,double offset,int color){
        out.addVertex(matrix,(float)(p.x+n.x*offset),(float)(p.y+n.y*offset),(float)(p.z+n.z*offset)).setColor(color);
        vertices++;
    }
    public void strip(Vec3 a,Vec3 b,Vec3 x,Vec3 y,double w,double v,int rgb,double alpha){
        if(alpha<1||vertices>114000)return;
        int color=((int)min(255,alpha*intensity)<<24)|(rgb&0xffffff);
        pt(a,x,-w,color);pt(a,x,w,color);pt(b,y,v,color);pt(b,y,-v,color);
    }
    public void beam(Vec3 a,Vec3 b,Vec3 n,Vec3 m,double w,double v,int rgb,double fade){
        if(quality>0)strip(a,b,n,m,w*2.3,v*2.3,rgb,40*fade);
        strip(a,b,n,m,w,v,rgb,190*fade);
        strip(a,b,n,m,w*.33,v*.33,mix(rgb,0xfffbee,.86),248*fade);
    }
    static Vec3 right(Vec3 d){
        Vec3 r=d.cross(Y);return r.lengthSqr()<1.e-5?X:r.normalize();
    }
    private Vec3 across(Vec3 a,Vec3 d){
        Vec3 normal=a.cross(d);
        return normal.lengthSqr()<1.e-6?right(d):normal.normalize();
    }
    static Vec3 rot(Vec3 a,Vec3 b,double theta){return a.scale(cos(theta)).add(b.scale(sin(theta)));}
    static double random(int i){
        int n=i*0x1f1f1f1f+0x45d9f3b;n=(n^(n>>>16))*0x45d9f3b;n^=n>>>16;
        return (n&0xffff)/65535.;
    }
    // Sound fronts are cut from short nested arcs. A leaf is two tapered, twisting facets.
    private void strings(Vec3 a,Vec3 b,Vec3 f,Vec3 r,Vec3 up,BladeSignal p,double t){
        boolean calm=p.variation()>=16;
        double phase=p.variation()%8,fade=sin(PI*sqrt(t));
        int rings=quality==0?1:3,segments=quality==0?18:38;
        for(int l=0;l<rings;l++){
            double q=sat(t*1.12-.071*l);
            if(q<=0)continue;
            Vec3 center=calm?a.add(0,-.69+q*.35+l*.12,0):a.lerp(b,q);
            double radius=calm?.37+4.48*q:.18+q*1.55;
            Vec3 east=calm?X:r, north=calm?Z:up;
            Vec3 prev=null,axis=null;
            for(int k=0;k<=segments;k++){
                double theta=TAU*k/segments+.14*phase+q*1.67+l*.34;
                Vec3 rim=rot(east,north,theta);
                Vec3 v=center.add(rim.scale(radius*(1+.06*sin(theta*3+q*5)))).add(0,.065*cos(4*theta+q*5),0);
                if(k>0){
                    double w=(.014+.011*(1+sin(theta*2+q*4)))*(1-.15*l);
                    beam(prev,v,axis,rim,w,w,l==1?p.accent():p.color(),fade*(.93-.17*l));
                    if(l==0 && quality>0 && k%4==1){
                        Vec3 d=rot(east,north,theta+1.52);
                        Vec3 edge=v.add(rim.scale(.1+.12*sin(k+t*7))).add(0,.22*t,0);
                        Vec3 longTip=edge.add(d.scale(.24)).add(0,-.085,0);
                        Vec3 mid=edge.lerp(longTip,.43).add(rim.scale(.031));
                        strip(edge,mid,rim,rim,.001,.052,0xbef95b,227*fade);
                        strip(mid,longTip,rim,rim,.052,.001,0x35bd79,206*fade);
                    }
                }
                prev=v;axis=rim;
            }
        }
    }
    public void paint(BladeSignal p,double t){
        Vec3 a=p.start().subtract(camera),b=p.end().subtract(camera);
        if(b.lengthSqr()<.075 && p.kind()!=SEAL && p.kind()!=WALL)return;
        Vec3 axis=b.subtract(a);
        Vec3 f=axis.lengthSqr()>.001?axis.normalize():b.normalize();
        Vec3 r=right(f),u=r.cross(f).normalize();
        int c=p.color()&0xffffff,k=p.accent()&0xffffff,seed=p.variation();
        double size=min(1.6,p.scale()), fade=sat((1-t)*2);
        switch(p.kind()){
            case HEAVY -> Tempest.strike(this,p,a,b,f,r,u,t,quality);
            case THUNDERBOMB -> Tempest.burst(this,p,b,t,quality);
            case STRINGS -> strings(a,b,f,r,u,p,t);
            case CUT,ARC -> sweep(a,b,f,r,u,p,t);
            case HIT,BIND,BLOCK,CRUSH -> impact(b,f,r,u,t,c,k,seed,size,p.kind());
            case SEAL,WALL,RISE -> {
                boolean vertical=p.kind()==RISE;
                double rad=p.scale()*(seed<0?.25+.75*(1-pow(1-t,3)):.98+.02*t);
                Vec3 left=vertical?right(b.normalize()):X,up=vertical?Y:Z;
                orbit(b,left,up,rad,t*.55,c,fade,.022+.014*min(rad,1),true);
                if(quality>0)orbit(b,left,up,rad*.91,-t*.83,mix(k,c,.57),fade*.79,.018,false);
                if(p.kind()==WALL)for(int j=0;j<10;j++){
                    Vec3 corner=b.add(rot(left,up,j*TAU/10+.55*t).scale(rad));
                    strip(corner,corner.add(0,1.6*fade,0),X,Z,.078,.015,c,119*fade);
                }
            }
            case FOCUS,HALO,FADE -> {
                if(p.kind()==FOCUS && p.actor()>=0){
                    new Veil(this,p,a,b,f,r,u,t,quality).draw();
                    if(p.target()==-4)Tempest.gather(this,a,r,t,c,k,p.scale(),quality);
                    if(a.lengthSqr()>1.32)charging(a,f,r,u,Veil.resolve(c),t,p.variation());
                    return;
                }
                Vec3 n=b.normalize(),sx=right(n),sy=sx.cross(n).normalize();
                double rad=(p.kind()==FOCUS?.86*(1-t)+.07:p.kind()==HALO?.17+t*.31:.22+t*.72)*min(p.scale(),3);
                int count=quality==0?3:7;
                for(int i=0;i<count;i++){
                    var d=rot(sx,sy,i*TAU/count+3*t);
                    var pos=b.add(d.scale(rad));
                    strip(pos,pos.add(d.scale(.09)).add(sy.scale(.12)),sy,sx,.027,.002,i%2==0?c:k,228*fade);
                }
                if(p.kind()!=FADE)orbit(b,sx,sy,rad,3*t,c,fade*.84,.015,false);
            }
            case CAST -> {
                InkPath path=Veil.resolve(c);
                new Veil(this,p,a,b,f,r,u,t,quality).draw();
                if(t>.33 && p.target()!=-2)impact(b,f,r,u,(t-.33)/.67,c,path.light,seed,size*.72,HIT);
            }
        }
    }
    /** Short gathering phase, anchored to the actor rather than the old packet origin. */
    private void charging(Vec3 origin,Vec3 f,Vec3 r,Vec3 u,InkPath art,double time,int seed){
        int lanes=quality==0?3:art.lanes+2;
        double power=sat(time*4),q=1-pow(1-time,2);
        Vec3 focus=origin.add(f.scale(.21+.49*q)).add(u.scale(.26-.19*q));
        for(int i=0;i<lanes;i++){
            double theta=i*TAU/lanes+random(seed)*PI;
            Vec3 edge=rot(r,u,theta),side=rot(u,r, -theta);
            double a=1.15-.91*q;
            Vec3 at=focus.add(edge.scale(a));
            switch(art){
                case THUNDER,FLASH -> {
                    Vec3 v=at;
                    for(int j=1;j<=4;j++){
                        var next=at.lerp(focus,j*.25);
                        if(j!=4)next=next.add(side.scale(.21*(random(i*31+j+seed+(int)(time*6))-.5)));
                        beam(v,next,side,side,.018,.009,art.tint,power*.78);
                        v=next;
                    }
                }
                case ICE,PURPLE -> {
                    double length=.42-.27*q;
                    Vec3 tip=at.add(edge.scale(length)),mid=at.lerp(tip,.54).add(side.scale(.05));
                    strip(at,mid,side,side,0,.062,art.tint,204*power);
                    strip(mid,tip,side,side,.062,0,art.light,240*power);
                    beam(at,tip,side,side,.012,.005,art.light,power);
                }
                case RAIN -> {
                    Vec3 v=origin.add(rot(X,Z,theta+time*1.7).scale(.91-.29*q)).add(0,-.72,0);
                    beam(v,v.add(0,.48+.93*q,0),side,side,.006,.023,art.light,power*.70);
                }
                default -> {
                    Vec3 p=focus.add(edge.scale(a*.53));
                    for(int j=1;j<=6;j++){
                        var n=rot(r,u,theta+time*2-j*.15);
                        Vec3 next=focus.add(n.scale(a*(.5+.13*j))).add(f.scale(-j*.071));
                        beam(p,next,n,n,.028,.005,art.tint,power*(7-j)/6);
                        p=next;
                    }
                }
            }
        }
        double burst=sat((time-.67)*3);
        if(burst>0){
            beam(focus.add(r.scale(-.46*burst)),focus.add(r.scale(.46*burst)),u,u,.011,.011,art.light,burst);
            beam(focus.add(u.scale(-.24*burst)),focus.add(u.scale(.24*burst)),r,r,.016,.016,0xfff3df,burst);
        }
    }

    private void sweep(Vec3 a,Vec3 b,Vec3 f,Vec3 r,Vec3 u,BladeSignal p,double t){
        int type=p.variation()&7;
        double sign=(p.variation()&8)==0?1:-1,bank=type==4?1.12:type==1?.16:type==2?.84:.55;
        double radius=Math.clamp(a.distanceTo(b),.86,2.2);
        double size=Math.clamp(p.scale(),.61f,1.47f);
        Vec3 side=rot(r,u,bank*sign).scale(sign);
        if(type==5||type==3){
            Vec3 head=a.lerp(b,sat(.32+2*t));
            beam(a.lerp(head,.19),head,side,side,.011,.066,p.color(),1-t);
            return;
        }
        double front=sat(.11+t*1.56),back=sat(t*1.55-.55),life=sat((1-t)*2.4);
        int steps=quality==2?29:quality==1?19:12;
        int groups=quality==0?1:type==1?3:2;
        for(int trail=0;trail<groups;trail++){
            Vec3 last=null,normal=null;
            double width=0;
            int tint=trail==0?p.color():mix(p.color(),p.accent(),.51);
            for(int j=0;j<=steps;j++){
                double v=j/(double)steps;
                double at=back+(front-back)*v;
                double angle=(at-.5)*(type==2?3.12:2.3)-.13*trail;
                Vec3 n=rot(f,side,angle);
                double dist=radius*(1-.09*trail)+sin(at*PI)*.12;
                Vec3 point=a.add(n.scale(dist)).add(u.scale(.105*trail+.09*cos(PI*at)));
                double w=(.007+.113*pow(sin(v*PI),.7)*(.44+.71*v))*size*(trail==0?1:.29)*life;
                if(last!=null&&min(point.lengthSqr(),last.lengthSqr())>.18){
                    Vec3 across=across(point,point.subtract(last));
                    Vec3 nn=n.dot(across)<0?across.scale(-1):across;
                    Vec3 broad=n.add(nn.scale(.66)).normalize();
                    beam(last,point,normal,broad,width,w,tint,life);
                    if(trail==0&&quality>0&&j%4==2)strip(point,point.add(n.scale(w*3)).add(u.scale(.07)),u,u,
                        w*.32,.001,mix(tint,0xffffff,.58),192*life);
                    if(trail==0&&j%4==2)Veil.accent(this,point,n,u,tint,j,t,w,p.variation());
                    normal=broad;
                }else normal=n;
                last=point;width=w;
            }
        }
    }
    private void orbit(Vec3 center,Vec3 x,Vec3 y,double radius,double theta,int tint,double fade,double w,boolean continuous){
        int steps=quality==2?48:24;
        Vec3 prev=rot(x,y,theta);
        for(int j=1;j<=steps;j++){
            double ang=theta+TAU*j/steps;
            Vec3 now=rot(x,y,ang);
            if(continuous||j%(steps/4)<steps/6){
                var a=center.add(prev.scale(radius));var b=center.add(now.scale(radius));
                if(a.lengthSqr()>.08&&b.lengthSqr()>.08)
                    beam(a,b,prev,now,w,w*(.8+.24*cos(ang*4)),tint,fade);
            }
            prev=now;
        }
    }
    private void impact(Vec3 p,Vec3 f,Vec3 r,Vec3 u,double t,int c,int k,int seed,double size,int kind){
        boolean strong=kind!=HIT;
        double amp=size*(strong?1.06:.69),fade=pow(1-t,1.26),travel=1-pow(1-t,3);
        Vec3 view=p.normalize(),x=right(view),y=x.cross(view).normalize();
        double spread=amp*travel;
        if(strong){
            orbit(p,x,y,spread*(kind==CRUSH?1.4:.86),t*.62,c,fade,.036,false);
            if(quality>0)orbit(p,rot(x,view,.76),y,spread*1.12,-.7*t,k,fade*.84,.022,false);
            if(kind==BLOCK)orbit(p,r,u,.52*amp,t*.18,0x87dcff,fade,.045,true);
        }
        int count=quality==0?6:quality==1?13:strong?32:19;
        for(int j=0;j<count;j++){
            double v=random(j*7+seed),z=random(j+139+seed);
            double ang=j*2.399963+.43*v+t*(z-.5);
            Vec3 dir=rot(x,y,ang).add(view.scale((z-.5)*1.08)).normalize();
            double rad=(.53+v*1.1)*spread;
            Vec3 q=p.add(dir.scale(rad)).add(0,-t*t*(.14+z*.55),0);
            Vec3 from=q.subtract(dir.scale((.11+v*.49)*amp*(1-.79*t))).add(0,t*t*.12,0);
            if(q.lengthSqr()<.16||from.lengthSqr()<.16)continue;
            Vec3 cross=across(q,dir);
            int shade=j%3==0?c:j%3==1?k:0xffc148;
            double width=(.013+.028*z)*amp;
            beam(from,q,cross,cross,width,.001,shade,sat(fade*(1.6+v)));
            if(quality>0 && j%3==0)strip(q,q.add(0,.06,0),x,y,.034,.008,0xffebaa,253*fade);
        }
        if(strong && t<.50 && quality>0){
            double heat=pow(1-2*t,1.2);
            for(int i=0;i<(kind==BIND?4:2);i++){
                Vec3 line=rot(x,y,.68+i*PI/2+.20*t);
                Vec3 normal=rot(x,y,.68+i*PI/2+PI*.5+.20*t);
                double w=amp*(.66+heat);
                int shade=i%2==0?c:k;
                for(int sign=-1;sign<=1;sign+=2)
                    beam(p,p.add(line.scale(w*sign)),normal,normal,.08*heat,0,shade,heat);
            }
        }
        double pulse=sat(1-2.05*t)*amp;
        if(pulse<=0)return;
        for(int i=0;i<(strong?4:2);i++){
            Vec3 axis=rot(x,y,i*PI/4+.33);
            Vec3 normal=rot(x,y,i*PI/4+1.9);
            double span=pulse*(i%2==0?1.33:.72);
            for(int d:new int[]{-1,1})beam(p,p.add(axis.scale(span*d)),normal,normal,
                (i%2==0?.079:.054)*pulse,0,i%2==0?0xffdd79:c,1);
        }
    }
}
