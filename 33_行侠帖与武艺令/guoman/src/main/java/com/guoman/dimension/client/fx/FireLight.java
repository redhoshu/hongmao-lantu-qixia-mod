package com.guoman.dimension.client.fx;

import com.guoman.dimension.client.rig.FirePose;
import com.guoman.dimension.volumes.qixia.epic.FireDuel;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.LinkedHashMap;
import static com.guoman.dimension.client.fx.QixiaSwordBurstFx.*;
import static com.guoman.dimension.client.rig.FirePose.*;
import static java.lang.Math.*;

/** A world-space column, optical echoes and a rotating three-layer shield.
 * These only draw where a real actor has been rendered during this frame. */
public final class FireLight {
    private FireLight(){}
    private static final int GOLD=0xffb02d,HOT=0xff4e1f,CREAM=0xfff1bd,ROSE=0xffadca,
            PURPLE=0xd34eff,BLUE=0x67dbff;
    private static final LinkedHashMap<Mob,Cue> queue=new LinkedHashMap<>();
    public static void sample(Mob a,Cue cue){
        var mc=Minecraft.getInstance();
        if(a.level()!=mc.level || mc.player==null || a.isInvisibleTo(mc.player))return;
        if(!cue.theatre()){
            if(mc.level.getEntity(a.getId())!=a || mc.player.distanceToSqr(a)>48*48)return;
            float age=a.level().getGameTime()+1-((FireDuel.Lead)a).fireClock();
            if(cue.role()==CAT && age<42)SkillScroll.windUp(a,"火舞旋风",42,age);
            if(cue.role()==TIGER && age>=132 && age<167)SkillScroll.windUp(a,"护体真气",35,age-132);
            if(cue.role()==CAT && age>=144 && age<169)SkillScroll.windUp(a,"十成功力",25,age-144);
        }
        if(queue.size()<6 || queue.containsKey(a))queue.put(a,cue);
    }
    private static final LinkedHashMap<Mob,Vector3f[]> hands=new LinkedHashMap<>();
    public static void palm(Mob actor,int side,Vector3f point){
        if(queue.containsKey(actor) && point.isFinite() && point.lengthSquared()<16f)
            hands.computeIfAbsent(actor,k->new Vector3f[2])[side]=point;
    }
    static void clear(){queue.clear();hands.clear();FiveArts.clear();}
    static boolean pending(){return !queue.isEmpty();}
    private static float sinf(double x){return (float)sin(x);}
    private static float cosf(double x){return (float)cos(x);}
    private static float frac(float x){return x-(float)floor(x);}
    private static Vec3 pt(float angle,float y,float r){return new Vec3(cosf(angle)*r,y,sinf(angle)*r);}
    static void render(Vec3 eye,Matrix4f camera,float partial){
        int quality=BladeLight.quality();
        for(var entry:queue.entrySet()){
            var mob=entry.getKey();var c=entry.getValue();
            Vec3 center=(c.theatre()?mob.position():mob.getPosition(partial)).subtract(eye);
            if(!mob.isAlive() || mob.level()!=Minecraft.getInstance().level)continue;
            var m=new Matrix4f(camera).translate((float)center.x,(float)center.y,(float)center.z);
            if(!c.theatre())FiveArts.ribbons(m,mob,c,hands.get(mob),partial,quality);
            if(c.role()==CAT)white(m,c,quality);
            if(c.role()==TIGER)black(m,c.f(),quality,!c.theatre());
        }
    }
    static void finish(Vec3 eye,Matrix4f camera,float partial){
        if(!FiveArts.enabled())return;
        FiveArts.draw(queue,eye,camera,partial);
    }
    /** A rising ribbon sampled as a strip, tapering on both ends. */
    static void coil(Matrix4f m,float angle,float turns,float base,float height,float bottom,
                             float top,float breadth,int color,float alpha,int steps){
        if(alpha<=.005f)return;
        FX.setView(m);
        Vector3f a=new Vector3f(),b=new Vector3f(),c=new Vector3f(),d=new Vector3f();
        float last=0;
        for(int j=0;j<=steps;j++){
            float t=j/(float)steps,ang=angle+t*turns*6.283185f, sin=sinf(ang),cos=cosf(ang);
            float r=bottom+(top-bottom)*t+.048f*sinf(ang*3.4f);
            float y=base+height*t+.06f*cosf(ang*1.3);
            float mid=sinf(PI*t),w=breadth*mid*(.86f+.14f*sin);
            c.set(cos*(r-w*.27f),y-w*.53f,sin*(r-w*.27f));
            d.set(cos*(r+w*.32f),y+w*.47f,sin*(r+w*.32f));
            float next=alpha*min(1,mid*4f);
            if(j>0)FX.silk(a,b,c,d,(t-1f/steps)*3,t*3,color,last,next);
            a.set(c);b.set(d);last=next;
        }
    }
    private static final Matrix4f puff=new Matrix4f();
    private static void billow(Matrix4f m,Vec3 pos,int type,float x,float y,int color,float alpha,float rot){
        if(alpha<=.004f || x<=0 || y<=0)return;
        // Rebuild a camera-facing plane at the transformed point, before perspective.
        puff.set(m).translate((float)pos.x,(float)pos.y,(float)pos.z);
        float px=puff.m30(),py=puff.m31(),pz=puff.m32();
        if(pz>-.07f)return;
        FX.setView(puff.translation(px,py,pz).rotateZ(rot));
        FX.veil(type,x,y,color,alpha);
    }
    private static void ashes(Matrix4f m,float f,int q){
        if(f<2277 || f>2584)return;
        float t=ramp(f,2277,2428);
        float heat=pulse(f,2277,2295,2330,2441);
        float smoke=pulse(f,2282,2329,2405,2474);
        float rebound=pulse(f,2465,2506,2541,2584);
        float wave=max(smoke,rebound);
        float radius=1+5.7f*t;
        if(f>2460)radius=1.01f+5.79f*ramp(f,2460,2551);
        billow(m,new Vec3(0,1.26,0),0,radius*1.41f,radius*1.12f,HOT,heat*.91f,0);
        billow(m,new Vec3(0,1.14,0),0,radius,radius*.8f,GOLD,heat*.92f,0);
        int count=13+q*7;
        for(int j=0;j<count;j++){
            float a=j*2.39996f,k=frac(j*.618f),r=radius*(.64f+.36f*k);
            float up=.19f+(1-k)*1.02f*wave;
            float scale=(.71f+.34f*k)*max(.06f,wave);
            Vec3 pt=pt(a,up,r);
            billow(m,pt,3,1.92f*scale,1.31f*scale,j%3==0?0xff4b11:0xff952e,.86f*wave,a+f*.007f);
            if(j%3==0)billow(m,pt(a,.42f+2*t,r*.6f),0,1.21f*scale,2.15f*scale,GOLD,.74f*heat,a);
            float spark=frac(j*.49f+(f-2276)*.008f);
            ray(m,pt(a,2.07f*spark,r),pt(a,.1f+2.51f*spark,r+.54f*spark),.023f,GOLD,wave*(1-spark));
        }
    }
    private static void fire(Matrix4f m,float f,float energy,int q){
        if(energy<=.005f)return;
        Matrix4f tilted=new Matrix4f(m).translate(0,.93f,0).rotateZ(-.32f-.61f*sinf(f*.058)).rotateX(.54f*cosf(f*.096));
        for(int k=0;k<2;k++){
            float angle=f*.22f+k*3.14159f, reach=1.15f+.24f*cosf(.092*f);
            arc(tilted,reach,0,angle,3.06f,.36f,.08f,.43f,HOT,.91f*energy);
            arc(tilted,reach-.034f,.03f,angle+.18f,2.65f,.36f,.08f,.27f,GOLD,energy);
            arc(tilted,reach-.098f,.052f,angle+.42f,2.22f,.36f,.08f,.093f,CREAM,.95f*energy);
            float t=angle+2.67f;
            Vec3 head=new Vec3(sinf(t)*reach,.36f*sinf(t)+.07f,cosf(t)*reach);
            flare(tilted,head,GOLD,.225f,energy,f);
            for(int j=0;j<12;j++){
                float point=t-j*.122f;
                float sz=.37f*(1-j/13f);
                Vec3 p=new Vec3(sinf(point)*reach,.36f*sinf(point)+.075f,cosf(point)*reach);
                billow(tilted,p,0,sz*1.42f,sz*1.28f,0xff2508,.82f*energy,point);
                billow(tilted,p,0,sz*.86f,sz*.74f,0xffb207,.85f*energy,point);
            }
            for(int i=0;i<4+q*3;i++){
                float u=frac(i*.618f+f*.028f);
                float a=t-2.5f*u;
                ray(tilted,pt(1.57f-a,.44f*sinf(a)+u*u,reach+.17f*u),
                        pt(1.57f-a+.1f,.42f*sinf(a)+u*u*.85f,reach+.14f*u),.013f,GOLD,energy*(1-u));
            }
        }
    }
    private static void ward(Matrix4f m,float f,float alpha,int q){
        if(alpha<=.005f)return;
        var mid=new Matrix4f(m).translate(0,1.23f,0);
        billow(mid,Vec3.ZERO,2,1.67f,1.79f,0x2346f8,alpha*.84f,f*.037f);
        billow(mid,Vec3.ZERO,2,1.51f,1.67f,0x00dacf,alpha*.51f,-f*.021f);
        float r=1.48f+.067f*sinf(f*.19);
        for(int i=0;i<4+q;i++){
            var plane=new Matrix4f(mid).rotateY(f*.017f+i*2.4f).rotateX(.41f+i*.51f);
            int color=i%2==0?BLUE:PURPLE;
            FX.setView(plane);
            FX.ring(0,0,r,r,0,color,.4f*alpha,.034f);
            arc(plane,r,0,-f*.098f+i,4.8f,.07f,.01f,.17f,color,.8f*alpha);
            arc(plane,r+.03f,.05f,-f*.098f+i,3.75f,.07f,.02f,.038f,0xe6fbff,.9f*alpha);
        }
        for(int i=0;i<3+q;i++){
            float y=frac(i*.36f+f*.018f),a=f*.096f+i*2.51f;
            float rad=r*(float)Math.sqrt(max(0,4*y*(1-y)));
            Vec3 start=pt(a,(2*y-1)*r,rad);
            for(int j=1;j<=5;j++){
                float t=y+j*.021f,theta=a+j*.093f+.057f*sinf(i+f*.69+j*3.9);
                Vec3 end=pt(theta,(2*t-1)*r,r*(float)Math.sqrt(max(0,4*t*(1-t))));
                if(t<1)ray(mid,start,end,.012f,i%2==0?BLUE:PURPLE,.63f*alpha);
                start=end;
            }
        }
        coil(m,f*.11f,1.85f,.03f,2.42f,.86f,.94f,.18f,PURPLE,.65f*alpha,34);
    }
    private static void white(Matrix4f base,Cue cue,int q){
        float f=cue.f();
        var body=new Matrix4f(base).translate(0,lift(cue),0);
        if(f<546){
            for(int t:new int[]{67,90,135,175,189,203,218,231,246,260,333,361,391,407,429,444,477}){
                if(f<t || f>t+12)continue;
                float u=(f-t)/12;
                if(t==67 || t==90 || t==333 || t==477)
                    PrismStyle.slash(base,3.5f+u*8.5f,3.5f,4.2f,1.75f,1.82f,
                            t==67?-1.23f:t==90?.57f:-.24f,.84f,q);
                float y=t==135?.18f:t<300?1.28f:1.04f;
                flare(base,new Vec3(0,y,0),CREAM,.32f+u*.51f,1-u,f);
                arc(base,.58f+1.17f*u,y,f*.107f,3.64f,.24f,.12f,.13f,0xf4f5ff,.79f*(1-u));
            }
            return;
        }
        float wind=pulse(f,557,693,1334,1429)*(.56f+.44f*pulse(f,690,730,921,949));
        if(!cue.theatre())wind*=.37f*(1-clearWind(f));
        if(wind>.01f){
            float power=ramp(f,611,747);
            float height=2f+power*(cue.theatre()?6.5f:3.7f);
            for(int j=0;j<6+q*2;j++){
                float y=frac(f*.008f+j*.618f),a=f*.116f+j*2.4f;
                float r=1.39f+y*1.73f;
                billow(base,pt(a,y*height,r),3,1.94f+r*.61f,.43f+y*.46f,
                        j%3==0?0xff853c:0xf1628b,wind*(.28f+.23f*y),.18f*cosf(a));
            }
            for(int i=0;i<3+q;i++){
                float k=i*1.257f-f*.146f;
                coil(base,k-.26f,1.42f,.17f+i*.05f,height,1.05f+i*.18f,3.42f,.85f+i*.13f,
                        i%2==0?0xff594a:0xff86b5,wind*.46f,36+q*7);
                float radius=1.1f+power*.31f+.07f*i;
                int col=i%2==0?ROSE:CREAM;
                coil(base,k,1.76f,.13f+i*.11f,height,radius,2.07f+power*1.53f,.31f+.11f*i,col,
                        wind*(.78f-.07f*i),31+q*10);
                coil(base,k-.06f,1.75f,.12f+i*.11f,height,radius-.06f,2.1f+power*1.53f,.069f,0xfffbec,
                        wind*.92f,36);
            }
            for(int i=0;i<8+q*6;i++){
                float t=frac(.618f*i+f*.018f);
                float rad=1.63f+t*1.73f;
                var p=new Matrix4f(base).rotateY(i*2.34f+f*.215f).translate(rad,t*height,0).rotateY(.85f).rotateZ(.16f);
                FX.setView(p);FX.streak(-.54f,0,.37f,.05f,.031f,CREAM,.82f*wind*sinf(t*PI));
            }
        }
        fire(body,f,max(!cue.theatre() && FiveArts.enabled()?0:pulse(f,942,961,1080,1096),pulse(f,1255,1285,1329,1347)),q);
        float kindle=pulse(f,1840,1874,2246,2285);
        if(kindle>.01f){
            for(int i=0;i<4;i++){
                int col=i%2==0?GOLD:CREAM;
                float t=frac(f*.041f+i*.27f),a=i*1.57f+f*.038f;
                ray(body,pt(a,-.1f+t,1.06f),pt(a,1.9f+t*2.13f,.99f),.018f,col,.83f*kindle);
                arc(body,.84f+i*.17f,.47f*i,-f*.173f+i,4.24f,.12f,.02f,.14f,col,.67f*kindle);
            }
        }
    }
    private static void black(Matrix4f m,float f,int q,boolean live){
        float chi=pulse(f,919,938,980,1040)*(live?.44f:1);
        if(chi>.01f){
            Vec3 center=new Vec3(0,1.48,0);
            flare(m,center,PURPLE,.57f,chi,f);
            for(int j=0;j<8;j++){
                float a=j*.785f+f*.099f;
                billow(m,pt(a,1.26f+1.06f*cosf(a*2),.74f),0,.81f,1.18f,0x8e06ff,chi*.75f,a);
            }
            for(int k=0;k<4;k++){
                coil(m,f*.15f+k*1.57f,1.14f,.04f,2.83f,1.33f,.27f,.24f,PURPLE,chi*.93f,32);
                arc(m,1.42f,.08f,k*1.45f+f*.126f,3.3f,.02f,.06f,.16f,0x914eff,.86f*chi);
            }
        }
        float brace=pulse(f,977,991,1213,1265);
        if(brace>.01f)for(int j=0;j<7;j++){
            float a=j*.897f;
            Vec3 s=pt(a,.06f,.22f),end=pt(a+.08f,.08f,1.44f*ramp(f,985,1175));
            ray(m,s,end,.021f,0x9871db,.49f*brace);
        }
        if(!live || !FiveArts.enabled())ward(m,f,pulse(f,1898,1931,2235,2282),q);
        float down=pulse(f,2215,2240,2294,2317);
        if(down>.01f){
            Vec3 tip=new Vec3(0,1.16+6.34*(1-ramp(f,2220,2286)),0);
            ray(m,tip,tip.add(0,6.1,0),.27f,PURPLE,.85f*down);
            ray(m,tip,tip.add(0,6.1,0),.114f,CREAM,down);
            flare(m,tip,GOLD,.48f,down,f);
            for(int i=0;i<3;i++)
                coil(m,f*.21f+i*2.1f,1.15f,(float)tip.y,4.1f,.16f,1.11f,.2f,i==1?GOLD:PURPLE,down,35);
        }
        ashes(m,f,q);
        if(f>=2278&&f<2456){
            float t=ramp(f,2278,2426),flash=pulse(f,2278,2290,2308,2390);
            flare(m,new Vec3(0,1,0),GOLD,1.37f+2.32f*t,flash,f);
            int count=10+q*6;
            for(int k=0;k<count;k++){
                float a=k*2.39996f,r=1+4.48f*sqrtf(t+.05f);
                float h=.28f+2*frac(k*.68f);
                ray(m,pt(a,h,r*.52f),pt(a,h*1.75f,r),.028f,
                        k%3==0?PURPLE:k%3==1?HOT:CREAM,flash);
            }
            for(int i=0;i<3;i++){
                float u=ramp(f,2282+i*11,2390+i*23);
                if(u<=0 || u>=1)continue;
                for(int k=0;k<3;k++)arc(m,.63f+6.7f*sqrtf(u),.22f+i*.31f,k*2.094f+i+.03f*f,
                        2.72f,.13f,.12f,.63f-i*.13f,i==0?CREAM:i==1?GOLD:HOT,sinf(PI*u)*.89f);
            }
        }
    }
    private static float sqrtf(float x){return (float)sqrt(x);}
    /** Reuse the duel motifs on EF's independent heavy attacks. */
    static void accent(Matrix4f actor,int family,float elapsed,float load,float active){
        if(family!=7 && family!=8 && family!=9)return;
        float t=elapsed/max(load,1f),strength=ramp(t,0,.55f)*(1-ramp(elapsed,load+active,load+active+6));
        if(strength<.03f)return;
        if(family==7){
            fire(actor,elapsed*1.56f,strength*.79f,BladeLight.quality());
            coil(actor,-elapsed*.46f,1.58f,.1f,3.14f,.77f,1.65f,.18f,GOLD,strength,38);
        }else if(family==9){
            ward(actor,elapsed*2.41f,strength*.89f,BladeLight.quality());
        }else{
            var source=new Vec3(0,1.39,.66);
            flare(actor,source,PURPLE,.26f+strength*.25f,strength,elapsed*3);
            coil(actor,elapsed*.41f,1.33f,.12f,2.17f,1.21f,.45f,.27f,PURPLE,strength,41);
        }
    }
}
