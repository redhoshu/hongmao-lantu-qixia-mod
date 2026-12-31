package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 本命剑法自检（{@code GUOMAN_ART_PROBE=1}）。
 *
 * <p>不是"能编译就算过"：逐门剑法真的施放一次，看四件事——
 * 施放返回成功、内力扣了、冷却置上、眼前那只靶子掉了多少血。
 *
 * <p>量血要等 15 tick：大奔的落雷是错时落下的、达达的旋风是三段脉冲，
 * 放手当帧就量会误判成 0 伤害（第一版就踩过这个坑）。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaArtProbeServer {

    private static final Map<UUID, Integer> START = new HashMap<>();
    private static final Map<UUID, net.minecraft.world.phys.Vec3> POS_BEFORE = new HashMap<>();
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    /** 石台台心，每门剑法开拍前把人放回来。 */
    private static net.minecraft.world.phys.Vec3 HOME;
    private static final int WARMUP = 40;
    private static final int STEP = 30;
    private static final int SETTLE = 15;

    private static final class Pending {
        final QixiaArts.Art art;
        final int index;
        final Zombie dummy;
        final int qiBefore;
        final boolean cast;
        final int castAt;
        final float hpBefore;

        Pending(QixiaArts.Art art, int index, Zombie dummy, int qiBefore, boolean cast, int castAt, float hpBefore) {
            this.art = art;
            this.index = index;
            this.dummy = dummy;
            this.qiBefore = qiBefore;
            this.cast = cast;
            this.castAt = castAt;
            this.hpBefore = hpBefore;
        }
    }

    private QixiaArtProbeServer() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_ART_PROBE"))) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        int start = START.computeIfAbsent(player.getUUID(), uuid -> {
            giveSwords(player);
            GuomanMod.LOGGER.info("[七侠] 剑法自检开始：{}", player.getGameProfile().getName());
            return player.tickCount;
        });

        Pending pending = PENDING.get(player.getUUID());
        if (pending != null) {
            if (player.tickCount - pending.castAt < SETTLE) {
                return;
            }
            settle(player, pending);
            PENDING.remove(player.getUUID());
            return;
        }

        int elapsed = player.tickCount - start;
        if (elapsed < WARMUP || (elapsed - WARMUP) % STEP != 0) {
            return;
        }
        int index = (elapsed - WARMUP) / STEP;
        QixiaArts.Art[] arts = QixiaArts.Art.values();
        if (index >= arts.length) {
            if (index == arts.length) {
                GuomanMod.LOGGER.info("[七侠] 剑法自检：7/7 门全部施放完毕");
                QixiaNotice.push(player, Component.literal("[自检] 七门本命剑法施放完毕"));
            }
            return;
        }
        PENDING.put(player.getUUID(), castOne(player, arts[index], index));
    }

    private static void giveSwords(ServerPlayer player) {
        int slot = 0;
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            player.getInventory().setItem(slot++, new ItemStack(QixiaItems.sword(identity).get()));
        }
        QixiaQi.fill(player);

        // 头顶搭一块 25×25 石台当"摄影棚"：四周开阔（第三人称镜头不会被挤进模型里），
        // 又踩得着地（跨步位移要求 onGround）
        ServerLevel level = player.serverLevel();
        var spawn = level.getSharedSpawnPos();
        // 抬到高空再搭：贴着出生点搭容易被山体包住，镜头嵌在石头里会盖一层"方块内"贴图，
        // 第一人称的手和靶子全被糊掉（v9.0 自检卡了这一轮）
        var base = new net.minecraft.core.BlockPos(spawn.getX(),
                Math.max(spawn.getY() + 30, 110), spawn.getZ());
        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                level.setBlockAndUpdate(base.offset(dx, -1, dz),
                        net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState());
                for (int dy = 0; dy <= 14; dy++) {
                    level.setBlockAndUpdate(base.offset(dx, dy, dz),
                            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                }
            }
        }
        player.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        HOME = new net.minecraft.world.phys.Vec3(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        player.fallDistance = 0.0F;
        player.setXRot(14.0F);
        player.setNoGravity(false);
        // 创造模式的飞行会让 onGround 恒为 false，跨步位移永远不触发；自检一律切生存
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        level.setDayTime(5000L);
    }

    private static Pending castOne(ServerPlayer player, QixiaArts.Art art, int index) {
        ServerLevel level = player.serverLevel();
        // 每门开拍前站回台心：上一门的跨步/突进会把人挪到台边，
        // 留着不管会让"前方脚下是不是实地"的判断假失败
        if (HOME != null) {
            player.teleportTo(HOME.x, HOME.y, HOME.z);
            player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            player.fallDistance = 0.0F;
        }
        // 直接写身份键：走 setIdentity 会每门刷两条聊天，截图全被文字糊住
        player.getPersistentData().putString(QixiaPlayerData.IDENTITY, art.identity().id());
        QixiaQi.fill(player);
        QixiaArts.clearCooldown(player, art);
        player.getInventory().selected = index;

        Zombie dummy = EntityType.ZOMBIE.create(level);
        if (dummy != null) {
            var look = player.getLookAngle();
            dummy.moveTo(player.getX() + look.x * 3.0, player.getY(), player.getZ() + look.z * 3.0,
                    level.random.nextFloat() * 360.0F, 0.0F);
            dummy.setNoAi(true);
            dummy.setNoGravity(true);
            var maxHp = dummy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(200.0);
                dummy.setHealth(200.0F);
            }
            dummy.setInvulnerable(false);
            level.addFreshEntity(dummy);
        }

        int qiBefore = QixiaQi.get(player);
        float hpBefore = dummy == null ? 0.0F : dummy.getHealth();
        POS_BEFORE.put(player.getUUID(), player.position());
        boolean ok = QixiaArts.cast(player, art, 1.0F);
        return new Pending(art, index, dummy, qiBefore, ok, player.tickCount, hpBefore);
    }

    private static void settle(ServerPlayer player, Pending p) {
        int qiAfter = QixiaQi.get(player);
        int cd = QixiaArts.cooldownTicks(player, p.art);
        float lost;
        if (p.dummy == null) {
            lost = -1.0F;
        } else if (p.dummy.isDeadOrDying()) {
            lost = p.hpBefore;
        } else {
            lost = p.hpBefore - p.dummy.getHealth();
        }
        var startPos = POS_BEFORE.remove(player.getUUID());
        double moved = startPos == null ? -1.0 : Math.hypot(player.getX() - startPos.x, player.getZ() - startPos.z);
        boolean pass = p.cast && qiAfter < p.qiBefore && cd > 0 && lost > 0;
        GuomanMod.LOGGER.info("[七侠] 剑法自检 {} {}：施放={} 内力 {}→{} 冷却={}t 靶子掉血={} 前踏={}格 落地={} → {}",
                p.index + 1, p.art.cn(), p.cast, p.qiBefore, qiAfter, cd,
                lost < 0 ? "无靶" : String.format("%.1f", lost), String.format("%.2f", moved), player.onGround(), pass ? "OK" : "FAIL");
        if (p.dummy != null && !p.dummy.isDeadOrDying()) {
            p.dummy.discard();
        }
        QixiaNotice.push(player, Component.literal((pass ? "✔ " : "✘ ") + p.art.cn()
                + " 掉血 " + String.format("%.1f", lost)));
    }
}






