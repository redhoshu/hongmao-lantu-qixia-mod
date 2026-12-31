package com.guoman.dimension.volumes.qixia.epic;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaSounds;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity;
import com.guoman.dimension.volumes.qixia.npc.QixiaElder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.EnumSet;
import java.util.UUID;

/** A paired counter in ordinary NPC combat. The network clock is only a cue;
 * the server alone commits damage. No block edits, summons or item transfers. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class FireDuel {
    private FireDuel() {}
    public interface Lead {
        long fireClock();
        void fireClock(long start);
        State fireState();
    }
    public static final class State {
        private UUID other;
        private FireCloud cloud;
        private double ground,clearance;
        private int contact;
        private long next,voice;
        public State(){}
    }
    public static final int IMPACT=169, END=198;
    private static final int[] T={0,18,35,45,55,71,86,102,121,135,148,156,164,169,181,198};
    private static final int[] F={548,620,734,925,984,1100,1285,1428,1526,1860,1928,2108,2222,2285,2364,2583};
    /** The fight skips reaction cuts but keeps the source poses. */
    public static float frame(float age) {
        for(int i=1;i<T.length;i++)if(age<=T[i])return F[i-1]+(F[i]-F[i-1])*
                (Math.max(0,age-T[i-1])/(T[i]-T[i-1]));
        return F[F.length-1];
    }
    // Poses have their own retiming between the mechanical anchors. Keep the
    // original weather, pull, damage, cooldown and knockback clocks untouched.
    private static final int[] POSE_T={0,4,36,43,46,67,70,86,91,96,102,121,131,135,145,155,159,164,169,181,198};
    private static final int[] POSE_F={548,578,668,925,950,985,1053,1082,1255,1323,1428,1526,1764,1902,1921,1962,2108,2222,2285,2364,2583};
    public static float poseFrame(float age){
        if(age>=164 || age>=102 && age<=121)return frame(age);
        for(int i=1;i<POSE_T.length;i++)if(age<=POSE_T[i]){
            float t=Math.clamp((age-POSE_T[i-1])/(POSE_T[i]-POSE_T[i-1]),0f,1f);
            return POSE_F[i-1]+t*(POSE_F[i]-POSE_F[i-1]);
        }
        return frame(age);
    }
    public static boolean active(Mob a) {
        if(!(a instanceof Lead l) || l.fireClock()<=0 || !a.isAlive())return false;
        long age=a.level().getGameTime()+1-l.fireClock();
        return age>=0 && age<END;
    }
    public static float sample(Mob a,float partial){
        if(!active(a))return -1;
        return poseFrame(a.level().getGameTime()+1-((Lead)a).fireClock()+partial);
    }
    public static final class Brace extends Goal {
        private final Mob actor;
        public Brace(Mob a){
            actor=a;
            setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK,Flag.JUMP));
        }
        @Override public boolean canUse(){return active(actor);}
        @Override public void start(){actor.getNavigation().stop();}
        @Override public void tick(){
            if(actor.getTarget()!=null)actor.getLookControl().setLookAt(actor.getTarget(),55,45);
        }
    }
    private static void play(Mob mob,String id,float volume){
        mob.level().playSound(null,mob.getX(),mob.getEyeY(),mob.getZ(),
                QixiaSounds.effect("huowu."+id),SoundSource.HOSTILE,volume,1f);
    }
    private static void say(Mob mob,String id,int length){
        State s=((Lead)mob).fireState();
        long now=mob.level().getGameTime();
        if(now<s.voice)return;
        play(mob,id,1.25f);s.voice=now+length;
    }
    /** Epic Fight requests these on authoritative attack commitment, never per render frame. */
    public static void announce(Mob mob,String move,boolean follow){
        if(!(mob instanceof Lead l)||mob.level().isClientSide || active(mob))return;
        long now=mob.level().getGameTime();
        if(l.fireState().voice>now)return;
        // Reserve the first call when the two leads are about to commit to the exchange.
        if(l.fireState().next<=now && (mob instanceof QixiaElder && mob.getTarget() instanceof HeartTigerEntity ||
                mob instanceof HeartTigerEntity && mob.getTarget() instanceof QixiaElder)
                && mob.getTarget() instanceof Mob foe && foe.getTarget()==mob && mob.distanceToSqr(mob.getTarget())<=81)return;
        if(mob instanceof QixiaElder){
            if(move.equals("burning_sky"))say(mob,"live_reply",64);
            else if(!follow&&(move.equals("falling_sun")||move.equals("gate")))
                say(mob,"cat_leap",56);
        }else if(mob instanceof HeartTigerEntity){
            if(move.equals("eclipse") || move.equals("black_sun"))say(mob,"tiger_break",112);
            else if(!follow && l.fireState().voice==0)say(mob,"tiger_advance",111);
        }
    }
    private static void bind(Mob a,Mob b,long now){
        SolarCast.cancel(a);
        Lead lead=(Lead)a;
        State s=lead.fireState();
        s.other=b.getUUID();s.contact=0;s.next=now+END+720;
        s.ground=a.getY();s.clearance=Qinggong.headroom(a,a instanceof QixiaElder?4.05:1.8);
        lead.fireClock(now+1);
        if(a instanceof QixiaElder)s.cloud=new FireCloud(a,b,now+1);
        a.getNavigation().stop();a.setTarget(b);
        a.setAggressive(true);
    }
    private static void finish(Mob a){
        Lead lead=(Lead)a;
        if(lead.fireState().cloud!=null && a.level() instanceof ServerLevel world){
            lead.fireState().cloud.end(world,a);lead.fireState().cloud=null;
        }
        lead.fireClock(0);lead.fireState().other=null;lead.fireState().contact=0;
    }
    private static void breakPair(Mob a,ServerLevel world){
        var s=((Lead)a).fireState();
        if(s.other!=null && world.getEntity(s.other) instanceof Mob b && b instanceof Lead l &&
                a.getUUID().equals(l.fireState().other))finish(b);
        finish(a);
    }
    @SubscribeEvent public static void leave(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent event){
        if(event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof Mob a
                && a instanceof Lead lead && lead.fireClock()>0)breakPair(a,level);
    }
    private static boolean interrupted(Mob a,Mob b){
        return !a.isAlive() || a.isRemoved() || a.isNoAi() || a.isPassenger() ||
                a.getTarget()!=null && a.getTarget()!=b ||
                a.hurtTime>6 && a.getLastHurtByMob()!=null && a.getLastHurtByMob()!=b;
    }
    private static void face(Mob a,Mob b){
        a.getNavigation().stop();
        double dx=b.getX()-a.getX(),dz=b.getZ()-a.getZ();
        float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
        a.setYRot(yaw);a.setYBodyRot(yaw);a.setYHeadRot(yaw);
        a.setDeltaMovement(0,a.getDeltaMovement().y,0);
    }
    @SubscribeEvent public static void tick(EntityTickEvent.Post event){
        if(!(event.getEntity() instanceof Mob a) || !(a instanceof Lead l)
                || !(a.level() instanceof ServerLevel world))return;
        State s=l.fireState();long now=world.getGameTime();
        if(l.fireClock()==0){
            if(!(a instanceof QixiaElder) || s.next>now)return;
            if(!(a.getTarget() instanceof HeartTigerEntity b) || b.combatLocked() || b.fireState().next>now ||
                    b.fireClock()!=0 || interrupted(a,b)||interrupted(b,a) ||
                    b.getTarget()!=a || !a.hasLineOfSight(b)||a.distanceToSqr(b)>81 || !a.onGround() || !b.onGround()){
                s.contact=0;return;
            }
            if(++s.contact<12)return;
            bind(a,b,now);bind(b,a,now);
        }
        if(s.other==null || !(world.getEntity(s.other) instanceof Mob b) || !(b instanceof Lead partner) ||
                partner.fireClock()!=l.fireClock() || !a.getUUID().equals(partner.fireState().other)){
            finish(a);return;
        }
        long age=now+1-l.fireClock();
        if(age>=END || interrupted(a,b)||interrupted(b,a) || a.distanceToSqr(b)>144 || age<IMPACT && !a.hasLineOfSight(b) ||
                a instanceof HeartTigerEntity tiger && tiger.combatLocked() && age<IMPACT){
            breakPair(a,world);return;
        }
        if(age<IMPACT)face(a,b);
        Qinggong.duet(a,s.ground,s.clearance,(int)age,a instanceof QixiaElder);
        if(!(a instanceof QixiaElder) || !(b instanceof HeartTigerEntity tiger))return;
        if(s.cloud!=null)s.cloud.update(world,a,b,(int)age);
        String lead=WhiteCalls.at((int)age,false),answer=WhiteCalls.at((int)age,true);
        if(lead!=null){play(a,lead,1.25f);s.voice=now+48;}
        if(answer!=null){play(tiger,answer,1.25f);tiger.fireState().voice=now+24;}
        switch((int)age){
            // Dialogue is cut at the breath and time-compressed without a pitch change.
            // Keep the two syllable pairs separate so the spinning and release beats land.
            case 0 -> play(a,"spiral",.65f);
            case 34 -> play(a,"live_rush",.75f);
            case 45 -> play(tiger,"ward",.74f);
            case 87 -> play(a,"spiral",.72f);
            case 121 -> {play(a,"live_pillar",1f);play(a,"split",.62f);}
            case 135 -> play(tiger,"ward",.87f);
            case 182 -> play(a,"live_ash",.79f);
            case IMPACT -> {
                // A short, live line-of-sight check. No global AOE and no player kill credit.
                if(a.hasLineOfSight(tiger) && a.distanceToSqr(tiger)<=100){
                    play(tiger,"live_blast",1.12f);
                    double dx=a.getX()-b.getX(),dz=a.getZ()-b.getZ();
                    if(tiger.hurt(a.damageSources().mobAttack(a),Math.min(72f,tiger.getMaxHealth()*.08f)))
                        tiger.knockback(1.25,dx,dz);
                }
            }
        }
    }
}
