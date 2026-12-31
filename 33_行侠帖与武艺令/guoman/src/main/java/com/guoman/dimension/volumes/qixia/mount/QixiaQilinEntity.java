package com.guoman.dimension.volumes.qixia.mount;

import com.guoman.dimension.volumes.qixia.fx.Echoes;
import com.guoman.dimension.volumes.qixia.QixiaNotice;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 玉麒麟：21 件信物全收的隐藏坐骑（方案 8.2 的收束奖励）。
 *
 * <p>它不吃草、不繁殖、不占鞍——只认吹笛的人。骑上去的速度是马的 1.15 倍，
 * 但没有马的血量与跳跃，跑得快、摔得疼，正好符合"带你去看地图边角"的用途。
 *
 * <p>实现上继承 {@link Animal} 而不是 {@code AbstractHorse}：马的驯服/鞍/ armor 三套状态
 * 对一个只出现一次的奖励坐骑来说全是包袱；这里只用 {@code getRiddenInput} 接管转向与前进。
 */
public class QixiaQilinEntity extends Animal {

    public QixiaQilinEntity(EntityType<? extends QixiaQilinEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return net.minecraft.world.entity.Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.JUMP_STRENGTH, 0.9)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    private static final String CALLER="guoman:qilin_rider",LINK="qixia:whistle_mount";
    private boolean linked(Player p){
        return getPersistentData().hasUUID(CALLER)&&getPersistentData().getUUID(CALLER).equals(p.getUUID());
    }
    private static void note(Player p,String line){p.displayClientMessage(Component.literal(line),true);}

    /** Only mounts made by this whistle carry a rider tag. A map resident is never borrowed. */
    public static void call(ServerLevel w,net.minecraft.server.level.ServerPlayer p,ItemStack flute){
        if(p.isSpectator()||!p.isAlive()||p.isPassenger()||p.isSleeping()||!p.onGround()||p.getAbilities().flying){
            note(p,"下马后在开阔的平地吹笛。");return;
        }
        if(!com.guoman.dimension.volumes.qixia.QixiaDimension.inDimension(p)){
            note(p,"玉麒麟听不见异界的笛声，请回到七侠次元。");return;
        }
        var state=p.getPersistentData();
        var old=state.hasUUID(LINK)?w.getEntity(state.getUUID(LINK)):null;
        QixiaQilinEntity previous=old instanceof QixiaQilinEntity m&&m.isAlive()&&m.linked(p)?m:null;
        if(previous!=null&&(previous.isVehicle()||previous.isLeashed()||previous.isPassenger())){
            note(p,"先让玉麒麟脱离牵绊。");return;
        }
        var at=com.guoman.dimension.volumes.qixia.PostFooting.find(w,null,p.blockPosition(),4,1,1.70,4.0);
        if(at==null){note(p,"玉麒麟无法落脚。换到更开阔的平地再试。");return;}
        var animal=previous==null?QixiaQilinSystem.spawn(w,at):previous;
        if(animal==null){note(p,"笛声远去，稍后再试。");return;}
        if(previous!=null)animal.teleportTo(at.getX()+.5,at.getY(),at.getZ()+.5);
        animal.setYRot(p.getYRot());animal.setDeltaMovement(Vec3.ZERO);
        animal.getPersistentData().putUUID(CALLER,p.getUUID());
        state.putUUID(LINK,animal.getUUID());
        if(!p.startRiding(animal,true))note(p,"玉麒麟已在身旁，右键骑乘。");
        p.getCooldowns().addCooldown(flute.getItem(),40);
        p.playNotifySound(net.minecraft.sounds.SoundEvents.HORSE_SADDLE,p.getSoundSource(),1,1.4f);
    }
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if(!this.level().isClientSide()&&getPersistentData().hasUUID(CALLER)&&!linked(player)){
            note(player,"它在等自己的主人。");return InteractionResult.CONSUME;
        }
        if (!this.isVehicle() && !player.isShiftKeyDown()) {
            if (!this.level().isClientSide()) {
                player.startRiding(this);
                player.displayClientMessage(Component.literal("玉麒麟低头，让你踩上它的脊背。")
                        .withStyle(net.minecraft.ChatFormatting.GOLD), true);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return this.getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float strafe = player.xxa * 0.6F;
        float forward = player.zza;
        if (forward <= 0.0F) {
            forward *= 0.25F;
        }
        return new Vec3(strafe, 0.0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.15F;
    }

    @Override
    public void tick() {
        super.tick();
        // A previous summon can return from an unloaded chunk. Retire only a replaced, riderless summon.
        if(level() instanceof ServerLevel w&&getPersistentData().hasUUID(CALLER)&&
            !isVehicle()&&!isLeashed()&&!isPassenger()&&(tickCount==1||tickCount%40==0)){
            var p=w.getServer().getPlayerList().getPlayer(getPersistentData().getUUID(CALLER));
            if(p!=null&&p.getPersistentData().hasUUID(LINK)&&!p.getPersistentData().getUUID(LINK).equals(getUUID())){
                discard();return;
            }
        }
        if (!this.level().isClientSide() && this.getControllingPassenger() instanceof Player player) {
            this.setYRot(player.getYRot());
            this.yRotO = this.getYRot();
            this.yBodyRot = player.getYRot();
            this.yHeadRot = player.getYRot();
            if (this.tickCount % 20 == 0) {
                Echoes.send(((ServerLevel) this.level()), net.minecraft.core.particles.ParticleTypes.END_ROD,
                        this.getX(), this.getY() + 0.6, this.getZ(), 2, 0.3, 0.2, 0.3, 0.01);
            }
        }
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Nullable
    @Override
    public net.minecraft.world.entity.AgeableMob getBreedOffspring(ServerLevel level,
                                                                    net.minecraft.world.entity.AgeableMob other) {
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** 叫声借马那套：玉麒麟本来就是"能驮人的瑞兽"，嘶鸣比羊叫合适。 */
    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return net.minecraft.sounds.SoundEvents.HORSE_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return net.minecraft.sounds.SoundEvents.HORSE_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return net.minecraft.sounds.SoundEvents.HORSE_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos,
                                 net.minecraft.world.level.block.state.BlockState state) {
        this.playSound(net.minecraft.sounds.SoundEvents.HORSE_STEP, 0.15F, 0.9F);
    }
}
