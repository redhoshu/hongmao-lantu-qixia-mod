package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.epic.ArtScore;
import com.guoman.dimension.volumes.qixia.epic.WhiteScore;
import net.minecraft.world.entity.player.Player;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** A visual binding never grants an ability. Only the authoritative cast packet selects a move. */
public final class PlayerFolio {
    private PlayerFolio(){}
    enum Form {
        PASSIVE, UNION, TRIPLE, FAN, PALM, HALO, FALL, DASH, LINE, FADE, SPIN, BURST, DUAL, ICE, RAIN,
        NEEDLE, LOCK, SEAL, LEFT, CLOUD, BEAM, HEAL, THUNDER, LIFT, TWIN, STAFF, GROUND, GUARD, MUSIC,
        PULL, CHAIN, SNAKE, AXE, THROW
    }
    public record Cue(String key,String part,String title,String name,boolean white){
        public boolean whole(){return part==null;}
        public String id(){return part==null?"+"+key:key+"."+part;}
        boolean offer(Player p,float u,int ink,float alpha){
            return whole()?MartialLibrary.attach(p,key,u,ink,alpha):MartialLibrary.layer(p,key,part,u,ink,alpha);
        }
        float pivot(){
            var t=ArtScore.get(key);
            return t==null?.31f:Math.clamp((t.frame(t.load())-t.first())/(t.last()-t.first()),.12f,.78f);
        }
    }
    public record Style(String id,String title,Cue start,Cue follow,Form form,int ink){
        public boolean active(){return form!=Form.PASSIVE;}
        public boolean ritual(){return form==Form.UNION;}
    }
    private static final Map<String,Cue> cues=new LinkedHashMap<>();
    private static final Map<String,Style> styles=new LinkedHashMap<>();
    private static final List<Style> ACTIVE;
    private static final List<Cue> COMPLETE;
    private static void add(Cue p){
        if(cues.putIfAbsent(p.id(),p)!=null)throw new IllegalArgumentException(p.id());
    }
    private static String label(String kind){
        return switch(kind){
            case "arc"->"回锋";case "orbit"->"运剑";case "aura"->"护体真气";case "edge"->"剑芒";
            case "ascend"->"凌空";case "sunrays"->"日华";case "dash"->"纵身";case "halo"->"光轮";
            case "impact"->"破阵";case "ripple"->"涟漪";case "icefan"->"冰棱";case "frost"->"凝霜";
            case "palms"->"双掌";case "helix"->"盘旋";case "swords"->"剑雨";case "pearl"->"聚珠";
            case "windrays"->"风刃";case "vortex"->"漩涡";case "icemist"->"寒雾";case "icewind"->"飞雪";
            case "logs"->"卷木";case "lotus"->"莲花";case "starfall"->"流星";case "violet"->"紫气";
            case "debris"->"飞石";case "wildfire"->"地火";case "firewheel"->"火轮";case "coil"->"龙游";
            case "lightning"->"电光";case "orb"->"雷珠";case "crossbolt"->"交雷";case "chains"->"连锁";
            case "arrows"->"飞矢";case "flute"->"笛音";case "dust"->"烟尘";default->kind;
        };
    }
    private static Cue cue(String s){
        return "-".equals(s)?null:Objects.requireNonNull(cues.get(s),"Missing cue "+s);
    }
    static {
        for(var t:ArtScore.all()){
            add(new Cue(t.key(),null,t.title(),"全段",false));
            for(var a:t.layers()){
                String shape=t.cueName(a);
                add(new Cue(t.key(),shape,t.title(),label(a.shape())+(shape.contains(".")?" · "+shape.substring(shape.indexOf('.')+1):""),false));
            }
        }
        for(var t:WhiteScore.all()){
            add(new Cue(t.key(),null,t.title(),"全段",true));
            for(var a:t.layers())add(new Cue(t.key(),t.cueName(a),t.title(),t.label(a),true));
        }
        try(var in=Objects.requireNonNull(PlayerFolio.class.getResourceAsStream("/guoman/player_arts.tsv"));
            var r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){
            for(String line;(line=r.readLine())!=null;){
                if(line.isBlank()||line.startsWith("#"))continue;
                String[] v=line.split("\t");
                if(v.length!=6||!v[5].matches("[0-9a-fA-F]{6}"))throw new IllegalStateException(line);
                Style style=new Style(v[0],v[1],cue(v[2]),cue(v[3]),Form.valueOf(v[4]),Integer.parseInt(v[5],16));
                if(styles.putIfAbsent(style.id(),style)!=null ||
                    (style.active()&&!style.ritual())!=(style.start()!=null&&style.follow()!=null))throw new IllegalArgumentException(line);
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        ACTIVE=styles.values().stream().filter(s->s.active()&&!s.ritual()).toList();
        COMPLETE=List.copyOf(cues.values());
    }
    public static List<Style> acts(){return ACTIVE;}
    public static List<Cue> cues(){return COMPLETE;}
    public static Style style(String id){return styles.get(id);}
    public static Cue find(String id){return cues.get(id);}
}
