package com.guoman.dimension.volumes.qixia.epic;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.fx.FireFront;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Compact timeline for the sky over a single fire technique. The hit still belongs
 * to the initiating Epic Fight strike / learned art. No second damage source.
 */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class SolarCast {
    private SolarCast(){}
    private record Cast(ResourceKey<Level> world,long start,Vec3 base,int lead,String art){}
    private static final Map<LivingEntity,Cast> CURRENT=new WeakHashMap<>();

    public static boolean supports(String art){
        return switch(art){
            case "fire_wheel","burning_sky","changhong.hongmao_core","changhong.hongmao_ult",
                 "huowu.shier","huowu.shisan" -> true;
            default -> false;
        };
    }
    public static void begin(LivingEntity actor,String art,int lead){
        if(!(actor.level() instanceof ServerLevel level) || !supports(art) || lead<6 || lead>160
                || actor instanceof Mob m && FireDuel.active(m))return;
        cancel(actor);
        Cast c=new Cast(level.dimension(),level.getGameTime()+1,actor.position(),lead,art);
        CURRENT.put(actor,c);
        send(actor,c,0);
    }
    private static void send(LivingEntity actor,Cast c,int age){
        ServerLevel level=((ServerLevel)actor.level()).getServer().getLevel(c.world);
        if(level==null)return;
        Vec3 point=c.base;
        if(age>=0){
            Vec3 at=actor.position();
            // Place the small contact flourish in front of the actual weapon.
            double forward=actor instanceof Mob?1.52:c.art.endsWith("hongmao_core")?2.4:0;
            point=new Vec3(at.x,c.base.y,at.z).add(actor.getLookAngle().multiply(1,0,1).normalize().scale(forward));
        }
        new FireFront(c.world.location(),actor.getUUID(),c.start,age,c.base,point,c.lead).send(level);
    }
    public static void cancel(LivingEntity actor){
        if(!(actor.level() instanceof ServerLevel))return;
        Cast c=CURRENT.remove(actor);
        if(c!=null)send(actor,c,-1);
    }
    public static void release(LivingEntity actor,String art){
        if(!(actor.level() instanceof ServerLevel))return;
        var c=CURRENT.get(actor);
        if(c==null || !c.art.equals(art))return;
        CURRENT.remove(actor);
        send(actor,c,c.lead);
    }
    @SubscribeEvent public static void tick(EntityTickEvent.Post event){
        if(!(event.getEntity() instanceof LivingEntity a) || !(a.level() instanceof ServerLevel level)
                || CURRENT.isEmpty())return;
        Cast c=CURRENT.get(a);
        if(c==null)return;
        long age=level.getGameTime()+1-c.start;
        if(age<0 || age>c.lead+4 || level.dimension()!=c.world || !a.isAlive() ||
                a instanceof Mob mob && FireDuel.active(mob)){
            cancel(a);return;
        }
        if(age>0 && age<c.lead && age%8==0)send(a,c,(int)age);
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event){
        if(event.getLevel() instanceof ServerLevel && event.getEntity() instanceof LivingEntity a)cancel(a);
    }
    @SubscribeEvent public static void stop(net.neoforged.neoforge.event.server.ServerStoppedEvent event){
        CURRENT.clear();
    }
}