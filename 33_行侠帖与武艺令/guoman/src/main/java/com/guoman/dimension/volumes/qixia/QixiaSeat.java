package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Keep the earned teacher flags in existing saves. A successful trial never uproots a hero. */
public final class QixiaSeat {
    private QixiaSeat(){}
    public static BlockPos posOf(QixiaIdentity id){
        return id==null?null:JianghuRoster.hero(id).guess();
    }

    public static boolean isSeated(ServerLevel level, QixiaIdentity identity) {
        return QixiaSeatData.get(level).seated(identity);
    }

    public static int seatedCount(ServerLevel level) {
        return QixiaSeatData.get(level).count();
    }

    /** 点亮席位：世界级置位，并立刻把人搬过来。 */
    public static void seat(ServerLevel level, QixiaIdentity identity) {
        if (!QixiaSeatData.get(level).seat(identity)) {
            return; // 本来就坐着
        }
        var realm=level.getServer().getLevel(QixiaDimension.DIMENSION);
        if(realm!=null)JianghuPosts.refresh(realm);
    }

    public static void place(ServerLevel level,QixiaIdentity identity,boolean sweep){
        if(isSeated(level,identity))JianghuPosts.refresh(level);
    }
    public static Component line(ServerLevel level, QixiaIdentity identity) {
        boolean seated = isSeated(level, identity);
        BlockPos seat = posOf(identity);
        return Component.literal((seated ? "◆ " : "◇ ") + identity.cn()
                        + (seated ? "　可在原驻地请教" : "　尚未试剑")
                        + (seat == null ? "" : "  §8" + seat.getX() + "," + seat.getY() + "," + seat.getZ()))
                .withStyle(seated ? identity.chatColor() : ChatFormatting.DARK_GRAY);
    }

    // ------------------------------------------------------------------ 世界级存档

    /** 哪几个席位已经点亮。挂在主世界 DataStorage，重启不丢。 */
    public static final class QixiaSeatData extends SavedData {

        private static final String NAME = "guoman_qixia_seats";
        private static final String KEY = "Seated";

        private final Set<String> seated = new HashSet<>();

        public static QixiaSeatData get(ServerLevel level) {
            ServerLevel overworld = level.getServer().overworld();
            return overworld.getDataStorage().computeIfAbsent(
                    new SavedData.Factory<>(QixiaSeatData::new, QixiaSeatData::load), NAME);
        }

        public static QixiaSeatData load(CompoundTag tag, HolderLookup.Provider registries) {
            QixiaSeatData data = new QixiaSeatData();
            ListTag list = tag.getList(KEY, 8);
            for (int i = 0; i < list.size(); i++) {
                data.seated.add(list.getString(i));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            for (String id : seated) {
                list.add(StringTag.valueOf(id));
            }
            tag.put(KEY, list);
            return tag;
        }

        public boolean seated(QixiaIdentity identity) {
            return seated.contains(identity.id());
        }

        /** @return 是不是这次才点亮的 */
        public boolean seat(QixiaIdentity identity) {
            if (!seated.add(identity.id())) {
                return false;
            }
            setDirty();
            return true;
        }

        public int count() {
            return seated.size();
        }
    }
}
