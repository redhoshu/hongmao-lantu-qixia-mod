package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.fx.FireLight;
import com.guoman.dimension.volumes.qixia.epic.FireDuel;
import com.guoman.dimension.volumes.qixia.epic.WhiteTiming;
import com.guoman.dimension.volumes.qixia.epic.WhiteCalls;
import com.guoman.dimension.volumes.qixia.npc.QixiaElder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.entity.Mob;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static java.lang.Math.*;
import static com.guoman.dimension.client.rig.DrawMotion.RAD;

/** Source frames at 30 Hz. Wrist targets are shoulder-relative, in arm lengths.
 * The same beats are sampled by both the physical duel clock and the theatrical camera. */
public final class FirePose {
    private FirePose(){}
    public static final int CAT=0,TIGER=1,BULL=2,PIG=3,GUARD=4;
    public record Cue(int role,int ordinal,float f,boolean theatre,float duelAge) {
        public Cue(int role,int ordinal,float f,boolean theatre){this(role,ordinal,f,theatre,-1);}
        public float voice(){
            return duelAge<0?WhiteTiming.mouth(f):WhiteCalls.mouth(duelAge,role==TIGER);
        }
    }
    public static float bodyYaw(Mob a,float partial){
        // The movement controller can take a dozen ticks to turn an idle torso.
        // During a paired cast the head already tracks the confirmed opponent.
        if(a instanceof FireDuel.Lead && FireDuel.active(a))
            return net.minecraft.util.Mth.rotLerp(partial,a.yHeadRotO,a.yHeadRot);
        return net.minecraft.util.Mth.rotLerp(partial,a.yBodyRotO,a.yBodyRot);
    }
    static Cue sample(Mob a,float partial){
        Cue theatre=FireTheatre.current(a);
        if(theatre!=null)return theatre;
        if(!(a instanceof FireDuel.Lead lead))return null;
        float t=FireDuel.sample(a,partial);
        return t<0?null:new Cue(a instanceof QixiaElder?CAT:TIGER,0,t,false,a.level().getGameTime()+1-lead.fireClock()+partial);
    }
    private record Arm(float out,float up,float depth,float yaw,float lift,float wrist) {}
    private record Key(int f,Arm right,Arm left,float turn,float lean,float bank,float look,
                       float thigh,float knee,float other,float back) {}
    private static Arm a(int out,int up,int depth,int yaw,int lift,int twist){
        return new Arm(out*.01f,up*.01f,depth*.01f,yaw,lift,twist);
    }
    private static final Arm GUARD_R=a(-35,-19,79,-19,48,4), GUARD_L=a(-40,-14,71,20,58,0),
        LOW=a(28,-78,42,47,-12,8), WIDE=a(97,5,14,84,9,-39), OPEN=a(81,40,32,65,27,5),
        HIGH=a(13,87,39,12,80,-10), FOLD=a(-60,-31,42,-42,26,-30),
        REAR=a(62,-8,-68,135,20,-35), RAISE=a(-27,73,53,-5,78,8),
        CROSS=a(-91,0,47,-57,53,38), PUSH=a(-16,1,96,-6,4,-8),
        GRAB=a(-68,-10,58,-21,44,35), PALM=a(34,8,90,18,25,-5),
        COVER=a(-37,39,67,7,35,7), SPREAD=a(89,-23,27,68,15,-25),
        CLAW=a(-24,-40,61,-11,26,20), FALL=a(48,60,-58,80,67,12);
    private static final Arm SKY=a(-38,-8,90,0,89,2), CLAMP=a(-54,-4,77,-12,82,-14),
        WINDUP=a(35,47,-75,167,101,11),THRUST=a(14,4,96,43,9,-9);
    private static final Key[] WHITE={
        new Key(0,GUARD_R,GRAB,-12,26,0,4,40,-63,-17,-25),
        new Key(36,SKY,FOLD,-15,29,-9,-5,70,-83,-16,-15),
        new Key(43,a(17,12,89,9,149,0),COVER,-7,30,4,14,19,-50,-11,-12),
        new Key(52,a(17,12,89,9,149,0),COVER,-3,24,-1,9,7,-35,-27,-22),
        new Key(59,SKY,CLAMP,0,14,0,0,35,-58,-14,-12),
        new Key(63,SKY,CLAMP,0,10,0,0,29,-48,-11,-26),
        new Key(68,a(-50,-8,86,0,89,2),CLAMP,0,8,0,0,42,-66,-11,-13),
        new Key(74,a(-58,-8,81,0,89,2),CLAMP,0,9,0,-4,39,-65,-21,-15),
        new Key(75,a(-41,10,88,9,75,-1),CLAMP,-3,1,2,14,59,-81,4,-11),
        new Key(79,a(-27,17,89,16,74,0),CLAMP,-12,12,2,7,51,-72,-8,-8),
        new Key(85,a(-38,17,88,16,71,-8),CLAMP,-17,21,-4,6,36,-61,4,-17),
        new Key(91,a(-41,23,84,-1,76,8),CLAMP,-11,13,-5,9,42,-51,-13,-26),
        new Key(94,a(-15,38,80,-2,77,10),PUSH,-3,2,-6,12,25,-38,-19,-19),
        new Key(95,a(-68,-44,58,-52,11,9),FOLD,-24,14,-7,11,9,-37,-18,-28),
        new Key(98,a(-21,-69,54,-11,-46,3),FOLD,-19,11,-7,8,13,-42,-13,-14),
        new Key(100,a(27,-18,-76,142,-21,-12),FOLD,20,8,13,13,12,-27,-24,-14),
        new Key(103,a(37,14,-83,136,-11,-22),GRAB,32,5,11,9,11,-22,-8,-31),
        new Key(105,HIGH,REAR,23,14,6,7,23,-53,-28,-18),
        new Key(108,THRUST,FALL,-19,25,2,-3,54,-82,-41,-16),
        new Key(110,CROSS,REAR,-53,17,-5,11,32,-53,-5,-11),
        new Key(118,LOW,FOLD,4,40,-15,17,69,-112,-19,-25),
        new Key(124,a(-12,86,32,4,84,-4),REAR,-8,13,-5,7,51,-92,-32,-24),
        new Key(131,a(-7,86,36,6,85,19),REAR,-11,14,4,-9,46,-66,-22,-15),
        new Key(141,a(18,-69,55,9,-53,21),REAR,-24,27,18,-8,64,-92,9,-32),
        new Key(147,a(24,-71,41,9,-61,13),WIDE,-13,30,14,-5,85,-105,31,-53),
        new Key(152,a(57,-59,-20,137,-32,-5),OPEN,22,8,2,8,94,-103,9,-48),
        new Key(155,WINDUP,OPEN,12,-26,4,13,78,-82,35,-72),
        new Key(160,WINDUP,PALM,-6,-24,8,14,86,-72,52,-80),
        new Key(164,WINDUP,PUSH,-2,-24,5,15,90,-83,61,-75),
        new Key(169,REAR,PALM,10,-25,8,14,95,-54,71,-88),
        new Key(172,WINDUP,OPEN,4,-22,11,17,99,-14,85,-83),
        new Key(174,WINDUP,OPEN,5,-27,12,9,101,-4,63,-87),
        new Key(178,REAR,COVER,13,-24,8,9,91,-59,69,-67),
        new Key(180,WINDUP,PALM,-16,-28,-12,17,56,-83,103,-6),
        new Key(183,WINDUP,COVER,-9,-21,-6,13,68,-73,91,-51),
        new Key(184,WINDUP,OPEN,-2,-26,9,11,97,-6,55,-81),
        new Key(187,WINDUP,OPEN,2,-25,4,13,86,-54,66,-71),
        new Key(190,REAR,COVER,-7,-24,-8,13,58,-82,103,-6),
        new Key(193,WINDUP,COVER,8,-20,4,9,96,-7,82,-95),
        new Key(196,WINDUP,COVER,-9,-22,-6,12,76,-87,96,-8),
        new Key(199,WINDUP,OPEN,8,-23,7,12,98,-6,67,-80),
        new Key(200,WINDUP,PALM,9,-23,13,12,102,-6,68,-83),
        new Key(204,WINDUP,COVER,16,-27,3,17,96,-41,64,-77),
        new Key(207,REAR,PALM,-5,-26,-9,15,79,-87,94,-8),
        new Key(211,WINDUP,OPEN,4,-23,6,14,99,-4,71,-86),
        new Key(215,WINDUP,OPEN,-10,-27,-5,15,65,-76,102,-5),
        new Key(218,WINDUP,PALM,2,-20,6,11,105,-7,63,-88),
        new Key(220,WINDUP,OPEN,-5,-20,-7,14,54,-78,100,-11),
        new Key(224,REAR,COVER,3,-20,8,13,105,-4,81,-86),
        new Key(227,WINDUP,COVER,-15,-26,-5,15,68,-73,105,-5),
        new Key(230,REAR,PALM,9,-20,9,14,104,-5,84,-93),
        new Key(233,WINDUP,OPEN,-11,-21,-9,15,62,-85,105,-5),
        new Key(236,WINDUP,COVER,0,-18,4,10,77,-91,71,-92),
        new Key(247,REAR,PUSH,-15,-19,9,8,71,-103,29,-81),
        new Key(252,WINDUP,COVER,10,-26,6,16,89,-68,4,-46),
        new Key(255,WINDUP,OPEN,14,-29,10,17,98,-1,49,-67),
        new Key(260,WINDUP,OPEN,14,-30,12,17,99,-2,19,-31),
        new Key(265,WINDUP,OPEN,19,-27,6,17,89,-13,17,-42),
        new Key(283,GUARD_R,GRAB,13,34,-9,-14,55,-84,12,-50),
        new Key(310,LOW,LOW,0,1,0,2,14,-26,-12,-14),
        new Key(324,LOW,LOW,0,3,0,3,25,-37,-12,-14),
        new Key(325,COVER,REAR,37,10,-12,-3,31,-48,-22,-8),
        new Key(336,a(-15,6,94,-35,12,-9),OPEN,-40,14,9,1,29,-46,-20,-9),
        new Key(350,LOW,WIDE,-67,28,-8,-7,27,-59,1,-43),
        new Key(362,PUSH,CROSS,12,13,-7,-3,52,-70,-20,-12),
        new Key(373,HIGH,REAR,33,27,-22,-6,44,-79,13,-41),
        new Key(391,OPEN,PALM,20,-19,17,11,96,-4,-20,-31),
        new Key(394,FALL,OPEN,9,-13,6,8,93,-61,48,-81),
        new Key(396,REAR,OPEN,5,-11,6,8,85,-5,34,-58),
        new Key(400,REAR,OPEN,5,-13,5,9,98,-7,11,-34),
        new Key(403,REAR,PALM,7,3,6,8,95,-21,27,-53),
        new Key(406,REAR,OPEN,-22,-19,-13,6,33,-66,100,-12),
        new Key(417,LOW,SPREAD,-46,20,-15,-6,70,-98,18,-35),
        new Key(422,FOLD,OPEN,25,-10,1,14,36,-54,24,-25),
        new Key(427,OPEN,PALM,15,-19,-16,17,61,-87,86,-74),
        new Key(432,REAR,PUSH,19,-24,-9,9,26,-66,61,-6),
        new Key(437,REAR,COVER,16,-13,-6,9,22,-54,77,-8),
        new Key(441,OPEN,FOLD,-8,13,4,11,43,-71,90,-47),
        new Key(442,a(-76,10,49,-18,12,28),a(61,3,64,21,76,1),-28,4,-5,2,19,-37,9,-21),
        new Key(444,FOLD,REAR,-35,13,16,-5,16,-43,9,-26),
        new Key(457,WIDE,OPEN,-64,20,-6,0,11,-36,-11,-31),
        new Key(479,REAR,OPEN,39,30,-7,-11,42,-53,-41,-19),
        new Key(492,LOW,FOLD,-35,31,5,-8,72,-94,15,-42),
        new Key(520,GUARD_R,GUARD_L,0,8,0,7,29,-46,-12,-16),
        new Key(557,CROSS,CROSS,-11,15,-4,-12,32,-55,18,-32),
        new Key(575,SPREAD,SPREAD,0,5,0,3,16,-34,9,-21),
        new Key(578,PUSH,PUSH,0,7,0,-7,18,-38,11,-19),
        new Key(581,a(-13,1,93,12,8,3),a(-13,1,93,12,8,3),0,6,0,-7,18,-38,11,-19),
        new Key(583,PALM,PALM,0,0,0,9,18,-30,10,-18),
        new Key(586,a(54,76,32,30,71,2),a(54,76,32,30,71,2),0,-13,0,18,14,-21,8,-14),
        new Key(591,OPEN,OPEN,0,-13,0,20,17,-31,4,-21),
        new Key(597,PALM,WIDE,-16,-7,9,6,28,-39,-16,-12),
        new Key(601,CROSS,PUSH,33,7,8,-4,27,-39,-16,-12),
        new Key(605,PUSH,a(8,2,91,0,5,4),-22,4,-4,-4,30,-48,-9,-17),
        new Key(611,PALM,COVER,-26,4,-8,-4,32,-51,-5,-20),
        new Key(616,a(-89,4,36,-38,5,3),PUSH,-44,12,1,-6,34,-59,17,-38),
        new Key(621,GRAB,WIDE,-21,12,4,-8,39,-63,17,-38),
        new Key(624,WIDE,FOLD,17,16,7,-9,43,-71,12,-41),
        new Key(628,PALM,SPREAD,21,-10,7,7,32,-59,15,-38),
        new Key(633,OPEN,OPEN,0,-16,0,16,25,-45,10,-21),
        new Key(639,WIDE,COVER,-16,-11,-13,16,35,-53,1,-23),
        new Key(645,WIDE,PALM,-24,-6,-7,-3,26,-46,-12,-19),
        new Key(651,CROSS,SPREAD,23,12,6,-9,30,-57,-5,-20),
        new Key(656,a(46,2,-76,120,5,5),REAR,12,19,3,-13,36,-63,5,-36),
        new Key(662,REAR,REAR,0,31,-1,-17,43,-74,23,-41),
        new Key(665,SPREAD,SPREAD,0,26,0,-12,43,-74,24,-42),
        new Key(667,PUSH,PUSH,21,-8,1,18,48,-74,5,-36),
        new Key(668,SPREAD,SPREAD,6,4,1,-6,28,-42,14,-21),
        new Key(672,FOLD,OPEN,3,12,-1,-7,27,-68,36,-41),
        new Key(675,WIDE,WIDE,8,6,2,2,16,-23,2,-21),
        new Key(684,WIDE,WIDE,0,0,0,13,19,-25,-4,-24),
        new Key(695,COVER,PALM,19,-12,-4,11,29,-54,-4,-17),
        new Key(704,WIDE,WIDE,-3,2,19,8,18,-30,22,-48),
        new Key(709,CROSS,PALM,-18,-2,6,12,33,-70,3,-28),
        new Key(714,WIDE,REAR,-7,13,-11,19,21,-41,49,-71),
        new Key(718,HIGH,GRAB,21,-6,-14,9,76,-92,13,-32),
        new Key(736,RAISE,GRAB,29,-11,6,12,78,-102,-15,-14),
        new Key(768,HIGH,COVER,28,-9,-4,19,69,-102,-10,-17),
        new Key(782,a(76,72,8,58,79,0),FOLD,13,4,-12,8,88,-95,13,-31),
        new Key(787,OPEN,CROSS,-22,12,-5,-3,72,-91,11,-45),
        new Key(819,SPREAD,WIDE,19,-12,9,18,28,-55,61,-95),
        new Key(920,COVER,FOLD,29,7,-4,3,53,-85,11,-12),
        // The flame sweeps across the chest, rolls out past the elbow and leads the flip.
        new Key(950,CROSS,a(23,26,81,35,31,16),-24,-2,-4,1,64,-103,-19,-18),
        new Key(952,a(-64,-39,51,14,29,-5),FALL,22,-7,11,-3,16,-12,86,-90),
        new Key(955,a(9,-52,76,24,-17,21),REAR,29,6,5,-4,80,-12,-11,-45),
        new Key(958,PUSH,REAR,31,22,7,-8,73,-98,9,-16),
        new Key(960,OPEN,PALM,-16,19,-8,-6,4,-12,92,-106),
        new Key(962,COVER,FOLD,-29,0,-5,1,73,-107,-6,-20),
        new Key(964,COVER,REAR,-49,-9,12,12,83,-89,0,-19),
        new Key(967,RAISE,FOLD,-37,-16,-7,17,79,-108,0,-15),
        new Key(969,PALM,CROSS,-42,4,-4,0,1,-12,99,-117),
        new Key(970,a(-55,-33,54,-32,14,4),a(22,-24,81,28,24,5),18,9,3,-7,82,-111,81,-9),
        new Key(973,CROSS,HIGH,38,-17,6,14,65,-13,11,-30),
        new Key(975,a(-69,-24,64,-8,59,4),PUSH,-26,-13,-4,8,69,-36,4,-56),
        new Key(976,PALM,FOLD,41,31,-14,-7,107,-118,29,-61),
        new Key(978,SPREAD,GRAB,8,26,8,-7,118,-116,65,-93),
        new Key(980,GRAB,FOLD,-38,36,-6,-6,121,-103,95,-115),
        new Key(982,CLAW,CROSS,-20,31,2,-3,101,-115,46,-83),
        new Key(984,CROSS,PUSH,12,26,6,-8,69,-78,27,-44),
        new Key(1005,COVER,WIDE,-5,4,16,7,53,-81,-12,-23),
        new Key(1008,CROSS,FOLD,22,8,4,18,74,-116,-19,-12),
        new Key(1012,REAR,PALM,28,-4,7,4,28,-21,59,-100),
        new Key(1015,WINDUP,FOLD,-5,7,9,-7,42,-65,16,-28),
        new Key(1018,RAISE,GRAB,0,-7,0,18,9,-21,28,-39),
        new Key(1029,a(-27,-35,74,-52,-43,11),PALM,13,4,-6,8,23,-49,-4,-9),
        new Key(1033,a(38,-36,71,94,-32,8),OPEN,30,-4,6,11,71,-98,8,-27),
        new Key(1037,a(49,-17,75,93,-29,1),OPEN,6,1,5,0,75,-104,2,-8),
        new Key(1038,a(53,-26,68,79,-13,-4),OPEN,6,1,3,0,79,-109,5,-16),
        new Key(1039,a(58,3,64,78,-4,-6),WIDE,0,3,-5,4,76,-114,8,-15),
        new Key(1040,a(64,12,50,84,20,-4),WIDE,2,-3,-7,-11,61,-103,7,-9),
        new Key(1042,a(68,12,47,73,24,-7),WIDE,8,-3,-7,-11,68,-105,6,-11),
        new Key(1043,HIGH,WIDE,34,-8,-9,1,79,-95,-14,-10),
        new Key(1048,LOW,CROSS,11,-1,7,14,39,-83,6,-15),
        new Key(1052,OPEN,FOLD,29,4,1,8,69,-114,4,-11),
        new Key(1053,a(48,43,39,40,50,1),FOLD,20,9,-8,1,58,-86,8,-22),
        new Key(1058,a(62,47,43,31,55,-5),CLAW,15,15,-8,-6,69,-103,-8,-17),
        new Key(1067,a(67,51,36,34,50,2),FOLD,10,15,-7,-7,71,-102,0,-18),
        new Key(1081,a(58,53,39,25,56,-2),CLAW,12,12,-8,-5,69,-98,3,-15),
        new Key(1255,GUARD_R,FOLD,29,3,0,0,18,-36,7,-19),
        new Key(1262,a(37,50,70,9,68,13),GRAB,31,-2,5,0,-9,-14,76,-104),
        new Key(1264,a(27,-40,83,61,-52,25),COVER,-19,9,-6,-8,5,-14,59,-103),
        new Key(1265,a(-56,-52,53,-55,-36,8),CLAW,-22,2,-3,5,14,-24,46,-81),
        new Key(1267,a(-69,-26,60,-50,12,4),FOLD,-9,3,9,7,65,-84,28,-34),
        new Key(1269,a(-79,10,54,-31,63,14),GRAB,-13,-5,6,3,74,-104,8,-12),
        new Key(1271,a(-79,24,47,-19,64,4),FOLD,0,-1,-3,0,71,-113,4,-14),
        new Key(1274,a(-66,-5,62,-25,78,24),CLAMP,-12,2,-5,6,72,-96,7,-13),
        new Key(1275,a(-19,-34,77,-39,21,2),CROSS,-27,-4,8,7,67,-107,2,-15),
        new Key(1277,a(-2,-34,75,-74,2,4),GRAB,-15,-2,-3,2,27,-34,56,-77),
        new Key(1279,a(97,-3,7,0,89,-6),WIDE,-2,-1,0,1,6,-8,76,-112),
        new Key(1282,a(98,-2,8,0,91,-4),WIDE,-3,-2,0,3,5,-7,83,-118),
        new Key(1288,a(98,-2,8,0,91,-4),WIDE,-2,0,1,3,3,-7,84,-118),
        new Key(1293,a(98,-1,9,0,90,-3),WIDE,4,-1,0,3,4,-6,80,-116),
        new Key(1294,a(67,-28,44,21,68,-3),PALM,-19,2,9,3,23,-45,62,-92),
        new Key(1296,a(-42,20,81,88,5,-13),CROSS,-37,7,3,-3,19,-49,55,-91),
        new Key(1298,a(51,51,59,24,29,-44),REAR,4,14,2,8,12,-41,23,-49),
        new Key(1300,a(17,77,56,69,9,-38),GRAB,13,-7,-2,12,41,-66,-11,-39),
        new Key(1302,a(-41,48,70,-14,82,-6),FOLD,38,-3,-6,16,57,-68,-6,-31),
        new Key(1304,a(26,70,55,31,55,-5),PUSH,-29,-5,-7,20,34,-58,7,-26),
        new Key(1306,RAISE,CLAMP,-2,0,1,8,21,-45,23,-54),
        new Key(1308,HIGH,HIGH,0,-19,0,19,39,-71,32,-66),
        new Key(1310,a(20,88,19,-47,28,-39),COVER,8,5,-2,7,46,-79,18,-46),
        new Key(1312,a(22,97,7,-82,10,-34),PUSH,-11,-4,9,-1,31,-61,11,-44),
        new Key(1316,a(-7,96,12,-85,9,-18),FOLD,-36,6,12,2,36,-68,7,-35),
        new Key(1318,a(68,68,19,59,34,2),FOLD,34,16,5,5,45,-76,-12,-27),
        new Key(1320,a(-35,33,76,-61,53,3),REAR,-22,11,3,-2,55,-85,28,-46),
        new Key(1322,a(-59,61,32,-49,39,4),CLAW,31,3,11,6,36,-63,9,-31),
        new Key(1324,a(-43,82,33,-6,92,0),FOLD,9,-16,1,26,20,-40,9,-21),
        new Key(1326,RAISE,CLAMP,18,-12,4,15,28,-55,23,-39),
        new Key(1329,a(-27,84,41,2,89,2),GRAB,21,-8,5,14,9,-17,83,-109),
        new Key(1334,a(-28,88,38,2,91,4),COVER,19,-12,7,19,4,-17,75,-114),
        new Key(1341,RAISE,COVER,26,-14,5,16,7,-19,71,-103),
        new Key(1354,HIGH,HIGH,0,-19,0,22,2,-10,11,-21),
        new Key(1376,a(5,98,5,0,89,0),WIDE,3,-6,0,21,35,-55,-22,-8),
        new Key(1423,COVER,FOLD,-26,9,-3,13,62,-97,-17,-20),
        new Key(1510,OPEN,OPEN,16,0,-5,14,8,-21,27,-39),
        new Key(1798,GUARD_R,GRAB,26,-8,6,14,65,-96,-11,-16),
        new Key(1848,a(83,-24,38,-74,-6,-28),FOLD,13,7,-7,7,12,-19,67,-105),
        new Key(1850,a(92,5,23,69,-21,-48),WIDE,-28,13,6,-2,66,-83,1,-12),
        new Key(1852,a(96,12,9,89,14,2),WIDE,4,0,0,-4,76,-109,3,-16),
        new Key(1854,a(96,3,19,80,11,-21),PALM,26,8,6,1,46,-73,29,-48),
        new Key(1856,a(96,-7,23,68,-6,-24),WIDE,-4,-3,3,1,7,-12,69,-106),
        new Key(1858,WIDE,REAR,18,1,-5,5,11,-13,77,-103),
        new Key(1860,a(74,23,51,82,14,31),FOLD,21,19,12,-3,44,-58,59,-93),
        new Key(1862,a(87,-21,-39,91,-17,34),WIDE,23,42,12,-8,58,-73,41,-71),
        new Key(1865,a(82,32,36,94,9,-5),COVER,-17,51,3,-14,72,-102,81,-104),
        new Key(1867,LOW,CLAMP,25,41,13,-6,93,-112,66,-98),
        new Key(1870,a(-19,-78,36,-47,-34,17),CLAW,-17,29,1,-3,78,-121,57,-108),
        new Key(1872,WIDE,OPEN,-11,-5,-9,18,34,-57,-11,-26),
        new Key(1874,a(81,16,53,87,-31,8),OPEN,-11,10,-11,-3,15,-16,-4,-19),
        new Key(1876,a(83,9,49,77,4,31),REAR,23,19,-6,-7,2,-26,48,-52),
        new Key(1878,a(95,4,19,82,7,-18),WIDE,2,2,-3,0,9,-18,11,-21),
        new Key(1882,a(97,-6,8,78,16,5),WIDE,-1,-2,2,5,11,-21,6,-14),
        new Key(1885,CROSS,REAR,-33,14,5,-2,16,-27,7,-18),
        new Key(1888,a(68,9,53,49,11,7),PALM,19,21,-6,-5,48,-74,12,-17),
        new Key(1890,a(74,33,42,94,4,3),REAR,-34,13,7,0,14,-17,22,-37),
        new Key(1892,RAISE,GRAB,27,9,4,7,18,-33,7,-21),
        new Key(1894,OPEN,CROSS,17,14,8,-6,16,-34,11,-27),
        new Key(1896,a(71,-38,47,-31,41,1),FOLD,-31,3,-6,0,27,-52,8,-24),
        new Key(1899,PUSH,REAR,38,10,6,-9,32,-47,16,-26),
        new Key(1901,LOW,FOLD,34,15,7,0,19,-31,4,-17),
        new Key(1962,GUARD_R,FOLD,38,4,-8,7,23,-34,72,-105),
        new Key(2024,a(32,66,65,52,68,-41),REAR,41,9,9,-8,24,-42,-4,-12),
        new Key(2025,a(87,4,45,81,9,-38),REAR,8,4,3,-5,8,-15,14,-17),
        new Key(2027,PUSH,COVER,-25,1,-6,2,12,-21,5,-14),
        new Key(2030,a(85,-26,-39,94,-26,33),FOLD,-31,7,-7,4,11,-15,7,-23),
        new Key(2033,a(84,17,36,79,16,-6),REAR,-17,8,1,9,23,-28,5,-13),
        new Key(2036,WIDE,OPEN,8,7,2,0,16,-41,-14,-18),
        new Key(2038,a(84,14,51,64,26,14),REAR,-14,11,2,-7,9,-25,8,-19),
        new Key(2041,LOW,FOLD,32,17,-6,4,18,-27,1,-14),
        new Key(2043,WIDE,REAR,-17,8,2,5,22,-27,4,-17),
        new Key(2046,CROSS,FOLD,7,8,-7,-5,11,-19,28,-46),
        new Key(2057,HIGH,OPEN,-23,-5,13,13,5,-22,-14,-12),
        new Key(2095,SPREAD,WIDE,9,2,0,-8,23,-51,1,-8),
        new Key(2096,SPREAD,SPREAD,0,0,0,0,15,-19,5,-8),
        new Key(2098,OPEN,OPEN,0,6,0,-5,19,-27,6,-18),
        new Key(2101,HIGH,HIGH,0,4,0,-7,41,-62,11,-18),
        new Key(2104,HIGH,HIGH,0,5,0,-3,35,-41,-8,-17),
        new Key(2107,OPEN,OPEN,0,0,0,3,29,-32,2,-18),
        new Key(2112,WIDE,WIDE,0,0,0,2,27,-37,4,-9),
        new Key(2134,WIDE,WIDE,0,0,0,2,27,-37,4,-9),
        new Key(2135,a(26,83,28,8,91,6),HIGH,6,-11,2,13,51,-77,18,-35),
        new Key(2137,a(31,83,40,8,94,6),a(32,81,44,8,83,6),1,-12,1,17,27,-69,59,-108),
        new Key(2141,a(30,83,44,8,89,6),a(30,84,43,8,83,6),-5,-11,4,23,17,-48,47,-111),
        new Key(2146,HIGH,HIGH,-7,-19,-3,17,42,-73,37,-59),
        new Key(2149,GRAB,HIGH,-11,12,-1,7,47,-95,33,-48),
        new Key(2152,LOW,CLAW,-12,29,1,1,46,-81,21,-39),
        new Key(2155,a(8,-95,12,8,-80,0),LOW,-15,43,-9,-2,68,-104,35,-68),
        new Key(2159,a(6,-95,21,8,-80,0),LOW,-18,55,-6,-11,75,-114,36,-68),
        new Key(2161,LOW,LOW,-15,51,2,-9,58,-94,30,-57),
        new Key(2172,HIGH,CLAMP,-5,6,-3,11,7,-19,4,-14),
        new Key(2209,CLAW,CLAW,3,22,10,-7,61,-100,37,-71),
        new Key(2215,LOW,REAR,17,13,0,14,6,-14,74,-109),
        new Key(2217,SPREAD,LOW,18,-12,8,17,3,-8,56,-91),
        new Key(2219,LOW,SPREAD,26,9,-6,11,45,-51,23,-54),
        new Key(2220,WIDE,WIDE,3,4,0,2,14,-22,12,-18),
        new Key(2222,a(16,45,81,1,32,0),a(16,45,81,-1,33,0),-2,13,1,6,25,-42,37,-72),
        new Key(2225,a(-23,63,68,0,71,4),a(-23,63,68,2,71,1),0,-9,1,18,9,-13,6,-18),
        new Key(2229,a(-16,87,41,-6,88,3),a(-16,87,41,5,88,1),1,-11,0,14,5,-9,4,-8),
        new Key(2233,RAISE,RAISE,0,-8,0,11,4,-12,3,-8),
        new Key(2234,HIGH,HIGH,9,12,12,6,16,-33,21,-39),
        new Key(2235,HIGH,HIGH,3,-5,0,13,6,-9,5,-7),
        new Key(2236,FOLD,FOLD,12,4,-3,13,-6,-13,6,-11),
        new Key(2240,a(44,47,61,34,65,0),a(44,47,61,34,65,0),5,3,0,9,2,-9,1,-6),
        new Key(2245,COVER,COVER,0,1,0,12,4,-11,2,-9),
        new Key(2252,FOLD,FOLD,-3,7,4,11,6,-11,4,-8),
        new Key(2256,FOLD,FOLD,4,12,4,-7,11,-19,8,-22),
        new Key(2278,LOW,LOW,2,16,4,16,62,-94,-6,-18),
        new Key(2279,REAR,LOW,2,-3,-7,26,74,-115,2,-7),
        new Key(2282,LOW,SPREAD,-11,-2,0,26,54,-78,8,-17),
        new Key(2285,a(25,-76,15,7,3,21),a(31,-83,8,9,9,21),11,-7,-4,18,72,-102,3,-14),
        new Key(2290,a(14,-93,23,8,-37,3),a(17,-91,21,6,-49,7),21,-8,6,18,59,-104,9,-11),
        new Key(2298,a(18,-92,19,3,-37,3),a(15,-90,17,9,-33,4),14,-8,7,21,68,-116,11,-21),
        new Key(2303,LOW,REAR,16,-15,3,31,58,-99,4,-14),
        new Key(2324,SPREAD,SPREAD,13,7,6,-6,32,-58,20,-49),
        new Key(2390,LOW,CLAW,28,26,11,-14,72,-98,25,-36),
        new Key(2583,GUARD_R,CLAW,14,17,3,-6,19,-35,-3,-17)
    };
    private static final Key[] BLACK={
        new Key(0,CLAW,CLAW,0,2,0,0,15,-23,-7,-12),
        new Key(840,COVER,CLAW,26,3,-7,11,13,-24,-4,-12),
        new Key(918,CLAW,GRAB,-21,15,4,-7,28,-52,12,-32),
        new Key(928,HIGH,HIGH,0,-7,0,14,18,-27,8,-15),
        new Key(930,RAISE,RAISE,0,-17,0,4,28,-53,13,-22),
        new Key(932,COVER,COVER,-2,16,1,6,46,-61,14,-34),
        new Key(934,CLAMP,CLAMP,0,5,1,5,23,-41,6,-18),
        new Key(941,CROSS,CROSS,0,9,0,-3,23,-41,9,-21),
        new Key(949,GRAB,GRAB,0,16,0,-4,38,-69,19,-45),
        new Key(970,PALM,PALM,-8,9,1,0,32,-56,-5,-21),
        new Key(986,REAR,PUSH,34,28,19,-14,48,-67,-16,-17),
        new Key(1003,SPREAD,PALM,24,18,7,-4,34,-53,-19,-8),
        new Key(1072,REAR,PUSH,31,23,7,-5,38,-69,-12,-18),
        new Key(1082,COVER,PALM,21,23,7,3,52,-69,-6,-13),
        new Key(1085,OPEN,PUSH,32,12,11,0,41,-72,-4,-21),
        new Key(1089,REAR,PALM,22,9,4,4,33,-57,-12,-10),
        new Key(1093,OPEN,a(43,21,76,6,16,-6),19,17,9,9,34,-51,-13,-18),
        new Key(1098,REAR,PUSH,37,22,9,-8,38,-61,-9,-19),
        new Key(1102,OPEN,PALM,24,15,6,-3,36,-53,-18,-19),
        new Key(1112,OPEN,PUSH,27,19,10,-8,31,-68,-12,-19),
        new Key(1130,REAR,PALM,29,16,13,-7,44,-68,-10,-17),
        new Key(1141,OPEN,PUSH,24,20,11,-4,39,-62,-15,-16),
        new Key(1142,OPEN,PUSH,6,4,0,0,9,-18,1,-13),
        new Key(1171,OPEN,PUSH,6,4,0,0,10,-19,1,-13),
        new Key(1172,OPEN,PALM,29,21,9,-4,40,-67,-11,-16),
        new Key(1184,REAR,PUSH,26,17,9,-5,38,-70,-9,-11),
        new Key(1194,OPEN,PALM,29,17,5,3,38,-70,-9,-11),
        new Key(1204,REAR,PUSH,25,18,11,-8,46,-65,-8,-12),
        new Key(1205,FOLD,CLAW,9,3,0,-4,15,-36,6,-27),
        new Key(1208,FOLD,CLAW,11,4,0,9,15,-36,6,-27),
        new Key(1218,LOW,FOLD,12,1,-2,8,15,-36,6,-27),
        new Key(1221,LOW,FOLD,2,-3,1,13,9,-31,7,-19),
        new Key(1228,SPREAD,FOLD,-1,-4,2,9,19,-33,2,-23),
        new Key(1232,FOLD,FOLD,11,3,6,-9,10,-27,3,-21),
        new Key(1238,FOLD,REAR,-8,-2,4,2,7,-34,4,-27),
        new Key(1241,SPREAD,FOLD,3,-2,1,1,7,-34,4,-27),
        new Key(1249,FOLD,CLAW,0,4,3,-2,7,-34,4,-27),
        new Key(1253,COVER,CLAW,0,7,1,-8,7,-34,4,-27),
        new Key(1257,SPREAD,FOLD,14,3,3,2,14,-37,4,-27),
        new Key(1261,OPEN,COVER,23,8,3,4,28,-44,5,-27),
        new Key(1296,SPREAD,FOLD,12,17,9,-6,37,-58,0,-32),
        new Key(1530,CROSS,COVER,18,7,8,12,54,-73,5,-26),
        new Key(1678,SPREAD,COVER,-28,22,-12,12,42,-65,-12,-27),
        new Key(1685,a(59,-56,48,45,26,13),CLAW,21,16,3,6,37,-62,-8,-16),
        new Key(1691,a(34,-58,64,12,11,7),FOLD,23,19,8,-3,42,-61,7,-18),
        new Key(1698,SPREAD,a(-68,-27,41,-37,17,2),13,6,8,4,36,-72,19,-25),
        new Key(1704,LOW,a(-73,-4,63,-46,27,3),18,10,3,3,49,-69,9,-18),
        new Key(1710,LOW,a(-72,-12,51,-51,2,19),14,17,9,4,33,-68,12,-29),
        new Key(1715,LOW,GRAB,-6,13,2,-4,41,-63,11,-29),
        new Key(1721,a(32,-67,56,4,-11,-5),a(-74,5,51,-4,31,8),7,9,-1,6,33,-57,5,-33),
        new Key(1724,LOW,a(-79,21,44,-49,62,3),3,16,-8,2,39,-65,10,-21),
        new Key(1727,LOW,a(-69,43,56,-52,48,1),-8,23,-3,-5,43,-70,24,-36),
        new Key(1729,LOW,a(-51,58,62,-72,57,0),-28,26,-5,-9,22,-50,52,-85),
        new Key(1735,REAR,a(-57,53,64,-60,40,6),-25,21,-7,-2,35,-65,45,-91),
        new Key(1742,REAR,COVER,-35,17,-7,-2,11,-25,67,-96),
        new Key(1808,OPEN,SPREAD,19,-18,26,13,73,-96,-19,-24),
        new Key(1877,CLAW,CLAW,17,33,-5,-12,44,-74,22,-57),
        new Key(1902,a(79,14,51,48,24,0),a(79,14,51,48,24,0),0,5,0,-2,15,-32,12,-33),
        new Key(1906,SPREAD,SPREAD,0,4,0,-2,24,-41,15,-32),
        new Key(1914,a(68,-32,60,33,35,4),a(68,-32,60,33,35,4),0,9,0,-3,24,-42,19,-35),
        new Key(1918,PALM,PALM,7,7,-1,-2,22,-39,15,-28),
        new Key(1922,CROSS,FOLD,-22,13,7,-5,37,-50,21,-40),
        new Key(1925,a(-62,54,45,0,69,2),PUSH,-25,6,2,-1,28,-50,21,-41),
        new Key(1928,HIGH,CLAW,-17,-4,-3,3,35,-56,13,-25),
        new Key(1931,a(51,72,38,26,61,12),FOLD,6,-2,0,4,37,-60,13,-28),
        new Key(1934,PUSH,HIGH,4,-9,6,4,31,-51,11,-19),
        new Key(1939,REAR,CROSS,-32,14,-3,-6,15,-40,43,-63),
        new Key(1944,CLAW,HIGH,22,12,6,-3,36,-54,17,-30),
        new Key(1947,CROSS,REAR,-11,8,4,-1,35,-61,17,-36),
        new Key(1950,COVER,OPEN,-13,1,-9,4,38,-63,20,-42),
        new Key(1952,HIGH,FOLD,-19,0,-2,1,32,-55,20,-41),
        new Key(1955,CROSS,PALM,-4,10,4,-4,29,-47,15,-35),
        new Key(1961,SPREAD,SPREAD,0,5,0,-3,23,-39,19,-35),
        new Key(1966,COVER,PALM,13,-13,-15,11,25,-44,-8,-11),
        new Key(2008,CLAMP,CLAMP,0,11,1,8,17,-39,9,-21),
        new Key(2011,CLAMP,CLAMP,0,-4,1,17,14,-37,12,-33),
        new Key(2015,GRAB,GRAB,3,2,-3,13,18,-34,12,-33),
        new Key(2019,CLAMP,CLAMP,-2,9,1,12,21,-40,4,-17),
        new Key(2024,CLAMP,CLAMP,0,3,0,11,21,-40,4,-17),
        new Key(2057,FALL,COVER,26,25,27,-7,57,-77,-18,-25),
        new Key(2124,CLAW,PALM,7,-8,5,27,15,-36,-15,-11),
        new Key(2187,CLAMP,CLAMP,0,-3,1,17,17,-35,14,-31),
        new Key(2192,GRAB,GRAB,2,2,-2,18,21,-35,9,-21),
        new Key(2197,CLAMP,CLAMP,-4,7,4,11,23,-43,11,-34),
        new Key(2202,CLAMP,CLAMP,1,2,-2,8,26,-44,9,-31),
        new Key(2203,a(-55,31,67,-2,84,6),a(-55,31,67,2,84,-6),1,14,-4,-16,44,-78,13,-39),
        new Key(2208,a(-57,13,67,0,87,1),a(-57,13,67,0,87,-1),0,25,0,-14,53,-83,22,-51),
        new Key(2245,COVER,COVER,-3,4,7,15,44,-69,11,-33),
        new Key(2284,SPREAD,FALL,31,-32,26,17,57,-99,-24,-17),
        new Key(2313,FALL,FALL,-28,-25,39,18,39,-64,19,-38),
        new Key(2420,SPREAD,CLAW,9,11,7,-12,45,-66,23,-37),
        new Key(2583,CLAW,CLAW,0,19,0,-7,24,-39,13,-20)
    };
    public static float ramp(float f,float from,float to){
        float t=max(0,min(1,(f-from)/(to-from)));return t*t*(3-2*t);
    }
    public static float pulse(float f,float a,float b,float c,float d){
        return ramp(f,a,b)*(1-ramp(f,c,d));
    }
    static float mix(float t,float a,float b){return a+(b-a)*t;}
    private static Arm mix(float t,Arm a,Arm b){
        return new Arm(mix(t,a.out,b.out),mix(t,a.up,b.up),mix(t,a.depth,b.depth),
                mix(t,a.yaw,b.yaw),mix(t,a.lift,b.lift),mix(t,a.wrist,b.wrist));
    }
    private static Key key(Key[] table,float f){
        int left=0,right=table.length-1;
        while(left+1<right){int m=(left+right)>>>1;if(table[m].f<=f)left=m;else right=m;}
        Key a=table[left],b=table[right];
        float t=ramp(f,a.f,b.f);
        return new Key((int)f,mix(t,a.right,b.right),mix(t,a.left,b.left),mix(t,a.turn,b.turn),
                mix(t,a.lean,b.lean),mix(t,a.bank,b.bank),mix(t,a.look,b.look),mix(t,a.thigh,b.thigh),
                mix(t,a.knee,b.knee),mix(t,a.other,b.other),mix(t,a.back,b.back));
    }
    private static Key supporting(Cue shot){
        float f=shot.f;int id=shot.ordinal;
        float hit=hit(shot);
        if(f>=1556 && f<1685 || f>=1798 && f<2548){
            float flutter=(float)cos(id*2.8+f*.44);
            if(shot.role==PIG)return new Key(0,REAR,mix(.5f+.5f*flutter,PUSH,WIDE),-27,-17,
                    12*flutter,11,42+24*flutter,-67,59-36*flutter,-110);
            if(shot.role==BULL)return new Key(0,SPREAD,mix(.5f+.5f*flutter,WIDE,LOW),14,-15,17*flutter,19,
                    9+23*flutter,-58,12-16*flutter,-36);
            if(id==12)return new Key(0,WIDE,OPEN,4,-6,8*flutter,5,49,-75,27,-41);
            return new Key(0,mix(.5f+.5f*flutter,HIGH,WIDE),mix(.5f+.5f*flutter,FALL,COVER),
                    12*flutter,-21,14*flutter,16,42+21*flutter,-77,15-24*flutter,-34);
        }
        if(shot.role==BULL){
            if(f>=75 && f<98){
                float grab=pulse(f,74,81,89,97);
                Arm high=mix(grab,a(-32,49,72,15,64,0),a(-56,6,79,22,83,22));
                Arm low=mix(grab,a(-19,35,84,-28,58,8),a(-61,1,75,-13,61,-21));
                return new Key(0,high,low,11,5+10*grab,-7,4,22,-32,-14,-27);
            }
            if(f>=160&&f<266){
                float t=hit,r=pulse(f,167,173,233,243);
                Arm main=mix(t,a(25,87,22,19,66,-15),a(53,72,23,37,93,-7));
                Arm other=mix(t,a(-48,15,63,-28,71,26),a(42,21,66,33,54,20));
                return new Key(0,main,other,18*r,30*r-12*t,9-t*4,-18-6*t,41*t,-61*t,15,-20);
            }
            if(f>=266&&f<293){
                float curl=pulse(f,275,278,281,284),land=ramp(f,282,285);
                return new Key(0,mix(land,HIGH,LOW),mix(land,HIGH,WIDE),33-38*curl,
                    -24+66*curl+44*land,-5,9*land-35*curl,51+38*curl,-101+30*land,33+57*curl,-61);
            }
            float recoil=pulse(f,87,112,134,183);
            float kick=hit*28;
            return new Key(0,f<81?HIGH:f<102?GUARD_R:OPEN,f<87?HIGH:f<122?GUARD_L:REAR,
                     mix(recoil,19,-30),19-37*recoil-kick,kick*.52f,14*hit,17+kick,-28-kick,18-kick,-21);
        }
        float run=(float)sin((f+id*10)*.39);
        boolean escape=f>=780;
        if(shot.role==PIG&&f>=818&&f<925){
            float skid=ramp(f,854,876),sail=ramp(f,898,918);
            return new Key(0,mix(skid,PUSH,REAR),mix(skid,WIDE,COVER),run*21,-6-17*skid+13*sail,
                -7*skid,8+6*skid,17+run*46-17*sail,-28-28*abs(run),18-run*41,-21-29*abs(run));
        }
        float leap=pulse(f,299+id*3,316+id*3,321+id*3,340+id*3);
        return new Key(0,hit>.2?OPEN:escape?mix((run+1)*.5f,REAR,PUSH):leap>.2?HIGH:f>496?PUSH:GUARD_R,
            hit>.2?FALL:escape?mix((1-run)*.5f,REAR,PUSH):WIDE,16*run,escape?23:9-30*hit,
            8*run+21*hit,hit*17,18+run*37+hit*18,-31-27*abs(run),18-run*37,-23-31*abs(run));
    }
    static final int[] KICKS={174,180,184,190,193,196,199,201,207,211,215,218,220,224,227,230,233,255};
    public static float kickAge(float frame){
        float delta=1000;
        for(int kick:KICKS)if(abs(frame-kick)<abs(delta))delta=frame-kick;
        return delta;
    }
    public static float hit(Cue c){
        if(c.role==BULL){
            if(c.f<159)return pulse(c.f,88,98,112,135);
            if(c.f>250)return pulse(c.f,250,260,283,313);
            float amount=0;
            for(int frame:KICKS)amount=max(amount,pulse(c.f,frame-1.2f,frame,frame+.7f,frame+3.2f));
            return amount;
        }
        if(c.f>=392&&c.f<408)return pulse(c.f,395,396,402,409);
        if(c.f>=430&&c.f<442)return pulse(c.f,431,432,439,442);
        if(c.f>=442&&c.f<456)return pulse(c.f,441,442,448,456);
        float start=c.f<700?325+c.ordinal*13:800+c.ordinal*4;
        return max(pulse(c.f,start,start+6,start+17,start+39),ramp(c.f,2278+c.ordinal*3,2318+c.ordinal*3));
    }
    private static void set(RigModel model,RigPose pose,String bone,float x,float y,float z){
        Integer i=model.indexOf(bone);if(i==null)return;
        float[] r=pose.rot[i];r[0]=x;r[1]=y;r[2]=z;
    }
    private static void hand(RigModel m,RigPose p,RigPins.Pin[] pins,int i,Arm a,
                             WeaponFrame[] frames,boolean[] weapons,float[] progress,float f,boolean axe){
        var index=m.indexOf(pins[i+8].bone());if(index==null)return;
        var pivot=m.bones()[index].pivot;
        float side=pins[i].x()>pins[3].x()?1:-1;
        var origin=new Vector3f(pivot);
        float reach=origin.distance(pins[i].x(),pins[i].y(),pins[i].z());
        var dir=new Vector3f(side*a.out,a.up,-a.depth);
        if(dir.lengthSquared()>.992f)dir.normalize(.995f);
        DrawMotion.aim(m,p,pins,i,origin.fma(reach,dir),1);
        if(weapons!=null && weapons[i]){
            var rot=new Quaternionf().rotationY(-a.yaw*side*RAD).rotateX((a.lift-90)*RAD).rotateY(a.wrist*side*RAD);
            if(axe)rot.rotateY(1.5707963f);
            progress[i]=1;
            frames[i].epic(rot,0);
        }
    }
    static void apply(Mob actor,Cue shot,RigModel m,RigPose p,RigPins.Pin[] pins,
                      WeaponFrame[] frames,boolean[] weapons,float[] progress,Footwork feet){
        feet.reset();
        joints(shot,m,p,pins,frames,weapons,progress);
        if(!FireTheatre.inTake() && shot.role<=TIGER){
            if(!shot.theatre()||!FireTheatre.libraryMode()){
                if(shot.f()>=546)FireLight.sample(actor,shot);
                com.guoman.dimension.client.fx.MartialLibrary.white(actor,shot,false,null,-1);
            }
        }
    }
    static void reflection(RigModel m,RigPose p,RigPins.Pin[] pins,float f){
        // The orbiting doubles hold the open, airborne slice, not the sword pose of the lead.
        joints(new Cue(CAT,0,959+4*(float)cos(f*.37),false),m,p,pins,null,null,null);
    }
    private static void joints(Cue shot,RigModel m,RigPose p,RigPins.Pin[] pins,
                               WeaponFrame[] frames,boolean[] weapons,float[] progress){
        float f=shot.f;
        Key k=shot.role==CAT?key(WHITE,f):shot.role==TIGER?key(BLACK,f):supporting(shot);
        p.reset(m);
        boolean talks=speaking(shot);
        float breath=(float)sin(f*.21f);
        set(m,p,pins[3].bone(),-k.lean+1.9f*breath,k.turn,k.bank);
        set(m,p,pins[2].bone(),k.look+.5f*k.lean,-k.turn*.65f,-k.bank*.42f);
        if(shot.role==CAT && shot.theatre && FireTheatre.inTake() && f>=39 && f<58){
            // Lead with the wrist and look along the log, even though the hips are trailing.
            set(m,p,pins[3].bone(),-8,-7,2);
            set(m,p,pins[2].bone(),51,-3,-45);
            k=new Key(0,a(-46,61,64,9,149,0),a(-26,46,76,-12,76,-14),
                k.turn,k.lean,k.bank,k.look,12,-42,-17,-16);
        }
        if(shot.role==CAT && shot.theatre && FireTheatre.inTake()&&f>=156&&f<220){
            // Counter-rotate the chest and head while the body rolls into a flying kick.
            // Keep the eyes on the contact, without changing the hip or knee constraints.
            float turn=pulse(f,156,164,217,222);
            set(m,p,pins[3].bone(),mix(turn,-k.lean,-9),k.turn,k.bank*.55f);
            set(m,p,pins[2].bone(),mix(turn,k.look+.5f*k.lean,-31),-k.turn*.54f-17*turn,3*turn);
        }
        if(shot.role==CAT&&f>=2135&&f<2162){
            float dive=ramp(f,2146,2155);
            set(m,p,pins[3].bone(),mix(dive,24,-38),k.turn,0);
            set(m,p,pins[2].bone(),mix(dive,17,-19),-k.turn*.5f,0);
        }
        if(shot.role==CAT && shot.theatre && FireTheatre.inTake() && f>=2279 && f<2304){
            float cry=ramp(f,2281,2285);
            set(m,p,pins[3].bone(),9+6*cry,8+6*cry,0);
            set(m,p,pins[2].bone(),6+29*cry,-13,0);
            k=new Key(0,a(38,-77,33,8,-37,3),a(47,-83,19,6,-49,7),
                     k.turn,k.lean,k.bank,k.look,k.thigh,k.knee,k.other,k.back);
        }
        if(talks)set(m,p,"jaw",1f+10f*shot.voice(),0,0);
        for(int i=0;i<2;i++){
            boolean right=pins[i].x()>pins[3].x();
            hand(m,p,pins,i,right?k.right:k.left,frames,weapons,progress,f,shot.role==BULL);
            int j=4+2*i;
            boolean lead=pins[j].x()>pins[3].x();
            float side=lead?1:-1;
            float stance=shot.role==TIGER?17+9*pulse(f,1899,1903,1961,1966):9;
            float hip=lead?k.thigh:k.other;
            if(shot.role==CAT && shot.theatre && FireTheatre.inTake()&&f>=155&&f<266){
                // Contacts are specified in the horizontal plane, before the
                // back lean of the body, so the forward boot never points skyward.
                boolean tight=f>=184&&f<200||f>=220;
                hip-=(tight?65:58)*ramp(f,157,166);
            }
            if(shot.role==CAT&&FireTheatre.inTake()){
                if(f>=392&&f<408)hip-=64;
                if(f>=430&&f<442)hip-=29;
            }
            if(shot.role==CAT){
                float tuck=pulse(f,1847,1850,1861,1867);
                if(tuck>0){
                    // Hold the right knee above the waist through the first three turns.
                    hip=mix(tuck,hip,lead?112:-4);
                    stance=mix(tuck,stance,lead?18:3);
                }
                float straight=pulse(f,2225,2227,2256,2258);
                stance=mix(straight,stance,1);
                float split=pulse(f,1875,1878,1883,1886);
                stance=mix(split,stance,lead?26:31);
                hip=mix(split,hip,lead?16:-2);
                float push=pulse(f,2134,2137,2144,2149);
                hip=mix(push,hip,lead?11:62);
                stance+=push*11;
                float still=pulse(f,2278,2282,2302,2306);
                hip=mix(still,hip,lead?96:-2);
                stance=mix(still,stance,lead?3:1);
            }
            set(m,p,pins[j].bone(),hip,-side*7,side*stance);
            if(!pins[j+1].bone().equals(pins[j].bone())){
                float shin=lead?k.knee:k.back;
                if(shot.role==CAT){
                    shin=mix(pulse(f,1847,1850,1861,1867),shin,lead?-126:-7);
                    shin=mix(pulse(f,2278,2282,2302,2306),shin,lead?-97:-3);
                }
                set(m,p,pins[j+1].bone(),shin,0,-side*4);
            }
        }
    }
    static boolean speaking(Cue c){
        if(c.duelAge>=0)return c.voice()>.017f;
        float f=c.f;
        return switch(c.role){
            case TIGER -> (f>=984&&f<1010||f>=1101&&f<1269||f>=1905&&f<1939);
            case CAT -> f>=568&&f<600||f>=603&&f<675||f>=761&&f<822||f>=1272&&f<1431||
                     f>=1856&&f<1895||f>=2109&&f<2284;
            default -> false;
        };
    }
    static Mood face(Cue c){
        float f=c.f;
        if(c.role==CAT){
            if(speaking(c)&&c.voice()>.10f)return Mood.TALK;
            return f>=548&&f<2350?Mood.CAST:f>=2350?Mood.WEAK:Mood.FIGHT;
        }
        if(c.role==TIGER){
            if(f>=2008&&f<2025||f>=2188&&f<2209||f>=1205&&f<1232)return Mood.SURPRISE;
            if(speaking(c)&&c.voice()>.10f)return Mood.TALK;
            if(f>2175&&f<2265 || f>987&&f<1011 || f>=1256&&f<1262)return Mood.SURPRISE;
            if(f>=2265 || f>1741&&f<1850)return Mood.HURT;
            return f>1899&&f<2176?Mood.GUARD:f>=918?Mood.CAST:Mood.FIGHT;
        }
        return hit(c)>.4f?Mood.HURT:f>=780?Mood.SURPRISE:Mood.FIGHT;
    }
    static boolean empty(Cue c){
        if(c==null || c.role!=CAT)return false;
        return c.f>=578 && c.f<(c.theatre?948:985) && !(c.theatre&&c.f>=782&&c.f<806);
    }
    public static float echo(float f){
        return max(max(pulse(f,949,1018,1090,1100),pulse(f,1257,1280,1335,1348)),
            max(pulse(f,1839,1855,1903,1920),max(pulse(f,2005,2026,2052,2062),pulse(f,2125,2141,2240,2254))));
    }
    public static float lift(Cue c){
        if(c.role!=CAT || !c.theatre)return 0;
        float f=c.f;
        float high=1;
        return .32f*pulse(f,679,731,923,951)+high*(.74f*pulse(f,950,970,1342,1381)+
                2.85f*pulse(f,1788,1850,2073,2120)+3.64f*pulse(f,2108,2178,2220,2290))
                +.64f*pulse(f,2189,2218,2272,2290);
    }
    public static final float ORBIT_Y=-.7853982f, ORBIT_X=.75f;
    public static float distance(float f){return 1.88f*(.33f+.67f*doubles(f));}
    public static int stroke(float f){return ForestShots.cel(f);}
    public static float orbit(float f){return ForestShots.phase(f);}
    public static float doubles(float f){return pulse(f,1042,1055,1080,1096);}
    public static float clearWind(float f){
        return max(pulse(f,553,578,661,726),pulse(f,881,945,1098,1248));
    }
    // Root rotations extracted from the same poses as the frame-by-frame preview.
    // The azimuth is relative to the opponent, never relative to the spectator.
    private static final int[] WARD={1902,0,1917,-4,1922,-25,1926,-51,1932,-26,1936,0,
        1940,15,1945,-13,1949,-44,1954,-14,1958,2,1961,0};
    private static final int[] TURN={572,0,591,0,597,23,607,-72,612,-64,621,3,626,31,634,4,640,-17,
        648,-31,657,10,663,0,667,17,686,0,931,0,950,-48,952,28,955,57,958,40,960,21,964,-58,
        967,-43,969,-34,970,49,973,-41,975,-44,976,-129,978,-15,980,15,982,34,984,7,1018,0};
    private static final int[] TILT={572,0,578,8,583,2,586,-18,591,-17,601,7,611,4,624,3,
        634,-17,640,-14,647,6,661,17,667,-12,686,0,931,0,950,-2,955,14,958,12,962,4,967,-4,
        970,7,973,-6,975,-7,978,14,982,19,984,22,1018,0};
    private static final int[] BANK={572,0,578,1,591,0,597,18,605,-6,616,-4,622,9,627,18,634,6,
        640,-16,646,-11,653,6,663,1,667,2,686,0,931,0,950,8,956,10,962,-15,967,-10,969,-19,
        970,17,973,33,975,43,976,144,978,168,980,202,982,282,984,354,991,360};
    private static float angle(float f,int[] keys){
        for(int i=2;i<keys.length;i+=2)if(f<=keys[i])
            return mix(Math.clamp((f-keys[i-2])/(keys[i]-keys[i-2]),0f,1f),keys[i-1],keys[i+1]);
        return keys[keys.length-1];
    }
    static void place(Cue c,PoseStack ps,float height){
        if(c==null || FireTheatre.inTake())return;
        float f=c.f;
        float spin=0,roll=0,pitch=0;
        if(c.role==CAT){
            spin=360*ramp(f,93,124)+360*ramp(f,342,374)-360*ramp(f,417,456)
                    +360*2*ramp(f,579,683)+360*5*ramp(f,688,925)+360*2*ramp(f,950,1086)
                    +360*2*ramp(f,1261,1343)+360*ramp(f,1842,1903)-360*ramp(f,1989,2056)
                    +360*ramp(f,2128,2182);
            roll=-360*ramp(f,136,164)+360*ramp(f,1870,1930)+360*ramp(f,1995,2060)
                    +180*ramp(f,2216,2240)+180*ramp(f,2288,2339);
            pitch=-63*pulse(f,-1,16,54,66)+28*pulse(f,164,175,249,270);
            if(!c.theatre && f>=548 && f<1255){
                float four=doubles(f);
                spin=angle(f,TURN)+360*ramp(f,686,925)+f*.05f*four;
                pitch=angle(f,TILT)+four*24;
                roll=angle(f,BANK)+four*27;
            }
        }else if(c.role==TIGER){
            roll=11*pulse(f,1167,1201,1228,1255)+360*ramp(f,1760,1853)
                    +26*pulse(f,1978,2000,2032,2063)+360*ramp(f,2270,2390);
            pitch=23*pulse(f,1207,1223,1250,1280)+42*pulse(f,2270,2294,2335,2400);
            if(!c.theatre && f>=1902 && f<1962)spin=angle(f,WARD);
        }else{
            roll=c.role==BULL?(-14*hit(c)-360*ramp(f,259,299)):(c.ordinal%2==0?-1:1)*hit(c)*76;
            if(c.role==PIG)pitch=-57*pulse(f,900,917,957,1000);
        }
        ps.translate(0,height*(.5f+lift(c)/(c.role==CAT?1.95f:2.5f)),0);
        float plane=c.role==CAT&&!c.theatre?43*pulse(f,945,969,984,1018):0;
        if(plane!=0)ps.mulPose(Axis.YP.rotationDegrees(plane));
        ps.mulPose(Axis.ZP.rotationDegrees(roll%360));
        if(plane!=0)ps.mulPose(Axis.YP.rotationDegrees(-plane));
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.mulPose(Axis.YP.rotationDegrees(spin%360));
        ps.translate(0,-height*.5f,0);
    }
}
