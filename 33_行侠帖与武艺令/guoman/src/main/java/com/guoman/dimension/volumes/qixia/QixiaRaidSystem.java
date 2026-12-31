package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeSystem;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * 猪无戒劫村（v12.1）。
 *
 * <p>设定里他就是个带人抢东西的：打不过七侠，专挑人多的地方下手。
 * 所以不做"地图上随机刷一只"，而是——<b>玩家在村子里站一会儿，他就带人从村外摸进来</b>。
 * 村民少于三户不算村子（一个流浪商人不值得他跑一趟），他已经在附近也不重复刷。
 *
 * <p>冷却按玩家算，一个人十分钟最多招来一次；离村、跑远、或者把他打死都算过完这一场。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaRaidSystem {

    /** 巡检间隔：10 秒看一次，够快也不至于每帧扫村民。 */
    private static final int INTERVAL = 200;
    /** 一个人多久能被盯上一次（10 分钟）。 */
    private static final long COOLDOWN = 12_000L;
    /** 村子判定：周围 24 格内至少这么多村民。 */
    private static final int VILLAGERS_FOR_VILLAGE = 3;

    private static final Map<UUID, Long> LAST_RAID = new WeakHashMap<>();

    private QixiaRaidSystem() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        // v16.59：魔教只在自己那方地界活动——主世界一个妖物都不刷，
        // 想打它们就得推门进七侠世界（否则住家旁边天天有号角，成了刷怪笼）
        if (!QixiaFoeSystem.isFoeTerritory(level)) {
            return;
        }
        if (level.players().isEmpty()) {
            return;
        }
        if (level.getGameTime() % INTERVAL != 0L) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            tryRaid(level, player);
        }
    }

    private static void tryRaid(ServerLevel level, ServerPlayer player) {
        if(player.isCreative()||player.isSpectator()||!player.isAlive()||QixiaScenery.audience(player))return;
        Long last = LAST_RAID.get(player.getUUID());
        if (last != null && level.getGameTime() - last < COOLDOWN) {
            return;
        }
        int villagers = level.getEntitiesOfClass(Villager.class,
                player.getBoundingBox().inflate(24.0D)).size();
        boolean village = villagers >= VILLAGERS_FOR_VILLAGE;
        // v16.57：他要的是"抢得到东西的地方"。村子里必来；荒郊野外也来——
        // 但只给三成机会，不然玩家一出门就被堵，变成刷怪笼而不是剧情。
        if (!village && level.getRandom().nextFloat() > 0.30F) {
            return;
        }
        boolean already = !level.getEntitiesOfClass(QixiaFoeEntity.class,
                player.getBoundingBox().inflate(48.0D),
                foe -> foe.variant() == QixiaFoeVariant.ZHU_WUJIE).isEmpty();
        if (already) {
            return;
        }
        if (FieldPatrol.send(level,player,FieldPatrol.Kind.ROAD)) {
            LAST_RAID.put(player.getUUID(), level.getGameTime());
        }
    }

    /** 在玩家背对的方向 18~24 格处放下猪无戒与两个喽啰。 */
    public static QixiaFoeEntity spawn(ServerLevel level, ServerPlayer player) {
        // 命令也能调到这里：出了七侠世界一律不接
        if (!QixiaFoeSystem.isFoeTerritory(level)) {
            return null;
        }
        Vec3 look = player.getLookAngle();
        double angle = Math.atan2(look.z, look.x) + Math.PI + (level.getRandom().nextDouble() - 0.5) * 0.8;
        double distance = 18.0 + level.getRandom().nextDouble() * 6.0;
        BlockPos raw = BlockPos.containing(
                player.getX() + Math.cos(angle) * distance,
                player.getY(),
                player.getZ() + Math.sin(angle) * distance);
        BlockPos stand = QixiaHeroEntities.standAt(level, raw);
        if (stand.distSqr(raw) > 64.0D) {
            // 落点太偏（掉悬崖、卡山体），这一趟算了，下次再说
            return null;
        }
        QixiaFoeEntity boss = raise(level, stand, angle, player);
        if (boss == null) {
            return null;
        }
        level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(),
                SoundSource.HOSTILE, 1.0F, 0.85F);
        QixiaNotice.push(player, Component.literal("！号角从村外响起来——猪无戒带着人奔这边来了。")
                .withStyle(ChatFormatting.RED));
        GuomanMod.LOGGER.info("[七侠] 猪无戒劫村：{} @ {}", level.getGameTime(), stand);
        return boss;
    }

    /**
     * 在 stand 起一波：猪无戒站在正中，两侧各一个喽啰，统一锁定 target。
     *
     * <p>拆出来是为了自检能在没有玩家的情况下量"这一波到底几只、站在哪"；
     * 战斗中 target 就是那个站在村里的玩家。
     */
    public static QixiaFoeEntity raise(ServerLevel level, BlockPos stand, double angle,
                                       net.minecraft.world.entity.LivingEntity target) {
        // v16.57：随从数走统一编制表（猪无戒 4 名喽啰），由 QixiaFoeSystem 负责绑定跟班
        QixiaFoeEntity boss = QixiaFoeSystem.spawnWithEscorts(level, QixiaFoeVariant.ZHU_WUJIE,
                new Vec3(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D), target);
        if (boss == null) {
            return null;
        }
        return boss;
    }
}
