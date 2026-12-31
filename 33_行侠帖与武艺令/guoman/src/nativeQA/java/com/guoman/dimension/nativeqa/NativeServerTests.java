package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.*;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.entity.ai.goal.AnimatedAttackGoal;
import yesman.epicfight.world.entity.ai.goal.TargetChasingGoal;
import java.util.ArrayList;
import java.util.List;

@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class NativeServerTests {
    @GameTest(template="native_arena",timeoutTicks=160)
    public static void equippedPatches(GameTestHelper h) {
        var types=new ArrayList<EntityType<? extends PathfinderMob>>();
        QixiaHeroEntities.types().values().forEach(v->types.add(v.get()));
        QixiaCastEntities.types().values().forEach(v->types.add(v.get()));
        types.add(QixiaElder.TYPE.get());types.add(HeartTigerEntities.type());
        QixiaFoeEntities.types().forEach((role,v)->{
            if(role!=QixiaFoeVariant.JU_MANG && role!=QixiaFoeVariant.QI_CAI_ZHU)types.add(v.get());
        });
        var identities=new java.util.HashSet<String>();
        var registry=SwordSchools.all();
        h.assertTrue(registry.size()==31,"School count="+registry.size());
        int checked=0;
        for(var list: registry.values()) for(var strike:list){
            var atk=strike.animation().get();
            float expected=strike.ticks()/20f;
            h.assertTrue(Math.abs(atk.getTotalTime()-expected)<.01f, "Length "+strike.id()+" got "+atk.getTotalTime());
            var transforms=atk.getTransfroms();
            String wrist=strike.left()?"Tool_L":"Tool_R";
            h.assertTrue(transforms.containsKey(wrist) && transforms.get(wrist).getKeyframes().length>=8,
                    "Missing hand path "+strike.id());
            h.assertTrue(atk.phases.length==1,"Unexpected multi-hit "+strike.id());
            ++checked;
        }
        System.out.println("[NativeServer] PASS attack clips="+checked+" schools="+registry.size());
        List<PathfinderMob> actors=new ArrayList<>();
        for(var type:types) {
            var mob=h.spawn(type, 2+actors.size()%6*3,1,2+actors.size()/6*3);
            h.assertTrue(identities.add(SwordSchools.school(mob)),"Duplicate school "+SwordSchools.school(mob));
            h.assertTrue(SwordSchools.strikes(mob).size()>=2,"Need more strikes "+mob.getType());
            mob.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.MO_DAO.get()));
            actors.add(mob);
        }
        h.runAtTickTime(6,()->{
            for (var m:actors) {
                h.assertTrue(EpicFightCapabilities.getEntityPatch(m,EpicNpcPatches.Patch.class)!=null,
                        "No Epic Fight patch on "+m.getType());
                m.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.BENLEI_STAFF.get()));
            }
        });
        h.runAtTickTime(12,()->{
            for(var m:actors){
                h.assertTrue(SwordSchools.school(m).equals("daben_staff"),"Bad staff stance "+m.getType());
                var goals=m.goalSelector.getAvailableGoals();
                long attack=goals.stream().filter(g->g.getGoal() instanceof AnimatedAttackGoal<?>).count();
                long chase=goals.stream().filter(g->g.getGoal() instanceof TargetChasingGoal).count();
                h.assertTrue(attack==1 && chase==1,"Duplicate/missing EF goals "+m.getType()+" "+attack+"/"+chase);
                h.assertTrue(goals.stream().noneMatch(g->g.getGoal() instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal
                        && !(g.getGoal() instanceof TargetChasingGoal)),
                        "Vanilla damage goal "+m.getType());
            }
            System.out.println("[NativeServer] PASS humanoids="+actors.size()+" switched weapon / no duplicate EF goals");
            h.succeed();
        });
    }
}
