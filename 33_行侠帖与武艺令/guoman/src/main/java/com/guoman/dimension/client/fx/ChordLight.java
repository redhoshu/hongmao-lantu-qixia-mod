package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.chord.SwordPackets.Frame;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.List;
import static java.lang.Math.*;
import static com.guoman.dimension.volumes.qixia.chord.Chord.*;

/** The live formation uses the same depth pass, sword facets and silk as the original six chapters. */
public final class ChordLight extends ArtGeometry {
    public record Blade(Vector3f hand, Vector3f edge, int tone){}
    public record Sheet(Frame frame,float tick,Vec3 aim,Vec3 hub,List<Blade> actors,float radius,boolean local){}
    private ChordLight(Matrix4f base,int detail){super(base,detail);}
    public static void draw(List<Sheet> pages,Vec3 eye,Matrix4f camera,int quality,float partial){
        var stack=RenderSystem.getModelViewStack();
        stack.pushMatrix().identity();
        RenderSystem.applyModelViewMatrix();
        try{
            QixiaSwordBurstFx.begin(camera,partial,true);
            try{
                for(var page:pages){
                    Vec3 d=page.aim.subtract(eye);
                    int detail=page.local?quality:d.lengthSqr()>1600 || pages.size()>3?0:min(1,quality);
                    new ChordLight(new Matrix4f(camera).translate(d.toVector3f()),detail).paint(page);
                }
            }finally{fx.end();}
        }finally{stack.popMatrix();RenderSystem.applyModelViewMatrix();}
    }
    private void ring(Vector3f center,float rad,float tilt,float spin,int ink,float strength,int arcs){
        int parts=9+4*detail;
        for(int i=0;i<arcs;i++){
            Vector3f prev=null;
            for(int j=0;j<=parts;j++){
                float f=j/(float)parts,a=spin+PI2*(i+.82f*f)/arcs;
                var p=off(center,c(a)*rad,s(a)*rad*s(tilt),s(a)*rad*c(tilt));
                if(prev!=null)line(prev,p,(.031f+.026f*rad)*(.42f+s(PI*f)),ink,strength);
                prev=p;
            }
        }
    }
    private void ward(Sheet page,float power,float t){
        if(power<=0 || !page.frame.guarding())return;
        float r=page.radius*1.39f*(.98f+.049f*s(t*.5)), angle=t*.113f;
        Vector3f eye=v(0,0,0);
        mist(eye,r*1.34f,r*1.65f,0xffaa3b,.32f*power);
        helix(eye,-angle,r,2.19f*r,0xff9c29,.67f*power,3,.088f*r,.69f);
        ring(eye,r,.44f,angle,0xffffbd,power,3);
        ring(eye,r*1.06f,-.63f,-angle,0xffb045,.81f*power,3);
        ground(v(0,-page.radius+.05,0),r,1f,0xff9231,power,.038f);
        for(int j=0;j<5+detail*5;j++){
            float a=PI2*noise(j+50)+angle,u=wrap(t*.045+j*.234);
            var v=v(r*c(a),r*(2*u-1),r*s(a));
            line(v,off(v,-s(a)*.16,.34,c(a)*.16),.025f,0xffeda1,power*s(PI*u));
        }
    }
    /** Each petal actually ends on its owner's blade. The lattice is world-space for spectators. */
    private void lotus(Sheet page,Vector3f center,float energy){
        if(energy<.018f)return;
        float t=page.tick;
        int n=page.frame.seats().size();
        float r=(float)radius(t,n)*1.17f+.12f;
        var low=off(center,0,-2.3-.17*s(t*.29),0);
        int steps=8+detail*5;
        ring(low,r,.06f,t*.042f,0xffca53,.85f*energy,n);
        ring(low,r*1.05f,.02f,-t*.033f,0xfff5b0,.6f*energy,n);
        ground(low,r*.55f,1f,0xffeb95,.84f*energy,.07f);
        for(int j=0;j<n;j++){
            var blade=page.actors.get(j);
            float a=(float)angle(t,n,j,page.frame.heading());
            int ink=blade.tone;
            var cap=off(low,r*c(a),0,r*s(a));
            flash(cap,.56f,ink,energy,t*.092f);
            for(float sign:new float[]{-1,1}){
                var prev=low;
                for(int k=1;k<=steps;k++){
                    float u=k/(float)steps;
                    float theta=a+sign*PI2/n*.33f*s(PI*u);
                    float length=r*u;
                    var v=off(low,c(theta)*length,.33*s(PI*u),s(theta)*length);
                    line(prev,v,(.048f+.099f*s(PI*u)),ink,.92f*energy);
                    if(detail>0)line(prev,v,.028f,0xfff2db,.86f*energy);
                    prev=v;
                }
            }
            float phase=wrap(j*.47+t*.067);
            var sparkle=mix(blade.edge,center,phase);
            flash(sparkle,.21f+.13f*s(PI*phase),ink,energy*s(PI*phase),a);
        }
    }
    private void paint(Sheet page){
        float t=page.tick;
        var f=page.frame;
        int n=f.seats().size();
        Vector3f origin=v(0,0,0);
        if(f.kind()==INVITE){
            float r=page.radius*.85f;
            ring(origin,r,.28f,t*.12f,0xffce67,.78f,3);
            flash(v(0,page.radius+.29,0),.23f+.05f*c(t*.3),0xffdb72,.82f,t*.16f);
            return;
        }
        if(f.kind()==HIT){
            impact(page);return;
        }
        float lift=(float)ease(t/16),gather=(float)ease((t-28)/22), peak=(float)ease((t-58)/16),
              dissolve=(float)ease((t-60)/15),charge=gather*(1-dissolve);
        ward(page,(float)ease((t-LIFT)/12),t);
        var center=page.hub.subtract(page.aim).toVector3f();
        if(t>=JOINED){
            charge(page,center);return;
        }
        int primary=TONES[f.seats().getFirst().sword()];
        lotus(page,center,(float)(ease((t-22)/11)*(1-ease((t-48)/12))));
        float tail=(float)(lift*(1.-ease((t-21)/16)));
        float breath=.9f+.1f*s(t*.48);
        for(int i=0;i<page.actors.size();i++){
            var actor=page.actors.get(i);
            int ink=actor.tone;
            Vector3f tip=actor.edge;
            if(tail>.01f){
                Vector3f prev=actor.hand;
                for(int k=1;k<=8;k++){
                    double u=k/8.;
                    var v=route(f.seats().get(i).from(),f.sky(),page.aim,max(0,t-1-u*6),n,i,f.heading()).feet()
                        .add(0,.45-.62*u,0).subtract(page.aim).toVector3f();
                    float w=(float)(1-u);
                    core(prev,v,.22f*w+.05f,ink,tail*w*.85f);
                    prev=v;
                }
            }
            core(actor.hand,tip,.074f,ink,.9f*lift);
            mist(tip,.52f,.53f,ink,.65f*lift);
            flash(tip,(.21f+.12f*peak)*breath,ink,lift,t*.102f);
            // Stream of light attached to the tip, with a raised centre before the final plunge.
            Vector3f prev=tip;
            int steps=8+detail*4;
            float intensity=(.77f*gather+.17f*peak)*(1-dissolve);
            for(int j=1;j<=steps && intensity>.01f;j++){
                float u=(float)j/steps,a=i*PI2/n+u*3.9f+t*.095f;
                float r=s(PI*u)*(.46f+.18f*s(t*.17+i))*(1-dissolve*.9f);
                Vector3f p=off(mix(tip,center,u),r*c(a),r*s(PI*u)*1.26,r*s(a));
                core(prev,p,.139f+.058f*u,ink,intensity);
                prev=p;
            }
            if(n>=3 && n==page.actors.size())
                line(tip,page.actors.get((i+1)%n).edge,.048f,ink,.59f*charge);
            float arc=PI2*i/n+t*.109f;
            Vector3f h=off(center,0,peak*4.1,0);
            if(peak>0 && dissolve<1 && detail>0) {
                var strand=off(center,c(arc)*1.14,.75,s(arc)*1.14);
                core(strand,h,.076f,ink,peak*(1-dissolve));
            }
        }
        if(t<LIFT-5)return;
        // Crossed crescents, triangular lightning, four winds, five ribbons, six-point seal, seven-blade wheel.
        float spin=t*.093f,rad=1.37f+peak*1.12f;
        if(n==2){
            ring(center,rad,.92f,spin,primary,.77f*charge,2);
            ring(center,rad,-.92f,-spin,TONES[f.seats().get(1).sword()],.77f*charge,2);
        }else if(n==3){
            for(int i=0;i<3;i++)bolt(center,off(center,2.2*c(spin+PI2*i/3),1.65,2.2*s(spin+PI2*i/3)),i+(int)(t/3),.21f,.046f,0x87dcff,.82f*charge);
        }else if(n==4){
            for(int j=0;j<2;j++)ring(center,rad*1.38f,1.44f*j,spin*(1-j*2),j==0?0x65e6ff:0xffa45d,charge,4);
        }else if(n==5){
            helix(center,spin,rad*1.16f,3.52f,0xffb146,.95f*charge,5,.17f,.61f);
        }else if(n==6){
            for(int j=0;j<6;j++){
                float a=spin+PI2*j/6,b=a+PI2/3;
                core(off(center,c(a)*rad,0,s(a)*rad),off(center,c(b)*rad,0,s(b)*rad),.045f,0x69ffcf,charge*.71f);
            }
        }else{
            ring(center,rad,.23f,spin,0xffcd72,charge,7);
            for(int j=0;j<n;j++){
                float a=spin+PI2*j/n;
                var at=off(center,c(a)*rad,-.64,s(a)*rad);
                sword(at,off(at,-.47*c(a),2.31,-.47*s(a)),.144f,TONES[f.seats().get(j).sword()],.75f*charge,true,false);
            }
        }
        float shine=gather*breath*(float)(1.-.78*folded(t));
        helix(center,-spin,1.33f,2.45f,0xffef9d,.59f*shine,2,.097f,1.22f);
        mist(center,2.61f,2.61f,primary,shine*.65f);
        flash(center,1.1f+peak*.72f,0xfff2be,shine,spin*.59f);
        if(t>57)charge(page,center);
    }
    /** The lead, pressure rings, silk skin, burning wakes and all the players share the
     * same curving moving axis. The wake is sampled along the travelled path. */
    private void charge(Sheet page,Vector3f head){
        float t=page.tick;
        var f=page.frame;
        int n=f.seats().size();
        var tip=guide(f.sky(),page.aim,t,f.heading());
        var axis=tip.axis().toVector3f();
        float join=(float)folded(t), speed=(float)ease((t-TURN)/22);
        float rad=n==2?.91f:1.53f+.059f*(n-3);
        float total=n==2?4.6f:5.93f;
        float pulse=.94f+.055f*s(t*.84);
        int lead=TONES[f.seats().getFirst().sword()];
        var neck=new Vector3f(head).fma(-1.02f,axis);
        core(head,neck,.162f,0xffb644,join);
        flash(head,(.7f+.14f*speed)*pulse,0xffedb0,join,t*.17f);
        mist(head,1.1f,1.1f,0xff7e22,.79f*join);
        var hub=page.hub.subtract(page.aim);
        for(int i=0;i<page.actors.size();i++){
            var member=page.actors.get(i);
            int ink=member.tone;
            // Gold at the point, each sword's own colour along the moving tail.
            core(member.hand,member.edge,.044f,ink,join*.84f);
            line(member.edge,head,.067f,ink,join*.71f);
            flash(member.edge,.23f,ink,.91f*join,t*.16f);
            Vector3f aft=new Vector3f(member.hand).fma(-1.88f,axis);
            Vec3 offset=new Vec3(aft).subtract(hub).add(tip.axis().scale(total));
            Vector3f prev=aft;
            for(int j=1;j<=9;j++){
                double u=j/9.;
                double before=t-(2+speed*4)*u;
                var path=guide(f.sky(),page.aim,before,f.heading());
                Vec3 v=path.point().subtract(page.aim).subtract(path.axis().scale(total+u*3.4))
                        .add(offset.scale(1+u*.6));
                var next=v.toVector3f();
                float alpha=(float)(join*(1-u)*(.4+speed*.6));
                core(prev,next,(float)(.26*(1-u)),ink,alpha);
                if(detail>0)line(prev,next,(float)(.73*(1-u)),ink,alpha*.23f);
                prev=next;
            }
        }
        float flare=(float)(ease((t-72)/5)*(1-ease((t-79)/9)));
        if(flare>0){
            ring(head,.6f+5*sat((t-72)/16),0,t*.19f,0x71ebff,.96f*flare,2);
            flash(head,1.75f,0xff93e3,flare*.6f,t*.04f);
        }
        // The crest rotates with the tangent and follows the head into the turn.
        if(join>.01f){
            for(int j=0;j<n;j++){
                int ink=TONES[f.seats().get(j).sword()];
                var prev=head;
                int steps=12+4*detail;
                for(int k=1;k<=steps;k++){
                    float u=k/(float)steps;
                    float a=PI2*j/n+t*.118f-u*5.52f;
                    var cord=tip.radialAt(a).toVector3f();
                    float r=rad*(float)sqrt(u)*(.85f+.52f*s(PI*u))+.24f*u;
                    var here=new Vector3f(head).fma(-u*(total+2.2f),axis).fma(r,cord);
                    float strength=join*s(PI*u)*(.74f+.1f*speed);
                    line(prev,here,.16f+.15f*u,ink,strength);
                    line(prev,here,.036f,0xfffcd6,strength*.82f);
                    prev=here;
                }
            }
        }
        // Outline only on the nose. Leave the players readable through the translucent shell.
        int lanes=6+detail*3;
        for(int j=0;j<lanes;j++){
            float a=PI2*j/lanes+t*.11f;
            Vector3f last=head;
            for(int k=1;k<=10;k++){
                float u=k*.1f;
                float r=rad*(float)sqrt(u)*(1+.12f*s(PI*u));
                var normal=tip.radialAt(a+u*1.75).toVector3f();
                var v=new Vector3f(head).fma(-u*total,axis).fma(r,normal);
                line(last,v,.044f*(1+u),j%2==0?0xff9a19:0xffdea0,join*(1-u*.76f)*.58f);
                last=v;
            }
        }
        for(int j=0;j<4;j++){
            float u=wrap(t*.081f+j*.25f);
            var center=new Vector3f(head).fma(-u*(2.3f+speed*1.95f),axis);
            float radius=(.13f+u*rad)*(.94f+.15f*speed);
            Vector3f previous=null;
            int sides=12+detail*6;
            for(int k=0;k<=sides;k++){
                var v=new Vector3f(center).fma(radius,tip.radialAt(PI2*k/sides).toVector3f());
                if(previous!=null)line(previous,v,.057f,0xffc950,.82f*join*s(PI*u));
                previous=v;
            }
        }
        if(speed>0 && t<STRIKE){
            float u=(float)(1-ease((t-112)/13));
            line(head,new Vector3f(head).fma(-total-.8f,axis),.09f,lead,speed*.51f);
            if(detail>0)for(int j=0;j<14;j++){
                var normal=tip.radialAt(j*2.4f).toVector3f();
                var tail=new Vector3f(head).fma(-(1.1f+5*wrap(t*.093f+noise(j+9))),axis)
                        .fma(2.3f+noise(j+77)*1.66f,normal);
                line(tail,new Vector3f(tail).fma(-1.85f,axis),.035f,0xfff4cf,speed*u*.76f);
            }
        }
    }
    private void impact(Sheet page){
        float t=page.tick-STRIKE,u=sat(t/(END-STRIKE)),power=1-u*u;
        var center=v(0,0,0);
        int n=page.frame.seats().size();
        float reach=(3+n*.68f)*(float)sqrt(u+.013);
        float h=12+2*n;
        ward(page,max(0,1-t*.28f),page.tick);
        mist(center,4.1f,4.1f,0xffbb50,.84f*power);
        flash(center,2.4f,0xfffbd2,power,1.4f);
        var dir=guide(page.frame.sky(),page.aim,STRIKE,page.frame.heading()).axis().toVector3f().negate();
        core(new Vector3f(dir).mul(h*(1-u)),center,.58f*(1-u),0xffb22f,power);
        for(int i=0;i<n;i++){
            int col=TONES[page.frame.seats().get(i).sword()];
            float a=PI2*i/n;
            var end=v(c(a)*reach,reach*.43,s(a)*reach);
            bolt(center,end,i+41,.31f,.094f,col,power);
            flash(end,.41f,col,power,a+t*.1f);
            var peak=v(1.73*c(a+t*.13),0,1.73*s(a+t*.13)).fma(h*(1-u),dir);
            core(center,peak,.2f,col,power*.61f);
        }
        for(int i=0;i<n;i++){
            float a=PI2*i/n+t*.041f;
            int ink=TONES[page.frame.seats().get(i).sword()];
            float size=reach*(.65f+.14f*c(a*4));
            var blade=v(c(a)*size,-.02,s(a)*size);
            var point=off(blade,c(a)*size*.61,size*(.82+.64*noise(i+73)),s(a)*size*.61);
            core(blade,point,.146f,ink,power);
            flash(point,.31f,ink,power,a);
            if(detail>0)line(blade,point,.65f,ink,.34f*power);
        }
        ring(v(0,.1,0),reach,.08f,t*.12f,0xffce5c,power,5);
        ring(v(0,0,0),reach*.82f,-.17f,-t*.12f,0xfff8d4,power,3);
        for(int j=0;j<15+detail*12;j++){
            float phi=noise(j*5)*PI2,r=reach*(.5f+.7f*noise(j+91));
            var p=v(r*c(phi),s(PI*u)*r*noise(j+93)*1.12,r*s(phi));
            line(p,off(p,-.34*c(phi),-.18,-.34*s(phi)),.043f,TONES[j%7],power);
        }
    }
}
