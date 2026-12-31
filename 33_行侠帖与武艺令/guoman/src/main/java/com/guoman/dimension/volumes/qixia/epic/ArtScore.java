package com.guoman.dimension.volumes.qixia.epic;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Common immutable score. The server needs only the movement envelope and the contact clock.
 * A client can evaluate the same track at a film frame or at a fractional game tick.
 * All frame numbers are zero-based; no recording or reference pictures are needed at runtime. */
public final class ArtScore {
    private ArtScore(){}
    public record Layer(String shape,int on,int rise,int fall,int off,int color,float power){
        public float strength(float f){return power*ramp(f,on,rise)*(1-ramp(f,fall,off));}
        public float progress(float f){return Math.clamp((f-on)/(off-on),0,1);}
    }
    public record Pose(int f,String a,String b,int[] root,String mood){}
    public record Track(String key,String owner,String title,String clip,int load,int active,int tail,
                        float peak,int[][] clock,int[] palette,Layer[] layers,Pose[] poses){
        /** A shape can recur in one recipe. Keep its first key short, then append .2, .3 ... */
        public String cueName(Layer part){
            int n=0;
            for(Layer l:layers){
                if(!l.shape.equals(part.shape))continue;
                n++;
                if(l==part)return n==1?l.shape:l.shape+"."+n;
            }
            throw new IllegalArgumentException("Layer not part of "+key);
        }
        public Layer cue(String name){
            if(name==null)return null;
            for(Layer l:layers)if(l.shape.equals(name))return l;
            if(name.indexOf('.')>0)for(Layer l:layers)if(cueName(l).equals(name))return l;
            return null;
        }
        public int first(){return poses[0].f;}
        public int last(){return poses[poses.length-1].f;}
        public boolean contains(float f){return f>=first()&&f<last()+1;}
        public int ticks(){return load+active+tail;}
        public float frame(float tick){
            for(int i=1;i<clock.length;i++){
                int[] a=clock[i-1],b=clock[i];
                if(tick<=b[0])return a[1]+(b[1]-a[1])*Math.clamp((tick-a[0])/(b[0]-a[0]),0f,1f);
            }
            return last();
        }
        public Sample sample(float f){
            int l=0,h=poses.length-1;
            while(l+1<h){int i=(l+h)>>>1;if(poses[i].f<=f)l=i;else h=i;}
            float t=Math.clamp((cel(f)-poses[l].f)/(poses[h].f-poses[l].f),0,1);
            // Only soften the corners. A full ease per key stalls a continuous pirouette.
            return new Sample(this,f,poses[l],poses[h],t*(.78f+.22f*t*(3-2*t)));
        }
        public double liveHeight(float tick){
            if(clip.isEmpty()||tick>=load)return 0;
            float f=frame(tick),lift=sample(f).height();
            // Off-camera cuts cannot teleport an actor. Take off and land inside the attack.
            float start=ramp(tick,0,Math.min(6,load*.26f));
            float brake=switch(key){case "thunder"->3.6f;case "ice"->5;default->7.4f;};
            float end=1-ramp(tick,load-brake,load);
            return start*end*lift;
        }
    }
    public record Sample(Track track,float f,Pose a,Pose b,float weight){
        public float component(int i){return a.root[i]+(b.root[i]-a.root[i])*weight;}
        public float hand(boolean lead,int i){
            int x=ARMS.get(lead?a.a:a.b)[i],y=ARMS.get(lead?b.a:b.b)[i];
            return x+(y-x)*weight;
        }
        public float joined(){
            return (a.a.equals(a.b)?1-weight:0)+(b.a.equals(b.b)?weight:0);
        }
        public float height(){return component(6)*.01f;}
        public String expression(){return weight<.98f?a.mood:b.mood;}
    }
    public static float ramp(float f,float a,float b){
        float v=Math.clamp((f-a)/(b-a),0,1);return v*v*(3-2*v);
    }
    private static final float[] CELS,GAIN;
    private static float linear(float[] a,float f){
        int i=(int)Math.clamp(f,0,a.length-1);
        return i==a.length-1||f<=0?a[i]:a[i]+(a[i+1]-a[i])*(f-i);
    }
    public static float cel(float f){return linear(CELS,f);}
    public static float gain(float f){return linear(GAIN,f);}
    private record Source(int fps,int count,float[] cels,float[] gain,Map<String,int[]> arms,Track[] tracks){}
    private static final Map<String,int[]> ARMS;
    private static final Map<String,Track> BY_KEY,BY_MOVE;
    private static final Map<String,Integer> REPERTOIRE;
    public static int repertoire(String school){return REPERTOIRE.getOrDefault(school,0);}
    public static final int FPS,COUNT;
    static {
        try(var in=Objects.requireNonNull(ArtScore.class.getResourceAsStream("/guoman/seven_arts.json"));
            var r=new InputStreamReader(in,StandardCharsets.UTF_8)){
            Source src=new Gson().fromJson(r,Source.class);
            ARMS=Map.copyOf(src.arms);FPS=src.fps;COUNT=src.count;
            CELS=src.cels;GAIN=src.gain;
            if(CELS.length!=COUNT || GAIN.length!=COUNT || CELS[0]!=0||CELS[COUNT-1]!=COUNT-1)
                throw new IllegalStateException("Invalid exposure length");
            for(int i=0;i<COUNT;i++)if(!(GAIN[i]>.5f&&GAIN[i]<1.5f)||!(CELS[i]>=0)
                    ||i>0&&CELS[i]<CELS[i-1])throw new IllegalStateException("Bad exposure at "+i);
            var keys=new LinkedHashMap<String,Track>();var moves=new HashMap<String,Track>();
            BitSet frames=new BitSet(COUNT);
            for(Track t:src.tracks){
                if(keys.putIfAbsent(t.key,t)!=null||!t.clip.isEmpty()&&moves.putIfAbsent(t.clip,t)!=null)
                    throw new IllegalStateException("Duplicate art "+t.key);
                int f=-1;for(Pose p:t.poses){
                    if(p.f<=f||cel(p.f)!=p.f||p.root.length!=7||!ARMS.containsKey(p.a)||!ARMS.containsKey(p.b)||
                       ARMS.get(p.a).length!=6||ARMS.get(p.b).length!=6)
                        throw new IllegalStateException("Invalid pose "+t.key+" "+p.f);
                    f=p.f;
                }
                for(Layer l:t.layers)if(l.on>=l.rise||l.rise>l.fall||l.fall>=l.off)
                    throw new IllegalStateException("Invalid layer "+t.key+" "+l.shape);
                frames.set(t.first(),t.last()+1);
            }
            if(FPS!=30||frames.cardinality()!=COUNT||frames.length()!=COUNT)
                throw new IllegalStateException("Missing frame in seven arts");
            BY_KEY=Collections.unmodifiableMap(keys);BY_MOVE=Map.copyOf(moves);
            var repertoire=new HashMap<String,Integer>();
            for(var t:moves.values())repertoire.merge(t.owner,1,Integer::sum);
            REPERTOIRE=Map.copyOf(repertoire);
        }catch(IOException ex){throw new ExceptionInInitializerError(ex);}
    }
    public static Track get(String id){return BY_KEY.get(id);}
    public static Collection<Track> all(){return BY_KEY.values();}
    public static Track move(String name){return BY_MOVE.get(name);}
    public static Track match(SwordSchools.Strike s){
        if(s==null)return null;
        Track t=move(s.motion());
        return t!=null&&t.owner.equals(s.school())?t:null;
    }
    public static Track primary(float f){
        if(f>=711&&f<786)return get("ice_stream");
        if(f>=1125&&f<1131)return get("piper");
        for(Track t:BY_KEY.values())if(t.contains(f))return t;
        return null;
    }
}
