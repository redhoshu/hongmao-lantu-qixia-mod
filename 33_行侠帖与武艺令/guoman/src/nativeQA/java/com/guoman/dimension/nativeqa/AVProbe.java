package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaFoeGear;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntities;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntities;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastRole;
import com.mojang.logging.LogUtils;
import com.pla.annoyingvillagers.config.AnnoyingVillagersSpawnConfig;
import com.pla.annoyingvillagers.entity.goal.BowLineOfSightGoal;
import com.pla.annoyingvillagers.entity.goal.LockedRandomStrollGoal;
import com.pla.annoyingvillagers.entity.goal.RecoverWeaponInCombatGoal;
import com.pla.annoyingvillagers.entity.goal.RetargetCloserThreatGoal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.List;

/** Direct checks of the AV instances actually mounted on Guoman entities in an integrated world. */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class AVProbe {
    private static int ticks;
    private static final boolean ENABLED = "1".equals(System.getenv("GUOMAN_AV_PROBE"));
    private static <G extends Goal> G find(GoalSelector selector, Class<G> type) {
        return selector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(type::isInstance).map(type::cast).findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing " + type.getName()));
    }
    private static void require(boolean ok, String check) {
        if (!ok) throw new IllegalStateException(check);
        LogUtils.getLogger().info("[AVProbe] pass {}", check);
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (!ENABLED || ticks >= 150 || !(event.getLevel() instanceof ServerLevel level)
                || level.players().isEmpty() || ++ticks != 150) return;
        var spawned = new ArrayList<Entity>();
        try {
            var origin = level.players().getFirst().blockPosition().east(6);
            double x = origin.getX() + 0.5, z = origin.getZ() + 0.5;
            double y = Math.max(origin.getY(), level.getHeight(Heightmap.Types.MOTION_BLOCKING,
                    origin.getX(), origin.getZ())) + 12;
            var guard = QixiaFoeEntities.type(QixiaFoeVariant.LOU_LUO).create(level);
            var near = EntityType.IRON_GOLEM.create(level);
            var far = EntityType.IRON_GOLEM.create(level);
            var bow = QixiaFoeEntities.type(QixiaFoeVariant.GONG_SHOU).create(level);
            var cast = QixiaCastEntities.type(QixiaCastRole.MA_SANNIANG).create(level);
            var tiger = HeartTigerEntities.type().create(level);
            guard.moveTo(x, y, z);
            near.moveTo(x + 3, y, z);
            level.getChunkAt(guard.blockPosition());
            far.moveTo(x, y, z + 24);
            cast.moveTo(x, y, z + 1);
            tiger.moveTo(x, y, z + 2);
            bow.moveTo(x, y, z - 1);
            // The AV search must see a real candidate in the level. No player hits, block
            // changes or unrelated entities take part, and no test entity survives this tick.
            for (var entity : List.of(guard, near, cast, tiger, bow)) {
                spawned.add(entity);
                if (!level.addFreshEntity(entity)) throw new IllegalStateException("failed to add " + entity);
            }
            find(guard.goalSelector, LockedRandomStrollGoal.class);
            find(tiger.targetSelector, RetargetCloserThreatGoal.class);
            require(tiger.goalSelector.getAvailableGoals().stream().anyMatch(g ->
                    g.getGoal() instanceof com.pla.annoyingvillagers.clazz.DangerousReaction),
                    "stroll, boss targeting and AV evasion installed");
            guard.setTarget(far);
            near.setTarget(guard);
            var retarget = find(guard.targetSelector, RetargetCloserThreatGoal.class);
            LogUtils.getLogger().info("[AVProbe] scan target {} / {} difficulty={} local={} test={} canAttack={} dist={} time={} line={} inaction={} restrict={} vis={} friends={}",
                    guard.getTarget(), near.getTarget(),level.getDifficulty(),
                    level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,guard.getBoundingBox().inflate(8)).size(),
                    net.minecraft.world.entity.ai.targeting.TargetingConditions.forCombat().range(28).test(guard,near),guard.canAttack(near),
                    guard.distanceTo(near),guard.tickCount,guard.hasLineOfSight(near),
                    yesman.epicfight.world.capabilities.EpicFightCapabilities.getEntityPatch(guard,yesman.epicfight.world.capabilities.entitypatch.MobPatch.class).getEntityState().inaction(),
                    guard.isWithinRestriction(near.blockPosition()),guard.getSensing().hasLineOfSight(near),
                    com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(guard,near));
            require(retarget.canUse(), "closer attacker eligible");
            retarget.start();
            require(guard.getTarget() == near, "switch to closer attacker");
            retarget.stop();

            near.setTarget(cast);
            cast.setTarget(far);
            var counter = find(cast.targetSelector, RetargetCloserThreatGoal.class);
            require(counter.canUse(), "hostile cast target");
            counter.start();
            require(cast.getTarget() == near && cast.brain().getMemory(
                    net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET).orElse(null) == near,
                    "AV target in cast brain");
            counter.stop();
            tiger.setPresiding(true);
            tiger.setTarget(near);
            require(tiger.combatLocked() && tiger.getTarget() == null, "presiding boss lock");
            bow.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(QixiaFoeGear.FOE_BOW.get()));
            bow.setTarget(far);
            var sight = find(bow.goalSelector, BowLineOfSightGoal.class);
            require(sight.canUse(), "archer repositions beyond range");
            bow.setTarget(near);
            near.moveTo(x + 2, y, z - 1);
            require(!sight.canUse(), "archer yields to Epic Fight up close");

            guard.setCanPickUpLoot(true);
            guard.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            var recover = find(guard.goalSelector, RecoverWeaponInCombatGoal.class);
            require(level.getEntitiesOfClass(ItemEntity.class, guard.getBoundingBox().inflate(6)).isEmpty(),
                    "isolated recovery test");
            var item = new ItemEntity(level, x + 1.2, y, z, new ItemStack(Items.IRON_SWORD));
            spawned.add(item);
            item.setDefaultPickUpDelay();
            require(level.addFreshEntity(item) && !recover.canUse(), "pickup delay honored");
            item.setNoPickUpDelay();
            require(recover.canUse(), "recover weapon eligible");
            recover.start();
            recover.tick();
            recover.stop();
            require(guard.getMainHandItem().is(Items.IRON_SWORD) && item.isRemoved(),
                    "recover actual dropped sword");
            int weight = 0;
            for (String id : List.of("villager_scout", "villager_scout_captain", "purple_villager_knight",
                    "red_villager_knight", "blue_villager_knight", "green_villager_knight", "steve", "alex",
                    "chris", "blue_demon", "low_shadow_herobrine_clone", "herobrine_clone", "shadow_herobrine_clone",
                    "transporter_herobrine_clone", "armored_herobrine", "herobrine_7", "herobrine_greg"))
                weight += AnnoyingVillagersSpawnConfig.getSpawnConfig(id).weight();
            require(weight == 0, "AV natural spawn weights = 0");
            LogUtils.getLogger().info("[AVProbe] PASS");
        } catch (Throwable error) {
            LogUtils.getLogger().error("[AVProbe] FAIL", error);
        } finally {
            for (var entity : spawned) if (!entity.isRemoved()) entity.discard();
        }
    }
}
