package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.combat.EpicArts;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Ordinary seeking is handled by QixiaRelics. A meditation is local to one uninterrupted use. */
public final class JadeItem extends Item {
    public static final int DURATION=60;
    private record Seat(Vec3 position,net.minecraft.resources.ResourceKey<Level> world,int started){}
    private final WeakHashMap<ServerPlayer,Seat> seats=new WeakHashMap<>();
    public JadeItem(){super(new Properties().stacksTo(1).rarity(Rarity.RARE));}
    @Override public int getUseDuration(ItemStack stack,LivingEntity actor){return DURATION;}
    @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.NONE;}
    private boolean ready(ServerPlayer p){
        return p.isAlive() && !p.isSpectator() && p.onGround() && !p.isPassenger() && p.isShiftKeyDown()
             && !p.isInWaterOrBubble() && !p.isInLava() && p.hurtTime==0 && !p.getCooldowns().isOnCooldown(this)
             && !QixiaBarrier.blocked(p) && EpicArts.free(p);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var item=player.getItemInHand(hand);
        if(!player.isShiftKeyDown())return InteractionResultHolder.pass(item);
        if(player.isUsingItem()||!item.is(this))return InteractionResultHolder.fail(item);
        if(player instanceof ServerPlayer p){
            if(!ready(p)){
                p.displayClientMessage(Component.literal("请落地静身，再潜行调息"),true);
                return InteractionResultHolder.fail(item);
            }
            seats.put(p,new Seat(p.position(),level.dimension(),p.tickCount));
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(item);
    }
    private boolean uninterrupted(ServerPlayer p,Seat seat){
        return seat!=null && p.level().dimension().equals(seat.world()) && p.position().distanceToSqr(seat.position())<=.0025
            && p.getUseItem().is(this) && p.getItemInHand(p.getUsedItemHand()).is(this) && ready(p);
    }
    private void stop(ServerPlayer p){
        if(seats.remove(p)!=null){
            p.getCooldowns().addCooldown(this,20);
            p.displayClientMessage(Component.literal("玉光散去 · 调息中断"),true);
        }
    }
    @Override public void onUseTick(Level level,LivingEntity actor,ItemStack item,int left){
        if(!(actor instanceof ServerPlayer p))return;
        if(!uninterrupted(p,seats.get(p))){
            stop(p);p.stopUsingItem();return;
        }
        int t=DURATION-left;
        if(t%20==0){
            level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.6f,.73f+t*.013f);
            p.displayClientMessage(Component.literal("§d灵溪调息   §f"+(3-t/20)+"   §7保持潜行与静止"),true);
        }
    }
    @Override public void onStopUsing(ItemStack stack,LivingEntity actor,int left){
        if(actor instanceof ServerPlayer p)stop(p);
    }
    @Override public void releaseUsing(ItemStack stack,Level level,LivingEntity actor,int left){
        if(actor instanceof ServerPlayer p)stop(p);
    }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity actor){
        if(!(actor instanceof ServerPlayer p))return stack;
        var seat=seats.get(p);
        if(!uninterrupted(p,seat)||p.tickCount-seat.started()<DURATION-1){stop(p);return stack;}
        seats.remove(p);
        int before=QixiaQi.get(p);
        QixiaQi.set(p,before+Math.min(30,QixiaQi.max(p)-before));
        boolean clear=p.removeEffect(MobEffects.WEAKNESS)|p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        p.getCooldowns().addCooldown(this,400);
        p.displayClientMessage(Component.literal("§b灵溪归元 · 真气 +"+(QixiaQi.get(p)-before)+(clear?"  §f经脉舒展":"")),true);
        level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,1,1.67f);
        BladeSignal.shape(p.serverLevel(), BladeSignal.RISE, p.position(), p.getEyePosition(), 0xefbeff, .7f, 14, p.getId());
        return stack;
    }
}
