package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 领域 / 结界（场效应层）。
 *
 * <p>原著里「冰封千里」「暗无天日」「七剑合璧」这类东西不是一次性 AOE，而是<b>持续存在的一块地</b>：
 * 进去就受影响、到时间自己散。这里用一张 {@code UUID → Domain} 表在服务端 tick 维持。
 *
 * <p>两条硬规则（都是从别处踩坑换来的）：
 * <ul>
 *   <li><b>用方块搭壳必须记账</b>：{@link Domain#blocks} 记下自己放过的每个坐标，
 *       收回时只还原「仍然是那块方块」的格子，玩家在领域里放的箱子不会被抹掉。</li>
 *   <li><b>壳有上限</b>：{@link #SHELL_RADIUS_LIMIT} 以上不搭壳，只走粒子。
 *       半径 16 的球壳是三千多个方块，一次性 setBlock 会卡一帧。</li>
 * </ul>
 */
public final class QixiaDomains {

    /** 超过这个半径就不再搭实体方块壳，只画粒子。 */
    public static final int SHELL_RADIUS_LIMIT = 8;
    /** 单个领域允许放置的壳方块上限，兜底防炸。 */
    private static final int SHELL_BLOCK_BUDGET = 1400;

    public enum Kind {
        /** 冰系：减速 + 冻结。 */
        FREEZE,
        /** 魔域：失明 + 虚弱。 */
        DARK,
        /** 纯伤害/合璧：每段结算一次。 */
        ULT
    }

    public static final class Domain {
        final UUID owner;
        final ServerLevel level;
        final Vec3 center;
        final double radius;
        final int color;
        final int life;
        final Kind kind;
        final Set<BlockPos> blocks = new HashSet<>();
        int age;

        Domain(UUID owner, ServerLevel level, Vec3 center, double radius, int color, int life, Kind kind) {
            this.owner = owner;
            this.level = level;
            this.center = center;
            this.radius = radius;
            this.color = color;
            this.life = life;
            this.kind = kind;
        }

        public double radius() {
            return radius;
        }

        public Kind kind() {
            return kind;
        }
    }

    private static final Map<UUID, Domain> ACTIVE = new HashMap<>();

    private QixiaDomains() {
    }

    /**
     * 开一个领域。同一个主人再开一个会先把旧的收掉（不叠层）。
     *
     * @param shell 是否用实体方块搭壳（半径超过 {@link #SHELL_RADIUS_LIMIT} 时自动忽略）
     */
    public static Domain open(ServerPlayer owner, double radius, int color, int durationTicks,
                              Kind kind, boolean shell) {
        UUID id = owner.getUUID();
        close(id);
        ServerLevel level = (ServerLevel) owner.level();
        Domain domain = new Domain(id, level, owner.position(), radius, color, durationTicks, kind);
        ACTIVE.put(id, domain);

        BlockState shellBlock = switch (kind) {
            case FREEZE -> Blocks.PACKED_ICE.defaultBlockState();
            case DARK -> Blocks.BLACK_CONCRETE.defaultBlockState();
            case ULT -> Blocks.GLASS.defaultBlockState();
        };
        if (shell && radius <= SHELL_RADIUS_LIMIT) {
            buildShell(domain, shellBlock);
        }
        QixiaArtHit.shock(level, domain.center, radius * 0.6, color);
        QixiaFx.wall(level, domain.center, radius * 0.5, 24, color, 0.9F);
        GuomanMod.LOGGER.info("[七侠] 领域开启 {} 半径 {} 时长 {}t", kind, String.format("%.1f", radius), durationTicks);
        return domain;
    }

    private static void buildShell(Domain domain, BlockState state) {
        ServerLevel level = domain.level;
        BlockPos center = BlockPos.containing(domain.center);
        int r = (int) Math.ceil(domain.radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (domain.blocks.size() >= SHELL_BLOCK_BUDGET) {
                        return;
                    }
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    // 只取一层薄壳：厚 1.3 格，太厚会连人一起埋
                    if (dist < domain.radius - 1.15 || dist > domain.radius + 0.15) {
                        continue;
                    }
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (pos.equals(center)) {
                        continue;
                    }
                    if (level.isEmptyBlock(pos) || level.getBlockState(pos).canBeReplaced()) {
                        level.setBlock(pos, state, 2);
                        domain.blocks.add(pos.immutable());
                    }
                }
            }
        }
    }

    /** 收回：只还原自己放过、且没被别人换掉的方块。 */
    public static void close(UUID ownerId) {
        Domain domain = ACTIVE.remove(ownerId);
        if (domain == null) {
            return;
        }
        BlockState expect = switch (domain.kind) {
            case FREEZE -> Blocks.PACKED_ICE.defaultBlockState();
            case DARK -> Blocks.BLACK_CONCRETE.defaultBlockState();
            case ULT -> Blocks.GLASS.defaultBlockState();
        };
        for (BlockPos pos : domain.blocks) {
            if (domain.level.getBlockState(pos).equals(expect)) {
                domain.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        domain.blocks.clear();
    }

    public static boolean has(UUID ownerId) {
        return ACTIVE.containsKey(ownerId);
    }

    public static Domain get(UUID ownerId) {
        return ACTIVE.get(ownerId);
    }

    /** 服务端每 tick 推进所有领域，由 {@link QixiaCombatEvents} 调用。 */
    public static void tick(ServerLevel level) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Domain>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Domain domain = it.next().getValue();
            if (domain.level != level) {
                continue;
            }
            domain.age++;
            if (domain.age >= domain.life) {
                close(domain.owner);
                domain.level.playSound(null, domain.center.x, domain.center.y, domain.center.z,
                        net.minecraft.sounds.SoundEvents.BEACON_DEACTIVATE,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 0.6F);
                continue;
            }
            apply(domain);
            if (domain.age % 10 == 0) {
                QixiaFx.ring(level, domain.center, domain.radius * 0.92, 20, domain.color,
                        domain.center.y + 0.4, 0.6F);
            }
        }
    }

    private static void apply(Domain domain) {
        ServerLevel level = domain.level;
        double r2 = domain.radius * domain.radius;
        AABB box = new AABB(domain.center, domain.center).inflate(domain.radius + 1.0);
        List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e.position().distanceToSqr(domain.center) <= r2);
        ServerPlayer owner = level.getServer() == null ? null
                : level.getServer().getPlayerList().getPlayer(domain.owner);

        for (LivingEntity target : inside) {
            if (target == owner) {
                continue;
            }
            boolean ally = owner==null || !QixiaArtHit.permitted(owner,target);
            switch (domain.kind) {
                case FREEZE -> {
                    if (!ally) {
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false), owner);
                        target.setTicksFrozen(Math.max(target.getTicksFrozen(), 100));
                    }
                }
                case DARK -> {
                    if (!ally) {
                        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false), owner);
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1, false, false), owner);
                    }
                }
                case ULT -> {
                    if (!ally && domain.age % 20 == 0) {
                        target.hurt(level.damageSources().indirectMagic(owner, owner), (float) (1.2 + domain.radius * 0.25));
                        QixiaFx.impact(level, target.position().add(0.0, 1.0, 0.0), domain.color, 0.7F);
                    }
                }
                default -> {
                }
            }
        }
    }

    /** 给 HUD / 调试用：当前所有活着的领域。 */
    public static List<Domain> active() {
        return new ArrayList<>(ACTIVE.values());
    }
}