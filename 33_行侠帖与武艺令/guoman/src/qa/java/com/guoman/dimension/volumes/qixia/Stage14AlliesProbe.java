package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.maid.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

public final class Stage14AlliesProbe {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    public static void run(ServerLevel w) {
        w.getChunk(0,0);
        int y=w.getMaxBuildHeight()-24;
        var owner=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"Ally"));
        var visitor=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"Visitor"));
        owner.moveTo(8.5,y,8.5,0,0);
        visitor.moveTo(8.5,y,8.5,0,0);
        for(var role:List.of("ma_sanniang","mo_jiao_xiaobing")){
            var cast=(QixiaCastEntity)Stage08Probe.mob(w,"cast_"+role);
            cast.moveTo(8.5,y,10.5,180,0);
            var token=new ItemStack(QixiaMaidItems.CAKE.get(),2);
            owner.setItemInHand(HAND,token);
            QixiaNpcLoadout.ensure(cast);
            Item weapon=cast.getMainHandItem().getItem();
            cast.addTag("guoman_parasol_duel");
            try{
                cast.mobInteract(owner,HAND);
                verify(!cast.isRemoved()&&token.getCount()==2,"ally-protected-stage-"+role);
                cast.removeTag("guoman_parasol_duel");
                verify(cast.mobInteract(owner,HAND).consumesAction()&&cast.isRemoved()&&token.getCount()==1,"ally-convert-"+role);
                var ally=w.getEntitiesOfClass(QixiaMaidEntity.class,owner.getBoundingBox().inflate(4),a->owner.getUUID().equals(a.getOwnerUUID())).getFirst();
                verify(ally.isTame()&&ally.model().rig().equals(role)&&ally.getMainHandItem().is(weapon)
                    && weapon!=Items.AIR && "hero".equals(QixiaFactionRules.factionOf(ally)),"ally-real-role-"+role);
                verify(Math.abs(ally.getHealth()-ally.getMaxHealth())<.01f,"ally-health-"+role);
                var menu=new CompanionMenu(4,owner.getInventory(),ally);
                verify(menu.stillValid(owner)&&!menu.stillValid(visitor) &&menu.slots.size()==54,"ally-owner-menu-"+role);
                menu.clicked(8,1,ClickType.PICKUP,owner);
                verify(ally.model().rig().equals(role)&&!ally.canBeLeashed(),"ally-locked-identity-"+role);
                menu.clicked(2,0,ClickType.PICKUP,visitor);
                verify(ally.order()==QixiaMaidEntity.Order.FOLLOW,"ally-deny-other-"+role);
                menu.clicked(2,0,ClickType.PICKUP,owner);
                verify(ally.isOrderedToSit()&&!ally.collects()&&!ally.mayFight(),"ally-wait-"+role);
                menu.clicked(3,0,ClickType.PICKUP,owner);
                var rival=Stage08Probe.mob(w,"lou_luo");
                ally.setTarget(rival);
                verify(!ally.isOrderedToSit()&&ally.getTarget()==null,"ally-peace-"+role);
                menu.clicked(1,0,ClickType.PICKUP,owner);
                ally.setTarget(rival);
                verify(ally.mayFight()&&ally.getTarget()==rival,"ally-guard-"+role);
                rival.moveTo(8.5,y,12.5,180,0);
                QixiaNpcArts.tick(ally,w);
                verify(QixiaNpcArts.preparing(ally),"ally-weapon-ready-"+role);
                menu.clicked(3,0,ClickType.PICKUP,owner);
                QixiaNpcArts.tick(ally,w);
                verify(!QixiaNpcArts.preparing(ally)&&ally.getTarget()==null,"ally-cease-"+role);
                menu.clicked(1,0,ClickType.PICKUP,owner);
                menu.clicked(4,0,ClickType.PICKUP,owner);
                owner.getInventory().setItem(9,new ItemStack(Items.BAMBOO,11));
                menu.quickMoveStack(owner,18);
                verify(ally.bag().getItem(0).getCount()==11&&owner.getInventory().getItem(9).isEmpty()
                        && menu.quickMoveStack(owner,4).isEmpty(),"ally-bag-only-"+role);
                verify(ally.insertIntoBag(new ItemStack(Items.BAMBOO,3)) && ally.bag().getItem(0).getCount()==14,"ally-merge-"+role);
                var nbt=new CompoundTag();ally.saveWithoutId(nbt);
                var loaded=(QixiaMaidEntity)Stage08Probe.mob(w,"maid");
                loaded.load(nbt);
                QixiaNpcLoadout.ensure(loaded);
                verify(owner.getUUID().equals(loaded.getOwnerUUID()) && loaded.order()==QixiaMaidEntity.Order.GUARD
                        && !loaded.collects() && loaded.model()==ally.model() && loaded.getMainHandItem().is(weapon)
                        && Math.abs(loaded.getMaxHealth()-ally.getMaxHealth())<.01f && Math.abs(loaded.getHealth()-ally.getHealth())<.01f
                    && loaded.bag().getItem(0).getCount()==14,"ally-save-"+role);
                menu.clicked(6,0,ClickType.PICKUP,owner);
                verify(ally.bag().isEmpty(),"ally-return-"+role);
                ally.discard();
            }finally{
                for(var maid:w.getEntitiesOfClass(QixiaMaidEntity.class,owner.getBoundingBox().inflate(5),a->owner.getUUID().equals(a.getOwnerUUID())))maid.discard();
            }
        }
        var family=new ArrayList<Mob>();
        try{
            int x=4;
            for(String id:List.of("lou_luo","ying_wei","hero_hongmao","lou_luo")){
                var mob=Stage08Probe.mob(w,id);
                mob.moveTo(x+.5,y,7.5,0,0);x+=2;
                mob.tickCount=90;
                family.add(mob);
                if(!w.addFreshEntity(mob))throw new AssertionError("ally spawn "+id);
                QixiaNpcLoadout.ensure(mob);
            }
            var caller=family.get(0);var aid=family.get(1);var foe=family.get(2);var actor=family.get(3);
            actor.addTag("guoman_parasol_duel");
            verify(CampLife.rally(caller,foe)==1&&aid.getTarget()==foe&&actor.getTarget()==null
                    &&caller.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE),"camp-answer-and-guard");
            caller.setHealth(1);foe.setTarget(caller);
            CampLife.wounded(caller,foe);
            caller.setTarget(foe);
            verify(CampLife.withdrawing(caller)&&foe.getTarget()!=caller&&caller.getTarget()==null,"camp-yield-disengage");
            aid.setHealth(aid.getMaxHealth()*.15f);
            CampLife.wounded(aid,foe);
            verify(CampLife.withdrawing(aid)&&aid.getTarget()==null,"camp-run");
            actor.setHealth(1);CampLife.wounded(actor,foe);
            verify(!CampLife.withdrawing(actor),"camp-stage-excluded");
            verify(CampLife.helpLimit(Difficulty.EASY)==1 && CampLife.helpLimit(Difficulty.HARD)==3
                    && CampLife.scale(Difficulty.EASY)<CampLife.scale(Difficulty.NORMAL)
                    && CampLife.scale(Difficulty.HARD)>1,"camp-difficulty");
        }finally{for(var m:family)m.discard();}
    }
}
