package com.guoman.dimension.volumes.qixia.boss;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import java.util.EnumSet;

/**
 * 魔教专兵的打法（v16.59）。
 *
 * <p>四类人四种节奏，都不写进 {@link QixiaFoeEntity}：弓手压距离、雷手砸弧线、
 * 医师躲在阵后敷药、斥候贴身掷刀。写成 goal 而不是塞进 tick，是为了让它们和
 * 原版近战 goal 抢 MOVE/LOOK 旗时按优先级退让——不然弓手会一边后退一边砍人。
 */
public final class QixiaFoeSquadGoals {

    // Update aim every tick. Sustained shot timers preserve the previous half-rate Goal cadence.
    private QixiaFoeSquadGoals() {
    }

    /** The server advances the visible draw only while it can actually release the shot. */
    public static class Archer extends Goal {
        public static final int DRAW=20, RECOVERY=8;
        private final QixiaFoeEntity mob;
        private LivingEntity locked;
        private int cooldown;
        private boolean off;
        private int age;

        public Archer(QixiaFoeEntity mob) {
            this.mob=mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }
        @Override public boolean requiresUpdateEveryTick(){return true;}
        public static boolean bow(net.minecraft.world.item.ItemStack stack){
            return stack.is(com.guoman.dimension.volumes.qixia.QixiaFoeGear.FOE_BOW.get());
        }
        public static int age(int sample){return sample&31;}
        public static float pitch(int sample){return ((sample>>5)&2047)*.1f-90;}
        public static float yaw(int sample){return ((sample>>16)&4095)*.1f-180;}
        private int pack(float yaw,float pitch){
            return age|(Math.round(10*(90+pitch))<<5)|(Math.round(10*(180+yaw))<<16);
        }

        @Override public boolean canUse(){
            LivingEntity t=mob.getTarget();
            if(t==null || !t.isAlive() || mob.isNoAi() || !mob.isAlive() || !mob.canAttack(t)
                    || !VillainGoals.ready(mob)
                    || com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(mob,t))return false;
            if(!(bow(mob.getMainHandItem()) && mob.getOffhandItem().isEmpty()
                    || bow(mob.getOffhandItem()) && mob.getMainHandItem().isEmpty()))return false;
            double d=mob.distanceToSqr(t);
            return d>=9.0 && d<576 && mob.hasLineOfSight(t);
        }
        private void cancel(){
            age=0;
            locked=null;
            mob.bowSample(0);
        }
        @Override public void start(){cancel();}
        @Override public void stop(){mob.getNavigation().stop();cancel();}

        @Override public void tick(){
            if(!canUse() || !(mob.level() instanceof ServerLevel level)){cancel();return;}
            var target=mob.getTarget();
            boolean nowOff=bow(mob.getOffhandItem());
            if(locked!=target || off!=nowOff || (age!=0 && mob.bowSample()==0)){
                cancel();
                locked=target;
                off=nowOff;
            }
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double dist=mob.distanceTo(target);
            if(cooldown>0)cooldown--;
            if(age==0 && (cooldown>0 || dist>18)){
                if(dist<5)mob.getNavigation().moveTo(2*mob.getX()-target.getX(),mob.getY(),2*mob.getZ()-target.getZ(),1.15);
                else if(dist>13)mob.getNavigation().moveTo(target,1);
                else mob.getNavigation().stop();
                return;
            }
            mob.getNavigation().stop();
            if(age>DRAW){
                if(++age>DRAW+RECOVERY){cancel();return;}
                mob.bowSample((mob.bowSample()&~31)|age);
                return;
            }
            // Offset the launch point to the open side of the bow, clear of the grip.
            double yaw=Math.atan2(target.getZ()-mob.getZ(),target.getX()-mob.getX());
            double side=mob.isLeftHanded()!=off?-1:1;
            Vec3 from=mob.position().add(.49*Math.cos(yaw)+side*.29*Math.sin(yaw),
                    mob.getBbHeight()*.62, .49*Math.sin(yaw)-side*.29*Math.cos(yaw));
            Vec3 delta=target.position().add(0,target.getBbHeight()*.56,0).subtract(from);
            // Projectile gravity is 0.030 blocks/tick². Compensate for the flight time.
            double time=delta.length()/1.55;
            Vec3 aim=delta.add(0,.015*time*Math.max(0,time-1),0);
            float heading=(float)Math.toDegrees(Math.atan2(-aim.x,aim.z));
            float elevation=(float)Math.toDegrees(Math.atan2(aim.y,aim.horizontalDistance()));
            if(++age==DRAW+1){
                if(!com.guoman.dimension.volumes.qixia.BattleLine.clearShot(mob,target)){cancel();return;}
                // The archer's eyes can see over cover while the lower bow is still obstructed.
                var clearance=new net.minecraft.world.level.ClipContext(mob.getEyePosition(),from,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE,mob);
                if(level.clip(clearance).getType()!=net.minecraft.world.phys.HitResult.Type.MISS){cancel();return;}
                var bolt=new QixiaFoeBolt(level,mob,QixiaFoeBolt.Kind.ARROW);
                bolt.setPos(from);
                bolt.shoot(aim.x,aim.y,aim.z,1.55F,0F);
                if(!level.addFreshEntity(bolt)){cancel();return;}
                level.playSound(null,mob.blockPosition(),SoundEvents.ARROW_SHOOT,SoundSource.HOSTILE,.8F,1F);
                // Keep the original interval between successive shots, including the draw.
                cooldown=2*(34+mob.getRandom().nextInt(14))-DRAW;
            }
            mob.bowSample(pack(heading,elevation));
        }
    }

