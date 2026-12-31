package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.epic.FireDuel;
import com.guoman.dimension.volumes.qixia.fx.FireFront;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import java.util.LinkedHashMap;
import java.util.UUID;

import static com.guoman.dimension.client.fx.QixiaSwordBurstFx.*;
import static com.guoman.dimension.client.rig.FirePose.*;
import static com.guoman.dimension.volumes.qixia.epic.FireCloud.*;
import static java.lang.Math.*;

/** Observed weather, independent of the entity render list. Only sends vertices to the shared light pass. */
public final class FireSky {
    private FireSky(){}
    private record Observation(FireFront message,long arrived){}
    private static final LinkedHashMap<UUID,Observation> fronts=new LinkedHashMap<>();
    private static final int GOLD=0xffb022,HOT=0xff4513,CREAM=0xffedc4;
    private static ClientLevel level;
    private static Vec3 stage,mark;
    private static float stageFrame;
    static void clear(){
        fronts.clear();level=null;stage=mark=null;stageFrame=-1;
    }
    public static void receive(FireFront p){
        var world=Minecraft.getInstance().level;
        if(world==null || !world.dimension().location().equals(p.dimension()))return;
        if(level!=world){clear();level=world;}
        var previous=fronts.get(p.caster());
        if(previous!=null && previous.message.start()>p.start())return;
        if(p.age()<0){fronts.remove(p.caster());return;}
        if(p.charge()>160 || p.charge()>0 && (p.charge()<6 || p.age()>p.charge()) || p.age()>=FireDuel.END || !Double.isFinite(p.eye().lengthSqr()+p.contact().lengthSqr()))return;
        if(previous==null && fronts.size()>=12)fronts.pollFirstEntry();
        fronts.put(p.caster(),new Observation(p,world.getGameTime()));
    }
    /** Called by the creative-only stage once per rendered frame. No packets or level effects. */
    public static void stage(Vec3 anchor,Vec3 strike,float f){
        if(f<546 || f>2583)return;
        stage=anchor;mark=strike;stageFrame=f;
    }
    static boolean pending(){return stage!=null || !fronts.isEmpty();}
    static void render(Vec3 eye,Matrix4f camera,float partial){
        try{
            if(stage!=null)draw(camera,eye,stage,mark,stageFrame,false,-1);
            if(level==null || level!=Minecraft.getInstance().level)return;
            long now=level.getGameTime();
            var entries=fronts.values().iterator();
            while(entries.hasNext()){
                var record=entries.next();var front=record.message;
                long delta=now-record.arrived;
                long age=now+1-front.start();
                if(abs(age-front.age()-delta)>4)age=front.age()+delta;
                if(delta>23 || age>=FireDuel.END || age<0){entries.remove();continue;}
                if(eye.distanceToSqr(front.eye())>=760*760)continue;
                boolean solo=front.charge()>0;
                float f;
                if(solo){
                    // Stop just ahead of contact until the actual release packet. An
                    // interrupted technique never displays a false explosion.
                    if(front.age()==front.charge()){
                        if(delta>=16){entries.remove();continue;}
                        f=2285+(delta+partial)*(298f/16);
                    }else{
                        if(age>front.charge()+5){entries.remove();continue;}
                        f=soloFrame((age+partial)/front.charge());
                    }
                }else f=FireDuel.frame(age+partial);
                draw(camera,eye,front.eye(),front.contact(),f,solo,solo?-1:age+partial);
            }
        }finally{FX.sky(false);stage=mark=null;}
    }
    private static float soloFrame(float t){
        if(t<.26f)return 550+(t/.26f)*824;
        if(t<.55f)return 1374+(t-.26f)/.29f*156;
        return 1530+min(1,(t-.55f)/.45f)*744;
    }
    private static Matrix4f atPoint(Matrix4f camera,Vec3 delta){
        return new Matrix4f(camera).translate((float)delta.x,(float)delta.y,(float)delta.z);
    }
    private static Vec3 polar(double angle,double h,double r){return new Vec3(cos(angle)*r,h,sin(angle)*r);}
    private static void draw(Matrix4f camera,Vec3 eye,Vec3 origin,Vec3 strike,float f,boolean solo,float age){
        float action=age<0?-1:FireDuel.poseFrame(age);
        int q=BladeLight.quality();
        Vec3 delta=origin.subtract(eye);
        Matrix4f m=atPoint(camera,delta);
        boolean close=delta.lengthSqr()<145*145;
        if(close && !solo)ground(m,camera,eye,strike,f,q);
        // Only the near-field rising spiral follows the new pose timeline.
        // Pull strength, server damage and the large weather front stay in sync.
        if(action>=0 && f<1428)f=action;
        if(f<546 || f>2583)return;
        FX.sky(true);
        try {
            var impact=atPoint(camera,strike.subtract(eye));
            if(solo)impact.scale(.15f,.32f,.15f);
            boolean inside=solo && delta.horizontalDistanceSqr()<2.8;
            PrismStyle.storm(m,impact,f,q,close && !inside,solo,inside,action);
            if(f<1322 || f>=2472)return;
            float t=ramp(f,1340,1445),launch=pulse(f,1322,1354,1440,1481);
            if(launch>.005f && !inside){
                Vec3 tip=new Vec3(0,1.87+(HEIGHT-1.87)*t,0);
                flare(m,tip,GOLD,.39f+t*1.72f,launch,f);
                ray(m,tip,tip.add(0,-.8-24*t,0),.09f+t*.26f,GOLD,launch);
            }
            float p=opacity(f),r=radius(f);
            if(r>.1f && p>.005f){
                var top=new Matrix4f(m).translate(0,HEIGHT,0).rotateY(-.0018f*f);
                FX.setView(top);
                FX.canopy(r,f*.022f,p*.89f,q,action<0?-1:f);
                if(action>=0)p*=.29f*ramp(f,1469,1505);
                for(int j=0;j<3+q;j++){
                    float angle=f*.013f+j*2.39996f;
                    float scale=(.28f+j*.161f);
                    arc(top,r*scale,r*.042f*scale,angle,2.9f,scale*1.7f,scale,r*.046f,
                            j%2==0?GOLD:HOT,p*.53f);
                }
                for(int j=0;j<3;j++)FireLight.coil(top,f*.034f+j*2.0944f,1.23f,-.025f*r,.088f*r,
                        .02f*r,.69f*r,.08f*r,j==0?CREAM:GOLD,p*.28f,50);
                FX.setView(new Matrix4f(top).rotateX(1.570796f).rotateZ(f*.017f));
                FX.veil(1,.34f*r,.34f*r,GOLD,p*.41f);
            }
            boolean paired=action>=0 && FiveArts.enabled();
            // Give the descent six simulation ticks while preserving the original
            // ground-contact cue, maximum radius and all gameplay clocks.
            if(paired && f>=1490 && f<1520)f=1510+(f-1490)/3;
            if(paired && f>1510 && f<2378)FiveArts.impact(m,delta,f,close,age);
            float col=paired?pulse(f,1510,1520,2286,2378):pulse(f,1514,1533,2286,2378);
            if(col>.005f && !inside)column(m,f,solo?col*.38f:paired?col*.32f:col,q,close,paired);
            if(close && !solo && f>=2192&&f<2292){
                float u=ramp(f,2192,2284),power=pulse(f,2192,2209,2283,2292);
                var aim=strike.subtract(origin);
                var nose=aim.scale(u).add(0,1.33+6.1*(1-u)+3*sin(u*PI),0);
                ray(m,nose,nose.add(aim.scale(-.32)).add(0,2.4,0),.19f,GOLD,power);
                flare(m,nose,CREAM,.37f,power,f);
            }
        }finally{FX.sky(false);}
    }
    private static void column(Matrix4f m,float f,float col,int q,boolean close,boolean paired){
        float end=HEIGHT*(1-(paired?ramp(f,1510,1520):ramp(f,1514,1533)));
        float height=HEIGHT-end,beam=.44f+.32f*ramp(f,2142,2212);
        Vec3 root=new Vec3(0,end+.03,0);
        // A tapering funnel. Width at ground stays small enough to read the swordsman's silhouette.
        for(int i=0;i<4+q;i++){
            float a=f*.065f+6.283185f*i/(4+q);
            FireLight.coil(m,a,1.45f,end,height,.42f,3.9f,2.22f,i%2==0?HOT:GOLD,.61f*col,50);
            FireLight.coil(m,a+.47f,1.03f,end+.7f*height,.31f*height,2.84f,18.72f,4.83f,
                    i%2==0?GOLD:HOT,.56f*col,39);
        }
        var ceiling=new Vec3(0,HEIGHT,0);
        var knee=new Vec3(0,min(HEIGHT,end+9),0);
        if(height>9){
            ray(m,knee,ceiling,beam*3,HOT,.35f*col);
            ray(m,knee,ceiling,beam,GOLD,.77f*col);
        }
        ray(m,root,knee,beam*1.32f,HOT,.33f*col);
        ray(m,root,knee,beam*.37f,GOLD,.72f*col);
        flare(m,ceiling,GOLD,3.7f,col,f);
        if(!close)return;
        for(int j=0;j<4+q;j++)FireLight.coil(m,f*.125f+1.507f*j,1.44f,end,9,.85f,.46f,
                j%2==0?.17f:.48f,j%2==0?CREAM:HOT,.68f*col,32);
        flare(m,knee,GOLD,.66f,col,f);
    }
    private static void ground(Matrix4f m,Matrix4f camera,Vec3 eye,Vec3 strike,float f,int q){
        float radius=reach(f),p=wind(f);
        if(radius>1 && p>.01){
            for(int j=0;j<4+q;j++){
                float a=f*.046f+j*2.399963f;
                arc(m,radius,.33f,a,1.68f,.15f,.12f,.86f,0xffb169,.4f*p);
                float u=(j*.381966f+f*.0038f)%1;
                float r=1+(radius-1)*(1-u);
                arc(m,r,.63f+u*.9f,a+u*2,1.32f,.42f,.04f,.25f,CREAM,.53f*p);
            }
            // Whipping orange motes travel from the periphery into the updraft.
            for(int k=0;k<18+q*15;k++){
                float t=(k*.618034f+f*.0076f)%1;
                float a=f*.041f+2.399963f*k+t*2.9f,r=1.32f+(radius-1.32f)*(1-t)*(1-t);
                float lift=.29f+t*t*(k%3==0?5.1f:2.4f);
                ray(m,polar(a,lift,r),polar(a-.18,lift-.07,r+.26),.032f,k%2==0?CREAM:GOLD,
                        .64f*(float)sin(t*PI)*p);
            }
        }
        float burn=pulse(f,1515,1540,2212,2263);
        if(burn>.01f)for(int k=0;k<4;k++)
            arc(m,CORE,.12f,f*.044f+k*1.57f,2.24f,.021f,.05f,.53f,k%2==0?HOT:GOLD,burn*.82f);
        if(f<2222 || f>=2460)return;
        var impact=atPoint(camera,strike.subtract(eye));
        float telegraph=pulse(f,2222,2240,2274,2287);
        for(int i=0;i<5 && telegraph>.01f;i++)
            arc(impact,WAVE,.29f,i*1.25664f+f*.011f,1.74f,.11f,.23f,.85f,0xff5d21,telegraph*.59f);
        float r=wave(f),energy=pulse(f,2285,2292,2397,2457);
        if(r<.12f || energy<.01f)return;
        for(int j=0;j<6+q;j++){
            float a=j*6.283185f/(6+q);
            arc(impact,r,.45f,a,1.42f,.17f,.31f,1.39f,HOT,.94f*energy);
            arc(impact,r*.99f,.75f,a+.31f,1.32f,.15f,.14f,.6f,CREAM,.9f*energy);
            var at=polar(a+.012f*f,.73f,r*.96f);
            FX.setView(atPoint(impact,at).rotateY(-a-.012f*f+1.5708f));
            FX.veil(3,4.7f,1.98f,0xff8741,.58f*energy);
        }
    }
}
