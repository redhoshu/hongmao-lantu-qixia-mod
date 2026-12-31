package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class AscentTest {
    @GameTest(template="native_arena",timeoutTicks=75)
    public static void ceilingFallback(GameTestHelper h){
        for(int x=3;x<=15;x++)for(int z=3;z<=7;z++){
            h.setBlock(x,2,z,Blocks.STONE_BRICKS);
            for(int y=3;y<=7;y++)h.setBlock(x,y,z,Blocks.AIR);
            if(x<8)h.setBlock(x,5,z,Blocks.STONE);
            if(x>=8&&x<=12)h.setBlock(x,6,z,Blocks.STONE_SLAB);
        }
        var actors=new java.util.ArrayList<net.minecraft.world.entity.Mob>();
        for(int x:new int[]{5,10,14}){
            var mob=h.spawn(QixiaHeroEntities.type(QixiaIdentity.HONGMAO),x,3,5);
            mob.targetSelector.removeAllGoals(g->true);mob.goalSelector.removeAllGoals(g->true);
            mob.setPersistenceRequired();QixiaNpcLoadout.initial(mob);actors.add(mob);
        }
        double[] highest={0,0,0},base={0,0,0};
        h.runAtTickTime(6,()->{
            for(int i=0;i<actors.size();i++){
                var a=actors.get(i);
                base[i]=a.getY();
                var attack=SwordSchools.strikes(a).stream().filter(s->s.motion().equals("fire_wheel")).findFirst().orElseThrow();
                var patch=EpicFightCapabilities.getEntityPatch(a,EpicNpcPatches.Patch.class);
                patch.playAnimationSynchronized(attack.animation(),0);
            }
        });
        h.onEachTick(()->{
            for(int i=0;i<actors.size();i++){
                var a=actors.get(i);
                if(base[i]==0)continue;
                highest[i]=Math.max(highest[i],a.getY()-base[i]);
                h.assertTrue(!a.isNoGravity() && a.level().noCollision(a,a.getBoundingBox().deflate(.02)),
                        "Air action clipped into a ceiling or suspended gravity");
            }
        });
        h.runAtTickTime(59,()->{
            System.out.println("[AscentTest] low / slab / clear = "+java.util.Arrays.toString(highest));
            h.assertTrue(highest[0]<.24 && highest[1]>.45 && highest[1]<1.35 && highest[2]>1.98,
                    "Ceiling should clamp the actual hitbox elevation");
            for(int i=0;i<actors.size();i++)h.assertTrue(actors.get(i).onGround()
                    && Math.abs(actors.get(i).getY()-base[i])<.05,"grounded recovery");
            h.succeed();
        });
    }
    @GameTest(template="native_arena",timeoutTicks=40)
    public static void ascentCoverage(GameTestHelper h){
        int count=0;
        for(var id:com.guoman.dimension.volumes.qixia.QixiaIdentity.values()){
            for(var grade:com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.Grade.values()){
                var sword=new net.minecraft.world.item.ItemStack(com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.swordOf(id,grade).get());
                h.assertTrue(com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.swordIdentity(sword)==id,"Skill path mismatch "+id+" "+grade);
                count++;
            }
        }
        h.assertTrue(count==49,"Missing a graded blade");
        System.out.println("[AscentTest] graded blades="+count);
        int lifted=0;
        for(var art:QixiaArtBook.all()){
            var motion=PlayerAscents.move(art.id());
            if(motion.isEmpty())continue;
            h.assertTrue(!art.passive() && Qinggong.profile(motion)!=null,"Invalid art "+art.id());
            lifted++;
        }
        h.assertTrue(lifted>=20 && !SolarCast.supports("huowu.xinfa")
                && PlayerAscents.move("yuhua.doudou_ult").isEmpty() && PlayerAscents.move("bingpo.taijifengyin").isEmpty()
                && !PlayerAscents.move("changhong.feilongzaitian").isEmpty()
                && !PlayerAscents.move("qingguang.yingjichangkong").isEmpty(),"Missing or intrusive ascent mapping");
        System.out.println("[AscentTest] learned aerial arts="+lifted);
        h.succeed();
    }
}