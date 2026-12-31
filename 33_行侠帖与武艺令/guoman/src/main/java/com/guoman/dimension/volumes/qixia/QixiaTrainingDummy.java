package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 练功木桩（v16.19，v16.48 加了穿装备与反击）。
 *
 * <p>一根打不坏的木人桩：谁打它，它就替谁报数——伤害不落地、血格不掉，只在桩子顶上飘一个数字，
 * 让玩家自己看"这一剑多少"。之所以做成实体而不是方块，是因为原版方块收不到左键攻击，
 * 想拿剑真砍下去，就得是一件 {@code LivingEntity}。
 *
 * <p>v16.48 起它不只是沙包：六个装备槽（头/胸/腿/脚/主手/副手）都能穿，装备的护甲与攻击力照常生效；
 * 空手右键切"练习 / 反击"，反击模式下谁打它它就用手里那件兵器打回去。桩子依旧打不死人也不死，
 * 但真会疼——练走位和格挡比对着空气挥剑有用。
 */
public class QixiaTrainingDummy extends Mob {

    public static final DeferredHolder<EntityType<?>, EntityType<QixiaTrainingDummy>> TYPE =
            GuomanRegistries.ENTITY_TYPES.register("qixia_training_dummy",
                    () -> EntityType.Builder.<QixiaTrainingDummy>of(QixiaTrainingDummy::new, MobCategory.MISC)
                            .sized(0.62F, 1.95F)
                            .eyeHeight(1.7F)
                            .clientTrackingRange(10)
                            .updateInterval(3)
                            .build(ResourceLocation.fromNamespaceAndPath(
                                    GuomanMod.MOD_ID, "qixia_training_dummy").toString()));

    /** 桩子不会被打死，血条只当"它还在"看。 */
    private static final float DUMMY_HEALTH = 1024.0F;

    /** 空手时的底子，与 {@link #attributes()} 里的 ATTACK_DAMAGE 对齐。 */
    public static final double BASE_ATTACK = 2.0D;

