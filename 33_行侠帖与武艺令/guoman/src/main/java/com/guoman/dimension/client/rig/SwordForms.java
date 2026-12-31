package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.fx.FormMotion;
import com.guoman.dimension.volumes.qixia.fx.InkPath;
import net.minecraft.world.entity.Mob;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static com.guoman.dimension.client.rig.DrawMotion.*;

/**
 * One continuous timeline for the guard, release and recovery.
 * Wrist targets use chest coordinates, in hundredths of standing height.
 * All curves use signed angles to keep a sweep from taking the short way back.
 */
final class SwordForms {
    private record Mark(float at, float twist,float lean,float bank,
                        float forward,float width,float knee,float trailing,
                        float x,float y,float z, float u,float v,float w,
                        float yaw,float pitch) {}
    private static Mark rest(float t){
        return new Mark(t,0,0,0, 0,0,0,0, 17,-8,-14, -17,-9,-5, -13,49);
    }
    private static final Mark START=rest(0),END=rest(1);
    //                 time  waist pitch roll | step spread lead rear | wrist | free hand | edge
    private static final Mark[] FIRE={START,
        new Mark(.19f,-32,-14,-8, -3,16,49,9, 32,13,-1, -34,13,-1, -85,68),
        new Mark(.35f,-47,12,-13, 1,9,65,-14, 14,32,-12, -20,21,-8, -42,-12),
        new Mark(.47f,-11,4,8, 5,15,83,-23, 22,27,-10, -28,5,-9, -67,35),
        new Mark(.60f,42,-21,15, 9,15,60,4, 6,9,-32, -29,13,3, 35,94),
        new Mark(.75f,25,-26,8, 7,18,51,-14, -4,-6,-23, -21,14,4, 73,99),
        new Mark(.87f,11,-9,3, 3,8,26,1, 11,-6,-22, -16,2,-9, 19,82), END};
    private static final Mark[] ICE={START,
        new Mark(.17f,19,-8,7, -2,12,29,6, 5,10,-20, -6,14,-21, 18,48),
        new Mark(.34f,-30,9,-12, 1,12,54,-10, 31,16,-4, -31,16,-4, -97,78),
        new Mark(.49f,-17,6,-6, 4,18,69,-21, 34,18,-4, -31,25,1, -64,66),
        new Mark(.64f,29,-9,9, 8,21,52,-11, 9,12,-31, -33,15,4, 9,86),
        new Mark(.74f,32,-15,13, 9,19,46,-10, 14,6,-27, -34,20,-1, 13,94),
        new Mark(.83f,15,-11,5, 5,17,34,-6, 18,0,-21, -28,4,-6, -21,101), END};
    private static final Mark[] PURPLE={START,
        new Mark(.17f,-33,-15,-12, -3,11,38,3, 31,4,0, -33,12,-4, -82,72),
        new Mark(.33f,-12,10,-4, 0,6,65,-18, 8,31,-14, -9,28,-13, -6,0),
        new Mark(.48f,1,18,2, 4,9,87,-21, 6,35,-12, -6,31,-12, 0,-20),
        new Mark(.59f,14,-18,6, 10,17,54,-14, 6,11,-34, -6,9,-31, 3,75),
        new Mark(.70f,27,-34,12, 8,20,56,-12, 6,-8,-20, -15,6,4, 25,101),
        new Mark(.86f,9,-13,3, 4,13,27,-6, 12,-4,-20, -17,0,-8, -8,87), END};
    private static final Mark[] THUNDER={START,
        new Mark(.17f,-31,-18,-13, -3,18,53,4, 21,-3,-15, -19,8,-21, -61,67),
        new Mark(.35f,-46,9,-16, -5,20,50,9, 14,24,-15, -6,22,-20, -12,1),
        new Mark(.47f,-26,13,-8, 2,13,44,-12, 11,28,-15, -7,24,-19, -7,-16),
        new Mark(.57f,21,-22,9, 11,24,62,-12, 8,8,-32, -6,9,-30, 12,75),
        new Mark(.68f,32,-36,16, 9,24,66,-9, 11,-10,-22, -9,-4,-22, 23,99),
        new Mark(.84f,16,-18,9, 6,19,43,-4, 18,-5,-20, -22,2,-4, -19,97), END};
    private static final Mark[] FLASH={START,
        new Mark(.17f,29,-12,7, -2,12,37,6, 19,7,-17, -18,11,-18, -48,40),
        new Mark(.34f,-51,4,-9, -4,11,54,-6, 5,21,-21, -5,20,-22, 4,14),
        new Mark(.48f,-22,12,-11, 2,12,75,-25, 7,24,-24, -7,24,-24, -5,1),
        new Mark(.59f,31,-17,11, 9,19,42,-13, 8,13,-34, -8,12,-33, 6,81),
        new Mark(.72f,37,-23,12, 8,21,48,-8, 14,9,-26, -22,7,-9, 27,98),
        new Mark(.88f,16,-6,4, 3,11,27,2, 18,1,-18, -19,1,-11, -23,84), END};
    private static final Mark[] RAIN={START,
        new Mark(.18f,14,-11,4, -3,18,43,6, 10,8,-19, -10,9,-19, -15,34),
        new Mark(.36f,-17,12,-5, 0,21,54,-7, 37,17,-2, -37,17,-2, -78,41),
        new Mark(.48f,-9,9,-4, 3,22,67,-16, 35,23,-4, -36,21,-3, -67,25),
        new Mark(.62f,11,-12,5, 7,17,41,-16, 5,24,-23, -7,20,-23, 4,36),
        new Mark(.74f,29,-19,8, 9,20,52,-9, 5,10,-35, -23,15,-9, 8,84),
        new Mark(.88f,15,-8,5, 3,12,26,2, 20,-2,-22, -21,5,-10, 9,92), END};
    private static final Mark[] WIND={START,
        new Mark(.17f,32,-8,11, -3,17,39,2, 8,11,-20, -7,4,-17, 36,59),
        new Mark(.35f,-54,-15,-30, 0,19,54,-9, 33,12,-4, -28,15,3, -80,83),
        new Mark(.47f,-19,-22,-45, 4,21,70,-20, 35,16,-4, -30,12,-8, -88,91),
        new Mark(.60f,32,-20,25, 7,16,54,-30, 24,11,-22, -31,15,5, -22,88),
        new Mark(.72f,57,-19,26, 8,23,51,-13, 0,6,-25, -26,12,6, 63,90),
        new Mark(.86f,13,-12,9, 4,16,32,-8, 12,-2,-19, -25,8,-10, 18,79), END};
    private static final Mark[] SHADOW={START,
        new Mark(.2f,37,-17,13, -3,14,43,4, 9,5,-23, -13,16,-16, 49,53),
        new Mark(.35f,-56,-28,-18, -5,19,57,-9, 32,5,3, -5,9,-23, -93,112),
        new Mark(.43f,-42,-23,-8, 1,18,65,-6, 21,11,-17, -8,9,-20, -41,86),
        new Mark(.52f,21,-12,8, 11,14,48,-18, 8,16,-31, -25,6,3, 10,79),
        new Mark(.67f,55,1,15, 7,17,39,-7, -3,21,-18, -25,2,-6, 66,42),
        new Mark(.84f,23,-9,8, 4,13,34,-2, 15,8,-20, -19,9,-8, 26,71), END};
    private static final Mark[] CHORUS={START,
        new Mark(.2f,-16,-9,-7, -2,15,41,4, 8,13,-19, -8,13,-21, -11,26),
        new Mark(.36f,-19,13,-9, 0,15,56,-12, 9,32,-13, -20,23,-14, -12,-8),
        new Mark(.49f,3,7,1, 4,13,67,-14, 7,34,-13, -8,31,-14, 3,2),
        new Mark(.62f,20,-16,6, 8,17,48,-15, 8,13,-33, -22,9,-17, 8,80),
        new Mark(.77f,14,-19,9, 7,21,46,-10, 12,7,-26, -27,11,-8, 11,95), END};

