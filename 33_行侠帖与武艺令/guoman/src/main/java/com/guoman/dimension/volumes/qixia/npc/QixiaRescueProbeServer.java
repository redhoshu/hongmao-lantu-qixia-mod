package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.GuomanMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 倒地救援自检（{@code GUOMAN_RESCUE_PROBE=1}）。
 *
 * <p>真跑一遍：把玩家一掌打到 0 血，看四件事——没死、倒地状态上去了、侠士真的生成并走过来、
 * 结算后血量回升且冷却置上。中间每 10 tick 打一行距离日志，卡在哪一目了然。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaRescueProbeServer {

    private static final Map<UUID, Integer> START = new HashMap<>();
    private static final Map<UUID, Integer> ELAPSED = new HashMap<>();
    private static final Map<UUID, Integer> RESCUED_AT = new HashMap<>();
    private static final int WARMUP = 90;

    private QixiaRescueProbeServer() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_RESCUE_PROBE"))) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        int start = START.computeIfAbsent(player.getUUID(), uuid -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getAbilities().invulnerable = false;
            player.onUpdateAbilities();
            player.setHealth(player.getMaxHealth());
            var spawn = level.getSharedSpawnPos();
            player.teleportTo(spawn.getX() + 0.5D, spawn.getY() + 1.0D, spawn.getZ() + 0.5D);
            player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            player.setXRot(10.0F);
            GuomanMod.LOGGER.info("[救援自检] 开始：{} 于次元 {}，血量 {}",
                    player.getGameProfile().getName(), level.dimension().location(),
                    String.format("%.1f", player.getHealth()));
            return player.tickCount;
        });

        int elapsed = ELAPSED.merge(player.getUUID(), 1, Integer::sum) - 1;
        if (elapsed == WARMUP) {
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(player.blockPosition()).inflate(48.0D)).forEach(net.minecraft.world.entity.Entity::discard);
            player.getPersistentData().putInt(QixiaRescue.KEY_COOLDOWN, 0);
            QixiaRescue.clear(player);
            player.setHealth(6.0F);
            float before = player.getHealth();
            boolean hurt = player.hurt(level.damageSources().generic(), 1000.0F);
            GuomanMod.LOGGER.info("[救援自检] hurt()={} 难度={} 无敌帧={} 血量={}",
                    hurt, level.getDifficulty(), player.invulnerableTime, player.getHealth());
            GuomanMod.LOGGER.info("[救援自检] 模式={} 能力无敌={} isInvulnerable={} 创造={}",
                    player.gameMode.getGameModeForPlayer(), player.getAbilities().invulnerable,
                    player.isInvulnerable(), player.isCreative());
            GuomanMod.LOGGER.info("[救援自检] 施加致死伤害 1000，倒地状态={} 倒地剩余={}t 血量={}",
                    QixiaRescue.isDown(player), QixiaRescue.downTicks(player),
                    String.format("%.1f", player.getHealth()));
            if (!QixiaRescue.isDown(player)) {
                GuomanMod.LOGGER.error("[救援自检] FAIL：致死伤害直接把人打死了，倒地机制没接住（原血量 {}）", before);
            }
            return;
        }
        if (elapsed < WARMUP) {
            return;
        }

        if (QixiaRescue.isDown(player)) {
            List<QixiaHeroEntity> heroes = level.getEntitiesOfClass(QixiaHeroEntity.class,
                    new AABB(player.blockPosition()).inflate(24.0D), QixiaHeroEntity::isRescuing);
            // 自检时把镜头掰向救援者，否则截图里只看得到地面
            if (!heroes.isEmpty()) {
                QixiaHeroEntity hero = heroes.get(0);
                double dx = hero.getX() - player.getX();
                double dz = hero.getZ() - player.getZ();
                double dy = hero.getEyeY() - player.getEyeY();
                double horiz = Math.sqrt(dx * dx + dz * dz);
                float yaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
                player.setYRot(yaw);
                player.setYHeadRot(yaw);
                player.setXRot((float) (-Math.atan2(dy, Math.max(0.01D, horiz)) * 180.0D / Math.PI));
            }
            if ((elapsed - WARMUP) % 10 == 0) {
                String dist = heroes.isEmpty() ? "无" :
                        String.format("%.2f 格（%s）type=%s 隐身=%s yaw=%.0f", heroes.get(0).distanceTo(player), heroes.get(0).identity().cn(), net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(heroes.get(0).getType()), heroes.get(0).isInvisible(), heroes.get(0).getYRot());
                GuomanMod.LOGGER.info("[救援自检] t+{} 倒地剩余={}t 血量={} 侠士距离={}",
                        elapsed - WARMUP, QixiaRescue.downTicks(player),
                        String.format("%.1f", player.getHealth()), dist);
            }
            return;
        }

        if (!RESCUED_AT.containsKey(player.getUUID())) {
            RESCUED_AT.put(player.getUUID(), elapsed);
            boolean healed = player.getHealth() > 1.5F;
            boolean buffed = player.getEffect(net.minecraft.world.effect.MobEffects.REGENERATION) != null;
            boolean cd = player.getPersistentData().getInt(QixiaRescue.KEY_COOLDOWN) > 0;
            boolean pass = healed && buffed && cd;
            GuomanMod.LOGGER.info("[救援自检] 结算：血量={}/{} 回血={} 再生={} 冷卻={} → {}",
                    String.format("%.1f", player.getHealth()), String.format("%.1f", player.getMaxHealth()),
                    healed, buffed, cd, pass ? "OK" : "FAIL");
            return;
        }

        if (elapsed - RESCUED_AT.get(player.getUUID()) == 60) {
            GuomanMod.LOGGER.info("[救援自检] 收工：倒地状态={} 冷却剩余={}t",
                    QixiaRescue.isDown(player),
                    player.getPersistentData().getInt(QixiaRescue.KEY_COOLDOWN));
        }
    }
}










