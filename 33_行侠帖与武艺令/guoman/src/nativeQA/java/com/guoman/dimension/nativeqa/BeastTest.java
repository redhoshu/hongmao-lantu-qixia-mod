package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.boss.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class BeastTest {
    @GameTest(template="native_arena",timeoutTicks=150)
    public static void serpent(GameTestHelper h) { check(h,QixiaFoeVariant.JU_MANG); }
    @GameTest(template="native_arena",timeoutTicks=150)
    public static void spider(GameTestHelper h) { check(h,QixiaFoeVariant.QI_CAI_ZHU); }

    private static void check(GameTestHelper h,QixiaFoeVariant kind) {
        for(int x=2;x<15;x++)for(int z=3;z<14;z++){
            h.setBlock(x,2,z,Blocks.STONE_BRICKS);
            for(int y=3;y<=6;y++)h.setBlock(x,y,z,Blocks.AIR);
        }
        var mob=h.spawn(QixiaFoeEntities.types().get(kind).get(),8,3,7);
        var target=h.spawn(EntityType.HUSK,8,3,9);
        mob.goalSelector.removeAllGoals(g->!(g instanceof BeastStrikeGoal));
        mob.targetSelector.removeAllGoals(g->true);
        target.setNoAi(true);target.setBaby(false);
        target.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);target.setHealth(200);
        var pos=h.absolutePos(new BlockPos(8,3,7));
        boolean snake=kind==QixiaFoeVariant.JU_MANG;
        var first=snake?BeastStrikeGoal.Attack.BITE:BeastStrikeGoal.Attack.FANG;
        var second=snake?BeastStrikeGoal.Attack.COIL:BeastStrikeGoal.Attack.POUNCE;
        class Tracker{
            float hp=200; int hits; boolean moved,done;
            void run(){
                if(done)return;
                long stamp=mob.beastMotion();
                var act=BeastStrikeGoal.Attack.decode(stamp);
                long t=mob.level().getGameTime()-(stamp>>>3);
                if(target.getHealth()<hp){
                    hp=target.getHealth();++hits;
                    h.assertTrue(hits==1 && act==first && t>=first.wind && t<=first.wind+1,
                        kind+" unexpected hit "+act+" at "+t);
                    System.out.println("[BeastTest] "+kind+" hit "+act+" t="+t+" wind="+first.wind);
                }
                if(act!=second)return;
                h.assertTrue(hits==1,kind+" failed first attack");
                if(t>=second.wind-3 && !moved){
                    // Sidestep, staying within reach. Uncommitted re-aim would still connect.
                    target.moveTo(mob.getX()+2.15,mob.getY(),mob.getZ()-.6,0,0);
                    target.setDeltaMovement(Vec3.ZERO);moved=true;
                }
                if(t>=second.wind+7){
                    h.assertTrue(moved && hits==1 && hp==target.getHealth(),kind+" no evasion");
                    System.out.println("[BeastTest] PASS "+kind+" sidestep="+act+" hits="+hits);
                    done=true;mob.discard();target.discard();h.succeed();
                }
            }
        }
        var tracker=new Tracker();
        h.runAtTickTime(4,()->{
            mob.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
            target.moveTo(mob.getX(),mob.getY(),mob.getZ()+2.06,180,0);
            mob.setTarget(target);
        });
        for(int i=5;i<143;i++)h.runAtTickTime(i,tracker::run);
    }
}
