package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.JianghuRoster.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import com.guoman.dimension.volumes.qixia.maid.*;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.guoman.dimension.volumes.qixia.npc.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class JianghuPosts {
    private JianghuPosts() {}
    private static final String SLOT="guoman:watch", HOME="guoman:watch_home", BOND="guoman:watch_ally";

    public static String key(Entity e){return e.getPersistentData().getString(SLOT);}
    public static Slot role(Entity e){return JianghuRoster.byKey(key(e));}
    public static BlockPos home(Entity e){
        var d=e.getPersistentData();return d.contains(HOME)?BlockPos.of(d.getLong(HOME)):null;
    }
    public static Mob member(ServerLevel w,Slot s){return Watchbook.get(w).member(w,s.key());}
    public static boolean recruited(ServerLevel w,String key){
        var c=Watchbook.get(w).posts.get(key);
        return c!=null&&c.companion();
    }
    public static void built(ServerLevel w,String site,BlockPos origin){
        if(!w.dimension().equals(QixiaDimension.DIMENSION)||JianghuRoster.at(site).isEmpty())return;
        var book=Watchbook.get(w);
        if(!Objects.equals(book.sites.put(site,origin.getY()),origin.getY()))book.setDirty();
    }
    @SubscribeEvent public static void onLevel(LevelTickEvent.Post e){
        if(!(e.getLevel() instanceof ServerLevel w)||!w.dimension().equals(QixiaDimension.DIMENSION)
                ||w.players().isEmpty()||w.getGameTime()%5!=0)return;
        var b=Watchbook.get(w);long now=w.getGameTime();
        if(now%40==0){checkAltar(w);refresh(w);}
        if(b.beat==now)return;
        b.beat=now;
        for(var squad:JianghuRoster.bands()){
            if(!b.sites.containsKey(squad.site()))continue;
            b.lines.computeIfAbsent(squad.id(),k->new BattleLine(squad)).tick(w,b,now);
        }
    }
    public static boolean near(ServerLevel w, BlockPos p,double radius) {
        for(var player:w.players())if(!player.isSpectator() && player.isAlive() &&
                player.distanceToSqr(p.getX()+.5,p.getY(),p.getZ()+.5)<=radius*radius)return true;
        return false;
    }
    public static boolean refresh(ServerLevel w){
        if(!w.dimension().equals(QixiaDimension.DIMENSION)||w.players().isEmpty())return false;
        var b=Watchbook.get(w);long now=w.getGameTime();
        if(b.check==now)return false;
        b.check=now;
        boolean changed=false;
        for(var slot:JianghuRoster.all()){
            String site=slot.site();
            var y=b.sites.get(site);
            if(y==null)continue;
            var initial=slot.guess();
            if(initial==null)continue;
            var guess=initial.offset(0,y-QixiaScenery.originOf(site).getY(),0);
            if(!near(w,guess,136)||!PostFooting.loaded(w,guess))continue;
            if(!b.available(w,slot.key()))continue;
            if(slot.unit()&&b.quietUntil.getOrDefault(slot.group(),0L)>now)continue;
            if(w.getDifficulty()==Difficulty.PEACEFUL && (slot.unit() || slot.rank()==Rank.BEAST ||
                    slot.actor().equals("cast_heihu_guard") || slot.actor().equals("cast_ma_sanniang")))continue;
            if(slot.actor().equals("heart_tiger") && throneEmpty(w))continue;
            // Never replace a defeated soldier in view of the player who just won.
            var old=b.posts.get(slot.key());
            if(old!=null && old.until()>0 && !slot.actor().startsWith("hero_")
                    && (slot.unit()||slot.rank()==Rank.BEAST) && near(w,guess,24))continue;
            if(spawn(w,b,slot,guess)!=null)changed=true;
        }
        return changed;
    }
    private static QixiaIdentity identity(Slot s) {
        if(s.actor().startsWith("hero_"))for(var id:QixiaIdentity.values())if(JianghuRoster.hero(id)==s)return id;
        return null;
    }
    static Mob spawn(ServerLevel w,Watchbook book,Slot slot,BlockPos guess){
        var id=slot.actor().equals("maid") ? net.minecraft.world.entity.EntityType.getKey(InitEntities.MAID.get())
                : ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,slot.type());
        if(!(BuiltInRegistries.ENTITY_TYPE.get(id).create(w) instanceof Mob mob))return null;
        CompoundTag saved=book.travelling.get(slot.key());
        if(mob instanceof QixiaHeroEntity && saved!=null){
            mob.load(saved.copy());
            // A saved transfer may have an old, unloaded home. Do not use its UUID twice.
            mob.setUUID(UUID.randomUUID());
            mob.setDeltaMovement(Vec3.ZERO);mob.fallDistance=0;
        }
        var feet=PostFooting.find(w,mob,guess,slot.unit()?3:4,3);
        if(feet==null)return null;
        float yaw=slot.yaw();
        mob.moveTo(feet.getX()+.5,feet.getY(),feet.getZ()+.5,yaw,0);
        mob.setYBodyRot(yaw);mob.setYHeadRot(yaw);
        if (mob instanceof EntityMaid maid) {
            maid.finalizeSpawn(w,w.getCurrentDifficultyAt(feet),net.minecraft.world.entity.MobSpawnType.EVENT,null);
            QixiaMaidSystem.dress(maid, QixiaMaidModels.ZI_TU_SHINV);
        }
        mob.setPersistenceRequired();
        mob.getPersistentData().putString(SLOT,slot.key());
        mob.getPersistentData().putLong(HOME,feet.asLong());
        if(mob instanceof QixiaHeroEntity hero)hero.setHome(feet);
        if(mob instanceof QixiaCastEntity cast)cast.setDutyPost(feet);
        if(mob instanceof QixiaFoeEntity foe)QixiaFoeSystem.outfit(w,foe);
        if(mob instanceof HeartTigerEntity tiger)tiger.setPresiding(true);
        if(!w.addFreshEntity(mob))return null;
        book.travelling.remove(slot.key());
        book.claim(slot.key(),mob.getUUID(),feet,0,false);
        return mob;
    }
    public static void recruit(Mob from,EntityMaid ally){
        if(!(from.level() instanceof ServerLevel w)||!w.dimension().equals(QixiaDimension.DIMENSION))return;
        var s=role(from);
        if(s==null)return;
        var b=Watchbook.get(w);
        if(s.actor().equals("cast_ma_sanniang")){
            b.claim(s.key(),ally.getUUID(),ally.blockPosition(),0,true);
            ally.getPersistentData().putString(BOND,s.key());
        } else b.claim(s.key(),null,from.blockPosition(),w.getGameTime()+6000,false);
        from.getPersistentData().remove(SLOT);from.getPersistentData().remove(HOME);
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent e){
        if(!(e.getLevel() instanceof ServerLevel w) || !(e.getEntity() instanceof Mob m))return;
        var reason=m.getRemovalReason();
        boolean lost=reason==Entity.RemovalReason.KILLED || reason==Entity.RemovalReason.DISCARDED;
        if(m instanceof EntityMaid && lost && m.getPersistentData().contains(BOND)){
            var realm=w.getServer().getLevel(QixiaDimension.DIMENSION);
            if(realm!=null){
                String key=m.getPersistentData().getString(BOND);
                var b=Watchbook.get(realm);var c=b.posts.get(key);
                if(c!=null&&c.companion()&&m.getUUID().equals(c.actor()))
                    b.claim(key,null,m.blockPosition(),realm.getGameTime()+2400,false);
            }
        }
        if(!w.dimension().equals(QixiaDimension.DIMENSION))return;
        if(m instanceof HeartTigerEntity && !lost && m.getUUID().equals(Watchbook.get(w).lord)){
            var record=Watchbook.get(w);record.throne=m.blockPosition();record.setDirty();
        }
        if(m instanceof HeartTigerEntity && lost && m.getUUID().equals(Watchbook.get(w).lord)){
            var b=Watchbook.get(w);b.lord=null;b.lostLord=-1;b.throne=null;b.setDirty();
        }
        var s=role(m);
        if(s==null)return;
        var b=Watchbook.get(w);
        var c=b.posts.get(s.key());
        if(c==null || !m.getUUID().equals(c.actor()))return;
        if(lost||reason==Entity.RemovalReason.CHANGED_DIMENSION){
            b.travelling.remove(s.key());
            long wait=s.rank()==Rank.RESIDENT?1200:s.unique()?4800:s.rank()==Rank.WARD?1000:1800;
            b.claim(s.key(),null,m.blockPosition(),w.getGameTime()+wait,false);
            if(s.unit()){
                b.quietUntil.merge(s.group(),w.getGameTime()+400,Math::max);
                b.setDirty();
                var line=b.lines.get(s.group());
                if(line!=null && reason==Entity.RemovalReason.KILLED)line.fallen(w,b,s,m);
            }
            return;
        }
        // Unloading a chunk reserves the same post and retains the hero's equipment for a later hall transfer.
        b.claim(s.key(),m.getUUID(),m.blockPosition(),0,false);
        if(m instanceof QixiaHeroEntity h && h.isAlive()){
            var snapshot=new CompoundTag();h.saveWithoutId(snapshot);
            b.travelling.put(s.key(),snapshot);b.setDirty();
        }
    }
    public static void summoned(ServerLevel w,HeartTigerEntity boss){
        if(w.dimension()!=QixiaDimension.DIMENSION)return;
        var b=Watchbook.get(w);
        b.lord=boss.getUUID();b.throne=boss.blockPosition();b.lostLord=-1;b.setDirty();
        boss.getPersistentData().putBoolean("guoman:blood_altar",true);
        var seated=b.member(w,"home/heart_tiger");
        if(seated instanceof HeartTigerEntity elder && elder.isPresiding())elder.discard();
    }
    private static void checkAltar(ServerLevel w){
        var b=Watchbook.get(w);
        if(b.lord==null)return;
        if(w.getEntity(b.lord) instanceof HeartTigerEntity boss){
            b.lostLord=-1;
            if(!boss.blockPosition().equals(b.throne)){b.throne=boss.blockPosition();b.setDirty();}
        }else if(b.throne!=null && PostFooting.loaded(w,b.throne)){
            if(b.lostLord<0)b.lostLord=w.getGameTime();
            if(w.getGameTime()-b.lostLord>200){
                b.lord=null;b.throne=null;b.lostLord=-1;b.setDirty();
            }
        }else b.lostLord=-1;
    }
    public static boolean throneEmpty(ServerLevel level){return Watchbook.get(level).lord!=null;}
    public static HeartTigerEntity atAltar(ServerLevel w){
        var b=Watchbook.get(w);
        return b.lord!=null && w.getEntity(b.lord) instanceof HeartTigerEntity lord && lord.isAlive()?lord:null;
    }
    @SubscribeEvent public static void resident(EntityTickEvent.Pre e){
        if(!(e.getEntity() instanceof Mob m)||!(m.level() instanceof ServerLevel w)
                ||!w.dimension().equals(QixiaDimension.DIMENSION)||m.isRemoved()||!m.isAlive()
                ||!(m instanceof NpcStance||m instanceof EntityMaid && m.getPersistentData().contains(SLOT)||m instanceof com.guoman.dimension.volumes.qixia.mount.QixiaQilinEntity))return;
        if(m instanceof HeartTigerEntity tiger && !tiger.isPresiding() &&
                m.getPersistentData().getBoolean("guoman:blood_altar")){
            if(m.tickCount<=1 || m.tickCount%20==0){
                var ledger=Watchbook.get(w);
                if(ledger.lord==null)summoned(w,tiger);
                else if(!m.getUUID().equals(ledger.lord))m.discard();
            }
            return;
        }
        var s=role(m);
        if(s==null)return;
        if(m.tickCount>1 && (m.tickCount+m.getId())%20!=0)return;
        var b=Watchbook.get(w);var c=b.posts.get(s.key());
        if(m instanceof EntityMaid maid && maid.isTame()){
            recruit(maid,maid);return;
        }
        if(m instanceof QixiaHeroEntity h&&(h.isRescuing()||h.isDueling()))return;
        if(c==null)b.claim(s.key(),m.getUUID(),m.blockPosition(),0,false);
        else if(!m.getUUID().equals(c.actor()) || c.companion()){
            // Only a retired, tagged post can become stale; eggs, followers and encounter actors have no key.
            if(!m.isVehicle()&&!m.isPassenger())m.discard();
            return;
        } else if(!m.blockPosition().equals(c.last())) b.claim(s.key(),m.getUUID(),m.blockPosition(),0,false);
        if(m instanceof HeartTigerEntity && b.lord!=null){m.discard();return;}
        if(m instanceof QixiaCastEntity cast && m.tickCount<=1 && home(m)!=null)cast.setDutyPost(home(m));
        if(m instanceof QixiaFoeEntity foe && !s.unit() && !m.isNoAi()&&!CampLife.withdrawing(foe))
            BattleLine.guard(w,foe,s);
    }
    public static String report(ServerLevel w){
        var book=Watchbook.get(w);int count=0,active=0;
        for(var s:JianghuRoster.all()){
            if(book.member(w,s.key())!=null)count++;
            if(s.unit() && s.leads() && book.lines.containsKey(s.group())&&book.lines.get(s.group()).engaged())active++;
        }
        return "驻地 "+book.sites.size()+" · 当前在场 "+count+"/"+JianghuRoster.all().size()
                +" · 接战 "+active+"/"+JianghuRoster.bands().size();
    }
}
