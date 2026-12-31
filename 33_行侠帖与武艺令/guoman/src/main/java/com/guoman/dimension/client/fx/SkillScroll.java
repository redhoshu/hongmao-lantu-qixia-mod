package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.fx.*;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import org.joml.Matrix4f;
import java.util.*;

/** Attached to the rendered mob. Depth-tested so a wall hides both the caster and the cue. */
public final class SkillScroll {
    private SkillScroll(){}
    private record Sign(int tick,int duration,String[] glyphs,int ink){}
    private static final WeakHashMap<Mob,Sign> sigils=new WeakHashMap<>();
    public static void clear(){sigils.clear();}
    private static int ink(Mob m){
        if(m instanceof QixiaHeroEntity h)return switch(h.identity()){
            case HONGMAO->0xff7647;case LANTU->0x7ceaff;case SHALI->0xe7a3ff;case DABEN->0xffc34b;
            case TIAOTIAO->0x6ef790;case DOUDOU->0x82b5ff;case DADA->0x68ffdf;
        };
        return switch(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().replace("qixia_","").replace("cast_","")){
            case "hei_xiaohu","heihu_guard"->0xca99ff;
            case "hei_xinhu","heart_tiger"->0xff505c;
            case "niu_xuanfeng"->0xffab4a;
            case "zhu_wujie"->0xff8ab8;
            case "ma_sanniang"->0xea92fa;
            case "bai_mao","elder"->0xffe8c2;
            default->Brush.mix(BladeSignal.color(m.getMainHandItem()),0xfff4da,.22);
        };
    }
    public static void accept(Entity actor,Beat b){
        if(!(actor instanceof Mob mob))return;
        if(b.kind()==Beat.RELAX||b.kind()==Beat.BREAK||b.kind()==Beat.STOP){
            sigils.remove(mob);return;
        }
        if(b.kind()!=Beat.ART&&b.kind()!=Beat.WIND&&b.kind()!=Beat.FORMATION)return;
        String text=b.label().split("/",2)[0].replaceFirst("\\s+\\d+\\s*$","").replaceFirst("\\s+\\d+\\s*/\\s*\\d+.*$","").replaceAll("§.|[「」\\s·]","");
        if(text.isEmpty())return;
        String[] glyphs=text.codePoints().limit(10).mapToObj(Character::toString).toArray(String[]::new);
        sigils.put(mob,new Sign(mob.tickCount,Math.clamp(b.ticks(),3,120),glyphs,b.kind()==Beat.FORMATION?b.value():ink(mob)));
    }
    static void windUp(Mob mob,String title,int ticks,float elapsed){
        var first=sigils.get(mob);
        if(first!=null && Math.abs(first.tick-(mob.tickCount-(int)elapsed))<=2)return;
        if(elapsed>=ticks)return;
        String[] glyphs=title.codePoints().mapToObj(Character::toString).toArray(String[]::new);
        sigils.put(mob,new Sign(mob.tickCount-(int)elapsed,ticks,glyphs,ink(mob)));
    }
    public static boolean active(Mob mob){return sigils.containsKey(mob);}
    private static void quad(VertexConsumer v,Matrix4f p,float x,float y,float w,float h,int argb){
        v.addVertex(p,x,y,0).setColor(argb);v.addVertex(p,x+w,y,0).setColor(argb);
        v.addVertex(p,x+w,y+h,0).setColor(argb);v.addVertex(p,x,y+h,0).setColor(argb);
    }
    private static void glyph(Font f,String ch,int y,int argb,Matrix4f transform,MultiBufferSource buf){
        f.drawInBatch(ch,-f.width(ch)*.5f,y,argb,false,transform,buf,Font.DisplayMode.NORMAL,0,LightTexture.FULL_BRIGHT);
    }
    private static final class Lettering {
        // 专用批次，避免挤出其他模组尚未绘完的透明顶点。
        static final MultiBufferSource.BufferSource ink=MultiBufferSource.immediate(new ByteBufferBuilder(65536));
    }
    static boolean pending(){return !sigils.isEmpty();}
    static void finish(Camera cam,float partial){
        if(sigils.isEmpty())return;
        var mc=Minecraft.getInstance();
        var eye=cam.getPosition();
        var ps=new PoseStack();
        for(var mob:new ArrayList<>(sigils.keySet())){
            if(mob==null)continue;
            if(mob.level()!=mc.level){sigils.remove(mob);continue;}
            var offset=mob.getPosition(partial).subtract(eye);
            ps.pushPose();
            ps.translate(offset.x,offset.y,offset.z);
            draw(mob,partial,ps,Lettering.ink);
            ps.popPose();
        }
        Lettering.ink.endBatch();
    }
    private static void draw(Mob e,float partial,PoseStack ps,MultiBufferSource buf){
        Sign s=sigils.get(e);
        if(s==null)return;
        float age=e.tickCount+partial-s.tick;
        if(age<0||age>=s.duration+10||!e.isAlive()||e.isRemoved()){sigils.remove(e);return;}
        var mc=Minecraft.getInstance();
        if(mc.player==null||e.isInvisibleTo(mc.player)||mc.options.hideGui)return;
        double distance=mc.gameRenderer.getMainCamera().getPosition().distanceTo(e.position());
        if(distance>33||distance<1.1)return;
        float charge=Math.min(1,age/s.duration),pop=(float)Math.sin(Math.PI*Math.clamp((age-s.duration+1)/6,0,1));
        int count=s.glyphs.length, high=count*11+17;
        int alpha=(int)(255*Math.min(1,(age+1)/2)*Math.clamp((s.duration+10-age)/6,0,1));
        if(alpha<8)return;
        float unit=(float)Math.clamp(.016+distance*.00135,.019,.041)*(1+pop*.11f)*Math.min(1,74f/high);
        int text=Brush.mix(s.ink,0xfffbd0,.26+pop*.57);
        int edge=(alpha<<24)|text,seal=(alpha<<24)|0xaa3021;
        ps.pushPose();
        ps.translate(0,e.getBbHeight()*.73+.06*charge,0);
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        ps.translate((e.getBbWidth()*.58+.413+unit*6),unit*high*.5,.08);
        ps.scale(unit,-unit,unit);
        var mat=ps.last().pose();
        var v=buf.getBuffer(BladeLight.SILK);
        quad(v,mat,-7,-2,14,high+3,(alpha*9/10<<24)|0x131c27);
        quad(v,mat,-7,-2,14,1,edge);
        quad(v,mat,-7,high,14,1,edge);
        quad(v,mat,-7,-2,1,high+2,(alpha/2<<24)|0xa67946);
        quad(v,mat,6,-2,1,high+2,(alpha/2<<24)|0xa67946);
        quad(v,mat,-7,high-high*charge,1.4f,high*charge,edge);
        quad(v,mat,5.6f,high-high*charge,1.4f,high*charge,edge);
        quad(v,mat,-5,high-12,10,10,seal);
        ps.translate(0,0,.6);
        for(int i=0;i<count;i++){
            float f=Math.clamp((age*1.18f-i)/2,0,1);
            if(f>.05)glyph(mc.font,s.glyphs[i],2+i*11-(int)((1-f)*4),((int)(alpha*f)<<24)|text,ps.last().pose(),buf);
        }
        glyph(mc.font,charge<1?"蓄":"发",high-11,(alpha<<24)|0xfff4bd,ps.last().pose(),buf);
        ps.popPose();
    }
}
