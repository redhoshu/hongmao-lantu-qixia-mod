package com.guoman.dimension.client.fx;

import net.minecraft.world.entity.player.Player;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import static com.guoman.dimension.volumes.qixia.fx.BladeSignal.*;
import com.mojang.blaze3d.vertex.*;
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
        strokes.clear();swings.clear();FormMotion.reset();SkillScroll.clear();world=w;lastSound=-20;
    }
    @SubscribeEvent public static void quit(ClientPlayerNetworkEvent.LoggingOut e){world(null);}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        world(Minecraft.getInstance().level);
        if(world==null)return;
        long now=world.getGameTime();
        strokes.removeIf(s->now<s.started||now-s.started>=s.msg.life()||
            (s.msg.kind()==FOCUS && s.msg.actor()>=0 && (!(world.getEntity(s.msg.actor()) instanceof LivingEntity actor)||!actor.isAlive())));
    }
    public static int quality(){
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
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||strokes.isEmpty()&&!SkillScroll.pending()
                ||world==null||Minecraft.getInstance().level!=world)return;
        var cam=e.getCamera();
        long now=world.getGameTime();float partial=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        var builder=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
        // AFTER_PARTICLES still has the camera rotation on RenderSystem's model-view stack.
        // Brush subtracts the eye position. Multiplying the view here again turns strokes behind the camera.
        var brush=new Brush(builder,new Matrix4f(),cam.getPosition(),quality());
        for(var stroke:strokes){
            if(brush.vertices()>=114000)break;
            var p=stroke.msg;double age=now-stroke.started+partial;
            if(age<0||age>=p.life())continue;
            if(cam.getEntity() instanceof net.minecraft.client.player.LocalPlayer me && !cam.isDetached() && me.getId()==p.actor()
                    && com.guoman.dimension.client.anim.HeroHand.accepts(me.getMainHandItem()) && !me.isUsingItem()){
                if(p.kind()==CUT)continue; // local trail is integrated from the weapon transform
                if(p.kind()==FOCUS || p.kind()==CAST){
                    var view=me.getViewVector(partial);
                    var edge=cam.getPosition().add(view.scale(.87)).add(0,-.17,0);
                    if(p.kind()==CAST && edge.distanceToSqr(p.end())<.1)continue;
                    p=new BladeSignal(p.kind(),p.actor(),p.target(),p.color(),p.accent(),edge,
                         p.kind()==FOCUS?edge.add(view.scale(1.5)):p.end(),p.scale()*.77f,p.life(),p.variation());
                }
            }else if(p.kind()==FOCUS && p.actor()>=0 && world.getEntity(p.actor()) instanceof LivingEntity actor){
                Vec3 start=actor.getPosition(partial).add(0,actor.getBbHeight()*.57,0);
                p=new BladeSignal(FOCUS,p.actor(),p.target(),p.color(),p.accent(),start,
                    start.add(actor.getViewVector(partial).scale(1.3)),p.scale(),p.life(),p.variation());
            }
            brush.paint(p,age/p.life());
        }
        var mesh=builder.build();
        if(mesh!=null)SILK.draw(mesh);
        SkillScroll.finish(cam,partial);
    }
    /** Local coordinates after wrist alignment. This follows the actual item even during recoil. */
    public static void draw(Mob e,ItemStack stack,PoseStack ps,MultiBufferSource buffers,float phase,boolean left){
        if(!(phase>.025f&&phase<.97f)||stack.isEmpty())return;
        var key=BuiltInRegistries.ITEM.getKey(stack.getItem());
        int type=typeOf(stack);
        if(type==2||type==3||key.getPath().contains("bomb"))return;
        boolean flat=!key.getNamespace().equals("guoman")||key.getPath().equals("qixia_zhu_jian");
        var vc=buffers.getBuffer(SILK);
        var mat=ps.last().pose();
        var pen=new Brush(vc,mat,Vec3.ZERO,quality());
        Vec3 dir=flat?new Vec3(.707,.707,0):new Vec3(0,1,0);
        Vec3 lateral=flat?new Vec3(-.707,.707,0):new Vec3(-1,0,0);
        double high=type==1?1.4:flat?.60:type==5?.33:.46;
        double low=type==1?-.37:-.18;
        double w=Math.sin(Math.PI*phase);
        int hue=color(stack);
        for(int plane=0;plane<2;plane++){
            Vec3 normal=plane==0?lateral:new Vec3(0,0,1);
            edge(pen,dir.scale(low),dir.scale(high),normal,hue,w,type==1?.029:.022);
        }
    }

    /** A taper at the physical vertex. Glow feathers away along the blade and across the point. */
    public static void edge(Brush pen,Vec3 root,Vec3 tip,Vec3 normal,int hue,double light,double width){
        Vec3 axis=tip.subtract(root).normalize();
        Vec3 before=tip.subtract(axis.scale(width*4.2));
        pen.beam(root,before,normal,normal,width*.41,width*.91,hue,.80*light);
        pen.beam(before,tip,normal,normal,width*.91,0,hue,.80*light);
        pen.strip(root,before,normal,normal,0,width*2.9,hue,39*light);
        pen.strip(before,tip,normal,normal,width*2.9,0,hue,39*light);
        Vec3 jewel=tip.subtract(axis.scale(width*.77));
        for(int j=0;j<2;j++){
            Vec3 d=j==0?axis:normal, across=j==0?normal:axis;
            for(int sign=-1;sign<=1;sign+=2){
                Vec3 point=jewel.add(d.scale(width*(j==0?4.5:2.9)*sign*light));
                pen.beam(jewel,point,across,across,width*.42*light,0,0xffecb8,light);
            }
        }
    }
}
