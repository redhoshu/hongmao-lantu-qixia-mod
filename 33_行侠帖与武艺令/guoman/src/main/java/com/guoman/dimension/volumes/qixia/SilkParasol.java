package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** A thrown canopy owns exactly one stack until it lands. */
public final class SilkParasol extends Item {
    public SilkParasol(){super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON).durability(192));}
    public static void cue(ServerLevel w,Vec3 a,String name,float loud,float pitch){
        var s=BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("guoman","silk."+name));
        if(s!=null)w.playSound(null,a.x,a.y,a.z,s,SoundSource.PLAYERS,loud,pitch);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> out,TooltipFlag flag){
        out.add(Component.literal("§d右键掷伞 · 落地后可拾回"));
        out.add(Component.literal("§b潜行右键撑伞 · 格挡正面攻击、弹回飞伞"));
        out.add(Component.literal("§a空中开伞 · 缓降御风，松手收伞"));
        out.add(Component.literal("§7"+QixiaItemLedger.recipe("qixia_silk_parasol")));
    }
    public static boolean drifting(Player p){
        return p.isUsingItem() && p.getUseItem().is(QixiaItems.PARASOL.get())
            && !p.onGround() && !p.isPassenger() && !p.getAbilities().flying && !p.isFallFlying()
            && !p.isSpectator() && !p.isInWaterOrBubble() && !p.isInLava() && !p.onClimbable()
            && p.getDeltaMovement().y<0;
    }
    @Override public void onUseTick(Level level,LivingEntity user,ItemStack stack,int left){
        if(!(user instanceof Player p)||!drifting(p))return;
        var v=p.getDeltaMovement();
        if(v.y<-.105){
            p.setDeltaMovement(v.x,-.105,v.z);
        }
        p.fallDistance=0;
        if(p instanceof ServerPlayer sp && left%8==0){
            var start=p.getEyePosition().add(0,.6,0);
            var side=p.getViewVector(1).cross(new Vec3(0,1,0)).normalize().scale(left%16==0?.58:-.58);
            com.guoman.dimension.volumes.qixia.fx.BladeSignal.shape(sp.serverLevel(),
                    com.guoman.dimension.volumes.qixia.fx.BladeSignal.ARC,
                    start.add(side),start.add(side.scale(1.2)).add(0,-.66,0),0xff9bba,.5f,8,left);
        }
    }
    @Override public int getUseDuration(ItemStack stack,LivingEntity user){return 90;}
    @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.BLOCK;}
    @Override public InteractionResultHolder<ItemStack> use(Level l,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(player.isSpectator()||player.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(stack);
        if(player.isShiftKeyDown()){
            player.startUsingItem(hand);
            if(l instanceof ServerLevel w)cue(w,player.position(),"spiral",.65f,1.4f);
            return InteractionResultHolder.consume(stack);
        }
        if(player instanceof ServerPlayer p){
            if(!com.guoman.dimension.volumes.qixia.combat.EpicArts.free(p))return InteractionResultHolder.fail(stack);
            var shot=ParasolFlight.launch(p,stack,p.getEyePosition().add(0,-.14,0),p.getLookAngle().scale(1.25),!p.isCreative(),false);
            if(shot==null)return InteractionResultHolder.fail(stack);
            if(!p.isCreative())stack.shrink(1);
            p.getCooldowns().addCooldown(this,11);
            p.swing(hand,true);
        }
        return InteractionResultHolder.sidedSuccess(stack,l.isClientSide);
    }
    @Override public void releaseUsing(ItemStack stack,Level w,LivingEntity e,int left){
        if(e instanceof ServerPlayer p)p.getCooldowns().addCooldown(this,6);
    }
    public static boolean blocking(Player p,Vec3 origin){
        return p.isUsingItem()&&p.getUseItem().is(QixiaItems.PARASOL.get())&&
            p.getViewVector(1).dot(origin.subtract(p.getEyePosition()).normalize())>.15;
    }
    public static void wear(ServerPlayer p){
        if(!p.isCreative())p.getUseItem().hurtAndBreak(1,p,LivingEntity.getSlotForHand(p.getUsedItemHand()));
    }
}
