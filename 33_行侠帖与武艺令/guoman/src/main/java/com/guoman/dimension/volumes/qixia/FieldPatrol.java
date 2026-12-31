package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.boss.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.phys.Vec3;
import static com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.*;

/** Travelling troops never borrow a commander's identity or their fixed duty station. */
public final class FieldPatrol {
    private FieldPatrol() {}
    public enum Kind { ROAD, NIGHT, SHADOW }
    private static final String EXPIRES="guoman:patrol_end", NEXT="guoman:patrol_again";
    public static boolean allowed(ServerLevel w,ServerPlayer p){
        if(!QixiaFoeSystem.isFoeTerritory(w)||w.getDifficulty()==Difficulty.PEACEFUL
                ||p.level()!=w||!p.isAlive()||p.isCreative()||p.isSpectator()||QixiaScenery.audience(p)
                ||p.getPersistentData().getLong(NEXT)>w.getGameTime()||QixiaTrial.currentDuel(p)!=null)return false;
        // Leave sanctuaries, the command circle and scripted encounters to the story.
        if(QixiaDimension.hubAnchor().distSqr(p.blockPosition())<156*156) return false;
        for(var slot:JianghuRoster.all()) if(slot.guess().distSqr(p.blockPosition())<72*72)return false;
        return w.getEntitiesOfClass(QixiaFoeEntity.class,p.getBoundingBox().inflate(72),
            a->a.isAlive()&&(a.getPersistentData().contains(EXPIRES)||a.variant().isBossLike()||JianghuPosts.role(a)!=null)).isEmpty();
    }
    public static void mark(QixiaFoeEntity foe) {
        foe.getPersistentData().putLong(EXPIRES,foe.level().getGameTime()+3600);
        // Grade titles are assigned on enlistment. Preserve later name-tag changes.
        if(foe.hasCustomName())foe.getPersistentData().putString("guoman:patrol_title",foe.getCustomName().getString());
    }
    public static boolean depart(QixiaFoeEntity foe,ServerLevel w) {
        long until=foe.getPersistentData().getLong(EXPIRES);
        if(until<=0 || foe.isPassenger() || foe.isVehicle() || (foe.hasCustomName() && !foe.getCustomName().getString().equals(foe.getPersistentData().getString("guoman:patrol_title"))))return false;
        if(w.getGameTime()<until && JianghuPosts.near(w,foe.blockPosition(),86))return false;
        if(foe.getTarget()!=null && foe.getTarget().isAlive() && foe.distanceToSqr(foe.getTarget())<24*24
                && JianghuPosts.near(w,foe.blockPosition(),40))return false;
        foe.discard();
        return true;
    }
    public static boolean send(ServerLevel w,ServerPlayer p,Kind kind){
        if(!allowed(w,p))return false;
        return deploy(w,p,kind,3);
    }
    // The command and the natural trigger share the same safe footprint and facing.
    public static boolean deploy(ServerLevel w,ServerPlayer p,Kind kind,int count) {
        if(p.level()!=w||w.getDifficulty()==Difficulty.PEACEFUL||count<1)return false;
        var ahead=Vec3.directionFromRotation(0,p.getYRot());
        var out=ahead.yRot((float)(w.getRandom().nextDouble()*.6-.3)).scale(-1);
        var side=new Vec3(-out.z,0,out.x);
        boolean shadow=kind==Kind.SHADOW;
        int distance=shadow?10:kind==Kind.NIGHT?24:19;
        var base=p.position().add(out.scale(distance));
        var roster=switch(kind) {
            case ROAD->new QixiaFoeVariant[]{MO_JIAO_TU,LOU_LUO,LOU_LUO,LEI_SHOU};
            case NIGHT->new QixiaFoeVariant[]{YING_WEI,CHI_HOU,MO_JIAO_HUO,GONG_SHOU,YI_SHI};
            case SHADOW->new QixiaFoeVariant[]{YING_WEI,YING_WEI,YING_WEI};
        };
        int size=shadow?Math.min(roster.length,count):Math.min(roster.length,
                w.getDifficulty()==Difficulty.EASY?3:w.getDifficulty()==Difficulty.HARD?5:4);
        QixiaFoeEntity leader=null;
        for(int i=0;i<size;i++){
            double lateral=i==0?0:(i%2==1?-1:1)*(i<=2?3.5:2);
            double depth=i==0?0:i<=2?-2:4;
            var raw=base.add(out.scale(depth)).add(side.scale(lateral));
            var unit=QixiaFoeSystem.spawnFor(w,roster[i],raw,p);
            if(unit==null){if(i==0)return false;continue;}
            mark(unit);
            if(leader==null)leader=unit;
            else QixiaFoeSystem.bindEscort(unit,leader);
            if (shadow) BladeSignal.shape(w, BladeSignal.FADE, unit.position(), unit.getEyePosition(), 0x9362ea, .75f, 12, unit.getId());
        }
        if(leader==null)return false;
        p.getPersistentData().putLong(NEXT,w.getGameTime()+2400);
        if(!shadow)w.playSound(null,leader.blockPosition(),SoundEvents.RAID_HORN.value(),SoundSource.HOSTILE,1.65f,
            kind==Kind.NIGHT?.7f:.93f);
        QixiaNotice.push(p,Component.literal(switch(kind){
            case SHADOW->"§5身后有动静，影卫从两翼杀来！";
            case ROAD->"§c魔教劫道！土旗封路，提防后排的霹雳雷。";
            case NIGHT->"§c黑虎崖追兵赶到！影卫压阵，弓手在后。";
        }));
        return true;
    }
}
