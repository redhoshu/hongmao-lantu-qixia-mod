package com.guoman.dimension.client.rig;

import net.minecraft.util.Mth;
import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionScore.*;

/** Body-space actions shared by the perspective takes and the playable formation.
 * Variations are keyed to blade seats, not the name of the entity playing that seat. */
final class UnionMoves {
    private UnionMoves(){}
    static float sin(float d){return Mth.sin(d*DEG);}
    static float cos(float d){return Mth.cos(d*DEG);}
    static final int[] ORDER={GREEN,ICE,RAIN,WIND,THUNDER,PURPLE};
    static final float[] SPREAD={0,3,-5,8,21,13,-1};
    static UnionActor spin(UnionActor a,float degrees,float z){
        return a.sword(cos(degrees),sin(degrees),z);
    }
    static UnionActor salute(UnionActor a,float lift,float step){
        int i=a.role;
        float w=SPREAD[i],d=lift*lift;
        float elbow=step*32;
        a.chest(-6-7*step,16*(1-lift)-8,-5*step).head(-7+step*4,-5,step*7)
            .reach(true,.74f-lift*.94f,w*.007f-.4f+.58f*lift,.46f+.35f*lift)
            .off(10+elbow,24+12*step,42+26*lift)
            .legs(12+32*step,13+elbow,5-13*step,13+elbow*.4f,19+step*9)
            .face(step>.64f?Mood.CAST:Mood.FIGHT).air(.24f+step,.27f+step);
        return spin(a,150-60*d+w*(1-d)*.32f,-.25f+.28f*d);
    }
    static UnionActor run(UnionActor a,float f,float stride){
        int i=a.role;
        float phase=f*.47f+i*1.57f,q=Mth.sin(phase),r=Mth.cos(phase);
        return a.chest(-12-10*stride,-12*q*stride,6*r).head(8,6*q,-2*r)
            .right(6-54*q*stride,16+Math.max(0,-q)*21,42)
            .off(6+54*q*stride,13+Math.max(0,q)*20,47)
            .legs(stride*(17+61*q),15+64*stride*Math.max(0,-r),
                  stride*(17-61*q),15+69*stride*Math.max(0,r),9)
            .sword(-.79f,-.42f-q*.3f,-.63f).air(stride,1);
    }
    static UnionActor launch(UnionActor a,float t){
        int i=a.role;
        float h=sin(t*180),arc=ease(t,.12f,.82f);
        a.head(h*21,-13+arc*19,9*arc).chest(-14+18*h,-31+51*arc,7-19*arc)
            .right(35+103*arc,17+27*h,41-25*h).off(41-101*arc,23+43*h,42-24*arc)
            .legs(5+90*h,22+66*h,-5-41*h,24+33*h,16+7*h)
            .air(.53f+h*.6f,h).face(t>.6f?Mood.CAST:Mood.FIGHT);
        return spin(a,188-102*arc+SPREAD[i]*.6f,-.17f);
    }
    static UnionActor circle(UnionActor a,float phase,float bend){
        int i=a.role;
        float bank=sin(phase*1.67f+41*i);
        float dodge=i==RAIN?-15:i==PURPLE?9:i==WIND?6:0;
        a.chest(-11-24*bend,-18+11*bank,-8*bank)
            .head(16*bend+3,-13*bank,-7*bank)
            .legs(39+31*bend+11*bank,52+23*bend+13*bank,-22-36*bend,36-14*bank,16+bank*8)
            .right(68+25*bend,43+10*bank,12).off(-46+14*bank,53+dodge,25)
            .air(1,.81f).face(Mood.CAST);
        return spin(a,phase+17,-.21f);
    }
    static UnionActor duet(UnionActor a,float f){
        int i=a.role;
        float q,w;
        if(i==THUNDER||i==PURPLE){
            boolean bear=i==THUNDER;
            q=ease(f,bear?609:611,bear?618:621);
            w=ease(f,618,629);
            a.chest(-13+9*q,9-46*q,-6-18*w)
             .head(21-12*q,-25+21*q,-6)
             .right(76-36*q+113*w,19+43*floatArc(q),29-16*w)
             .off(-19+78*q-88*w,30+q*37,38-16*q)
             .legs(bear?69-42*q:31+23*q,73+q*18,bear?-18-20*q:4-30*q,31+w*19,16);
            spin(a,bear?k(f,599,31,603,48,611,50,614,21,617,-49,619,-153,622,-161,626,-34,629,-59):
                        k(f,599,47,605,52,610,62,614,26,617,-64,619,-183,622,-181,625,-175,629,-75),.08f-q*.22f)
                .steel(bear?.535f:.601f,.78f,4);
            a.reach(true,.11f+.52f*q,.149f-.714f*q+.29f*w,.812f-.393f*q);
        }else if(i==GREEN||i==WIND){
            boolean monkey=i==GREEN;
            q=ease(f,644,654);w=ease(f,654,663);
            a.chest(-17+32*w,(monkey?1:-1)*(18-39*w),8-23*w)
             .head(13+24*w,monkey?16:-12,monkey?-5:9)
             .right(22+48*q-99*w,56+30*q-68*w,21-13*q)
             .off(62-62*q+80*w,44+28*q-56*w,14+12*q)
             .legs(monkey?50-32*q:22+54*q,52+23*w,-17-27*w,31+17*q,13+15*w);
            float arms=1-ease(f,652,657);
            a.reach(true,.214f+.693f*arms,-.59f+.87f*arms,.487f)
                .reach(false,-.55f-.238f*arms,-.18f+.377f*arms,.41f);
            spin(a,monkey?k(f,637,142,646,-38,651,-38,655,-41,657,-113,659,-93,661,-9,664,19):
                    k(f,637,189,647,182,654,141,658,225,661,284,664,294),-.15f+w*.28f).steel(.487f,.734f,0);
        }else{
            boolean bunny=i==ICE;
            q=ease(f,673,686);w=ease(f,687,697);
            a.chest(-14-13*q+21*w,-29+q*41,14-11*w)
             .head(10+12*w,-12+q*8,7)
             .right(99+12*q-59*w,15+37*w,21-13*q)
             .off(38-74*q,46+33*w,16+7*q)
             .legs(bunny?28+41*q:75-43*q,63+11*q,-25-22*w,31+17*q,19);
            a.reach(true,.34f,.262f+.192f*q,.851f);
            spin(a,bunny?k(f,671,218,674,196,677,179,681,178,687,168,691,169,696,159,699,119):
                    k(f,671,128,681,126,689,158,704,149),-.26f).steel(.53f,.824f,5);
        }
        return a.air(.96f,1).face(q>.65f?Mood.CAST:Mood.FIGHT);
    }
    private static float floatArc(float q){return sin(180*q);}
    static UnionActor dive(UnionActor a,float progress){
        int i=a.role;
        float s=SPREAD[i];
        return a.chest(-14,14+s*.24f,-9).head(29,-11,7)
            .reach(true,.06f,.29f+progress*.14f,.88f)
            .off(-51+progress*12,43+s,16)
            .legs(-16+29*progress+s,-4+16*progress,-22-progress*11,29+s,13)
            .air(1.18f,1).face(Mood.CAST);
    }
    static UnionActor vortex(UnionActor a,float f){
        // Windup, lift past the brow, then the vertical descent. The cloaked turn near
        // 1177 is a hard change of camera. The hand does not change sides at the cut.
        float turn=k(f,1122,-19,1129,-12,1136,25,1142,43,1149,26,1155,15,1162,66,1168,143,1176,189,
            1177,118,1181,54,1188,21,1195,39,1203,129,1208,164,1209,113,1214,38,1220,3,1226,-21,1232,29,1237,164,1245,214);
        float sw=sin(turn),cn=cos(turn);
        float rise=ease(f,1158,1189),sink=ease(f,1227,1235);
        float cut=k(f,1122,.34f,1129,.46f,1134,.18f,1139,-.34f,1146,-.468f,1154,-.14f,
                1158,.168f,1164,.76f,1177,.91f,1185,.32f,1192,.13f,1202,.9f,1208,.94f,1217,.616f,1227,.21f,1233,-.78f);
        a.body(turn,(-7-9*sw)*(1-rise)-23*sink,-9*sw+6*cn)
            .head(-5-12*sw+14*rise,5-27*sw,5*cn)
            .chest(-11*(1-rise),-23+17*sw,7*cn)
            .reach(true,.49f*cn-.38f*sw,cut,.74f-.316f*rise)
            .off(13+49*cn,58+25*rise-54*sink,29)
            .legs(28-22*rise+23*cn,44-37*rise,8-27*rise,21+10*sw,23-18*rise)
            .face(Mood.CAST).air(1,1.2f);
        spin(a,k(f,1122,131,1127,110,1133,48,1138,12,1144,37,1151,13,1157,49,1167,87,1177,102,1181,94,
                1186,145,1194,77,1201,87,1209,98,1226,110,1232,261,1237,270,1241,269),-.23f);
        if(f>=1209&&f<1229)a.bare();
        return a;
    }
}
