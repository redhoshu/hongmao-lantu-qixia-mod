package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.fx.FireCut;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.LinkedHashMap;
import java.util.Map;
import static java.lang.Math.*;

/** 天地同寿. The blade is sampled from the actual rig, not the player's view vector. */
public final class Pyre extends ArtGeometry {
    static final String ID="huowu.tianditongshou";
    private record Charge(Player player,long start,int lead){}
    record Cut(FireCut packet,long arrival){
        float time(long now,float part){
            float t=now-arrival+part;
            return packet.impact()?t:min(-.01f,t-packet.travel());
        }
    }
    private static final Map<Integer,Charge> held=new LinkedHashMap<>();
    private static final Map<Integer,Cut> cuts=new LinkedHashMap<>();
    private static ClientLevel scene;
    static void reset(){scene=null;held.clear();cuts.clear();}
    static void tick(){
        var level=Minecraft.getInstance().level;
        if(scene!=level){reset();scene=level;}
        if(level==null)return;
        long t=level.getGameTime();
        held.values().removeIf(a->a.player.isRemoved()||!a.player.isAlive()||t-a.start>a.lead+6||t<a.start);
        cuts.values().removeIf(a->t-a.arrival>(a.packet.impact()?112:a.packet.travel()+15)||t<a.arrival);
    }
    static void wind(Player player,int lead){
        tick(); int id=player.getId();
        if(scene==null||lead<=0){held.remove(id);return;}
        if(held.size()<12||player==Minecraft.getInstance().player)
            held.put(id,new Charge(player,scene.getGameTime(),lead));
    }
    static void cancel(int id){held.remove(id);}
    public static void receive(FireCut p){
        tick();
        if(scene==null||!scene.dimension().location().equals(p.dimension())||p.travel()<1||p.travel()>20
                ||!(p.target().distanceToSqr(p.blade())<=34*34))return;
        Cut old=cuts.get(p.actor());
        if(old!=null&&(p.strike()<old.packet.strike()||
                (p.strike()==old.packet.strike()&&(!p.impact()||old.packet.impact()))))return;
        if(cuts.size()>=10&&!cuts.containsKey(p.actor()))cuts.remove(cuts.keySet().iterator().next());
        held.remove(p.actor());
        cuts.put(p.actor(),new Cut(p,scene.getGameTime()));
    }
    static Cut closest(Vec3 eye){
        if(scene!=Minecraft.getInstance().level)return null;
        Cut best=null;double score=Double.MAX_VALUE;
        for(var a:cuts.values()){
            double r=a.packet.target().distanceToSqr(eye);
            if(r<score){score=r;best=a;}
        }
        return best;
    }
    static boolean pending(){return !held.isEmpty()||!cuts.isEmpty();}
    static void draw(Vec3 eye,Matrix4f view,float part,int quality){
        if(scene==null||scene!=Minecraft.getInstance().level||!pending())return;
        long tick=scene.getGameTime();
        for(var charge:held.values()){
            Player p=charge.player;
            if(p.isInvisibleTo(Minecraft.getInstance().player))continue;
            var origin=p.getPosition(part).subtract(eye);
            if(origin.lengthSqr()>56*56)continue;
            var sockets=PlayerSockets.get(p,part);
            new Pyre(new Matrix4f(view).translate(origin.toVector3f()),held.size()>3?0:quality)
                .collapse(sockets,sat((tick-charge.start+part)/charge.lead));
        }
        for(var shot:cuts.values()){
            var dest=shot.packet.target().subtract(eye);
            int q=cuts.size()>2?0:dest.lengthSqr()>100*100?min(1,quality):quality;
            var pen=new Pyre(new Matrix4f(view).translate(dest.toVector3f()),q);
            float t=shot.time(tick,part);
            if(t<6)pen.throwFlame(shot.packet.blade().subtract(shot.packet.target()).toVector3f(),t,shot.packet.travel());
            if(t>=0)pen.tide(t,(float)dest.length());
        }
    }
    private Pyre(Matrix4f base,int quality){super(base,quality);}
    private static int hue(float k){
        int green=(int)(28+227*sat(1.22*k)),blue=(int)(15+235*sat((k-.26)/.74));
        return 0xff0000|green<<8|blue;
    }
    private static float ease(float x){x=sat(x);return x*x*(3-2*x);}
    private void collapse(PlayerSockets body,float u){
        float k=ease((u-.39f)/.54f),rise=ease(u/.32f),light=body.first()?.43f:1;
        var start=mix(body.main(),body.tip(),.095f);
        var tip=body.tip();
        var center=mix(start,tip,.56f);
        int red=0xff3609, gold=hue(k);
        float power=(.56f+.4f*u)*rise;
        line(start,tip,.27f+.16f*u,red,power*.48f*light);
        line(start,tip,.085f+.046f*k,gold,power);
        line(start,tip,.021f+.04f*k,hue(.12f+k),power);
        flash(tip,.19f+.69f*k,gold,(.55f+.37f*k)*light*rise,.1f+u*.3f);
        mist(center,.54f+.12f*k,.56f,red,power*light*.56f);
        float radius=(1.62f+.32f*rise)*(1-.95f*ease((u-.46f)/.51f));
        var torso=v(0,1.05,0);
        var hub=body.first()?center:mix(torso,center,ease((u-.25f)/.62f));
        if(!body.first()){
            for(int i=0;i<3+detail;i++){
                float a=i*2.39f-u*9-u*u*4.5f;
                crescent(hub,radius*(1+.07f*i),radius*.85f, a,1.52f+.7f*s(i*88),
                        1.23f+.23f*s(i*5),s(a*.35f)*.35f,.84f*radius,.055f+.065f*rise,
                        i%2==0?gold:0xff4b0b, power*.85f);
            }
        }
        int n=28+detail*23;
        for(int i=0;i<n;i++){
            float a=PI2*noise(i+782),f=wrap(noise(i+69)+u*1.82f+u*u*.78f);
            float d=radius*(1-f)*(.7f+.74f*noise(23+i))*(body.first()?.46f:1);
            float b=a+f*2.45f-u*8;
            float dy=(noise(i+99)-.46f)*2.2f;
            var seed=off(hub,d*c(b),d*dy,d*s(b));
            var tail=off(hub,(d+.17f)*c(b-.18f),(d+.17f)*dy,(d+.17f)*s(b-.18f));
            var goal=mix(start,tip,.14f+.84f*noise(i+281));
            var head=mix(seed,goal,f*f);
            float alpha=sat(f*6)*sat((1-f)*7)*power*light;
            line(mix(tail,goal,max(0,f*f-.07f)),head,.017f+noise(i+599)*.038f,i%3==0?0xff4517:gold,alpha);
            if(i%3==0)mist(head,.13f,.12f,0xff600e,.42f*alpha);
        }
        for(int i=0;i<10+3*detail;i++){
            float f=wrap(noise(i+5)+u*2.96f);
            var p=mix(start,tip,f);
            float w=(.075f+.089f*(1-u))*s(f*3.14159);
            var edge=off(p,w*c(u*25+2*i),w*(.25+noise(i)),w*s(u*25+2*i));
            line(p,edge,.046f,hue(.25f+.66f*k),power*.91f);
        }
    }
    private void throwFlame(Vector3f origin,float t,int travel){
        float u=sat(1+t/travel);
        float strength=sat((6-t)/6);
        var end=v(0,0,0);
        var head=mix(origin,end,u);
        var axis=new Vector3f(origin).mul(-1);
        if(axis.lengthSquared()<1.e-6f)axis.set(0,0,1);
        axis.normalize();
        var r=new Vector3f(axis).cross(abs(axis.y)>.92f?v(1,0,0):v(0,1,0)).normalize();
        var up=new Vector3f(r).cross(axis).normalize();
        // The thin blade fan opens out into a compressed, twisting front.
        var base=mix(origin,head,.06f);
        core(base,head,.24f+.18f*u,0xff7611,strength*.85f);
        for(int i=0;i<5+detail*2;i++){
            float off=i*PI2/(5+detail*2);
            Vector3f last=null;
            for(int j=0;j<=16;j++){
                float f=j/16f, a=off+f*7.2f-1.8f*u;
                float size=sinp(f)*(.37f+1.37f*f)*(.55f+u);
                var p=mix(base,head,f).fma(c(a)*size,r).fma(s(a)*size,up);
                if(j!=0)line(last,p,.045f+.21f*f,i%2==0?0xff4408:0xffd469,strength*.8f);
                last=p;
            }
        }
        var side=new Vector3f(r).mul(.8f).fma(.6f,up);
        Vector3f last=null;
        for(int i=0;i<=28;i++){
            float f=i/28f-.5f;
            var p=new Vector3f(head).fma(2*f*(1.32f+4.8f*u),side).fma(-10*f*f,axis);
            if(last!=null)core(last,p,.34f*(1-1.86f*abs(f)),0xff9322,strength);
            last=p;
        }
        flash(head,2.3f+u*2.2f,0xffc45c,strength,.55f);
    }
    private static float sinp(float f){return s(3.14159*f);}
    private void tide(float t,float distance){
        float grow=sat(t/20),tail=sat((102-t)/46);
        float lead=150*(1-(float)pow(1-sat(t/54),2));
        float q=tail*(.6f+.4f*sat(distance/36));
        var hub=v(0,1.8+9*grow+.18*t,0);
        for(int i=0;i<3;i++){
            float age=t-i*3.8f;
            if(age<0)continue;
            float rad=150*(1-(float)pow(1-sat(age/54),2));
            float fall=sat((54-age)/22);
            ground(v(0,.74+i*.87,0),rad,1,i==0?0xfff0b2:0xff5314,q*.7f*fall,.13f+.011f*rad);
        }
        float size=(3+18*grow)*(1-.73f*sat((t-42)/64));
        for(int i=0;i<5+detail*3;i++){
            float phase=wrap(i*.618f+t*.012f);
            float a=i*2.39f+t*.13f;
            float r=size*(1.05f+.68f*phase);
            crescent(off(hub,0,(phase-.42f)*size,0),r,r*.91f,a,2.57f,1.35f+.21f*c(i),
                    .28f*s(i*1.72),r*.84f,r*.084f,i%3==0?0xffb235:0xfa3709,q*.63f*sinp(phase));
        }
        int count=48+detail*44;
        for(int i=0;i<count;i++){
            float a=i*2.4f, vertical=noise(i+881);
            float f=wrap(noise(i+311)+t*.017f);
            float r=(.15f+.81f*noise(156+i))*min(lead,76)*(.6f+.45f*f);
            float h=f*(4+25*vertical)+.15f*t;
            float spin=a+.85f*f;
            var p=v(r*c(spin),h,r*s(spin));
            float power=q*sinp(f);
            if((i&3)==0)chip(p,.15f,.28f,t*.1f,a,0x7a291a,power*.7f);
            else line(p,off(p,.56*s(spin),-.67f-vertical,-.56*c(spin)),.07f+.14f*vertical,
                    i%3==0?0xffdb82:0xff4710,power);
        }
    }
}
