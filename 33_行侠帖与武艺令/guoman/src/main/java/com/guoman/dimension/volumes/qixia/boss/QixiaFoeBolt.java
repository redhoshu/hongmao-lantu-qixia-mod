package com.guoman.dimension.volumes.qixia.boss;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.QixiaSounds;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 魔教专兵扔出去的东西（v16.59）。
 *
 * <p>一个类三种弹体：弓手的箭、雷手的霹雳雷、斥候的飞刀。三者飞行手感和命中结算不同，
 * 但都是"看得见弹道、躲得开"的抛射物——不做瞬发命中，不然玩家只会觉得血莫名其妙掉了。
 *
 * <p>为什么不直接用原版 {@code Arrow}：箭矢在原版里挂了一整套拾取/药水/穿透逻辑，
 * 而这里的箭只需要"飞过去、扎一下、散掉"。自己的类反而更短，也不会被原版的
 * 拾取规则把箭塞回玩家背包。
 */
public class QixiaFoeBolt extends ThrowableProjectile implements ItemSupplier {

    /** 三种弹体。 */
    public enum Kind {
        ARROW(4.5F, 0.030D, 70),
        THUNDER(5.5F, 0.045D, 90),
        KNIFE(5.0F, 0.022D, 60);

        private final float damage;
        private final double gravity;
        private final int life;

        Kind(float damage, double gravity, int life) {
            this.damage = damage;
            this.gravity = gravity;
            this.life = life;
        }

        public float damage() {
            return damage;
        }

        public int life() {
            return life;
        }
    }

    public static final DeferredHolder<EntityType<?>, EntityType<QixiaFoeBolt>> TYPE =
            GuomanRegistries.ENTITY_TYPES.register("qixia_foe_bolt",
                    () -> EntityType.Builder.<QixiaFoeBolt>of(QixiaFoeBolt::new, MobCategory.MISC)
                            .sized(0.3F, 0.3F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .build(ResourceLocation.fromNamespaceAndPath(
                                    com.guoman.dimension.GuomanMod.MOD_ID, "qixia_foe_bolt").toString()));

    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(QixiaFoeBolt.class, EntityDataSerializers.INT);

    /** 已经爆过：命中实体与落地两条路不能各炸一次。 */
    private boolean detonated;

    public QixiaFoeBolt(EntityType<? extends QixiaFoeBolt> type, Level level) {
        super(type, level);
    }

    public QixiaFoeBolt(Level level, LivingEntity owner, Kind kind) {
        // 不走 (EntityType, LivingEntity, Level) 那个构造器：它在 owner 为 null 时会直接 NPE
        this(TYPE.get(), level);
        this.entityData.set(DATA_KIND, kind.ordinal());
        if (owner != null) {
            this.setOwner(owner);
            this.setPos(owner.getX(), owner.getEyeY() - 0.1D, owner.getZ());
        }
    }

    public static void init() {
        // 触发静态登记
    }

    public Kind kind() {
        Kind[] all = Kind.values();
        int raw = this.entityData.get(DATA_KIND);
        return all[Math.max(0, Math.min(all.length - 1, raw))];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, 0);
    }

    @Override
    protected double getDefaultGravity() {
        return kind().gravity;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (target == owner || owner instanceof LivingEntity a && (a.isAlliedTo(target) || QixiaFactionRules.friendly(a,target))
                || (target instanceof QixiaFoeEntity foe && owner instanceof QixiaFoeEntity
                && foe.variant().isSupport())) {
            // 别扎自己人（医师站在阵后，箭从头顶过去是常事）
            this.discard();
            return;
        }
        if (!(target instanceof LivingEntity living)) {
            this.discard();
            return;
        }
        if (this.level() instanceof ServerLevel level) {
            if (kind() == Kind.THUNDER) {
                blast(level, result.getLocation());
            } else {
                living.hurt(this.damageSources().thrown(this, owner), kind().damage());
                BladeSignal.shape(level, BladeSignal.HIT, position(), result.getLocation(), trailColor(), .68f, 8, getId());
            }
        }
        this.discard();
    }

