package com.guoman.dimension.client.rig;

import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionMoves.*;
import static com.guoman.dimension.client.rig.UnionScore.*;

/**
 * Alternate camera blocking for the shorter, cropped cut. The two versions share the
 * actual motion clips. A staged contact must still project to the same point when the
 * centre of the lens is shifted. In particular the body behind a wrist must not drift.
 */
final class SevenReprise {
    private final UnionShots scene;
    private final int f,master;
    private final float[] window;
    private boolean front;
    SevenReprise(UnionShots shots,int frame){
        f=frame;scene=shots;master=UnionScore.cel(RiverScroll.seven(frame));window=RiverScroll.window(frame);
    }
    private float x(float pos){return window[0]+pos*window[2];}
    private float y(float pos){return window[1]+pos*window[3];}
    private float e(float a,float b){return ease(f,a,b);}
    private float t(float a,float b){return linear(f,a,b);}
    private float v(float... values){return k(f,values);}
    private UnionActor actor(int id){return scene.actor(id);}
    private void put(UnionActor a,float sx,float sy,float h,float depth){
        scene.place(a,x(sx),y(sy),h*window[3],depth);
    }
    /** Return false to use the shared master key track for this exposure. */
    boolean draw(boolean first){
        front=first;
        if(f<6307)return false;
        if(f<6347)orbit(false);
        else if(f<6374)takeOff();
        else if(f<6405)orbit(true);
        else if(f<6516)partners();
        else if(f<6551)join();
        else if(f<6603)return true;
        else if(f<6640)plunge();
        else if(f<6752)resist();
        else if(f<7002)return false;
        else if(f<7152)red();
        else return f>=7242;
        return true;
    }
    private void orbit(boolean sky){
        float spread=sky?1:e(6307,6323);
        float close=sky?e(6374,6408):e(6329,6347);
        float turn=sky?t(6374,6404):t(6307,6346);
        float cx=.553f+.023f*turn,cy=sky?.503f:.436f+.114f*close;
        if(front){
            float spin=sky?68-320*turn:157+51*close;
            var lead=actor(RED).body(12,-84,spin)
                .head(11,9,1).chest(-12,-11,7)
                .right(56+23*close,62,9).off(26,64,13)
                .legs(48,38,-14,31,17).face(Mood.CAST).air(1.2f,1);
            spin(lead,sky?262-207*turn:224-72*turn,.09f);
            put(lead,cx,cy,sky?.406f:.327f,1);
        }else for(int i=0;i<6;i++){
            int id=switch(i){case 0->GREEN;case 1->ICE;case 2->WIND;case 3->RAIN;case 4->THUNDER;default->PURPLE;};
            float angle=i*60-90+(sky?13*turn:19*close);
            float rx=sky?.483f-.182f*close:.438f+.061f*spread-.119f*close;
            float ry=sky?.521f-.192f*close:.476f+.035f*spread-.104f*close;
            var mate=circle(actor(id),angle,.713f-.31f*close)
                .body(7,-76+9*close,-83-angle+24*close).head(12,2,6);
            spin(mate,(sky?191-72*turn:169+41*close)-angle,-.231f);
            put(mate,cx+rx*cos(angle),cy+ry*sin(angle),(sky?.392f:.354f)+.136f*close+.069f*sin(angle),1.34f-.116f*sin(angle));
        }
    }
    private void takeOff(){
        float rise=e(6347,6372),start=e(6347,6359);
        if(front){
            var lead=launch(actor(RED),rise).body(11+518*rise,9,6*sin(318*rise));
            spin(lead,154-83*rise+39*sin(515*rise),.19f);
            put(lead,.56f+.025f*start,1.126f-.46f*start-.307f*rise,.679f-.267f*rise,1);
        }else for(int n=0;n<6;n++){
            int id=switch(n){case 0->THUNDER;case 1->PURPLE;case 2->GREEN;case 3->ICE;case 4->WIND;default->RAIN;};
            float s=sin(n*157+120),h=.349f+.12f*s;
            float a=125+16*n+rise*(375+39*s);
            var l=launch(actor(id),.66f+.31f*rise).body(a,7,13*s);
            spin(l,84-53*cos(a),.23f);
            put(l,.564f+(n-2.5f)*(.169f-.049f*rise),.192f+.133f*s+.059f*rise,h-.081f*rise,1.33f-.13f*s);
        }
    }
    private void partners(){
        if(f<6443){
            int id=front?THUNDER:PURPLE;
            float attack=e(6414,6429),u=e(6405,6421),fall=e(6423,6439);
            float turn=front?43+151*u+114*attack:-34+37*attack;
            var l=duet(actor(id),master).body(turn,-9+15*u,12-29*attack).air(1.33f,1.09f);
            spin(l,front?32-116*attack:14+161*u,.14f);
            float sx=front?v(6405,.213f,6410,.389f,6416,.517f,6420,.525f,6429,.74f):.648f+.336f*u;
            float sy=front?v(6405,1.13f,6408,.49f,6414,.202f,6420,.087f,6425,-.128f,6431,-.612f):
                v(6405,1.239f,6410,.872f,6419,.672f,6424,.388f,6433,-.439f,6439,-.949f);
            put(l,sx,sy,front?1.007f+.137f*u:.717f+.283f*fall,front?.978f:1.263f);
        }else if(f<6478){
            float u=e(6457,6468),v=e(6451,6472);
            float sx=front?.281f-.361f*u:.797f+.127f*u;
            float py=v(6443,1.657f,6449,1.362f,6454,1.118f,6460,.843f,6465,.447f,6469,-.163f,6475,-.953f);
            var l=duet(actor(front?GREEN:WIND),master).body((front?1:-1)*(9-121*u),-8+11*u,7-17*v)
                .head(1+13*u,front?9:-17,6)
                .right(55+59*v,72-13*u,21).off(17+47*u,69,23);
            spin(l,front?191-104*u:148+73*v,-.17f);
            put(l,sx,py+(front?0:.118f),1.114f+.534f*v,front?.981f:1.2f);
        }else{
            float u=t(6478,6513),v=e(6493,6508);
            float sx=front?.937f-.424f*u:.631f-.383f*u;
            float sy=v(6478,1.06f,6481,.817f,6486,.512f,6492,.403f,6496,.275f,6502,-.191f,6511,-.931f);
            var l=duet(actor(front?RAIN:ICE),master).body(-54+33*v,-7+11*u,-13+19*u)
                .head(7,-13,3).reach(true,.559f,.257f+.13f*u,.789f)
                .off(-19,58+18*u,23);
            spin(l,front?139+12*v:183-12*u,.037f);
            put(l,sx,sy+(front?-.179f:.089f),front?.998f-.131f*v:.792f-.114f*v,front?.98f:1.253f);
        }
    }
    private void join(){
        float collapse=e(6516,6526),lift=e(6525,6537),advance=e(6536,6551);
        float cx=.579f,cy=v(6516,.526f,6521,.417f,6526,.387f,6530,.314f,6534,.306f,6539,.389f,6544,.749f,6550,1.21f);
        for(int n=0;n<7;n++){
            int id=switch(n){case 0->RED; case 1->THUNDER;case 2->WIND;case 3->PURPLE;case 4->ICE;case 5->GREEN;default->RAIN;};
            float angle=n*(360f/7)-8+43*e(6521,6542),c=cos(angle),s=sin(angle);
            if(front!=(s>.105f))continue;
            float r=(.728f-.486f*collapse-.096f*lift)*(1+.13f*s);
            float sx=cx+c*r/RiverScroll.WIDE,sy=cy+r*s*(.532f-.275f*lift)+.054f*collapse+.12f*lift;
            var u=dive(actor(id),collapse)
                .body(-69*s,-39+17*lift,c*(86-47*lift)+s*17)
                .head(18,16*c,5*s).reach(true,.166f,.726f,.623f)
                .legs(23+17*c,32,-19+13*s,28,19).air(1.11f,1.32f)
                .meet(x(cx+.197f*c*(1-collapse)),y(cy+.181f*s*(1-collapse)),.031f+.144f*s);
            put(u,sx,sy,(.342f-.083f*lift-.026f*advance)*(1+.221f*s),1.219f-.146f*s);
        }
    }
    private void plunge(){
        float u=t(6603,6639);
        if(front){
            var l=actor(RED).body(-68,-15,75).chest(-18,16,14).head(6,3,-7)
                .right(64,28,43).off(18,62,19).legs(-23,17,26,42,17).air(1.46f,1.18f)
                .sword(-.92f,-.39f,.01f).steel(.74f,.878f,7).face(Mood.CAST);
            put(l,.368f-.063f*u,.602f+.031f*u,.461f+.077f*u,.97f);
        }else for(int i=0;i<6;i++){
            float angle=60*i+u*41,s=sin(angle),c=cos(angle);
            float sx=.914f+.116f*c-.139f*u,sy=.293f+.292f*s+.092f*u;
            var l=dive(actor(ORDER[i]),u).body(-77,-16,72+11*s)
                .sword(-.91f,-.312f,.105f).steel(.83f,.953f,11);
            put(l,sx,sy,.417f+.103f*u,1.381f-.196f*s);
        }
    }
    private void resist(){
        if(!front)return;
        float gather=e(6641,6650), up=e(6650,6659),wind=e(6653,6686), wave=sin(wind*360);
        float palm=e(6680,6692),push=e(6720,6739);
        float spread=v(6640,.886f,6647,.466f,6651,.615f,6657,.611f,6664,.848f,
            6672,.774f,6680,.379f,6687,-.643f,6695,-.583f,6724,-.469f,6736,-.207f,6747,.25f);
        float high=v(6640,-.22f,6647,.138f,6652,.204f,6656,.625f,6660,.533f,
            6667,.084f,6673,.16f,6681,-.361f,6685,-.549f,6690,-.311f,6697,-.179f,6721,-.203f,6739,.188f);
        float stance=v(6640,6,6649,-7,6658,-2,6665,8,6675,-4,6682,-9,6694,-5,6718,-4,6736,11);
        var l=actor(TIGER).body(-4+3*wind,stance,2.7f*wave)
            .chest(-8-11*gather+8*up+8*push,8*wave,2*wave)
            .head(4-15*gather+8*up+9*palm,3*wave,3)
            .reach(true,spread,high-.196f*palm,.456f+.231f*up+.191f*push)
            .reach(false,-spread,high+.317f*palm,.487f+.19f*up+.244f*push)
            .legs(27,37,11,28,27).face(f<6650?Mood.TALK:f<6683?Mood.FIGHT:Mood.CAST)
            .air(1.12f,.826f+.28f*up);
        float y=v(6640,.241f,6647,.298f,6651,.359f,6658,.281f,6661,.173f,6669,.327f,
            6680,.361f,6689,.297f,6704,.22f,6722,.206f,6735,.309f,6748,.393f);
        l.pinFace(x(.525f+.018f*wave),y(y));
        put(l,.524f,.521f,1.532f+.094f*up+.18f*palm-.682f*push,1.008f);
    }
    private void red(){
        if(!front)return;
        // Each angle below is a camera-relative key, independent of the 47s master's camera.
        float x=v(7002,.449f,7006,.432f,7008,.457f,7042,.457f,7053,.471f,7068,.498f,7076,.578f,
            7084,.561f,7090,.576f,7104,.469f,7116,.477f,7133,.464f,7141,.446f,7148,.496f);
        float y=v(7002,.614f,7006,.597f,7008,.699f,7042,.699f,7051,.592f,7069,.473f,7072,.682f,
            7083,.547f,7093,.364f,7107,-.027f,7110,-.113f,7128,-.163f,7131,-.122f,7133,.287f,
            7135,.454f,7137,.493f,7141,.67f,7145,.713f,7148,.703f);
        float height=v(7002,.738f,7007,.857f,7008,.748f,7042,.748f,7051,.812f,7068,.931f,
            7070,1.159f,7084,1.24f,7106,1.188f,7110,.625f,7128,.517f,7132,.585f,7135,.742f,
            7138,.366f,7141,.372f,7145,.372f,7149,.408f);
        var l=actor(RED).air(1.012f,1.416f).face(Mood.CAST);
        if(f<7070){
            float turn=v(7002,62,7005,21,7006,-4,7008,48,7043,48,7046,56,7049,81,7052,101,7059,90,7069,77);
            float step=e(7002,7008),draw=e(7042,7053),high=e(7052,7062),wind=e(7002,7006);
            float crouch=step*(1-draw);
            l.body(turn,-6-3*crouch+24*draw,1-5*draw).head(5+13*draw,11+13*crouch,-1)
                .chest(-8+13*draw,-11-16*crouch+14*draw,-3)
                .reach(true,.642f-.584f*draw,.206f+.699f*wind+.154f*draw,.796f-.417f*wind-.21f*draw)
                .reach(false,-.717f+.665f*draw,.055f+.313f*crouch-.515f*draw,.535f+.22f*crouch)
                .legs(8+61*crouch+35*draw,27+47*crouch+18*high,19-45*step+7*draw,41-13*crouch,19+16*crouch-3*draw)
                .steel(.83f,1.046f,17)
                .sword(v(7002,-.89f,7006,.963f,7044,.964f,7050,-.427f,7057,-.117f,7069,-.23f),
                       v(7002,-.66f,7006,-.013f,7044,-.052f,7048,.826f,7058,.976f),.322f-.478f*draw);
            if(f>=7008&&f<7044)
                l.body(49,-8,-12).head(3,17,10).chest(-16,-12,4)
                 .reach(true,.293f,1.011f,.202f).reach(false,-.246f,.257f,.853f)
                 .pinGrip(x(.354f),y(.346f)).meet(x(.706f),y(.343f),.141f);
        }else if(f<7110){
            float turn=v(7070,101,7075,79,7079,56,7084,27,7088,-38,7091,-93,7096,-179,7103,-274,7109,-327);
            float push=e(7076,7089),sink=e(7091,7108),strike=e(7084,7093);
            float rake=v(7070,173,7077,162,7084,192,7088,249,7091,367,7096,377,7102,522,7108,654);
            l.body(turn,4+13*push-8*sink,14+22*push-18*sink).head(17,13-15*push,-6)
                .chest(-9+9*strike,7-31*push,8)
                .reach(true,.153f+.713f*push,.793f-.803f*push,.351f+.503f*push)
                .reach(false,-.659f-.108f*push,-.316f+.813f*push,.265f)
                .legs(54-61*sink,51-38*sink,-12+21*push,23-6*sink,14-8*sink)
                .sword(cos(rake),sin(rake),.681f*cos(turn*2)).steel(.622f,1.061f,8);
        }else if(f<7130){
            float turn=v(7110,-25,7116,53,7121,97,7127,167,7129,219);
            l.body(turn,-4,2).legs(-7,13,3,9,6).right(137,22,19).off(161,7,13).bare();
        }else if(f<7138){
            // The foreshortened boots enter first; his eyes follow down the middle of the column.
            float plunge=e(7132,7136);
            height=v(7130,.622f,7132,.57f,7133,.71f,7135,.745f,7137,.481f);
            l.body(-1,-6-13*plunge,0).head(-5,1,0).chest(-6,-2,0)
                .reach(true,-.295f,1.012f,-.211f).reach(false,.395f,.931f,-.213f)
                .legs(-5,4,-6,5,2).sword(.017f,1,.051f).steel(1.027f,1.316f,0)
                .pinFace(x(.456f),y(v(7130,.162f,7132,.139f,7133,.716f,7135,.644f,7137,.86f)));
        }else{
            float rise=e(7141,7151);
            l.body(13-19*rise,-54+21*rise,2).head(24,3,-2)
                .chest(-13+11*rise,0,3)
                .reach(true,-.256f,.98f,-.44f).reach(false,.347f,.923f,-.42f)
                .legs(73-29*rise,63-17*rise,47-31*rise,58-16*rise,24-8*rise)
                .sword(-.018f,1,-.07f).face(Mood.FIGHT).steel(.94f,1.34f,-14);
        }
        put(l,x,y,height,1);
    }
}
