package com.guoman.dimension.volumes.qixia;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import static net.minecraft.world.InteractionHand.*;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage15ReverseProbe {
    static void run(ServerLevel w){
        var hidden=EntityType.ZOMBIE.create(w);
        var p=new FakePlayer(w,new GameProfile(java.util.UUID.randomUUID(),"ReverseTest")){
            @Override public boolean hasLineOfSight(net.minecraft.world.entity.Entity to){
                return to!=hidden && super.hasLineOfSight(to);
            }
        };
        p.moveTo(9.5,w.getMaxBuildHeight()-25,8.5,0,0);
        for(var grade:QixiaWeaponGrades.Grade.values()){
            p.setItemInHand(OFF_HAND,new ItemStack(QixiaWeaponGrades.swordOf(QixiaIdentity.SHALI,grade).get()));
            verify(ReverseSword.equipped(p),"reverse15-variant-"+grade);
        }
        QixiaQi.set(p,20);
        verify(!ReverseSword.start(p)&&QixiaQi.get(p)==20,"reverse15-learn-first");
        p.getPersistentData().putBoolean(ReverseSword.LEARNED,true);
        p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK));
        var blocked=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(p,OFF_HAND);
        ReverseSword.use(blocked);
        verify(!blocked.isCanceled() && !ReverseSword.start(p),"reverse15-free-main");
        p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
        QixiaQi.set(p,11);
        verify(!ReverseSword.start(p),"reverse15-cost");
        QixiaQi.set(p,20);
        var a=EntityType.ZOMBIE.create(w);var b=EntityType.ZOMBIE.create(w);
        var far=EntityType.ZOMBIE.create(w);var safe=EntityType.COW.create(w);
        var list=java.util.List.of(a,b,far,safe,hidden);
        try{
            hidden.moveTo(p.getX()-1,p.getY(),p.getZ()+1.5);
            a.moveTo(p.getX(),p.getY(),p.getZ()+2);
            b.moveTo(p.getX(),p.getY(),p.getZ()-2);
            far.moveTo(p.getX(),p.getY(),p.getZ()+5);
            safe.moveTo(p.getX()+1,p.getY(),p.getZ()+2);
            for(var m:list)w.addFreshEntity(m);
            float health=a.getHealth(),cow=safe.getHealth();
            var use=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(p,OFF_HAND);
            ReverseSword.use(use);
            verify(use.isCanceled()&&QixiaQi.get(p)==8&&a.getHealth()==health,"reverse15-windup-once");
            for(int i=0;i<5;i++){p.tickCount++;ReverseSword.advance(p);}
            verify(hidden.getHealth()==health,"reverse15-line-of-sight");
            verify(a.getHealth()<health&&b.getHealth()==health&&far.getHealth()==health&&safe.getHealth()==cow,"reverse15-enemy-cone");
            p.setItemInHand(OFF_HAND,new ItemStack(QixiaItems.sword(QixiaIdentity.SHALI).get()));
            QixiaQi.set(p,45);
            verify(!ReverseSword.start(p)&&QixiaQi.get(p)==45,"reverse15-shared-cooldown");
        }finally{list.forEach(m->m.discard());}
    }
}
