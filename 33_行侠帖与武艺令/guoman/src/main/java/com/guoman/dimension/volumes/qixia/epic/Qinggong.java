package com.guoman.dimension.volumes.qixia.epic;

import com.guoman.dimension.volumes.qixia.combat.Footwork;
import com.guoman.dimension.volumes.qixia.fx.RiseSignal;
import net.neoforged.neoforge.network.PacketDistributor;
import com.guoman.dimension.volumes.qixia.combat.BladePath;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import static java.lang.Math.*;

/** Body motion is part of the Epic Fight animation. Commit to a direction on take-off;
 * the target can sidestep, parry or interrupt. No teleport, second hitbox or gravity toggle. */
public final class Qinggong {
    private Qinggong(){}
    public record Step(float height,float side,float peak,float hang,float atHit,float knee) {}
    private static Step step(double h,double side,double peak,double hold,double hit,double knee){
        return new Step((float)h,(float)side,(float)peak,(float)hold,(float)hit,(float)knee);
    }
    public static Step profile(String motion){
        return switch(motion){
            case "sun_pierce"     -> step(2.86, .19,.64,.74,.18,1);
            case "ice_stream"     -> step(1.87,-.43,.45,.58,.14,-1);
            case "purple_dive"    -> step(2.34,.71,.42,.60,.10,-1);
            case "fire_wheel"     -> step(2.22, .34,.46,.62,.24, 1);
            case "red_thread"     -> step( .69,-.33,.49,.54,.12,-1);
            case "cold_fall"      -> step(2.52,-.31,.45,.64,.27,-1);
            case "moon_cross"     -> step( 1.78, .46,.44,.56,.20, 1);
            case "purple_spiral"  -> step(1.95, .62,.52,.68,.24,-1);
            case "cloud_hook"     -> step(1.21, .38,.54,.62,.12,-1);
            case "cloud_hammer"   -> step(2.11, .06,.48,.62,.05, 1);
            case "storm_break"    -> step(2.13,-.08,.54,.70,.08, 1);
            case "pillar"         -> step(1.60, .06,.46,.60,.04,-1);
            case "swallow_dive"   -> step(2.02,-.69,.46,.56,.18, 1);
            case "blue_lightning" -> step(2.68, .72,.42,.61,.25, 1);
            case "rain_drop"      -> step(1.78,-.26,.43,.65,.16,-1);
            case "rain_canopy"    -> step(2.14, .41,.40,.60,.18,-1);
            case "bamboo_bend"    -> step(1.85,-.42,.46,.61,.13, 1);
            case "wind_eye"       -> step(2.01,-.56,.42,.66,.24,-1);
            case "falling_sun"    -> step(1.55, .16,.48,.57,.20, 1);
            case "burning_sky"    -> step(2.88,-.28,.40,.65,.26, 1);
            case "snake_turn"     -> step(1.08, .54,.50,.61,.12, 1);
            case "cold_silk"      -> step(1.84,-.53,.43,.61,.20,-1);
            case "ribbon"         -> step( .74, .37,.48,.54,.11,-1);
            case "eclipse"        -> step(1.42, .09,.53,.73,.20,-1);
            case "black_sun"      -> step(2.32,-.18,.41,.71,.25, 1);
            case "cape_cut"       -> step(1.86, .51,.46,.54,.12,-1);
            case "demon_palm"     -> step(2.38,-.42,.38,.64,.19, 1);
            case "both_axes"      -> step(1.68, .03,.52,.73,.04,-1);
            case "orbit"          -> step(1.96, .49,.52,.71,.22,-1);
            case "vanish"         -> step( .62,-.41,.4,.56,.09,-1);
            default -> null;
        };
    }
    private static double smooth(double t,double a,double b){
        double a0=clamp((t-a)/(b-a),0,1);return a0*a0*(3-2*a0);
    }
    public static double headroom(LivingEntity a,double desired){
        if(a.isInWaterOrBubble() || a.isInLava() || a.isPassenger() || a.isVehicle() ||
                a.isFallFlying() || a.isSleeping() || a.isNoGravity() || a.onClimbable())return 0;
        var box=a.getBoundingBox().deflate(.012);
        var level=a.level();
        double room=min(desired,level.getMaxBuildHeight()-box.maxY-.12);
        // Partial blocks, beams, trapdoors and stairs also shorten a jump.
        for(;room>.10;room-=.125)
            if(level.noCollision(a,box.expandTowards(0,room+.09,0)))return room;
        return 0;
    }
    // Recorded choreography retains its authored root and timing. For free attacks, give
    // the shorter cuts a sidestep and the committed strikes a running start.
    public static boolean free(SwordSchools.Strike s){
        return !s.school().equals("bai_mao") && profile(s.motion())!=null && ArtScore.match(s)==null;
    }
    static double startRange(SwordSchools.Strike s){
        return free(s)?min(s.engage()+3.95,1.4+s.load()*.28):s.engage();
    }
    static boolean runway(Mob a,LivingEntity target,SwordSchools.Strike s){
        if(!free(s)||a.distanceToSqr(target)<=s.engage()*s.engage())return true;
        if(!a.onGround()||headroom(a,.6)<.5)return false;
        var towards=target.position().subtract(a.position()).multiply(1,0,1);
        var step=towards.normalize();
        for(double i=.55;i<towards.length()-.8;i+=.6){
            var pos=a.position().add(step.scale(i));
            if(!Footwork.foothold(a,pos))return false;
        }
        return true;
    }
    record Flight(String id,Vec3 origin,Vec3 forward,Step style,double peak,double closing,ArtScore.Track art,
                  double bank,int enemy,Vec3 lock){}
    private static Flight plan(Mob a,SwordSchools.Strike s){
        Step style=profile(s.motion());
        if(style==null || !a.onGround() || FireDuel.active(a))return null;
        double peak=headroom(a,style.height);
        if(peak<.2)return null;
        var target=a.getTarget();
        var delta=target!=null?target.position().subtract(a.position()).multiply(1,0,1):Vec3.ZERO;
        double range=delta.length();
        var forward=range>.15?delta.scale(1/range):a.getForward().multiply(1,0,1).normalize();
        double closing=clamp(range-1.55,0,.44);
        var art=ArtScore.match(s);
        if(art!=null && target instanceof Mob && range<1.05 && range>=.52){
            // Make room on the ascent. Only retreat onto a clear, supported column.
            double retreat=min(.48,1.28-range);
            var back=forward.scale(-retreat);
            var end=net.minecraft.core.BlockPos.containing(a.position().add(back)).below();
            var level=a.level();
            if(level.getBlockState(end).isFaceSturdy(level,end,net.minecraft.core.Direction.UP)
                    && level.noCollision(a,a.getBoundingBox().deflate(.01).expandTowards(back).expandTowards(0,peak,0)))
                closing=-retreat;
        }
        var origin=a.position();
        if(free(s)&&target!=null && range>.05 && range<=startRange(s)+1.2 && a.hasLineOfSight(target)){
            double gap=switch(s.kind()){
                case "chain" -> 1.8;
                case "pole" -> 1.73;
                case "palm","claw" -> s.school().contains("xinhu")?1.33:1.04;
                case "heavy","axe","axe_left" -> 1.43;
                default -> 1.26;
            };
            double step=clamp(range-gap,-.58,min(4.5,s.load()*.30));
            double lift=min(peak,s.load()*.187);
            double bank=clamp(style.side*2.28+copySign(.28,style.side),-1.72,1.72);
            // Test the rehearsal against terrain. A blocked flank mirrors, then
            // narrows to a straight step. Never prescribe a fall onto a hazard.
            for(double width:new double[]{bank,-bank,0}){
                var f=new Flight(s.id(),origin,forward,style,lift,step,null,width,target.getId(),target.position());
                var prev=origin;
                boolean clear=true;
                for(int i=1;i<=s.load();i++){
                    var next=destination(f,i/(double)s.load());
                    var shift=prev.subtract(origin);
                    var box=a.getBoundingBox().deflate(.018).move(shift).expandTowards(next.subtract(prev));
                    if(!a.level().getWorldBorder().isWithinBounds(box)||!a.level().noCollision(a,box)){
                        clear=false;break;
                    }
                    prev=next;
                }
                if(clear && Footwork.foothold(a,prev))return f;
            }
            return null;
        }
        return new Flight(s.id(),origin,forward,style,peak,closing,art,0,-1,origin);
    }
    private static Vec3 destination(Flight f,double t){
        Step style=f.style;
        double jump=smooth(t,.045,style.peak)*(1-smooth(t,style.hang,.985));
        double bank=f.bank*sin(PI*smooth(t,.025,.99));
        double toward=f.closing*smooth(t,.115,.958)-.32*sin(PI*smooth(t,0,.64));
        return f.origin.add(f.forward.scale(toward)).add(f.forward.z*bank,jump*f.peak,-f.forward.x*bank);
    }
    private static Vec3 approach(Flight f,Mob a,double t,EpicNpcPatches.Patch<?> patch){
        var pos=destination(f,t);
        var foe=a.getTarget();
        // Read the opponent during takeoff only. The last third is a commitment,
        // so a well timed dodge can make the strike miss.
        if(foe!=null && foe.getId()==f.enemy && foe.isAlive() && a.hasLineOfSight(foe) && t<.69){
            var motion=BladePath.capped(foe.position().subtract(f.lock).multiply(1,0,1),1.05);
            if(Footwork.foothold(a,destination(f,1).add(motion)))patch.lead=motion;
        }
        pos=pos.add(patch.lead.scale(smooth(t,.25,.93)));
        var aim=f.lock.add(patch.lead).subtract(pos);
        if(t<=1)patch.rotateTo((float)toDegrees(atan2(-aim.x,aim.z)),28,false);
        var step=pos.subtract(a.position());
        a.setDeltaMovement(Vec3.ZERO);
        a.fallDistance=0;
        Vec3 speed=new Vec3(clamp(step.x,-.75,.75),clamp(step.y,-1.05,.93),clamp(step.z,-.75,.75));
        if(Footwork.safe(a,speed))return speed;
        var up=speed.multiply(0,1,0);
        return Footwork.safe(a,up)?up:Vec3.ZERO;
    }

