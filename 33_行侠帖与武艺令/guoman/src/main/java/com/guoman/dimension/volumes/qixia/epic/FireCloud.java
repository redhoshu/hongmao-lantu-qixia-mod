package com.guoman.dimension.volumes.qixia.epic;

import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.fx.FireFront;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static java.lang.Math.*;

/** Shared world units for the filmed storm and its live counterpart. Only the server
 * resolves targets. The canopy never starts a 500 x 500 block or entity scan. */
public final class FireCloud {
    public static final int DIAMETER=500;
    public static final float RADIUS=DIAMETER/2f, HEIGHT=96f;
    public static final float INFLOW=56, LIFT_HEIGHT=26, CORE=6, WAVE=36, WAVE_HEIGHT=13;
    public static final int SEAR=145, LAST_WAVE=190;
    private final Vec3 origin;
    private Vec3 contact;
    private final long start;
    private final Set<UUID> swept=new HashSet<>();
    private boolean advertised;
    FireCloud(Mob a,Mob b,long stamp){
        origin=a.position();contact=b.position();start=stamp;
    }
    private static float ease(float v,float a,float b){
        float t=max(0,min(1,(v-a)/(b-a)));return t*t*(3-2*t);
    }
    /** Source frames at 30 Hz, including the extended reaction shots. */
    public static float radius(float frame){return RADIUS*ease(frame,1432,1526);}
    public static float opacity(float frame){return ease(frame,1424,1465)*(1-ease(frame,2305,2472));}
    public static float wind(float frame){
        return (.46f*ease(frame,603,799)+.54f*ease(frame,1420,1555))*(1-ease(frame,2165,2266));
    }
    public static float reach(float frame){
        return (15*ease(frame,595,830)+(INFLOW-15)*ease(frame,1412,1560))*(1-ease(frame,2196,2266));
    }
    public static float wave(float frame){
        if(frame<2285)return 0;
        // Match real time and the longer real-time cut without a second hit.
        return WAVE*(float)sqrt(min(1,(frame-2285)/(FireDuel.frame(LAST_WAVE)-2285)));
    }
    public static float influence(float f,double r,double dy){
        float edge=reach(f);
        if(edge<=0 || r>=edge || dy<=-7 || dy>=LIFT_HEIGHT)return 0;
        return wind(f)*(1-ease((float)r,1,edge))*(1-ease((float)abs(dy),5,dy<0?7:LIFT_HEIGHT));
    }
    /** The same point is used by the wave, the occlusion ray and its visual marker. */
    public static boolean withinWave(double distance,double y,float inner,float outer){
        return abs(y)<WAVE_HEIGHT && distance<=WAVE && distance<=outer && distance>=max(0,inner-1.25f);
    }
    private static boolean foe(Mob a,Mob b,LivingEntity target){
        if(target==a || target==b || !target.isAlive() || target.isSpectator() || target.isInvulnerable()
                || target.isPassenger() || target instanceof Player p && p.isCreative()
                || target instanceof Mob lead && FireDuel.active(lead) || a.isAlliedTo(target))return false;
        return QixiaFactionRules.hostile(a,target) || target instanceof Mob m && m.getTarget()==a ||
                a.getLastHurtByMob()==target && a.tickCount-a.getLastHurtByMobTimestamp()<100;
    }
    private static boolean visible(ServerLevel level,Vec3 at,LivingEntity target){
        Vec3 from=at.add(0,1.3,0),to=target.getEyePosition();
        AABB bounds=new AABB(from,to);
        if(!level.hasChunksAt(BlockPos.containing(bounds.minX,bounds.minY,bounds.minZ),
                BlockPos.containing(bounds.maxX,bounds.maxY,bounds.maxZ)))return false;
        return level.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,target))
                .getType()==HitResult.Type.MISS;
    }
    private void signal(ServerLevel level,Mob a,int age){
        new FireFront(level.dimension().location(),a.getUUID(),start,age,origin,contact).send(level);
        advertised=age>=0;
    }
    void end(ServerLevel level,Mob a){if(advertised)signal(level,a,-1);}
    void update(ServerLevel level,Mob a,Mob b,int age){
        if(age<=FireDuel.IMPACT)contact=b.position();
        if(age==12 || age>=20 && age%10==0 || age==FireDuel.IMPACT)signal(level,a,age);
        if(age>=FireDuel.IMPACT){
            if(age<=LAST_WAVE)blast(level,a,b,age);
        }else if(age>=15 && (age%3==0 || age==SEAR)){
            spiral(level,a,b,age);
        }
    }
    private static AABB box(Vec3 p,float radius,float below,float above){
        return new AABB(p.x-radius,p.y-below,p.z-radius,p.x+radius,p.y+above,p.z+radius);
    }
    private void spiral(ServerLevel level,Mob a,Mob b,int age){
        float f=FireDuel.frame(age),reach=reach(f);
        if(reach<.2f)return;
        for(var target:level.getEntitiesOfClass(LivingEntity.class,box(origin,reach,7,LIFT_HEIGHT))){
            double dx=origin.x-target.getX(),dz=origin.z-target.getZ(),r=hypot(dx,dz),dy=target.getY()-origin.y;
            float pull=influence(f,r,dy);
            if(pull<.009f || !foe(a,b,target) || !visible(level,origin,target))continue;
            boolean player=target instanceof Player;
            if(age==SEAR && r<=CORE && dy>=-2 && dy<=LIFT_HEIGHT){
                target.hurt(a.damageSources().mobAttack(a),player?3f:12f);
            }
            if(!target.isAlive() || age==SEAR)continue;
            double resist=target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            double power=pull*(1-.72*min(1,resist))*(player?.49:1);
            if(target.isBlocking() || target.isShiftKeyDown())power*=.21;
            if(power<.005)continue;
            double nx=dx/max(.45,r),nz=dz/max(.45,r);
            Vec3 v=target.getDeltaMovement();
            // Centre changes from an inward spiral to an orbit. Never delete external velocity.
            double inward=min(.24,(r-1.65)*.083),spin=.164+.11*max(0,1-r/12);
            double tx=(nx*inward-nz*spin)*power,tz=(nz*inward+nx*spin)*power;
            double vLimit=player?.39:.82;
            if(v.horizontalDistance()>vLimit && v.x*tx+v.z*tz>0){tx=0;tz=0;}
            double up=0;
            if(dy<(player?2.5:10) && r<reach*.66 && v.y<(player?.16:.42)){
                up=min((player?.16:.42)-v.y,power*(.17+.31*max(0,1-r/18)));
            }
            target.push(tx,up,tz);
            target.hurtMarked=true;
            if(up>.03)target.fallDistance=0;
        }
    }
    private void blast(ServerLevel level,Mob a,Mob b,int age){
        float outer=wave(FireDuel.frame(age)),inner=wave(FireDuel.frame(age-1));
        if(outer<=0)return;
        for(var target:level.getEntitiesOfClass(LivingEntity.class,box(contact,outer+1,WAVE_HEIGHT,WAVE_HEIGHT))){
            double dx=target.getX()-contact.x,dz=target.getZ()-contact.z,d=hypot(dx,dz);
            double y=target.getY()-contact.y;
            if(!withinWave(d,y,inner,outer) || swept.contains(target.getUUID()) ||
                    !foe(a,b,target) || !visible(level,contact,target))continue;
            swept.add(target.getUUID());
            float energy=(float)max(0,1-hypot(d/WAVE,y/WAVE_HEIGHT));
            if(energy<=0)continue;
            boolean player=target instanceof Player;
            float damage=(player?8f:48f)*energy;
            if(target.hurt(a.damageSources().mobAttack(a),damage) && target.isAlive()){
                target.knockback((player?.68:1.58)*energy,-dx,-dz);
                target.hurtMarked=true;
            }
        }
    }
}
