package com.guoman.dimension.volumes.qixia;
import net.minecraft.world.phys.Vec3;
import static com.guoman.dimension.volumes.qixia.CourtPath.Step.*;

/** Authoritative footwork shared by the staged replay and playable duel. */
public final class CourtPath {
    public static final Vec3 ORIGIN=Vec3.atBottomCenterOf(QixiaScenery.UMBRELLA_COURT).add(0,4,0);
    public static final int END=720;
    public enum Step {WATCH,SET,SINK,SOAR,TURN,PALM,LEFT,GUARD,CLOUD,KICK,HIT,FALL,ROLL,FIRE,LUNGE,TAKE,SAVE,DRIFT}
    record Mark(int frame,double x,double y,double z,float yaw,Step step,double lift,int roll){}
    public record Sample(Vec3 point,float yaw,Step first,Step last,float blend,float roll,float frame){}
    static Mark k(int frame,double x,float yaw,Step pose){return new Mark(frame,x,0,0,yaw,pose,0,0);}
    static Mark fly(int frame,double x,double y,double z,float yaw,Step pose,double lift,int roll){
        return new Mark(frame,x,y,z,yaw,pose,lift,roll);
    }
    static final Mark[][] PARTS={
        { k(0,-6,-67,WATCH),k(25,-6,-72,SINK), fly(43,-3,0,0,-75,SOAR,1.58,0),
          k(46,-3,-78,SINK),k(60,-3,-79,SET),fly(78,-.63,.7,.1,-84,PALM,1.05,0),
          fly(83,-.66,.69,.1,-88,GUARD,.06,0),fly(93,-.77,.26,.02,-72,CLOUD,.11,0),
          k(99,-.6,-80,LEFT),k(105,-.62,-83,GUARD),k(112,-.56,-90,PALM),
          fly(129,-3,0,0,-435,TURN,1.18,0),k(136,-3,-433,SINK),k(152,-3,-437,FIRE),
          k(171,-3,-448,SET),fly(184,-.55,1.42,.61,-449,KICK,.79,0),
          fly(199,3,0,0,-606,TURN,.47,0),k(204,3,-640,SINK),k(216,3,-644,SET),
          fly(229,.67,.35,0,-637,GUARD,.88,0),k(234,.6,-645,CLOUD),
          k(240,.54,-639,LEFT),k(247,.65,-641,HIT),fly(263,3,0,0,-642,ROLL,1.42,360),
          k(270,3,-645,FALL),k(296,3,-650,GUARD),k(314,3,-645,CLOUD),
          fly(332,5.96,0,0,-651,ROLL,1.38,360),k(337,6,-650,SINK),k(346,6,-657,SET),
          fly(365,3,0,0,-640,TAKE,1.37,0),k(374,3,-649,TAKE),k(394,3,-642,SET),
          k(405,3,-643,SINK),fly(425,.88,.42,0,-637,LUNGE,.98,0),
          k(432,.8,-640,GUARD),k(443,.69,-639,LUNGE),
          fly(464,3,0,0,-1007,TURN,1.39,0),k(471,3,-1005,SINK),k(496,3,-1000,FIRE),
          k(517,3,-995,SET),k(532,3,-1000,GUARD),k(540,3,-1009,HIT),
          fly(555,4.16,.55,1.2,-1004,DRIFT,.42,0),fly(566,4.02,.05,1.17,-1000,DRIFT,.09,0),
          fly(579,3.35,.08,.16,-1007,DRIFT,.32,0),k(587,3.35,-1006,FALL),
          k(617,3.3,-1010,WATCH),k(631,3.35,-1010,DRIFT),
          fly(663,8.4,1.06,-4.8,-1180,DRIFT,2.53,0),fly(691,15,4.32,-10,-1210,DRIFT,1.3,0) },
        { k(0,6,62,SET),k(18,6,73,SINK),fly(39,3,0,0,78,TURN,1.89,0),
          k(43,3,74,SINK),k(57,3,71,SET),fly(78,.65,.64,-.05,87,GUARD,1.11,0),
          fly(83,.62,.62,-.04,83,PALM,.04,0),fly(93,.67,.27,0,78,KICK,.13,0),
          k(99,.61,75,GUARD),k(105,.55,91,LEFT),k(112,.59,81,HIT),
          fly(128,3,0,0,80,HIT,1.37,0),k(135,3,75,SINK),k(153,3,74,FIRE),
          k(166,3,81,SINK),fly(184,.54,1.33,-.5,87,PALM,.88,0),
          fly(201,-3,0,0,286,TURN,.75,0),k(206,-3,286,SINK),k(216,-3,282,SET),
          fly(229,-.6,.34,0,273,PALM,.84,0),k(234,-.57,276,LEFT),
          k(240,-.66,282,GUARD),k(247,-.58,270,KICK),k(263,0,284,SINK),
          k(281,0,289,SET),k(291,0,282,SINK),fly(302,1.03,2.48,-.12,278,TURN,.46,0),
          fly(317,2.95,0,0,276,SINK,.78,0),k(326,3,285,PALM),k(339,3,282,SINK),
          fly(357,0,0,0,282,GUARD,1.71,0),k(371,0,292,SET),
          fly(392,-3,0,0,643,TURN,1.33,0),k(405,-3,645,SINK),
          fly(425,-.82,.32,0,636,PALM,1.28,0),k(432,-.75,640,LEFT),
          k(443,-.72,636,HIT),fly(462,-3,0,0,648,GUARD,1.14,0),k(470,-3,642,SINK),
          k(501,-3,640,FIRE),k(509,-3,635,LUNGE),k(528,-3,637,LUNGE),
          k(549,-3,640,SET),k(574,-3,641,FIRE),k(587,-3,635,PALM),
          fly(609,0,0,0,644,SOAR,1.35,0),k(614,0,646,SINK),k(633,0,640,SET),
          k(668,0,607,WATCH),k(701,0,598,FALL),k(720,0,592,SET) },
        { fly(532,8,2,-5,43,SOAR,0,0),fly(554,4.79,.55,.68,59,SAVE,1.71,0),
          fly(566,4.72,.05,.5,60,SAVE,.08,0),k(579,2.52,64,SAVE),
          k(587,2.62,68,SINK),k(609,2.57,78,GUARD),k(621,2.55,72,LEFT),
          k(631,2.57,-30,SAVE),fly(663,7.63,1.16,-5.1,-122,SOAR,2.53,0),
          fly(691,14.25,4.42,-10.22,-123,SOAR,1.3,0) }
    };
    public static Sample at(int part,float t){
        Mark[] track=PARTS[part];
        if(t<track[0].frame || t>track[track.length-1].frame)return null;
        int j=1;while(track[j].frame<t)j++;
        var a=track[j-1];var b=track[j];
        float u=(t-a.frame)/(b.frame-a.frame),s=u*u*(3-2*u);
        double v=b.lift>0?(.56*u+.44*s):s;
        var point=ORIGIN.add(a.x+(b.x-a.x)*v,a.y+(b.y-a.y)*v+b.lift*4*u*(1-u),a.z+(b.z-a.z)*v);
        return new Sample(point,a.yaw+(b.yaw-a.yaw)*s,a.step,b.step,s,b.roll*s,t);
    }
}
