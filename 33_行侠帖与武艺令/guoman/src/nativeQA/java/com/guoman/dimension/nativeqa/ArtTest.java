package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import java.util.*;

@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class ArtTest{
    @GameTest(template="native_arena",timeoutTicks=30)
    public static void artFrames(GameTestHelper h){
        int poses=0,clips=0,layers=0;
        var kinds=new HashSet<String>();
        for(var t:ArtScore.all()){
            poses+=t.poses().length;
            for(var l:t.layers()){
                layers++;kinds.add(l.shape());
                h.assertTrue(t.cue(t.cueName(l))==l,"Ambiguous cue "+t.key()+" "+t.cueName(l));
                h.assertTrue(l.strength(l.on())==0&&l.strength(l.off())==0&&l.strength(l.rise())>0,"Envelope "+l.shape());
            }
            if(t.clip().isEmpty())continue;
            var strike=SwordSchools.all().get(t.owner()).stream().filter(s->ArtScore.match(s)==t).findFirst().orElseThrow();
            h.assertTrue(Qinggong.profile(t.clip())!=null && strike.ticks()==t.ticks(),"Movement "+t.key());
            float last=-1;
            for(int i=0;i<=40*t.ticks();i++){
                float at=i/40f,f=t.frame(at);
                h.assertTrue(f>=last && f>=t.first() && f<=t.last(),"Clock "+t.key());
                h.assertTrue(t.liveHeight(at)>=0&&t.liveHeight(at)<=1.001,"Height "+t.key());
                last=f;
            }
            h.assertTrue(t.liveHeight(0)==0&&t.liveHeight(t.load())==0,"Land "+t.key());
            clips++;
        }
        for(int f=0;f<1478;f++){
            var main=ArtScore.primary(f);
            h.assertTrue(main!=null && main.contains(f),"Gap at frame "+f);
            for(var t:ArtScore.all()){
                if(!t.contains(f))continue;
                var s=t.sample(f);
                for(int k=0;k<6;k++)h.assertTrue(Float.isFinite(s.hand(true,k))&&Float.isFinite(s.hand(false,k)),"Wrist "+f);
            }
        }
        h.assertTrue(poses==307 && clips==9 && kinds.size()==35,"Broken score");
        System.out.println("[ArtTest] PASS 1478 frames, "+poses+" poses, "+clips+" live attacks, "+layers+" layers, "+kinds.size()+" shapes");
        h.succeed();
    }
    @GameTest(template="native_arena",timeoutTicks=100)
    public static void artHeadroom(GameTestHelper h){
        for(int x=3;x<=15;x++)for(int z=3;z<=7;z++){
            h.setBlock(x,2,z,Blocks.STONE_BRICKS);
            for(int y=3;y<=9;y++)h.setBlock(x,y,z,Blocks.AIR);
            if(x<8)h.setBlock(x,5,z,Blocks.STONE);
            else if(x<=12)h.setBlock(x,6,z,Blocks.STONE_SLAB);
        }
        var actors=new ArrayList<net.minecraft.world.entity.Mob>();
        for(int x:new int[]{5,10,14}){
            var a=h.spawn(QixiaHeroEntities.type(QixiaIdentity.HONGMAO),x,3,5);
            a.targetSelector.removeAllGoals(g->true);a.goalSelector.removeAllGoals(g->true);
            a.setPersistenceRequired();QixiaNpcLoadout.initial(a);actors.add(a);
        }
        double[] peak={0,0,0},base={0,0,0};
        h.runAtTickTime(6,()->{
            for(int i=0;i<actors.size();i++){
                var a=actors.get(i);base[i]=a.getY();
                var attack=SwordSchools.strikes(a).stream().filter(s->s.motion().equals("sun_pierce")).findFirst().orElseThrow();
                EpicFightCapabilities.getEntityPatch(a,EpicNpcPatches.Patch.class).playAnimationSynchronized(attack.animation(),0);
            }
        });
        h.onEachTick(()->{
            for(int i=0;i<actors.size();i++){
                var a=actors.get(i);
                if(base[i]==0)continue;
                peak[i]=Math.max(peak[i],a.getY()-base[i]);
                h.assertTrue(!a.isNoGravity()&&a.level().noCollision(a,a.getBoundingBox().deflate(.02)),"Ceiling overlap");
            }
        });
        h.runAtTickTime(80,()->{
            h.assertTrue(peak[0]<.25&&peak[1]>.45&&peak[1]<1.35&&peak[2]>2.2,"Ceiling "+Arrays.toString(peak));
            for(int i=0;i<3;i++)h.assertTrue(actors.get(i).onGround()&&Math.abs(actors.get(i).getY()-base[i])<.05,"Grounded");
            System.out.println("[ArtTest] PASS low / slab / clear = "+Arrays.toString(peak));
            h.succeed();
        });
    }
}
