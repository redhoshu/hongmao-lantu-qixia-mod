package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import com.guoman.dimension.volumes.qixia.epic.FireDuel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import com.guoman.dimension.framework.script.BossPhaseMachine;
import com.guoman.dimension.framework.script.BossPhaseMachine.Phase;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import java.util.List;

/** 黑心虎沿用三段剧情转场，索敌由 AV 处理，出招交给 Epic Fight。 */
public class HeartTigerEntity extends Monster implements NpcStance, FireDuel.Lead {
    private final FireDuel.State fireState=new FireDuel.State();
    private static final EntityDataAccessor<Long> FIRE_START =
        SynchedEntityData.defineId(HeartTigerEntity.class,EntityDataSerializers.LONG);
    @Override public FireDuel.State fireState(){return fireState;}
    @Override public long fireClock(){return entityData.get(FIRE_START);}
    @Override public void fireClock(long value){entityData.set(FIRE_START,value);}

    private static final EntityDataAccessor<Byte> CARRY_MODE =
        SynchedEntityData.defineId(HeartTigerEntity.class,EntityDataSerializers.BYTE);
    @Override public byte carryMode(){return entityData.get(CARRY_MODE);}
    @Override public void carryMode(byte mode){entityData.set(CARRY_MODE,mode);}

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){
        super.defineSynchedData(builder);
        builder.define(FIRE_START,0L);
        builder.define(CARRY_MODE,NpcStance.REST);
    }


    public static final float BASE_HEALTH = 900.0F;
    public static final float PER_PLAYER = 450.0F;
    public static final float MAX_HEALTH = 2700.0F;

    /** 与方案 6.2 对齐：66% / 33% 换阶段，最低段 hp_above = 0。 */
    private static final List<Phase> PHASES = List.of(
            new Phase(0.66F, List.of("tiger_claw", "tiger_leap", "tiger_roar"), 60, 1.0F, "none"),
            new Phase(0.33F, List.of("black_qi_bolt", "summon_shadows", "charge"), 50, 1.15F, "enrage"),
            new Phase(0.0F, List.of("full_roar", "earth_rift", "pursuit"), 45, 1.3F, "berserk"));

    private final BossPhaseMachine machine = BossPhaseMachine.of(PHASES);

    private int phaseIndex;
    private int invulnerableTicks;

    private int barTimer;
    private ServerBossEvent bossEvent;

    /**
     * 坐镇态（v12.2）：在血月台上"人在那儿"，但不下场。
     *
     * <p>原著里黑心虎是等麒麟血、等七剑合璧的那一位，最后才亲自动手。
     * 常驻一只战斗态的血月台会把新手村口直接变成 Boss 场，所以分成两种态：
     * 坐镇态不动手、不挂血条、不参与阵营互攻；战斗态仍由山门 / 命令召唤。
     */
    private boolean presiding;

    public HeartTigerEntity(EntityType<? extends HeartTigerEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 500;
    }

    public boolean combatLocked() {
        return presiding || invulnerableTicks > 0;
    }

    @Override
    public void setTarget(LivingEntity target) {
        if(com.guoman.dimension.volumes.qixia.wuyi.Mentors.approaching(this,target))return;
        super.setTarget(combatLocked() ? null : target);
    }

    public boolean isPresiding() {
        return presiding;
    }

    public void setPresiding(boolean presiding) {
        this.presiding = presiding;
        // 坐镇态只改变主动 AI 和 Boss 条显示。它不能成为不可攻击的剧情道具，
        // 玩家第一次命中时会唤醒战斗态。
        this.setInvulnerable(false);
        if (presiding) {
            this.setTarget(null);
            this.setPersistenceRequired();
            if (this.bossEvent != null) {
                this.bossEvent.setVisible(false);
                this.bossEvent.removeAllPlayers();
            }
        } else {
            this.setInvulnerable(false);
        }
    }

    /**
     * 坐镇态谁都不能把他当敌人：否则七侠会围着打一个打不动的教主，玩家也打不动他。
     * 战斗态照旧参与阵营互攻（七侠的索敌表里有他）。
     */
    @Override
    public boolean canBeSeenAsEnemy() {
        return !presiding;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BASE_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    /** 自检与调试用：直接拿一份阶段机（不依赖实体实例）。 */
    public static BossPhaseMachine phaseMachine() {
        return BossPhaseMachine.of(PHASES);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(-2,new FireDuel.Brace(this));
        this.goalSelector.addGoal(0, new FloatGoal(this));
        VillainGoals.install(this, goalSelector, targetSelector);

        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 40.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // 战斗态：按阵营表挑人（七侠会来拦他，玩家也算挑战者），坐镇时 tick 里每拍清目标
        this.targetSelector.addGoal(2, new com.guoman.dimension.volumes.qixia.faction.FactionTargetGoal(this, false));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** 召唤时按参战人数缩放血量。 */
    public void applyDifficulty(int players) {
        float health = Math.min(MAX_HEALTH, BASE_HEALTH + PER_PLAYER * Math.max(0, players - 1));
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        this.setHealth(health);
    }

    public float healthFraction() {
        return this.getMaxHealth() <= 0 ? 0.0F : this.getHealth() / this.getMaxHealth();
    }

    public int phaseIndex() {
        return phaseIndex;
    }

    // ------------------------------------------------------------------ 主循环

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.presiding) {
            // 坐镇：不挂血条、不选目标、不走招式（招式会撕地面、按阶段换场）
            this.setTarget(null);
            return;
        }
        ensureBossBar();
        this.bossEvent.setProgress(Math.max(0.0F, Math.min(1.0F, healthFraction())));
        if (++barTimer >= 10) {
            barTimer = 0;
            refreshBossBar(level);
        }
        if (!this.isAlive()) {
            this.bossEvent.setVisible(false);
            return;
        }

        // A transition stops the next attack, not the health check. High damage can cross
        // a second threshold during the same flourish. Do not block hits or the seven-sword finisher.
        refreshPhase(level);
        if (this.invulnerableTicks > 0) {
            this.invulnerableTicks--;
            if (invulnerableTicks % 9 == 0) BladeSignal.shape(level, BladeSignal.WALL,
                    position(), getEyePosition(), 0xb966ff, 1.35f, 10, getId());
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }
    }
    @Override public boolean hurt(DamageSource source,float amount){
        if (source.getEntity() instanceof LivingEntity attacker
                && !(attacker instanceof Player p && p.isCreative())) {
            if (isPresiding()) setPresiding(false);
        }
        // 阶段切换仍保留视觉帷幕和停招时间，但不再吞掉玩家或 NPC 的伤害。
        return amount>0 && super.hurt(source,amount);
    }
    @Override public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag){
        super.addAdditionalSaveData(tag);
        tag.putInt("QiPhase",phaseIndex);tag.putBoolean("QiPresiding",presiding);
        tag.putInt("QiCurtain",invulnerableTicks);
    }
    @Override public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag){
        super.readAdditionalSaveData(tag);
        phaseIndex=Math.clamp(tag.getInt("QiPhase"),0,2);
        invulnerableTicks=Math.clamp(tag.getInt("QiCurtain"),0,44);
        setPresiding(tag.getBoolean("QiPresiding"));
    }
    private void refreshPhase(ServerLevel level) {
        int index = machine.indexAt(healthFraction());
        if (index <= this.phaseIndex) {
            return;
        }
        // Announce both thresholds in order if one large non-lethal hit crosses both.
        index=Math.min(index,phaseIndex+1);
        this.phaseIndex = index;
        setTarget(null);
        getNavigation().stop();
        this.invulnerableTicks = 44;
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RAVAGER_ROAR,
                SoundSource.HOSTILE, 1.8F, 0.5F);
        BladeSignal.shape(level, BladeSignal.CRUSH, position(), getBoundingBox().getCenter(), 0xea395a, 2.1f, 13, index);
        HeartTigerSystem.onPhaseEnter(level, this, index);
    }

    private void ensureBossBar() {
        if (this.bossEvent != null) {
            return;
        }
        this.bossEvent = new ServerBossEvent(Component.literal("黑心虎"),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        this.bossEvent.setDarkenScreen(true);
        this.bossEvent.setVisible(true);
    }

    private void refreshBossBar(ServerLevel level) {
        List<ServerPlayer> near = level.getPlayers(player -> player.isAlive()
                && player.distanceToSqr(this) <= 64.0 * 64.0);
        for (ServerPlayer player : near) {
            if (!this.bossEvent.getPlayers().contains(player)) {
                this.bossEvent.addPlayer(player);
            }
        }
        for (ServerPlayer player : new java.util.ArrayList<>(this.bossEvent.getPlayers())) {
            if (!near.contains(player)) {
                this.bossEvent.removePlayer(player);
            }
        }
        this.bossEvent.setVisible(this.isAlive());
    }

    // ------------------------------------------------------------------ 生死

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel level) {
            if (this.bossEvent != null) {
                this.bossEvent.setVisible(false);
                this.bossEvent.removeAllPlayers();
            }
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_DEATH,
                    SoundSource.HOSTILE, 2.0F, 0.7F);
            BladeSignal.shape(level, BladeSignal.FADE, position(), position().add(0,3.5,0), 0xa352bf, 1.9f, 17, getId());
        }
        if(!this.dead && !presiding)HeartTigerSystem.onDefeated(this, source);
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.bossEvent != null) {
            this.bossEvent.setVisible(false);
            this.bossEvent.removeAllPlayers();
        }
        super.remove(reason);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful(){return !presiding;}
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // 体型大、步子沉：沿用劫掠兽那套，玩家在远处听声就知道他还在附近
    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos,
                                 net.minecraft.world.level.block.state.BlockState state) {
        this.playSound(SoundEvents.RAVAGER_STEP, 0.2F, 1.0F);
    }

    public BossPhaseMachine machine() {
        return machine;
    }

    @Override public boolean wantsToPickUp(net.minecraft.world.item.ItemStack incoming) {
        return com.guoman.dimension.volumes.qixia.npc.EquipmentRules.compatible(this,incoming) && super.wantsToPickUp(incoming)
            && canReplaceCurrentItem(incoming,getItemBySlot(getEquipmentSlotForItem(incoming)));
    }
    @Override protected void pickUpItem(net.minecraft.world.entity.item.ItemEntity drop) {
        if (com.guoman.dimension.volumes.qixia.npc.EquipmentRules.permitted(this,drop) && wantsToPickUp(drop.getItem()))super.pickUpItem(drop);
    }
}
