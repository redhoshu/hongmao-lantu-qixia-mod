package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.JianghuRoster.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.maid.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage16WatchProbe {
    static void run(ServerLevel w) {
        var b=Watchbook.get(w);
        var backup=b.save(new CompoundTag(),w.registryAccess());
        int y=w.getMaxBuildHeight()-29;
        w.getChunk(0,0);
        var floor=new HashMap<BlockPos,BlockState>();
        for(int x=1;x<=14;x++)for(int z=1;z<=14;z++){
            var p=new BlockPos(x,y-1,z);floor.put(p,w.getBlockState(p));w.setBlock(p,Blocks.STONE.defaultBlockState(),2);
        }
        try {
            var ids=new HashSet<String>();
            var types=new HashSet<String>();
            for(var slot:JianghuRoster.all()){
                if(!ids.add(slot.key()) || JianghuRoster.byKey(slot.key())!=slot ||
                        !JianghuRoster.at(slot.site()).contains(slot) || slot.guess()==null ||
                        JianghuRoster.locate(slot.type()).isBlank())throw new AssertionError(slot);
                types.add(slot.actor());
            }
            verify(ids.size()==108&&types.size()==34&&JianghuRoster.bands().size()==14,"roster-108-slots-34-npcs-14-squads");
            for(var band:JianghuRoster.bands()) exercise(w,b,y,band);
            transfer(w,b,y);
            encounter(w,b,y);
        }finally{
            var copy=Watchbook.load(backup,w.registryAccess());
            b.posts.clear();b.posts.putAll(copy.posts);
            b.travelling.clear();b.travelling.putAll(copy.travelling);
            b.sites.clear();b.sites.putAll(copy.sites);
            b.quietUntil.clear();b.quietUntil.putAll(copy.quietUntil);
            b.lord=copy.lord;b.throne=copy.throne;b.lostLord=-1;b.missingSince.clear();b.lines.clear();
            b.check=b.beat=-1;b.setDirty();
            floor.forEach((p,s)->w.setBlock(p,s,2));
        }
    }
    private static Mob place(ServerLevel w,Watchbook b,Slot s,int x,int y,int z){
        var m=JianghuPosts.spawn(w,b,s,new BlockPos(x,y,z),false);
        if(m==null||b.available(w,s.key())||JianghuPosts.member(w,s)!=m)
            throw new AssertionError("cannot claim "+s.key()+" @ "+x+" "+y+" "+z+" loaded "+PostFooting.loaded(w,new BlockPos(x,y,z)));
        return m;
    }
    private static void exercise(ServerLevel w,Watchbook b,int y,Band band){
        var team=new ArrayList<Mob>();
        var foe=Stage08Probe.mob(w,"hero_hongmao");
        foe.setNoAi(true);foe.moveTo(8.5,y,13.5,180,0);
        if(!w.addFreshEntity(foe))throw new AssertionError("intruder");
        var line=new BattleLine(band);b.lines.put(band.id(),line);
        try{
            int i=0;
            for(var slot:band.members()){
                var m=place(w,b,slot,i==0?8:2+((i-1)%5)*2+((i-1)%5>=3?2:0),y,i==0?2:4+((i-1)/5)*2);
                team.add(m);i++;
            }
            var chief=team.getFirst();
            long now=2000;
            line.tick(w,b,now);
            verify(line.phase()==BattleLine.Phase.SIGNAL&&team.stream().noneMatch(m->m.getTarget()!=null)
                   &&BattleLine.occupied(chief),"watch-signal-before-hit-"+band.id());
            boolean volley=false,front=false,pressure=false;
            for(int t=5;t<=band.order().cycle+15;t+=5){
                line.tick(w,b,now+t);
                if(line.phase()==BattleLine.Phase.VOLLEY)volley=true;
                if(line.phase()==BattleLine.Phase.PRESS)pressure=true;
                if(team.stream().anyMatch(m->m.getTarget()==foe&&BattleLine.accepts(m,foe)))front=true;
                if(t<band.order().wind&&team.stream().anyMatch(m->m.getTarget()!=null))
                    throw new AssertionError("skip signal "+band.id());
            }
            verify(volley&&pressure&&front&&line.reservesIn()&&chief.getTarget()==foe,"watch-press-reserve-"+band.id());
            if(band.id().equals("temple")){
                var ally=team.get(1);var back=ally.position();
                ally.setPos(8.5,y,9.5);
                verify(!BattleLine.clearShot(chief,foe),"watch-do-not-shoot-through-allies");
                ally.setPos(back.x,back.y,back.z);
                verify(BattleLine.clearShot(chief,foe),"watch-reopen-lane");
            }
            if(band.id().equals("wedding")||band.id().equals("temple")){
                chief.remove(net.minecraft.world.entity.Entity.RemovalReason.KILLED);
                verify(!line.engaged()&&line.phase()==BattleLine.Phase.BREAK&&team.stream().skip(1).noneMatch(m->m.getTarget()!=null)
                        &&!b.available(w,band.members().getFirst().key()),"watch-break-no-instant-respawn-"+band.id());
                line.tick(w,b,w.getGameTime()+60);
                verify(line.phase()==BattleLine.Phase.BREAK,"watch-shock-window-"+band.id());
            }else {
                foe.discard();
                line.tick(w,b,now+band.order().cycle+20);
                verify(!line.engaged()&&line.phase()==BattleLine.Phase.RETURN&&team.stream().noneMatch(m->m.getTarget()!=null),
                        "watch-release-"+band.id());
            }
        }finally{
            if(!foe.isRemoved())foe.discard();
            for(var m:team)if(!m.isRemoved())m.discard();
            b.lines.remove(band.id());
        }
    }
    static void transfer(ServerLevel w,Watchbook b,int y){
        var spot=JianghuRoster.hero(QixiaIdentity.DADA);
        var hero=place(w,b,spot,5,y,5);
        hero.setCustomName(Component.literal("试剑之人"));
        var manual=Stage08Probe.mob(w,spot.actor());manual.moveTo(5.5,y,10.5,0,0);w.addFreshEntity(manual);
        JianghuPosts.moveToHall(w,QixiaIdentity.DADA);
        var reload=Watchbook.load(b.save(new CompoundTag(),w.registryAccess()),w.registryAccess());
        verify(hero.isRemoved()&&reload.travelling.containsKey(spot.key())&&reload.available(w,spot.key())
            &&!manual.isRemoved(),"watch-reserves-snapshot-leaves-eggs");
        var next=JianghuPosts.spawn(w,b,spot,new BlockPos(6,y,8),true);
        verify(next!=null&&next.getName().getString().equals("试剑之人")&&!b.travelling.containsKey(spot.key())
                && !b.available(w,spot.key()),"watch-travel-keeps-state");
        next.discard();manual.discard();
        var owner=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"Tea"));
        owner.moveTo(8.5,y,8.5,0,0);
        var token=new ItemStack(QixiaMaidItems.CAKE.get(),2);
        owner.setItemInHand(InteractionHand.MAIN_HAND,token);
        var slot=JianghuRoster.byKey("home/cast_ma_sanniang");
        var cast=(QixiaCastEntity)place(w,b,slot,8,y,10);
        verify(cast.mobInteract(owner,InteractionHand.MAIN_HAND).consumesAction()&&cast.isRemoved()&&token.getCount()==1
                && JianghuPosts.recruited(w,slot.key())&&!b.available(w,slot.key()),"watch-no-second-ma");
        var maid=w.getEntity(b.posts.get(slot.key()).actor());
        verify(maid instanceof QixiaMaidEntity a&&a.isTame()&&owner.getUUID().equals(a.getOwnerUUID()),"watch-ma-follow-owner");
        maid.discard();
        verify(!JianghuPosts.recruited(w,slot.key())&&!b.available(w,slot.key())
                &&b.posts.get(slot.key()).until()==w.getGameTime()+2400,"watch-ma-cooldown");
    }
    static void encounter(ServerLevel w,Watchbook b,int y){
        var pc=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"Ring"));
        pc.moveTo(8.5,y,12.5,0,0);
        var raw=new Vec3(8.5,y,8.5);
        var ground=BlockPos.containing(raw);
        w.setBlock(ground,Blocks.STONE.defaultBlockState(),2);
        var wild=QixiaFoeSystem.spawnFor(w,QixiaFoeVariant.ZHU_WUJIE,raw,pc);
        verify(wild!=null&&wild.getY()==y+1&&w.noCollision(wild,wild.getBoundingBox()),"watch-land-above-obstacle");
        QixiaFoeSystem.onKilled(wild,w.damageSources().playerAttack(pc));
        verify(!QixiaPlayerData.flag(pc,QixiaPlayerData.ARENA_WIN),"watch-no-arena-credit-in-field");
        wild.discard();
        w.setBlock(ground,Blocks.AIR.defaultBlockState(),2);
        var ring=QixiaFoeSystem.spawnZhuWujie(w,raw,pc);
        verify(ring!=null&&ring.getPersistentData().hasUUID(QixiaFoeSystem.RING),"watch-duel-only");
        var other=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"Other"));
        QixiaFoeSystem.onKilled(ring,w.damageSources().playerAttack(other));
        verify(!QixiaPlayerData.flag(other,QixiaPlayerData.ARENA_WIN),"watch-no-arena-claim-by-observer");
        QixiaFoeSystem.onKilled(ring,w.damageSources().playerAttack(pc));
        verify(QixiaPlayerData.flag(pc,QixiaPlayerData.ARENA_WIN),"watch-arena-credit");
        ring.discard();
        verify(FieldPatrol.deploy(w,pc,FieldPatrol.Kind.SHADOW,3),"watch-safe-ambush");
        var team=w.getEntitiesOfClass(QixiaFoeEntity.class,pc.getBoundingBox().inflate(20),
                m->m.getPersistentData().contains("guoman:patrol_end"));
        verify(team.size()==3 && team.stream().allMatch(m->m.variant()==QixiaFoeVariant.YING_WEI && m.getTarget()==pc
                &&w.getBlockState(m.blockPosition().below()).is(Blocks.STONE))
                &&team.stream().map(Mob::blockPosition).distinct().count()==3,"watch-patrol-footing-three");
        team.forEach(m->{m.setTarget(null);FieldPatrol.depart(m,w);});
        verify(team.stream().allMatch(Mob::isRemoved),"watch-patrol-leaves");
    }
}
