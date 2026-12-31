package com.guoman.dimension.client.rig;

import net.minecraft.client.renderer.MultiBufferSource;
import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionMoves.*;
import static com.guoman.dimension.client.rig.ScrollProps.*;

/** Clouds over Benlei. The eight pieces rise independently and recoil around a clear centre. */
final class FourSeats extends ScrollScene {
    FourSeats(int frame,boolean alt,MultiBufferSource.BufferSource out){super(frame,alt,out);}
    @Override void compose(){
        if(f<2560)summon();
        else if(f<2651)turnAway();
        else if(f<2726)redFlight();
        else if(f<2792)iceFlight();
        else if(f<2840)rainRoll();
        else if(f<2866)violetStep();
        else if(f<2889)iceAgain();
        else if(f<3018)charge();
        else if(f<3040)blades();
        else if(f<3076)formation();
        else if(f<3114)aboveClouds();
        else if(f<3336)pan(e(3191,3271),e(3291,3336));
        else if(f<3365||f>=3433&&f<3462)far();
        else if(f<3510)takeHit();
        else if(f<3604)land();
        else if(f<3703)levitate();
        else if(f<3783)assemble();
        else if(f<3823||f>=3903&&f<3944||f>=4089&&f<4150)hold();
        else if(f<3859||f>=4003&&f<4058)press();
        else if(f<3903||f>=4058&&f<4089)counter();
        else if(f<4003)forest();
        else if(f<4171)crack();
        else explode();
    }
    private void summon(){
        float a=v(2504,-46,2511,-37,2518,-9,2527,3,2534,64,2540,57,2544,41,2550,14,2559,-7);
        float s=sin(a),d=e(2504,2524)-e(2535,2551),fold=e(2543,2555),w=arc(2526,2549);
        soldiers(4,true,.356f,.814f,.17f,.216f,.7f,0);
        var l=actor(YOUNG).body(a,-24+31*d,8*sin(a)).head(18-33*d,11,-6*s)
              .chest(-5,22*s,2).reach(true,.612f-.936f*w+.183f*d,.528f*d+.138f,.624f+.23f*fold)
              .reach(false,-.347f-.232f*w-.364f*fold,-.491f+.68f*d+.527f*fold,.612f+.143f*fold)
              .legs(54-37*d,51-31*d,23,37-16*d,29).air(1.11f,.96f).face(f<2544?Mood.FIGHT:Mood.CAST);
        float x=.423f+.051f*d+.139f*w;
        face(l,x,.568f-.316f*d-.055f*fold,1.164f-.174f*d);
        guard(x,.767f-.291f*d,.43f-.273f*fold,.17f+.15f*d+.43f*fold);
        if(f>=2525&&f<=2545)sweep(.468f,.402f,.519f,-21*(f-2525));
        hit(.511f,.682f,.241f,fold*.687f);
    }
    private void turnAway(){
        float x=v(2560,.796f,2565,.471f,2577,.344f,2583,.462f,2585,.719f,2592,.375f,
            2597,.331f,2608,.311f,2625,.323f,2626,.556f,2632,.497f,2642,.419f,2649,-.521f);
        float y=v(2560,.541f,2564,.421f,2571,.459f,2579,.215f,2585,.031f,2593,.434f,2604,.416f,
            2624,.422f,2629,.696f,2637,.498f,2644,.186f,2650,-.33f);
        float power=e(2585,2596),lift=e(2630,2647),swerve=v(2560,34,2566,-6,2575,-34,2582,28,2586,38,2594,-26,2610,-14,2628,19,2645,4);
        float recoil=arc(2570,2585);
        float h=v(2560,2.59f,2572,2.169f,2586,2.257f,2594,2.487f,2604,3.576f,2625,3.837f,
             2626,3.151f,2635,3.376f,2645,2.496f,2650,1.7f);
        var l=actor(RED).body(swerve,7-16*lift,-7-8*recoil+11*lift)
            .head(-3+6*recoil-4*lift,2,-2).chest(3+6*recoil,-3,0)
            .right(13-34*recoil,63,8).off(11+31*recoil,69,21)
            .legs(16+61*lift,22+36*lift,-28,34,9).air(.63f,.79f)
            .face(f<2574?Mood.ALERT:f<2579?Mood.SURPRISE:f<2585?Mood.BLINK:
                 f<2625?Mood.TALK:f<2634?Mood.FIGHT:Mood.CAST);
        if(f<2642)l.bare();else l.sword(1,.476f,.058f);
        face(l,x,y,h);
        pan(.34f*recoil,-.217f*power);
    }
    private void redFlight(){
        float y=v(2651,1.49f,2657,1.239f,2661,.786f,2668,.604f,2677,.491f,2689,.461f,
                2691,.442f,2698,.451f,2708,.497f,2725,.528f);
        float a=v(2651,-52,2664,21,2668,36,2674,42,2681,63,2687,36,2692,31,2704,199,2713,346,2725,366);
        float b=v(2657,86,2666,67,2671,-21,2675,-179,2682,-320,2687,-393,2693,-337,2708,-178,2725,-181);
        float s=sin(a);
        var l=actor(RED).body(a,-4+18*s,7*s).head(3-8*s,-15*s,4)
            .chest(6,23*s,-2).right(17+58*s,68+13*cos(a),11)
            .off(15-34*s,69,11).legs(79+15*s,88,-19,9+12*s,16)
            .face(Mood.FIGHT).air(1.19f,1.03f);
        float x=.465f+.06f*sin(8*(f-2656));
        cast(spin(l,b,-.22f*s).steel(.64f,.97f,11),x,y,.618f-.142f*e(2696,2713));
        light(.99f,.012f);
        float w=e(2687,2695);
        sweep(.476f,.301f,.411f-.173f*w,b);
        hit(x,.233f+.201f*w,.296f+.396f*w,.35f+.83f*w);
    }
    private void iceFlight(){
        float r=v(2726,34,2735,22,2741,11,2750,0,2762,26,2768,91,2771,146,2774,213,2779,280,2786,352,2791,369);
        float x=v(2726,.478f,2747,.49f,2756,.458f,2767,.475f,2778,.608f,2787,.566f,2791,.481f);
        float y=v(2726,.738f,2730,.236f,2737,-.181f,2746,-.222f,2753,.211f,2758,.411f,2762,.515f,2767,.299f,
            2771,.056f,2774,.134f,2782,.674f,2789,.474f);
        float h=v(2726,.984f,2739,.47f,2749,.254f,2758,.34f,2768,.676f,2778,.718f,2791,.887f);
        float b=v(2726,-123,2747,-171,2757,-179,2766,-156,2773,-205,2780,-259,2787,-301,2791,-361);
        float u=e(2743,2756)-e(2758,2767);
        var l=actor(ICE).body(r,-68*u-16*e(2771,2777),-16*sin(r)).head(28+17*u,-7,4)
            .right(65-46*u,43+41*u,11).off(-16,42+41*u,6).legs(56-39*u,41,-19,9,11)
            .face(Mood.FIGHT).air(1.37f,1.15f);
        cast(spin(l,b,.071f).steel(.77f,.928f,3),x,y,h);
        light(1,.013f);pan(.09f*e(2757,2774),.37f*t(2726,2749));
    }
    private void rainRoll(){
        // A tumble through the lens: cape first, look over the shoulder, flip over the hat,
        // then the muzzle again. Keep the silhouette and crown centred while the eyes are hidden.
        float sky=e(2802,2807)-e(2819,2823), back=e(2826,2829)-e(2831,2834);
        float yaw=v(2792,148,2796,161,2799,-63,2801,-33,2803,-9,2806,0,2812,0,2819,0,
            2823,-5,2826,-16,2829,-161,2831,-193,2834,-353,2839,-386);
        float r=v(2792,-31,2796,-28,2799,-22,2802,-26,2804,-4,2806,2,2809,0,
            2810,-88,2812,-132,2814,-183,2816,-271,2818,-272,2820,-333,
            2822,-319,2825,-342,2828,-365,2830,-369,2835,-342,2839,-360);
        float bend=v(2792,19,2798,-23,2801,-37,2804,-56,2806,-87,2814,-82,2819,-83,2823,-42,
            2826,-34,2829,-9,2832,-14,2835,-24,2839,-45);
        float twist=arc(2796,2831);
        var l=actor(RAIN).body(yaw,bend,r).head((18-9*back)*(1-sky),-7+7*sky,2)
            .chest(-9+9*sky,7-6*sky,4-4*sky).right(66+51*twist,61+19*sky,21)
            .off(-38,69,24).legs(92*twist-19,32+42*twist,-24,26+44*twist,12)
            .face(Mood.FIGHT).air(1.47f,1.2f);
        float x=v(2792,.994f,2797,.938f,2799,.837f,2802,.433f,2804,.407f,2807,.609f,
            2810,.671f,2814,.497f,2817,.493f,2820,.437f,2824,.602f,2827,.384f,
            2829,.365f,2831,.461f,2834,.427f,2837,.457f,2839,.514f);
        float y=v(2792,.231f,2797,.534f,2799,.571f,2802,.489f,2804,.291f,2807,.447f,2813,.493f,
            2820,.448f,2823,.491f,2827,.369f,2831,.314f,2836,.599f,2839,.596f);
        float h=v(2792,1.68f,2801,1.33f,2807,1.198f,2816,1.439f,2826,1.733f,2830,1.962f,2836,1.927f,2839,1.407f);
        spin(l,126+r,.312f);
        if(sky>.49f||back>.41f||f<2799)cast(l,x,y,h);
        else face(l,x,y,h);
        sweep(.541f,.476f,.682f,r);light(.952f,.018f);
    }
    private void violetStep(){
        float t=t(2840,2866);
        float r=v(2840,14,2843,42,2847,122,2851,224,2856,309,2861,451,2865,587);
        var a=actor(PURPLE).body(-55+69*sin(r),-64-16*cos(r),r)
            .head(31+21*cos(r),5,0).chest(-7,22*sin(r),6)
            .right(43,72,8).off(6,71,7)
            .legs(15,38,-14,23,9).face(Mood.FIGHT).air(1.23f,1.06f);
        float x=.488f+.127f*sin(r),y=.364f-.118f*cos(r);
        face(spin(a,r-34,.08f),x,y,.813f+.22f*t);
        light(.96f,.013f);sweep(.48f,.394f,.379f,r-40);
    }
    private void iceAgain(){
        float u=t(2866,2888);
        var l=actor(ICE).body(4+84*u,4,-7).head(27,11,0).right(168,12,11)
            .off(-38,33,12).legs(96-109*u,49-31*u,-31+26*u,15,12)
            .sword(.033f,1,.03f).air(1.09f,1).face(Mood.FIGHT);
        cast(l,.492f+.046f*u,v(2866,1.061f,2871,.514f,2881,.011f,2888,-.504f),.997f);
        light(1,.019f);pan(0,.48f*u);
    }
    private void charge(){
        if(f<2928){
            float u=t(2889,2927);
            float r=f<2913?112-741*u:f<2915?-378:f<2918?-431:f<2920?-493:f<2923?-547:f<2925?-635:-681;
            corkscrew(PURPLE,r,.447f+.061f*u,v(2889,.286f,2901,.382f,2910,.471f,2922,.594f,2927,.517f),
                    v(2889,.167f,2910,.505f,2918,1.051f,2920,1.48f,2923,2.189f,2925,3.27f));
        }else if(f<2961){
            float r=f<2932?174:f<2934?218:f<2936?270:f<2938?313:f<2941?360:
                    f<2943?450:f<2945?540:f<2947?630:f<2950?720:f<2952?810:f<2954?900:f<2956?990:f<2959?1080:1170;
            float h=v(2928,.521f,2934,.837f,2938,1.031f,2943,1.134f,2945,1.431f,2947,1.717f,
                    2950,1.989f,2952,2.41f,2954,3.075f,2956,3.611f,2959,3.88f);
            float x=v(2928,.453f,2934,.437f,2938,.448f,2941,.472f,2943,.461f,2945,.402f,2947,.443f,
                    2950,.48f,2952,.451f,2954,.366f,2956,.406f,2959,.437f);
            float y=v(2928,.184f,2934,.192f,2938,.279f,2941,.281f,2943,.231f,2945,.299f,2947,.423f,
                    2950,.424f,2952,.335f,2954,.367f,2956,.588f,2959,.396f);
            corkscrew(RAIN,r,x,y,h);
        }else if(f<2988){
            float r=f<2977?e(2961,2977)*224:f<2980?308:f<2982?360:f<2983?411:f<2986?448:558;
            corkscrew(RED,r,.41f+.061f*e(2972,2986),.683f-.076f*e(2969,2984)-.321f*e(2985,2986),
                    v(2961,.019f,2971,.063f,2980,.301f,2982,.429f,2983,.971f,2985,1.118f,2986,2.337f));
        }else{
            float angle=f<2997?94-93*e(2988,2997):f<3000?0:f<3001?63:f<3004?160:
                    f<3006?270:f<3009?360:f<3011?423:f<3013?520:f<3016?631:720;
            float h=v(2988,.136f,2992,.582f,2996,.594f,2997,1.382f,3003,1.504f,3008,1.623f,3015,1.861f,3016,3.104f);
            float cx=v(2988,.346f,2996,.432f,2997,.43f,3002,.411f,3009,.42f,3013,.448f,3016,.346f);
            float cy=v(2988,.003f,2992,.079f,2996,.078f,2997,.303f,3000,.194f,3001,.259f,3005,.277f,3008,.339f,3012,.368f,3016,.387f);
            corkscrew(ICE,angle,cx,cy,h);
        }
    }
    private void blades(){
        float u=e(3018,3026),y=v(3018,.694f,3022,.62f,3027,.43f,3034,-.02f,3039,-.53f);
        float x=.424f+.035f*u;
        if(f<3033){
            pointOnly(4,x,y,3018,3026);
            return;
        }
        for(int i=0;i<4;i++){
            float s=i==ICE?-1:i==RED?1:.27f;
            float side=i==RAIN?-1:s;
            var l=dive(actor(i),1).body(-11*side,-23,51*side).head(11,18*s,-6).meet(x,y,.089f);
            float hy=i==ICE||i==RED?.842f:1.23f;
            face(l,.445f+s*.393f,hy-.11f*e(3034,3039),1.056f);
        }
        light(1.13f,.04f);hit(x,y,.502f,1.08f);
    }
    private void formation(){
        float z=e(3046,3068);
        float y=v(3040,.45f,3049,.438f,3055,.274f,3066,.682f,3071,1.031f,3076,1.65f);
        float x=.501f-.033f*z;
        float close=e(3040,3046),r=v(3040,28,3047,10,3053,-36,3059,-80,3065,-166,3070,-243,3076,-314);
        int[] ids={RED,PURPLE,ICE,RAIN};
        for(int i=0;i<4;i++){
            float side=cos(r+90*i),d=sin(r+90*i);
            float size=(.367f-.199f*z)*(1+.18f*d);
            var a=dive(actor(ids[i]),1).body(-27*side-15*d,-29,side*(82-42*z))
                .head(14,11*side,2).reach(true,.091f,.86f,.42f)
                .off(-31,53,19).legs(26,54,-11,21,16).air(1.267f,.96f);
            float dist=.427f-.17f*close-.173f*z;
            float dx=x+side*dist,dy=y+d*dist*.33f+.046f+.163f*z;
            a.meet(x+.256f*side*(1-close),y+.196f*d*(1-close),.137f+.036f*d);
            place(d>=0,a,dx,dy,size,1.3f-.211f*d);
        }
        light(1.042f,.011f);hit(x,y,.168f+.051f*z,.211f+close*.866f);
        ring(x,y-.069f*z,.16f+.883f*e(3047,3059),pulse(3045,3048,3056,3065));
        beam(x,y,.012f+.017f*z,e(3053,3060));
    }
    private void aboveClouds(){
        float u=e(3076,3094),w=e(3096,3114);
        beam(.463f,v(3076,1.19f,3086,.538f,3090,.51f,3098,1.09f),.013f+.036f*w,.847f);
        hit(.476f,.513f,.25f+.391f*u,arc(3081,3098));
    }
    private UnionActor young(float resist){
        return actor(YOUNG).body(14+11*resist,-8+22*resist,-8+7*resist).chest(-11,-6*resist,3)
           .head(21,-11,0).reach(true,.417f,.423f+.128f*resist,.718f)
           .reach(false,-.415f,.377f+.193f*resist,.708f)
           .legs(37+11*resist,59,17,48,36).face(Mood.CAST).air(1.22f,1.08f);
    }
    private void far(){
        float push=e(3336,3357),close=e(3433,3462);
        if(f<3365){
            rear(young(.1f),.131f,.944f,.131f);
            guard(.127f,.871f,.124f,.621f*push);
            beam(.756f-.107f*push,.011f+.138f*push,.007f,.68f);
        }else{
            for(int i=0;i<4;i++){
                float s=cos(90*i+4*f),w=sin(90*i+4*f);
                var a=dive(actor(i),.891f).body(-15+21*w,-27,91+37*s).meet(.652f,.169f,.172f);
                rear(a,.676f+s*.031f,.129f+w*.043f,.061f);
            }
            rear(young(close),.142f+.071f*close,.92f-.232f*close,.129f+.069f*close);
            float x=.399f+.124f*close,y=.521f-.143f*close;
            guard(.211f+.063f*close,.716f-.14f*close,.187f,.633f);
            hit(x,y,.29f,.806f);
            beam(x,y,.013f,.876f);
        }
    }
    private void takeHit(){
        if(f<3387){
            float u=t(3365,3387),r=337+404*u;
            var a=actor(YOUNG).body(r,-9,19-24*u).head(19,23,4)
                .right(149-109*u,41,29).off(33+83*u,43,9)
                .legs(76-58*u,53,-36,27,18+23*u).air(1.65f,1.34f).face(Mood.CAST);
            cast(a,.352f+.123f*u,.294f+.438f*u,.998f);
            guard(.401f,.467f,.514f,.562f);sweep(.39f,.532f,.486f,r);
            return;
        }
        if(f<3405){
            float u=e(3391,3405),rise=e(3387,3395);
            var a=young(u).chest(-41+37*rise,5,1).head(13-21*(1-rise),4,0)
                .right(11+68*rise,53,23).off(41+49*rise,46,12);
            face(a,.434f,.551f-.173f*rise,.947f+.317f*rise);
            guard(.406f,.584f,.511f,.46f);
            beam(1.12f-.572f*u,-.01f+.517f*u,.057f+.099f*u,u);
            hit(.476f,.531f,.149f,.48f+u*.44f);
        }else if(f<3433){
            float u=e(3405,3433);
            var a=young(u).body(32,-11,13-39*u).head(32,-4,0)
                .reach(true,.172f,.479f,.817f).reach(false,-.29f,.322f,.806f);
            face(a,.29f+.189f*u,.464f+.081f*u,1.537f);
            beam(.46f,.589f,.033f+.027f*u,.983f);
            guard(.44f,.53f,.369f,.759f);
            hit(.516f,.426f,.446f,.864f);
        }else if(f<3487){
            float u=e(3462,3487);
            face(young(1).body(-3,11,7*sin(f*29)).head(9*u,11*sin(24*f),0),
                .474f+.059f*sin(f*27),.45f,1.54f+.67f*u);
            guard(.464f,.536f,.611f,.81f);hit(.479f,.473f,.58f,.952f);
        }else{
            float u=e(3487,3509);
            var a=young(1-u).body(17,-19-117*u,16*u).chest(-36*u,22,6)
                .head(-17-14*u,9,4).right(27+53*u,31,17).off(28+63*u,50,28).air(1.47f,1.1f);
            cast(a,.402f+.061f*u,.487f+.244f*u,.921f+.124f*u);
            hit(.471f,.418f,1.182f,1.37f*(1-u));
            prop(true,IRON,.674f,.887f,1.154f,.719f,9,1,-26);
        }
    }
    private void land(){
        if(f<3540){
            float u=t(3510,3540);
            float r=v(3510,279,3516,201,3524,82,3534,7,3539,0);
            var a=actor(YOUNG).body(-27+27*u,r,9).chest(-34,24,0)
                .head(11,17,0).off(3,71,11).right(24,44,6)
                .legs(42,39,-21,14,23).face(Mood.HURT).air(1.27f,1.29f);
            cast(a,.443f-.12f*u,v(3510,.618f,3515,.072f,3523,-.165f,3530,.02f,3539,.559f),
                v(3510,3.74f,3519,1.356f,3525,.817f,3539,.48f));
            prop(false,IRON,.712f,.777f,.941f,1.66f,12,7,-25);
        }else if(f<3551){
            float u=e(3540,3548);
            cast(young(1-u).body(11,-41+31*u,4).chest(-32+17*u,16,7)
                .right(-51,67,21).off(-28,54,13),.399f,.492f+.236f*u,.599f);
            prop(true,IRON,.702f,.958f,.693f,1.14f,-9,14,-56);
            shatter(24,3539,3558,.404f,.943f,.572f,ROCK);
            ring(.398f,.972f,.769f*u,.81f);
        }else if(f<3566){
            float u=t(3551,3566);
            cast(actor(YOUNG).body(-51,-2,3).legs(19-21*u,16,41,63,14),
               .629f,-1.064f+.24f*u,3.828f);
            shatter(12,3551,3577,.361f,.944f,.762f,ROCK);
            hit(.27f,.717f,.319f,.72f);
        }else{
            float u=e(3566,3583);
            var a=actor(YOUNG).body(0,-21+22*u,4).chest(-21+18*u,6,0)
                .head(-26+39*u,6,0).face(u<.48f?Mood.BLINK:Mood.FIGHT);
            face(a,.487f,.96f-.442f*u,2.878f+.406f*e(3586,3604));
        }
    }
    private void levitate(){
        if(f<3653){
            float up=e(3610,3651);
            for(int i=0;i<5;i++){
                float a=i*79,u=e(3606+6*i,3637+4*i);
                float x=.411f+.431f*cos(a);
                prop(i%2==0,CENSER,x,.556f-.812f*u,.381f+.17f*cos(a),1.241f-.271f*cos(a),15*u,21,-21*u);
            }
            prop(true,LOG,.873f,.901f-up*1.42f,.991f,.79f,71,61,-35-51*up);
            prop(true,ROCK,.221f,.931f-up*.49f,.349f,.716f,42*up,11,37*up);
            guard(.541f,.899f,.722f,.327f);
        }else{
            float u=e(3653,3703);
            prop(false,CENSER,-.128f,.279f-.253f*u,1.166f,1.213f,0,-11,17);
            prop(false,CENSER,.947f,.541f-.993f*u,.691f,1.247f,5,9,-7-51*u);
            prop(true,IRON,.532f,.941f-.615f*u,.648f,.884f,0,9,28+137*u);
            prop(true,LOG,.773f,1.211f-.594f*u,1.695f,.94f,6,13,-55-21*u);
            shatter(14,3653,3731,.447f,.974f,.889f,ROCK);
            pan(.183f*u,.171f*u);
        }
    }
    private void net(boolean close,float centerX,float centerY,float spread,float h,float progress,float pulse,float blow){
        // Eight corners of the nine-cell formation, never stack a vessel in the open centre.
        for(int k=0;k<9;k++){
            if(k==4)continue;
            int col=k%3-1,row=k/3-1;
            float x=centerX+col*spread,y=centerY+row*spread*1.715f;
            float s=sin(k*119+f*1.23f);
            x+=.056f*s*(1-progress)+col*spread*blow*(.968f+.286f*s);
            y+=(1-progress)*(.135f*s-.23f)+row*spread*blow*(1.98f+.52f*s);
            y+=.042f*h*sin(f*13.4f+43*k)+pulse*(.04f*row*s);
            float rot=16*(1-progress)*s+blow*(121+93*s);
            prop(close&&row==1,CENSER,x,y,h*(1+.113f*row+.034f*s+.177f*blow),1.571f-.152f*row+.039f*s,
                8-23*pulse*s+137*blow*s,-6+5*s+201*blow,rot);
        }
    }
    private void assemble(){
        float u=e(3703,3756),s=arc(3736,3746);
        cast(young(u).body(6,-8,0).right(85,48+26*u,14)
                .off(83,51+26*u,14),.494f,.736f-.161f*u,.389f);
        net(true,.481f,.549f,.229f,.276f,u,s,0);
        prop(true,LOG,.824f,.982f+.637f*u,1.567f,.884f,25,11,-69);
        prop(true,ROCK,.689f,.32f-.472f*u,.162f,.746f,15*u,67*u,-32*u);
        guard(.492f,.471f,.439f+.078f*u,.56f+.196f*s);
        ring(.491f,.531f,.578f*u,.617f);
    }
    private void hold(){
        float s=sin(24*f)*.011f,b=e(4089,4131),fly=e(4130,4149);
        float x=.477f+s*b,y=.475f-.046f*b;
        float tightening=.37f*arc(3783,3823)+.36f*arc(3903,3944);
        net(false,x,y,.146f+.022f*b,.139f+.012f*b,1,b*.57f,fly*2.21f);
        rear(young(.4f).body(134,17,0),.097f,.928f,.148f);
        beam(x+.061f,y-.079f,.014f+.01f*b,.797f+fly*.197f);
        guard(x,y,.383f+.053f*fly,.457f+tightening);
        hit(x+.053f,y-.11f,.184f+.621f*fly,.326f+.99f*fly);
        if(f>=4089){
            shatter(21,4086,4145,x,y,.982f,0);
            for(int k=0;k<4;k++){
                float r=t(4089+k*8,4106+k*11);
                if(r<1&&r>0)prop(true,LOG,1.237f-1.479f*r,.051f+.21f*k,.661f,.863f,21,46,-72-31*r);
            }
        }
    }
    private void press(){
        int first=f<4003?3823:4003;
        float u=e(first,first+16),r=e(first+18,first+36),w=e(4033,4054);
        float lean=sin(f*24),hit=arc(first,first+18);
        var a=actor(YOUNG).body(-4-34*w,6-26*hit+15*r,-6+3*lean)
            .chest(-17*hit+6*r,7+21*w,4*lean)
            .head(-23*hit+18*r,7-18*w,8*lean)
            .reach(true,.41f-.188f*w,.06f+.183f*r,.831f+.079f*u)
            .reach(false,-.42f+.39f*w,.03f+.16f*r,.899f)
            .legs(21,33,-27,14,23)
            .air(.972f,1.27f).face(f<first+26?Mood.FIGHT:Mood.CAST);
        face(a,.527f-.118f*w,.337f+.167f*u+.117f*hit-.137f*r,1.517f-.211f*w);
        for(int i=0;i<4;i++){
            float dx=i/2==0?-.49f:.49f;
            float y=.41f*(i%2);
            prop(true,i%2==0?LOG:ROCK,.5f+dx+.143f*cos(f*7+95*i),y+.359f*sin(f*19+i*58),
                .438f+.084f*lean,.525f,11,f+35*i,f*13+i*72);
        }
        guard(.482f,.867f,.591f,.473f);
        hit(.499f,.809f,.371f,.421f+.374f*w);
    }
    private void counter(){
        float u=f<4003?e(3862,3903):e(4058,4089);
        int[] seats={RED,PURPLE,RAIN,ICE};
        for(int i=0;i<4;i++){
            float k=sin(f*26+71*i);
            float side=i<2?-1:1;
            float x=.109f+i*.258f+.021f*k;
            float y=.382f+(i==1||i==2?-.041f:.084f)+.052f*k+.053f*u;
            var a=actor(seats[i]).body(-22*side,-27-11*u,side*(13+6*k))
                .head(13,11*side,7*k).chest(-11-21*u,-6*side,5*k)
                .reach(true,.238f*side,-.314f-.236f*u,.763f)
                .off(-43,43,13).legs(28,43,-26,11,24).air(1.238f,1)
                .face(u>.61f?Mood.BLINK:Mood.CAST)
                .meet(.488f+.017f*side,1.152f,.146f);
            place(i==0||i==3,a.pinFace(x,y),x,y,.933f+.04f*k,1.147f+.061f*i);
        }
        light(1.211f,.026f);
        hit(.467f,1.156f,.601f,.837f+u*.271f);
    }
    private void forest(){
        float u=e(3944,3998);
        pan(.69f-.986f*u,0);
        for(int j=0;j<5;j++){
            float g=t(3943+j*6,3965+j*7);
            if(g>.01f&&g<1)prop(true,j%2==0?LOG:BRANCH,1.26f-1.75f*g,.14f+.183f*j,
                .693f,.644f,11+31*g,167*g,37+164*g);
        }
        hit(.203f,.789f,.761f,.638f*u);
    }
    private void crack(){
        float u=t(4150,4170);
        var a=actor(YOUNG).body(-21+47*u,9+52*u,-6+57*u)
            .head(5+9*u,8,4).right(137,43,13).off(149,63,12)
            .legs(61,83,-16,13,33).face(Mood.HURT).air(1.35f,1.32f);
        cast(a,.503f-.221f*u,.461f+.11f*u,.581f);
        shatter(33,4142,4182,.593f,.42f,1.751f,CENSER);
        guard(.399f,.564f,.491f,.586f);
        hit(.592f,.431f,.627f,.864f);
        ring(.406f,.584f,.422f+.399f*u,.942f);
    }
    private void explode(){
        if(f<4244){
            float rise=e(4171,4189);
            if(f<4209)for(int i=0;i<4;i++){
                float u=t(4173+2*i,4201+2*i);
                float arc=sin(185*u);
                cast(dive(actor(i),1).body(-151+64*i,-41,18*i)
                    .sword(-.37f,.891f,.121f),.476f+.048f*cos(i*91+123*u),.447f-.552f*u+.083f*sin(i*101)-.046f*arc,.072f);
            }
            // The debris starts at the fault, spreads horizontally, then flies at the camera.
            for(int i=0;i<86;i++){
                float a=i*137.5078f,z=.5f+.5f*sin(i*163.2f);
                float u=t(4191+i%16,4239+i%13),speed=sin(86*u);
                if(u<=0)continue;
                float spread=.073f+.927f*(.5f+.5f*sin(i*93.71f+12.3f));
                float x=.465f+cos(a)*(.055f+.513f*speed)*(.201f+.933f*spread);
                float y=.486f+sin(a)*(.021f+.54f*u)*(.17f+.71f*spread)+.087f*speed;
                float h=(.023f+.063f*z)*(.572f+u*1.336f);
                prop(z>.43f,i%9==0?BRANCH:i%7==0?LOG:ROCK,x,y,h,1.88f-z,38*i+234*u,a-176*u,232*u+i*73);
            }
            if(f>=4234)prop(true,CENSER,.537f,.62f+.126f*e(4234,4243),.077f+.711f*e(4234,4243),
                .616f,11,13,9-13*t(4234,4243));
            if(f<4212){
                float u=e(4171,4196);
                hit(.51f,.373f,.164f+.342f*u,1.26f*(1-e(4191,4212)));
                ring(.5f,.412f,.533f*rise,.63f*(1-e(4185,4206)));
            }
        }else if(f<4258){
            float x=v(4244,.397f,4246,.337f,4248,.316f,4249,.692f,4252,.429f,4257,.521f);
            float y=v(4244,.617f,4247,.706f,4248,.811f,4249,.444f,4252,.459f,4257,.427f);
            float roll=v(4244,126,4246,161,4248,182,4249,269,4251,277,4252,345,4257,358);
            float h=v(4244,.716f,4246,1.118f,4248,1.562f,4249,3.218f,4251,3.613f,4252,5.165f,4257,6.065f);
            var a=actor(SCOUT).stunned().body(-2,3,roll).chest(0,0,0)
                .head(0,1,0).right(-19,82,13).off(22,83,16).legs(17,41,48,17,35).face(Mood.HURT);
            face(a,x,y,h);
            if(f<=4247)shatter(17,4230,4247,.537f,.673f,1.361f,ROCK);
        }else if(f<4287){
            float u=t(4258,4286);
            for(int i=0;i<7;i++){
                float v=t(4255+3*i,4271+3*i);
                float g=(i%2==0?-1:1);
                prop(i%2==0,CENSER,.532f+(.391f+.078f*cos(107*i))*g*(1-.52f*u),
                    .62f+.441f*sin(107*i)+.213f*u,.296f+1.416f*v,1.414f-.461f*v,
                    123*v+i*67,178*v+17*i,34*i+122*v);
            }
            if(f>4264){
                var a=actor(GUARD).body(39,43,-27).off(83,32,21).right(11,19,66).face(Mood.HURT);
                rear(a,.397f,1.066f,.941f);
            }
            hit(.502f,.321f,.661f,.821f*(1-u));
        }else{
            float v=t(4287,4289);
            rear(actor(GUARD).body(116,-16,57).right(67,43,22).legs(43,33,-12,46,28)
                .face(Mood.HURT),.447f,.524f,1.436f);
            prop(true,STAR,.099f+.592f*v,.363f+.282f*v,1.963f-1.528f*v,.75f,27,9,f*51);
            prop(false,LOG,.137f,.63f,1.407f,1.74f,39,38,58);
        }
    }
}
