package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.EpicArts;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtHit;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid="guoman")
public final class ReverseSword {
    public static final String LEARNED="qixia:reverse_sword";
    static final String REST="qixia:reverse_rest";
    private record Stroke(int contact,ItemStack blade,Vec3 start,Vec3 aim){}
    private static final WeakHashMap<ServerPlayer,Stroke> CASTS=new WeakHashMap<>();
    private ReverseSword(){}
    public static boolean equipped(Player p){
        var s=p.getOffhandItem();
        return p.getMainHandItem().isEmpty() && !s.isEmpty()
            && BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("guoman")
            && QixiaWeaponGrades.swordIdentity(s)==QixiaIdentity.SHALI;
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void use(PlayerInteractEvent.RightClickItem event){
        var p=event.getEntity();
        if(event.getHand()!=InteractionHand.OFF_HAND||!p.level().dimension().equals(QixiaDimension.DIMENSION)||!equipped(p))return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        if(p instanceof ServerPlayer server)start(server);
    }
    private static boolean free(ServerPlayer p){
        return !p.isRemoved()&&p.isAlive()&&!p.isSpectator()&&!p.isUsingItem()&&!p.isPassenger()
            &&p.level().dimension().equals(QixiaDimension.DIMENSION)&&equipped(p)&&!QixiaBarrier.blocked(p)&&EpicArts.free(p);
    }
    static boolean start(ServerPlayer p){
        if(!free(p))return false;
        var tag=p.getPersistentData();var w=p.serverLevel();var s=p.getOffhandItem();
        if(!tag.getBoolean(LEARNED)){
            p.displayClientMessage(Component.literal("持紫云剑潜行右键莎丽，赴断臂山悟剑"),true);
            return false;
        }
        if(CASTS.containsKey(p)||tag.getLong(REST)>w.getGameTime()||p.getCooldowns().isOnCooldown(s.getItem()))return false;
        if(!QixiaQi.consume(p,12)){
            p.displayClientMessage(Component.literal("紫云反手剑 · 真气不足，需 12 点"),true);
            return false;
        }
        tag.putLong(REST,w.getGameTime()+48);
        p.getCooldowns().addCooldown(s.getItem(),48);
        Vec3 from=p.getBoundingBox().getCenter(),look=p.getLookAngle();
        CASTS.put(p,new Stroke(p.tickCount+5,s,p.position(),look));
        new BladeSignal(BladeSignal.REVERSE,p.getId(),-1,0xb45bff,0xffd6ff,from,from.add(look),1,15,0).send(w);
        w.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.58f,1.65f);
        return true;
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e){
        if(e.getEntity() instanceof ServerPlayer p)advance(p);
    }
    static void advance(ServerPlayer p){
        var move=CASTS.get(p);
        if(move==null)return;
        if(!free(p)||!p.getPersistentData().getBoolean(LEARNED)||move.blade!=p.getOffhandItem()
                ||p.distanceToSqr(move.start)>4||p.tickCount>move.contact+1){
            CASTS.remove(p);return;
        }
        if(p.tickCount<move.contact)return;
        CASTS.remove(p);
        var w=p.serverLevel();var from=p.getBoundingBox().getCenter();
        var grade=QixiaWeaponGrades.gradeOf(move.blade);
        float damage=4+.87f*(float)(grade==null?QixiaWeaponGrades.Grade.TRUE:grade).damage();
        var targets=w.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(3.6),m->{
            Vec3 offset=m.getBoundingBox().getCenter().subtract(from);
            return offset.lengthSqr()<=3.6*3.6 && offset.normalize().dot(move.aim)>=Math.cos(Math.toRadians(65))
                    && QinItem.enemy(p,m);
        });
        targets.sort(Comparator.comparingDouble(m->m.distanceToSqr(p)));
        int hits=0;
        for(var victim:targets){
            if(hits>=4)break;
            if(!QixiaArtHit.permitted(p,victim)||!victim.hurt(p.damageSources().playerAttack(p),damage))continue;
            victim.knockback(.36,p.getX()-victim.getX(),p.getZ()-victim.getZ());
            BladeSignal.emit(p,victim,BladeSignal.HIT);
            hits++;
        }
        if(hits>0)move.blade.hurtAndBreak(1,p,EquipmentSlot.OFFHAND);
        int dir=p.getMainArm()==HumanoidArm.RIGHT?0:8;
        new BladeSignal(BladeSignal.ARC,p.getId(),-1,0xaf43ff,0xffcfff,from,from.add(move.aim.scale(2.2)),1.41f,10,dir).send(w);
        w.playSound(null,p.blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,.84f,1.25f);
    }
}
