package com.guoman.dimension.volumes.qixia.boss;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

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

/**
 * 敌方单位：一个类，五种数值。
 *
 * <p>身上只做两件额外的事：<b>被玩家打死时上报</b>（章节计数、擂台判定、掉落都从这里出发），
 * 以及被玩家打时把目标锁死（避免"打一下转身去追村民"这种破坏节奏的行为）。
 */
public class QixiaFoeEntity extends Monster implements NpcStance {
    private static final EntityDataAccessor<Byte> CARRY_MODE =
        SynchedEntityData.defineId(QixiaFoeEntity.class,EntityDataSerializers.BYTE);
    // 0 = not drawing. Other values carry a single authoritative shot sample.
    private static final EntityDataAccessor<Integer> ARCHERY =
        SynchedEntityData.defineId(QixiaFoeEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> BEAST_MOTION =
        SynchedEntityData.defineId(QixiaFoeEntity.class,EntityDataSerializers.LONG);
    public long beastMotion(){return entityData.get(BEAST_MOTION);}
    void beastMotion(long value){entityData.set(BEAST_MOTION,value);}
    public int bowSample(){return entityData.get(ARCHERY);}
    void bowSample(int value){entityData.set(ARCHERY,value);}

    @Override public byte carryMode(){return entityData.get(CARRY_MODE);}
    @Override public void carryMode(byte mode){entityData.set(CARRY_MODE,mode);}

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){
        super.defineSynchedData(builder);
        builder.define(CARRY_MODE,NpcStance.REST);
        builder.define(ARCHERY,0);
        builder.define(BEAST_MOTION,0L);
    }


    public QixiaFoeEntity(EntityType<? extends QixiaFoeEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 8;
    }

    public QixiaFoeVariant variant() {
        return QixiaFoeEntities.variantOf(this.getType());
    }

    /** 这只的资质档（血攻甲速经验都按它算）。 */
    public QixiaFoeGrade grade() {
        return QixiaFoeGrade.of(this);
    }

    /** 原始经验奖励（资质换算前）。 */
    public int baseXpReward() {
        return this.xpReward;
    }

    /** 资质把经验奖励改掉时走这里：xpReward 是 protected，外部写不了。 */
    public void applyXpReward(int xp) {
        this.xpReward = Math.max(1, xp);
    }

    /**
     * 随从护主：头目锁了谁就打谁，头目挨打就扑上去。
     *
     * <p>每七 tick 对一次表就够了——每 tick 写 target 会把近战 goal 的节奏打乱，
     * 会出现"举刀—改目标—再举刀"的抽搐。
     */
    @Override
    public void tick() {
        super.tick();
        if(tickCount%20==0 && level() instanceof net.minecraft.server.level.ServerLevel arena &&
                getPersistentData().hasUUID(QixiaFoeSystem.RING)){
            var challenger=arena.getPlayerByUUID(getPersistentData().getUUID(QixiaFoeSystem.RING));
            if(challenger==null||!challenger.isAlive()||challenger.isSpectator()||distanceToSqr(challenger)>36*36){
                discard();return;
            }
        }
        if(tickCount%20==0 && level() instanceof net.minecraft.server.level.ServerLevel w
                && com.guoman.dimension.volumes.qixia.FieldPatrol.depart(this,w))return;
        if(!level().isClientSide && bowSample()!=0 && (isNoAi() || !isAlive())) bowSample(0);
        if (this.level().isClientSide() || this.tickCount % 7 != 0) {
            return;
        }
        LivingEntity leader = QixiaFoeSystem.escortOwner(this);
        if (leader == null) {
            return;
        }
        if (this.getTarget() != null) {
            return;
        }
        LivingEntity fromLeader = leader instanceof net.minecraft.world.entity.Mob mob ? mob.getTarget() : null;
        if (fromLeader == null) {
            fromLeader = leader.getLastHurtByMob();
        }
        if (fromLeader != null && fromLeader.isAlive() && fromLeader != this) {
            this.setTarget(fromLeader);
        }
    }

    public static AttributeSupplier.Builder attributes(QixiaFoeVariant variant) {
        AttributeSupplier.Builder builder = Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, variant.health())
                .add(Attributes.ATTACK_DAMAGE, variant.damage())
                .add(Attributes.ARMOR, variant.armor())
                .add(Attributes.MOVEMENT_SPEED, variant.speed())
                .add(Attributes.FOLLOW_RANGE, 28.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, variant.isBossLike() ? 0.7 : 0.1);
        if (variant == QixiaFoeVariant.JU_MANG) {
            // 3.26 格高的身子迈不过 0.6 的坎，会卡在自己的碰撞箱上原地磨
            builder.add(Attributes.STEP_HEIGHT, 1.0);
        }
        return builder;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        VillainGoals.install(this, goalSelector, targetSelector);
        // Epic Fight owns humanoid melee. Specialists switch to ranged goals beyond melee distance.
        switch (variant()) {
            case JU_MANG, QI_CAI_ZHU ->
                    goalSelector.addGoal(2, new BeastStrikeGoal(this));
            case GONG_SHOU -> goalSelector.addGoal(2, new QixiaFoeSquadGoals.Archer(this));
            case LEI_SHOU -> goalSelector.addGoal(2, new QixiaFoeSquadGoals.Bombardier(this));
            case YI_SHI -> goalSelector.addGoal(2, new QixiaFoeSquadGoals.Medic(this));
            case CHI_HOU -> goalSelector.addGoal(2, new QixiaFoeSquadGoals.KnifeThrower(this));
            default -> { }
        }

