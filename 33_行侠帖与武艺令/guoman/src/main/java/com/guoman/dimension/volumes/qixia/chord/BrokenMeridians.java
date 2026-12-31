package com.guoman.dimension.volumes.qixia.chord;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;

/** Seal attacks at initiation and damage at delivery (including arrows already in flight).
 * Ordinary recovery, movement, inventory and eating remain available during the wound. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class BrokenMeridians {
    private BrokenMeridians(){}
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void melee(AttackEntityEvent e){
        if(e.getEntity() instanceof ServerPlayer p && Gathering.bound(p))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void damage(LivingIncomingDamageEvent e){
        if(e.getSource().is(DamageTypes.GENERIC_KILL))return;
        if(e.getEntity() instanceof ServerPlayer p && Gathering.charging(p)
           || e.getSource().getEntity() instanceof ServerPlayer owner && Gathering.bound(owner)
           || e.getSource().getEntity() instanceof net.minecraft.world.entity.Mob m && Gathering.bracing(m))
            e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void repel(LivingKnockBackEvent e){
        if(e.getEntity() instanceof ServerPlayer p && Gathering.charging(p))e.setCanceled(true);
    }
    public static boolean weapon(ItemStack stack){
        if(stack.isEmpty())return false;
        if(stack.getItem() instanceof ProjectileWeaponItem || stack.getItem() instanceof TridentItem
                || stack.getItem() instanceof ShieldItem || stack.is(Items.WIND_CHARGE)
                || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION))return true;
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(!GuomanMod.MOD_ID.equals(id.getNamespace()))return false;
        return NpcStance.wearable(stack) || stack.is(QixiaItems.QIN.get()) || stack.is(QixiaItems.JADE.get())
                || stack.is(QixiaItems.FAN.get()) || stack.is(QixiaFoeGear.NIU_AXE.get())
                || stack.is(QixiaItems.PARASOL.get()) || stack.is(QixiaItems.WHEEL.get())
                || QixiaWeaponGrades.swordIdentity(stack)!=null;
    }
    private static boolean denied(ServerPlayer p,ItemStack s){
        return Gathering.charging(p) || Gathering.wound(p)>0 && weapon(s);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void use(PlayerInteractEvent.RightClickItem e){
        if(e.getEntity() instanceof ServerPlayer p && denied(p,e.getItemStack()))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void block(PlayerInteractEvent.RightClickBlock e){
        if(e.getEntity() instanceof ServerPlayer p && denied(p,e.getItemStack()))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void entity(PlayerInteractEvent.EntityInteract e){
        if(e.getEntity() instanceof ServerPlayer p && denied(p,e.getItemStack()))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void begin(LivingEntityUseItemEvent.Start e){
        if(e.getEntity() instanceof ServerPlayer p && denied(p,e.getItem()))e.setCanceled(true);
    }
}
