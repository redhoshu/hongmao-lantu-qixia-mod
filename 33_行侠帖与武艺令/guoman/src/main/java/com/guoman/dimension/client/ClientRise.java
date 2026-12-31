package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.combat.BladePath;
import com.guoman.dimension.volumes.qixia.combat.Footwork;
import com.guoman.dimension.volumes.qixia.fx.RiseSignal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.*;
import static java.lang.Math.*;

/** Predict only the local actor's server-authored path. Leave collision resolution to vanilla.
 * Everyone else receives the pose flags but follows the server entity tracker for position. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class ClientRise {
    private ClientRise(){}
    private static ClientLevel level;
    private static final Map<Integer,Step> runs=new HashMap<>();
    private static final Map<Integer,RiseSignal> jumps=new HashMap<>();
    public static RiseSignal jump(LivingEntity e,String action){
        var path=e.level()==level?jumps.get(e.getId()):null;
        return path!=null&&path.art().equals(action)?path:null;
    }
    public record Step(RiseSignal plan,BladePath form,int first,int slot,Item item){}
    public static Step active(LivingEntity p){
        return p==null||p.level()!=level?null:runs.get(p.getId());
    }
    private static void reset(ClientLevel world){
        if(level!=world){level=world;runs.clear();jumps.clear();}
    }
    public static void receive(RiseSignal v){
        var mc=Minecraft.getInstance();reset(mc.level);
        var p=mc.player;
        if(p==null||level==null||!level.dimension().location().equals(v.world()))return;
        if(v.ticks()==0){
            var old=runs.get(v.caster());
            if(old!=null&&old.plan.start()==v.start())runs.remove(v.caster());
            return;
        }
        if(v.art().startsWith("qixia/")){
            if(v.ticks()>0&&v.ticks()<=75&&v.height()>0&&v.height()<=6&&v.caster()!=p.getId())
                jumps.put(v.caster(),v);
            return;
        }
        var path=BladePath.of(v.art());
        if(path==null||!path.moving()||v.marks().isEmpty()||v.ticks()<6||v.ticks()>75||
                !(v.height()>=0&&v.height()<=6)||!(v.feet().distanceToSqr(p.position())<128*128))return;
        if(v.caster()==p.getId()&&v.feet().distanceToSqr(p.position())>9)return;
        runs.put(v.caster(),new Step(v,path,p.tickCount,p.getInventory().selected,p.getMainHandItem().getItem()));
    }
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut e){reset(null);}
    @SubscribeEvent public static void clean(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();reset(mc.level);
        if(level==null||mc.player==null)return;
        jumps.values().removeIf(a->level.getGameTime()-a.start()>a.ticks()+20||level.getEntity(a.caster())==null);
        runs.values().removeIf(r->mc.player.tickCount-r.first>r.plan.ticks()+r.form.tail()+9||
                !(level.getEntity(r.plan.caster()) instanceof LivingEntity actor)||!actor.isAlive());
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Pre event){
        if(!(event.getEntity() instanceof LocalPlayer p)||p!=Minecraft.getInstance().player)return;
        var run=active(p);if(run==null)return;
        var form=run.form;var a=run.plan;
        int age=p.tickCount-run.first+1;
        if(age<0||age>a.ticks()+form.tail()+2||p.getInventory().selected!=run.slot||
                p.getMainHandItem().getItem()!=run.item||!Footwork.able(p)||p.hurtTime>0||
                p.distanceToSqr(a.feet())>21*21||p.getY()<a.feet().y-1.4){
            runs.remove(p.getId());return;
        }
        var want=form.point(a,p,age);
        var pull=want.subtract(p.position());
        var flat=BladePath.capped(pull.multiply(1,0,1),1.26);
        var step=flat.add(0,clamp(pull.y,-1.12,.95),0);
        if(!Footwork.safe(p,step)){
            // A door, ceiling or wall can change after take-off. A blocked move can never cross it.
            Vec3 slide=flat;
            if(p.onGround()&&step.y>=0&&Footwork.safe(p,slide.add(0,.54,0)))slide=slide.add(0,.54,0);
            if(!Footwork.safe(p,slide))slide=new Vec3(0,step.y,0);
            step=Footwork.safe(p,slide)?slide:Vec3.ZERO;
        }
        if(age<=a.ticks()+form.tail()){
            if(age<a.ticks()+form.tail()||form.style()!=BladePath.Approach.SKY)p.setDeltaMovement(step);
            if(a.height()>.18)p.resetFallDistance();
        }
        var foe=a.target(form.targetIndex(age,a.ticks()),p);
        if(foe==null||!p.hasLineOfSight(foe)||foe.isInvisibleTo(p))return;
        Vec3 to=foe.getBoundingBox().getCenter().subtract(p.getEyePosition());
        double range=to.horizontalDistance();
        if(range<.34)return;
        float yaw=(float)toDegrees(atan2(-to.x,to.z));
        float maxTurn=form.relay()?24:form.style()==BladePath.Approach.PASS?19:14;
        float turn=Mth.clamp(Mth.wrapDegrees(yaw-p.getYRot()),-maxTurn,maxTurn);
        p.setYRot(p.getYRot()+turn);p.setYHeadRot(p.getYRot());
        p.yBodyRot=p.getYRot();
        float pitch=clamp((float)toDegrees(atan2(-to.y,range)),-34,45);
        p.setXRot(p.getXRot()+Mth.clamp(pitch-p.getXRot(),-4f,4f));
    }
}