    /** 六个装备槽，顺序与面板一致。 */
    public static final EquipmentSlot[] GEAR_SLOTS = {
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** 自检用：最近一次被玩家打到的原始伤害，直接比较"熟练高了他会不会更疼"。 */
    public static float LAST_HIT;

    /** 自检用：累计挨了多少下。 */
    public static int HIT_COUNT;

    /** 自检用：桩子反击了多少次。 */
    public static int COUNTER_COUNT;

    /** 模式：0 练习（只报数），1 反击（会还手）。 */
    public static final int MODE_PRACTICE = 0;
    public static final int MODE_COUNTER = 1;

    private static final String KEY_MODE = "guoman:dummy_mode";

    /** 记住谁打的、还能记多久（tick）。被打一次记五秒，够它反手一下。 */
    private static final int REMEMBER_TICKS = 100;

    private LivingEntity foe;
    private int foeTicks;
    private int attackCd;

    public QixiaTrainingDummy(EntityType<? extends QixiaTrainingDummy> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setNoAi(true);
        // 准星指过去时有个正经中文名，而不是英文的 Training Dummy
        setCustomName(Component.literal("练功木桩"));
        setCustomNameVisible(false);
        // 装备挂在桩子上，死了/被拆了也别掉一地
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.0F);
        }
    }

    public static void init() {
        // 触发静态登记
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, DUMMY_HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.FOLLOW_RANGE, 0.0D)
                // 反击要用的三项：攻击力（武器会往上加）、护甲与韧性（甲胄往上加）
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.ARMOR, 0.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 0.0D);
    }

    @Override
    protected void registerGoals() {
        // 一根木头，没有想法——反击是自己算的，不走 AI
    }

    @Override
    public void checkDespawn() {
        // 玩家盖的房子旁边立一根木桩，出门一趟回来还在才好
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void knockback(double strength, double x, double z) {
        // 打它不该把它揍跑
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    // ------------------------------------------------------------------ 模式

    public int mode() {
        return getPersistentData().getInt(KEY_MODE);
    }

    public boolean counterMode() {
        return mode() == MODE_COUNTER;
    }

    private void setMode(int mode) {
        getPersistentData().putInt(KEY_MODE, mode);
    }

    /** 面板上的开关落到这里。 */
    public void setCounterMode(boolean counter) {
        setMode(counter ? MODE_COUNTER : MODE_PRACTICE);
        if (level() instanceof ServerLevel server) {
            server.playSound(null, blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                    SoundSource.BLOCKS, 0.5F, counter ? 0.8F : 1.4F);
        }
    }

    // ------------------------------------------------------------------ 交互：开面板

    /**
     * 右键木桩开面板（v16.49）：六个槽、模式开关、实时数值都在板上了。
     *
     * <p>只剩一个快捷操作留在外面——潜行 + 空手右键，把身上六件一次撸下来，
     * 换装或收摊时不用一件件点。手持东西右键也一律开面板，不然手里拿着剑就点不开界面。
     */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
            int taken = stripGear(player);
            if (taken == 0) {
                player.displayClientMessage(Component.literal("§7桩子身上没穿东西"), true);
            } else {
                player.displayClientMessage(Component.literal("§7取回 " + taken + " 件"), true);
            }
            return InteractionResult.CONSUME;
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer server) {
            QixiaDummyMenu.open(server, this);
        }
        return InteractionResult.CONSUME;
    }

    private int stripGear(Player player) {
        int taken = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            setItemSlot(slot, ItemStack.EMPTY);
            if (!player.addItem(stack.copy())) {
                player.drop(stack.copy(), false);
            }
            taken++;
        }
        if (taken > 0) {
            level().playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                    SoundSource.BLOCKS, 0.7F, 1.1F);
        }
        return taken;
    }

    // ------------------------------------------------------------------ 数值

    /**
     * 六件装备带来的护甲总和。
     *
     * <p>不走实体属性：桩子是 noai 的，原版那套"装备变了→下一拍收敛属性"在它身上时灵时不灵，
     * 面板上的数和实际出手就会对不上。这里直接读每件装备自带的修饰符，穿上就准，没有延迟。
     */
    public double armorValue() {
        double sum = 0.0D;
        for (EquipmentSlot slot : GEAR_SLOTS) {
            sum += gearBonus(getItemBySlot(slot), slot, Attributes.ARMOR);
        }
        return sum;
    }

    /** 主手那件的攻击加成 + 桩子自己的底子。 */
    public double attackValue() {
        return BASE_ATTACK + gearBonus(getMainHandItem(), EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE);
    }

    /** 某件装备在某个槽位上，对某项属性的加法加成。乘法类修饰（极少见）不计。 */
    public static double gearBonus(ItemStack stack, EquipmentSlot slot,
                                   net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr) {
        if (stack.isEmpty()) {
            return 0.0D;
        }
        double sum = 0.0D;
        for (ItemAttributeModifiers.Entry entry : stack.getAttributeModifiers().modifiers()) {
            if (entry.slot() != null && !entry.slot().test(slot)) {
                continue;
            }
            if (!entry.attribute().equals(attr)) {
                continue;
            }
            if (entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) {
                sum += entry.modifier().amount();
            }
        }
        return sum;
    }

    // ------------------------------------------------------------------ 挨打 / 反击

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (getHealth() < getMaxHealth() - 0.01F) {
            setHealth(getMaxHealth());
        }
        if (attackCd > 0) {
            attackCd--;
        }
        if (foeTicks > 0) {
            foeTicks--;
            if (foeTicks == 0) {
                foe = null;
            }
        }
        if (!counterMode() || attackCd > 0 || foe == null || !foe.isAlive()) {
            return;
        }
        if (foe.level() != level() || distanceToSqr(foe) > 9.0D) {
            return;
        }
        counterStrike(foe);
    }

    /** 只认玩家亲自动手：摔、烫、别人误伤都不算数。 */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide()) {
            return false;
        }
        if (!(source.getEntity() instanceof Player player)) {
            return false;
        }
        float shown = Math.max(0.5F, amount);
        LAST_HIT = shown;
        HIT_COUNT++;
        hurtTime = 8;
        hurtDuration = 8;
        foe = player;
        foeTicks = REMEMBER_TICKS;
        if (level() instanceof ServerLevel server) {
            // 打木桩出的是"火星"，不是原版那颗红心：木屑飞溅的样子更像练功
            BladeSignal.emit(player, this, BladeSignal.HIT);
            server.playSound(null, blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 0.7F, 1.5F);
            PacketDistributor.sendToPlayer((net.minecraft.server.level.ServerPlayer) player,
                    new QixiaHitPayload((float) getX(), (float) (getY() + 1.62D), (float) getZ(), shown));
        }
        setHealth(getMaxHealth());
        return true;
    }

    /**
     * 还手：手里有兵器就用兵器那一下，空手就是一根木头抡过去。
     *
     * <p>伤害读实体自己的 {@code ATTACK_DAMAGE}，所以主手换什么剑、身上穿什么甲，
     * 打出来的数都不一样——这也是"试装备"的用处。
     */
    private void counterStrike(LivingEntity target) {
        attackCd = 28;
        COUNTER_COUNT++;
        // noai 的桩子不跑 LookControl，直接掰过去，转身要立刻看得见
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx))) - 90.0F;
        setYRot(yaw);
        setYHeadRot(yaw);
        swing(InteractionHand.MAIN_HAND, true);
        ItemStack weapon = getMainHandItem();
        float dmg = (float) attackValue();
        if (weapon.isEmpty()) {
            dmg = Math.max(1.0F, dmg * 0.6F);
        }
        if (target.hurt(damageSources().mobAttack(this), dmg)) {
            target.knockback(0.35D, getX() - target.getX(), getZ() - target.getZ());
        }
        if (level() instanceof ServerLevel server) {
            BladeSignal.emit(this, target, BladeSignal.CUT);
            server.playSound(null, blockPosition(),
                    weapon.isEmpty() ? SoundEvents.WOOD_HIT : SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 0.8F, 1.0F);
        }
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    /** 面板自己就是"我在跟谁说话"，头顶再挂一块名字牌只会压在面板上。 */
    @Override
    public boolean shouldShowName() {
        return false;
    }
}
