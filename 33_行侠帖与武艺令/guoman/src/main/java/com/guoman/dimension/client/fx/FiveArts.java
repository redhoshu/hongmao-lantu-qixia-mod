package com.guoman.dimension.client.fx;

import com.guoman.dimension.client.rig.FirePose;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.io.IOException;
import java.util.Map;
import static com.guoman.dimension.client.fx.QixiaSwordBurstFx.*;
import static com.guoman.dimension.client.rig.FirePose.*;
import static java.lang.Math.*;
import static com.guoman.dimension.volumes.qixia.epic.FireCloud.HEIGHT;

/** In-level effects. All distances are blocks; nothing binds the film targets,
 * reads the player's colour buffer, or changes field of view or camera angles. */
final class FiveArts {
    private FiveArts(){}
    private static final ResourceLocation BRUSH=id("textures/huowu/brush.png"), AIR=id("textures/huowu/wind.png");
    private static final float PI2=6.28318531f;
    private static ShaderInstance light;
    private static boolean failed;
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("guoman",path);}
    static void register(RegisterShadersEvent event){
        light=null;failed=false;
        try{
            event.registerShader(new ShaderInstance(event.getResourceProvider(),id("huowu_field"),
                    DefaultVertexFormat.POSITION_TEX_COLOR),s->light=s);
        }catch(IOException | RuntimeException ex){
            LogUtils.getLogger().warn("Falling back to geometry for the forest duel",ex);
        }
    }
    static boolean enabled(){return !failed && light!=null && QixiaSwordLight.available();}
    private static float cs(double t){return (float)cos(t);}
    private static float sn(double t){return (float)sin(t);}
    private static float yaw(Mob a,float partial){
        return (float)toRadians(180-FirePose.bodyYaw(a,partial));
    }
    private static Matrix4f orbitPlane(Matrix4f m,Mob a,float partial){
        return new Matrix4f(m).translate(0,.975f,0).rotateY(yaw(a,partial)+ORBIT_Y).rotateX(ORBIT_X);
    }
    private static Matrix4f billboard(Matrix4f origin,float x,float y,float z){
        var v=origin.transformPosition(x,y,z,new Vector3f());
        return new Matrix4f().translation(v);
    }
    private static void spark(Matrix4f m,float x,float y,float z,int tint,float r,float power){
        FX.setView(billboard(m,x,y,z));
        FX.glow(0,0,r*2.5f,r*2.5f,tint,power*.54f);
        FX.glow(0,0,r,r,0xffefd5,power);
    }
    // A bright moving head, a reflected surface and a much fainter return path.
    private static void loop(Matrix4f m,float rx,float ry,float phase,float length,float energy,float weight,int tint){
        if(energy<=.01f)return;
        int n=38;
        FX.setView(m);
        Vector3f a=new Vector3f(),b=new Vector3f(),c=new Vector3f(),d=new Vector3f();
        float last=0;
        for(int j=0;j<=n;j++){
            float u=(float)j/n,angle=phase-u*length,x=cs(angle),y=sn(angle);
            float head=(1-u)*(1-u),w=weight*(.34f+head);
            c.set(x*(rx-w),y*(ry-w),0);
            d.set(x*(rx+w),y*(ry+w),0);
            float glow=energy*(.36f+head)*min(1,(1-u)*4);
            if(j!=0)FX.silk(a,b,c,d,(j-1)*2.5f/n,u*2.5f,tint,last,glow);
            a.set(c);b.set(d);last=glow;
        }
        spark(m,rx*cs(phase),ry*sn(phase),0,tint,.092f,energy);
    }
    private static void palms(Matrix4f m,Mob mob,Vector3f[] hands,float f,float partial){
        float power=pulse(f,560,578,668,698);
        if(power<.01f)return;
        float u=f-578,above=pulse(f,578,585,591,602),together=pulse(f,607,616,621,631);
        var facing=new Matrix4f(m).rotateY(yaw(mob,partial));
        for(int i=0;i<2;i++){
            float sign=i==0?1:-1;
            Vector3f grip=hands==null?null:hands[i];
            if(grip==null)grip=new Vector3f(.55f*sign,1.03f,0).rotateY(yaw(mob,partial));
            spark(m,grip.x,grip.y,grip.z,0xff8358,.177f,power);
            float arch=1-ramp(f,581,589);
            if(arch>.01f){
                var arc=new Matrix4f(facing).translate(0,1.09f,-.64f).rotateY(.27f*sign);
                loop(arc,1.63f+.27f*sign,1.25f+.64f*ramp(f,578,583)+.23f*sign,
                        (i==0?.03f:3.11f)+sign*u*.085f,-sign*3.24f,power*arch,.066f,0xffb3bc);
            }
            float split=1.17f*(1-together)+.14f+.55f*ramp(f,632,643);
            float phase=sign*u*.52f+.31f,vertical=ramp(f,639,668);
            Vector3f path=new Vector3f(sign*split,.82f+.16f*sn(phase)+above*1.89f+
                    vertical*(i==0?1.65f:.51f),-.37f+.47f*cs(phase*.44)).rotateY(yaw(mob,partial));
            path.lerp(grip,.41f-.35f*above-.20f*vertical);
            var wheel=new Matrix4f(m).translate(path).rotateY(yaw(mob,partial)+.37f*sn(phase))
                    .rotateZ(sign*(.16f+.99f*vertical)).rotateX(1.25f+sign*.14f*sn(u*.25));
            float intensity=power*ramp(f,580,585)*1.32f;
            float radius=.83f+.23f*together+.25f*vertical;
            loop(wheel,radius,radius*.95f,phase,sign*5.81f,1.38f*intensity,.084f,0xffaf70);
            loop(wheel,radius*.92f,radius*.93f,phase-1.4f*sign,sign*4.32f,intensity,.039f,0xffa6c2);
            if(f>=599 && f<=656){
                var high=new Matrix4f(facing).translate(1.23f*cs(phase*.59+i),2.3f+.14f*sn(phase),0)
                        .rotateZ(sign*.23f).rotateX(1.48f);
                loop(high,.77f,.72f,-phase,-sign*5.95f,pulse(f,599,606,641,656),.051f,0xffd5ac);
            }
        }
    }
    static void ribbons(Matrix4f m,Mob actor,Cue c,Vector3f[] hands,float partial,int quality){
        float f=c.f();
        if(c.role()==CAT){
            palms(m,actor,hands,f,partial);
            float four=doubles(f);
            if(four>.01f){
                var center=orbitPlane(m,actor,partial);
                for(int i=0;i<4;i++){
                    float a=orbit(f)+i*1.57079633f;
                    float r=FirePose.distance(f);
                    loop(center,r,r,a,1.8f,four,.083f,0xffbaff);
                    spark(center,cs(a)*r,sn(a)*r,0,0xff2963,.36f,.41f*four);
                }
            }
            if(f>=945 && f<992){
                float u=pulse(f,945,950,984,992);
                var cut=new Matrix4f(m).translate(0,1,0).rotateY(yaw(actor,partial)-.78f)
                        .rotateX(.25f*sn(f*.54f));
                loop(cut,1.19f,1.08f,-f*.42f,2.17f,u*.77f,.084f,0xff481e);
                spark(m,0,.97f,0,0xff520d,1.12f,u*.76f);
                // Broken streaks occupy the space behind the aerial turn.
                for(int i=0;i<6+quality*2;i++){
                    float t=(f*.071f+i*.618034f)%1;
                    var track=new Matrix4f(m).translate(0,.1f+i*.216f,0)
                            .rotateY(yaw(actor,partial)+i*.381f).rotateZ(.13f*sn(i+f*.085));
                    loop(track.rotateX(1.52f),1.51f+t*.76f,1.44f+t*.54f,
                            -t*PI2+i,1.67f,sn(t*PI)*u*.93f,.051f,i%2==0?0xff8a56:0xffce90);
                }
            }
        }else if(c.role()==TIGER){
            float palm=pulse(f,1884,1902,1917,1932)+.62f*pulse(f,1947,1956,1963,1978);
            if(palm>.01f && hands!=null)for(var p:hands)if(p!=null){
                var glow=billboard(m,p.x,p.y+.13f,p.z);
                FX.setView(glow);
                FX.veil(0,.42f,.78f,0x9934ff,palm*1.32f);
                spark(glow,0,-.13f,0,0xc175ff,.21f,palm);
            }
            float pad=pulse(f,1887,1903,2188,2264);
            if(pad>.01f){
                var heel=new Matrix4f(m).translate(0,.05f,0).rotateX(1.57079633f);
                for(int i=0;i<2;i++){
                    float u=(f*.036f+i*.5f)%1;
                    loop(heel,.42f+u*1.72f,.42f+u*1.72f,f*.131f+3.14f*i,6.28f,pad*(1-u),.141f,0xf99bfa);
                }
            }
        }
    }

    private static BufferBuilder start(float kind,float time,float alpha,float cel){
        light.safeGetUniform("PassData").set(kind,time,alpha,cel);
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
    }
    private static void plane(BufferBuilder b,Matrix4f m,float rx,float ry){
        b.addVertex(m,-rx,-ry,0).setUv(0,1).setColor(-1);
        b.addVertex(m,rx,-ry,0).setUv(1,1).setColor(-1);
        b.addVertex(m,rx,ry,0).setUv(1,0).setColor(-1);
        b.addVertex(m,-rx,ry,0).setUv(0,0).setColor(-1);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }
    private static final float[][] SPHERE=sphere(40,24);
    private static float[][] sphere(int sectors,int bands){
        float[][] list=new float[sectors*bands*4][3];
        int k=0;
        for(int j=0;j<bands;j++)for(int i=0;i<sectors;i++)for(int corner=0;corner<4;corner++){
            double lat=PI*((j+(corner>1?1:0))/(double)bands-.5);
            double lon=PI2*(i+(corner==1||corner==2?1:0))/sectors;
            float[] v=list[k++];
            v[0]=cs(lat)*cs(lon);v[1]=sn(lat);v[2]=cs(lat)*sn(lon);
        }
        return list;
    }
    private static void shield(Matrix4f world,float f,float energy){
        float r=1.71f+.035f*sn(.27f*f)+.28f*ramp(f,2217,2282);
        float y=1.26f;
        var m=new Matrix4f(world).translate(0,y,0);
        float camDistance=m.getTranslation(new Vector3f()).length();
        var b=start(2,f,energy,camDistance<r?1:0);
        for(float[] n:SPHERE){
            float x=n[0],v=n[1],z=n[2];
            b.addVertex(m,x*r,v*r,z*r).setUv(0,0)
                    .setColor(.5f*x+.5f,.5f*v+.5f,.5f*z+.5f,1f);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
    }
    private static void slice(Matrix4f world,float f){
        float t=Math.clamp(f,950f,984f);
        float ax=t<957?.53f:t<970?.48f:t<977?.495f:.47f;
        float ay=t<957?.573f:t<970?.596f:t<977?.55f:.493f;
        float h=1.95f/(.683f-.105f*ramp(t,950,965)-.07f*ramp(t,973,984));
        float w=h*896/720;
        var at=billboard(world,0,.975f,0);
        // Move the brush to the near side of the sword hand along the actual view ray.
        // Preserve the centre of the projected figure near the edge of a wide FOV.
        float pull=min(.56f,max(0,-at.m32()-.6f));
        if(at.m32()>=-.25f)return;
        float frac=1+pull/at.m32();
        at.translation(at.m30()*frac,at.m31()*frac,at.m32()+pull).scale(frac);
        at.translate((.5f-ax)*w,(ay-.5f)*h,0);
        plane(start(0,t,pulse(f,946,950,984,991),stroke(t)),at,w*.5f,h*.5f);
    }
    private record Strike(Matrix4f base,float yaw,float f,boolean near,float distance,float age){}
    // The cloud can still be observed when the caster has left entity tracking.
    private static final java.util.ArrayList<Strike> sky=new java.util.ArrayList<>(4);
    static void clear(){sky.clear();}
    static void impact(Matrix4f m,Vec3 delta,float f,boolean close,float age){
        float yaw=(float)atan2(-delta.x,-delta.z);
        float range=(float)delta.horizontalDistance();
        sky.add(new Strike(new Matrix4f(m),yaw,f,close,range,age));
        float t=ramp(f,1510,1520);
        if(f<1526){
            float flash=pulse(f,1510,1512,1520,1526);
            spark(m,0,HEIGHT*(1-t),0,0xffac19,1.62f+2.0f*(1-t),flash);
        }
        if(!close)return;
        float wave=ramp(f,1527,1754),energy=pulse(f,1520,1534,1570,1764);
        if(energy>.01f){
            var horizontal=new Matrix4f(m).translate(0,.085f,0).rotateX(1.57079633f);
            for(int i=0;i<3;i++){
                float r=.85f+5.33f*(float)sqrt(wave)+.17f*i;
                loop(horizontal,r,r,i*PI2/3+wave*4,3.93f,energy*1.36f,.28f,0xff982d);
            }
            for(int i=0;i<11;i++){
                float a=2.39996f*i+5*wave;
                float r=1.05f+wave*3.79f;
                float h=wave*(i%2==0?3.31f:1.07f);
                var smoke=billboard(m,cs(a)*r,h,sn(a)*r);
                FX.setView(smoke);
                FX.veil(3,1.2f+.19f*sn(i),.67f+.39f*wave,0xff6f1a,energy*.64f);
            }
        }
    }
    private static final int[][] SIDES={{0,1,3,2},{4,6,7,5},{0,4,5,1},{2,3,7,6},{0,2,6,4},{1,5,7,3}};
    private static final int[] SHADE={235,143,114,255,148,197};
    // Local fragments are transient scenery. No falling-block entities are
    // spawned; an impact never breaks the terrain or generates item drops.
    private static void fragments(Strike s){
        if(!s.near || s.age<120 || s.age>150 || s.distance>55)return;
        var b=start(5,s.f,1,0);
        for(int i=0;i<10;i++){
            float t=(s.age-120-(i*7%6))/(17+i%4*2.5f);
            if(t<=0 || t>=1)continue;
            float a=2.4f*i+t*(2.64f+sn(i)*1.6f);
            float r=1.34f+.34f*(i%4)+2.66f*t-.75f*sn(PI*t);
            float y=.13f+(i%3==0?4.15f:1.42f+.43f*(i%4))*4*t*(1-t);
            float size=(.091f+.022f*(i%4))*pulse(t,0,.093f,.74f,1);
            boolean wood=i%3==0;
            var m=new Matrix4f(s.base).translate(cs(a)*r,y,sn(a)*r)
                    .rotateY(a+8*t).rotateZ(i+7*t).rotateX(i*.8f+t*5.7f)
                    .scale(size,size*(wood?2.3f:1.04f),size*.85f);
            if(m.m32()>-.59f)continue;
            for(int face=0;face<6;face++){
                int[] side=SIDES[face];
                int tone=wood?(face==2 || face==3?0xf0a34e:0x893816):0x574051;
                int shade=SHADE[face];
                for(int corner=0;corner<4;corner++){
                    int n=side[corner];
                    b.addVertex(m,(n&1)*2-1,(n&2)-1,((n&4)>>1)-1)
                            .setUv(corner==1||corner==2?1:0,corner<2?0:1)
                            .setColor((tone>>16)*shade/255,((tone>>8)&255)*shade/255,(tone&255)*shade/255,255);
                }
            }
        }
        var mesh=b.build();
        if(mesh==null)return;
        RenderSystem.depthMask(true);
        try{BufferUploader.drawWithShader(mesh);}finally{RenderSystem.depthMask(false);}
    }
    private static void shaft(Strike s){
        float f=s.f,energy=pulse(f,1510,1513,2285,2378);
        if(energy<.005f)return;
        float first=ramp(f,1510,1520);
        float end=HEIGHT*(1-first);
        float hit=pulse(f,1518,1527,1585,1816);
        var m=new Matrix4f(s.base).rotateY(s.yaw);
        // The vertical plane remains upright no matter where the viewer stands.
        // Use an equal width on both ends. A trapezoidal UV quad makes a
        // diagonal crease and displaces the centreline on the two triangles.
        float half=7.82f+.97f*hit;
        float power=energy*(.13f+.87f*ramp(s.distance,.26f,2.5f));
        var b=start(3,f,power,first);
        b.addVertex(m,-half,end,0).setUv(0,first).setColor(-1);
        b.addVertex(m,half,end,0).setUv(1,first).setColor(-1);
        b.addVertex(m,half,HEIGHT,0).setUv(1,0).setColor(-1);
        b.addVertex(m,-half,HEIGHT,0).setUv(0,0).setColor(-1);
        BufferUploader.drawWithShader(b.buildOrThrow());
        if(s.near && hit>.01f){
            var pad=new Matrix4f(s.base).translate(0,.069f,0).rotateX(1.57079633f);
            float radius=1.17f+1.23f*hit+3.67f*ramp(f,1527,1750);
            plane(start(4,f,hit,0),pad,radius,radius);
        }
    }
    static void draw(Map<Mob,Cue> queue,Vec3 eye,Matrix4f camera,float partial){
        if(queue.isEmpty() && sky.isEmpty())return;
        var previous=RenderSystem.getShader();
        int tex0=RenderSystem.getShaderTexture(0),tex1=RenderSystem.getShaderTexture(1);
        try{
            RenderSystem.enableDepthTest();RenderSystem.depthMask(false);
            RenderSystem.disableCull();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(()->light);
            RenderSystem.setShaderTexture(0,BRUSH);RenderSystem.setShaderTexture(1,AIR);
            light.safeGetUniform("View").set(camera);
            for(var strike:sky)fragments(strike);
            for(var strike:sky)shaft(strike);
            for(var entry:queue.entrySet()){
                var c=entry.getValue();var actor=entry.getKey();
                if(c.theatre() || !actor.isAlive() || actor.level()!=Minecraft.getInstance().level)continue;
                float f=c.f();
                Vec3 pos=actor.getPosition(partial).subtract(eye);
                var m=new Matrix4f(camera).translate((float)pos.x,(float)pos.y,(float)pos.z);
                if(c.role()==CAT){
                    if(f>946 && f<991)slice(m,f);
                    float four=doubles(f);
                    if(four>.01f){
                        var wheel=orbitPlane(m,actor,partial);
                        float rad=distance(f)*1.79f;
                        plane(start(1,f,four,orbit(f)),wheel,rad,rad);
                    }
                }else if(c.role()==TIGER){
                    float alpha=pulse(f,1894,1904,2245,2282);
                    if(alpha>.01f)shield(m,f,alpha);
                }
            }
        }catch(RuntimeException ex){
            failed=true;
            LogUtils.getLogger().warn("Disabling the forest duel material until reload",ex);
        }finally{
            RenderSystem.setShaderTexture(0,tex0);RenderSystem.setShaderTexture(1,tex1);
            RenderSystem.setShader(()->previous);RenderSystem.enableCull();RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();RenderSystem.depthMask(true);RenderSystem.enableDepthTest();
        }
    }
}
