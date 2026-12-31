package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.QixiaFoeGear;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.boss.BossDance;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

/** Dedicated test fixtures, isolated from normal gameplay. */
public final class Duel10Probe {
    private Duel10Probe() {}
    private static PathfinderMob actor(ServerLevel l,String id,double z,float yaw) {
        var type=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("guoman","qixia_"+id));
        var m=(PathfinderMob)type.create(l);
        m.moveTo(6.5,l.getMaxBuildHeight()-12,z,yaw,0);
        m.setNoGravity(true);
        m.tickCount=100;
        QixiaNpcLoadout.ensure(m);
        m.setYRot(yaw);
        return m;
    }

    public static void run(ServerLevel l) {
        l.getChunk(0,0);
        BladeExchange.clear();
        for (String name:new String[]{"hero_hongmao","cast_ma_sanniang","maid","elder","lou_luo"}) {
            var m=actor(l,name,5,0);
            m.setNoAi(true);
            for (var hand:InteractionHand.values()) {
                m.swing(hand);
                m.aiStep();
                m.aiStep();
                verify(m.swinging && m.swingingArm==hand && m.swingTime==1 && m.attackAnim>0,
                        "duel10-arm-progress-"+name+"-"+hand);
                for (int i=0;i<m.getCurrentSwingDuration();i++) m.aiStep();
                verify(!m.swinging && m.attackAnim==0, "duel10-arm-clears-"+name+"-"+hand);
            }
        }
        var hero=actor(l,"hero_hongmao",5,0);
        var foe=actor(l,"lou_luo",6.4,180);
        hero.setTarget(foe);foe.setTarget(hero);
        var a=new CloseDuelGoal(hero,1,12);
        var b=new CloseDuelGoal(foe,1,16);
        verify(a.canUse() && b.canUse(),"duel10-reciprocal-start");
        a.start();b.start();
        float start=foe.getHealth();
        a.tick();b.tick();
        long now=l.getGameTime();
        verify(hero.swinging && foe.swinging && BladeExchange.kind(hero,foe,now,1)==BladeExchange.CLASH,
                "duel10-opposed-weapons");
        verify(BladeExchange.kind(hero,foe,now+6,1)==BladeExchange.HIT,"duel10-window-expires");
        foe.setYRot(0);
        verify(BladeExchange.kind(hero,foe,now,1)==BladeExchange.HIT,"duel10-back-not-clash");
        foe.setYRot(180);
        for (int i=0;i<2;i++) {hero.tickCount++;a.tick();}
        verify(foe.getHealth()==start,"duel10-no-early-damage");
        hero.tickCount++;a.tick();
        float remaining=foe.getHealth();
        verify(remaining<start && BladeExchange.lastKind(hero,foe)==BladeExchange.CLASH,"duel10-frame3-contact");
        a.tick();
        verify(foe.getHealth()==remaining && !BladeExchange.contact(foe,hero,BladeExchange.CLASH),
                "duel10-pair-dedup");
        a.stop();b.stop();
        for (String change:new String[]{"move","swap","stagger","retarget"}) {
            var h=actor(l,"hero_lantu",5,0);
            var f=actor(l,"lou_luo",6.4,180);
            h.setTarget(f);
            var goal=new CloseDuelGoal(h,1,12);
            goal.start();goal.tick();
            float hp=f.getHealth();
            switch(change) {
                case "move" -> f.setPos(f.position().add(0,0,4));
                case "swap" -> h.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_AXE));
                case "stagger" -> QixiaActions.breakFor(h,10);
                default -> h.setTarget(actor(l,"hero_dada",6.4,180));
            }
            h.tickCount+=3;goal.tick();
            verify(f.getHealth()==hp,"duel10-no-ghost-"+change);
        }
        var p=Stage03ActionProbe.player(l,"Blade10");
        p.setPos(6.5,l.getMaxBuildHeight()-12,5);
        var armed=actor(l,"lou_luo",6.4,180);
        BladeExchange.swing(armed,p);
        float enemyHp=armed.getHealth();
        p.attack(armed);
        verify(armed.getHealth()<enemyHp && BladeExchange.lastKind(p,armed)==BladeExchange.CLASH,
                "duel10-player-sword-contact");
        var blocker=actor(l,"hero_dada",5,0);
        blocker.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.SHIELD));
        var damage=new net.neoforged.neoforge.common.damagesource.DamageContainer(l.damageSources().mobAttack(armed),4);
        BladeExchange.guard(new net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent(blocker,damage,false));
        verify(BladeExchange.lastKind(armed,blocker)==0,"duel10-passive-shield-no-guard");
        BladeExchange.guard(new net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent(blocker,damage,true));
        verify(BladeExchange.lastKind(armed,blocker)==BladeExchange.GUARD,"duel10-shield-event");
        QixiaActions.cancel(p);
        var tiger=actor(l,"zhu_wujie",5,0);
        var victim=actor(l,"hero_hongmao",6.4,180);
        tiger.setTarget(victim);
        var dance=new BossDance();
        dance.tick(tiger,l);
        for(int i=1;i<=17;i++) {tiger.tickCount++;dance.tick(tiger,l);}
        verify(dance.charging() && tiger.swinging,"duel10-boss-precontact");
        verify(BladeExchange.melee(new ItemStack(QixiaItems.BAMBOO.get()))
                && BladeExchange.melee(new ItemStack(QixiaItems.METEOR.get()))
                && BladeExchange.melee(new ItemStack(QixiaFoeGear.BENLEI_STAFF.get()))
                && BladeExchange.melee(new ItemStack(Items.IRON_AXE))
                && !BladeExchange.melee(new ItemStack(Items.SHIELD))
                && !BladeExchange.melee(new ItemStack(QixiaItems.ANTIDOTE.get())),
                "duel10-weapon-boundary");
        BladeExchange.clear();
    }
}
