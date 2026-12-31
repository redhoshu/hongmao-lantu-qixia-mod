package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.epic.Qinggong;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.fx.RiseSignal;
import com.guoman.dimension.volumes.qixia.fx.RiseSignal.Mark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
import static java.lang.Math.*;
import static com.guoman.dimension.volumes.qixia.combat.BladePath.*;

/** The server chooses actors and launches the move. Only the path is predicted by the local player.
 * All effects query present positions and line of sight at the strike, including every relay slash. */
public final class Footwork {
    private Footwork(){}
    private record Run(RiseSignal path,BladePath form,List<Vec3> trail){}
    private static final Map<UUID,Run> running=new HashMap<>();
    public static void clear(){running.clear();}
    public static RiseSignal path(ServerPlayer p){
        var r=running.get(p.getUUID());return r==null?null:r.path;
    }
    public static boolean able(Player p){
        return p.isAlive()&&!p.isRemoved()&&!p.isSpectator()&&!p.isPassenger()&&!p.isVehicle()
                &&!p.isInWaterOrBubble()&&!p.isInLava()&&!p.getAbilities().flying
                &&!p.isFallFlying()&&!p.onClimbable()&&!p.isSleeping()&&!p.isNoGravity();
    }
    private static boolean foe(ServerPlayer p,LivingEntity e,Vec3 eye,Vec3 view,double range){
        if(!QixiaArtHit.mayHarm(p,e)||e.isInvisibleTo(p)||e.isInvulnerable()||!e.isPickable())return false;
        Vec3 offset=e.getBoundingBox().getCenter().subtract(eye);
        double along=offset.dot(view),dist=offset.length();
        if(dist>range||along<dist*.47-.18||abs(offset.y)>4.5)return false;
        boolean picked=e.getBoundingBox().inflate(.28).clip(eye,eye.add(view.scale(range))).isPresent();
        if(!(picked||e instanceof Enemy||p.getLastHurtMob()==e||p.getLastHurtByMob()==e||
                e instanceof Mob m&&m.getTarget()==p))return false;
        // Only deliberate crosshair selection or a live duel can lock a non-hostile player.
        if(e instanceof Player&&!picked&&p.getLastHurtByMob()!=e)return false;
        return p.hasLineOfSight(e);
    }
    private static double score(LivingEntity e,Vec3 eye,Vec3 direction){
        Vec3 sep=e.getBoundingBox().getCenter().subtract(eye);
        double len=sep.length();
        return len*.25+12*(1-sep.normalize().dot(direction))-
                (e.getBoundingBox().inflate(.18).clip(eye,eye.add(direction.scale(len+1))).isPresent()?5:0);
    }
    public static List<Mark> select(ServerPlayer p,BladePath style,int lead,Vec3 forward){
        Vec3 eye=p.getEyePosition(),view=p.getLookAngle();
        double limit=switch(style.style()){
            case SCORCH -> 0;
            case FAN, SOAR -> 11;
            default -> min(12.2,style.gap()+lead*.42);
        };
        // The first opponent must be within the opener. Further opponents may be one
        // step beyond it. Keep both the initial cone and an unobstructed line per hop.
        double stride=style.beat()*.62+style.gap();
        double search=style.relay()?min(13.5,limit+stride*(style.blows()-1)):limit;
        var pool=new ArrayList<LivingEntity>();
        if(search>0)pool.addAll(p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(search,5,search),e->foe(p,e,eye,view,search)));
        var first=pool.stream().filter(e->e.getBoundingBox().getCenter().distanceToSqr(eye)<=limit*limit)
                .min(Comparator.comparingDouble(e->score(e,eye,view))).orElse(null);
        if(first==null){
            double free=switch(style.style()){
                case DIVE,CRASH -> 3.8;
                case PASS,CHARGE -> min(7.8,lead*.45);
                case RUSH,RELAY -> 1.72;
                case TURN,CROSS -> 1.87;
                default -> 1.25;
            };
            return List.of(new Mark(-1,p.position().add(forward.scale(free+style.gap()))));
        }
        var out=new ArrayList<Mark>();
        LivingEntity current=first;pool.remove(first);
        out.add(new Mark(current.getId(),current.position()));
        while(style.relay()&&!pool.isEmpty()&&out.size()<style.blows()){
            LivingEntity from=current;
            var next=pool.stream().filter(e->e.distanceToSqr(from)<=stride*stride&&from.hasLineOfSight(e))
                    .min(Comparator.comparingDouble(e->e.distanceToSqr(from))).orElse(null);
            if(next==null)break;
            out.add(new Mark(next.getId(),next.position()));pool.remove(next);current=next;
        }
        return List.copyOf(out);
    }
    /** Landing support at a nominated step. Never force-load or float over a cliff. */
    public static boolean foothold(LivingEntity p,Vec3 at){
        var level=p.level();
        var cell=BlockPos.containing(at);
        if(!level.getWorldBorder().isWithinBounds(cell)||!level.hasChunkAt(cell))return false;
        for(int i=0;i<=3;i++){
            var below=cell.below(i);
            var block=level.getBlockState(below);
            if(!block.getFluidState().isEmpty()||block.is(Blocks.MAGMA_BLOCK)||block.is(Blocks.CAMPFIRE)||
                    block.is(Blocks.SOUL_CAMPFIRE)||block.is(Blocks.CACTUS)||block.is(Blocks.POWDER_SNOW))return false;
            if(!block.getCollisionShape(level,below).isEmpty())return true;
        }
        return false;
    }
    public static boolean safe(LivingEntity p,Vec3 velocity){
        Vec3 next=p.position().add(velocity);
        var level=p.level();
        var cell=BlockPos.containing(next);
        if(!level.hasChunkAt(cell)||level.isOutsideBuildHeight(cell)||!level.getFluidState(cell).isEmpty())return false;
        var box=p.getBoundingBox().deflate(.018).expandTowards(velocity);
        return level.getWorldBorder().isWithinBounds(box)&&level.noCollision(p,box);
    }
    public static void begin(ServerPlayer p,String art,int lead){
        stop(p);
        var form=BladePath.of(art);
        if(form==null||!form.moving()||lead<6||lead>75||p.connection==null||!able(p)||p.hurtTime>0||
                !p.onGround()&&(!foothold(p,p.position())||p.fallDistance>1.4f))return;
        Vec3 forward=Vec3.directionFromRotation(0,p.getYRot()).normalize();
        var marks=select(p,form,lead,forward);
        float peak=(float)Qinggong.headroom(p,min(lead*.205,form.peak()));
        var route=new RiseSignal(p.level().dimension().location(),p.level().getGameTime(),p.getId(),art,
                p.position(),forward,peak,lead,marks);
        if(!foothold(p,form.point(route,p,lead+form.tail()+3)))return;
        for(int i=1;i<=form.blows();i++)
            if(!foothold(p,form.point(route,p,lead+(i-1)*form.beat()+2)))return;
        var trail=new ArrayList<Vec3>();trail.add(p.position());
        running.put(p.getUUID(),new Run(route,form,trail));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,route);
    }
    public static void tick(ServerPlayer p,long age){
        var run=running.get(p.getUUID());if(run==null)return;
        var a=run.path;
        if(age<0||age>a.ticks()+run.form.tail()+5||!able(p)||p.hurtTime>0||
                p.position().distanceToSqr(a.feet())>21*21||!p.level().dimension().location().equals(a.world())){
            stop(p);return;
        }
        if(p.position().distanceToSqr(run.trail.getLast())>2.75*2.75){stop(p);return;}
        run.trail.add(p.position());
        double y=p.getY()-a.feet().y;
        if(y>=-1.25&&y<=a.height()+1.25&&a.height()>.18)p.resetFallDistance();
    }
    public static void stop(ServerPlayer p){
        var r=running.remove(p.getUUID());
        if(r!=null&&p.connection!=null&&!p.isRemoved())
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,r.path.cancel());
    }
    public static LivingEntity focus(ServerPlayer p){
        var run=running.get(p.getUUID());if(run==null)return null;
        var a=run.path;
        int phase=run.form.targetIndex(p.level().getGameTime()-a.start(),a.ticks());
        for(int i=0;i<a.marks().size();i++){
            var target=a.target(phase+i,p);
            if(target!=null&&QixiaArtHit.permitted(p,target)&&!target.isInvisibleTo(p))return target;
        }
        return null;
    }
    public static Vec3 aim(ServerPlayer p){
        var foe=focus(p);
        return foe==null?p.getLookAngle():foe.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize();
    }
    /** Rolling contact along the actual dash, never a second teleport. */
    public static List<LivingEntity> sweep(ServerPlayer p,double width,int ink){
        var r=running.get(p.getUUID());
        var victims=new LinkedHashSet<LivingEntity>();
        if(r!=null){
            var points=r.trail;
            int i=r.form.relay()?max(0,points.size()-r.form.beat()-1):0;
            Vec3 a=points.get(i).add(0,.95,0);
            for(int j=i+1;j<points.size();j++){
                var b=points.get(j).add(0,.95,0);
                if(a.distanceToSqr(b)<.24&&j<points.size()-1)continue;
                victims.addAll(QixiaArtHit.capsule(p.serverLevel(),a,b,width,p));
                a=b;
            }
        }
        Vec3 hand=p.getEyePosition().add(0,-.46,0);
        var spike=hand.add(aim(p).scale(2.48));
        victims.addAll(QixiaArtHit.capsule(p.serverLevel(),hand,spike,width,p));
        BladeSignal.shape(p.serverLevel(),BladeSignal.CUT,hand,spike,ink,1.02f,7,p.getId());
        return List.copyOf(victims);
    }
}
