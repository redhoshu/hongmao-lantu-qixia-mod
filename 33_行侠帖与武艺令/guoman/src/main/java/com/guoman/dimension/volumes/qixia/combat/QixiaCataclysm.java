package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.fx.FireCut;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.particles.ParticleTypes;
import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 天地同寿。出剑时锁定直线上的第一处落点，并扣除气血。剑气飞抵后按直径 300 格
 * 结算一次伤害。核心坑交给原版，外层分帧处理，禁用生物破坏时两者都跳过。
 */
public final class QixiaCataclysm {

    /** 半径 150 = 直径 300。 */
    public static final double RADIUS = 150.0;
    public static final double REACH=32;
    // Vanilla only resolves the crater. Stacking a second hit bypassed shields, allies and kill attribution.
    private static final ExplosionDamageCalculator CRATER=new ExplosionDamageCalculator(){
        @Override public boolean shouldDamageEntity(Explosion ex,Entity e){return false;}
        @Override public float getKnockbackMultiplier(Entity e){return 0;}
    };
    /** 原版爆炸负责的核心坑半径：power 10 → 约 20 格半径（原版爆炸半径约等于 power×2）。 */
    private static final float CORE_POWER = 10.0F;
    /** 每条射线最多往里啃多少块，做出"碎裂地表"的深度。 */
    private static final int RAY_DEPTH = 6;
    /** 外圈削刮的射线条数与每 tick 预算。 */
    private static final int RAY_COUNT = 9000;
    private static final int RAYS_PER_TICK = 360;
    /** 射线起点（核心坑外沿）与步长。 */
    private static final double RAY_START = 12.0;
    private static final double RAY_STEP = 1.6;
    /** 能被这条核爆啃掉的方块抗性上限：石头 6 / 铁块 10 能炸，黑曜石 1200 / 基岩不炸。 */
    private static final float MAX_RESISTANCE = 30.0F;
    /** 整个效果持续多少 tick。 */
    private static final int LIFE = 90;

    private static final class Blast {
        final ServerLevel level;
        final ServerPlayer owner;
        final Vec3 center;
        boolean grief;
        final long strike;
        final int travel;
        final float power;
        final Vec3 from;
        final List<Vec3> rays = new ArrayList<>();
        int age;
        int cursor;
        int fires;

        Blast(ServerLevel level, ServerPlayer owner, Vec3 from, Vec3 center,float power) {
            this.level=level;
            this.owner=owner;
            this.from=from;
            this.power=power;
            this.center=center;
            travel=5+(int)Math.round(from.distanceTo(center)*.24);
            strike=level.getGameTime()+travel;
            age=-travel;
        }
        void send(boolean hit){
            new FireCut(level.dimension().location(),owner.getId(),strike,travel,from,center,hit).broadcast(level);
        }
    }

    private static final Map<UUID, Blast> ACTIVE = new HashMap<>();

    private QixiaCataclysm() {
    }

    public static boolean isActive(UUID ownerId) {
        return ACTIVE.containsKey(ownerId);
    }

    static void clear(){ACTIVE.clear();}

    static Vec3 aim(ServerPlayer p){
        Vec3 eye=p.getEyePosition(), end=p.pick(REACH,1,false).getLocation();
        double best=eye.distanceToSqr(end);
        Vec3 point=end;
        for(var victim:p.level().getEntitiesOfClass(LivingEntity.class,new AABB(eye,end).inflate(.6),
                v->QixiaArtHit.permitted(p,v))){
            var ray=victim.getBoundingBox().inflate(.4).clip(eye,end);
            if(ray.isPresent() && eye.distanceToSqr(ray.get())<best){
                point=ray.get();
                best=eye.distanceToSqr(point);
            }
        }
        return point;
    }

    public static void launch(ServerPlayer owner,float power){
        ServerLevel level=owner.serverLevel();
        Vec3 from=owner.getEyePosition().add(0,-.38,0);
        Vec3 dest=aim(owner);
        Blast blast=new Blast(level,owner,from,dest,power);
        ACTIVE.put(owner.getUUID(),blast);
        blast.send(false);
        level.playSound(null,from.x,from.y,from.z,SoundEvents.TRIDENT_THROW,SoundSource.PLAYERS,3.4f,.66f);
    }

    static float atRadius(float power,double dist){
        if(dist>RADIUS)return 0;
        double f=Math.clamp(1-dist/RADIUS,0,1),core=Math.clamp(1-dist/20,0,1);
        return (float)(power*(2+58*Math.pow(f,1.5)+134*core*core)/194);
    }

    private static void detonate(Blast blast){
        var owner=blast.owner;
        var level=blast.level;
        Vec3 center=blast.center;
        blast.send(true);
        if(!level.isLoaded(BlockPos.containing(center)))return;
        if(level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)){
            Explosion ex=level.explode(owner,level.damageSources().explosion(owner,owner),CRATER,
                    center.x,center.y,center.z,CORE_POWER,false,Level.ExplosionInteraction.MOB,
                    ParticleTypes.EXPLOSION,ParticleTypes.EXPLOSION_EMITTER,SoundEvents.GENERIC_EXPLODE);
            // A cancelled or blocked crater must not be followed by carving rays.
            blast.grief=ex.interactsWithBlocks() && !ex.getToBlow().isEmpty();
            if(blast.grief)buildRays(blast);
        }

