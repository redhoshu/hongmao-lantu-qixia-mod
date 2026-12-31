package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import static com.guoman.dimension.client.rig.CourtScore.*;

/** Local stage doubles only. The vanilla server-sent bell event synchronizes nearby spectators.
 * Nothing is added to the entity manager, player input, damage processing or save data. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class UmbrellaPlay {
    private static final String[] IDS={"hero_hongmao","hei_xiaohu","hero_lantu"};
    private static final RigPins.Pin[] HANDS={RigPins.of("hongmao")[0],RigPins.of("hei_xiaohu")[0],RigPins.of("lantu")[0]};
    private static final Mob[] cast=new Mob[3];
    private static ClientLevel stage;
    private static long start;
    private static boolean ringing;
    private static int lastBeat;
    private static int drawing=-1;
    private static StageDance.Action part;
    private static final Vec3[] hands=new Vec3[3];
    private static Vec3 eye;
    static StageDance.Action action(Mob m){
        if(drawing>=0 && m==cast[drawing])return part;
        return live(m);
    }
    private static final java.util.WeakHashMap<Mob,int[]> stamps=new java.util.WeakHashMap<>();
    static StageDance.Action live(Mob m){
        if(!(m instanceof com.guoman.dimension.volumes.qixia.npc.NpcStance stance)||stance.carryMode()>=0||!m.isNoAi())return null;
        int role=m instanceof com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity hero?
                hero.identity()==com.guoman.dimension.volumes.qixia.QixiaIdentity.LANTU?2:0:1;
        int frame=(-1-stance.carryMode())*6;
        int[] stamp=stamps.computeIfAbsent(m,q->new int[]{frame,m.tickCount});
        if(stamp[0]!=frame){stamp[0]=frame;stamp[1]=m.tickCount;}
        var sample=at(role,frame+Math.clamp(m.tickCount-stamp[1],0,5));
        return sample==null?null:sample.action();
    }
    static void palm(Mob mob,String name,PoseStack stack,String rig){
        if(drawing<0||cast[drawing]!=mob)return;
        var pin=HANDS[drawing];
        if(name.equals(pin.bone())){
            var p=stack.last().pose().transformPosition(pin.x(),pin.y(),pin.z(),new org.joml.Vector3f());
            hands[drawing]=eye.add(p.x,p.y,p.z);
        }
    }
    public static boolean playing(){return stage!=null;}
    private static void stop(){
        for(int i=0;i<3;i++)if(cast[i]!=null){
            CastPreview.show(cast[i],null,0); Mood.override(cast[i],null); cast[i]=null;
        }
        stage=null;drawing=-1;part=null;
    }
    private static void begin(ClientLevel level,int delay){
        for(int i=0;i<3;i++){
            var type=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("guoman","qixia_"+IDS[i]));
            if(!(type.create(level) instanceof Mob m)){stop();return;}
            for(var slot:EquipmentSlot.values())if(slot!=EquipmentSlot.BODY)m.setItemSlot(slot,ItemStack.EMPTY);
            cast[i]=m;
        }
        stage=level;start=level.getGameTime()-delay;lastBeat=-1;
    }
    private static void sound(int t){
        for(var cue:CourtInk.BEATS){
            if(cue.tick()<=lastBeat || cue.tick()>t || t-cue.tick()>5)continue;
            SoundEvent effect=switch(cue.kind()){
                case 0 -> SoundEvents.PLAYER_ATTACK_SWEEP;
                case 1 -> SoundEvents.IRON_GOLEM_ATTACK;
                case 2 -> SoundEvents.AMETHYST_BLOCK_CHIME;
                case 3 -> SoundEvents.BREEZE_SHOOT;
                default -> SoundEvents.PLAYER_SPLASH;
            };
            stage.playLocalSound(ORIGIN.x+cue.x(),ORIGIN.y+cue.y(),ORIGIN.z,effect,
                SoundSource.AMBIENT,cue.kind()==1?.46f:.68f,.84f+(cue.tick()%9)*.046f,false);
        }
        lastBeat=t;
    }
    @SubscribeEvent public static void quit(ClientPlayerNetworkEvent.LoggingOut e){stop();ringing=false;}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();var w=mc.level;
        if(w==null||mc.player==null||w.dimension()!=QixiaDimension.DIMENSION||mc.player.distanceToSqr(ORIGIN)>32*32){
            if(stage!=null)stop();ringing=false;return;
        }
        if(stage!=null && stage!=w)stop();
        var pos=QixiaScenery.UMBRELLA_COURT.offset(-2,3,10);
        BellBlockEntity bell=w.getBlockEntity(pos) instanceof BellBlockEntity b?b:null;
        boolean ring=bell!=null && bell.shaking;
        if(stage==null&&ring&&!ringing)begin(w,bell.ticks);
        ringing=ring;
        if(stage==null)return;
        int t=(int)clock.frame(w.getGameTime()-start);
        if(t>=END||t<0){stop();return;}
        sound(t);
    }
    static int drawn=-1;
    // Only the centre of the viewing platform, in first person and facing the fight.
    // Turn away or step off the mark for an uninterrupted, player-controlled wide shot.
    private static final int[][] LENS={
        {0,70},{20,54},{43,40},{58,34},{77,22},{111,21},{129,35},{165,35},{184,29},
        {201,35},{216,35},{229,23},{246,24},{265,38},{295,38},{318,49},{338,52},{361,42},
        {390,35},{404,35},{424,22},{443,22},{464,36},{502,38},{530,36},{550,47},{585,40},
        {620,35},{641,52},{665,63},{720,70}
    };
    private static float ease(double v){
        float f=(float)Math.clamp(v,0,1);return f*f*(3-2*f);
    }
    @SubscribeEvent public static void lens(ViewportEvent.ComputeFov event){
        if(stage==null||stage!=Minecraft.getInstance().level||!event.usedConfiguredFov())return;
        var cam=event.getCamera();
        float weight=ease((1.45-cam.getPosition().distanceTo(ORIGIN.add(0,.62,10)))/1.12)
            *ease((13-Math.abs(net.minecraft.util.Mth.wrapDegrees(cam.getYRot()-180)))/11.)
            *ease((11-Math.abs(cam.getXRot()+5))/9.);
        if(weight<=0||!Minecraft.getInstance().options.getCameraType().isFirstPerson())return;
        double fov=event.getFOV();
        float t=clock.frame((float)(stage.getGameTime()-start+event.getPartialTick()));
        if(t<0||t>=END)return;
        int j=1;while(LENS[j][0]<t)j++;
        var a=LENS[j-1];var b=LENS[j];
        double shot=a[1]+(b[1]-a[1])*ease((t-a[0])/(double)(b[0]-a[0]));
        var screen=Minecraft.getInstance().getWindow();
        double aspect=screen.getWidth()/(double)Math.max(1,screen.getHeight());
        shot*=Math.max(1,1.65/aspect);
        weight*=ease(t/18.)*ease((END-t)/30.);
        event.setFOV(fov+(Math.min(fov,shot)-fov)*weight);
    }
    @FunctionalInterface interface Time {float frame(float live);}
    static Time clock=t->t;
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(stage==null||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        var mc=Minecraft.getInstance();
        if(stage!=mc.level)return;
        float pt=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float t=clock.frame((stage.getGameTime()-start)+pt);
        eye=e.getCamera().getPosition();
        var buf=mc.renderBuffers().bufferSource();
        for(int i=0;i<3;i++){
            hands[i]=null;
            var s=at(i,t);
            if(s==null)continue;
            Vec3 p=s.point();
            var actor=cast[i];
            actor.moveTo(p.x,p.y,p.z,s.yaw(),0);
            actor.yBodyRotO=actor.yBodyRot=actor.yHeadRot=actor.yHeadRotO=actor.yRotO=s.yaw();
            actor.tickCount=(int)t;
            actor.setOnGround(p.y<=ORIGIN.y+.05);
            CastPreview.show(actor,"idle",t/20f);
            Mood.override(actor,s.action().face());
            var ps=new PoseStack();
            ps.translate(p.x-eye.x,p.y-eye.y,p.z-eye.z);
            drawing=i;part=s.action();
            try{
                mc.getEntityRenderDispatcher().getRenderer(actor).render(actor,s.yaw(),pt,ps,buf,0xf000f0);
            }finally{drawing=-1;part=null;}
        }
        buf.endBatch();
        CourtInk.draw(t,eye,hands,buf);
        drawn=(int)t;
    }
}
