package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaJournal.Page;
import com.guoman.dimension.client.wuyi.ManualClient;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;

/** UIs consume immutable player snapshots. Re-reading dialogue and turning a page have no world effect. */
public final class JournalScreen extends Screen {
    private static final int INK=0xff163b3b, JADE=0xff116054, GOLD=0xffe8c783,
            RED=0xffa33b2c, SOFT=0xff46615b, PAPER=0xfffff7df;
    private static final ResourceLocation BACK=ResourceLocation.fromNamespaceAndPath("guoman","textures/gui/journal/paper.png");
    private final String name,line;
    private Page data;
    private int focus,page,offset;
    private boolean dialogue;
    private Mob model;
    private int loaded=-1;
    private final List<Hit> hits=new ArrayList<>();
    private record Hit(int x,int y,int w,int h,boolean active,Runnable press){
        boolean contains(double a,double b){return a>=x && b>=y && a<x+w && b<y+h;}
    }
    private int mx,my;
    private boolean keyboard=true;
    public JournalScreen(Page data,String speaker,String text,boolean startTalk) {
        super(Component.literal("江湖志"));
        this.data=data;
        name=speaker;line=text;dialogue=startTalk;
    }
    public void sync(Page p){data=p;}
    @Override public boolean isPauseScreen(){return false;}

