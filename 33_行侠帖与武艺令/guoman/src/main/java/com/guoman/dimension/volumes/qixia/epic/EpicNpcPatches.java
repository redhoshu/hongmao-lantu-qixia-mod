package com.guoman.dimension.volumes.qixia.epic;

import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntities;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntities;
import com.guoman.dimension.volumes.qixia.npc.QixiaElder;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.registry.EntityPatchRegistryEvent;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.Factions;
import yesman.epicfight.world.capabilities.entitypatch.HumanoidMobPatch;
import yesman.epicfight.world.entity.ai.goal.AnimatedAttackGoal;
import yesman.epicfight.world.entity.ai.goal.TargetChasingGoal;

import java.util.List;
import java.util.function.BiConsumer;
import static yesman.epicfight.registry.entries.EpicFightAttributes.*;

public final class EpicNpcPatches {
    private EpicNpcPatches() {}

    public static void install(IEventBus bus) {
        EpicWeapons.PRESETS.register(bus);
        PlayerSchools.SETS.register(bus);
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(event -> {
            if(event.getEntityPatch().getOriginal() instanceof net.minecraft.server.level.ServerPlayer p
                    && (com.guoman.dimension.volumes.qixia.combat.EpicArts.casting(p)
                        || com.guoman.dimension.volumes.qixia.chord.Gathering.bound(p)))event.cancel();
        });
        bus.addListener(EpicNpcPatches::attributes);
        bus.addListener(SwordSchools::register);
        EpicFightEventHooks.Registry.ENTITY_PATCH.registerEvent(event ->
                humanoids((type, faction) -> bind(event, type, faction)));
    }

    // Only humanoids share the biped armature.
    private static void humanoids(BiConsumer<EntityType<? extends PathfinderMob>, Factions> add) {
        QixiaHeroEntities.types().values().forEach(h -> add.accept(h.get(), Factions.VILLAGER));
        add.accept(QixiaElder.TYPE.get(), Factions.VILLAGER);
        add.accept(HeartTigerEntities.type(), Factions.ILLAGER);
        QixiaCastEntities.types().forEach((role,h) -> add.accept(h.get(), switch (role) {
            case MA_SANNIANG, MO_JIAO_XIAOBING, HEIHU_GUARD -> Factions.ILLAGER;
            default -> Factions.VILLAGER;
        }));
        QixiaFoeEntities.types().forEach((role,h) -> {
            switch (role) {
                case JU_MANG, QI_CAI_ZHU -> {}
                default -> add.accept(h.get(), role == QixiaFoeVariant.ZHENG_PAI_BING ?
                        Factions.VILLAGER : Factions.ILLAGER);
            }
        });
    }

    private static void attributes(EntityAttributeModificationEvent event) {
        humanoids((type, faction) -> {
            for (var attribute : List.of(WEIGHT, ARMOR_NEGATION, IMPACT, MAX_STRIKES, STUN_ARMOR,
                    OFFHAND_ATTACK_SPEED, OFFHAND_MAX_STRIKES, OFFHAND_ARMOR_NEGATION, OFFHAND_IMPACT)) {
                if (!event.has(type, attribute)) event.add(type, attribute);
            }
        });
    }

    private static <T extends PathfinderMob> void bind(EntityPatchRegistryEvent event, EntityType<T> type, Factions faction) {
        Armatures.registerEntityTypeArmature(type, Armatures.BIPED);
        event.registerEntityPatch(type, mob -> new Patch<>(mob, faction));
    }

    public static final class Patch<T extends PathfinderMob> extends HumanoidMobPatch<T> {
        public Patch(T mob, Factions faction) { super(mob, faction); }

