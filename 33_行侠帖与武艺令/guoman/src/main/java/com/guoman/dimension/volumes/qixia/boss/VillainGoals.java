package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.volumes.qixia.BattleLine;
import com.guoman.dimension.volumes.qixia.JianghuPosts;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastRole;
import com.pla.annoyingvillagers.clazz.DangerousReaction;
import com.pla.annoyingvillagers.rig.RigAnimationId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.gameasset.Animations;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.incite.QixiaInciteRuntime;
import com.guoman.dimension.volumes.qixia.npc.EquipmentRules;
import com.pla.annoyingvillagers.entity.goal.BowLineOfSightGoal;
import com.pla.annoyingvillagers.entity.goal.LockedRandomStrollGoal;
import com.pla.annoyingvillagers.entity.goal.RecoverWeaponInCombatGoal;
import com.pla.annoyingvillagers.entity.goal.RetargetCloserThreatGoal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.neoforged.neoforge.event.EventHooks;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Annoying Villagers 2.0.8 owns tactical decisions, Epic Fight owns melee animations and hits.
 * Respect the story director, explicit duels and squad orders before allowing a goal to take over.
 */
public final class VillainGoals {
    private VillainGoals() {}

    public static void install(PathfinderMob actor, GoalSelector goals, GoalSelector targets) {
        if (actor instanceof QixiaCastEntity cast && !cast.role().hostile()) return;
        if (actor instanceof QixiaFoeEntity foe && foe.variant() == QixiaFoeVariant.ZHENG_PAI_BING) return;

        targets.addGoal(0, new RetargetCloserThreatGoal(actor, actor instanceof HeartTigerEntity ? 5 : 7) {
            @Override public boolean canUse() {
                if (!autonomous(actor) || actor.getPersistentData().getLong("guoman:cp_hate_until")
                        > actor.level().getGameTime()) return false;
                if (actor.getTarget() != null && actor.getLastHurtByMob() == actor.getTarget()
                        && actor.tickCount - actor.getLastHurtByMobTimestamp() < 40) return false;
                return super.canUse();
            }

            @Override protected boolean canAttack(LivingEntity candidate, TargetingConditions conditions) {
                return !QixiaFactionRules.friendly(actor, candidate) && BattleLine.accepts(actor, candidate)
                        && super.canAttack(candidate, conditions);
            }

            @Override public void start() {
                super.start();
                if (actor instanceof QixiaCastEntity cast && cast.getTarget() != null) {
                    cast.brain().setMemory(MemoryModuleType.ATTACK_TARGET, cast.getTarget());
                    cast.brain().eraseMemory(MemoryModuleType.WALK_TARGET);
                }
            }
        });

        if (actor instanceof HeartTigerEntity) goals.addGoal(0, new Evasion(actor, 55, 0.48F));
        if (actor instanceof QixiaCastEntity cast && cast.role() == QixiaCastRole.MA_SANNIANG)
            goals.addGoal(0, new Evasion(actor, 46, 0.67F));
        if (!(actor instanceof QixiaFoeEntity soldier)) return;
        switch (soldier.variant()) {
            case HEI_XIAOHU -> goals.addGoal(0, new Evasion(actor, 39, 0.64F));
            case ZHU_WUJIE -> goals.addGoal(0, new Evasion(actor, 72, 0.52F));
            case NIU_XUANFENG -> goals.addGoal(0, new Evasion(actor, 95, 0.28F));
            default -> { }
        }
        if (soldier.variant() == QixiaFoeVariant.GONG_SHOU) {
            goals.addGoal(1, new BowLineOfSightGoal(soldier, 1.15, 5.0, 17.0) {
                private boolean mayMove() {
                    var target = soldier.getTarget();
                    return target != null && soldier.distanceToSqr(target) >= 9 && ready(soldier)
                            && BattleLine.accepts(soldier, target)
                            && !QixiaFactionRules.friendly(soldier, target);
                }
                @Override public boolean canUse() { return mayMove() && super.canUse(); }
                @Override public boolean canContinueToUse() { return mayMove() && super.canContinueToUse(); }
            });
        }

        if (soldier.variant().isBossLike() || soldier.variant() == QixiaFoeVariant.QI_CAI_ZHU) return;
        goals.addGoal(5, new LockedRandomStrollGoal(soldier, 0.88) {
            private boolean roams() {
                return autonomous(soldier) && JianghuPosts.home(soldier) == null
                        && QixiaFoeSystem.escortOwner(soldier) == null;
            }
            @Override public boolean canUse() { return roams() && super.canUse(); }
            @Override public boolean canContinueToUse() { return roams() && super.canContinueToUse(); }
        });
        switch (soldier.variant()) {
            case GONG_SHOU, LEI_SHOU, YI_SHI, CHI_HOU -> { } // Their main hand is a role-specific tool.
            default -> goals.addGoal(0, new RecoverWeaponInCombatGoal(soldier, 1.15, 6.0) {
                @Override public boolean canUse() {
                    return soldier.tickCount % 5 == 0 && mayRecover(soldier) && super.canUse();
                }
                @Override public boolean canContinueToUse() {
                    return super.canContinueToUse() && mayRecover(soldier);
                }
                @Override public void stop() {
                    // AV saves the old target on start. New orders received during recovery take priority.
                    var current = soldier.getTarget();
                    super.stop();
                    if (soldier.getTarget() != current) soldier.setTarget(current);
                }
            });
        }
    }

