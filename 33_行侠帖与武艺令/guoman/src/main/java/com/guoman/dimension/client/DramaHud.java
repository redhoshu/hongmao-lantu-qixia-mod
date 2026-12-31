package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import com.guoman.dimension.volumes.qixia.fx.Beat;
import net.minecraft.world.entity.Entity;
import java.util.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class DramaHud implements LayeredDraw.Layer {
    private record Cue(Beat b,int start) {int age(int t){return t-start;} boolean valid(int t){return age(t)>=0 && age(t)<b.ticks();}}
    public record Motion(int kind,int at,int duration,int step){}
    private static final Map<Entity,Motion> POSES=new WeakHashMap<>();
    private static final Map<Entity,Cue> WARN=new WeakHashMap<>();
    private static final ArrayDeque<Beat> QUEUE=new ArrayDeque<>();
    private static Cue scene,hit,finish;
    private static java.lang.ref.WeakReference<Entity> owner=new java.lang.ref.WeakReference<>(null);
    private static void reset(Entity e){
        com.guoman.dimension.client.fx.SkillScroll.clear();POSES.clear();WARN.clear();QUEUE.clear();scene=hit=finish=null;owner=new java.lang.ref.WeakReference<>(e);
    }
    public static Motion motion(Entity e){
        var m=POSES.get(e);
        if(m!=null && (e.tickCount-m.at<0 || e.tickCount-m.at>=m.duration)){POSES.remove(e);return null;}
        return m;
    }
    @SubscribeEvent public static void quit(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e){reset(null);}
    public static void accept(Beat b){
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level==null)return;
        if(owner.get()!=mc.player)reset(mc.player);
        Entity a=mc.level.getEntity(b.actor()),v=mc.level.getEntity(b.target());
        if(b.kind()==com.guoman.dimension.volumes.qixia.npc.CampLife.SIGNAL){com.guoman.dimension.client.rig.CampGesture.accept(a,b);return;}
        com.guoman.dimension.client.fx.SkillScroll.accept(a,b);
        int t=mc.player.tickCount;
        boolean own=mc.player.getId()==b.actor();
        Cue cue=new Cue(b,t);
        switch(b.kind()){
            case Beat.SCENE -> {
                if(scene==null || !scene.valid(t))scene=cue;
                else if(QUEUE.size()<3 && !QUEUE.contains(b) && !scene.b.equals(b))QUEUE.add(b);
            }
            case Beat.HIT,Beat.READY -> {if(own)hit=cue;}
            case Beat.GUARD -> {if(own)hit=cue;
                if(a instanceof net.minecraft.world.entity.Mob m)
                    com.guoman.dimension.client.rig.Mood.cue(m,com.guoman.dimension.client.rig.Mood.GUARD,10);}
            case Beat.BEGIN -> {
                if(own){finish=cue;hit=null;}
                
                if(v!=null)POSES.put(v,new Motion(Beat.BREAK,v.tickCount,14,b.value()));
            }
            case Beat.END -> {if(own)finish=cue;}
            case Beat.STOP -> {if(own)finish=null;}
            case Beat.RELAX -> {if(a!=null){WARN.remove(a);POSES.remove(a);}}
            case Beat.WIND,Beat.ART,Beat.BREAK -> {
                if(a==null)return;
                if(b.kind()==Beat.BREAK)WARN.remove(a);
                POSES.put(a,new Motion(b.kind(),a.tickCount,b.ticks(),b.value()));
                if(b.kind()==Beat.WIND)WARN.put(a,cue);
            }
        }
    }
    @SubscribeEvent public static void layers(RegisterGuiLayersEvent e){
        e.registerAboveAll(ResourceLocation.fromNamespaceAndPath("guoman","drama"),new DramaHud());
    }
    private static final int JADE=0xff8ae3c8,GOLD=0xffffd183,RED=0xffff987b,PAPER=0xfffff1cf,INK=0xe013292d;
    private static void card(GuiGraphics g,int x,int y,int width,String title,String sub,int c,float progress){
        var f=Minecraft.getInstance().font;
        int h=sub.isBlank()?18:31;
        int l=x-width/2,r=l+width;
        g.fill(l,y,r,y+h,INK);g.fill(l,y,l+2,y+h,c);g.fill(r-1,y,r,y+h,0x99ad8758);
        g.fill(l+3,y+h-2,r,y+h,0xff485050);
        g.fill(l+3,y+h-2,l+3+Math.round((width-3)*Math.clamp(progress,0,1)),y+h,c);
        g.drawCenteredString(f,f.plainSubstrByWidth(title,width-9),x,y+4,c);
        if(!sub.isBlank())g.drawCenteredString(f,f.plainSubstrByWidth(sub,width-9),x,y+16,PAPER);
    }
    @Override public void render(GuiGraphics g,DeltaTracker delta){
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p==null || mc.options.hideGui || mc.level==null || mc.screen!=null || p!=owner.get() || !p.isAlive())return;
        int w=g.guiWidth(),h=g.guiHeight(),x=w/2,y=h/2,t=p.tickCount;
        if(scene!=null && !scene.valid(t))scene=QUEUE.isEmpty()?null:new Cue(QUEUE.removeFirst(),t);
        WARN.entrySet().removeIf(e->e.getKey().isRemoved() || !e.getValue().valid(t) || e.getKey().level()!=mc.level);
        Cue threat=null;double best=1e6;
        for(var e:WARN.entrySet()){
            double score=p.distanceToSqr(e.getKey());var v=e.getValue();
            if(score>24*24)continue;
            if(v.b.target()==p.getId())score-=1000;
            if(score<best){best=score;threat=v;}
        }
        if(threat!=null){
            var b=threat.b;int age=threat.age(t);
            card(g,x,Math.max(12,y-92),134,b.label(),b.line(),b.ticks()-age<=5?GOLD:RED,age/(float)b.ticks());
        }else if(scene!=null){
            var b=scene.b;
            int age=scene.age(t);
            int wid=Math.min(w-14,Math.max(156,mc.font.width(b.line())+22));
            card(g,x,Math.max(14,y-98)-Math.max(0,5-age),wid,b.label(),b.line(),b.value()==0?GOLD:0xff000000|b.value(),1-age/(float)b.ticks());
        }
        if(finish!=null && finish.valid(t)){
            var b=finish.b;int n=finish.age(t);
            int bar=Math.round(9*Math.min(1,Math.min(n+1,b.ticks()-n)/4f));
            g.fill(0,0,w,bar,0xc1111b1c);g.fill(0,h-bar,w,h,0xc1111b1c);
            card(g,x,y+18,125,b.label(),b.line(),GOLD,Math.min(1,n/12f));return;
        }
        if(hit==null || !hit.valid(t))return;
        var b=hit.b;int age=hit.age(t);
        int color=b.kind()==Beat.GUARD?JADE:b.kind()==Beat.READY?GOLD:PAPER;
        Entity v=mc.level.getEntity(b.target());
        if(age<6)for(int sx:new int[]{-1,1})for(int sy:new int[]{-1,1})
            for(int i=0;i<4;i++){
                int r=5+i+age/2,px=x+r*sx,py=y+r*sy;g.fill(px,py,px+2,py+2,color);
            }
        if(b.kind()==Beat.READY && (v==null||!v.isAlive()||p.distanceToSqr(v)>13 || !p.hasLineOfSight(v)))return;
        boolean prompt=b.kind()==Beat.READY || b.kind()==Beat.GUARD;
        String name=v==null?"":mc.font.plainSubstrByWidth(v.getName().getString(),69);
        card(g,x,y+17,142,name+"  "+b.label(),b.line(),color,prompt?1-age/(float)b.ticks():b.value()/100f);
    }
}
