package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.epic.FireDuel;
import com.guoman.dimension.volumes.qixia.epic.FireCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

@net.neoforged.fml.common.EventBusSubscriber(modid="guoman")
@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class FireDuelTest {
    private static final java.util.Map<QixiaElder,java.util.List<String>> monitor=new java.util.LinkedHashMap<>();
    @net.neoforged.bus.api.SubscribeEvent
    public static void record(net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition event){
        if(monitor.isEmpty()||event.getSound()==null)return;
        String path=event.getSound().value().getLocation().toString();
        if(!path.startsWith("guoman:huowu.live_"))return;
        for(var entry:monitor.entrySet()){
            var cat=entry.getKey();
            if(cat.level()!=event.getLevel()||!FireDuel.active(cat)||cat.distanceToSqr(event.getPosition())>155)continue;
            long n=cat.level().getGameTime()+1-cat.fireClock();
            entry.getValue().add(n+"/"+path.substring(path.lastIndexOf("live_")+5));
        }
    }
    private static void park(GameTestHelper h,Mob a,Mob b){
        a.getNavigation().stop();
        a.setTarget(b);
        a.setAggressive(true);
    }
    @GameTest(template="native_arena",timeoutTicks=30)
    public static void storm_pose_timing(GameTestHelper h){
        float previous=0;
        for(int i=0;i<=198*40;i++){
            float age=i/40f;
            float pose=FireDuel.poseFrame(age);
            if(!Float.isFinite(pose) || pose<previous || pose<548 || pose>2583){
                h.fail("bad retime at "+age+" -> "+pose);return;
            }
            previous=pose;
        }
        int[] keys={4,578,36,668,46,950,67,985,70,1053,86,1082,102,1428,121,1526,
                135,1902,145,1921,155,1962,169,2285,198,2583};
        for(int i=0;i<keys.length;i+=2)if(FireDuel.poseFrame(keys[i])!=keys[i+1]){
            h.fail("lost pose key "+keys[i]);return;
        }
        if(FireDuel.IMPACT!=169||FireDuel.END!=198||FireDuel.frame(121)!=1526||FireDuel.frame(169)!=2285){
            h.fail("weather or impact drift");return;
        }
        System.out.println("[FireTest] PASS 7921 monotone samples, 13 keys, storm + contact synchronized");
        h.succeed();
    }
    @GameTest(template="native_arena",batch="fire_ceiling",timeoutTicks=200)
    public static void storm_low_roof(GameTestHelper h){
        for(int x=1;x<=14;x++)for(int z=2;z<=14;z++){
            h.setBlock(x,2,z,Blocks.STONE_BRICKS);
            for(int y=3;y<=5;y++)h.setBlock(x,y,z,Blocks.AIR);
            h.setBlock(x,6,z,Blocks.STONE_BRICKS);
        }
        var cat=h.spawn(QixiaElder.TYPE.get(),5,3,8);
        var tiger=h.spawn(HeartTigerEntities.type(),11,3,8);
        for(Mob m:new Mob[]{cat,tiger}){
            QixiaNpcLoadout.initial(m);m.setPersistenceRequired();
            m.targetSelector.removeAllGoals(g->true);
        }
        double base=cat.getY(),roof=base+3;
        class Probe {
            double peak;
            int ticks;
            boolean done;
            void check(){
                if(done)return;
                if(++ticks>176){h.fail("did not complete limited lift");done=true;return;}
                if(!FireDuel.active(cat)){park(h,cat,tiger);park(h,tiger,cat);return;}
                int t=(int)(h.getLevel().getGameTime()+1-cat.fireClock());
                peak=Math.max(peak,cat.getY()-base);
                if(cat.getBoundingBox().maxY>roof+.001 || tiger.getBoundingBox().maxY>roof+.001){
                    h.fail("duel entered roof at "+t);done=true;return;
                }
                if(t<88)return;
                done=true;
                if(peak<.16 || peak>1.3){h.fail("lift unbounded or missing "+peak);return;}
                cat.discard();tiger.discard();
                System.out.println("[FireTest] PASS 3-block roof, limited height="+peak);
                h.succeed();
            }
        }
        var probe=new Probe();h.onEachTick(probe::check);
    }
    @GameTest(template="native_arena",timeoutTicks=310)
    public static void storm_counter(GameTestHelper h){scenario(h,false);}
    @GameTest(template="native_arena",timeoutTicks=140)
    public static void storm_interrupted(GameTestHelper h){scenario(h,true);}
    @GameTest(template="native_arena",timeoutTicks=30)
    public static void storm_geometry(GameTestHelper h){
        float last=0;
        for(int i=0;i<=2583;i++){
            float r=FireCloud.radius(i);
            if(r<last||r>250||!Float.isFinite(r)){h.fail("outside cloud diameter "+i+" "+r);return;}
            last=r;
        }
        if(FireCloud.radius(1526)!=250 || FireCloud.opacity(1526)!=1 ||
                FireCloud.opacity(2473)!=0 || FireCloud.DIAMETER!=500 || FireCloud.HEIGHT!=96 ||
                FireCloud.influence(1848,56,1)!=0 || FireCloud.influence(1848,2,26)!=0 ||
                FireCloud.influence(1848,8,1)<.9 || FireCloud.influence(2285,2,1)!=0 ||
                FireCloud.withinWave(36.001,0,0,80) || FireCloud.withinWave(12,13,0,30) ||
                !FireCloud.withinWave(34,0,32,35) || FireCloud.wave(FireDuel.frame(190))!=36){
            h.fail("incorrect storm envelope or timing");return;
        }
        for(int i=0;i<=350;i++){
            int n=0;
            for(int t=170;t<=190;t++)
                if(FireCloud.withinWave(i/10.,0,FireCloud.wave(FireDuel.frame(t-1)),FireCloud.wave(FireDuel.frame(t))))n++;
            if(n==0){h.fail("wave skipped radius "+i/10.);return;}
        }
        System.out.println("[FireTest] PASS 2584 frames, diameter=500 height=96 suction=56 core=6 wave=36");
        h.succeed();
    }
    @GameTest(template="native_arena",batch="fire_storm",timeoutTicks=350)
    public static void storm_foes(GameTestHelper h){
        for(int x=1;x<=15;x++)for(int z=2;z<=14;z++){
            h.setBlock(x,2,z,Blocks.STONE_BRICKS);
            for(int y=3;y<=6;y++)h.setBlock(x,y,z,Blocks.AIR);
        }
        for(int y=3;y<=6;y++){
            for(int z=2;z<=6;z++)h.setBlock(12,y,z,Blocks.STONE);
            for(int x=12;x<=15;x++){
                h.setBlock(x,y,6,Blocks.STONE);h.setBlock(x,y,2,Blocks.STONE);
            }
            for(int z=2;z<=6;z++)h.setBlock(15,y,z,Blocks.STONE);
        }
        var cat=h.spawn(QixiaElder.TYPE.get(),5,3,8);
        var tiger=h.spawn(HeartTigerEntities.type(),10,3,8);
        for(Mob m:new Mob[]{cat,tiger}){
            m.setPersistenceRequired();QixiaNpcLoadout.initial(m);
            m.targetSelector.removeAllGoals(g->true);
        }
        var victim=h.spawn(QixiaFoeEntities.type(QixiaFoeVariant.LOU_LUO),5,3,12);
        var hidden=h.spawn(QixiaFoeEntities.type(QixiaFoeVariant.LOU_LUO),14,3,4);
        var friend=h.spawn(EntityType.VILLAGER,10,3,13);
        for(Mob m:new Mob[]{victim,hidden,friend}){m.setPersistenceRequired();m.setNoAi(true);}
        for(Mob m:new Mob[]{victim,hidden}){
            m.setNoAi(false);
            m.goalSelector.removeAllGoals(g->true);m.targetSelector.removeAllGoals(g->true);
        }
        for(Mob m:new Mob[]{victim,hidden})m.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(250);victim.setHealth(250);
        var initial=victim.position();var covered=hidden.position();var allied=friend.position();
        float friendlyHp=friend.getHealth(),coveredHp=hidden.getHealth();
        class Witness {
            int ticks,events;
            boolean done;
            double lift,travel;float hp=250,core,after;
            void check(){
                if(done)return;
                if(++ticks>306){h.fail("storm never finished");done=true;return;}
                for(Mob m:new Mob[]{victim,hidden}){
                    m.getNavigation().stop();
                    m.goalSelector.removeAllGoals(g->true);m.targetSelector.removeAllGoals(g->true);
                    m.setTarget(null);
                }
                if(!FireDuel.active(cat)){park(h,cat,tiger);park(h,tiger,cat);return;}
                int t=(int)(h.getLevel().getGameTime()+1-cat.fireClock());
                if(t>20&&t<168){
                    lift=Math.max(lift,victim.getY()-initial.y);
                    travel=Math.max(travel,victim.position().subtract(initial).horizontalDistance());
                }
                if(t==4||t==20||t==60||t==130||t==189)System.out.println("[FireTest] hidden t="+t+" blocked="+!cat.hasLineOfSight(hidden)+" d="+hidden.position().subtract(covered)+" v="+hidden.getDeltaMovement());
                if(t==89||t==126||t==143||t==162)System.out.println("[FireTest] track t="+t+" dy="+(victim.getY()-initial.y)+" offset="+victim.position().subtract(initial)+" motion="+victim.getDeltaMovement());
                if(t==143)core=victim.getHealth();
                if(t==164)after=victim.getHealth();
                if(t>=169&&victim.getHealth()<hp-.1)events++;
                hp=victim.getHealth();
                if(t!=195)return;
                done=true;
                boolean safe=friend.getHealth()==friendlyHp && hidden.getHealth()==coveredHp &&
                    hidden.position().distanceTo(covered)<.15 && friend.position().distanceTo(allied)<.15;
                System.out.println("[FireTest] samples lift="+lift+" travel="+travel+" sear="+core+" -> "+after+
                    " final="+hp+" wave hits="+events+" protected="+safe+" coveredHP="+hidden.getHealth()+" allyHP="+friend.getHealth()+" coverMovement="+hidden.position().subtract(covered)+" allyMovement="+friend.position().subtract(allied));
                if(!safe || lift<.35 || travel<.9 || !(after<core) || events!=1){h.fail("wind, heat, wave or cover mismatch");return;}
                System.out.println("[FireTest] PASS hostile sucked in, shielded by terrain, villager spared, single blast");
                for(var m:new Mob[]{victim,friend,hidden,cat,tiger})m.discard();
                h.succeed();
            }
        }
        var w=new Witness();h.onEachTick(w::check);
    }
    private static void scenario(GameTestHelper h,boolean stop){
        for(int x=1;x<16;x++)for(int z=3;z<13;z++){
            h.setBlock(x,2,z,Blocks.STONE_BRICKS);
            for(int y=3;y<=6;y++)h.setBlock(x,y,z,Blocks.AIR);
        }
        var cat=h.spawn(QixiaElder.TYPE.get(),5,3,8);
        var tiger=h.spawn(HeartTigerEntities.type(),11,3,8);
        for(Mob m:new Mob[]{cat,tiger}){
            m.setPersistenceRequired();QixiaNpcLoadout.initial(m);
            m.targetSelector.removeAllGoals(g->true);
        }
        park(h,cat,tiger);park(h,tiger,cat);
        class Probe {
            final java.util.List<String> cues=monitor.computeIfAbsent(cat,m->new java.util.ArrayList<>());
            int ticks,seen,impactAt=-1;
            float before=-1;double base=cat.getY(),high,ward,palms,flip,echoes;
            boolean armed,done;
            void run(){
                if(done)return;
                ticks++;
                if(!armed&&!cat.isRemoved()){park(h,cat,tiger);park(h,tiger,cat);}
                if(FireDuel.active(cat)){
                    if(!FireDuel.active(tiger)||tiger.fireClock()!=cat.fireClock()){h.fail("clocks disagree");return;}
                    ++seen;armed=true;high=Math.max(high,cat.getY()-base);ward=Math.max(ward,tiger.getY()-base);
                    int age=(int)(h.getLevel().getGameTime()+1-cat.fireClock());
                    if(age>=4 && age<36)palms=Math.max(palms,cat.getY()-base);
                    if(age>=46 && age<67)flip=Math.max(flip,cat.getY()-base);
                    if(age>=70 && age<86)echoes=Math.max(echoes,cat.getY()-base);
                    if(stop && age>=24){cat.discard();return;}
                    if(age==130)before=tiger.getHealth();
                    if(before>0 && impactAt<0 && tiger.getHealth()<before)impactAt=age;
                    if(age==94)System.out.println("[FireTest] winding "+age+" "+cat.distanceTo(tiger));
                }else if(armed){
                    if(FireDuel.active(tiger))return;
                    if(!stop && (palms<.85 || flip<2.43 || echoes<1.88 || seen<195 || high<1.85 || ward<.65 || impactAt<169 || impactAt>171)){
                        h.fail("unpaired hit, samples="+seen+" contact="+impactAt+" tiger="+tiger.getHealth()+" previous="+before);
                        done=true;return;
                    }
                    if(!stop && ticks<240)return;
                    monitor.remove(cat);
                    var expected=stop?java.util.List.of("8/huo"):java.util.List.of("8/huo","34/rush","39/feng","65/what",
                            "92/reply","121/pillar","138/dive","169/blast","182/ash");
                    if(!expected.equals(cues)){done=true;h.fail("Bad live dialogue "+cues);return;}
                    System.out.println("[FireTest] PASS sounds="+cues);
                    System.out.println("[FireTest] PASS interrupt="+stop+" samples="+seen+" contact="+impactAt+" health="+before+" -> "+tiger.getHealth()+" peak="+high+" ward="+ward+" gather="+palms+" roll="+flip+" echoes="+echoes);
                    done=true;cat.discard();tiger.discard();h.succeed();
                }else if(ticks>65){done=true;h.fail("duel failed to start d="+cat.distanceTo(tiger)+" "+cat.getTarget()+" / "+tiger.getTarget());}
            }
        }
        var x=new Probe();h.onEachTick(x::run);
    }
}
