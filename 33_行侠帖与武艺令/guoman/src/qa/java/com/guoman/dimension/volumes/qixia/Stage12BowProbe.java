package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.boss.QixiaFoeBolt;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeSquadGoals.Archer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

/** Exercise the production goal and inspect actual spawned bolts, with no client dependencies. */
public final class Stage12BowProbe {
    private static java.util.List<QixiaFoeBolt> bolts(ServerLevel level,QixiaFoeEntity shooter){
        return level.getEntitiesOfClass(QixiaFoeBolt.class,shooter.getBoundingBox().inflate(3),
                e->e.getOwner()==shooter && e.kind()==QixiaFoeBolt.Kind.ARROW);
    }

    public static void run(ServerLevel level){
        var archer=(QixiaFoeEntity)Stage08Probe.mob(level,"gong_shou");
        var target=Stage08Probe.mob(level,"hero_hongmao");
        var ai=new Archer(archer);
        QixiaFoeGear.equip(archer);
        var bow=archer.getMainHandItem();
        target.setPos(archer.position().add(0,0,6));
        archer.setTarget(target);
        try{
            verify(ai.canUse() && ai.requiresUpdateEveryTick(),"bow-ready");
            ai.start();
            for(int i=0;i<7;i++)ai.tick();
            verify(Archer.age(archer.bowSample())==7,"bow-draw-sync");
            archer.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            ai.tick();
            verify(archer.bowSample()==0 && !ai.canUse() && bolts(level,archer).isEmpty(),"bow-disarm-cancels");
            archer.setItemSlot(EquipmentSlot.OFFHAND,bow);
            ai.tick();
            verify(Archer.age(archer.bowSample())==1,"bow-offhand");
            target.setPos(archer.position().add(0,0,1));
            ai.tick();
            verify(archer.bowSample()==0 && !ai.canUse(),"bow-melee-handoff");
            target.setPos(archer.position().add(0,0,6));
            archer.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
            archer.setItemSlot(EquipmentSlot.MAINHAND,bow);
            archer.setLeftHanded(true);
            for(int i=0;i<Archer.DRAW;i++)ai.tick();
            verify(Archer.age(archer.bowSample())==Archer.DRAW && bolts(level,archer).isEmpty(),"bow-hold-no-early-shot");
            ai.tick();
            var arrows=bolts(level,archer);
            verify(Archer.age(archer.bowSample())==Archer.DRAW+1 && arrows.size()==1,"bow-release-once");
            var arrow=arrows.getFirst();
            var direction=arrow.getDeltaMovement().normalize();
            double heading=Math.toRadians(Archer.yaw(archer.bowSample()));
            double pitch=Math.toRadians(Archer.pitch(archer.bowSample()));
            verify(arrow.getX()<archer.getX() && arrow.getZ()>archer.getZ() && direction.z>.98
                    && Math.abs(direction.x+Math.sin(heading)*Math.cos(pitch))<.002
                    && Math.abs(direction.y-Math.sin(pitch))<.002,"bow-left-hand-trajectory");
            for(int i=0;i<Archer.RECOVERY+3;i++)ai.tick();
            verify(archer.bowSample()==0 && bolts(level,archer).size()==1 && !archer.swinging,"bow-recovery-no-melee");
        }finally{
            ai.stop();
            for(var bolt:bolts(level,archer))bolt.discard();
            target.discard();
            archer.discard();
        }
    }
}
