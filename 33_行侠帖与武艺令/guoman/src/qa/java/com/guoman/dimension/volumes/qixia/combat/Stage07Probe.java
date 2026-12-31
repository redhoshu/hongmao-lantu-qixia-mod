package com.guoman.dimension.volumes.qixia.combat;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.fx.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

public final class Stage07Probe {
    private static QixiaFoeEntity make(ServerLevel l,QixiaFoeVariant role){
        var f=QixiaFoeEntities.type(role).create(l);f.setPos(1.5,215,3.5);
        return f;
    }
    private static void stance(ServerPlayer p,LivingEntity victim){
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        p.setShiftKeyDown(true);
        QixiaActions.pressure(victim,48);
    }
    public static void run(ServerLevel l){
        long t=l.getGameTime();
        var a=Stage03ActionProbe.player(l,"Frost");
        var b=Stage03ActionProbe.player(l,"Ash");
        var enemy=make(l,QixiaFoeVariant.LOU_LUO);
        l.getChunkAt(enemy.blockPosition());
        verify(l.addFreshEntity(enemy),"flow-add-target");
        verify(l.getEntity(enemy.getUUID())==enemy,"flow-live-target");
        QixiaFoeGrade.SHI_FEN_CHANG_JIAN.apply(enemy);
        enemy.setHealth(enemy.getMaxHealth());
        QixiaFoeGrade.setShield(enemy,0);
        var boss=make(l,QixiaFoeVariant.HEI_XIAOHU);
        var ally=make(l,QixiaFoeVariant.ZHENG_PAI_BING);
        verify(!DuelFlow.ordinary(boss) && !DuelFlow.ordinary(ally)
            && !DuelFlow.ordinary(b) && !DuelFlow.ordinary(QixiaHeroEntities.type(QixiaIdentity.LANTU).create(l)),"flow-protected-classes");
        a.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        verify(!QixiaActions.strikeAt(a,ally,t),"flow-friendly-guard");
        QixiaActions.strikeAt(a,enemy,t);
        QixiaActions.strikeLandedAt(a,enemy,t);
        QixiaActions.strikeAt(a,boss,t+8);
        verify(QixiaActions.strikeStep(a)==1,"flow-switch-restarts");
        QixiaActions.cancel(a);
        a.setShiftKeyDown(true);
        DuelFlow.guardInput(a,t);
        verify(DuelFlow.deflect(a,enemy,t+2)&&!DuelFlow.deflect(a,enemy,t+2)&&QixiaActions.energy(a,t+2)==92,"flow-parry-once-energy");
        a.setShiftKeyDown(false);DuelFlow.guardInput(a,t+5);a.setShiftKeyDown(true);
        DuelFlow.guardInput(a,t+8);
        verify(!DuelFlow.deflect(a,enemy,t+8),"flow-parry-refractory");
        DuelFlow.guardInput(b,t);b.setShiftKeyDown(true);DuelFlow.guardInput(b,t+1);
        verify(!DuelFlow.deflect(b,enemy,t+6),"flow-parry-expiry");
        stance(a,enemy);stance(b,enemy);
        float hp=enemy.getHealth();
        verify(QixiaActions.staggered(enemy)&&DuelFlow.eligible(a,enemy),"flow-break-opens");
        verify(!QixiaActions.strikeAt(a,enemy,t) && DuelFlow.busy(a) && !QixiaActions.allowed(a),"flow-finisher-start");
        verify(!QixiaActions.strikeAt(b,enemy,t)&&!DuelFlow.busy(b),"flow-contested");
        QixiaActions.tick(a,t+11);
        verify(enemy.getHealth()==hp,"flow-no-early-damage");
        a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.APPLE));
        QixiaActions.tick(a,t+12);
        verify(!DuelFlow.busy(a)&&enemy.getHealth()==hp,"flow-swap-releases");
        verify(DuelFlow.begin(b,enemy,t),"flow-second-claim");
        b.setPos(1.5,215,15);QixiaActions.tick(b,t+4);
        verify(!DuelFlow.busy(b)&&enemy.getHealth()==hp,"flow-range-interrupt");
        stance(a,enemy);
        verify(DuelFlow.begin(a,enemy,t),"flow-reacquire");
        QixiaActions.cancel(a);
        verify(!DuelFlow.busy(a)&&DuelFlow.begin(a,enemy,t),"flow-logout-release");
        int before=QixiaPlayerData.objective(a,"S1",0);
        QixiaActions.tick(a,t+12);QixiaActions.tick(a,t+12);QixiaActions.tick(a,t+18);
        System.out.println("QA07-HIT "+hp+" -> "+enemy.getHealth()+" busy="+DuelFlow.busy(a)+" valid="+DuelFlow.eligible(a,enemy)+" id="+l.getEntity(enemy.getUUID()));
        verify(enemy.isDeadOrDying() && DuelFlow.busy(a),"flow-hit-and-recovery");
        verify(QixiaPlayerData.objective(a,"S1",0)==before+1 && QixiaPlayerData.objective(b,"S1",0)==0,"flow-chapter-credit-once");
        QixiaActions.tick(a,t+22);
        verify(!DuelFlow.busy(a)&&QixiaActions.allowed(a),"flow-recovery-end");
        enemy.discard();
        for(var variant:java.util.List.of(QixiaFoeVariant.HEI_XIAOHU,QixiaFoeVariant.ZHU_WUJIE,QixiaFoeVariant.NIU_XUANFENG,QixiaFoeVariant.QI_CAI_ZHU)){
            var mob=make(l,variant);var v=EntityType.COW.create(l);
            v.setPos(1.5,215,1.5);mob.setTarget(v);
            var dance=new BossDance();dance.tick(mob,l);
            verify(dance.charging() && dance.covers(v.position()),"dance-lock-"+variant);
            v.setPos(5.9,215,1.5);
            verify(!dance.covers(v.position()),"dance-dodge-"+variant);
            for(int i=0;i<22;i++){mob.tickCount++;dance.tick(mob,l);}
            verify(v.getHealth()==v.getMaxHealth() && dance.step()==1,"dance-no-tracking-"+variant);
            mob.setTarget(null);dance.tick(mob,l);
            verify(!dance.charging() && dance.step()==0,"dance-target-gone-"+variant);
        }
        var cow=EntityType.COW.create(l);cow.setPos(1.5,215,1.5);boss.setTarget(cow);
        var dance=new BossDance();dance.tick(boss,l);QixiaActions.pressure(boss,120);dance.tick(boss,l);
        verify(!dance.charging(),"dance-poise-interrupt");
        for(int phase=0;phase<3;phase++){
            var tiger=HeartTigerEntities.TYPE.get().create(l);
            tiger.setPos(1.5,215,3.5);
            var tag=new CompoundTag();tiger.addAdditionalSaveData(tag);tag.putInt("QiPhase",phase);tiger.readAdditionalSaveData(tag);
            var victim=EntityType.COW.create(l);victim.setPos(1.5,215,1.5);tiger.setTarget(victim);
            var phaseDance=new BossDance();phaseDance.tick(tiger,l);
            verify(phaseDance.charging() && phaseDance.covers(victim.position())==(phase!=2),"dance-phase-"+phase);
            if(phase==2)verify(phaseDance.covers(new Vec3(1.5,215,8.5)) && !phaseDance.covers(new Vec3(1.5,215,16.5)),"dance-inner-and-outer-safe");
            if(phase<2){
                tiger.hurt(l.damageSources().playerAttack(a),5000f);
                verify(tiger.isAlive() && tiger.healthFraction()>(phase==0?.65f:.32f),"dance-damage-gate-"+phase);
            }
        }
        int cards=0;
        for(var id:QixiaIdentity.values())for(var ch:QixiaChapters.of(id)){
            for(boolean end:new boolean[]{false,true}){
                if(BattleStory.verse(ch,id,end).isBlank())throw new AssertionError(ch.id());cards++;
            }
        }
        verify(cards==112,"story-56-open-close");
        QixiaActions.cancel(a);QixiaActions.cancel(b);
        var junior=Stage03ActionProbe.player(l,"River");
        var target=EntityType.ZOMBIE.create(l);
        target.setNoAi(true);target.setPos(junior.position().add(0,0,1.8));l.addFreshEntity(target);
        QixiaActions.classic(junior,QixiaIdentity.LANTU,"lantu_probe",1,()->{});
        QixiaActions.strikeAt(junior,target,t+9);
        verify(!QixiaActions.buffered(junior),"flow-no-early-buffer");
        QixiaActions.strikeAt(junior,target,t+10);
        verify(QixiaActions.buffered(junior),"flow-4tick-input");
        float hp0=target.getHealth();
        QixiaActions.tick(junior,t+14);
        verify(!QixiaActions.buffered(junior)&&target.getHealth()<hp0,"flow-buffer-plays-once");
        QixiaActions.classic(junior,QixiaIdentity.LANTU,"lantu_probe",1,()->{});
        QixiaActions.strikeAt(junior,target,t+11);target.setPos(2,215,16);
        QixiaActions.tick(junior,t+14);
        verify(!QixiaActions.buffered(junior) && QixiaActions.strikeStep(junior)==0,"flow-buffer-out-of-reach");
        QixiaActions.cancel(junior);target.discard();
        for(var grade:QixiaFoeGrade.values()){
            grade.apply(boss);
            verify(BossDance.power(boss,1.35f,3)<=15,"dance-bounded-"+grade.name());
        }
        var tiger=HeartTigerEntities.type().create(l);
        tiger.setPos(1.5,215,3.5);tiger.setNoAi(true);tiger.setPresiding(true);
        var stash=new CompoundTag();tiger.addAdditionalSaveData(stash);
        var seated=HeartTigerEntities.type().create(l);seated.readAdditionalSaveData(stash);
        verify(seated.isPresiding() && !seated.hurt(l.damageSources().playerAttack(a),128),"story-seated-reload");
        var oldPins=new java.util.HashSet<Long>(l.getForcedChunks());
        QixiaFoePosts.tick(l);
        verify(oldPins.equals(new java.util.HashSet<Long>(l.getForcedChunks())),"dance-no-distant-chunk-tickets");
    }
}
