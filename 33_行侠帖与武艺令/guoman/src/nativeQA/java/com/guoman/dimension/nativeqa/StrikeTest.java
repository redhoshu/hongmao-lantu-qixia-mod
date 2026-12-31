package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import java.util.*;

@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid="guoman")
public final class StrikeTest {
    private record Trial(EntityType<? extends Mob> type,SwordSchools.Strike move) {}
    private static final Map<LivingEntity,Lane> testing=new IdentityHashMap<>();
    private static final class Lane{
        Mob attacker, target;
        int count;double ground,peak;
        long begin,when;
        String source="";
    }
    @SubscribeEvent public static void impact(LivingDamageEvent.Post event) {
        Lane t=testing.get(event.getEntity());
        if(t==null || event.getSource().getEntity()!=t.attacker || event.getNewDamage()<=0)return;
        ++t.count;t.source=event.getSource().getClass().getSimpleName();
        t.when=t.target.level().getGameTime()-t.begin;
    }
    @GameTest(template="native_arena",timeoutTicks=1100)
    public static void strikeWindows(GameTestHelper h) {
        List<EntityType<? extends Mob>> types=new ArrayList<>();
        QixiaHeroEntities.types().values().forEach(o->types.add(o.get()));
        types.add(QixiaElder.TYPE.get());types.add(HeartTigerEntities.type());
        QixiaCastEntities.types().values().forEach(o->types.add(o.get()));
        QixiaFoeEntities.types().forEach((k,o)->{
            if(k!=QixiaFoeVariant.QI_CAI_ZHU && k!=QixiaFoeVariant.JU_MANG)types.add(o.get());
        });
        List<Trial> trials=new ArrayList<>();
        for(var type:types) {
            Mob sample=type.create(h.getLevel());
            for(var s:SwordSchools.strikes(sample))trials.add(new Trial(type,s));
        }
        for(var s:SwordSchools.all().get("daben_staff"))
            trials.add(new Trial(QixiaHeroEntities.type(QixiaIdentity.DABEN),s));
        if(Boolean.getBoolean("guoman.whiteQA")){
            trials.removeIf(trial->!trial.move().school().equals("bai_mao"));
            h.assertTrue(trials.size()==4,"Expected four White Cat attacks");
        }
        if(Boolean.getBoolean("guoman.artQA")){
            trials.removeIf(trial->ArtScore.match(trial.move())==null);
            h.assertTrue(trials.size()==9,"Expected nine film attacks");
        }
        int window=8+trials.stream().mapToInt(t->t.move().ticks()).max().orElseThrow()+5;
        var failures=new ArrayList<String>();
        h.onEachTick(()->{
            for(var lane:testing.values())lane.peak=Math.max(lane.peak,lane.attacker.getY()-lane.ground);
        });
        int lanes=9;
        for(int n=0;n<trials.size();n++) {
            Trial trial=trials.get(n);
            Lane lane=new Lane();
            int start=5+(n/lanes)*window;
            int x=3+6*(n%3),z=2+6*((n%lanes)/3);
            var action=trial.move();
            h.runAtTickTime(start,()->{
                for(int ix=x-1;ix<=x+1;ix++)for(int iz=z-1;iz<=z+3;iz++){
                    h.setBlock(ix,2,iz,net.minecraft.world.level.block.Blocks.STONE_BRICKS);
                    for(int y=3;y<7;y++)h.setBlock(ix,y,iz,net.minecraft.world.level.block.Blocks.AIR);
                }
                Mob a=h.spawn(trial.type(),x,3,z);
                lane.attacker=a;
                a.setPersistenceRequired();a.setInvulnerable(true);
                if(a instanceof QixiaFoeEntity f)QixiaFoeGear.equip(f);
                QixiaNpcLoadout.initial(a);
                if(action.school().equals("daben_staff"))
                    a.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.BENLEI_STAFF.get()));
                a.targetSelector.removeAllGoals(g->true);
                a.goalSelector.removeAllGoals(g->true);
                Mob t=h.spawn(EntityType.HUSK,x,3,z+2);
                t.setNoAi(true);
                if(t instanceof net.minecraft.world.entity.monster.Zombie zed)zed.setBaby(false);
                t.clearFire();t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);t.setHealth(500);
                t.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
                lane.target=t;
            });
            h.runAtTickTime(start+6,()->{
                var a=lane.attacker;var t=lane.target;
                var pos=h.absolutePos(new net.minecraft.core.BlockPos(x,3,z));
                a.goalSelector.removeAllGoals(g->true);a.targetSelector.removeAllGoals(g->true);
                a.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
                t.moveTo(a.getX(),a.getY(),a.getZ()+1.53,180,0);
                a.setDeltaMovement(Vec3.ZERO);a.setYRot(0);a.yHeadRot=a.yBodyRot=0;
                a.getNavigation().stop();a.setTarget(t);
                h.assertTrue(a.hasLineOfSight(t) && a.onGround(),"Blocked strike lane "+action.id());
                var patch=EpicFightCapabilities.getEntityPatch(a,EpicNpcPatches.Patch.class);
                lane.begin=a.level().getGameTime();lane.ground=a.getY();
                testing.put(t,lane);
                patch.playAnimationSynchronized(action.animation(),0);
            });
            h.runAtTickTime(start+window-3,()->{
                String key=action.id();
                var style=Qinggong.profile(action.motion());
                boolean pass=(style==null || lane.peak>=Math.min(style.height()*.56,1.12)) && lane.count==1 && lane.source.equals("EpicFightDamageSource")
                        && lane.when>=action.load() && lane.when<=action.load()+action.active()+4;
                System.out.println("[StrikeTest] "+(pass?"PASS ":"FAIL ")+key+" count="+lane.count
                        +" time="+lane.when+" load="+action.load()+" source="+lane.source+" peak="+lane.peak);
                if(!pass)failures.add(key);
                testing.remove(lane.target);
                lane.target.discard();lane.attacker.discard();
            });
        }
        h.runAtTickTime(8+((trials.size()+lanes-1)/lanes)*window,()->{
            System.out.println("[StrikeTest] passed="+(trials.size()-failures.size())+"/"+trials.size()+" failed="+failures);
            h.assertTrue(failures.isEmpty(),"Strikes missing, repeated, or mistimed "+failures.size());
            h.succeed();
        });
    }
}
