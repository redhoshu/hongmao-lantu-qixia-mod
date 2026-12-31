package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.combat.EpicArts;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import java.util.Comparator;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Keeps the original registry entries, including equipment already carried by a character. */
@EventBusSubscriber(modid="guoman")
public final class QixiaRelics {
    private QixiaRelics() {}

    @EventBusSubscriber(modid="guoman",bus=EventBusSubscriber.Bus.MOD)
    public static final class Defaults {
        @SubscribeEvent
        public static void addComponents(ModifyDefaultComponentsEvent e) {
            var stats=ItemAttributeModifiers.builder()
                    .add(Attributes.ATTACK_DAMAGE,new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,7,
                            AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
                    .add(Attributes.ATTACK_SPEED,new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,-2.85,
                            AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND).build();
            e.modify(QixiaItems.METEOR.get(),p->p.set(DataComponents.ATTRIBUTE_MODIFIERS,stats)
                    .set(DataComponents.MAX_DAMAGE,720).set(DataComponents.DAMAGE,0)
                    .set(DataComponents.RARITY,Rarity.RARE));
        }
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void use(PlayerInteractEvent.RightClickItem event) {
        var user=event.getEntity();
        var stack=event.getItemStack();
        if (stack.isEmpty() || user.isSpectator() || !user.isAlive() || user.isUsingItem()) return;
        boolean fan=stack.is(QixiaItems.FAN.get()), jade=stack.is(QixiaItems.JADE.get());
        if (jade && user.isShiftKeyDown()) return; // JadeItem uses the full hold/release lifecycle.
        if (!fan && !jade && !stack.is(QixiaItems.ANTIDOTE.get())) return;
        if (user.getCooldowns().isOnCooldown(stack.getItem())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(user.level().isClientSide));
        if (!(user instanceof ServerPlayer p)) return;
        if (QixiaBarrier.blocked(p) || !EpicArts.free(p)) {
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        Item item=stack.getItem();
        if (fan) fan(p);
        else if (jade) jade(p);
        else if (!cure(p,stack)) {
            p.displayClientMessage(Component.literal("脉息平稳，解药已收好。"),true);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        p.getCooldowns().addCooldown(item,fan?50:jade?60:40);
        p.awardStat(Stats.ITEM_USED.get(item));
        p.swing(event.getHand(),true);
    }

    private static boolean cure(ServerPlayer p, ItemStack stack) {
        boolean removed=false;
        for (var effect : java.util.List.of(MobEffects.POISON,MobEffects.WITHER,MobEffects.BLINDNESS,
                                            MobEffects.CONFUSION,MobEffects.DARKNESS))
            removed |= p.removeEffect(effect);
        if (!removed) return false;
        if (!p.getAbilities().instabuild) stack.shrink(1);
        var level=p.serverLevel();
        var v=p.position().add(0,.85,0);
        QixiaFx.core(level,v,0x68ecc5,.63f);
        level.playSound(null,p.blockPosition(),SoundEvents.HONEY_DRINK,SoundSource.PLAYERS,.62f,1.28f);
        p.displayClientMessage(Component.literal("清心定神，毒障散尽。"),true);
        return true;
    }

    static boolean canFan(ServerPlayer p, Mob m) {
        if (!m.isAlive() || m.isSpectator() || m.isInvulnerable() || m.isPassenger() || !m.isPushable()
                || p.isAlliedTo(m) || m.isAlliedTo(p) || m instanceof TamableAnimal pet && pet.isTame()
                || QixiaFactionRules.friendly(p,m)) return false;
        boolean hostile=m.getTarget()==p || QixiaFactionRules.hostile(p,m)
                || m instanceof Enemy && !(m instanceof NpcStance);
        if (!hostile || p.distanceToSqr(m)>25) return false;
        Vec3 aim=m.position().add(0,m.getBbHeight()*.6,0).subtract(p.position().add(0,p.getBbHeight()*.6,0));
        return p.getLookAngle().dot(aim.normalize())>=.68 && p.hasLineOfSight(m);
    }

    private static void fan(ServerPlayer p) {
        var level=p.serverLevel();
        Vec3 eye=p.getEyePosition();
        var targets=level.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(5),m->canFan(p,m));
        targets.sort(Comparator.comparingDouble(m->p.distanceToSqr(m)));
        if (p.isOnFire()) p.clearFire();
        for(int i=0; i<Math.min(6,targets.size()); i++){
            var m=targets.get(i);
            m.knockback(1.15-.1*p.distanceTo(m),p.getX()-m.getX(),p.getZ()-m.getZ());
        }
        BladeSignal.shape(level, BladeSignal.ARC, eye.add(0,-.32,0), p.pick(5,1,false).getLocation(),
                0xffcc56, 1.28f, 10, p.getId());
        level.playSound(null,p.blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,.8f,.73f);
    }

    private static void jade(ServerPlayer p) {
        var level=p.serverLevel();
        var hero=level.getEntitiesOfClass(QixiaHeroEntity.class,p.getBoundingBox().inflate(48),
                e->e.isAlive() && !e.isInvisibleTo(p) && p.distanceToSqr(e)<=48*48)
                .stream().min(Comparator.comparingDouble(e->p.distanceToSqr(e))).orElse(null);
        Vec3 origin=p.position().add(0,1.12,0);
        QixiaFx.core(level,origin,0x68f6dc,.48f);
        if (hero!=null) {
            Vec3 delta=hero.position().subtract(p.position());
            Vec3 dir=delta.normalize();
            int octant=Math.floorMod((int)Math.round(Math.atan2(delta.x,-delta.z)*4/Math.PI),8);
            String bearing=delta.horizontalDistanceSqr()<1 ? (delta.y>0?"上方":"下方")
                    : DIRECTIONS[octant];
            BladeSignal.shape(level, BladeSignal.ARC, origin, origin.add(dir.scale(Math.min(4,delta.length()))),
                    0x6fffe4, .35f, 15, p.getId());
            p.displayClientMessage(Component.literal("玉璧应声 · "+hero.identity().cn()+"  "+bearing+"  "+
                    Math.round(delta.length())+" 格"),true);
        } else p.displayClientMessage(Component.literal("玉璧无应，四十八格内未感到七侠气息。"),true);
        level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.7f,hero==null?.68f:1.32f);
    }
    private static final String[] DIRECTIONS={"北","东北","东","东南","南","西南","西","西北"};

    // Only count a confirmed, direct vanilla melee contact with the selected target.
    // Misses, shields, skill damage, area effects and projectiles never spend a second point.
    private record Blow(UUID target, long tick, Item item, boolean full) {}
    private static final WeakHashMap<ServerPlayer,Blow> swings=new WeakHashMap<>();
    static boolean needsWear(ItemStack stack) {
        return stack.is(QixiaItems.METEOR.get()) || stack.getItem() instanceof QixiaWeaponGrades.Blade
                || stack.getItem() instanceof QixiaItems.QixiaSwordItem
                || stack.getItem().getClass()==Item.class && QixiaWeaponGrades.isStaff(stack)
                   && "guoman".equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void wind(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        swings.remove(p);
        var stack=p.getMainHandItem();
        if (p.isSpectator() || !needsWear(stack) || !(event.getTarget() instanceof LivingEntity)) return;
        swings.put(p,new Blow(event.getTarget().getUUID(),p.serverLevel().getGameTime(),stack.getItem(),
                p.getAttackStrengthScale(.5f)>=.95f));
    }
    @SubscribeEvent
    public static void contact(LivingDamageEvent.Post event) {
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer p)
                || !event.getSource().is(DamageTypes.PLAYER_ATTACK) || event.getNewDamage()<=0) return;
        var swing=swings.get(p);
        var target=event.getEntity();
        if (swing==null || !swing.target.equals(target.getUUID()) || swing.tick!=p.serverLevel().getGameTime()) return;
        swings.remove(p);
        var stack=p.getMainHandItem();
        if (!stack.is(swing.item)) return;
        if (swing.full && stack.is(QixiaItems.METEOR.get())) {
            target.knockback(.55,p.getX()-target.getX(),p.getZ()-target.getZ());
            var v=target.position().add(0,target.getBbHeight()*.55,0);
            QixiaFx.impact(p.serverLevel(),v,0xff9250,.88f);
            p.serverLevel().playSound(null,target.blockPosition(),SoundEvents.ANVIL_LAND,SoundSource.PLAYERS,.32f,1.42f);
        }
        stack.hurtAndBreak(1,p,EquipmentSlot.MAINHAND);
    }
}
