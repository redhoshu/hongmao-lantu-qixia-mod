package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.fx.StrokePayload;
import java.util.WeakHashMap;
import com.guoman.dimension.volumes.qixia.epic.SolarCast;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Only the server's accepted moves enter this channel. No damage, targeting or
 * costs are decided here. The synchronous resolution scope captures the first
 * direct damage event once, even for multi-hit skills and multiple opponents.
 */
public final class CombatStroke {
    private CombatStroke() {}
    private record Wind(ResourceKey<Level> world, Vec3 from, StrokePayload payload) {}
    private static final WeakHashMap<LivingEntity, Wind> WIND = new WeakHashMap<>();
    private static Impact active;
    private static StrokePayload latest;
    private static long sent;
    static StrokePayload latest(){return latest;}
    static long sent(){return sent;}
    static void clear(){WIND.clear();latest=null;sent=0;active=null;}
    private static final class Impact {
        final LivingEntity actor;
        Vec3 contact;
        Impact(LivingEntity actor){this.actor=actor;}
    }
    public static String id(QixiaIdentity form,String name){
        String school=switch(form){
            case HONGMAO->"changhong";case LANTU->"bingpo";case SHALI->"ziyun";
            case DABEN->"benlei";case TIAOTIAO->"qingguang";case DOUDOU->"yuhua";case DADA->"xuanfeng";
        };
        return school+"."+name;
    }
    private static void send(ServerLevel level,Vec3 from,StrokePayload payload){
        payload.broadcast(level,from);
        latest=payload;
        sent++;
    }
    public static void wind(LivingEntity actor,String art,int owner,float power,int ticks,Vec3 end){
        if (!(actor.level() instanceof ServerLevel l) || ticks<=0) return;
        cancel(actor);
        var packet=new StrokePayload(actor.getId(),art,owner,power,ticks,end);
        WIND.put(actor,new Wind(l.dimension(),actor.position(),packet));
        send(l,actor.position(),packet);
        SolarCast.begin(actor,art,ticks);
        if(actor instanceof net.minecraft.server.level.ServerPlayer p)Footwork.begin(p,art,ticks);
        if(actor instanceof net.minecraft.server.level.ServerPlayer p)
            com.guoman.dimension.volumes.qixia.epic.PlayerAscents.ground(p,art,ticks,true);
    }
    public static boolean winding(LivingEntity actor,String art){
        var wind=WIND.get(actor);
        return actor.level() instanceof ServerLevel && wind!=null && art.equals(wind.payload.art());
    }
    public static boolean winding(LivingEntity actor){
        return actor.level() instanceof ServerLevel && WIND.containsKey(actor);
    }
    public static void cancel(LivingEntity actor){
        if (!(actor.level() instanceof ServerLevel l)) return;
        var old=WIND.remove(actor);
        if(actor instanceof net.minecraft.server.level.ServerPlayer p)Footwork.stop(p);
        if(old==null)return;
        var p=old.payload;
        if(SolarCast.supports(p.art()))SolarCast.cancel(actor);
        if(actor instanceof net.minecraft.server.level.ServerPlayer player)
            com.guoman.dimension.volumes.qixia.epic.PlayerAscents.ground(player,p.art(),0,false);
        var original=l.dimension()==old.world ? l:l.getServer().getLevel(old.world);
        if(original!=null)send(original,old.from,new StrokePayload(p.caster(),p.art(),-1,p.power(),-1,p.end()));
    }
    static void interruptSeal(LivingEntity actor){
        var wind=WIND.get(actor);
        if(wind!=null && wind.payload.art().equals(QixiaArtGates.ID_SEAL))cancel(actor);
    }
    static void finishSeal(LivingEntity actor,Runnable effect){
        var wind=WIND.get(actor);
        if(wind!=null && wind.payload.art().equals(QixiaArtGates.ID_SEAL))
            resolve(actor,actor.position(),effect);
        else instant(actor,QixiaArtGates.ID_SEAL,1,actor.position(),effect);
    }
    static boolean landed(LivingEntity actor,LivingEntity victim){
        if(active==null || active.actor!=actor || actor==victim)return false;
        if(active.contact==null)active.contact=victim.getBoundingBox().getCenter();
        return true;
    }
    /** Release a queued action. If a caller did not have a windup, supply its id via instant(). */
    public static void resolve(LivingEntity actor,Vec3 end,Runnable effect){
        var wind=WIND.remove(actor);
        if(wind==null || wind.world!=actor.level().dimension()){
            effect.run();
            return;
        }
        var p=wind.payload;
        SolarCast.release(actor,p.art());
        instant(actor,p.art(),p.power(),end,effect);
    }
    public static void instant(LivingEntity actor,String art,float power,Vec3 end,Runnable effect){
        if(!(actor.level() instanceof ServerLevel l)){effect.run();return;}
        var previous=active;
        var scope=new Impact(actor);
        active=scope;
        try {
            effect.run();
        } finally {
            active=previous;
        }
        if(actor.level()!=l || actor.isRemoved())return;
        boolean hit=scope.contact!=null;
        // A marked strike must stay on the footprint announced before the dodge.
        boolean fixed=art.startsWith("mojiao.boss.") || art.equals("combo.qijianhebi");
        Vec3 point=hit && !fixed ? scope.contact:end;
        send(l,actor.position(),new StrokePayload(actor.getId(),art,-1,hit?power:-power,0,point));
    }
    /** No server target on a miss. Clip the visible end to the same terrain as the skill. */
    public static Vec3 aim(LivingEntity actor,double distance){
        if(distance<=0)return actor.getBoundingBox().getCenter();
        if(actor instanceof net.minecraft.server.level.ServerPlayer p && Footwork.focus(p)!=null){
            Vec3 eye=p.getEyePosition();
            return p.level().clip(new net.minecraft.world.level.ClipContext(eye,eye.add(Footwork.aim(p).scale(distance)),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p)).getLocation();
        }
        return actor.pick(distance,1,false).getLocation();
    }
}
