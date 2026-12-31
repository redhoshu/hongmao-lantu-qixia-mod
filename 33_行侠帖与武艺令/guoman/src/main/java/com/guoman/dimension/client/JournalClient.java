package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaJournal;
import com.guoman.dimension.volumes.qixia.QixiaJournal.Page;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class JournalClient {
    public static final KeyMapping KEY=new KeyMapping("key.guoman.journal",InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,"key.categories.guoman");
    private static Page state;
    private static String lastName="",lastSpeech="";
    private static boolean tracking;
    private static int waiting;
    private JournalClient(){}
    @SubscribeEvent public static void register(RegisterKeyMappingsEvent e){e.register(KEY);}
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        state=null;lastName="";lastSpeech="";waiting=0;tracking=false;
        QixiaQiHud.reset();
        com.guoman.dimension.client.journey.Doves.clear();
        QixiaNoticeHud.clear();
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        if(waiting>0 && (--waiting==0 || mc.screen!=null)) waiting=0;
        while(KEY.consumeClick()) {
            if(mc.player==null || mc.screen!=null || waiting>0) continue;
            if(com.guoman.dimension.client.journey.Doves.guided())com.guoman.dimension.client.journey.Doves.open();
            else open();
        }
    }
    public static void open(){
        var mc=Minecraft.getInstance();
        if (mc.player==null || mc.screen!=null) return;
        if(state!=null) mc.setScreen(new JournalScreen(state,lastName,lastSpeech,false));
        else waiting=60;
        PacketDistributor.sendToServer(new QixiaJournal.Request(0));
    }
    public static void receive(Page p){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return;
        if(state!=null && !state.identity().equals(p.identity())) tracking=false;
        state=p;
        if(!p.speaker().isBlank()){
            RiverMusic.greet();
            lastName=p.speaker(); lastSpeech=p.speech();
            if(mc.screen==null || mc.screen instanceof JournalScreen){
                waiting=0;
                mc.setScreen(new JournalScreen(p,lastName,lastSpeech,true));
                return;
            }
        }
        if(mc.screen instanceof JournalScreen screen)screen.sync(p);
        else if(waiting>0 && mc.screen==null){
            waiting=0;
            mc.setScreen(new JournalScreen(p,lastName,lastSpeech,false));
        }
    }
    public static Page snapshot(){return state;}
    public static boolean tracking(){return tracking;}
    static void toggle(){tracking=!tracking;}
    static int width(int w){return Math.min(164,Math.max(114,(w-22)/2));}
    static void hud(GuiGraphics g){
        if(com.guoman.dimension.client.journey.Doves.hud(g))return;
        if(!tracking || state==null || state.goals().isEmpty())return;
        var mc=Minecraft.getInstance();
        var font=mc.font;
        int w=width(g.guiWidth()),x=g.guiWidth()-w-8,y=43;
        g.fill(x,y,x+w,y+32,0xe012383b);
        g.fill(x,y,x+2,y+32,0xffd8b969);
        var next=state.goals().stream().filter(o->!o.done()).findFirst();
        String title=state.title();
        var key=KEY.getTranslatedKeyMessage().getString();
        int keyWidth=Math.min(42,font.width(key));
        g.drawString(font,font.plainSubstrByWidth(title,w-20-keyWidth),x+8,y+6,0xfff5d393,false);
        g.drawString(font,font.plainSubstrByWidth(key,keyWidth),x+w-7-keyWidth,y+6,0xffbadbce,false);
        String text=next.map(o->o.label()).orElse("目标已达成");
        String count=next.map(o->o.now()+"/"+o.need()).orElse("");
        int rw=font.width(count);
        g.drawString(font,font.plainSubstrByWidth(text,w-rw-21),x+8,y+18,0xfff9f4e2,false);
        g.drawString(font,count,x+w-7-rw,y+18,0xffb5eadb,false);
    }
}
