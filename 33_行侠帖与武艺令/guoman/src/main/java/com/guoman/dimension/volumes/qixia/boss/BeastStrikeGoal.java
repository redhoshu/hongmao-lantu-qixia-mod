package com.guoman.dimension.volumes.qixia.boss;

import java.util.EnumSet;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Synced, non-biped attacks. The last few ticks are committed so sidestepping works. */
public final class BeastStrikeGoal extends Goal {
    public enum Attack {
        BITE(14,31,3.15,.67), COIL(18,36,3.0,.30),
        FANG(12,29,2.36,.60), POUNCE(16,33,2.82,.49);
        public final int wind, total;
        final double reach,cos;
        Attack(int wind,int total,double reach,double cos) {
            this.wind=wind;this.total=total;this.reach=reach;this.cos=cos;
        }
        public static Attack decode(long stamp) {
            return switch((int)(stamp&7)){
                case 1->BITE; case 2->COIL; case 3->FANG; case 4->POUNCE;
                default->null;
            };
        }
    }
    private final QixiaFoeEntity self;
    private final boolean serpent;
    private LivingEntity locked;
    private Attack attack;
    private long begin,restUntil;
    private float yaw;
    private boolean alternate,spent;
    public BeastStrikeGoal(QixiaFoeEntity mob){
        self=mob;serpent=mob.variant()==QixiaFoeVariant.JU_MANG;
        setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));
    }
    @Override public boolean requiresUpdateEveryTick(){return true;}
    private boolean legal(LivingEntity t){
        return t!=null && t.isAlive() && self.level()==t.level() && self.canAttack(t)
                && !self.isAlliedTo(t) && !(t instanceof Player p && (p.isCreative() || p.isSpectator()));
    }
    @Override public boolean canUse(){return legal(self.getTarget());}
    @Override public boolean canContinueToUse(){
        return attack!=null ? legal(locked) && self.getTarget()==locked : canUse();
    }
    private void face(LivingEntity t){
        yaw=(float)Math.toDegrees(Math.atan2(t.getZ()-self.getZ(),t.getX()-self.getX()))-90;
        self.getLookControl().setLookAt(t,36,27);
    }
    private void reset(){
        locked=null;attack=null;self.beastMotion(0);
    }
    @Override public void stop(){
        self.getNavigation().stop();reset();self.setAggressive(false);
        restUntil=Math.max(restUntil,self.level().getGameTime()+8);
    }
    @Override public void tick(){
        long now=self.level().getGameTime();
        if(attack==null){
            var t=self.getTarget();
            if(!legal(t))return;
            face(t);
            if(now<restUntil)return;
            Attack choice=serpent?(alternate?Attack.COIL:Attack.BITE):(alternate?Attack.POUNCE:Attack.FANG);
            if(self.distanceTo(t)>choice.reach-.15 || !self.hasLineOfSight(t)) {
                if(self.tickCount%6==0 || self.getNavigation().isDone())
                    self.getNavigation().moveTo(t,serpent?1.03:1.14);
                return;
            }
            attack=choice;locked=t;begin=now;spent=false;alternate=!alternate;
            self.setAggressive(true);self.getNavigation().stop();
            self.beastMotion((now<<3)|(attack.ordinal()+1));
            self.playSound(serpent?SoundEvents.CAT_HISS:SoundEvents.SPIDER_AMBIENT,.75f,serpent?.54f:1.17f);
        }
        int tick=(int)(now-begin);
        if(!legal(locked) || tick>=attack.total){
            reset();restUntil=now+(serpent?14:9);
            return;
        }
        if(tick<attack.wind-6)face(locked);
        self.setYRot(yaw);self.yBodyRot=yaw;self.yHeadRot=yaw;
        Vec3 forward=Vec3.directionFromRotation(0,yaw);
        if(attack==Attack.POUNCE && tick==attack.wind-5 && self.onGround())
            self.setDeltaMovement(forward.scale(.23).add(0,.19,0));
        if(!spent && tick>=attack.wind){
            spent=true;
            Vec3 to=locked.position().subtract(self.position());
            self.playSound(serpent?SoundEvents.PLAYER_ATTACK_SWEEP:SoundEvents.SPIDER_STEP,.85f,serpent?.73f:1.3f);
            if(Math.abs(to.y)>1.7 || to.lengthSqr()>attack.reach*attack.reach || !self.hasLineOfSight(locked))return;
            if(to.horizontalDistanceSqr()>.01 && forward.dot(to.normalize())<attack.cos)return;
            if(self.doHurtTarget(locked) && attack==Attack.COIL)
                locked.knockback(.48,-forward.x,-forward.z);
        }
    }
}