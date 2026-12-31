package com.guoman.dimension.volumes.qixia.epic;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.api.collider.OBBCollider;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.List;

/**
 * Epic Fight hand sweeps expressed in a floating origin at the attacker.
 * World coordinates can exceed 2^23 in GameTest and distant chunks. Preserve
 * the hand's centimetre-scale offsets before converting positions to floats.
 */
final class HandSweep extends MultiOBBCollider {
    private final int samples;
    private final double width, height, depth, offset;
    HandSweep(int samples, double width, double height, double depth, double offset) {
        super(samples,width,height,depth,0,0,offset);
        this.samples=samples;
        this.width=width;
        this.height=height;
        this.depth=depth;
        this.offset=offset;
    }

    private static final class Segment extends OBBCollider {
        Segment(HandSweep s) { super(s.width,s.height,s.depth,0,0,s.offset); }
        AABB bounds(){return getHitboxAABB();}
    }

    @Override public List<Entity> updateAndSelectCollideEntity(LivingEntityPatch<?> patch,
            AttackAnimation clip,float prev,float now,Joint joint,float speed) {
        var actor=patch.getOriginal();
        Vec3 anchor=actor.position();
        var old=new Vec3(patch.getXOld(),patch.getYOld(),patch.getZOld()).subtract(anchor);
        int extra=clip.getProperty(AttackAnimationProperty.EXTRA_COLLIDERS).orElse(0);
        var path=new Segment[Mth.clamp(Math.round((samples+extra)*speed),samples,24)];
        AABB range=null;
        for(int index=0;index<path.length;index++){
            float t=(float)index/(path.length-1);
            var pose=clip.getPoseByTime(patch,Mth.lerp(t,prev,now),1);
            var bone=patch.getArmature().getBoundTransformFor(pose,joint);
            applyReach(patch,joint,bone);
            var delta=old.scale(1.0-t);
            var local=OpenMatrix4f.createTranslation((float)-delta.x,(float)delta.y,(float)-delta.z);
            var segment=path[index]=new Segment(this);
            segment.transform(local.mulBack(patch.getModelMatrix(t)).mulBack(bone));
            range=index==0?segment.bounds():range.minmax(segment.bounds());
        }
        Vec3 inverse=anchor.reverse();
        return actor.level().getEntities(actor,range.move(anchor),candidate->{
            if(candidate.isSpectator() || candidate instanceof PartEntity<?> part && part.getParent().is(actor))return false;
            var box=new OBBCollider(candidate.getBoundingBox().move(inverse));
            for(var segment:path)if(segment.isCollide(box))return true;
            return false;
        });
    }
}