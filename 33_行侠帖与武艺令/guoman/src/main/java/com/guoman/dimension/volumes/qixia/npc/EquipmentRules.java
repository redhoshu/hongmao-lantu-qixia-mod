package com.guoman.dimension.volumes.qixia.npc;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;

public final class EquipmentRules {
    private EquipmentRules(){}
    public static boolean human(Mob mob){
        if (mob instanceof QixiaFoeEntity foe) return switch(foe.variant()){
            case JU_MANG,QI_CAI_ZHU -> false;
            default -> true;
        };
        return mob instanceof QixiaHeroEntity || mob instanceof QixiaCastEntity ||
            mob instanceof QixiaElder || mob instanceof HeartTigerEntity;
    }
    public static boolean permitted(Mob mob,ItemEntity item) {
        if(item.hasPickUpDelay() || item.isRemoved() || item.level()!=mob.level() || mob.level().isClientSide ||
            !human(mob) || !mob.isAlive() || mob.isNoAi() || QixiaNpcLoadout.isClawing(mob))return false;
        if (item.getTarget()!=null && !item.getTarget().equals(mob.getUUID()))return false;
        return mob.hasLineOfSight(item);
    }
    public static boolean gear(ItemStack s) {
        return !s.isEmpty() && (s.is(com.guoman.dimension.volumes.qixia.QixiaItems.FAN.get()) ||
            s.getItem() instanceof ArmorItem || s.getItem() instanceof ShieldItem ||
            s.getItem() instanceof TieredItem || s.getItem() instanceof ProjectileWeaponItem ||
            s.getItem() instanceof TridentItem || s.getItem() instanceof MaceItem ||
            s.is(com.guoman.dimension.volumes.qixia.QixiaItems.JADE.get()) ||
            s.is(com.guoman.dimension.volumes.qixia.QixiaItems.METEOR.get()) ||
            com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.isStaff(s));
    }
    public static boolean compatible(Mob m,ItemStack s) {
        if(!gear(s))return false;
        var slot=m.getEquipmentSlotForItem(s);
        if(slot==EquipmentSlot.BODY)return false;
        if(slot==EquipmentSlot.MAINHAND && !m.getMainHandItem().isEmpty()) {
            if(m instanceof QixiaHeroEntity || m instanceof QixiaElder || m instanceof QixiaCastEntity ||
                (m instanceof QixiaFoeEntity f && (f.variant().isBossLike() || f.variant().isRanged() || f.variant().isSupport())))return false;
        }
        return true;
    }
}
