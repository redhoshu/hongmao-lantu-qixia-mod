package com.guoman.dimension.client.rig;

import net.minecraft.client.renderer.MultiBufferSource;
import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionMoves.*;
import static com.guoman.dimension.client.rig.ScrollProps.*;

/** Five colours oppose a wall of shields. Separate two take-off groups, the lone sword, and two waves of defence. */
final class FiveWall extends ScrollScene {
    FiveWall(int frame,boolean alt,MultiBufferSource.BufferSource out){super(frame,alt,out);}
    private static final int[] FLY={THUNDER,PURPLE,RED,ICE,RAIN};
    private static final int[] LINE={THUNDER,RAIN,RED,ICE,PURPLE};
    private static final int[] SEAT={RED,THUNDER,PURPLE,ICE,RAIN};
    private static final int[] ARMY={METAL,WOOD,WATER,FIRE,EARTH};
    @Override void compose(){
        if(f<4308)line();
        else if(f<4325)stamp();
        else if(f<4378)turn();
        else if(f<4410)dip();
        else if(f<4439)ground();
        else if(f<4479)leap();
        else if(f<4501||f>=4517&&f<4549)overhead();
        else if(f<4517)last();
        else if(f<4578)ascend();
        else if(f<4606)shock();
        else if(f<4655)gather();
        else if(f<4679)troops();
        else if(f<4867)waterfall();
        else if(f<4909||f>=5258&&f<5289)order();
        else if(f<4999)emerge();
        else if(f<5046)deploy();
        else if(f<5104)spell();
        else if(f<5131||f>=5173&&f<5211)shieldwall();
        else if(f<5152||f>=5485&&f<5505)red();
        else if(f<5173||f>=5720)resist();
        else if(f<5258||f>=5545&&f<5615)front();
        else if(f<5393)stones();
        else if(f<5433)rage();
        else if(f<5485||f>=5647&&f<5681)dome();
        else if(f<5545)bear();
        else if(f<5647)struggle();
        else crash();
    }
    private void line(){
        float close=e(4295,4307),drop=e(4300,4308);
        int[] roles={RED,ICE,PURPLE,THUNDER,RAIN};
        for(int i=4;i>=0;i--){
            float k=sin(i*123),x=.43f+.119f*i-.016f*close;
            float h=1.2f-.135f*i;
            float y=.412f-.06f*i+.117f*drop+.094f*k;
            var a=actor(roles[i]).body(-5-11*close,-4-12*drop,-5*k)
                .head(1-11*drop,7,-4).chest(-11*drop,8,0)
                .reach(true,-.23f+.168f*close,.084f+.211f*close,.82f)
                .off(2+67*close,34+37*drop,19)
                .legs(21+11*drop,32,-7,15,16)
                .face(f<4302?Mood.CAST:Mood.BLINK)
                .sword(.01f+.061f*k,1,.016f).steel(.612f,.885f,7);
            place(i==0,a.pinFace(x,y),x,y,h,1.023f+i*.262f);
        }
        light(.77f,.008f);
    }
    private void stamp(){
        for(int i=0;i<3;i++){
            float t=e(4308+i*3,4315+3*i);
            cast(actor(i).bare().body(7+i*9,1,0).legs(37-39*t,32-19*t,8,13,19)
                .chest(-17,13,2),.69f-i*.296f,-1.06f+.227f*t-.214f*i,3.174f);
        }
        shatter(15,4313,4331,.36f,.869f,.839f,ROCK);
        ring(.52f,.94f,.611f*e(4310,4321),.657f);
    }
    private void turn(){
        float close=e(4325,4349),swivel=e(4345,4373),s=arc(4346,4373);
        float x=v(4325,.809f,4336,.736f,4346,.737f,4359,.632f,4377,.632f);
        float y=.467f+.111f*close+.049f*s;
        var l=actor(RED).body(-39+69*swivel,-21+11*swivel,-11+3*close)
            .head(1+11*swivel,-13*close,4).chest(-9,-21*s,4)
            .reach(true,.59f-.85f*close+.84f*swivel,.121f+.31f*s,.731f)
            .off(31-29*swivel,51+19*s,26)
            .face(f<4339?Mood.ALERT:f<4353?Mood.BLINK:Mood.FIGHT);
        float a=v(4325,128,4336,109,4354,135,4363,111,4370,123,4377,187);
        face(spin(l,a,.09f).steel(.623f,.761f,11),x,y,1.296f+.054f*s);
        var bear=actor(THUNDER).body(36-71*swivel,7,11*close).chest(-16,32*swivel,-7)
            .head(14,17*swivel,0).right(83-47*s,43+26*s,17).off(51+21*swivel,66,14)
            .face(Mood.FIGHT).sword(-.623f,.939f,.11f);
        rear(bear,.483f-.233f*swivel,.654f-.109f*close,.942f+.146f*close);
        if(f<4348){
            var l2=actor(PURPLE).body(72,-14,-3).head(21,-11,0)
                .right(71,13,19).off(21,41,21).sword(.421f,1,.119f);
            rear(l2,.13f-.448f*close,.691f,1.026f);
        }
        light(.842f,.008f);pan(.52f*swivel,.1f);
    }
    private void dip(){
        // The camera is low. The four surrounding fighters fold outwards, clearing
        // the centre before Changhong's one-footed turn and downward backswing.
        float drop=e(4383,4393),step=e(4379,4387),open=e(4388,4407);
        float rot=e(4378,4389),cross=e(4393,4401);
        float x=v(4378,.572f,4384,.624f,4391,.654f,4398,.65f,4408,.637f);
        float y=v(4378,.853f,4384,.732f,4390,.66f,4398,.595f,4407,.483f);
        var a=actor(RED).body(145-163*rot+18*cross,-15+18*open,-9+18*step-7*cross)
            .chest(-13+16*open,-13+42*cross,2).head(-6,3-14*cross,7-5*open)
            .reach(true,v(4378,.21f,4386,.11f,4390,-.65f,4397,-.72f,4401,.81f,4409,.9f),
                v(4378,-.39f,4387,-.19f,4393,.37f,4397,-.26f,4409,-.03f),.69f-.29f*cross)
            .off(24-48*cross,39+46*step,12)
            .legs(22+52*step,67,-7-14*open,21,23)
            .air(.44f,.62f).face(f<4397?Mood.BLINK:Mood.FIGHT);
        float sx=v(4378,.7f,4385,.464f,4388,.793f,4390,.592f,4395,.594f,4397,.96f,4399,.983f,4400,.293f,4409,.226f);
        float sy=v(4378,.729f,4384,.913f,4388,.353f,4390,.289f,4395,.279f,4397,.5f,4399,.481f,4400,.929f,4401,.947f,4409,.994f);
        face(a.meet(sx,sy,.142f).steel(.63f,.822f,9),x,y,.473f+.27f*open);
        for(int i=0;i<5;i++)if(i!=2){
            float side=(i-2)*.5f;
            float g=e(4383+i,4393+i);
            float j=.537f+side*(.464f+.205f*g)+.073f*sin(60*i);
            float h=.789f+.052f*cos(97*i)-.17f*step+.346f*g;
            var r=actor(FLY[i]).body((168-117*step+107*g)*(side>0?1:-1),-16-58*g,29*side+g*39*side)
                .chest(-6-21*g,31*side,-4).head(5+11*g,-13*side,7*side)
                .right(54+31*step,43+18*rot,17).off(13+51*g,69,4)
                .legs(33+36*step,53,-12,17,22)
                .air(.39f+step,step).face(Mood.CAST);
            rear(spin(r,92-49*side-66*step+137*g,.16f).pinFace(j,h),j,h,.48f+.144f*drop);
        }
        light(.628f,.007f);
    }
    private void ground(){
        float x=v(4410,.416f,4414,.372f,4419,.196f,4423,.248f,4429,.839f,4434,1.126f);
        float a=v(4410,169,4417,184,4422,195,4428,187,4435,171);
        prop(true,SWORD+ICE,x,-.187f,1.205f,1,0,0,a);
        pan(x-.559f,0);

    }
    private void leap(){
        boolean first=f<4459;
        int start=first?4439:4459;
        float u=t(start,start+19),lift=e(start,start+8);
        for(int i=0;i<2;i++){
            int role=first?(i==0?ICE:RAIN):(i==0?THUNDER:PURPLE);
            float x,y,h,theta,bank;
            if(role==ICE){
                x=v(4439,.611f,4445,.632f,4452,.548f,4458,.549f);
                y=v(4439,1.132f,4441,.937f,4445,.798f,4450,.745f,4458,.574f);
                theta=v(4439,159,4446,172,4454,163,4458,171);
                h=.574f+.117f*u;bank=-8+19*lift;
            }else if(role==RAIN){
                x=.941f-.097f*u;
                y=v(4439,1.032f,4441,.726f,4445,.471f,4451,.444f,4458,.257f);
                h=.652f+.121f*u;theta=132+24*u;bank=11+14*u;
            }else if(role==THUNDER){
                x=v(4459,.176f,4463,.305f,4466,.371f,4473,.245f,4478,.344f);
                y=v(4459,1.018f,4463,.265f,4466,.022f,4471,-.007f,4474,.097f,4478,.282f);
                h=.921f+.232f*u;bank=-18+22*u;
                theta=v(4459,21,4464,51,4469,47,4473,19,4475,14,4477,-47,4478,-56);
            }else{
                x=.729f+.113f*u;
                y=v(4459,1.106f,4463,.742f,4467,.706f,4472,.891f,4478,.844f);
                h=.519f+.198f*u;theta=42-36*u;bank=-15;
            }
            float cut=role==THUNDER?e(4475,4478):0;
            var a=actor(role).body(first?-58+21*i:46-34*i-24*cut,1+14*i,bank)
                .chest(-19+27*u,18,3).head(13-13*cut,-9,6)
                .reach(true,first?.86f:-.264f,first?.096f+.328f*i:.228f-.982f*cut,.801f-.229f*cut)
                .off(first?-41:21,first?83:41,12)
                .legs(89-61*u,68-19*u,-11-32*u,21,19)
                .air(.672f+u,1).face(Mood.FIGHT);
            face(spin(a,theta,.147f).steel(.567f,.81f,5),x,y,h);
        }
        light(.586f,.009f);pan(.212f*u,.151f*u);
    }
    private void overhead(){
        boolean first=f<4501;
        int start=first?4479:4517;
        float u=t(start,first?4501:4549);
        float r=(first?143:411)+u*216;
        int n=first?14:18;
        for(int i=0;i<n;i++){
            float a=i*360f/n+u*8,c=cos(a),s=sin(a);
            float radius=.588f+.036f*sin(i*53)+.09f*u;
            var l=actor(GUARD).body(42*s,-77,90+90*c)
                .right(22+69*u,41,17).off(32-42*u,41,13).head(13,0,6)
                .legs(26,35,16,31,27).face(Mood.SURPRISE);
            equip(false,l,.517f+.574f*c*radius,.498f+s*radius,.19f+.032f*s,1.74f,KNIFE,a+69);
        }
        for(int i=0;i<5;i++){
            float side=i<2?-1:1;
            float x=i==2?.493f:((i<2?.239f:.716f)+.093f*side*(u+.719f));
            float y=i==2?.474f:(i%2==0?.041f:.814f)+.213f*u*(i%2==1?1:-1);
            float h=i==2?.302f+.096f*u:.477f;
            var a=actor(FLY[i]).body(12,-81,i==2?r:73*i-16*u)
                .chest(-14,11,7).head(14,3,7).right(78,38,17).off(17,76,18)
                .legs(22,53,-26,27,11).air(1.32f,.87f).face(Mood.FIGHT);
            cast(spin(a,i==2?r-33:71*i,.3f),x,y,h);
        }
        light(.879f,.013f);
        ring(.51f,.477f,.201f+u*.933f,.94f);
        guard(.524f,.483f,.311f+.79f*u,.518f);
        sweep(.51f,.489f,.31f,r);hit(.511f,.481f,.248f,.636f);
    }
    private void last(){
        float u=t(4501,4516);
        for(int i=0;i<5;i++){
            var l=launch(actor(FLY[i]),.78f+.083f*sin(68*i))
                .body(i==2?33+116*u:145+32*i,7,-14+12*i)
                .sword(i==2?-.016f:-.61f+.256f*i,.919f,.031f);
            cast(l,.114f+i*.201f+.038f*sin(i*63),i==2?1.193f-.697f*u:.533f-.332f*u,
                i==2?.691f:.347f);
        }
        light(.826f,.014f);
    }
    private void ascend(){
        float u=t(4549,4578);
        for(int i=0;i<5;i++){
            var l=actor(FLY[i]).body(169+(i-2)*11,-4+7*sin(31*i),7*(i-2))
                .head(21,9,3).right(21,17,5).off(-14,33,14)
                .legs(63-39*u,68,-18,25,12).air(1.26f,1.319f)
                .sword(.031f*i-.097f,-.897f,.23f).steel(.57f,.793f,0);
            float y=v(4549,1.321f,4557,.62f,4563,.25f,4570,.021f,4577,-.402f);
            cast(l,.141f+.172f*i+u*.043f,y+.046f*sin(i*143),.687f-.419f*u);
        }
        light(.731f,.009f);pan(.09f*u,.396f*u);
    }
    private void shock(){
        float u=e(4578,4599),blink=arc(4583,4593);
        var a=actor(YOUNG).body(7,6+11*u,1).head(9+15*u,-3,-4)
            .right(11+39*blink,29,26).off(14+26*blink,27,33)
            .face(blink>.71f?Mood.BLINK:Mood.SURPRISE).air(.872f,.711f);
        face(a,.532f,.466f+.08f*blink,1.242f+.151f*u);
    }
    private void gather(){
        if(f<4635){
            float close=e(4606,4614),up=e(4616,4632);
            float r=v(4606,0,4615,29,4622,101,4630,161,4634,224);
            float x=.493f+.069f*up;
            float y=v(4606,.537f,4615,.459f,4622,.357f,4627,.492f,4632,.953f,4636,1.42f);
            for(int i=0;i<5;i++){
                float a=r+72*i,c=cos(a),s=sin(a);
                float d=.62f-.341f*close-.174f*up;
                var l=dive(actor(SEAT[i]),close).body(-38*s,-22-19*s,74*c)
                    .reach(true,.091f,.817f,.487f).off(-18,41,13)
                    .meet(x+c*d*.556f*(1-close),y+s*d*.41f*(1-close),.137f*s);
                place(s>0,l,x+d*c,y+.117f*up+.055f+d*.473f*s,.31f-.14f*up+.05f*s,1.316f-.14f*s);
            }
            light(.973f,.013f);
            hit(x,y,.211f+.096f*up,close);
            ring(x,y,.511f+.721f*up,pulse(4611,4615,4628,4634));
            beam(x,y,.017f+.018f*up,e(4617,4626));
        }else beam(.561f,1.14f,.019f+.016f*e(4640,4655),.813f);
        shatter(9,4609,4661,.517f,.791f,.941f,ROCK);
    }
    private void troops(){
        for(int i=0;i<5;i++){
            float up=e(4656+i*2,4664+i*2);
            var a=actor(SCOUT).body(-19,-11+26*up,-6+11*up).head(13+14*up,-8,6)
                .right(41,43,28).off(43,27,41).face(Mood.SURPRISE);
            boolean near=i%2==0;
            place(near,a,.227f+.213f*i,near?.979f-.096f*up:.891f,near?1.344f:.878f,near?.86f:1.61f);
        }
    }
    private void waterfall(){
        if(f<4696){
            hit(.567f,.814f-.721f*e(4686,4696),1.387f,1.027f*arc(4685,4696));return;
        }
        if(f<4760){pan(.316f,e(4696,4760));return;}
        float u=.759f*e(4760,4782)+.241f*e(4783,4845),show=e(4760,4784);
        prop(true,SWORD+GREEN,.62f,.893f-.657f*u,1.134f,1,-2,16+sin(f*3)*18,180);
        hit(.62f,.91f-.674f*u,.159f,.458f*show);
    }
    private void order(){
        boolean first=f<4909;
        int start=first?4867:5258;
        float lean=e(start+3,start+12),rise=first?e(4886,4895):e(5262,5270);
        float go=first?e(4881,4896):e(5268,5283);
        float nod=first?pulse(4872,4878,4884,4893):pulse(5257,5263,5266,5269);
        float blink=first?arc(4871,4883):arc(5270,5279);
        var a=actor(YOUNG).body(first?-11-17*rise:-8+7*go,-5-11*nod+8*rise,first?-2-14*rise:-2+1*rise)
                .head(3-7*nod+4*rise,first?-5+7*rise:9,2-5*rise)
                .chest(-7-6*nod+7*rise,first?6:1,1).right(-17+104*go,29+27*go,24)
                .off(-18+23*go,17+59*go,32)
                .face(blink>.48f?Mood.BLINK:first?(f<4888||f>=4897?Mood.FIGHT:Mood.CAST):f<5269?Mood.FIGHT:Mood.CAST)
                .air(1.36f,1.47f);
        if(first){
            float h=f<4897?1.932f+.489f*lean+.672f*rise:4.293f;
            face(a,.586f-.096f*rise+(f<4897?0:.098f),.561f+.27f*nod-.09f*go+(f<4897?0:.328f),h);
        }else{
            float h=v(5258,4.17f,5265,3.741f,5269,2.61f,5275,2.43f,5283,2.358f,5288,2.299f);
            float y=v(5258,.752f,5261,1.028f,5265,1.098f,5269,.655f,5275,.434f,5282,.466f,5288,.41f);
            face(a,.517f+.061f*nod,y,h);
        }
    }
    private UnionActor captain(int id,float thrust,float sway){
        return actor(id).body(31*sway,-13+16*thrust,16*sway)
            .chest(-14+16*thrust,19*sway,4).head(11,-18*sway,7)
            .right(56+31*thrust,54-21*thrust,23)
            .off(-29+87*thrust,61,22)
            .legs(71-43*thrust,71,-24,32,22)
            .face(Mood.CAST).air(1.17f,1.03f);
    }
    private void emerge(){
        if(f<4935)soldiers(12,false,.542f,1.021f,.104f,.176f,.83f,0);
        if(f<4986){
            float kick=e(4920,4933),bank=e(4936,4952),gone=e(4953,4968);
            var a=actor(YOUNG).body(-29-48*kick+69*bank,-6-26*kick,-6+48*bank)
                    .head(17,-9,6).chest(-6*bank,9,6).right(36+76*kick,21+21*bank,21).off(-32,47,22)
                    .legs(63,84,-27,22,23).face(Mood.CAST).air(1.58f,1.32f);
            float x=.632f+.039f*kick+.051f*bank+.47f*gone;
            float y=.994f-.728f*kick-.086f*bank-.273f*gone;
            rear(a,x,y,.242f+.16f*kick);
            ring(x,y,.133f+.218f*kick,(1-gone)*.783f);
        }
        shatter(18,4922,4961,.623f,.654f,.751f,ROCK);
        hit(.585f,.381f,.816f,.423f);
        if(f<4952)return;
        // Earth breaks the crust with a pick, flanked by metal and water. The
        // other two cross very close to the lens after the three dive out.
        if(f<4989){
            float fall=e(4958,4979);
            for(int i=0;i<3;i++){
                float j=i-1;
                float u=e(4951+i%2,4955),sink=e(4960+i*3,4973+i*5);
                float x=.553f+j*(.342f+.155f*fall)-.128f*sink;
                float y=.938f-.422f*u+.55f*sink+.064f*j*j;
                float h=.418f+.365f*u*(1-Math.abs(j)*.465f);
                var soldier=captain(i==0?WATER:i==1?EARTH:METAL,u,j)
                        .body(-16*j,-7-34*sink,11*j-38*sink)
                        .right(39-81*fall,64,12).off(133-14*sink,31+21*fall,17);
                equip(true,soldier,x,y,h,1+j*.077f,i==1?IRON:HALBERD,39*j-21);
            }
        }
        if(f>=4971){
            float u=t(4971,4998);
            var fire=captain(FIRE,.7f,-.239f).body(61,-25,29).right(42,77,15).off(-29,68,9);
            cast(fire,1.172f-1.681f*u,.936f+.339f*arc(4975,4983)-.247f*u,.719f+.559f*u);
        }
        if(f>=4988){
            float u=e(4988,4997);
            var wood=captain(WOOD,1,.33f).body(-21,6,21).head(9,6,13);
            face(wood,.985f-.706f*u,.364f+1.199f*u,2.691f+3.24f*u);
        }
    }
    private void curtain(int n,float peak,float step,float x,float y,float size,float decay){
        for(int j=n-1;j>=0;j--){
            float s=sin(j*136),u=t(peak+step*j,peak+step*j+11);
            float h=size/(1+.087f*j);
            float x0=x+(.586f*h)*j;
            float y0=y-.42f*(size-h);
            var a=actor(SCOUT).body(-28+6*s,-13+24*u,7*s*decay)
                .chest(-13*decay,7,3).head(16*u,-9,6*s)
                .reach(true,.35f,-.41f+.536f*u,.713f)
                .off(59,18,12).legs(37,58,-9,29,19)
                .face(u>.44f?Mood.GUARD:Mood.SURPRISE);
            equip(false,a,x0,y0+.025f*decay*s,h,1.57f+.153f*j,BARRIER,13+16*(1-u));
        }
    }
    private void deploy(){
        float u=e(5000,5045);
        curtain(16,4999,1,.068f,.528f,.857f,.71f);
        for(int i=0;i<5;i++){
            float arrive=t(5011+5*i,5031+5*i);
            if(arrive>.999f||arrive<.001f)continue;
            float x=.263f+.151f*sin(i*59)+.127f*arrive;
            var a=captain(ARMY[i],arrive,-.21f).body(151+22*arrive,-5+21*arrive,11*sin(i*47))
                    .right(132-61*arrive,47,13).off(138-27*arrive,41,6);
            cast(a,x,-.42f+arrive*1.241f,.81f+.13f*arrive);
        }
        ring(.278f,.699f,.117f+.291f*u,.717f);
        guard(.354f,.764f,.329f+.267f*u,.74f);
        hit(.319f,.914f,.379f,.543f*arc(5018,5046));
    }
    private void spell(){
        if(f<5061){
            float u=e(5046,5057),pull=e(5057,5060);
            var a=captain(FIRE,u,-.611f).body(51,-7,-14).reach(true,.751f,.68f,.29f)
                    .reach(false,-.491f,.691f,.566f).face(Mood.CAST);
            cast(a,-.206f+.489f*u,.917f-.383f*u,1.383f+.27f*pull);
            rear(captain(WOOD,u,.7f).body(51,9,16),.331f,.987f,.667f);
            rear(captain(WATER,u,.6f).body(-49,6,21).reach(true,.89f,.271f,.317f),
                    .852f-.071f*u,1.11f-.307f*u,.643f);
            guard(.312f,.356f,.199f+.176f*u,.79f);
            hit(.438f,.419f,.478f,.773f*u);
            return;
        }
        if(f<5074){
            boolean left=f<5067;
            float u=e(5061,5073);
            var palm=actor(left?FIRE:WATER).armsOnly(0).body(left?171:-152,29,left?21:-33)
                    .right(128-24*u,21,8);
            float x=left?.193f:.917f;
            cast(palm.pinGrip(x,.783f-.211f*u),x,.628f,4.596f);
            hit(x,.76f-.19f*u,.781f,1.04f);
            return;
        }
        float surge=e(5074,5086),pull=e(5086,5090);
        float x=.59f-.048f*surge,y=.941f-.327f*surge+.384f*pull;
        var gold=captain(METAL,surge,-.06f).body(-26+26*surge,-4,2)
                .right(16+59*surge,41+33*surge,9).off(45+63*surge,63,11)
                .legs(32,41,21,41,29);
        cast(gold,x,y,1.117f-.751f*pull);
        for(int i=0;i<4;i++){
            float j=i-1.5f;
            var a=captain(ARMY[1+i],surge,j*.412f).body(-j*21,-11,-21*j);
            rear(a,.554f+j*(.46f-.293f*pull),.627f+.363f*pull+.093f*sin(126*i),.71f-.378f*pull);
        }
        guard(x,y,.403f+.394f*surge,.816f-.534f*pull);
        sweep(x,y,.583f-.194f*pull,24*f);
        ring(x,y,.422f+.423f*surge,.771f);
    }
    private void shieldwall(){
        float u=arc(f<5131?5104:5173,f<5131?5131:5211);
        for(int j=0;j<15;j++){
            float v=sin(j*41+17*f);
            float h=.357f-.011f*j;
            var guard=actor(SCOUT).body(-51,-23+u*13,17*u).head(18,6,4)
                .right(73+9*v,22,24).off(84,21,17).legs(42,48,-23,37,18).face(Mood.GUARD);
            float x=.08f+.077f*j-.000876f*j*j;
            equip(false,guard,x,.931f+.039f*v,h,2.017f+.031f*j,BARRIER,27+9*u);
        }
        float x=.514f+.017f*u,y=.784f+.039f*sin(17*f);
        beam(x,y,.022f+.014f*u,1);
        hit(x,y,.383f+.138f*u,.776f+.263f*u);
        guard(.544f,1.089f,.522f+.036f*u,.812f);
        ring(x,y,.494f*u,.546f);
    }
    private void red(){
        int from=f<5173?5131:5485;
        float u=e(from,from+13),w=e(from+11,from+19);
        var l=actor(RED).body(11+13*u,-4-6*u,-18+6*w)
            .head(2+4*u,1,6).chest(3+4*w,3,0)
            .reach(true,-.539f,.067f,.707f)
            .reach(false,-.083f,.351f,.838f)
            .face(f<5138?Mood.BLINK:u<.77f?Mood.FIGHT:Mood.TALK).air(1.2f,1.08f)
            .sword(.72f,-.875f,.185f);
        face(l,.415f+.037f*w,.411f+.049f*u,2.231f+.147f*u);
        light(1.03f,.029f);
        hit(.813f,.786f,.369f,.737f*u);
        guard(.73f,.73f,.324f,.867f*u);
    }
    private void resist(){
        boolean reprise=f>=5720;
        float snap=reprise?1:t(5156,5158),strain=reprise?0:arc(5152,5165);
        for(int i=0;i<5;i++){
            int role=LINE[i];
            float x=.19f+i*.235f+.015f*cos(i*86)+.045f*strain;
            float y=(i==2?.398f:.451f)+.032f*sin(i*174)+.049f*strain;
            var a=actor(role).body(27-14*i,-26-7*strain,12*(i-2))
                .chest(-16-8*strain,13-5*i,5).head(i==2?39*snap-17:13,-7,1)
                .reach(true,.217f*(i-2),-.487f,.704f)
                .reach(false,-.13f-.35f*strain,-.49f+.63f*strain,.76f)
                .legs(37,57,-18,26,23).air(1.1f,.98f)
                .face(i==2?(snap<.5f?Mood.BLINK:Mood.ALERT):Mood.FIGHT)
                .meet(.686f,1.137f,.097f);
            place(i==2,a.pinFace(x,y),x,y,.823f+.093f*cos(i*177),1.07f+.191f*Math.abs(2-i));
        }
        light(1.114f,.016f);
        hit(.666f,1.086f,.447f,.76f);
        if(reprise){
            float v=t(5720,5725);
            for(int i=0;i<2;i++)prop(true,ROCK,.23f+.49f*i,.141f-.391f*v+.061f*i,
                .216f,.721f,11+117*v,42,19+147*v);
            if(f>=5722)prop(true,ROCK,.09f-.176f*v,1.213f-.34f*v,.824f,.703f,16,16,6+77*v);
        }
    }
    private void front(){
        boolean close=f<5234||f>=5545&&f<5584;
        if(close){
            int start=f<5234?5211:5545;
            float u=e(start,start+22),s=sin(19*f);
            for(int i=0;i<3;i++){
                float x=.124f+.421f*i-.157f*u;
                var a=actor(SCOUT).body(-17,4+8*s,7*s).chest(-14,14,6).head(6+11*u,-8,-6)
                    .right(56+17*u,36,18).off(67,29,33)
                    .face(u>.617f?Mood.HURT:Mood.GUARD);
                place(false,a.pinFace(x,.344f+.051f*s),x,.59f,1.314f+.081f*i,1.19f+.143f*i);
            }
            for(int i=0;i<2;i++){
                float x=.293f+.489f*i-.132f*u;
                prop(true,BARRIER,x,.769f+.051f*s,.866f,.713f,12,36,18+6*s);
            }
            guard(.387f,.687f,.686f,.202f);
        }else{
            boolean gold=f>=5584;
            int start=gold?5584:5234;
            float u=e(start,start+25),rise=arc(start,start+24);
            var l=captain(gold?METAL:FIRE,u,-.63f).body(-28,4+26*rise,26*rise)
                .head(15,8,-7).face(u>.516f?Mood.HURT:Mood.GUARD);
            face(l,.342f+.13f*u,.452f-.088f*rise,1.563f+.27f*u);
            rear(captain(gold?EARTH:WOOD,u,.29f),.801f,.941f,.978f);
            shatter(11,start-5,start+31,.572f,.831f,.933f,ROCK);
            hit(.127f,.364f,.652f,.527f*u);
            if(gold)prop(true,ROCK,.817f-.429f*rise,.12f-.13f*u,.477f,.631f,27+97*u,11,54*rise);
        }
    }
    private void stones(){
        if(f>=5380){
            if(f<5385){
                float u=e(5380,5385);
                prop(true,LOG,.283f+.425f*u,.672f-.41f*u,.377f+u,.811f+u*.231f,39,24,81+154*u);
                shatter(7,5379,5388,.488f,.449f,1.41f,ROCK);
            }else{
                float u=e(5385,5392);
                for(int i=0;i<2;i++){
                    int n=i*2-1;
                    var paw=actor(YOUNG).armsOnly(i).body(180,29,-17*n)
                        .right(119-19*u,31-11*u,9).off(119-19*u,31-11*u,9);
                    float px=.51f-n*(.277f-.063f*u),py=.368f-.036f*n-.051f*u;
                    cast(i==0?paw.pinGrip(px,py):paw.pinLeft(px,py),px,py,4.31f);
                }
            }
            return;
        }
        float charge=e(5290,5329),drive=e(5366,5377),tilt=sin(f*19);
        float y=v(5289,.773f,5295,.561f,5308,.528f,5328,.515f,5333,.597f,5353,.634f,5366,.716f,5368,.349f,5378,.759f,5392,1.438f);
        float x=v(5289,.851f,5298,.499f,5314,.641f,5322,.751f,5331,.743f,5333,.682f,5366,.657f,
            5368,.552f,5392,.399f);
        var a=actor(YOUNG).body(-68+42*charge+14*drive,-6+13*charge,-6+11*drive)
            .head(17-19*charge,-6,1).chest(-11+14*drive,9*tilt,2)
            .reach(true,.84f-.431f*drive,.31f+.217f*drive,.432f+.372f*drive)
            .reach(false,-.76f+.137f*drive,.292f+.281f*drive,.311f+.478f*drive)
            .legs(42,71,16,29,29).air(1.416f,1.278f)
            .face(drive>.47f?Mood.FIGHT:Mood.CAST);
        if(f<5367)cast(a,x,y,.63f+.176f*charge-.387f*e(5322,5339));
        else face(a,.758f-.044f*drive,.596f-.361f*drive,1.639f+2.46f*drive);
        if(f<5367){
            for(int i=0;i<14;i++){
                float u=t(5289+2*i,5344+i),phase=i*127+u*229;
                float h=(.128f+.097f*sin(174*i))*(.21f+.979f*u);
                if(u<1)prop(i%3!=0,ROCK,.655f+.441f*cos(phase),1.19f-1.35f*u+.278f*sin(phase),h,
                     1.211f-.511f*sin(phase),91*u,phase,21*i+267*u);
            }
            prop(true,IRON,.752f,.952f+.421f*charge,.742f,.741f,9,31,-41);
            if(f>=5332){
                float p=t(5332,5366);
                prop(true,BRANCH,.179f+.171f*p,.512f,.823f,.632f,11,3,-12+p*9);
                prop(true,LOG,.067f+.86f*p,.863f-.412f*p,.685f,.714f,37,21,93+34*p);
                prop(true,ROCK,.884f-.581f*p,.219f+.457f*p,.257f,.53f,53,19,42+p*137);
            }
        }
        guard(x,.517f,.371f+.137f*drive,f<5367?.291f+.277f*charge:.067f);
        hit(x,.507f,.327f,f<5367?.46f*charge:.087f);
    }
    private void rage(){
        float show=e(5393,5405),s=sin(f*31);
        var a=actor(YOUNG).body(-11+21*show,-6+3*show,-7+6*show)
            .head(-1+5*show,3,4).chest(-4,7,1)
            .right(116,36,11).off(154,37,19)
            .face(f<5396?Mood.BLINK:Mood.FIGHT);
        face(a,.783f-.122f*show,v(5393,.929f,5399,.372f,5404,.283f,5415,.43f,5429,.559f)+.014f*s,3.823f+.23f*show);
        
    }
    private void dome(){
        boolean panic=f>=5647;
        int start=panic?5647:5433;
        float press=e(start,start+(panic?27:44)),jolt=sin(19*f)*.021f;
        float x=.673f-.017f*press,y=.771f+.063f*press;
        float r=.32f-.047f*press+.013f*sin(f*17);
        for(int i=0;i<14;i++){
            float a=22+10*i,s=sin(a);
            var guard=actor(SCOUT).body(-36+7*i,21,0).right(92,31,16).off(84,33,17)
                .legs(32,27,-11,23,14).face(Mood.GUARD);
            equip(false,guard,x+.036f*(i-7),y+.177f-.12f*s,.207f,1.797f+.022f*i,BARRIER,29);
        }
        float tx=x-.126f,ty=y-.76f*r+jolt;
        beam(tx,ty,.014f+.008f*press,1.157f);
        for(int i=0;i<5;i++){
            float theta=72*i+f*7,dx=cos(theta),dy=sin(theta);
            rear(dive(actor(i),1).body(22*dx,-38,-151+21*dy)
                .meet(.289f,.296f,.084f),.241f+.033f*dx,.214f+.041f*dy,.078f);
        }
        guard(x,y,r,.986f);hit(tx,ty,.223f+.277f*press,.891f);
        ring(x,y,r+.047f,.748f);
        if(panic)shatter(12,5659,5696,tx,ty,.893f,ROCK);
    }
    private void bear(){
        // The palm turns over twice as the camera tracks right. Follow its projected
        // position for the hot core rather than keeping it at a screen coordinate.
        float brace=e(5514,5521),pan=e(5518,5539),thrust=arc(5519,5533);
        float x=v(5505,.39f,5516,.309f,5521,.247f,5526,.131f,5536,-.051f,5544,-.093f);
        float y=.328f+.05f*brace+.048f*thrust;
        var a=actor(THUNDER).body(13+26*brace,-4+16*brace,-3+9*brace)
            .chest(-9+9*brace,8,2).head(-8+14*brace,-9+11*pan,-3)
            .right(24+57*pan,41,21)
            .reach(false,-.804f-.117f*brace,.54f+.241f*brace+.039f*thrust,.43f+.218f*brace)
            .face(brace>.528f?Mood.BLINK:Mood.SURPRISE).air(.827f,.67f)
            .meet(.698f,1.55f,.081f);
        face(a,x,y,1.628f);
        var doctor=actor(RAIN).body(-9,-17,0).chest(-17,0,0).head(-6,21,0)
             .right(61,31,9).meet(.651f,1.326f,.15f);
        float b=.939f-.377f*pan;
        rear(doctor.pinFace(b,.932f),b,.932f,1.207f);
        if(f>=5511)face(actor(RED).body(-57,-11,0).head(3,-3,4)
                .right(68,19,8).face(Mood.CAST).meet(.651f,1.398f,.13f),
             1.14f-.151f*pan,.427f+.102f*thrust,1.305f);
        light(.861f,.011f);
    }
    private void struggle(){
        float u=e(5616,5646),s=sin(23*f);
        var a=actor(YOUNG).body(-21+64*u,13-21*u,7*s)
            .head(7+19*u,11,-6).chest(-17,23,8)
            .right(117,13,9).off(91,37,7).face(Mood.HURT).air(1.27f,1);
        face(a,.364f+.321f*u,.931f-.412f*u,1.53f);
        for(int i=0;i<3;i++){
            float x=.181f+.387f*i+.031f*s;
            prop(true,BARRIER,x,.902f+.054f*s,.841f,.643f,-16,-11,4*s);
        }
        guard(.481f,.623f,.691f,.66f);
        hit(.283f,.485f,.611f,.452f);
    }
    private void crash(){
        float u=e(5703,5721);
        for(int i=0;i<4;i++){
            float x=.144f+.266f*i,k=sin(131*i);
            cast(captain(ARMY[i],.36f,k).body(-39*Math.signum(k),-27-113*u,3*k+33*u)
                .head(29,-11,0).face(Mood.HURT),x+.199f*k*u,.916f-.114f*k+.534f*u,.961f);
            prop(true,ROCK,x+.433f*k*u,.231f+.171f*k-.241f*u,.501f+.121f*k-.336f*u,.714f,37+171*u,17*i,17+143*u);
        }
        shatter(26,5701,5730,.36f,.416f,1.236f,ROCK);
        guard(.329f,.711f,.436f,.534f);
        hit(.41f,.438f,.455f,.232f+u);
    }
}
