package com.guoman.dimension.client.anim;

import com.google.gson.Gson;
import com.guoman.dimension.volumes.qixia.fx.InkPath;
import java.io.IOException;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;



/**
 * One set of angles for socket rigs, the two player skins and the first person wrist.
 * In the source rig +X is the sword side, -Z is forward and the mesh starts at the grip.
 * All times are normalized. A network charge stops on HOLD, including during latency.
 */
public final class UltimateKata {
    static float smooth(float p,float a,float b){
        float t=Math.clamp((p-a)/(b-a),0f,1f);
        return t*t*(3-2*t);
    }
    /** 释放前的最高点。最后约四分之一蓄力时间保持这个剪影，给镜头一个可读的锁定帧。 */
    public static final float HOLD=.68f;
    private static final float RAD=(float)(Math.PI/180);
    private UltimateKata(){}

    public record Axis(float x,float y,float z) {
        Axis mix(Axis v,float u){return new Axis(x+(v.x-x)*u,y+(v.y-y)*u,z+(v.z-z)*u);}
    }
    private static final Axis ZERO=new Axis(0,0,0);
    public record Frame(Axis body, Axis sword, float elbow, Axis palm, float freeElbow,
                        float knee,float rear,float width,Axis edge,float spin,float lift,float step) {
        Frame mix(Frame b,float u){
            return new Frame(body.mix(b.body,u),sword.mix(b.sword,u),elbow+(b.elbow-elbow)*u,
                palm.mix(b.palm,u),freeElbow+(b.freeElbow-freeElbow)*u,
                knee+(b.knee-knee)*u,rear+(b.rear-rear)*u,width+(b.width-width)*u,
                edge.mix(b.edge,u),spin+(b.spin-spin)*u,lift+(b.lift-lift)*u,step+(b.step-step)*u);
        }
        public Quaternionf blade(float sign){
            return new Quaternionf().rotationY((edge.y-spin)*sign*RAD).rotateX(edge.x*RAD)
                    .rotateZ(edge.z*sign*RAD).rotateY(42*sign*RAD);
        }
    }
    private record Channel(float[][] rotation){}
    private record Clip(Map<String,Channel> bones){}
    private record Source(Map<String,Clip> animations){}
    private static Source source;
    private static Object resourceManager;
    private static Clip clip(String action){
        var manager=Minecraft.getInstance().getResourceManager();
        if(manager!=resourceManager){
            resourceManager=manager;
            var id=ResourceLocation.fromNamespaceAndPath("guoman","triggered/rig/hongmao.rig.json");
            try(var stream=manager.openAsReader(id)){
                source=new Gson().fromJson(stream,Source.class);
            }catch(IOException|RuntimeException ex){
                source=new Source(Map.of());
                com.guoman.dimension.GuomanMod.LOGGER.warn("Could not load sword school animation keys",ex);
            }
        }
        return source.animations.get(action);
    }
    // Nonuniform Hermite interpolation, as in triggered_performance/RigRenderer.
    private static float value(float[][] a,int n,float t,int j){
        if(n==0)return a[0][j];
        if(n>=a.length)return a[a.length-1][j];
        float[] prev=a[n-1],next=a[n];
        float span=Math.max(.00001f,next[0]-prev[0]),u=(t-prev[0])/span;
        float[] before=a[Math.max(0,n-2)],after=a[Math.min(a.length-1,n+1)];
        float d0=(next[j]-before[j])*span/Math.max(.00001f,next[0]-before[0]);
        float d1=(after[j]-prev[j])*span/Math.max(.00001f,after[0]-prev[0]);
        return prev[j]+u*(d0+u*(3*(next[j]-prev[j])-2*d0-d1+u*(2*(prev[j]-next[j])+d0+d1)));
    }
    private static Axis key(Clip clip,String name,float t){
        var c=clip.bones.get(name);
        if(c==null||c.rotation==null||c.rotation.length==0)return ZERO;
        var rows=c.rotation;
        int i=0;
        while(i<rows.length&&rows[i][0]<t)i++;
        return new Axis(value(rows,i,t,1),value(rows,i,t,2),value(rows,i,t,3));
    }
    public static String school(InkPath path){
        return switch(path){
            case FIRE -> "school_sun"; case ICE -> "school_frost"; case PURPLE -> "school_violet";
            case RAIN -> "school_rain"; case THUNDER -> "school_thunder"; case FLASH -> "school_flash";
            case WIND -> "school_gale"; case SHADOW -> "school_art"; case CHORUS -> "school_union";
        };
    }

