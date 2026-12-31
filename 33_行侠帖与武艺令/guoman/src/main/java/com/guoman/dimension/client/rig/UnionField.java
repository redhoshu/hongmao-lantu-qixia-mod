package com.guoman.dimension.client.rig;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.fx.QixiaUnionCamera;
import com.guoman.dimension.client.fx.UnionRays;
import com.guoman.dimension.volumes.qixia.QixiaUltimatePerformance;
import com.guoman.dimension.volumes.qixia.fx.StrokePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;
import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionMoves.*;
import static com.guoman.dimension.client.rig.UnionScore.*;

/** Real-time, world-space reduction of the long performance. Runs off the server wind and release.
 * The real player remains at the centre. Only the console screen owns a cinematic camera. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class UnionField {
    private static final Map<Integer,UnionField> shows=new LinkedHashMap<>();
    private static ClientLevel world;
    private final Player actor;
    private final Vec3 anchor;
    private final int count;
    private final float yaw;
    private final long start;
    private long impact=-1;
    private final boolean demo;
    private final UnionRays light=new UnionRays();
    private float age;
    private boolean drawn,memory;
    private static boolean follow;
    public static boolean follow(){return follow;}
    public static void toggle(){follow=!follow;if(!follow)QixiaUnionCamera.stop(Minecraft.getInstance().player.getId());}
    public static int seats(int id){var f=shows.get(id);return f==null?0:f.count;}
    private UnionField(Player p,StrokePayload msg,boolean demo){
        this.actor=p;this.demo=demo;anchor=msg.end();
        count=msg.owner()>=2&&msg.owner()<=7?msg.owner():7;
        start=world.getGameTime();yaw=-p.getYRot()*DEG;
    }
    private static void check(ClientLevel l){
        if(world!=l){shows.clear();world=l;}
    }
    /** Returns true only for the separate, non-combat demo channel. */
    public static boolean receive(StrokePayload msg){
        boolean demo=msg.art().equals(QixiaUltimatePerformance.PREVIEW);
        if(!demo&&!msg.art().equals(QixiaUltimatePerformance.ART))return false;
        var mc=Minecraft.getInstance();
        check(mc.level);
        if(world==null||!Double.isFinite(msg.end().lengthSqr()))return demo;
        var old=shows.get(msg.caster());
        if(msg.ticks()<0){
            if(old!=null&&demo==old.demo){shows.remove(msg.caster());QixiaUnionCamera.stop(msg.caster());}
        }else if(msg.ticks()==0){
            if(old!=null&&demo==old.demo)old.impact=world.getGameTime();
        }else if(msg.ticks()>=QixiaUltimatePerformance.IMPACT && world.getEntity(msg.caster()) instanceof Player p){
            if(!shows.containsKey(msg.caster())&&shows.size()>=6){
                if(p!=mc.player)return demo;
                shows.remove(shows.keySet().iterator().next());
            }
            shows.put(msg.caster(),new UnionField(p,msg,demo));
            if(follow&&p==mc.player)QixiaUnionCamera.start(p.getId(),msg.end(),demo,shows.get(msg.caster()).count);
        }
        return demo;
    }
    static void recall(Player player,int count){
        check(Minecraft.getInstance().level);
        if(world==null||count<2||count>7||shows.containsKey(player.getId())||shows.size()>=6)return;
        // A seal is inspected in first person. Put its little stage in the player's line
        // of sight. A column directly over the player's own head would be almost invisible.
        float rad=player.getYRot()*DEG;
        Vec3 axis=new Vec3(-Mth.sin(rad),0,Mth.cos(rad));
        var eye=player.getEyePosition();
        var clip=world.clip(new net.minecraft.world.level.ClipContext(eye,eye.add(axis.scale(10)),
                net.minecraft.world.level.ClipContext.Block.VISUAL,net.minecraft.world.level.ClipContext.Fluid.NONE,player));
        double distance=Mth.clamp(eye.distanceTo(clip.getLocation())-1.4,1,8.6);
        var target=player.position().add(axis.scale(distance));
        var msg=new StrokePayload(player.getId(),QixiaUltimatePerformance.PREVIEW,count,1,QixiaUltimatePerformance.TOTAL,target);
        var show=new UnionField(player,msg,true);
        show.impact=show.start+QixiaUltimatePerformance.IMPACT;
        show.memory=true;
        shows.put(player.getId(),show);
        show.chime("combat.windup",.71f,.91f);
    }
    private void chime(String name,float gain,float pitch){
        var sound=com.guoman.dimension.volumes.qixia.QixiaSounds.effect(name);
        if(sound!=null)world.playLocalSound(anchor.x,anchor.y+1.4,anchor.z,sound,net.minecraft.sounds.SoundSource.PLAYERS,gain,pitch,false);
    }
    private long lastSound=-1;
    private void beat(long now){
        if(!memory||now<=lastSound)return;
        long at=now-start;lastSound=now;
        if(at==14||at==59)chime("blade.union",.75f,at==14?1.32f:.94f);
        if(at==38||at==49)chime("combat.windup",.52f,.84f+at*.009f);
        if(at==88)chime("combat.smash",.69f,.78f);
        if(at==QixiaUltimatePerformance.IMPACT)chime("combat.impact",.92f,.86f);
    }
    public static void cancel(int id){
        var f=shows.get(id);
        if(f!=null&&!f.demo)shows.remove(id);
    }
    public static void clear(){shows.clear();world=null;QixiaUnionCamera.stop(-1);}
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut e){clear();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        check(Minecraft.getInstance().level);
        if(world==null)return;
        long now=world.getGameTime();
        shows.values().removeIf(s->!s.actor.isAlive()||s.actor.isRemoved()||now<s.start||s.memory&&s.actor.hurtTime>0||
            now-s.start>QixiaUltimatePerformance.TOTAL+2||s.impact>=0&&now-s.impact>11);
        for(var show:shows.values())show.beat(now);
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void people(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES||shows.isEmpty())return;
        var mc=Minecraft.getInstance();check(mc.level);
        for(var s:shows.values())s.drawn=false;
        if(shows.isEmpty()||UnionStage.current()!=null||FireTheatre.active()||SevenStage.active())return;
        var eye=e.getCamera().getPosition();
        var buf=mc.renderBuffers().bufferSource();
        var stack=e.getPoseStack();
        float partial=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        for(var show:shows.values())if(eye.distanceToSqr(show.anchor)<48*48){
            var rel=show.anchor.subtract(eye);
            stack.pushPose();
            stack.translate(rel.x,rel.y,rel.z);
            stack.mulPose(new Quaternionf().rotationY(show.yaw));
            show.cast(stack,buf,(world.getGameTime()-show.start)+(double)partial);
            stack.popPose();
            show.drawn=true;
        }
        buf.endBatch();
    }
    private void cast(PoseStack stack,MultiBufferSource.BufferSource buf,double elapsed){
        float t=(float)Math.max(0,elapsed);
        age=memory?t:impact<0?Math.min(112.95f,t):113+(float)(elapsed-(impact-start));
        light.reset();
        if(age>=112)return;
        if(count<7){
            UnionTroupe.draw(count,age,stack,buf,light);
            return;
        }
        float exposure=k(age,0,185,8,304,16,393,23,451,31,515,36,599,43,637,50,671,57,710,62,729,74,800,83,919,97,1027,101,1123,111,1235);
        float fly=ease(age,19,38),meet=ease(age,51,63),wheel=ease(age,62,83);
        float close=ease(age,89,100),drop=ease(age,101,113),spin=k(age,0,0,12,12,24,43,36,161,57,259,62,273,81,566,101,862,112,1205);
        Matrix4f inverse=new Matrix4f(stack.last().pose()).invert();
        for(int n=0;n<count;n++){
            int i=n==0?RED:ORDER[n-1];
            float enter=ease(age,n*.66f,6+n*.72f);
            if(enter<.002f)continue;
            float angle=n*360f/count+spin;
            float focus=ease(age,32+n,42+n);
            float r=2.92f+1.17f*fly-2.18f*meet-.46f*wheel-.87f*close;
            float ht=HEIGHT[i]*enter*(1-.13f*meet)*(1-ease(age,99+n*.8f,108+n*.63f));
            float lift=fly*(2.35f+.814f*sin(angle+79)+.4f*focus)*(1-meet)+meet*3.58f+wheel*1.43f-drop*3.04f;
            float y=ht*.51f+lift;
            float x=r*cos(angle),z=r*sin(angle);
            if(i==RED&&age>97){
                float center=ease(age,97,108);x*=1-center;z*=1-center;
                ht=1.79f*(1-ease(age,109,112));y+=.72f*center;
            }
            if(ht<.014f)continue;
            var a=new UnionActor(i,!demo,exposure);
            if(age<18)salute(a,ease(age,1+i*.46f,17),.36f);
            else if(age<35)launch(a,ease(age,18,35));
            else if(age<54){
                if((i==PURPLE||i==THUNDER)&&age<43||(i==GREEN||i==WIND)&&age>=43&&age<50||(i==ICE||i==RAIN)&&age>=50)
                    duet(a,exposure);
                else circle(a,angle,.4f+.34f*sin(11*age));
            }else dive(a,ease(age,52,67));
            a.body(-90-angle+sin(6*age)*11,-34*meet+10*wheel,-17*fly+27*wheel);
            if(age<54)a.sword(-cos(angle)*(.78f-.61f*focus),.72f+.28f*sin(17*age+i*14),-sin(angle)*(.78f-.61f*focus));
            else a.join(0,4.56f+wheel*1.61f-drop*4,0);
            if(age>97&&i==RED)vortex(a,exposure).sword(0,-1,.03f);
            a.draw(stack,buf,x,y,z,ht);
            Vector3f palm=inverse.transformPosition(a.grip,new Vector3f());
            Vector3f tip=inverse.transformPosition(a.tip,new Vector3f());
            light.attach(i,palm,tip,new Vector3f(x,y,z));
        }
    }
    public static boolean pending(){return !shows.isEmpty();}
    public static void paint(Vec3 eye,Matrix4f camera,int detail){
        for(var field:shows.values())if(field.drawn){
            var delta=field.anchor.subtract(eye);
            int quality=delta.lengthSqr()>24*24?0:shows.size()>2?Math.min(1,detail):detail;
            var base=new Matrix4f(camera).translate((float)delta.x,(float)delta.y,(float)delta.z).rotateY(field.yaw);
            field.light.paint(base,quality,field.age,field.count);
            field.drawn=false;
        }
    }
}