        Qinggong.Flight flight;
        net.minecraft.world.phys.Vec3 lead=net.minecraft.world.phys.Vec3.ZERO;
        private String previous="", lastOpener="";
        private long nextOpening, heavyReady, followThrough;
        private int opponent=-1;
        private int ordinaryOpenings;
        private String lastArt="";
        boolean ready(SwordSchools.Strike strike, boolean followUp){
            if(com.guoman.dimension.volumes.qixia.chord.Gathering.bracing(original))return false;
            var target=original.getTarget();
            if(target==null || original.hurtTime>0 || FireDuel.active(original))return false;
            long now=original.level().getGameTime();
            boolean same=target.getId()==opponent;
            if(followUp) {
                // No blind follow-up after a stagger, an escape or a target switch.
                if(!same || now>followThrough || target.isBlocking() || previous.equals(strike.id()))return false;
                var toTarget=target.position().subtract(original.position());
                return toTarget.horizontalDistanceSqr()<.16 ||
                        original.getLookAngle().dot(toTarget.normalize())>.18;
            }
            if(now<nextOpening || (same && now<nextOpening+96 && previous.equals(strike.id())))return false;
            // A completed pair must not monopolize the next opening. Release
            // this preference if the opponent only stays within one move's reach.
            if(same && now<nextOpening+12 && lastOpener.equals(strike.id()))return false;
            if(strike.load()>=16 && now<heavyReady)return false;
            double range=original.distanceTo(target);
            int repertoire=ArtScore.repertoire(strike.school());
            boolean art=repertoire>0 && ArtScore.match(strike)!=null;
            // Do not roll the same variant twice against one opponent. Each alternative
            // in these schools has the same weapon, reach and heavy cooldown.
            if(art && same && repertoire>1 && lastArt.equals(strike.id()))return false;
            // An NPC duel may stay shoulder-to-shoulder for minutes. After four ordinary
            // openings reserve a short chance to break away. Never speed up attacks on a player.
            boolean waiting=same && repertoire>0 && ordinaryOpenings>=4 && now>=heavyReady
                    && !(target instanceof net.minecraft.world.entity.player.Player)
                    && original.onGround() && range>=.52 && range<=2.20;
            if(waiting && !art && now<Math.max(heavyReady,nextOpening)+8)return false;
            if(strike.load()>=16 && range<1.05 && !target.isBlocking() && !(art&&waiting))return false;
            return switch(strike.motion()){
                case "dawn_thrust","swallow_dive","cast_chain","cloud_hammer" -> range>1.06;
                case "hidden_needle","hilt","butt_end","counterweight" -> range<=1.79;
                case "false_sun","false_cloud","green_shadow" -> !target.isUsingItem() || target.isBlocking();
                default -> true;
            };
        }

        void commit(SwordSchools.Strike strike,boolean continuation){
            var target=original.getTarget();
            if(target==null)return;
            long now=original.level().getGameTime();
            if(opponent!=target.getId()){ordinaryOpenings=0;lastArt="";}
            if(ArtScore.match(strike)!=null){lastArt=strike.id();ordinaryOpenings=0;}
            else if(!continuation)ordinaryOpenings=Math.min(4,ordinaryOpenings+1);
            opponent=target.getId();
            previous=strike.id();
            if(!continuation)lastOpener=previous;
            int rest=switch(strike.school()){
                case "daben","niu_xuanfeng","hei_xinhu" -> 10;
                case "tiaotiao","ma_sanniang","hei_xiaohu" -> 5;
                case "doudou","dada","bai_mao" -> 8;
                case "gong_shou","yi_shi","lei_shou","chi_hou" -> 14;
                default -> 7;
            };
            if(strike.load()>=16){
                heavyReady=now+strike.ticks()+86;
                rest+=8;
            }
            if(target instanceof net.minecraft.world.entity.player.Player){
                rest+=switch(original.level().getDifficulty()){
                    case PEACEFUL,EASY -> 9; case NORMAL -> 5; case HARD -> 2;
                };
            }
            followThrough=now+strike.ticks()+6;
            nextOpening=now+strike.ticks()+rest;
            FireDuel.announce(original,strike.motion(),continuation);
            playAnimationSynchronized(strike.animation(),0);
        }

        @Override protected void initAI() {
            if (original.level().isClientSide || original.isNoAi()) return;
            // Brain-backed cast entities skip MobPatch's cleanup on equipment changes.
            original.goalSelector.removeAllGoals(g -> g instanceof AnimatedAttackGoal<?> || g instanceof TargetChasingGoal);
            super.initAI();
        }

        @Override protected yesman.epicfight.world.entity.ai.goal.CombatBehaviors.Builder<HumanoidMobPatch<?>>
        getHoldingItemWeaponMotionBuilder() {
            return SwordSchools.ai(original);
        }

        @Override public void setAIAsInfantry(boolean holdingRangedWeapon) {
            if (original instanceof com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity foe &&
                    switch (foe.variant()) {
                        case GONG_SHOU, LEI_SHOU, YI_SHI, CHI_HOU -> true;
                        default -> false;
                    }) {
                var builder = getHoldingItemWeaponMotionBuilder();
                if (builder == null) return;
                original.goalSelector.addGoal(3, new AnimatedAttackGoal<HumanoidMobPatch<?>>(this, builder.build(this)) {
                    @Override public boolean canUse() {
                        return super.canUse() && foe.getTarget()!=null && foe.distanceToSqr(foe.getTarget())<=9
                                && foe.bowSample()==0;
                    }
                });
                original.goalSelector.addGoal(3, new TargetChasingGoal(this, original, 1.0D, true));
            } else super.setAIAsInfantry(holdingRangedWeapon);
        }

        @Override public void initAnimator(Animator animator) {
            super.initAnimator(animator);
            commonAggresiveMobAnimatorInit(animator);
        }

        @Override public void updateMotion(boolean considerInaction) {
            commonAggressiveMobUpdateMotion(considerInaction);
        }
    }
}
