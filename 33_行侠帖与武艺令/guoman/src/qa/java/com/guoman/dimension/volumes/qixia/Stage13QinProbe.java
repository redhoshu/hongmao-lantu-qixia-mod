package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage13QinProbe {
    static void run(ServerLevel w){
        var p=new FakePlayer(w,new GameProfile(java.util.UUID.randomUUID(),"QinTest"));
        var item=QixiaItems.QIN.get();var stack=new ItemStack(item);
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var h=(QixiaHeroEntity)Stage08Probe.mob(w,"hero_dada");
        QixiaNpcLoadout.ensure(h);
        verify(h.getOffhandItem().is(item)&& !h.getMainHandItem().isEmpty(),"qin-dada-has-both");
        var old=Stage08Probe.mob(w,"hero_dada");
        old.getPersistentData().putBoolean("guoman:equipped08",true);
        old.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        old.getPersistentData().remove("guoman:qin13");
        QixiaNpcLoadout.ensure(old);
        verify(old.getOffhandItem().is(item),"qin-migrate-empty");
        old.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        old.getPersistentData().remove("guoman:qin13");
        QixiaNpcLoadout.ensure(old);
        verify(old.getOffhandItem().is(Items.SHIELD),"qin-protect-shield");
        int y=w.getMaxBuildHeight()-35;
        p.moveTo(8.5,y,8.5,0,0);
        QixiaQi.set(p,2);
        verify(!item.use(w,p,InteractionHand.MAIN_HAND).getResult().consumesAction()&&!p.isUsingItem(),"qin-low-qi");
        QixiaQi.set(p,24);p.setHealth(9);p.setShiftKeyDown(true);
        verify(item.use(w,p,InteractionHand.MAIN_HAND).getResult().consumesAction()&&p.isUsingItem(),"qin-player-start");
        for(int i=84;i>0;i--)item.onUseTick(w,p,stack,i);
        System.out.println("QA13 phrase qi="+QixiaQi.get(p)+" hp="+p.getHealth()+" guard="+p.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE));
        verify(QixiaQi.get(p)==0 && p.getHealth()==13 && p.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE),"qin-eight-notes-two-heals");
        p.releaseUsingItem();
        verify(!p.isUsingItem()&&p.getCooldowns().isOnCooldown(item),"qin-release-rest");
        var v=EntityType.ZOMBIE.create(w);
        var other=EntityType.COW.create(w);
        try{
            h.moveTo(8.5,y,8.5,0,0);v.moveTo(8.5,y,12.5,180,0);other.moveTo(9.5,y,12.5,180,0);
            w.addFreshEntity(v);w.addFreshEntity(other);
            h.setTarget(v);
            float hp=v.getHealth(),safe=other.getHealth();
            QinItem.play(w,h,3,false);
            verify(v.getHealth()<hp && other.getHealth()==safe,"qin-damage-only-hostiles");
            verify(!QinItem.enemy(h,p)&&!QinItem.enemy(h,other),"qin-no-pvp-or-neutral");
        }finally{v.discard();other.discard();}
    }
}
