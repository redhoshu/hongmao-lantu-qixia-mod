package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import java.util.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.entity.ai.goal.AnimatedAttackGoal;
import yesman.epicfight.api.animation.types.AttackAnimation;

/** A pinned sparring lane. Attack selection and execution are exclusively the real goal. */
@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class ChoiceTest {
    @GameTest(template="native_arena",timeoutTicks=900)
    public static void autonomous(GameTestHelper h){
        List<EntityType<? extends Mob>> types=new ArrayList<>();
        QixiaHeroEntities.types().values().forEach(o->types.add(o.get()));
        types.add(QixiaElder.TYPE.get());types.add(HeartTigerEntities.type());
        QixiaCastEntities.types().values().forEach(o->types.add(o.get()));
        QixiaFoeEntities.types().forEach((k,o)->{
            if(k!=QixiaFoeVariant.QI_CAI_ZHU && k!=QixiaFoeVariant.JU_MANG)types.add(o.get());
        });
        types.add(QixiaHeroEntities.type(QixiaIdentity.DABEN));
        List<String> failures=new ArrayList<>();
        int lanes=9,span=192;
        for(int n=0;n<types.size();n++){
            int x=3+6*(n%3),z=2+6*((n%lanes)/3);
            int begin=4+(n/lanes)*span;
            var type=types.get(n);
            boolean pole=n==types.size()-1;
            class Lane {
                Mob a,b;
                String school, last="";
                int lastTick=-9999;
                final List<String> moves=new ArrayList<>();
                void spawn(){
                    for(int ix=x-1;ix<=x+1;ix++)for(int iz=z-1;iz<=z+3;iz++){
                        h.setBlock(ix,2,iz,Blocks.STONE_BRICKS);
                        for(int y=3;y<7;y++)h.setBlock(ix,y,iz,Blocks.AIR);
                    }
                    a=h.spawn(type,x,3,z);
                    a.setPersistenceRequired();a.setInvulnerable(true);
                    if(a instanceof QixiaFoeEntity f)QixiaFoeGear.equip(f);
                    QixiaNpcLoadout.initial(a);
                    if(pole)a.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.BENLEI_STAFF.get()));
                    var t=h.spawn(EntityType.HUSK,x,3,z+2);
                    t.setNoAi(true);t.setBaby(false);t.clearFire();
                    t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);t.setHealth(1000);
                    t.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
                    b=t;school=SwordSchools.school(a);
                    a.goalSelector.removeAllGoals(g->!(g instanceof AnimatedAttackGoal<?>));
                    a.targetSelector.removeAllGoals(g->true);
                }
                void tick(){
                    var pos=h.absolutePos(new net.minecraft.core.BlockPos(x,3,z));
                    a.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
                    b.moveTo(a.getX(),a.getY(),a.getZ()+1.50,180,0);
                    a.yBodyRot=a.yHeadRot=0;a.setDeltaMovement(Vec3.ZERO);b.setDeltaMovement(Vec3.ZERO);
                    if(a.getTarget()!=b)a.setTarget(b);
                    var patch=EpicFightCapabilities.getEntityPatch(a,EpicNpcPatches.Patch.class);
                    var anim=patch.getAnimator().getPlayerFor(null).getRealAnimation().get();
                    if(!(anim instanceof AttackAnimation))return;
                    String id=anim.getRegistryName().toString();
                    if(id.equals(last) && a.tickCount-lastTick<=2){lastTick=a.tickCount;return;}
                    if(!id.startsWith("guoman:qixia/"+school+"/"))failures.add(school+" used "+id);
                    last=id;lastTick=a.tickCount;moves.add(id.substring(id.lastIndexOf('/')+1));
                }
                void finish(){
                    boolean good=new HashSet<>(moves).size()>=2 && b.getHealth()<1000;
                    for(int j=1;j<moves.size();j++)if(moves.get(j).equals(moves.get(j-1)))good=false;
                    System.out.println("[ChoiceTest] "+(good?"PASS ":"FAIL ")+school+" "+moves+" hp="+b.getHealth());
                    if(!good)failures.add(school);
                    a.discard();b.discard();
                }
            }
            var lane=new Lane();
            h.runAtTickTime(begin,lane::spawn);
            for(int tick=6;tick<span-4;tick++)h.runAtTickTime(begin+tick,lane::tick);
            h.runAtTickTime(begin+span-3,lane::finish);
        }
        h.runAtTickTime(8+span*((types.size()+lanes-1)/lanes),()->{
            System.out.println("[ChoiceTest] checked="+types.size()+" failures="+failures);
            h.assertTrue(failures.isEmpty(),"AI move selection "+failures);h.succeed();
        });
    }
}
