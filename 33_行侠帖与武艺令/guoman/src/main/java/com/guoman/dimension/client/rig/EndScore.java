package com.guoman.dimension.client.rig;

import org.joml.Vector3f;
import static com.guoman.dimension.client.rig.UnionScore.*;
import static java.lang.Math.*;

/** Local stage in blocks. +Z comes out of the rift. Both camera and rig sample this trajectory. */
public final class EndScore {
    private EndScore(){}
    public static final int N=108;
    public static final float Z=.26f;
    static float h(float t,float... keys) {
        if(t<=keys[0])return keys[1];
        for(int i=2;i<keys.length;i+=2)if(t<=keys[i]){
            float a=linear(t,keys[i-2],keys[i]);
            return keys[i-1]+(keys[i+1]-keys[i-1])*a*(.26f+.74f*a*(3-2*a));
        }
        return keys[keys.length-1];
    }
    public static float split(float t,boolean gate){
        return gate?ease(t,0,10)*(1-ease(t,387,400)):ease(t,0,13)*(1-ease(t,32,50));
    }
    /** Ring coordinates are also used by the additive edge and filament pass. */
    public static Vector3f plane(float x,float y,float z,boolean gate){
        if(gate)return new Vector3f(x,1.48f+y,z);
        // Plane high in the End, tilted slightly toward the witness.
        return new Vector3f(x,17+y*.38942f-z*.92106f,Z+y*.92106f+z*.38942f);
    }
    public static float radius(boolean gate){return gate?1.49f:4.85f;}
    public static Vector3f edge(int k,float t,boolean gate){
        float u=k%N*6.2831853f/N;
        float spark=(float)(.019*sin(41*u+1.1)+.012*sin(27*u-t*.073)+.018*sin(13*u+t*.058));
        float radius=radius(gate)*(1+spark)*split(t,gate);
        return plane((float)cos(u)*radius,(float)sin(u)*radius,0,gate);
    }
    public static Vector3f white(float t){
        if(t<=69){
            float q=linear(t,13,69);
            float k=1-(1-q)*(1-q);
            return new Vector3f(.13f*k+.44f*(float)sin(2*PI*q),
                 17.12f-.12f*k-16.68f*(q*.49f+q*q*.51f),Z+.72f*(float)sin(PI*q)-.56f*q);
        }
        float hop=ease(t,69,79);
        return new Vector3f(.13f*(1-hop),.32f+.155f*(float)sin(PI*hop),-.3f*(1-ease(t,69,84)));
    }
}
