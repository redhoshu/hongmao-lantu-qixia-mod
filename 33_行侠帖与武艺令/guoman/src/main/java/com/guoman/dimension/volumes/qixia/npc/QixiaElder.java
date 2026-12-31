package com.guoman.dimension.volumes.qixia.npc;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import com.guoman.dimension.volumes.qixia.epic.FireDuel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import com.guoman.dimension.volumes.qixia.QixiaGuide;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.QixiaNotice;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.DeferredHolder;
import com.guoman.dimension.volumes.qixia.faction.FactionTargetGoal;

/**
 * 白猫随身携带自己的铁剑，剑法由角色决定。
 *
 * <p>他平时站在猫家庄，见你过来就看你；点他一下，第一次塞你一本行纪，
 * 之后每点一次翻一页——不打字，不弹对话框。受到攻击时会像其他 NPC 一样
 * 进入反击状态，不再使用旧版的全局无敌保护。
 *
 * <p>动画全交给 {@code RigRenderer}：站着是 idle，你点他会抬手抱拳（salute），
 * 挨打、反击和倒地由通用 NPC 状态机接管。
 */
public class QixiaElder extends PathfinderMob implements NpcStance, FireDuel.Lead {
    private static final String SEPARATE_SWORD = "guoman:elder_sword_v1";
    private final FireDuel.State fireState=new FireDuel.State();
    private static final EntityDataAccessor<Long> FIRE_START =
        SynchedEntityData.defineId(QixiaElder.class,EntityDataSerializers.LONG);
    @Override public FireDuel.State fireState(){return fireState;}
    @Override public long fireClock(){return entityData.get(FIRE_START);}
    @Override public void fireClock(long value){entityData.set(FIRE_START,value);}

    private static final EntityDataAccessor<Byte> CARRY_MODE =
        SynchedEntityData.defineId(QixiaElder.class,EntityDataSerializers.BYTE);
    @Override public byte carryMode(){return entityData.get(CARRY_MODE);}
    @Override public void carryMode(byte mode){entityData.set(CARRY_MODE,mode);}

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){
        super.defineSynchedData(builder);
        builder.define(FIRE_START,0L);
        builder.define(CARRY_MODE,NpcStance.REST);
    }


    public static final DeferredHolder<EntityType<?>, EntityType<QixiaElder>> TYPE =
            GuomanRegistries.ENTITY_TYPES.register("qixia_elder",
                    () -> EntityType.Builder.<QixiaElder>of(QixiaElder::new, MobCategory.CREATURE)
                            .sized(0.90F, 1.95F)
                            .eyeHeight(1.75F)
                            .clientTrackingRange(12)
                            .updateInterval(3)
                            .build(ResourceLocation.fromNamespaceAndPath(
                                    GuomanMod.MOD_ID, "qixia_elder").toString()));

    public QixiaElder(EntityType<? extends QixiaElder> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(false);
        this.xpReward = 0;
    }

    public static void init() {
        // 触发静态登记
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public boolean rescued(){return getPersistentData().getBoolean("guoman:end_survivor");}
    // A survivor is materialized from the single world ledger. Never also save a second copy in a chunk.
    @Override public boolean shouldBeSaved(){return !rescued()&&super.shouldBeSaved();}
    @Override public boolean canUsePortal(boolean passengers){return !rescued()&&super.canUsePortal(passengers);}
    @Override
    public void aiStep() {
        // PathfinderMob does not advance swingTime like Monster does. Advance on both sides.
        this.updateSwingTime();
        super.aiStep();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(-2,new FireDuel.Brace(this));
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // The elder is attackable now.  A short close-combat goal lets the
        // common retaliation state machine produce a readable counter instead
        // of leaving a target locked in place after the first hit.
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new FactionTargetGoal(this, true));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level().isClientSide()) {
            return InteractionResult.sidedSuccess(true);
        }
        if (player instanceof ServerPlayer server) {
            if(rescued())return com.guoman.dimension.volumes.qixia.prologue.EndGuest.talk(server,this,hand);
            // 抬手抱拳：客户端看到 swinging 就播 salute，不需要额外的网络包
            this.swing(InteractionHand.MAIN_HAND, true);
            this.playSound(SoundEvents.VILLAGER_YES, 0.7F, 1.1F);
            boolean hasBook = server.getInventory().contains(stack -> stack.is(QixiaGuide.BOOK.get()));
            if (!hasBook) {
                ItemStack book = new ItemStack(QixiaGuide.BOOK.get());
                if (!server.getInventory().add(book)) {
                    server.drop(book, false);
                }
                QixiaNotice.push(server, Component.literal("白猫把一本旧册子拍在你手上：路走岔了就翻它。"));
            } else {
                QixiaNotice.push(server, Component.literal("白猫抬了抬下巴：行纪在你怀里，自己翻。"));
            }
            server.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (id, inv, p) -> new QixiaGuide.QixiaGuideMenu(id, inv),
                    Component.literal("七侠行纪")));
        }
        return InteractionResult.sidedSuccess(false);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        // Any later main-hand edit (including a deliberately equipped Changhong) belongs to the player.
        tag.putBoolean(SEPARATE_SWORD, true);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // Only migrate the old loadout's exact, unmodified, non-dropping main-hand sword.
        // Custom components, pickup gear, a disarmed elder and the offhand are all left alone.
        if (!level().isClientSide && !tag.getBoolean(SEPARATE_SWORD)
                && getPersistentData().getBoolean("guoman:equipped08")
                && getEquipmentDropChance(EquipmentSlot.MAINHAND) == 0f
                && getMainHandItem().getCount() == 1
                && ItemStack.isSameItemSameComponents(getMainHandItem(),
                        new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get()))) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(QixiaItems.ELDER_SWORD.get()));
        }
        // Clear the legacy story-NPC immunity flag when an existing world is
        // upgraded.  New and loaded elders follow the same attack/retaliate
        // path as every other Qixia NPC.
        setInvulnerable(false);
    }

    /** Resolve the existing story post, never create another elder near the player. */
    public static QixiaElder ensure(ServerLevel level, BlockPos hub) {
        return level.getEntitiesOfClass(QixiaElder.class,new net.minecraft.world.phys.AABB(hub).inflate(64),QixiaElder::rescued).stream().findFirst().orElse(null);
    }
    @Override public boolean wantsToPickUp(net.minecraft.world.item.ItemStack incoming) {
        return !rescued()&&com.guoman.dimension.volumes.qixia.npc.EquipmentRules.compatible(this,incoming) && super.wantsToPickUp(incoming)
            && canReplaceCurrentItem(incoming,getItemBySlot(getEquipmentSlotForItem(incoming)));
    }
    @Override protected void pickUpItem(net.minecraft.world.entity.item.ItemEntity drop) {
        if (com.guoman.dimension.volumes.qixia.npc.EquipmentRules.permitted(this,drop) && wantsToPickUp(drop.getItem()))super.pickUpItem(drop);
    }
}
