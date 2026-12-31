package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 阵法（阵眼机制）。
 *
 * <p>原著里「七星大阵」的关键不是加多少数值，而是<b>以一人为核心，击破核心则阵型自溃</b>
 * （七名小兵合力能短暂困住大奔）。所以这里把阵法做成「一个实体阵眼 + 一片效果区」：
 * <ul>
 *   <li>阵眼是一个隐形、无碰撞的盔甲架，玩家或敌人<b>打得掉</b>——打掉就破阵；</li>
 *   <li>阵眼活着时，圈内成员持续获得减伤与回气；</li>
 *   <li>阵眼被移除后立刻停止，不留下任何残留状态。</li>
 * </ul>
 *
 * <p>这样五套阵法（渔网/磁铁/天魔/七星/北斗）都能用同一套骨架，只换半径、颜色与效果。
 */
public final class QixiaFormations {

    public static final String CORE_TAG = "qixia_formation_core";

    public record Formation(UUID caster, UUID core, ServerLevel level, Vec3 center, double radius,
                            int color, boolean buffMonsters, int life, int age) {
    }

    private static final Map<UUID, Formation> ACTIVE = new HashMap<>();
    /** 阵眼实体直查表：比按 UUID 全图扫安全也快。 */
    private static final Map<UUID, ArmorStand> CORES = new HashMap<>();

    private QixiaFormations() {
    }

    /** 起阵。{@code buffMonsters=true} 时给圈内怪物加成（魔教阵法），否则给施法者同阵营。 */
    public static Formation open(ServerPlayer caster, double radius, int color, boolean buffMonsters,
                                int durationTicks) {
        ServerLevel level = (ServerLevel) caster.level();
        ArmorStand core = EntityType.ARMOR_STAND.create(level);
        if (core == null) {
            return null;
        }
        Vec3 at = caster.position();
        core.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        core.setInvisible(true);
        core.setNoGravity(true);
        core.setInvulnerable(false);
        core.setCustomName(Component.literal("阵眼"));
        core.setCustomNameVisible(false);
        core.addTag(CORE_TAG);
        level.addFreshEntity(core);

        Formation formation = new Formation(caster.getUUID(), core.getUUID(), level, at, radius, color,
                buffMonsters, durationTicks, 0);
        ACTIVE.put(core.getUUID(), formation);
        CORES.put(core.getUUID(), core);
        QixiaFx.ring(level, at, radius, 28, color, at.y + 0.3, 0.9F);
        QixiaFx.wall(level, at, radius * 0.8, 16, color, 0.6F);
        caster.displayClientMessage(Component.literal("§d阵起：击破阵眼即可破阵"), true);
        GuomanMod.LOGGER.info("[七侠] 阵法开启 半径 {} 阵眼 {}", String.format("%.1f", radius), core.getUUID());
        return formation;
    }

    public static boolean has(UUID coreId) {
        return ACTIVE.containsKey(coreId);
    }

    public static void tick(ServerLevel level) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Formation>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Formation f = it.next().getValue();
            if (f.level() != level) {
                continue;
            }
            LivingEntity core = CORES.get(f.core());
            if (core == null || !core.isAlive() || core.isRemoved()) {
                // 阵眼没了 = 破阵，这正是原著里「击破核心则阵型自溃」
                it.remove();
                CORES.remove(f.core());
                QixiaArtHit.shock(level, f.center(), f.radius() * 0.5, 0xFFFFFF);
                level.playSound(null, f.center().x, f.center().y, f.center().z,
                        net.minecraft.sounds.SoundEvents.BEACON_DEACTIVATE,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.9F, 0.7F);
                continue;
            }
            if (f.age() + 1 >= f.life()) {
                core.discard();
                it.remove();
                CORES.remove(f.core());
                continue;
            }
            ACTIVE.put(f.core(), new Formation(f.caster(), f.core(), f.level(), f.center(), f.radius(),
                    f.color(), f.buffMonsters(), f.life(), f.age() + 1));
            apply(f, level);
            if (f.age() % 20 == 0) {
                QixiaFx.ring(level, f.center(), f.radius() * 0.85, 18, f.color(), f.center().y + 0.35, 0.55F);
            }
        }
    }

    private static void apply(Formation f, ServerLevel level) {
        AABB box = new AABB(f.center(), f.center()).inflate(f.radius());
        List<LivingEntity> inside = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e.position().distanceToSqr(f.center()) <= f.radius() * f.radius()));
        ServerPlayer caster = level.getServer() == null ? null
                : level.getServer().getPlayerList().getPlayer(f.caster());
        for (LivingEntity target : inside) {
            boolean member = f.buffMonsters()
                    ? target instanceof Monster
                    : (caster != null && target.isAlliedTo(caster));
            if (!member) {
                if(!f.buffMonsters() && caster!=null && f.age()%10==0 && !target.getUUID().equals(f.core())
                        && QixiaArtHit.permitted(caster,target))ArtSequences.cold(caster,target,32,1);
                continue;
            }
            target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1, false, false), caster);
            target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0, false, false), caster);
        }
    }

    public static List<Formation> active() {
        return new ArrayList<>(ACTIVE.values());
    }
}