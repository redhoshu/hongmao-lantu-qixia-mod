package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import static com.guoman.dimension.client.rig.UnionScore.*;
import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionMoves.*;

/** Layout coordinates are in the 4:3 aperture of the supplied cut. Independent view/depth layers
 * allow the moving ring, sand, sword traces and collision front to pass between the characters. */
final class UnionShots implements UnionFilm.Shot {
    static final float FOV=20*DEG;
    static final float D=.5f/(float)Math.tan(FOV*.5f);
    private final PoseStack lens=new PoseStack();
    private final MultiBufferSource.BufferSource buffer;
    private final boolean shali;
    private final int f;
    private final boolean studio;
    private final int id;
    private boolean near;
    private final float[][] blades=new float[7][4];
    private final float[] paws=new float[4];
    private final float[] focal=new float[4];
    private final float[] chest=new float[4];

    private final SevenReprise reprise;
    UnionShots(int frame,boolean restored,MultiBufferSource.BufferSource out,int studioId){
        this(frame,restored,out,studioId,-1);
    }
    UnionShots(int frame,boolean restored,MultiBufferSource.BufferSource out,int studioId,int recut){
        reprise=recut>=RiverScroll.SEVEN?new SevenReprise(this,recut):null;
        f=frame;shali=restored;buffer=out;id=studioId;studio=id>=0;
        for(float[] edge:blades)java.util.Arrays.fill(edge,-4);
        java.util.Arrays.fill(paws,-4);java.util.Arrays.fill(focal,-4);java.util.Arrays.fill(chest,-4);
    }
    @Override public void send(ShaderInstance shader){
        for(int i=0;i<7;i++)shader.safeGetUniform("Sword"+i).set(blades[i][0],blades[i][1],blades[i][2],blades[i][3]);
        vec(shader,"Palms",paws);vec(shader,"Focus",focal);vec(shader,"Heart",chest);
    }
    private void vec(ShaderInstance s,String key,float[] q){s.safeGetUniform(key).set(q[0],q[1],q[2],q[3]);}
    private void project(float[] p,int i,Vector3f pt){
        p[i]=.5f-.75f*D*pt.x/pt.z;
        p[i+1]=.5f+D*pt.y/pt.z;
    }
    UnionActor actor(int slot){return new UnionActor(slot,shali,f);}
    private float v(float... keys){return k(f,keys);}
    private float e(float a,float b){return ease(f,a,b);}
    private float line(float a,float b){return linear(f,a,b);}
    /** Positions denote the neutral mid-height pivot. Depth is a multiplier of distance to lens. */
    void place(UnionActor a,float x,float y,float h,float depth){
        if(h<.004f||depth<=0)return;
        a.draw(lens,buffer,(x-.5f)*4f/3f*depth,(.5f-y)*depth,-D*depth,h*depth);
        if(a.armed()){
            float[] edge=blades[a.role];
            project(edge,0,a.grip);project(edge,2,a.tip);
        }
        if(a.role==TIGER){
            project(paws,0,a.grip);project(paws,2,a.left);
            project(focal,2,a.face);project(chest,2,a.heart);
        }else if(a.role==RED||studio){
            project(focal,0,a.face);project(chest,0,a.heart);
        }
    }
    @Override public void draw(boolean first){
        near=first;
        if(reprise!=null&&reprise.draw(first)){buffer.endBatch();return;}
        if(studio){
            if(near){
                var a=actor(id);
                UnionStage.studioPose(a,f);
                boolean close=UnionStage.closeUp();
                place(a,.5f,close?1.12f:.53f,close?2.19f:.775f,1);
            }
        }else if(f<=2)lineUp(1,0,false);
        else if(f<59)rescue();
        else if(f<114)taunt();
        else if(f<150)flick();
        else if(f<221)rise();
        else if(f<304)tigerLeap();
        else if(f<388)salvo();
        else if(f<419)lineUp(e(388,405),e(407,418),true);
        else if(f<450)stride();
        else if(f<501)turn();
        else if(f<546)blast();
        else if(f<568)ascent();
        else if(f<599)overhead();
        else if(f<710)two();
        else if(f<777)unite();
        else if(f>=788&&f<821)flight();
        else if(f>=821&&f<914)guard();
        else if(f>=914&&f<951)contact();
        else if(f>=951&&f<1009)spiral();
        else if(f>=1009&&f<1079)stone();
        else if(f>=1122&&f<1246)whirl();
        else if(f>=1321)fall();
        buffer.endBatch();
    }
    private void rescue(){
        // The panda with the blue forelock lands in front. Daben jumps behind him.
        // Ziyun appears on the far left, not on top of another actor.
        float land=e(24,32),up=e(31,43);
        if(near){
            float run=1-e(28,48),step=Math.abs(sin(22*f));
            var wind=run(actor(WIND),f,run).bare()
                .body(-32+14*up,-6+8*land,4*run)
                .chest(-11+10*up,-9*run,-4)
                .off(19+23*run,46+28*run,23)
                .head(-5+12*up,-8,-3)
                .face(f<19||f>=26&&f<34?Mood.HURT:f<42?Mood.CAST:Mood.ALERT);
            place(wind,v(3,.231f,15,.314f,23,.415f,34,.482f,47,.511f),
                v(3,.583f,17,.547f,25,.583f,32,.752f,42,.679f,50,.663f)-.025f*run*step,
                v(3,.614f,23,.584f,32,.379f,41,.489f,57,.511f),.979f);
            var red=run(actor(RED),f+3,run).bare().body(-31,4,-5*run)
                .chest(-28*land+24*up,-9,9*run)
                .face(f>=27&&f<41?Mood.HURT:Mood.FIGHT);
            place(red,v(3,-.174f,11,.096f,20,.247f,31,.282f,43,.308f),
                v(3,.683f,11,.692f,23,.611f,31,.739f,42,.641f)-.024f*run*step,
                v(3,.46f,24,.48f,32,.371f,42,.532f),1.025f);
        }else{
            float leap=e(13,26),dive=e(25,36),wave=e(28,36)-e(36,47);
            var bear=launch(actor(THUNDER),leap).bare()
                .body(-32-25*leap+39*dive,-14*leap+16*dive,9*leap-8*dive)
                .off(63-42*dive,55+42*leap-64*dive,13)
                .right(95*leap-63*dive+51*wave,21+48*wave,23)
                .legs(68-46*dive,87-61*dive,-21+32*dive,36,23).face(Mood.ALERT);
            place(bear,v(3,-.286f,13,-.017f,21,.216f,27,.318f,40,.467f,49,.512f),
                v(3,.583f,14,.643f,21,.371f,27,.347f,37,.561f,44,.523f),
                .613f+.103f*leap-.082f*dive,1.292f);
            for(int i:new int[]{PURPLE,ICE,RAIN,GREEN}){
                boolean bunny=i==ICE;
                float run=1-e(30,49),hop=bunny?1-e(15,24):0;
                if(i==PURPLE&&f<24)continue;
                float x=switch(i){
                    case PURPLE->.054f+.118f*e(24,38);
                    case ICE->v(3,.409f,13,.546f,24,.683f,37,.711f,52,.721f);
                    case GREEN->v(3,.081f,18,.173f,25,.282f,39,.228f);
                    default->v(3,.721f,27,.787f,49,.792f);
                };
                float y=switch(i){case PURPLE->.633f;case GREEN->.604f;case ICE->.69f-.45f*hop;default->.724f;};
                var a=run(actor(i),f+3*i,run).bare()
                    .body(-52+31*(1-run)+hop*161,9*hop,run*4)
                    .off(6,41+41*run,21).head(-8,11,0).face(f<29?Mood.HURT:Mood.ALERT);
                place(a,x,y-.023f*run*Math.abs(sin(f*18+i*17)),
                    bunny?.581f-.11f*e(23,38):i==RAIN?.332f:.437f,1.58f+.044f*i);
            }
        }
    }
    private void taunt(){
        if(!near)return;
        float bow=e(60,70),send=e(72,86),grab=e(93,104),cut=e(106,113);
        float yaw=v(59,74,67,74,71,-15,77,-38,84,4,95,10,101,-34,105,16,106,12,109,4,111,-19,113,-39);
        var a=actor(TIGER).body(yaw,v(59,-26,70,-11,87,0,101,-32,105,-9,110,12),
                v(59,0,94,0,100,-16,104,12,109,-32))
            .head(12*bow-6,-yaw*.3f,4*grab).chest(-8,11-37*grab,-12*grab)
            .right(v(59,-24,68,4,74,86,85,56,97,73,104,156,110,81),20+send*42,32-21*send)
            .off(12+59*send-91*grab,28+send*41,32-15*send)
            .legs(21+22*grab,24+28*grab,1,11+23*grab,14+8*grab)
            .face(f<95&&f%7<5?Mood.TALK:f<101?Mood.FIGHT:Mood.CAST);
        if(f>=106){
            a.chest(8,11,-12).reach(true,v(106,.847f,110,.064f,113,-.19f),
                v(106,.642f,108,.21f,110,.055f,113,-.31f),.82f)
                .head(-11,4,19);
        }
        place(a,v(59,.58f,68,.58f,72,.505f,81,.5f,102,.58f,106,.837f,109,.836f,110,.91f,113,1.649f),
            v(59,.58f,70,.535f,94,.525f,102,.61f,105,.74f,106,.721f,109,.846f,110,.896f,113,.71f),
            f<106?.867f:1.65f+1.5f*cut,1);
    }
    private void flick(){
        if(!near){
            if(f>126)return;
            float p=e(117,127);
            place(actor(TIGER).body(151,0,12).right(129,61,13).off(25,51,30),
                .002f+.1f*p,.62f,.751f,1.28f);
            for(int i=1;i<7;i++)place(actor(i).body(-50,0,4).bare().face(Mood.SURPRISE),
                .315f+.102f*i,.657f+sin(86*i)*.061f,.23f+(.08f*(i%3)),1.49f+i*.03f);
            if(f<=124)place(actor(RED).body(-72,5,0).bare(),.86f,.653f,.24f,1.39f);
            return;
        }
        if(f<123)return;
        float angle=v(123,0,124,1,125,12,126,12,127,63,128,63,129,130,131,130,
                132,233,133,233,134,343,136,365,138,365,139,385,140,451,142,525,143,525,144,583,146,666,148,666,149,693);
        float guardX=v(123,.06f,124,.167f,125,.153f,126,.153f,127,.163f,128,.163f,129,.383f,131,.383f,
                132,.491f,133,.491f,134,.249f,135,.249f,136,.263f,138,.263f,139,.417f,140,.539f,142,.727f,143,.727f,144,.59f,146,.371f,148,.371f,149,.274f);
        float guardY=v(123,.38f,124,.364f,125,.408f,126,.408f,127,.613f,128,.613f,129,.659f,131,.659f,132,.201f,133,.201f,
                134,.414f,135,.414f,136,.577f,138,.577f,139,.642f,140,.678f,142,.636f,143,.636f,144,.379f,146,.314f,148,.314f,149,.39f);
        float length=v(123,1.01f,126,1.1f,129,1.13f,132,.837f,134,1.136f,136,1.31f,139,1.264f,140,.55f,142,1.15f,144,.887f,146,.81f,149,1.08f);
        float d=e(123,138);
        var a=spin(actor(RED),angle,0).steel(.41f,1.18f,f*37)
            .body(-14+d*26,3,-4).chest(-4,-12+19*e(134,149),-7)
            .reach(true,.621f-.432f*d,-.535f+.18f*sin(angle),.49f+.12f*d)
            .off(27,48,43).legs(17,23,3,4,17)
            .pinGrip(v(123,.152f,126,.208f,129,.314f,132,.469f,134,.498f,138,.612f,142,.501f,146,.369f,149,.297f),
                v(123,.387f,126,.387f,129,.551f,132,.333f,134,.48f,138,.413f,142,.472f,146,.379f,149,.342f))
            .freeBlade(guardX,guardY,length);
        place(a,.83f,.31f,2.89f,.976f);
    }
    private void rise(){
        if(f>=191){lineUp(1,1-e(194,206),false);return;}
        if(near){
            float leap=e(167,183);
            float face=v(150,0,156,47,159,123,163,181,167,236,172,334,179,363,186,350,191,360);
            var a=launch(actor(RED),leap).body(face,5-14*e(155,166),-8+16*leap)
                .right(v(150,36,154,84,159,14,164,97,171,147,180,135,190,115),v(150,68,154,11,160,46,168,31,185,11),27)
                .off(27-92*leap,44+18*leap,22).face(f<159?Mood.CAST:Mood.FIGHT);
            spin(a,v(150,182,153,52,155,11,158,-20,161,12,165,150,171,99,187,90),sin(29*f)*.26f);
            place(a,v(150,.415f,166,.463f,176,.497f,185,.45f,191,.292f),
                v(150,.77f,166,.558f,171,.46f,176,.143f,181,.055f,186,.21f,191,.59f),
                v(150,1.29f,166,.89f,181,.645f,191,.636f),.97f);
        }else for(int n=0;n<6;n++){
            int i=ORDER[n];
            float jump=linear(f,164+2*n,189+2*n),h=sin(jump*180);
            float x=(n%2==0?.94f:-.09f)+(n%2==0?-1:1)*jump*(.51f+.071f*sin(n*78));
            var a=launch(actor(i),jump).body(n%2==0?-93+117*jump:101-119*jump,0,h*(n%2==0?19:-21));
            place(a,x,.756f-.47f*h-.105f*jump,.36f+.21f*h,1.16f+n*.068f);
        }
    }
    private void lineUp(float lift,float step,boolean draw){
        float[] xs={.298f,.469f,.818f,.614f,.727f,.563f,.404f};
        float[] ys={.626f,.591f,.574f,.712f,.518f,.417f,.43f};
        float[] hs={.715f,.599f,.482f,.433f,.614f,.507f,.472f};
        float[] depths={.98f,1.13f,1.3f,1.053f,1.266f,1.46f,1.35f};
        for(int i=6;i>=0;--i){
            if(near!=(i==0||i==3))continue;
            float settle=f>=191&&f<221&&i!=RED?1-e(189+i*1.4f,197+i*1.42f):0;
            float dip=draw?e(407,417)*.04f:step*.044f;
            var a=salute(actor(i),draw?ease(f,388+i,404+i):lift,step)
                    .body(i==0?8:i%2==0?-22:14,0,0);
            if(i==RED&&f!=0&&f<221){
                a.reach(true,.38f,.42f,.602f).sword(.011f,1,.04f);
                if(f>=191)a.head(v(191,-11,198,-31,204,-2,217,-7),-6,0);
            }
            if(!draw&&i!=RED)spin(a,72+6*i,-.12f);
            if(i==0&&draw)a.head(8-e(403,414)*22,-6,-3)
                .reach(true,.61f-.493f*lift,.063f+.025f*lift,.739f);
            if(i==THUNDER)a.off(141,46,5).steel(.65f,.88f,5);
            if(i==RED&&draw)spin(a,v(388,157,390,143,394,126,398,110,402,94,406,90,415,90),-.109f);
            if(i==RED&&f>=413)a.head(-11-19*e(413,418),-4,0);
            if(i==ICE)a.reach(true,-.432f,.092f,.717f);
            if(i==GREEN)a.reach(true,.28f,.345f,.742f);
            place(a,xs[i]-settle*.067f,ys[i]-settle*.7f+dip,hs[i],depths[i]);
        }
    }
    private void tigerLeap(){
        if(!near)return;
        float laugh=e(223,233),bow=e(241,249),rush=e(253,260)-e(265,272),guard=e(272,277)-e(279,286);
        float back=v(221,0,229,5,234,12,248,-23,251,-34,254,36,256,119,259,167,263,202,267,270,271,348,275,326,283,358,295,360);
        float twist=e(278,286),raised=e(281,284);
        var a=actor(TIGER).body(-13+9*bow+6*rush,back,-6+8*guard)
            .head(v(221,-4,226,-17,230,17,244,21,248,-18,254,18,266,0,274,-12,279,19,284,5),11*twist,4*sin(21*f))
            .chest(-3-21*guard,26*twist,3)
            .right(19+99*raised+65*guard,44+34*rush-21*guard,47+37*guard-14*rush)
            .off(20+66*guard,58+26*rush-41*guard,39+29*guard)
            .legs(25+30*guard,19+32*guard+49*rush,-3,14+22*guard+40*rush,17+9*raised)
            .air(rush+guard,1)
            .face(f<=246?(laugh>.5f?Mood.FRIENDLY:Mood.TALK):f>=281&&f<298?Mood.CAST:Mood.FIGHT);
        if(f>=282)a.reach(false,.11f,-.04f,.98f).reach(true,.05f,.668f,.61f);
        if(f>=272&&f<=281)a.reach(true,-.51f,-.046f,.7f).reach(false,-.49f,.03f,.77f);
        place(a,.49f+.022f*sin(f*4),v(221,1,226,1.09f,234,.97f,249,.88f,254,.52f,258,.32f,263,.12f,270,.45f,273,.623f,283,.524f),
            v(221,1.63f,247,1.58f,254,1.09f,265,.803f,271,.916f,277,.847f,281,.918f,285,.954f),1);
    }
    private void edge(int i,float x,float y,float angle,float length,float depth){
        boolean fromLeft=f>=353;
        var a=spin(actor(i),angle,.024f)
            .steel(length,.629f,i==PURPLE?11:-18)
            .body(fromLeft?85:-83,-3,0).reach(true,.162f,-.077f,.972f).off(-14,33,27);
        a.pinGrip(x,y);
        place(a,x+(fromLeft?-.442f:.431f),y+.204f,1.79f,depth);
    }
    private void salvo(){
        if(f<353){
            if(near){
                float a=v(304,105,306,155,307,188,309,192,311,204,315,202,318,196,324,189,333,196,338,198,352,199);
                edge(RED,v(304,.956f,306,.848f,309,.779f,313,.813f,319,.852f,327,.794f,334,.793f),
                    v(304,.127f,306,.313f,309,.512f,313,.701f,318,.733f,324,.786f,330,.759f),a,.474f,.97f);
                if(f>=311)edge(RAIN,v(311,.89f,314,.788f,319,.789f,322,.841f,329,.774f),
                    v(311,.21f,313,.569f,318,.596f,325,.544f,334,.528f),
                    v(311,137,313,166,318,191,323,187,327,192,332,187,347,182),.42f,1.13f);
            }else{
                if(f>=318)edge(ICE,v(318,.923f,323,.782f,327,.814f,333,.782f,342,.776f),
                    v(318,-.1f,320,.114f,323,.401f,327,.341f,331,.291f,337,.255f,343,.289f),
                    v(318,102,323,129,327,162,331,186,335,177,342,164,349,169),.329f,1.21f);
                if(f>=335)edge(WIND,.812f,v(335,.02f,337,.147f,341,.38f,345,.445f,351,.423f),
                    v(335,87,337,104,339,157,341,189,346,174,352,176),.413f,1.36f);
            }
        }else if(near){
            edge(PURPLE,v(353,.137f,360,.148f,365,.198f,374,.174f,382,.124f,387,.098f),
                v(353,.638f,360,.651f,367,.683f,372,.709f,378,.734f),v(353,13,356,11,361,-7,365,-8,372,-7,383,-1,386,-6),.437f,1);
        }else{
            if(f>=358)edge(GREEN,v(358,.121f,362,.177f,375,.093f,387,.054f),v(358,-.05f,362,.228f,365,.256f,369,.328f,376,.464f,382,.427f),
                v(358,60,363,11,366,2,368,21,372,-6,377,0),.426f,1.12f);
            if(f>=363)edge(THUNDER,v(363,.093f,366,.086f,370,.068f,377,-.049f,386,-.095f),
                v(363,.054f,365,.208f,368,.181f,372,.227f,375,.238f,385,.276f),v(363,17,365,3,369,-16,373,-2,378,1),.431f,1.22f);
        }
    }
    private void stride(){
        int[] at={419,427,431,434,436,438,440};
        for(int n=0;n<7;n++){
            int i=n==0?RED:ORDER[n-1];
            if(near!=(n==0)||f<at[n])continue;
            float down=e(at[n],at[n]+(n==0?12:7));
            float x=.48f+((n%2==1?1:-1)*(.2f+.085f*n))*(n>0?1:0);
            var a=actor(i).body(n==0?-19:11,0,0).legs(42-36*down,30-19*down,-12+27*down,27-16*down,3)
                .chest(-13,3,0).right(21,43,42).bare();
            float height=2.63f-.137f*n;
            place(a,x-(1-down)*.079f,(n==0?.873f:.807f)-.5f*height-(1-down)*.252f,height,1+.07f*n);
        }
    }
    private void turn(){
        if(near){
            float swing=v(450,108,452,122,455,130,458,88,462,62,466,56,468,48,472,36,474,124,478,126,480,90,483,78,486,16,489,188,493,111,499,126);
            float yaw=v(450,-26,454,-13,461,8,467,43,471,13,480,17,485,-8,490,-36,500,12);
            float upper=v(450,.6f,457,.68f,463,-.72f,471,-.59f,475,.02f,481,-.17f,487,.52f,495,.71f);
            var a=spin(actor(RED),swing,.15f+.151f*sin(f*24)).steel(.527f,.741f,-11)
                .body(yaw,3,6*sin(f*7)).chest(-6,7*sin(f*13),-3)
                .head(-9,-9-13*sin(18*f),4)
                .reach(true,upper,v(450,-.26f,458,.07f,470,-.16f,484,.051f,488,.41f,500,.63f),.688f)
                .reach(false,v(450,-.3f,461,.71f,475,.42f,481,-.4f,488,.19f,495,-.53f),-.041f,.78f)
                .face(f<470?Mood.CAST:Mood.FIGHT).air(.8f,1);
            place(a,v(450,.455f,460,.48f,469,.519f,479,.624f,486,.536f,500,.547f),
                v(450,.753f,460,.797f,475,.811f,488,.76f,500,.836f),1.129f,.955f);
        }else{
            float bx=v(450,.777f,456,.76f,464,.585f,471,.413f,478,.305f,484,.193f,493,.321f,500,.288f);
            float spin=e(451,485);
            var bear=actor(THUNDER).body(153+193*spin,3,14*sin(f*14)).head(-2,8,-7)
                .right(59,34+38*spin,11).off(3+84*spin,76,7).air(.6f,.67f).face(Mood.CAST);
            spin(bear,v(450,137,456,82,466,31,474,207,483,193,491,61,497,4),-.19f);
            place(bear,bx,.693f,1.007f,1.41f);
            if(f<459)place(salute(actor(PURPLE),.41f,.61f).body(-116,5,13),
                .079f-.38f*e(450,460),.618f,.963f,1.21f);
            if(f>=490)place(salute(actor(ICE),.63f,.61f).body(127,5,13),
                1.31f-.36f*e(490,501),.61f,.943f,1.24f);
        }
    }
    private void blast(){
        float push=e(501,520),squeeze=e(526,545);
        if(near){
            var a=actor(RED).body(143+67*e(506,545),-71,0).chest(-13,10,0).head(12,-4,0)
                .right(44+81*squeeze,39,13).off(31,66,18).legs(51,61,19,29,21)
                .sword(-1,.17f,-.18f).face(Mood.CAST).air(1,1);
            place(a,.498f,.56f,.248f,.956f);
        }else for(int n=0;n<6;++n){
            int i=new int[]{GREEN,ICE,WIND,RAIN,THUNDER,PURPLE}[n];float angle=n*60-90+e(530,545)*12;
            float x=.491f+(.297f+.142f*push-.131f*squeeze)*cos(angle);
            float y=.504f+(.324f+.026f*push-.097f*squeeze)*sin(angle);
            var a=circle(actor(i),angle,.72f).body(-90-angle,-64+14*squeeze,-11);
            spin(a,v(501,175,517,188,529,170,538,230,545,259)-angle,-.216f);
            place(a,x,y,.258f+.049f*sin(angle),1.2f-.1f*sin(angle));
        }
    }
    private void ascent(){
        float lift=e(546,567);
        if(near){
            var a=launch(actor(RED),lift).body(141+112*lift,11,11);
            place(a,.501f,.839f-.522f*lift,.409f-.164f*lift,.976f);
        }else for(int n=0;n<6;++n){
            int i=new int[]{ICE,WIND,THUNDER,PURPLE,GREEN,RAIN}[n];float angle=n*60+lift*41+24;
            float x=.49f+(.37f-.222f*lift)*cos(angle);
            float y=.333f+(.082f-.034f*lift)*sin(angle)-.146f*lift;
            var a=circle(actor(i),angle,.35f).body(86-angle,21,-11*cos(angle));
            spin(a,58+34*cos(angle),.37f);
            place(a,x,y, .268f+.061f*sin(angle)-.099f*lift,1.15f-.09f*sin(angle));
        }
    }
    private void overhead(){
        float p=e(572,598);
        if(near)place(actor(RED).body(51+212*p,-78,5).right(35,44,31).off(14,52,16).legs(36,48,-8,41,15)
            .head(-7,0,-14).air(1,1).sword(-cos(306*p),sin(306*p),-.22f),.497f,.474f,.28f,.943f);
        else for(int n=0;n<6;n++){
            int i=new int[]{GREEN,ICE,RAIN,WIND,THUNDER,PURPLE}[n];float angle=n*60-90-5*sin(f*8);
            var a=circle(actor(i),angle,.47f).body(-90-angle,-67+11*sin(angle),-9);
            spin(a,v(568,190,580,227,590,214,596,180)-angle,-.54f);
            place(a,.5f+(.423f-.231f*p)*cos(angle),.482f+(.48f-.242f*p)*sin(angle),.268f+.088f*p,1.142f);
        }
    }
    private void two(){
        if(f<637){
            int i=near?THUNDER:PURPLE;
            float start=near?0:3;
            float u=e(607+start,616+start),chase=e(614+start,626+start);
            var a=duet(actor(i),f).body(47+22*u-104*chase,-7-16*chase,11-28*chase);
            float x=near?v(599,.153f,602,.252f,605,.299f,608,.346f,614,.419f,617,.477f,621,.467f,628,.672f):
                v(599,.557f,605,.687f,610,.743f,615,.828f,619,.816f,624,.821f,631,.949f);
            float y=near?v(599,.954f,602,.598f,605,.432f,608,.352f,612,.294f,616,.211f,619,.121f,624,-.081f,630,-.741f):
                v(599,.993f,602,.696f,605,.62f,611,.541f,614,.507f,617,.531f,621,.482f,625,.246f,630,-.326f,634,-.716f);
            float height=near?v(599,.774f,609,.713f,615,.637f,619,1.104f,624,1.236f,628,.996f):
                v(599,.529f,613,.516f,621,.621f,628,.683f);
            place(a,x,y,height,near?.966f:1.25f);
        }else if(f<671){
            int i=near?GREEN:WIND;
            float t=e(654,663);
            var a=duet(actor(i),f).body((near?1:-1)*(7-143*t),-6+29*t,(near?1:-1)*(-4-12*t));
            float x=near?v(637,.308f,647,.24f,652,.285f,657,.258f,661,.144f,666,.029f):
                v(637,.716f,646,.718f,652,.719f,659,.773f,665,.807f);
            place(a,x,v(637,1.478f,642,1.086f,646,.842f,651,.696f,655,.672f,657,.582f,661,.372f,664,.187f,667,-.457f,670,-.913f),
                 v(637,.641f,650,.818f,655,.869f,659,.946f,663,1.049f),near?.978f:1.13f);
        }else{
            int i=near?RAIN:ICE;
            float t=e(682,701),fly=e(692,702);
            var a=duet(actor(i),f).body(-43-4*t,-15+27*t,-12+10*t);
            place(a,near?v(671,.889f,675,.814f,680,.707f,687,.653f,694,.577f,702,.384f):
                v(671,.573f,676,.487f,681,.376f,686,.334f,691,.299f,701,.239f),
                v(671,.823f,675,.582f,679,.397f,683,.344f,688,.29f,692,.122f,695,-.174f,701,-.672f)+(near?0:.177f+.092f*t),
                near?.789f-.198f*t:.624f-.177f*fly,near?.968f:1.14f);
        }
    }
    private void unite(){
        if(f>750)return;
        float p=e(710,717),travel=e(716,732);
        float scale=1-.486f*p-.315f*travel;
        float cx=.495f,cy=v(710,.481f,727,.518f,732,.623f,739,.83f,746,1.054f,750,1.23f);
        for(int n=0;n<7;n++){
            if(near!=(n==0))continue;
            float angle=360*n/7f+4+64*e(710,731);
            int i=n==0?RED:ORDER[n-1];
            float rx=.381f*scale,ry=.223f*scale;
            var a=dive(actor(i),.61f).body(-91,13,angle*-1-22);
            float meet=1-e(710,714);
            a.lock().join(.193f*meet*cos(angle),.5f-cy+.066f-.074f*meet*sin(angle),-D);
            place(a,cx+rx*cos(angle),cy+.063f+ry*sin(angle),.254f*scale,
                1+.08f*scale*cos(angle+90));
        }
    }
    private void star(float x,float y,float radius,float angle,float size,int count){
        for(int n=0;n<count;n++){
            int i=n==0?RED:ORDER[n-1];
            if(near!=(n==0))continue;
            float a=angle+(n-1)*60,rad=n==0?0:radius;
            float sx=x+cos(a)*rad*.75f,sy=y+sin(a)*rad;
            var hero=dive(actor(i),.72f).body(-94,-24-12*cos(a),59+8*sin(a));
            spin(hero,218+5*sin(a),.06f);
            place(hero,sx,sy,size*(n==0?1.13f:1),1-.051f*cos(a));
        }
    }
    private void flight(){
        float p=line(788,821);
        float x=.317f+.089f*p,y=.641f-.103f*p;
        if(near){
            place(dive(actor(RED),p).body(-87,-21,56).sword(-.96f,-.49f,-.12f),x,y,.347f+.048f*p,.977f);
        }else for(int n=0;n<6;n++){
            float a=60*n+f*3.7f;
            place(dive(actor(ORDER[n]),p).body(-99,-27+cos(a)*11,43).sword(-1,-.51f,-.151f),
                    .771f+.129f*cos(a)-p*.068f,.368f+.177f*sin(a),.312f+.057f*p,1.25f+.17f*cos(a));
        }
    }
    private void guard(){
        if(!near)return;
        float close=e(825,846),orbit=e(831,859),sw=sin(orbit*360),ct=cos(orbit*360);
        float push=e(887,905),clasp=e(854,875);
        float rx=v(821,-.27f,825,-.2f,831,.18f,834,.53f,841,.71f,845,.65f,851,.87f,855,.62f,859,.41f,863,-.55f,870,-.2f,877,-.43f,883,-.23f,893,-.26f,903,-.24f);
        float ry=v(821,.019f,827,-.017f,833,.231f,838,.582f,843,.424f,848,.032f,853,-.38f,858,-.43f,864,-.35f,869,-.486f,876,-.521f,891,-.18f,901,.01f);
        float draw=1-e(855,866);
        var a=actor(TIGER).body(-8+8*close,0,0)
            .chest(-7-16*close+19*push,9*sw,3*sw).head(7-17*close+13*clasp,-6*sw,-7*sw)
            .reach(true,rx,ry-.087f*sw*draw+.144f*(1-draw),.56f+.33f*push)
            .reach(false,-rx,ry+.127f*ct*draw-.116f*(1-draw),.576f+.323f*push)
            .legs(14+21*close,21+20*close,8+11*close,18+21*close,13+16*close)
            .air(.7f*close,1).face(f<843?Mood.FIGHT:f<865?Mood.GUARD:Mood.CAST);
        place(a,.501f,.521f+.04f*close,.867f+.043f*clasp-.149f*push,1);
    }
    private void contact(){
        float x=v(914,.863f,918,.683f,924,.481f,931,.287f,940,.104f,950,-.276f);
        float y=v(914,.216f,924,.536f,931,.646f,940,.872f,950,1.291f);
        float q=e(924,932);
        star(x+.213f-.135f*q,y-.169f+.068f*q,.054f+.016f*q,7*f,.113f+.047f*q,7);
        if(near){
            float v=e(914,924);
            place(actor(TIGER).body(84,-41,-26).reach(true,.081f,.331f,.924f).reach(false,-.16f,.32f,.886f)
                .legs(-21,14,13,42,18).face(q<.5f?Mood.CAST:Mood.SURPRISE),x-.168f-.103f*(1-v),y+.098f+.442f*(1-v),.11f+.061f*v,.99f);
        }
    }
    private void spiral(){
        float p=line(951,1009),sw=e(968,991);
        float x=.677f-p*.12f,y=.339f+.221f*sw;
        if(near){
            var a=actor(TIGER).body(153+63*sw,-13+61*sw,-14+74*sw).right(112+sw*31,46,14).off(119,43,25)
                    .legs(-33+21*sw,62,19,71,26).face(Mood.HURT).air(1,1);
            place(a,.414f-.123f*sw,.731f-.016f*sw,.372f+.037f*sw,.945f);
        }else for(int n=0;n<7;n++){
            int slot=n==0?RED:ORDER[n-1];
            float a=f*5.49f+60*n;
            float rad=n==0?0:.109f+.072f*sw;
            var u=dive(actor(slot),p).body(-144+64*cos(a),-24+sin(a)*14,-a+43);
            spin(u,204-sin(a)*14,.67f);
            place(u,x+.787f*rad*cos(a),y+rad*sin(a),.167f-.024f*p,1.076f+.052f*cos(a));
        }
    }
    private void stone(){
        if(f>1051)return;
        float p=line(1009,1046);
        float x=.935f-.781f*p,y=.049f+.781f*p;
        star(x+.282f,y-.223f,.049f,7*f,.14f,7);
        if(near)place(actor(TIGER).body(129,42,-58).right(129,31,8).off(135,46,22)
            .legs(-49,21,-29,56,23).face(Mood.HURT).air(1,1),x,y,.126f,.927f);
    }
    private void whirl(){
        if(!near)return;
        float h=v(1122,.475f,1142,.49f,1166,.484f,1176,.533f,1177,.751f,1198,.82f,1208,.678f,1209,.442f,1224,.398f,1233,.287f,1240,.237f);
        float x=v(1122,.448f,1134,.493f,1149,.413f,1167,.487f,1176,.45f,1177,.57f,1187,.496f,1197,.547f,1207,.44f,1209,.475f,1225,.497f,1245,.504f);
        float y=v(1122,.64f,1142,.617f,1169,.616f,1176,.61f,1177,.591f,1186,.47f,1207,.424f,1209,.221f,1227,.313f,1233,.562f,1243,.62f);
        place(vortex(actor(RED),f),x,y,h,1);
    }
    private void fall(){
        if(!near||f<1323)return;
        float bounce=e(1330,1342),roll=e(1342,1367),slam=e(1363,1374);
        float x=v(1323,.6f,1329,.514f,1337,.521f,1346,.652f,1353,.597f,1357,.491f,1365,.361f,1374,.435f,1389,.545f,1400,.644f);
        float y=v(1323,.42f,1332,.481f,1341,.481f,1349,.498f,1356,.603f,1365,.757f,1373,.853f,1382,.88f,1400,.912f);
        float ax=trace(f,21),ay=trace(f,22);
        if(ax>0&&f>=1334&&f<1370){x=.37f*ax+.63f*x;y=.37f*ay+.63f*y;}
        float h=v(1321,.014f,1327,.121f,1337,.231f,1349,.324f,1359,.419f,1367,.441f,1377,.541f,1399,.551f);
        float spin=v(1321,13,1336,41,1343,94,1351,162,1359,264,1367,312,1374,265);
        place(actor(TIGER).body(49+201*bounce+193*roll,12+52*roll-41*slam,spin)
            .chest(-37*roll,-17*slam,7).right(94-144*roll,34,37+35*roll).off(-51+99*roll,47,29)
            .legs(46*roll-37,41+27*bounce,-28+61*roll,27+45*bounce,29-19*slam)
            .face(slam>.29f?Mood.WEAK:Mood.HURT).air(1-slam,1),x,y,h,1);
    }
}
