package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.epic.EpicNpcPatches;
import com.guoman.dimension.volumes.qixia.epic.SwordSchools;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import static com.guoman.dimension.client.rig.DrawMotion.RAD;

/** Retarget the live Epic Fight biped onto the supplied cuboid rigs.
 * Arm length and handedness come from the model, not from the name of its bone.
 * Root movement remains server-authoritative. */
final class EpicRig {
    private EpicRig() {}
    private static Vector3f point(OpenMatrix4f m) { return new Vector3f(m.m30,m.m31,m.m32); }
    private static Vector3f pivot(RigModel m,int index) {
        float[] p=m.bones()[index].pivot;
        return new Vector3f(p[0],p[1],p[2]);
    }
    private static void rotate(RigModel m,RigPose out,String bone,Quaternionf rotation) {
        Integer i=m.indexOf(bone);
        if(i==null)return;
        Vector3f angles=rotation.normalize().getEulerAnglesZYX(new Vector3f()).div(RAD);
        if(angles.isFinite()){out.rot[i][0]=angles.x;out.rot[i][1]=angles.y;out.rot[i][2]=angles.z;}
    }
    static boolean apply(Mob mob,RigModel model,RigPose out,RigPins.Pin[] pins,
                         WeaponFrame[] frames,boolean[] weapons,float[] take,float partial,Footwork feet) {
        if(pins.length<10 || !mob.isAlive() || CastPreview.posed(mob) || mob.isSleeping()
                || QinPerformance.active(mob) || UmbrellaPlay.action(mob)!=null)return false;
        var patch=EpicFightCapabilities.getEntityPatch(mob,EpicNpcPatches.Patch.class);
        if(patch==null || patch.getAnimator()==null)return false;
        var state=patch.getEntityState();
        var player=patch.getAnimator().getPlayerFor(null);
        if(player==null)return false;
        var motion=player.getRealAnimation().get();
        boolean attacking=motion instanceof AttackAnimation;
        // The quiet interval reads as a character-specific guard. Keep navigation,
        // item use, bow draw, unsheathing and recovery under their own controllers.
        boolean guard=!state.inaction() && !state.hurt() && !attacking;
        if(guard){
            if(!(mob instanceof NpcStance pose) || pose.carryMode()!=NpcStance.READY
                    || mob.isUsingItem() || mob.swinging || mob.isPassenger() || !mob.onGround()
                    || mob.getDeltaMovement().horizontalDistanceSqr()>.0036 || mob.hurtTime>0
                    || (weapons[0] && take[0]<.96f) || (weapons[1] && take[1]<.96f))return false;
        }
        boolean nativeStrike=guard || attacking && motion.getLocation().getNamespace().equals("guoman");
        var a=patch.getArmature();
        var pose=guard?SwordSchools.strikes(mob).getFirst().animation().get().getRawPose(0)
                :patch.getAnimator().getPose(partial);
        var tr=a.getPoseAsTransformMatrix(pose,false);
        var body=pins[3];
        Integer chest=model.indexOf(body.bone());
        if(chest==null)return false;
        float phase=Math.clamp(net.minecraft.util.Mth.lerp(partial,player.getPrevElapsedTime(),player.getElapsedTime())
                /Math.max(.01f,motion.getTotalTime()),0,1);
        var action=nativeStrike && attacking?SwordSchools.find(motion.getRegistryName()):null;
        var step=action==null?null:com.guoman.dimension.volumes.qixia.epic.Qinggong.profile(action.motion());
        float clock=phase*motion.getTotalTime()*20;
        float tuck=step==null||mob.onGround()?0:FirePose.pulse(clock,.11f*action.load(),.44f*action.load(),
                action.load()*.71f,action.load()+1.4f);
        if(nativeStrike && attacking)
            com.guoman.dimension.client.fx.StrikeGlow.sample(mob,motion.getRegistryName(),phase*motion.getTotalTime()*20);
        if(nativeStrike) {
            // Remove the preceding walk/swing from the remaining parent and wrist bones.
            out.reset(model);
            float height=point(tr[a.rootJoint.getId()]).y;
            float lift=Math.clamp(height-.764f,-.23f,.43f);
            if(guard)lift+=(float)Math.sin((mob.tickCount+partial)*.12f+mob.getId())*.008f;
            for(int idx=0;idx<model.bones().length;idx++)
                if(model.bones()[idx].parent<0)out.pos[idx][1]+=lift*model.height()/1.86f;
        }
        // The arm span yields a stable chest turn even on elbow-only or asymmetrical models.
        var across=point(tr[a.armR.getId()]).sub(point(tr[a.armL.getId()]));
        var spine=point(tr[a.head.getId()]).sub(point(tr[a.chest.getId()]));
        float turn=(float)Math.atan2(-across.z,across.x);
        feet.reset();
        // Spin the entire hierarchy around its foot centre. Only the remaining
        // hip-to-shoulder wind belongs on the torso, especially past 90 degrees.
        var root=tr[a.rootJoint.getId()];
        float swivel=nativeStrike?(float)Math.atan2(-root.m02,root.m00):0f;
        if(!Float.isFinite(swivel))swivel=0;
        feet.spin(swivel/RAD);
        feet.tumble(mob,action,clock);
        float ribTurn=(float)Math.atan2(Math.sin(turn-swivel),Math.cos(turn-swivel));
        float lean=Math.clamp((float)Math.atan2(spine.z,Math.max(.05f,spine.y)),-1.06f,.9f);
        float tilt=Math.clamp((float)Math.atan2(across.y,Math.hypot(across.x,across.z)),-.55f,.55f);
        var posture=new Quaternionf().rotationY(ribTurn*(nativeStrike?1:.78f)).rotateZ(tilt*.90f).rotateX(lean*.87f);
        rotate(model,out,body.bone(),new Quaternionf(posture));
        rotate(model,out,pins[2].bone(),new Quaternionf().rotationYXZ(-(float)Math.sin(ribTurn)*.55f,-lean*.42f,-tilt*.46f));
        Quaternionf inv=posture.invert().rotateY(-swivel);
        boolean staff=QixiaWeaponGrades.isStaff(mob.getMainHandItem());
        boolean lefty=mob.getMainArm()==HumanoidArm.LEFT && !nativeStrike;
        for(int i=0;i<2;i++){
            int legIndex=4+2*i;
            boolean onLeft=pins[legIndex].x()<body.x();
            var thigh=point(tr[(onLeft?a.thighL:a.thighR).getId()]);
            var knee=point(tr[(onLeft?a.legL:a.legR).getId()]).sub(thigh).rotateY(-swivel);
            if(knee.lengthSquared()>.0001f) {
                boolean whiteLeap=action!=null&&action.school().equals("bai_mao")&&step!=null;
                float bend=Math.clamp((float)Math.atan2(-knee.z,-knee.y),-1.6f,1.55f);
                float spread=Math.clamp((float)Math.atan2(knee.x,-knee.y),-.75f,.75f);
                boolean leading=step!=null && (step.knee()>0)==onLeft;
                // White Cat already has two independent tucked legs in his native
                // clip. An extra generic tuck here would curl both boots backwards.
                if(tuck>0 && !whiteLeap){
                    bend+=(leading?1.10f:-.58f)*tuck;
                    spread+=(onLeft?-.15f:.15f)*tuck;
                }
                rotate(model,out,pins[legIndex].bone(),new Quaternionf().rotationZYX(spread,ribTurn*.15f,bend));
                if(!pins[legIndex+1].bone().equals(pins[legIndex].bone())){
                    float flex=-Math.clamp((.765f-thigh.y)*3.15f+Math.abs(bend)*.45f+tuck*(leading?.82f:.53f),.04f,1.58f);
                    if(whiteLeap){
                        // The native shin's +Y axis follows the toe. Project into
                        // the plane of the thigh, then keep the relative knee bend.
                        var leg=tr[(onLeft?a.legL:a.legR).getId()];
                        var toe=new Vector3f(leg.m10,leg.m11,leg.m12).rotateY(-swivel).rotateZ(-spread);
                        float angle=(float)Math.atan2(-toe.z,-toe.y)-bend;
                        float measured=Math.clamp((float)Math.atan2(Math.sin(angle),Math.cos(angle)),-2.23f,-.015f);
                        float active=FirePose.pulse(clock,1.5f,4f,action.load()-.4f,action.load()+3.4f);
                        if(Float.isFinite(measured))flex+=(measured-flex)*active;
                    }
                    rotate(model,out,pins[legIndex+1].bone(),new Quaternionf().rotationX(flex));
                }
            }
            boolean left=pins[i].x()<body.x();
            boolean main=left==lefty;
            Integer shoulder=model.indexOf(pins[8+i].bone());
            if(shoulder==null)continue;
            var tool=tr[(main?a.toolR:a.toolL).getId()];
            var upper=tr[(main?a.armR:a.armL).getId()];
            var base=pivot(model,shoulder);
            float reach=base.distance(pins[i].x(),pins[i].y(),pins[i].z());
            var vector=point(tool).sub(point(upper));
            if(staff&&!main){
                var right=tr[a.toolR.getId()];
                vector.set(right.m30-right.m20*.42f,right.m31-right.m21*.42f,right.m32-right.m22*.42f).sub(point(upper));
            }
            if(lefty)vector.x=-vector.x;
            inv.transform(vector);
            vector.mul(reach/.60f).add(base);
            if(vector.isFinite()) DrawMotion.aim(model,out,pins,i,vector,1);
            if(!weapons[i])continue;
            // Local +Y on the item is -Z in the EF tool. Keep exactly the
            // columns used by the physical sweep (OpenMatrix.toQuaternion
            // transposes its input, reversing the lift and the wrist turn).
            var orientation=new Quaternionf().setFromUnnormalized(new org.joml.Matrix3f(
                    tool.m00,tool.m01,tool.m02, tool.m10,tool.m11,tool.m12,
                    tool.m20,tool.m21,tool.m22)).normalize().rotateX(-1.5707963f);
            if(lefty)orientation.set(orientation.x,-orientation.y,-orientation.z,orientation.w);
            var held=main?mob.getMainHandItem():mob.getOffhandItem();
            if(held.is(com.guoman.dimension.volumes.qixia.QixiaItems.BAMBOO.get())
                    || held.getItem() instanceof net.minecraft.world.item.SwordItem
                       && !net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(held.getItem()).getNamespace().equals("guoman"))
                orientation.rotateZ(.7853982f);
            if(held.is(com.guoman.dimension.volumes.qixia.QixiaFoeGear.NIU_AXE.get()))orientation.rotateY(1.5707963f);
            take[i]=1;
            frames[i].epic(new Quaternionf(inv).mul(orientation),attacking?phase:0);
        }
        return true;
    }
}
