#version 150
// Independent 4:3 aperture. The only animated images sampled here are two live, skinned render targets.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2; // distant ink wash
uniform sampler2D Sampler3; // near pines
uniform sampler2D Sampler4; // shale
uniform sampler2D Sampler5; // peak
uniform sampler2D Sampler6; // seamless detail
uniform sampler2D Sampler7; // snapped branches
uniform vec2 Viewport;
uniform vec2 Motion;
uniform float Frame;
uniform float Recut;
uniform float Power;
uniform float Studio;
uniform vec4 Stops, Balance,Gate,ScrollStops,ScrollBalance;
uniform vec4 Exposure,White,Gold,Violet,Palms,Focus,Heart;
uniform vec4 Sword0,Sword1,Sword2,Sword3,Sword4,Sword5,Sword6;
in vec2 uv;
out vec4 fragColor;
const float PI=3.141592654;
const vec3 SUN=vec3(1.,.49,.095);
const vec3 DAWN=vec3(1.,.82,.49);
const vec3 ICE=vec3(.13,.75,1.);
const vec3 LILAC=vec3(.9,.21,1.);
const vec3 SNOW=vec3(.91,.97,1.);
float f;
vec2 q,p;
float sat(float v){return clamp(v,0.,1.);}
float ramp(float a,float b){return smoothstep(a,b,f);}
float span(float a,float b,float c,float d){return ramp(a,b)*(1.-ramp(c,d));}
float bump(float x,float w){return exp2(-x*x/(w*w));}
float edge(float h,float width){return 1.-smoothstep(width*.37,width+.00055,abs(h));}
vec2 metric(vec2 v){return v*vec2(1.33333333,1.);}
float rnd(vec2 uv0){vec3 a=fract(uv0.xyx*vec3(.1031,.1117,.1371));a+=dot(a,a.yzx+19.19);return fract((a.x+a.y)*a.z);}
mat2 turn(float a){float c=cos(a),s=sin(a);return mat2(c,s,-s,c);}
float fb(vec2 t){return texture(Sampler6,fract(t)).r;}
float fb2(vec2 t){return texture(Sampler6,fract(t)).g;}
float stroke(vec2 t){return texture(Sampler6,fract(t)).b;}
float mist(vec2 t){return fb(t*.69)*.51+fb2(t*1.63+vec2(.015*f,0))*.32+fb(t*3.2+.17)*.17;}
float brokenCloud(vec2 v){
    vec2 w=vec2(fb(v*.197+.47),fb2(v*.174));
    return .59*fb(v*.272+.094*w)+.306*fb2(v*.409+.143*w)+.104*fb(v*.871);
}
float radius(vec2 pos){return length(metric(q-pos));}
float ring(vec2 delta,float r,float width,float flatten,float tilt){
    delta=turn(tilt)*delta;
    delta.y/=flatten;
    return bump(length(delta)-r,width);
}
float streak(vec2 t,float w,float radius){
    float a=atan(t.y,t.x+.000001);
    return pow(sat(.5+.5*sin(a*w+.3)),16.)*exp(-length(t)*radius);
}
float star(vec2 t,float scale){
    t/=max(.0001,scale);
    float l=length(t);
    vec2 b=turn(.76)*t;
    return .29*exp(-l*2.1)+.79*exp(-l*11.)
        +(edge(t.x,.017)+edge(t.y,.012))*bump(l,.57)
        +(edge(b.x,.009)+edge(b.y,.01))*bump(l,.367)*.75;
}
vec3 bladeTint(int seat){
    if(seat==0)return vec3(1.,.34,.15);
    if(seat==1)return vec3(.33,.89,1.);
    if(seat==2)return vec3(.95,.45,1.);
    if(seat==3)return vec3(.38,.65,1.);
    if(seat==4)return vec3(1.,.8,.23);
    if(seat==5)return vec3(.23,1.,.61);
    return vec3(.85,.95,1.);
}
vec3 glint(vec4 seg,int i,float strength,float size){
    if(seg.x< -1.7||seg.z< -2.9)return vec3(0);
    vec2 a=metric(q-seg.xy),d=metric(seg.zw-seg.xy);
    float len=max(.0001,length(d));
    float k=clamp(dot(a,d)/(len*len),.155,1.);
    float r=length(a-k*d);
    vec3 tint=bladeTint(i);
    float gleam=.72+.28*sin(.24*f+i*3.);
    vec3 light=tint*(bump(r,size*4.)*.16+bump(r,size*1.36)*.29)*(.44+.56*k)
        +SNOW*edge(r,size*.43)*.78;
    float j=fract(.034*f+float(i)*.295);
    vec2 spark=a-d*(.201+.79*j);
    if(f>=304.&&f<389.)light+=mix(tint,SNOW,.52)*star(spark,.151)*sin(PI*j);
    return strength*(light+mix(tint,SNOW,.46)*star(a-d,size*6.)*gleam);
}
vec3 swords(float power,float w){
    return glint(Sword0,0,power,w)+glint(Sword1,1,power,w)+glint(Sword2,2,power,w)
         +glint(Sword3,3,power,w)+glint(Sword4,4,power,w)+glint(Sword5,5,power,w)+glint(Sword6,6,power,w);
}
vec3 setPaint(){
    vec2 a=q;
    float phase=0.,horizon=.726;
    float slide=0.;
    if(f>=3.&&f<59.){slide=.064*ramp(4.,52.);horizon=.619;}
    if(f>=59.&&f<114.){a.x=1.-a.x;horizon=.681;}
    if(f>=114.&&f<150.){horizon=.661;slide=.102*ramp(116.,140.);}
    if(f>=150.&&f<221.){slide=.051*ramp(154.,195.);horizon=.797+.076*span(168.,176.,182.,196.);}
    if(f>=221.&&f<271.){horizon=.958;phase=-.064*ramp(256.,267.);}
    if(f>=271.&&f<304.)horizon=.745;
    if(f>=304.&&f<388.){horizon=2.;a.y=.236+a.y*.691;slide=.134*ramp(304.,387.);}
    if(f>=388.&&f<419.)horizon=.784;
    if(f>=419.&&f<450.){horizon=.14-.17*ramp(421.,437.);a.y=.41+a.y*.39;}
    if(f>=450.&&f<501.){horizon=2.;slide=-.495*ramp(449.,501.);a.y=.12+.407*a.y;}
    if(f>=501.&&f<546.){
        vec2 gh=.5+turn(.019*(f-504.))*p*.59;
        return texture(Sampler4,clamp(gh,.01,.99)).rgb*.884+vec3(.01,.019,.042);
    }
    if(f>=546.&&f<568.){horizon=.81+.61*ramp(546.,562.);a.y*=.89;}
    if(f>=568.&&f<599.){
        vec2 orbit=.5+turn(.028*f)*p*.62;
        return texture(Sampler4,clamp(orbit,.01,.99)).rgb*.55+vec3(.03,.104,.196)*fb(orbit*1.6);
    }
    if(f>=599.&&f<787.){
        float h=f<637.?f-599.:f<671.?f-637.:f<710.?f-671.:f-710.;
        horizon=3.;
        a.y=f>=710.?q.y*.88+.24-h*.0077:q.y*.577+.143+.21*cos(h*.137);
        slide=f>=710.?0.:-.013*h;
        phase=.07*cos(h*.151);
    }
    if(f>=821.&&f<914.){horizon=.704;slide=.01*sin(f*.108);}
    if(Recut>=6347.&&Recut<6374.){
        vec2 b=(q-Gate.xy)/Gate.zw;
        float t=smoothstep(6347.,6373.,Recut);
        float rock=fb2(vec2(b.x*.551,.14*b.y+.027*f));
        vec3 low=texture(Sampler5,clamp(.5+(b-.5)*.64,.003,.994)).rgb*vec3(.26,.661,1.);
        vec3 sky=mix(vec3(.062,.361,.578),vec3(.028,.732,.961),sat(.33+.62*b.y-.27*rock));
        return mix(sky,low,smoothstep(.69,.79,b.y+.211*rock+.128*abs(b.x-.6)-t*.164)*.721);
    }
    if(f>=1321.){horizon=.61+.002*(f-1321.);a=turn(-.12+.1*ramp(1324.,1344.))*(a-.5)+.5;}
    if(Studio>=0.){a=q;phase=0.;horizon=.793;slide=.017;}
    vec2 pan=vec2(slide,phase);
    vec2 field=a+pan+clamp(Motion,vec2(-.029),vec2(.029));
    field.x=1.-abs(mod(field.x,2.)-1.);
    vec3 back=texture(Sampler2,clamp(field,.003,.997)).rgb;
    vec4 front=texture(Sampler3,clamp(a+pan*1.81,.002,.998));
    if(f>=3.&&f<59.){
        vec4 crag=texture(Sampler5,clamp(vec2((q.x-.219)*.64,.328+q.y*.428),.001,.999));
        float mass=smoothstep(.73-.228*q.y,.822-.236*q.y,q.x+.021*fb(q*4.));
        back=mix(back,crag.rgb*vec3(.59,.568,.62),mass);front.a*=.149;
    }
    if(f>=114.&&f<127.)back=texture(Sampler5,clamp(a+pan,.005,.995)).rgb;
    if(f>=599.&&f<710.){
        vec3 sh=texture(Sampler2,clamp(field+vec2(.009,.053),.005,.995)).rgb;
        vec2 upward=vec2(.007,.087);
        vec3 smear=sh;
        for(int k=-3;k<=3;++k)
            smear+=texture(Sampler2,clamp(field+upward*float(k),.005,.995)).rgb;
        float shadow=fb(vec2(.72+q.x*1.9,.137*q.y+.0127*f));
        back=mix(back,smear*.125,.917)*vec3(.76,.83,1.08)+vec3(.042,.083,.157)*shadow;
        if(f<637.)back*=.32+.681*span(595.,602.,621.,635.);
        front.a*=.117;
    }
    if(f>=710.&&f<787.){
        back=mix(back,vec3(.183,.422,.718),.986);
        back+=vec3(.177,.221,.311)*bump(p.x,.382)*(1.-ramp(735.,747.));
        front.a*=.36*(1.-ramp(709.,715.));
    }
    back=mix(back,front.rgb,front.a*.839);
    float m=fb(vec2(q.x*.71-.002*f,q.y*2.47));
    back+=vec3(.149,.281,.417)*bump(q.y-horizon+.074*(m-.6),.102)*(.41+.59*m);
    if(q.y>horizon-.024){
        float k=sat((q.y-horizon)/max(1.-horizon,.04));
        vec3 g=texture(Sampler4,vec2(.5+(q.x-.5)*(.91-.27*k),k)).rgb;
        back=mix(back,g,smoothstep(-.008,.021,q.y-horizon+.013*(m-.41)));
        float cast=0.;
        if(f<=2.||f>=191.&&f<221.||f>=388.&&f<419.){
            cast=bump(length((p-vec2(-.18,.437))*vec2(1.,6.9)),.391);
        }else if(f>=59.&&f<104.||f>=271.&&f<=303.||f>=821.&&f<904.){
            cast=bump(length((p-vec2(.016,.443))*vec2(1.,7.)),.344);
        }
        back*=1.-.674*cast;
    }
    return back;
}
// Hot-centred arc. The narrow edge fades at both ends instead of terminating in a square quad.
float arc(vec2 z,float radius,float start,float angle,float width,float aspect){
    z.y/=aspect;
    float a=mod(atan(z.y,z.x+.000001)-start+8.*PI,2.*PI)/angle;
    float mask=sat(a)*sat(1.-a)*4.;
    return mask*bump(length(z)-radius,width*(mask+.04));
}
float grains(vec2 z,float seed,float amount,float stretch){
    vec2 c=z*vec2(16.,16./stretch),index=floor(c);
    float h=rnd(index+seed);
    vec2 dc=fract(c)-vec2(.14+.7*h,.14+.7*rnd(index-2.7*seed));
    return smoothstep(1.-amount,1.,h)*edge(length(dc),.14*h)*(.45+.53*sin(33.*h+f*.132));
}
vec3 impact(vec2 center,float rad,float t,float squish){
    vec2 z=metric(q-center);
    z.y/=squish;
    float d=length(z);
    float a=atan(z.y,z.x+.000001);
    float broken=fb2(vec2(a*.31,d-t));
    float front=rad*t+.071*(broken-.5);
    float core=bump(d-front,.089+.06*t);
    float rays=pow(sat(.5+.5*sin(a*82.)*.61+.46*sin(175.*a)),6.);
    float flare=(core*.736+edge(d-front,.019)*.34+1.607*rays*bump(d-front-.096,.174));
    if(f>=501.&&f<546.){
        float plume=brokenCloud(vec2(.771*a,d-t*.53));
        float curl=front+.092*(plume-.43);
        flare=(.97*rays+.19)*bump(d-curl-.045,.107)*sat(.22+plume)+bump(d-curl,.042)*.704;
    }
    float disk=(1.-smoothstep(front-.084,front+.041,d))*(1.-smoothstep(.22,.674,t));
    return (flare*(.46+broken)+disk*1.19)*(1.-smoothstep(.66,1.,t))*mix(DAWN,SNOW,.84);
}
vec3 cuts(vec3 back){
    float e0=fb(p*vec2(1.42,2.72)+f*vec2(.001,-.0071));
    if(f<59.){
        float haze=span(2.,11.,22.,59.)*sat(.572+e0-.462*q.y)*(1.-.89*smoothstep(.49,.817,q.x));
        back+=vec3(.176,.302,.467)*haze;
    }else if(f>=104.&&f<151.){
        float pass=span(115.,120.,126.,138.);
        float y=q.y-.385+.054*q.x;
        back+=pass*vec3(1.,.19,.061)*(.143*bump(y,.104)+.37*edge(y,.019));
        back+=vec3(.49,.77,1.)*arc(metric(q-vec2(.48,.59)),.452,.393*(f-123.),2.571,.009,.402)*span(121.,126.,147.,151.);
        if(f>=129.){
            vec2 z=metric(q-vec2(.46,.438));
            float sweep=arc(z,.375,.542*(f-129.),3.687,.046,.742);
            back+=DAWN*(.259*sweep+.191*arc(z,.392,.542*(f-129.),2.96,.011,.742));
        }
    }else if(f>=150.&&f<221.){
        back+=impact(vec2(.45,.91),.66,ramp(166.,185.),.23)*span(166.,168.,171.,178.)*.61;
        back+=impact(vec2(.43,.92),.64,ramp(190.,207.),.24)*span(190.,192.,201.,211.);
        back+=vec3(.45,.63,.91)*e0*bump(p.y-.302,.196)*span(186.,195.,198.,212.);
    }else if(f>=251.&&f<304.){
        vec2 c=vec2(.494,.941);
        back+=impact(c,1.48,ramp(269.,281.),.59)*span(268.,270.,281.,285.);
        back+=LILAC*span(268.,272.,275.,289.)*bump(radius(c),.612)*(.3+.912*e0);
    }else if(f>=304.&&f<388.){
        float shine=span(316.,322.,326.,339.)+span(333.,335.,339.,344.)+span(368.,374.,379.,386.);
        back+=shine*vec3(.14,.35,.64)*(.46+e0*.36);
    }else if(f>=438.&&f<450.){
        float smoke=mist(p*vec2(2.,3.)+vec2(.004*f,.024*f));
        float t=ramp(440.,448.);
        back+=vec3(.72,.61,.4)*bump(q.y-.722+.16*t,.31)*smoke*t;
    }else if(f>=501.&&f<546.){
        back+=impact(vec2(.488,.534),.965,ramp(497.,532.),.625)*.717;
        vec2 bow=metric(q-vec2(.48,.51));
        float edgeNoise=stroke(vec2(.69*atan(bow.y,bow.x)+.051*f,length(bow)*.948));
        float amplitude=.462+.354*ramp(507.,536.)+(edgeNoise-.52)*.037;
        back+=SNOW*ring(bow,amplitude,.027,.638,0.)*.56*span(508.,516.,524.,537.);
    }else if(f>=546.&&f<568.){
        back+=impact(vec2(.454,.901+.3*ramp(548.,556.)),.49,ramp(542.,560.),.261)*.88;
    }else if(f>=710.&&f<787.){
        float layer=ramp(712.,749.);
        float d=stroke(vec2(q.y*1.4-f*.015,q.x*.44));
        float cloud=brokenCloud(vec2(q.x*.896,q.y*1.76-f*.037));
        vec3 wall=vec3(.073,.168,.40)*(.64+.763*d)+vec3(.17,.236,.303)*cloud;
        float fade=smoothstep(.34,.715,cloud);
        float mass=brokenCloud(vec2(q.x*1.72,q.y*.918-f*.031));
        wall=mix(wall,vec3(.714,.833,.951),smoothstep(.364,.671,mass)*span(731.,749.,768.,787.)*.48);
        wall=mix(wall,vec3(.014,.085,.476),.88*ramp(773.,779.));
        back=mix(back,wall,layer);
    }
    return back;
}
// The wider programme shifts the convergence point in time. Its iris follows
// the new seven-way crossing and the aperture pan, including the two white-out cuts.
vec3 repriseBeam(){
    float t=Recut;
    vec2 screen=(q-Gate.xy)/Gate.zw;
    float cy=.526;
    cy-=.109*sat((t-6516.)/5.)+.03*sat((t-6521.)/5.)+.073*sat((t-6526.)/4.);
    cy-=.008*sat((t-6530.)/4.);
    cy+=.083*sat((t-6534.)/5.)+.36*sat((t-6539.)/5.)+.461*sat((t-6544.)/6.);
    vec2 z=(screen-vec2(.579,cy))*vec2(1.764706,1.);
    float d=length(z);
    float spark=smoothstep(6516.,6524.,t);
    float column=smoothstep(6529.,6536.,t)*(1.-smoothstep(6580.,6589.,t));
    vec3 light=(LILAC*.73+.19)*bump(d,.168)*.91+SNOW*(bump(d,.071)+star(z,.243)*.81);
    vec3 c=light*spark*.661+DAWN*streak(z,14.,.212)*spark*.039*bump(d,.161);
    float fade=1.-smoothstep(6517.,6525.,t);
    if(fade>0.){
        for(int i=0;i<7;i++){
            float a=float(i)*.897598-.139626;
            vec2 offset=vec2(.351*cos(a),.178*sin(a))*fade;
            c+=bladeTint(i)*bump(length(z-offset),.118)*fade*.513;
        }
    }
    float r=abs(z.x-.0026*(fb2(vec2(.41*z.y,.016*t))-.5));
    float high=1.-smoothstep(-.034,.026,z.y);
    c+=column*high*(vec3(1.,.54,.063)*(.771*bump(r,.037)+.681*bump(r,.017))+SNOW*edge(r,.009));
    for(int i=0;i<3;i++){
        float age=(t-6523.-float(i)*12.2)/14.73;
        if(age<=0.||age>=1.)continue;
        vec2 delta=z+vec2(0.,-.147+.117*age);
        float a=ring(delta,.103+1.136*age,.018,.229,.021);
        a+=.467*ring(delta,.108+1.136*age,.051,.238,.026);
        c+=vec3(.07,.906,1.)*a*.748*(1.-smoothstep(.83,1.,age));
    }
    return c;
}
vec3 unionBeam(){
    if(Recut>=6516.&&Recut<6583.)return repriseBeam();
    vec2 c=vec2(.495,.482+.041*ramp(710.,727.)+.613*sat((f-727.)/21.));
    vec2 z=metric(q-c);
    float d=length(z);
    float t=span(710.,714.,732.,747.);
    float ray=fb(vec2(q.x*1.6+.031*f,q.y*.46));
    float deflect=sin(f*.51)*.0013;
    float line=abs(z.x+deflect);
    float rampOut=ramp(727.,730.);
    z.y+=.064;
    d=length(z);
    float radial=bump(d,.091)*.748+edge(d,.033)*.39+star(z,.19)*.602;
    vec3 m=(mix(LILAC,SNOW,.31)*radial+DAWN*streak(z,6.,13.)*.202)*t;
    if(f<=716.){
        for(int j=0;j<7;j++){
            float a=float(j)*6.283185/7.+.07;
            float close=1.-ramp(710.,715.);
            vec2 dxy=z-vec2(.193*cos(a),.074*sin(a))*close;
            m+=bladeTint(j)*bump(length(dxy),.055)*close*.891;
        }
    }
    float lit=1.-smoothstep(c.y-.065,c.y-.021,q.y);
    float shaft=bump(line,.038)*.439+bump(line,.016)*.629+1.39*edge(line,.009);
    m+=DAWN*(shaft*(.81+.27*ray)*rampOut*lit);
    for(int i=0;i<5;++i){
        float age=f-716.-float(i)*8.;
        if(age<0.||age>19.)continue;
        float k=age/19.;
        vec2 center=metric(q-vec2(c.x,c.y-.058-.046*float(i)));
        float r=.053+.96*k;
        float g=ring(center,r,.012,.219,.015)+ring(center,r-.017,.023,.216,.016)*.39;
        m+=(vec3(.035,.86,1.)*(.683-.442*k))*g*(1.-smoothstep(.6,1.,k));
    }
    float crossbar=span(775.,778.,785.,787.);
    m+=crossbar*mix(vec3(.162,.831,1.),vec3(.913,1.,1.),ramp(777.,786.))*(bump(q.y-.474,.112+.827*ramp(778.,786.))*.729+
                    .83*bump(q.y-.462,.031+.36*ramp(777.,785.)));
    return m;
}
vec3 tiger(vec3 bg,bool front){
    float t=ramp(824.,871.);
    vec2 c=vec2(.5,.523+.169*sin(t*PI));
    vec2 palms=(Palms.xy+Palms.zw)*.5;
    if(palms.x>0.)c=mix(c,palms,.68);
    if(Violet.x>.15)c=mix(c,Violet.xy,.27);
    float swirl=span(821.,831.,850.,869.);
    float r=.302-.121*t+.017*sin(.23*f);
    vec2 z=metric(q-c);
    float d=length(z);
    float b=fb(z*3.7+f*.028);
    float tori=0.;
    for(int i=0;i<4;++i){
        float j=float(i);
        vec2 v=turn((.07+.511*sin(j*3.1+f*.07))*(i<2?1.:-1.))*z;
        float mask=smoothstep(-.061,.05,v.y);
        float a=.231*f+j*2.26;
        float edge1=arc(v,r+j*.024,a,4.978,.009+j*.0017,.495);
        float fringe=arc(v,r+j*.024,a,5.287,.039,.472)*.23;
        tori+=(edge1+fringe)*(front?mask:1.-mask);
    }
    if(!front){
        float glow=(.29+t)*swirl*bump(d,.58);
        float fan=Recut>=6640.?1.-smoothstep(6724.,6749.,Recut):span(835.,847.,896.,911.);
        vec2 apex=vec2(q.x-.495,q.y-.299);
        float cloth=abs(apex.x)-(Recut>=6640.?.433:.371)+apex.y*.812+sin(apex.y*11.-f*.071)*.026;
        float cape=(1.-smoothstep(-.005,.004,cloth))*smoothstep(-.11,-.055,apex.y+.12*abs(apex.x))
                   *(1.-smoothstep(.188,.396,apex.y));
        vec3 purple=mix(vec3(.141,.024,.238),vec3(.451,.082,.531),sat(.44+.26*sin(19.*cloth)+.24*b));
        vec3 cloak=mix(bg,purple,cape*fan*.918);
        return cloak+LILAC*(tori*swirl*.84+glow*.294);
    }
    vec3 fx=mix(LILAC,SNOW,.26)*tori*swirl;
    float show=span(859.,873.,912.,914.);
    float core=.006+.067*ramp(860.,877.)+.292*ramp(901.,913.);
    if(f>=897.&&White.x>.08){z=metric(q-mix(c,White.xy,.635));d=length(z);}
    float aura=bump(d,core+.083)*1.241+bump(d,core+.225)*.48;
    float ball=edge(d,core*1.21)*1.781+ring(z,core,.006,1.,0.)+star(z,core*2.31)*.39;
    float rays=streak(z,9.,3.)*(.21+.71*b);
    fx+=show*(vec3(.87,.13,.78)*aura*(.54+b*.45)+SNOW*ball+LILAC*rays);
    vec2 left=metric(q-Palms.xy),right=metric(q-Palms.zw);
    fx+=swirl*LILAC*(bump(length(left),.064)+bump(length(right),.064))*.52;
    // The purple wake follows each wrist separately before the sphere forms.
    float crossing=span(826.,834.,855.,869.);
    vec2 hub=metric(q-vec2(.503,.547));
    float w=span(822.,831.,846.,854.);
    fx+=mix(vec3(.958,.256,.832),SNOW,.329)*arc(hub,.419,.183*f,4.147,.016,.816)*crossing;
    fx+=LILAC*arc(hub,.397,.183*f+.71,5.04,.033,.754)*crossing*.48;
    fx+=LILAC*.312*ring(metric(q-vec2(.5,.902)),.473,.048,.192,.021)*w;
    fx=mix(fx,SNOW*(.48+.7*b)+ICE*.39,ramp(907.,913.)*bump(d,.532));
    float mistGain=span(822.,832.,903.,914.);
    float sky=mist(p+vec2(.005*f,.012*f));
    vec3 cool=vec3(.22,.285,.35)*mistGain*(.246+.432*sky);
    return mix(bg,bg*vec3(.839,.899,.811),mistGain)+Power*fx*.883+cool;
}
vec3 rush(bool glow){
    vec2 z=p;
    vec3 base;
    if(f<821.){z+=vec2(.284,-.126);}
    if(f>=914.&&f<951.){float k=sat((f-922.)/21.);
        z+=vec2(.027,.004)+vec2(.65,-.445)*k;
    }
    if(f>=914.&&f<=923.)z-=vec2(.504,-.314)*(1.-ramp(914.,923.));
    if(f>=1009.){z-=mix(vec2(.604,-.453),vec2(-.39,.278),sat((f-1008.)/38.));}
    if(White.x>0.&&White.w>.013&&f<951.&&f>922.)z=mix(z,metric(q-White.xy),.247);
    float theta=f<821.?.396:.59;
    vec2 r=turn(theta)*z;
    float g=fb(r*vec2(1.41,3.7)+vec2(.04*f,0));
    float sp=mix(stroke(vec2(r.x*.57+f*.018,r.y*1.381)),fb(vec2(.68*r.x+.012*f,3.12*r.y)),.65);
    sp=mix(sp,.54,.293);
    float center=.106*(g-.5);
    float thick=f<821.?.143:f<951.?.099:.059;
    float wide=thick+.068*r.x+.037*sp;
    float a=bump(r.y-center,max(.018,wide)),b=bump(r.y,max(.013,wide*.331));
    float mask=smoothstep(-.14,.094,r.x+.076*g);
    vec3 j=mix(SUN,DAWN,.61);
    if(f<821.)j=mix(vec3(1.,.717,.24),SNOW,smoothstep(-.08,.316,r.x));
    vec3 plum=vec3(.754,.162,.93);
    float redfront=r.x+.532*r.y;
    float enemy=f<821.?0.:f<951.?span(916.,925.,927.,929.):1.;
    float hit=f<821.?span(790.,806.,813.,821.):f<951.?span(919.,924.,928.,934.):.681;
    float left=smoothstep(.087,.373,-redfront);
    float tail=bump(r.y,.086)*bump(r.x+.11,f<951.?.163:.237)*enemy*(1.-mask);
    vec3 cloud=vec3(.04,.093,.199)*(.482+.73*g)+vec3(.08,.198,.362)*sp;
    float veil=brokenCloud(vec2(r.x*.84+.018*f,r.y*1.53-.004*f));
    if(f<951.){
        vec3 smoke=mix(vec3(.046,.103,.172),vec3(.734,.707,.671),
                         sat(.57*veil+.12*sp+.713*q.y-.274));
        cloud=mix(cloud,smoke,.79);
        if(f>=914.)cloud*=mix(vec3(.56,.65,.78),vec3(.954,.8,.741),veil);
    }
    float flash=star(z,.196)*hit;
    if(f>=914.&&f<951.){
        cloud=mix(cloud,vec3(.774,.633,.534),smoothstep(.05,.951,q.y)*(.109+.52*g));
        cloud*=1.-span(923.,928.,942.,949.)*.441;
    }
    if(f>=1009.){
        float sky=smoothstep(.221,.994,q.y+.381*(veil-.524));
        cloud=cloud*(.44+.51*ramp(1031.,1048.))+vec3(.148,.332,.491)*sky;
        cloud+=sky*vec3(.391,.357,.268)*veil;
    }
    if(!glow){
        float travel=f<821.?1.:f<951.?1.-ramp(941.,951.):1.-ramp(1044.,1079.)*.64;
        base=cloud+travel*(j*a*mask*(.921+.561*sp)+plum*tail*.871+SNOW*b*mask*.856);
        if(f>=1009.&&f<1039.){
            vec2 wake=r+vec2(.21,0);
            base+=plum*edge(wake.y,.037)*bump(wake.x,.212)*.471;
        }
        base+=SNOW*bump(length(r),.173)*hit+DAWN*bump(length(r),.254)*.356;
        base+=plum*left*tail*sp;
        if(f>=1009.)base+=vec3(.02,.069,.166)*q.y;
        if(f>=914.&&f<951.)base=mix(cloud,base,.733+.202*hit);
        if(f>=1009.)base=mix(cloud,base,.829);
        if(f<821.){
            float cool=smoothstep(-.13,.272,r.x);
            vec3 leading=mix(vec3(1.,.694,.205),vec3(.78,.911,1.),cool);
            vec3 beam=leading*(a*(.65+.21*sp)+b*.392);
            beam+=leading*bump(length(r),.126)*(.29+.23*hit);
            base=cloud+beam*(.36+.54*mask);
            base+=vec3(.232,.29,.42)*smoothstep(.183,.88,q.y)*(.337+g);
            base+=vec3(.191,.146,.118)*ramp(803.,819.);
        }
        return base;
    }
    vec3 cores=j*b*mask*sp*.452+mix(plum,SNOW,.53)*tail*.61*sp;
    if(f>=928.&&f<940.)cores+=ring(z,.107+(f-928.)*.047,.014,.36,-.59)*DAWN*.862;
    if(f<821.){
        vec2 crest=metric(q-vec2(.481,.498));
        float turn0=f*.376;
        float wave=ring(turn(.418)*crest,.234,.008,.38,1.57);
        cores+=.629*mix(ICE,SNOW,.47)*wave;
        for(int i=0;i<6;i++){
            float phi=turn0+float(i)*1.0472;
            cores+=star(crest-vec2(cos(phi)*.042+sin(phi)*.082,sin(phi)*.21),.069)*vec3(.686,.86,1.);
        }
    }
    if(f<821.)return cores*.723+SNOW*flash*.521+vec3(.286,.536,.736)*bump(r.y,.224)*mask*veil;
    return SNOW*flash+cores*(f<951.?.711:.583);
}
vec3 burstSet(bool close){
    float grow=ramp(952.,998.);
    vec2 v=metric(q-vec2(.678-.095*grow,.336+.24*grow));
    vec2 s=turn(.732)*v;
    float noise=mist(v*vec2(.88,1.4)+vec2(.02*f,-.011*f));
    float u=length(v);
    float r=.244+.163*grow+.124*(noise-.4);
    float x=atan(s.y,s.x+.000001);
    float rays=pow(max(0.,.42+.301*sin(51.*x)+.45*sin(127.*x)),6.)*(.09+.462*(1.-grow));
    if(close)return (SNOW*bump(u-r,.042)*.107+mix(ICE,LILAC,noise)*rays*bump(u-r,.29)*.265
                  +SNOW*bump(u,.124)*.382+SNOW*bump(u,r)*.21);
    vec3 rim=mix(vec3(.07,.36,1.),vec3(.948,.259,1.),sat(s.x+.35+noise*.5));
    return vec3(.016,.076,.173)*(.464+noise)+rim*bump(u,r+.19)*.813
         +SNOW*(bump(u,r)*.486+edge(u,r*.862)*.334)+rim*bump(u-r,.12)*.164
         +vec3(.071,.19,.237)*grow*noise;
}
float bolt(vec2 u,float offset,float seed,float w){
    float crack=fb2(vec2(seed+u.y*.517,.36*u.y));
    float jitter=fb2(vec2(seed+.294,u.y*2.4));
    float x=u.x-.047*sin(u.y*11.+seed)-.169*(crack-.49)-.022*(jitter-.52)-offset;
    return bump(x,w)+.52*bump(x,5.*w)+.19*bump(x,17.*w);
}
vec3 peak(){
    vec2 sh=q;
    sh+=clamp(Motion*1.52,vec2(-.041),vec2(.041));
    if(f>=1246.)sh=.5+(sh-.5)*mix(.684,1.156,ramp(1246.,1276.));
    vec3 bg=texture(Sampler5,clamp(sh,.001,.999)).rgb;
    if(f<1246.){
        float pan=ramp(1079.,1121.);
        vec2 u=vec2(q.x-.556,q.y+.144*pan);
        vec2 jitter=vec2(.002*sin(f*.833),.002*sin(f*.394));
        vec3 stone=texture(Sampler5,clamp(vec2(q.x,.04+q.y*.786+.131*pan)+jitter,.001,.999)).rgb;
        float phase=floor(f/3.)*.024;
        float mk=smoothstep(.26,.47,stone.b);
        float tail=span(1080.,1091.,1113.,1122.);
        float source=bump(u.y,.362);
        float cur=bolt(u,0.,phase,.004+.009*source)*(.882+.981*source);
        float fork1=bolt(turn(.24)*u,.019,.42+phase*.31,.0029)*smoothstep(.082,.371,u.y);
        float fork2=bolt(turn(-.36)*u,-.041,1.382+phase*.5,.0023)*smoothstep(.17,.59,u.y);
        float fork3=bolt(turn(.53)*u,-.113,2.223+phase*.25,.0018)*smoothstep(.372,.647,u.y);
        float light=(cur+.646*fork1+.466*fork2+.382*fork3)*(.252+.748*tail+.689*source);
        float flash=.162+.371*White.w+.119*sin(f*1.31);
        float cloud=brokenCloud(p*.92+vec2(.282,f*.006));
        vec3 sky=mix(stone,vec3(.841,.859,.992),mk*.468);
        sky=mix(sky,mix(vec3(.394,.293,.557),vec3(.811,.716,.873),cloud),
                (.181+.412*cloud)*smoothstep(.291,.997,q.y));
        vec3 cold=vec3(.72,.207,.991)*(.231*bump(u.x,.214)+.127*cloud)+vec3(.136,.092,.069)*flash;
        return sky*.882+Power*(cold*.603+light*mix(vec3(.79,.226,.891),SNOW,source*.653)*.514);
    }
    vec2 z=p-vec2(-.009,.061+.113*ramp(1246.,1279.));
    float a=atan(z.y,z.x+.000001);
    float r=length(z);
    float heat=ramp(1249.,1284.);
    float v=ramp(1281.,1297.);
    float n=brokenCloud(z*2.88+vec2(-.024*f,.031*f));
    n=mix(n,mist(z*1.65+vec2(-.014*f,.036*f)),.251);
    float streaks=sin(31.*a)*.136+sin(13.*a)*.071;
    float c=.054+.384*heat+.29*v+.129*(n-.41);
    float edgeR=bump(r-c+.041*streaks,.029)+bump(r-c,.11)*.37;
    vec3 fire=mix(vec3(1.,.271,.017),vec3(1.,.832,.394),n);
    vec3 tint=mix(vec3(.77,.674,1.),fire,heat);
    float plume=(1.-smoothstep(c-.08,c+.174,r-.077*streaks+(.47-n)*.36));
    float rays=streak(z,14.,1.88)*.371;
    float whiteout=bump(f-1252.,6.)+bump(f-1286.,4.)+.61*bump(f-1303.,6.);
    float core=bump(r,c*.873+.092);
    bg=mix(bg,SNOW*(.434+.633*n),.176+.496*whiteout);
    bg+=tint*(.191+.32*n)*smoothstep(.06,.42,q.y)*heat;
    vec3 add=Power*(.752*core+.33*edgeR+plume*.331)*tint;
    add+=tint*Power*(rays+whiteout*bump(q.y-.481,.314))+SNOW*bump(r,.211)*(.589+whiteout);
    vec3 smoke=mix(vec3(.209,.165,.223),vec3(.82,.59,.46),sat(n+.127))*mix(1.17,1.,heat);
    // Keep the summit visible above the smoke line until the near boulders enter.
    float lip=.534+.108*heat-.307*v+.042*sin(q.x*14.+f*.083)+.162*(n-.451);
    vec3 litRock=texture(Sampler5,clamp(vec2(.044+.94*q.x,.029+q.y*.986),.001,.999)).rgb;
    float mistTop=smoothstep(lip-.214,lip+.057,q.y);
    vec3 cliff=mix(litRock,vec3(.762,.711,.891),.253+.284*n);
    cliff+=bump(q.x-.504,.063+.017*n)*(.211+.4*whiteout)*mix(SNOW,LILAC,.269);
    float flashover=.096+.533*ramp(1280.,1303.);
    vec3 blast=mix(cliff+vec3(.231,.17,.101)*heat,bg+add,max(flashover,mistTop));
    blast+=SNOW*.871*bump(q.y-lip+.081,.067)*bump(f-1252.,4.42);
    blast+=mix(DAWN,SNOW,.49)*edge(q.x-.483+.083*q.y,.078)*span(1246.,1247.,1252.,1264.);
    blast+=SUN*.61*bump(q.y-lip,.174)*heat*(.232+.766*n);
    float lobe=fb2(vec2(atan(z.x,z.y)*.528,r-.032*f));
    blast+=DAWN*.544*heat*bump(r-.129-.311*lobe,.098)*v;
    float wall=smoothstep(.08,.57,r+.411*(n-.38));
    return mix(blast,smoke,.581*wall*(.127+.721*heat)*mistTop);
}
// Ash moved by one radial velocity per fragment cell; size and occlusion grow as the rock approaches.
vec3 debris(vec3 scene,vec2 origin,float start,float duration,float density,float scale,vec3 color){
    float t=sat((f-start)/duration);
    if(t<=0.||t>=1.)return scene;
    vec2 v=metric(q-origin);
    v.y-=t*t*.27;
    float age=.47+t*2.68;
    vec2 seed=v/age*density;
    vec2 index=floor(seed),cell=fract(seed)-.5;
    float h=rnd(index+vec2(.7,3.4));
    cell=turn(h*12.+(t+h)*8.)*cell;
    float width=(.053+.246*h*h)*scale*sqrt(t);
    cell+=.035*sin(cell.yx*21.+h*15.);
    float dist=max(abs(cell.x)*.89,abs(cell.y)*1.121);
    dist=max(dist,dot(abs(cell),vec2(.58,.662)));
    float mask=(1.-smoothstep(width,width+.021,dist))*smoothstep(.61,.694,h)*smoothstep(.03,.115,t);
    float glint=sat(.17+cell.y*4.+cell.x*.7);
    float shade=mask*(1.-smoothstep(.37,.494,max(abs(cell.x),abs(cell.y))))*(1.-smoothstep(.81,1.,t));
    return mix(scene,color*(.806+h*.441)+glint*SUN*.33,shade);
}
vec3 cyclone(bool front){
    float top=ramp(1206.,1210.);
    float n=mix(brokenCloud(vec2(p.x*.948-f*.021,p.y*2.17+f*.023)),
                mist(vec2(p.x*.842-f*.032,p.y*2.61+f*.016)),.286);
    float m=stroke(vec2(p.x*.651-f*.021,p.y*.26-.0018*f));
    vec2 z=metric(q-vec2(.49,.534-.171*top));
    vec3 arcColor=mix(SUN,DAWN,.52);
    float base=.361+.138*sin(.187*f);
    float layers=0.;
    for(int i=0;i<6;++i){
        float j=float(i);
        vec2 w=turn(.09*sin(j+f*.073)+.104*top)*z;
        w.y+=.102*(j-2.51)+.066*sin(f*.13+j);
        float rad=base+.102*cos(j+f*.18)+.073*j;
        float tilt=mix(.236,.58,top);
        float t=arc(w,rad,f*.251+j,5.92,.018+.008*j,tilt);
        float g=arc(w,rad+.039,f*.251+j+.4,4.91,.082+.011*j,tilt);
        layers+=(front?smoothstep(-.045,.018,w.y):1.-smoothstep(-.045,.018,w.y))*(t*.591+g*.214);
    }
    float charge=span(1156.,1167.,1171.,1181.)*.312+ramp(1227.,1236.);
    float shaft=bump(z.x,.013+charge*.061)+.4*bump(z.x,.151);
    if(front){
        vec3 light=arcColor*(layers*.632+.642*charge*shaft);
        vec2 body=metric(q-Heart.xy);
        float wind=span(1171.,1181.,1204.,1209.);
        vec2 spin=turn(-.603)*body;
        float ring0=arc(spin,.177,f*.451,5.733,.029,.594);
        float ring1=arc(spin,.284,f*.46+2.,4.952,.02,.456);
        light+=wind*mix(DAWN,SNOW,.733)*(ring0+ring1);
        light+=wind*SUN*bump(length(body),.278)*(.521+.309*n);
        light+=span(1233.,1238.,1244.,1246.)*SNOW*bump(q.y-.677,.285)*(.742+.39*m);
        light+=DAWN*(.086+.38*m)*bump(length(z),.292);
        light+=SNOW*(.41*grains(p+vec2(-.036*f,.019*f),6.,.6,1.72)+.37*layers);
        light+=span(1231.,1235.,1239.,1246.)*.46*impact(vec2(.51,.621),1.11,ramp(1230.,1245.),.58);
        return light;
    }
    vec3 temp=mix(vec3(.198,.107,.117),vec3(.797,.435,.173),n*.961);
    float ripples=stroke(vec2(.354*p.x+.036*f,.18*p.y+.011*f));
    temp+=SNOW*(ripples*.614-.186)*(.7+.26*n);
    vec3 baseLayer=temp+arcColor*(.579*n+.174*m)+DAWN*layers*.531+SNOW*shaft*.29*charge;
    float nearSpirit=span(1163.,1178.,1207.,1211.);
    vec3 coals=mix(vec3(.139,.066,.129),vec3(.924,.547,.211),sat(n+m*.371));
    baseLayer=mix(baseLayer,coals,.647*nearSpirit);
    baseLayer=mix(baseLayer,mix(vec3(.311,.111,.05),vec3(.823,.298,.043),n)+DAWN*layers*.524,top*.71);
    baseLayer+=mix(SUN,SNOW,.34)*bump(length(z),.562)*.313;
    return debris(baseLayer*.823,vec2(.49,.53),1117.,136.,6.9,1.48,vec3(.277,.129,.055));
}
vec3 aftermath(vec3 bg,bool front){
    vec2 t=q+vec2(.167*ramp(1321.,1368.),-.141*ramp(1326.,1356.));
    float n=brokenCloud(.647*t+vec2(.007*f,.003*f));
    float smoke=brokenCloud(.642*t+vec2(.017,-.009*f));
    float ash=brokenCloud(.548*t+vec2(.006*f,.004*f));
    float wave=ramp(1323.,1340.);
    if(front){
        vec4 wood=texture(Sampler7,vec2(.073+.846*q.x,.19+.804*q.y-.171*ramp(1321.,1356.)));
        float haze=sat((.172+.746*ramp(1363.,1380.))*(smoke+.167)+.639*ramp(1375.,1400.)*q.y);
        haze=max(haze,ramp(1366.,1382.)*smoothstep(.458,.811,q.y));
        vec3 lower=mix(vec3(.051,.041,.052),vec3(.294,.264,.291),smoke);
        vec3 dust=mix(vec3(.786,.831,.879),lower,smoothstep(.038,.763,q.y+.591*(smoke-.5)));
        vec3 outColor=mix(bg,dust,haze);
        vec2 core=metric(q-Heart.zw);
        float heat=span(1321.,1328.,1364.,1372.);
        outColor+=heat*bump(length(core),.18)*vec3(.591,.213,.121)*(.315+.639*n);
        outColor+=grains(4.1*core+vec2(.041*f,.014*f),5.39,.169,.87)*SUN*.457*heat;
        outColor+=vec3(.69,.121,.051)*bump(radius(vec2(.46,.81)),.352)*span(1353.,1365.,1377.,1396.)*n;
        outColor+=DAWN*grains(p+vec2(.004*f,.002*f),7.,.16,.67)*.47;
        return mix(outColor,wood.rgb,wood.a*wave);
    }
    vec3 cloud=mix(vec3(.032,.031,.046),vec3(.82,.847,.902),sat(n+.28*ash-.091+.76*(.36-q.y)));
    vec3 swirl=mix(vec3(.094,.078,.103),vec3(.831,.86,.889),
                   sat(n+.065*ash+.92*(.383-q.y)));
    vec2 trail=turn(-.35)*metric(q-Heart.zw);
    swirl-=vec3(.141,.127,.106)*bump(trail.x,.119)*bump(trail.y+.172,.28)*span(1327.,1332.,1362.,1379.);
    return mix(bg*.714,mix(swirl,cloud,.18),wave);
}
vec3 body(vec3 bg,vec4 c,vec4 neighbor,float fill){
    vec3 a=c.rgb;
    float outline=sat(c.a-neighbor.a);
    a=mix(a,vec3(.082,.068,.117),.338*outline);
    a*=vec3(1.112,1.135,1.158);
    a+=vec3(.022,.037,.089)+vec3(.044,.085,.16)*fill;
    float hue=span(1078.,1124.,1319.,1321.);
    if(Studio<0.)a=mix(a,a*vec3(1.47,1.19,.843)+vec3(.217,.063,.012),hue*.806);
    a+=SNOW*fill*.128;
    return mix(bg,a,c.a);
}
void main(){
    f=Frame;
    float gate=1.33333333*Gate.z/Gate.w;
    vec2 shape=vec2(1.)/min(vec2(1.),vec2(Viewport.y/Viewport.x*gate,Viewport.x/Viewport.y/gate));
    vec2 full=vec2(uv.x,1.-uv.y)*shape+.5*(1.-shape);
    q=Gate.xy+Gate.zw*full;
    p=metric(q-.5);
    if(any(lessThan(full,vec2(0)))||any(greaterThan(full,vec2(1)))){
        fragColor=vec4(.012,.017,.025,1.);return;
    }
    vec4 a=texture(Sampler0,uv),b=texture(Sampler1,uv);
    vec4 o=texture(Sampler0,uv+vec2(.9,-1.1)/Viewport);
    vec4 oo=texture(Sampler1,uv+vec2(-1.1,.97)/Viewport);
    if(Studio>=0.){
        f=0.;
        vec3 mat=setPaint()*.612+vec3(.016,.048,.051);
        mat+=vec3(.212,.291,.274)*bump(length(p),.47);
        mat+=DAWN*ring(p,.314,.00194,1.,0.)*.31;
        mat*=1.-.291*ring(p-vec2(0,.371),.146,.041,.21,0.);
        fragColor=vec4(body(mat,a,o,.051),1.);return;
    }
    bool dash=(f>=788.&&f<821.)||(f>=914.&&f<951.)||(f>=1009.&&f<1079.);
    bool duel=f>=951.&&f<1009.,magenta=f>=821.&&f<914.;
    bool fire=f>=1122.&&f<1246.;
    bool crash=f>=1246.&&f<1321.;
    vec3 c;
    if(dash)c=rush(false);
    else if(duel)c=burstSet(false);
    else if(fire)c=cyclone(false);
    else if(crash||f>=1079.&&f<1122.)c=peak();
    else{
        c=setPaint();
        if(f>=1321.)c=aftermath(c,false);
        else if(magenta)c=tiger(c,false);
        else c+=Power*(cuts(c)-c);
    }
    float he=sat(White.w*.769+Exposure.w*.363);
    c=body(c,b,oo,he);
    if(f>=710.&&f<777.)c+=Power*(Recut>0.?.217:.4)*unionBeam();
    // The throw dissolves into a live close-up over three exposures.
    if(f>=123.&&f<126.)c=mix(c,body(c,a,o,he),.24+.64*ramp(122.,126.));
    else c=body(c,a,o,he);
    if(f>=1321.)c=aftermath(c,true);
    else if(magenta)c=tiger(c,true);
    else if(dash){
        c+=Power*(rush(true)+.51*swords(.71,.004));
        if(f>=1034.){
            float t=ramp(1033.,1078.);
            vec2 pt=vec2(.17,.84);
            float h=q.x-.143-.131*t-.12*q.y+.073*fb2(p*1.936);
            vec3 rock=texture(Sampler5,vec2(q.x+.312,q.y+.165)).rgb*.373;
            c=mix(c,rock,(1.-smoothstep(.01,.032,h))*ramp(1034.,1043.));
            c+=Power*impact(pt,1.081,ramp(1036.,1065.),.283)*.74*span(1037.,1040.,1063.,1066.);
            c=debris(c,pt,1032.,53.,7.1,1.65,vec3(.021,.038,.071));
        }
    }else if(duel)c+=Power*(burstSet(true)+swords(.398,.003));
    else if(fire)c+=Power*(cyclone(true)+swords(1.,.009));
    else if(crash){
        c=debris(c,vec2(.529,.517),1246.,79.,7.1,.887,vec3(.077,.037,.023));
        c=debris(c,vec2(.513,.557),1281.,44.,3.14,2.74,vec3(.121,.042,.013));
        c=debris(c,vec2(.486,.534),1296.,29.,2.01,4.19,vec3(.259,.082,.007));
    }else if(f>=710.&&f<787.)c+=Power*(unionBeam()*.893+swords(.62,.004));
    else if(f<710.){
        float size=.005;
        float lit=.59;
        if(f>=304.&&f<388.){size=.009;lit=.721;}
        if(f>=122.&&f<150.){size=.016;lit=.86;}
        if(f>=450.&&f<501.){size=.011;lit=.84;}
        if(f>=599.){
            float tail=span(615.,620.,628.,636.)+span(654.,658.,663.,668.)+span(674.,681.,693.,703.);
            size=.006+.011*tail;
            lit=.71+.536*tail;
            if(f<671.){
                vec2 c1=metric(q-(f<637.?vec2(.34,.1):vec2(.523,.195)));
                float lo=arc(c1,.553,1.031+(f<637.?-.88:.2),2.991,.015,.82);
                float hi=arc(c1,.682,.175,2.522,.009,.791);
                c+=Power*tail*(lo+hi*.441)*(f<637.?DAWN:ICE);
            }
        }
        c+=Power*swords(lit,size);
        if(f<59.){
            c=mix(c,vec3(.46,.649,.883),span(4.,14.,21.,57.)*fb(p+vec2(.009*f,0.))*.571);
            c=mix(c,vec3(.106,.185,.269),.214*smoothstep(.317,.849,q.x));
        }
        if(f>=271.&&f<291.)c=debris(c,vec2(.48,.931),268.,22.,8.86,1.249,vec3(.051,.032,.091));
        if(f>=439.&&f<450.){
            float haze=mist(p+vec2(-.011*f,.018*f))*ramp(439.,445.)*bump(q.y-.66,.423);
            c=mix(c,vec3(.951,.773,.496),haze);
            c=debris(c,vec2(.481,.73),438.,19.,12.41,1.056,vec3(.066,.046,.023));
        }
    }
    float luminance=dot(c,vec3(.263,.614,.123));
    float target=dot(Exposure.rgb,vec3(.3,.59,.11));
    c*=mix(.831,1.112,sat(target*1.9));
    c=mix(c,Exposure.rgb,.041);
    c+=Power*.073*Gold.w*SUN*bump(radius(Gold.xy),.349);
    if(f>=3.&&f<24.)c*=.052+.95*ramp(4.,23.);
    if(f>=618.&&f<637.)c*=1.-.61*ramp(622.,636.);
    if(f==787.)c*=.241;
    float v=smoothstep(.32,.826,length(p));
    vec3 glow=c*(1.-.212*v);
    glow+=vec3(.048,.117,.171)*(bump(radius(Heart.zw),.472)+bump(radius(Focus.xy),.292))*.237;
    // Shoulder compression follows the source highlight area rather than clipping all channels to white.
    float limiter=sat(White.w*2.43);
    float hot=dot(glow,vec3(.232,.659,.109));
    float soft=.711+.067*limiter;
    float shoulder=soft+(.398+.322*limiter)*(1.-exp(-max(0.,hot-soft)*2.321));
    if(hot>soft)glow*=shoulder/hot;
    if(crash){
        float soot=ramp(1253.,1293.);
        float n=fb(p*2.3+vec2(-.017*f,.019*f));
        float peak0=bump(length(p-vec2(.0,.114)),.156+.12*soot+.05*n);
        float rim=bump(q.y-.58+.095*n,.194);
        vec3 stone=texture(Sampler5,clamp(.5+(q-.5)*(.75+.517*soot),.003,.997)).rgb;
        float silhouette=smoothstep(.064,.441,length(p))*mix(.21,.59,soot);
        glow=mix(glow,stone+vec3(.2,.139,.168)*n,silhouette*(1.-.317*limiter));
        glow*=mix(vec3(.83,.86,.946),vec3(.992,.76,.583),soot);
        glow+=(.21+.15*limiter)*peak0*SNOW+SUN*.227*rim*soot;
        glow+=max(vec3(0.),Exposure.rgb-vec3(.56,.49,.368))*.268;
        float ash=brokenCloud(2.*p+vec2(-.017*f,.024*f));
        float flank=smoothstep(.117,.525,length(p)+.176*(ash-.5));
        vec3 smoke=mix(vec3(.115,.061,.068),vec3(.692,.391,.144),sat(.33+n*.467-.45*ash));
        glow=mix(glow,smoke,flank*soot*span(1274.,1288.,1315.,1321.)*(.39+.3*ash));
    }
    if(f>=1009.&&f<1079.)glow*=.873+.104*limiter;
    if(f>=710.&&f<757.){
        float over=smoothstep(.701,1.,q.y)*span(709.,710.,742.,757.);
        vec3 air=vec3(.218,.461,.721)*(.814+.345*fb(p+vec2(.01*f,0)));
        glow=mix(glow,air,over*.841*(1.-smoothstep(.539,.933,hot)));
    }
    if(f>=1122.&&f<1239.){
        float bodyMask=max(a.a,b.a);
        vec3 cast=a.a>.2?a.rgb:b.rgb;
        vec3 orange=cast*vec3(1.16,.961,.674)+vec3(.163,.077,.021);
        float focus=span(1173.,1178.,1207.,1213.);
        vec3 warm=mix(orange,cast*vec3(1.09,.97,.84)+vec3(.09,.084,.059),focus);
        glow=mix(glow,warm,(.534+.223*focus)*bodyMask*(1.-ramp(1229.,1239.)));
    }
    if(f>=821.&&f<899.)glow+=vec3(.016,.021,.024);
    if(f>=304.&&f<388.)glow=mix(glow,glow*vec3(.878,.917,1.),.412);
    if(f>=1246.&&f<1321.)glow=mix(glow,glow*vec3(1.024,.963,.882),.53*ramp(1261.,1286.));
    if(Recut>=6249.){
        float t=Recut;
        float noiseA=fb2(p*1.431+vec2(-.013*t,.032*t));
        float matte=max(a.a,b.a);
        vec3 fur=mix(b.rgb,a.rgb,a.a);
        if(t>=6307.&&t<6374.)glow+=vec3(.007,.151,.245)*(1.-matte)*.593;
        if(t>=6307.&&t<6322.){
            vec2 r=vec2(1.42*(full.x-.566),1.74*(full.y-.46));
            float arc=length(r)-.21-.96*smoothstep(6306.,6322.,t)+.069*(noiseA-.5);
            glow+=Power*SNOW*(.53*bump(arc,.143)+.279*bump(arc,.32))*(1.-matte);
        }
        if(t>=6450.&&t<6469.)glow+=vec3(.03,.216,.168)*(1.-matte)*noiseA;
        if(t>=6516.&&t<6583.)glow=mix(glow,fur+.004,matte*.321);
        if(t>=6583.&&t<6603.){
            float flash=smoothstep(6583.,6594.,t);
            float stripe=bump(full.y-.511,.153+.491*flash);
            glow=mix(glow,mix(vec3(.04,.796,1.),vec3(.886,1.,1.),stripe),.496);
        }
        if(t>=6603.&&t<6640.){
            vec2 z=turn(.343)*vec2((full.x-.38)*1.7647,full.y-.604);
            float noise=fb(z*vec2(.393,1.741)+vec2(.021*f,0.));
            vec3 plume=vec3(.967,.566,.091)*(.471+.45*noise)+.092;
            glow=mix(glow,plume,(1.-smoothstep(.14,.39,z.x))*(.581-.46*matte));
            glow=mix(glow,fur*vec3(1.39,1.04,.738)+vec3(.29,.091,.037),matte*.677);
            glow+=Power*swords(.59,.004)*.512;
            for(int i=0;i<6;i++){
                float angle=.926*float(i);
                vec2 g=z-vec2(.18+.144*float(i),.311*cos(4.351*angle));
                glow+=Power*bladeTint(i)*(.664*bump(length(g),.086)+star(g,.126)*.58+.16*bump(g.y,.014)*smoothstep(-.014,.061,g.x));
            }
        }
        if(t>=6640.&&t<6752.){
            float sw=smoothstep(6643.,6656.,t)*(1.-smoothstep(6681.,6695.,t));
            vec2 d=metric(q-vec2(.502,.526-.109*sin((t-6641.)*.127)));
            vec2 n=turn(.103*sin(t*.169))*d;
            glow+=Power*vec3(.792,.064,.575)*sw*(ring(n,.316,.009,.386,.019)+.359*ring(n,.304,.031,.433,-.051));
            float hold=1.-smoothstep(6712.,6732.,t);
            glow=mix(glow,fur*vec3(1.026,.871,.793),matte*.407*hold*(1.-bump(length(d),.061)));
        }
        if(t>=7002.&&t<7152.){
            if(t>=7008.&&t<7052.){
                float over=1.-smoothstep(7042.,7051.,t);
                vec2 u=(full-vec2(.358,.375))*vec2(1.765,1.);
                float ph=.067*sin((t-7008.)*.116);
                float bar=bump(u.y+.012*u.x+.027,.056)*smoothstep(-.024,.126,u.x)*(1.-smoothstep(.623,.713,u.x));
                float flare=bump(u.y+.012*u.x+.027,.022)*bump(u.x-.47,.317);
                glow+=Power*over*(DAWN*bar*(.667+ph)+SNOW*.39*flare);
            }
            if(t>=7072.&&t<7110.){
                vec2 k=(full-.5)*vec2(1.7647,1.);
                vec2 a1=turn(-.371)*k;
                float ringAge=(t-7072.)*.322;
                glow+=Power*(arc(a1,.621,ringAge,4.317,.019,.386)*vec3(1.,.838,.518)+
                    arc(a1,.632,ringAge+.21,3.712,.033,.449)*SNOW*.718)*(1.-.79*matte);
            }
            if(t>=7110.&&t<7138.){
                vec2 a1=(full-.5)*vec2(1.7647,1.);
                float r=length(a1*vec2(.91,1.959));
                glow+=Power*DAWN*(.436*bump(r-.28-.65*fract((t-7110.)*.113),.079)+.354*bump(r-.669,.057))*(1.-matte);
            }
            if(t>=7130.&&t<7138.){
                vec2 r=(full-vec2(.456,.463))*vec2(1.7647,1.);
                float trail=1.-smoothstep(.062,.157,abs(r.x));
                vec3 streak=mix(vec3(.902,.316,.037),SNOW,smoothstep(-.207,.138,r.y));
                float gx=bump(abs(r.x)-.029,.029);
                glow=mix(glow,streak,matte*.38*(1.-trail));
                glow+=Power*streak*.304*gx*(1.-matte*.804);
            }
            if(t>=7131.&&t<7149.){
                vec2 r=(full-vec2(.456,.713))*vec2(1.7647,1.);
                float elapsed=smoothstep(7134.,7147.,t);
                float light=smoothstep(7131.,7137.,t)*(1.-smoothstep(7140.,7149.,t));
                float edge1=length(r*vec2(.936,2.35))-.91*elapsed;
                float burst=bump(edge1+.059*(noiseA-.5),.076+.139*elapsed);
                float k=atan(r.x,r.y+.0004);
                float rays=smoothstep(.2,1.,sin(56.*k+noiseA*16.));
                vec3 shock=mix(vec3(1.,.061,.498),SNOW,.28+.57*noiseA);
                glow+=Power*shock*(1.-matte*.6)*light*(burst*.823+.657*rays*bump(length(r)-.26,.386));
                glow+=light*bump(r.x,.086)*SNOW*.378;
            }
            float land=smoothstep(7140.,7144.,t);
            glow=mix(glow,fur*vec3(1.116,.926,.727)+.071,matte*(.233+.579*land));
            if(t>=7138.){
                vec2 k=vec2((full.x-.489)*1.7647,full.y-.625);
                float ray=bump(k.x,.129)*bump(k.y+.211,.472);
                float band=bump(k.y+.075*sin(3.4*k.x+t*.39)-.17*k.x,.145);
                glow=mix(glow,mix(vec3(.453,.077,.016),vec3(1.,.461,.142),noiseA),sat(.44-.24*band-.71*ray)*(1.-matte));
                glow+=Power*.141*SNOW*band;
            }
        }
        if(t>=7223.&&t<7242.){
            float ash=fb2(1.429*p+vec2(-.032*t,.014*t));
            vec2 stone=vec2(full.x-1.711+(t-7223.)*.196,full.y-.44-.095*sin(.467*t));
            float shape=length(stone*vec2(1.89,1.))-.619+.245*(ash-.5);
            float fade=1.-smoothstep(-.02,.062,shape);
            glow=mix(glow,vec3(.857,.223,.037)*(.628+.298*ash),fade);
            glow+=vec3(.19,.127,.064)*bump(shape,.029);
        }
        if(t>=7242.){
            vec2 a0=turn(.141)*(full-.5)+.5;
            float night=fb(a0*vec2(.27,1.921)+vec2(.003*f,0.));
            vec3 sky=mix(vec3(.024,.161,.248),vec3(.357,.64,.762),sat(.137+.751*night+.367*a0.y));
            vec4 forest=texture(Sampler3,clamp(vec2(a0.x,(a0.y-.296)*1.944),.002,.998));
            float tree=smoothstep(.339,.719,forest.a)*smoothstep(.35,.611,a0.y);
            float trail=a0.y-.651+.028*noiseA;
            sky=mix(sky,forest.rgb*.413,tree);
            float r=smoothstep(7243.,7251.,t);
            vec2 z=(a0-vec2(.482,.596))*vec2(1.091,1.09);
            float cloud=fb2(z*3.3+vec2(.019*t,0.));
            float w=length(z)+.072*(cloud-.476)-.132*r;
            sky+=Power*step(7243.,t)*((1.-smoothstep(-.009,.023,w))*DAWN+vec3(.491,.113,.009)*bump(w,.049))*r*1.242;
            glow=mix(sky,mix(vec3(.001,.009,.017),vec3(.036,.164,.063),noiseA),smoothstep(-.031,.021,trail));
        }
    }
    // Four monotonically rising exposure stops, shared across a held pose. Preserve the two composited meshes.
    vec3 lin=clamp(glow,0.,1.);
    float y0=dot(lin,vec3(.299,.587,.114));
    vec4 at=clamp(vec4(4.*y0)-vec4(0.,1.,2.,3.),0.,1.);
    float y1=dot(at,Stops-vec4(0.,Stops.xyz));
    vec3 graded=y1+(lin-vec3(y0))*Balance.w+Balance.rgb*sat(.24+3.69*y1*(1.-y1));
    float preserve=.18*max(a.a,b.a);
    glow=mix(graded,lin,preserve);
    if(Gate.z<.999){
        glow=clamp(glow,0.,1.);
        float oldY=dot(glow,vec3(.299,.587,.114));
        vec4 u=clamp(vec4(oldY*4.)-vec4(0.,1.,2.,3.),0.,1.);
        float newY=dot(u,ScrollStops-vec4(0.,ScrollStops.xyz));
        glow=newY+(glow-oldY)*ScrollBalance.w+ScrollBalance.rgb*sat(.24+3.69*newY*(1.-newY));
    }
    glow+=.004*(rnd(gl_FragCoord.xy+f)-.5);
    fragColor=vec4(clamp(glow,0.,1.),1.);
}
