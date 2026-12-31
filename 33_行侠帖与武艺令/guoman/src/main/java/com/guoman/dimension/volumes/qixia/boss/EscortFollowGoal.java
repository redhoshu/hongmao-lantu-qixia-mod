package com.guoman.dimension.volumes.qixia.boss;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * 随从跟班（v16.57）。
 *
 * <p>原著里魔教头目身边从不缺人：猪无戒带着一群旗兵满山抢，黑小虎出入必有两三个影卫，
 * 教主更是亲兵成列。以前这些随从是"各自驻守"，头目一走它们留在原地，看着像没跟上。
 *
 * <p>这个 goal 只做一件事：头目离得远了就跟过去。优先级排在近战之后，
 * 正在打人的随从不会因为头目走开而撤手——先打完眼前这一个，再回去站队。
 */
public class EscortFollowGoal extends Goal {

    /** 超过这个距离才需要挪动，免得贴身挤成一团互相推。 */
    private static final double KEEP_DIST_SQR = 6.0D * 6.0D;
    /** 头目跑太远（跨区、上崖）就不再追，交给下一轮巡检重新编队。 */
    private static final double GIVE_UP_SQR = 64.0D * 64.0D;

    private final QixiaFoeEntity mob;

    public EscortFollowGoal(QixiaFoeEntity mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity leader = QixiaFoeSystem.escortOwner(this.mob);
        if (leader == null || !leader.isAlive()) {
            return false;
        }
        if (this.mob.getTarget() != null) {
            return false;
        }
        double d = this.mob.distanceToSqr(leader);
        return d > KEEP_DIST_SQR && d < GIVE_UP_SQR;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        LivingEntity leader = QixiaFoeSystem.escortOwner(this.mob);
        if (leader != null) {
            this.mob.getNavigation().moveTo(leader, 1.15D);
        }
    }

    @Override
    public void tick() {
        LivingEntity leader = QixiaFoeSystem.escortOwner(this.mob);
        if (leader == null) {
            return;
        }
        if (this.mob.tickCount % 10 == 0) {
            this.mob.getNavigation().moveTo(leader, 1.15D);
        }
        this.mob.getLookControl().setLookAt(leader, 10.0F, 10.0F);
    }
}