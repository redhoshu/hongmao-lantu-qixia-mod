package com.guoman.dimension.client.console;

import com.guoman.dimension.client.fx.PlayerFolio;
import com.guoman.dimension.client.fx.PlayerPaint;
import com.guoman.dimension.client.rig.*;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.QixiaConsole.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import static com.guoman.dimension.client.console.DeskIndex.*;

/** Local director controls are separate from the server's handful of inventory and combat controls. */
public final class SwordDesk extends Screen {
    private static ResourceLocation tex(String key){return ResourceLocation.fromNamespaceAndPath("guoman","textures/"+key+".png");}
    private static final ResourceLocation PAPER=tex("gui/desk/silk"),MOUNTAINS=tex("gui/desk/hills"),
        SIGILS=tex("gui/desk/sigils"),SCENES=tex("gui/desk/scenes"),ANTHOLOGY=tex("gui/desk/anthology"),SEAL=tex("item/qixia_console");
    private static final int GOLD=0xffe6c17c,PALE=0xffffeccc,INK=0xff193939,MUTED=0xff776849,RED=0xffaa492e,
        SEA=0xff0d2c32,EDGE=0xff406362,BODY=0xff12363b,LIGHT=0xffaccbc0,GLOW=0xff74e7cc;
    private static final class Prefs {
        final int[] selected=new int[7],offset=new int[7],groups=new int[7];
        final String[] words={"","","","","","",""};
        int tab,rate=3,yaw,action,mood=-1,view=1,tone,grade=QixiaConsole.GRADES-1,light=1;
        boolean shali,loop,sound=true,subtitles=true;
    }
    private static Prefs saved=new Prefs();
    private static UUID owner;
    private final Prefs state;
    private Snapshot status;
    private String hint="",feedback="";
    private long changed;
    private record Area(String id,int x,int y,int w,int h,Runnable left,Runnable right){
        boolean inside(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    }
    private final List<Area> areas=new ArrayList<>();
    private List<Entry> rows=List.of();
    private int tab,x,y,w,h,side,top,bottom,lx,lw,rx,rw,listTop,rowH,perPage,boxY,boxEnd,control,mx,my;
    private boolean narrow;
    private EditBox query;
    private Runnable main;
    private SwordDesk(Snapshot snapshot){
        super(Component.literal("七剑天机令"));
        status=snapshot;state=saved;tab=state.tab;
    }
    public static void receive(Snapshot packet){
        var mc=Minecraft.getInstance();
        if(!QixiaConsole.holds(mc.player))return;
        if(packet.open()){
            if(mc.screen!=null&&!(mc.screen instanceof SwordDesk))return;
            if(!mc.player.getUUID().equals(owner)){owner=mc.player.getUUID();saved=new Prefs();}
            SevenStage.stop();FireTheatre.stop();PlayerPaint.stop();
            mc.setScreen(new SwordDesk(packet));
        }else if(mc.screen instanceof SwordDesk desk){
            desk.status=packet;desk.message(packet.message());
        }else if(!packet.message().isEmpty())mc.player.displayClientMessage(Component.literal(packet.message()),true);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        if(!QixiaConsole.holds(minecraft.player)||minecraft.level==null)onClose();
    }
    @Override protected void init(){
        w=Math.min(508,width-8);h=Math.min(280,height-8);
        x=(width-w)/2;y=(height-h)/2;narrow=w<380||h<205;
        side=narrow?54:69;
        top=y+(narrow?24:29);bottom=y+h-(narrow?16:20);
        int room=w-side-19;
        lw=Math.round(room*.487f);lx=x+side+5;rx=lx+lw+7;rw=room-lw;
        rowH=narrow?14:18;
        listTop=top+(narrow?19:23);
        perPage=Math.max(2,(bottom-listTop-17)/rowH);
        control=Math.clamp((bottom-top-44)/5,15,22);
        query=new EditBox(font,lx+47,top+(narrow?5:7),lw-52,10,Component.literal("查找招式或画层"));
        query.setBordered(false);query.setMaxLength(48);query.setTextColor(INK);
        query.setHint(Component.literal("查找…").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        query.setResponder(v->{if(hasSearch()){state.words[tab]=v;reload(true);}});
        addWidget(query);
        choose(tab);
    }
    private boolean hasSearch(){return tab==ARTS||tab==CUES;}
    private void choose(int next){
        tab=state.tab=next;
        query.visible=query.active=hasSearch();
        query.setFocused(false);setFocused(null);
        if(hasSearch()&&!query.getValue().equals(state.words[tab])){
            int at=state.selected[tab],offset=state.offset[tab];
            query.setValue(state.words[tab]);state.selected[tab]=at;state.offset[tab]=offset;
        }
        reload(false);feedback="";
    }
    private int group(){return state.groups[tab];}
    private void reload(boolean reset){
        rows=DeskIndex.list(tab,group(),state.words[tab]);
        if(reset)state.selected[tab]=state.offset[tab]=0;
        select(state.selected[tab]);
    }
    private Entry entry(){return rows.isEmpty()?null:rows.get(state.selected[tab]);}
    private void select(int row){
        int i=state.selected[tab]=Math.clamp(row,0,Math.max(0,rows.size()-1));
        state.offset[tab]=Math.clamp(state.offset[tab],Math.max(0,i-perPage+1),Math.min(i,Math.max(0,rows.size()-perPage)));
    }
    private void cycle(int d){
        state.groups[tab]=Math.floorMod(group()+d,FILTER[tab].length);reload(true);
    }
    private static void send(Action a,int i){PacketDistributor.sendToServer(new Request(a,i));}
    private void message(String text){feedback=text;changed=System.currentTimeMillis();}
    private void world(Runnable r){
        if(!QixiaConsole.holds(minecraft.player))return;
        onClose();r.run();
    }
    private void theatre(int id,boolean paused){
        int[] f=range(id,group());
        var screen=UnionStage.view(this,f[0],f[1],RATE[state.rate],state.shali,state.loop,state.sound,paused,-1,DeskIndex.LIGHT[state.light],group()<2);
        if(screen==null)message("未能载入镜卷");else screen.captions(state.subtitles);
    }
    private void portrait(int id,boolean still){
        var screen=UnionStage.view(this,0,240,1,id==8,true,false,still,id==8?2:id,1);
        if(screen==null)message("试镜未就绪");else screen.studioState(state.yaw*90,state.action,state.mood);
    }
    private void audition(PlayerFolio.Style technique,PlayerFolio.Cue cue){
        if(!PlayerPaint.preview(technique,cue,tint())){message("当前状态不能试放");return;}
        PlayerPaint.view(switch(state.view){case 1->CameraType.THIRD_PERSON_FRONT;case 2->CameraType.THIRD_PERSON_BACK;default->null;});
        onClose();
    }
    private int tint(){return DeskIndex.INK[state.tone];}
    private void assign(PlayerFolio.Cue cue){
        if(PlayerPaint.apply(cue,tint()))message(cue==null?"已恢复原招画面":"已叠加 · "+cue.title()+" / "+cue.name());
    }
    private void playOriginal(PlayerFolio.Cue cue){
        world(()->{
            if(cue.whole())SevenStage.film(cue.key());
            else SevenStage.solo(cue.key(),cue.part(),tint()<0?"":String.format(Locale.ROOT,"%06x",tint()));
        });
    }
    private void service(int id){
        switch(id){
            case 0->send(Action.RECOVER,0);
            case 1->send(Action.RESET,0);
            case 2->world(()->send(Action.ATLAS,0));
            case 3->world(()->send(Action.GUIDE,0));
            case 4->world(()->SevenStage.film(""));
            case 5->world(()->SevenStage.film("white"));
            case 6->{int cap=PlayerPaint.cap(PlayerPaint.cap()==2?-1:PlayerPaint.cap()+1);message("画面精度 · "+QUALITY[cap+1]);}
            case 8->world(()->{
                if(minecraft.player!=null)minecraft.player.connection.sendCommand("baimao preview");
            });
            case 7->{
                if(minecraft.player!=null)minecraft.player.connection.sendCommand("baimao stop");
                PlayerPaint.stop();PlayerPaint.apply(null,-1);SevenStage.stop();FireTheatre.stop();
                send(Action.DISMISS,0);
            }
        }
    }
    private static void image(GuiGraphics g,ResourceLocation tex,int x,int y,int w,int h,int u,int v,int a,int b,int tw,int th){
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(tex,x,y,w,h,(float)u,(float)v,a,b,tw,th);
    }
    private static void icon(GuiGraphics g,ResourceLocation tex,int x,int y,int size){
        image(g,tex,x,y,size,size,0,0,1,1,1,1);
    }
    private static void plaque(GuiGraphics g,int x,int y,int w,int h,int line,int fill){
        g.fill(x+1,y,x+w-1,y+h,line);g.fill(x,y+1,x+w,y+h-1,line);
        g.fill(x+1,y+1,x+w-1,y+h-1,fill);
    }
    private void text(GuiGraphics g,String s,int xx,int yy,int color){g.drawString(font,s,xx,yy,color,false);}
    private String fit(String s,int width){
        if(font.width(s)<=width)return s;
        return font.plainSubstrByWidth(s,Math.max(1,width-font.width("…")))+"…";
    }
    private void center(GuiGraphics g,String s,int left,int t,int span,int h,int c){
        s=fit(s,span-4);text(g,s,left+(span-font.width(s))/2,t+(h-8)/2,c);
    }
    private boolean hover(String id,int xx,int yy,int ww,int hh,Runnable primary,Runnable secondary,String note){
        var a=new Area(id,xx,yy,ww,hh,primary,secondary);
        areas.add(a);boolean hot=a.inside(mx,my);
        if(hot&&!note.isEmpty())hint=note;return hot;
    }
    private static void click(){
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(),.97f,.37f));
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float dt){
        areas.clear();main=null;hint="";mx=mouseX;my=mouseY;
        g.fill(0,0,width,height,0x8e041319);
        g.fill(x+4,y+5,x+w+3,y+h+3,0x80061114);
        plaque(g,x,y,w,h,0xff261d1c,0xff90643b);
        plaque(g,x+2,y+2,w-4,h-4,GOLD,SEA);
        image(g,MOUNTAINS,x+4,y+4,w-8,top-y-5,0,66,372,27,512,128);
        g.fill(x+4,y+4,x+w-4,top-1,0x5b06171b);
        int size=top-y-7;
        icon(g,SEAL,x+6,y+5,size);
        int headerY=y+(top-y-6)/2;
        text(g,"七剑天机令",x+9+size,headerY,PALE);
        String bar="真气 "+status.qi()+"/"+status.capacity()+"   心印 "+status.seals()+"/7";
        if(!narrow)bar="声望 "+status.rank()+"     "+bar;
        int left=x+w-35-font.width(bar);
        text(g,bar,left,headerY,LIGHT);
        if(hover("status",left-3,y+5,font.width(bar)+6,size,()->send(Action.STATUS,0),null,"刷新 · 耐力 "+status.stamina()+"%   合璧冷却 "+status.cd()+" 秒"))
            g.fill(left,headerY+10,x+w-35,headerY+11,GLOW);
        boolean close=hover("close",x+w-25,y+4,20,top-y-5,this::onClose,null,"Esc   收起天机令");
        center(g,"×",x+w-25,y+4,20,top-y-5,close?GLOW:PALE);
        g.fill(x+4,top-1,x+w-4,top,GOLD);
        drawNav(g);drawList(g,dt);drawCard(g);
        g.fill(x+4,bottom,x+w-4,bottom+1,0xff8c7752);
        String statusLine=System.currentTimeMillis()-changed<2600&&!feedback.isBlank()?feedback:
            !hint.isEmpty()?hint:"滚轮选项   ← → 换栏   回车执行   Esc 关闭";
        int yy=bottom+(y+h-bottom-9)/2;
        text(g,fit(statusLine,w-79),x+9,yy,statusLine.equals(feedback)?GLOW:LIGHT);
        text(g,"创造专用",x+w-48,yy,GOLD);
    }
    private void drawNav(GuiGraphics g){
        int pane=bottom-top;
        for(int i=0;i<HEAD.length;i++){
            int index=i,ty=top+pane*i/7,hh=top+pane*(i+1)/7-ty;
            boolean on=tab==i;
            boolean over=hover("tab"+i,x+4,ty,side,hh,()->choose(index),null,(i+1)+"  "+SUB[i]);
            if(over||on)g.fill(x+4,ty,x+side+4,ty+hh,on?GOLD:0xff245558);
            if(on)g.fill(x+4,ty,x+7,ty+hh,RED);
            int d=narrow?12:15;
            image(g,SIGILS,x+(narrow?9:13),ty+(hh-d)/2,d,d,24*i,on?24:0,24,24,168,48);
            text(g,HEAD[i],x+(narrow?26:34),ty+(hh-8)/2,on?INK:over?PALE:0xffd0dac8);
            if(i>0&&!on)g.fill(x+12,ty,x+side-3,ty+1,0x31496d63);
        }
    }
    private void drawList(GuiGraphics g,float dt){
        image(g,PAPER,lx,top,lw,bottom-top,0,0,480,300,480,300);
        int th=listTop-top-4,fg=group();
        g.fill(lx,top,lx+lw,listTop-1,0x32af8752);
        if(FILTER[tab].length>1){
            int cw=hasSearch()?40:narrow?44:53;
            boolean over=hover("filter",lx+2,top+2,cw,th,()->cycle(1),()->cycle(-1),"左键下一类 · 右键上一类");
            plaque(g,lx+2,top+2,cw,th,over?GOLD:0xffad976e,over?0xff356d6a:0xff205554);
            center(g,FILTER[tab][fg]+" ›",lx+2,top+2,cw,th,PALE);
            if(hasSearch()){
                g.fill(lx+44,top+2,lx+lw-3,listTop-2,0x7cfffced);
                if(query.isFocused())g.fill(lx+44,listTop-3,lx+lw-3,listTop-2,RED);
                query.render(g,mx,my,dt);
            }else text(g,SUB[tab],lx+cw+8,top+(th-8)/2+2,INK);
        }else text(g,SUB[tab],lx+7,top+(th-8)/2+2,INK);
        if(rows.isEmpty()){
            center(g,"没有匹配项",lx,listTop,lw,32,MUTED);
        }
        for(int j=0;j<perPage&&j+state.offset[tab]<rows.size();j++){
            int n=state.offset[tab]+j,sy=listTop+j*rowH;
            var row=rows.get(n);
            boolean selected=n==state.selected[tab];
            boolean hot=hover("choose"+row.id(),lx+1,sy,lw-3,rowH,()->select(n),null,row.title()+"   "+row.minor());
            if(hot||selected)g.fill(lx+1,sy,lx+lw-3,sy+rowH-1,selected?0xff225451:0x50cda06a);
            else g.fill(lx+6,sy+rowH-1,lx+lw-6,sy+rowH,0x186d492a);
            int ty=sy+(rowH-8)/2;
            int accent=selected?GOLD:MUTED;
            int start=lx+10;
            if(tab==MOVIE){
                text(g,row.id()<0?"◆":number(row.id()+(group()==0?0:1)),lx+5,ty,selected?GOLD:RED);
                start=lx+(row.id()>=99?26:21);
            }else if(tab==ACTOR){
                icon(g,tex("item/qixia_egg_"+PORT[row.id()]),lx+4,sy+1,rowH-2);start=lx+rowH+6;
            }else if(tab==GEAR){
                start=lx+rowH+6;
                var pose=g.pose();pose.pushPose();pose.translate(lx+3,sy+1,0);
                float z=(rowH-2)/16f;pose.scale(z,z,z);
                g.renderItem(new ItemStack(gear(fg,row.id(),state.grade)),0,0);
                pose.popPose();
            }else g.fill(lx+4,sy+3,lx+7,sy+rowH-3,0xff000000|row.color());
            String detail=fit(row.minor(),tab==CUES?lw/3:lw/2-3);
            int end=lx+lw-7-font.width(detail);
            text(g,fit(row.title(),end-start-3),start,ty,selected?PALE:INK);
            text(g,detail,end,ty,accent);
        }
        int pages=(rows.size()+perPage-1)/perPage;
        int first=state.offset[tab],hi=Math.min(first+perPage,rows.size());
        if(pages>1){
            int len=perPage*rowH;
            int loc=listTop+Math.round(first*(float)len/rows.size());
            g.fill(lx+lw-3,loc,lx+lw-1,loc+Math.max(2,len*perPage/rows.size()),RED);
        }
        int by=bottom-15;
        g.fill(lx,by-1,lx+lw,bottom,0x30b58b5b);
        center(g,rows.isEmpty()?"0":(first+1)+"–"+hi+" / "+rows.size(),lx+17,by,lw-34,15,INK);
        for(int d:new int[]{-1,1}){
            int bx=d<0?lx+1:lx+lw-20;
            boolean hot=hover(d<0?"prev":"next",bx,by,19,15,()->page(d),null,d<0?"上页":"下页");
            center(g,d<0?"<":">",bx,by,19,15,hot?RED:INK);
        }
    }
    private void button(GuiGraphics g,String id,String name,int xx,int yy,int span,int ht,boolean focus,Runnable run,Runnable secondary,String note){
        boolean hover=hover(id,xx,yy,span,ht,run,secondary,note);
        plaque(g,xx,yy,span,ht,focus?0xfffee4a4:hover?GOLD:EDGE,
            focus?hover?0xfff9da99:0xffdbb671:hover?0xff216060:BODY);
        center(g,name,xx,yy,span,ht,focus?INK:hover?PALE:0xffe1e5d1);
        if(focus)main=run;
    }
    private void option(GuiGraphics g,String id,String title,String value,int line,java.util.function.IntConsumer act,String note){
        int py=boxY+line*control,ht=control-2;
        boolean hot=hover(id,rx,py,rw,ht,()->act.accept(1),()->act.accept(-1),note);
        plaque(g,rx,py,rw,ht,hot?GOLD:EDGE,hot?0xff245958:BODY);
        int ty=py+(ht-8)/2;
        text(g,title,rx+5,ty,LIGHT);
        String v=fit(value,rw-font.width(title)-24);
        text(g,v,rx+rw-13-font.width(v),ty,hot?PALE:GOLD);
        text(g,"›",rx+rw-8,ty,GOLD);
    }
    private void pair(GuiGraphics g,int line,String a,String an,Runnable aa,String b,String bn,Runnable ab,boolean finalRow){
        int half=(rw-3)/2,py=boxY+line*control;
        button(g,a,an,rx,py,half,control-2,false,aa,null,an);
        button(g,b,bn,rx+half+3,py,rw-half-3,control-2,finalRow,ab,null,bn);
    }
    private void bottom(GuiGraphics g,String name,Runnable run,String note){
        button(g,"go",name,rx,boxEnd-control,rw,control-2,true,run,null,note);
    }
    private void title(GuiGraphics g,String name,String note,int hue){
        int extent=boxY-top-4;
        // Preserve the painted moon's proportions at every GUI scale.
        int sx=Math.min(512,Math.round(128f*rw/extent)),sy=Math.min(128,Math.round(512f*extent/rw));
        image(g,MOUNTAINS,rx,top+3,rw,extent,Math.clamp(413-sx*4/5,0,512-sx),Math.clamp(49-sy/2,0,128-sy),sx,sy,512,128);
        g.fill(rx,top+3,rx+rw,top+3+extent,0x4703131a);
        g.fill(rx,top+3,rx+2,top+3+extent,0xff000000|hue);
        int ty=top+4+Math.max(0,(extent-24)/2);
        text(g,fit(name,rw-12),rx+6,ty,PALE);
        text(g,fit(note,rw-12),rx+6,ty+13,0xffb8e6d8);
    }
    private void drawCard(GuiGraphics g){
        var row=entry();
        if(row==null){center(g,"请换个关键词",rx,top+10,rw,30,LIGHT);return;}
        int id=row.id();int q=group();
        boxEnd=bottom-2;boxY=boxEnd-5*control;
        String opt="左键切换 · 右键返回上一项";
        if(tab==MOVIE){
            int[] shot=range(id,q);int tile=id<0?25:UnionScore.segment(shot[0]);
            int h=boxY-top-5;
            if(q<2){
                int idx=q==0?(id<0?0:id):id+7;
                image(g,ANTHOLOGY,rx,top+3,rw,h,idx%12*160,idx/12*64,160,64,1920,1152);
                if(h>30){
                    String hint=RiverScroll.HINT[RiverScroll.part(shot[0])];
                    int pill=Math.min(rw-6,font.width(hint)+9);
                    g.fill(rx+4,top+6,rx+4+pill,top+19,0xbc0f2531);
                    text(g,fit(hint,pill-4),rx+8,top+9,GOLD);
                }
            }else image(g,SCENES,rx,top+3,rw,h,tile%7*192,tile/7*72,192,72,1344,504);
            g.fillGradient(rx,top+3,rx+rw,boxY-2,0x05142630,0xea081c24);
            String length=id<0?(q<2?"4 分 02 秒":"47 秒"):shot[0]+"–"+(shot[1]-1);
            text(g,fit(row.title(),rw-12-font.width(length)),rx+4,boxY-14,PALE);
            text(g,length,rx+rw-4-font.width(length),boxY-14,GOLD);
            option(g,"cast","紫云剑",state.shali?"莎丽":"马三娘",0,i->state.shali=!state.shali,"原片由马三娘出场 · 莎丽版淡出点名台词");
            option(g,"speed","速度","×"+RATE[state.rate],1,i->state.rate=Math.floorMod(state.rate+i,RATE.length),opt);
            pair(g,2,"voice",state.rate==0?"静音":state.sound?(state.shali?"混音 开":"原声 开"):"声音 关",
                ()->{if(state.rate==0)message("¼ 倍速仅播放画面");else state.sound=!state.sound;},
                "loop",state.loop?"循环 开":"循环 关",()->state.loop=!state.loop,false);
            pair(g,3,"caption",state.subtitles?"字幕 开":"字幕 关",()->state.subtitles=!state.subtitles,
                "light","光效 "+INTENSITY[state.light],()->state.light=(state.light+1)%3,false);
            pair(g,4,"still","逐帧",()->theatre(id,true),"go",id<0?"播放全片":"播放此段",()->theatre(id,false),true);
        }else if(tab==FIELD){
            title(g,row.title(),"演示 · "+status.place(),row.color());
            String[] names={"长虹","冰魄","紫云","雨花","奔雷","青光","旋风"};
            for(int i=0;i<id;i++){
                int cellW=rw/4;
                center(g,names[i],rx+cellW*(i%4),boxY+i/4*control,cellW,control,0xff000000|RGB[i]);
            }
            option(g,"follow","镜头",UnionField.follow()?"运镜":"自由",2,i->UnionField.toggle(),"演示镜头绕阵，退格键退出 · 实战仅调整视野");
            option(g,"level","画面",QUALITY[PlayerPaint.cap()+1],3,
                i->PlayerPaint.cap(Math.floorMod(PlayerPaint.cap()+1+i,4)-1),"战斗特效细节密度 · 本机有效");
            pair(g,4,"dismiss","收阵",()->send(Action.DISMISS,0),"go","起阵",()->world(()->send(Action.REHEARSE,id)),true);
        }else if(tab==ACTOR){
            title(g,row.title(),BLADE[id],RGB[id]);
            int s=Math.min(boxY-top-7,rw/3);
            if(s>=23)icon(g,tex("item/qixia_egg_"+PORT[id]),rx+rw-4-s,top+4,s);
            option(g,"stance","动作",ACT[state.action],0,i->state.action=Math.floorMod(state.action+i,5),opt);
            option(g,"mood","神情",UnionStage.moodLabel(state.mood),1,i->state.mood=Math.floorMod(state.mood+1+i,13)-1,opt);
            option(g,"yaw","朝向",ANGLE[state.yaw],2,i->state.yaw=Math.floorMod(state.yaw+i,4),opt);
            button(g,"roster","群侠谱 · 全员试镜",rx,boxY+control*3,rw,control-1,false,
                ()->minecraft.setScreen(new RosterScreen(this,switch(id){case 2->"ma_sanniang";case 7->"hei_xinhu";default->PORT[id].replace("hero_","");})),
                null,"滚轮选人 · 拖动旋转 · E 表情 · A 动作 · Z 特写");
            pair(g,4,"still","定格",()->portrait(id,true),"go","试镜",()->portrait(id,false),true);
        }else if(tab==ARTS){
            var t=PlayerFolio.acts().get(id);
            title(g,row.title(),row.minor()+" · "+t.follow().title(),row.color());
            option(g,"view","视角",VIEW[state.view],0,i->state.view=Math.floorMod(state.view+i,VIEW.length),"只在试放期间借用镜头，结束恢复");
            String add=PlayerPaint.palette()==null?"原招":PlayerPaint.palette().title();
            option(g,"extra","附加",add,1,i->choose(CUES),"前往画谱，给自己的招式加一层效果");
            center(g,"实战由技能触发",rx,boxY+control*2,rw,control,LIGHT);
            button(g,"clear","还原招式配色与画层",rx,boxY+3*control,rw,control-2,false,()->assign(null),null,"移除本地附加画层");
            bottom(g,"在身上试放",()->audition(t,null),"只演示画面 · 不消耗真气，不伤人");
        }else if(tab==CUES){
            var cue=PlayerFolio.cues().get(id);
            title(g,cue.title(),(cue.white()?"白猫":"七侠")+" · "+cue.name(),row.color());
            option(g,"tone","色调",TONE[state.tone],0,i->state.tone=Math.floorMod(state.tone+i,TONE.length),opt);
            option(g,"view","视角",VIEW[state.view],1,i->state.view=Math.floorMod(state.view+i,VIEW.length),"本机预览，结束时恢复");
            button(g,"assign",cue==PlayerPaint.palette()?"已叠加 · 再点卸下":"叠加到我的招式",rx,boxY+2*control,rw,control-2,
                false,()->assign(cue==PlayerPaint.palette()&&PlayerPaint.dye()==tint()?null:cue),null,"创造模式 · 自己下次施招时附加，持续至卸下或退出");
            center(g,"不影响伤害与判定",rx,boxY+3*control,rw,control,LIGHT);
            pair(g,4,"source","原招演示",()->playOriginal(cue),"go","试放",()->audition(null,cue),true);
        }else if(tab==GEAR){
            var s=new ItemStack(gear(q,id,state.grade));
            title(g,row.title(),q==0?"七剑 · "+QixiaConsole.material(state.grade):FILTER[GEAR][q],row.color());
            int span=Math.min(control*2-5,rw/3);
            var pose=g.pose();pose.pushPose();pose.translate(rx+(rw-span)/2,boxY+2,0);pose.scale(span/16f,span/16f,1);
            g.renderItem(s,0,0);pose.popPose();
            if(q==0)option(g,"metal","材质",QixiaConsole.material(state.grade),2,
                i->state.grade=Math.floorMod(state.grade+i,QixiaConsole.GRADES),opt);
            else center(g,fit(s.getHoverName().getString(),rw-3),rx,boxY+2*control,rw,control,GOLD);
            center(g,"放入空栏 · 每次一件",rx,boxY+3*control,rw,control,LIGHT);
            bottom(g,"领取"+FILTER[GEAR][q],()->send(q==0?Action.SWORD:q==1?Action.OUTFIT:Action.PROP,
                q==0?id*QixiaConsole.GRADES+state.grade:id),"仅在自己的背包中添加，不覆盖物品");
        }else{
            title(g,row.title(),row.minor()+" · "+status.place(),0xe4bf72);
            for(int i=0,offset=0;i<3&&offset<INFO[id].length();i++){
                String chunk=font.plainSubstrByWidth(INFO[id].substring(offset),rw-9);
                text(g,chunk,rx+4,boxY+4+i*13,PALE);offset+=chunk.length();
            }
            center(g,id==6?"当前 · "+QUALITY[PlayerPaint.cap()+1]:id==1?"合璧冷却 "+status.cd()+" 秒":
                id==0?"耐力 "+status.stamina()+"%":"",rx,boxY+3*control,rw,control,LIGHT);
            bottom(g,id==6?"切换精度":SERVICE[id],()->service(id),INFO[id]);
        }
    }
    private void page(int d){
        state.offset[tab]=Math.clamp(state.offset[tab]+d*perPage,0,Math.max(0,rows.size()-perPage));
        select(state.selected[tab]+d*perPage);
    }
    @Override public boolean mouseScrolled(double a,double b,double dx,double dy){
        int sign=dy>0?-1:1;
        if(dy==0)return false;
        if(a>=rx){
            for(var it:areas)if(it.inside(a,b)&&it.right!=null){
                (sign>0?it.left:it.right).run();return true;
            }
        }
        if(a<lx)choose(Math.floorMod(tab+sign,HEAD.length));
        else select(state.selected[tab]+sign);
        return true;
    }
    @Override public boolean mouseClicked(double a,double b,int button){
        if(hasSearch()&&query.isMouseOver(a,b)){
            if(button==1){query.setValue("");return true;}
            return super.mouseClicked(a,b,button);
        }
        setFocused(null);query.setFocused(false);
        for(var it:areas){
            if(!it.inside(a,b))continue;
            Runnable run=button==0?it.left:button==1?it.right:null;
            if(run!=null){click();run.run();return true;}
        }
        return false;
    }
    @Override public boolean keyPressed(int key,int scan,int mod){
        if(hasSearch()&&query.isFocused()){
            if(key==GLFW.GLFW_KEY_ESCAPE||key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){
                query.setFocused(false);setFocused(null);return true;
            }
            return super.keyPressed(key,scan,mod);
        }
        if(key>=GLFW.GLFW_KEY_1&&key<=GLFW.GLFW_KEY_7){choose(key-GLFW.GLFW_KEY_1);return true;}
        switch(key){
            case GLFW.GLFW_KEY_LEFT->choose(Math.floorMod(tab-1,HEAD.length));
            case GLFW.GLFW_KEY_RIGHT->choose((tab+1)%HEAD.length);
            case GLFW.GLFW_KEY_UP->select(state.selected[tab]-1);
            case GLFW.GLFW_KEY_DOWN->select(state.selected[tab]+1);
            case GLFW.GLFW_KEY_PAGE_UP->page(-1);
            case GLFW.GLFW_KEY_PAGE_DOWN->page(1);
            case GLFW.GLFW_KEY_HOME->select(0);
            case GLFW.GLFW_KEY_END->select(rows.size()-1);
            case GLFW.GLFW_KEY_ENTER,GLFW.GLFW_KEY_KP_ENTER->{if(main!=null&&entry()!=null){click();main.run();}}
            case GLFW.GLFW_KEY_F->{if(hasSearch()){setFocused(query);query.setFocused(true);query.setHighlightPos(0);}}
            default->{return super.keyPressed(key,scan,mod);}
        }
        return true;
    }
}