        AABB box=new AABB(center,center).inflate(RADIUS);
        for (LivingEntity target:level.getEntitiesOfClass(LivingEntity.class,box,
                e->QixiaArtHit.mayHarm(owner,e))){
            double dist=target.getBoundingBox().getCenter().distanceTo(center);
            if(dist>RADIUS)continue;
            double falloff=1-dist/RADIUS;
            float damage=atRadius(blast.power,dist);
            if(!target.hurt(level.damageSources().indirectMagic(owner,owner),damage))continue;
            Vec3 dir = target.position().subtract(center);
            Vec3 flat = new Vec3(dir.x, 0.0, dir.z);
            flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
            double push = 1.2 + 3.2 * falloff;
            target.push(flat.x * push, 0.6 + 1.4 * falloff, flat.z * push);
            target.hurtMarked = true;
        }

        playSoundscape(level, center);
        GuomanLog(owner, center, blast.grief);
    }

    private static void GuomanLog(ServerPlayer owner, Vec3 center, boolean grief) {
        GuomanMod.LOGGER.info("[七侠] 天地同寿引爆：{} @ {} grief={}", owner.getGameProfile().getName(),
                String.format("%.1f/%.1f/%.1f", center.x, center.y, center.z), grief);
    }

    /** 单位球面均匀撒点（Fibonacci 球），再按射线方向铺开。 */
    private static void buildRays(Blast blast) {
        double golden = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int i = 0; i < RAY_COUNT; i++) {
            double y = 1.0 - 2.0 * (i + 0.5) / RAY_COUNT;
            double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = golden * i;
            blast.rays.add(new Vec3(Math.cos(theta) * r, y, Math.sin(theta) * r));
        }
    }

    /** 服务端心跳：推进外圈削刮与粒子。 */
    public static void tick(ServerLevel level) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Blast>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Blast blast = it.next().getValue();
            if (blast.level != level) {
                continue;
            }
            blast.age=(int)(level.getGameTime()-blast.strike);
            if(blast.age<0)continue;
            if(blast.age==0){detonate(blast);continue;}
            if (blast.age > LIFE) {
                it.remove();
                continue;
            }
            if (blast.grief && blast.cursor<blast.rays.size()
                    && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)){
                carveRays(blast);
            }

            if (blast.age == 6) {
                // 二次闷响，让 300 格的爆炸听上去有"回声"
                level.playSound(null, blast.center.x, blast.center.y, blast.center.z,
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 9.0F, 0.55F);
            }
            if (blast.age == 20) {
                level.playSound(null, blast.center.x, blast.center.y, blast.center.z,
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 8.0F, 0.4F);
            }
        }
    }

    /** 每 tick 削一批射线：从核心坑外沿往外走，遇到第一块能炸的方块就削掉并停。 */
    private static void carveRays(Blast blast) {
        int end = Math.min(blast.rays.size(), blast.cursor + RAYS_PER_TICK);
        for (int i = blast.cursor; i < end; i++) {
            Vec3 dir = blast.rays.get(i);
            double r = RAY_START;
            int carved = 0;
            while (r <= RADIUS) {
                double x = blast.center.x + dir.x * r;
                double y = blast.center.y + dir.y * r;
                double z = blast.center.z + dir.z * r;
                BlockPos pos = BlockPos.containing(x, y, z);
                if (!blast.level.isLoaded(pos) || !blast.level.getWorldBorder().isWithinBounds(pos)) {
                    break;
                }
                BlockState state = blast.level.getBlockState(pos);
                if (!state.isAir() && state.getFluidState().isEmpty()) {
                    if (!state.hasBlockEntity() && state.getDestroySpeed(blast.level,pos)>=0
                            && state.getBlock().getExplosionResistance() <= MAX_RESISTANCE) {
                        blast.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                        maybeIgnite(blast, pos);
                        carved++;
                        // 啃穿一层就继续往里，做出"沟壑"而不是一个针孔
                        if (carved < RAY_DEPTH) {
                            r += RAY_STEP;
                            continue;
                        }
                    }
                    break;
                }
                r += RAY_STEP;
            }
        }
        blast.cursor = end;
    }

    /** 焦土：只在开了火焰蔓延的世界里零星点火，避免把整片森林烧光。 */
    private static void maybeIgnite(Blast blast, BlockPos pos) {
        if (blast.fires >= 240) {
            return;
        }
        if (!blast.level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) {
            return;
        }
        BlockPos above = pos.above();
        if (blast.level.isEmptyBlock(above) && blast.level.random.nextInt(30)==0
                && Blocks.FIRE.defaultBlockState().canSurvive(blast.level,above)) {
            blast.level.setBlock(above, Blocks.FIRE.defaultBlockState(), 2);
            blast.fires++;
        }
    }

    // ------------------------------------------------------------------ 表现

    private static void playSoundscape(ServerLevel level, Vec3 c) {
        // 体积给到 12，300 格外也听得见；三层叠加出"低频轰鸣 + 高频撕裂"
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.BLOCKS, 12.0F, 0.35F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.DRAGON_FIREBALL_EXPLODE,
                SoundSource.HOSTILE, 10.0F, 0.5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.HOSTILE, 8.0F, 0.45F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.WEATHER, 10.0F, 0.6F);
    }
}
