package com.guoman.dimension.client.rig;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import com.guoman.dimension.client.fx.BladeLight;
import com.guoman.dimension.volumes.qixia.fx.Beat;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;

/**
 * 每个实体身上那一小叠"现在在放哪段、上一段放到哪、什么时候换"。
 *
 * <p>全部可从实体自身状态推出来的东西（挨打、挥击、死、跑）都不存这里，
 * 存的是"这一次触发从哪一刻开始"，否则挨打十 tick 里会被反复重启，
 * 动作永远停在第一帧。
 *
 * <p>实体消失由 WeakHashMap 自己回收，不用手动清。
 */
final class RigState {

    private static final float FADE = 0.16F;

    private RigModel.Clip current;
    private float currentStart;
    private RigModel.Clip previous;
    private float previousStart;
    private float fadeStart = -100.0F;

    /** 走/跑动作的播放速率：脚步要跟得上实际位移，否则会滑步（史诗战斗那种'脚底打滑'正是缺这一项）。 */
    private float currentRate = 1.0F;
    private float previousRate = 1.0F;

    private float lastAttackAnim;
    private int signalAt=Integer.MIN_VALUE;
    private int lastHurt;
    private float blendTime=FADE;
    private InteractionHand activeHand=InteractionHand.MAIN_HAND;
    final DrawMotion draw=new DrawMotion();
    private int lastMotionTick=Integer.MIN_VALUE, lastSwingTick=-20;
    private boolean swinging;
    private float sitting;
    private boolean specialDone;
    private float nextSpecialAt;

    /** 待机小动作（表情 / 抖腿 / 端酒 / 抱拳）当前正在放的那一段，以及下一段什么时候抽。 */
    private RigModel.Clip emoteClip;
    private float emoteStart;
    private float nextEmoteAt;
    private double lastX = Double.NaN;
    private double lastZ;
    private double speed;

    /** 走/站之间的滞回标记，配合 lastSwitch 防"每帧换动作"。 */
    private boolean wasMoving;
    private float lastSwitch = -100.0F;
    /** 这一帧是不是正在打（表情要跟着变）。 */
    private boolean attackFace;
    private int swingIndex;
    private RigModel.Clip firstBlow, secondBlow, wind, broken;
    private com.guoman.dimension.client.DramaHud.Motion previousCue;

    private final RigPose poseA;
    private final RigPose poseB;
    private final RigPose poseOut;

    RigState(RigModel model) {
        int n = model.bones().length;
        this.poseA = new RigPose(n);
        this.poseB = new RigPose(n);
        this.poseOut = new RigPose(n);
    }

    RigPose pose() {
        return poseOut;
    }

