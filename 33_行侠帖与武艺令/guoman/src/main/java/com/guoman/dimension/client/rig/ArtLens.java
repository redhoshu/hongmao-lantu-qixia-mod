package com.guoman.dimension.client.rig;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import static com.guoman.dimension.volumes.qixia.epic.ArtScore.ramp;
import static java.lang.Math.*;

/** A voluntary client-only inspection lens. Azimuth and elevation are in the stage's coordinates.
 * The scale is the vertical extent at the focal point, so character sizes remain consistent
 * across window sizes. Keep cuts as cuts rather than interpolating through the subject. */
final class ArtLens {
    // first, azimuth, elevation, aim X/Y/Z relative to current feet, vertical span, roll
    // negative span is a hard cut at that line, positive span continues the preceding shot.
    private static final float[][] shots={
        {0,-7,3,-.39f,1.81f,0,-4.21f,0},{31,4,4,-.51f,1.71f,0,4.02f,1},{59,0,2,-.49f,1.67f,0,3.91f,0},
        {60,12,4,0,1.14f,0,-2.71f,0},{64,13,-6,0,.97f,0,3.35f,0},
        // Stay directly overhead until the low reverse cut at 94.
        {65,215,77,0,1.02f,0,-4.81f,0},{73,160,79,0,1.12f,0,2.70f,2},
        {79,230,80,0,1.14f,0,1.87f,2},{84,196,78,0,1.16f,0,1.36f,2},{93,146,79,0,1.19f,0,.99f,0},
        {94,169,-53,0,1.62f,0,-1.28f,0},{103,175,-46,0,1.38f,0,1.52f,0},
        {111,177,-39,0,.92f,0,2.74f,0},{117,179,-48,0,.59f,0,3.88f,0},
        {125,180,-45,0,-.86f,0,4.69f,0},
        {127,-6,1,0,1.82f,.03f,-.93f,0},{134,0,1,0,1.48f,.1f,.87f,0},{145,0,0,0,1.39f,.1f,.91f,0},
        {163,0,0,0,1.39f,.14f,.9f,0},{186,0,17,0,1.74f,.22f,.85f,0},{192,0,19,0,1.83f,.19f,.93f,0},
        {201,0,4,0,1.36f,.16f,1.34f,0},
        {202,-3,-5,0,1.39f,.12f,-1.16f,0},{206,-2,-5,0,1.16f,0,2.15f,0},{217,0,-4,0,1.12f,0,2.78f,0},{241,0,-2,0,1.11f,0,4.61f,0},
        {242,-8,-2,0,1,0,-2.94f,5},{256,-3,-31,.12f,1.43f,.117f,1.03f,4},{267,1,-34,.175f,1.29f,.135f,.93f,0},
        {270,6,-35,.044f,1.32f,.125f,-.69f,0},{273,6,-35,.042f,1.31f,.125f,.66f,0},
        {274,6,-35,-.12f,1.319f,.162f,-.246f,6},
        {277,4,-43,0,1.18f,0,-4.69f,0},{287,-6,-47,0,1.14f,.16f,2.57f,0},{298,-3,-33,-.16f,1.09f,.065f,1.99f,0},
        {299,177,7,0,1.63f,-.46f,-2.16f,0},{317,181,4,0,1.62f,-.29f,2.18f,0},{334,178,2,0,1.66f,0,2.67f,0},
        {335,54,5,0,.31f,0,-1.15f,0},{347,39,4,0,.66f,0,1.82f,0},
        {348,37,2,-.74f,1.68f,0,-3.33f,3},{369,16,0,-.29f,1,0,3.44f,0},{393,0,-4,0,1,0,2.96f,0},
        {405,-13,-17,0,1,0,2.81f,-3},{417,0,2,0,1.04f,0,2.77f,0},{430,1,0,-.28f,1.02f,0,2.51f,2},{440,0,0,-.35f,1.1f,.11f,2.63f,0},
        {441,12,1,0,1,0,-1.92f,0},{459,0,3,0,.98f,0,2.47f,0},
        {460,24,5,0,1.12f,0,-2.34f,-4},{488,14,1,0,1,0,3.13f,0},
        {489,34,4,0,.23f,0,-.96f,-3},{505,52,1,0,.26f,0,.86f,3},
        {506,26,-5,0,.85f,0,-4.24f,2},{540,8,-7,0,1,0,3.35f,0},
        {541,0,-3,0,2.03f,0,-2.36f,0},{571,0,0,0,1.58f,0,2.31f,0},{590,0,0,0,1.56f,0,2.42f,0},
        {591,4,-4,0,1.57f,0,-2.57f,1},{596,2,-4,0,2.44f,0,2.78f,0},
        {602,1,-3,0,4.59f,0,2.99f,0},{603,2,-4,0,-1.61f,0,-4.61f,-2},
        {605,1,-4,0,-.98f,0,4.43f,0},{610,0,-4,0,.31f,0,4.36f,0},{617,0,-4,0,1.13f,0,3.97f,0},{641,0,-4,0,1.35f,0,4.17f,0},
        {642,-26,12,0,1.08f,.11f,-1.42f,2},{656,-9,5,0,1.08f,.11f,1.35f,0},
        {667,-2,2,0,1.15f,.09f,1.24f,0},{677,2,3,0,1.08f,.13f,1.18f,0},{690,3,2,0,1.11f,.13f,1.45f,-5},
        {691,5,0,0,1.23f,0,-2.63f,0},{710,0,-4,0,1.21f,0,2.67f,1},
        {711,-9,7,.48f,1.52f,-.42f,-5.14f,0},{745,1,3,.56f,1.76f,-.45f,4.88f,-3},
        {765,-13,1,0,1.15f,0,-1.53f,0},{779,-14,0,-.64f,1.01f,.19f,2.79f,0},{785,-14,0,-.83f,.91f,.19f,2.86f,0},
        {786,-9,3,0,1.24f,0,-2.67f,-5},{794,0,0,0,1.2f,0,3.61f,0},
        {797,0,0,0,1.16f,0,4.34f,0},{805,0,-2,0,1.24f,0,6.07f,0},
        {806,17,-4,0,1.08f,0,-3.3f,0},{818,5,3,0,1.1f,0,3.33f,-1},{826,5,8,0,1,0,3.21f,-2},{831,3,8,0,1,0,3.16f,-2},{845,3,14,0,1,0,3.4f,0},{856,0,1,0,1,0,3.23f,2},
        {857,-4,5,0,1,0,-3.83f,-3},{875,0,3,0,1,0,4.14f,1},{912,4,0,0,1.08f,0,3.69f,0},
        {913,-2,2,0,1,0,-3.74f,0},{944,0,0,0,1,0,2.53f,1},
        {945,3,-3,0,2.24f,.23f,-1.86f,0},{982,-6,3,0,2.15f,.13f,2.02f,0},
        {983,1,0,0,1.42f,.14f,-.68f,0},{998,1,0,0,1.37f,.14f,.71f,0},{1011,0,1,0,1.35f,.11f,.76f,0},
        {1012,12,-6,0,1.11f,0,-3.04f,0},{1039,0,-12,0,1.24f,0,3.79f,0},
        {1040,37,7,0,1,0,-3.41f,6},{1052,15,2,0,1.04f,0,4.11f,-3},
        {1053,159,3,0,1,0,-4.22f,0},{1071,174,11,0,1,0,4.34f,0},{1124,183,4,0,.91f,0,4.82f,0},
        {1125,-12,2,0,1.23f,.12f,-1.36f,0},{1130,-11,1,0,1.14f,.12f,1.69f,0},
        {1131,6,3,-.1f,1.17f,0,-2.93f,0},{1154,7,-4,0,1.22f,0,3.08f,0},
        {1155,12,-7,0,1,0,-3.54f,0},{1171,5,-6,0,.95f,0,3.64f,-6},{1177,5,-6,0,.95f,0,3.83f,-5},
        {1178,6,-19,0,1.12f,0,-2.78f,0},{1193,1,-12,0,.68f,0,2.94f,0},{1198,0,-6,0,.83f,0,2.96f,0},
        {1199,1,12,0,.99f,0,-3.87f,-5},{1229,5,1,0,.96f,0,3.79f,0},
        {1230,0,0,0,1,0,-2.73f,0},{1244,0,-1,0,1,0,2.41f,0},
        {1245,0,-3,0,1.42f,0,-3.92f,0},{1276,0,1,0,1.22f,0,5.08f,0},{1316,4,4,0,1.09f,0,4.87f,0},
        {1317,-3,0,0,2.82f,.4f,-1.32f,0},{1352,1,-3,0,2.84f,.44f,1.52f,0},{1376,3,-5,0,2.84f,.45f,1.44f,0},
        {1377,11,4,0,1.14f,0,-4.6f,0},{1384,11,4,0,1.14f,0,4.6f,0},
        {1385,5,2,-3.82f,.93f,.2f,-3.22f,0},{1394,5,2,-3.67f,.94f,.23f,3.22f,0},
        {1398,4,4,0,1,0,-3.31f,7},{1415,-6,-5,0,1,0,4.12f,0},
        {1416,0,1,0,1,0,-3.66f,-3},{1440,7,5,-1.32f,.23f,0,5.69f,3},{1477,12,4,-1.7f,.23f,0,5.51f,0}
    };
    private final CameraType previous;
    private final Entity original,camera;
    float field,bank,pan,height;
    ArtLens(Minecraft mc){
        original=mc.getCameraEntity();previous=mc.options.getCameraType();
        camera=EntityType.MARKER.create(mc.level);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(camera);
    }
    boolean inUse(Minecraft mc){return mc.getCameraEntity()==camera;}
    void close(Minecraft mc){
        if(inUse(mc)&&mc.player!=null)
            mc.setCameraEntity(original!=null&&original.level()==mc.level&&!original.isRemoved()?original:mc.player);
        mc.options.setCameraType(previous);
    }
    private static float value(float[] a,float[] b,int i,float p){return a[i]+(b[i]-a[i])*p;}
    void update(float f,Vec3 origin,Vec3 right,Vec3 front){
        // Determine cuts by decoded frame. Exposure easing can fall just before a hard cut.
        float exposure=com.guoman.dimension.volumes.qixia.epic.ArtScore.cel(f);
        int i=0;
        while(i+1<shots.length && f>=shots[i+1][0])i++;
        float[] a=shots[i],b=shots[min(i+1,shots.length-1)];
        float t=a==b||b[6]<0?0:ramp(exposure,a[0],b[0]);
        double az=toRadians(value(a,b,1,t)),el=toRadians(value(a,b,2,t));
        double span=abs(a[6])+(abs(b[6])-abs(a[6]))*t;
        double distance=min(4.46,2.46+.62*span);
        var target=origin.add(right.scale(value(a,b,3,t))).add(front.scale(value(a,b,5,t))).add(0,value(a,b,4,t),0);
        var direction=right.scale(sin(az)*cos(el)).add(front.scale(cos(az)*cos(el))).add(0,sin(el),0);
        var eye=target.add(direction.scale(distance));
        double yaw=atan2(direction.x,-direction.z);
        pan=(float)sin(az);height=(float)sin(el);
        field=(float)toDegrees(2*atan(.5*span/distance));bank=value(a,b,7,t);
        camera.setPos(eye.x,eye.y-camera.getEyeHeight(),eye.z);
        camera.xOld=camera.xo=camera.getX();camera.yOld=camera.yo=camera.getY();camera.zOld=camera.zo=camera.getZ();
        camera.yRotO=(float)toDegrees(yaw);camera.xRotO=(float)toDegrees(el);
        camera.setYRot(camera.yRotO);camera.setXRot(camera.xRotO);
    }
}
