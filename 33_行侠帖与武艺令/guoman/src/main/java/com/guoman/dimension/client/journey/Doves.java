package com.guoman.dimension.client.journey;

import com.guoman.dimension.volumes.qixia.QixiaDimension;
import com.guoman.dimension.volumes.qixia.journey.RoadMail.*;
import com.guoman.dimension.client.JournalClient;
import com.guoman.dimension.client.JournalScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import static com.guoman.dimension.volumes.qixia.journey.RoadMail.*;

public final class Doves {
    private Doves(){}
    private static Page state;
    private static int waiting;
    private static String atlas="";
    private static int focusUntil;
    public static void clear(){state=null;waiting=0;atlas="";focusUntil=0;}
    static void markMap(String place){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return;
        atlas=place;focusUntil=mc.player.tickCount+60;
    }
    public static String takeMap(){
        var p=Minecraft.getInstance().player;
        String place=p!=null&&p.tickCount<focusUntil?atlas:"";
        atlas="";focusUntil=0;return place;
    }
    public static boolean guided(){return state!=null&&state.guided();}
    public static void open(){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return;
        waiting=mc.player.tickCount+50;
        PacketDistributor.sendToServer(new Intent(OPEN,0,0));
    }
    public static void receive(Page p){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null)return;
        state=p;
        if(p.reply()==HOMECOMING&&p.returned()&&mc.screen==null){
            com.guoman.dimension.client.HomewardLetter.open(3);return;
        }
        if(p.reply()==ATLAS&&!p.message().isEmpty())atlas="";
        if(mc.screen instanceof LetterScreen s)s.update(p);
        else if(p.reply()==OPEN&&waiting>mc.player.tickCount&&(mc.screen==null||mc.screen instanceof JournalScreen)){
            mc.setScreen(new LetterScreen(p));
        }
        if(p.reply()==OPEN)waiting=0;
    }
    static String towards(BlockPos at){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null)return "";
        if(!mc.level.dimension().equals(QixiaDimension.DIMENSION))return "持镜入七侠次元";
        var p=mc.player;
        double x=at.getX()+.5-p.getX(),z=at.getZ()+.5-p.getZ();
        int dist=(int)Math.round(Math.hypot(x,z));
        var dirs=new String[]{"南","西南","西","西北","北","东北","东","东南"};
        double yaw=Math.toDegrees(Math.atan2(-x,z)),turn=Mth.wrapDegrees(yaw-p.getYRot());
        String arrow=Math.abs(turn)>142?"回头":Math.abs(turn)<21?"前方":turn>0?"向右":"向左";
        return dist<2?"已到附近":arrow+" · "+dirs[Math.floorMod((int)Math.round(yaw/45),8)]+" "+dist+" 格";
    }
    public static boolean hud(GuiGraphics g){
        if(!guided())return false;
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.screen!=null||mc.options.hideGui)return true;
        var v=state;var font=mc.font;
        int w=Math.clamp((g.guiWidth()-22)/2,132,176),x=g.guiWidth()-w-8,y=43;
        g.fill(x,y,x+w,y+47,0xe5123436);
        g.fill(x,y,x+2,y+47,0xffeabb69);
        String key=JournalClient.KEY.getTranslatedKeyMessage().getString();
        var focus=v.phase()==MARK||v.phase()==WAVE||v.phase()==MUSIC?v.name():v.place();
        if(focus.isEmpty())focus=v.name();
        boolean home=v.id()<0&&!v.letterHome().isEmpty();
        if(home)focus="尾声 · 报平安";
        String header=focus+(v.phase()==MARK&&v.time()>0?"   "+v.time()+" 秒":"");
        g.drawString(font,font.plainSubstrByWidth(header,w-40),x+8,y+5,0xfff8d593,false);
        int tw=Math.min(font.width(key),25);
        g.drawString(font,font.plainSubstrByWidth(key,tw),x+w-7-tw,y+5,0xffa9cdbf,false);
        g.drawString(font,font.plainSubstrByWidth(home?"把平安的消息带给白猫":v.objective(),w-15),x+8,y+18,0xfff9f4dd,false);
        String tail=towards(v.pos());
        if(!v.approach().isEmpty())tail="按 "+key+" 查看入界指引";
        if(home)tail="按 "+key+" 查看去处";
        if(v.near()&&v.phase()==REWARD)tail="按 "+key+" 回信领赏";
        if(v.near()&&v.phase()==IDLE&&!v.button().isEmpty())tail="按 "+key+" · "+v.button();
        if(v.phase()==MUSIC)tail="按 "+key+" 应和，或用琴演奏";
        g.drawString(font,font.plainSubstrByWidth(tail,w-15),x+8,y+32,0xffa3e1d1,false);
        return true;
    }
}