    /** 霹雳雷：小范围震一下，不炸方块（免得把玩家院子点着）。 */
    private void blast(ServerLevel level, net.minecraft.world.phys.Vec3 at) {
        if (this.detonated) {
            return;
        }
        this.detonated = true;
        // One impact signal. No vanilla explosion, fire blocks or damage outside the visible radius.
        Vec3 incoming=getDeltaMovement().normalize();
        new BladeSignal(BladeSignal.THUNDERBOMB,-1,-1,0xff932c,0x85cfff,
                at.subtract(incoming),at,3.2f,26,getId()*391).send(level);
        level.playSound(null,at.x,at.y,at.z,QixiaSounds.effect("thunder.crack"),
                SoundSource.HOSTILE,1.34f,.94f+(getId()&3)*.043f);
        Entity owner = this.getOwner();
        AABB box = new AABB(at.x - 3.2D, at.y - 2.0D, at.z - 3.2D, at.x + 3.2D, at.y + 2.0D, at.z + 3.2D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != owner && e.isAlive())) {
            if (owner instanceof LivingEntity a && (a.isAlliedTo(target) || QixiaFactionRules.friendly(a,target))) continue;
            if (target.isSpectator() || target.isInvulnerable() ||
                    target instanceof net.minecraft.server.level.ServerPlayer q && (q.isCreative() ||
                            owner instanceof net.minecraft.server.level.ServerPlayer p && !p.canHarmPlayer(q))) continue;
            if (target instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame()
                    && owner!=null && owner.getUUID().equals(pet.getOwnerUUID())) continue;
            if(level.clip(new ClipContext(at,target.getBoundingBox().getCenter(),ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,this)).getType()!=HitResult.Type.MISS)continue;
            double d = target.getBoundingBox().distanceToSqr(at);
            if (d > 3.2D * 3.2D) {
                continue;
            }
            if (!target.hurt(this.damageSources().thrown(this, owner), kind().damage())) continue;
            target.igniteForSeconds(1.5F);
            net.minecraft.world.phys.Vec3 push = target.position().subtract(at).normalize().scale(0.6D);
            target.push(push.x, 0.35D, push.z);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel level) {
            if (kind() == Kind.THUNDER) {
                // 命中实体那条路已经炸过一回；这里只管砸在地上的那一颗
                if (result.getType() == HitResult.Type.BLOCK && !this.detonated) {
                    blast(level, result instanceof net.minecraft.world.phys.BlockHitResult b ? result.getLocation().add(Vec3.atLowerCornerOf(b.getDirection().getNormal()).scale(.07)) : result.getLocation());
                }
            } else if (result.getType() == HitResult.Type.BLOCK) {
                BladeSignal.shape(level, BladeSignal.HIT, position(), result.getLocation(), trailColor(), .68f, 8, getId());
                // 箭与飞刀落地后留在原地等人捡（和本作"兵器插地"同一套观感）
                ItemStack drop = kind() == Kind.ARROW ? new ItemStack(Items.ARROW)
                        : new ItemStack(com.guoman.dimension.volumes.qixia.QixiaFoeGear.FEI_DAO.get());
                ItemEntity item = new ItemEntity(level, this.getX(), this.getY() + 0.1D, this.getZ(), drop);
                item.setPickUpDelay(20);
                level.addFreshEntity(item);
            }
        }
        this.discard();
    }

    private int trailColor() {
        return switch (kind()) {
            case ARROW -> 0xf4bd75;
            case KNIFE -> 0x91ceff;
            case THUNDER -> 0xff6c23;
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && !isRemoved() && (tickCount & 1) == 0) {
            var tail = position().subtract(getDeltaMovement().scale(2));
            com.guoman.dimension.client.fx.BladeLight.accept(new BladeSignal(BladeSignal.ARC, -1, -1,
                    trailColor(), 0xffdf96, tail, position(), .32f, 4, getId()));
        }
        if (this.tickCount > kind().life()) {
            this.discard();
        }
    }

    @Override
    public ItemStack getItem() {
        return switch (kind()) {
            case ARROW -> new ItemStack(Items.ARROW);
            case THUNDER -> new ItemStack(com.guoman.dimension.volumes.qixia.QixiaFoeGear.THUNDER_BOMB.get());
            case KNIFE -> new ItemStack(com.guoman.dimension.volumes.qixia.QixiaFoeGear.FEI_DAO.get());
        };
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        tag.putInt("GuomanKind",kind().ordinal());tag.putInt("GuomanFlight",tickCount);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_KIND,Math.clamp(tag.getInt("GuomanKind"),0,Kind.values().length-1));
        tickCount=Math.clamp(tag.getInt("GuomanFlight"),0,kind().life());
    }
}