        // v16.57：随从跟班——头目走远了才跟，正在打人时不撤手
        this.goalSelector.addGoal(4, new EscortFollowGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // v13.0 阵营：不再写死"只认七侠"，而是问规则表谁跟魔教敌对。
        // 数据包给山贼/守卫打上魔教标签，这只也会去掐——不用改 Java。
        this.targetSelector.addGoal(1, new com.guoman.dimension.volumes.qixia.faction.FactionTargetGoal(this, true));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
        // 劫村做派：猪无戒还会主动找玩家（这是它的性格，不是阵营关系）
        if (variant().huntsPlayers()) {
            this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
        }
    }

    /**
     * 护体先吃伤害（v16.58）。
     *
     * <p>原版血上限 1024，乘五之后头目的血量远在这之上；超出的部分记成"护体"，
     * 挨打先从这里扣，扣光了才动真正的血。全被护体吃掉时仍按最小伤害走一遍父类，
     * 保证仇恨、闪红、受击音效、击退都照常。
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide() && amount > 0.0F) {
            double shield = QixiaFoeGrade.shieldOf(this);
            if (shield > 0.0D) {
                double absorbed = Math.min(shield, amount);
                QixiaFoeGrade.setShield(this, shield - absorbed);
                float rest = (float) (amount - absorbed);
                if (rest <= 0.05F) {
                    return super.hurt(source, 0.05F);
                }
                return super.hurt(source, rest);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void setTarget(LivingEntity target) {
        if(com.guoman.dimension.volumes.qixia.wuyi.Mentors.approaching(this,target))return;
        boolean explicitRetaliation = target != null && getPersistentData().getLong("guoman:cp_hate_until")
                > level().getGameTime();
        if (target != null && !explicitRetaliation && (com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(this, target)
                || target.isSpectator() || (target instanceof Player p && p.isCreative()))) {
            super.setTarget(null);
            return;
        }
        super.setTarget(target);
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide()) {
            QixiaFoeSystem.onKilled(this, source);
        }
        super.die(source);
    }

    @Override
    protected boolean shouldDespawnInPeaceful(){
        return variant()!=QixiaFoeVariant.ZHENG_PAI_BING;
    }
    @Override
    public boolean removeWhenFarAway(double distance) {
        return !variant().isBossLike();
    }

    // ------------------------------------------------------------------ 声音
    // 不另做音频包：原版这几套叫声的"体型感"正好对得上猪、牛、虎、蛛、蟒

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return switch (variant()) {
            case ZHU_WUJIE -> net.minecraft.sounds.SoundEvents.PIG_AMBIENT;
            case NIU_XUANFENG -> net.minecraft.sounds.SoundEvents.COW_AMBIENT;
            case HEI_XIAOHU -> net.minecraft.sounds.SoundEvents.RAVAGER_AMBIENT;
            case JU_MANG -> net.minecraft.sounds.SoundEvents.SNIFFER_IDLE;
            case QI_CAI_ZHU -> net.minecraft.sounds.SoundEvents.SPIDER_AMBIENT;
            default -> null;
        };
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return switch (variant()) {
            case ZHU_WUJIE -> net.minecraft.sounds.SoundEvents.PIG_HURT;
            case NIU_XUANFENG -> net.minecraft.sounds.SoundEvents.COW_HURT;
            case HEI_XIAOHU -> net.minecraft.sounds.SoundEvents.RAVAGER_HURT;
            case JU_MANG -> net.minecraft.sounds.SoundEvents.SNIFFER_HURT;
            case QI_CAI_ZHU -> net.minecraft.sounds.SoundEvents.SPIDER_HURT;
            default -> super.getHurtSound(source);
        };
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return switch (variant()) {
            case ZHU_WUJIE -> net.minecraft.sounds.SoundEvents.PIG_DEATH;
            case NIU_XUANFENG -> net.minecraft.sounds.SoundEvents.COW_DEATH;
            case HEI_XIAOHU -> net.minecraft.sounds.SoundEvents.RAVAGER_DEATH;
            case JU_MANG -> net.minecraft.sounds.SoundEvents.SNIFFER_DEATH;
            case QI_CAI_ZHU -> net.minecraft.sounds.SoundEvents.SPIDER_DEATH;
            default -> super.getDeathSound();
        };
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        switch (variant()) {
            case ZHU_WUJIE -> this.playSound(net.minecraft.sounds.SoundEvents.PIG_STEP, 0.15F, 1.0F);
            case NIU_XUANFENG -> this.playSound(net.minecraft.sounds.SoundEvents.COW_STEP, 0.15F, 1.0F);
            case HEI_XIAOHU -> this.playSound(net.minecraft.sounds.SoundEvents.RAVAGER_STEP, 0.15F, 1.0F);
            case JU_MANG -> this.playSound(net.minecraft.sounds.SoundEvents.SNIFFER_STEP, 0.15F, 1.0F);
            case QI_CAI_ZHU -> this.playSound(net.minecraft.sounds.SoundEvents.SPIDER_STEP, 0.15F, 1.0F);
            default -> super.playStepSound(pos, state);
        }
    }

    @Override public boolean wantsToPickUp(net.minecraft.world.item.ItemStack incoming) {
        return com.guoman.dimension.volumes.qixia.npc.EquipmentRules.compatible(this,incoming) && super.wantsToPickUp(incoming)
            && canReplaceCurrentItem(incoming,getItemBySlot(getEquipmentSlotForItem(incoming)));
    }
    @Override protected void pickUpItem(net.minecraft.world.entity.item.ItemEntity drop) {
        if (com.guoman.dimension.volumes.qixia.npc.EquipmentRules.permitted(this,drop) && wantsToPickUp(drop.getItem()))super.pickUpItem(drop);
    }
}