    String action(){return current == null ? "" : current.name;}
    boolean attacking(){return attackFace;}
    boolean turning(){return current!=null && current==secondBlow;}
    boolean winding(){return current!=null && current==wind;}
    boolean staggered(){return current!=null && current==broken;}
    InteractionHand activeHand(){return activeHand;}
    float propPhase(RigModel model,RigProfile profile,Mob e,float partial){
        if(current==null || !(current==firstBlow||current==secondBlow||current==profile.pick(model,profile.attack())))return 0;
        return Math.clamp(((e.tickCount+partial)/20f-currentStart)*currentRate/Math.max(.05f,current.length),0f,1f);
    }
    boolean update(RigModel model, RigProfile profile, Mob entity, float partial) {
        float now = (entity.tickCount + partial) / 20.0F;
        if (entity.tickCount!=lastMotionTick) {
            trackSpeed(entity);
            lastMotionTick=entity.tickCount;
            float sit=entity instanceof net.minecraft.world.entity.TamableAnimal m && m.isInSittingPose() ? 1f : 0f;
            sitting+=Math.clamp(sit-sitting,-.18f,.18f);
        }
        boolean alert=entity instanceof NpcStance s && s.carryMode()!=NpcStance.REST;
        if (alert || speed>.55 || entity.swinging || entity.hurtTime>0 || entity.isAggressive() || sitting>.03f) {
            emoteClip=null;
            nextEmoteAt=now+2;
        }
        if (current == null) {
            firstBlow=model.clip(RoleMotion.clip(profile.rig(),entity,"lead"));
            secondBlow=model.clip(RoleMotion.clip(profile.rig(),entity,"turn"));
            wind=model.clip(RoleMotion.clip(profile.rig(),entity,"wind"));
            broken=model.clip(RoleMotion.clip(profile.rig(),entity,"break"));
            current = first(profile, model);
            currentStart = now;
        }
        if (entity instanceof com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity beast
                && beast.beastMotion()!=0 && beast.isAlive()
                && BeastMotion.apply(beast,model,poseOut,partial)) {
            attackFace=true;
            return false;
        }
        var cue=com.guoman.dimension.client.DramaHud.motion(entity);
        var forced=cue==null?null:cue.kind()==Beat.BREAK?broken:wind;
        // A swing packet, a local animation wrap and a confirmed hit can describe the same blow.
        float anim=entity.getAttackAnim(partial);
        int age=BladeLight.latest(entity);
        int tick=entity.tickCount;
        boolean fresh=age>=0 && age<4 && tick-age!=signalAt;
        if(fresh)signalAt=tick-age;
        boolean start=entity.swinging&&!swinging || anim>0 && (lastAttackAnim==0||anim+.35f<lastAttackAnim);
        boolean swing=start && tick-lastSwingTick>=4 || fresh && tick-lastSwingTick>=6;
        swinging=entity.swinging;
        lastAttackAnim=anim;
        boolean hit=entity.hurtTime>lastHurt;
        lastHurt=entity.hurtTime;
        boolean striking=current!=null && (current==firstBlow||current==secondBlow||current==profile.pick(model,profile.attack()));
        boolean locked=cue!=null && cue.kind()==Beat.BREAK;
        if (entity.isDeadOrDying() || entity.deathTime > 0) {
            RigModel.Clip death = profile.pick(model, profile.death());
            if (death != null) {
                if (current != death) {
                    switchTo(death, now - entity.deathTime / 20.0F, now);
                }
            } else {
                // A renderer can revisit a toppled actor many times per tick. Rebuild the base before
                // every facial adjustment, otherwise the death nod and eyelid scales accumulate.
                attackFace = false;
                sample(model, now);
                return true;
            }
        } else if (swing && !locked) {
            if(cue!=null && cue!=previousCue)swingIndex=cue.step()&1;
            RigModel.Clip attack=((swingIndex++)&1)==0?firstBlow:secondBlow;
            if(attack==null)attack=profile.pick(model,profile.attack());
            if(attack!=null){
                activeHand=entity.swingingArm==null?InteractionHand.MAIN_HAND:entity.swingingArm;
                lastSwingTick=tick;
                boolean release=current==wind && wind!=null;
                // The melee contact frame is at about three ticks. Specials have wound up already.
                float duration=Math.clamp(attack.length*.57f,.32f,.44f);
                float rate=attack.length/duration;
                float from=now-duration*(release?.16f:!start&&fresh?.30f:0f);
                if(current==attack){currentStart=from;currentRate=rate;previous=null;}
                else switchTo(attack,from,now,rate);
                blendTime=release?.036f:.056f;
            }
        } else if (forced!=null && (locked||cue!=previousCue||!striking && tick-lastSwingTick>=5)) {
            if(cue!=previousCue || current!=forced){
                float seconds=cue.at()/20f;
                float rate=forced.length/Math.max(.05f,cue.duration()*.05f);
                if(current==forced){currentStart=seconds;currentRate=rate;}
                else switchTo(forced,seconds,now,rate);
                if(forced==wind)swingIndex=cue.step()&1;
            }
        } else if (hit && !(striking && tick-lastSwingTick<5)) {
            RigModel.Clip hurt = profile.pick(model, profile.hurt());
            if (hurt != null) {
                float rate=Math.max(1f,hurt.length/.21f);
                if(current==hurt){currentStart=now;currentRate=rate;}
                else switchTo(hurt,now,now,rate);
                blendTime=.05f;
            }
        } else if (entity.isVehicle() && "tiaotiao".equals(profile.rig())) {
            // 跳跳背上驮着人：整段用 piggyback 的背负姿势，别的动作一律让位
            RigModel.Clip carry = profile.pick(model, "piggyback");
            if (carry != null) {
                if (current != carry) {
                    switchTo(carry, now, now);
                }
            } else if (!busy(profile, model, now)) {
                idleOrWalk(model, profile, entity, now);
            }
        } else {
            if (!busy(profile, model, now)) {
                idleOrWalk(model, profile, entity, now);
            }
        }
        if (previous != null && now - fadeStart >= blendTime) {
            previous = null;
        }
        RigModel.Clip attack = profile.pick(model, profile.attack());
        previousCue=cue;
        attackFace = current!=null && (current==attack || current==firstBlow || current==secondBlow || current==wind);
        sample(model, now);
        if (sitting>0 && entity.isAlive()) {
            for (String name:new String[]{"leg_l","leg_r","RightLeg","LeftLeg"}) accentRot(model,name,68*sitting,0,0);
            for (String name:new String[]{"shin_l","shin_r","LeftLowerLeg","RightLowerLeg"}) accentRot(model,name,-82*sitting,0,0);
            float down="ma_sanniang".equals(profile.rig())?3.25f:"da_ben_ganniang".equals(profile.rig())?5.2f:3f;
            for (int index=0;index<model.bones().length;index++)
                if(model.bones()[index].parent<0) poseOut.pos[index][1]-=down*sitting;
        }
        return false;
    }

