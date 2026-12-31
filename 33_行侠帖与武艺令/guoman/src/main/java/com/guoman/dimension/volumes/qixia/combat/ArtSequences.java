package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.QixiaQi;
import com.guoman.dimension.volumes.qixia.chord.Gathering;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook.ArtDef;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcCultivation;
import com.guoman.dimension.volumes.qixia.wuyi.Manual;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.combat.QixiaArtHit.*;

/** Short, server-scored continuations. One cost, one cast, one total budget per victim.
 * Do not persist unfinished attacks, acquire targets across worlds or mutate blocks. */
final class ArtSequences {
    private ArtSequences(){}
    private record Beat(ServerLevel world,long at,String skill,int step,Step action){}
    @FunctionalInterface private interface Step {void run(ServerPlayer p,int step);}
    private record Lure(UUID previous,UUID current,long end){}
    private static final Map<ServerPlayer,List<Beat>> sequence=new WeakHashMap<>();
    private static final Map<Mob,Lure> lures=new WeakHashMap<>();
    private static void series(ServerPlayer p,String id,int count,int interval,Step action){
        var l=p.serverLevel();
        List<Beat> queue=sequence.computeIfAbsent(p,k->new ArrayList<>());
        if(queue.size()+count>24)return;
        for(int i=1;i<count;i++)queue.add(new Beat(l,l.getGameTime()+(long)i*interval,id,i,action));
        action.run(p,0);
    }
    static void tick(ServerPlayer p){
        var all=sequence.get(p);
        if(all==null)return;
        if(!p.isAlive()||p.isRemoved()||p.isSpectator()||Gathering.bound(p)){cancel(p);return;}
        long now=p.level().getGameTime();
        var due=new ArrayList<Beat>();
        all.removeIf(b->{
            if(b.world!=p.level()||!Manual.active(p,b.skill))return true;
            if(now<b.at)return false;
            due.add(b);return true;
        });
        if(all.isEmpty())sequence.remove(p);
        for(var b:due)if(p.isAlive()&&!p.isRemoved())b.action.run(p,b.step);
    }
    static void resetTargets(ServerLevel level){
        if(lures.isEmpty())return;
        var it=lures.entrySet().iterator();
        while(it.hasNext()){
            var row=it.next();
            var m=row.getKey();var lure=row.getValue();
            if(m==null||!m.isAlive()){it.remove();continue;}
            if(m.level()!=level)continue;
            var now=m.getTarget();
            if(now!=null&&!now.getUUID().equals(lure.current)){it.remove();continue;}
            if(level.getGameTime()<lure.end && now!=null&&now.isAlive())continue;
            var previous=lure.previous==null?null:level.getEntity(lure.previous);
            m.setTarget(previous instanceof LivingEntity living && living.isAlive() && m.canAttack(living)?living:null);
            it.remove();
        }
    }
    static void cancel(ServerPlayer p){sequence.remove(p);}
    static void clear(){sequence.clear();lures.clear();}
    static List<LivingEntity> near(ServerPlayer p,Vec3 at,double r){
        var list=p.serverLevel().getEntitiesOfClass(LivingEntity.class,new AABB(at,at).inflate(r),
                e->e.getBoundingBox().distanceToSqr(at)<=r*r && permitted(p,e));
        list.sort(Comparator.comparingDouble(e->e.distanceToSqr(at)));
        return list;
    }
    private static Vec3 aim(ServerPlayer p){
        Vec3 face=Footwork.aim(p).multiply(1,0,1);
        return face.lengthSqr()>.001?face.normalize():Vec3.directionFromRotation(0,p.getYRot());
    }
    static void push(LivingEntity target,Vec3 origin,double horizontal,double up){
        Vec3 dir=target.position().subtract(origin).multiply(1,0,1).normalize().scale(horizontal);
        target.push(dir.x,up,dir.z);target.hurtMarked=true;
    }
    static void cold(ServerPlayer p,LivingEntity e,int t,int strength){
        e.setTicksFrozen(Math.max(e.getTicksFrozen(),t));
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,t,strength,false,true),p);
    }
    static void weak(ServerPlayer p,LivingEntity e,int t){
        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,t,0,false,true),p);
    }
    private static void venom(ServerPlayer p,LivingEntity e,int t){
        e.addEffect(new MobEffectInstance(MobEffects.POISON,t,0,false,true),p);
    }
    private static void strike(ServerPlayer p,LivingEntity e,float damage){
        QixiaArtCast.hurt(p,e,damage);
    }
    static void volleys(ServerPlayer owner,ArtDef d,float damage,int color){
        String id=d.id();
        boolean wave=id.equals("changhong.jilang");
        boolean staff=d.category().equals("COMBO_STAFF"),axe=d.category().equals("COMBO_AXE");
        var score=Objects.requireNonNull(BladePath.of(id));
        int count=score.blows();
        double range=wave?7.8:staff?6.3:d.category().equals("COMBO_WHIP")?7:3.4+.52*d.tier();
        var origin=owner.position();
        if(id.equals("bingpo.yunv"))owner.clearFire();
        series(owner,id,count,score.beat(),(p,i)->{
            if(origin.distanceToSqr(p.position())>144||EpicArts.staggered(p))return;
            var l=p.serverLevel();
            double cone=(staff?82:48)+i*9;
            arcWave(l,p,range,cone,color);
            Vec3 hand=p.getEyePosition().add(0,-.32,0);
            var focus=Footwork.focus(p);
            Vec3 point=focus==null?hand.add(aim(p).scale(range*.75)).add(0,i==1?.25:-.51,0)
                    :focus.getBoundingBox().getCenter();
            BladeSignal.shape(l,axe?BladeSignal.HEAVY:BladeSignal.CUT,hand,point,color,axe?1.38f:.94f,6,i+1);
            for(var target:cone(l,p,range,cone)){
                strike(p,target,damage/count);
                if(i==count-1){
                    if(id.equals("mojiao.jinshe"))venom(p,target,65);
                    if(id.equals("bingpo.yunv"))cold(p,target,32,1);
                    if(axe||staff||wave)push(target,p.position(),wave?1.18:.69,.26);
                }
            }
        });
    }
    static void torrent(ServerPlayer owner,ArtDef d,float damage,int color){
        String id=d.id();
        boolean guard=d.category().equals("INVULN_SPIN");
        boolean song=d.category().equals("RANGED_AURA");
        boolean storm=d.category().equals("SPIN_VORTEX")||d.category().equals("AOE_TORNADO");
        boolean electric=id.equals("benlei.benleigungun");
        boolean rain=d.category().equals("PROJECTILE_RAIN");
        int count=electric?5:3;
        if(guard)owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,38,4,false,false));
        series(owner,id,count,electric?12:song?7:4,(p,i)->{
            var l=p.serverLevel();
            Vec3 center=p.position().add(0,.78,0);
            double radius=song?5.5+i:rain?7.2:electric?3.4:3.25+.65*d.tier()+i*.55;
            shock(l,p.position(),radius,color);
            int kind=song?BladeSignal.STRINGS:electric?BladeSignal.BIND:rain?BladeSignal.RISE:BladeSignal.HALO;
            BladeSignal.shape(l,kind,center,center.add(aim(p).scale(radius)),color,1.18f,10,i);
            for(var target:near(p,center,radius)){
                if(song||rain||electric)trail(l,rain?target.getEyePosition().add(0,4,0):center,target.getEyePosition(),color,.35);
                strike(p,target,damage/count);
                push(target,center,storm&&i<count-1?-.38:i==count-1||electric?.61:.13,storm?.31:.115);
            }
        });
    }
    static void bed(ServerPlayer p,ArtDef d,float damage,int color){
        String id=d.id();
        boolean fire=id.equals("changhong.huoyunmantian"),poison=id.equals("mojiao.anran");
        Vec3 point=fire?CombatStroke.aim(p,6.5):p.position().add(0,.8,0);
        double radius=fire?4.8:4.2+d.tier()*.68;
        int count=poison?1:3;
        series(p,id,count,fire?8:13,(source,i)->{
            var l=source.serverLevel();
            shock(l,point.add(0,-.5,0),radius,color);
            for(int j=0;j<5;j++){
                double angle=j*Math.PI*.4+i*1.97;
                var at=point.add(Math.cos(angle)*radius*.61,0,Math.sin(angle)*radius*.61);
                var begin=at.add(0,fire?4.1:1.5,0);
                BladeSignal.shape(l,fire?BladeSignal.CRUSH:BladeSignal.FADE,begin,at,color,.94f,11,j+i);
            }
            for(var target:near(source,point,radius)){
                strike(source,target,damage/count);
                if(fire)target.igniteForSeconds(2);
                else if(poison){venom(source,target,80);weak(source,target,60);}
                else target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,38,1),source);
            }
        });
    }
    static void chain(ServerPlayer p,ArtDef d,float damage,int color){
        int limit=d.id().equals("benlei.jiaojia")?5:4;
        var seen=new HashSet<UUID>();
        Vec3 center=p.getEyePosition();
        LivingEntity source=p;
        for(int i=0;i<limit;i++){
            var targets=near(p,center,i==0?8:5);
            LivingEntity next=null;
            for(var candidate:targets){
                if(!seen.contains(candidate.getUUID())&&source.hasLineOfSight(candidate)){
                    next=candidate;break;
                }
            }
            if(next==null)return;
            seen.add(next.getUUID());
            Vec3 end=next.getBoundingBox().getCenter();
            BladeSignal.shape(p.serverLevel(),BladeSignal.BIND,center,end,color,1.29f,12+i*2,i);
            trail(p.serverLevel(),center,end,color,.59);
            strike(p,next,damage*(1-.09f*i));
            next.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,24,2),p);
            center=end;source=next;
        }
    }
    private static boolean canLure(LivingEntity e){
        return e instanceof Monster m && !m.isNoAi() && !m.isInvulnerable() &&
                BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("minecraft")
                && m.getMaxHealth()<=60 && !m.isVehicle() && !m.isPassenger();
    }
    static void lure(ServerPlayer p,int color,float damage){
        var l=p.serverLevel();var crowd=near(p,p.position(),7.);
        for(var target:crowd){
            strike(p,target,damage);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,42,1),p);
            weak(p,target,52);
            if(!(target instanceof Mob mob)||!canLure(mob)||!mob.isAlive()||lures.containsKey(mob))continue;
            for(var other:crowd)if(other!=mob&&canLure(other)&&other.isAlive()&&!mob.isAlliedTo(other)
                    &&mob.hasLineOfSight(other)&&mob.canAttack(other)){
                var before=mob.getTarget();
                mob.setTarget(other);
                if(mob.getTarget()==other){
                    lures.put(mob,new Lure(before==null?null:before.getUUID(),other.getUUID(),l.getGameTime()+70));
                    trail(l,mob.getEyePosition(),other.getEyePosition(),color,.27);
                }
                break;
            }
        }
    }
    static void drainQi(ServerPlayer p,LivingEntity e){
        int amount=0;
        if(e instanceof ServerPlayer foe){
            amount=Math.min(QixiaQi.get(foe),5);
            if(amount>0&&!QixiaQi.consume(foe,amount))amount=0;
        }else if(e instanceof Mob m && e instanceof com.guoman.dimension.volumes.qixia.npc.NpcStance){
            amount=(int)Math.min(QixiaNpcCultivation.qi(m),5);
            if(amount>0&&!QixiaNpcCultivation.spend(m,amount))amount=0;
        }
        if(amount>0)QixiaQi.restore(p,amount);
    }
}
