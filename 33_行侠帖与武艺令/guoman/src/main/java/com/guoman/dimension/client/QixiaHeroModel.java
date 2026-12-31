package com.guoman.dimension.client;
import com.guoman.dimension.client.anim.UltimateKata;
import com.guoman.dimension.client.fx.FormMotion;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * 七侠人形模型（v8.6 起接 v4 的独立几何）。
 *
 * <p>几何来自 {@link QixiaHeroModels}，每个身份一套 34–45 块的自有几何：
 * 不同的头身比、耳型、尾巴和兵器。
 *
 * <p>v9.6：原来腿和胳膊的方块都挂在同一根骨上（一个 pivot 管两条腿），
 * 所以摆起来只能是"整体抖一下"，看着像没动作。转换器现在把 arm / leg
 * 按 x 中线拆成 arm_r / arm_l / leg_r / leg_l 四个骨，各自带髋/肩枢轴，
 * 这里就能做真正的走路循环：左右腿反相、手臂反摆、躯干随步伐起伏，
 * 站住时换成轻呼吸 + 尾巴和兵器的小幅晃动。
 *
 * <p>v16.2：七套几何里 head 的枢轴原来都写在脚底（y=24），方块却挂在头的位置上，
 * 于是 yaw/pitch 一给就把整颗头绕脚底甩出去——就是"一仰头头飞了"。
 * 转换器（tools/fix_head_pivot.py）已经把枢轴挪到脖子、方块同步下移，
 * 这里只要正常给角度，头就会绕脖子转。
 */
public class QixiaHeroModel<T extends LivingEntity> extends EntityModel<T> {

    private record Sample(int mode,int tick){}
    private static final java.util.WeakHashMap<LivingEntity,Sample> samples=new java.util.WeakHashMap<>();
    public static void preview(LivingEntity e,int mode,int tick){samples.put(e,new Sample(mode,tick));}
    private static final class Bamboo{int at=-100,index=1;boolean was;}
    private static final java.util.WeakHashMap<LivingEntity,Bamboo> live=new java.util.WeakHashMap<>();
    private static final float DEG = (float) Math.PI / 180.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart armR;
    private final ModelPart armL;
    private final ModelPart legR;
    private final ModelPart legL;
    private final ModelPart back;
    private final ModelPart weapon;

