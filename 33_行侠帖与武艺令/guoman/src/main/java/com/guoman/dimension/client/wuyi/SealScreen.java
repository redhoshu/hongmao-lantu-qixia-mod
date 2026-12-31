package com.guoman.dimension.client.wuyi;

import com.guoman.dimension.client.QixiaSkillKey;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.wuyi.*;
import com.guoman.dimension.volumes.qixia.wuyi.Letters.Page;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.*;
import static com.guoman.dimension.client.wuyi.ManualClient.*;
import static com.guoman.dimension.volumes.qixia.wuyi.Letters.*;

/** The catalogue and the seven sockets are views of a server snapshot, never item inventories. */
public final class SealScreen extends Screen {
    public static final int W=432,H=260;
    private static final int GOLD=0xffffd480,WHITE=0xfffcf2d8,SOFT=0xffbfddd2,INK=0xff193636,
            CINNABAR=0xff943923,TEAL=0xff1b655d,BRASS=0xffb78b52;
    private static final ResourceLocation PAPER=ResourceLocation.fromNamespaceAndPath("guoman","textures/gui/wuyi/river_paper.png");
    private static final int CAP=15;
    private Page data;
    private final String teacher;
    private int school=-1,filter,page,since,grabX,grabY,origin=-1;
    private Art pick,grab,hover;
    private List<Art> shown=List.of();
    private boolean moved;
    private String flash="";
    private float scale;
    private int left,top,xm,ym;
    private record Hit(int x,int y,int w,int h,Runnable act){
        boolean at(double a,double b){return a>=x&&b>=y&&a<x+w&&b<y+h;}
    }
    private final List<Hit> hits=new ArrayList<>();
    public SealScreen(Page p){
        super(Component.literal("武艺令"));
        data=p;teacher=p.teacher();
        if(!teacher.isEmpty())school=Art.TEACHERS.indexOf(teacher);
        else if(!data.learned().isEmpty()){filter=1;pick=p.get(p.chosen());}
        rebuild(true);
    }
    public void update(Page p){
        data=p;
        if(!p.message().isBlank())notice(p.message());
        rebuild(false);
    }
    private void notice(String s){flash=s;since=65;}
    private void rebuild(boolean follow){
        shown=Art.ALL.stream().filter(a->school<0||a.teacher().equals(Art.TEACHERS.get(school)))
                .filter(a->filter==0||filter==1&&data.knows(a)||filter==2&&a.passive()).toList();
        if(follow)page=Math.max(0,shown.indexOf(pick))/CAP;
        page=Math.clamp(page,0,pages()-1);
        if(pick==null||!shown.contains(pick)||shown.indexOf(pick)/CAP!=page)pick=shown.isEmpty()?null:shown.get(page*CAP);
    }
    private int pages(){return Math.max(1,(shown.size()+CAP-1)/CAP);}
    private void flip(int delta){
        page=Math.floorMod(page+delta,pages());rebuild(false);click();
    }
    private void nextSchool(int d){
        if(!teacher.isEmpty())return;
        school=Math.floorMod(school+1+d,Art.TEACHERS.size()+1)-1;
        pick=null;page=0;rebuild(true);
    }
    private int find(Art a){
        if(a==null)return -1;
        for(int i=0;i<Manual.SIZE;i++)if(data.get(i)==a)return i;
        return -1;
    }
    private void mainAction(Art a){
        if(a==null)return;
        if(!data.knows(a)){
            if(teacher.equals(a.teacher()))request(TEACH,a,-1);
            else notice("请持令右键「"+a.teacher()+"」当面求教。");
            return;
        }
        if(find(a)>=0){request(a.passive()?CLEAR:PICK,null,find(a));return;}
        for(int i=0;i<Manual.SIZE;i++)if(data.get(i)==null){request(BIND,a,i);return;}
        notice("七格已满，拖到指定格可替换。");
    }
    @Override protected void init(){
        float margin=Math.min((width-8f)/W,(height-8f)/H);
        scale=margin>=1.5?Math.min(2f,(float)Math.floor(margin*2)/2):Math.min(1,margin);
        left=Math.round((width-W*scale)/2);top=Math.round((height-H*scale)/2);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics g,int x,int y,float p){}
    @Override public void tick(){if(since>0)since--;}
    private void click(){if(minecraft.player!=null)minecraft.player.playSound(SoundEvents.BOOK_PAGE_TURN,.32f,1.35f);}
    private void text(GuiGraphics g,String s,int x,int y,int col){g.drawString(font,s,x,y,col,false);}
    private void mid(GuiGraphics g,String s,int x,int y,int col){text(g,s,x-font.width(s)/2,y,col);}
    private String fit(String s,int w){return font.width(s)<=w?s:font.plainSubstrByWidth(s,w-10)+"…";}
    private void button(GuiGraphics g,int x,int y,int w,int h,String label,boolean active,boolean paper,Runnable action){
        Hit hit=new Hit(x,y,w,h,action);
        hits.add(hit);
        boolean over=hit.at(xm,ym)&&!moved;
        int shade=over?0xffa04932:active?TEAL:paper?0x4fead19b:0x99122d33;
        g.fill(x,y,x+w,y+h,shade);
        g.renderOutline(x,y,w,h,over?0xffffda86:active?0xff85c4ad:paper?0xffc7a771:0xff987849);
        mid(g,fit(label,w-4),x+w/2,y+(h-8)/2,over||active?WHITE:paper?INK:GOLD);
    }
    private int cell(int a,int b){
        int col=(a-15)/44,row=(b-60)/41;
        if(a<15||a>=235||b<60||b>=183||(a-15)%44>42)return -1;
        int i=page*CAP+row*5+col;
        return i<shown.size()?i:-1;
    }
    private int socket(int a,int b){
        if(a<60||a>=60+7*39||b<207||b>=241||(a-60)%39>=35)return -1;
        return (a-60)/39;
    }
    private String small(Art a){
        String s=a.name().replace("·变","").replace("黑心煞掌·摧心","煞掌").replace("毒术与药理","药理");
        return font.plainSubstrByWidth(s,42);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float delta){
        xm=(int)((mx-left)/scale);ym=(int)((my-top)/scale);
        hits.clear();hover=null;
        g.fill(0,0,width,height,0x99061a21);
        g.pose().pushPose();
        g.pose().translate(left,top,0);
        g.pose().scale(scale,scale,1);
        g.blit(PAPER,0,0,W,H,0f,0f,864,520,864,520);
        g.renderItem(QixiaItems.WUYI.get().getDefaultInstance(),14,10);
        text(g,"武 艺 令",35,14,GOLD);
        text(g,teacher.isEmpty()?"随 身 武 谱":"问 艺  ·  "+teacher,94,14,WHITE);
        text(g,"经验 "+data.levels()+" 级",198,14,SOFT);
        text(g,"真气 "+data.qi()+"/"+data.cap(),264,14,SOFT);
        button(g,340,9,54,19,data.worn()?"取下令牌":"佩戴令牌",!data.worn(),false,()->request(data.worn()?REMOVE:WEAR,null,-1));
        button(g,399,9,20,19,"×",false,false,this::onClose);
        if(teacher.isEmpty()){
            button(g,14,40,17,16,"‹",false,true,()->nextSchool(-1));
            mid(g,school<0?"全部师承":Art.TEACHERS.get(school),58,44,CINNABAR);
            button(g,85,40,17,16,"›",false,true,()->nextSchool(1));
        }else mid(g,teacher+"  ·  传艺",58,44,CINNABAR);
        String[] labels={"全部","已学","心法"};
        for(int i=0;i<3;i++){
            int n=i;
            button(g,113+i*40,40,38,16,labels[i],filter==i,true,()->{filter=n;pick=null;rebuild(true);});
        }
        int cell=cell(xm,ym);
        for(int j=0;j<CAP&&page*CAP+j<shown.size();j++){
            int n=page*CAP+j,x=15+j%5*44,y=60+j/5*41;
            Art a=shown.get(n);
            boolean learned=data.knows(a),selected=pick==a,over=cell==n&&!moved;
            if(over)hover=a;
            if(selected||over){
                g.fill(x,y,x+43,y+40,selected?0x42bc7830:0x22b05835);
                g.renderOutline(x,y,43,40,over?CINNABAR:0xffb18240);
            }
            icon(g,a,x+8,y+1,27);
            if(!learned){
                g.fill(x+9,y+2,x+34,y+27,0x5223242b);
                g.fill(x+28,y+20,x+36,y+27,0xff443329);
                g.renderOutline(x+29,y+16,6,7,0xff443329);
                g.fill(x+31,y+22,x+33,y+25,GOLD);
            }else if(find(a)>=0){
                g.fill(x+28,y+17,x+38,y+28,TEAL);
                mid(g,""+(1+find(a)),x+33,y+19,WHITE);
            }
            if(a.name().endsWith("·变")){
                g.fill(x+1,y+2,x+12,y+14,CINNABAR);
                mid(g,"变",x+6,y+4,WHITE);
            }
            mid(g,small(a),x+21,y+29,selected?CINNABAR:learned?INK:0xff655744);
        }
        if(shown.isEmpty()){
            mid(g,"卷中尚无所录",124,111,INK);
            mid(g,"向师父请教后再来看看",124,126,TEAL);
        }
        if(pages()>1){
            button(g,14,184,30,13,"上页",false,true,()->flip(-1));
            button(g,204,184,30,13,"下页",false,true,()->flip(1));
        }
        mid(g,"第 "+(page+1)+" / "+pages()+" 页    "+shown.size()+" 门",124,186,INK);
        int hovered=socket(xm,ym);
        if(hovered>=0&&grab==null)hover=data.get(hovered);
        Art focus=grab!=null?grab:pick;
        if(focus!=null)detail(g,focus);
        else{
            mid(g,"寻 师 问 艺",334,89,GOLD);
            mid(g,"持令右键师父，或佩令后",334,112,WHITE);
            mid(g,"双手留空，潜行右键请教。",334,126,WHITE);
        }
        text(g,"七 式",19,213,GOLD);
        text(g,data.worn()?"已佩戴":"未佩戴",15,227,data.worn()?SOFT:0xffff9b79);
        for(int i=0;i<Manual.SIZE;i++){
            Art a=data.get(i);
            int x=60+39*i;
            boolean on=i==data.chosen()&&a!=null&&!a.passive();
            g.fill(x,207,x+35,241,hovered==i?0xff33675e:on?0xff6a4828:0xff102328);
            g.renderOutline(x,207,35,34,hovered==i?WHITE:on?GOLD:0xff807357);
            if(on)g.renderOutline(x+1,208,33,32,0xffca9548);
            if(a!=null)icon(g,a,x+5,211,26);
            if(a==null)mid(g,"+",x+17,220,0xff73908a);
            g.fill(x+1,208,x+9,218,0xdd12292b);
            text(g,String.valueOf(i+1),x+2,209,on?GOLD:WHITE);
        }
        if(focus!=null&&find(focus)>=0)
            button(g,340,213,76,22,"卸下此招",false,false,()->request(CLEAR,null,find(focus)));
        else{
            mid(g,"主动与心法",379,213,SOFT);
            mid(g,"共 用 七 格",379,226,GOLD);
        }
        String tip=since>0?flash:moved?"拖至目标格替换，格间拖动可互换":"拖动已学武艺入格    ·    左键选招    右键卸下    1 至 7 切换    ·    "+QixiaSkillKey.label()+" 出招";
        if(hover!=null&&!moved&&since==0)tip=hover.teacher()+"  ·  "+hover.name()+"    "+(data.knows(hover)?"拖动配招":"单击查看详情");
        mid(g,fit(tip,416),216,244,since>0?GOLD:SOFT);
        if(grab!=null&&moved){
            g.pose().translate(0,0,260);
            icon(g,grab,xm-16,ym-16,32);
        }
        g.pose().popPose();
    }
    private void detail(GuiGraphics g,Art a){
        boolean known=data.knows(a);
        icon(g,a,254,43,39);
        text(g,fit(a.name(),118),300,48,GOLD);
        text(g,a.teacher()+"  ·  "+(a.passive()?"心法":a.charge()?"蓄力":"招式"),300,64,SOFT);
        g.fill(256,86,413,87,0x9bbf9a59);
        String need=a.weapon();
        if(!a.passive()&&a.move()!=null&&a.move().weapon().startsWith("sword:")&&a.rank()>2)
            need+=" · "+switch(a.rank()){case 3->"石";case 4->"铁";case 5->"金";default->"钻石";}+"阶以上";
        text(g,fit(need,158),256,93,WHITE);
        String stats;
        if(a.passive())stats=a.recovery()==0?"常驻   ·   佩戴并装配生效":"自动触发    间隔 "+(a.recovery()/20)+" 秒";
        else{
            String dmg=a.power()>0?String.format(Locale.ROOT,"威力 %.1f",data.power(a)):"辅 助";
            float cd=Math.round(a.recovery()*(1-data.training(a)*.01f))/20f;
            stats=dmg+"  气 "+data.cost(a)+String.format(Locale.ROOT,"  冷却 %.1f秒",cd);
        }
        text(g,fit(stats,159),256,107,GOLD);
        var lines=font.split(Component.literal(a.description()),159);
        for(int i=0;i<Math.min(lines.size(),3);i++)g.drawString(font,lines.get(i),256,122+i*11,WHITE,false);
        boolean fire=a.id().startsWith("huowu.");
        String state=fire?"火舞心法  "+data.layers()+" / 10 层":known?
                a.passive()?"心法已学会":"熟练 "+data.training(a)+" / 100":
                a.tuition()>0?"请教耗费 "+a.tuition()+" 级经验":"入门招式  ·  无需经验";
        if(!known&&minecraft.player.isCreative())state="创造模式  ·  不耗经验";
        text(g,state,256,158,fire&&data.layers()<10?0xffffa073:SOFT);
        String action=known?(find(a)<0?"装入空位":a.passive()?"卸下心法":find(a)==data.chosen()?"当前招式":"选为当前招式"):
                teacher.equals(a.teacher())?"请教此招":"向"+a.teacher()+"请教";
        button(g,256,172,157,21,action,known||teacher.equals(a.teacher()),false,()->mainAction(a));
    }
    @Override public boolean mouseClicked(double x,double y,int key){
        int a=(int)((x-left)/scale),b=(int)((y-top)/scale);
        int slot=socket(a,b),index=cell(a,b);
        if(key==1&&slot>=0){if(data.get(slot)!=null)request(CLEAR,null,slot);return true;}
        if(key!=0)return false;
        for(Hit h:hits)if(h.at(a,b)){h.act.run();return true;}
        if(slot<0&&index<0)return false;
        Art chosen=slot>=0?data.get(slot):shown.get(index);
        if(chosen==null){
            if(data.knows(pick))request(BIND,pick,slot);
            return true;
        }
        pick=chosen;
        if(!data.knows(chosen))return true;
        grab=chosen;origin=slot;moved=false;grabX=a;grabY=b;
        return true;
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(grab==null||button!=0)return false;
        moved|=Math.hypot((x-left)/scale-grabX,(y-top)/scale-grabY)>3;
        return true;
    }
    @Override public boolean mouseReleased(double x,double y,int key){
        if(key!=0||grab==null)return false;
        int slot=socket((int)((x-left)/scale),(int)((y-top)/scale));
        if(slot>=0&&slot!=origin)request(BIND,grab,slot);
        else if(slot>=0&&!moved)request(PICK,null,slot);
        else if(origin<0&&!moved&&hasShiftDown())mainAction(grab);
        grab=null;origin=-1;moved=false;
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double horiz,double dy){
        if(grab==null&&pages()>1)flip(dy<0?1:-1);
        return true;
    }
    @Override public boolean keyPressed(int key,int scan,int flags){
        if(key>=GLFW.GLFW_KEY_1 &&key<=GLFW.GLFW_KEY_7){
            int i=key-GLFW.GLFW_KEY_1;
            if(grab!=null)request(BIND,grab,i);else request(PICK,null,i);
            grab=null;moved=false;return true;
        }
        if(key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_RIGHT){flip(key==GLFW.GLFW_KEY_RIGHT?1:-1);return true;}
        if(key==GLFW.GLFW_KEY_ENTER){mainAction(pick);return true;}
        if(minecraft.options.keyInventory.matches(key,scan)){onClose();return true;}
        return super.keyPressed(key,scan,flags);
    }
}
