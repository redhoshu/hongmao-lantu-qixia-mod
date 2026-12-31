package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.JianghuRoster.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.fx.*;
import com.guoman.dimension.volumes.qixia.incite.QixiaInciteRuntime;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.*;
import java.util.*;

/** One server-side captain for each fixed formation. Each order releases the unit to its
 * existing weapon AI. No extra melee damage, no teleporting through intervening terrain. */
public final class BattleLine {
    public enum Phase { WATCH, SIGNAL, VOLLEY, PRESS, BREAK, RETURN }
    private record Guard(Slot slot,Mob mob,Vec3 home) {}
    private final Band band;
    private final Set<UUID> released=new HashSet<>();
    private final Map<String,Long> turns=new HashMap<>();
    private final Map<String,Integer> stalled=new HashMap<>();
    private UUID focus;
    private Phase phase=Phase.WATCH;
    private long started,lastSight,brokenUntil,nextHorn,lastTick;
    private boolean reserve,split;
    BattleLine(Band b){this.band=b;}
    public boolean engaged(){return focus!=null;}
    public Phase phase(){return phase;}
    public boolean reservesIn(){return reserve;}
    static BattleLine of(Mob m){
        if(!(m.level() instanceof ServerLevel w))return null;
        Slot s=JianghuPosts.role(m);
        return s==null||!s.unit()?null:Watchbook.get(w).lines.get(s.group());
    }
    /** Suppress ordinary target scans during a manoeuvre, but never override 离间令. */
    public static boolean accepts(Mob m,LivingEntity who){
        if(who==null||!(m.level() instanceof ServerLevel w)||!w.dimension().equals(QixiaDimension.DIMENSION)
                ||!(m instanceof QixiaFoeEntity || m instanceof QixiaCastEntity || m instanceof QixiaHeroEntity))return true;
        var slot=JianghuPosts.role(m);
        if(slot==null||QixiaInciteRuntime.opposed(m,who))return true;
        if(QixiaInciteRuntime.isIncited(m))return false;
        if(who.getTags().contains("guoman_parasol_duel")||who.isSpectator()
                ||who instanceof Player p && p.isCreative())return false;
        if(!slot.unit()){
            if(who instanceof Mob other && JianghuPosts.role(other)!=null && m.getLastHurtByMob()!=who){
                // A story garrison should not kill the host of a quest while the player is still travelling.
                var base=JianghuPosts.home(m);
                if(base!=null && base.distSqr(who.blockPosition())>14*14)return false;
            }
            return true;
        }
        BattleLine l=of(m);
        return l!=null && who.getUUID().equals(l.focus) && l.released.contains(m.getUUID());
    }
    public static boolean occupied(Mob m){
        var s=JianghuPosts.role(m);
        if(s==null||!s.unit()||QixiaInciteRuntime.isIncited(m))return false;
        BattleLine l=of(m);
        return l==null||!l.released.contains(m.getUUID());
    }
    static void clear(Mob m){
        if(m.getTarget()!=null)m.setTarget(null);
        if(m instanceof QixiaCastEntity c)c.brain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        m.setAggressive(false);
    }
    private static boolean usable(Mob m){
        return m.isAlive() && !m.isNoAi() && !m.isPassenger() && !m.isVehicle()
                && !CampLife.withdrawing(m)&&!QixiaInciteRuntime.isIncited(m)
                && !EpicArts.staggered(m);
    }
    private static boolean hostile(Mob m, LivingEntity target){
        if(target==null || !target.isAlive() || target.isInvulnerable() || m.level()!=target.level()
                || m==target || target.isSpectator() || target.getTags().contains("guoman_parasol_duel")
                || m.isAlliedTo(target) || QixiaFactionRules.friendly(m,target)
                || target instanceof Mob other && (CampLife.withdrawing(other)
                    ||other instanceof QixiaHeroEntity h&&(h.isRescuing()||h.isDueling())))return false;
        if(target instanceof Player p)return !p.isCreative() && m.canAttack(p);
        return m.canAttack(target) && (QixiaFactionRules.hostile(m,target) || m.getLastHurtByMob()==target);
    }
    private static void assign(Mob m,LivingEntity foe){
        if(m.getTarget()!=foe)m.setTarget(foe);
        if(m.getTarget()==foe && m instanceof QixiaCastEntity c)
            c.brain().setMemory(MemoryModuleType.ATTACK_TARGET,foe);
    }
    private List<Guard> muster(ServerLevel w,Watchbook book){
        var guards=new ArrayList<Guard>(band.members().size());
        for(var s:band.members()){
            var m=book.member(w,s.key());
            if(m==null)continue;
            var base=JianghuPosts.home(m);
            if(base!=null)guards.add(new Guard(s,m,Vec3.atBottomCenterOf(base)));
        }
        return guards;
    }
    private LivingEntity detect(ServerLevel w,List<Guard> troops,Vec3 centre){
        LivingEntity best=null;double score=Double.MAX_VALUE;
        var box=new AABB(centre,centre).inflate(33,15,33);
        for(var mob:w.getEntitiesOfClass(LivingEntity.class,box,
                x->x.isAlive()&&!x.isSpectator()&&(x instanceof Player||x instanceof NpcStance
                        ||x instanceof TamableAnimal||x instanceof net.minecraft.world.entity.npc.Villager))){
            if(mob instanceof Player p&&p.isCreative() || mob instanceof Mob other&&QixiaInciteRuntime.isIncited(other))continue;
            double distance=mob.position().distanceToSqr(centre);
            if(distance>32*32)continue;
            for(var g:troops){
                var sentry=g.mob;
                if(!usable(sentry))continue;
                boolean hit=sentry.getLastHurtByMob()==mob && sentry.tickCount-sentry.getLastHurtByMobTimestamp()<60;
                double reach=hit?32:g.slot.rank()==Rank.SENTRY?19:g.slot.leads()?15:12;
                if(mob instanceof Mob visitor && JianghuPosts.role(visitor)!=null&&!hit)reach=8;
                if(sentry.distanceToSqr(mob)>reach*reach||!hostile(sentry,mob)
                        ||!sentry.hasLineOfSight(mob))continue;
                double merit=distance+(hit?-2000:mob instanceof Player?-1000:0);
                if(merit<score){best=mob;score=merit;}
                break;
            }
        }
        return best;
    }
    private static void signal(ServerLevel w,Mob officer,LivingEntity target,String title,String tip,int tint,int ticks){
        if(officer==null)return;
        Beat.around(Beat.FORMATION,officer,target,ticks,tint,title,tip);
        BladeSignal.shape(w,BladeSignal.HALO,officer.position().add(0,.14,0),officer.getEyePosition(),tint,1.65f,ticks,0);
        for(var p:w.players())if(p.distanceToSqr(officer)<34*34 && !p.isSpectator() && p.hasLineOfSight(officer))
            p.displayClientMessage(Component.literal("§6"+title+"  §f"+tip),true);
    }
    private void begin(ServerLevel w,LivingEntity target,List<Guard> team,long now){
        focus=target.getUUID();started=now;lastSight=now;phase=Phase.SIGNAL;
        released.clear();reserve=split;
        Mob captain=team.getFirst().mob;
        if(now<nextHorn)return;
        nextHorn=now+180;
        int color=tint(band.order());
        String name=split?"残阵迎敌":band.order().name;
        signal(w,captain,target,name,split?"阵眼已破，留心散兵":band.order().counter,color,band.order().wind+12);
        captain.playSound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(),.62f,1.22f);
        for(Guard g:team)if(g.mob!=captain && usable(g.mob) && captain.hasLineOfSight(g.mob))
            BladeSignal.shape(w,BladeSignal.ARC,captain.getEyePosition(),g.mob.getEyePosition(),color,.43f,14,0);
    }
    static int tint(Order order){
        return switch(order){
            case PINCER->0xfb77a8;case WEDGE->0xff9c48;case SPRING->0xc68bff;
            case FIVE->0xffcf56;case CROSS->0x7fe0ff;case HUNT->0xf36e4a;default->0xe8b07e;
        };
    }
    private static int side(Guard g,Vec3 right,Vec3 origin){
        if(g.slot.rank()==Rank.LEFT)return -1;
        if(g.slot.rank()==Rank.RIGHT)return 1;
        return g.home.subtract(origin).dot(right)<0?-1:1;
    }
    private void move(ServerLevel w,Guard g,Vec3 dest,double speed,long now){
        var m=g.mob;
        if(m.distanceToSqr(dest)<.94){m.getNavigation().stop();return;}
        if(turns.getOrDefault(g.slot.key(),0L)>now)return;
        turns.put(g.slot.key(),now+10);
        var at=BlockPos.containing(dest);
        if(!PostFooting.loaded(w,at))return;
        var p=PostFooting.find(w,m,at,1,2);
        if(p==null)return;
        m.getNavigation().moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,speed);
    }
    private void home(ServerLevel w,Guard g,long now){
        var m=g.mob;
        if(!usable(m))return;
        clear(m);
        double d=m.distanceToSqr(g.home);
        if(d<1.44){
            stalled.remove(g.slot.key());m.getNavigation().stop();
            if((now/5)%4==0){
                m.setYRot(g.slot.yaw());m.setYBodyRot(g.slot.yaw());m.setYHeadRot(g.slot.yaw());
            }
            return;
        }
        move(w,g,g.home,1.06,now);
        // If the route was mined out, only recover while both endpoints are off screen.
        int age=stalled.merge(g.slot.key(),5,Integer::sum);
        if(age<180 || d<16 || JianghuPosts.near(w,m.blockPosition(),32)
                || JianghuPosts.near(w,BlockPos.containing(g.home),32))return;
        var p=PostFooting.find(w,m,BlockPos.containing(g.home),2,2);
        if(p!=null){m.getNavigation().stop();m.teleportTo(p.getX()+.5,p.getY(),p.getZ()+.5);stalled.remove(g.slot.key());}
    }
    static void guard(ServerLevel w,QixiaFoeEntity m,Slot slot){
        if(!usable(m))return;
        var post=JianghuPosts.home(m);if(post==null)return;
        var foe=m.getTarget();
        if(foe!=null && foe.isAlive() && post.distSqr(foe.blockPosition())<26*26)return;
        if(foe!=null)clear(m);
        if(m.distanceToSqr(Vec3.atBottomCenterOf(post))>3 && PostFooting.loaded(w,post))
            m.getNavigation().moveTo(post.getX()+.5,post.getY(),post.getZ()+.5,1.1);
    }
    public static boolean clearShot(Mob m,LivingEntity v){
        Vec3 from=m.getEyePosition(),to=v.getBoundingBox().getCenter();
        var corridor=new AABB(from,to).inflate(.23);
        for(var ally:m.level().getEntitiesOfClass(LivingEntity.class,corridor,
                a->a!=m&&a!=v&&a.isAlive()&&!a.isSpectator()&&QixiaFactionRules.friendly(m,a)))
            if(ally.getBoundingBox().inflate(.20).clip(from,to).isPresent())return false;
        return true;
    }
    private void manoeuvre(ServerLevel w,Guard g,LivingEntity target,Vec3 centre,Vec3 forward,Vec3 right,
                           int tick,long now){
        Mob m=g.mob;Rank rank=g.slot.rank();Order o=band.order();
        if(!usable(m)){released.remove(m.getUUID());return;}
        if(!hostile(m,target)){released.remove(m.getUUID());clear(m);return;}
        if(CombatStroke.winding(m)||m instanceof QixiaFoeEntity f&&f.bowSample()>0)
            return;
        int side=side(g,right,centre);
        int beat=tick-o.wind;
        double d=m.distanceToSqr(target);
        boolean go=false;
        Vec3 goal=null;
        if(phase!=Phase.SIGNAL){
            if(split)go=true;
            else switch(rank){
                case COMMAND,BANNER -> go=beat>=switch(o){case WEDGE->0;case FIVE->45;case SPRING->28;default->20;};
                case RESERVE -> go=reserve;
                case BOW,BOMB,SENTRY -> {
                    int lag=rank==Rank.BOMB?(o==Order.SPRING?0:24):rank==Rank.SENTRY?0:side<0?0:10;
                    boolean shot=m.hasLineOfSight(target)&&clearShot(m,target);
                    go=(beat>=lag && shot && d<17*17)||d<3*3;
                    if(!go&&beat>=lag){
                        var point=target.position().subtract(forward.scale(rank==Rank.BOMB?10:12))
                                .add(right.scale(side*(shot?4:7)));
                        goal=point.distanceToSqr(centre)>24*24?g.home:point;
                    }
                }
                case MEDIC -> {
                    // Leave healing to the Medic goal. Do not chase a swordsman into the front line.
                    if(d>25){
                        released.remove(m.getUUID());clear(m);
                        if(m.distanceToSqr(g.home)>64)move(w,g,g.home,.94,now);
                        return;
                    }
                    go=true;
                }
                case LEFT,RIGHT -> {
                    double width=switch(o){case PINCER->5.6;case FIVE->4.8;case HUNT->4.1;default->3.3;};
                    Vec3 wing=target.position().add(right.scale(side*width))
                            .add(forward.scale(o==Order.PINCER?1.7:-.8));
                    int wrap=switch(o){case PINCER->36;case WEDGE->16;case HUNT->22;case FIVE->28;default->24;};
                    // Re-form once per cycle unless already in contact.
                    int slot=Math.floorMod(beat,o.cycle);
                    go=slot>=wrap || d<9 || m.distanceToSqr(wing)<3.2 || wing.distanceToSqr(centre)>28*28;
                    if(!go)goal=wing;
                }
                case POINT -> go=beat>=(o==Order.SPRING?18:0);
                default -> go=true;
            }
            if(d<2.6*2.6)go=true;
        }
        if(go){
            released.add(m.getUUID());
            assign(m,target);
        }else{
            released.remove(m.getUUID());clear(m);m.getLookControl().setLookAt(target,38,32);
            if(goal!=null)move(w,g,goal,o==Order.PINCER?1.27:1.13,now);
            else if(rank==Rank.RESERVE && phase!=Phase.SIGNAL)move(w,g,g.home,.95,now);
            else m.getNavigation().stop();
        }
    }
    void tick(ServerLevel w,Watchbook book,long now){
        var team=muster(w,book);
        if(team.isEmpty()){reset();phase=Phase.WATCH;return;}
        var lead=team.getFirst();
        boolean headed=lead.slot.leads();
        // A captain in a neighbouring, unloaded chunk is not defeated.
        var office=book.posts.get(band.members().getFirst().key());
        if(!headed && office!=null && office.actor()!=null){reset();for(var g:team)home(w,g,now);return;}
        if(lastTick+40<now)reset();
        lastTick=now;split=!headed;
        Vec3 base=lead.home;
        if(now<brokenUntil){phase=Phase.BREAK;for(var g:team)home(w,g,now);return;}
        if(focus==null){
            if(phase==Phase.RETURN && now<started+50){for(var g:team)home(w,g,now);return;}
            phase=Phase.WATCH;
            if(now%10!=0)return;
            LivingEntity seen=detect(w,team,base);
            if(seen==null){
                for(var g:team)home(w,g,now);
                return;
            }
            begin(w,seen,team,now);
        }
        LivingEntity victim=w.getEntity(focus) instanceof LivingEntity x?x:null;
        if(victim!=null&&team.stream().anyMatch(g->g.mob.distanceToSqr(victim)<26*26&&g.mob.hasLineOfSight(victim)))
            lastSight=now;
        if(victim==null||!hostile(lead.mob,victim)||victim.position().distanceToSqr(base)>34*34||now>lastSight+40){
            reset();started=now;for(var g:team)home(w,g,now);return;
        }
        // Save at the start of an exchange, periodically in long fights, and on every casualty.
        if(phase==Phase.SIGNAL&&now==started || now%100==0)book.setDirty();
        book.quietUntil.put(band.id(),now+400);
        int tick=(int)(now-started);
        phase=tick<band.order().wind?Phase.SIGNAL:tick<band.order().wind+30?Phase.VOLLEY:Phase.PRESS;
        if(!reserve && (tick>=band.order().cycle || lead.mob.getHealth()<lead.mob.getMaxHealth()*.62
                || team.size()+1<band.members().size()))release(w,team,victim);
        var f=victim.position().subtract(base).multiply(1,0,1);
        Vec3 forward=f.lengthSqr()<.001?new Vec3(0,0,1):f.normalize();
        Vec3 right=new Vec3(forward.z,0,-forward.x);
        for(Guard g:team)manoeuvre(w,g,victim,base,forward,right,tick,now);
    }
    private void reset(){
        phase=Phase.RETURN;focus=null;released.clear();turns.clear();reserve=false;stalled.clear();
    }
    private void release(ServerLevel w,List<Guard> team,LivingEntity foe){
        reserve=true;
        for(var g:team)if(g.slot.rank()==Rank.RESERVE&&usable(g.mob)){
            signal(w,g.mob,foe,"后队接应","预备队已投入战局",0xffbb6d,24);
            g.mob.playSound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(1).value(),.38f,1.36f);
            break;
        }
    }
    public static boolean call(Mob commander,LivingEntity victim){
        var l=of(commander); if(l==null)return false;
        var w=(ServerLevel)commander.level();
        if(!l.reserve)l.release(w,l.muster(w,Watchbook.get(w)),victim);
        return true;
    }
    void fallen(ServerLevel w,Watchbook book,Slot slot,Mob casualty){
        released.remove(casualty.getUUID());
        if(!slot.leads()||phase==Phase.WATCH && casualty.getLastHurtByMob()==null)return;
        var key=focus;reset();brokenUntil=w.getGameTime()+90;phase=Phase.BREAK;
        var team=muster(w,book);
        var player=casualty.getLastHurtByMob() instanceof ServerPlayer p?p:
                key!=null && w.getEntity(key) instanceof ServerPlayer p?p:null;
        for(var g:team)if(usable(g.mob)){
            clear(g.mob);g.mob.getNavigation().stop();
            BladeSignal.shape(w,BladeSignal.FADE,g.mob.getEyePosition(),g.home,0xffda8c,.78f,16,0);
        }
        if(!team.isEmpty())signal(w,team.getFirst().mob,player,"阵破","号令已断，追击或撤出",0xffce5d,40);
        if(player!=null && player.distanceToSqr(casualty)<36*36 && !player.isCreative()&&!player.isSpectator()
                && casualty.getLastHurtByMob()==player){
            var flag="qixia:formation/"+band.id();
            if(!QixiaPlayerData.flag(player,flag)){
                QixiaPlayerData.setFlag(player,flag,true);
                QixiaReputation.add(player,45,"首破"+band.order().name);
            }
        }
    }
}
