package com.guoman.dimension.nativeqa;

import com.guoman.dimension.client.fx.MartialLibrary;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import java.util.*;
import static com.guoman.dimension.nativeqa.WhiteProbe.*;

/** Four native, networked EF attacks on a passive test mob. Only in NativeTest. */
final class WhiteMoveProbe {
    static final boolean ON=mode.startsWith("blows");
    private static Husk dummy;
    static final int TICKS=48, LENGTH=TICKS*4;
    static final String[] NAMES={"old_sun","falling_sun","gate","burning_sky"};
    private static final int BEGIN=102;
    static final Set<String> sound=java.util.concurrent.ConcurrentHashMap.newKeySet();
    static final java.util.concurrent.atomic.AtomicInteger swings=new java.util.concurrent.atomic.AtomicInteger();
    private static int impacts;
    private static final BitSet pins=new BitSet(4);
    private static float startHealth;
    private static volatile int entityId;
    static void server(ServerLevel world){
        if(complete)return;
        if(clock==BEGIN-33){
            lead=QixiaElder.TYPE.get().create(world);
            lead.moveTo(144.5,226,-10.4,0,0);
            lead.setPersistenceRequired();
            lead.setInvulnerable(true);
            QixiaNpcLoadout.initial(lead);
            world.addFreshEntity(lead);
            entityId=lead.getId();
            lead.targetSelector.removeAllGoals(g->true);lead.goalSelector.removeAllGoals(g->true);
            dummy=EntityType.HUSK.create(world);
            dummy.setBaby(false);dummy.setNoAi(true);dummy.setPersistenceRequired();
            if(!ANGLE)dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.INVISIBILITY,550,0,false,false));
            dummy.moveTo(144.5,226,-8.4,180,0);
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);dummy.setHealth(500);
            dummy.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            world.addFreshEntity(dummy);
        }
        if(lead!=null){
            // Equipment patching rebuilds goals on the tick *after* joining.
            lead.goalSelector.removeAllGoals(g->true);lead.targetSelector.removeAllGoals(g->true);
            lead.getNavigation().stop();
        }
        if(clock<BEGIN)return;
        if(clock>=BEGIN+LENGTH){
            if(lead!=null)lead.discard();
            if(dummy!=null)dummy.discard();
            pass=impacts==4;
            complete=true;return;
        }
        int i=(clock-BEGIN)/TICKS,offset=(clock-BEGIN)%TICKS;
        var motion=SwordSchools.all().get("bai_mao").stream().filter(x->x.motion().equals(NAMES[i])).findFirst().orElseThrow();
        if(offset==0){
            lead.moveTo(144.5,226,-10.4,0,0);lead.yHeadRot=lead.yBodyRot=0;
            lead.setDeltaMovement(Vec3.ZERO);lead.getNavigation().stop();
            dummy.moveTo(144.5,226,-8.4,180,0);dummy.setDeltaMovement(Vec3.ZERO);
            lead.setTarget(dummy);
            lead.carryMode(NpcStance.READY);
            startHealth=dummy.getHealth();hiA=0;
        }
        if(offset==3){
            var ep=EpicFightCapabilities.getEntityPatch(lead,EpicNpcPatches.Patch.class);
            ep.playAnimationSynchronized(motion.animation(),0);
        }
        hiA=Math.max(hiA,lead.getY()-226);
        if(offset==TICKS-1){
            if(dummy.getHealth()<startHealth)impacts++;
            info("blow "+NAMES[i]+" damage="+(startHealth-dummy.getHealth())+" height="+hiA);
        }
        ageLive=clock-BEGIN;
        long deadline=System.nanoTime()+180_000_000;
        while(!finished && lastLive<ageLive&&System.nanoTime()<deadline)
            java.util.concurrent.locks.LockSupport.parkNanos(425_000);
    }
    static void prepare(Minecraft mc){
        look=EntityType.MARKER.create(mc.level);
        double angle=ANGLE?1.33:.035;
        double dist=ANGLE?3.99:3.10;
        look.moveTo(144.5+dist*Math.sin(angle),227.62,(ANGLE?-9.48:-10.25)+dist*Math.cos(angle),
            (float)(180-Math.toDegrees(angle)),ANGLE?3.6f:6.1f);
        look.xOld=look.xo=look.getX();look.yOld=look.yo=look.getY();look.zOld=look.zo=look.getZ();
        look.yRotO=look.getYRot();look.xRotO=look.getXRot();
        mc.setCameraEntity(look);
        started=true;
    }
    static void follow(Minecraft mc){
        if(look==null || mc.level==null)return;
        var performer=mc.level.getEntity(entityId);
        if(performer==null)return;
        double y=227.62+.84*Math.max(0,performer.getPosition(mc.getTimer().getGameTimeDeltaPartialTick(false)).y-226);
        look.setPos(look.getX(),y,look.getZ());look.yOld=look.yo=y;
    }
    static void bindings(){
        int t=ageLive;
        if(t<0||t>=LENGTH||t%TICKS<8||t%TICKS>30)return;
        MartialLibrary.visit(s->{
            if(s.entity()!=entityId||s.rehearsal()||s.mainHand()==null||s.tip()==null||s.hilt()==null)return;
            if(!s.tip().subtract(s.hilt()).closerThan(Vec3.ZERO,.35)){
                if(!pins.get(t/TICKS))info("contact "+NAMES[t/TICKS]+" tick="+t+" "+s.recipe()+" tip="+s.tip());
                pins.set(t/TICKS);
            }
        });
    }
    static void capture(Minecraft mc){
        if(complete){
            while(!writes.isEmpty())writes.removeFirst().join();
            end(mc,pass&&pins.cardinality()==4&&captured==LENGTH&&sound.size()==4&&swings.get()==4,
                "ordinary combat hits="+impacts+" armed="+pins.cardinality()+" events="+swings.get()+" audio="+sound+" shots="+captured);
            return;
        }
        int t=ageLive;
        if(t<0||t>=LENGTH||t<=lastLive)return;
        enqueue(mc,t);lastLive=t;captured++;
    }
}
