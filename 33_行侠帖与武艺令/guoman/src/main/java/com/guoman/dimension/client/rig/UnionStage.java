package com.guoman.dimension.client.rig;

import com.guoman.dimension.GuomanMod;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.lwjgl.glfw.GLFW;

import static com.guoman.dimension.client.rig.UnionScore.*;

/** Local review desk. Does not teleport, edit the current camera, submit attacks or pause a server. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class UnionStage extends Screen {
    private static final float[] SPEED={.25f,.5f,.75f,1,1.25f,1.5f,2};
    private static final String[] WHO={"虹猫","蓝兔","马三娘","逗逗","大奔","跳跳","达达","黑心虎"};
    private final ClientLevel world;
    private final Screen parent;
    private final int studio;
    private final boolean scroll;
    private boolean memory,ended;
    public boolean isScroll(){return scroll;}
    public int first(){return start;}
    public int limit(){return end;}
    public float cursor(){return frame;}
    private int start,end;
    private boolean shali,paused,loop,primed,voiced,waiting,captions=true,failed,dragging,resume;
    private boolean hud=true;
    private float frame,base,rate,amount;
    private WhiteAudio sound;
    private long began,hideAfter;
    private int exposures;
    public static boolean ready(){return UnionFilm.available();}
    public static UnionStage current(){return Minecraft.getInstance().screen instanceof UnionStage scene?scene:null;}
    public int index(){return Mth.clamp((int)frame,0,end-1);}
    public int exposed(){return exposures;}
    public int samples(){return sound==null?0:sound.samples();}
    public boolean broken(){return failed;}
    public boolean paused(){return paused;}
    public void hud(boolean visible){hud=visible;}
    public void captions(boolean value){captions=value;}
    public void studioState(float yaw,int action,int mood){angle=yaw;stance=action;expression=mood;}
    private float angle=0;
    private int stance,expression=-1;
    private UnionStage(Screen parent,int start,int end,float rate,boolean shali,boolean loop,boolean audio,
                       boolean freeze,int studio,float power,boolean anthology){
        super(Component.literal(studio>=0?"七侠试衣镜":anthology?"合璧全卷":"七剑合璧"));
        this.world=Minecraft.getInstance().level;this.parent=parent;
        scroll=anthology;
        int total=scroll?RiverScroll.LENGTH:END;
        this.start=Mth.clamp(start,0,total-1);this.end=Mth.clamp(end,this.start+1,total);
        this.frame=this.start;this.rate=Mth.clamp(rate,.25f,2);this.shali=shali;this.loop=loop;
        this.studio=studio;this.paused=freeze;this.voiced=audio&&studio<0;
        amount=Mth.clamp(power,.18f,1.25f);
    }
    public static UnionStage view(Screen from,int start,int end,float rate,boolean shali,boolean loop,boolean audio,
                                   boolean paused,int studio,float amount){
        return view(from,start,end,rate,shali,loop,audio,paused,studio,amount,false);
    }
    public static UnionStage view(Screen from,int start,int end,float rate,boolean shali,boolean loop,boolean audio,
                                  boolean paused,int studio,float amount,boolean scroll){
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||!mc.player.isCreative()||!mc.player.isAlive())return null;
        if(!ready()||scroll&&!RiverScroll.ready()){
            mc.player.displayClientMessage(Component.literal("合璧镜头未加载，请检查资源包和着色器日志"),true);return null;
        }
        SevenStage.stop();FireTheatre.stop();
        var s=new UnionStage(from,start,end,rate,shali,loop,audio,paused,Mth.clamp(studio,-1,7),amount,scroll);
        mc.setScreen(s);s.begin();return s;
    }
    /** Only a checked heart seal may open a single chapter outside the creative desk.
     * Never pull another player into the camera or pause a server. */
    public static void memory(com.guoman.dimension.volumes.qixia.QixiaUnionMemory.Cue cue){
        var mc=Minecraft.getInstance();
        int n=cue.swords();
        if(n<2||n>7||mc.level==null||mc.player==null||mc.player.isSpectator()||!mc.player.isAlive()
            ||mc.screen!=null||mc.player.hurtTime>0||UnionField.seats(mc.player.getId())!=0||
            mc.level.dimension()!=com.guoman.dimension.volumes.qixia.QixiaDimension.DIMENSION)return;
        if(cue.field()){
            UnionField.recall(mc.player,n);
            return;
        }
        if(!ready()||!RiverScroll.ready()){
            mc.player.displayClientMessage(Component.literal("合璧留影未就绪，请检查资源包。"),true);return;
        }
        SevenStage.stop();FireTheatre.stop();
        var s=new UnionStage(null,RiverScroll.PART[n-1],RiverScroll.PART[n],1,false,false,true,false,-1,1,true);
        s.memory=true;
        mc.setScreen(s);s.begin();
    }
    public static UnionStage scroll(int n,int f){
        int start=n<2?0:RiverScroll.PART[n-1],end=n<2?RiverScroll.LENGTH:RiverScroll.PART[n];
        var stage=view(null,start,end,1,false,false,true,f>=0,-1,1,true);
        if(stage!=null&&f>=0)stage.seek(f,true);
        return stage;
    }
    public static UnionStage frame(int f,boolean restored){
        var screen=view(null,0,END,1,restored,false,false,true,-1,1);
        if(screen!=null)screen.seek(f,true);
        return screen;
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void removed(){silence();UnionFilm.release();}
    @Override public void onClose(){if(minecraft!=null)minecraft.setScreen(parent);}
    @Override public void tick(){
        if(memory&&paused&&frame>=end-1&&ended){onClose();return;}
        if(minecraft.level!=world||minecraft.player==null||!minecraft.player.isAlive()
            ||(memory?minecraft.player.isSpectator()||minecraft.player.hurtTime>0:!minecraft.player.isCreative())){
            minecraft.setScreen(null);
        }
    }
    private void silence(){
        waiting=false;
        if(sound!=null){sound.cancel();Minecraft.getInstance().getSoundManager().stop(sound);sound=null;}
    }
    private void hint(){hideAfter=System.nanoTime()+2_100_000_000L;}
    private void begin(){
        silence();began=System.nanoTime();base=frame;
        if(paused||!primed||!voiced||rate<.5f)return;
        var client=Minecraft.getInstance();
        if(client.options.getSoundSourceVolume(SoundSource.RECORDS)<=0||client.options.getSoundSourceVolume(SoundSource.MASTER)<=0)return;
        sound=new WhiteAudio(scroll?(shali?"union.scroll_alt":"union.scroll"):shali?"union.purple":"union.meeting",frame,end,rate,44100/FPS,SoundSource.RECORDS);
        waiting=true;client.getSoundManager().play(sound);
    }
    private void advance(){
        if(paused||!primed||failed)return;
        if(waiting){
            if(sound!=null&&sound.audible()!=0){began=sound.audible();waiting=false;}
            else if(System.nanoTime()-began>1_000_000_000L){silence();began=System.nanoTime();}
            else return;
        }
        float target=base+Math.max(0,System.nanoTime()-began)*1.e-9f*FPS*rate;
        // Recover one skipped exposure from the next spare render without making the audio drift.
        int previous=index();
        frame=target>=previous+2&&target<previous+3.15f && rate<=1?Math.nextDown(previous+2f):target;
        if(frame>=end){
            if(loop){frame=start;begin();}
            else{frame=end-1;paused=true;ended=true;silence();hint();}
        }
    }
    public void seek(int tick,boolean freeze){
        ended=false;frame=Mth.clamp(tick,start,end-1);paused=freeze;
        hint();begin();
    }
    private void pause(){
        if(paused&&frame>=end-1)frame=start;
        paused=!paused;begin();hint();
    }
    private void speed(int d){
        int i=0;
        while(i<SPEED.length-1&&SPEED[i]<rate-.001f)++i;
        rate=SPEED[Mth.clamp(i+d,0,SPEED.length-1)];begin();hint();
    }
    private void cut(int delta){
        int[] cue=scroll?RiverScroll.CUT:CUES;
        int i=scroll?RiverScroll.cut(index()):segment(index());
        if(delta==-1&&index()>cue[i]+3)delta=0;
        seek(cue[Mth.clamp(i+delta,0,cue.length-2)],paused);
    }
    private void chapterStep(int d){
        if(!scroll)return;
        int p=RiverScroll.part(index());
        if(d<0&&index()>RiverScroll.PART[p]+6)d=0;
        seek(RiverScroll.PART[Mth.clamp(p+d,0,6)],paused);
    }
    @Override public boolean keyPressed(int key,int scan,int mod){
        switch(key){
            case GLFW.GLFW_KEY_LEFT_BRACKET,GLFW.GLFW_KEY_LEFT -> seek(index()-1,true);
            case GLFW.GLFW_KEY_RIGHT_BRACKET,GLFW.GLFW_KEY_RIGHT -> seek(index()+1,true);
            case GLFW.GLFW_KEY_COMMA -> cut(-1);
            case GLFW.GLFW_KEY_PERIOD -> cut(1);
            case GLFW.GLFW_KEY_PAGE_DOWN -> chapterStep(1);
            case GLFW.GLFW_KEY_PAGE_UP -> chapterStep(-1);
            case GLFW.GLFW_KEY_HOME -> seek(start,true);
            case GLFW.GLFW_KEY_END -> seek(end-1,true);
            case GLFW.GLFW_KEY_BACKSLASH,GLFW.GLFW_KEY_SPACE -> pause();
            case GLFW.GLFW_KEY_UP,GLFW.GLFW_KEY_EQUAL -> speed(1);
            case GLFW.GLFW_KEY_DOWN,GLFW.GLFW_KEY_MINUS -> speed(-1);
            case GLFW.GLFW_KEY_H -> hud=!hud;
            case GLFW.GLFW_KEY_C -> captions=!captions;
            case GLFW.GLFW_KEY_L -> loop=!loop;
            case GLFW.GLFW_KEY_M -> {voiced=!voiced;begin();}
            case GLFW.GLFW_KEY_R -> {shali=!shali;begin();}
            case GLFW.GLFW_KEY_TAB -> {if(studio>=0)stance=(stance+1)%5;}
            case GLFW.GLFW_KEY_E -> {if(studio>=0)expression=expression+1<Mood.values().length?expression+1:-1;}
            default -> {return super.keyPressed(key,scan,mod);}
        }
        hint();return true;
    }
    private int axis(double x){return start+Mth.clamp((int)Math.round((end-start-1)*(x-18)/(width-36.0)),0,end-start-1);}
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button==1){onClose();return true;}
        if(button!=0)return false;
        if(hud&&y>=height-30&&y<=height-7){dragging=true;resume=!paused;seek(axis(x),true);}
        else if(hud&&y<30&&x>width-52)onClose();
        else pause();
        return true;
    }
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){
        if(dragging){seek(axis(x),true);return true;}
        if(studio>=0){angle+=(float)dx;hint();return true;}
        return false;
    }
    @Override public boolean mouseReleased(double x,double y,int b){
        if(dragging){dragging=false;seek(axis(x),!resume);return true;}
        return false;
    }
    @Override public void mouseMoved(double x,double y){if(y>height-38||y<34)hint();}
    @Override public boolean mouseScrolled(double x,double y,double sx,double sy){
        if(sy!=0)seek(index()+(sy<0?1:-1),true);
        return true;
    }
    private static final String[] MOODS={"平静","交谈","微笑","惊讶","警觉","交锋","受创","格挡","气竭","闭目","发招","眨眼"};
    public static String moodLabel(int value){return value<0?"随动作":MOODS[value%MOODS.length];}
    static boolean closeUp(){return current()!=null&&current().stance==4;}
    static void studioPose(UnionActor a,int f){
        var stage=current();if(stage==null)return;
        float yaw=stage.angle;
        switch(stage.stance){
            case 0->a.bare().body(yaw+f*1.5f,0,0).head(2,4,0).face(Mood.IDLE)
                .right(-3,15,8).off(0,15,9).legs(1,3,0,2,4);
            case 1->UnionMoves.salute(a,.62f+.29f*UnionMoves.sin(2*f),.38f).body(yaw,0,0);
            case 2->UnionMoves.launch(a,(f%60)/59f).body(yaw+22,0,0);
            case 3->UnionMoves.duet(a,(a.role==5||a.role==6?637:a.role==1||a.role==3?671:599)+f%30).body(yaw,0,0);
            default->a.body(yaw,0,0).bare().right(-4,18,11).off(-3,18,9).legs(2,3,0,3,8).face(Mood.IDLE);
        }
        if(stage.expression>=0)a.face(Mood.values()[stage.expression%Mood.values().length]);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        if(failed){
            g.fill(0,0,width,height,0xe4201317);
            g.drawCenteredString(font,"合璧镜头无法绘制，按 Esc 返回",width/2,height/2,0xfff7d29a);
            return;
        }
        if(!primed)g.fill(0,0,width,height,0xff071324);
        if(minecraft.options.hideGui)return;
        boolean bar=hud&&(paused||System.nanoTime()<hideAfter);
        if(studio<0&&captions){
            String sub=scroll?RiverScroll.caption(index(),shali):subtitle(index(),shali);
            int bottom=height/2+Math.min(height/2,scroll?(int)(width*.5f/RiverScroll.WIDE):width*3/8);
            if(!sub.isEmpty())g.drawCenteredString(font,sub,width/2,Math.min(bottom-21,bar?height-54:height-13),0xfffff6e3);
        }
        if(!bar)return;
        String label=studio>=0?WHO[studio]+"  ·  "+moodLabel(expression):scroll?
                RiverScroll.NAME[RiverScroll.cut(index())]:NAMES[segment(index())];
        if(studio==2&&shali)label="莎丽  ·  "+moodLabel(expression);
        String audio=studio>=0?"试镜":scroll?RiverScroll.ACT[RiverScroll.part(index())]+(voiced&&rate>=.5f?(shali?" · 混音":" · 原声"):" · 静音"):(shali?"莎丽 · ":"马三娘 · ")+(voiced&&rate>=.5f?(shali?"混音":"原声"):"静音");
        g.fill(0,0,width,25,0xc0071623);
        g.fill(0,height-38,width,height,0xc0071623);
        g.drawString(font,label,14,9,0xffffdd9d);
        if(width>=310&&width>=font.width(label)*2+font.width(audio)+42)g.drawCenteredString(font,audio,width/2,9,0xffa0ced5);
        g.drawString(font,"返回  ×",width-47,9,0xfff2d7b0);
        String info=(paused?"暂停":"播放")+"  "+index()+" / "+(end-1)+"   ×"+rate+(loop?"  循环":"");
        g.drawString(font,info,14,height-32,0xffffe5bc);
        String help=studio>=0?"Tab 动作   E 表情   拖动转身":scroll?"← → 逐帧   , . 分镜   PgUp PgDn 换卷   H 隐藏":"[ ] 逐帧   , . 分镜   H 隐藏";
        if(width>font.width(help)+font.width(info)+37)g.drawString(font,help,width-14-font.width(help),height-32,0xffadc4c6);
        int x=18+(index()-start)*(width-36)/Math.max(1,end-start-1);
        g.fill(18,height-15,width-18,height-12,0xff445965);
        g.fill(18,height-15,x,height-12,0xffe4b865);
        if(studio<0)for(int c:scroll?RiverScroll.PART:CHAPTER)if(c>start&&c<end){
            int p=18+(c-start)*(width-36)/(end-start);
            g.fill(p,height-17,p+1,height-10,0xf580a8ac);
        }
        g.fill(x-2,height-18,x+3,height-9,0xffffecc0);
        if(my>=height-20&&my<=height-7)g.drawCenteredString(font,""+axis(mx),Mth.clamp(mx,13,width-13),height-48,0xfff7e4ac);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void film(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL)return;
        var s=current();
        if(s==null||s.world!=Minecraft.getInstance().level||s.failed)return;
        s.advance();
        if(!UnionFilm.expose(s.frame,s.shali,s.studio,s.amount,s.scroll)){
            s.silence();s.failed=true;return;
        }
        s.exposures++;
        if(!s.primed){s.primed=true;s.begin();}
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void hideHands(RenderHandEvent event){if(current()!=null)event.setCanceled(true);}
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void hideHud(RenderGuiEvent.Pre event){if(current()!=null)event.setCanceled(true);}
    @SubscribeEvent public static void commands(RegisterClientCommandsEvent e){
        e.getDispatcher().register(Commands.literal("qijian")
            .requires(ctx->Minecraft.getInstance().player!=null&&Minecraft.getInstance().player.isCreative())
            .then(Commands.literal("scroll")
                .executes(c->scroll(0,-1)!=null?1:0)
                .then(Commands.argument("swords",IntegerArgumentType.integer(2,7))
                    .executes(c->scroll(IntegerArgumentType.getInteger(c,"swords"),-1)!=null?1:0))
                .then(Commands.literal("frame").then(Commands.argument("n",IntegerArgumentType.integer(0,RiverScroll.LENGTH-1))
                    .executes(c->scroll(0,IntegerArgumentType.getInteger(c,"n"))!=null?1:0))))
            .then(Commands.literal("play").executes(c->view(null,0,END,1,false,false,true,false,-1,1)!=null?1:0))
            .then(Commands.literal("frame").then(Commands.argument("n",IntegerArgumentType.integer(0,END-1))
                .executes(c->frame(IntegerArgumentType.getInteger(c,"n"),false)!=null?1:0))));
    }
}
