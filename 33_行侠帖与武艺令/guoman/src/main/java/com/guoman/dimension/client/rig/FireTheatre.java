package com.guoman.dimension.client.rig;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.prologue.EndVisitor;
import com.guoman.dimension.volumes.qixia.prologue.EndCurtain;
import net.neoforged.neoforge.network.PacketDistributor;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.arguments.*;
import org.lwjgl.glfw.GLFW;
import com.guoman.dimension.volumes.qixia.epic.WhiteScore;
import com.guoman.dimension.volumes.qixia.epic.WhiteTiming;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;


import static com.guoman.dimension.client.rig.FirePose.*;
import static java.lang.Math.*;

/**
 * Local rehearsal. No actors are inserted into the level, so there are no drops,
 * boss bars, pathfinding, quest hits, world writes or packets for a camera shot.
 */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class FireTheatre {
    private static FireTheatre show;
    private static Mob drawing;
    private static Cue cue;
    static Cue current(Mob actor){return actor==drawing?cue:null;}
    private final ClientLevel world;
    final Mob[] cast=new Mob[17];
    private final Vec3 center,right,back;
    final ItemStack[] originalHand=new ItemStack[17], originalOff=new ItemStack[17];
    private final Entity original,lens;
    private final CameraType previous;
    final ItemStack sword=new ItemStack(QixiaItems.ELDER_SWORD.get());
    final ItemStack dao=new ItemStack(QixiaFoeGear.MO_DAO.get());
    final ItemStack dart=new ItemStack(QixiaFoeGear.FEI_DAO.get());
    private static String stem="mix";
    private WhiteAudio clip;
    private float frame,speed=1f,base;
    private int lastFilmFrame=-1;
    private long began;
    private int first,until=WhiteTiming.COUNT;
    private boolean paused,suspended,waiting,primed;
    private static final int[][] TAKES={{578,668},{950,985},{1053,1082},{1442,1556},{1902,1962}};
    private int take=-1;
    private boolean chain;
    private boolean library;
    private EndVisitor prologue;
    private boolean sent;
    /** Same animated cast, WhiteTiming, FireFilm render path and audio used by 白猫演武.
     * This private path never enables the creative director controls for a survival player. */
    static void rescue(EndVisitor v){
        var mc=Minecraft.getInstance();
        if(mc.level!=v.level()||!v.belongs(mc.player)||v.stage()!=EndVisitor.PLAY||v.isRemoved())return;
        SevenStage.stop();stop();
        show=new FireTheatre(mc,true);
        show.prologue=v;
        show.first=0;show.until=EndVisitor.CUT;
        show.frame=0;show.track(true);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(show.lens);
        show.begin();
    }
    public static boolean rescuing(){return show!=null&&show.prologue!=null;}
    private void through(){
        if(sent||prologue==null||prologue.isRemoved()||prologue.stage()!=EndVisitor.PLAY)return;
        sent=true;
        PacketDistributor.sendToServer(new EndCurtain(prologue.getId(),prologue.start()));
    }
    private String layer;
    private int dye=-1;
    public static boolean libraryMode(){return show!=null&&show.library;}
    public static int library(String key,String isolate,int rgb){
        var ch=WhiteScore.get(key);
        if(ch==null&&!("white".equals(key)&&isolate==null))return 0;
        var cue=ch==null?null:ch.cue(isolate);
        if(isolate!=null&&cue==null)return 0;
        int lo=cue!=null?cue.on():ch!=null?ch.first():0;
        int hi=cue!=null?cue.off():ch==null?WhiteTiming.COUNT:ch.last()+1;
        if(start(false,lo,true)==0)return 0;
        show.library=true;show.layer=isolate;show.dye=rgb;
        show.speed=cue==null?1:.5f;
        return show.range(lo,hi);
    }
    private float shown(float partial){
        if(paused||suspended||waiting)return frame;
        return Math.clamp(base+(System.nanoTime()-began)*(WhiteTiming.FPS/1_000_000_000f)*speed,
                          first,Math.nextDown((float)until));
    }
    public static int sample(int number){
        if(number<0||number>TAKES.length)return 0;
        int i=max(0,number-1);
        if(start(true,TAKES[i][0],true)==0)return 0;
        show.take=i;show.chain=number==0;
        return show.range(TAKES[i][0],TAKES[i][1]);
    }
    private int range(int from,int end){
        first=from;until=end;frame=from;
        if(lens!=null)track(true);
        return resume();
    }
    public static int play(boolean follow,String key){
        var c=WhiteScore.get(key);
        if(c==null)return 0;
        if(start(follow,c.first(),true)==0)return 0;
        return show.range(c.first(),c.last()+1);
    }
    private static int chapter(boolean follow,int number){
        var c=WhiteScore.chapter(number);
        return c==null?0:play(follow,c.key());
    }
    public static int audio(String mode){
        if(!java.util.Set.of("mix","voice","bed","off").contains(mode))return 0;
        stem=mode;
        if(show!=null&&!show.paused)show.begin();
        return hint("火舞旋风  ·  "+switch(stem){
            case "mix"->"原片混音";case "voice"->"分离人声";case "bed"->"伴奏与音效";default->"静音";});
    }
    public static int soundSamples(){return show==null||show.clip==null?0:show.clip.samples();}
    public static int speed(float rate){
        if(show==null||rescuing()||!Float.isFinite(rate)||rate<.1f||rate>2)return 0;
        show.speed=rate;
        if(!show.paused)show.begin();
        return 1;
    }
    private void begin(){
        silence();
        base=frame;lastFilmFrame=(int)frame-1;
        began=System.nanoTime();
        var mc=Minecraft.getInstance();
        suspended=mc.isPaused();
        // The first set upload and shader compilation can cost several original
        // frames. Hold the starting pose until it has actually been rendered.
        if(!primed && lens!=null && FireFilm.available() && !suspended && !paused){
            waiting=true;return;
        }
        if(library||suspended||paused||speed<.5f||stem.equals("off"))return;
        var audio=new WhiteAudio(stem,frame,until,speed);
        if(mc.options.getSoundSourceVolume(audio.getSource())<=0 ||
                mc.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER)<=0)return;
        clip=audio;waiting=true;
        mc.getSoundManager().play(audio);
    }
    private void silence(){
        waiting=false;
        if(clip!=null){
            clip.cancel();Minecraft.getInstance().getSoundManager().stop(clip);clip=null;
        }
    }
    // Arm the picture only once the sound decoder has reached the requested frame.
    // Muted devices and unavailable resources fall back to the same monotonic clock.
    private void sync(boolean gamePaused,boolean draw){
        if(paused)return;
        if(gamePaused!=suspended){
            if(gamePaused){suspended=true;silence();}
            else begin();
        }
        if(waiting&&clip==null&&(primed||!FireFilm.available()||System.nanoTime()-began>2_000_000_000L)){
            primed=true;
            begin();
        }
        if(waiting&&clip!=null){
            if(clip.audible()!=0){began=clip.audible();waiting=false;}
            else if(System.nanoTime()-began>900_000_000L){silence();began=System.nanoTime();}
        }
        if(lens==null){frame=shown(0);return;}
        // Never count simulation ticks as displayed cels. When the client can
        // sustain 30Hz, repay a short missed exposure on the next render, using
        // the extra display frames. The original clock still owns the timeline.
        if(!draw || suspended || waiting)return;
        float target=shown(0);
        if(speed<=1 && (int)target>lastFilmFrame+1 && target<lastFilmFrame+4f){
            frame=Math.nextDown(lastFilmFrame+2f);
        }else frame=target;
        lastFilmFrame=(int)frame;
    }
    @SubscribeEvent public static void clock(RenderFrameEvent.Pre e){
        if(show!=null)show.sync(Minecraft.getInstance().isPaused(),true);
    }
    // A held movement key after fighting the dragon must not skip the film or walk into the exit.
    @SubscribeEvent public static void still(MovementInputUpdateEvent event){
        if(!rescuing()||event.getEntity()!=Minecraft.getInstance().player)return;
        var input=event.getInput();
        input.forwardImpulse=input.leftImpulse=0;
        input.up=input.down=input.left=input.right=input.jumping=false;
    }
    @SubscribeEvent public static void keys(InputEvent.Key e){
        var mc=Minecraft.getInstance();
        if(show==null||mc.screen!=null||!mc.isWindowActive()||e.getAction()==GLFW.GLFW_RELEASE)return;
        if(rescuing()){
            if(e.getKey()==GLFW.GLFW_KEY_BACKSPACE&&e.getAction()==GLFW.GLFW_PRESS)show.through();
            return;
        }
        if(e.getKey()==GLFW.GLFW_KEY_LEFT_BRACKET)step(-1);
        if(e.getKey()==GLFW.GLFW_KEY_RIGHT_BRACKET)step(1);
        if(e.getKey()==GLFW.GLFW_KEY_BACKSLASH && e.getAction()==GLFW.GLFW_PRESS)pause(!show.paused);
    }
    public static int step(int dir){
        if(rescuing())return 0;
        if(show==null)return 0;
        int f=Math.clamp((int)show.frame+dir,show.first,show.until-1);
        pause(true);show.frame=f;
        if(show.lens!=null)show.track(true);
        return 1;
    }
    public static int pause(boolean value){
        if(rescuing())return 0;
        if(show==null)return 0;
        if(!value)return resume();
        if(!show.paused){show.paused=true;show.silence();}
        return 1;
    }
    private int age;
    private final float baseYaw;
    private final int light;
    private static final int FULL=15728880;
    private static final String HINT="火舞旋风  ·  /huowu play [1–14] 跟镜   show 旁观   audio 声轨   frame 帧号   [ ] 逐帧   反斜线 暂停与继续   stop 退出";

    @SubscribeEvent public static void commands(RegisterClientCommandsEvent e){
        var cmd=Commands.literal("huowu").executes(ctx->hint(HINT))
            .then(Commands.literal("sample").executes(ctx->sample(0))
                .then(Commands.argument("take",IntegerArgumentType.integer(1,TAKES.length))
                      .executes(ctx->sample(IntegerArgumentType.getInteger(ctx,"take")))))
            .then(Commands.literal("frame").then(Commands.argument("number",IntegerArgumentType.integer(0,2583))
                    .executes(ctx->seek(IntegerArgumentType.getInteger(ctx,"number")))))
            .then(Commands.literal("audio").then(Commands.argument("stem",StringArgumentType.word())
                 .suggests((ctx,b)->net.minecraft.commands.SharedSuggestionProvider.suggest(
                        new String[]{"mix","voice","bed","off"},b))
                 .executes(ctx->audio(StringArgumentType.getString(ctx,"stem")))))
            .then(Commands.literal("speed").then(Commands.argument("rate",FloatArgumentType.floatArg(.1f,2))
                 .executes(ctx->speed(FloatArgumentType.getFloat(ctx,"rate")))))
            .then(Commands.literal("prev").executes(ctx->step(-1)))
            .then(Commands.literal("next").executes(ctx->step(1)))
            .then(Commands.literal("pause").executes(ctx->pause(true)))
            .then(Commands.literal("resume").executes(ctx->resume()))
            .then(Commands.literal("stop").executes(ctx->{stop();return 1;}));
        for(boolean film:new boolean[]{true,false})
            cmd.then(Commands.literal(film?"play":"show").executes(ctx->start(film,0,false))
                .then(Commands.argument("chapter",IntegerArgumentType.integer(1,WhiteScore.all().size()))
                    .executes(ctx->chapter(film,IntegerArgumentType.getInteger(ctx,"chapter")))));
        e.getDispatcher().register(cmd);
    }
    private static int hint(String s){
        if(Minecraft.getInstance().player!=null)Minecraft.getInstance().player.displayClientMessage(Component.literal(s),false);
        return 1;
    }
    public static boolean active(){return show!=null;}
    public static boolean filmReady(){return FireFilm.available();}
    public static float position(){return show==null?-1:show.frame;}
    public static float visualFrame(float partial){
        if(show==null)return -1;
        // Use one timestamp for the rig, shaders, subtitle and camera in each draw.
        return show.frame;
    }
    private record Caption(int from,int until,boolean tiger,String words){}
    private static final Caption[] CAPTIONS={
        new Caption(603,674,false,"火舞——"),
        new Caption(763,822,false,"旋风！"),
        new Caption(984,1010,true,"你……"),
        new Caption(1102,1182,true,"你在用火舞旋风剑法？"),
        new Caption(1184,1269,true,"这样你也会没命的！"),
        new Caption(1272,1334,false,"正是火舞旋风剑法！"),
        new Caption(1336,1431,false,"而且用到了十成的功力！"),
        new Caption(1856,1895,false,"喝！"),
        new Caption(2110,2284,false,"火舞旋风！")
    };
    // The lens belongs only to the local film. Keep the user's F1, chat and
    // other screens intact. A free rehearsal and a fight still use normal HUD.
    private static boolean filming(){
        return show!=null && show.lens!=null && Minecraft.getInstance().getCameraEntity()==show.lens;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void hideHands(RenderHandEvent event){
        if(filming())event.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void cleanShot(RenderGuiEvent.Pre event){
        if(!filming() || Minecraft.getInstance().screen!=null)return;
        event.setCanceled(true);
        drawCaption(event);
    }
    @SubscribeEvent public static void caption(RenderGuiEvent.Post event){
        if(!filming())drawCaption(event);
    }
    private static void drawCaption(RenderGuiEvent event){
        Minecraft mc=Minecraft.getInstance();
        if(show==null || mc.options.hideGui)return;
        int f=(int)visualFrame(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        var g=event.getGuiGraphics();
        if(rescuing()){
            if(f<126||f>=WhiteTiming.COUNT-76){
                String name="白猫演武    ·    退格跳至穿越";
                int x=g.guiWidth()-mc.font.width(name)-12;
                g.fill(x-5,5,g.guiWidth()-6,21,0x9c0c0e1a);
                g.drawString(mc.font,name,x,9,0xffffdfb7,false);
            }
        }
        if(show.paused||show.speed!=1){
            String state=(show.paused?"暂停  ":"")+WhiteScore.at(f).title()+"  "+f+" / 2583   ×"+show.speed
                +(show.speed<.5f?"  慢放静音":"");
            g.fill(5,5,13+mc.font.width(state),22,0xb416121c);
            g.drawString(mc.font,state,9,10,0xffffdc9d);
        }
        for(var line:CAPTIONS)if(f>=line.from && f<line.until){
            int col=line.tiger?0xffdcafff:0xffffd686;
            String speaker=line.tiger?"黑心虎":"白猫";
            int w=mc.font.width(speaker)+mc.font.width(line.words)+12;
            int left=(g.guiWidth()-w)/2, y=g.guiHeight()-57;
            g.fill(left-8,y-4,left+w+8,y+13,0xb416121c);
            g.fill(left-8,y-4,left-6,y+13,col);
            g.drawString(mc.font,speaker,left,y,col);
            g.drawString(mc.font,line.words,left+w-mc.font.width(line.words),y,0xfffff6e2);
            break;
        }
    }
    public static int start(boolean follow,int f,boolean still){
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level==null || !mc.player.isCreative() || f<0 || f>2583){
            hint("仅创造模式可以排演。");return 0;
        }
        SevenStage.stop();stop();
        show=new FireTheatre(mc,follow);
        show.frame=f;show.paused=still;
        if(follow){
            show.track(true);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.setCameraEntity(show.lens);
        }
        if(!still)show.begin();
        return 1;
    }
    public static int resume(){
        if(show==null)return hint(HINT);
        if(show.paused){show.paused=false;show.begin();}return 1;
    }
    public static int seek(int f){
        if(rescuing())return 0;
        if(f<0 || f>2583)return 0;
        if(show==null)return start(true,f,true);
        show.silence();show.take=-1;show.chain=false;
        if(f<show.first||f>=show.until){
            show.first=0;show.until=WhiteTiming.COUNT;
            show.layer=null;show.dye=-1;
        }
        show.frame=f;show.paused=true;
        if(show.lens!=null)show.track(true);
        return 1;
    }
    public static void stop(){
        var old=show;if(old==null)return;
        show=null;cue=null;drawing=null;
        var mc=Minecraft.getInstance();old.silence();
        FireFilm.release();
        if(old.lens!=null){
            if(mc.getCameraEntity()==old.lens && mc.player!=null){
                var before=old.original;
                mc.setCameraEntity(before!=null && before.level()==mc.level && !before.isRemoved()?before:mc.player);
            }
            mc.options.setCameraType(old.previous);
        }
    }
    private FireTheatre(Minecraft mc,boolean follow){
        world=mc.level;original=mc.getCameraEntity();previous=mc.options.getCameraType();
        var player=mc.player;
        var dir=Vec3.directionFromRotation(0,player.getYRot());
        back=dir.scale(-1);right=dir.cross(new Vec3(0,1,0));
        Vec3 here=player.position().add(dir.scale(8.25));
        var ground=world.clip(new ClipContext(here.add(0,2,0),here.add(0,-4,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
        center=ground.getType()==HitResult.Type.MISS?here:ground.getLocation();
        baseYaw=(float)toDegrees(atan2(-back.x,back.z));
        lens=follow?EntityType.MARKER.create(world):null;
        cast[0]=QixiaElder.TYPE.get().create(world);
        cast[1]=HeartTigerEntities.type().create(world);
        cast[16]=QixiaHeroEntities.type(QixiaIdentity.TIAOTIAO).create(world);
        for(int i=2;i<16;i++){
            var type=i==2?QixiaFoeVariant.NIU_XUANFENG:i==3?QixiaFoeVariant.ZHU_WUJIE:
                    i%3==0?QixiaFoeVariant.YING_WEI:QixiaFoeVariant.LOU_LUO;
            var foe=QixiaFoeEntities.type(type).create(world);
            QixiaFoeGear.equip(foe);
            cast[i]=foe;
        }
        for(int i=0;i<cast.length;i++){
            var m=cast[i];
            originalHand[i]=m.getMainHandItem().copy();originalOff[i]=m.getOffhandItem().copy();
            m.setSilent(true);m.setNoAi(true);m.setNoGravity(true);m.setAggressive(true);
            if(m instanceof NpcStance stance)stance.carryMode(NpcStance.READY);
        }
        light=net.minecraft.client.renderer.LevelRenderer.getLightColor(world,BlockPos.containing(center.add(0,1,0)))|0x00b000b0;
    }
    private Vec3 world(double x,double y,double z){return center.add(right.scale(x)).add(back.scale(z)).add(0,y,0);}
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut e){stop();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var s=show;if(s==null)return;
        var mc=Minecraft.getInstance();
        if(s.prologue!=null){
            if(!s.prologue.isRemoved()&&s.prologue.stage()==EndVisitor.FALL){
                var next=s.prologue;
                stop();
                EndLens.afterReel(mc,next);
                return;
            }
            if(s.prologue.isRemoved()||s.prologue.stage()!=EndVisitor.PLAY||s.world!=mc.level||
                    mc.player==null||!s.prologue.belongs(mc.player)){stop();return;}
            if(mc.player.hurtTime>0||mc.player.isPassenger()||mc.player.isFallFlying()){
                // Hand control back on danger. Re-enter the film on safety, never advance the quest here.
                stop();return;
            }
        }
        if(mc.level!=s.world || mc.player==null || s.prologue==null&&!mc.player.isCreative() || !mc.player.isAlive() ||
                mc.player.distanceToSqr(s.center)>48*48 ||
                s.lens!=null && mc.getCameraEntity()!=s.lens ||
                (s.prologue==null && s.age>8 && mc.options.keyShift.isDown() && mc.screen==null)){stop();return;}
        s.age++;
        s.sync(mc.isPaused(),false);
        if(s.suspended)return;
        if(!s.paused&&!s.waiting&&s.frame>=Math.nextDown((float)s.until)){
            if(s.prologue!=null){s.through();return;}
            if(s.library&&s.layer!=null){
                s.paused=true;s.range(s.first,s.until);return;
            }
            if(!s.chain||s.take+1>=TAKES.length){stop();return;}
            s.silence();s.paused=true;
            int[] next=TAKES[++s.take];s.range(next[0],next[1]);
        }
        if(s.lens!=null)s.track(s.paused);
    }

    // Camera shots [first frame, camera x y z, target x y z, vertical FOV, roll].
    // Each cut resets interpolation. Within a shot the camera glides around the focal point.
    private static final float[][] CAMERA={
        {0,-2,1.54f,3.82f,-1.1f,1.36f,0,48,0},{57,.22f,1.6f,3.2f,-1.07f,1.35f,0,41,-2},
        {75,.46f,1.86f,4.38f,0,1.42f,0,48,3},{107,-.72f,1.14f,6.38f,.4f,1.38f,0,48,0},
        {132,-1.6f,.48f,3.03f,-.98f,.68f,0,37,-4},{159,-1.1f,1.58f,5.19f,.43f,1.35f,0,47,0},
        {184,-1.23f,1.77f,3.95f,.94f,1.53f,0,38,5},{208,.16f,1.36f,5.65f,1.18f,1.39f,0,42,-4},
        {255,-.23f,1.75f,6.61f,1.8f,1.47f,0,53,3},{294,-.7f,2.51f,5.77f,0,1.09f,0,48,0},
        {310,.93f,1.44f,2.9f,-.19f,1.42f,0,29,0},{325,-2.37f,1.77f,5.2f,0,1,0,49,-5},
        {352,.87f,1.51f,4.3f,0,1.25f,0,47,4},{390,-1.21f,1.33f,5.1f,0,1.2f,0,43,0},
        {430,1.2f,1.74f,3.67f,0,1.23f,0,39,2},{460,-1.5f,1.48f,5.59f,0,1.18f,0,46,-3},
        {495,0,12,1.17f,0,0,0,56,0},{548,-2.74f,1.25f,6.99f,0,1.15f,0,51,0},
        {578,1.4f,1.31f,4.5f,0,1.18f,0,46,4},{667,1.4f,.64f,6.54f,0,1.93f,0,54,-4},
        {689,.36f,11.21f,1.9f,0,2,0,53,3},{732,-1.8f,2.17f,11,0,3.1f,0,55,-2},
        {818,-4.9f,2.2f,6.82f,-2,1.22f,.4f,54,0},{925,.74f,1.23f,6.48f,2.4f,1.44f,0,47,-3},
        {950,-2.69f,1.66f,5.16f,-.68f,1.62f,0,46,3},{985,.37f,1.34f,5.05f,2.9f,1.38f,0,42,-2},
        {1014,-1.43f,1.05f,5.71f,-.68f,1.74f,0,47,0},{1053,-.27f,6.4f,3.76f,-.64f,1.72f,0,48,5},
        {1082,.76f,1.86f,4.36f,2.94f,1.46f,0,43,-3},{1142,1.47f,.53f,3.74f,3.08f,.54f,0,35,0},
        {1172,.84f,1.72f,4.89f,3.22f,1.63f,0,45,4},{1205,1.14f,2.18f,3.94f,3.58f,1.83f,0,38,0},
        {1262,1.09f,1.86f,4.81f,-.66f,1.56f,0,49,4},{1342,-.3f,8,1.2f,-.66f,1,0,59,6},
        {1370,-2.74f,1.4f,7.34f,-.66f,4.37f,0,60,-2},{1410,-1.73f,3.44f,8.92f,-.66f,72,0,59,-2},
        {1462,-1.53f,8.1f,32,-.65f,96,0,85,2},{1516,-81,18,313,-.65f,82,0,72,0},
        {1540,-2.62f,1.26f,10.32f,-.59f,9.67f,0,94,0},{1556,1.2f,1.04f,8.71f,.3f,.99f,0,55,0},
        {1685,1.44f,1.84f,5.86f,3.5f,1.24f,0,41,4},{1744,-2,1.54f,10.67f,1.2f,2.82f,0,54,-3},
        {1848,-3,3.61f,6.98f,-.78f,3.46f,0,55,2},{1902,1.04f,1.46f,5.83f,2.17f,1.34f,0,47,0},
        {1962,-2.45f,1.81f,9.75f,.53f,3.52f,0,55,2},{2008,-1.97f,4.12f,6.92f,-.63f,3.69f,0,44,-3},
        {2047,-2.63f,1.01f,10.02f,.55f,6.74f,0,84,0},{2096,1.24f,1.83f,4.46f,-.73f,1.53f,0,34,0},
        {2135,-1.84f,3.44f,9.2f,-.64f,4.01f,0,50,0},{2182,1.05f,2.07f,4.63f,2.26f,1.72f,0,39,0},
        {2209,-3.54f,4.47f,8.2f,.44f,4.23f,0,52,-3},{2252,-2.66f,2.81f,10.64f,.86f,2.67f,0,52,-4},
        {2278,-.39f,2.36f,7.55f,2.24f,2.12f,0,51,4},{2304,-2.6f,2.19f,9.9f,1.01f,1.8f,0,61,0},
        {2447,3.08f,1.25f,9.46f,1.17f,1.67f,0,52,2},{2505,2.07f,1.07f,8.79f,1.3f,1.49f,0,55,0}
    };
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void keepSetClear(RenderPlayerEvent.Pre e){
        if(show!=null && show.lens!=null && e.getEntity()==Minecraft.getInstance().player)e.setCanceled(true);
    }
    private Vec3 cameraTarget=Vec3.ZERO, cameraOrigin=Vec3.ZERO;
    // Carve out a viewing corridor from the staged extras only. The real world stays untouched.
    private boolean foreground(Vec3 p,float radius){
        if(lens==null)return false;
        Vec3 line=cameraTarget.subtract(cameraOrigin);
        Vec3 offset=p.subtract(cameraOrigin);
        double percent=offset.dot(line)/max(.01,line.lengthSqr());
        if(offset.lengthSqr()<radius*radius*1.8)return true;
        if(percent<0 || percent>.96)return false;
        return line.scale(percent).distanceToSqr(offset)<radius*radius;
    }
    private int cut=-1;
    private float roll,field;
    private void track(boolean reset){
        int i=0;
        while(i+1<CAMERA.length && frame>=CAMERA[i+1][0])++i;
        float[] k=CAMERA[i];
        float t=ramp(frame,k[0],i+1<CAMERA.length?CAMERA[i+1][0]:2584);
        float recoil=pulse(frame,2277,2288,2304,2351)+.45f*pulse(frame,1517,1526,1532,1553);
        double az=(t-.5)*.15,dx=k[1]-k[4],dz=k[3]-k[6];
        Vec3 p=world(k[4]+dx*cos(az)+dz*sin(az),k[2]+.18*t+.045*recoil*sin(frame*1.47),
                k[6]+dz*cos(az)-dx*sin(az));
        Vec3 target=world(k[4],k[5],k[6]);
        if(frame<57)target=world(tween(frame,0,-1.27f,23,-1.76f,50,-.88f),1.34,0);
        if(frame>=57 && frame<75)target=world(-1,1.43,0);
        if(frame>=1822 && frame<1848)target=world(.08,1.96,0);
        // A world-space spring arm for close shots. Hard cuts reset the camera history below.
        if(p.distanceToSqr(target)<22*22){
            var occluder=world.clip(new ClipContext(target,p,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,lens));
            if(occluder.getType()==HitResult.Type.BLOCK){
                double span=target.distanceTo(occluder.getLocation());
                if(span>.86)p=target.add(p.subtract(target).normalize().scale(span-.24));
            }
        }
        cameraOrigin=p;cameraTarget=target;
        Vec3 look=target.subtract(p);
        float yaw=(float)toDegrees(atan2(-look.x,look.z)),pitch=(float)-toDegrees(atan2(look.y,look.horizontalDistance()));
        roll=k[8]+recoil*1.4f*(float)cos(frame*.8);field=k[7]-1.65f*t+recoil*2;
        Vec3 prev=reset || i!=cut?p:lens.position();
        if(frame>=1082&&frame<1142 || frame>=1172&&frame<1262 || frame>=2096&&frame<2135 || frame>=2182&&frame<2209)field*=.76f;
        if(frame>=1082&&frame<1142 || frame>=1172&&frame<1262 || frame>=2182&&frame<2209){
            target=target.add(0,.28,0);
            look=target.subtract(p);pitch=(float)-toDegrees(atan2(look.y,look.horizontalDistance()));
        }
        lens.xOld=lens.xo=prev.x;lens.yOld=lens.yo=prev.y;lens.zOld=lens.zo=prev.z;
        lens.yRotO=reset || i!=cut?yaw:yaw+Mth.wrapDegrees(lens.getYRot()-yaw);
        lens.xRotO=reset || i!=cut?pitch:lens.getXRot();
        lens.setPos(p.x,p.y-lens.getEyeHeight(),p.z);lens.setYRot(yaw);lens.setXRot(pitch);
        cut=i;
    }
    @SubscribeEvent public static void lens(ViewportEvent.ComputeFov e){
        if(show!=null&&show.lens!=null && e.usedConfiguredFov())e.setFOV(show.field);
    }
    @SubscribeEvent public static void tilt(ViewportEvent.ComputeCameraAngles e){
        if(show!=null && show.lens!=null)e.setRoll(show.roll);
    }
    private static double tween(float f,float... key){
        for(int i=2;i<key.length;i+=2)if(f<=key[i])return key[i-1]+(key[i+1]-key[i-1])*ramp(f,key[i-2],key[i]);
        return key[key.length-1];
    }
    void gear(Mob m,EquipmentSlot slot,ItemStack stack){
        if(!ItemStack.isSameItemSameComponents(m.getItemBySlot(slot),stack))m.setItemSlot(slot,stack.copy());
    }
    private void actor(int index,float f,double x,double y,double z,float turn,Vec3 eye,PoseStack stack,
                       MultiBufferSource.BufferSource buffers,float partial){
        var m=cast[index];
        int role=min(index,4);
        if(index==CAT){
            // The airborne blade leaves the hand at takeoff. The later silver arc is a trail.
            boolean released=(f>=578&&f<948 && !(f>=782&&f<806))||f>=1342 && !WhiteCrescent.shown(f);
            gear(m,EquipmentSlot.MAINHAND,released?ItemStack.EMPTY:sword);
            gear(m,EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        }else if(index>=4 && f>=818)gear(m,EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        else if(index>=4 && f<818)gear(m,EquipmentSlot.MAINHAND,dao);
        var pos=world(x,y,z);
        if(index>=GUARD && (foreground(pos.add(0,1,0),1.29f) || foreground(pos.add(0,1.8,0),1.08f)))return;
        m.setPos(pos);m.xOld=m.xo=pos.x;m.yOld=m.yo=pos.y;m.zOld=m.zo=pos.z;
        float yaw=baseYaw+turn;
        m.setYRot(yaw);m.yRotO=m.yHeadRot=m.yHeadRotO=m.yBodyRot=m.yBodyRotO=yaw;
        m.tickCount=120+(int)(f/1.5f);
        drawing=m;cue=new Cue(role,max(0,index-4),f,true);
        if(library)com.guoman.dimension.client.fx.MartialLibrary.white(m,cue,true,layer,dye);
        stack.pushPose();
        try{
            stack.translate(pos.x-eye.x,pos.y-eye.y,pos.z-eye.z);
            var renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(m);
            int illumination=role==CAT&&f>=934&&f<2360||role==TIGER&&f>1890&&f<2300?FULL:light;
            renderer.render(m,yaw,partial,stack,buffers,illumination);
        }finally{cue=null;drawing=null;stack.popPose();}
    }
    private void people(float f,Vec3 eye,PoseStack stack,MultiBufferSource.BufferSource buf,float partial){
        double x=tween(f,0,-3.73f,54,-1.41f,83,-.64f,107,-1.02f,154,-1.05f,174,-.19f,
            260,.83f,286,0,322,0,366,.61f,412,-.63f,466,.53f,491,0,810,0,939,-.65f,2187,-.65f,2286,2.1f,2360,1.14f);
        double y=tween(f,0,.61f,54,.45f,70,.01f,100,.02f,136,0,163,.58f,231,.51f,268,.72f,282,0,
                        381,0,398,.36f,421,0,464,0,479,.47f,491,0,2216,0,2278,.35f,2310,0);
        float turn=(float)tween(f,0,-70,53,-55,66,-17,77,-64,134,-40,155,-73,269,-65,316,0,355,49,406,-41,452,26,497,0,549,-4,956,-28,1208,-36,1280,-19,1850,-8,2147,-19,2287,-59);
        if(f<2381)actor(CAT,f,x,y,0,turn,eye,stack,buf,partial);
        if(f>=68&&f<315){
            double bx=tween(f,68,1.07f,93,.77f,127,1.02f,161,1.18f,255,2.32f,291,5.86f);
            double by=.56*pulse(f,97,112,127,146)+.87*pulse(f,251,268,273,301);
            actor(BULL,f,bx,by,0,58,eye,stack,buf,partial);
        }
        if(f>=815&&f<934){
            gear(cast[PIG],EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            actor(PIG,f,tween(f,820,-.88f,899,-2.18f,936,-4.82f),.04f+abs(sin(f*.3))*.13f,.81f,
                    f>877?65:-39,eye,stack,buf,partial);
        }
        if(f>=910 && f<2447){
            double bx=tween(f,910,2.5f,1022,2.74f,1160,3.15f,1225,3.77f,1702,3.59f,
                    1733,5.11f,1830,1.75f,1899,2.15f,2072,2.62f,2224,2.24f,2282,2.11f,2350,3.3f);
            double by=.21*pulse(f,1199,1218,1226,1262)+2.08*pulse(f,1750,1808,1829,1880)
                +1.16*pulse(f,1962,1990,2057,2104)+.97*pulse(f,2278,2303,2321,2348);
            actor(TIGER,f,bx,by,-.08f,(float)tween(f,912,34,1111,41,1231,22,1684,37,1732,-116,1836,62,1919,28,
                    2143,37,2220,20,2285,53),eye,stack,buf,partial);
        }
        if(f>=2447){
            var anchor=cast[TIGER];
            var target=world(1.12f,0,0);
            anchor.setPos(target);anchor.xOld=anchor.xo=target.x;anchor.yOld=anchor.yo=target.y;anchor.zOld=anchor.zo=target.z;
            com.guoman.dimension.client.fx.FireLight.sample(anchor,new Cue(TIGER,0,f,true));
            com.guoman.dimension.client.fx.MartialLibrary.white(anchor,new Cue(TIGER,0,f,true),true,null,-1);
        }
        if(f>=293 && f<=922 || f>=1556&&f<1850 || f>=2252){
            int total=f<810?12:8;
            for(int j=0;j<total;j++){
                double a=2*PI*j/total;
                double rad,up=0;float face;
                if(f<813){
                    float t=f-j*13;
                    if(f<492){
                        rad=tween(t,214,4.6f,305,2.67f,321,1.1f,339,2.86f,372,4.32f);
                        up=1.19*pulse(t,294,308,319,334)+1.39*pulse(t,325,336,341,360);
                        a+=.003*f;
                    }else{
                        a+=.002*f;
                        rad=tween(f,492,5.22f,545,3.65f,571,2.62f,661,3.68f,748,5.48f);
                        up=1.56*pulse(f,661+j*5,701+j*5,716+j*5,763+j*5);
                    }
                    face=(float)toDegrees(atan2(cos(a),-sin(a)));
                }else if(f<945){
                    double px=1.51-(f-813)*.056+(j%4)*1.49, pz=-2.32+j*.64;
                    actor(j+4,f,px,.12*abs(sin(f*.414+j)),pz,79,eye,stack,buf,partial);continue;
                }else if(f<1850){
                    a+=(f-1556)*.028;
                    rad=5.38-3.47*ramp(f,1560,1818);
                    up=3.64*pulse(f,1574+j*12,1712+j*9,1817,1839);
                    face=(float)toDegrees(atan2(-cos(a),sin(a)));
                }else{
                    rad=3.71+3.45*ramp(f,2282+j*4,2355);
                    up=1.26*pulse(f,2282+j*3,2302+j*3,2340,2373)+
                            1.66*pulse(f,2474+j*4,2511+j*4,2522+j*4,2578);
                    if(f>=2447){rad=3.22+1.1*ramp(f,2474,2542);a+=.003*(f-2447);}
                    face=(float)toDegrees(atan2(cos(a),-sin(a)));
                }
                actor(j+4,f,rad*cos(a),up,rad*sin(a),face,eye,stack,buf,partial);
            }
        }
    }
    private void block(PoseStack ps,MultiBufferSource buf,Vec3 eye,Vec3 pos,double dx,double dy,double dz,
                       float angle,float rot,boolean wood){
        if(dx<.51 && foreground(pos,wood?.98f:.56f))return;
        Vec3 p=pos.subtract(eye);
        ps.pushPose();
        ps.translate(p.x,p.y,p.z);
        ps.mulPose(Axis.YP.rotationDegrees(baseYaw*-1));
        ps.mulPose(Axis.ZP.rotation(angle));
        ps.mulPose(Axis.XP.rotation(rot));
        ps.scale((float)dx,(float)dy,(float)dz);ps.translate(-.5f,-.5f,-.5f);
        var state=wood?Blocks.SPRUCE_LOG.defaultBlockState():Blocks.ANDESITE.defaultBlockState();
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state,ps,buf,light,OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }
    private void debris(float f,Vec3 eye,PoseStack ps,MultiBufferSource.BufferSource buf){
        if(f<106){
            // The timber enters from screen right. Its two halves separate before the face close-up.
            double x=tween(f,0,.25f,36,.78f,55,.58f,65,-.97f,81,-.14f,106,1.3f);
            float s=ramp(f,59,77),t=ramp(f,67,104);
            for(int side:new int[]{-1,1})block(ps,buf,eye,world(x+side*(.61+s*.84+t*1.14),
                    1.25+side*t*1.13-.86*t*t,.14-.59*ramp(f,40,59)+.34*t),
                    .55,1.24,.56,(float)(PI/2)+side*t*2.06f,t*1.45f,true);
        }
        if(f>=575 && f<769 || f>=1342 && f<1499){
            boolean cast=f>=1342;
            int count=cast?1:8;
            for(int i=0;i<count;i++){
                double a=f*.094+i*PI*.25;
                double t=cast?ramp(f,1342,1445):ramp(f,575,735);
                double rad=cast?0:.4+2.6*min(1,t*4);
                Vec3 p=world((cast?-.65:0)+rad*cos(a),cast?2.14+93.86*t:1.26+2.18*t+.71*sin(a*2+t),rad*sin(a)).subtract(eye);
                ps.pushPose();ps.translate(p.x,p.y,p.z);
                if(cast){
                    ps.mulPose(Axis.YP.rotation(f*.18f));
                    SevenBlade.sword(buf,new org.joml.Matrix4f(ps.last().pose()).scale(.048f),SevenBlade.ELDER,FULL,sword);
                }else{
                    ps.mulPose(Axis.YP.rotation((float)-a));
                    ps.mulPose(Axis.ZP.rotation(1.31f+.76f*(float)sin(a)));
                    ps.scale(.94f,.94f,.94f);
                    Minecraft.getInstance().getItemRenderer().renderStatic(i%2==0?dao:dart,
                        ItemDisplayContext.NONE,FULL,OverlayTexture.NO_OVERLAY,ps,buf,world,i);
                }
                ps.popPose();
            }
        }
        if(f>=667&&f<908 || f>=1519&&f<2095 || f>=2268){
            int n=com.guoman.dimension.client.fx.BladeLight.quality()==0?9:27;
            for(int j=0;j<n;j++){
                double t=j*.61803+f*.0091;t-=floor(t);
                double a=j*2.4+f*.052;
                double rad=5.74-4.38*t,up=4.67*t*t+.1;
                if(f>2267){
                    t=ramp(f,2274+j*2,2364+j*2);
                    if(f>=2460)t=ramp(f,2466+j*2,2550+j*2);
                    a=j*2.401;rad=.63+t*6.44;up=.19+sin(t*PI)*(1.17+j%6*.53);
                }
                float size=.088f+.041f*(j%5);
                boolean wood=j%6==0;
                block(ps,buf,eye,world(rad*cos(a),up,rad*sin(a)),size,wood?size*3.7f:size,size,
                        f*.114f+j,f*.078f+j,wood);
            }
        }
    }
    // Dedicated camera. Free observation and ordinary encounters keep world-space rendering.
    private static boolean onSet(RenderLevelStageEvent e){
        if(show==null || show.lens==null || !FireFilm.available())return false;
        float frame=visualFrame(e.getPartialTick().getGameTimeDeltaPartialTick(false));
        return frame>=0&&frame<WhiteTiming.COUNT;
    }
    static boolean inTake(){return FireFilm.drawing();}
    void model(int index,float f,float yaw,PoseStack stack,MultiBufferSource.BufferSource buffers){
        var m=cast[index];
        m.setPos(center);m.xOld=m.xo=center.x;m.yOld=m.yo=center.y;m.zOld=m.zo=center.z;
        m.setYRot(yaw);m.yRotO=m.yHeadRot=m.yHeadRotO=m.yBodyRot=m.yBodyRotO=yaw;
        m.tickCount=120+(int)(f/1.5f);
        drawing=m;cue=new Cue(min(index,GUARD),max(0,index-4),f,true);
        try{
            var renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(m);
            renderer.render(m,yaw,0,stack,buffers,FULL);
        }finally{cue=null;drawing=null;}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void film(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL || !onSet(e) ||
                Minecraft.getInstance().level!=show.world)return;
        FireFilm.expose(show,min(2583,visualFrame(e.getPartialTick().getGameTimeDeltaPartialTick(false))));
        show.primed=true;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void render(RenderLevelStageEvent e){
        var s=show;
        if(s==null || e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES || onSet(e) ||
                Minecraft.getInstance().level!=s.world)return;
        var eye=e.getCamera().getPosition();
        var stack=e.getPoseStack();
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        float partial=s.paused?0:e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float frame=visualFrame(partial);
        if(s.library){
            var ch=WhiteScore.at(frame);
            var part=ch.cue(s.layer);
            boolean defense=part!=null?WhiteScore.defender(part):
                       frame>=925&&frame<950||frame>=984&&frame<1005||frame>=1082&&frame<1262||
                       frame>=1688&&frame<1739||frame>=1902&&frame<1966||frame>=2005&&frame<2025||
                       frame>=2186&&frame<2209;
            s.actor(defense?TIGER:CAT,frame,0,0,0,0,eye,stack,buffers,partial);
            buffers.endBatch();return;
        }
        com.guoman.dimension.client.fx.FireSky.stage(s.world(-.65,0,0),s.world(2.11,0,-.08),frame);
        s.people(frame,eye,stack,buffers,partial);
        s.debris(frame,eye,stack,buffers);
        buffers.endBatch();
    }
}