    public QixiaHeroModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.head = part(root, "head");
        this.body = part(root, "body");
        this.armR = part(root, "arm_r");
        this.armL = part(root, "arm_l");
        this.legR = part(root, "leg_r");
        this.legL = part(root, "leg_l");
        this.back = part(root, "back");
        this.weapon = part(root, "weapon");
    }

    private static ModelPart part(ModelPart root, String name) {
        return root.hasChild(name) ? root.getChild(name) : null;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        if(body!=null)body.zRot=0;
        if(head!=null)head.zRot=0;
        if(armL!=null)armL.yRot=0;
        float walk = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        // 原版步频：腿在 cos(limbSwing * 0.6662) 上正负交替
        float step = Mth.cos(limbSwing * 0.6662F);
        float breathe = Mth.sin(ageInTicks * 0.06F);

        if (this.head != null) {
            this.head.yRot = Mth.clamp(netHeadYaw, -75.0F, 75.0F) * DEG;
            this.head.xRot = Mth.clamp(headPitch, -35.0F, 35.0F) * DEG + breathe * 0.012F;
        }

        // 走路：两条腿反相摆动，幅度随速度淡入；站着时归零
        if (this.legR != null) {
            this.legR.xRot = step * 0.85F * walk;
        }
        if (this.legL != null) {
            this.legL.xRot = -step * 0.85F * walk;
        }
        // 手臂跟腿反相（左腿前、右臂前），站定时贴回身侧轻轻晃
        if (this.armR != null) {
            this.armR.yRot=0;
            this.armR.xRot = -step * 0.62F * walk + breathe * 0.02F;
            this.armR.zRot = -0.05F - breathe * 0.012F;
        }
        if (this.armL != null) {
            this.armL.xRot = step * 0.62F * walk - breathe * 0.02F;
            this.armL.zRot = 0.05F + breathe * 0.012F;
        }
        if (this.body != null) {
            // 前倾一点点，再加左右微扭，走起来才不是一块板
            this.body.xRot = 0.055F * walk;
            this.body.yRot = step * 0.045F * walk;
            this.body.yScale = 1.0F + breathe * 0.012F;
        }
        if (this.back != null) {
            this.back.xRot = Mth.sin(ageInTicks * 0.1F) * 0.06F + walk * 0.12F;
        }
        if (this.weapon != null) {
            this.weapon.zRot = Mth.sin(ageInTicks * 0.07F) * 0.02F;
            this.weapon.xRot = walk * 0.08F;
        }

        // 挥砍动画：attackTime 在 0~1 之间，驱动右臂、躯干与武器同步向前劈砍
        float flinch=Mth.sin(Math.min(1,entity.hurtTime/10f)*Mth.PI);
        if(body!=null) body.xRot-=.24f*flinch;
        if(head!=null) head.xRot-=.19f*flinch;
        if(armL!=null) armL.xRot-=.57f*flinch;
        var sample=samples.get(entity);
        if(entity instanceof QixiaHeroEntity hero && hero.identity()==QixiaIdentity.DADA){
            var cue=DramaHud.motion(entity);
            var data=live.computeIfAbsent(entity,e->new Bamboo());
            if(entity.swinging && !data.was){data.at=entity.tickCount;data.index^=1;}
            data.was=entity.swinging;
            int age=entity.tickCount-data.at;
            int move=sample!=null?sample.mode():cue!=null?(cue.kind()==1?9:8):
                (age>=0 && age<(data.index==0?12:14))?6+data.index:0;
            if(sample!=null && (move==4||move==5||move==3))move=move==4?9:move==5?8:6;
            if(move>=6){
                float len=move==7?14f:12f;
                float u=sample!=null ? (sample.tick()%((int)len))/len:cue!=null?Math.clamp((ageInTicks-cue.at())/cue.duration(),0f,1f):Math.clamp((ageInTicks-data.at)/len,0f,1f);
                float lift=move>=8?Math.min(1,u*2.2f):Mth.sin(u*Mth.PI);
                float sweep=move>=8?lift:Mth.sin(2*u*Mth.PI);
                float dir=move==7?-1:1;
                if(body!=null){body.yRot+=dir*.75f*sweep;body.xRot+=(move==9?.52f:.12f)*lift;body.zRot+=dir*.1f*lift;}
                if(head!=null){head.yRot-=dir*.5f*sweep;head.xRot+=(move==9?.43f:-.1f)*lift;}
                if(armR!=null){armR.xRot-=(move==9?.26f:1.4f)*lift;armR.zRot-=dir*.86f*sweep;armR.yRot+=.34f*lift;}
                if(armL!=null){armL.xRot-=(move==9?.19f:1.16f)*lift;armL.yRot-=.81f*sweep;armL.zRot+=.6f*lift;}
                if(legL!=null)legL.xRot-=.39f*lift;
                if(legR!=null)legR.xRot+=.22f*lift;
                return;
            }
        }
        if (this.attackTime > 0.0F && entity.hurtTime<6) {
            float swing = Mth.sin(this.attackTime * (float) Math.PI);
            float twist = Mth.sin(this.attackTime * (float) Math.PI * 2.0F);
            if (this.armR != null) {
                this.armR.xRot = -1.76f*swing-.58f*twist;
                this.armR.yRot = 0.45F * swing;
                this.armR.zRot = 0.25F * twist;
            }
            if (this.armL != null) {
                this.armL.xRot = -0.45F * swing;
            }
            if (this.body != null) {
                this.body.yRot -= 0.4F * twist;
                if(legL!=null) legL.xRot-=swing*.26f;
                if(legR!=null) legR.xRot+=swing*.18f;
                this.body.xRot -= 0.14F * swing;
            }
            if (this.weapon != null) {
                this.weapon.xRot = 0.55F * swing;
                this.weapon.zRot = 0.30F * twist;
            }
        }

        // Hero NPCs receive the same server-authoritative combat clock as players.
        // The old model only consumed vanilla attackTime, so a windup packet could
        // show effects while the body stayed in an idle pose.  Consume the shared
        // kata frame here to keep hands, torso and feet readable in third person.
        if (entity instanceof QixiaHeroEntity hero) {
            float partial = ageInTicks - Mth.floor(ageInTicks);
            FormMotion.Pose live = FormMotion.sample(hero, partial);
            if (live != null) {
                applyCombatPose(hero, live);
            }
            roleSignature(hero, ageInTicks, walk);
        }
    }

    /** Small identity-specific corrections keep the five frequently shown heroes distinct. */
    private void roleSignature(QixiaHeroEntity hero, float age, float walk) {
        float breathe = Mth.sin(age * .055F);
        switch (hero.identity()) {
            case HONGMAO -> {
                if (body != null) body.yRot += breathe * .025F + .025F * walk;
                if (armR != null) armR.zRot -= .025F * walk;
                if (armL != null) armL.zRot += .018F * walk;
            }
            case SHALI -> {
                if (body != null) body.xRot += .035F + .045F * walk;
                if (legR != null) legR.xRot -= .08F * walk;
                if (legL != null) legL.xRot += .08F * walk;
                if (armR != null) armR.zRot -= .04F;
                if (armL != null) armL.zRot += .04F;
            }
            case TIAOTIAO -> {
                if (body != null) body.xRot -= .018F + .025F * walk;
                if (head != null) head.yRot += breathe * .045F;
                if (legR != null) legR.xRot *= 1.08F;
                if (legL != null) legL.xRot *= 1.08F;
            }
            case DOUDOU -> {
                if (body != null) body.zRot += breathe * .028F;
                if (head != null) head.xRot += breathe * .016F;
                if (armL != null) armL.xRot += .06F * walk;
            }
            case DADA -> {
                if (body != null) body.xRot += .02F * walk;
                if (head != null) head.yRot += breathe * .02F;
            }
            default -> { }
        }
    }

    private void applyCombatPose(QixiaHeroEntity hero, FormMotion.Pose live) {
        float phase = Mth.clamp(live.phase(), 0.0F, 1.0F);
        UltimateKata.Frame kata = UltimateKata.sample(live.form(), phase, live.epic());
        float weight = live.epic() ? UltimateKata.weight(phase) : 0.72F;
        if (weight <= 0.001F) return;

        boolean left = hero.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT;
        float sign = left ? -1.0F : 1.0F;
        ModelPart primary = left ? armL : armR;
        ModelPart support = left ? armR : armL;

        if (body != null) {
            body.xRot += kata.body().x() * DEG * 0.42F * weight;
            body.yRot += kata.body().y() * DEG * 0.52F * weight;
            body.zRot += kata.body().z() * DEG * 0.36F * weight;
        }
        if (head != null) {
            head.xRot += kata.body().x() * DEG * 0.18F * weight;
            head.yRot += sign * kata.body().y() * DEG * 0.22F * weight;
        }
        if (primary != null) {
            primary.xRot += (-kata.sword().x() - kata.elbow() * 0.20F) * DEG * weight;
            primary.yRot += sign * kata.sword().y() * DEG * 0.48F * weight;
            primary.zRot += sign * kata.sword().z() * DEG * 0.42F * weight;
        }
        if (support != null) {
            support.xRot += (-kata.palm().x() - kata.freeElbow() * 0.16F) * DEG * weight;
            support.yRot += sign * kata.palm().y() * DEG * 0.36F * weight;
            support.zRot += sign * kata.palm().z() * DEG * 0.30F * weight;
        }
        if (legR != null) legR.xRot += kata.knee() * DEG * 0.24F * weight;
        if (legL != null) legL.xRot += kata.rear() * DEG * 0.24F * weight;
        if (back != null) back.xRot += kata.lift() * 0.28F * weight;
        if (weapon != null) {
            weapon.xRot += kata.edge().x() * DEG * 0.28F * weight;
            weapon.yRot += sign * kata.edge().y() * DEG * 0.24F * weight;
            weapon.zRot += sign * kata.edge().z() * DEG * 0.24F * weight;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, int color) {
        poseStack.pushPose();
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
        poseStack.popPose();
    }
}
