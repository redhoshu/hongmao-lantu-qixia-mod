package com.guoman.dimension.volumes.qixia.epic;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** White Cat reel and reusable world-space cues, both expressed in original 30 Hz frames.
 * Inclusive cut boundaries, half-open effects. Held exposures never stop the soundtrack. */
public final class WhiteScore {
    private WhiteScore(){}
    private record Cue(String shape,String caption,int on,int rise,int fall,int off,int color,float power){}
    private record Cut(String key,String title,int first,int last,Cue[] layers){}
    public record Chapter(String key,String title,int first,int last,List<ArtScore.Layer> layers,
                          List<String> names,List<String> labels){
        public int duration(){return last+1-first;}
        public boolean contains(float f){return f>=first && f<last+1;}
        public ArtScore.Layer cue(String name){
            if(name==null)return null;
            int i=names.indexOf(name);
            return i<0?null:layers.get(i);
        }
        public String cueName(ArtScore.Layer p){return names.get(layers.indexOf(p));}
        public String label(ArtScore.Layer p){return labels.get(layers.indexOf(p));}
        public float at(float progress){return first+(last-first)*Math.clamp(progress,0,1);}
    }
    // Distinct owners share a cut, e.g. White Cat dives while Heart Tiger closes the shield.
    public static boolean defender(ArtScore.Layer cue){
        return switch(cue.shape()){
            case "violet_core","mist_dome" -> true;
            case "drag_rings","gravel","gust_streak" -> cue.on()>=984&&cue.on()<1262;
            default -> false;
        };
    }
    private static final Map<String,Chapter> byKey=new LinkedHashMap<>();
    private static final Chapter[] byFrame=new Chapter[WhiteTiming.COUNT];
    private static final List<Chapter> chapters;
    static {
        try(var file=Objects.requireNonNull(WhiteScore.class.getResourceAsStream("/guoman/white_arts.json"));
            var utf=new InputStreamReader(file,StandardCharsets.UTF_8)){
            int next=0;
            for(var cut:new Gson().fromJson(utf,Cut[].class)){
                if(cut.first!=next || cut.last<=cut.first || cut.last>=byFrame.length || byKey.containsKey(cut.key)
                        || !cut.key.matches("fire_[a-z]+") || cut.layers.length==0)
                    throw new IllegalArgumentException("White Cat cut: "+cut.key);
                List<ArtScore.Layer> layers=new ArrayList<>();
                List<String> names=new ArrayList<>(),labels=new ArrayList<>();
                Map<String,Integer> counts=new HashMap<>();
                for(var a:cut.layers){
                    if(a.on<cut.first || a.on>=a.rise || a.rise>a.fall || a.fall>=a.off || a.off>cut.last+1
                            || a.caption.isBlank()||a.color<0||a.color>0xffffff||!(a.power>0&&a.power<=2))
                        throw new IllegalArgumentException("White Cat cue: "+cut.key+"/"+a.shape);
                    int no=counts.merge(a.shape,1,Integer::sum);
                    names.add(a.shape+(no>1?"."+no:""));labels.add(a.caption);
                    layers.add(new ArtScore.Layer(a.shape,a.on,a.rise,a.fall,a.off,a.color,a.power));
                }
                var ch=new Chapter(cut.key,cut.title,cut.first,cut.last,List.copyOf(layers),List.copyOf(names),List.copyOf(labels));
                byKey.put(ch.key(),ch);
                next=ch.last()+1;Arrays.fill(byFrame,ch.first(),next,ch);
            }
            if(next!=byFrame.length)throw new IllegalArgumentException("Missing last White Cat cut");
        }catch(IOException e){throw new UncheckedIOException(e);}
        chapters=List.copyOf(byKey.values());
    }
    public static List<Chapter> all(){return chapters;}
    public static Chapter get(String key){return byKey.get(key);}
    public static Chapter chapter(int number){return number<1||number>chapters.size()?null:chapters.get(number-1);}
    public static Chapter at(float frame){return byFrame[WhiteTiming.index(frame)];}
}
