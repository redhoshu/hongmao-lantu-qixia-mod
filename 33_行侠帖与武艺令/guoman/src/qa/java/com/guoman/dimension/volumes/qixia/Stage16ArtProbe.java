package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage16ArtProbe {
    private static class Bomb extends QixiaFoeBolt {
        Bomb(ServerLevel w,LivingEntity actor){super(w,actor,Kind.THUNDER);}
        void land(Vec3 v){onHit(new BlockHitResult(v,Direction.UP,BlockPos.containing(v).below(),false));}
    }
    static void run(ServerLevel w){
        var hero=Stage08Probe.mob(w,"hero_hongmao");
        var target=Stage08Probe.mob(w,"lou_luo");
        hero.moveTo(2.5,267,2,0,0);target.moveTo(2.5,267,4,180,0);
        QixiaNpcLoadout.ensure(hero);QixiaNpcCultivation.setLevel(hero,1);QixiaNpcCultivation.setQi(hero,30);
        hero.setTarget(target);
        QixiaNpcArts.tick(hero,w);
        int duration=0;
        while(QixiaNpcArts.preparing(hero)&&duration<40){
            if(duration<12)verify(CombatStroke.winding(hero),"art15-visible-precontact");
            hero.tickCount++;duration++;QixiaNpcArts.tick(hero,w);
        }
        long now=w.getGameTime();
        verify(duration==14&&!CombatStroke.winding(hero),"art15-telegraph");
        var nbt=hero.getPersistentData();
        verify(nbt.getLong("guoman:next_art")>=now+24 && nbt.getAllKeys().stream().anyMatch(
            k->k.startsWith("guoman:art_ready/")&&nbt.getLong(k)>=now+48),"art15-timers");
        hero.tickCount+=100;
        hero.swinging=false;QixiaNpcArts.tick(hero,w);
        verify(!QixiaNpcArts.preparing(hero),"art15-not-spam");
        var boss=Stage08Probe.mob(w,"niu_xuanfeng");
        boss.moveTo(3.5,267,6,0,0);
        var cow=EntityType.COW.create(w);cow.moveTo(3.5,267,7.5,0,0);
        boss.setTarget(cow);var dance=new BossDance();
        int wind=0;
        for(int i=0;i<128 && boss.getPersistentData().getLong("guoman:boss_recover_until")==0;i++){
            boss.tickCount++;dance.tick(boss,w);
            if(dance.charging()&&dance.step()==2)wind++;
        }
        verify(wind>=24 && !dance.charging() && boss.getPersistentData().getLong("guoman:boss_recover_until")>=now+40,"art15-boss-finisher-rest");
        var other=new BossDance();
        boss.setTarget(cow);other.tick(boss,w);verify(!other.charging(),"art15-no-reset-on-target");
        Vec3 center=new Vec3(5.5,268,5.5);
        var bomb=new Bomb(w,hero);var tag=new CompoundTag();bomb.saveWithoutId(tag);
        var clone=new QixiaFoeBolt(QixiaFoeBolt.TYPE.get(),w);clone.load(tag);
        verify(clone.kind()==QixiaFoeBolt.Kind.THUNDER,"art15-fuse-on-reload");
        var a=EntityType.HUSK.create(w);var b=EntityType.HUSK.create(w);var c=EntityType.HUSK.create(w);
        a.moveTo(5.5,268,7.9,180,0);b.moveTo(7.9,268,5.5,0,0);c.moveTo(5.5,268,9.7,0,0);
        var wall=new BlockPos(6,268,5);var block=w.getBlockState(wall);
        w.addFreshEntity(a);w.addFreshEntity(b);w.addFreshEntity(c);
        try{
            w.setBlockAndUpdate(wall,Blocks.STONE.defaultBlockState());
            float hp=a.getHealth();
            bomb.land(center);
            verify(a.getHealth()<hp && b.getHealth()==hp&&c.getHealth()==hp,"art15-bomb-range-cover");
            var remaining=a.getHealth();a.invulnerableTime=0;bomb.land(center);
            verify(remaining==a.getHealth()&&w.getBlockState(wall).is(Blocks.STONE),"art15-one-blast-no-grief");
        }finally{
            a.discard();b.discard();c.discard();w.setBlockAndUpdate(wall,block);
        }
    }
}