    /**
     * AV's stock danger sensor only understands its own rig animations. Adapt the input to
     * Epic Fight's pre-delay (phase 1), retaining AV's committed retreat and side impulse.
     */
    private static final class Evasion extends Goal implements DangerousReaction {
        private final PathfinderMob actor;
        private final int cooldown;
        private final float chance;
        private int nextTry;
        private int until;

        Evasion(PathfinderMob actor, int cooldown, float chance) {
            this.actor = actor;
            this.cooldown = cooldown;
            this.chance = chance;
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override public boolean canUse() {
            var target = actor.getTarget();
            if (actor.tickCount < nextTry || target == null || !target.isAlive() || target.isSpectator()
                    || !actor.onGround() || actor.isPassenger() || actor.isUsingItem() || actor.hurtTime > 0
                    || actor.distanceToSqr(target) > 12.25 || !ready(actor) || BattleLine.occupied(actor)
                    || !BattleLine.accepts(actor, target) || !actor.hasLineOfSight(target)) return false;
            LivingEntityPatch<?> attacker = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
            LivingEntityPatch<?> self = EpicFightCapabilities.getEntityPatch(actor, LivingEntityPatch.class);
            if (attacker == null || self == null || attacker.getEntityState().getLevel() != 1
                    || self.getEntityState().getLevel() != 0 || self.getEntityState().movementLocked()
                    || self.getEntityState().attacking()) return false;
            Vec3 back = actor.position().subtract(target.position()).multiply(1, 0, 1).normalize();
            if (target.getLookAngle().dot(back) < 0.45 || actor.getLookAngle().dot(back) > -0.55) return false;
            // Roll the decision once per incoming attack. No perfect dodges and no repeated rolls.
            nextTry = actor.tickCount + 16;
            if (actor.getRandom().nextFloat() >= chance) return false;
            for (int i = 1; i <= 4; i++) {
                Vec3 delta = back.scale(i);
                var box = actor.getBoundingBox().move(delta);
                BlockPos floor = BlockPos.containing(actor.position().add(delta).add(0, -0.2, 0));
                if (!actor.level().getWorldBorder().isWithinBounds(box) || !actor.level().noCollision(actor, box)
                        || actor.level().containsAnyLiquid(box)
                        || !actor.level().getBlockState(floor).isFaceSturdy(actor.level(), floor, Direction.UP))
                    return false;
            }
            return true;
        }

        @Override public RigAnimationId getDangerousReactionAnimation(Mob mob) {
            return RigAnimationId.STEP_BACKWARD;
        }

        @Override public void start() {
            nextTry = actor.tickCount + cooldown;
            var target = actor.getTarget();
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(actor, LivingEntityPatch.class);
            if (target == null || patch == null || !ready(actor) || patch.getEntityState().getLevel() != 0) return;
            performCommittedDangerousReaction(actor);
            if (!DangerousReaction.isPerformingDangerousReaction(actor)) return;
            // Keep the lateral variation, attenuate the impulse since EF has its own root motion.
            actor.setDeltaMovement(actor.getDeltaMovement().multiply(0.38, 1, 0.38));
            patch.playAnimationSynchronized(Animations.BIPED_STEP_BACKWARD, 0);
            until = actor.tickCount + 7;
        }

        @Override public boolean canContinueToUse() {
            return actor.tickCount < until && actor.hurtTime == 0 && actor.getTarget() != null
                    && (!(actor instanceof HeartTigerEntity tiger) || !tiger.combatLocked());
        }
    }

    static boolean ready(PathfinderMob actor) {
        if (!actor.isAlive() || actor.isNoAi() || actor.isSleeping()
                || actor instanceof HeartTigerEntity tiger && tiger.combatLocked()) return false;
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(actor, LivingEntityPatch.class);
        return patch == null || !patch.getEntityState().inaction() && !patch.isStunned();
    }

    private static boolean autonomous(PathfinderMob actor) {
        return !actor.getPersistentData().hasUUID(QixiaFoeSystem.RING)
                && !QixiaInciteRuntime.isIncited(actor) && !BattleLine.occupied(actor) && ready(actor);
    }

    private static boolean mayRecover(QixiaFoeEntity soldier) {
        if (!soldier.getMainHandItem().isEmpty() || soldier.getTarget() == null
                || !soldier.canPickUpLoot() || !autonomous(soldier)
                || !EventHooks.canEntityGrief(soldier.level(), soldier)) return false;
        // Upstream chooses its own nearest weapon. Veto the entire action when any candidate
        // is protected, reserved for a player, has a pickup delay, or is behind a wall.
        return soldier.level().getEntitiesOfClass(ItemEntity.class, soldier.getBoundingBox().inflate(6), drop -> {
            var item = drop.getItem().getItem();
            return (item instanceof SwordItem || item instanceof DiggerItem || item instanceof TridentItem)
                    && (drop.getOwner() instanceof Player || !EquipmentRules.permitted(soldier, drop)
                    || !EquipmentRules.compatible(soldier, drop.getItem()));
        }).isEmpty();
    }
}
