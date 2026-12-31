package com.guoman.dimension.client.rig;
import static com.guoman.dimension.client.rig.StageDance.Step.*;
import com.guoman.dimension.client.rig.StageDance.Step;
import com.guoman.dimension.volumes.qixia.QixiaScenery;
import net.minecraft.world.phys.Vec3;

/** One clock for feet, orientation, hand-offs, rain and contact flashes. One unit = 1/20 s.
 * A key's lift and roll describe the flight ending at that key, not an extra teleport. */
final class CourtScore {
    static final Vec3 ORIGIN=com.guoman.dimension.volumes.qixia.CourtPath.ORIGIN;
    static final int END=com.guoman.dimension.volumes.qixia.CourtPath.END;
    record Sample(Vec3 point,float yaw,StageDance.Action action){}
    static Sample at(int part,float t){
        var f=com.guoman.dimension.volumes.qixia.CourtPath.at(part,t);
        return f==null?null:new Sample(f.point(),f.yaw(),new StageDance.Action(Step.valueOf(f.first().name()),
                Step.valueOf(f.last().name()),f.blend(),f.roll(),t));
    }
}
