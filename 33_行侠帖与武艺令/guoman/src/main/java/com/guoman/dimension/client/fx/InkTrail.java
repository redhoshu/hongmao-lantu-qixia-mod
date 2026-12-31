package com.guoman.dimension.client.fx;
import com.guoman.dimension.client.rig.UnionField;

import com.guoman.dimension.client.RiverMusic;
import com.guoman.dimension.volumes.qixia.fx.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.sounds.*;

/** Animation timing and audio remain driven by the same gameplay packets. */
public final class InkTrail {
    private InkTrail(){}
    private static long soundAt=-10;
    public static void cancel(int id){
        BladeLight.cancel(id);FormMotion.cancel(id);
        PlayerPaint.cancel(id);Pyre.cancel(id);
        UnionField.cancel(id);
        QixiaUnionCamera.stop(id);
    }
    public static void receive(StrokePayload p){
        var level=Minecraft.getInstance().level;
        if(level==null)return;
        if(UnionField.receive(p))return;
        var actor=level.getEntity(p.caster());
        if(p.ticks()<0){cancel(p.caster());return;}
        if(!(actor instanceof LivingEntity living)||!Float.isFinite(p.power()))return;
        BladeLight.cancel(p.caster());
        var look=actor.getLookAngle();
        var start=actor.position().add(0,actor.getBbHeight()*.57,0);
        InkPath path=InkPath.of(p.art());
        float power=Math.clamp(Math.abs(p.power()),0f,1.5f);
        float size=.85f+.28f*power;
        int seed=p.art().hashCode();
        boolean drawn=living instanceof net.minecraft.world.entity.player.Player player && PlayerPaint.receive(player,p);
        if(Pyre.ID.equals(p.art()) && living instanceof net.minecraft.world.entity.player.Player player){
            Pyre.wind(player,p.ticks());return;
        }
        if(p.ticks()>0){
            if(UnionField.seats(p.caster())>0&&p.art().equals("combo.qijianhebi")){
                FormMotion.start(living,path,p.ticks(),true,true);
                return;
            }
            int ticks=Math.min(160,p.ticks());
            boolean ultimate = ticks >= 20 || p.art().contains("_core") || p.art().contains("_ult")
                    || p.art().contains("DOMAIN") || p.art().contains("combo.");
            if(!drawn)BladeLight.accept(new BladeSignal(BladeSignal.FOCUS,p.caster(),ultimate?-5:actor instanceof net.minecraft.world.entity.Mob?-4:-1,path.tint,path.light,
                start,start.add(look.scale(1.3)),size,ticks,seed));
            FormMotion.start(living,path,ticks,true,ultimate);
            return;
        }
        if(UnionField.seats(p.caster())>0&&p.art().equals("combo.qijianhebi")){
            FormMotion.start(living,path,12,false,true);
            return;
        }
        Vec3 end=p.end();
        if(!Double.isFinite(end.lengthSqr()))return;
        if(start.distanceToSqr(end)<.38)end=start.add(look.scale(1.5));
        if(start.distanceToSqr(end)>48*48)end=start.add(end.subtract(start).normalize().scale(48));
        int ticks=power>=.9f?18:14;
        if(!drawn)BladeLight.accept(new BladeSignal(BladeSignal.CAST,p.caster(),Float.compare(p.power(),0f)<0?-2:-1,
            path.tint,path.light,start,end,size,ticks,seed));
        // 七剑合璧的中心柱释放要保留短暂收势，避免服务端发送的释放包
        // 在客户端只留下 1 tick 的姿态，导致剑光先消失而角色已经回到待机。
        int releaseTicks = p.art().equals("combo.qijianhebi") ? 12 : ticks;
        FormMotion.start(living,path,releaseTicks,false,FormMotion.chargeProgress(living,0)>=0);
        if(Float.compare(p.power(),0f)>=0)RiverMusic.contact(p.end());
        long now=level.getGameTime();
        if(now<soundAt||now-soundAt>=4){
            soundAt=now;
            SoundEvent sound=switch(path){
                case RAIN,ICE,CHORUS -> SoundEvents.AMETHYST_BLOCK_CHIME;
                case FLASH,THUNDER,SHADOW -> SoundEvents.BREEZE_WIND_CHARGE_BURST.value();
                default -> SoundEvents.PLAYER_ATTACK_SWEEP;
            };
            level.playLocalSound(start.x,start.y,start.z,sound,SoundSource.PLAYERS,
                .32f, .84f+path.ordinal()*.06f,false);
        }
    }
    public static void burst(ClientLevel world,String art,Vec3 start,Vec3 end){
        if(world!=Minecraft.getInstance().level)return;
        var path=InkPath.of(art);
        BladeLight.accept(new BladeSignal(BladeSignal.CAST,-1,-1,path.tint,path.light,
            start,end,1.05f,16,art.hashCode()));
    }
}
