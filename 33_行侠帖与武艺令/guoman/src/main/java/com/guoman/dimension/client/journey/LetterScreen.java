package com.guoman.dimension.client.journey;

import com.guoman.dimension.volumes.qixia.journey.ValleyAid;
import com.guoman.dimension.client.HomewardLetter;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.journey.Keepsakes;
import com.guoman.dimension.client.JournalClient;
import com.guoman.dimension.volumes.qixia.journey.Echo;
import com.guoman.dimension.volumes.qixia.journey.RoadMail.Intent;
import com.guoman.dimension.volumes.qixia.journey.RoadMail.Page;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;
import static com.guoman.dimension.volumes.qixia.journey.LettersRoad.*;
import static com.guoman.dimension.volumes.qixia.journey.RoadMail.*;

/** The book previews every invitation, but only renders the current task from a server snapshot. */
public final class LetterScreen extends Screen {
    private static final int W=442,H=278;
    private static final int INK=0xff352b22,MUTED=0xff655138,RED=0xff972e20,TEAL=0xff165a53,
        WHITE=0xfffff5db,GOLD=0xfff6ce76,JADE=0xff99d9c3,DIM=0xffa3b5ab;
    private static ResourceLocation texture(String id){
        return ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,"textures/gui/wuyi/"+id+".png");
    }
    private static final ResourceLocation PAPER=texture("river_paper");
    private record Area(int x,int y,int w,int h,Runnable action){
        boolean contains(double a,double b){return x<=a&&a<x+w&&y<=b&&b<y+h;}
    }
    private final List<Area> hits=new ArrayList<>();
    private boolean album;
    private int slip=-1,ally;
    private int pick,pending,confirm,ticks,messageTime,mouseA,mouseB;
    private String message="";
    private float scale,left,top;
    private Page v;
    private Runnable primary;

    LetterScreen(Page page){
        super(Component.literal("行侠帖"));
        v=page;
        pick=page.id()>=0?page.id():!page.enrolled()||page.pinned()?MAIN:next();
    }
    private int next(){
        for(int n=0;n<FINALE;n++)if(!sealed(n)&&!fog(n))return n;
        if(v.seals()!=ALL)return MAIN;
        return FINALE;
    }
    private boolean fog(int id){
        var p=net.minecraft.client.Minecraft.getInstance().player;
        return id<MAIN&&BOOK.get(id).gate()>v.chapter()&&(p==null||!p.isCreative());
    }
    private boolean sealed(int id){return id<FINALE&&(v.seals()&(1<<id))!=0;}
    private boolean locked(){return pick==FINALE&&v.seals()!=ALL;}
    private void select(int n){
        album=false;slip=-1;ally=0;pick=n;confirm=0;hits.clear();primary=null;message="";
    }
    private void map(){
        if(pending!=0)return;
        Doves.markMap(pick==MAIN?v.place():BOOK.get(pick).place());
        send(ATLAS,0);
    }
    private void send(int op,int value){
        if(pending>0)return;
        pending=42;confirm=0;
        PacketDistributor.sendToServer(new Intent(op,value,v.rev()));
    }
    void update(Page page){
        int old=v.id();
        if(v.leg()!=page.leg()||v.id()!=page.id()||v.aids()!=page.aids())ally=0;
        if(v.phase()!=page.phase()||v.id()!=page.id()||v.rev()!=page.rev()){hits.clear();primary=null;}
        v=page;
        if(page.reply()>=0){
            pending=0;message=page.message();messageTime=86;
            if(v.reply()==ACCEPT&&v.hasLetter()){select(v.id());message=page.message();}
            if((v.reply()==STUDY||v.reply()==SUPPLY)&&old>=0&&v.id()<0){
                select(old==FINALE&&!v.letterHome().isEmpty()?MAIN:next());message=page.message();
            }
            if(v.reply()==IN_BATTLE||v.reply()==DEPART&&(v.phase()==WAVE||v.phase()==MARK))onClose();
        }
    }
    @Override protected void init(){
        scale=Math.min(1.4f,Math.min((width-14f)/W,(height-10f)/H));
        double pixels=minecraft.getWindow().getGuiScale();
        if(scale>=1f)scale=(float)(Math.floor(scale*pixels)/pixels);
        left=Math.round((width-W*scale)*.5f);top=Math.round((height-H*scale)*.5f);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        ticks++;
        if(messageTime>0&&--messageTime==0)message="";
        if(confirm>0)confirm--;
        if(pending>0&&--pending==0)Doves.open();
    }
    private void text(GuiGraphics g,String s,int x,int y,int c){g.drawString(font,s,x,y,c,false);}
    private void fit(GuiGraphics g,String s,int x,int y,int w,int c){
        text(g,font.width(s)>w?font.plainSubstrByWidth(s,w-font.width("…"))+"…":s,x,y,c);
    }
    private void center(GuiGraphics g,String s,int x,int y,int c){text(g,s,x-font.width(s)/2,y,c);}
    private void body(GuiGraphics g,String s,int x,int y,int w,int c,int n){
        String rest=s;
        while(!rest.isEmpty()&&n-->0){
            if(n==0){fit(g,rest,x,y,w,c);break;}
            String row=font.plainSubstrByWidth(rest,w);
            if(row.isEmpty())break;
            if(row.length()<rest.length()&&row.length()>1&&"，、。！？】）》：；".indexOf(rest.charAt(row.length()))>=0)
                row=row.substring(0,row.length()-1);
            text(g,row,x,y,c);
            y+=13;rest=rest.substring(row.length()).stripLeading();
        }
    }
    private void button(GuiGraphics g,int x,int y,int w,int h,String s,boolean enable,boolean main,Runnable action){
        var hit=new Area(x,y,w,h,action);
        if(enable)hits.add(hit);
        if(main&&enable)primary=action;
        boolean hot=enable&&hit.contains(mouseA,mouseB);
        int bg=hot?0xff92472b:!enable?0xff1c3237:main?0xff186456:0xff113d42;
        g.fill(x,y,x+w,y+h,bg);
        g.renderOutline(x,y,w,h,hot?GOLD:!enable?0xff495b56:main?0xffe0b465:0xff688d83);
        center(g,s,x+w/2,y+(h-8)/2,!enable?DIM:hot||main?WHITE:JADE);
    }
    private void row(GuiGraphics g,int n,int y){
        boolean story=n==MAIN,active=n==v.id(),sel=!album&&pick==n;
        var hit=new Area(10,y,117,23,()->select(n));hits.add(hit);
        boolean hover=hit.contains(mouseA,mouseB);
        g.fill(10,y,127,y+23,sel?0xff24514e:hover?0xcc1b4846:0x55224d50);
        if(sel||hover){
            g.fill(10,y,13,y+23,sel?GOLD:JADE);
            g.fill(14,y+22,127,y+23,sel?0xffa88045:0x775a9480);
        }
        if(story){
            g.fill(17,y+4,32,y+19,RED);
            center(g,"卷",25,y+7,WHITE);
        }else icon(g,BOOK.get(n).icon(),15,y+2,19);
        text(g,story?"主线路引":n==FINALE?"七剑守谷":BOOK.get(n).from(),39,y+8,sel?GOLD:WHITE);
        String tag=active?"在途":story?v.pinned()?"已追":"":sealed(n)?"已交":n==FINALE&&v.seals()!=ALL?"待启":fog(n)?"雾中":"可接";
        if(!tag.isEmpty()){
            if(sealed(n))g.fill(93,y+4,122,y+19,0xff8a3524);
            center(g,tag,107,y+8,active?GOLD:sealed(n)?WHITE:tag.equals("可接")?JADE:DIM);
        }
    }
    private void icon(GuiGraphics g,String icon,int x,int y,int size){
        g.blit(texture(icon),x,y,size,size,0,0,64,64,64,64);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float delta){
        mouseA=(int)((mx-left)/scale);mouseB=(int)((my-top)/scale);
        hits.clear();primary=null;
        g.fill(0,0,width,height,0x94061920);
        g.pose().pushPose();g.pose().translate(left,top,0);g.pose().scale(scale,scale,1);
        g.blit(PAPER,0,0,W,H,0,0,864,520,864,520);
        g.blit(PAPER,9,37,422,176,510,79,339,312,864,520);
        g.blit(PAPER,133,39,297,177,20,74,455,323,864,520);
        g.fill(12,9,32,29,RED);center(g,"侠",22,15,WHITE);
        text(g,"行 侠 帖",40,15,GOLD);
        fit(g,"第 "+(v.round()+1)+" 轮",84,15,57,WHITE);
        text(g,"印",142,15,JADE);
        for(int i=0;i<7;i++){
            int x=155+i*8;
            g.renderOutline(x,16,7,7,sealed(i)?GOLD:0xff86a192);
            if(sealed(i))g.fill(x+1,17,x+6,22,0xffda633d);
        }
        button(g,215,9,55,20,album?"回行笺":"信物册",true,false,()->{
            boolean show=!album;select(pick);album=show;
        });
        button(g,274,9,58,20,"山河图",true,false,this::map);
        button(g,339,9,61,20,"江湖志",true,false,()->{onClose();JournalClient.open();});
        button(g,406,9,22,20,"×",true,false,this::onClose);
        for(int i=0;i<9;i++)row(g,i==0?MAIN:i-1,39+i*25);
        if(album)ledger(g);else if(pick==MAIN)campaign(g);else letter(g);
        String bottom=confirm>0?"再点一次撤回，本封未结的进度将清空。":!message.isEmpty()?message:
            album?"信物长留，七道信印每轮重集。":"↑ ↓ 选笺    回车确认    右键合卷";
        fit(g,bottom,136,256,291,confirm>0?0xffffb596:!message.isEmpty()?GOLD:DIM);
        g.pose().popPose();
    }
    private static final String[] LABELS={"随身物","剑残片","心印"};
    private boolean owned(int n){return n>=0&&(v.keepsakes()&(1<<n))!=0;}
    private String who(int i){return (v.known()&1<<i)!=0?Keepsakes.PEOPLE.get(i).cn():"卷"+"一二三四五六七".charAt(i);}
    private void ledger(GuiGraphics g){
        var inv=minecraft.player.getInventory();
        int collected=Integer.bitCount(v.keepsakes()),stock=inv.countItem(QixiaItems.AMBUSH_RELIC.get());
        boolean complete=collected==Keepsakes.FLUTE;
        boolean lost=complete&&inv.countItem(QixiaItems.YULIN_WHISTLE.get())==0;
        text(g,"信物入册  "+collected+" / 21",145,49,RED);
        text(g,"伏击战利品  "+stock,300,49,TEAL);
        g.fill(145,63,417,64,0x8051311a);
        int current=-1;
        for(int c=0;c<7;c++){
            int x=194+34*c;
            center(g,who(c),x,72,(v.known()&1<<c)!=0?TEAL:MUTED);
            for(int r=0;r<3;r++){
                int y=96+28*r,n=c*3+r;
                if(c==0)text(g,LABELS[r],142,y-4,INK);
                var hit=new Area(x-14,y-12,28,24,()->{slip=n;message="";});
                hits.add(hit);
                boolean hover=hit.contains(mouseA,mouseB);
                if(hover)current=n;
                g.fill(x-14,y-12,x+14,y+12,owned(n)?0xffede9c1:0x304c422a);
                g.renderOutline(x-14,y-12,28,24,slip==n||hover?RED:owned(n)?TEAL:0x6b7d6a46);
                if(slip==n)g.fill(x-14,y+10,x+14,y+12,RED);
            }
        }
        g.flush();
        var old=com.mojang.blaze3d.systems.RenderSystem.getShaderColor().clone();
        try{
            for(int pass=0;pass<=1;pass++){
                float shade=pass==0?0f:1f;
                com.mojang.blaze3d.systems.RenderSystem.setShaderColor(shade,shade,shade,1);
                for(int n=0;n<Keepsakes.FLUTE;n++)if(owned(n)==(pass==1))
                    g.renderItem(Keepsakes.kept(n),186+34*(n/3),88+28*(n%3));
                g.flush();
            }
        }finally{
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(old[0],old[1],old[2],old[3]);
        }
        int a=current<0?slip:current;
        String note=a<0?"点选剪影，用 3 件战利品兑换一件未收录信物。":
            (owned(a)?"已收录  ·  "+Keepsakes.kept(a).getHoverName().getString():
            "第 "+(a+1)+" 签   ·   "+who(a/3)+"   ·   "+LABELS[a%3]+"   ·   未收录");
        fit(g,note,145,175,274,INK);
        fit(g,!complete?"集齐后获玉麒麟笛。信物永久保留。":lost?
            "若笛子遗失，可用 3 件战利品补领。":"信物齐了。在七侠次元吹笛，可骑玉麒麟。",145,196,272,TEAL);
        if(!v.returned())button(g,136,224,87,23,"返回行笺",true,false,()->select(pick));
        boolean choose=lost||slip>=0&&!owned(slip),safe=v.phase()==IDLE||v.phase()==REWARD;
        boolean can=choose&&v.enrolled()&&safe&&stock>=Keepsakes.PRICE;
        String submit=!v.enrolled()?"先选师门":!safe?"先完成眼前这一步":!choose?complete?"已集齐":"点选要兑换的信物":
            stock<Keepsakes.PRICE?"还差 "+(Keepsakes.PRICE-stock)+" 件战利品":
            lost?"花 3 件补领玉麒麟笛":"花 3 件兑换第 "+(slip+1)+" 签";
        if(v.returned())button(g,136,224,107,23,"重读白猫留书",true,false,()->HomewardLetter.open(3));
        button(g,251,224,177,23,submit,can,false,()->send(REDEEM,lost?Keepsakes.FLUTE:slip));
    }
    private void heading(GuiGraphics g,String title,String place,String icon,net.minecraft.core.BlockPos pos){
        if(icon!=null)icon(g,icon,144,47,34);
        else {g.fill(148,49,176,77,RED);center(g,"主",162,54,WHITE);center(g,"线",162,65,WHITE);}
        fit(g,title,185,51,142,RED);
        fit(g,Doves.towards(pos),309,51,116,TEAL);
        fit(g,place+"     X "+pos.getX()+"   Z "+pos.getZ(),185,68,232,MUTED);
        g.fill(145,86,418,87,0x96704425);
        g.fill(145,135,418,136,0x66694731);
    }
    private void campaign(GuiGraphics g){
        if(v.hasLetter()){
            text(g,"主 线 路 引",148,56,RED);
            body(g,"已接下"+BOOK.get(v.id()).from()+"的行笺。现有章回仍会照常推进，可在江湖志查阅。",148,88,258,INK,3);
            body(g,"回信后可以再次追踪主线。",148,149,258,TEAL,2);
            button(g,333,224,95,23,"回到行笺",true,true,()->select(v.id()));
            return;
        }
        if(!v.letterHome().isEmpty()&&v.id()<0){
            text(g,"尾 声   ·   给 白 猫 报 平 安",146,54,RED);
            g.fill(145,71,418,72,0xa16d492f);
            body(g,"黑虎崖的战事已经结束，山谷也守住了。白猫还不知道虹儿和麒麟的消息。",146,84,270,INK,3);
            g.fill(145,132,418,133,0x7773542a);
            body(g,v.letterHome(),146,146,270,TEAL,3);
            fit(g,"白猫留书   ·   悟道石 ×7   ·   仅一次",146,195,270,RED);
            button(g,136,224,110,23,v.pinned()?"收起路引":"追踪尾声",true,false,()->send(PIN,0));
            button(g,314,224,114,23,"查看新来信",true,false,()->select(next()));
            return;
        }
        if(!v.approach().isEmpty()||!v.enrolled()){
            text(g,"起 程   ·   剑 落 异 乡",146,54,RED);
            g.fill(145,71,418,72,0xa16d492f);
            body(g,v.approach().isEmpty()?"已经进入七侠次元。选定师门后，家书可交给火枫林猫家庄的虹猫。":v.approach(),146,84,270,INK,3);
            g.fill(145,132,418,133,0x7773542a);
            body(g,v.enrolled()?v.name()+"   ·   "+v.hint():v.hint(),146,146,270,TEAL,3);
            fit(g,"山河图   纸 ×4   墨囊 ×1   指南针 ×1",146,195,267,MUTED);
            if(!v.enrolled())button(g,135,224,109,23,"身份轮盘",true,false,()->send(SCHOOL,0));
            else button(g,135,224,109,23,v.pinned()?"收起路引":"追踪主线",true,false,()->send(PIN,0));
            button(g,314,224,114,23,"查看来信",true,false,()->select(next()==MAIN?0:next()));
            return;
        }
        String status=!v.enrolled()?"初入江湖":v.chapter()>=8?"八章已毕":"第 "+(v.chapter()+1)+" 章";
        heading(g,v.name(),v.place(),null,v.pos());
        body(g,v.hint(),146,95,272,INK,3);
        fit(g,status+"   ·   "+v.objective(),146,146,272,TEAL);
        body(g,!v.enrolled()?"选好师门就能接下七侠来信。":v.chapter()>=8?"行笺可以重游。守谷后再开一轮，修习或补给仍可选。":
              "主线与行笺同时计数。江湖志可查看这一章的全部目标和奖励。",146,166,271,MUTED,3);
        if(v.id()==MAIN){withdraw(g);return;}
        button(g,136,224,92,23,v.pinned()?"收起路引":"追踪主线",v.enrolled(),v.button().isEmpty()||!v.near(),()->send(PIN,0));
        if(!v.button().isEmpty()){
            button(g,314,224,114,23,v.near()?v.button():"到地标后"+v.button(),v.near(),true,()->send(DEPART,v.chapter()));
        }else button(g,319,224,109,23,"查看下一封信",true,false,()->select(next()));
    }
    private void withdraw(GuiGraphics g){
        button(g,136,224,75,23,confirm>0?"确认撤回":"撤回",true,false,()->{
            if(confirm>0)send(QUIT,0);else confirm=46;
        });
        button(g,332,224,96,23,v.phase()==WAVE?"返回迎战":"回到途中",true,true,this::onClose);
    }
    private void letter(GuiGraphics g){
        var l=BOOK.get(pick);boolean here=pick==v.id(),last=pick==FINALE;
        int count=l.parts().size();
        heading(g,l.title()+"  ·  "+l.from(),l.place(),l.icon(),here?v.pos():l.point());
        if(here&&last&&v.phase()==IDLE&&v.near()){valley(g);return;}
        body(g,l.story(),146,95,272,INK,3);
        if(here&&v.phase()==MUSIC){music(g);return;}
        if(here&&v.phase()==REWARD){
            text(g,v.near()?"择一回信   ·   仅可取一份谢礼":"回到"+l.place()+"的地标附近再回信",146,146,RED);
            text(g,last?"修习   经验 3 级   悟道石 ×3":"修习   经验 1 级   悟道石 ×1",146,165,TEAL);
            text(g,last?"补给   回气丹 ×4   伏击战利品 ×5":"补给   回气丹 ×2   伏击战利品 ×2",146,180,TEAL);
            reward(g);
            button(g,137,224,142,23,"回信  ·  修习",v.near(),false,()->send(STUDY,0));
            button(g,286,224,142,23,"回信  ·  补给",v.near(),false,()->send(SUPPLY,0));
            return;
        }
        if(here){
            fit(g,"第 "+(v.leg()+1)+" / "+count+" 步    "+v.objective(),146,146,272,TEAL);
            String hint=v.phase()!=IDLE?v.hint():v.near()?"已到约定地点。站稳后可从这里开始。":
                "已接笺，前往"+l.place()+"。可用山河图赶路，靠近地标后按行笺指示行动。";
            body(g,hint,146,165,272,MUTED,2);reward(g);
            if(v.phase()!=IDLE){
                withdraw(g);
                if(v.phase()==MARK)button(g,223,224,92,23,"重新寻路",true,false,()->send(RETRACE,0));
                return;
            }
            button(g,136,224,75,23,confirm>0?"确认撤回":"撤回",true,false,()->{
                if(confirm>0)send(QUIT,0);else confirm=46;
            });
            button(g,304,224,124,23,v.near()?v.button():"出发去"+l.place(),true,true,()->{
                if(v.near())send(DEPART,0);else onClose();
            });
            return;
        }
        if(locked()){
            text(g,"七道信印方能启封",146,146,RED);
            fit(g,"还缺  "+String.join("  ",java.util.stream.IntStream.range(0,7).filter(i->!sealed(i))
                .mapToObj(i->BOOK.get(i).from()).toList()),146,167,269,MUTED);
        }else if(fog(pick)){
            text(g,"先完成第 "+l.gate()+" 章   ·   这里的雾障还未散去",146,147,RED);
            text(g,"打开主线路引，查看下一步。",146,167,MUTED);
        }else if(sealed(pick)){
            text(g,"已回信    ·    这一轮的信印已收好",146,146,RED);
            text(g,"七剑守谷后，七侠会再次传书。",146,167,MUTED);
        }else{
            text(g,"行程  ·  "+count+" 步",146,146,TEAL);
            body(g,String.join("  ›  ",l.parts().stream().map(Part::name).toList()),146,163,272,MUTED,2);
        }
        reward(g);
        boolean accept=v.id()<0&&v.enrolled()&&!locked()&&!sealed(pick)&&!fog(pick);
        if(v.id()>=0)button(g,136,224,98,23,"当前任务",true,true,()->select(v.id()));
        else if(!v.enrolled()||fog(pick)||next()==MAIN)button(g,136,224,98,23,"查看主线",true,true,()->select(MAIN));
        else if(!accept)button(g,136,224,98,23,"下一封信",true,true,()->select(next()));
        String label=accept?"接  笺":!v.enrolled()?"先选师门":sealed(pick)?"已经回信":locked()?"尚未集齐":fog(pick)?"雾障未开":"须先完结当前任务";
        button(g,302,224,126,23,label,accept,true,()->send(ACCEPT,pick));
    }
    private void support(int n){
        if(ValleyAid.choice(v.aids(),v.leg())==0&&!ValleyAid.used(v.aids(),n)){
            ally=ally==n?0:n;
            message="";confirm=0;
        }
    }
    private void valley(GuiGraphics g){
        int fixed=ValleyAid.choice(v.aids(),v.leg()),hover=0;
        fit(g,"第 "+(v.leg()+1)+" / 3 阵   ·   "+v.objective(),146,96,267,RED);
        fit(g,"选一位助阵或独自上阵，每位一轮限用一次。",146,112,268,INK);
        for(int n=1;n<=7;n++){
            int k=n,x=145+(n-1)*39;
            var hero=BOOK.get(n-1);
            boolean used=ValleyAid.used(v.aids(),n),locked=fixed>0||used,chosen=n==fixed||n==ally;
            var hit=new Area(x,128,36,46,()->support(k));
            if(!locked)hits.add(hit);
            boolean hot=hit.contains(mouseA,mouseB);
            if(hot)hover=n;
            g.fill(x,128,x+36,174,chosen?0xff1c5b50:locked?0x44372f23:hot?0xfff7dea4:0x45faebc2);
            g.renderOutline(x,128,36,46,chosen||hot?RED:locked?0x88524938:0xb589774f);
            icon(g,hero.icon(),x+5,130,26);
            center(g,used&&!chosen?"已用":hero.from(),x+18,160,chosen?WHITE:locked?MUTED:INK);
        }
        int n=hover>0?hover:fixed!=0?fixed:ally;
        String tip=n==0?"数字键 1 至 7 选人，再按一次取消":
            BOOK.get(n-1).from()+"  ·  "+ValleyAid.HELP.get(n);
        fit(g,tip,146,182,277,TEAL);
        fit(g,fixed>0?"补战沿用先前选择，消耗过的气血补给不重复发放。":
            "开战才用印。助阵不会替你击杀，也不扣集印进度。",146,199,274,MUTED);
        button(g,136,224,76,23,confirm>0?"确认撤回":"撤回",true,false,()->{
            if(confirm>0)send(QUIT,0);else confirm=46;
        });
        String who=fixed>0?"继续迎战":ally==0?"独自迎战":"借"+BOOK.get(ally-1).from()+"之力";
        button(g,287,224,141,23,who,true,true,()->send(DEPART,ally));
    }
    private void reward(GuiGraphics g){
        boolean last=pick==FINALE;
        String bonus=(v.first()&(1<<pick))==0?"首通真气上限 +"+(last?5:3):"首通信印已收";
        fit(g,"声望 +"+(last?180:40)+"    回气 "+(last?60:20)+"    "+bonus,146,199,271,RED);
    }
    private void music(GuiGraphics g){
        boolean listen=v.time()>0;
        text(g,listen?"听琴，记住五音的次序":"依次弹回   ·   已应 "+v.beat()+" / "+v.notes().length()+" 音",146,145,TEAL);
        int count=v.notes().length();
        for(int n=0;n<count;n++){
            int x=147+n*29;
            g.fill(x,160,x+24,181,n<v.beat()?TEAL:0x32715d35);
            center(g,v.notes().substring(n,n+1),x+12,166,n<v.beat()?WHITE:RED);
        }
        text(g,"可用数字键 1 2 3 5 6，或手持琴应和。",146,195,MUTED);
        button(g,342,155,76,23,"再听一次",!listen,false,()->send(LISTEN,0));
        for(int i=0;i<5;i++){
            int j=i;String key=Echo.NAMES.substring(i,i+1)+"  "+(Echo.KEYS[i]+1);
            button(g,136+48*i,224,44,23,key,!listen,false,()->send(PLAY,j));
        }
        button(g,382,224,46,23,confirm>0?"确认":"撤回",true,false,()->{
            if(confirm>0)send(QUIT,0);else confirm=46;
        });
    }
    @Override public boolean mouseClicked(double x,double y,int key){
        if(key==1){onClose();return true;}
        if(key==0)for(var hit:hits){
            if(hit.contains((x-left)/scale,(y-top)/scale)){hit.action().run();return true;}
        }
        return super.mouseClicked(x,y,key);
    }
    @Override public boolean keyPressed(int key,int scan,int flags){
        if(JournalClient.KEY.matches(key,scan)){onClose();return true;}
        if(key==GLFW.GLFW_KEY_M){map();return true;}
        if(key==GLFW.GLFW_KEY_DOWN||key==GLFW.GLFW_KEY_RIGHT||key==GLFW.GLFW_KEY_TAB){
            select((pick+1)%9);return true;
        }
        if(key==GLFW.GLFW_KEY_UP||key==GLFW.GLFW_KEY_LEFT){select((pick+8)%9);return true;}
        if(key==GLFW.GLFW_KEY_ENTER&&primary!=null){primary.run();return true;}
        if(!album&&pick==FINALE&&v.id()==FINALE&&v.phase()==IDLE&&v.near()&&key>=GLFW.GLFW_KEY_1&&key<=GLFW.GLFW_KEY_7){
            support(key-GLFW.GLFW_KEY_1+1);return true;
        }
        if(!album&&pick==v.id()&&v.phase()==MUSIC&&v.time()==0){
            for(int i=0;i<5;i++)if(key==GLFW.GLFW_KEY_1+Echo.KEYS[i]){send(PLAY,i);return true;}
        }
        return super.keyPressed(key,scan,flags);
    }
}
