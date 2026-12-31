package com.guoman.dimension.client.rig;

import net.minecraft.client.renderer.MultiBufferSource;
import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionMoves.*;
import static com.guoman.dimension.client.rig.ScrollProps.*;

/** Night on the precipice. The tiger's first parry is a closed ring, the second opens in a spiral. */
final class ThreeStorm extends ScrollScene {
    ThreeStorm(int frame,boolean alt,MultiBufferSource.BufferSource out){super(frame,alt,out);}
    @Override void compose(){
        if(f<1350)precipice();
        else if(f<1463)launchFromRavine();
        else if(f<1576)rollIn();
        else if(f<1595)crossing();
        else if(f<1625)lock();
        else if(f<1690)rift();
        else if(f<1847)pan(e(1751,1840),0);
        else if(f<1887)regiment();
        else if(f<2005)strike();
        else if(f<2046)warning();
        else if(f<2104)treeLine();
        else if(f<2203)trap();
        else if(f<2243||f>=2328&&f<2369)palmWard(f>=2328);
        else if(f<2285)blade();
        else if(f<2328)flank();
        else if(f<2408)cutlery();
        else rocks();
    }
    private void precipice(){
        float t=e(1325,1336);
        var bear=actor(THUNDER).bare().body(-12,-9,1).head(12-5*t,9,-3)
            .chest(-8,0,-5).right(85,14,26).off(77,16,22)
            .face(t>.5f?Mood.SURPRISE:Mood.ALERT);
        face(bear,.54f-.013f*t,.017f+.118f*t,.556f+.154f*t);
        // Foreground lip conceals his stance until his head clears the ledge.
        prop(true,ROCK,.554f,.808f,.965f,.746f,12,18,-6);
        prop(true,ROCK,.179f,.793f,1.091f,.878f,21,10,38);
        prop(true,ROCK,.994f,.579f,.939f,.822f,6,19,63);
    }
    private void launchFromRavine(){
        if(f<1394){
            float raise=e(1356,1364),recoil=arc(1350,1365),u=e(1364,1390);
            float x=v(1350,.537f,1355,.604f,1359,.632f,1363,.562f,1372,.56f,1393,.543f);
            float y=v(1350,.411f,1356,.391f,1359,.373f,1362,.472f,1367,.456f,1386,.476f);
            var l=actor(RED).body(25-14*raise,-21+34*raise,-16+14*raise+5*u)
                .head(-16+15*raise,3+12*u,6-15*raise)
                .chest(-17+31*raise,19-24*raise,-6)
                .reach(true,.68f+.114f*raise,-.431f+.327f*recoil+1.10f*raise,.62f-.248f*raise)
                .off(23-35*raise,48+27*raise,25-9*u)
                .legs(63-28*raise,71-12*u,-17,26,25)
                .face(raise>.29f?Mood.CAST:Mood.BLINK).air(.873f+.37f*raise,1);
            float a=v(1350,-50,1356,-19,1359,2,1362,87,1369,92,1381,77,1393,74);
            if(f>=1362)hand(spin(l,a,.01f).steel(.52f,.74f,7),.425f-.01f*u,.421f+.046f*u,1.239f+.042f*u);
            else face(spin(l,a,.064f).steel(.57f,.84f,7),x,y,1.224f);
            light(1.09f,.027f);
            hit(x-.043f,y,.486f,.564f*raise);
            pan(.4f*u,.51f*raise);
        }else if(f<1418){
            float rise=t(1394,1417),a=174*e(1403,1417);
            var ice=actor(ICE).body(-11+a,16,5-8*rise)
                .head(23-11*rise,9,1).right(166,11,13)
                .off(-43,41,11).legs(17-31*rise,22,-3,4,8)
                .air(1.14f,1).face(Mood.FIGHT).sword(-.01f,1,.03f);
            float x=.59f+.077f*sin(186*rise);
            cast(ice,x,.797f-.497f*rise,1.07f-.337f*rise);
            light(1.04f,.021f);
            pan(.081f*rise,.47f*rise);
        }else{
            float a=v(1418,7,1422,3,1425,38,1429,141,1433,206,1438,276,1442,354,1447,363,1454,356,1462,364);
            float blade=v(1418,177,1425,174,1431,122,1438,82,1441,151,1444,187,1452,180,1462,181);
            float coil=arc(1421,1447);
            var ma=actor(PURPLE).body(a,-9+15*coil,4*sin(a)).chest(-11,8*sin(a),4*coil)
                .head(-9+16*coil,-8*sin(a),4*cos(a))
                .reach(true,.931f-.873f*coil,.038f+.524f*coil,.27f+.462f*coil)
                .off(7+27*coil,84-33*coil,4+32*coil)
                .legs(21+37*coil,38-12*coil,-11,13,9+18*coil)
                .face(Mood.FIGHT).air(1,1.08f);
            float x=v(1418,.59f,1423,.654f,1428,.747f,1436,.767f,1443,.738f,1457,.737f,1462,.776f);
            float y=v(1418,.588f,1423,.623f,1430,.223f,1433,.166f,1438,.312f,1441,.44f,1444,.484f,1462,.473f);
            face(spin(ma,blade,-.186f*sin(a)).steel(.65f,.721f,0),x,y,1.286f);
            if(f>=1425&&f<1453)sweep(.349f,.362f,.617f,192+27*(f-1427));
            light(1.09f,.023f);
            pan(.018f,.51f*e(1441,1463));
        }
    }
    private void rollIn(){
        if(f<1529){
            float h=v(1463,.3f,1477,.204f,1483,.232f,1492,.251f,1504,.369f,1511,.459f,
                    1512,.984f,1516,1.111f,1520,1.237f,1521,1.668f,1523,2.183f,1526,2.515f,1528,2.76f);
            float angle=f<1493?v(1463,176,1472,156,1478,127,1483,78,1488,31,1492,0):
                    f<1497?0:f<1500?57:f<1503?101:f<1506?187:f<1508?247:f<1512?276:
                    f<1513?360:f<1516?426:f<1518?554:f<1521?627:f<1523?720:f<1526?786:f<1528?914:987;
            float x=v(1463,.566f,1487,.598f,1495,.618f,1509,.604f,1512,.627f,1514,.618f,
                    1516,.603f,1518,.645f,1521,.636f,1523,.612f,1526,.569f,1528,.672f);
            float y=v(1463,.079f,1478,.211f,1493,.388f,1508,.513f,1512,.522f,1516,.638f,
                    1518,.654f,1521,.618f,1523,.799f,1526,.875f,1528,.952f);
            corkscrew(RED,angle,x,y,h);
        }else if(f<1552){
            float u=t(1529,1551);
            float h=v(1529,.21f,1536,.46f,1541,.61f,1545,.951f,1548,1.094f,1551,1.43f);
            float angle=v(1529,26,1536,31,1541,-14,1545,-21,1547,0,1550,74);
            float x=v(1529,.567f,1536,.539f,1541,.512f,1545,.472f,1547,.463f,1550,.407f);
            float y=v(1529,.486f,1536,.497f,1541,.529f,1545,.546f,1547,.572f,1550,.627f);
            var a=actor(ICE).body(-16,-63,angle).chest(-8,1,0).head(66,9,-3).off(-24,53,12)
                    .reach(true,-.324f,.766f,.52f).legs(-14,17,-22,16,13).air(1.24f,1.1f)
                    .meet(x-.063f+.077f*u,y+.193f*h,.411f).steel(.5f,.858f,3);
            face(a,x,y,h);light(1.31f,.066f*h);hit(x,y+.103f*h,.211f*h,.928f);
        }else{
            float u=t(1552,1575);
            float angle=f<1554?29:f<1556?-20:f<1559?-96:f<1561?-136:f<1563?-187:
                    f<1566?-238:f<1568?-331:f<1570?-380:f<1573?-456:f<1575?-496:-547;
            corkscrew(PURPLE,angle,.591f-.126f*u-.029f*arc(1552,1576),.539f+.097f*u,
                    v(1552,.394f,1560,.58f,1571,.779f,1575,.96f));
        }
    }
    private void crossing(){
        float y=v(1576,.726f,1582,.617f,1585,.4f,1590,.104f,1594,-.11f);
        float x=v(1576,.563f,1583,.563f,1594,.558f);
        if(f<1577)return;
        if(f<1582){
            float a=v(1577,.008f,1578,.175f,1579,.198f,1580,.242f,1581,.523f);
            float b=v(1577,1.19f,1578,.89f,1579,.879f,1580,.865f,1581,.586f);
            for(int role=0;role<2;role++){
                float j=role==RED?1:-1;
                var hand=actor(role).body(0,0,90*j).right(148,6,7).steel(.8f,1.22f,0)
                        .pinGrip(.5f+j*1.271f,.885f).meet(role==RED?b:a,y,.126f);
                place(false,hand,.5f+j*1.271f,.885f,1.31f,1);
            }
            if(f==1581)hand(actor(PURPLE).right(153,4,6).meet(.57f,.762f,.081f),.613f,1.871f,1.36f);
            light(1.381f,.065f);
        }else if(f<1590)pointOnly(3,x,y,1575,1582);
        else{
            hand(actor(PURPLE).body(0,0,0).right(162,11,5).meet(x,y,.111f),.614f,1.308f,1.39f);
            hit(x,y,.523f,1.02f);light(1.144f,.052f);
        }
        if(f>=1590){
            float show=e(1590,1594);
            for(int i=0;i<2;i++){
                float s=i==RED?1:-1;
                var actor=dive(actor(i),1).body(-24*s,-8,42*s).head(19,14*s,0)
                    .meet(x,y,.084f);
                face(actor,.5f+s*(.626f-.206f*show),1.01f-.162f*show,1.031f);
            }
        }
    }
    private void lock(){
        float z=e(1595,1615),a=v(1595,1,1600,29,1606,123,1612,238,1615,321,1624,417);
        float x=.598f-.014f*z,y=v(1595,.43f,1601,.451f,1606,.534f,1611,.778f,1617,1.129f,1624,1.793f);
        int[] ids={RED,PURPLE,ICE};
        for(int i=0;i<3;i++){
            float side=cos(a+120*i),front=sin(a+120*i);
            float d=.235f-.145f*z;
            var actor=dive(actor(ids[i]),1).body(-44*front,-19-21*front,59*side)
                .head(18,12*side,-4).reach(true,.06f,.833f,.49f)
                .legs(32,56,-24,12,13).meet(x,y,.139f);
            place(front>0,actor,x+d*side,y+.181f+.082f*front,.364f-.118f*z+.046f*front,1.25f-.16f*front);
        }
        light(1.079f,.012f);
        hit(x,y,.198f+.065f*z,1.09f);
        ring(.588f,.565f-.391f*e(1599,1614),.634f+1.086f*e(1595,1615),.784f);
        beam(x,y,.012f+.013f*z,e(1596,1606));
    }
    private void rift(){
        float y=v(1625,.122f,1631,1.238f,1649,1.197f,1651,1.071f,1658,.303f,1668,-.114f,1676,-.156f);
        float k=pulse(1624,1627,1632,1637)+pulse(1650,1654,1669,1673);
        beam(.592f,y,.021f+.031f*e(1651,1669),k);
        hit(.581f,.599f,.384f,.507f*e(1671,1686));
    }
    private void regiment(){
        float notice=e(1850,1878);
        for(int i=0;i<7;i++){
            float x=i*.168f+.035f-.06f*notice;
            float lean=sin(97*i+f*5.2f);
            var soldier=actor(GUARD).body(-21+17*notice,6+5*lean,-9+16*notice)
                .head(14+23*notice,9*lean,5).right(49+51*notice,23,23).off(53+17*lean,49,9)
                .legs(34,35,-11,26,16).face(Mood.SURPRISE);
            place(i%2==0,soldier,x,.74f+.097f*sin(i*139),.964f+.094f*lean,1.33f+.133f*lean);
        }
        hit(.754f,.27f,1.373f,.754f*notice);
    }
    private void strike(){
        float u=e(1887,1906),v=e(1931,1963),r=e(1973,2005);
        float x=.671f,y=v(1887,.148f,1897,.571f,1906,.959f,1930,1.064f,1932,.415f,1954,.264f,2004,.524f);
        if(f<1932)for(int i=0;i<3;i++){
            float a=132*f/30f+i*120,s=sin(a),c=cos(a);
            rear(dive(actor(i),1).body(21*s,14,33*c).meet(x,.147f,.137f),
                x+.027f*c,.138f+s*.013f,.039f);
        }
        float burst=e(1932,1941);
        beam(x,y,.005f+.018f*burst,u*(1-v));
        hit(x,f<1932?.137f:y,.061f+.36f*burst+v*.283f,.462f+.37f*burst);
        if(burst>0){
            guard(.567f,1.178f,.747f+.387f*v,.37f*burst);
            ring(.551f,1.168f,.819f+.69f*v,1-r);
        }
    }
    private void warning(){
        float shock=e(2007,2017),gust=e(2012,2046),lead=e(2013,2027);
        soldiers(7,true,.51f,.686f,.167f,.545f,shock,.18f*gust);
        var tiger=actor(YOUNG).body(11+21*lead,-7+13*shock,13*gust)
            .head(23-15*shock,17*shock,-6)
            .reach(true,.46f,-.581f+.695f*shock,.451f)
            .off(37+72*shock,32,8)
            .air(1.38f,1).face(lead<.4f?Mood.ALERT:Mood.BLINK);
        face(tiger,.346f-.351f*lead,.63f+.063f*gust,1.41f);
        var ox=actor(OX).body(-15,-16+33*shock,-21+12*gust)
            .head(29-12*shock,6,17*gust).right(39+79*shock,34,39)
            .off(26+44*shock,32,17).face(lead>.42f?Mood.BLINK:Mood.SURPRISE);
        equip(true,ox.pinFace(.986f-.379f*lead,.58f-.07f*shock),.91f,.52f,1.402f,1.166f,AXE,48);
        if(f>=2012)prop(true,KNIFE,1.06f-1.11f*e(2012,2030),.751f-.33f*lead,1.541f,.598f,7,13,52+13*gust);
        pan(lead*.417f,0);
    }
    private void treeLine(){
        if(f<2069){
            float u=t(2046,2068);
            int[] actors={SCOUT,YOUNG,GUARD,OX,SCOUT};
            for(int i=0;i<5;i++){
                float q=sin(131*i);
                float s=i==1?-1:1;
                var a=actor(actors[i]).body(168+15*q,13-27*u,s*(13+17*u))
                    .chest(-11-21*u,14*q,-5).head(31,4,0).right(66+79*u,34+15*q,25)
                    .off(45+58*u,55,23).legs(33,47,12,28,35).air(1.16f,1);
                cast(a,.5f+(i-2)*(.178f+.301f*u),.876f+.097f*q,.312f+.733f*u*u);
            }
            ring(.56f,.347f,.296f+u*.536f,.931f);
            hit(.547f,.367f,.679f,.73f*(1-u));
            if(f>=2058)prop(true,AXE,.37f,.818f-1.01f*e(2059,2069),2.561f,.57f,15,-32,-96);
        }else{
            float u=e(2069,2104);
            shatter(36,2063,2107,.568f,.54f,1.41f,0);
            prop(true,ROCK,.52f-.884f*u,.39f-.19f*u,.445f+.19f*u,.66f,123*u,60,67*u);
            guard(.547f,.473f,1.014f,.439f);
        }
    }
    private void trap(){
        if(f<2142){
            float z=e(2104,2139);
            beam(.572f,.711f,.005f,.643f);
            for(int i=0;i<8;i++){
                float s=sin(45*i),c=cos(45*i);
                var a=actor(i%2==0?GUARD:SCOUT).body(41*c,-46+146*z,46*s-79*z)
                    .head(26*s,18*c,-7).right(51+63*z,46,19).off(117,34,12)
                    .legs(29,47,-18,23,21).face(Mood.SURPRISE);
                equip(s>.23f,a,.553f+c*(.064f+.167f*z),.691f+.091f*s+.027f*z,
                    .15f+.169f*z,1.3f-.13f*s,KNIFE,-55*s+64*z);
            }
            hit(.57f,.661f,.206f,.63f);
            guard(.57f,.68f,.118f+.121f*z,.392f);
        }else{
            float u=e(2142,2177);
            var a=actor(GUARD).body(191+16*u,-18+14*u,-6+18*u)
                .right(87+33*u,27,22).off(123,43,22).legs(71,27,-23,41,13)
                .air(1,.94f).face(Mood.SURPRISE);
            if(f<2184)equip(true,a,.539f-.184f*u,.613f+.058f*u,.677f+1.09f*u,1,KNIFE,-51+163*u);
            if(f<2183)prop(true,KNIFE,.177f-.081f*u,.948f,.423f+.984f*u,.782f,17,3,22);
            shatter(23,2142,2193,.569f,.341f,.994f,0);
            beam(.576f,.49f,.008f,.496f*(1-u));
        }
    }
    private void palmWard(boolean second){
        int start=second?2328:2203;
        float cover=e(start,start+13),open=e(start+15,start+27),turn=e(start+31,start+40);
        float angle=(f-start)*13+48;
        float side=second?-1:1;
        var a=actor(YOUNG).body(-13*side+18*open,-4+8*cover,2+6*turn)
            .chest(-10*cover,side*(19-31*open),6*turn)
            .head(13*cover-7*open,8*side,5-4*cover)
            .reach(true,.493f-.83f*cover,.526f-.711f*open,.446f+.33f*open)
            .reach(false,-.627f+.974f*cover,-.473f+.518f*cover+.182f*open,.567f)
            .legs(39+11*open,43,12+11*turn,37,34)
            .face(turn>.44f?Mood.CAST:Mood.FIGHT).air(1.206f,1.1f);
        float x=.554f+.073f*cos(angle*.23f),y=.51f+.124f*cover;
        cast(a,x,y,1.286f+.146f*turn);
        if(second)soldiers(3,true,.738f,.55f,.341f,.799f,1,.121f);
        if(!second&&f<2221)sweep(x,.469f,.478f,angle);
        float radius=second?.087f+.632f*open:.537f-.476f*open;
        guard(x,.426f+.26f*cover,radius,second?.466f+.412f*open:.664f);
        hit(x,.446f+.226f*cover,.137f,second?.183f+.176f*open:.191f+.265f*open);
        if(!second)prop(false,KNIFE,.019f+.146f*open,.504f+.392f*cover,.486f,1.3f,0,11,79*open);
    }
    private void blade(){
        float u=e(2243,2256),z=e(2256,2267),w=e(2271,2279);
        if(f<2258){
            var l=actor(SCOUT).bare().body(15,1,-8).head(16,0,4).right(84,41,34)
                .off(32,42,23).face(Mood.SURPRISE);
            face(l,1.28f-.712f*u,.739f+.24f*u,1.794f);
        }
        if(f>=2252){
            float a=v(2252,-21,2256,47,2261,129,2266,208,2272,271,2278,315,2284,469);
            prop(true,KNIFE,.7f-.42f*z+.612f*w,.388f+.271f*z,.877f+.992f*z,.86f,7,16,a);
            shatter(17,2256,2282,.561f,.547f,1.184f,ROCK);
            hit(.489f,.591f,.664f,arc(2266,2278));
            sweep(.538f,.522f,.756f,a+32);
        }
    }
    private void flank(){
        float t=e(2286,2308),p=e(2302,2327);
        soldiers(7,true,.487f,.652f,.217f,.586f,1,t);
        for(int i=0;i<3;i++){
            float s=sin(i*187+51);
            var l=actor(SCOUT).body(49*s,-16+42*t,8*s+31*t)
                .chest(-24+t*26,18*s,7*s).head(19+13*t,7*s,0)
                .right(19+64*t,33,31).off(38+66*t,36,12)
                .legs(37+19*t,53,-19,11,31).face(Mood.SURPRISE);
            equip(true,l,.183f+.316f*i-.63f*p,.794f-.092f*t,.791f+.19f*s,1.1f+.12f*s,KNIFE,27*s);
        }
        shatter(28,2299,2348,.945f,.575f,1.266f,ROCK);
        hit(1.221f-.43f*p,.714f,.514f,.933f*p);
    }
    private void cutlery(){
        float u=e(2369,2408);
        for(int i=0;i<5;i++){
            float s=cos(i*161);
            var a=actor(i%2==0?GUARD:SCOUT).body(71*s,6-88*u,s*67+121*u)
                .right(12+101*u,39,32).off(74,58,26).legs(21-43*u,52,11,37,18)
                .face(Mood.SURPRISE);
            equip(i%2==0,a,.149f+.237f*i-1.19f*u,.587f+.247f*s-.27f*u,.869f+.29f*s,1.2f-.14f*s,KNIFE,36*s-u*149);
        }
        shatter(22,2367,2403,.5f,.81f,1.817f,KNIFE);
        hit(.219f,.877f,1.191f,.491f*u);
        pan(u,.04f);
    }
    private void rocks(){
        float u=e(2408,2436),w=e(2458,2485),emerge=e(2485,2503);
        float x=.691f-.136f*u+.142f*w;
        if(f<2489){
            var a=actor(SCOUT).body(179,-46-57*u,-17+79*w)
                .right(26-11*u,44,11).off(118,44,17)
                .legs(82,44,-31,17,19).face(Mood.HURT);
            cast(a,x-.316f*u,.749f-.116f*u+.164f*w,.774f-.518f*u+.497f*w);
        }
        var tiger=actor(YOUNG).body(-26+41*emerge,-69+39*emerge,17-29*w+21*emerge)
            .chest(-16+7*w,8,0).head(41+8*emerge,-16,0)
            .reach(true,.42f,.511f,.73f).off(52,54,17)
            .legs(26,58,-46,29,17).air(1.43f,1)
            .face(emerge>.44f?Mood.SURPRISE:Mood.FIGHT);
        rear(tiger,x,.643f+.438f*w-.748f*emerge,.298f+.186f*w+.537f*emerge);
        shatter(32,2406,2474,.536f,.551f,1.19f,0);
        shatter(17,2441,2498,.594f,.461f,1.147f,ROCK);
        shatter(9,2481,2512,.154f,.778f,.839f,ROCK);
        float v=arc(2422,2448);
        prop(true,IRON,.072f+.41f*v,.819f-.924f*v,.917f,.67f,17,11,-24-218*u);
        if(f<2470)prop(true,STAR,.791f+.21f*cos(f*7),.367f+.37f*sin(f*7),.297f,.71f,11,7,18*f);
        if(f<2453){
            guard(.576f,.655f,.16f+.271f*u,.54f*(1-u));
            ring(.46f,.602f,.593f*v,.714f*v);
        }
        pan(-.614f*emerge,.517f*w);
    }
}