    /** 走/跑的播放速率：参考 2.6 格/秒，夹在 0.65–1.75，慢走不拖、冲刺不抖。 */
    private float gaitRate() {
        return net.minecraft.util.Mth.clamp((float) (speed / 2.6), 0.65F, 1.75F);
    }

    /**
     * 既不打也不挨打时的三选一：待机小动作 → 特技 → 走/站。
     *
     * <p>小动作排在特技前面，是因为它要"占住整段"：一段 {@code face_smug} 放一半被 idle 顶掉，
     * 脸会卡在半笑半平的中间帧。所以这里用 emoteClip 挡住，放完才放行。
     */
    private void idleOrWalk(RigModel model, RigProfile profile, Mob entity, float now) {
        boolean emoteBusy = emoteClip != null && now - emoteStart < emoteClip.length - 0.04F;
        if (emoteClip != null && !emoteBusy) {
            emoteClip = null;
        }
        if (emoteBusy) {
            if (current != emoteClip) {
                switchTo(emoteClip, emoteStart, now);
            }
            return;
        }
        String special = sitting>.05f || speed>.75f ? null : specialNow(model, profile, entity, now);
        RigModel.Clip sp = special == null ? null : profile.pick(model, special);
        if (sp != null) {
            switchTo(sp, now, now);
            return;
        }
        RigModel.Clip walk = profile.pick(model, profile.walk());
        RigModel.Clip run = profile.pick(model, profile.run());
        // 速度在阈值附近抖时不能每一帧都换动作，否则走/站来回切、手臂跟着抽
        if (speed > 0.75F && sitting<.05f) {
            wasMoving = true;
        } else if (speed < 0.30F || sitting>=.05f) {
            wasMoving = false;
        }
        RigModel.Clip moving = null;
        if (wasMoving) {
            moving = run != null && speed > 3.1F ? run : walk;
        }
        if (moving != null) {
            if (current != moving && now - lastSwitch > 0.12F) {
                switchTo(moving, now, now, gaitRate());
            }
            // 已经在走：速度变了就微调播放速率，脚步跟着位移走，不滑步
            currentRate = currentRate * 0.85F + gaitRate() * 0.15F;
            return;
        }
        RigModel.Clip idle = profile.pick(model, profile.idle());
        if (idle != null && current != idle && now - lastSwitch > 0.12F) {
            switchTo(idle, now, now);
        }
        startEmoteIfDue(model, profile, entity, now);
    }

    /** 站定时隔几秒抽一段表情/小动作出来放。 */
    private void startEmoteIfDue(RigModel model, RigProfile profile, Mob entity, float now) {
        if (profile.emotes() == null || profile.emotes().isEmpty() || now < nextEmoteAt) {
            return;
        }
        // 5–14 秒一个，够稀，走过路过不会觉得在抽风
        nextEmoteAt = now + 5.0F + entity.getRandom().nextFloat() * 9.0F;
        String name = profile.emotes().get(entity.getRandom().nextInt(profile.emotes().size()));
        RigModel.Clip c = profile.pick(model, name);
        if (c == null) {
            return;
        }
        emoteClip = c;
        emoteStart = now;
    }