    final float phase,weight,side;
    final InkPath form;
    final Mark a,b;
    final float lerp;
    private SwordForms(InkPath form,float phase,boolean left){
        this.form=form;this.phase=phase;side=left?-1:1;
        Mark[] keys=switch(form){
            case FIRE -> FIRE;case ICE -> ICE;case PURPLE -> PURPLE;case THUNDER -> THUNDER;
            case FLASH -> FLASH;case RAIN -> RAIN;case WIND -> WIND;case SHADOW -> SHADOW;case CHORUS -> CHORUS;
        };
        int i=1;
        while(i<keys.length-1 && phase>keys[i].at)i++;
        a=keys[i-1];b=keys[i];
        float t=Math.clamp((phase-a.at)/(b.at-a.at),0f,1f);
        lerp=t*(.38f+.62f*t*(3f-2f*t));
        weight=ease(phase,0,.14f)*(1-ease(phase,.82f,1));
    }
    static SwordForms sample(Mob e,float partial,boolean left){
        if(e.isDeadOrDying())return null;
        var preview=CastPreview.formOf(e);
        if(preview!=null)return new SwordForms(preview.form(),preview.phase(),left);
        if(CastPreview.posed(e))return null;
        var live=FormMotion.sample(e,partial);
        if(live==null || live.form()==null || !Float.isFinite(live.phase()))return null;
        return new SwordForms(live.form(),Math.clamp(live.phase(),0f,1f),left);
    }
    private float mix(float x,float y){return x+(y-x)*lerp;}
    float spin(){
        return switch(form){
            case FIRE -> side*360*ease(phase,.26f,.63f);
            case WIND -> side*720*ease(phase,.19f,.79f);
            default -> 0;
        };
    }
    float jump(){
        float high=switch(form){
            case FIRE -> .235f;case ICE -> .138f;case PURPLE -> .193f;case THUNDER -> .041f;
            case FLASH -> .162f;case RAIN -> .156f;case WIND -> .153f;case SHADOW -> .071f;case CHORUS -> .214f;
        };
        float takeoff=switch(form){case THUNDER -> .35f;case ICE,RAIN -> .18f;default -> .25f;};
        float land=switch(form){case THUNDER -> .56f;case FIRE,WIND -> .73f;case ICE,RAIN -> .78f;default -> .665f;};
        float t=Math.clamp((phase-takeoff)/(land-takeoff),0f,1f);
        return high*4*t*(1f-t);
    }
    float twist(){return mix(a.twist,b.twist)*side;}
    float lean(){return mix(a.lean,b.lean);}
    float bank(){return mix(a.bank,b.bank)*side;}
    float step(){return mix(a.forward,b.forward)*.01f;}
    float splay(){return mix(a.width,b.width);}
    float thigh(boolean front){return front?mix(a.knee,b.knee):mix(a.trailing,b.trailing);}
    Vector3f palm(boolean primary,float height){
        return primary?new Vector3f(side*mix(a.x,b.x),mix(a.y,b.y),mix(a.z,b.z)).mul(.01f*height)
            :new Vector3f(side*mix(a.u,b.u),mix(a.v,b.v),mix(a.w,b.w)).mul(.01f*height);
    }
    void blade(Quaternionf held,boolean diagonal,Quaternionf inverseChest){
        float roll=side*(35+34*ease(phase,.3f,.55f)-21*ease(phase,.62f,.9f));
        float pitch=mix(a.pitch,b.pitch);
        Quaternionf q=new Quaternionf().rotationY(side*mix(a.yaw,b.yaw)*RAD)
            .rotateX(-pitch*RAD).rotateY(roll*RAD);
        // A deep lunge should not drive the point into the floor or compound the torso's roll.
        float correction=.94f*ease(-lean(),0,15)*ease(pitch,24,64);
        new Quaternionf().slerp(inverseChest,correction).mul(q,q);
        if(diagonal)q.rotateZ(45*RAD);
        held.slerp(q,weight);
    }
}