    static Vec3 sample(Flight flight,Mob a,float tick,int load){
        double t=tick/load;
        var step=flight.style;
        double height=flight.peak*smooth(t,.10,step.peak)*(1-smooth(t,step.hang,1))+
                min(flight.peak*.26,step.atHit)*smooth(t,step.hang,1)*(1-smooth(tick,load,load+3));
        if(flight.art!=null){
            height=flight.peak*flight.art.liveHeight(tick)
                +min(flight.peak*.20,step.atHit)*smooth(tick,load-5,load)*(1-smooth(tick,load,load+3));
        }
        double side=step.side*smooth(t,.13,step.peak)*(1-smooth(t,step.hang-.05,1));
        var forward=flight.forward;
        double travel=flight.closing<0?smooth(t,0,min(.45,step.peak)):smooth(t,step.peak,.96);
        Vec3 offset=forward.scale(flight.closing*travel)
                .add(forward.z*side,height,-forward.x*side);
        var dv=flight.origin.add(offset).subtract(a.position());
        Vec3 velocity=a.getDeltaMovement();
        a.setDeltaMovement(velocity.x,0,velocity.z);
        a.fallDistance=0;
        return new Vec3(clamp(dv.x,-.22,.22),clamp(dv.y,-.96,.74),clamp(dv.z,-.22,.22));
    }
    /** The animation object is a shared asset. Flight data lives on the affected mob's EF patch. */
    static final class Attack extends AttackAnimation {
        private final SwordSchools.Strike s;
        @Override protected net.minecraft.sounds.SoundEvent getSwingSound(LivingEntityPatch<?> actor, Phase phase){
            // The native contact window owns the sound. No render-loop or attack-start replay.
            if("bai_mao".equals(s.school()) && switch(s.motion()){
                case "old_sun","gate","falling_sun","burning_sky" -> true;
                default -> false;
            }){
                var sound=com.guoman.dimension.volumes.qixia.QixiaSounds.effect("huowu.swing_"+s.motion());
                if(sound!=null)return sound;
            }
            return super.getSwingSound(actor,phase);
        }
        Attack(SwordSchools.Strike s,Collider collider,Joint joint,AnimationAccessor<AttackAnimation> accessor){
            super(.09f,max(.1f,(s.load()-3)/20f),s.load()/20f,(s.load()+s.active())/20f,(s.ticks()-2)/20f,
                    collider,joint,accessor,Armatures.BIPED);
            this.s=s;
        }
        @Override public void begin(LivingEntityPatch<?> actor){
            super.begin(actor);
            if(!actor.isLogicalClient() && actor instanceof EpicNpcPatches.Patch<?> patch){
                var a=patch.getOriginal();
                patch.flight=plan(a,s);
                patch.lead=Vec3.ZERO;
                var f=patch.flight;
                if(f!=null && f.enemy>=0){
                    PacketDistributor.sendToPlayersTrackingEntity(a,new RiseSignal(a.level().dimension().location(),
                            a.level().getGameTime(),a.getId(),s.id(),f.origin,f.forward,(float)f.peak,s.load(),
                            java.util.List.of(new RiseSignal.Mark(f.enemy,f.lock))));
                }
                SolarCast.begin(patch.getOriginal(),s.motion(),s.load()+2);
            }
        }
        @Override protected Vec3 getCoordVector(LivingEntityPatch<?> actor,AssetAccessor<? extends DynamicAnimation> clip){
            Vec3 standard=super.getCoordVector(actor,clip);
            if(actor.isLogicalClient() || !(actor instanceof EpicNpcPatches.Patch<?> patch)
                    || clip.get().isLinkAnimation())return standard;
            Mob a=patch.getOriginal();
            float tick=actor.getAnimator().getPlayerFor(getAccessor()).getElapsedTime()*20f;
            if(tick>=s.load()-.01 && SolarCast.supports(s.motion()))SolarCast.release(a,s.motion());
            var flight=patch.flight;
            if(flight==null || !flight.id.equals(s.id()))return standard;
            if(tick>s.load()+3.4 || a.isPassenger() || a.hurtTime>0 || a.isInWaterOrBubble() ||
                    a.isInLava() || !a.isAlive() || FireDuel.active(a) ||
                    a.position().subtract(flight.origin).horizontalDistanceSqr()>(flight.enemy>=0?49:2.56) ||
                    abs(a.getY()-flight.origin.y)>flight.peak+1){
                patch.flight=null;return standard;
            }
            if(flight.enemy>=0){
                if(tick>s.load()+.5)return Vec3.ZERO;
                return approach(flight,a,tick/s.load(),patch);
            }
            return sample(flight,a,tick,s.load());
        }
        @Override public void end(LivingEntityPatch<?> actor,AssetAccessor<? extends DynamicAnimation> next,boolean complete){
            if(actor instanceof EpicNpcPatches.Patch<?> patch && patch.flight!=null && patch.flight.id.equals(s.id()))
                patch.flight=null;
            if(!actor.isLogicalClient() && SolarCast.supports(s.motion())){
                if(complete)SolarCast.release(actor.getOriginal(),s.motion());
                else SolarCast.cancel(actor.getOriginal());
            }
            super.end(actor,next,complete);
        }
    }
    // Paired fire duel. The field stays on the ground while both physical hurtboxes ascend.
    static void duet(Mob a,double base,double cap,int age,boolean white){
        double v=white?
                1.06*(smooth(age,4,14)-smooth(age,30,39))+
                2.16*(smooth(age,39,49)-smooth(age,86,99))+
                .60*(smooth(age,55,61)-smooth(age,64,72))+
                2.68*(smooth(age,119,135)-smooth(age,143,154))+
                3.93*(smooth(age,150,161)-smooth(age,164,169)):
                1.69*(smooth(age,125,133)-smooth(age,134,140))+
                1.01*(smooth(age,145,149)-smooth(age,151,156));
        if(age>169 || cap<.1 || v<=0 && a.onGround())return;
        double dy=clamp(base+min(cap,v)-a.getY(),-1.22,.68);
        if(abs(a.getY()-base)>cap+1.2)return;
        a.setDeltaMovement(0,0,0);
        a.fallDistance=0;
        a.move(MoverType.SELF,new Vec3(0,dy,0));
    }
}