    /**
     * 把网络上的蓄力时长映射成视频式的前摇曲线。前 76% 做预备和聚气，
     * 后 24% 固定在最高点，松手包到达后才进入释放曲线。
     */
    public static float chargePhase(InkPath path,float progress){
        float t=Math.clamp(progress,0f,1f);
        float lock=.76f;
        float shape=smooth(t,0f,lock);
        float bias=switch(path){
            case FIRE -> .01f;
            case ICE -> .04f;
            case PURPLE -> .02f;
            case THUNDER -> -.01f;
            case FLASH -> .05f;
            case RAIN -> .03f;
            case WIND -> .00f;
            case SHADOW -> .02f;
            case CHORUS -> .01f;
        };
        return Math.clamp((HOLD+bias)*shape,HOLD*0.05f,HOLD);
    }
    private static float contact(InkPath path){
        return switch(path){
            case FIRE,FLASH -> .33f; case ICE -> .37f; case PURPLE -> .40f;
            case RAIN -> .41f; case THUNDER -> .48f; case WIND,CHORUS -> .38f; case SHADOW -> .35f;
        };
    }
    public static Frame fromClip(String name,float t){
        var c=clip(name);
        if(c==null)return GUARD;
        return new Frame(key(c,"torso",t),key(c,"arm_r",t),key(c,"forearm_r",t).x,
            key(c,"arm_l",t),key(c,"forearm_l",t).x,key(c,"leg_r",t).x,key(c,"leg_l",t).x,7,
            key(c,"edge",t),key(c,"root",t).y,0,0);
    }
    // Compression of the low draw at 1 s, horizontal circle at 2 s, rising palm at 7 s,
    // open-sleeve balance at 16 s and violet overhead turn at 24–27 s of the reference.
    // Angles are degrees. Lift and step are fractions of the actor's real standing height.
    private static final Frame GUARD=new Frame(ZERO,new Axis(9,0,-1),5,new Axis(12,0,-1),19,
            3,-4,6,new Axis(-47,-16,-12),0,0,0);
    private static final Frame COIL=new Frame(new Axis(-25,-44,11),new Axis(-35,9,32),64,
            new Axis(64,14,-26),32,67,36,27,new Axis(-99,-109,-15),0,0,-.05f);
    private static final Frame SEAL=new Frame(new Axis(-9,-12,-8),new Axis(36,30,14),77,
            new Axis(57,-24,-10),58,41,29,18,new Axis(-5,-15,8),0,0,-.017f);
    private static final Frame OPEN=new Frame(new Axis(12,-23,-12),new Axis(61,-56,48),17,
            new Axis(55,63,-53),22,91,-25,17,new Axis(-69,-93,-15),0,0,0);
    private static final Frame CROWN=new Frame(new Axis(15,-26,-11),new Axis(146,-6,23),26,
            new Axis(95,15,-26),14,83,-20,16,new Axis(11,-11,-7),0,0,0);
    private static final Frame POINT=new Frame(new Axis(-11,-43,-8),new Axis(57,-34,25),73,
            new Axis(92,-9,-9),5,65,-15,19,new Axis(-33,-35,12),0,0,0);
    private static final Frame FOLD=new Frame(new Axis(12,-8,-6),new Axis(137,18,5),24,
            new Axis(135,-20,-6),27,69,-17,16,new Axis(-9,0,0),0,0,0);
    private static final Frame SWEEP=new Frame(new Axis(-19,-51,-23),new Axis(36,-55,33),21,
            new Axis(89,3,-38),9,77,-20,21,new Axis(-88,-103,-5),0,0,0);

    public static Frame sample(InkPath path,float p,boolean ultimate){
        float hit=contact(path);
        if(!ultimate){
            // The legacy normal-motion clock meets its contact key at .49.
            return fromClip(school(path),p<.49f?p*hit/.49f:hit+(1-hit)*(p-.49f)/.51f);
        }
        Frame guard=switch(path){
            case THUNDER,FIRE -> CROWN;
            case PURPLE,CHORUS -> FOLD;
            case ICE,FLASH -> POINT;
            case WIND,SHADOW -> SWEEP;
            case RAIN -> OPEN;
        };
        Frame f;
        if(p<.095f)f=GUARD.mix(COIL,smooth(p,0,.095f));
        else if(p<.205f)f=COIL.mix(SEAL,smooth(p,.095f,.205f));
        else if(p<.31f)f=SEAL.mix(path==InkPath.THUNDER?CROWN:OPEN,smooth(p,.205f,.31f));
        else if(p<.455f)f=(path==InkPath.THUNDER?CROWN:OPEN).mix(path==InkPath.WIND?SWEEP:CROWN,smooth(p,.31f,.455f));
        else if(p<=HOLD)f=(path==InkPath.WIND?SWEEP:CROWN).mix(guard,smooth(p,.455f,.545f));
        else {
            var release=fromClip(school(path),hit+(1-hit)*Math.clamp((p-.634f)/.366f,0f,1f));
            // The gale's source root already turns. Its wrist angle is absolute in the clip.
            f=guard.mix(new Frame(release.body,release.sword,release.elbow,release.palm,release.freeElbow,
                    release.knee,release.rear,release.width,new Axis(release.edge.x,release.edge.y-release.spin,release.edge.z),
                    0,0,0),smooth(p,HOLD,.638f));
        }
        float rise=switch(path){
            case THUNDER -> .07f; case FIRE,CHORUS -> .29f; case PURPLE,WIND -> .25f;
            case FLASH -> .16f; case RAIN -> .23f; default -> .19f;
        };
        float jump=Math.clamp((p-.205f)/.48f,0f,1f);
        float yaw=switch(path){
            case FIRE,PURPLE,CHORUS -> 360*smooth(p,.222f,.52f);
            case WIND -> -360*smooth(p,.185f,.532f);
            case FLASH,ICE,SHADOW -> -53*smooth(p,.185f,.37f)*(1-smooth(p,.38f,.54f));
            case RAIN -> 43*smooth(p,.20f,.38f)*(1-smooth(p,.38f,.54f));
            case THUNDER -> 0;
        };
        float step=f.step+.095f*smooth(p,.59f,.655f)*(1-smooth(p,.71f,.962f));
        return new Frame(f.body,f.sword,f.elbow,f.palm,f.freeElbow,f.knee,f.rear,f.width,
            new Axis(f.edge.x,f.edge.y+yaw,f.edge.z),yaw,rise*4*jump*(1-jump),step);
    }
    public static float weight(float p){
        return smooth(p,0,.067f)*(1-smooth(p,.853f,1));
    }
}
