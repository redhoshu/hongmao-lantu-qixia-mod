package com.guoman.dimension.client.rig;

import net.minecraft.client.renderer.MultiBufferSource;
import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionMoves.*;
import static com.guoman.dimension.client.rig.ScrollProps.*;

/** Sunset. Ice and Rain cross left, the next three rise together. Red is last. The seventh sword is a reflection. */
final class SixBamboo extends ScrollScene {
    SixBamboo(int frame,boolean alt,MultiBufferSource.BufferSource out){super(frame,alt,out);}
    private static final int[] LINE={THUNDER,PURPLE,GREEN,ICE,RAIN};
    private static final float[] X={.538f,.949f,.266f,.954f,.196f,.621f};
    private static final float[] Y={.816f,.521f,.467f,1.13f,1.08f,.348f};
    private static final float[] YAW={167,-68,77,-151,135,-7};
    @Override void compose(){
        if(f<5747)greet();
        else if(f<5795)rally();
        else if(f<5829)step();
        else if(f<5851)pair();
        else if(f<5884)three();
        else if(f<5910)alone();
        else if(f<5942)whirl();
        else if(f<5971)lift();
        else if(f<5998)cross();
        else if(f<6042)cloudbreak();
        else reflection();
    }
    private void greet(){
        float s=e(5726,5745),cut=e(5735,5743);
        for(int i=0;i<LINE.length;i++){
            float dx=i==0?.173f:i==1?.33f:i==2?.628f:i==3?.851f:1.162f;
            var a=salute(actor(LINE[i]),1-cut,.1f).body(93-41*i,0,9-4*i)
                .sword(i<2?.85f:-.76f,.61f-.83f*cut,.32f);
            rear(a,dx+(dx-.58f)*1.03f*s,.993f-.203f*s+.26f*cut,.498f+.16f*s);
        }
        float angle=v(5726,37,5731,84,5735,26,5738,-59,5741,-157,5746,-158);
        var red=actor(RED).body(11-34*cut,-4,4-9*cut).head(-5,4,-2)
            .chest(3-18*cut,-19+33*cut,5)
            .reach(true,.627f*cut-.47f*(1-cut),.71f-1.058f*cut,.65f)
            .off(51-13*cut,26+55*cut,29-15*cut)
            .legs(14+cut*13,18,-9,17,16).air(.19f,.39f).face(Mood.FIGHT);
        spin(red,angle,.34f).steel(.53f,1.05f,-8);
        face(red,.567f+.064f*s,.84f-.335f*s,.642f+.556f*s);
        pan(-.14f*s,.12f*s);light(.487f,.012f);
    }
    private void rally(){
        float slide=e(5747,5794),turn=e(5766,5782),low=arc(5755,5778);
        for(int i=0;i<6;i++){
            float d=sin(117*i),a=turn*179+11*d;
            float x=X[i]-.048f*slide-(X[i]-.55f)*.173f*slide;
            float y=Y[i]-.05f*slide+.05f*low;
            float h=(.369f+.217f*Y[i])*(1-.23f*slide);
            var n=actor(i).body(YAW[i]+a,-34+16*turn,8*d+21*low)
                .head(24-19*turn,3*d,4).chest(-5-29*low,13*d-18*turn,3)
                .right(66+33*low,19+61*turn,22).off(-11+27*turn,34+47*turn,18)
                .legs(11+46*low,26+25*low,-24,17+34*low,26)
                .face(Mood.CAST).air(.64f,.591f);
            spin(n,74+81*d+turn*132-47*low,.23f).steel(.619f,.846f,0);
            place(i==RED||i==RAIN||i==THUNDER,n,x,y,h,1.73f-.768f*Y[i]);
        }
        float r=e(5747,5768);
        ring(.55f,.777f,.314f+.659f*r,.826f*(1-r));
        pan(-.047f*slide,-.23f*slide);light(.51f,.009f);
    }
    private void step(){
        float u=e(5795,5804),jump=e(5802,5825);
        var a=actor(RAIN).bare().body(50-17*u,0,6).chest(-9,0,-8)
            .legs(29-31*u-7*jump,19+19*u,11-26*u,27,23+3*jump);
        cast(a,.542f,-1.12f+.197f*u-1.33f*jump,4.37f);
        shatter(9,5799,5816,.53f,.948f,.952f,ROCK);
        ring(.5f,.887f,1.23f*e(5797,5812),.424f*pulse(5797,5801,5805,5815));
    }
    private void pair(){
        float q=t(5829,5851),fly=e(5829,5838),p=e(5837,5847);
        var rain=actor(RAIN).body(-57-23*p,-8+19*p,-17+33*p)
            .head(11,-12,-9).chest(-6,-13,9)
            .reach(true,.38f,.321f+.433f*p,.777f).off(-26-43*p,47,35)
            .legs(52+31*p,71-35*p,-17,45,19)
            .face(Mood.FIGHT).air(1,1).sword(-.81f,.735f-.441f*p,-.19f).steel(.69f,1,17);
        var ice=actor(ICE).body(-62+43*p,-8,13-11*p)
            .head(5,-18,5).chest(-7,-19,0)
            .reach(true,.541f,.28f*p,.738f).off(15,51+31*p,13)
            .legs(-18,29,48+19*p,51,16)
            .face(Mood.FIGHT).air(1.31f,1.11f).sword(-.94f,.071f+.164f*p,-.13f);
        cast(rain,1.043f-.276f*q,1.15f-.676f*fly-.137f*p,.879f+.135f*p);
        rear(ice,.723f-.295f*q,1.35f-.637f*fly-.135f*p,.647f+.091f*q);
        light(.738f,.014f);
    }
    private void three(){
        float q=t(5851,5884),a=e(5851,5859),b=e(5860,5875),p=e(5870,5884);
        for(int i=0;i<3;i++){
            int role=LINE[i];float s=i==0?1:i==1?-1:0;
            float rot=360*b-54*p;
            float yaw=58+rot-38*i,angle=46-18*i+132*b-29*p;
            var n=actor(role).body(yaw,-11+9*b,-11+8*i+19*p)
                .chest(-7+5*b,17*s,9*b).head(7,-8*s,1)
                .right(67+51*a-43*b,23+49*b,22-8*p).off(-21,42+36*b,23)
                .legs(61-28*b,41,-18,46+11*a,13+4*i).face(Mood.FIGHT).air(1.135f,1);
            spin(n,angle-9*i,.179f-.511f*p).steel(.67f,.981f,0);
            float x=(i==0?.23f:i==1?.69f:1.03f)+.146f*q;
            float y=1.202f-.753f*a+.156f*i-.639f*p;
            place(i==0,n,x,y,i==0?.816f:.662f,1.09f+.37f*i);
        }
        pan(.019f,-.563f*q);light(.669f,.012f);
    }
    private void alone(){
        float q=t(5884,5910),s=e(5886,5913);
        for(int i=0;i<5;i++){
            float v=sin(i*173),x=(.09f+i*.195f);
            var a=launch(actor(LINE[i]),.714f+.267f*q)
                .body(133+17*i+q*315,4,11*v).sword(.58f-.17f*i,.528f,-.541f);
            rear(a,x+(x-.52f)*(.173f-.29f*s),.133f+.048f*v+.27f*s+.189f*(1-i*.2f),.41f-.19f*s);
        }
        float spin=742*q;
        var n=actor(RED).body(spin,-9,7*sin(spin))
            .chest(-6,9,4).head(5,-7,4).right(89,53,23).off(-21,76,11)
            .legs(51-28*s,58,-17,24,21).air(1.21f,1.04f)
            .face(Mood.CAST).sword(-cos(spin),.43f+.19f*s,sin(spin));
        cast(n,.607f-.014f*s,1.076f-.577f*s,.716f-.378f*s);
        pan(.06f*q,-.32f*q);light(.817f,.012f);
    }
    private void whirl(){
        float q=t(5910,5942),circle=t(5910,5920),u=e(5912,5941),s=1-u;
        float spin=q*702+37;
        float h=.479f+.216f*q,x=.569f+.014f*q,y=.524f+.044f*q;
        var n=actor(RED).body(13,-93,spin).head(14,8,0)
            .chest(-11,21,17).right(78,55,12).off(3,61,23)
            .legs(43,57,-15,19,16).air(1,1).face(Mood.CAST);
        spin(n,spin+34,.15f).steel(.63f,.931f,0);cast(n,x,y,h);
        for(int i=0;i<5;i++){
            float angle=163+72*i+32*u;
            float dx=x+cos(angle)*(.631f-.304f*u),dy=y+sin(angle)*(.879f-.489f*u);
            var a=actor(LINE[i]).body(26,-88,angle+233+q*425)
                .head(23,-5,0).right(75,46,38).off(-19,39,36)
                .legs(32,46,-17,19,13).face(Mood.FIGHT).air(1,1);
            spin(a,angle+152+q*367,.167f);rear(a,dx,dy,.457f+.115f*sin(i*111));
        }
        ring(x,y,.294f+.878f*circle,.961f*(1-circle));
        hit(x,y,.206f+.082f*q,.819f*s);
        light(.781f,.013f);
    }
    private void lift(){
        float q=t(5942,5971),s=e(5942,5966);
        for(int i=0;i<6;i++){
            int role=i==0?RED:LINE[i-1];
            float x=i==0?.584f:i==1?.191f:i==2?.386f:i==3?.64f:i==4?.812f:.978f;
            float h=i==0?.556f:i==1?.728f:.441f+.063f*sin(i*123);
            float y=.61f+.134f*sin(i*122)+.134f*q-.989f*q*q-.14f*s;
            float angle=(i%2==0?1:-1)*q*638+9+YAW[role];
            var a=launch(actor(role),.46f+.51f*q).body(angle,12*s,6*sin(angle))
                .sword(cos(angle)*.817f,.23f+.711f*s,sin(angle)*.61f);
            place(i==0||i==1,a,x-.082f*s,y,h,1.84f-h);
        }
        pan(.085f*s,-.57f*q);
        light(.645f,.014f);
    }
    private void cross(){
        // Follow the converging grips, then the upward pan away from all six swords.
        float u=e(5971,5979),turn=t(5977,5997),rise=e(5982,5993),drop=e(5990,6001);
        float x=.549f+.026f*u, y=.527f-.149f*u-.122f*rise+.958f*drop;
        for(int i=0;i<6;i++){
            int id=switch(i){case 0->RED;case 1->THUNDER;case 2->PURPLE;case 3->ICE;case 4->GREEN;default->RAIN;};
            float angle=-8+i*60+turn*36,dx=cos(angle),dy=sin(angle);
            float r=(.739f-.461f*u-.122f*rise)*(1+.217f*dy);
            float cx=x+r*dx/RiverScroll.WIDE,cy=y+dy*r*(.578f-.339f*rise)+rise*.183f;
            float h=(.392f-.103f*rise)*(1+.201f*dy);
            var n=dive(actor(id),u)
                .body(-dy*76+11,-41+21*rise,dx*(91-49*rise)+32*dy)
                .reach(true,.131f,.734f,.618f).off(-36,37+7*dy,17)
                .legs(13+14*dy,31,-11-13*dx,21+9*dx,19)
                .meet(x+.26f*(1-u)*dx,y+.207f*(1-u)*dy,.16f*dy+.021f)
                .steel(.679f,.941f,9);
            place(dy>=0,n,cx,cy,h,1.473f-.297f*dy);
        }
        hit(x,y,.089f+.111f*u,.271f+.563f*u);
        ring(x,y,.095f+1.126f*t(5979,5990),pulse(5978,5981,5988,5991));
        beam(x,y,.024f,e(5984,5991));
        light(.987f,.012f);
    }
    private void cloudbreak(){
        float rise=t(5998,6036);
        beam(.582f,1.114f-.969f*e(6031,6036),.019f+.014f*rise,1-.317f*rise);
        pan(0,-rise);
    }
    private void reflection(){
        float settle=e(6043,6074),fade=e(6041,6050);
        prop(true,SWORD+WIND,.588f,.264f+.041f*settle,.672f*fade,1,0,5+17*settle,180);
        if(f<6109)return;
        // These are the four visible faces in the dissolve, not six static portraits.
        int id=f<6144?RED:f<6186?ICE:f<6225?RAIN:THUNDER;
        float u=switch(id){case RED->t(6109,6142);case ICE->t(6144,6179);case RAIN->t(6186,6216);default->t(6225,6255);};
        float x=switch(id){
            case RED->v(6109,-.29f,6116,.197f,6121,.493f,6130, .966f,6142,1.414f);
            case ICE->v(6144,-.257f,6152,.239f,6159,.541f,6168,.955f,6179,1.416f);
            case RAIN->v(6186,-.264f,6192,.162f,6198,.457f,6205,.836f,6216,1.468f);
            default->v(6225,-.231f,6232,.169f,6236,.391f,6241,.696f,6248,1.096f);
        };
        float h=id==THUNDER?2.721f:id==ICE?3.102f:id==RED?2.907f:2.437f;
        var a=actor(id).body(9,-1,2).head(-3,6+u*3,1)
            .chest(-9,-11,3).right(94,56,10).off(29,53,13)
            .face(id==RED||id==THUNDER?Mood.ALERT:Mood.TALK).air(.14f,.18f);
        if(id!=THUNDER)a.bare();else a.sword(.091f,1,-.14f).steel(.541f,.91f,-31);
        rear(a.pinFace(x,id==RAIN?.452f:id==THUNDER?.491f:id==RED?.492f:.504f),.5f,.5f,h);
    }
}
