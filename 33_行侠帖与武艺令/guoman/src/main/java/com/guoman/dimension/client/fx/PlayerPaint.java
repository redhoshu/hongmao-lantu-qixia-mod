package com.guoman.dimension.client.fx;

import com.guoman.dimension.client.rig.*;
import com.guoman.dimension.volumes.qixia.fx.StrokePayload;
import com.guoman.dimension.client.fx.PlayerFolio.Cue;
import com.guoman.dimension.client.fx.PlayerFolio.Style;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import java.util.*;

/** Separate clocks for windup and release. Do not infer a hit from elapsed time. */
public final class PlayerPaint {
    private PlayerPaint(){}
    private record Mark(Player owner, Style style, Cue custom, long begin, int duration, float power,
                        Vec3 endpoint, boolean hit, boolean wind, boolean preview, boolean primed, int tint){}
    private record Frame(Mark mark,PlayerSockets sockets,float progress,float gain){}
    private static final Map<Integer,Mark> live=new LinkedHashMap<>();
    private static final List<Frame> frames=new ArrayList<>();
    private static ClientLevel level;
    private static Cue palette;
    private static int dye=-1;
    private static Mark audition;
    private static CameraType previous,borrowed;
    private static int detail=-1;
    public static int cap(){return detail;}
    public static int cap(int n){return detail=Math.clamp(n,-1,2);}
    public static Cue palette(){return palette;}
    public static int dye(){return dye;}
    public static boolean testing(){return audition!=null;}
    public static boolean active(Player p){return p!=null&&(live.containsKey(p.getId())||audition!=null&&audition.owner==p);}
    public static String move(Player p){
        var m=live.get(p.getId());return m!=null?m.style.id():"";
    }
    public static void stop(){
        audition=null;
        if(previous!=null){
            var options=Minecraft.getInstance().options;
            if(options.getCameraType()==borrowed)options.setCameraType(previous);
            previous=null;borrowed=null;
        }
    }
    public static void view(CameraType choice){
        var mc=Minecraft.getInstance();
        if(choice==null||audition==null||mc.getCameraEntity()!=mc.player||previous!=null)return;
        previous=mc.options.getCameraType();borrowed=choice;
        mc.options.setCameraType(choice);
    }
    static void clear(){FootRibbon.clear();live.clear();frames.clear();level=null;palette=null;stop();dye=-1;}
    private static boolean valid(){
        var mc=Minecraft.getInstance();
        if(level!=mc.level){clear();level=mc.level;}
        if(level==null||mc.player==null)return false;
        if(!mc.player.isCreative()||mc.player.isSpectator()){
            palette=null;stop();dye=-1;
        }
        return true;
    }
    /** Non-authoritative local additive layer. It never changes another player's cue. */
    public static boolean apply(Cue chosen,int rgb){
        if(!valid()||!Minecraft.getInstance().player.isCreative())return false;
        palette=chosen;dye=rgb<0?-1:rgb&0xffffff;return true;
    }
    public static boolean preview(Style style,Cue solo,int rgb){
        var mc=Minecraft.getInstance();
        if(!valid()||!mc.player.isCreative()||!mc.player.isAlive()||
            (style==null)==(solo==null)||style!=null&&(!style.active()||style.ritual()))return false;
        stop();
        int duration=style!=null?59:solo.whole()?93:47;
        audition=new Mark(mc.player,style,style!=null?palette:solo,level.getGameTime(),duration,1,
            mc.player.pick(7,1,false).getLocation(),false,false,true,true,style!=null?dye:rgb<0?-1:rgb&0xffffff);
        return true;
    }
    static void cancel(int id){live.remove(id);}
    static boolean receive(Player p,StrokePayload msg){
        if(!valid()||p.level()!=level||!p.isAlive()||p.isSpectator())return false;
        var style=PlayerFolio.style(msg.art());
        if(style==null||!style.active()||style.ritual()||msg.ticks()<0||!Double.isFinite(msg.end().lengthSqr()))return false;
        var mc=Minecraft.getInstance();
        if(p!=mc.player&&p.distanceToSqr(mc.player)>48*48)return false;
        if(!live.containsKey(p.getId())&&live.size()>=24&&p!=mc.player)return false;
        if(p==mc.player)stop();
        boolean wind=msg.ticks()>0;
        int length=wind?Math.min(600,msg.ticks()):style.follow().whole()?27:18;
        var plan=com.guoman.dimension.volumes.qixia.combat.BladePath.of(msg.art());
        if(!wind&&plan!=null)length=Math.max(length,plan.tail()+8);
        var end=msg.end();var rel=end.subtract(p.position());
        if(rel.lengthSqr()>48*48)end=p.position().add(rel.normalize().scale(48));
        var custom=p==mc.player&&p.isCreative()?palette:null;
        var last=live.get(p.getId());
        boolean primed=last!=null&&last.wind&&last.owner==p&&last.style==style;
        live.put(p.getId(),new Mark(p,style,custom,level.getGameTime(),length,
            Math.clamp(Math.abs(msg.power()),.15f,1.5f),end,!wind&&Float.compare(msg.power(),0f)>=0,
            wind,false,primed,custom==null?-1:dye));
        return true;
    }
    /** Shared by the item pass and the world-space sockets. Never collect sockets here. */
    public static EpicHand.Hand hand(Player p,float partial,int side,boolean rod,
                                    org.joml.Vector3f grip,org.joml.Vector3f axis){
        if(level==null||p.level()!=level)return null;
        var m=audition!=null?audition:live.get(p.getId());
        if(m==null||m.owner!=p||m.style==null||expired(m,level.getGameTime()))return null;
        float u=Math.clamp((level.getGameTime()-m.begin+partial)/m.duration,0,1);
        boolean wind=m.wind;
        if(m.preview){
            wind=u<.36f;u=wind?u/.36f:(u-.36f)/.64f;
        }
        var active=m.preview?null:com.guoman.dimension.client.ClientRise.active(p);
        if(active!=null&&!active.plan().art().equals(m.style.id()))active=null;
        return CastHand.pose(m.style,wind,m.primed,u,grip,axis,side,rod,active,m.duration,
                !m.preview&&!wind&&m.primed);
    }
    static void tick(){
        if(!valid())return;
        long t=level.getGameTime();
        live.values().removeIf(m->expired(m,t));
        if(audition!=null&&expired(audition,t))stop();
    }
    private static boolean expired(Mark m,long t){
        return !m.owner.isAlive()||m.owner.isRemoved()||m.owner.isSpectator()||m.owner.level()!=level||
            t<m.begin||t-m.begin>=m.duration+(m.wind?6:0);
    }
    static void sample(float partial){
        frames.clear();
        if(!valid()||live.isEmpty()&&audition==null||UnionStage.current()!=null||SevenStage.active()||FireTheatre.active())return;
        var mc=Minecraft.getInstance();long t=level.getGameTime();
        var own=audition!=null?audition:live.get(mc.player.getId());
        if(own!=null&&!expired(own,t))sample(own,t,partial);
        int limit=3+BladeLight.quality()*3;
        for(var m:live.values()){
            if(frames.size()>=limit)break;
            if(m.owner==mc.player||m.owner.isInvisibleTo(mc.player)||m.owner.distanceToSqr(mc.player)>48*48||expired(m,t))continue;
            sample(m,t,partial);
        }
    }
    private static void sample(Mark m,long t,float partial){
        var p=m.owner;
        if(!m.preview&&m.style!=null&&Pyre.ID.equals(m.style.id()))return;
        float u=Math.clamp((t-m.begin+partial)/m.duration,0,1);
        boolean close=PlayerSockets.first(p);
        float gain=(.74f+.26f*m.power)*(close?.54f:.95f);
        if(m.preview&&m.style!=null){
            // The isolated preview has its own clock and never invokes InkTrail or sends a combat packet.
            boolean phase=u<.36f;
            u=phase?u/.36f:(u-.36f)/.64f;
            m=new Mark(p,m.style,m.custom,m.begin,m.duration,1,m.endpoint,false,phase,true,true,m.tint);
        }
        boolean moving=!m.preview&&com.guoman.dimension.client.ClientRise.active(p)!=null;
        if(moving&&m.wind)gain*=.64f;
        if(m.style==null){
            m.custom.offer(p,u,m.tint,gain);
        }else{
            var style=m.style;var entry=style.follow();
            boolean main=entry.whole();
            if(m.wind){
                // Save the large elemental motif for contact so players can read the footwork.
                if(moving)gain*=.42f+.58f*Mth.clamp((u-.78f)*6,0,1);
                float brightness=close&&("wildfire".equals(style.start().part())||"orb".equals(style.start().part()))?.49f:1;
                style.start().offer(p,Math.min(.84f,u*.88f),style.ink(),gain*brightness*(main?.65f:.96f));
                if(main)entry.offer(p,u*entry.pivot(),-1,gain*.86f);
            }else{
                float start=main?entry.pivot():0;
                entry.offer(p,Mth.lerp(u,start,1),main?-1:style.ink(),gain);
                if(m.custom!=null&&p.isCreative()&&m.custom!=entry)m.custom.offer(p,u,m.tint,.81f*gain);
            }
        }
        var sockets=PlayerSockets.get(p,partial);
        MartialLibrary.bind(p,sockets);
        if(m.style!=null)frames.add(new Frame(m,sockets,u,gain));
    }
    static boolean ready(){return !frames.isEmpty();}
    static void render(Vec3 eye,Matrix4f camera,float partial){
        for(var frame:frames){
            var m=frame.mark;
            var base=m.owner.getPosition(partial);
            var local=base.subtract(eye);
            var matrix=new Matrix4f(camera).translate((float)local.x,(float)local.y,(float)local.z);
            var quality=local.lengthSqr()>24*24?0:frames.size()>4?Math.min(1,BladeLight.quality()):BladeLight.quality();
            var brush=new PlayerBrush(matrix,quality,frame.sockets,m.owner,partial,m.endpoint.subtract(base),frame.progress,
                frame.gain,m.style.ink());
            if(m.wind)brush.prepare(m.style.form());else brush.release(m.style.form(),m.hit);
            if(!m.preview)FootRibbon.track(m.owner,frame.sockets,base,m.style.ink(),matrix,quality,partial);
        }
    }
}
