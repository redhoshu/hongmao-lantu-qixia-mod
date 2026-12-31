package com.guoman.dimension.client.fx;
import com.guoman.dimension.client.rig.UnionField;

import net.minecraft.world.entity.player.Player;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import static com.guoman.dimension.volumes.qixia.fx.BladeSignal.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Matrix4f;

/** One depth-tested, unlit batch per camera. Configuration follows the client's particle setting. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class BladeLight {
    private BladeLight(){}
    public static final RenderType SILK=RenderType.create("guoman_silk",DefaultVertexFormat.POSITION_COLOR,
        VertexFormat.Mode.QUADS,65536,false,false,RenderType.CompositeState.builder()
        .setShaderState(RenderStateShard.POSITION_COLOR_SHADER).setCullState(RenderStateShard.NO_CULL)
        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
        .setWriteMaskState(RenderStateShard.COLOR_WRITE).createCompositeState(false));
    private record Stroke(BladeSignal msg,long started){}
    private static final ArrayDeque<Stroke> strokes=new ArrayDeque<>();
    private static final WeakHashMap<Mob,Integer> swings=new WeakHashMap<>();
    private static ClientLevel world;
    private static long lastSound=-20;
    private static void world(ClientLevel w){
        if(world==w)return;
        EndRays.clear();
        strokes.clear();swings.clear();StrikeGlow.clear();MartialLibrary.clear();PlayerPaint.clear();FireLight.clear();FireSky.clear();BladeSweep.clear();FormMotion.reset();SkillScroll.clear();world=w;lastSound=-20;QixiaSwordLight.tick(w==null);
    }
    @SubscribeEvent public static void quit(ClientPlayerNetworkEvent.LoggingOut e){world(null);}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        world(Minecraft.getInstance().level);
        QixiaSwordLight.tick(world==null);
        if(world==null)return;
        long now=world.getGameTime();
        PlayerPaint.tick();Pyre.tick();
        strokes.removeIf(s->now<s.started||now-s.started>=s.msg.life()||
            (s.msg.kind()==FOCUS && s.msg.actor()>=0 && (!(world.getEntity(s.msg.actor()) instanceof LivingEntity actor)||!actor.isAlive())));
    }
    public static int quality(){
        int detail=PlayerPaint.cap();
        if(detail>=0)return detail;
        return switch(Minecraft.getInstance().options.particles().get()){
            case MINIMAL -> 0;case DECREASED -> 1;default -> 2;
        };
    }
    public static int latest(Mob e){
        var at=swings.get(e);return at==null||e.tickCount<at?1000:Math.min(1000,e.tickCount-at);
    }
    public static void cancel(int id){strokes.removeIf(s->s.msg.actor()==id&&s.msg.kind()==FOCUS);}
    public static int count(){return strokes.size();}
    public static boolean active(int actor,int kind){
        return strokes.stream().anyMatch(s->s.msg.actor()==actor&&s.msg.kind()==kind);
    }
    public static void classic(Entity caster,int tint,float power){
        var origin=caster.position().add(0,caster.getBbHeight()*.56,0);
        accept(new BladeSignal(ARC,caster.getId(),-1,tint,0xffdd88,origin,origin.add(caster.getLookAngle().scale(1.63)),
            1.02f+power*.37f,10,caster.getId()*8));
    }
    public static void accept(BladeSignal m){
        var mc=Minecraft.getInstance();
        world(mc.level);
        if(world==null||m.kind()<1||m.kind()>THUNDERBOMB||m.life()<1||m.life()>160||!Float.isFinite(m.scale())||
            m.scale()<=0||m.scale()>32||!(m.start().distanceToSqr(m.end())<=64*64))return;
        var actor=world.getEntity(m.actor());
        if(m.kind()==REVERSE){
            if(actor instanceof Player p)com.guoman.dimension.client.rig.ReversePose.start(p);
            return;
        }
        if(m.kind()==CUT&&actor instanceof Mob mob)swings.put(mob,mob.tickCount);
        int q=quality();
        if(q==0&&(m.kind()==HALO||m.kind()==FADE))return;
        if(mc.player!=null&&mc.player.distanceToSqr(m.end())>(q==0?26*26:56*56))return;
        long t=world.getGameTime();
        boolean aux=m.kind()==SEAL||m.kind()==HALO||m.kind()==WALL||m.kind()==FADE;
        int cap=q==2?42:q==1?25:13;
        if(aux&&strokes.size()>=cap/2)return;
        for(var it=strokes.descendingIterator();it.hasNext();){
            var old=it.next();
            if(t-old.started>2)break;
            var p=old.msg;
            if(p.kind()==m.kind()&&p.actor()==m.actor()&&p.color()==m.color()
                &&p.end().distanceToSqr(m.end())<.018&&Math.abs(p.scale()-m.scale())<.05)return;
        }
        while(strokes.size()>=cap)strokes.removeFirst();
        strokes.addLast(new Stroke(m,t));
        if((m.kind()==BIND||m.kind()==CRUSH||m.kind()==BLOCK)&&t-lastSound>=3){
            lastSound=t;
            var p=m.end();
            world.playLocalSound(p.x,p.y,p.z,m.kind()==BLOCK?SoundEvents.SHIELD_BLOCK:
                m.kind()==BIND?SoundEvents.TRIDENT_HIT:SoundEvents.ANVIL_LAND,SoundSource.PLAYERS,
                m.kind()==CRUSH?.21f:.52f,m.kind()==BIND?1.49f:1.13f,true);
            if(m.kind()==BIND)world.playLocalSound(p.x,p.y,p.z,SoundEvents.CHAIN_HIT,SoundSource.PLAYERS,.45f,1.75f,true);
        }
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(world==null||Minecraft.getInstance().level!=world)return;
        var cam=e.getCamera();
        float partial=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        if(e.getStage()==RenderLevelStageEvent.Stage.AFTER_PARTICLES&&SkillScroll.pending())SkillScroll.finish(cam,partial);
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES)return;
        PlayerPaint.sample(partial);
        StrikeGlow.players(partial);
        if(!Pyre.pending()&&!EndRays.pending()&&!PlayerPaint.ready()&&!UnionField.pending()&&strokes.isEmpty()&&!MartialLibrary.ready()&&!StrikeGlow.ready()&&!FireLight.pending()&&!FireSky.pending())return;
        var camera=new Matrix4f(e.getModelViewMatrix());
        var stack=RenderSystem.getModelViewStack();
        stack.pushMatrix().identity();RenderSystem.applyModelViewMatrix();
        try{
            QixiaSwordBurstFx.begin(camera,partial,true);
            try{
                FireSky.render(cam.getPosition(),camera,partial);
                StrikeGlow.render(cam.getPosition(),camera,partial);
                MartialLibrary.render(cam.getPosition(),camera,partial);
                PlayerPaint.render(cam.getPosition(),camera,partial);
                Pyre.draw(cam.getPosition(),camera,partial,quality());
                if(UnionField.pending())UnionField.paint(cam.getPosition(),camera,quality());
                if(EndRays.pending())EndRays.paint(cam.getPosition(),camera,quality());
                FireLight.render(cam.getPosition(),camera,partial);
                for(var stroke:strokes)QixiaSwordBurstFx.draw(stroke.msg,world.getGameTime()-stroke.started+partial,cam.getPosition(),camera,partial);
            }finally{MartialLibrary.clear();StrikeGlow.clear();QixiaSwordBurstFx.FX.end();}
            FireLight.finish(cam.getPosition(),camera,partial);
        }finally{FireLight.clear();stack.popMatrix();RenderSystem.applyModelViewMatrix();}
    }
    public static void court(BladeSignal signal,double progress,Vec3 eye){
        Matrix4f m=new Matrix4f();
        QixiaSwordBurstFx.begin(m,0,false);
        try{QixiaSwordBurstFx.draw(signal,(float)progress*signal.life(),eye,m,0);}
        finally{QixiaSwordBurstFx.FX.end();}
    }
    public static void trail(Matrix4f transform,Vec3 root,Vec3 tip,int hue,float strength){
        QixiaSwordBurstFx.trail(transform,root,tip,hue,strength);
    }
    public static void sweep(LivingEntity owner,int hand,float phase,Matrix4f grip,float tip,int hue,float strength){
        QixiaSwordBurstFx.trail(grip,new Vec3(0,.14f*tip,0),new Vec3(0,tip,0),hue,strength,owner,hand,phase);
    }
    public static void draw(Mob e,ItemStack stack,PoseStack ps,MultiBufferSource buffers,float phase,boolean left){
        if(!(phase>.025f&&phase<.97f)||stack.isEmpty())return;
        var key=BuiltInRegistries.ITEM.getKey(stack.getItem());
        int type=typeOf(stack);
        if(type==2||type==3||key.getPath().contains("bomb"))return;
        boolean flat=!key.getNamespace().equals("guoman")||key.getPath().equals("qixia_zhu_jian");
        Vec3 dir=flat?new Vec3(.707,.707,0):new Vec3(0,1,0);
        trail(ps.last().pose(),dir.scale(type==1?-.37:-.18),dir.scale(type==1?1.4:flat?.60:type==5?.33:.46),
                color(stack),(float)Math.sin(Math.PI*phase));
    }
}