    private void trackSpeed(Mob entity) {
        if (Double.isNaN(lastX)) {
            lastX = entity.getX();
            lastZ = entity.getZ();
            return;
        }
        double dx = entity.getX() - lastX;
        double dz = entity.getZ() - lastZ;
        lastX = entity.getX();
        lastZ = entity.getZ();
        double now = Math.sqrt(dx * dx + dz * dz) * 20.0;
        // 传送/击退会瞬间拉高，取 0.75 的惯性，避免一帧抖成跑步
        speed = now>40.0 ? 0.0 : speed*.54 + now*.46;
    }

    private RigModel.Clip first(RigProfile profile, RigModel model) {
        RigModel.Clip idle = profile.pick(model, profile.idle());
        return idle != null ? idle : model.clip("idle");
    }

    private void switchTo(RigModel.Clip clip, float start, float now) {
        switchTo(clip, start, now, 1.0F);
    }

    /** 切到某段，并给出它的播放速率（1.0 = 原速；走/跑按位移速度缩放）。 */
    private void switchTo(RigModel.Clip clip, float start, float now, float rate) {
        if (clip == null || clip == current) {
            currentStart = Math.min(currentStart, start);
            return;
        }
        previous = current;
        previousStart = currentStart;
        previousRate = currentRate;
        current = clip;
        currentStart = start;
        currentRate = rate;
        fadeStart = now;
        blendTime=FADE;
        lastSwitch = now;
    }

    /** busy = 正在放不可被打断的动作（打、挨打、特技）。走和站随时可以让位。 */
    private boolean busy(RigProfile profile, RigModel model, float now) {
        if (current == null) {
            return false;
        }
        if(current==wind || current==broken)return false;
        if (current == emoteClip || (profile.emotes()!=null && profile.emotes().stream().anyMatch(id -> current==model.clip(id)))) {
            // 小动作自己按长度收尾，别让 busy 把它锁死成永久动作
            return false;
        }
        if (current == profile.pick(model, profile.idle())
                || current == profile.pick(model, profile.walk())
                || current == profile.pick(model, profile.run())) {
            return false;
        }
        float len = current.length;
        return (now - currentStart)*currentRate < len - 0.02F;
    }


    private String specialNow(RigModel model, RigProfile profile, Mob entity, float now) {
        if (profile.special() == null || !model.has(profile.special())) {
            return null;
        }
        float hp = entity.getMaxHealth() <= 0.0F ? 1.0F : entity.getHealth() / entity.getMaxHealth();
        switch (profile.rig()) {
            case "niu_xuanfeng", "hei_xiaohu" -> {
                if (hp < 0.35F && !specialDone) {
                    specialDone = true;
                    return profile.special();
                }
            }
            case "zhu_wujie" -> {
                if (!specialDone && entity.level().getNearestPlayer(entity, 8.0) instanceof Player) {
                    specialDone = true;
                    return profile.special();
                }
            }
            case "ju_mang" -> {
                if (now >= nextSpecialAt) {
                    nextSpecialAt = now + 7.0F + entity.getRandom().nextFloat() * 5.0F;
                    return profile.special();
                }
            }
            case "qi_lin" -> {
                if (entity.isVehicle() && now >= nextSpecialAt) {
                    nextSpecialAt = now + 9.0F;
                    return profile.special();
                }
            }
            default -> {
            }
        }
        return null;
    }

    private void sample(RigModel model, float now) {
        poseA.reset(model);
        poseA.apply(model, current, clipTime(current, currentStart, now, currentRate));
        if (previous != null) {
            poseB.reset(model);
            poseB.apply(model, previous, clipTime(previous, previousStart, now, previousRate));
            float w = Math.clamp((now - fadeStart) / blendTime,0f,1f);
            poseOut.blend(poseB, poseA, w * w * (3.0F - 2.0F * w));
        } else {
            poseOut.copyFrom(poseA);
        }
    }

    private void accentRot(RigModel model, String bone, float x, float y, float z) {
        Integer i = model.indexOf(bone);
        if (i == null) {
            return;
        }
        poseOut.rot[i][0] += x;
        poseOut.rot[i][1] += y;
        poseOut.rot[i][2] += z;
    }

    private static float clipTime(RigModel.Clip clip, float start, float now, float rate) {
        float t = (now - start) * rate;
        if (clip == null) {
            return 0.0F;
        }
        if (t < 0.0F) {
            t = 0.0F;
        }
        if (clip.loop) {
            return clip.length <= 0.0F ? 0.0F : t % clip.length;
        }
        return Math.min(t, clip.length);
    }
}

