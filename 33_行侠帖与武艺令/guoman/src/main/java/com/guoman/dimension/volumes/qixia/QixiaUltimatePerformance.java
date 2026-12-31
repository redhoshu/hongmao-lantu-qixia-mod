package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.QixiaArtHit;
import com.guoman.dimension.volumes.qixia.combat.QixiaArms;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.fx.StrokePayload;
import com.guoman.dimension.volumes.qixia.combat.CombatStroke;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import java.util.Map;
import java.util.List;

/**
 * Key-frame timeline for the seven-sword convergence. Damage is deliberately
 * resolved only at the final impact frame, while every earlier phase is visual
 * telegraphing and movement choreography.
 */
@net.neoforged.fml.common.EventBusSubscriber(modid="guoman")
public final class QixiaUltimatePerformance {
    private QixiaUltimatePerformance() {}

    public static final String ACTIVE = "qixia:ultimate_show_active";
    public static final String ART = "combo.qijianhebi";
    public static final String PREVIEW = "theatre.union";
    private static final String REHEARSAL = "qixia:ultimate_show_demo";
    private static final String DIMENSION = "qixia:ultimate_show_dimension";
    private static final String ELAPSED = "qixia:ultimate_show_elapsed";
    private static final String RESOLVED = "qixia:ultimate_show_resolved";
    private static final String X = "qixia:ultimate_show_x";
    private static final String Y = "qixia:ultimate_show_y";
    private static final String Z = "qixia:ultimate_show_z";
    private static final String COUNT = "qixia:ultimate_show_swords";
    private static final String LOCATION = "qixia:ultimate_show_location";
    // A shortened in-world 20 Hz combat edit. Full 30 Hz timing belongs to UnionStage.
    // The readable hold is kept long enough to show the seven blades before
    // the column and the release flash take over.
    public static final int TOTAL = 124;
    public static final int IMPACT = 113;

    /** 录像中出现的合璧场地。生存施放只能在这些场景的落点附近开始。 */
    private static final Map<String, String> LOCATIONS = Map.of(
            "jinbianxi_kezhan", "金鞭溪客栈",
            "benlei_fort", "奔雷谷",
            "seven_sword_valley", "七剑山谷",
            "hongmao_villa", "火枫林",
            "hanbing_cave", "寒冰洞",
            "zixia_cave", "紫云渡",
            "yuchan_palace", "玉蟾宫");

    public static Map<String, String> locations() {
        return LOCATIONS;
    }

    /** 返回玩家当前所在的录像合璧场地，找不到时返回空串。 */
    public static String locationFor(ServerPlayer player) {
        if (player == null || player.level().dimension() != QixiaDimension.DIMENSION) return "";
        BlockPos pos = player.blockPosition();
        String best = "";
        double bestDistance = Double.MAX_VALUE;
        for (var ref : QixiaScenery.refs()) {
            String path = ref.path();
            String id = path.startsWith("qixia_") ? path.substring("qixia_".length()) : path;
            if (!LOCATIONS.containsKey(id)) continue;
            double distance = pos.distSqr(ref.center());
            double radius = id.equals("seven_sword_valley") ? 44.0 : 64.0;
            if (distance <= radius * radius && distance < bestDistance) {
                best = id;
                bestDistance = distance;
            }
        }
        return best;
    }

    public static boolean canStartAt(ServerPlayer player) {
        return player != null && (player.isCreative() || !locationFor(player).isEmpty());
    }

    public static boolean active(ServerPlayer player) {
        return player != null && player.getPersistentData().getBoolean(ACTIVE);
    }

    public static void start(ServerPlayer player) {
        start(player, 7, locationFor(player), false);
    }

