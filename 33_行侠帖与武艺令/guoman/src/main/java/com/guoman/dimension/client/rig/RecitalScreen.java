package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.QinItem;
import com.guoman.dimension.volumes.qixia.fx.SongNote;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class RecitalScreen extends Screen {
    @EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
    public static final class Keys {
        public static final KeyMapping OPEN=new KeyMapping("key.guoman.recital",InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_Z,"key.categories.guoman");
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent e){e.register(OPEN);}
        @SubscribeEvent public static void tick(ClientTickEvent.Post e){
            var mc=Minecraft.getInstance();
            while(OPEN.consumeClick()){
                if(mc.screen==null && mc.getOverlay()==null && mc.level!=null && QinItem.canRecite(mc.player))
                    mc.setScreen(new RecitalScreen());
            }
        }
    }

    private static final int INK=0xff102c30,JADE=0xff266350,GOLD=0xffedc677,
            RICE=0xfffff2cb,SEAL=0xffa6362b,FADE=0xffafd4c5;
    private static final String KEYS="ASDFGHJK";
    private static final String[] NAMES={"自由抚琴","竹间晨露","溪桥晚渡"};
    // Original short practice phrases. Dots indicate length, not extra notes.
    private static final String[] PHRASES={"","ADGHKGDA","KGHDGDSA"};
    private static final String[] DURATION={"","11221124","21121224"};
    private final boolean[] held=new boolean[8];
    private int clock,last=-40,lastNote=-1,song,step,next,complete=-40;
    private boolean demo;
    public RecitalScreen(){super(Component.literal("天琴 · 清音"));}
    @Override public boolean isPauseScreen(){return false;}
    int age(){return clock-last;}
    private int left(){return width/2-136;}
    private int top(){return Math.max(6,Math.min(32,height/12));}
    private void select(int i){song=Math.floorMod(i,NAMES.length);step=0;demo=false;complete=-40;}
    private void toggle(){
        if(song==0)select(1);
        demo=!demo;step=0;next=clock+1;complete=-40;
    }
    private int cue(){
        return song==0 || clock-complete<18 ? -1 : KEYS.indexOf(PHRASES[song].charAt(step));
    }
    private void play(int note,boolean manual){
        if(note<0 || age()<1 || !QinItem.canRecite(minecraft.player))return;
        if(manual)demo=false;
        PacketDistributor.sendToServer(new SongNote(note));
        last=clock;lastNote=note;
        if(song==0)return;
        if(manual)complete=-40;
        if(cue()==note){
            next=clock+6*(DURATION[song].charAt(step)-'0');
            if(++step==PHRASES[song].length()){
                complete=clock;step=0;demo=false;
            }
        }
    }
    @Override public void tick(){
        if(!QinItem.canRecite(minecraft.player)){onClose();return;}
        clock++;
        if(demo && clock>=next)play(cue(),false);
    }
    @Override public boolean keyPressed(int key,int scan,int flags){
        int i=KEYS.indexOf(key);
        if(i>=0){if(!held[i])play(i,true);held[i]=true;return true;}
        if(key==GLFW.GLFW_KEY_LEFT)select(song-1);
        else if(key==GLFW.GLFW_KEY_RIGHT)select(song+1);
        else if(key==GLFW.GLFW_KEY_SPACE)toggle();
        else if(Keys.OPEN.matches(key,scan))onClose();
        else return super.keyPressed(key,scan,flags);
        return true;
    }
    @Override public boolean keyReleased(int key,int scan,int flags){
        int i=KEYS.indexOf(key);
        if(i<0)return super.keyReleased(key,scan,flags);
        held[i]=false;return true;
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return false;
        x-=left();y-=top();
        if(y>=6&&y<24&&x>=244&&x<268)onClose();
        else if(y>=5&&y<26&&x>=72&&x<200)select(song+(x<136?-1:1));
        else if(y>=44&&y<86&&x>=8&&x<264)play((int)(x-8)/32,true);
        else if(y>=87&&y<106&&x>=178&&x<268)toggle();
        else return false;
        return true;
    }
    private void text(GuiGraphics g,String label,int x,int y,int tint){
        g.drawString(font,label,x-font.width(label)/2,y,tint,false);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        int x=left(),y=top();mx-=x;my-=y;
        g.pose().pushPose();g.pose().translate(x,y,0);
        g.fill(-3,0,275,112,0x6903080d);
        g.fill(0,0,272,109,INK);
        g.fill(2,2,270,107,0xffbb9559);
        g.fill(3,3,269,106,INK);
        g.fill(10,8,28,24,SEAL);
        text(g,"琴",19,11,RICE);text(g,"清 音",46,11,GOLD);
        text(g,"<",83,11,mx>=72&&mx<136&&my<26?RICE:GOLD);
        text(g,NAMES[song],136,11,RICE);
        text(g,">",189,11,mx>=136&&mx<200&&my<26?RICE:GOLD);
        text(g,"×",255,11,mx>=244&&my<26?GOLD:FADE);
        g.fill(10,27,262,28,0xff58694c);
        if(song==0)text(g,"按键或点弦即奏   ·   近处可闻",136,32,FADE);
        else if(clock-complete<18)text(g,"一曲终   ·   余音绕梁",136,32,GOLD);
        else for(int i=0;i<8;i++){
            int mid=24+32*i;
            if(step==i)g.fill(mid-12,30,mid+12,42,SEAL);
            text(g,PHRASES[song].substring(i,i+1),mid,32,i==step?RICE:i<step?0xff77aa97:GOLD);
        }
        for(int i=0;i<8;i++){
            int l=9+32*i,m=l+15;
            boolean plucked=lastNote==i&&age()<5,hover=mx>=l&&mx<l+30&&my>=44&&my<86,target=cue()==i;
            g.fill(l,45,l+30,85,target?GOLD:0xff56816d);
            g.fill(l+1,46,l+29,84,plucked?SEAL:hover?0xffdaecce:target?RICE:JADE);
            int tint=plucked?RICE:hover||target?INK:RICE;
            text(g,Integer.toString(i+1),m,50,tint);
            int j=plucked?(int)(2*Math.sin(3*(age()+partial))):0;
            g.fill(l+5,63+j,l+25,64+j,plucked?GOLD:hover||target?JADE:FADE);
            text(g,KEYS.substring(i,i+1),m,70,tint);
        }
        text(g,"← → 换曲     Esc 收琴",81,92,FADE);
        text(g,demo?"空格 停奏":"空格 示范",222,92,mx>=178&&my>=87&&my<106?RICE:GOLD);
        g.pose().popPose();
    }
}
