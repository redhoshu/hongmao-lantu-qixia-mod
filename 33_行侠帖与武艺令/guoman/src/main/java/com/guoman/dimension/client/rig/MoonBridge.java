package com.guoman.dimension.client.rig;

import net.minecraft.client.renderer.MultiBufferSource;
import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionMoves.*;
import static com.guoman.dimension.client.rig.ScrollProps.*;

/** Drawn on the bridge. The three distant passes and the two distinct binds in front of
 * the pig's shield are separate movements; neither is a circular seven-man dance. */
final class MoonBridge extends ScrollScene {
    MoonBridge(int frame,boolean alt,MultiBufferSource.BufferSource out){super(frame,alt,out);}
    @Override void compose(){
        if(f<95)mosaic();
        else if(f<156)longRainbow();
        else if(f<314)ice();
        else if(f<347)wakePig();
        else if(f<518)launchPair();
        else if(f<636)approach(f<594?RED:ICE);
        else if(f<713)lunar();
        else if(f<893)sign();
        else if(f<925)fireOrb();
        else if(f<983)bind();
        else if(f<1072)spiral();
        else if(f<1116)impact();
        else if(f<1212)drive();
        else if(f<1305)crush();
        else rebound();
    }
    private void mosaic(){
        if(f==94)return;
        for(int pane=0;pane<6;pane++){
            int n=pane+2;
            float cx=(.5f+pane%3)/3f,cy=.166f+.5f*(pane/3);
            float phase=f*.27f+pane*13;
            for(int i=0;i<n;i++){
                float theta=n==2?180*i:phase+i*360f/n,c=cos(theta),s=sin(theta);
                float x=cx+c*(n==2?.099f:.062f),y=cy+.039f*s+.039f+.014f*sin(phase*2+i);
                var a=dive(actor(i),.85f).body(-31*c-42*s,-19,66*c)
                    .reach(true,0,.72f,.63f).meet(cx,cy,.27f);
                place(s>=0,a,x,y,n==2?.132f:.093f,1.31f-.21f*s);
            }
        }
    }
    private void longRainbow(){
        float turn=v(95,18,98,22,105,28,110,13,115,39,121,3,126,-7,131,-15,135,-63,139,-121,145,-179,151,-193,155,-210);
        float arc=t(95,109),back=e(111,126),pivot=e(132,145),foot=pulse(96,101,109,116);
        float ribbon=sin(18*(f-96));
        var a=actor(RED).body(turn-18*pulse(111,115,121,124),-4+19*arc-19*back,
                v(95,18,102,31,108,23,111,0,114,-29,119,-6,124,6,127,1,131,-24,138,-28,143,-11,150,4,155,17))
            .head(6-14*back,-3+5*ribbon-11*foot,-4+10*foot)
            .chest(9-17*foot-15*back,4+8*ribbon,-4*foot)
            .reach(true,v(95,.465f,104,.73f,108,.424f,112,-.71f,115,-.923f,121,-.87f,125,.32f,135,.87f,147,.61f),
                v(95,-.21f,106,.539f,109,.889f,113,.201f,117,.143f,125,-.63f,135,.45f,143,.76f,151,-.07f),.51f)
            .off(33+36*foot+15*back,17+26*arc,32+24*pivot)
            .legs(9+99*foot,25+17*foot,3+33*foot,17+53*foot,21)
            .face(f<143?Mood.BLINK:Mood.FIGHT).air(.42f+.52f*arc,.81f);
        float gx=v(95,.237f,99,.261f,105,.31f,108,.375f,113,.676f,117,.719f,121,.652f,124,.416f,127,.24f,131,.296f,135,.381f,139,.302f,143,.618f,147,.701f,151,.648f,155,.571f);
        float gy=v(95,.514f,99,.564f,105,.478f,109,.552f,111,.337f,119,.562f,124,.774f,127,.926f,131,.745f,135,.517f,139,.24f,145,.336f,149,.627f,155,.617f);
        float angle=v(95,-79,97,-133,99,-232,106,-192,110,-215,113,-290,116,-318,121,-331,125,-464,131,-496,135,-528,139,-574,143,-681,147,-717,151,-711,155,-674);
        spin(a,angle,.087f).steel(.589f,.91f,15*ribbon);
        float fx=v(95,.328f,98,.324f,102,.516f,105,.539f,108,.531f,110,.606f,113,.539f,115,.481f,119,.462f,123,.463f,
                126,.399f,128,.432f,131,.543f,135,.652f,138,.582f,143,.478f,147,.405f,151,.341f,155,.309f);
        float fy=v(95,.074f,98,.084f,102,.438f,107,.412f,110,.372f,113,.581f,119,.639f,122,.631f,125,.773f,
                128,.734f,131,.617f,135,.548f,138,.43f,143,.37f,147,.419f,151,.564f,155,.483f);
        face(a,fx,fy,v(95,1.46f,104,1.245f,112,1.30f,119,1.16f,137,1.14f,155,1.21f));
        light(1.09f,.016f);sweep(gx,gy,.48f,angle);
        pan(.023f*ribbon,.012f*foot);
    }
    private void ice(){
        if(f<199){
            float yes=e(172,181),turn=e(180,194);
            var ice=actor(ICE).body(33-11*turn,-2,3-14*turn)
                .reach(true,.33f-1.161f*e(184,198),-.373f+1.279f*e(178,184),.566f)
                    .off(58+13*yes,52+34*yes,31-12*yes)
                .head(1-24*turn,-12*yes,-7+16*turn)
                .face(f<163?Mood.FRIENDLY:f<179?Mood.TALK:f<184?Mood.FRIENDLY:Mood.BLINK);
            if(f<192)ice.bare();
            else ice.sword(-.07f,.99f,0);
            face(ice,.382f+.069f*turn,.439f+.193f*turn,2.947f+.282f*turn);
            pan(-.26f,.23f);
            return;
        }
        if(f<245){
            float u=e(199,220),s=e(216,234),t=e(222,232);
            float ang=v(199,51,201,17,204,4,208,-27,212,-94,216,-136,221,-138,227,-201,231,-332,239,-356,244,-301);
            var a=actor(ICE).body(v(199,26,207,4,213,-12,224,-85,231,-163,240,-194,244,-241),-11+17*s,27-49*u+16*t)
                .chest(-9+26*u,18-32*s,5)
                .head(-18+28*s,-4,7-13*s)
                .reach(true,-.51f+.96f*u,.51f-.923f*u+.601f*s,.64f)
                .off(f<218?4:57,11+39*arc(212,240),24)
                .legs(17+67*s,42+23*t,-9-13*t,22,14)
                .air(.87f,1).face(f<222?Mood.BLINK:Mood.FIGHT);
            float gx=v(199,.677f,204,.596f,209,.4f,213,.355f,218,.429f,222,.474f,227,.396f,231,.702f,237,.635f,244,.617f);
            float gy=v(199,.396f,203,.615f,209,.806f,215,.692f,222,.524f,229,.637f,234,.58f,244,.425f);
            hand(spin(a,ang,.022f).steel(.57f,.79f,8),gx,gy,1.353f);
            light(1,.019f);sweep(gx,gy,.421f,ang);pan(.04f*s,-.04f);
            return;
        }
        if(f<279){
            float t=e(245,263),s=e(265,277);
            var a=actor(ICE).body(-3-31*t-41*s,-7-31*t,36+18*s)
                .chest(-11,-13,9).head(-11,14,8).off(23+81*t,72,9)
                .right(51,62,11).legs(17,23,-49,18,36).air(.87f,1).face(Mood.BLINK)
                .sword(-.91f,.23f+.71f*s,.16f);
            face(a,.168f+.055f*t+.163f*s,.524f+.109f*t+.364f*s,1.32f);
            pan(.181f,-.141f*s);light(.88f,.013f);
            return;
        }
        float roll=v(279,172,283,102,288,42,291,12,293,32,296,129,299,242,302,329,306,366,311,374,313,353);
        float angle=v(279,-31,283,-127,286,-251,291,-404,296,-624,299,-713,303,-558,307,-581,311,-522,313,-606);
        float pivot=e(298,305);
        var a=actor(ICE).body(-4+45*sin(roll),-8+24*sin(roll*2),roll)
            .head(14,-17,6).chest(-8,13,3)
            .right(74-34*pivot,54+19*pivot,17).off(18+23*pivot,71,18)
            .legs(73-56*pivot,86-69*pivot,11,35,8+15*pivot)
            .face(f<295?Mood.FIGHT:Mood.CAST).air(1.11f,1);
        spin(a,angle,.036f).steel(.56f,.831f,5);
        cast(a,v(279,.391f,283,.366f,291,.483f,295,.42f,300,.382f,307,.431f,313,.372f),
            v(279,.357f,283,.468f,290,.78f,296,.462f,301,.473f,306,.556f,311,.703f),1.29f);
        light(1,.017f);sweep(.436f,.522f,.526f,angle);pan(-.17f,.047f*arc(280,312));
    }
    private void wakePig(){
        float lift=e(329,346);
        var pig=actor(PIG).body(0,-3+6*lift,0).chest(-9+9*lift,1,0).head(-7+17*lift,17*lift,0)
            .reach(true,.31f,-.077f,.824f).reach(false,-.31f,-.071f,.819f).legs(61,71,57,83,30)
            .face(f<332?Mood.BLINK:f<342?Mood.ALERT:Mood.SURPRISE);
        equip(true,pig.pinFace(.451f+.036f*lift,.671f-.12f*lift),.51f,.83f,1.123f,1,MACE,-31);
        pan(.035f,-.16f);
    }
    private void launchPair(){
        if(f<372){
            float close=e(352,356);
            var red=actor(RED).body(-42,0,-8).chest(-19,21,0)
                .head(-2,9,4).reach(true,.461f,.018f,.87f).reach(false,.41f,.01f,.823f)
                .legs(55,75,-19,24,22).face(Mood.FIGHT).sword(-1,.037f,.05f);
            hand(red,.361f+.122f*close,.641f+.048f*close,1.132f+.99f*close);
            var ice=actor(ICE).body(66,-17,-13).head(28,-11,0).right(157,23,5)
                .off(-24,71,8).legs(16,33,-35,19,14).air(1.1f,.88f).sword(.39f,.76f,.08f);
            float x=v(347,.2f,353,-.12f,356,-.11f,365,.09f,371,-.04f);
            rear(ice,x,.08f-.2f*e(367,372),.902f+.12f*close);
            light(.92f,.018f);pan(-.112f*close,.079f);
        }else if(f<396){
            float q=t(372,395);
            var a=launch(actor(ICE),.973f).body(0,6,1).head(31,1,0).right(173,5,3)
                .legs(83-77*q,61-44*q,-36+27*q,12,6).sword(.018f,1,0).air(.99f,.85f);
            cast(a,.47f+.038f*q,v(372,1.39f,375,1.174f,378,.332f,383,-.173f,394,-.189f),1.338f);
            light(.93f,.018f);pan(-.16f,.49f*q);
        }else if(f<424){
            float q=e(396,418);
            var a=actor(RED).body(-38+38*q,4,-19+15*q).chest(-11,14-9*q,0)
                .head(-17+14*q,6,-2).face(Mood.ALERT)
                .reach(true,.82f,.34f+.33f*q,.17f)
                .off(56-98*q,22+24*q,24)
                .legs(23+79*q,46-32*q,-6-21*q,38,19).air(.36f+.41f*q,1)
                .sword(-1,.29f+.51f*q,.03f);
            face(a,.764f-.292f*q,.505f-.078f*q,1.31f);
            light(1,.016f);
        }else if(f<437){
            float t=e(424,436);
            cast(actor(RED).bare().body(85,0,2).legs(12-21*t,16,54,82,9),.425f+.051f*t,-.977f,3.71f);
            hit(.5f,.955f,1.11f,e(426,436));ring(.51f,.93f,.64f*t,t);
        }else if(f<462){
            float rot=(f-437)*35;
            var a=actor(RED).body(rot,-9,5*sin(rot)).head(-2,9,6)
                .right(58,60,25).off(62,42,21)
                .legs(60,79,36,53,16).air(1.25f,1.2f).face(Mood.CAST);
            spin(a,rot+23,.43f*sin(rot)).steel(.48f,.8f,0);
            cast(a,.5f+.124f*cos(rot),v(437,1.65f,441,1.177f,445,.395f,451,.475f,461,.391f),1.16f);
            light(1,.016f);sweep(.516f,.485f,.356f,rot);
        }else if(f<497){
            float t=t(462,496);
            float h=v(462,.106f,473,.133f,480,.157f,484,.233f,487,.443f,490,.719f,493,1.687f,496,2.15f);
            float r=(f-462)*27;
            var a=actor(RED).body(15,-61,r).head(35,14,0).chest(-7,14,0)
                .reach(true,.073f,.87f,.32f).off(-31,31,22)
                .legs(31,67,-19,12,15).air(1,1).face(Mood.FIGHT)
                .sword(.384f*cos(r),.369f*sin(r),1).steel(.47f,1.16f,0);
            cast(a,.44f-.107f*t,.638f-.247f*t,h);
            light(1,.009f+.037f*t*t);hit(.41f,.63f,.134f,.98f*arc(466,489));
            ring(.42f,.606f,t*1.58f,1-e(478,492));sweep(.42f,.583f,.08f+.19f*t,r);
        }else{
            float q=e(497,518);
            var a=launch(actor(RED),.97f).body(-7,14,3).head(32,1,0).right(175,9,6)
                .legs(92-93*q,19,-16,34,13).sword(.051f,1,.13f);
            cast(a,.469f,v(497,1.397f,501,1.18f,504,.42f,509,.103f,515,-.325f,518,-.469f),
                1.27f-.611f*q);
            light(1,.023f);
        }
    }
    private void approach(int role){
        boolean red=role==RED;
        if(f<(red?537:602))return;
        // Each held drawing changes on its own frame. In particular, the two spins
        // pause on the front view and change angle on alternating 2/3 frame beats.
        float angle,x,y,h;
        if(red){
            angle=f<559?0:f<563?67:f<567?105:f<569?180:f<570?229:f<574?277:
                    f<576?360:f<578?426:f<580?554:f<583?627:f<585?720:f<587?786:f<590?914:f<592?987:1080;
            x=v(537,.485f,555,.438f,560,.433f,565,.409f,572,.436f,574,.446f,576,.433f,
                    578,.427f,580,.457f,583,.444f,585,.396f,587,.368f,590,.463f,592,.49f);
            y=v(537,-.117f,551,.077f,558,.143f,563,.176f,568,.237f,573,.231f,574,.337f,
                    576,.427f,578,.465f,580,.456f,583,.384f,585,.508f,587,.644f,590,.701f,592,.562f);
            h=v(537,.023f,550,.173f,558,.264f,563,.296f,568,.312f,573,.353f,
                    574,1.007f,578,1.11f,582,1.134f,583,1.653f,585,2.177f,587,2.436f,590,2.705f,592,3.171f);
        }else{
            angle=f<614?86-86*e(604,614):f<617?0:f<619?63:f<622?160:f<624?271:
                    f<627?360:f<629?423:f<632?520:f<634?631:720;
            x=v(602,.474f,610,.395f,613,.401f,614,.371f,617,.348f,619,.334f,622,.395f,624,.391f,
                    627,.366f,629,.349f,632,.417f,634,.368f);
            y=v(602,-.133f,610,.04f,613,.063f,614,.288f,617,.241f,619,.36f,622,.393f,624,.433f,
                    627,.342f,629,.388f,632,.448f,634,.449f);
            h=v(602,.059f,606,.277f,611,.524f,613,.585f,614,1.427f,618,1.556f,623,1.63f,628,1.79f,633,1.926f,634,3.152f);
        }
        corkscrew(role,angle,x,y,h);
    }
    private void lunar(){
        if(f<661){
            float enter=e(636,656),drag=e(654,661);
            float x=v(636,.678f,640,.663f,644,.537f,648,.414f,652,.268f,655,.177f,658,.148f,660,.159f);
            float hinge=.39f-.104f*drag;
            for(int i=0;i<2;i++){
                float sign=i==ICE?-1:1;
                var a=dive(actor(i),enter).body(-sign*17,-11,sign*(89-13*drag))
                    .head(11,-sign*18,3).reach(true,.17f,.86f,.37f)
                    .off(-33,36,21).legs(41,52,-8,25,16)
                    .meet(.5f+sign*Math.max(0,x-.163f),hinge,.13f);
                cast(a,.5f+x*sign,.389f+.023f*drag,.233f+.043f*enter);
            }
            hit(.5f,hinge,.11f+.103f*drag,.629f*e(651,656));
            light(.84f,.009f);ring(.487f,.401f,.16f+.414f*drag,drag*.426f);
        }else{
            float q=e(661,687),p=e(676,693);
            for(int i=0;i<2;i++){
                int side=(int)((i==RED?1:-1)*(f<670?-1:1));
                float theta=side*(56+19*sin(f*11));
                var a=dive(actor(i),.97f).body(28*side,-4,theta)
                    .reach(true,.28f,.897f,.184f).head(13,11,0)
                    .meet(.486f,.17f+.53f*p,.076f);
                if(f<688)cast(a,.496f+side*(.392f-.305f*q),.595f+.191f*p,1.247f-1.049f*q);
            }
            float y=v(661,.167f,674,.219f,679,.293f,686,.811f,692,1.14f);
            light(.96f,.018f);hit(.495f,y,.313f+.111f*q,.89f);
            beam(.494f,y,.017f+.016f*e(693,712),e(674,685));
            ring(.5f,.175f,.143f+.904f*q,1-q);
        }
    }
    private void sign(){
        beam(.498f,.717f,.036f,.72f*(1-e(722,775)));
        hit(.5f,.354f,.61f,.26f*(1-e(716,751)));
        pan(.025f*e(723,808),e(759,806));
    }
    private void fireOrb(){
        float u=e(893,917);
        var a=actor(PIG).body(179-179*u,-48+9*u,11-12*u).head(18+11*u,6,5)
            .right(-101+201*u,51,21).off(35+70*u,51,29)
            .legs(32,42,8,16,15).face(u>.56f?Mood.CAST:Mood.GUARD).air(.51f,.72f);
        cast(a,.491f,.535f,.831f);
        guard(.487f,.233f+.268f*u,.129f+.403f*u,.51f+.44f*u);
    }
    private void bind(){
        float x=v(925,.524f,930,.504f,937,.486f,942,.469f,946,.521f,956,.473f,969,.453f,977,.438f,980,.522f);
        float y=v(925,.059f,926,.058f,927,.425f,929,.424f,930,.558f,932,.614f,934,.797f,937,.948f,938,.948f,
            939,.588f,941,.578f,942,.483f,943,.467f,944,.233f,945,.202f,946,.069f,948,.058f,949,.424f,951,.424f,
            952,.602f,955,.793f,956,.941f,958,.942f,964,.791f,976,.706f,978,1.079f);
        float side=v(925,.047f,927,.069f,932,.029f,937,0,939,.031f,945,.124f,946,.042f,948,.051f,951,.077f,955,.061f,956,.001f,977,0);
        float twist=e(956,977),dive=e(976,979),lift=1-y;
        for(int i=0;i<2;i++){
            float j=i==ICE?-1:1;
            float hx=.5f+j*v(925,.146f,929,.132f,934,.168f,938,.156f,943,.136f,948,.144f,957,.161f,969,.197f,978,.18f);
            float hy=.476f-.183f*lift+.105f*y-.107f*twist+.101f*dive;
            var a=actor(i).body(-j*(23+11*lift),-8-19*twist-23*dive,-j*(6-9*lift-19*twist+117*dive))
                .chest(-11*twist-9*dive,-j*19,7*j)
                .head(5-13*y+49*dive,7*j,8*j)
                .reach(true,j*.61f,.55f-.988f*y,.529f)
                .off(42-51*twist,32+53*twist,66-41*twist)
                .legs(86-31*twist,58,-42-11*dive,37,34).air(.75f,.68f)
                .face(twist>.3f?Mood.CAST:Mood.FIGHT).steel(.62f,.771f,i*9)
                .meet(x-j*side,y-(y<.25f?.12f:0),.048f);
            if(dive>0)face(a,.493f+j*(.288f-.056f*dive),.225f,1.074f);
            else hand(a,hx,hy-.051f,(i==ICE?1.16f:1.085f)+.114f*twist);
        }
        float crash=arc(923,929)+arc(935,940)+arc(944,950)+arc(954,961)+.92f*twist;
        hit(x,y,.134f,.29f+.981f*crash);
        light(1.274f,.024f+.008f*twist);
    }
    private void spiral(){
        if(f>=1013&&f<1036){
            float a=t(1013,1035);
            for(int i=0;i<2;i++){
                float j=i==ICE?-1:1;
                var l=actor(i).body(-24*j,-38,-16*j).chest(-11,8*j,0).head(37,11*j,0)
                    .reach(true,-.255f,-.66f,.644f).off(-35,22,16)
                    .legs(-15,24,3,16,11).air(.94f,.85f)
                    .face(i==ICE&&a<.11f?Mood.BLINK:Mood.FIGHT)
                    .meet(.58f+j*.078f,1.12f,.378f);
                face(l,.603f+j*(.276f-.025f*a),.201f,1.58f);
            }
            pointOnlyPair();return;
        }
        if(f<987)return;
        float spin=f<1013?(f-993)*18:(f-1036)*21;
        float fall=v(983,-.381f,987,-.102f,992,.32f,1004,.429f,1012,.38f,1036,.31f,1053,.468f,1071,.581f);
        float cx=.527f+.031f*sin(f*8);
        for(int i=0;i<2;i++){
            float angle=spin+i*180,side=cos(angle),front=sin(angle);
            var l=dive(actor(i),.91f).body(-side*35,-26+19*front,180+side*13)
                .head(26,24*side,0).reach(true,.146f,.81f,.47f).air(1.15f,1)
                .meet(cx-.063f+.007f*side,fall+.331f,.074f);
            place(front>=0,l,cx+.041f*side,fall-.225f,.586f,1.326f-.214f*front);
        }
        beam(cx-.063f,fall+.331f,.045f,.89f);light(1.27f,.029f);
        hit(cx-.063f,fall+.306f,.164f,.592f);
    }
    private void pointOnlyPair(){
        hit(.57f,.721f,.334f,.455f);
        light(1.17f,.047f);
    }
    private void impact(){
        float u=e(1075,1086),burst=arc(1080,1101);
        var pig=actor(PIG).head(33,0,0).right(77,61,21).off(78,56,17)
            .body(0,13,0).face(Mood.GUARD).legs(38,37,36,39,27);
        rear(pig,.5f,.971f,.441f);
        guard(.5f,.986f,.331f+.083f*burst,.82f);
        for(int i=0;i<2;i++){
            float s=i==0?-1:1;
            var a=dive(actor(i),1).body(s*21,-27,180-11*s)
                .right(157,8,19).head(16,-3*s,4).meet(.499f,.616f,.083f);
            cast(a,.5f+s*.058f,.171f-.742f*(1-u),.526f);
        }
        hit(.493f,.619f,.192f+.674f*burst,u);
        light(1.41f,.021f);ring(.51f,.62f,.953f*e(1082,1108),burst);
    }
    private void drive(){
        float recoil=arc(1156,1175),rage=e(1161,1172);
        for(int i=0;i<2;i++){
            boolean ice=i==ICE;
            float s=ice?1:-1;
            var l=actor(i).body(17*s,-22-19*rage,180+9*s).chest(-17+8*rage,13*s,0)
                .head(25+13*rage,9*s,5*s)
                .reach(true,.236f,.636f+.252f*rage,.588f)
                .reach(false,-.349f-.105f*rage,-.391f+.7f*rage,.66f)
                .legs(-6-13*rage,11,-12,7,8)
                .air(1.33f,1).face(rage>.54f?Mood.CAST:Mood.FIGHT)
                .meet(.487f+.024f*s,1.028f,.186f);
            face(l,.498f+s*(.151f-.026f*rage),.509f+.027f*rage-.037f*recoil,
                (ice?1.083f:.884f)+.024f*rage);
        }
        light(1.32f,.022f);hit(.49f,1.021f,.343f,.798f+.32f*recoil);
    }
    private void crush(){
        float step=e(1212,1228),press=e(1281,1305),struggle=sin(24*f),q=arc(1241,1269);
        var pig=actor(PIG).body(-12+17*struggle,-29+34*step,-9*struggle)
            .head(33-11*press,13*struggle,-7*struggle).chest(-26*press,11*struggle,4)
            .reach(true,.78f,.53f-.21f*press,.343f)
            .reach(false,-.78f,.59f-.29f*press,.321f)
            .legs(43,61,41,47,36).face(press>.56f?Mood.HURT:Mood.CAST);
        face(pig,.481f+.094f*struggle,.681f+.076f*press,.974f+.179f*step);
        guard(.487f,.75f,.512f+.053f*sin(9*f)-.154f*press,.792f);
        beam(.494f,.348f+.187f*press,.026f+.027f*q,.83f);
        hit(.489f,.249f+.186f*press,.313f+q*.178f,.569f+.154f*press);
    }
    private void rebound(){
        float u=t(1305,1317);
        for(int i=0;i<2;i++){
            float s=i==0?-1:1;
            var a=actor(i).body(23*s,-26-329*u,-92*s+57*s*u)
                .head(-4+26*u,-11*s,0).right(76-77*u,58,15).off(17+31*u,61,26)
                .legs(39,67,16,26,21).air(1,1).face(Mood.SURPRISE)
                .sword(-s*.468f,-1,-.17f);
            cast(a,.5f+s*.247f,.34f-.153f*arc(1305,1317),.83f);
        }
        light(1,.018f);guard(.499f,1.532f,.852f,.973f);
    }
}
