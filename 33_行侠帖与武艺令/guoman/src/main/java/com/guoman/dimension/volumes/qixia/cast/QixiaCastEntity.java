package com.guoman.dimension.volumes.qixia.cast;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import com.guoman.dimension.volumes.qixia.maid.*;

import com.mojang.serialization.Dynamic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * 配角本体：一个类跑完所有配角，差异全在 {@link QixiaCastRole} 那张表里。
 *
 * <p>日常与回岗由 Brain 调度。反派遭到围攻时，AV 的临敌判断同步给 Brain 的攻击记忆。
 *
 * <p><b>模型 id 存在同步数据里</b>（{@link #DATA_MODEL_ID}），这也是抄 TLM 的：
 * 女仆的 {@code DATA_MODEL_ID} 就是那么用的——实体只记"我穿哪套皮"，长什么样由客户端查表。
 * 好处是同一只马三娘可以临时换成任意一套骨骼（剧情里伪装成莎丽），不用新增实体类型。
 */
public class QixiaCastEntity extends PathfinderMob implements NpcStance {
    private static final EntityDataAccessor<Byte> CARRY_MODE =
        SynchedEntityData.defineId(QixiaCastEntity.class,EntityDataSerializers.BYTE);
    @Override public byte carryMode(){return entityData.get(CARRY_MODE);}
    @Override public void carryMode(byte mode){entityData.set(CARRY_MODE,mode);}


    /** 空串 = 用名录表里 {@link QixiaCastRole#rig()} 的计划骨骼。 */
    private static final EntityDataAccessor<String> DATA_MODEL_ID =
            SynchedEntityData.defineId(QixiaCastEntity.class, EntityDataSerializers.STRING);

    private static final String MODEL_ID_TAG = "CastModelId";

    public QixiaCastEntity(EntityType<? extends QixiaCastEntity> type, Level level) {
        super(type, level);
        // 配角是"摆上去的人"，不是自然刷新的怪：不许因为玩家走远就被卸掉
        this.setPersistenceRequired();
        this.xpReward = 4;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        com.guoman.dimension.volumes.qixia.boss.VillainGoals.install(this, goalSelector, targetSelector);
    }

    public QixiaCastRole role() {
        return QixiaCastEntities.roleOf(this.getType());
    }

    public static AttributeSupplier.Builder attributes(QixiaCastRole role) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, role.health())
                .add(Attributes.ATTACK_DAMAGE, role.damage())
                .add(Attributes.ARMOR, role.armor())
                .add(Attributes.MOVEMENT_SPEED, role.speed())
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.1D);
    }

    // ------------------------------------------------------------------ 同步数据

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CARRY_MODE,NpcStance.REST);
        builder.define(DATA_MODEL_ID, "");
    }

    /** 当前使用的骨骼名：空串时由客户端回落到名录表的计划骨骼。 */
    public String modelId() {
        return this.entityData.get(DATA_MODEL_ID);
    }

    public void setModelId(@Nullable String modelId) {
        this.entityData.set(DATA_MODEL_ID, modelId == null ? "" : modelId);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(MODEL_ID_TAG, modelId());
        tag.putString("CastRole", role().id());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(MODEL_ID_TAG)) {
            setModelId(tag.getString(MODEL_ID_TAG));
        }
        // 内存（岗位）不进存档：加载完成后重新认一次岗，站着的位置就是岗
        var assigned=com.guoman.dimension.volumes.qixia.JianghuPosts.home(this);
        setDutyPost(assigned!=null?assigned:this.blockPosition());
    }

    // ------------------------------------------------------------------ Brain

    @SuppressWarnings("unchecked")
    public Brain<QixiaCastEntity> brain() {
        return (Brain<QixiaCastEntity>) super.getBrain();
    }

    @Override
    protected Brain.Provider<QixiaCastEntity> brainProvider() {
        return Brain.provider(QixiaCastBrain.memories(), QixiaCastBrain.sensors());
    }

    @Override
    protected Brain<?> makeBrain(Dynamic<?> dynamic) {
        Brain<QixiaCastEntity> brain = this.brainProvider().makeBrain(dynamic);
        QixiaCastBrain.install(brain, this);
        return brain;
    }

    @Override
    public void aiStep() {
        // PathfinderMob does not advance swingTime like Monster does. Advance on both sides.
        this.updateSwingTime();
        super.aiStep();
    }

    @Override
    protected void customServerAiStep() {
        if (this.level() instanceof ServerLevel level) {
            var target=getTarget();
            boolean explicitRetaliation = target != null
                    && getPersistentData().getLong("guoman:cp_hate_until") > level.getGameTime();
            if(target!=null && (!target.isAlive() || target.isSpectator() || target.level()!=level ||
                    distanceToSqr(target)>784 || (target instanceof net.minecraft.world.entity.player.Player p
                        && p.isCreative() && !explicitRetaliation)
                    || !explicitRetaliation && com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(this,target))){
                this.brain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                setTarget(null);
                getNavigation().stop();
            }
            this.brain().tick(level, this);
        }
        super.customServerAiStep();
    }

    // ------------------------------------------------------------------ 岗位

    /** 把脚下这块地设成岗位（Brain 的 HOME 记忆），值守与回岗都以它为中心。 */
    public void setDutyPost(BlockPos pos) {
        if (this.level() instanceof ServerLevel level) {
            this.brain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), pos));
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
        setDutyPost(this.blockPosition());
        return super.finalizeSpawn(level, difficulty, reason, spawnData);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void setTarget(net.minecraft.world.entity.LivingEntity target) {
        if(com.guoman.dimension.volumes.qixia.wuyi.Mentors.approaching(this,target))return;
        super.setTarget(target);
    }

    @Override
    public net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player player,
                                                            net.minecraft.world.InteractionHand hand) {
        var result = net.minecraft.world.InteractionResult.PASS;
        var cake = player.getItemInHand(hand);
        if (!cake.is(QixiaMaidItems.CAKE.get()) || !isAlive() || player.isSpectator()) return super.mobInteract(player,hand);
        var skin = switch (role()) {
            case MA_SANNIANG -> QixiaMaidModels.MA_SANNIANG;
            case MO_JIAO_XIAOBING -> QixiaMaidModels.MO_JIAO_XIAOBING;
            default -> null;
        };
        if (skin == null) return result;
        if(getTags().contains("guoman_parasol_duel")){
            if(!level().isClientSide)player.displayClientMessage(net.minecraft.network.chat.Component.literal("交锋正急，暂不能结伴"),true);
            return net.minecraft.world.InteractionResult.FAIL;
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer owner) {
            if (!owner.isAlive() || owner.level()!=level() || !owner.canInteractWithEntity(this,0) || !owner.hasLineOfSight(this)) return net.minecraft.world.InteractionResult.FAIL;
            var ally = QixiaMaidSystem.spawnAt(owner.serverLevel(),position(),getYRot(),skin,owner);
            if (ally == null) return net.minecraft.world.InteractionResult.FAIL;
            ally.getPersistentData().putBoolean("qixia:recruited",true);
            if (hasCustomName()) ally.setCustomName(getCustomName());
            ally.setHealth(Math.max(1f, ally.getMaxHealth()*getHealth()/getMaxHealth()));
            for(var slot:net.minecraft.world.entity.EquipmentSlot.values()){
                var equipped=getItemBySlot(slot);
                if(slot==net.minecraft.world.entity.EquipmentSlot.BODY || equipped.isEmpty())continue;
                ally.setItemSlot(slot,equipped);
                ally.setDropChance(slot,getEquipmentDropChance(slot));
                setItemSlot(slot,net.minecraft.world.item.ItemStack.EMPTY);
            }
            if (!owner.getAbilities().instabuild) cake.shrink(1);
            com.guoman.dimension.volumes.qixia.JianghuPosts.recruit(this,ally);
            discard();
            owner.serverLevel().broadcastEntityEvent(ally,(byte)7);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                    new com.github.tartaricacid.touhoulittlemaid.api.event.MaidTamedEvent(ally, owner, false));
            owner.displayClientMessage(net.minecraft.network.chat.Component.literal(skin.cn()+" 已结伴 · 空手右键打开女仆面板"),true);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public boolean wantsToPickUp(net.minecraft.world.item.ItemStack incoming) {
        return com.guoman.dimension.volumes.qixia.npc.EquipmentRules.compatible(this,incoming) && super.wantsToPickUp(incoming)
            && canReplaceCurrentItem(incoming,getItemBySlot(getEquipmentSlotForItem(incoming)));
    }
    @Override protected void pickUpItem(net.minecraft.world.entity.item.ItemEntity drop) {
        if (com.guoman.dimension.volumes.qixia.npc.EquipmentRules.permitted(this,drop) && wantsToPickUp(drop.getItem()))super.pickUpItem(drop);
    }
}
