package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.fx.QixiaArtFx;
import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.UUID;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

public final class Stage03ActionProbe {
    static FakePlayer player(ServerLevel level,String name) {
        var p=new FakePlayer(level,new GameProfile(UUID.randomUUID(),name));
        QixiaPlayerData.setIdentity(p,QixiaIdentity.LANTU);
        var key=ResourceLocation.fromNamespaceAndPath("guoman",QixiaIdentity.LANTU.swordItemId());
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(BuiltInRegistries.ITEM.get(key)));
        QixiaQi.fill(p);
        p.setPos(1.5,215,1.5);
        p.setXRot(0); p.setYRot(0);
        return p;
    }
    public static void run(ServerLevel level) {
        String id="bingpo.tiannvsanhua";
        var def=QixiaArtBook.get(id);
        var m=QixiaActions.profile(def);
        long t=level.getGameTime();
        var a=player(level,"TestC");
        var b=player(level,"TestD");
        int qi=QixiaQi.get(a);
        for(String art:java.util.List.of("changhong.yizhaosanshi","bingpo.tiannvsanhua","yuhua.luohuamantian","ziyun.ziqidonglai","benlei.benleigungun","qingguang.dianshanleiming","xuanfeng.fengjuancanyun","mojiao.qianshouguanyin","combo.qijianhebi")){
            var path=com.guoman.dimension.volumes.qixia.fx.InkPath.of(art);
            for(int lane=0;lane<path.lanes;lane++)for(int j=0;j<=40;j++) {
                path.draw(art,j/40.,lane,(fraction,x,y,c,size)->{
                    if(!Double.isFinite(x+y)|| Math.hypot(x,y)>2.3 || (fraction==0||fraction==1)&&Math.hypot(x,y)>.0001)throw new AssertionError("path "+art);
                });
            }
            verify(true,"path-"+art);
        }
        verify(m.contactTick()==6 && m.recoveryTick()==14 && "051".equals(QixiaArtFx.idOf(id)), "timeline-051");
        verify(m.next(2,20)==3 && m.next(2,60)==1 && QixiaMotion.of(3).next(2,20)==1
                && QixiaMotion.of(3).contactTick()!=m.contactTick(),"two-distinct-chain-windows");
        level.getChunk(0,0);
        var dummy=EntityType.ZOMBIE.create(level);
        dummy.setPos(1.5,215,4.5);
        dummy.setNoAi(true);
        verify(level.addFreshEntity(dummy),"test-entity");
        float hp=dummy.getHealth();
        verify(QixiaArtCast.cast(a,id,1) && !QixiaArtCast.cast(a,id,1) &&
                QixiaQi.get(a)==qi-def.qi() && QixiaActions.energy(a,t)==80, "single-charge-on-accept");
        verify(QixiaActions.energy(b,t)==100 && QixiaQi.get(b)==qi,"independent-combat");
        QixiaActions.tick(a,t+5);
        verify(hp==dummy.getHealth() && QixiaProficiency.get(a,id)==0,"no-early-effect");
        QixiaActions.tick(a,t+6);
        float after=dummy.getHealth();
        verify(after<hp && QixiaProficiency.get(a,id)==1, "effect-on-frame-six");
        QixiaActions.tick(a,t+6);
        QixiaActions.tick(a,t+14);
        verify(after==dummy.getHealth() && QixiaProficiency.get(a,id)==1 && QixiaActions.allowed(a), "same-frame-once-and-recovered");
        verify(dummy.getPersistentData().getInt("qixia:stress")==32,"one-poise-per-target");
        verify(!QixiaArtCast.cast(a,id,1) && QixiaQi.get(a)==qi-def.qi(), "cooldown-no-second-charge");
        verify(QixiaActions.energy(a,t+25)==81 && QixiaActions.energy(a,t+160)==100, "energy-refills-and-caps");
        verify(QixiaArtCast.cast(b,id,1), "second-player-can-start");
        b.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        QixiaActions.tick(b,t+4);
        QixiaActions.tick(b,t+10);
        verify(QixiaProficiency.get(b,id)==0 && after==dummy.getHealth() && QixiaActions.allowed(b), "swap-cancels-before-contact");
        var c=player(level,"TestE");
        c.getPersistentData().putInt("qixia:energy",1);
        c.getPersistentData().putLong("qixia:rest_at",t+100);
        verify(!QixiaArtCast.cast(c,id,1) && QixiaQi.get(c)==qi && QixiaActions.energy(c,t)==1,"exhaustion-no-qi-cost");
        c.getPersistentData().remove("qixia:energy");
        QixiaPlayerData.grantPoints(c,2);
        QixiaSkillTree.unlock(c,QixiaSkillTree.Branch.MOMENTUM,1);
        verify(QixiaActions.cost(c,def)==18 && QixiaArtCast.cast(c,id,1),"skill-tree-lowers-cost");
        QixiaActions.pressure(c,100);
        QixiaActions.tick(c,t+8);
        verify(QixiaActions.staggered(c) && !QixiaActions.allowed(c) && QixiaProficiency.get(c,id)==0,"stagger-interrupts");
        c.getPersistentData().putLong("qixia:stagger_end",t);
        verify(!QixiaActions.staggered(c) && QixiaActions.allowed(c),"stagger-expires");
        var classic=player(level,"OldStyle");
        var skill=QixiaArts.of(QixiaIdentity.LANTU);
        var classicMotion=QixiaMotion.ultimate(skill.identity().ordinal());
        dummy.invulnerableTime=0;
        dummy.setHealth(dummy.getMaxHealth());
        float startHp=dummy.getHealth();
        verify(!QixiaArts.cast(classic,skill,Float.NaN)&& QixiaArts.cast(classic,skill,1f)
               && !QixiaArtCast.cast(classic,id,1f),"classic-single-queue");
        QixiaActions.tick(classic,t+classicMotion.contactTick()-1);
        verify(dummy.getHealth()==startHp && QixiaActions.energy(classic,t)==85,"classic-windup");
        QixiaActions.tick(classic,t+classicMotion.contactTick());
        verify(dummy.getHealth()<startHp,"classic-contact");
        var hero=com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities.type(QixiaIdentity.HONGMAO).create(level);
        hero.setPos(classic.position().add(1,0,0));
        verify(!QixiaArtHit.permitted(classic,hero),"skill-friendly-guard");
        var wall=classic.blockPosition().south();
        level.setBlock(wall,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
        var dest=QixiaArtHit.travel(classic,classic.position().add(0,0,4));
        verify(dest.distanceTo(classic.position())<1,"dash-blocked-by-wall");
        level.removeBlock(wall,false);
        var boxer=player(level,"Hands");boxer.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        var subject=EntityType.ZOMBIE.create(level);subject.setPos(boxer.position().add(0,0,1.5));
        long start=level.getGameTime();
        for(int i=0;i<4;i++){
            verify(QixiaActions.strikeAt(boxer,subject,start+i*7) && QixiaActions.strikeStep(boxer)==1+i%3,"unarmed-"+(i+1));
            QixiaActions.strikeLandedAt(boxer,subject,start+i*7);
        }
        QixiaActions.strikeAt(boxer,subject,start+28);
        verify(QixiaActions.strikeAt(boxer,subject,start+35)&&QixiaActions.strikeStep(boxer)==1,"miss-breaks-combo");
        var npc=com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities.type(QixiaIdentity.LANTU).create(level);
        npc.setPos(boxer.position());
        npc.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(QixiaItems.sword(QixiaIdentity.LANTU).get()));
        npc.setTarget(subject);npc.tickCount=200-Math.floorMod(npc.getId(),20);
        com.guoman.dimension.volumes.qixia.npc.QixiaNpcCultivation.setLevel(npc,9);
        com.guoman.dimension.volumes.qixia.npc.QixiaNpcCultivation.setQi(npc,70);
        double pool=com.guoman.dimension.volumes.qixia.npc.QixiaNpcCultivation.qi(npc);
        com.guoman.dimension.volumes.qixia.npc.QixiaNpcArts.tick(npc,level);
        verify(com.guoman.dimension.volumes.qixia.npc.QixiaNpcArts.preparing(npc),"npc-windup");
        npc.setTarget(null);npc.tickCount++;
        com.guoman.dimension.volumes.qixia.npc.QixiaNpcArts.tick(npc,level);
        verify(!com.guoman.dimension.volumes.qixia.npc.QixiaNpcArts.preparing(npc)
             && com.guoman.dimension.volumes.qixia.npc.QixiaNpcCultivation.qi(npc)==pool,"npc-lost-target-no-charge");
        dummy.discard();
        QixiaActions.clear();
    }
}
