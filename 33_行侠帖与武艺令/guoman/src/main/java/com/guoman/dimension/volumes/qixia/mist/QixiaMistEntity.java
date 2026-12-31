package com.guoman.dimension.volumes.qixia.mist;

import com.guoman.dimension.volumes.qixia.fx.Echoes;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * 竹雾：一个不可见、不可碰撞、不参与战斗的"氛围实体"。
 *
 * <p>结构文件只能放方块，做不出原作竹林里那种贴地流动的雾。这里用一个空实体当
 * 粒子发射器：每 5 tick 在半径内随机点喷一层 {@code SPORE_BLOSSOM_AIR} 孢子雾，
 * 每 2 秒补一团低空烟雾，走近能看见雾在竹竿之间飘。
 *
 * <p>刻意不继承 {@code LivingEntity}：没有血量、没有 AI、没有寻路，服务端只是每 tick
 * 跑几十次加法，几百个也不会拖慢服务器。生命周期 20 分钟，到点自行 {@code discard()}，
 * 靠 {@link QixiaMistSystem} 在玩家进入竹林时续上。
 */
public class QixiaMistEntity extends Entity {

    private static final int MAX_LIFE = 24000;

    private int radius = 14;
    private int lifeTicks;

    public QixiaMistEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvisible(true);
        this.setInvulnerable(true);
    }

    public void configure(int radius) {
        this.radius = Math.max(2, Math.min(48, radius));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        lifeTicks++;
        if (lifeTicks % 5 != 0) {
            if (lifeTicks > MAX_LIFE) {
                discard();
            }
            return;
        }
        RandomSource rnd = server.getRandom();
        double angle = rnd.nextDouble() * Math.PI * 2.0;
        double dist = Math.sqrt(rnd.nextDouble()) * radius;
        double x = getX() + Math.cos(angle) * dist;
        double z = getZ() + Math.sin(angle) * dist;
        double y = getY() + 0.3 + rnd.nextDouble() * 2.4;
        Echoes.send(server, ParticleTypes.SPORE_BLOSSOM_AIR, x, y, z, 3, 0.4, 0.25, 0.4, 0.0);
        if (lifeTicks % 40 == 0) {
            Echoes.send(server, ParticleTypes.CAMPFIRE_COSY_SMOKE, x, getY() + 0.15, z,
                    1, 0.9, 0.1, 0.9, 0.004);
        }
        if (lifeTicks > MAX_LIFE) {
            discard();
        }
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        // 没有需要同步的字段：雾的形态纯服务端算
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        radius = tag.contains("MistRadius") ? tag.getInt("MistRadius") : 14;
        lifeTicks = tag.getInt("MistLife");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("MistRadius", radius);
        tag.putInt("MistLife", lifeTicks);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0 * 96.0;
    }
}
