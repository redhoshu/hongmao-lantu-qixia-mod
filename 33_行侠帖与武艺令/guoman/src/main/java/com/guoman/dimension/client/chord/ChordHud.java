package com.guoman.dimension.client.chord;

import com.guoman.dimension.GuomanMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import static com.guoman.dimension.volumes.qixia.chord.Chord.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class ChordHud {
    private ChordHud(){}
    @SubscribeEvent public static void unobstructed(RenderGuiLayerEvent.Pre e){
        if(!SkyLens.watching())return;
        var layer=e.getName();
        if(!layer.equals(OVERLAY) && !layer.equals(VanillaGuiLayers.SUBTITLE_OVERLAY))e.setCanceled(true);
    }
    @SubscribeEvent public static void layers(RegisterGuiLayersEvent e){
        e.registerAboveAll(OVERLAY,
                (g,delta)->draw(g,delta.getGameTimeDeltaPartialTick(false)));
    }
    private static void diamond(GuiGraphics g,int x,int y,int color){
        g.fill(x-1,y-3,x+1,y+3,color);g.fill(x-2,y-2,x+2,y+2,color);g.fill(x-3,y-1,x+3,y+1,color);
    }
    private static final ResourceLocation OVERLAY=ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,"chord");
    private static final ResourceLocation TITLE=ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,"textures/gui/chord/name.png");
    private static void cinema(GuiGraphics g,GatherView.Ring ring,float part,String key){
        var font=Minecraft.getInstance().font;
        int w=g.guiWidth(),h=g.guiHeight(),n=ring.f.seats().size();
        float t=ring.time(part);
        int lev=GatherView.hold;
        int side=Math.max(7,w/36);
        int y=h-Math.max(6,Math.round(h*.037f));
        int seal=Math.clamp(w/5,64,122);
        int lift=(int)(ease(t/8)*side);
        float a=(float)(ease(t/5)*(1-ease((t-48)/13)));
        if(a>.01f && n>=2 && n<=7){
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.setColor(1f,1f,1f,a);
            g.blit(TITLE,lift,Math.max(3,h/45),seal,Math.round(seal*108/420f),0f,(n-2)*108f,420,108,420,648);
            g.setColor(1f,1f,1f,1f);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }
        if(t>136 && lev==0)return;
        int c=w/2,span=Math.max(32,Math.min(97,w/5)),edge=0xffdeb674;
        String text=lev>0?"松开可继续合璧 · 强退重伤 30 秒":
            t<LIFT?"蹲下长按 "+key+" 强退 · 重伤 30 秒":t<STRIKE?"":
            n==7?"七剑齐落   绝杀":"合璧命中   "+percent(n)+"%";
        if(!text.isEmpty()){
            g.drawCenteredString(font,font.plainSubstrByWidth(text,w-side*2),c,y-12,lev>0?0xffff674a:0xffffeaca);
        }
        double u=lev>0?lev/(double)HOLD:t/STRIKE;
        g.fill(c-span,y+1,c+span,y+2,0x994b4946);
        g.fill(c-span,y+1,c-span+(int)(2*span*unit(u)),y+2,lev>0?0xffff5434:edge);
        for(int i=0;i<n;i++){
            int x=c-span+2*span*i/(n-1);
            diamond(g,x,y+1,(u*(n-1)>=i?0xff000000:0x80000000)|TONES[ring.f.seats().get(i).sword()]);
        }
    }
    private static void draw(GuiGraphics g,float part){
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level==null || mc.screen!=null || mc.options.hideGui || mc.player.isSpectator())return;
        var r=GatherView.local();
        boolean own=r!=null;
        if(!own)r=GatherView.offer();
        boolean wound=GatherView.wound>0;
        if(r==null && !wound)return;
        var font=mc.font;
        int c=g.guiWidth()/2,w=Math.min(c-7,107),top=Math.max(12,g.guiHeight()-99);
        if(own && r.f.kind()!=INVITE && !wound){
            w=Math.min(w,mc.font.width("强行收招将重伤 30 秒 · 松开可保留")/2+10);
            top=11;c=w+11;
        }
        int accent=wound?0xffff7a61:0xffeec47e;
        String headline,text;
        double progress;
        var opt=mc.options;
        String key=opt.keySwapOffhand.getTranslatedKeyMessage().getString();
        if(own && !wound && r.f.kind()!=INVITE && SkyLens.watching()){
            cinema(g,r,part,key);return;
        }
        if(wound){
            headline="重伤  ·  "+((GatherView.wound+19)/20)+" 秒";
            text="气脉受损   暂停攻击、运功和恢复真气";
            progress=GatherView.wound/(double)INJURY;
        }else{
            var f=r.f;
            int n=f.seats().size();
            float age=r.time(part);
            String who=font.plainSubstrByWidth(f.name(),Math.max(20,2*w-118));
            if(f.kind()==INVITE){
                int left=(int)Math.ceil((CALL-age)/20.);
                headline="锁定  "+who+"   ·   "+n+" / 7   ·   "+Math.max(0,left)+" 秒";
                String prompt=GatherView.sword()?"按 "+key+" 参与合璧":"持七剑之一，按 "+key+" 参与合璧";
                text=own?(n<2?"等候同伴":"已列阵 · "+name(n))+"    ["+key+"] 退出":prompt;
                progress=1-age/CALL;
            }else{
                accent=0xff89e6e0;
                headline=font.plainSubstrByWidth(name(n)+"   ·   "+who,2*w-9);
                if(GatherView.hold>0){
                    progress=GatherView.hold/(double)HOLD;
                    text="强行收招将重伤 30 秒 · 松开可保留";accent=0xffff7955;
                }else{
                    progress=age/STRIKE;
                    text=age<LIFT?"腾空 · 蹲下长按 "+key+" 强退会重伤":age<FOCUS?"剑气相引 · 凝神蓄力":age<TURN?"众剑归一":age<ARC_END?"剑锋引势":
                        age<STRIKE?"破空直下":n==7?"七剑齐落 · 绝杀":"合璧命中   "+percent(n)+"%";
                }
            }
        }
        g.fill(c-w,top+2,c+w,top+30,0xe80d2024);
        g.fill(c-w+2,top+1,c+w-2,top+2,accent);g.fill(c-w+2,top+30,c+w-2,top+31,0xff69573b);
        diamond(g,c-w,top+16,accent);diamond(g,c+w,top+16,accent);
        headline=font.plainSubstrByWidth(headline,w*2-10);
        text=font.plainSubstrByWidth(text,w*2-10);
        g.drawCenteredString(font,headline,c,top+5,accent);
        g.drawCenteredString(font,text,c,top+17,0xfffff3db);
        int size=Math.round((float)(2*w-8)*(float)unit(progress));
        g.fill(c-w+4,top+28,c-w+4+size,top+30,accent);
        if(!wound && r!=null){
            var seats=r.f.seats();
            for(int i=0;i<7;i++)diamond(g,c+(i-3)*10,top+1,
                    i<seats.size()?0xff000000|TONES[seats.get(i).sword()]:0xff82775c);
        }
    }
}
