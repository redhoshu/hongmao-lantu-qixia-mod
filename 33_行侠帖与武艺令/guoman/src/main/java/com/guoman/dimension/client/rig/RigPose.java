package com.guoman.dimension.client.rig;

/**
 * 一帧的骨骼姿态：每根骨头的局部旋转（度）、位移（单位）、缩放。
 *
 * <p>未被动画覆盖的骨头保持 rest 姿态，所以"只动手臂"的动画不会把别的部位拉回原点。
 * 两块姿态可以按权重混合，用来做换动作时的过渡（0.15 秒，够遮住硬切）。
 */
public final class RigPose {

    final float[][] rot;
    final float[][] pos;
    final float[][] scl;

    RigPose(int bones) {
        this.rot = new float[bones][3];
        this.pos = new float[bones][3];
        this.scl = new float[bones][3];
        for (float[] s : this.scl) {
            s[0] = s[1] = s[2] = 1.0F;
        }
    }

    void reset(RigModel model) {
        RigModel.Bone[] bones = model.bones();
        for (int i = 0; i < bones.length; i++) {
            System.arraycopy(bones[i].rot, 0, rot[i], 0, 3);
            pos[i][0] = pos[i][1] = pos[i][2] = 0.0F;
            scl[i][0] = scl[i][1] = scl[i][2] = 1.0F;
        }
    }

    /** 把一段动画在 t 秒处的姿态叠上来（覆盖 rest）。 */
    void apply(RigModel model, RigModel.Clip clip, float t) {
        if (clip == null) {
            return;
        }
        RigModel.Bone[] bones = model.bones();
        for (int i = 0; i < bones.length; i++) {
            RigModel.Channel r = clip.rotation(i);
            if (r != null) {
                r.sample(t, rot[i]);
            }
            RigModel.Channel p = clip.position(i);
            if (p != null) {
                p.sample(t, pos[i]);
            }
            RigModel.Channel s = clip.scale(i);
            if (s != null) {
                s.sample(t, scl[i]);
            }
        }
    }

    /** this = a → b 的线性混合，w=0 全取 a。 */
    void blend(RigPose a, RigPose b, float w) {
        for (int i = 0; i < rot.length; i++) {
            for (int k = 0; k < 3; k++) {
                rot[i][k] = a.rot[i][k] + (b.rot[i][k] - a.rot[i][k]) * w;
                pos[i][k] = a.pos[i][k] + (b.pos[i][k] - a.pos[i][k]) * w;
                scl[i][k] = a.scl[i][k] + (b.scl[i][k] - a.scl[i][k]) * w;
            }
        }
    }

    void copyFrom(RigPose other) {
        for (int i = 0; i < rot.length; i++) {
            System.arraycopy(other.rot[i], 0, rot[i], 0, 3);
            System.arraycopy(other.pos[i], 0, pos[i], 0, 3);
            System.arraycopy(other.scl[i], 0, scl[i], 0, 3);
        }
    }
}
