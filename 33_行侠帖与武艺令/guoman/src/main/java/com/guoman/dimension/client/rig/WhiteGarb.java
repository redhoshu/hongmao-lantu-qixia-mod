package com.guoman.dimension.client.rig;

import static com.guoman.dimension.client.rig.FirePose.*;
import static java.lang.Math.*;

/** Local inertial follow-through, evaluated in source time so that seeking never
 * replays spring state. All the cloth and hair pivots belong to the elder rig. */
final class WhiteGarb {
    private WhiteGarb(){}
    private static final String[] LINKS={"elder_tail_0","elder_tail_1","elder_tail_2","elder_tail_3",
                                        "elder_tail_4","elder_tail_5","elder_tail_6"};
    private static float wave(float f){return (float)sin(f);}
    private static void rot(RigModel m,RigPose p,String name,float x,float y,float z){
        Integer i=m.indexOf(name);
        if(i!=null){p.rot[i][0]=x;p.rot[i][1]=y;p.rot[i][2]=z;}
    }
    private static float kick(float f){
        return pulse(f,135,162,234,271)+pulse(f,384,398,438,470);
    }
    private static float whirl(float f){
        return pulse(f,84,98,116,134)+pulse(f,285,327,379,393)-pulse(f,410,426,469,496)
                +pulse(f,546,582,902,935)-pulse(f,931,951,988,1018)+pulse(f,1045,1054,1084,1121)
                -pulse(f,1242,1274,1315,1348)+pulse(f,1834,1850,1892,1910)
                -pulse(f,2012,2028,2041,2056)+pulse(f,2205,2219,2257,2284)-pulse(f,2279,2284,2291,2298);
    }
    static void move(RigModel m,RigPose p,Cue cue,float age){
        if(m.indexOf("elder_chin")==null)return;
        float f=cue==null?age*1.5f:cue.f();
        float spin=cue==null?0:whirl(f);
        float air=cue==null?0:Math.min(1,abs(spin)+kick(f)+pulse(f,2110,2134,2160,2176));
        float shout=WhiteSpeech.open(cue);
        float rise=cue==null?0:pulse(f,2096,2106,2133,2138);
        float buffet=air*wave(f*.517f);
        float breath=wave(f*.142f);
        int chin=m.indexOf("elder_chin");
        rot(m,p,"elder_chin",3.5f*breath-21*air-4*buffet-8*shout,8*spin,16*spin+2*breath);
        p.pos[chin][1]=-2.94f*shout;
        p.pos[chin][2]=.11f*shout;
        rot(m,p,"elder_crest",2*breath+13*air,2*spin,3*wave(f*.21f)+9*spin);
        rot(m,p,"elder_mane",-3*breath-15*air+4*buffet,33*spin+3*wave(f*.167f),-6*spin);
        rot(m,p,"elder_train",-2*breath-22*air,18*spin,9*spin+2*buffet);
        rot(m,p,"elder_whisker_l",1.3f*breath,-8*air,3*breath+6*air+9*rise+2*buffet);
        rot(m,p,"elder_whisker_r",1.7f*breath, 8*air,-2*breath-8*air-10*rise+2*buffet);
        // The split hem follows the upper leg rather than rigidly masking the lifted knee.
        skirt(m,p,"leg_l","elder_coat_l",1,air,spin);
        skirt(m,p,"leg_r","elder_coat_r",-1,air,spin);
        rot(m,p,"ribbon_l",-3-36*air+4*buffet,3*spin,9+23*spin+2*breath);
        rot(m,p,"ribbon_r",-3-29*air+6*buffet,4*spin,-9+21*spin-3*breath);
        for(int i=0;i<LINKS.length;i++){
            float lag=f-1.74f*i;
            float curl=cue==null?0:whirl(lag);
            float swing=wave(lag*(cue==null?.083f:.19f)-.25f*i);
            rot(m,p,LINKS[i],i==0?-27-32*air:(i<3?9:-7)+6*swing-6*air,
                i==0?19*curl:3*curl,(i==0?13:4)*swing+(i<3?14:-10)*curl);
        }
    }
    private static void skirt(RigModel m,RigPose p,String leg,String name,int sign,float air,float spin){
        Integer thigh=m.indexOf(leg);
        if(thigh!=null)rot(m,p,name,Math.clamp(p.rot[thigh][0]*.51f,-23,54),-4*spin,sign*(1+4*air));
    }
}
