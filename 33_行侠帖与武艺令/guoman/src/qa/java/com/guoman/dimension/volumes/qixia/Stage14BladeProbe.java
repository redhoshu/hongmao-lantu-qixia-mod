package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerLevel;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage14BladeProbe {
    static void run(ServerLevel level){
        var bow=new ItemStack(QixiaFoeGear.FOE_BOW.get());
        verify(bow.getItem() instanceof BowItem b && b.getAllSupportedProjectiles().test(new ItemStack(Items.ARROW))
              && BladeSignal.typeOf(bow)==3 && BowItem.getPowerForTime(20)==1f,"blade14-bow-and-arrow");
        var colors=new java.util.HashSet<Integer>();
        int count=0;
        for(var id:QixiaIdentity.values()){
            var h=new ItemStack(QixiaItems.sword(id).get());
            colors.add(BladeSignal.color(h));
            for(var grade:QixiaWeaponGrades.Grade.values()){
                var s=new ItemStack(QixiaWeaponGrades.swordOf(id,grade).get());
                if(QixiaWeaponGrades.swordIdentity(s)!=id || BladeSignal.color(h)!=BladeSignal.color(s))
                    throw new AssertionError("sword family "+s);
                count++;
            }
        }
        verify(count==49 && colors.size()==7,"blade14-seven-families-42-plus-7-true");
        var h=Stage08Probe.mob(level,"hero_hongmao");
        var foe=Stage08Probe.mob(level,"lou_luo");
        foe.moveTo(h.getX(),h.getY(),h.getZ()+1.9,180,0);
        QixiaNpcLoadout.ensure(h);
        QixiaNpcCultivation.setLevel(h,1);QixiaNpcCultivation.setQi(h,30);
        h.setTarget(foe);
        for(int i=0;i<8;i++){h.tickCount++;QixiaNpcArts.tick(h,level);}
        verify(QixiaNpcArts.preparing(h)&&QixiaNpcCultivation.qi(h)==30,"blade14-readable-preparation");
        h.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        h.tickCount++;QixiaNpcArts.tick(h,level);
        verify(!QixiaNpcArts.preparing(h)&&QixiaNpcCultivation.qi(h)==30,"blade14-disarm-before-release");
    }
}
