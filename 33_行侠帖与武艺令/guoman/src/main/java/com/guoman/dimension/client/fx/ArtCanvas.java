package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.epic.ArtScore;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static com.guoman.dimension.volumes.qixia.epic.ArtScore.ramp;
import static java.lang.Math.*;

/** Choreography is evaluated from the source frame. No accumulated particle simulation:
 * a reverse seek yields the same number, position and phase of every blade and arrow. */
final class ArtCanvas extends ArtGeometry {
    private final MartialLibrary.Drawing draw;
    private final ArtScore.Track track;
    private final Vector3f body,basePoint,palm,other,hilt,edge;
    private final float f;
    private final int seed;
    private static Vector3f local(Vector3f raw,float yaw,Vector3f fallback){
        return raw==null?fallback:new Vector3f(raw).rotateY(yaw);
    }
    ArtCanvas(Matrix4f base,float yaw,int quality,MartialLibrary.Drawing drawing){
        super(base,quality);
        draw=drawing;track=draw.pose.track();f=ArtScore.cel(draw.pose.f());
        seed=(int)(f*.57);
        double height=draw.actor.getBbHeight();
        body=v(0,height*.53,0);
        double lift=draw.rehearsal?draw.pose.height():draw.liveTick>=0?track.liveHeight(draw.liveTick):0;
        basePoint=v(0,.055-lift*track.peak(),0);
        palm=local(draw.right,yaw,v(-.38,.64*height,.39));
        other=local(draw.left,yaw,v(.38,.64*height,.39));
        hilt=local(draw.hilt,yaw,palm);
        edge=local(draw.tip,yaw,off(hilt,-.31,1.12,.16));
    }
    void paint(){
        if(draw.single!=null)paint(draw.single);
        else for(var layer:track.layers())if(f>layer.on()&&f<layer.off())paint(layer);
    }
    private void paint(ArtScore.Layer layer){
        if(draw.isolate!=null&&track.cue(draw.isolate)!=layer)return;
        float k=draw.opacity*layer.strength(f)*(draw.single==null?ArtScore.gain(draw.pose.f()):1),u=layer.progress(f);
        if(k<.006f)return;
        int rgb=draw.override<0?layer.color():draw.override;
        switch(layer.shape()){
            case "edge" -> {
                var root=mix(hilt,edge,.12f);
                boolean red=track.key().equals("changhong");
                float hot=red?ramp(f,57,65)*(1-ramp(f,112,128))+ramp(f,251,268)*(1-ramp(f,296,301)):0;
                core(root,edge,.059f+.016f*c(f*.28)+.052f*hot,rgb,k);
                if(hot>.03f)line(hilt,edge,.21f,0xff4606,hot*k*.59f);
                mist(mix(root,edge,.59f),.36f,.36f,rgb,k*.38f);
                flash(edge,.16f+.045f*s(f*.31),rgb,k*.83f,f*.081f);
            }
            case "aura" -> {
                // Behind the silhouette even when the lens cuts to a reverse angle.
                var p=off(body,-.63*base.m02(),-.63*base.m12(),-.63*base.m22());
                if(track.key().equals("changhong")){
                    float overhead=ramp(f,60,65)*(1-ramp(f,93,101));
                    // The saturated contour matters more than a broad white haze at this scale.
                    var head=off(body,0,.36,0);
                    veil(head,11,.94f,.88f,0xff5206,k*.69f*overhead,-.03f*f,true);
                    k*=1-.76f*overhead-.58f*ramp(f,117,145)*(1-ramp(f,198,215));
                }
                mist(p,1.31f,1.83f,rgb,k);
                veil(p,8,1.43f,1.89f,rgb,k*.76f,.09f*c(f*.11),true);
                for(int i=0;i<8+detail*3;i++){
                    float y=wrap(noise(i*11)+f*.021),x=(i%2==1?1:-1)*(.53f+.15f*s(i*5+y*6));
                    Vector3f a=off(body,x,(y-.5)*2.6,noise(i+6)*.82-.41);
                    line(a,off(a,-.09*s(y*8),.16+.36*noise(i+28),0),.021f,rgb,k*s(y*PI));
                }
            }
            case "arc" -> {
                if(track.key().equals("purple")){
                    float a=(float)atan2(edge.y-hilt.y,edge.x-hilt.x);
                    float drop=ramp(f,819,826)*(1-ramp(f,831,837));
                    a+=drop*(float)atan2(sin(-1.41-a),cos(-1.41-a));
                    var p=off(body,0,.11,0);
                    // A single heavy violet bite running out of the blade, no double white wheel.
                    crescent(p,1.17f,1.32f,a,-3.12f,.17f,0,.26f,.52f,0xbd28fa,k*1.46f);
                    veil(off(p,.73,-.16,0),10,1.49f,.54f,0xff4ff6,k*.78f*drop,1.44f,false);
                    crescent(p,1.31f,1.48f,a+.31f,-2.41f,.21f,0,.36f,.21f,rgb,k);
                    veil(mix(hilt,edge,.81f),10,.72f,.49f,rgb,k,a,true);
                    break;
                }
                float r=1.29f+.46f*s(u*PI),spin=.29f-PI2*1.33f*u;
                for(int j=0;j<2;j++){
                    float a=spin+j*PI2*.52f;
                    crescent(body,r,r*.81f,a,-2.81f,.38f+.67f*j,.22f*j,1.53f,.25f,rgb,k);
                    crescent(body,r+.076f,r*.81f+.06f,a-.14f,-2.3f,.38f+.67f*j,.22f*j,1.53f,.042f,rgb,k*.79f);
                }
                if(track.key().equals("changhong")){
                    for(int i=-1;i<=1;i+=2)
                        bolt(off(body,.12*i,.03,-.5),off(body,2.95*i,.12,-.7),seed+i*44,.47f,.025f,0x668cff,k*.9f);
                }
            }
            case "orbit" -> {
                float spin=PI2*u*2.3f;
                if(track.key().equals("changhong")){
                    // The ring is horizontal: looking straight down reveals an entire circle.
                    // Hold the helix on the blade plane and follow the real arm through the cut.
                    float slope=ramp(f,92,110);
                    float a=(float)atan2(edge.z,edge.x);
                    var hub=off(body,0,.19+.11*s(f*.3),0);
                    float r=1.14f+.41f*ramp(f,64,78)-.27f*ramp(f,80,92)+.43f*slope;
                    r*=.77f+.23f*slope;
                    float angle=1.56f-.92f*slope;
                    float z=.31f*slope;
                    crescent(hub,r,r,a,5.86f,angle,z,.29f,.35f,0xff540e,k*1.22f);
                    crescent(hub,r-.034f,r-.034f,a-.21f,4.88f,angle-.026f,z,.29f,.132f,rgb,k);
                    crescent(hub,r+.096f,r+.096f,a-.65f,4.91f,angle+.033f,z,.29f,.081f,rgb,k*.76f);
                    ellipse(hub,r-.091f,r-.091f,z,angle,0xff4d09,k*.68f,.151f);
                    mist(edge,.35f,.35f,0xff5204,k*.71f);
                    break;
                }
                if(track.key().equals("purple")){
                    float angle=(float)atan2(edge.y-body.y,edge.x-body.x);
                    float reach=max(.91f,min(1.57f,(float)hypot(edge.y-body.y,edge.x-body.x)));
                    float trail=1.47f+1.69f*ramp(f,857,872);
                    var hub=off(body,0,0,.13);
                    crescent(hub,reach,reach,angle,trail,.12f,.03f,.37f,.36f,0xca27fa,k);
                    crescent(hub,reach*.96f,reach*.96f,angle-.16f,trail*.76f,.1f,.04f,.26f,.21f,rgb,k);
                    for(int i=0;i<5+detail*2;i++){
                        float age=(i+1)/(6f+detail*2),a=angle-trail*age;
                        var p=off(hub,reach*c(a),reach*s(a),.22-.49*age);
                        veil(p,10,.59f,.36f,rgb,(1-age)*k*.79f,a+1.57f,false);
                    }
                    break;
                }
                crescent(body,1.7f,1.63f,spin,5.58f,.14f+.34f*c(spin),.18f,1.18f,.29f,rgb,k);
                crescent(body,1.82f,1.7f,spin-.36f,4.52f,.15f+.34f*c(spin),.18f,1.27f,.065f,track.palette()[1],k*.86f);
                crescent(body,1.49f,1.37f,spin+2.94f,4.94f,1.28f,-.62f,1.2f,.23f,rgb,k*.71f);
            }
            case "ascend" -> {
                float r=(1.13f+1.14f*(1-u))*(1-.83f*ramp(f,221,237));
                var sun=off(body,0,.49,-.62);
                veil(sun,8,r,5.28f,rgb,.81f*k,0,false);
                veil(off(sun,0,0,-.12),8,r*.63f,4.98f,0xffdd5e,k,0,false);
                for(int i=0;i<8+4*detail;i++){
                    float x=(noise(i+21)-.5f)*r*.95f;
                    core(off(sun,x,-3.71,-.1),off(sun,x*1.35,3+noise(i+19),-.1),
                        i==0?.123f:.014f+.047f*noise(i+36),i%3==1?0xffac34:0xffdf79,k*.76f);
                }
                ground(basePoint,.44f+1.42f*u,1,rgb,k,.085f);
            }
            case "sunrays","starfall" -> {
                boolean sun=layer.shape().equals("sunrays");
                var p=off(body,0,.07,-.87);
                if(sun)k*=.66f*(1-.82f*ramp(f,225,235));
                veil(p,6,4.41f,4.41f,sun?0xff8d24:0xab46f9,k*.97f,f*.008f,false);
                mist(p,sun?2.06f:1.83f,2.18f,rgb,k*.78f);
                rays(p,sun?14:27,sun?2.43f:3.12f,rgb,k,sun?.07f:.11f);
            }
            case "dash" -> {
                if(track.key().equals("thunder")){
                    float roll=ramp(f,1184,1189)*(1-ramp(f,1196,1199));
                    for(int i=0;i<6+detail*2;i++){
                        float phase=wrap((f-1184)*.086+noise(i+14));
                        float x=(i%2==1?1:-1)*(.14f+.39f*phase);
                        var base=off(mix(hilt,edge,.24f+.4f*noise(i+41)),x,.68*phase,.1*c(phase*PI2));
                        veil(base,8,.19f,.76f+.34f*phase,i%3==0?0xffcf32:0xff5d05,roll*k*(1-phase),-x,true);
                    }
                    veil(mix(hilt,edge,.42f),12,.82f,1.49f,0xff7008,k*.74f*roll,0,true);
                    k*=.57f;
                }
                for(int i=0;i<8+detail*5;i++){
                    float angle=i*2.394f,phase=wrap(f*.052+noise(i+44));
                    var p=off(body,(.45+.32*phase)*c(angle),(.46+.43*phase)*s(angle),-.24-.43*phase);
                    line(p,off(p,c(angle)*.78,.64+s(angle)*.71,-1.82),.052f+noise(i)*.071f,rgb,k*(1-phase*.76f));
                }
                veil(off(body,0,.16,-.64),10,1.58f,1.16f,rgb,k*.91f,1.37f,false);
            }
            case "halo" -> {
                boolean rain=track.key().equals("rain");
                float r=rain?1.94f+.061f*c(f*.2):1.06f+.87f*u;
                var p=off(body,0,rain?.34:.96,rain?-.78:1.29);
                if(!rain)r*=.82f;
                else veil(p,2,2.12f,1.91f,0xaa44ff,k*.93f,.19f,true);
                ellipse(p,r,r,0,0,rgb,k,.102f);
                if(!rain)for(int i=0;i<6;i++){
                    float a=PI2*i/6+.029f*f,b=a+PI2/6;
                    bolt(off(p,r*c(a),r*s(a),0),off(p,r*c(b),r*s(b),0),i*18+seed,.29f,.026f,rgb,k);
                }
                veil(p,2,r*1.22f,r*1.22f,rgb,k*.52f,0,false);
            }
            case "impact" -> {
                float rad=.39f+u*3.25f;
                var p=track.key().equals("purple_dive")?off(basePoint,0,.35,0):off(body,0,0,.43);
                if(track.key().equals("changhong")){
                    p=off(body,0,.88,1.34);
                    ellipse(p,rad*1.04f,rad*1.04f,0,0,0xff3804,k,.31f);
                    veil(p,2,rad*1.22f,rad*1.22f,0xfb3e09,k*.88f,.2f,false);
                }
                if(track.key().equals("rain"))k*=.49f;
                ellipse(p,rad,rad,f*.05f,.13f,rgb,k,.11f);
                ellipse(p,rad*.85f,rad*.9f,0,-.58f,rgb,k*.69f,.042f);
                veil(p,2,rad*1.21f,rad*1.21f,track.palette()[0],k*.7f,.2f,false);
                flash(p,.56f+1.1f*(1-u),rgb,k*.83f,f*.046f);
                rays(p,12,rad,rgb,k*.74f,.042f);
            }
            case "ripple","dust" -> {
                boolean dust=layer.shape().equals("dust");
                int count=dust?1:3;
                for(int i=0;i<count;i++){
                    float wave=sat((u-.136*i)*1.28f);
                    ground(basePoint,.2f+2.2f*wave,1,rgb,k*(1-wave),.046f+i*.021f);
                }
                for(int i=0;i<9+detail*5;i++){
                    float phase=wrap(u*1.7+noise(79+i)),angle=i*2.49f;
                    var p=off(basePoint,c(angle)*phase*1.8,s(phase*PI)*noise(i+83)*.66,s(angle)*phase*1.8);
                    if(dust)veil(p,3,.42f,.31f,rgb,k*(1-phase),angle,true);
                    else line(p,off(p,c(angle)*.06,.18-.42*phase,s(angle)*.06),.025f,rgb,k*(1-phase));
                }
            }
            case "icefan" -> icefan(rgb,k,u);
            case "frost" -> {
                for(int i=0;i<13+8*detail;i++){
                    float a=i*2.39f+f*.076f,phase=wrap(noise(i*3)+u*1.13);
                    var p=off(palm,c(a)*phase*1.9,s(a)*phase*1.96,noise(i+44)-.3);
                    flash(p,.029f+.069f*noise(i+91),rgb,s(phase*PI)*k,a);
                }
            }
            case "helix" -> helix(body,.21f*f,1.16f+.32f*u,3.25f,rgb,k,3,.212f,1.12f);
            case "swords" -> rain(rgb,k);
            case "palms","pearl" -> {
                var p=mix(palm,other,.5f);boolean sphere=layer.shape().equals("pearl");
                float r=(sphere?.383f:.36f)*(.81f+.28f*s(PI*u));
                if(f>681 && f<711&&sphere){
                    p=off(body,0,.84,.21);
                    var v=ramp(f,688,697);
                    r*=1+v*.51f;
                    mist(p,r*1.54f,r*1.18f,rgb,k);
                    for(int j=-1;j<=1;j+=2)core(p,off(p,j*(.22+.65*v),.17+.24*v,-.09),.11f,0xdaecff,k);
                }
                for(var hand:new Vector3f[]{palm,other}){
                    mist(hand,r,r,rgb,k*.49f);
                    if(!sphere){
                        float sign=hand==palm?1:-1;
                        var tip=off(hand,.1*sign,.16,.12);
                        crescent(tip,.52f,.58f,1.5f+sign*(f*.155f),sign*2.57f,.18f,0,.17f,.25f,rgb,k);
                        if(f<477)mist(tip,.42f,.53f,0x85fb20,k*.93f);
                    }
                    crescent(hand,r*.73f,r*.65f,f*.209f,3.2f,.32f,0,.24f,.119f,rgb,k);
                }
                if(sphere){
                    veil(p,7,r,r,0xc8faff,k*.6f,.02f*f,true);
                    flash(p,r*.62f,rgb,k*.67f,.076f*f);
                    crescent(p,r*1.45f,r*1.1f,.24f*f,3.37f,.35f,0,.39f,.22f,0xebeeff,k);
                }
            }
            case "windrays" -> {
                var p=off(body,0,.21,-.84);
                if(track.key().equals("wind")){
                    veil(off(p,-.92f,-.46f,.17),11,3.84f,3.62f,0xff42ca,k*.81f,-f*.034f,true);
                    k*=.31f;
                }
                veil(p,6,3.63f,3.4f,rgb,k*.58f,f*.006f,false);
                rays(p,12,2.35f,rgb,k*.72f,.07f);
            }
            case "vortex" -> {
                float r=1.41f+.84f*u;
                if(track.key().equals("wind")){
                    var eye=off(body,-.62,-.32,-.67);
                    veil(eye,11,r*1.69f,r*1.71f,0xff49d3,k*.79f,f*.043f,true);
                    k*=.52f;
                }
                veil(off(body,0,.19,-.66),9,r*1.46f,r*1.38f,rgb,.96f*k,.028f*f,false);
                for(int i=0;i<3;i++)crescent(body,r,r*.94f,f*.223f+i*2.09f,2.74f,.26f*i,.29f,2.61f,
                        .12f+.1f*i,rgb,k*.78f);
            }
            case "icemist" -> {
                for(int i=0;i<4;i++){
                    float a=i*1.57f+.148f*f;
                    veil(off(body,1.18*c(a),.83*s(a),.38*c(1.4*a)),10,1.45f,.85f,rgb,k*.75f,a+1.4f,true);
                }
            }
            case "icewind" -> {
                for(int i=0;i<3;i++){
                    float v=sat(1.36*u-.18*i),a=(i-1)*.68f+.24f*s(6*v);
                    var origin=mix(hilt,edge,.76f);
                    var p=off(origin,-v*2.64*c(a),v*(1.21*s(a)-.21),v*1.32);
                    veil(mix(origin,p,.53f),10,1.71f,.42f,rgb,.72f*k,-a,false);
                    veil(p,10,1.81f,.55f,0x41caff,k,-a,false);
                    line(origin,p,.21f,0x35e9ff,k*.48f);
                    crescent(p,.44f,.65f,a+1.59f,3.32f,.12f,a,.18f,.17f,0x4eefff,k);
                    line(origin,p,.082f,rgb,k*.88f);
                }
            }
            case "logs","debris" -> debris(layer.shape().equals("logs"),rgb,k,u);
            case "lotus" -> lotus(rgb,k,u);
            case "violet" -> violet(rgb,k,u);
            case "wildfire","firewheel" -> fire(rgb,k,u,layer.shape().equals("firewheel"));
            case "coil","lightning","orb","crossbolt","chains" -> thunder(layer.shape(),rgb,k,u);
            case "arrows" -> arrows(rgb,k,u);
            case "flute" -> {
                var a=off(palm,.05,.152,-.05);
                var b=off(other,-.114,-.223,.127);
                rod(a,b,.041f,rgb,k);
                for(int i=0;i<5;i++){
                    float t=i==4?.91f:.21f+i*.137f;
                    rod(mix(a,b,t),mix(a,b,t+.031f),.048f,i==4?0xe43626:0xffdc87,k);
                }
            }
            default -> throw new IllegalStateException("Unknown seven arts layer: "+layer.shape());
        }
    }
    private void rays(Vector3f p,int n,float distance,int rgb,float k,float width){
        for(int i=0;i<n+detail*5;i++){
            float a=i*2.4f+noise(i+12)*.27f,v=wrap(noise(i+7)+f*.053),r=distance*(.34f+.66f*v);
            var start=off(p,r*c(a),r*s(a),.27*v);
            var tip=off(p,1.76*r*c(a),1.76*r*s(a),.5+1.91*v);
            line(start,tip,width*(.46f+.84f*noise(45+i)),rgb,k*(1-v));
        }
    }
    private void icefan(int rgb,float k,float u){
        // The live hand carries the leading edge, the residual blades lag its sweep.
        var axis=new Vector3f(edge).sub(hilt);
        float reach=max(1.16f,axis.length()),start=(float)atan2(axis.y,axis.x);
        float spread=(.86f+.86f*s(PI*u))*(1-.69f*ramp(f,426,441));
        float tilt=.21f+.42f*s(u*PI2);
        for(int i=0;i<7;i++){
            float q=i/6f,angle=start-q*spread;
            float r=reach*(1-.13f*q);
            var p=off(hilt,r*c(angle),r*s(angle),axis.z*(1-q)+tilt*q);
            if(i==0)p.set(edge);
            var a=mix(hilt,p,.13f);
            sword(a,p,.119f+.061f*q,rgb,k*(1-.46f*q),false,true);
            if(i>0){
                line(a,p,.164f,0x14cceb,k*(.54f-.23f*q));
                var trail=mix(a,p,.64f);
                veil(trail,10,.67f,.14f,0x0caecc,k*.52f,angle,false);
            }
            mist(p,.26f,.27f,rgb,k*.55f);
        }
        crescent(hilt,reach,reach,start,spread,0,0,.19f,.19f,rgb,k*.6f);
        mist(hilt,.4f,.39f,rgb,k*.94f);
    }
    private void rain(int rgb,float k){
        float open=ramp(f,539,575),flip=ramp(f,787,795);
        float spread=ramp(f,794,797);
        float spin=ramp(f,661,784)*PI2+max(0,f-775)*.15f*(1-.81f*flip);
        for(int i=0;i<5;i++){
            float angle=(i-2)*(.41f+.15f*open),x=s(angle),y=c(angle);
            var base=off(body,x*(1.7+.45*open),y*(1.76+.52*open),-.49+.085*i);
            var point=off(body,x*.89,.21+.82*y,.06);
            var trail=off(body,1.35*c(spin+i*1.257),.58+.56*s(spin+i*1.257),.81*s(spin+i*1.257));
            var current=mix(base,trail,ramp(f,763,783));
            var tip=mix(point,off(trail,1.17*c(spin+i*1.257),.11,1.26*s(spin+i*1.257)),ramp(f,764,783));
            // The guards stay visible for the turnover. Four flanking blades pass the
            // lens first. The centre point still crosses the top of the shot at f802.
            float thrust=i==2?ramp(f,796,804):ramp(f,795,802);
            float dir=(i-2)*.734f,side=s(dir),above=c(dir);
            var aim=off(body,side*(1.26+.32*spread+.72*thrust),.18+above*(.99+.33*spread),.29+2.87*thrust);
            current.lerp(aim,flip);
            var path=off(aim,side*(.84+.49*spread),above*.27,1.03);
            path.lerp(off(aim,side*(.17+.3*thrust),-.16+above*(-.29+.43*thrust),1.24),spread);
            if(i==2){
                float rush=ramp(f,797,803);
                aim=off(body,0,1.22+.24*spread,.42+2.32*rush);
                current= mix(mix(base,trail,ramp(f,763,783)),aim,flip);
                path=off(aim,0,-.91+.26*rush,1.03+.64*rush);
            }
            tip.lerp(path,flip);
            tip.y+=.071f*s(.21*f+i);
            if(thrust>.01f)line(off(aim,0,0,-1.56*thrust),current,.061f,rgb,k*thrust);
            sword(current,tip,.109f+.045f*spread+.051f*thrust,i==2&&spread>.75f?0x68dfff:rgb,k,true,false);
            mist(tip,.29f,.29f,0xe7feff,k*.43f);
        }
    }
    private void debris(boolean logs,int rgb,float k,float u){
        var hub=logs?body:off(basePoint,0,.34,0);
        if(logs){
            if(draw.rehearsal&&f<741){
                float travel=ramp(f,710,730);
                float enter=ramp(f,709,714)*(1-ramp(f,726,741));
                var near=off(body,-3.76+3.25*travel,.53-.81*travel,1.63+.29*s(travel*PI));
                var far=off(near,-2.61+.26*travel,.29*s(PI*travel),-.39);
                log(near,far,.27f+.061f*s(travel*PI),enter*k);
            }
            // Three separate trunks arrive across the foreground. The nearest end is
            // thicker and foreshortened. In battle travel toward the opponent, not the viewer.
            for(int i=0;i<3;i++){
                float t=sat((u-.224*i)*1.94);
                if(t<=0||t>=1)continue;
                float wobble=.12f*s(PI2*t+i*4.1),turn=ramp(t,.4f,.85f);
                float pow=k*s(t*PI);
                float radius=.193f+.053f*i;
                float x=-4.86f+3.63f*t+2.14f*turn;
                var p=off(body,x,.04+.71*s(t*PI+i*3.49)-.83*(1-turn),.48+.82*turn);
                var end=off(p,-1.74+.74*turn,wobble-.63*turn,.31+.43*turn);
                log(p,end,radius,pow);
            }
        }else{
            for(int i=0;i<5;i++){
                float t=wrap(u*1.52+noise(i+9)),n=k*s(PI*t),side=i%2==0?1:-1;
                float size=.149f+.10f*noise(i);
                var p=off(hub,side*(.63+2.34*t),s(PI*t)*(1.44+noise(i+19)),draw.rehearsal?-1.46*t:1.46*t);
                chip(p,size,size*1.17f,5*t+i,1.19f*t,0x6d544c,n);
                chip(off(p,.05,.06,.07),size*.83f,size*.92f,5*t+i,1.19f*t,0x9f8270,n);
                veil(off(p,-.11*side,0,0),3,.64f,.46f,0xffd2a4,n*.36f,i,true);
            }
        }
        for(int i=0;i<(logs?6:11+detail*6);i++){
            float phase=wrap(u*(logs?1.18:1.34)+noise(i+7));
            float a=2.41f*i+phase*PI2*(logs?1.48f:.6f),strength=k*s(PI*phase);
            float r=logs?1.34f+.56f*noise(i+23):.52f+phase*2.44f;
            var p=off(hub,r*c(a),logs?2.52*(phase-.5):s(phase*PI)*1.9*noise(i+70),r*s(a));
            if(logs){
                var end=off(p,.71*c(a),.23*s(a*2),.71*s(a));
                log(p,end,.119f,strength);
                line(p,off(p,.54*s(a),.16,-.54*c(a)),.039f,rgb,.67f*strength);
            }else{
                float w=.028f+.084f*noise(i+26);
                chip(p,w,1.37f*w,a,1.8f*a,0x8a7062,strength);
                veil(p,3,.66f,.54f,0xffd7b5,strength*.52f,a,true);
            }
        }
        if(!logs)helix(off(hub,0,.41,0),f*.123f,1.82f,1.81f,rgb,k*.86f,3,.27f,1.24f);
    }
    private void log(Vector3f p,Vector3f end,float r,float k){
        rod(p,end,r,0x69391e,k);
        rod(p,mix(p,end,.035f),r*1.023f,0xc18549,k);
        rod(end,mix(end,p,.037f),r*1.023f,0x956138,k);
        rod(off(p,0,r*.78,0),off(end,0,r*.78,0),r*.27f,0x895128,k*.85f);
        rod(off(p,0,0,r*.83),off(end,0,0,r*.83),r*.23f,0x492611,k*.89f);
    }
    private void lotus(int rgb,float k,float u){
        var p=off(body,0,.23,-.58);
        float zoom=1-.5f*ramp(f,905,925),phase=1.2f*u+1.68f*ramp(f,862,891);
        for(int i=0;i<8;i++){
            float a=i*.7853982f+phase,x=c(a),y=s(a);
            float grow=ramp(f,865+1.38f*i,873+1.38f*i);
            float r=(1.56f+.081f*c(f*.24+2*i))*zoom;
            var start=off(p,.54*x*zoom,.54*y*zoom,0);
            var point=off(p,r*x,r*y,.28*c(a*2));
            sword(start,point,.159f*zoom,rgb,k*grow,false,false);
            mist(point,.41f,.41f,rgb,k*grow*.72f);
        }
        veil(p,9,2.16f*zoom,2.16f*zoom,rgb,k*.67f,-.04f*f,false);
        ellipse(p,1.28f*zoom,1.28f*zoom,0,0,rgb,k*.54f,.12f);
    }
    private void violet(int rgb,float k,float u){
        mist(hilt,.53f,.51f,0xffabec,k);
        for(int i=0;i<2;i++){
            var last=hilt;
            for(int n=1;n<=17;n++){
                float q=n/17f,a=PI2*2.45f*q+.21f*f+i*PI2*.5f;
                float r=.041f+.094f*s(PI*q);
                var tip=off(mix(hilt,edge,q),r*c(a),0,r*s(a));
                line(last,tip,.047f,0xe141ff,k*.86f);
                last=tip;
            }
        }
        bolt(hilt,edge,seed,.26f,.041f,0xe460ff,k);
        for(int i=0;i<6;i++){
            float angle=PI2*i/6+f*.093f;
            Vector3f p=hilt;
            for(int n=1;n<=13;n++){
                float v=n/13f,r=.12f+2.32f*v*(1.3f-u*.57f),a=angle+.47f*v+.13f*s(9*v+angle);
                var end=off(hilt,r*c(a),r*s(a),.51*s(a*2)-.4);
                line(p,end,.065f*(1-.64f*v),rgb,k*(1-.37f*v));
                p=end;
            }
        }
        flash(hilt,.41f,0xffdeff,k,u*4);
    }
    private void fire(int rgb,float k,float u,boolean wheel){
        if(wheel){
            var p=off(body,0,0,-.04);
            float lean=-.33f+.42f*u;
            float coil=ramp(f,1160,1167)*(1-ramp(f,1177,1183));
            veil(off(p,0,.07,.53),12,1.53f,1.84f,0xff6405,coil*k*.8f,lean,true);
            veil(off(p,0,-.11,-.38),12,1.39f,2.52f,0xff8c04,k*.86f,lean+.26f,true);
            k*=.97f-.33f*coil;
            for(int i=0;i<4+detail*2;i++){
                float a=PI2*u*2+i*2.4f,r=.82f+.61f*noise(i+11);
                crescent(p,r,1.24f+.62f*noise(i+32),a,4.46f,.22f+.16f*s(i),lean,.86f,
                         .16f+.11f*c(i),i%3==1?0xffce51:rgb,k*(.66f+.28f*noise(i)));
                var fire=off(p,r*c(a),1.44*s(a),.48*s(a));
                veil(fire,8,.32f,.92f,rgb,k*.71f,a,true);
            }
            veil(off(p,0,0,-.47),9,1.86f,2.61f,0xff7f18,k*.94f,lean,false);
        }else{
            for(int i=0;i<6+detail*2;i++){
                float phase=wrap(u*2.73+noise(i));
                var p=off(mix(hilt,edge,.22f+.78f*noise(i+29)),.21*s(9*phase+i),phase*.83,-.21*phase);
                veil(p,8,.36f,.69f+.43f*phase,rgb,k*(1-phase),-.36f+.24f*s(i+u*12),true);
            }
            crescent(hilt,1.47f,1.47f,(float)atan2(edge.y-hilt.y,edge.x-hilt.x),1.94f,.15f,0,.39f,.34f,rgb,k);
        }
    }
    private void thunder(String name,int rgb,float k,float u){
        switch(name){
            case "coil" -> {
                for(int i=0;i<2;i++){
                    var origin=i==0?palm:other;
                    bolt(origin,edge,seed+i*13,.29f,.028f,rgb,k*.93f);
                    crescent(origin,.37f,.41f,.3f*f+i*3.14f,4.1f,.21f,0,.21f,.094f,rgb,k);
                }
                mist(edge,.44f,.43f,rgb,k*.72f);
                if(f>1243){
                    Vector3f prev=hilt;
                    for(int n=1;n<=26;n++){
                        float at=n/26f,ang=PI2*at*3.26f-f*.21f,r=.14f+.31f*at;
                        var p=off(mix(hilt,edge,at),r*c(ang),0,r*s(ang));
                        line(prev,p,.039f,0x2da3ff,k*.94f);prev=p;
                    }
                }
            }
            case "lightning" -> {
                float pulse=.42f+.56f*(float)pow(abs(c(f*.245)),5);
                if(f>1316)k*=.24f+.58f*(float)pow(abs(c((f-1332)*PI/19)),5);
                for(int i=-1;i<=1;i+=2){
                    var dst=off(edge,i*(1.79+.78*noise(seed+11)),1.62+1.18*noise(seed+42*i),-.64);
                    bolt(dst,edge,seed+i*25,.78f,.033f,rgb,k*pulse);
                }
                if(f>1245)core(edge,off(edge,0,3.71,-.26),.083f,rgb,k*.73f);
            }
            case "orb" -> {
                float expand=ramp(f,1248,1283);
                var p=mix(edge,off(body,0,.24,-.14),expand);
                float r=.38f+expand*1.92f+.06f*c(f*.36);
                // Two transported cloud shells. The bright mass swells up one side and
                // rolls over the centre just before the cut to the electrified point.
                float pulse=.35f+.65f*ramp(f,1287,1301)*(1-ramp(f,1303,1316));
                veil(off(p,0,0,-.3),11,r*1.16f,r*1.16f,0x0a1cf9,k*.71f,-f*.017f,true);
                veil(off(p,0,0,.75),11,r*.88f,r*.88f,0x1959ff,k*(.29f+.40f*pulse),f*.012f,true);
                if(f>1286&&f<1317){
                    var cloud=off(p,-.54+.49*s(f*.15),.58*c(f*.15),.87);
                    veil(cloud,11,.82f*r,1.06f*r,0x69d9ff,k*pulse*.8f,-.18f,true);
                }
                veil(off(p,0,0,-.51),7,r,r,0x0a25fc,k,-f*.039f,true);
                veil(off(p,0,0,.43),7,r*.95f,r*.95f,0x0042ff,k*.63f,f*.024f,true);
                for(int i=0;i<3;i++){
                    float a=PI2*i/3+f*.046f;
                    ellipse(p,r,r,a,.41f*s(a*2.1),rgb,k*.25f,.043f);
                    var node=off(p,c(a)*r,s(a)*r,.46*s(2.4*a));
                    bolt(p,node,seed+27*i,.51f,.024f,rgb,k*.77f);
                }
                mist(p,r*.78f,r*.76f,0x55afff,k*.43f);
            }
            case "crossbolt" -> {
                float flash=.14f+.86f*(float)pow(abs(c((f-1332)*PI/19)),5);
                for(int i=-1;i<=1;i+=2){
                    var a=off(edge,.98*i,-.18,.25);
                    bolt(edge,a,seed+41*i,.46f,.041f,0x45ecff,k);
                    bolt(a,off(a,2.26*i,.49,-.81),seed+55*i,.95f,.059f,rgb,k*flash);
                }
                flash(edge,.09f+.18f*flash,0xc8ffff,k*flash*.68f,f*.04f);
                for(int i=0;i<7+2*detail;i++){
                    float height=.32f+.061f*i;
                    float a=f*.31f+i*2.61f;
                    Vector3f at=mix(hilt,edge,height);
                    var end=off(at,(.17+.11*s(a))*c(a),.063+.066*s(i+.34*f),.12*s(a));
                    var aft=mix(hilt,edge,height-.11f);
                    line(at,end,.028f,0x2af2ff,k*.87f);
                    line(end,aft,.016f,0x03caff,k*.75f);
                }
                var cloud=mix(hilt,edge,.69f);
                veil(off(cloud,0,0,-.4),3,1.89f,1.98f,0x1652ff,k*.96f,f*.031f,true);
                veil(off(edge,0,0,-.32),6,2.87f,2.79f,rgb,k*flash*.29f,0,true);
                for(int j=0;j<5;j++){
                    float q=.16f+.17f*j;
                    var knot=mix(hilt,edge,q);
                    bolt(knot,off(knot,.65*c(f*.16+j*1.6),.44*s(f*.11+j*1.3),-.13),seed+17*j,.66f,.023f,0x65e8ff,k*.81f);
                }
            }
            case "chains" -> {
                // The chains belong to the cavern shot. Never surround a live target with scenery.
                if(!draw.rehearsal&&draw.single==null)break;
                for(int side=-1;side<=1;side+=2)for(int i=-6;i<=6;i++){
                    var p=off(body,side*1.81+i*.183,i*.319,-1.09);
                    ellipse(p,i%2==0?.103f:.038f,.224f,-.52f,0,0x646395,k*.75f,.038f);
                    if((i+seed)%4==0)bolt(p,off(p,.25,.45,-.03),seed+i,.17f,.018f,rgb,k);
                }
            }
        }
    }
    private void arrows(int rgb,float k,float u){
        int n=16+8*detail;
        float formation=ramp(f,1418,1435);
        if(draw.rehearsal&&f<1398){
            float lead=ramp(f,1379,1396);
            var a=off(body,-5.71+4.38*lead,-1.23+2.42*lead,1.02);
            var b=off(a,.78,.48,-.09);
            rod(a,b,.021f,0x845125,k);
            fletching(a,new Vector3f(b).sub(a).normalize(),1.33f,0xd42417,k);
            chip(b,.041f,.084f,.5f,0,0xe2ccad,k);
            line(off(a,-.74,-.51,0),a,.072f,rgb,k*.81f);
        }
        if(f>1397&&f<1414)return;
        for(int i=0;i<n;i++){
            float t=sat(1.42*u-.41*noise(i+7)),enter=ramp(t,0,.48f),reverse=ramp(t,.42f,.94f);
            float a=2.39f*i+reverse*4.35f+max(0,t-.89f)*6.4f;
            float r=1.11f+.83f*noise(i+73)+.59f*reverse+.53f*ramp(f,1467,1478);
            var p=mix(off(body,-3.31+noise(i+23),-1.83+2.3*noise(i),.61),
                      off(body,r*c(a),r*s(a),.91*s(i*1.65+a)),enter);
            p.x-=1.08f*reverse;p.y-=.74f*reverse;
            if(formation>0){
                // The second wave converges below the raised sleeve and breaks out as a spray.
                float bundle=2.12f*i+2.8f*reverse+(f-1433)*.053f;
                var wave=off(body,-1.55+.35*noise(i*3)+r*c(bundle)*1.13,-1.42+r*.72*s(bundle),.6*s(i+bundle));
                p.lerp(wave,formation*(.51f+.22f*noise(i+61)));
            }
            float angle;
            // Blend the incoming tangent to the deflected one without spinning by extra turns.
            angle=.41f+reverse*(float)atan2(sin(a+1.17),cos(a+1.17));
            var d=v(c(angle),s(angle),.27*c(i+a)).normalize();
            var tail=new Vector3f(p).fma(-.44f,d);
            var point=new Vector3f(p).fma(.29f,d);
            float alpha=k*ramp(t,0,.19f);
            if(f>=1414)alpha*=ramp(f,1414,1424);
            if(alpha<.006f)continue;
            rod(tail,point,.013f,0x672438,alpha);
            chip(point,.032f,.048f,angle,0,0xd4b9ba,alpha);
            float plume=.91f+formation*(.70f+.74f*noise(i*5));
            fletching(tail,d,plume,f<1398?0xe12b11:rgb,alpha);
            line(tail,point,.013f,rgb,alpha);
            line(tail,new Vector3f(tail).fma(-.51f,d),.051f,0xff6ba2,alpha*.59f);
        }
    }
}
