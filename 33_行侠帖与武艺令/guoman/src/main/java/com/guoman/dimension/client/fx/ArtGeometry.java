package com.guoman.dimension.client.fx;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** Local scene axes: x across, y up, z toward the opponent, one unit = one block.
 * Continuous ribbons, faceted blades, rays and broken lightning use the same depth pass. */
class ArtGeometry {
    protected static final QixiaSwordRenderer fx=QixiaSwordBurstFx.FX;
    protected static final float PI2=6.28318531f;
    final Matrix4f base,view=new Matrix4f();
    final int detail;
    ArtGeometry(Matrix4f base,int detail){this.base=base;this.detail=detail;}
    static float s(double a){return (float)sin(a);}
    static float c(double a){return (float)cos(a);}
    static float sat(double n){return (float)max(0,min(1,n));}
    static float wrap(double p){return (float)(p-floor(p));}
    static float noise(int n){
        int h=n*0x9e3779b9;h^=h>>>16;h*=0x7feb352d;h^=h>>>15;h*=0x846ca68b;h^=h>>>16;
        return (h&0xffffff)/16777216f;
    }
    static Vector3f v(double x,double y,double z){return new Vector3f((float)x,(float)y,(float)z);}
    static Vector3f off(Vector3f p,double x,double y,double z){return v(p.x+x,p.y+y,p.z+z);}
    static Vector3f mix(Vector3f a,Vector3f b,float f){return new Vector3f(a).lerp(b,f);}
    private Matrix4f at(Vector3f p){
        view.set(base).translate(p);
        fx.setView(view);return view;
    }
    private Matrix4f face(Vector3f p){
        at(p);view.set3x3(new org.joml.Matrix3f());return view;
    }
    void mist(Vector3f p,float x,float y,int rgb,float k){
        if(k<.005f||x<=0||y<=0)return;
        face(p);fx.glow(0,0,x,y,rgb,k);
    }
    void flash(Vector3f p,float radius,int rgb,float k,float angle){
        if(k<.01f)return;
        face(p);fx.star(0,0,radius,rgb,k,angle);
    }
    void veil(Vector3f center,int shape,float w,float h,int rgb,float opacity,float spin,boolean billboard){
        if(opacity<.005f||w<=0||h<=0)return;
        if(billboard)face(center);else at(center);
        view.rotateZ(spin);
        fx.veil(shape,w,h,rgb,opacity);
    }
    void ground(Vector3f center,float size,float narrow,int rgb,float k,float width){
        if(k<.01f||size<.01f)return;
        at(center).rotateX(1.5707963f);
        fx.ring(0,0,size,size*narrow,0,rgb,k,width);
    }
    void ellipse(Vector3f center,float w,float h,float turn,float lean,int rgb,float k,float width){
        if(k<.01f||w<=0||h<=0)return;
        at(center).rotateZ(turn).rotateX(lean);fx.ring(0,0,w,h,0,rgb,k,width);
    }
    // Screen-facing thickness, world-space endpoints. A ribbon has no width singularity when
    // an observer moves through the plane of the attack.
    void line(Vector3f a,Vector3f b,float width,int rgb,float k){
        if(k<.007f || width<.0001f)return;
        var start=base.transformPosition(a,new Vector3f());
        var end=base.transformPosition(b,new Vector3f());
        float dx=end.x-start.x,dy=end.y-start.y,dz=end.z-start.z;
        float flat=(float)sqrt(dx*dx+dy*dy),length=(float)sqrt(flat*flat+dz*dz);
        if(length<.0025f)return;
        view.identity().translate(start).rotateZ((float)atan2(dy,dx)).rotateY(-(float)atan2(dz,flat));
        fx.setView(view);fx.streak(0,0,length,0,width,rgb,k);
    }
    void core(Vector3f a,Vector3f b,float w,int rgb,float k){
        line(a,b,w*2.91f,rgb,.31f*k);
        line(a,b,w,rgb,k);
        if(detail>0)line(a,b,w*.31f,0xfffeee,.86f*k);
    }
    void bolt(Vector3f a,Vector3f b,int seed,float split,float width,int color,float power){
        if(power<.008f)return;
        Vector3f previous=a;
        int n=6+detail*3;
        for(int i=1;i<=n;i++){
            float q=i/(float)n,size=split*s(q*PI);
            int index=seed*11+i*37;
            Vector3f p=mix(a,b,q).add((noise(index)-.5f)*size,(noise(index+1)-.5f)*size,(noise(index+2)-.5f)*size);
            core(previous,p,width*(1-.32f*q),color,power);
            if(detail>0 && i%4==2 && i<n-1){
                var end=off(p,(noise(index+3)-.5)*split,.12+split*.41,(noise(index+6)-.5)*split);
                var mid=off(mix(p,end,.52f),-.1,.03,.08);
                line(p,mid,width*.71f,color,power*.64f);line(mid,end,width*.51f,color,power*.52f);
            }
            previous=p;
        }
    }
    /** Tapered circular blade path, expressed in a freely oriented 3D plane. */
    void crescent(Vector3f hub,float r,float y,float angle,float arc,float xTilt,float zTilt,
                  float rise,float width,int col,float power){
        if(power<.005f||r<=0||y<=0)return;
        int n=13+detail*7;
        var matrix=at(hub).rotateZ(zTilt).rotateX(xTilt);
        Vector3f in=null,out=null;
        for(int i=0;i<=n;i++){
            float t=(float)i/n,a=angle-arc*(1-t),z=(t-.5f)*rise;
            float band=width*sat(t*4)*s((.12+t*.88)*PI);
            float rr=1+.05f*s(t*5.1+angle*.76);
            float x=rr*c(a),yp=rr*s(a);
            var nextIn=v(x*(r-band),yp*(y-band),z);
            var nextOut=v(x*r,yp*y,z);
            if(i>0)fx.silk(in,out,nextIn,nextOut,t-1f/n,t,col,
                    power*sat((t-1f/n)*1.45),power*sat(t*1.45));
            in=nextIn;out=nextOut;
        }
        if(detail>=1){
            var p=matrix.transformPosition(out,new Vector3f());
            view.identity().translate(p);
            fx.glow(0,0,.115f,.095f,col,power*.87f);
        }
    }
    // A sharp leading edge and a feathered tail in front of the actual caster.
    void cutLine(Vector3f hub,float yaw,float sign,float phase,float reach,float slope,int rgb,float strength){
        if(strength<.015f)return;
        int steps=10+detail*3;
        Vector3f prev=null;
        for(int i=0;i<=steps;i++){
            float t=i/(float)steps, angle=yaw+sign*(-1.52f+phase*3.17f-(1-t)*1.91f);
            float r=reach*(.85f+.16f*t);
            var p=off(hub,-r*s(angle),slope*s(angle-yaw)+.08f*c(t*3.14f),r*c(angle));
            float peak=t*t*(1-sat((t-.84f)*4f));
            if(prev!=null){
                line(prev,p,.118f*s(2.81f*t),rgb,strength*peak);
                if(detail>0)line(prev,p,.042f*s(2.97f*t),0xfff7da,.71f*strength*peak);
            }
            prev=p;
        }
    }
    void helix(Vector3f hub,float start,float r,float h,int col,float power,int count,float width,float turns){
        if(power<.006f)return;
        int steps=20+detail*12;
        at(hub);
        for(int i=0;i<count;i++){
            Vector3f in=null,out=null;
            for(int n=0;n<=steps;n++){
                float u=(float)n/steps;
                float ang=i*PI2/count+start+turns*PI2*u,blend=s(PI*u);
                float y=h*(u-.5f),d=r*(.79f+.24f*s(PI*u+.14*i)+.09f*c(3*ang));
                float x=c(ang)*d,z=s(ang)*d;
                var a=v(x,y-width*blend,z);
                var b=v(x+.04f*c(ang),y,z+.04f*s(ang));
                if(in!=null)fx.silk(in,out,a,b,u-1f/steps,u,col,power*blend,power*blend);
                in=a;out=b;
            }
        }
    }
    private void poly(Vector3f a,Vector3f b,Vector3f c,Vector3f d,int rgb,float k){
        fx.painted(new Vector3f[]{a,b,c,d},rgb,k);
    }
    // Quills have a slit down the middle and sweep back from the shaft. Wind bends
    // their outer edge. The same mesh is readable at arrow-rain and close-up scales.
    void fletching(Vector3f tail,Vector3f dir,float scale,int rgb,float alpha){
        if(alpha<.01f)return;
        at(v(0,0,0));
        var right=v(-dir.y,dir.x,0);
        if(right.lengthSquared()<.001f)return;
        right.normalize(scale);
        var step=new Vector3f(dir).mul(scale);
        for(int s=-1;s<=1;s+=2){
            var a=new Vector3f(tail).fma(-.08f,step).fma(.013f*s,right);
            var b=new Vector3f(a).fma(.31f,step);
            var c=new Vector3f(b).fma(-.066f,step).fma(.062f*s,right);
            var d=new Vector3f(a).fma(-.106f,step).fma(.069f*s,right);
            poly(a,b,c,d,rgb,alpha);
            if(detail>0){
                var rim=mix(c,d,.23f);
                poly(b,c,rim,mix(a,b,.62f),0xff8d87,.47f*alpha);
            }
        }
        line(new Vector3f(tail).fma(-.1f,step),new Vector3f(tail).fma(.26f,step),.016f*scale,0xffe2ad,.77f*alpha);
    }
    /** Crystal, guard, bound grip and pommel. Outline remains visible when viewed from the side. */
    void sword(Vector3f hilt,Vector3f tip,float width,int rgb,float strength,boolean grip,boolean rimOnly){
        if(strength<.006f)return;
        var axis=new Vector3f(tip).sub(hilt);if(axis.lengthSquared()<.001f)return;
        float len=axis.length();axis.div(len);
        var right=v(-axis.y,axis.x,0);
        if(right.lengthSquared()<.005f)right.set(1,0,0);
        right.normalize(width);
        var depth=new Vector3f(axis).cross(right).mul(.38f);
        var heel=mix(hilt,tip,.072f);var point=mix(hilt,tip,.79f);
        var a=new Vector3f(heel).sub(right);var b=new Vector3f(heel).add(right);
        var l=new Vector3f(point).sub(right);var r=new Vector3f(point).add(right);
        var ridge=new Vector3f(point).add(depth);var back=new Vector3f(point).sub(depth);
        fx.setView(base);
        float glass=strength*(rimOnly?.17f:.69f);
        poly(a,l,ridge,heel,rgb,glass);
        poly(heel,ridge,r,b,0xc6ffff,glass*.83f);
        poly(l,tip,r,ridge,rgb,glass);
        poly(a,back,r,b,rgb,glass*.34f);
        poly(l,back,tip,tip,0xf4ffff,glass*.55f);
        float w=width*(rimOnly?.21f:.27f)+.008f;
        line(a,l,w,rgb,strength);line(l,tip,w,rgb,strength);
        line(tip,r,w,rgb,strength);line(r,b,w,rgb,strength);
        line(a,b,w,rgb,strength*.68f);
        if(!rimOnly)line(heel,tip,width*.48f,0xfaffff,strength*.97f);
        if(grip){
            var pommel=new Vector3f(hilt).fma(-len*.22f,axis);
            var guardA=new Vector3f(hilt).fma(-2.12f,right);
            var guardB=new Vector3f(hilt).fma(2.12f,right);
            rod(pommel,heel,width*.25f,0x495895,strength*.94f);
            rod(guardA,guardB,width*.24f,0x3b3e77,strength);
            rod(mix(guardA,guardB,.45f),mix(guardA,guardB,.55f),width*.37f,0x9289c1,strength);
            line(guardA,guardB,width*.094f,0xffecd4,strength*.63f);
            mist(pommel,width*.89f,width*.89f,rgb,strength);
        }
        mist(point,width*2.4f,width*2.4f,rgb,strength*.27f);
    }
    void rod(Vector3f a,Vector3f b,float radius,int color,float strength){
        var dir=new Vector3f(b).sub(a);float length=dir.length();
        if(length<.001f)return;
        at(mix(a,b,.5f)).rotate(new org.joml.Quaternionf().rotationTo(v(1,0,0),dir.div(length)));
        box(radius,length*.5f,color,strength);
    }
    void chip(Vector3f center,float size,float len,float roll,float angle,int rgb,float strength){
        at(center).rotateZ(roll).rotateY(angle).rotateX(.6f*roll);
        box(size,len,rgb,strength);
    }
    private void box(float size,float len,int rgb,float strength){
        var a=v(-len,-size,-size);var b=v(len,-size,-size);var d=v(-len,size,-size);var e=v(len,size,-size);
        var g=v(-len,-size,size);var h=v(len,-size,size);var i=v(-len,size,size);var j=v(len,size,size);
        poly(a,b,e,d,rgb,strength*.61f);poly(g,h,j,i,rgb,strength);
        poly(a,g,i,d,rgb,strength*.61f);poly(b,h,j,e,rgb,strength*.83f);
        poly(i,d,e,j,rgb,strength*.86f);poly(a,g,h,b,rgb,strength*.52f);
    }
}
