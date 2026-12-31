package com.guoman.dimension.client.rig;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.fx.MartialLibrary;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.epic.ArtScore;
import com.guoman.dimension.volumes.qixia.epic.WhiteScore;
import com.guoman.dimension.volumes.qixia.epic.WhiteTiming;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.epic.ArtScore.ramp;
import static java.lang.Math.*;

/** A local, walk-around inspection of the seven forms. Never inserts an actor into a level,
 * writes a block or executes an attack. Only the opt-in film changes the local camera. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class SevenStage {
    private static SevenStage show;
    private final ClientLevel level;
    private final Vec3 center,right,front;
    private final float yaw;
    private final Map<String,Mob> cast=new HashMap<>();
    private ArtLens lens;
    private float position,speed=1;
    private int first,last;
    private String selection="";
    private String isolated;
    private int color=-1;
    private boolean paused;
    private int still;
    private Mob rendering;
    private ArtPose pose;
    private SevenStage(Minecraft mc){
        level=mc.level;
        var p=mc.player;var dir=Vec3.directionFromRotation(0,p.getYRot());
        right=dir.cross(new Vec3(0,1,0));front=dir.scale(-1);
        var here=p.position().add(dir.scale(5.85));
        var ground=level.clip(new ClipContext(here.add(0,1.5,0),here.add(0,-4,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        center=ground.getType()==HitResult.Type.MISS?here:ground.getLocation();
        yaw=(float)toDegrees(atan2(-front.x,front.z));
    }
    static ArtPose current(Mob actor){return show!=null&&show.rendering==actor?show.pose:null;}
    public static boolean active(){return show!=null;}
    static boolean inLens(){return show!=null&&show.lens!=null;}
    private float time(float partial){
        float f=paused?position:position+1.5f*speed*partial;
        return Math.clamp(f,first,last);
    }
    public static float frame(float partial){return show==null?-1:show.time(partial);}
    public static void stop(){
        var s=show;show=null;
        if(s!=null&&s.lens!=null){s.lens.close(Minecraft.getInstance());ArtScenery.release();}
    }
    private static java.util.stream.Stream<String> arts(boolean all){
        var both=java.util.stream.Stream.concat(ArtScore.all().stream().map(ArtScore.Track::key),
                WhiteScore.all().stream().map(WhiteScore.Chapter::key));
        return all?java.util.stream.Stream.concat(both,java.util.stream.Stream.of("white")):both;
    }
    public static int film(String key){
        if(key.equals("white"))return FireTheatre.start(true,0,false);
        if(WhiteScore.get(key)!=null)return FireTheatre.play(true,key);
        if(play(key)==0)return 0;
        var mc=Minecraft.getInstance();
        show.lens=new ArtLens(mc);show.frameLens(0);
        return 1;
    }
    private ArtScore.Track track(float f){return selection.isEmpty()?ArtScore.primary(f):ArtScore.get(selection);}
    private Vec3 subject(ArtScore.Track move,float f){
        float raw=f;f=ArtScore.cel(f);
        double x=0,z=0;
        switch(move.key()){
            case "changhong" -> {x=-.69+.7*ramp(f,7,53);z=-.31+.82*ramp(f,251,300);}
            case "ice" -> x=1.1*(1-ramp(f,345,384));
            case "rain" -> z=-.6*ramp(f,497,534)+.51*ramp(f,611,632);
            case "ice_stream" -> {float cross=1-ramp(f,745,765);x=1.54*cross;z=.07-.43*cross;}
            case "purple_dive" -> {
                x=-1.43*ramp(f,1037,1045)+2.67*ramp(f,1045,1059)-1.24*ramp(f,1059,1075);
                z=-.57+.74*ramp(f,1038,1051);
            }
            case "thunder" -> x=-.54+.77*ramp(f,1151,1175);
            case "wind" -> x=-.98+1.09*ramp(f,1382,1416);
        }
        return new Vec3(x,move.peak()*move.sample(raw).height(),z);
    }
    private void frameLens(float partial){
        float f=time(partial);var t=track(f);if(t==null)return;
        Vec3 p=subject(t,f);
        if(t.key().equals("ice_stream")&&f<765)p=new Vec3(0,0,0);
        var mark=center.add(right.scale(p.x)).add(front.scale(p.z)).add(0,p.y,0);
        lens.update(f,mark,right,front);
    }
    @SubscribeEvent public static void before(RenderFrameEvent.Pre ev){
        ArtScenery.beginFrame();
        var s=show;if(s!=null&&s.lens!=null)
            s.frameLens(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
    }
    @SubscribeEvent public static void fov(ViewportEvent.ComputeFov e){
        if(show!=null&&show.lens!=null&&e.usedConfiguredFov())e.setFOV(show.lens.field);
    }
    @SubscribeEvent public static void bank(ViewportEvent.ComputeCameraAngles e){
        if(show!=null&&show.lens!=null)e.setRoll(show.lens.bank);
    }
    @SubscribeEvent public static void hand(RenderHandEvent e){
        if(show!=null&&show.lens!=null)e.setCanceled(true);
    }
    private static int hint(String s){
        var mc=Minecraft.getInstance();if(mc.player!=null)mc.player.displayClientMessage(Component.literal(s),true);
        return 0;
    }
    private static boolean permitted(){
        var mc=Minecraft.getInstance();
        return mc.player!=null&&mc.player.isCreative()&&mc.level!=null;
    }
    public static int play(String key){
        if(!permitted())return hint("逐帧演武仅限创造模式");
        if(key.equals("white")||WhiteScore.get(key)!=null)return FireTheatre.library(key,null,-1);
        var t=ArtScore.get(key);
        if(!key.isEmpty() && t==null)return hint("选择招式或用 /qixiafx play 连播");
        stop();FireTheatre.stop();
        show=new SevenStage(Minecraft.getInstance());
        show.selection=key;show.first=t==null?0:t.first();show.last=t==null?ArtScore.COUNT-1:t.last();
        show.position=show.first;
        return 1;
    }
    public static int seek(int f){
        if(FireTheatre.active())return FireTheatre.seek(f);
        if(!permitted() || f<0 || f>=ArtScore.COUNT)return 0;
        if(show==null && play("")==0)return 0;
        if(f<show.first||f>show.last){show.selection="";show.isolated=null;show.color=-1;show.first=0;show.last=ArtScore.COUNT-1;}
        show.position=f;show.paused=true;show.still=0;
        return 1;
    }
    static String solo(){return show==null?null:show.isolated;}
    public static int solo(String key,String shape,String color){
        var track=ArtScore.get(key);
        if(!color.isEmpty()&&!color.matches("[a-fA-F0-9]{6}"))return hint("需要六位颜色，如 ff7820");
        var white=WhiteScore.get(key);
        if(white!=null){
            if(white.cue(shape)==null)return hint("此招中没有这一层，可用 Tab 查看");
            return FireTheatre.library(key,shape,color.isEmpty()?-1:Integer.parseInt(color,16));
        }
        if(track==null)return hint("招式名无效，可用 Tab 补全");
        var part=track.cue(shape);
        if(part==null)return hint("此招中没有这一层，可用 Tab 查看");
        int first=max(part.on(),track.first()),last=min(part.off(),track.last());
        if(last<=first)return hint("此招中没有这一层，可用 Tab 查看");
        if(play(key)==0)return 0;
        show.first=first;show.last=last;show.position=first;
        show.isolated=shape;show.speed=.5f;
        show.color=color.isEmpty()?-1:Integer.parseInt(color,16);
        return 1;
    }
    private static int step(int delta){
        if(FireTheatre.active())return FireTheatre.step(delta);
        if(show==null)return hint("先用 /qixiafx play 开始");
        return seek(Math.clamp((int)show.position+delta,0,ArtScore.COUNT-1));
    }
    public static int paused(boolean v){
        if(FireTheatre.active())return FireTheatre.pause(v);
        if(show==null)return 0;
        if(!v&&show.position>=show.last)show.position=show.first;
        show.paused=v;show.still=0;return 1;
    }
    public static int speed(float v){
        if(FireTheatre.active())return FireTheatre.speed(v);
        if(show==null || !Float.isFinite(v) || v<.1f || v>2)return 0;
        show.speed=v;return 1;
    }
    @SubscribeEvent public static void commands(RegisterClientCommandsEvent event){
        event.getDispatcher().register(Commands.literal("qixiafx")
            .executes(c->play(""))
            .then(Commands.literal("film").executes(c->film(""))
                .then(Commands.argument("art",StringArgumentType.word()).suggests((c,b)->SharedSuggestionProvider.suggest(
                        arts(true),b))
                    .executes(c->film(StringArgumentType.getString(c,"art")))))
            .then(Commands.literal("play").executes(c->play(""))
                .then(Commands.argument("art",StringArgumentType.word()).suggests((c,b)->SharedSuggestionProvider.suggest(
                        arts(true),b))
                    .executes(c->play(StringArgumentType.getString(c,"art")))))
            .then(Commands.literal("solo")
                .then(Commands.argument("art",StringArgumentType.word()).suggests((c,b)->SharedSuggestionProvider.suggest(
                        arts(false),b))
                .then(Commands.argument("layer",StringArgumentType.word()).suggests((c,b)->{
                    var key=StringArgumentType.getString(c,"art");
                    var white=WhiteScore.get(key);
                    if(white!=null)return SharedSuggestionProvider.suggest(white.names(),b);
                    var track=ArtScore.get(key);
                    return track==null?b.buildFuture():SharedSuggestionProvider.suggest(
                            Arrays.stream(track.layers()).map(track::cueName),b);
                }).executes(c->solo(StringArgumentType.getString(c,"art"),StringArgumentType.getString(c,"layer"),""))
                .then(Commands.argument("rgb",StringArgumentType.word()).executes(c->solo(StringArgumentType.getString(c,"art"),
                    StringArgumentType.getString(c,"layer"),StringArgumentType.getString(c,"rgb")))))))
            .then(Commands.literal("frame").then(Commands.argument("f",IntegerArgumentType.integer(0,max(WhiteTiming.COUNT,ArtScore.COUNT)-1))
                .executes(c->seek(IntegerArgumentType.getInteger(c,"f")))))
            .then(Commands.literal("speed").then(Commands.argument("n",FloatArgumentType.floatArg(.1f,2f))
                .executes(c->speed(FloatArgumentType.getFloat(c,"n")))))
            .then(Commands.literal("pause").executes(c->paused(true)))
            .then(Commands.literal("resume").executes(c->paused(false)))
            .then(Commands.literal("next").executes(c->step(1)))
            .then(Commands.literal("prev").executes(c->step(-1)))
            .then(Commands.literal("stop").executes(c->{stop();FireTheatre.stop();return 1;})));
    }
    @SubscribeEvent public static void keys(InputEvent.Key e){
        var mc=Minecraft.getInstance();
        if(show==null || mc.screen!=null || e.getAction()==GLFW.GLFW_RELEASE || !mc.isWindowActive())return;
        if(e.getKey()==GLFW.GLFW_KEY_LEFT_BRACKET)step(-1);
        if(e.getKey()==GLFW.GLFW_KEY_RIGHT_BRACKET)step(1);
        if(e.getKey()==GLFW.GLFW_KEY_BACKSLASH && e.getAction()==GLFW.GLFW_PRESS)paused(!show.paused);
    }
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut e){stop();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var s=show;if(s==null)return;var mc=Minecraft.getInstance();
        if(mc.level!=s.level||!permitted()||FireTheatre.active()||!mc.player.isAlive()
                ||mc.player.distanceToSqr(s.center)>48*48||s.lens!=null&&(!s.lens.inUse(mc)
                   ||mc.screen==null&&mc.options.keyShift.isDown())){stop();return;}
        if(s.paused || mc.isPaused())return;
        if(s.position>=s.last){if(++s.still>4)stop();return;}
        s.position=min(s.last,s.position+s.speed*1.5f);
    }
    @SubscribeEvent public static void caption(RenderGuiEvent.Post event){
        var s=show;var mc=Minecraft.getInstance();
        if(s==null||mc.options.hideGui||mc.screen!=null)return;
        var g=event.getGuiGraphics();
        int f=(int)s.time(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        var track=s.selection.isEmpty()?ArtScore.primary(f):ArtScore.get(s.selection);
        if(track==null)return;
        String name=track.title()+(s.isolated==null?"":"  ·  "+s.isolated),control=(s.paused?"暂停":"演武")+"  "+f+" / "+s.last+"   ×"+s.speed;
        int x=g.guiWidth()/2,y=g.guiHeight()-67;
        int w=max(mc.font.width(control)+20,mc.font.width(name)+22);
        g.fill(x-w/2,y-2,x+w/2,y+23,0xb0132025);
        g.fill(x-w/2,y-2,x-w/2+1+(w-1)*(f-s.first)/max(1,s.last-s.first),y-1,0xffe8c27c);
        g.drawCenteredString(mc.font,name,x,y+2,0xffffeac4);
        g.drawCenteredString(mc.font,control,x,y+13,0xffbcded9);
        if(s.paused)g.drawString(mc.font,"[ ] 逐帧   \\ 继续",8,8,0xffead6ac);
    }
    private Mob create(String who){
        Mob m;
        if(who.startsWith("guard")||who.equals("lou_luo")){
            var g=QixiaFoeEntities.type(QixiaFoeVariant.LOU_LUO).create(level);QixiaFoeGear.equip(g);m=g;
        }else if(who.equals("ma_sanniang")){
            m=QixiaCastEntities.types().get(QixiaCastRole.MA_SANNIANG).get().create(level);
        }else{
            var hero=QixiaIdentity.valueOf(who.toUpperCase(Locale.ROOT));
            m=QixiaHeroEntities.type(hero).create(level);
            m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(hero).get()));
        }
        m.setSilent(true);m.setNoGravity(true);m.setNoAi(true);m.setAggressive(true);
        if(m instanceof NpcStance a)a.carryMode(NpcStance.READY);
        return m;
    }
    private void actor(ArtScore.Track t,int n,float f,double x,double z,float turn,float scale,Vec3 eye,
                       PoseStack stack,MultiBufferSource.BufferSource buffers){
        var m=cast.computeIfAbsent(n==0?t.owner():"guard"+n,this::create);
        var k=t.sample(f);
        var pos=center.add(right.scale(x)).add(front.scale(z)).add(0,t.peak()*k.height(),0);
        m.setPos(pos);m.xOld=m.xo=pos.x;m.yOld=m.yo=pos.y;m.zOld=m.zo=pos.z;
        float angle=yaw+turn;
        m.setYRot(angle);m.yRotO=m.yBodyRot=m.yBodyRotO=m.yHeadRot=m.yHeadRotO=angle;
        m.tickCount=100+(int)(ArtScore.cel(f)/1.5);
        rendering=m;pose=new ArtPose(k,-1,true);
        stack.pushPose();
        try{
            stack.translate(pos.x-eye.x,pos.y-eye.y,pos.z-eye.z);
            stack.scale(scale,scale,scale);
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(m).render(m,angle,0,stack,buffers,0x00f000e0);
            if(isolated!=null)MartialLibrary.isolate(m,isolated,color);
        }finally{stack.popPose();rendering=null;pose=null;}
    }
    private void draw(float f,Vec3 eye,PoseStack stack,MultiBufferSource.BufferSource buf){
        var move=track(f);if(move==null)return;
        var p=subject(move,f);
        if(isolated==null&&move.key().equals("rain")&&f<489)for(int i=1;i<=2;i++){
            int side=(i==1?1:-1);
            actor(ArtScore.get("guard"),i,f,side*(1.43+1.54*ramp(f,463,489)),-1.66+1.14*ramp(f,441,472),
                    side*27,1,eye,stack,buf);
        }
        if(lens==null&&isolated==null&&move.key().equals("ice_stream")&&f<765){
            float drift=ramp(f,745,765);
            actor(ArtScore.get("rain"),0,f,-1.98-.45*drift,-1.37f-1.8*drift,-47,1,eye,stack,buf);
        }
        actor(move,0,f,p.x,p.z,0,1,eye,stack,buf);
        if(selection.isEmpty()&&lens==null&&move.key().equals("piper"))
            actor(ArtScore.get("thunder"),0,f,-1.36,-.58,0,1,eye,stack,buf);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void expose(RenderLevelStageEvent e){
        if(show!=null && show.lens!=null && e.getStage()==RenderLevelStageEvent.Stage.AFTER_LEVEL
                && show.level==Minecraft.getInstance().level)ArtScenery.present();
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void render(RenderLevelStageEvent e){
        var s=show;
        if(s==null || e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES || Minecraft.getInstance().level!=s.level)return;
        var buf=Minecraft.getInstance().renderBuffers().bufferSource();
        float f=frame(e.getPartialTick().getGameTimeDeltaPartialTick(false));
        if(s.lens!=null&&s.lens.inUse(Minecraft.getInstance())){
            var move=s.track(f);
            if(move==null)return;
            var rel=s.subject(move,f);
            buf.endBatch();
            Runnable take=()->{
                s.draw(f,e.getCamera().getPosition(),e.getPoseStack(),buf);
                buf.endBatch();
            };
            Runnable next=null;
            if(s.selection.isEmpty()&&move.key().equals("piper"))next=()->{
                s.actor(ArtScore.get("thunder"),0,f,-.76,-1.78,0,1,e.getCamera().getPosition(),e.getPoseStack(),buf);
                buf.endBatch();
            };
            if(s.selection.isEmpty()&&move.key().equals("ice_stream")&&f<715){
                // The logs cut across the outgoing figure. Only the inspection view
                // keeps both bodies on the same stage after the dissolve.
                next=take;
                take=()->{
                    s.actor(ArtScore.get("rain"),0,f,-.19,-.71,0,1,e.getCamera().getPosition(),e.getPoseStack(),buf);
                    buf.endBatch();
                };
            }
            ArtScenery.paint(e,s.center.add(s.right.scale(rel.x)).add(s.front.scale(rel.z)),s.lens,f,(float)rel.y,take,next);
            return;
        }
        s.draw(f,e.getCamera().getPosition(),e.getPoseStack(),buf);
        buf.endBatch();
    }
}
