package com.guoman.dimension.volumes.qixia.prologue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.prologue.EndVisitor.*;

/** A quest belongs to a player in this save. Its transient interaction entity never owns the reward. */
final class EndLedger extends SavedData {
    static final class Entry {
        int stage=DUE;
        BlockPos landing,anvil;
        long since;
        float angle;
        boolean demo,enchanted,invited;
        int mail;
        long careUntil;
        EndVisitor actor;
        int lastSound=-1;
        BlockPos site(){return stage==SITE||stage==FORGING||stage==COMPLETE?anvil:landing;}
        void hide(){
            if(actor!=null&&!actor.isRemoved())actor.discard();
            actor=null;
        }
        void mark(int state,long now){
            stage=state;since=now;lastSound=-1;
            if(actor!=null)actor.sync(state,now,angle);
        }
        CompoundTag encode(){
            var n=new CompoundTag();
            n.putBoolean("enchanted",enchanted);n.putBoolean("invited",invited);
            n.putInt("mail",mail);n.putLong("careUntil",careUntil);
            n.putInt("step",stage);n.putLong("began",since);n.putFloat("axis",angle);
            if(landing!=null)n.putLong("fall",landing.asLong());
            if(anvil!=null)n.putLong("mirror",anvil.asLong());
            return n;
        }
        static Entry decode(CompoundTag n){
            var e=new Entry();
            e.stage=Math.clamp(n.getInt("step"),DUE,PLAY);
            e.enchanted=n.getBoolean("enchanted");e.invited=n.getBoolean("invited");
            e.mail=Math.clamp(n.getInt("mail"),0,3);e.careUntil=n.getLong("careUntil");
            e.since=n.getLong("began");e.angle=n.getFloat("axis");
            if(n.contains("fall"))e.landing=BlockPos.of(n.getLong("fall"));
            if(n.contains("mirror"))e.anvil=BlockPos.of(n.getLong("mirror"));
            if(e.landing==null||e.anvil==null)e.stage=DUE;
            return e;
        }
    }
    final Map<UUID,Entry> story=new HashMap<>(),previews=new HashMap<>();
    // A single survivor per save. Visitor entities and site previews never own progression.
    UUID host;
    BlockPos residence, house;
    int blocksBuilt;
    long restsUntil;
    transient com.guoman.dimension.volumes.qixia.npc.QixiaElder elder;
    transient java.util.List<BambooHome.Piece> design;
    static EndLedger get(MinecraftServer server){
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(EndLedger::new,EndLedger::read,null),"guoman_end_vow");
    }
    static EndLedger read(CompoundTag root, HolderLookup.Provider lookup){
        EndLedger data=new EndLedger();
        if(root.hasUUID("host"))data.host=root.getUUID("host");
        if(root.contains("residence"))data.residence=BlockPos.of(root.getLong("residence"));
        if(root.contains("house"))data.house=BlockPos.of(root.getLong("house"));
        data.blocksBuilt=Math.max(0,root.getInt("built"));
        data.restsUntil=root.getLong("restsUntil");
        for(Tag t:root.getList("entries",Tag.TAG_COMPOUND)){
            if(t instanceof CompoundTag n&&n.hasUUID("witness"))
                data.story.put(n.getUUID("witness"),Entry.decode(n));
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag root,HolderLookup.Provider lookup){
        if(host!=null)root.putUUID("host",host);
        if(residence!=null)root.putLong("residence",residence.asLong());
        if(house!=null)root.putLong("house",house.asLong());
        root.putInt("built",blocksBuilt);root.putLong("restsUntil",restsUntil);
        var list=new ListTag();
        story.forEach((id,e)->{
            var tag=e.encode();tag.putUUID("witness",id);list.add(tag);
        });
        root.put("entries",list);
        return root;
    }
}