    /** 雷手：5~14 格抛霹雳雷，弧线高、间隔长，逼玩家离开楼梯口。 */
    public static class Bombardier extends Goal {

        private final QixiaFoeEntity mob;
        private int cooldown;

        public Bombardier(QixiaFoeEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public boolean canUse() {
            LivingEntity target = this.mob.getTarget();
            if (target == null || !target.isAlive() || !this.mob.canAttack(target) || !this.mob.hasLineOfSight(target)
                    || com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(this.mob,target)
                    || !VillainGoals.ready(mob)) {
                return false;
            }
            double d = this.mob.distanceToSqr(target);
            return d < 18.0D * 18.0D && d > 3.0D * 3.0D && this.mob.getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void stop() {
            this.mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = this.mob.getTarget();
            if (!canUse()) {
                return;
            }
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double dist = Math.sqrt(this.mob.distanceToSqr(target));
            if (dist < 5.0D) {
                this.mob.getNavigation().moveTo(
                        this.mob.getX() + (this.mob.getX() - target.getX()),
                        this.mob.getY(),
                        this.mob.getZ() + (this.mob.getZ() - target.getZ()), 1.1D);
            } else if (dist > 12.0D) {
                this.mob.getNavigation().moveTo(target, 0.95D);
            } else {
                this.mob.getNavigation().stop();
            }
            if (--this.cooldown > 0) {
                return;
            }
            if(!com.guoman.dimension.volumes.qixia.BattleLine.clearShot(mob,target))return;
            throwBomb(target, dist);
            this.cooldown = 2 * (55 + this.mob.getRandom().nextInt(20));
        }

        private void throwBomb(LivingEntity target, double dist) {
            if (!(this.mob.level() instanceof ServerLevel level)) {
                return;
            }
            Vec3 eye = this.mob.getEyePosition();
            double dx = target.getX() - eye.x;
            double dy = target.getY(0.3D) - eye.y;
            double dz = target.getZ() - eye.z;
            QixiaFoeBolt bolt = new QixiaFoeBolt(level, this.mob, QixiaFoeBolt.Kind.THUNDER);
            bolt.setPos(eye.x, eye.y - 0.1D, eye.z);
            bolt.shoot(dx, dy + dist * 0.14D, dz, 1.05F, 1.0F);
            if (level.addFreshEntity(bolt)) this.mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            level.playSound(null, this.mob.blockPosition(), SoundEvents.SNOWBALL_THROW,
                    SoundSource.HOSTILE, 1.0F, 0.7F);
        }
    }

    /** 医师：不冲阵，谁血少给谁敷一剂；自己被贴脸才退。 */
    public static class Medic extends Goal {

        private final QixiaFoeEntity mob;
        private int cooldown = 40;

        public Medic(QixiaFoeEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public boolean canUse() {
            return VillainGoals.ready(mob) && wounded() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return VillainGoals.ready(mob) && wounded() != null;
        }

        @Override
        public void tick() {
            LivingEntity target = this.mob.getTarget();
            if (target != null) {
                mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
                // 医师的站位是"背对战场但不出圈"：被贴到 5 格内就往后撤
                if (this.mob.distanceToSqr(target) < 5.0D * 5.0D) {
                    this.mob.getNavigation().moveTo(
                            this.mob.getX() + (this.mob.getX() - target.getX()) * 1.4D,
                            this.mob.getY(),
                            this.mob.getZ() + (this.mob.getZ() - target.getZ()) * 1.4D, 1.1D);
                } else {
                    this.mob.getNavigation().stop();
                }
            }
            if (--this.cooldown > 0) {
                return;
            }
            this.cooldown = 140;
            heal();
        }

        private void heal() {
            if (!(this.mob.level() instanceof ServerLevel level)) {
                return;
            }
            LivingEntity hurt = wounded();
            if (hurt == null) {
                return;
            }
            this.mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            hurt.heal(8.0F);
            if (hurt != mob) BladeSignal.shape(level, BladeSignal.ARC, mob.getEyePosition(),
                    hurt.getBoundingBox().getCenter(), 0x76f3b7, .61f, 14, 0);
            else BladeSignal.shape(level, BladeSignal.RISE, hurt.position(),
                    hurt.getEyePosition(), 0x76f3b7, .66f, 14, 0);
            level.playSound(null, hurt.blockPosition(), SoundEvents.HONEY_DRINK,
                    SoundSource.NEUTRAL, 0.6F, 1.3F);
        }

        /** 身边伤得最重的那一个（含自己）。 */
        private LivingEntity wounded() {
            LivingEntity best = null;
            double bestRatio = 0.72D;
            if (this.mob.getHealth() < this.mob.getMaxHealth() * bestRatio) {
                best = this.mob;
                bestRatio = this.mob.getHealth() / Math.max(1.0F, this.mob.getMaxHealth());
            }
            for (Mob ally : this.mob.level().getEntitiesOfClass(Mob.class,
                    this.mob.getBoundingBox().inflate(14.0D),
                    e -> e != this.mob && e.isAlive()
                            && this.mob.hasLineOfSight(e) && com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(this.mob, e) && (e instanceof QixiaFoeEntity || e instanceof HeartTigerEntity))) {
                float ratio = ally.getHealth() / Math.max(1.0F, ally.getMaxHealth());
                if (ratio < bestRatio) {
                    bestRatio = ratio;
                    best = ally;
                }
            }
            return best;
        }
    }

    /** 斥候：8~14 格掷飞刀，贴身了交给近战 goal；走位偏斜，不站着对射。 */
    public static class KnifeThrower extends Goal {

        private final QixiaFoeEntity mob;
        private int cooldown;
        private int strafe;

        public KnifeThrower(QixiaFoeEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public boolean canUse() {
            LivingEntity target = this.mob.getTarget();
            if (target == null || !target.isAlive() || !this.mob.canAttack(target) || !this.mob.hasLineOfSight(target)
                    || com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(this.mob,target)
                    || !VillainGoals.ready(mob)) {
                return false;
            }
            double d = this.mob.distanceToSqr(target);
            return d > 4.0D * 4.0D && d < 15.0D * 15.0D && this.mob.getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void stop() {
            this.mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = this.mob.getTarget();
            if (!canUse()) {
                return;
            }
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            // 斜着绕：斥候不是靶子，跑动中出手才是它的样子
            if (--this.strafe <= 0) {
                this.strafe = 25 + this.mob.getRandom().nextInt(20);
                double side = this.mob.getRandom().nextBoolean() ? 1.6D : -1.6D;
                Vec3 dir = target.position().subtract(this.mob.position()).normalize();
                this.mob.getNavigation().moveTo(
                        this.mob.getX() - dir.z * side * 4.0D,
                        this.mob.getY(),
                        this.mob.getZ() + dir.x * side * 4.0D, 1.35D);
            }
            if (--this.cooldown > 0) {
                return;
            }
            if(!com.guoman.dimension.volumes.qixia.BattleLine.clearShot(mob,target))return;
            throwKnife(target);
            this.cooldown = 2 * (48 + this.mob.getRandom().nextInt(18));
        }

        private void throwKnife(LivingEntity target) {
            if (!(this.mob.level() instanceof ServerLevel level)) {
                return;
            }
            Vec3 eye = this.mob.getEyePosition();
            double dx = target.getX() - eye.x;
            double dy = target.getY(0.5D) - eye.y;
            double dz = target.getZ() - eye.z;
            double flat = Math.sqrt(dx * dx + dz * dz);
            QixiaFoeBolt bolt = new QixiaFoeBolt(level, this.mob, QixiaFoeBolt.Kind.KNIFE);
            bolt.setPos(eye.x, eye.y - 0.1D, eye.z);
            bolt.shoot(dx, dy + flat * 0.04D, dz, 1.9F, 2.0F);
            if (level.addFreshEntity(bolt)) this.mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            level.playSound(null, this.mob.blockPosition(), SoundEvents.TRIDENT_THROW.value(),
                    SoundSource.HOSTILE, 0.5F, 1.6F);
        }
    }
}
