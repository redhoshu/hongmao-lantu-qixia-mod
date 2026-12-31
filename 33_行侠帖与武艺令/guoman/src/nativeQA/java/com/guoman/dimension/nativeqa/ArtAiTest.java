package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.api.animation.types.AttackAnimation;
import java.util.*;

/** Keep one opponent per fighter. No forced attacks, no disabling the attack selector,
 * no scripted start times. Record genuine combat choice and the source of each hit. */
@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid="guoman")
public final class ArtAiTest {
    static final Map<LivingEntity,Lane> targets = new IdentityHashMap<>();
    static final class Lane {
        Mob hero,target;
        Vec3 base;
        String role;
        SwordSchools.Strike previous;
        int total,hitCount;
        double ground,range,peak;
        final Set<String> need=new LinkedHashSet<>(),started=new LinkedHashSet<>(),landed=new LinkedHashSet<>();
        final Map<String,Integer> counts=new LinkedHashMap<>();
        void tick(int tick){
            if(!hero.isAlive()||!target.isAlive())throw new IllegalStateException("Lane lost "+role);
            if(hero.getTarget()!=target)hero.setTarget(target);
            target.setHealth(target.getMaxHealth());
            if(target.position().distanceToSqr(base)>.125){
                target.setPos(base);target.setDeltaMovement(Vec3.ZERO);
            }
            var patch=EpicFightCapabilities.getEntityPatch(hero,EpicNpcPatches.Patch.class);
            var player=patch.getAnimator().getPlayerFor(null);
            var current=player!=null && player.getRealAnimation().get() instanceof AttackAnimation a
                    ? SwordSchools.find(a.getRegistryName()):null;
            if(current!=null && previous!=current) {
                range=hero.distanceTo(target);
                peak=0;total++;
                counts.merge(current.motion(),1,Integer::sum);
                if(ArtScore.match(current)!=null && started.add(current.motion()))
                    log("begin "+current.id()+" tick="+tick+" range="+range);
            }
            previous=current;
            peak=Math.max(peak,hero.getY()-ground);
        }
        void report(int tick){
            log("tick="+tick+" role="+role+" attacks="+total+" hits="+hitCount+" distance="+
                    hero.distanceTo(target)+" weapon="+hero.getMainHandItem()+" chosen="+counts+" landed="+landed);
        }
        void dispose(){hero.discard();target.discard();}
    }
    static void log(String s){System.out.println("[ArtAI] "+s);}
    @SubscribeEvent public static void hit(LivingDamageEvent.Post e){
        var lane=targets.get(e.getEntity());
        if(lane==null || e.getSource().getEntity()!=lane.hero || e.getNewDamage()<=0 ||
                !(e.getSource() instanceof EpicFightDamageSource src))return;
        lane.hitCount++;
        var s=SwordSchools.find(src.getAnimation().get().getRegistryName());
        if(s!=null && lane.need.contains(s.motion()) && lane.landed.add(s.motion()))
            log("contact "+s.id()+" peak="+lane.peak+" damage="+e.getNewDamage());
    }
    @GameTest(template="native_arena",timeoutTicks=2480)
    public static void naturalSeven(GameTestHelper h){
        targets.clear();
        int unit=0;
        for(var id:QixiaIdentity.values()){
            var lane=new Lane();
            lane.role=id.id();
            for(var t:ArtScore.all())if(t.owner().equals(lane.role)&&!t.clip().isEmpty())lane.need.add(t.clip());
            if(lane.need.isEmpty())continue;
            int x=3+6*(unit%3),z=1+6*(unit/3);unit++;
            for(int a=x-2;a<=x+2;a++)for(int b=z-1;b<=z+4;b++){
                h.setBlock(a,2,b,Blocks.STONE_BRICKS);
                for(int y=3;y<=9;y++)h.setBlock(a,y,b,Blocks.AIR);
            }
            var m=h.spawn(QixiaHeroEntities.type(id),x,3,z);
            QixiaNpcLoadout.initial(m);
            m.setPersistenceRequired();m.targetSelector.removeAllGoals(g->true);
            var b=h.spawn(EntityType.HUSK,x,3,z+3);
            b.setNoAi(true);b.setBaby(false);b.setPersistenceRequired();b.clearFire();
            b.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            b.setHealth(500);
            b.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            lane.hero=m;lane.target=b;lane.base=b.position();lane.ground=m.getY();
            targets.put(b,lane);
        }
        h.assertTrue(unit==7,"Expected seven actors");
        class Probe {
            int tick;boolean done;
            void check(){
                if(done||++tick<5)return;
                boolean pass=true;
                for(var l:targets.values()){
                    l.tick(tick);
                    if(!l.started.containsAll(l.need)||!l.landed.containsAll(l.need))pass=false;
                }
                if(tick==80 || tick%400==0 || pass)for(var l:targets.values())l.report(tick);
                if(pass||tick>=2400){
                    done=true;
                    for(var l:targets.values())l.dispose();
                    targets.clear();
                    h.assertTrue(pass,"Missing naturally selected seven-arts attacks");
                    log("PASS 7 roles / 9 natural choices and damage sources, "+tick+" ticks");
                    h.succeed();
                }
            }
        }
        h.onEachTick(new Probe()::check);
    }
    @GameTest(template="native_arena",timeoutTicks=112)
    public static void supportedStep(GameTestHelper h) {
        var heroes=new Mob[3];var opponents=new Mob[3];
        double[] origin=new double[3],height=new double[3],furthest=new double[3];
        for(int i=0;i<3;i++){
            int x=3+6*i;
            for(int dx=-2;dx<=2;dx++)for(int z=4;z<=10;z++){
                h.setBlock(x+dx,2,z,i==2&&z<6?Blocks.AIR:Blocks.STONE_BRICKS);
                for(int y=3;y<=9;y++)h.setBlock(x+dx,y,z,i==1&&z==5?Blocks.STONE:Blocks.AIR);
            }
            var a=h.spawn(QixiaHeroEntities.type(QixiaIdentity.HONGMAO),x,3,6);
            var b=h.spawn(EntityType.HUSK,x,3,8);
            QixiaNpcLoadout.initial(a);a.setPersistenceRequired();a.setInvulnerable(true);
            a.targetSelector.removeAllGoals(g->true);a.goalSelector.removeAllGoals(g->true);
            b.setNoAi(true);b.setBaby(false);b.setPersistenceRequired();b.setInvulnerable(true);
            heroes[i]=a;opponents[i]=b;
        }
        h.runAtTickTime(7,()->{
            for(int i=0;i<3;i++){
                var a=heroes[i];var b=opponents[i];
                var p=h.absolutePos(new net.minecraft.core.BlockPos(3+6*i,3,6));
                a.goalSelector.removeAllGoals(g->true);
                a.moveTo(p.getX()+.5,p.getY(),p.getZ()+.37,0,0);
                a.yBodyRot=a.yHeadRot=0;
                b.moveTo(a.getX(),a.getY(),a.getZ()+.82,180,0);
                a.getNavigation().stop();a.setDeltaMovement(Vec3.ZERO);a.setTarget(b);
                origin[i]=a.getZ();height[i]=a.getY();
                h.assertTrue(a.onGround()&&a.hasLineOfSight(b),"Footing for approach "+i);
                var move=SwordSchools.strikes(a).stream().filter(s->s.motion().equals("sun_pierce")).findFirst().orElseThrow();
                EpicFightCapabilities.getEntityPatch(a,EpicNpcPatches.Patch.class).playAnimationSynchronized(move.animation(),0);
            }
        });
        h.onEachTick(()->{
            for(int i=0;i<3;i++)if(height[i]!=0){
                var a=heroes[i];
                furthest[i]=Math.max(furthest[i],origin[i]-a.getZ());
                h.assertTrue(!a.isNoGravity()&&a.level().noCollision(a,a.getBoundingBox().deflate(.018)),"Terrain intersection "+i);
            }
        });
        h.runAtTickTime(74,()->{
            log("retreat clear / wall / ledge = "+Arrays.toString(furthest));
            h.assertTrue(furthest[0]>.30&&furthest[0]<.57&&furthest[1]<.06&&furthest[2]<.06,"Retreat clearance");
            for(int i=0;i<3;i++){
                h.assertTrue(heroes[i].onGround()&&Math.abs(heroes[i].getY()-height[i])<.05,"Landed at "+i);
                heroes[i].discard();opponents[i].discard();
            }
            log("PASS supported retreat and landing");
            h.succeed();
        });
    }
}
