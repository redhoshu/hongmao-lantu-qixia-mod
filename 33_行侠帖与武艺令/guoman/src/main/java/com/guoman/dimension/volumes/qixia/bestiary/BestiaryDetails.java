package com.guoman.dimension.volumes.qixia.bestiary;

import com.google.gson.Gson;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import java.util.*;

/** Server data queried only for an unlocked page. The viewer cannot specify an arbitrary loot table. */
@EventBusSubscriber(modid="guoman")
public final class BestiaryDetails {
    public record Spawn(String id, boolean structure, boolean inWorld, int weight, int min, int max) {}
    public record Notes(String placement,String egg,List<Spawn> spawns,int total,List<String> goals,int experience,
                        List<BestiaryLoot.Drop> drops,boolean partial) {}
    public record Page(int menu,String id,String json) implements CustomPacketPayload {
        public static final Type<Page> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("guoman","field_notes"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Page> CODEC=StreamCodec.composite(
                ByteBufCodecs.VAR_INT,Page::menu,ByteBufCodecs.STRING_UTF8,Page::id,ByteBufCodecs.STRING_UTF8,Page::json,Page::new);
        public Type<Page> type(){return TYPE;}
        public Notes notes(){return GSON.fromJson(json,Notes.class);}
    }
    private static final Gson GSON=new Gson();
    private static BestiaryHabitats habitats;
    private static final Map<String,String> pages=new HashMap<>();
    @SubscribeEvent public static void reload(net.neoforged.neoforge.event.OnDatapackSyncEvent e){
        if(e.getPlayer()==null) reset();
    }
    @SubscribeEvent public static void stop(net.neoforged.neoforge.event.server.ServerStoppedEvent e){reset();}
    private static void reset(){habitats=null;pages.clear();}
    public static void send(ServerPlayer player,int menu,String id){
        var entry=FieldIndex.get(id);
        if(entry==null || entry.item() || !QixiaBestiaryCatalog.unlocked(player,entry))return;
        String body=pages.computeIfAbsent(id,k->collect(player,entry));
        // Only the unfiltered source is cached. A second reader must not inherit the first reader's discoveries.
        Notes n=GSON.fromJson(body,Notes.class);
        var drops=n.drops().stream().filter(d->known(player,d.item())).toList();
        String egg=known(player,n.egg())?n.egg():"";
        if(drops.size()!=n.drops().size() || !egg.equals(n.egg()))
            body=GSON.toJson(new Notes(n.placement(),egg,n.spawns(),n.total(),n.goals(),n.experience(),drops,true));
        PacketDistributor.sendToPlayer(player,new Page(menu,id,body));
    }
    private static boolean known(ServerPlayer player,String item){
        var key=ResourceLocation.tryParse(item);
        return key==null || !key.getNamespace().equals("guoman") ||
            QixiaBestiaryCatalog.unlocked(player,FieldIndex.get("item/"+key.getPath()));
    }
    public static String collect(ServerPlayer player,QixiaBestiaryEntry entry){
        if(entry.item())throw new IllegalArgumentException("Item pages have no creature data");
        var level=player.serverLevel();
        var server=level.getServer();
        var type=BuiltInRegistries.ENTITY_TYPE.get(entry.key());
        if(habitats==null)habitats=new BestiaryHabitats(server);
        var habitatsList=habitats.forType(type);
        var spawns=new ArrayList<>(habitatsList.subList(0,Math.min(200,habitatsList.size())));
        int xp=-1;
        var goals=new LinkedHashSet<String>();
        boolean partial=habitatsList.size()>spawns.size();
        try {
            if(type.create(level) instanceof Mob m) {
                xp=m.getExperienceReward(level,player);
                for(var selector:List.of(m.goalSelector,m.targetSelector))
                    for(var goal:selector.getAvailableGoals()) {
                        String label=goalName(goal.getGoal());
                        if(!label.isBlank() && goals.size()<20) goals.add(label);
                    }
            }
        }catch(RuntimeException|LinkageError e){partial=true;}
        var drops=new ArrayList<BestiaryLoot.Drop>();
        try {drops.addAll(BestiaryLoot.read(server,type,type.getDefaultLootTable().location()));}
        catch(RuntimeException|LinkageError err){partial=true;}
        var egg=SpawnEggItem.byId(type);
        String eggId=egg==null?"":BuiltInRegistries.ITEM.getKey(egg).toString();
        var pos=SpawnPlacements.getPlacementType(type);
        String place=pos==SpawnPlacementTypes.ON_GROUND?"地面":pos==SpawnPlacementTypes.IN_WATER?"水中":
                     pos==SpawnPlacementTypes.IN_LAVA?"熔岩":"特殊或不限";
        while(true){
            String out=GSON.toJson(new Notes(place,eggId,spawns,habitatsList.size(),List.copyOf(goals),xp,drops,partial));
            if(out.length()<28000)return out;
            partial=true;
            if(spawns.size()>48)spawns.removeLast();
            else if(!drops.isEmpty())drops.removeLast();
            else return GSON.toJson(new Notes(place,eggId,List.of(),habitatsList.size(),List.of(),xp,List.of(),true));
        }
    }
    private static String goalName(Goal goal) {
        if (goal instanceof FloatGoal) return "在液体中上浮";
        if (goal instanceof AvoidEntityGoal<?>) return "躲避特定实体";
        if (goal instanceof PanicGoal) return "受惊时逃跑";
        if (goal instanceof BreedGoal) return "寻找伴侣繁殖";
        if (goal instanceof TemptGoal) return "跟随手持诱饵的玩家";
        if (goal instanceof FollowParentGoal) return "幼体跟随亲代";
        if (goal instanceof FollowOwnerGoal) return "跟随主人";
        if (goal instanceof SitWhenOrderedToGoal) return "听从坐下指令";
        if (goal instanceof MeleeAttackGoal) return "近战攻击";
        if (goal instanceof RangedAttackGoal || goal instanceof RangedBowAttackGoal<?> || goal instanceof RangedCrossbowAttackGoal<?>) return "远程攻击";
        if (goal instanceof HurtByTargetGoal) return "将攻击者设为反击目标";
        if (goal instanceof NearestAttackableTargetGoal<?>) return "寻找附近符合条件的攻击目标";
        if (goal instanceof WaterAvoidingRandomFlyingGoal) return "随机飞行";
        if (goal instanceof RandomSwimmingGoal) return "随机游泳";
        if (goal instanceof RandomStrollGoal) return "随机游荡";
        if (goal instanceof LookAtPlayerGoal) return "注视附近实体";
        if (goal instanceof RandomLookAroundGoal) return "环顾四周";
        if (goal instanceof LeapAtTargetGoal) return "跳向目标";
        if (goal instanceof OpenDoorGoal) return "开门";
        if (goal instanceof EatBlockGoal) return "啃食方块";
        if (goal instanceof com.guoman.dimension.volumes.qixia.faction.FactionTargetGoal) return "辨识敌对阵营";
        return "";
    }
}
