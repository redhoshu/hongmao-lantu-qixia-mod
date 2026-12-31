package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 七剑剑气（卷二专属投射物）。
 *
 * <p>一把剑一道剑气，身份决定命中效果与拖尾粒子：
 * <ul>
 *   <li>长虹·火：点燃目标并迸出火星；</li>
 *   <li>冰魄·冰：冰霜减速，命中结一圈冰屑；</li>
 *   <li>紫云·缚：叠「缚」，满层定身（在被动里收口，这里只挂减速/虚弱）；</li>
 *   <li>奔雷·雷：高伤害 + 强击退，带电弧粒子；</li>
 *   <li>雨花·药：命中回生己方、对敌方挂中毒（药灵助攻）；</li>
 *   <li>青光·风：快而脆，命中暴击并带风痕；</li>
 *   <li>旋风·旋：横扫范围，命中一圈同伴回一点甲。</li>
 * </ul>
 *
 * <p>沿用卷一 {@code GuobaoSpore / GuobaoBossBolt} 的口径：飞行实体，看得见弹道、躲得开；
 * 伤害在生成时按剑身份算好，飞行中不再改。
 */
public class QixiaSwordBolt extends ThrowableProjectile implements ItemSupplier {

    /** 剑气实体类型登记：七种身份共用一个类，按 {@link QixiaIdentity} 分派效果。 */
    public static final DeferredHolder<EntityType<?>, EntityType<QixiaSwordBolt>> SWORD_BOLT =
            GuomanRegistries.ENTITY_TYPES.register("qixia_sword_bolt",
                    () -> EntityType.Builder.<QixiaSwordBolt>of(QixiaSwordBolt::new, MobCategory.MISC)
                            .sized(0.35F, 0.35F)
                            .clientTrackingRange(6)
                            .updateInterval(5)
                            .build(ResourceLocation.fromNamespaceAndPath(
                                    com.guoman.dimension.GuomanMod.MOD_ID, "qixia_sword_bolt").toString()));

    private QixiaIdentity identity = QixiaIdentity.HONGMAO;
    private float damage = 4.0F;

    /** 同步给客户端的剑身份（ordinal）。 */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_IDENTITY =
            SynchedEntityData.defineId(QixiaSwordBolt.class,
                    net.minecraft.network.syncher.EntityDataSerializers.INT);

    public QixiaSwordBolt(EntityType<? extends QixiaSwordBolt> type, Level level) {
        super(type, level);
    }

    public QixiaSwordBolt(Level level, LivingEntity owner, QixiaIdentity identity, float damage) {
        super(SWORD_BOLT.get(), owner, level);
        this.identity = identity;
        this.damage = damage;
        this.entityData.set(DATA_IDENTITY, identity.ordinal());
    }

    public static void init() {
        // 触发静态登记
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // 剑身份要同步给客户端：否则客户端不知道这道剑气是哪把剑，画不出剑身（只能画个雪球）
        builder.define(DATA_IDENTITY, 0);
    }

    /** 这道剑气是哪把剑（客户端也认得到的值）。 */
    public QixiaIdentity identity() {
        QixiaIdentity[] all = QixiaIdentity.values();
        int raw = this.entityData.get(DATA_IDENTITY);
        return all[Math.max(0, Math.min(all.length - 1, raw))];
    }

    @Override
    protected double getDefaultGravity() {
        return 0.01D;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (!(target instanceof LivingEntity living) || target == owner) {
            this.discard();
            return;
        }
        net.minecraft.world.damagesource.DamageSource source = owner instanceof Player player
                ? this.damageSources().playerAttack(player)
                : this.damageSources().indirectMagic(this, owner);
        if (this.level() instanceof ServerLevel level) {
            switch (identity) {
                case HONGMAO -> {
                    living.igniteForSeconds(3.0F);
                    living.hurt(source, damage);
                }
                case LANTU -> {
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), owner);
                    living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), owner);
                    living.hurt(source, damage);
                }
                case SHALI -> {
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), owner);
                    living.hurt(source, damage);
                }
                case DABEN -> {
                    living.hurt(source, damage);
                    living.knockback(0.85, -this.getDeltaMovement().x, -this.getDeltaMovement().z);
                }
                case DOUDOU -> {
                    living.hurt(this.damageSources().indirectMagic(this, owner), damage * 0.6F);
                    living.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), owner);
                }
                case TIAOTIAO -> {
                    living.hurt(source, damage * 1.25F);
                }
                case DADA -> {
                    living.hurt(source, damage);
                    // 旋风剑气扫过：8 格内同伴补一层薄甲
                    for (var ally : level.getPlayers(p -> p != owner && p.distanceToSqr(living) < 8.0 * 8.0)) {
                        ally.setAbsorptionAmount(Math.max(ally.getAbsorptionAmount(), 4.0F));
                    }
                }
            }
        }
        this.discard();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel level) {
            BladeSignal.shape(level, BladeSignal.HIT, position(), result.getLocation(), identity().color(), .78f, 8, getId());
        }
        this.discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && !isRemoved() && (tickCount & 1) == 0) {
            var tail = position().subtract(getDeltaMovement().scale(2));
            com.guoman.dimension.client.fx.BladeLight.accept(new BladeSignal(BladeSignal.ARC, -1, -1,
                    identity().color(), 0xffdf96, tail, position(), .32f, 4, getId()));
        }
        if (this.tickCount > 60) {
            this.discard();
        }
    }

    @Override
    public ItemStack getItem() {
        // 客户端拿它当"这道剑气该画哪把剑"的模型来源
        return new ItemStack(QixiaItems.sword(identity()).get());
    }
}
