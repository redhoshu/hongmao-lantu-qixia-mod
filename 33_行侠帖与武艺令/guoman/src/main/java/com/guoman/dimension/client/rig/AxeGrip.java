package com.guoman.dimension.client.rig;

import org.joml.Matrix3f;
import org.joml.Vector3f;
import org.joml.Quaternionf;

/** The ox axe has its haft on local +Y and only ONE cutting edge on local +X.
 * Keep the animated haft direction. Roll the head around the knuckles, so its cutting
 * edge faces the outside half-space of the wrist relative to the wearer's chest. */
public final class AxeGrip {
    private AxeGrip(){}
    static Quaternionf pose(Vector3f haft,Vector3f outward,int side){
        return pose(haft,outward,side,false);
    }
    static Quaternionf pose(Vector3f haft,Vector3f outward,int side,boolean view){
        Vector3f y=new Vector3f(haft).normalize();
        Vector3f away=new Vector3f(outward).fma(-y.dot(outward),y);
        // A falling blade leads down. At guard the cheek presents slightly toward the camera.
        Vector3f x=view?new Vector3f(-.83f*side,-.31f,-1.23f):new Vector3f(.22f*side,-.55f,-1);
        x.fma(-x.dot(y),y);
        if(away.lengthSquared()>.00001f){
            away.normalize();
            // Remove any inward component, including after hand swaps or a mirrored elbow.
            float inward=x.dot(away);
            x.fma(.32f-java.lang.Math.min(0,inward),away);
        }
        if(x.lengthSquared()<.000001f)x.set(side,0,0).fma(-side*y.x,y);
        if(x.lengthSquared()<.000001f)x.set(0,0,-1).fma(y.z,y);
        x.normalize();
        return new Quaternionf().setFromNormalized(new Matrix3f(x,y,new Vector3f(x).cross(y).normalize())).normalize();
    }
}
