package com.guoman.dimension.volumes.qixia;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.saveddata.SavedData;

/** One entry per world post. A missing loaded entity is not proof of death. */
final class Watchbook extends SavedData {
    record Claim(UUID actor,BlockPos last,long until,boolean companion) {}
    final Map<String,Claim> posts=new HashMap<>();
    final Map<String,CompoundTag> travelling=new HashMap<>();
    final Map<String,Integer> sites=new HashMap<>();
    final Map<String,Long> missingSince=new HashMap<>(),quietUntil=new HashMap<>();
    final Map<String,BattleLine> lines=new HashMap<>();
    UUID lord;
    BlockPos throne;
    long lostLord=-1;
    long check=-1,beat=-1;
    static Watchbook get(ServerLevel w){
        return w.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Watchbook::new,Watchbook::load),
            "guoman_jianghu_watches");
    }
    static Watchbook load(CompoundTag t, HolderLookup.Provider registries){
        var b=new Watchbook();
        if(t.hasUUID("lord")){
            b.lord=t.getUUID("lord");
            b.throne=t.contains("altar")?BlockPos.of(t.getLong("altar")):QixiaDimension.TIGER_PASS;
        }
        var records=t.getCompound("slots");
        for(String id:records.getAllKeys()){
            var c=records.getCompound(id);
            if(JianghuRoster.byKey(id)==null)continue;
            b.posts.put(id,new Claim(c.hasUUID("actor")?c.getUUID("actor"):null,
                    BlockPos.of(c.getLong("last")),c.getLong("until"),c.getBoolean("ally")));
            if(c.contains("traveller"))b.travelling.put(id,c.getCompound("traveller"));
        }
        var sites=t.getCompound("sites");
        for(String key:sites.getAllKeys())if(!JianghuRoster.at(key).isEmpty())
            b.sites.put(key,sites.getInt(key));
        var quiet=t.getCompound("quiet");
        for(String key:quiet.getAllKeys())if(JianghuRoster.band(key)!=null)b.quietUntil.put(key,quiet.getLong(key));
        return b;
    }
    @Override public CompoundTag save(CompoundTag t,HolderLookup.Provider registries) {
        if(lord!=null){
            t.putUUID("lord",lord);
            if(throne!=null)t.putLong("altar",throne.asLong());
        }
        var records=new CompoundTag();
        posts.forEach((key,record)->{
            var c=new CompoundTag();
            if(record.actor!=null)c.putUUID("actor",record.actor);
            c.putLong("last",record.last.asLong());
            c.putLong("until",record.until);
            c.putBoolean("ally",record.companion);
            if(travelling.containsKey(key))c.put("traveller",travelling.get(key).copy());
            records.put(key,c);
        });
        t.put("slots",records);
        var placed=new CompoundTag();
        sites.forEach(placed::putInt);
        t.put("sites",placed);
        var quiet=new CompoundTag();quietUntil.forEach(quiet::putLong);t.put("quiet",quiet);
        return t;
    }
    void claim(String key,UUID id,BlockPos pos,long until,boolean ally){
        var next=new Claim(id,pos.immutable(),until,ally);
        if(!next.equals(posts.put(key,next)))setDirty();
        missingSince.remove(key);
    }
    Mob member(ServerLevel w, String key) {
        var record=posts.get(key);
        if(record==null || record.actor==null || record.companion)return null;
        return w.getEntity(record.actor) instanceof Mob m && m.isAlive() && key.equals(JianghuPosts.key(m))?m:null;
    }
    boolean available(ServerLevel w,String key){
        var entry=posts.get(key);
        long now=w.getGameTime();
        if(entry==null)return true;
        if(entry.companion||entry.until>now)return false;
        if(entry.actor==null)return true;
        if(w.getEntity(entry.actor)!=null || !PostFooting.loaded(w,entry.last)){
            missingSince.remove(key);return false;
        }
        // Give the entity section time to join the level. Restarting the save resets this grace period.
        return now-missingSince.computeIfAbsent(key,k->now)>=200;
    }
}
