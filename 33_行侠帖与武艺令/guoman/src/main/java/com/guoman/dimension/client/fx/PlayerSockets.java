package com.guoman.dimension.client.fx;

import com.guoman.dimension.client.rig.EpicHand;
import com.guoman.dimension.client.rig.SevenBlade;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import com.guoman.dimension.volumes.qixia.epic.EpicWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.model.armature.HumanoidArmature;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/** Relative to the interpolated feet, in world axes. Matrix order agrees with EF's animation trails. */
record PlayerSockets(Vector3f main,Vector3f other,Vector3f tip,Vector3f footR,Vector3f footL,boolean first) {
    private static Vector3f at(OpenMatrix4f matrix,float down){
        return new Vector3f(matrix.m30-down*matrix.m10,matrix.m31-down*matrix.m11,matrix.m32-down*matrix.m12);
    }
    private static Vector3f world(Vector3f v,float yaw){return v.rotateY(-yaw);}
    static boolean first(Player p){
        var mc=Minecraft.getInstance();
        return p==mc.player && mc.getCameraEntity()==p && mc.options.getCameraType().isFirstPerson();
    }
    static PlayerSockets get(Player p,float partial){
        var mc=Minecraft.getInstance();boolean close=first(p);
        float yaw=Mth.rotLerp(partial,p.yBodyRotO,p.yBodyRot)*Mth.DEG_TO_RAD;
        int side=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        var stack=p.getMainHandItem();int blade=SevenBlade.slot(stack);
        boolean staff=QixiaWeaponGrades.isStaff(stack);
        float extent=blade>=0?SevenBlade.tip(blade)*(close?.036f:.031f):staff?1.31f:stack.isEmpty()?.24f:.9f;
        Vector3f main=world(new Vector3f(-side*.37f,p.getBbHeight()*.62f,.4f),yaw);
        Vector3f other=world(new Vector3f(side*.37f,p.getBbHeight()*.62f,.38f),yaw);
        Vector3f axis=world(new Vector3f(-.21f*side,.74f,.65f).normalize(),yaw);
        Vector3f right=world(new Vector3f(-.2f,.19f,.18f),yaw),left=world(new Vector3f(.2f,.19f,.18f),yaw);
        var patch=EpicFightCapabilities.getPlayerPatch(p);
        if(patch!=null&&patch.isEpicFightMode()&&patch.getArmature() instanceof HumanoidArmature arm){
            var pose=patch.getAnimator().getPose(partial);
            var scale=patch.getDrawnScale();
            var model=new OpenMatrix4f().rotateDeg(180f,Vec3f.Y_AXIS)
                .scale(scale.x,scale.y,scale.z).mulBack(patch.getModelMatrix(partial));
            var tool=arm.getBoundTransformFor(pose,arm.toolR).mulFront(model);
            Vector3f grip=at(tool,0);
            var way=new Vector3f(-tool.m20,-tool.m21,-tool.m22);
            if(grip.isFinite()&&grip.lengthSquared()<64 && way.isFinite()&&way.lengthSquared()>.0001f){
                main=grip;axis=way.normalize();
                other=at(arm.getBoundTransformFor(pose,arm.toolL).mulFront(model),0);
                right=at(arm.getBoundTransformFor(pose,arm.legR).mulFront(model),.47f);
                left=at(arm.getBoundTransformFor(pose,arm.legL).mulFront(model),.47f);
            }
        }
        if(close){
            var camera=mc.gameRenderer.getMainCamera();
            var rel=camera.getPosition().subtract(p.getPosition(partial)).toVector3f();
            if(patch!=null&&patch.isEpicFightMode()&&EpicWeapons.handles(stack)){
                boolean both=staff || EpicFightCapabilities.getItemStackCapability(stack).getStyle(patch)==CapabilityItem.Styles.TWO_HAND;
                var hand=EpicHand.pose(mc.player,partial,0,both,staff);
                main=hand.grip().rotate(camera.rotation()).add(rel);
                axis=hand.axis().rotate(camera.rotation());
                if(both)other=new Vector3f(main).fma(staff?.425f:-.145f,axis);
            }else{
                main=new Vector3f(.38f*side,-.29f,-.75f).rotate(camera.rotation()).add(rel);
                other=new Vector3f(-.38f*side,-.29f,-.75f).rotate(camera.rotation()).add(rel);
                axis=new Vector3f(.14f*side,.72f,-.67f).normalize().rotate(camera.rotation());
            }
        }
        return new PlayerSockets(main,other,new Vector3f(main).fma(extent,axis),right,left,close);
    }
}