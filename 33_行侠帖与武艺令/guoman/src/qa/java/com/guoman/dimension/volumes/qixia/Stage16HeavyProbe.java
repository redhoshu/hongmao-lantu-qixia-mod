package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage16HeavyProbe {
    private static FakePlayer player(ServerLevel level,ItemStack weapon){
        var p=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"Wielder"));
        p.moveTo(5.5,267,4.5,0,0);
        p.setItemInHand(InteractionHand.MAIN_HAND,weapon);
        return p;
    }
    private static void aimed(ServerLevel w){
        var s=new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get());
        var p=player(w,s);
        var m=Stage08Probe.mob(w,"hero_hongmao");
        m.moveTo(5.5,267,6.92,180,0);m.setNoAi(true);
        w.addFreshEntity(m);
        try{
            var ev=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract(p,InteractionHand.MAIN_HAND,m);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(ev);
            verify(ev.isCanceled()&&ev.getCancellationResult().consumesAction()&&!QixiaActions.free(p),"aimed-heavy-over-dialog");
            float hp=m.getHealth();
            QixiaActions.tick(p,w.getGameTime()+HeavyStroke.of(s).motion.contactTick());
            verify(m.getHealth()<hp&&m.getTarget()==p,"hero-aimed-impact-and-rival");
            p.setShiftKeyDown(true);
            var ev2=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract(p,InteractionHand.MAIN_HAND,m);
            HeavyStroke.aimed(ev2);verify(!ev2.isCanceled(),"crouch-keeps-sword-tutor");
            p.setShiftKeyDown(false);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            HeavyStroke.aimed(ev2);verify(!ev2.isCanceled(),"empty-keeps-talk");
        }finally{QixiaActions.cancel(p);m.discard();}
    }
    private static void test(ServerLevel level,ItemStack stack, double x,double z,boolean hit,boolean swap,boolean wall){
        var p=player(level,stack);
        var m=HeavyStroke.of(stack);
        var dummy=EntityType.HUSK.create(level);
        dummy.moveTo(5.5+x,267,4.5+z,180,0);
        dummy.setNoAi(true);
        level.addFreshEntity(dummy);
        var wallPos=new BlockPos(5,268,6);
        var block=level.getBlockState(wallPos);
        String name=m+" dx="+x+" z="+z+" wall="+wall+" swap="+swap;
        long t=level.getGameTime();
        try{
            float hp=dummy.getHealth();
            if(wall)level.setBlockAndUpdate(wallPos,Blocks.STONE.defaultBlockState());
            var result=stack.getItem() instanceof QixiaItems.QixiaSwordItem?
                stack.use(level,p,InteractionHand.MAIN_HAND):HeavyStroke.use(p,InteractionHand.MAIN_HAND);
            verify(result.getResult().consumesAction()&&p.getMainHandItem()==stack&&p.getCooldowns().isOnCooldown(stack.getItem()),"heavy-start "+name);
            verify(level.getEntitiesOfClass(QixiaSwordBolt.class,p.getBoundingBox().inflate(6)).isEmpty(),"no-thrown-blade");
            verify(!QixiaActions.free(p)&&!QixiaActions.strike(p,dummy),"lock-light-during-heavy");
            int entry=m.motion.contactTick();
            QixiaActions.tick(p,t+entry-1);
            verify(hp==dummy.getHealth(),"no-damage-before-motion "+name);
            if(swap)p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));
            QixiaActions.tick(p,t+entry);
            verify((hp>dummy.getHealth())==hit,"impact "+name+" after="+dummy.getHealth());
            verify(stack.getDamageValue()==(hit&&stack.isDamageableItem()?1:0),"wear-only-on-hit "+name);
            dummy.invulnerableTime=0;
            var after=dummy.getHealth();
            QixiaActions.tick(p,t+entry+1);
            verify(dummy.getHealth()==after,"no-late-second-hit");
            QixiaActions.tick(p,t+m.motion.recoveryTick());
            verify(QixiaActions.free(p),"heavy-release "+name);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(QixiaItems.METEOR.get()));
            verify(!HeavyStroke.use(p,InteractionHand.MAIN_HAND).getResult().consumesAction(),"swap-respects-recovery");
        }finally{
            QixiaActions.cancel(p);dummy.discard();
            if(wall)level.setBlockAndUpdate(wallPos,block);
        }
    }
    static void run(ServerLevel w){
        aimed(w);
        var moves=new HashSet<HeavyStroke.Move>();
        for(var id:QixiaIdentity.values()){
            var blade=new ItemStack(QixiaItems.sword(id).get());
            var m=HeavyStroke.of(blade);
            verify(m!=null&&moves.add(m)&&HeavyStroke.forClip(m.clip())==m,"seven-motions");
            for(var grade:QixiaWeaponGrades.Grade.values())
                verify(HeavyStroke.of(new ItemStack(QixiaWeaponGrades.swordOf(id,grade).get()))==m,"graded-motion "+grade+id);
            test(w,blade,0,2.6,true,false,false);
        }
        test(w,new ItemStack(QixiaItems.METEOR.get()),0,5.31,true,false,false);
        test(w,new ItemStack(QixiaItems.METEOR.get()),0,6.34,false,false,false);
        test(w,new ItemStack(QixiaItems.METEOR.get()),0,4.5,false,true,false);
        test(w,new ItemStack(QixiaItems.METEOR.get()),0,4.5,false,false,true);
        test(w,new ItemStack(QixiaItems.METEOR.get()),2,2,false,false,false);
        test(w,new ItemStack(QixiaItems.METEOR.get()),0,-2.5,false,false,false);
        test(w,new ItemStack(QixiaFoeGear.NIU_AXE.get()),0,2.7,true,false,false);
        test(w,new ItemStack(QixiaItems.WATER_FIRE.get()),0,3.9,true,false,false);
        test(w,new ItemStack(QixiaWeaponGrades.staff(QixiaWeaponGrades.Grade.STONE).get()),3.0,1.1,true,false,false);
        var p=player(w,ItemStack.EMPTY);
        var staff=new ItemEntity(w,5.5,267,7.5,new ItemStack(QixiaItems.WATER_FIRE.get()));
        w.addFreshEntity(staff);
        try{
            p.setXRot(-7);
            verify(QixiaSwordDrops.plantedLength(staff.getItem())>2 && QixiaSwordDrops.findAimedSword(p)==staff,"staff-grab-tip");
        }finally{staff.discard();}
    }
}
