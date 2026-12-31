package com.guoman.dimension.client.fx;

import org.joml.Matrix4f;
import static com.guoman.dimension.client.rig.FirePose.ramp;
import static com.guoman.dimension.client.rig.FirePose.pulse;
import static com.guoman.dimension.volumes.qixia.epic.FireCloud.*;
import static java.lang.Math.*;

/** Merge the supplied Bai Mao V2 movement and shock shell with the V1 counter-rotating
 * filaments, pillar and broken ground wheel. The world storm and cinematic use the same cues. */
final class PrismStyle {
    private PrismStyle(){}
    private static final class Sword {static final PrismTrack TRACK=new PrismTrack("sword",21);}
    private static final class Storm {
        static final PrismTrack BAI=new PrismTrack("bai",38), FIRE=new PrismTrack("fire",33);
    }
    private static long only(int... ids){long mask=0;for(int id:ids)mask|=1L<<id;return mask;}
    private static long band(int lo,int hi){return ((2L<<hi)-1)^((1L<<lo)-1);}
    private static final long EDGE=only(0,1,5,9,10,11,12,16);
    private static final long MOON=band(0,20)^EDGE;
    private static final long THIN=only(2,3,4,7,14,17,18,20);
    private static final long RISING=only(5,6,7,10,11,12,13,14);
    private static final long AIR=only(8,9);
    private static final long CLOUD=only(16,17,18,20,21);
    private static final long TWIN=only(0,1,2,3,8,9);
    private static final long FOAM=only(4,5,6,7,10,11);
    private static final long WHITE=only(22,23,24,25,26);
    private static final long GOLD=band(12,17);
    private static final long CROWN=band(18,22);
    private static final long SHELL=only(28,29,31,32);
    private static final long DUST=only(30,33,34,35,36,37);
    private static final long FLASH=only(23,26,29,30);
    private static final long FLAMES=only(24,25,27,28,31,32);
    private static final float[] SOURCE={545,623,923,1321,1428,1467,1501,1517,1536,1564,1860,2182,2279,2286,2326,2382,2458,2510,2584};
    private static final float[] BAI={0,.63f,1.31f,1.87f,2.13f,3.36f,4.74f,5.53f,5.99f,6.06f,6.26f,6.54f,6.77f,6.86f,7.44f,8.46f,10.2f,12.37f,14.8f};
    private static final float[] FIRE={-2,-1.8f,-1.2f,-.36f,.24f,1.12f,2.05f,2.48f,2.93f,3.16f,3.96f,4.78f,5.06f,5.16f,5.58f,6.22f,6.93f,7.39f,7.61f};
    private static float at(float f,float[] values){
        for(int k=1;k<SOURCE.length;k++)if(f<=SOURCE[k]){
            float u=(f-SOURCE[k-1])/(SOURCE[k]-SOURCE[k-1]);
            return values[k-1]+(values[k]-values[k-1])*u;
        }
        return values[values.length-1];
    }
    static void edge(Matrix4f m,float tip,float phase,float power,boolean first){
        float scale=tip/2f;
        if(scale<=0 || power<=.02f)return;
        int q=BladeLight.quality();
        var local=new Matrix4f(m).scale(scale);
        Sword.TRACK.paint(local,phase*1.47f,EDGE,power*(first?.66f:.91f),first?.68f:.89f,q,0,true);
    }
    /** Sector points down local -Z in the document. Turn it to the mob's forward axis
     * and rotate the plane about the wrist line, not around the world origin. */
    static void slash(Matrix4f axis,float t,float hit,float active,float reach,float height,
                      float lean,float gain,int quality){
        float s=t<hit?.47f*t/hit:t<hit+active?.47f+.37f*(t-hit)/active:.84f+.112f*(t-hit-active);
        if(s<.43f || s>1.5f)return;
        float size=reach*.216f;
        var plane=new Matrix4f(axis).translate(0,height*.60f,0).rotateZ(lean)
                .rotateY(3.141593f).scale(size).translate(0,-2.12f,.08f);
        Sword.TRACK.paint(plane,s,quality==0?THIN:MOON,gain,.76f,quality,0,false);
    }
    static void storm(Matrix4f m,Matrix4f impact,float f,int q,boolean close,boolean solo,boolean inside,float action){
        if(f<546 || f>=2584)return;
        float b=at(f,BAI),v=at(f,FIRE);
        float veil=action<0?1:.37f*(1-com.guoman.dimension.client.rig.FirePose.clearWind(action));
        float r=radius(f),hot=opacity(f)*(action<0?1:.52f*ramp(f,1463,1502));
        // Shorter near-field copy keeps the sword spiral legible from a player's eye level.
        if(close && f<1570){
            float rise=(1-ramp(f,1437,1569))*(solo?.66f:1)*veil;
            var spin=new Matrix4f(m).rotateY(.033f*f).scale(.32f,.53f,.32f);
            Storm.BAI.paint(spin,b,RISING,rise*.31f,.41f,q,0,false);
            var ghost=new Matrix4f(m).rotateY(-.053f*f).scale(.94f);
            Storm.BAI.paint(ghost,b,AIR,.118f*rise,.56f,q,0,false);
            var sword=new Matrix4f(m).translate(0,1.45f+1.12f*ramp(f,930,1399),0)
                    .rotateY(f*.092f).rotateZ(1.48f).scale(.86f);
            Storm.BAI.paint(sword,b,band(0,4),.34f*rise,.37f,q,0,false);
        }
        if(r>.1f && hot>.01f){
            var wheel=new Matrix4f(m).rotateY(-.0026f*f).scale(r/14.02f,HEIGHT/18.29f,r/14.02f);
            Storm.BAI.paint(wheel,b,only(15,19),.26f*hot*ramp(f,1470,1500),.3f,q,14,false);
            Storm.BAI.paint(wheel,b,CLOUD,.072f*hot,.41f,q,14,false);
            // The V1 spiral originally rises from shoulder height. Lift its centre to meet
            // the V2 canopy rather than drawing two disconnected sky discs.
            float sourceY=2.22f+6.49f*ramp(v,.88f,2.7f)+.77f*ramp(v,5.3f,6.65f)
                    +.22f*(1-ramp(v,.88f,2.7f))*ramp(v,0,.9f);
            var spiral=new Matrix4f(m).translate(0,HEIGHT-1,0).rotateY(.0041f*f)
                    .scale(r/10.05f,min(4.34f,r*.06f),r/10.05f).translate(0,-sourceY,0);
            Storm.FIRE.paint(spiral,v,TWIN,.30f*hot,.36f,q,10,false);
            Storm.FIRE.paint(spiral,v,FOAM,.070f*hot,.37f,q,10,false);
        }
        if(!inside && f>=(action<0?1510:1520) && f<2448){
            float energy=(1-ramp(f,2258,2364))*(1f-.86f*pulse(f,1837,1905,2237,2263));
            if(solo)energy*=.42f;else if(action>=0)energy*=.54f;
            var white=new Matrix4f(m).rotateY(f*.032f).scale(.29f,HEIGHT/18.36f,.29f);
            var molten=new Matrix4f(m).rotateY(-f*.028f).scale(1.09f,HEIGHT/(9.1f+.77f*ramp(v,5.3f,6.65f)),1.09f);
            Storm.BAI.paint(white,b,WHITE,energy*.055f,.30f,q,0,false);
            Storm.FIRE.paint(molten,v,GOLD,energy*.085f,.34f,q,0,false);
            if(close)Storm.FIRE.paint(m,v,CROWN,energy*.32f,.38f,q,0,false);
        }
        if(f<2276 || f>2583 || !close && solo)return;
        float wave=wave(f);
        float show=pulse(f,2276,2287,2497,2583)*(solo?.36f:1);
        Storm.BAI.paint(impact,b,1L<<27,.100f*show,.33f,q,0,false);
        if(wave>.1f){
            float inner=min(1.39f,.43f+wave*.06f);
            var core=new Matrix4f(impact).scale(inner,1.19f,inner);
            Storm.FIRE.paint(core,v,FLASH,.32f*show,.55f,q,0,false);
            Storm.FIRE.paint(core,v,FLAMES,.085f*show,.57f,q,0,false);
            // The dome travels with the one server-authored shockfront. Hot blades and
            // smoke have different velocities; they cannot introduce another damage event.
            float spread=wave/14.02f;
            var dome=new Matrix4f(impact).scale(spread,min(.78f,spread*.54f),spread);
            Storm.BAI.paint(dome,b,SHELL,.21f*show,.41f,q,0,false);
            Storm.BAI.paint(dome,b,DUST,.070f*show,.39f,q,0,false);
        }
    }
}
