package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.fx.BladeLight;
import com.guoman.dimension.volumes.qixia.combat.BladeExchange;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;

/** Integrated test world only. Two real tracked entities swing and apply real melee damage. */
final class Stage10Field {
    static volatile boolean request;
    static volatile int first=-1,second=-1;
    static boolean cuts,hit;
    private static int tick,frame;
    private static Mob a,b;
    private static Vec3 origin;
    static void server(MinecraftServer server){
        if(!request||!server.isSingleplayer()||server.getPlayerCount()!=1)return;
        var player=server.getPlayerList().getPlayers().getFirst();
        var level=player.serverLevel();
        if(tick==0){
            origin=player.getEyePosition().add(0,.98,3.6);
            a=Stage08Probe.mob(level,"hero_hongmao");b=Stage08Probe.mob(level,"lou_luo");
            first=a.getId();second=b.getId();
            for(Mob m:new Mob[]{a,b}){
                m.setNoAi(true);
                m.setNoGravity(true);
                m.moveTo(origin.x+(m==a?.88:-.88),origin.y,origin.z,m==a?90:-90,0);
                QixiaNpcLoadout.ensure(m);
                m.setAggressive(true);
                level.addFreshEntity(m);
            }
        }
        ++tick;
        for(Mob m:new Mob[]{a,b}){
            m.setDeltaMovement(Vec3.ZERO);
            m.setYRot(m==a?90:-90);m.setYBodyRot(m.getYRot());m.setYHeadRot(m.getYRot());
        }
        if(tick==13||tick==35){
            BladeExchange.swing(a,b);BladeExchange.swing(b,a);
        }
        if(tick==16||tick==38){
            if(!a.hasLineOfSight(b))throw new AssertionError("obstructed duel fixture");
            if(a.doHurtTarget(b)) System.out.println("QA10-PASS field-damage "+tick);
        }
        if(tick>=55){
            a.discard();b.discard();a=null;b=null;request=false;
        }
    }
    static int sample(){
        var mc=Minecraft.getInstance();
        if(first<0||mc.level==null)return -1;
        cuts|=BladeLight.active(first,BladeSignal.CUT)&&BladeLight.active(second,BladeSignal.CUT);
        hit|=BladeLight.active(first,BladeSignal.BIND);
        if(!cuts||frame>=16)return -1;
        return frame++;
    }
}