    /** Start a selected two-to-seven sword performance. */
    public static boolean start(ServerPlayer player, int swords, String location, boolean creativeOverride) {
        if(player!=null && com.guoman.dimension.volumes.qixia.chord.Gathering.bound(player))return false;
        if (player == null || player.isRemoved() || player.isSpectator() || !player.isAlive()
                || (creativeOverride ? !player.isCreative() : !canStartAt(player))) return false;
        if (!creativeOverride && (!QixiaUltimate.ready(player) || !hasSword(player) || swords!=7)) return false;
        if (active(player)) {
            if (!player.getPersistentData().getBoolean(REHEARSAL)) return false;
            stop(player);
        }
        if (!creativeOverride && CombatStroke.winding(player)) return false;
        int count = Math.max(2, Math.min(7, swords));
        String resolved = location == null ? "" : location.trim().toLowerCase(java.util.Locale.ROOT);
        if (resolved.equals("qixia_yuchan_palace")) resolved = "yuchan_palace";
        if (!LOCATIONS.containsKey(resolved)) resolved = locationFor(player);
        if (resolved == null) resolved = "";
        var data = player.getPersistentData();
        data.putBoolean(ACTIVE, true);
        data.putBoolean(REHEARSAL,creativeOverride);
        data.putString(DIMENSION,player.level().dimension().location().toString());
        data.putInt(ELAPSED, 0);
        data.putBoolean(RESOLVED, false);
        data.putInt(COUNT, count);
        data.putString(LOCATION, resolved);
        data.putDouble(X, player.getX());
        data.putDouble(Y, player.getY());
        data.putDouble(Z, player.getZ());
        if (creativeOverride) {
            // A rehearsal is a stand-alone visual cue. It must never cancel, award or resolve a real cast.
            demo(player,count,TOTAL);
        } else {
            data.putInt(QixiaUltimate.COOLDOWN_KEY,QixiaReputation.ultimateCooldownTicks());
            CombatStroke.wind(player, ART, count, 1, TOTAL-1, player.position());
        }
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "§d" + count + "剑合璧 · " + LOCATIONS.getOrDefault(resolved, "自由演示") + " · 集结开始"), true);
        sound(player, "combat.windup", .8f, .82f);
        return true;
    }

    public static boolean previewing(ServerPlayer player) {
        return active(player) && player.getPersistentData().getBoolean(REHEARSAL);
    }
    private static void demo(ServerPlayer p,int count,int ticks) {
        var data=p.getPersistentData();
        var pos=new Vec3(data.getDouble(X),data.getDouble(Y),data.getDouble(Z));
        var cue=new StrokePayload(p.getId(),PREVIEW,count,1,ticks,pos);
        // Everyone tracking the creator can observe the world pass. No forced camera or dialog.
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,cue);
    }
    private static boolean hasSword(ServerPlayer player) {
        var owner=QixiaPlayerData.identity(player);
        return owner!=null && QixiaArms.ofSword(owner).matches(player.getMainHandItem());
    }
    public static void tick(ServerPlayer player) {
        if (!active(player)) return;
        var data = player.getPersistentData();
        int elapsed = data.getInt(ELAPSED) + 1;
        data.putInt(ELAPSED, elapsed);
        boolean preview=data.getBoolean(REHEARSAL);
        if (!player.isAlive() || player.isRemoved() || player.isSpectator() || elapsed<1 || elapsed>TOTAL
                || !player.level().dimension().location().toString().equals(data.getString(DIMENSION))
                || (preview ? !player.isCreative() : !player.isCreative() && !QixiaQi.inVolume(player))
                || (!preview && !data.getBoolean(RESOLVED) && (!CombatStroke.winding(player,ART) || !hasSword(player)))) {
            stop(player);
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 anchor = new Vec3(data.getDouble(X), data.getDouble(Y), data.getDouble(Z));
        int count = Math.max(2, Math.min(7, data.getInt(COUNT) == 0 ? 7 : data.getInt(COUNT)));
        if (elapsed == 14) sound(player,"blade.union",.55f,1.32f);
        if (elapsed == 36 || elapsed == 43 || elapsed == 50) sound(player,"combat.windup",.52f,.84f+elapsed*.009f);
        if (elapsed == 59) sound(player,"blade.union",.89f,.94f);
        if (elapsed == 88) sound(player,"combat.smash",.71f,.78f);
        if (elapsed == IMPACT && !data.getBoolean(RESOLVED)) {
            if(preview){
                data.putBoolean(RESOLVED,true);
                sound(player,"combat.impact",.92f,.86f);
                demo(player,count,0);
            }else resolve(player,level,anchor);
        }
        if (elapsed >= TOTAL) {
            stop(player);
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "§d" + count + "剑归鞘 · 合璧完成"), true);
        }
    }

    private static void resolve(ServerPlayer player, ServerLevel level, Vec3 anchor) {
        var data = player.getPersistentData();
        data.putBoolean(RESOLVED, true);
        int count = Math.max(2, Math.min(7, data.getInt(COUNT) == 0 ? 7 : data.getInt(COUNT)));
        // End the windup at the same key frame as the damage. This produces a
        // visible release pose without moving the damage authority to the client.
        com.guoman.dimension.volumes.qixia.combat.CombatStroke.resolve(
                player, anchor, () -> {});
        float damage = 30.0F + QixiaPlayerData.reputation(player) / 200.0F;
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(anchor, anchor).inflate(12), entity -> entity instanceof Mob mob
                        && QixiaArtHit.permitted(player, mob)
                        && (QixiaFactionRules.hostile(player, mob)
                        || mob instanceof net.minecraft.world.entity.monster.Enemy || mob.getTarget() == player));
        for (LivingEntity victim : victims) {
            if (victim.hurt(level.damageSources().playerAttack(player), damage)) {
                Vec3 push = victim.position().subtract(anchor);
                double len = Math.max(.001, Math.sqrt(push.x * push.x + push.z * push.z));
                victim.push(push.x / len * 1.6, .55, push.z / len * 1.6);
            }
        }
        player.heal(8.0F);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
        sound(player, "combat.impact", 1.25f, .86f);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "§d" + count + "剑合璧 · 终击 " + victims.size() + " 名敌手"), true);
    }

    private static void sound(ServerPlayer player, String id, float volume, float pitch) {
        var sound = QixiaSounds.effect(id);
        if (sound != null) player.serverLevel().playSound(null, player.getX(), player.getY() + 1,
                player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void logout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)stop(player);
    }
    @net.neoforged.bus.api.SubscribeEvent
    public static void moved(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)stop(player);
    }
    public static void stopForCommand(ServerPlayer player) {
        if (player != null && player.isCreative() && previewing(player)) stop(player);
    }

    private static void stop(ServerPlayer player) {
        if (!active(player)) return;
        if (previewing(player)) demo(player,player.getPersistentData().getInt(COUNT),-1);
        else if (CombatStroke.winding(player,ART)) CombatStroke.cancel(player);
        player.getPersistentData().putBoolean(ACTIVE, false);
        player.getPersistentData().putInt(ELAPSED, 0);
        player.getPersistentData().putBoolean(RESOLVED, false);
        player.getPersistentData().remove(COUNT);
        for(String key:new String[]{LOCATION,DIMENSION,REHEARSAL,X,Y,Z})player.getPersistentData().remove(key);
    }
}