    private void text(GuiGraphics g,String s,int x,int y,int color){
        g.drawString(font,s,x,y,color,false);
    }
    private void center(GuiGraphics g,String s,int x,int y,int color){
        text(g,s,x-font.width(s)/2,y,color);
    }
    private String fit(String s,int max){
        return font.width(s)<=max?s:font.plainSubstrByWidth(s,Math.max(1,max-10))+"…";
    }
    private void frame(GuiGraphics g,int x,int y,int w,int h,int col){
        g.fill(x,y,x+w,y+1,col);g.fill(x,y+h-1,x+w,y+h,col);
        g.fill(x,y,x+1,y+h,col);g.fill(x+w-1,y,x+w,y+h,col);
    }
    private void panel(GuiGraphics g,int x,int y,int w,int h){
        g.fill(x-4,y+3,x+w+4,y+h+6,0x77051016);
        g.fill(x-3,y-3,x+w+3,y+h+3,INK);
        g.blit(BACK,x,y,w,h,0,0,1024,512,1024,512);
        frame(g,x,y,w,h,0xffcca662);frame(g,x+3,y+3,w-6,h-6,0x80896938);
        for(int l:new int[]{x-5,x+w-1}){
            g.fill(l,y-5,l+6,y+h+5,0xff54392b);
            g.fill(l+2,y-4,l+4,y+h+4,0xff9a6943);
            for(int k:new int[]{y-5,y+h-1})g.fill(l,k,l+6,k+6,GOLD);
        }
    }
    private void button(GuiGraphics g,int x,int y,int w,int h,String label,boolean sel,boolean enabled,Runnable action){
        Hit hit=new Hit(x,y,w,h,enabled,action);
        boolean active=enabled && (keyboard?focus==hits.size():hit.contains(mx,my));
        hits.add(hit);
        int fill=!enabled?0xa9d4cfb9:active?0xff2b7166:sel?JADE:0xedf9f1d9;
        g.fill(x,y,x+w,y+h,fill);
        frame(g,x,y,w,h,active?GOLD:sel?0xff367d69:0xffbfaa7b);
        if(active)g.fill(x+2,y+4,x+4,y+h-4,GOLD);
        center(g,fit(label,w-8),x+w/2,y+(h-8)/2,!enabled?0xff586358:sel||active?PAPER:INK);
    }
    private void reset(){focus=0;offset=0;hits.clear();}
    private int lastPages=1;
    private void pageTo(int n){
        int next=Math.clamp(n,0,Math.max(0,lastPages-1));
        if(next!=page)RiverMusic.page();
        page=next;
    }
    private void talk(){dialogue=true;page=0;reset();}
    @Override public void renderBackground(GuiGraphics g,int x,int y,float delta){}
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float delta) {
        mx=mouseX;my=mouseY;hits.clear();
        int w=Math.min(420,width-24),h=Math.min(254,height-20);
        int x=(width-w)/2, y=(height-h)/2;
        if(dialogue){drawTalk(g);return;}
        g.fill(0,0,width,height,0x89102428);
        panel(g,x,y,w,h);
        g.fill(x+4,y+4,x+w-4,y+33,INK);
        g.fill(x+11,y+9,x+29,y+27,RED);
        center(g,"卷",x+20,y+14,PAPER);
        text(g,"江 湖 志",x+36,y+14,GOLD);
        button(g,x+w-175,y+8,65,21,"行侠帖",true,true,com.guoman.dimension.client.journey.Doves::open);
        button(g,x+w-105,y+8,66,21,"武艺令",true,ManualClient.present(),()->ManualClient.open(false));
        button(g,x+w-32,y+8,21,21,"×",false,true,this::onClose);
        story(g,x,y,w,h);
    }
    private void story(GuiGraphics g,int x,int y,int w,int h){
        String title=(data.identity().isEmpty()?"序章":data.chapter()<8?"第 "+(data.chapter()+1)+" 章":"终章")+"    "+data.title();
        text(g,title,x+15,y+44,RED);
        var me=QixiaIdentity.byName(data.identity());
        String stats=(me==null?"未选身份":me.cn())+"    声望 "+data.reputation();
        text(g,stats,x+w-15-font.width(stats),y+44,JADE);
        g.fill(x+14,y+58,x+w-14,y+59,0xffbfa978);
        List<String> rows=new ArrayList<>();
        for(var s:wrap(data.brief(),w-35))rows.add("b"+s);
        rows.add(" ");
        for(var goal:data.goals()){
            String label=goal.label()+"   "+goal.now()+" / "+goal.need();
            var ls=wrap(label,w-52);
            for(int i=0;i<ls.size();i++)rows.add((i>0?" ":goal.done()?"y":"n")+ls.get(i));
        }
        int step=h<224?14:16;
        int visible=(h-103)/step;
        int max=Math.max(0,rows.size()-visible);
        offset=Math.clamp(offset,0,max);
        for(int i=offset;i<Math.min(rows.size(),offset+visible);i++){
            int yy=y+66+(i-offset)*step;
            String s=rows.get(i);char type=s.charAt(0);
            if(type=='y'||type=='n'){
                g.fill(x+15,yy-2,x+w-15,yy+step-3,0x99fff5d9);
                frame(g,x+18,yy,9,9,type=='y'?JADE:RED);
                if(type=='y')g.fill(x+20,yy+2,x+25,yy+7,JADE);
            }
            text(g,s.substring(1),x+(type=='b'?16:32),yy,type=='y'?JADE:type=='b'?SOFT:INK);
        }
        if(max>0)text(g,(offset+1)+"/"+(max+1),x+w-42,y+h-45,INK);
        int b=(w-36)/3,by=y+h-31;
        button(g,x+14,by,b,21,JournalClient.tracking()?"取消追踪":"追踪主线",true,!data.goals().isEmpty(),JournalClient::toggle);
        button(g,x+18+b,by,b,21,"重读对话",false,!line.isEmpty(),this::talk);
        button(g,x+22+2*b,by,b,21,"合上书卷",false,true,this::onClose);
    }
    private List<String> wrap(String s,int w){
        var result=new ArrayList<String>();
        for(String part:s.split("\n")){
            while(!part.isEmpty()){
                String row=font.plainSubstrByWidth(part,w);
                if(row.isEmpty())row=part.substring(0,1);
                result.add(row);part=part.substring(row.length());
            }
        }
        return result;
    }
    private void avatar(GuiGraphics g,int id,int cx,int bottom,float scale,float angle){
        if(id<0 || minecraft.level==null)return;
        if(model==null || loaded!=id || model.level()!=minecraft.level){
            loaded=id;
            model=QixiaHeroEntities.type(QixiaIdentity.values()[id]).create(minecraft.level);
        }
        if(model==null)return;
        model.tickCount=minecraft.player==null?0:minecraft.player.tickCount;
        model.yBodyRotO=model.yBodyRot=model.yHeadRotO=model.yHeadRot=model.yRotO=angle;
        model.setYRot(angle);
        InventoryScreen.renderEntityInInventory(g,cx,bottom,scale,new Vector3f(),
                new Quaternionf().rotateZ((float)Math.PI),new Quaternionf(),model);
    }
    private void drawTalk(GuiGraphics g){
        int w=Math.min(390,width-24),h=118,x=(width-w)/2,y=height-h-14;
        g.fill(0,0,width,height,0x42142d35);
        panel(g,x,y,w,h);
        var id=QixiaIdentity.byName(name);
        int tx=x+84;int available=w-100;
        var rows=wrap(line,available);
        int pages=Math.max(1,(rows.size()+2)/3);
        lastPages=pages;page=Math.min(page,pages-1);
        g.fill(tx-4,y+10,x+w-12,y+31,INK);
        text(g,id==null?"故人":id.cn(),tx+4,y+16,GOLD);
        String label=(page+1)+" / "+pages;
        text(g,label,x+w-20-font.width(label),y+16,PAPER);
        for(int i=0;i<3 && page*3+i<rows.size();i++) text(g,rows.get(page*3+i),tx,y+40+14*i,INK);
        int bw=(available-8)/3,by=y+86;
        boolean teach=ManualClient.present()&&id!=null;
        if(page+1<pages)button(g,tx,by,bw,21,"下一页",true,true,()->pageTo(page+1));
        else if(teach)button(g,tx,by,bw,21,"请教武艺",true,true,()->ManualClient.open(true));
        else button(g,tx,by,bw,21,"重读",false,true,()->pageTo(0));
        button(g,tx+bw+4,by,bw,21,"江湖志",false,true,()->{dialogue=false;reset();});
        button(g,tx+2*bw+8,by,bw,21,"告辞",false,true,this::onClose);
        if(id!=null)avatar(g,id.ordinal(),x+43,y+107,43,165);
    }
    private void move(int d){
        int n=hits.size();if(n==0)return;
        for(int i=0;i<n;i++){focus=Math.floorMod(focus+d,n);if(hits.get(focus).active())return;}
    }
    @Override public void mouseMoved(double x,double y) {
        keyboard=false;
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return false;
        keyboard=false;
        for(int i=0;i<hits.size();i++){
            Hit hit=hits.get(i);
            if(hit.active() && hit.contains(x,y)){focus=i;hit.press.run();return true;}
        }
        return false;
    }
    @Override public boolean mouseScrolled(double x,double y,double ax,double ay){
        int d=ay<0?1:-1;
        if(dialogue)pageTo(page+d);
        else offset=Math.max(0,offset+d);
        return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        keyboard=true;
        if(key==GLFW.GLFW_KEY_ESCAPE||JournalClient.KEY.matches(key,scan)){onClose();return true;}
        if(key==GLFW.GLFW_KEY_TAB){move((mods&1)!=0?-1:1);return true;}
        if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER||key==GLFW.GLFW_KEY_SPACE){
            if(focus>=0 && focus<hits.size() && hits.get(focus).active())hits.get(focus).press.run();
            return true;
        }
        boolean horizontal=key==GLFW.GLFW_KEY_LEFT || key==GLFW.GLFW_KEY_RIGHT;
        int d=key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_UP?-1:1;
        if(horizontal || key==GLFW.GLFW_KEY_UP || key==GLFW.GLFW_KEY_DOWN){
            if(horizontal && dialogue)pageTo(page+d);
            else move(d);
            return true;
        }
        if(key==GLFW.GLFW_KEY_PAGE_DOWN||key==GLFW.GLFW_KEY_PAGE_UP){
            offset=Math.max(0,offset+(key==GLFW.GLFW_KEY_PAGE_DOWN?3:-3));return true;
        }
        return super.keyPressed(key,scan,mods);
    }
}
