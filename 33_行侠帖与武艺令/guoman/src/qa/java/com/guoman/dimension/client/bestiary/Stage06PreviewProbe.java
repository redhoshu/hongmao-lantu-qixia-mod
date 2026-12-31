package com.guoman.dimension.client.bestiary;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import com.guoman.dimension.volumes.qixia.bestiary.FieldIndex;
public final class Stage06PreviewProbe {
    public static void verify(ClientLevel level) {
        int models=0,cycles=0;
        for(var row:FieldIndex.all()){
            // The final field guide is intentionally limited to Qixia content.
            // Vanilla and external-mod rows must never enter the client pose
            // preview either.
            if(row.item())continue;
            var key=row.key();
            if(!key.getNamespace().equals("guoman"))
                throw new AssertionError("external field-guide row "+row.id());
            var type=BuiltInRegistries.ENTITY_TYPE.get(key);
            String id=key.getPath();
            for(var action:FieldPoses.actions(id,false)){
                if(!(type.create(level) instanceof LivingEntity mob))throw new AssertionError(id);
                FieldPoses.setup(mob,id);
                for(int t=1;t<=30;t++)FieldPoses.apply(mob,action,t);
                if(mob.tickCount!=30 || mob.isAddedToLevel())throw new AssertionError("detached "+id);
                if(action==FieldPoses.Action.FLOWER && ((net.minecraft.world.entity.animal.IronGolem)mob).getOfferFlowerTick()<=0)throw new AssertionError("flower");
                cycles++;
            }
            models++;
        }
        if(models<30 || cycles<models)throw new AssertionError("qixia "+models+"/"+cycles);
        System.out.println("QA06-PASS qixia-poses-"+models+"-samples-"+cycles+"-cycles");
    }
}
