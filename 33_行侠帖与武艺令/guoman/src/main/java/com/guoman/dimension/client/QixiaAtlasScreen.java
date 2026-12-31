package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.QixiaAtlasMenu;
import com.guoman.dimension.volumes.qixia.QixiaAtlasTeleportPayload;
import net.minecraft.resources.ResourceLocation;
import com.guoman.dimension.volumes.qixia.QixiaRingGuide;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** One functional spread. Selection is local until the player explicitly confirms a trip. */
public final class QixiaAtlasScreen extends AbstractContainerScreen<QixiaAtlasMenu> {
    private static final int W=448,H=240,X=12,Y=31,MW=264,MH=184,R=290,RW=145,FIRST=53,ROWS=6,ROW=16;
    private static final int INK=0xff3d3027,SOFT=0xff705a41,VELLUM=0xfff6ebcc,SEAL=0xff922f20,
        JADE=0xff164c46,LINE=0xffc5ac74,GOLD=0xfff7d68b,SEEN=0xffb3620c,FOG=0xff594568;
    private static final ResourceLocation MAP=ResourceLocation.fromNamespaceAndPath("guoman","textures/gui/qixia_jianghu.png");
    private static final String[] FILTER={"全图","可传送","待访"};
    private final List<Integer> rows=new ArrayList<>();
    private int selected=-1,scroll,mode,ox,oy,hover=-1;
    private double scale=1;
    private boolean armed,sent,drag;
    private int armTicks;
    public QixiaAtlasScreen(QixiaAtlasMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);
        imageWidth=W;imageHeight=H;
    }
    @Override protected void init(){
        super.init();
        scale=Math.max(.1,Math.min(1,Math.min((width-12d)/W,(height-12d)/H)));
        leftPos=ox=(int)Math.round((width-W*scale)/2);topPos=oy=(int)Math.round((height-H*scale)/2);
        if(selected<0){
            selected=nearest();
            String focus=com.guoman.dimension.client.journey.Doves.takeMap();
            if(!focus.isEmpty())for(int i=0;i<menu.entries().size();i++){
                if(entry(i).title().equals(focus)){selected=i;break;}
            }
        }
        rebuild();
    }
    private QixiaAtlasMenu.Entry entry(int i){return menu.entries().get(i);}
    private boolean open(int i){return menu.creative()||menu.unlocked(entry(i).ring());}
    private boolean lit(int i){return menu.creative()||entry(i).seen();}
    private boolean ready(int i){return open(i)&&lit(i)&&(menu.inDimension()||menu.creative());}
    private int tint(int i){return !open(i)?FOG:lit(i)?SEEN:SOFT;}
    private int dx(int i){return entry(i).cx()-(menu.inDimension()?menu.playerX():com.guoman.dimension.volumes.qixia.QixiaDimension.ANCHORS[0].getX());}
    private int dz(int i){return entry(i).cz()-(menu.inDimension()?menu.playerZ():com.guoman.dimension.volumes.qixia.QixiaDimension.ANCHORS[0].getZ());}
    private int distance(int i){return (int)Math.round(Math.hypot(dx(i),dz(i)));}
    private String direction(int i){
        if(distance(i)<4)return "当前";
        return new String[]{"东","东南","南","西南","西","西北","北","东北"}[Math.floorMod((int)Math.round(Math.atan2(dz(i),dx(i))*4/Math.PI),8)];
    }
    private int nearest(){
        int best=-1,score=Integer.MAX_VALUE;
        for(int i=0;i<menu.entries().size();i++){
            int d=distance(i)+(!open(i)?50000:0)+(entry(i).ring()==0?12000:0);
            if(d<score){best=i;score=d;}
        }
        return best;
    }
    private void rebuild(){
        rows.clear();
        for(int i=0;i<menu.entries().size();i++)if(mode==0||(mode==1?ready(i):!lit(i)))rows.add(i);
        rows.sort(java.util.Comparator.comparingInt(this::distance));
        if(!rows.contains(selected))selected=rows.isEmpty()?-1:rows.getFirst();
        reveal();armed=false;
    }
    private int maxScroll(){return Math.max(0,rows.size()-ROWS);}
    private void reveal(){scroll=Math.clamp(rows.indexOf(selected)-2,0,maxScroll());}
    private int localX(double x){return (int)Math.floor((x-ox)/scale);}
    private int localY(double y){return (int)Math.floor((y-oy)/scale);}
    private static int px(int x){return X+MW/2+(int)Math.round(MW*x/7680d);}
    private static int pz(int z){return Y+MH/2+(int)Math.round(MH*z/4300d);}
    private int x(int i){return px(entry(i).cx());}
    private int y(int i){return pz(entry(i).cz());}
    private static boolean inside(int x,int y,int a,int b,int w,int h){return x>=a&&x<a+w&&y>=b&&y<b+h;}
    private int hit(int mx,int my){
        if(inside(mx,my,R,FIRST,RW-5,ROWS*ROW)){
            int j=scroll+(my-FIRST)/ROW;
            return j<rows.size()?rows.get(j):-1;
        }
        if(!inside(mx,my,X,Y,MW,MH))return -1;
        int best=-1;double min=7;
        for(int i=0;i<menu.entries().size();i++){
            double d=Math.hypot(mx-x(i),my-y(i));
            if(d<min){min=d;best=i;}
        }
        return best;
    }
    private void fill(GuiGraphics g,int x,int y,int w,int h,int color){g.fill(x,y,x+w,y+h,color);}
    private void box(GuiGraphics g,int x,int y,int w,int h,int color){
        fill(g,x,y,w,1,color);fill(g,x,y+h-1,w,1,color);fill(g,x,y,1,h,color);fill(g,x+w-1,y,1,h,color);
    }
    private void text(GuiGraphics g,String s,int x,int y,int color){g.drawString(font,s,x,y,color,false);}
    private void middle(GuiGraphics g,String s,int x,int y,int color){text(g,s,x-font.width(s)/2,y,color);}
    private void end(GuiGraphics g,String s,int right,int y,int color){text(g,s,right-font.width(s),y,color);}
    private void mark(GuiGraphics g,int x,int y,int r,int color){
        for(int i=-r;i<=r;i++)fill(g,x-r+Math.abs(i),y+i,2*(r-Math.abs(i))+1,1,color);
    }
    private void label(GuiGraphics g,int i,int col){
        String name=entry(i).title();int w=font.width(name)+10;
        int a=Math.clamp(x(i)-w/2,X+2,X+MW-w-2),b=y(i)<Y+23?y(i)+9:y(i)-23;
        fill(g,a,b,w,14,col);fill(g,a,b,2,14,GOLD);middle(g,name,a+w/2,b+3,VELLUM);
    }
    private long waitSeconds(){
        if(minecraft==null||minecraft.level==null)return 0;
        return Math.max(0,(menu.readyAt()-minecraft.level.getGameTime()+19)/20);
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
        int mx=localX(mouseX),my=localY(mouseY);hover=hit(mx,my);
        var pose=g.pose();pose.pushPose();pose.translate(ox,oy,0);pose.scale((float)scale,(float)scale,1);
        fill(g,3,4,W,H,0x880e1210);fill(g,0,0,W,H,0xff29201b);box(g,2,2,W-4,H-4,LINE);
        fill(g,5,5,W-10,H-10,VELLUM);fill(g,6,6,W-12,20,JADE);
        text(g,"七剑山河图",14,12,GOLD);text(g," / ",67,12,0xff91b7aa);
        text(g,menu.inDimension()?QixiaRingGuide.RING_NAME[menu.playerRing()]+"  ·  第 "+(menu.chapter()+1)+" 章":"境外览图",84,12,VELLUM);
        int seen=(int)menu.entries().stream().filter(QixiaAtlasMenu.Entry::seen).count();
        end(g,"足迹  "+seen+" / "+menu.entries().size(),274,12,GOLD);
        text(g,"地名录",R,12,VELLUM);end(g,"按距离排序",R+RW,12,0xffc2d8c8);
        box(g,X-1,Y-1,MW+2,MH+2,0xff997544);
        g.blit(MAP,X,Y,MW,MH,0f,0f,1056,736,1056,736);
        text(g,"北",X+MW-18,Y+26,SEAL);
        for(int i=0;i<menu.entries().size();i++){
            if(entry(i).ring()==0 && i!=selected && i!=hover)continue;
            mark(g,x(i),y(i),4,0xfffef0ca);mark(g,x(i),y(i),3,tint(i));
            if(lit(i))mark(g,x(i),y(i),1,VELLUM);
        }
        if(menu.inDimension()){
            int x=Math.clamp(px(menu.playerX()),X+5,X+MW-6),y=Math.clamp(pz(menu.playerZ()),Y+5,Y+MH-6);
            mark(g,x,y,5,0xfffcf4dc);mark(g,x,y,4,0xff07577a);mark(g,x,y,1,0xffffffff);
        }
        if(selected>=0)box(g,x(selected)-6,y(selected)-6,13,13,SEAL);
        if(hover>=0)label(g,hover,JADE);else if(selected>=0)label(g,selected,SEAL);
        int[] colors={0xff07577a,SEEN,SOFT,FOG};String[] names={"我","已踏足","未至","雾障"};
        for(int j=0;j<4;j++){int xx=X+5+j*49;mark(g,xx,225,3,colors[j]);text(g,names[j],xx+7,221,INK);}
        if(menu.inDimension()){
            fill(g,205,218,71,14,armed?SEAL:inside(mx,my,205,218,71,14)?JADE:0xffd8c399);
            middle(g,armed?"确认回程":"回到来处",240,221,armed||inside(mx,my,205,218,71,14)?VELLUM:INK);
        }
        fill(g,282,30,1,201,LINE);
        for(int j=0;j<3;j++){
            boolean on=mode==j;int xx=R+j*49;
            fill(g,xx,31,47,17,on?JADE:inside(mx,my,xx,31,47,17)?0xffe1c68e:0xffeddcb7);
            middle(g,FILTER[j],xx+23,36,on?VELLUM:INK);
        }
        if(rows.isEmpty())middle(g,mode==1?"暂无可传送的地点":"已访遍山河",R+RW/2,95,SOFT);
        for(int j=0;j<ROWS && scroll+j<rows.size();j++){
            int i=rows.get(scroll+j),yy=FIRST+j*ROW;
            if(i==selected||i==hover)fill(g,R,yy,RW-6,15,i==selected?0xffc7d9bf:0xffebd7ad);
            if(i==selected)fill(g,R,yy,2,15,JADE);
            mark(g,R+8,yy+7,3,tint(i));text(g,entry(i).title(),R+16,yy+4,i==selected?JADE:INK);
            end(g,(open(i)?distance(i)+" 格":"雾障"),R+RW-11,yy+4,!open(i)?FOG:SOFT);
        }
        if(maxScroll()>0){
            int height=ROWS*ROW,thumb=height*ROWS/rows.size();
            fill(g,R+RW-3,FIRST,3,height,0xffdbc9a3);
            fill(g,R+RW-3,FIRST+(height-thumb)*scroll/maxScroll(),3,thumb,JADE);
        }
        fill(g,R,153,RW,1,LINE);
        if(selected>=0){
            int i=selected;var e=entry(i);
            text(g,e.title(),R,156,SEAL);end(g,QixiaRingGuide.RING_NAME[e.ring()],R+RW,156,SOFT);
            String duty=menu.occupants(e.path());
            text(g,font.plainSubstrByWidth(duty,RW),R,167,JADE);
            text(g,(menu.inDimension()?"向":"距火枫林  ")+direction(i)+"  "+distance(i)+" 格",R,178,INK);
            String reason=!open(i)?"完成第 "+QixiaRingGuide.RING_CHAPTER_GATE[e.ring()]+" 章后开放":
                !menu.inDimension()&&!menu.creative()?"进入七侠次元后可传送":!lit(i)?"先亲自抵达此处":menu.creative()?"创造模式 · 可直达":"已踏足 · 可直达";
            text(g,reason,R,189,ready(i)?JADE:SOFT);
        }
        boolean active=selected>=0 && ready(selected) && waitSeconds()==0 && !sent;
        fill(g,R,201,RW,19,active?(inside(mx,my,R,201,RW,19)?0xffb24529:SEAL):0xffcfbf9b);
        middle(g,waitSeconds()>0?"歇脚 "+waitSeconds()+" 秒":active?"踏 云 前 往":"暂不可前往",R+RW/2,207,active?VELLUM:INK);
        middle(g,"↑↓ 选点   回车前往   M 筛选",R+RW/2,224,SOFT);
        pose.popPose();
    }
    private void send(String path){
        if(sent||waitSeconds()>0||minecraft==null||minecraft.player==null||menu.containerId<0)return;
        sent=true;
        PacketDistributor.sendToServer(new QixiaAtlasTeleportPayload(path));
        minecraft.player.closeContainer();
    }
    private void travel(){if(selected>=0&&ready(selected))send(entry(selected).path());}
    private void pick(int i){
        if(i<0)return;
        selected=i;
        if(!rows.contains(i)){mode=0;rebuild();}
        if(rows.indexOf(i)<scroll||rows.indexOf(i)>=scroll+ROWS)reveal();
    }
    private void seek(int y){
        int h=ROW*ROWS,t=h*ROWS/Math.max(ROWS,rows.size());
        scroll=Math.clamp((int)Math.round((y-FIRST-t*.5)*maxScroll()/Math.max(1,h-t)),0,maxScroll());
    }
    @Override public boolean mouseClicked(double x,double y,int b){
        int u=localX(x),v=localY(y);
        if(b==1){armed=false;return true;}
        if(b!=0)return false;
        if(menu.inDimension() && inside(u,v,205,218,71,14)){
            if(armed)send("return_home");else{armed=true;armTicks=60;}
            return true;
        }
        armed=false;
        if(inside(u,v,R,201,RW,19)){travel();return true;}
        if(inside(u,v,R,31,RW,17)){mode=(u-R)/49;rebuild();return true;}
        if(inside(u,v,R+RW-5,FIRST,7,ROWS*ROW)){drag=true;seek(v);return true;}
        pick(hit(u,v));return true;
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(drag){seek(localY(y));return true;}
        return super.mouseDragged(x,y,button,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int button){drag=false;return super.mouseReleased(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        scroll=Math.clamp(scroll-(int)Math.signum(dy),0,maxScroll());return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        armed=false;
        if(key==77||key==258){mode=(mode+1)%3;rebuild();return true;}
        if(key==257||key==335){travel();return true;}
        if((key==265||key==264||key==266||key==267)&&!rows.isEmpty()){
            int delta=key==265?-1:key==264?1:key==266?-ROWS:ROWS;
            pick(rows.get(Math.clamp(rows.indexOf(selected)+delta,0,rows.size()-1)));
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override protected void containerTick(){super.containerTick();if(armed&&--armTicks<=0)armed=false;}
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){}
    @Override public boolean isPauseScreen(){return false;}
    public QixiaAtlasMenu atlas(){return menu;}
    public String selectedTitle(){return selected>=0?entry(selected).title():"";}
    public int pageIndex(){return 0;}
}
