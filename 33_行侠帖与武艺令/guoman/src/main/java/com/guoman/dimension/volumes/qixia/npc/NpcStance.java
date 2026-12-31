package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.volumes.qixia.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;

/** A tracked visual state, independent of equipment slots, attributes and drops. */
public interface NpcStance {
    byte REST=0, READY=1, CLAW=2;
    byte carryMode();
    void carryMode(byte value);
    static boolean wearable(ItemStack stack){
        if(stack.isEmpty()||stack.getItem() instanceof ShieldItem)return false;
        var item=stack.getItem();
        if(item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem ||
                item instanceof ProjectileWeaponItem || item instanceof MaceItem)return true;
        var id=BuiltInRegistries.ITEM.getKey(item);
        return "guoman".equals(id.getNamespace()) && (id.getPath().contains("_sword")
                || QixiaWeaponGrades.isStaff(stack)
                || stack.is(QixiaItems.METEOR.get()) || stack.is(QixiaFoeGear.MO_DAO.get())
                || stack.is(QixiaFoeGear.FEI_DAO.get()) || stack.is(QixiaFoeGear.FOE_BOW.get())
                || stack.is(QixiaFoeGear.THUNDER_BOMB.get()));
    }
    static void update(Mob mob){
        if(!(mob instanceof NpcStance state)||mob.level().isClientSide||!EquipmentRules.human(mob))return;
        var target=mob.getTarget();
        boolean alarm=target!=null && target.isAlive() || mob.swinging || mob.isUsingItem()
            || mob.hurtTime>0 || mob.isAggressive();
        if(alarm)mob.getPersistentData().putLong("guoman:ready_until",mob.level().getGameTime()+30);
        boolean ready=alarm || mob.level().getGameTime()<mob.getPersistentData().getLong("guoman:ready_until");
        byte mode=QixiaNpcLoadout.isClawing(mob)?CLAW:ready?READY:REST;
        if(mode!=state.carryMode())state.carryMode(mode);
    }
}
