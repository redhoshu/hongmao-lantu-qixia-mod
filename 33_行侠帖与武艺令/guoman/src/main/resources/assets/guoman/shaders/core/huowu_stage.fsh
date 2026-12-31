#version 150
// Both model sets live in the same perspective space. Only the exposure clock
// and the hand-authored set paintings are fixed. All air and light are generated.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;
uniform sampler2D Sampler4;
uniform sampler2D Sampler5;
uniform sampler2D Sampler6;
uniform sampler2D Sampler7;
uniform sampler2D Sampler8;
uniform sampler2D Sampler9;
uniform float Frame;
uniform vec4 Contact;
uniform vec4 Plate;
uniform vec3 Grade;
uniform float Cel;
uniform vec2 Viewport;
in vec2 uv;
out vec4 fragColor;
const float PI=3.14159265;
const float gate=1.24444444;
const vec3 butter=vec3(1.,.91,.48);
const vec3 coal=vec3(.09,.04,.085);
const vec3 hot=vec3(1.,.26,.02);
float f;
vec2 p,px;
float sat(float x){return clamp(x,0.,1.);}
float ss(float a,float b,float x){return smoothstep(a,b,x);}
float rmp(float a,float b){return smoothstep(a,b,f);}
float beat(float a,float b,float c,float d){return rmp(a,b)*(1.-rmp(c,d));}
bool cut(float a,float b){return f>=a&&f<b;}
float hash(float n){return fract(sin(n*37.915)*13729.51);}
vec4 air(vec2 at){return texture(Sampler2,fract(at));}
float fog(vec2 at){return air(at).x;}
mat2 rot(float a){float s=sin(a),c=cos(a);return mat2(c,s,-s,c);}
float bloom(float d,float w){d=d/w;return exp2(-d*d);}
float glow(vec2 d,float w){return exp2(-dot(d,d)/(w*w));}
vec2 loc(vec2 at,vec2 c){return (at-c)*vec2(gate,1.);}
vec2 radial(float x,float y){return loc(p,vec2(x,y));}
vec3 screenLight(vec3 c,vec3 l){return c+l*(1.-clamp(c,0.,1.));}
vec4 painting(sampler2D tex,vec2 at){return texture(tex,vec2(fract(at.x),clamp(at.y,.002,.998)));}

// Film space uses screen height as its length unit. Side extensions are rendered,
// so neither the sprites nor a sword trail get stretched on wide monitors.
vec4 person(sampler2D tex,vec2 st){
    vec4 raw=texture(tex,st);
    return vec4(raw.rgb,ss(.042,.87,raw.a));
}
float around(sampler2D tex,vec2 st,float r){
    float a=0.;
    for(int i=0;i<8;i++){
        float theta=.78539815*(float(i)+.325);
        a+=texture(tex,st+r*vec2(cos(theta),sin(theta))*vec2(Viewport.y/Viewport.x,1.)).a;
    }
    return .125*a;
}
// One narrow rim and one soft reflected light, independent of image resolution.
float halo(sampler2D tex,vec2 st){
    float a=around(tex,st,.0068),b=around(tex,st,.0174),c=around(tex,st,.035);
    return a*1.23+b*.53+c*.258;
}
vec3 over(vec3 dst,vec4 src){return mix(dst,src.rgb,src.a);}
vec3 woods(vec2 at){
    bool tiger=cut(1902.,1962.);
    bool vista=f>=1520.&&!tiger;
    float line=tiger?.776:vista?.713:.737;
    vec2 q=(at-.5)*vec2(.64,.96)+vec2(.5,.534);
    if(tiger)q.x+=.294;
    if(vista)q.x-=.165;
    if(f<668.)q=(at-.5)*vec2(.575,.678)+vec2(.5,.522);
    vec3 sky=painting(Sampler3,q).rgb;
    vec2 v=(at-.5)*vec2(.694,.893)+vec2(.56,tiger?.69:vista?.491:.308);
    vec4 trees=painting(Sampler4,v);
    vec3 back=mix(sky,trees.rgb+.017*sky,trees.a*ss(.21,.74,v.y));
    if(tiger){
        vec2 trunk=vec2(at.x*.44+.064,at.y*.66+.128);
        vec4 a=painting(Sampler5,trunk);
        back=mix(back,a.rgb+.116*back,.88*a.a);
    }else if(!vista){
        vec4 a=painting(Sampler5,(at-.5)*vec2(.566,.861)+vec2(.5,.602));
        back=mix(back,a.rgb,.69*a.a*ss(.124,.341,abs(at.x-.49)));
    }
    float y=max(.04,at.y-line+.19);
    vec2 xy=vec2((at.x-.5)*.193/y+.3,.206/y-.25);
    vec3 floorColor=painting(Sampler6,xy).rgb;
    floorColor*=.72+.48*fog(xy*.33);
    if(tiger)floorColor*=vec3(.85,.84,1.23);
    if(vista)floorColor*=vec3(1.43,1.30,.94);
    return mix(back,floorColor,ss(line-.076,line+.054,at.y));
}
// Near-black troughs alternate with very hot reflections. These wind lines
// travel around the performer, curving toward the vanishing point.
// Approximate exposure of the side bands, outside the animated flame.
const float BAND[35]=float[35](.75,.75,1.14,1.09,1.09,.94,1.03,1.08,.87,.87,.75,.75,1.,1.,
        1.03,.793,.732,1.,1.08,1.08,1.,1.,1.,.57,.61,1.06,.964,.976,1.02,.93,.827,.827,1.055,1.055,.94);
vec3 passing(){
    vec2 h=radial(.588,.47);
    float s=f-950.;
    float flicker=.398+.236*sin(s*.63+.57);
    float axis=p.y+.139*(h.x-.14)*(h.x-.14)+.033*sin(5.*h.x+s*.6);
    vec2 u=vec2(.35*h.x-.084*s,axis*2.3);
    vec4 n=air(u);
    float distant=air(vec2(h.x*.132-.025*s,axis*1.66)).b;
    float haze=glow(h+vec2(.48,.14),.48)*(.351+.71*flicker);
    vec3 bg=vec3(.036,.019,.05)+vec3(.26,.156,.278)*(haze+flicker*.41);
    bg+=vec3(.043,.046,.02)*(distant-.37);
    float run=(.34*n.g+.24*distant+.42*n.b);
    float line=ss(.523,.888,run);
    float fine=ss(.54,.906,air(u*vec2(1.07,1.72)+.017).b);
    float thin=ss(.6,.8,air(u*vec2(.7,3.7)+.33).b);
    float t=.252*line+.051*fine+.015*thin;
    bg+=vec3(.787,.356,.281)*t+vec3(.83,.56,.71)*t*flicker;
    for(int i=0;i<11;i++){
        float k=float(i);
        float center=.008+.096*k+.042*sin(.87*k+s*.49);
        float xx=h.x-.285*sin(4.73*k+s*.22);
        float y=center-(.101+.118*sin(k*13.6))*xx*xx+.026*sin(xx*4.1+k+s*.17);
        float thick=.0049+.018*pow(.5+.5*cos(k*16.3+s*.8),2.);
        float dist=abs(y-p.y);
        float spark=.14+.86*pow(.5+.5*sin(4.85*xx+k*5.17-1.26*s),4.);
        float lobe=.16+.84*ss(.31,.735,air(vec2(xx*.4-s*.06,k*.107)).r);
        float spec=spark*lobe;
        bg+=mix(vec3(.89,.49,.27),vec3(.91,.5,.79),flicker)*bloom(dist,thick*2.3+.009)*(.058+.51*spec);
        bg+=mix(vec3(1.,.72,.452),vec3(1.,.76,.83),flicker)*bloom(dist,thick+.0029)*(.039+spec*1.89);
        bg+=butter*spec*bloom(dist,thick*.44+.0022);
    }
    bg=bg*vec3(.905,.914,.916)*(.127+.916*BAND[clamp(int(s),0,34)]);
    bg+=vec3(.018,.019,.037)*glow(h+vec2(.21,.275),.562);
    // Roll off the brightest streaks without erasing the gold outline.
    return min(bg,vec3(.766))+.274*(1.-exp(-3.6*max(vec3(0.),bg-.766)));
}
vec3 flipSlash(vec4 a){
    vec3 col=passing();
    float rim=halo(Sampler0,uv);
    col+=vec3(1.87,.293,.031)*rim+vec3(1.23,.867,.15)*ss(.234,.741,rim)*1.242;
    vec3 robe=a.rgb*vec3(.97,.99,.942)+vec3(.026,.034,.046);
    robe+=vec3(.234,.155,.023)*(1.-around(Sampler0,uv,.009));
    col=mix(col,robe,a.a);
    // Signed distances along a spline brush. Only the control strokes are fixed,
    // the penumbra, white hot edge, reflected heat and bloom remain procedural.
    vec2 cell=vec2(mod(Cel,4.),floor(Cel/4.));
    vec3 field=texture(Sampler9,(cell+clamp(p,.005,.995))/vec2(4,5)).rgb;
    float d=(.5-field.r)*42.5;
    float w=(.5-field.g)*42.5;
    float smoke=.57+.21*fog(p*2.42+f*.184);
    col+=vec3(1.18,.098,.013)*field.b*smoke;
    col+=vec3(1.,.167,.021)*bloom(max(0.,w),4.6)*.54;
    col=mix(col,vec3(1.,.633,.256),(1.-ss(-.3,2.35,w))*.83);
    col=mix(col,vec3(1.,.086,.017),(1.-ss(2.61,8.31,d))*.783);
    col=mix(col,vec3(1.,.526,.071),(1.-ss(-.14,3.24,d))*.835);
    col=mix(col,vec3(1.,.98,.498),(1.-ss(-1.16,1.55,d))*.996);
    return col;
}


// Exposure integrates a point orbit into a tapering arc. The hot spot, two
// half-speed tails and the much wider scattering in the dust are separate.
vec3 thread(float d,float width,float gain){
    float h=bloom(d,width);
    return vec3(.919,.713,.643)*h*gain+
           vec3(.82,.316,.294)*(.251*bloom(d,width*2.69)+.103*bloom(d,width*6.57))*gain;
}
vec3 wheel(vec2 center,vec2 size,float roll,float phase,float power){
    vec2 v=rot(-roll)*radial(center.x,center.y);
    vec2 t=v/size;
    float r=max(.0001,length(t));
    float d=abs(r-1.)/(.14+length(t/size)/r);
    float a=atan(t.y,t.x)-phase;
    float hotTip=pow(.5+.5*cos(a),9.);
    float gain=.172+.554*pow(.5+.5*sin(a+.27),2.)+.94*hotTip;
    vec2 head=v-size*vec2(cos(phase),sin(phase));
    float gleam=glow(head,.021)+.469*glow(head,.062);
    float doubleArc=abs(d-.012);
    return (thread(d,.0063+.007*hotTip,gain)+thread(doubleArc,.0032,.181*hotTip)+
         vec3(.996,.737,.18)*gleam)*power;
}
vec3 gather(){
    vec3 l=vec3(0.);
    float s=f-578.;
    float x=abs(p.x-.505);
    if(f<583.){
        float u=rmp(578.9,580.1);
        float h=mix(.394,.299,u);
        float t=x/h;
        
        float upper=mix(.179,-.03,u)+mix(.527,.806,u)*ss(.02,.957,t);
        float lower=mix(.723,.443,u)+mix(.254,.357,u)*ss(.02,.84,t);
        float w=mix(.005,.008,u);
        float slope=1.+1.18*pow(sin(sat(t)*PI),2.);
        float m=1.-ss(.85,1.02,t);
        l+=thread((p.y-upper)/slope,w,(.62+.22*cos(19.*x))*m);
        l+=thread((p.y-lower)/slope,.014-.006*u,(.414+.354*cos(x*17.+s))*m);
        float second=mix(.317,.469,u)+mix(.409,.321,u)*ss(.0,.61,t);
        l+=thread((p.y-second)/slope,.006,(.887+.41*cos(t*12.))*(1.-ss(.51,.719,t)));
        l+=thread((t-.988)*h+.246*abs(p.y-.817),.008,bloom(p.y-.824,.106)*.31);
        l+=butter*(glow(vec2(x-.146,p.y-.634),.026)+.75*glow(vec2(x-.074,p.y-.069),.034)*u);
    }else if(f<585.){
        for(int i=0;i<2;i++){
            float signX=i==0?-1.:1.;
            l+=wheel(vec2(.50+.130*signX,.218),vec2(.342,.045),1.57-signX*.20,.635+signX*.72,.893);
            l+=wheel(vec2(.5+.083*signX,-.038),vec2(.214,.043),1.6-signX*.34,3.7,.814);
        }
    }else if(f<592.){
        float u=rmp(585.,591.);
        for(int i=0;i<2;i++){
            float j=i==0?-1.:1.;
            l+=wheel(vec2(.503+j*(.206+.393*u),.021+.054*u),vec2(.173,.071),-.30*j,2.64+j*s*.62,1.);
        }
    }else if(f<658.){
        float u=rmp(592.,606.),ang=(f-592.)*.476;
        
        float spread=mix(.65,.19,u)+.115*sin(ang);
        if(f<603.)spread=.611-.417*rmp(594.,603.);
        else if(f<609.)spread=.045+.475*rmp(605.,609.);
        else if(f<622.)spread=.488-.467*rmp(610.,619.);
        else spread=.148+.428*rmp(621.,632.);
        float low=.773+.071*rmp(617.,622.);
        if(f<642.){
            for(int i=0;i<2;i++){
                float j=i==0?-1.:1.;
                float cx=f<603.?.48:f<609.?.611:f<622.?.506:.436;
                float y=low+j*.047*sin(ang)+.14*rmp(626.,635.);
                vec2 h=vec2(.229+.058*rmp(622.,629.),.059+.041*rmp(626.,638.));
                l+=wheel(vec2(cx+j*spread,y),h,j*(-.034-.371*rmp(624.,639.)),.21+j*ang,1.17);
                if(f>=603.){
                    l+=wheel(vec2(.47+.344*cos(ang*.75+.81*j),.005+.071*sin(ang*.337)),
                        vec2(.221,.057),j*.078,ang*j,.758);
                }
            }
            l+=wheel(vec2(.536+.47*cos(ang*.29),.723+.037*sin(ang)),
                      vec2(.188,.043),-.034,ang*1.69,.824*beat(602.,605.,622.,625.));
            l+=thread(p.y-.994+.36*(p.x-.545)*(p.x-.545),.008,.87*beat(629.,633.,635.,639.));
        }
        if(f>=637.){
            float a=f-641.;
            float u2=rmp(636.,643.);
            l+=wheel(vec2(.034+.104*sin(.33*a),.90-.04*cos(.72*a)),vec2(.312,.14),.61-.041*a,a*.57,1.25*u2);
            l+=wheel(vec2(-.091,.506+.121*sin(.28*a)),vec2(.218,.073),.19,a*.513+.521,u2*rmp(649.,656.));
            l+=wheel(vec2(1.031-.048*sin(a*.2),.071-.042*cos(a*.47)),vec2(.244,.077),.761-.016*a,-a*.33,u2);
            l+=wheel(vec2(1.065,.909),vec2(.299,.11),-1.04,a*.82,1.-rmp(643.,650.));
        }
    }else if(f<664.){
        float k=rmp(657.,662.);
        vec2 v=rot(.32)*radial(.529,.61);
        float d=v.y+.021*sin(v.x*4.+s*.59);
        for(int i=0;i<4;i++){
            float h=float(i),w=.245-.088*k+.071*h;
            float run=d-w*cos(h*3.44)-.346*(1.-k)*sin(3.*v.x+h+s*.32);
            float tip=pow(.5+.5*cos(6.1*v.x+s*2.+h*3.14),5.);
            l+=thread(run,.006+.004*tip,(.16+.482*tip)*(i<2?1.:.52));
            l+=thread(run+.056,.013,.18*ss(.27,.72,fog(vec2(.831*s,v.x*2.23+.812*h))));
        }
    }else if(f<666.){
        for(int i=0;i<4;i++){
            float j=float(i);
            l+=wheel(vec2(.45+j*.026,.412),vec2(.78,.303+.063*j),1.64-.04*j,1.45+j*3.,.812);
        }
    }else{
        l+=wheel(vec2(.508,.592),vec2(.622,.626),.26,5.32,.916);
        l+=wheel(vec2(.574,.546),vec2(.684,.456),-.877,3.14,.99);
        l+=wheel(vec2(.474,.535),vec2(.641,.49),1.141,5.,.623);
        l+=thread(p.y-.655-.927*pow(abs(p.x-.439),2.),.009,.887);
        l+=thread(p.y-.742-.731*pow(abs(p.x-.464),2.),.006,.582);
    }
    return l;
}
vec3 palms(vec4 a, vec4 b){
    vec3 col=woods(p);
    float r=length(radial(.48,.51));
    col=mix(col*.873+vec3(.022,.003,.055),vec3(.252,.195,.252),.23);
    col=mix(col,b.rgb*vec3(.776,.766,.854)+vec3(.045,.047,.073),b.a);
    float dust=ss(.61,.989,p.y)*(.4+.71*fog(p*vec2(1.74,3.35)-vec2(.011*f,.019*f)));
    col=mix(col,vec3(.471,.382,.326),.936*dust);
    vec3 light=gather();
    vec3 face=a.rgb*vec3(.709,.713,.768)+vec3(.073,.049,.077);
    col=mix(col,face,a.a);
    col+=light*(1.-a.a*.232*ss(.49,.77,p.y))*.753;
    col=mix(col,vec3(.426,.253,.301),.087);
    col+=vec3(.38,.187,.063)*dust*rmp(655.,667.)*.69;
    col+=vec3(.029,.042,.061)*halo(Sampler0,uv);
    return col*(1.-.136*ss(.431,.927,r));
}


// Vortex of four doubles. Radial hairlines and diffuse ribbons have independent
// angular speeds, so the eye can still follow the four body silhouettes.
vec3 whirl(vec4 a,vec4 b){
    vec2 x=radial(.503,.518);
    float r=length(x),theta=atan(x.y,x.x),s=f-1053.;
    float turn=theta+.74*r-.104*s;
    vec2 u=rot(-.119*s+3.65*r)*x;
    vec4 n=air(u*vec2(1.42,1.4)+.616);
    float w=r+.016*sin(theta*3.+.35*s)+.022*cos(theta-4.*r+.31*s)+.012*(n.r-.5);
    vec3 c=mix(vec3(.081,.104,.169),vec3(.26,.211,.288),n.r);
    c+=vec3(.249,.161,.236)*(.34+.61*n.g)*(bloom(w-.276,.084)+.49*bloom(w-.483,.096));
    float vapor=air(vec2(w*4.55,.956+.045*sin(turn*3.)+.031*s)).r;
    c+=vec3(.401,.233,.275)*(.19+.6*vapor)*vapor;
    for(int j=0;j<13;j++){
        float i=float(j);
        float phase=turn+i*1.964+.5*sin(s*.34+i);
        float arc=.5+.5*cos(phase);
        float e=.045+.0388*i+.013*sin(phase*2.+i)+.026*cos(phase+.11*s);
        float d=w-e;
        float thickness=.0019+.0039*arc*arc+.0071*ss(.28,.59,r);
        vec3 hue=mix(vec3(1.,.87,.709),vec3(.82,.654,1.),.5+.5*sin(i*2.68));
        c+=hue*(.59*bloom(d,thickness)+.318*bloom(d,thickness*2.48))*(.097+.682*arc*arc*arc);
        c+=hue*bloom(d,thickness*.296)*pow(arc,5.)*.281;
    }
    float glint=pow(.5+.5*sin(4.*theta-.718*s-4.*w),3.);
    float sweep=bloom(w-.265,.042)*(.441+.892*glint);
    float burst=beat(1054.,1057.,1058.,1061.);
    c+=vec3(.514,.176,.555)*(sweep+.326*bloom(w-.336,.036));
    c+=vec3(.448,.361,.577)*bloom(w-.269,.008)*glint;
    c+=vec3(.91,.666,.311)*glow(x-vec2(-.358+.661*rmp(1053.,1066.),-.347+.391*rmp(1053.,1068.)),.07);
    c+=vec3(1.38,.147,.233)*halo(Sampler1,uv);
    c+=vec3(.391,.235,.412)*bloom(w-.223,.087)*glint;
    b.rgb=b.rgb*vec3(.66,.739,.548)+vec3(.351,.377,.269);
    // Secondary reflections trail outward along the orbit instead of
    // applying a second solid model through the central figure.
    vec2 p1=rot(.231)*x;
    vec2 p2=rot(.397)*x;
    vec2 off=vec2(Viewport.y/Viewport.x,-1.);
    float echo=texture(Sampler1,uv+(p1-x)*off).a*.263+texture(Sampler1,uv+(p2-x)*off).a*.146;
    c+=vec3(.691,.501,.719)*echo;
    c=mix(c,b.rgb,b.a*.964);
    c+=vec3(.646,.332,.632)*burst*bloom(r-.241,.082)*(1.-b.a*.53);
    c+=vec3(1.43,.44,.34)*halo(Sampler0,uv);
    c=mix(c,a.rgb*vec3(.767,.762,.888)+vec3(.105,.074,.106),a.a);
    float ring=.029+.298*rmp(1054.,1058.);
    c+=vec3(.928,.547,.898)*(1.-rmp(1055.,1058.))*(.796*glow(x,.11)*(1.-rmp(1054.,1056.))+.61*bloom(r-ring,.037));
    c+=vec3(.242,.224,.207)*ss(.42,.95,n.b)*ss(.295,.571,r);
    c+=vec3(.98,.68,1.)*glow(x,.10)*(1.-rmp(1054.,1056.));
    c=clamp(c,0.,.59)+.448*(1.-exp(-2.41*max(c-.59,vec3(0.))));
    return c*(1.-.523*ss(.454,.826,r));
}
// Crags at dusk turn to a rotating sky. Spiral arms tighten towards the
// luminous nucleus before the short descending column strikes the valley.
vec3 fireEye(){
    float t=f-1442.;
    vec2 v=radial(.501,.503);
    vec2 sky=vec2(p.x*.64-.00041*t,p.y*1.061-.28*p.x);
    float band=fog(sky*.61)+.32*fog(sky*1.51+.803);
    float high=ss(.198,1.0,.31+.528*band+.211*p.y);
    vec3 cold=mix(vec3(.286,.123,.29),vec3(.348,.339,.706),high);
    cold+=vec3(.088,.095,.294)*(band-.673);
    float bank=p.y-.401-.365*p.x+.183*(fog(sky*.87)-.5);
    cold*=1.-.313*bloom(bank,.108);
    cold+=vec3(.09,.115,.314)*ss(.31,.72,band)*ss(.539,1.02,p.y);
    cold+=vec3(.06,.079,.222)*(fog(sky*vec2(.89,2.35)+.273)-.5)*ss(.562,.899,p.y);
    float r=length(v),grow=rmp(1442.,1503.);
    float warm=rmp(1442.,1499.);
    float drift=.052*t+.59*grow;
    vec2 q=rot(-drift+4.81*r)*v;
    vec4 n=air(q*1.61+.58);
    float shaping=.055*(n.r-.5);
    float heat=r+shaping;
    float sun=bloom(heat,.179+.132*grow)*pow(grow,.407);
    float nair=air(rot(-drift+3.4*r)*v*2.12-.47).r;
    vec3 c=mix(cold,cold*vec3(.91,.48,.34)+vec3(.049,.012,0.),ss(.11,.73,warm)*bloom(r,.517));
    c+=vec3(.091,.098,.166)*ss(.28,.87,p.y);
    c=mix(c,vec3(.979,.501,.23)+.143*nair,sat(sun*1.25)*(.84+.174*n.g));
    float spin=atan(v.y,v.x)+9.62*r-drift*1.369;
    float wind=.5+.5*sin(spin*4.+1.46*n.g);
    float thick=.051+.264*grow;
    float spiral=pow(wind,3.)*bloom(heat,thick);
    c+=vec3(1.,.51,.215)*spiral*grow*.143;
    float sparks=ss(.493,.957,n.b+.141*wind)*ss(.47,.79,n.g+.151*nair);
    vec2 streak=rot(-drift+9.5*r)*v;
    vec4 dust=air(streak*2.18+.37);
    sparks+=ss(.573,.91,dust.g)*pow(dust.r,1.57);
    float active=rmp(1482.,1508.);
    float fire=bloom(r,.274)*sparks*(.112+wind*1.139)*active;
    float point=air(rot(-drift*.66+.72*r)*v*2.364+.273).b;
    fire*=.37+.69*ss(.382,.762,point);
    float clusters=air(rot(-drift*.84+.91*r)*v*2.913+.338).g;
    fire+=ss(.695,.951,clusters)*(.37+wind)*active*bloom(r,.224);
    c+=vec3(1.151,.749,.394)*fire;
    c+=vec3(.608,.449,.17)*glow(v,.060)*active;
    c+=vec3(1.,.827,.328)*(glow(v,.021)+.47*glow(v,.054))*rmp(1501.,1510.);
    // A weak, distant glint disappears into the sky in the first two exposures.
    c+=vec3(.296,.14,.02)*bloom(v.x,.004)*bloom(v.y-.025,.049)*(1.-rmp(1442.,1446.));
    float extent=.085*max(0.,f-1509.)+.023;
    float by=v.y;
    float bx=v.x+.235*by;
    float shaft=ss(-.005,.019,by)*(1.-ss(extent-.044,extent+.064,by))*rmp(1508.,1511.);
    float width=.009+.071*max(by,0.)+.012*rmp(1514.,1520.);
    float lens=bloom(bx,width);
    c+=shaft*(vec3(.993,.46,.05)*.887*bloom(bx,1.71*width)+vec3(1.,.837,.28)*lens);
    c=mix(c,vec3(1.,1.,.58+.24*by),shaft*ss(.12,.956,lens));
    return c;
}
vec3 blastCap(vec2 center,float radius,float t);
vec3 fall(vec4 a,vec4 b){
    vec2 v=radial(.519,.218);
    float t=f-1520.;
    vec2 oval=vec2(v.x-.39*v.y,v.y*2.18);
    float r=length(oval),th=atan(oval.y,oval.x);
    float wr=th-8.13*r+t*.174;
    vec4 n=air(rot(.087*t-4.11*r)*oval*.77+.346);
    float whorl=.5+.5*cos(wr*3.+1.16*(n.r-.5));
    float tube=pow(whorl,1.54);
    vec3 cloud=mix(vec3(.72,.324,.137),vec3(.985,.703,.321),.626*tube+.456*n.r);
    cloud+=vec3(.12,.067,.049)*bloom(r-.42,.072);
    cloud+=vec3(.204,.106,.032)*glow(v,.33);
    float slope=ss(.23,.544,p.y+.139*(n.r-.48));
    vec3 grove=woods(p)*vec3(1.27,.912,.652);
    grove+=vec3(.41,.179,.051)*(1.-ss(.22,.837,p.y));
    vec3 c=mix(cloud,grove,slope);
    vec2 ground=radial(.515,.807);
    float y=ground.y;
    float x=v.x-.008*sin(5.*v.y+t*.27);
    float shaft=ss(-.052,.02,v.y)*(1.-ss(.574,.606,v.y));
    float width=.032-.021*sat(v.y*1.6)+.003*n.g;
    float pulse=beat(1522.,1527.,1531.,1538.);
    c+=vec3(.718,.162,.008)*glow(v-vec2(0,.454),.23)*(.45+.55*pulse);
    c+=vec3(1.,.284,.021)*shaft*bloom(x,width*2.28);
    c+=vec3(1.,.653,.015)*shaft*bloom(x,width);
    c=mix(c,vec3(1.,.982,.073),shaft*bloom(x,width*.681));
    c+=vec3(.92,.62,.04)*glow(v,.06);
    // An annular shock front expands over the ground, never over the whole sky.
    float rr=length(ground*vec2(1.,3.511));
    float radius=.04+.0387*max(t-6.,0.);
    float ring=bloom(rr-radius,.048+.026*pulse)*beat(1525.,1527.,1533.,1541.);
    c+=vec3(1.,.39,.014)*ring;
    c+=vec3(.392,.297,.008)*pulse*bloom(rr,.21);
    c+=vec3(.758,.103,.012)*glow(ground+vec2(0,.097),.14)*pulse*ss(.397,.78,n.r);
    float tongue=.5+.5*sin(atan(ground.y,ground.x)*6.+t*.58+n.r*2.);
    c+=vec3(.612,.256,.018)*tongue*glow(ground+vec2(0,.089),.158)*pulse;
    // The pressure wave lifts grit, then silhouettes pass between lens and shaft.
    float dust=air(vec2(ground.x*.58-.089*t,ground.y*2.78)).b;
    float funnel=abs(ground.x)-.082+.35*ground.y;
    c+=vec3(.325,.209,.125)*bloom(funnel,.087)*ss(.42,.891,dust)*ss(-.07,.03,-ground.y)*beat(1520.,1524.,1529.,1537.);
    if(f>=1962.){
        // On the return cuts the trunk of light stays planted inside the flame
        // mound. Keep both behind the bodies which cross the lens.
        float u=f-1962.;
        vec2 root=vec2(.502+.005*sin(t*.63),.833);
        float height=.119+.014*sin(u*.68)+.012*n.g;
        c+=blastCap(root,height,u)*.812;
        c+=vec3(.91,.219,.01)*glow(ground,.221)*(.38+n.r*.47);
        float dustline=.853+.16*abs(ground.x)+.064*(dust-.56);
        c=mix(c,vec3(.607,.276,.152)*(.88+.31*n.b),.663*ss(dustline-.139,dustline+.036,p.y));
    }
    c*=vec3(.891,.951,1.043);
    c=mix(c,a.rgb*vec3(.82,.716,.638)+vec3(.452,.251,.022),a.a);
    b.rgb=b.rgb*vec3(.659,.522,.681)+vec3(.048,.032,.058);
    float lid=texture(Sampler8,uv).r<texture(Sampler7,uv).r?1.:1.-a.a;
    c=mix(c,b.rgb,b.a*lid);
    c+=vec3(.158,.067,.006)*bloom(x,.093)*shaft;
    return c*(1.-.32*ss(.293,.86,length(radial(.5,.42))));
}


// Violet palm fire and a second, descending layer of cold light. The cap
// closes from the top. Distortion only samples the local model target.
vec3 ward(){
    float t=f-1902.;
    vec2 v=(p-vec2(.501,.501))/vec2(.344,.474);
    float radius=length(v),z=sqrt(max(0.,1.-radius*radius));
    float full=rmp(1915.,1929.);
    float lid=-.911+2.166*rmp(1902.,1926.);
    vec2 n=vec2(v.x/(1.+z),v.y/(1.+z));
    float spin=t*.092;
    vec2 m=rot(.341*sin(.078*t))*n;
    vec2 u=m*vec2(.781,.721)+vec2(spin*.294,-.033*t);
    vec4 w=air(u);
    vec4 w2=air(u*1.29+vec2(-.041*t,.018*t)+.113*w.r);
    float smoke=.72*w.r+.28*w2.g;
    float edge=1.-ss(.988,1.022,radius);
    float shape=(1.-ss(lid-.251,lid+.171,v.y+.353*(w.r-.5)))*edge;
    float pulse=.89+.11*cos(1.04*t);
    vec2 st=uv+shape*(.0031*(w.rg-.5)+.0071*n*vec2(-1,1));
    vec4 a=person(Sampler0,st);
    vec3 c=woods(p)*vec3(.976,.799,.971);
    c+=vec3(.216,.057,.067)*ss(.16,.941,p.x)+vec3(.087,.017,.072)*ss(.348,.777,p.y);
    vec2 heel=radial(.507,.886);
    float rr=length(heel*vec2(1.,4.62));
    float ring=fract(t*.091+.38)*.57;
    c+=vec3(.492,.376,.404)*bloom(rr-ring,.061)*(1.-ss(.205,.588,ring))*(.993-.61*full);
    c+=vec3(.249,.19,.248)*bloom(rr-.343,.068)*pulse;
    c*=1.-.62*glow(heel*vec2(.87,6.),.19);
    c+=vec3(.173,.064,.341)*bloom(radius-.797,.198)*(.4+.49*w.g);
    c=mix(c,a.rgb*vec3(.825,.718,.828)+vec3(.035,.018,.047),a.a);
    float rise=1.-rmp(1915.,1929.)+.517*rmp(1954.,1961.);
    for(int i=0;i<2;i++){
        float j=i==0?-1.:1.;
        float h=.417+.244*rmp(1902.,1909.)+.034*sin(.514*t+j);
        vec2 palm=radial(.49+j*(.218+.017*sin(.461*t)),h);
        float flow=fog(palm*vec2(4.,2.37)+vec2(j*.017*t,.081*t));
        float flame=glow(palm*vec2(1.,.55),.092)*(.53+.98*flow);
        float flameTip=glow((palm+vec2(.034*(flow-.5),.14))*vec2(1.,.36),.041);
        c+=vec3(.21,.112,.527)*(flame+.731*flameTip)*rise;
        c+=vec3(.273,.14,.412)*glow(palm,.038)*rise;
    }
    float fac=ss(.308,.77,smoke);
    vec3 cloud=mix(vec3(.224,.087,.393),vec3(.212,.785,.821),fac);
    cloud+=vec3(.197,.249,.203)*ss(.654,.866,smoke);
    float face=glow(v-vec2(.0,-.094),.315);
    float spread=( .228+.503*ss(.289,.79,w.g*.63+smoke*.37))*(1.-.67*face);
    float rim=pow(sat(radius),4.);
    c=mix(c,cloud,shape*(spread+.054*rim)*pulse);
    c+=vec3(.121,.307,.332)*shape*bloom(radius-.898,.127)*(.17+.729*w.r);
    c+=vec3(.228,.387,.426)*shape*glow(v-vec2(.104,-.649),.503);
    c+=vec3(.251,.109,.256)*shape*(.1+.62*w2.b);
    c+=vec3(.101,.231,.247)*shape*bloom(radius-.992,.016)*(.28+.573*w.g);
    c+=vec3(.117,.41,.419)*bloom(radius-1.,.13)*shape*.29;
    c+=vec3(.143,.133,.354)*shape*glow(v-vec2(-.13,.498),.45);
    // Brief contrails on the lifting violet sleeves and a white reflection
    // travelling down the centre of the cap.
    float orbit=beat(1918.,1921.,1929.,1934.)+beat(1942.,1945.,1952.,1956.);
    vec2 sweep=rot(-.394*t)*((p-vec2(.496,.563))*vec2(1.24,.998));
    float arc=bloom(length(sweep)-.163,.031)*ss(-.074,.168,sweep.x);
    c+=vec3(.283,.174,.321)*arc*orbit;
    c+=vec3(.133,.201,.14)*glow(v-vec2(.026+.19*cos(t*.121),-.335),.432)*shape;
    c+=vec3(.048,.136,.075)*a.a*shape;
    c*=vec3(.985,1.01,.935);
    c=mix(c,vec3(.277,.288,.303),.075);
    return c;
}
// Night set for the original charge. The two stands of pines pass the camera
// at different rates. Contact rings are short, keyed to the projected strike.
vec3 night(vec2 q,float pan,float horizon){
    vec2 a=vec2(q.x*.55+pan*.13,.18+q.y*.678);
    vec3 sky=painting(Sampler3,a).rgb*vec3(.78,.69,.91);
    vec2 moon=loc(q,vec2(.75,.30));
    sky+=vec3(.53,.44,.37)*(1.-ss(.036,.042,length(moon)))*ss(.037,.041,length(moon+vec2(.017,-.008)));
    sky+=vec3(.12,.089,.05)*glow(moon,.144);
    vec4 copse=painting(Sampler4,vec2(.195+q.x*.693+pan*.36,.282+q.y*.735));
    sky=mix(sky,copse.rgb*vec3(.83,.72,.74),.83*copse.a);
    vec4 grove=painting(Sampler5,vec2(q.x*.52+.29+pan*.72,q.y*.78+.162));
    sky=mix(sky,grove.rgb*vec3(.664,.542,.525),.91*grove.a);
    float n=max(.056,.191+q.y-horizon);
    vec3 floorCol=painting(Sampler6,vec2((q.x-.5)*.253/n+.501+pan,.21/n-.15)).rgb;
    vec3 c=mix(sky,floorCol*vec3(.63,.57,.56),ss(horizon-.077,horizon+.078,q.y));
    c+=vec3(.087,.071,.085)*fog(q*.51+pan*.28)*(.91-bloom(q.x-.63,.7)*.43);
    return c;
}
vec3 inked(vec3 back,vec4 actor,float strength){
    vec3 color=actor.rgb*vec3(.738,.768,.969)+vec3(.058,.042,.102);
    color=mix(color,actor.rgb,strength);
    return mix(back,color,actor.a);
}
vec3 hitInk(vec2 origin,float radius,float t,vec3 ink){
    vec2 v=loc(p,origin); float r=length(v);
    float a=atan(v.y,v.x);
    float tear=.8+.2*sin(17.*a+.11*f);
    return ink*(1.-ss(.05,1.,t))*(glow(v,radius*.408)*.65+
         bloom(r-radius*(.42+.91*t),radius*.104)*(.68+.26*tear)+
         .35*bloom(r-radius*(.54+1.1*t),radius*.32));
}
vec3 speedWood(vec3 c,float x,float w,float bank){
    float r=(p.x-x-bank*(p.y-.5))/w;
    if(abs(r)>1.3)return c;
    vec3 bark=mix(vec3(.046,.026,.039),vec3(.191,.155,.105),.19+.65*air(vec2(r*.17,.174*p.y)).r);
    return mix(c,bark*(.664+.49*r*r),1.-ss(.83,1.125,abs(r)));
}
vec3 woodFight(vec4 a,vec4 b){
    float rush=f<58.?f*.052:f<75.?0.:f<110.?.009*(f-75.):f<132.?0.:
        f<155.?.21:f<184.?.038*(f-155.):f<266.?.009*(f-184.):.903-.048*(f-266.);
    float h=f<58.?.864:f<110.?.751:f<132.?.59:f<155.?.642:f<266.?.693:.749;
    float blur=cut(0.,58.)||cut(155.,169.)||cut(266.,278.)?.043:0.;
    vec3 c=night(p,rush,h);
    if(blur>0.)c=.44*c+.28*(night(p+vec2(blur,0),rush,h)+night(p-vec2(blur,0),rush,h));
    if(f<58.)c=c*.89+vec3(.034,.016,.017);
    if(cut(58.,132.)||cut(155.,293.)){
        float backHaze=f<110.?.14:f<132.?.09:.069;
        c+=vec3(.88,.76,.81)*backHaze*(1.-.58*ss(.54,1.,p.y));
    }
    if(cut(132.,155.))c*=.618;
    if(cut(310.,325.))c=vec3(.099,.028,.193);
    if(cut(110.,132.)){
        vec2 d=radial(.735,.186);
        c=mix(c,vec3(.32,.30,.354),.62*glow(d,.214));
        c+=vec3(.89,.78,.58)*(1.-ss(.047,.051,length(d)))*ss(.043,.047,length(d+vec2(.014,-.012)));
    }
    vec3 back=c;
    if(f<75.){
        vec3 wood=b.rgb*vec3(1.26,.87,.342)+vec3(.052,.031,.004);
        c=mix(c,wood,b.a);
    }else c=inked(c,b,.07);
    c=inked(c,a,.098);
    if(f<58.){
        float d=abs(p.y-.531);
        c+=vec3(.175,.202,.307)*beat(36.,42.,55.,58.)*bloom(d,.041)*(1.-ss(.25,.53,p.x));
        if(f>=26.)c=speedWood(c,fract((f-26.)*.098)*1.9-.38,.071,-.04);
    }
    if(cut(62.,71.)){
        float t=(f-62.)/9.;
        c+=hitInk(vec2(.5,.536),.105,t,vec3(.661,.692,.83));
        c+=vec3(.735,.871,1.)*bloom(p.x-.502,.008)*(1.-ss(.416,.668,p.y))*(1.-t);
        c+=vec3(.214,.119,.054)*glow(radial(.491,.58),.329)*fog(p*.9+t*.278);
    }
    if(cut(75.,95.)){
        // Warm reflected bounce from the opposing blade, strongest along the guard.
        c+=vec3(.078,.067,.044)*a.a+.074*b.a*vec3(.75,.86,1.);
    }
    if(cut(78.,95.)){
        if(Contact.z>=0.){
            float parry=beat(78.,81.,82.,86.)+.72*beat(85.,87.,88.,91.)+.29*beat(91.,92.,93.,95.);
            vec2 v=loc(p,Contact.zw);
            float spokes=pow(abs(cos(5.*atan(v.y,v.x)+f*.28)),17.);
            c+=vec3(1.,.893,.56)*parry*(1.02*glow(v,.041)+spokes*bloom(length(v),.109));
            c+=.43*parry*vec3(1.,.882,.72)*glow(v*vec2(.65,7.),.103);
        }
    }
    if(cut(98.,110.)){
        vec2 v=radial(.553,.558);
        float angle=atan(v.y,v.x),phase=1.14+.52*(f-98.);
        float arc=pow(.5+.5*cos(angle-phase),3.);
        float edge=bloom(length(v)-.594,.084);
        c+=vec3(.975,.893,.83)*edge*(.063+arc)*beat(98.,101.,108.,110.);
    }
    if(cut(110.,132.)){
        float u=beat(115.,121.,128.,132.);
        // The torn wake follows the retreating wrist, not the wind in the distant trees.
        vec2 v=radial(.305+.024*max(f-116.,0.),.523+.011*cos(f*.63));
        float hs=length(v*vec2(.63,1.53)),swirl=atan(v.y,v.x);
        c+=vec3(.433,.511,.641)*u*(.14+.86*pow(.5+.5*cos(3.*swirl+hs*31.+f*.91),3.))*bloom(hs-.141,.026);
        c+=vec3(.275,.238,.217)*u*glow(v*vec2(.5,3.2),.19)*ss(.2,.92,air(vec2(p.x-.06*f,p.y*6.)).b);
    }
    if(cut(120.,126.)){
        vec2 r=radial(.975,.573);
        float a0=atan(r.y,r.x);
        c+=vec3(.862,.857,.865)*bloom(length(r),.307)*beat(120.,122.,123.,126.)*(.66+pow(abs(sin(7.*a0)),10.)*.6);
    }
    if(cut(132.,155.)){
        vec2 d=radial(.671,.82);
        float g=beat(134.,138.,149.,155.);
        c+=vec3(.375,.322,.228)*glow(d*vec2(.7,1.7),.18)*fog(p+f*.009)*g;
        c+=vec3(.87,.87,.774)*glow(d,.029)*g;
        for(int i=0;i<7;i++){
            float u=fract(f*.047+float(i)*.26);
            vec2 d=radial(.68+u*.45*sin(float(i)*3.66),.83-.52*u+.12*u*u);
            c=mix(c,vec3(.132,.219,.084)*(1.+.12*float(i)),g*glow(rot(15.*u)*d*vec2(1.,2.85),.025));
        }
    }
    if(cut(155.,161.))c=speedWood(c,1.44-.306*(f-155.),.18,.226);
    if(cut(170.,266.)){
        bool closeUp=cut(184.,200.)||cut(220.,266.);
        float kick=0.;
        const float contacts[18]=float[18](174.,180.,184.,190.,193.,196.,199.,201.,207.,211.,215.,218.,220.,224.,227.,230.,233.,255.);
        for(int j=0;j<18;j++)kick=max(kick,bloom(f-contacts[j]-.25,1.23));
        vec2 point=Contact.x>=0. ? Contact.xy : vec2(.54,.55);
        float r=f>=255.?.236:closeUp?.105:.055;
        if(Contact.x>0.)c+=hitInk(point,r,.92-.82*kick,vec3(.63,.625,.61)*kick*(closeUp?.49:.83));
        if(f>=255.&&Contact.x>0.)c+=vec3(.356,.339,.312)*bloom(length(loc(p,point))-(.23+.042*(f-255.)),.03)*(1.-rmp(255.,261.));
    }
    if(cut(266.,293.)){
        c=mix(c,vec3(.366,.291,.225),.6*ss(.513,.824,p.y)*fog(vec2(.469*p.x-.009*f,p.y*.84)));
        if(f<276.)c=speedWood(c,1.06-.13*(f-266.),.103,.44);
        float front=.82-.707*bloom(p.x+.024*(f-276.)-.15,.29)*(1.-rmp(268.,274.));
        float outside=ss(.05,.128,abs(p.y-front)+.091*air(p*vec2(2.3,.613)).b);
        c=mix(c,night(p*.78,-.16-h,.637)*vec3(.718,.616,.513),.696*outside*ss(front-.097,front+.13,p.y));
    }
    return c*(.901+Plate.g*.43)*(1.-.36*ss(.32,1.19,length(radial(.5,.5))));
}

float puff(vec2 uv,float pan){
    return .32+.61*air(uv*vec2(.63,.87)+vec2(pan,.014*f)).x+.21*air(uv*1.69-pan*.4).g;
}
vec3 openGround(vec2 v){
    vec2 st=vec2(.5)+v*.654;
    vec2 noise=air(st*.87).rg;
    float r=length(v)+.27*(noise.x-.45);
    vec3 soil=painting(Sampler6,st).rgb;
    vec3 glade=soil*vec3(1.78,1.51,1.26)+vec3(.114,.087,.051);
    glade+=glow(v,.207)*vec3(.193,.17,.116);
    vec3 woods=vec3(.037,.063,.041)*(.65+.49*noise.g);
    for(int i=0;i<3;i++){
        float k=float(i);
        vec2 w=rot(k*2.094)*v;
        vec4 a=painting(Sampler5,w*vec2(.8,.7)+vec2(.43,.034));
        woods=mix(woods,a.rgb*vec3(.684,.72,.67),a.a*ss(.28,.553,w.y));
    }
    return mix(glade,woods,ss(.214,.495,r));
}
vec3 throughLines(vec4 a,vec4 b){
    if(cut(495.,548.)){
        vec2 q=radial(.5,.5);
        vec3 back=openGround(q*.892)*vec3(.58,.56,.59);
        vec3 c=inked(inked(back,b,.334),a,.283);
        c+=.044*glow(q,.233)*vec3(1.,.83,.635);
        return c;
    }
    float t=f<325.?f-293.:f<354.?f-325.:f<372.?f-354.:f<392.?f-372.:f<408.?f-392.:f<430.?f-408.:f<458.?f-430.:f-458.;
    bool race=cut(325.,354.)||cut(372.,392.)||cut(408.,430.)||cut(458.,495.);
    vec3 c=f>=548.?woods(p)*.881:night(p,race?t*.042:.192+.003*t,.69);
    if(cut(310.,325.)){
        c=night(p,.285,.91)*vec3(.54,.67,1.13)+vec3(.079,.072,.15);
        c=inked(c,a,.63);
        c+=a.a*vec3(.14,.163,.205)*(1.-ss(.25,.51,abs(p.y-.49)));
        c+=vec3(.157,.131,.247)*bloom(abs(p.y-.482)-.21,.067)*beat(310.,312.,315.,319.);
        float edge=.46-.287*rmp(311.,317.);
        c=mix(c,vec3(.051,.037,.138),ss(edge,edge+.062,abs(p.y-.48)));
        return c;
    }
    c=inked(c,b,.176);
    c=inked(c,a,.135);
    c+=f>=548.?vec3(.037,.026,.013):vec3(.045,.041,.048);
    if(f<310.||race){
        float cloud=ss(.412,.955,p.y)*puff(p,t*.054);
        c=mix(c,vec3(.621,.531,.454),cloud*(race?.875:1.14));
    }
    if(race){
        vec2 d=radial(.52,.49);
        float arc=pow(.5+.5*sin(atan(d.y,d.x)+t*.35),8.);
        c+=bloom(length(d*vec2(1.,1.67))-.246,.015)*vec3(.818,.838,.921)*(.7*arc);
        for(int j=0;j<3;j++){
            float x=fract(.3+.042*t+float(j)/3.)*2.45-.821;
            c=speedWood(c,x,.043+.014*float(j),.099*sin(f*.037+float(j)));
        }
    }
    if(cut(358.,362.))c+=hitInk(vec2(.608,.672),.068,(f-358.)*.254,vec3(.756,.744,.849));
    if(cut(396.,402.))c+=hitInk(vec2(.523,.436),.162,(f-396.)*.17,vec3(.713,.715,.777));
    if(cut(432.,442.)){
        vec2 d=radial(.613-.021*(f-432.),.47);
        c+=vec3(.405,.386,.329)*glow(d,.244)*beat(431.,432.,438.,442.);
        c+=vec3(.213,.203,.227)*bloom(length(d*vec2(.86,.65))-.187,.052);
    }
    if(cut(442.,447.))c+=hitInk(vec2(.531,.548),.167,(f-442.)*.234,vec3(.958,.893,.869));
    if(f>=548.){
        vec2 d=radial(.5,.678);
        for(int i=0;i<3;i++){
            float s=float(i),t0=clamp((f-549.-6.*s)/13.,0.,1.);
            float light=bloom(length(rot(.64*sin(s*2.1))*d*vec2(.67,1.06))-.081-.121*t0,.008);
            c+=vec3(1.,.718,.566)*light*sin(3.1415*t0)*pow(.5+.5*cos(atan(d.y,d.x)+t0*6.),2.);
        }
        c+=vec3(.538,.313,.205)*glow(d,.16)*rmp(565.,579.);
    }
    return c;
}

// The funnel has two boundaries at each projected height. Edge density is
// higher when the line of sight grazes the tube. Strands advance in depth.
vec3 funnel(vec2 v,float clock,float size){
    float d=max(.047,.96-v.y);
    float radius=(.028+.438*d)*size;
    float rho=(v.x-.038*sin(4.1*v.y+.062*clock)*d)/radius;
    if(abs(rho)>1.58)return vec3(0.);
    float th=asin(clamp(rho,-1.,1.));
    float y=v.y+.041*cos(th)*size*d;
    vec4 air1=air(vec2(.268*th-.056*clock,2.4*y+.017*clock));
    float n=air1.g-.5;
    float edge=abs(rho)+.18*n;
    float top=1.-ss(1.,1.076,v.y);
    float band=.16+.61*bloom(edge-.873,.25);
    float body=ss(.05,.762,1.03-edge);
    vec3 c=vec3(.391,.135,.37)*(band+.58*body)*(.41+.86*air1.r);
    float turn=(y+n*.016)*69.-th+.44*clock;
    float silk=bloom(sin(turn*.5),.237)+.46*bloom(sin(turn*1.1+th),.231);
    float gain=.53+.47*cos(2.*th+clock*.416+turn*.161);
    c+=vec3(.885,.352,.546)*silk*(.26+.74*gain);
    c+=vec3(.871,.698,.384)*silk*silk*gain*gain;
    c+=vec3(.256,.105,.215)*bloom(edge-.95,.138);
    c+=vec3(.941,.666,.571)*bloom(y-.11,.018)*(.53+.47*sin(clock*.45+th));
    vec3 warmed=vec3(.93*c.r,.54*c.g+.388*c.r,.742*c.b+.14*c.r);
    warmed+=vec3(.309,.306,.307)*body*ss(.25,.9,air1.g);
    return warmed*top*(1.-ss(.886,1.27,edge));
}
vec3 deepWind(vec2 v,float t){
    float r=length(v),a=atan(v.y,v.x);
    float rad=r+.023*sin(a*2.+t*.3)+.021*sin(a+t*.44);
    vec4 n=air(rot(-.134*t+4.3*r)*v*1.3);
    vec3 c=vec3(.081,.049,.089)+n.r*vec3(.478,.282,.219);
    float ring=pow(max(0.,cos(a*2.+t*.54+rad*59.+(n.b-.53)*2.7)),9.);
    c+=vec3(.968,.708,.606)*ring*(.66+.318*cos(a*3.+t*.196+r*5.7));
    c+=vec3(.562,.451,.39)*bloom(rad-.172,.076)*(.45+n.g);
    c+=vec3(.773,.402,.246)*bloom(rad-.317,.015)*n.g;
    return c;
}
vec3 violet(vec2 v,float time){
    float r=length(v),a=atan(v.y,v.x),u=time*.229;
    vec4 n=air(rot(u-4.3*r)*v*2.2+.012*time);
    vec3 c=vec3(.469,.014,.85)*glow(v,.382)*(.25+.84*n.b);
    float arcs=.0;
    for(int i=0;i<5;i++){
        float b=float(i)*1.257;
        float x=a+b+u+3.66*r;
        float radius=.081+.082*sin(x*.58+.68*r+n.g*.715);
        arcs+=bloom(r-radius,.017)*pow(max(0.,cos(x)),2.);
    }
    float stars=pow(abs(cos(a*4.+u)),12.)*bloom(r,.26);
    c+=vec3(.746,.082,.945)*(arcs+stars*.52);
    c+=vec3(1.,.803,.921)*glow(v,.067)*(1.08+.23*sin(time*1.36));
    return c;
}
vec3 airReversal(vec4 a,vec4 b){
    vec3 c;
    if(f<689.){
        c=painting(Sampler6,vec2(p.x*.46,p.y*.61)).rgb*vec3(.457,.68,.811);
        c=inked(c,a,.082);
        c+=a.a*vec3(.058,.065,.048)+vec3(.008,.026,.019);
        float hot=beat(673.,677.,681.,690.);
        vec4 n=air(p*vec2(.384,1.682)+.039*f);
        c=mix(c,vec3(.973,.804,.635)*(.82*n.g+.487),hot*(1.-.46*a.a));
        c+=vec3(.69,.58,.43)*bloom(p.y-.329,.423)*hot*.33;
        c+=vec3(1.,.911,.732)*bloom(sin(p.y*23.4+f*.399),.26)*hot*.46;
        c=mix(c,b.rgb*.32+vec3(.079,.09,.056),b.a);
        if(f>=675.){
            vec2 dirt=vec2(p.x,p.y+min(.44,(f-675.)*.074));
            float lip=1.024+.175*(air(dirt*vec2(.83,.127)).b-.49)+.07*sin(19.*p.x-.17*f);
            c=mix(c,vec3(.16,.171,.126),ss(lip-.04,lip+.009,dirt.y)*(1.-rmp(679.,686.)));
        }
        return c;
    }
    if(f<722.){
        float t=f-689.;
        vec2 d=radial(.501,.531-.058*sin(t*.158));
        float w=.202+.208*rmp(689.,700.)+1.03*rmp(698.,713.);
        vec3 g=deepWind(d/w,t);
        float rho=length(d);
        vec2 tilt=rot(.083*t+.781*rho)*d;
        vec3 forest=.47*night(tilt+.5,.478,.891)+vec3(.032,.062,.094);
        forest+=vec3(.091,.133,.14)*glow(d,.419);
        c=mix(forest,g*.746,1.-ss(.31,.693,rho/w));
        c+=vec3(.829,.547,.462)*bloom(rho-w*.48,.0056)*(.61+.28*sin(t+atan(d.y,d.x)*4.));
        c+=vec3(.783,.534,.473)*bloom(length(d)-w*.327,.014)*(.35+.34*sin(t));
        c=inked(c,a,.233);
        if(f>=718.)c+=vec3(.784,.731,.932)*bloom(p.x*.54+p.y-.767,.196)*beat(717.,718.,719.,721.);
        return c;
    }
    if(f<750.){
        float t=f-722.;
        c=inked(woods(p)*.759,b,.192);
        vec2 d=vec2((p.x-.517)*gate,(p.y-.762)/(.171+.63*rmp(722.,735.))+.968);
        c+=funnel(d,t,.51+.417*rmp(722.,732.))*ss(-.073,.157,d.y);
        c+=vec3(.867,.47,.241)*glow(radial(.514,.714),.132);
        return inked(c,a,.267);
    }
    if(f<782.){
        float t=f-750.;
        vec2 run=rot(-.457)*radial(.532,.508)+.5;
        c=night(run,.126+.014*t,.816);
        vec4 greens=painting(Sampler5,vec2(.52*run.x+.278+.018*t,.55*run.y+.19));
        c=mix(c,greens.rgb*vec3(.98,1.19,.914),greens.a*.85);
        vec4 v=air(rot(-.554)*p*vec2(1.638,.071)+vec2(.013,.034)*t);
        c+=vec3(.157,.146,.182)*fog(vec2(.7*p.x+.037*t,.45*p.y));
        c+=vec3(.043,.059,.048)*bloom(p.y-.328,.263);
        c=inked(c,b,.189)*vec3(.96,.898,.869);
        c+=vec3(.132,.134,.109)*air(p*.43+.077*t).x;
        float cone=ss(.213,.784,p.y+.193*(v.r-.45));
        c=mix(c,vec3(.638,.481,.319),(.242+v.b*.514)*cone);
        c+=vec3(.271,.25,.179)*ss(.67,.871,v.g)*cone;
        c=mix(c,a.rgb*vec3(1.13,.952,.514)+vec3(.221,.154,.067),a.a*.792);
        c+=vec3(.235,.189,.117)*glow(radial(.38,.795),.274)*(.91+v.r);
        for(int j=0;j<8;j++){
            float ii=float(j);
            float r=fract(.106*t+.158*ii);
            vec2 v2=loc(p,vec2(.18*ii-.53+.435*r,.985-.531*r));
            float dt=v2.x+.574*v2.y;
            c+=vec3(.737,.608,.489)*glow(vec2(dt*2.8,v2.y*.512),.028)*(.61+.27*cos(3.11*ii))*sin(r*3.142);
        }
        for(int i=0;i<12;i++){
            float j=float(i);
            vec2 pos=vec2(fract(.24*t+j*.382)*1.73-.28,fract(-.11*t+j*.197)*1.42-.21);
            vec2 leaf=rot(-.71+.58*cos(t*.39+j))*loc(p,pos);
            c=mix(c,vec3(.069,.114,.048)*(.9+.34*cos(j)),.86*glow(leaf*vec2(.42,2.),.023));
        }
        return c;
    }
    if(f<818.){
        float t=f-782.,z=.601+.53*rmp(788.,818.);
        vec2 q=vec2((p.x-.33-.17*rmp(797.,818.))*gate,(p.y-.88)*z+.772);
        c=vec3(.086,.065,.089)+.82*night(p,.3,.912);
        c=inked(inked(c,b,.256),a,.657);
        vec3 vapor=funnel(q,t,1.1+1.56*(1.-rmp(782.,817.)));
        float figure=.23*a.a+.15*halo(Sampler0,uv);
        c+=vapor*vec3(.912,.957,1.043)*(.853-figure);
        vec3 wrap=funnel(q+vec2(.01,.014),t-.83,1.1+1.56*(1.-rmp(782.,817.)));
        c=mix(c,wrap*.986+vec3(.114,.112,.161),a.a*.62);
        c=mix(c,c*.66+vec3(.19,.13,.109),.24*ss(.69,1.32,c.r));
        c+=vec3(.126,.112,.096)*puff(p,t*.049);
        c+=vec3(.594,.536,.434)*glow(radial(.308,.525),.261)*beat(782.,785.,789.,800.)*.66;
        c+=.33*passing()*(1.-rmp(788.,812.))*(1.-a.a*.61);
        vec2 hill=vec2(p.x+.207*rmp(787.,812.),.53-p.y*.64);
        float cliff=ss(1.266,1.332,p.y+.813*hill.x-.044*fog(p*2.));
        return mix(c,vec3(.041,.053,.21)*(.522+fog(hill*4.)),cliff*rmp(788.,811.));
    }
    if(f<925.){
        float t=f-818.;
        c=night(p,f<865.?.344:.344+.043*(f-865.),.399)*vec3(.96,.827,1.08);
        float ring=beat(872.,878.,890.,897.);
        vec2 d=radial(.487-.1*rmp(878.,893.),.777);
        d.y*=3.2;float r=length(d),theta=atan(d.y,d.x);
        c+=vec3(.661,.132,.393)*ring*(bloom(r-.152,.008)+bloom(r-.216,.006))*(.537+.421*cos(theta*3.+f*.79));
        c=inked(inked(c,b,.223),a,.388);
        c+=a.a*vec3(.094,.068,.052);
        c+=vec3(.177,.152,.147)*puff(vec2(.29*p.x,p.y*.341),t*.048)*ss(.22,.953,p.y);
        vec4 n=air(vec2(p.x*.421+.042*t,2.15*p.y));
        c=mix(c,vec3(.655,.422,.225),beat(845.,857.,866.,878.)*(.319+n.r*.587));
        c+=vec3(.315,.217,.16)*ss(.78,.931,n.g)*rmp(850.,864.);
        return c;
    }
    if(f<950.){
        float t=f-925.;
        c=inked(night(p,.734,.779)*vec3(.683,1.,1.037),a,.43);
        vec2 v=radial(.498,.598);
        c+=violet(v,.8*t)*rmp(929.,934.);
        vec2 q=radial(.496,.91);q.y*=5.7;
        c+=vec3(.873,.084,1.)*bloom(length(q)-(.369-.18*rmp(928.,935.)),.047);
        vec2 arc=radial(.491,.409);arc.x*=1.65;
        vec2 flare=rot(.14*t)*arc;
        float arms=ss(.31,.88,air(vec2(.411*atan(flare.y,flare.x),.52*length(arc)-.05*t)).g);
        c+=vec3(.505,.035,.841)*(bloom(length(arc)-.486,.071)*(.35+.98*arms)+.79*glow(v,.422))*(1.-rmp(927.,935.));
        return c;
    }
    if(f<1005.){
        c=night(p,.92,.733)*vec3(.78,.86,1.13);
        c=inked(c,a,.358);
        c+=a.a*vec3(.116,.084,.062);
        c+=vec3(.29,.253,.47)*air(vec2(p.x*.086+f*.052,p.y*1.8)).g*ss(.198,.966,p.y);
        return c;
    }
    c=passing();
    float t=f-1005.,collapse=beat(1014.,1020.,1024.,1029.);
    float x=.496+.04*cos(t*.593);
    c+=vec3(.686,.392,.286)*halo(Sampler0,uv);
    c=mix(c,a.rgb*vec3(1.14,.958,.64)+.136,a.a);
    c+=vec3(.645,.479,.397)*bloom(p.x-x,.018)*glow(radial(x,.493),.379)*collapse*3.;
    vec2 d=radial(x,.52);
    float band=sin(42.*d.y+.328*t+4.51*d.x*d.x+.651*sin(8.*d.x-.355*t));
    float trails=.213+.51*ss(.047,.54,abs(d.x))+.151*ss(.2,.6,abs(d.y));
    c+=vec3(.915,.722,.649)*bloom(band,.189)*a.a*trails;
    c+=vec3(1.,.52,.063)*halo(Sampler0,uv)*.913*(1.-a.a);
    c=mix(c,a.rgb*vec3(.751,.777,.803)+.074,a.a*.682);
    c+=vec3(.99,.872,.661)*bloom(band,.236)*.39*a.a*trails;
    c+=vec3(.293,.189,.156)*glow(d,.377);
    return c;
}


vec3 warning(vec4 a,vec4 b){
    float t=f-1082.;
    bool boots=cut(1142.,1172.),face=f>=1205.;
    vec3 c;
    if(boots)c=painting(Sampler6,p*vec2(.79,.54)+vec2(.76,.233)).rgb*vec3(.407,.46,.53)+vec3(.06,.088,.13);
    else c=night(p*(face?.69:1.)+vec2(.16,.025*sin(t*.22)),.72,.842)*vec3(.85,1.14,1.25);
    if(!boots){
        // Wind catches the lining before the silhouette recoils. Keep the hem behind the shoulders.
        vec2 q=radial(.503+.021*sin(t*.633),.338);q.y+=.13*abs(q.x)+.042*sin(7.1*q.x+.66*t);
        float u=sat(1.-abs(q.x)*2.16);
        float hem=.013+u*.213+.025*cos(t*.47+q.x*11.)+.041*pow(.5+.5*sin(14.*q.x+t*.5),2.);
        float d=abs(q.y)-hem;
        vec3 silk=mix(vec3(.188,.085,.331),vec3(.373,.228,.618),sat(.32+.31*sin(q.x*21.+.42*t)+.91*u));
        c=mix(c,silk,(1.-ss(-.005,.005,d))*ss(.002,.041,u));
        c+=vec3(.226,.143,.415)*bloom(d,.007)*ss(.0,.03,u);
    }
    c=inked(c,a,boots?.25:.67);
    if(boots){
        c=mix(c,a.rgb*vec3(.88,.843,.928),a.a*.87);
        c+=vec3(.233,.187,.194)*glow(radial(.156,.556),.133)*a.a;
        float y=mix(.744,.602,ss(.36,.613,p.x))+.017*(air(p*vec2(5.,.163)).g-.38);
        vec3 dust=vec3(.23,.295,.346)*(.54+.77*air(p*1.76).r);
        c=mix(c,dust,ss(y-.02,y+.018,p.y)*.87);
        c=over(c,vec4(b.rgb*.574,b.a));
    }
    float w=air(vec2(p.x*.086+t*.077,p.y*2.14+.04*sin(p.x*8.+t*.311))).g;
    float g=air(vec2(p.x*.147+t*.195,p.y*9.45-p.x*.587)).b;
    float foggy=.086+.132*pow(.5+.5*sin(t*.42),4.);
    c+=vec3(.398,.485,.595)*foggy*(.176*w+ss(.42,.825,w)+.35*ss(.578,.821,g));
    c+=vec3(.117,.133,.18)*bloom(p.y-.874+.062*sin(t*.723),.117)*w;
    return c;
}
vec3 emberRanks(vec4 a,vec4 b){
    vec3 c=passing();
    float t=f-1262.;
    float shimmer=pow(.5+.5*sin(t*.633),3.);
    float wide=halo(Sampler1,uv);
    c=min(vec3(.96),c*.732);c+=wide*vec3(.279,.201,.153);
    c=mix(c,b.rgb*vec3(.781,.672,.657)+vec3(.365,.373,.212),b.a*(.497+.135*shimmer));
    c+=vec3(.081,.088,.028)*glow(radial(.467,.476),.345);
    for(int j=0;j<5;j++){
        float x=.502+.327*cos(1.256637*float(j)+t*.073)-.083;
        c+=vec3(1.,.852,.55)*bloom(p.x-x,.0037)*(1.-ss(.329,.695,p.y))*(.372+.16*cos(t+float(j)));
    }
    float fan=.03+.223*shimmer;
    vec4 n=air(vec2(p.x*.148-.161*t,p.y*3.44-.306*p.x));
    c+=vec3(1.,.844,.49)*glow(radial(.489,.483),.284)*(.206+.366*n.r);
    c+=vec3(1.,.818,.57)*ss(.493,.884,n.g)*(.14+.3*fan);
    float rim=halo(Sampler0,uv);
    c+=vec3(.723,.418,.193)*rim*.676;
    // Broad ribbons pass in front of the echoes. Their cores run behind the actual torso.
    float bands=0.;
    for(int i=0;i<3;i++){
        float j=float(i);
        float stripe=p.y-.417-.152*j-.035*sin(5.13*p.x+1.56*j+.216*t)-.047*p.x;
        bands+=(.46*bloom(stripe,.063)+.36*bloom(stripe,.016))*(.49+.513*n.g);
    }
    c+=vec3(1.,.892,.702)*bands*(.702-.431*b.a);
    float echoes=b.a*(1.-a.a);
    c=mix(c,b.rgb*vec3(.75,.656,.59)+vec3(.371,.326,.194),.472*echoes);
    c=mix(c,a.rgb*vec3(.949,.941,1.)+vec3(.053,.034,.065)+vec3(.49,.215,.079)*(1.-around(Sampler0,uv,.008)),a.a);
    c+=vec3(1.,.963,.87)*a.a*bands*(.218+.265*(1.-rmp(1271.,1276.)))*(1.-rmp(2100.,2111.));
    if(f>=1262.&&f<1342.){
        c=mix(c,vec3(.98,.806,.573),.198*a.a);
        c+=vec3(1.,.449,.048)*rim*.776*(1.-a.a);
        c+=vec3(1.,.582,.138)*glow(radial(.503,.361),.229)*(.543+.17*n.g)*(.817-.23*a.a);
        c+=vec3(1.,.876,.602)*wide*.184*(1.-a.a)*(1.-b.a);
        c*=vec3(.926,.908,.944);
        float trail=clamp(.47*b.a+.131*wide,0.,.81)*(1.-a.a);
        vec3 ash=mix(c*.84+vec3(.12,.083,.03),b.rgb*.31+vec3(.611,.532,.336),.61);
        c=mix(c,ash,trail);
        c+=vec3(.171,.145,.129)*b.a*(1.-a.a)*bands;
    }
    if(f>=1262.&&f<1326.){
        vec2 cel=vec2(mod(t,10.),floor(t/10.));
        vec3 brush=texture(Sampler9,(cel+clamp(p,.005,.995))/vec2(10.,8.)).rgb;
        float sdf=(brush.r-.5)*28.-.78+.88*(air(p*4.8+t*.081).r-.5);
        float flame=ss(-.63,.24,sdf);
        c+=vec3(.994,.188,.037)*brush.b*(1.44+.33*n.g);
        c+=vec3(.925,.1,.016)*bloom(min(sdf,0.),2.33)*.58;
        c=mix(c,vec3(1.,.214,.014),ss(-1.47,-.51,sdf));
        c=mix(c,mix(vec3(1.,.49,.043),vec3(1.,.985,.321),ss(-.26,2.2,sdf+.41*n.b)),flame);
        c+=vec3(.953,.721,.201)*brush.g*.215;
        c=mix(c,vec3(.998,.724,.026),brush.g*(1.-brush.b)*.21);
        c+=vec3(1.,.577,.053)*brush.b*(.277+.29*n.b);
    }
    float hotSpot=beat(1325.,1328.,1341.,1342.),shaft=beat(1331.,1335.,1341.,1342.);
    vec2 p0=radial(.477,.274);
    c+=vec3(1.,.326,.586)*hotSpot*(glow(p0,.084)+bloom(length(p0)-.078,.007)*.52);
    c+=vec3(1.,.845,.937)*hotSpot*glow(p0,.028)*1.65;
    c+=vec3(.975,.449,.761)*hotSpot*glow(p0,.194)*(bloom(p0.x,.005)+bloom(p0.y,.005));
    c+=vec3(1.,.731,.168)*shaft*bloom(p0.x,.112)*(1.-ss(.321,.626,p.y))*(.966+.631*n.r);
    c+=vec3(1.,.907,.792)*shaft*bloom(p0.x,.035)*(1.-ss(.32,.564,p.y));
    return c+vec3(.747,.548,.331)*ss(.567,.857,n.b)*.13;
}
// Signed tapered steel in perspective. Behind the tip a short silk tassel draws the direction of travel.
vec3 pierce(vec3 c,vec2 v,float scale,float turn,float tail){
    vec2 q=rot(turn)*v/max(.0001,scale);
    // Axial close-up: the hilt comes towards the lens. Same rose ferrule, silver
    // central ridge, copper guard, round pommel and flat gold ribbon as the held mesh.
    float back=tail;
    float guard=mix(.183,-.068,back);
    float endY=mix(.421,.436,back);
    float ridge=(q.y+.525)/(guard+.525);
    float width=mix(.092-.048*ridge,.055+.047*ridge,back)*ss(-.534,-.44,q.y);
    float edge=abs(q.x)-width;
    float steel=(1.-ss(-.002,.003,edge))*ss(-.537,-.525,q.y)*(1.-ss(guard,guard+.008,q.y));
    vec3 silver=mix(vec3(.558,.58,.714),vec3(.982,.969,.998),ss(-.003,.003,q.x));
    silver=mix(silver,mix(vec3(.514,.353,.287),vec3(1.,.867,.628),ss(-.004,.004,q.x)),.64*back);
    c=mix(c,silver+.184*bloom(edge,.004),steel);
    float g=q.y-guard;
    float seat=max(abs(q.x)-.067-back*.02,abs(g+.033+.225*q.x)-.044);
    vec3 rose=mix(vec3(.611,.073,.219),vec3(1.,.332,.573),.6+.36*cos(26.*q.x+14.*g));
    c=mix(c,rose,1.-ss(-.002,.002,seat));
    float side=mix(.101,.198,back);
    float bar=length(max(abs(vec2(q.x,g-.033-.166*abs(q.x)))-vec2(side-.037,.011+back*.034),0.))-.037;
    float h=(g-.045)/(endY-guard-.045);
    float grip=max(abs(q.x)-(.031+.042*back)*(.938+.206*cos(h*6.283)),abs(q.y-(guard+endY)*.5)-(endY-guard)*.5);
    float radius=.051+.119*back;
    float bead=length(vec2(q.x,(q.y-endY)*1.061))-radius;
    float brass=min(min(bar,grip),bead);
    float x=q.x/(bar<0.?side:bead<0.?radius:.086);
    float grain=.06*sin(62.*q.y+4.*cos(x*4.))+.025*sin(q.x*144.+61.*q.y);
    vec3 gold=mix(vec3(.457,.134,.072),vec3(1.,.662,.342),sat(.74+.192*x-.63*x*x+grain));
    gold-=vec3(.293,.191,.133)*ss(-.041,.005,brass);
    float wrap=abs(h-.26+.248*x)-.028;
    float loop=abs(length(vec2(q.x+.015,(q.y-endY+.054)*.763))-.158);
    float knot=max(.0,1.-ss(.001,.009,min(wrap,loop)))*back;
    gold=mix(gold,vec3(1.,.837,.254),knot);
    c=mix(c,gold,1.-ss(-.002,.003,brass));
    float u=(q.y-.301);
    float dx=.127+.177*sin(6.5*u+.734*sin(f-1408.))+.046*u;
    float cord=abs(q.x-dx)-mix(.008,.043,ss(.04,.287,u));
    float silk=(1.-ss(-.002,.004,cord))*ss(.0,.048,u)*(1.-ss(1.173,1.182,u))*back;
    c=mix(c,mix(vec3(.859,.435,.082),vec3(1.,.957,.261),.58+.398*cos(51.*(q.x-dx)+6.*u)),silk);
    return c;
}
vec3 highTrail(){
    float t=f-1342.;
    vec2 v=radial(.502,.493);
    float change=rmp(1360.,1385.);
    vec4 n=air(vec2(p.x*.486+.057*sin(t*.036),p.y*.698-.031*t));
    vec3 red=vec3(.341,.088,.056)+vec3(.487,.216,.144)*(n.r-.277)+vec3(.173,.032,.021)*bloom(length(v),.451);
    if(f<1361.){
        float size=mix(.415,.014,rmp(1342.,1360.));
        vec2 q=rot(.581*rmp(1346.,1353.))*v;
        q.y*=1.+.5*rmp(1345.,1350.);
        q/=size;
        float r=length(q),a=atan(q.y,q.x);
        float warp=r+.04*sin(4.*a+t*.88)+.042*sin(a*2.-t*.647);
        float wave=pow(max(0.,sin(17.1*warp+3.*a+t*1.071)),5.);
        float wake=bloom(warp-.741,.123)+.67*bloom(warp-.512,.065);
        float rings=pow(max(0.,cos(31.4*warp+2.*a+t*.777)),9.);
        float fade=1.-ss(.747,1.226,r);
        vec3 fire=vec3(.288,.045,.057)+vec3(.751,.172,.089)*(.52+.44*sin(warp*22.4+t*.5));
        fire+=vec3(1.,.784,.451)*(.48*rings+.986*wave);
        fire+=vec3(.987,.784,.421)*bloom(warp-.807,.032);
        fire+=vec3(.44,.374,.259)*wake+vec3(.24,.138,.13)*sin(3.*a+18.*r+.799*t);
        return mix(red,fire,fade)+vec3(.663,.43,.241)*glow(q,.321)+vec3(1.,.683,.177)*glow(v,.047)*rmp(1354.,1361.);
    }
    if(f<1408.){
        vec2 sky=rot(-.064*t)*v;
        float billow=air(sky*.719+vec2(.547,-.043*t)).r+.255*air(sky*1.63-.027*t).r;
        vec3 cloud=mix(vec3(.328,.358,.446),vec3(.83,.812,.805),ss(.011,.985,.34*billow+.39*glow(v,.48)+.244));
        cloud+=vec3(.05,.081,.103)*bloom(v.x-.14*sin(.074*t+v.y),.38);
        float e=change+.346*(p.y-.5)+.193*(n.b-.5);
        float gateCloud=ss(.006,.957,e)*rmp(1361.,1368.);
        vec3 c=mix(red*.713,cloud,gateCloud);
        vec3 vapour=mix(vec3(.374,.154,.114),vec3(.903,.939,1.),ss(-.087,.291,change-.6+.706*(p.y-.34)+.3*(n.g-.34)-.197*abs(v.x)));
        c=mix(c,vapour,.576*beat(1363.,1369.,1379.,1393.));
        c+=vec3(.77,.419,.06)*bloom(length(v)-.144*rmp(1360.,1367.),.009)*(1.-rmp(1362.,1368.));
        float h=f<=1399.?.039+.064*rmp(1366.,1399.)+.086*rmp(1390.,1399.):f<1402.?.251:f<1403.?.651:f<1404.?1.1:f<1405.?1.39:f<1407.?3.24:2.06;
        v.y+=.014+.047*rmp(1395.,1402.)+.111*rmp(1405.,1407.);
        float warmth=rmp(1397.,1405.);
        c=mix(c,vec3(1.,.47,.061),warmth*.82);
        c+=vec3(1.,.78,.485)*glow(v,.012+.124*h)*(.498+.41*warmth);
        c+=vec3(.62,.38,.04)*glow(v,.008+.083*h);
        c+=vec3(1.,.51,.072)*bloom(v.x,.014+.078*h)*ss(.0,.131*h,v.y)*(1.-ss(.41*h,1.96*h,v.y));
        c+=butter*glow(v,.236*h)*warmth;
        c=mix(c,vec3(1.,.997,.954),rmp(1402.,1406.)*.903);
        if(f<1398.){
            vec2 tip=v/max(h,.01);
            float ray=ss(-.56,-.14,tip.y)*(1.-ss(.39,.83,tip.y))*bloom(tip.x,.154);
            return mix(c,vec3(1.,.52,.053),ray)+.46*glow(tip,.292)*vec3(1.,.9,.5);
        }
        return pierce(c,v,h,.032*cos(t*.48),0.);
    }
    vec3 c=fireEye();
    float u=f-1408.;
    float h=.504*exp(-.674*u)+.205*exp(-.099*u);
    if(f>=1437.)return c;
    vec2 z=radial(.501,.471);
    c+=vec3(.18,.083,.026)*glow(z,.23)*(1.-rmp(1417.,1438.));
    z.y-=.026*h;
    float turn=.139*sin(1.32*u)*exp(-u*.433);
    c+=vec3(.857,.244,.024)*bloom(z.x,.012+.073*h)*ss(.003,.133*h,z.y)*(1.-ss(.51,1.22,z.y))*(1.-rmp(1421.,1435.));
    c+=vec3(.919,.427,.095)*glow(z,.017+h*.226)*(1.-rmp(1411.,1436.));
    return pierce(c,z,h,turn,1.);
}


vec3 smother(vec3 c,float intensity,float slide){
    vec2 d=vec2(p.x*.631+slide,p.y*.89);
    vec4 n=air(d);
    float thick=n.r*.7+.3*air(vec2(p.x*.432+slide*1.49,p.y*2.886+slide*.066)).g;
    vec3 clay=vec3(.619,.434,.266)*(.475+.411*thick);
    return mix(c,clay,clamp(intensity*(.153+.882*ss(.221,.859,thick+.17*p.y)),0.,.94));
}
vec3 shakenCanopy(vec4 a,vec4 b){
    bool leaves=f>=1736.;
    float t=leaves?f-1736.:f-1556.;
    vec2 q=p+vec2(-.015*t,.031*cos(t*.879));
    float pan=f>=1658.?.05:.833;
    vec3 c=night(q,pan,leaves?.944:.449)*vec3(.84,1.,.74);
    c=over(c,vec4(b.rgb*vec3(.42,.335,.298),b.a));
    c=smother(c,.51,t*.04);
    if(leaves){
        float seed=air(q*1.25+.024*t).r;
        for(int i=0;i<4;i++){
            float j=float(i);
            float move=t*(.11+.057*j);
            vec2 g=rot(.028*j-.124)*p*vec2(5.7,5.1)/(1.+.32*j)+vec2(move,j*3.77+move*.12);
            vec2 tile=floor(g);
            float id=hash(tile.x+tile.y*137.);
            vec2 e=fract(g)-.5+vec2(.57*(id-.5),.17*cos(t*.51+id*39.));
            vec2 r=rot(2.*id+.37*cos(j+t*.591))*e;
            float li=bloom(r.x,.077+.061*id)*bloom(r.y,.023+.031*id);
            c+=vec3(.226,.302,.199)*li*ss(.134,.781,id)*(.411+seed);
        }
        return smother(c,.74,.023*t)*(.8+.18*seed);
    }
    c=over(c,vec4(a.rgb*vec3(.58,.488,.471),a.a));
    c=smother(c,.563,.071*t);
    float sweep=air(vec2(.156*p.x+.168*t,2.161*p.y+p.x*.216)).g;
    return c+vec3(.088,.099,.117)*ss(.711,.949,sweep);
}
vec3 buffeted(vec4 a,vec4 b,bool inside){
    float t=f-1604.;
    vec3 c=vec3(0.);
    vec3 light=passing();
    if(inside){
        c=light*.684+vec3(.218,.077,.038);
    }else{
        for(int j=0;j<5;j++){
            vec2 q=p+vec2(.10*t+.020*float(j),.017*sin(.09*t));
            c+=night(q,.31,.97)*vec3(.162,.186,.211);
        }
        float ridge=.62+.24*air(vec2(.61*p.x+.16*t,.264)).r;
        c+=vec3(.239,.086,.167)*(1.-ss(.094,.652,p.y))*ridge;
    }
    c=over(c,vec4(b.rgb*vec3(.628,.637,.776),b.a));
    c=inked(c,a,.657);
    c+=vec3(.123,.122,.083)*a.a+vec3(.044,.073,.096)*(1.-a.a);
    if(inside){
        vec4 w=air(vec2(p.x*.11+t*.098,p.y*4.127+p.x*.143));
        c=mix(c,light,.084+.535*ss(.411,.784,w.g));
        c+=vec3(1.,.829,.671)*ss(.526,.83,w.b)*.26;
        float film=air(vec2(.041*p.x+.241*t,1.861*p.y+.115*sin(t*.287))).r;
        c+=vec3(1.,.818,.51)*(.072+.39*ss(.32,.85,film))*bloom(p.y-.502,.367);
        c+=vec3(.754,.521,.283)*bloom(p.y-.569-.184*sin(.305*t)+.086*p.x,.018)*w.g;
    }else{
        float d=air(vec2(.173*p.x-.156*f,.083*t+7.14*p.y-.959*p.x)).g;
        c+=vec3(.33,.36,.491)*ss(.583,.947,d)*.541;
    }
    return c;
}
vec3 inGale(vec4 a,vec4 b){
    if(cut(1604.,1658.))return buffeted(a,b,false);
    if(cut(1685.,1736.)){
        float t=f-1685.;
        vec3 c=night(p+vec2(-.016*t,.007*sin(t)),.667,.909);
        c=speedWood(c,.812-.01*cos(t*.29),.121,-.205);
        float eye=ss(.51,.845,air(vec2(.28*p.x+.11*t,p.y*2.21)).r);
        c=c*.833+vec3(.337,.283,.411)*eye;
        c=inked(c,a,.541);
        c+=vec3(.561,.428,.738)*(.197*air(vec2(.091*p.x+.21*t,p.y*6.11+.21*p.x)).g);
        return c;
    }
    if(f<1798.)return shakenCanopy(a,b);
    if(f<1822.||cut(1962.,1980.))return fall(a,b);
    return buffeted(a,b,true);
}
vec3 copperSky(vec2 v,float t){
    vec2 drift=vec2(.013*t,.031*t);
    float cloud=air(v*.642+drift).r*.711+air(v*.97+.312-drift*.671).g*.216+.073*fog(v*2.37+drift*1.3);
    vec3 c=mix(vec3(.351,.051,.025),vec3(.932,.289,.079),sat(.129+.77*cloud));
    c+=vec3(.248,.199,.049)*bloom(v.y-.188,.356)*cloud;
    c+=vec3(.199,.087,.04)*glow(v,.451);
    return c*(1.-.26*ss(.391,.896,length(v)));
}
vec3 silverCrescent(vec2 center,vec2 extent,float spin,float phase,float sweep){
    vec2 v=rot(spin)*loc(p,center)/extent;
    float a=atan(v.y,v.x)+phase;
    float along=fract(a/(2.*PI));
    float tail=ss(.012,.199,along)*(1.-ss(.498,sweep,along));
    float width=(.0024+.0134*tail);
    float d=(length(v)-1.)*min(extent.x,extent.y);
    return vec3(.851,.924,1.)*(bloom(d,width)*(.241+.612*tail)+
            bloom(d,width*.318)*.62+bloom(d,.063)*.277)*tail;
}
vec3 somersault(vec4 a,vec4 b){
    float t=f-1848.;
    vec2 v=radial(.5,.491);
    vec3 c=mix(copperSky(v,t),vec3(.787,.332,.128),.34);
    float emergence=rmp(1868.,1879.)*(1.-rmp(1881.,1889.));
    c+=vec3(.161,.145,.089)*emergence*glow(v,.418);
    vec3 pale=mix(b.rgb,vec3(1.,.736,.688),.764);
    float shadow=ss(1850.,1862.,f);
    c=mix(c,pale,b.a*(.307+.173*shadow+.165*emergence));
    c+=vec3(.486,.321,.217)*halo(Sampler1,uv)*.126;
    c+=vec3(.972,.605,.419)*glow(v,.217)*.14;
    float s=sin((f-1848.)*.466);
    vec2 center=vec2(.486,.405+.113*s);
    vec2 size=vec2(.279,.062+.105*abs(s));
    float lean=.34*sin(.38*t);
    float phase=.456*t;
    if(f<1852.){center=vec2(.456,.491);size=vec2(.246,.048);lean=f<1850.?-.113:-.518;phase=f<1850.?-.44:2.12;}
    else if(f<1860.){center=vec2(.494,.353+.105*rmp(1853.,1859.));size=vec2(.344,.058);phase=.811*t;}
    else if(f<1872.){center=vec2(.49,.439);size=vec2(.348,.128);lean=-.526;phase=.472*t;}
    else if(f<1878.){center=vec2(.392,.466);size=vec2(.222,.112);lean=.131;phase=4.784;}
    else if(f<1885.){center=vec2(.301,.436);size=vec2(.165,.106);lean=-.261;phase=3.787;}
    else if(f<1889.){center=vec2(.528,.448);size=vec2(.359,.065);lean=-.135;phase=.38;}
    else if(f>=1893.){center=vec2(.497,.415);size=vec2(.241,.053);lean=.111;phase=-.661*t;}
    vec3 steel=silverCrescent(center,size,lean,phase,.964);
    float close=rmp(1886.,1898.);
    c+=steel*(.278+.116*(1.-rmp(1859.,1862.)));
    float mist=.101+.288*rmp(1886.,1900.);
    vec3 cloth=mix(a.rgb*vec3(.841,.841,.85)+vec3(.132,.104,.105),vec3(.874,.677,.622),mist);
    c=mix(c,cloth,a.a);
    c+=steel*ss(.13,.52,p.y)*.096;
    // The fading return of the wake crosses the sleeve as the wrist tucks.
    float arcIn=beat(1860.,1862.,1866.,1870.)*.281;
    if(arcIn>0.){
        vec2 v2=rot(-.74)*radial(.347,.441+.037*sin(t*.67));
        v2.y*=1.91;
        float ring=length(v2),theta=atan(v2.y,v2.x);
        c+=vec3(.574,.594,.721)*arcIn*ss(.015,.242,.5+.5*sin(theta-.414))*
            (bloom(ring-.14,.017)+.393*bloom(ring-.139,.043));
    }
    float white=glow(v+vec2(.071,.14),.32)*(.136+.371*close);
    c+=vec3(.689,.548,.509)*white*(.569+.33*air(v*.38-.021*t).r);
    c+=vec3(.728,.36,.237)*rmp(1886.,1894.)*bloom(v.x+.1*cos(t*.51),.129)*.246;
    return c;
}
vec3 shieldFace(vec4 a){
    float t=f-2008.;
    vec3 c=inked(night(p+vec2(.026*t,0.),.451,.834),a,.41);
    vec2 q=p*vec2(.784,.493);
    vec4 n=air(q+vec2(.252-t*.056,.042*t));
    float haze=.6*n.r+.4*air(q*vec2(1.271,2.47)+.221+vec2(.091*t,-.015*t)).g;
    vec3 w=mix(vec3(.301,.122,.653),vec3(.184,.788,1.),ss(.285,.859,haze));
    c=mix(c,w,(.163+.283*ss(.347,.824,haze))*(1.-.43*a.a));
    c+=vec3(.278,.099,.521)*glow(radial(.512,.773),.364);
    c+=a.a*vec3(.081,.071,.133)+vec3(.076,.085,.147)*glow(radial(.54,.36),.397);
    return c+vec3(.349,.356,.636)*ss(.557,.915,n.b)*.23;
}


vec3 blastCap(vec2 center,float radius,float t){
    vec2 v=loc(p,center);
    v.y*=1.106;
    float r=length(v);
    float z=sqrt(max(0.,radius*radius-r*r));
    vec2 uvw=v/(.31+radius+z*.67);
    vec4 n=air(uvw*vec2(1.02,.887)+vec2(.001*t,.016*t));
    vec4 g=air(uvw*1.7+vec2(.38,.137+.028*t)+.118*n.r);
    float ash=fog(uvw*4.264+.082*g.r+.013*t);
    float hotN=.52*n.r+.265*g.r+.215*ash;
    float edge=r-radius+.061*(hotN-.514);
    float cap=1.-ss(-.009,.021,edge);
    float base=1.-ss(.004,.073,v.y);
    float skin=ss(.163,.731,hotN+.144*sat(z));
    vec3 ember=mix(vec3(.703,.031,.007),vec3(1.,.216,.015),skin);
    ember=mix(ember,vec3(1.,.702,.072),ss(.462,.53,hotN));
    ember=mix(ember,vec3(1.,.961,.831),ss(.54,.69,hotN));
    ember+=vec3(.691,.411,.039)*bloom(edge,.036)*(.561+.92*n.b);
    ember+=vec3(.461,.423,.291)*ss(.113,.379,-v.y)*n.r;
    vec3 aura=(vec3(.786,.428,.176)*bloom(edge,.049)+vec3(.567,.221,.021)*bloom(edge,.133))*(.416+n.r);
    return (ember*cap+aura)*base;
}
vec3 downstroke(vec4 a,vec4 b){
    if(f<2047.){
        float t=f-2025.;
        vec2 v=radial(.426+.0131*t,.419+.014*t);
        vec3 c=copperSky(radial(.54,.411),t);
        vec2 trail=rot(-.656)*v;
        c+=vec3(.933,.532,.522)*bloom(trail.y,.32)*(1.-ss(.076,.535,trail.x))*(.442+.4*air(v*.551+.022*t).r);
        c=mix(c,mix(b.rgb,vec3(1.,.681,.694),.749),b.a*.472);
        c=mix(c,a.rgb*vec3(.81,.842,.841)+vec3(.146,.176,.195),a.a);
        c+=vec3(.154,.148,.16)*glow(v,.37);
        c+=silverCrescent(vec2(.417+.014*t,.353+.014*t),vec2(.331,.191),.294+.315*sin(t*.253),.39*t+.36,.713)*.417;
        return c;
    }
    if(f<2096.)return fall(a,b);
    if(f<2135.){
        vec3 c=copperSky(radial(.461,.529),f-2096.);
        c=mix(c,b.rgb,b.a*.44);
        c=mix(c,a.rgb*vec3(.985,.976,1.067)+vec3(.021,.042,.114),a.a);
        c+=vec3(.255,.253,.301)*beat(2096.,2105.,2108.,2117.)*glow(radial(.482,.42),.567);
        c=mix(c,c*vec3(1.01,.962,1.)+vec3(.075,.054,.074),a.a*rmp(2108.,2114.));
        return c;
    }
    if(f<2162.){
        vec3 c=min(vec3(1.13),emberRanks(a,b))*vec3(.746,.681,.672);
        c+=vec3(.137,.019,.027)*(1.-a.a);
        c+=vec3(.084,.069,.042)*a.a;
        c+=vec3(.119,.094,.022)*glow(radial(.49,.542),.284);
        float t=f-2135.;
        float along=bloom(p.x-.478,.101+.055*sin(t*.81));
        float n=air(vec2(p.x*4.31,p.y*.421+.079*t)).g;
        float shaft=rmp(2144.,2149.)*.391;
        float head=ss(.26,.61,.97-p.y);
        float behind=1.-a.a*ss(.262,.537,p.y)*(.76+.11*sin(t*.55));
        c+=vec3(1.,.617,.047)*along*(.202+shaft)*(.522+n)*head*behind;
        c+=vec3(1.,.89,.37)*shaft*bloom(p.x-.505,.152)*(.472+n*.56)*head*behind;
        c+=butter*glow(radial(.511,.359),.286)*beat(2144.,2147.,2148.,2152.)*.785;
        // The source has a distinct flare IN FRONT of the joined hands before
        // a narrow beam cuts all the way through the bottom of the picture.
        float x=mix(.426,.394,rmp(2139.,2147.))+.029*rmp(2148.,2159.);
        float flare=bloom(p.x-x,.044+.053*rmp(2143.,2150.));
        float weight=.104+.651*rmp(2143.,2147.);
        float white=glow(radial(x,.324+.079*cos(t*.22)),.116);
        c=mix(c,vec3(.978,.586,.372)+vec3(.036,.178,.209)*n,.318*(1.-a.a));
        c+=vec3(.879,.752,.376)*white*1.08;
        c+=vec3(.831,.673,.025)*flare*weight*(.869+n*.36);
        c+=vec3(.725,.611,.242)*bloom(p.x-x-.018,.019)*weight;
        c=mix(c,vec3(1.,.915,.524),.31*a.a*rmp(2143.,2149.));
        return c;
    }
    if(f>=2188.)return shieldFace(a);
    float t=f-2162.;
    vec2 v=radial(.496,.261);
    vec3 c=night(p,.368,.634)*vec3(1.04,.743,.513);
    c+=copperSky(v,t)*.624;
    float bands=air(vec2(.136*p.x+.087*t,3.4*p.y)).g;
    c+=vec3(1.,.312,.056)*ss(.461,.867,bands)*.43;
    vec3 ball=blastCap(vec2(.518,.82),.353+.079*rmp(2162.,2186.),t);
    c=mix(c,c*.206+ball,sat(1.771*ball.r));
    c+=vec3(1.,.475,.019)*bloom(v.x,.176)*(1.-ss(.173,.43,v.y))*(.53+bands);
    c+=vec3(1.,.811,.161)*bloom(v.x,.057)*(1.-ss(.191,.247,v.y));
    c+=vec3(1.,.868,.433)*glow(v-vec2(0.,.112),.125+.069*beat(2169.,2177.,2179.,2186.))*(1.+bands);
    c=mix(c,b.rgb*vec3(.619,.438,.475)+vec3(.076,.013,.015),b.a);
    c+=vec3(.878,.431,.048)*bloom(v.x,.133)*(1.-ss(.38,.811,v.y))*(.33+.28*bands);
    c+=vec3(.689,.539,.177)*glow(v-vec2(0.,.113),.237)*beat(2172.,2177.,2182.,2187.);
    return c;
}


// The final run cuts from the funnel to a white-hot vertical descent, then to a
// different axis of action. Keep the silhouette and the beam on separate planes.
vec3 strike(vec4 a,vec4 b){
    float t=f-2209.;
    vec2 v=radial(.498,.476);
    if(f<2215.){
        v=radial(.594+.052*rmp(2209.,2213.),.637+.068*rmp(2211.,2214.));
        float r=length(v);
        float angle=atan(v.y,v.x)+2.52*r+.147*t;
        vec4 n=air(rot(1.63*r-.14*t)*v*.729);
        float blade=sin(2.5*angle+.065*n.g);
        float edge=bloom(blade,.049);
        float band=bloom(blade-.34,.55);
        vec3 c=mix(vec3(.746,.115,.131),vec3(.998,.482,.45),.418*band+.183*n.g);
        c+=vec3(.578,.353,.156)*edge*(.22+n.b);
        c+=vec3(.582,.425,.397)*ss(.696,.901,air(v*.218+.028*t).g);
        c+=vec3(.319,.203,.097)*glow(v-vec2(-.099,.043),.164);
        return mix(c,c*.52+vec3(.502,.414,.385),1.-rmp(2209.,2210.));
    }
    vec3 c=copperSky(v,t);
    float leg=rmp(2228.,2236.);
    vec4 n=air(vec2(v.x*2.417,v.y*.39+t*.043));
    c+=vec3(.318,.246,.116)*leg*n.g;
    float h=glow(v*vec2(1.,.316),.219);
    float axis=bloom(v.x,.052+.022*n.g);
    if(f<2235.){
        float rim=halo(Sampler0,uv);
        c+=vec3(.871,.611,.37)*rim;
        float ghost=person(Sampler0,uv+vec2(.004*sin(t*.58),.067)).a;
        c+=vec3(.757,.476,.235)*ghost*.2;
        c=inked(c,a,.752);
        // Light gathers just above the joined wrists before the vertical drop.
        float draw=beat(2226.,2233.,2234.,2235.);
        float seed=glow(radial(.501,.225),.092);
        c+=vec3(1.,.684,.343)*(axis*(1.-ss(.184,.418,p.y))*(.382+n.g)+.842*seed)*draw;
        return c+vec3(.62,.451,.28)*h*leg*.321;
    }
    float shaft=rmp(2234.,2236.);
    // Warm the slower-moving gas near the centre and soften the short exposure
    // light so the narrow inverted guard remains readable under the halo.
    c=mix(c,vec3(.723,.231,.148)+vec3(.328,.334,.271)*n.g,.369);
    float cloud=beat(2241.,2245.,2250.,2252.)+beat(2253.,2254.,2256.,2257.);
    float line=bloom(v.x-.004*sin(f*1.735),.015);
    c=mix(c,vec3(.971,.969,.747),axis*shaft);
    c+=vec3(.716,.486,.156)*h*(.671+n.b)*shaft;
    float gust=ss(.188,.659,cloud);
    vec3 doubleLight=mix(c*.647+vec3(.297,.135,.093),b.rgb*vec3(.654,.537,.626)+vec3(.427,.291,.264),.83*b.a);
    c=mix(c,doubleLight,gust);
    float veil=beat(2251.,2252.,2253.,2254.);
    c=mix(c,vec3(.628,.947,.814),veil*bloom(v.x,.074));
    c=mix(c,vec3(.994,.763,.591),.71*veil*b.a);
    vec2 at=radial(.499,.896);at.y*=3.96;
    float r=.081+.081*rmp(2235.,2242.);
    c+=vec3(1.,.742,.173)*(bloom(length(at)-r,.059)+.725*glow(at,.138));
    c=inked(c,a,.197);
    c+=vec3(.957,.913,1.)*line*(.468-.351*a.a);
    c+=vec3(1.,.93,.891)*bloom(v.x,.065)*cloud*.476*(1.-a.a*.706);
    c+=vec3(.785,.764,.79)*glow(v,.331)*cloud*.106;
    c+=vec3(.796,.741,.637)*(cloud*.328*h+.32*Plate.a);
    c=mix(c,min(vec3(.963,.938,1.),a.rgb*.628+vec3(.365,.343,.397)),a.a*cloud*.66);
    return c;
}
float softBox(vec2 v,vec2 box,float radius){
    vec2 d=abs(v)-box;
    return length(max(d,vec2(0.)))+min(0.,max(d.x,d.y))-radius;
}
vec3 fist(vec2 pos,float size,float tilt){
    vec2 q=rot(tilt)*loc(p,pos)/size;
    float palm=length((q-vec2(.037,.18))*vec2(.987,1.492))-.781;
    float crease=abs(palm);
    float shell=palm;
    for(int j=0;j<4;j++){
        float u=float(j)-1.5;
        vec2 z=q-vec2(.374*u,-.255+.104*abs(u)+.047*u);
        float pad=softBox(z,vec2(.066,.253-.037*abs(u)),.112);
        shell=min(pad,shell);
        crease=min(crease,abs(pad));
    }
    float thumb=softBox(rot(.43)*(q-vec2(.328,.073)),vec2(.321,.054),.133);
    shell=min(shell,thumb);
    crease=min(crease,abs(thumb));
    float k=(1.-ss(-.032,.026,shell));
    float fold=1.-ss(-.093,.041,palm);
    vec3 fire=mix(vec3(.942,.568,.018),vec3(1.,.893,.073),fold);
    float light=.813*bloom(crease,.048)+.187*fold;
    return (fire+vec3(1.,.914,.489)*light)*k+vec3(1.,.497,.008)*bloom(max(shell,0.),.126)*.316;
}
vec3 fistOrbit(vec4 a,vec4 b){
    float t=f-2279.;
    vec2 v=radial(.51,.475);
    float r=length(v);
    float phi=atan(v.y,v.x);
    vec3 c=mix(copperSky(v,t)*vec3(1.,.65,1.24),vec3(.684,.281,.286),.421);
    float arm=sin(phi*3.+.138*t+.083*sin(t*.5));
    float arm2=sin(5.*phi-.019*t-.52);
    float stars=.859*bloom(arm,.169)+.116*bloom(arm2,.071);
    c+=vec3(.773,.424,.152)*stars*glow(v,.372);
    float filaments=air(vec2(v.x*4.71-.013*t,.57*v.y+.213*t)).g;
    float x=v.x+.007*sin(.43*t+4.*v.y);
    c+=vec3(.44,.219,.973)*bloom(x,.076)*(.464+filaments);
    c+=vec3(.916,.792,.972)*bloom(x,.012)*(.32+filaments)*(1.-.799*rmp(2284.,2286.));
    c+=vec3(.671,.473,.735)*glow(v,.162);
    c=mix(c,mix(b.rgb,vec3(.832,.694,.968),.64),b.a*.238);
    c+=vec3(.627,.411,.401)*halo(Sampler0,uv)*.73;
    vec3 rim=mix(a.rgb*vec3(.955,.901,.889),a.rgb*vec3(.792,.826,.891),ss(.315,.489,p.y));
    c=mix(c,rim+vec3(.024,.022,.044),a.a);
    c+=vec3(1.,.729,.324)*stars*glow(v,.258)*.291*ss(.232,.448,p.y);
    float burst=beat(2281.,2282.,2284.,2286.);
    c+=vec3(.972,.94,1.)*(glow(v,.058)*1.731+bloom(v.x,.018)*1.34+stars*glow(v,.229))*burst*(1.-.677*rmp(2284.,2285.));
    if(f>=2285.){
        float phase=t*.503;
        vec2 d=rot(.122)*v*vec2(1.,1.461);
        float angle=atan(d.y,d.x);
        float curl=length(d)-.373-.141*sin(3.*angle+phase*.91)-.036*sin(5.*angle+.74*t);
        float sweep=pow(.5+.5*sin(2.*angle+phase),2.);
        float behind=1.-.943*a.a;
        c+=vec3(1.,.706,.017)*bloom(curl,.035+sweep*.054)*sweep*.156*(1.-rmp(2297.,2300.))*behind;
        // Tracking the knuckles instead of centering all the radiance on the caster.
        vec2 point;
        float radius,power,tilt;
        if(f<2294.){
            float u=rmp(2286.,2290.);
            point=vec2(.205-.111*u,.586+.173*u);
            radius=.202+.093*u;
            tilt=-.294;
            power=beat(2285.,2286.,2289.,2290.);
            // Gold arc unfurls upward from the knuckles and clears the feet.
            float left=beat(2284.,2286.,2289.,2292.);
            float curlOut=beat(2289.,2290.,2292.,2294.);
            float hook=(length((p-vec2(.341,.421))*vec2(1.,.697))-.154);
            float beam=v.x+.234+.508*v.y-.08*sin(v.y*6.+u);
            c+=vec3(1.,.753,.057)*(bloom(hook,.054)*(1.-ss(.069,.32,p.y-.073))*.86+
                 bloom(beam,.097)*.72)*left*behind;
            float wake=length((p-vec2(.405,.41))*vec2(1.08,1.))-.286;
            float vtail=length((p-vec2(.773,.492))*vec2(1.2,.854))-.236;
            c+=vec3(1.,.783,.099)*(bloom(wake,.025)*ss(.577,.793,1.-p.x)*ss(.13,.237,p.y)*.46+
                 bloom(vtail,.021)*ss(.666,.934,p.x)*ss(.134,.327,p.y))*.45*curlOut*behind;
        }else if(f<2298.){
            float u=rmp(2294.,2295.);
            point=vec2(.508,.932-.08*u);
            radius=.219+.131*u;
            tilt=.151;
            power=.64*u;
            float wire=length((p-vec2(.482,.823))*vec2(1.,.806))-.128;
            c+=vec3(.982,.84,.053)*(bloom(wire,.012)*ss(.49,.58,p.x)*(1.-u)+
                 bloom(v.y-.365-.211*v.x,.122)*u);
        }else{
            float u=rmp(2298.,2299.);
            point=vec2(.291-.152*u,.271-.318*u);
            radius=.229+.084*u;
            tilt=-.223;
            power=1.-rmp(2299.,2300.);
        }
        vec3 fistLight=fist(point,radius,tilt);
        vec3 gold=clamp(fistLight,0.,1.);
        c=mix(c,gold,ss(.37,.957,fistLight.r)*power);
        c+=vec3(.918,.62,.033)*glow(loc(p,point),radius*1.34)*(.55*power)*(1.-.924*gold.r);
        c+=vec3(.98,.812,.012)*bloom(v.x+.759*v.y-.317,.097)*beat(2286.,2288.,2290.,2294.)*behind;
        float slash=beat(2298.,2300.,2302.,2304.);
        float slant=v.y-1.137*v.x+.029*sin(v.x*6.+t*.813)-.136;
        c+=vec3(1.,.741,.014)*slash*bloom(slant,.239)*(.572+.87*filaments);
        c+=vec3(1.,.935,.159)*slash*bloom(slant,.118);
        c+=vec3(.985,.912,.315)*glow(loc(p,vec2(.488,.869)),.147)*.878*beat(2294.,2295.,2297.,2298.);
        if(f>=2303.)c+=fist(vec2(1.018,.42),.21,-1.21)*.855;
    }
    float backlight=beat(2285.,2286.,2303.,2304.);
    c=mix(c,vec3(.729,.329,.167),(.14+.173*beat(2290.,2292.,2294.,2296.))*(1.-a.a)*backlight);
    return c;
}
vec3 thrown(vec3 c,vec4 a,vec4 b,float tint){
    vec3 soot=mix(vec3(.071,.022,.081),vec3(.319,.018,.079),tint);
    c=mix(c,b.rgb*vec3(.481,.369,.378)+soot*.7,b.a);
    c=mix(c,a.rgb*vec3(.294,.187,.246)+soot,a.a);
    c+=vec3(.851,.61,.574)*a.a*ss(.346,.852,dot(a.rgb,vec3(.28,.53,.19)));
    return c;
}
vec3 impact(vec4 a,vec4 b){
    float t=f-2304.;
    vec2 v=radial(.502,.538);
    float r=length(v);
    float angle=atan(v.y,v.x);
    float rise=rmp(2304.,2318.);
    float radius=.254+.494*rise+.093*rmp(2306.,2311.);
    vec4 n=air(v*1.34+.033*t);
    float fuzz=r-radius+.032*(n.r-.5);
    vec3 c=night(p,.93,.778)*vec3(1.149,.436,.29)+vec3(.152,.034,.006);
    c=mix(c,vec3(.912,.451,.039)+vec3(.207,.584,.156)*n.r,1.-ss(-.02,.015,fuzz));
    c+=vec3(1.,.632,.404)*bloom(fuzz,.052)*(.114+.691*rmp(2306.,2309.));
    c+=vec3(.961,.351,.135)*bloom(fuzz,.171)*beat(2304.,2309.,2313.,2318.);
    c+=vec3(.283,.287,.031)*glow(v,.398)*n.g;
    vec4 streak=air(vec2(angle*.318+.502,r*.743-.095*t));
    float leaf=ss(.629,.877,streak.g)*ss(.059,.344,r)*rmp(2304.,2307.);
    c=mix(c,vec3(.134,.032,.014),leaf*.915);
    float warm=beat(2304.,2306.,2311.,2317.);
    float far=1.-ss(-.045,.113,fuzz);
    float ring=bloom(fuzz-.018,.093)*warm;
    float cloud=ss(.13,.41,n.g)*bloom(p.y-.434,.204)*far;
    c=mix(c,vec3(.984,.846,.912),.886*cloud*warm);
    c=mix(c,vec3(1.,.379,.326),.643*ring);
    c+=vec3(.335,.253,.151)*ring;
    vec3 flaring=mix(vec3(.993,.623,.052),vec3(1.,.836,.442),ss(.056,.467,r+.144*n.r));
    c=mix(c,flaring,.574*far*rmp(2313.,2318.));
    return thrown(c,a,b,.704);

}
vec3 fireball(vec4 a,vec4 b){
    bool early=f<2279.;
    float t=early?f-2257.:f-2323.;
    float run=early?0.:rmp(2323.,2418.);
    vec2 v=radial(.518,.548);
    float r=length(v);
    float angle=atan(v.y,v.x);
    float width=.061+.138*rmp(2323.,2364.)+.06*run;
    float t2=t*.0117;
    vec2 line=vec2(v.x*.92-t2*.22,v.y*.72-t2*.41);
    vec4 n=air(line);
    vec4 n2=air(line*2.52+vec2(t2*.42,n.r*.129));
    float swirl=.5+.5*sin(angle*3.-r*13.4+n.g+.194*t);
    vec3 c=woods(p);
    c*=vec3(.819,.431,.281);
    float edge=ss(.247,.54,p.y+n.r*.194);
    vec3 sky=vec3(.753,.337,.127)+vec3(.286,.378,.189)*(.47*n.r+.557*swirl);
    c=mix(sky,c+vec3(.189,.039,.007),edge);
    if(early){
        float pulse=rmp(2257.,2276.);
        vec2 q=radial(.513,.644);
        q.y*=1.369;
        float d=length(q)+.128*(n2.r-.51);
        c+=vec3(.896,.609,.439)*bloom(d-.092-.428*pulse,.107)*(.619+.561*n.g);
        c+=vec3(.938,.813,.579)*glow(q,.166+.274*pulse);
        c=thrown(c,a,b,.061);
        return c+vec3(.244,.161,.125)*glow(q,.154)*pulse;
    }
    float swell=ss(2325.,2396.,f);
    float size=.127+.382*swell+.047*run;
    vec2 ground=radial(.503,.684+.093*run);
    vec3 fire=blastCap(vec2(.503,.684+.093*run),size,t*.683);
    float m=sat(fire.r*1.047);
    vec3 lava=clamp(fire*vec3(.809,.41,.267),0.,1.)+vec3(.069,.009,.012);
    lava+=vec3(.794,.379,.074)*ss(.527,.759,n2.r)*glow(ground,.47);
    c=mix(c,lava,m);
    vec2 q=ground;
    q.y*=1.09;
    float bubble=length(q)+.075*(n.r-.421)-size;
    float lid=1.-ss(.027,.18,q.y);
    float glowCore=bloom(bubble,.039+width*.236)*lid;
    c+=vec3(.886,.618,.392)*glowCore*(.616+.659*n2.g);
    c+=vec3(.823,.528,.331)*glow(v-vec2(.166,-.096),.123)*swell;
    // Layers of rolling dust obscure the bottom half before the distant ridge bleaches out.
    float soot=ss(-.124,.125,ground.y+.151*(n.r-.5)+.064*sin(angle*9.+.16*t+4.1*r));
    float haloFront=length(ground*vec2(1.,2.116))+.197*(n2.r-.5);
    float front=bloom(haloFront-(.179+t*.0091),.166);
    float factor=sat((soot+.67*front)*(.576+n.r))*(1.-.754*ss(.03,.209,-ground.y));
    vec3 smoke=mix(vec3(.193,.084,.058),vec3(.793,.548,.384),ss(.18,.739,.66*n.r+.331*n2.g));
    smoke+=vec3(.57,.433,.324)*front;
    c=mix(c,smoke,factor*.817);
    c+=vec3(.914,.758,.615)*bloom(r,.344+.323*run)*.217;
    c=thrown(c,a,b,.117);
    float white=ss(2370.,2451.,f);
    float band=ss(.047,.674,abs(v.x))*.42+(1.-ss(.097,.538,v.y))*.25;
    vec3 hotHaze=vec3(1.,.891,.796)+vec3(.091,.178,.234)*(n.r-.335);
    float exposure=sat(.495*white+.381*Plate.a+.134*run*band);
    c+=vec3(.958,.859,.742)*ss(.228,.818,run)*(.651-.35*ss(.04,.43,ground.y))*
        (.314+.437*ss(-.11,.025,bubble));
    // As it clears the tree line the incandescent core breaks into two tongues of
    // flame and a broad rolling shelf of ash hides the lower edge.
    float calm=rmp(2358.,2384.);
    float curling=.044*sin(5.*angle+1.931+9.7*r+t*.015)+.038*(n.r-.5);
    float shelf=ss(-.196,.179,ground.y+.11+curling);
    vec3 smokeLow=mix(vec3(.288,.124,.071),vec3(.879,.593,.402),ss(.24,.88,n.r));
    smokeLow+=vec3(.401,.288,.226)*bloom(ground.y+.124+curling,.163);
    vec3 canopy=mix(vec3(.802,.288,.176),vec3(.998,.778,.634),ss(-.311,.065,bubble+curling));
    canopy+=vec3(.351,.329,.241)*bloom(bubble+.061+curling,.11);
    canopy+=vec3(.275,.193,.167)*glow(ground-vec2(.153,-.306),.194);
    c=mix(c,mix(canopy,smokeLow,shelf),(.581+.18*shelf)*calm);
    c=mix(c,hotHaze,exposure);
    c+=vec3(.213,.228,.245)*white*calm*(1.-shelf*.65);
    c+=vec3(.972,.911,.876)*(.059*run+.126*Plate.a)*(1.-ss(.384,1.,p.y));
    return c;
}

vec3 flood(vec4 a,vec4 b){
    float t=f-2447.;
    vec2 d=rot(.138)*radial(.487,.446);
    vec2 q=vec2(d.x*.777+.54,d.y+.381);
    vec3 c=painting(Sampler3,q).rgb*vec3(.811,.569,.703);
    float grain=air(d*.776+.31).r;
    vec4 trees=painting(Sampler4,vec2(.552*q.x+.038,q.y*1.33+.022));
    vec3 purple=mix(vec3(.159,.057,.183),vec3(.704,.317,.264),ss(-.441,.219,d.y+.281*grain));
    c=mix(c,purple,(1.-ss(-.249,.011,d.y+.072*sin(14.*q.x)))*.682);
    c=mix(c,trees.rgb*.483,trees.a*ss(-.179,.094,d.y));
    c=mix(c,painting(Sampler6,q).rgb*vec3(.44,.462,.311),ss(.006,.019,d.y));
    float expansion=rmp(2469.,2491.);
    float warm=rmp(2470.,2478.);
    float advance=.003+.429*pow(expansion,2.143);
    c+=vec3(.896,.248,.016)*warm*bloom(d.y-advance,.026+advance*.147);
    c+=vec3(.978,.631,.015)*warm*bloom(d.y-advance,.009+advance*.124);
    c+=vec3(.521,.167,.032)*warm*bloom(d.y-advance,.117);
    float time=f-2472.;
    float edgeHill=ss(-.014,.012,-d.x*.125-d.y+.04);
    vec2 leftRock=(d+vec2(.516,.087))*vec2(1.45,1.016);
    vec2 twinRock=(d+vec2(-.126,.032))*vec2(2.44,1.);
    float peak=min(length(leftRock)-.167,length(twinRock)-.208)+.044*(grain-.623);
    float hill=1.-ss(-.01,.013,peak);
    c=mix(c,vec3(.112,.079,.137)+vec3(.269,.204,.211)*grain,edgeHill*hill);
    c+=vec3(.118,.092,.12)*bloom(peak,.017)*edgeHill;
    if(f>=2471.){
        float fill=0.,lit=0.;
        for(int j=0;j<9;j++){
            float k=float(j),dx=k*.174-.647;
            float coast=ss(-1.,1.04,time-abs(dx)*7.1);
            vec2 p0=d-vec2(dx,.047+.01*time+.031*sin(k*31.13));
            p0.x+=.037*sin(k+t*.31);
            vec4 n=air(rot(k*.91)*p0*.847+vec2(.015*t,k*.173));
            float r=coast*(.018+.936*expansion)*(.634+.335*hash(k*13.57));
            vec2 vol=p0*vec2(1.12+.25*hash(k+27.),1.);
            float thick=r-length(vol)+.052*(n.r-.517)*coast;
            float smoke=ss(-.036,.047,thick);
            float light=ss(-.118,.613,thick)*.264+.248*n.g-.61*p0.y+.163*n.r;
            lit=mix(lit,light,smoke);
            fill=max(fill,smoke);
        }
        vec3 fog=mix(vec3(.671,.202,.048),vec3(1.,.771,.404),ss(.133,.737,lit));
        c=mix(c,fog,fill*.955);
        c+=vec3(.661,.335,.128)*bloom(d.y-advance,.061)*ss(.132,.913,grain)*(.47+.53*expansion);
    }
    return thrown(c,a,b,.036);
}
vec3 lastWave(vec4 a,vec4 b){
    float t=f-2524.;
    if(f<2554.){
        vec2 v=radial(.429,.496);
        vec2 q=rot(.183*t)*v;
        vec4 n=air(q*.56+.164);
        float fill=.296*fog(v*2.1+.037*f)+.53*n.r+.184*fog(v*3.7+.117);
        vec3 c=mix(vec3(.576,.102,.016),vec3(1.,.467,.007),ss(.194,.651,fill));
        c+=vec3(.424,.248,.014)*ss(.46,.761,fill);
        c+=vec3(.491,.327,.092)*ss(.685,.849,n.b);
        c=mix(c,woods(p)*.634,ss(.586,.806,length(v)+.171*(n.r-.63)));
        c=thrown(c,a,b,.85);
        c+=vec3(.283,.104,.016)*(1.-a.a)*b.a;
        return c;
    }
    vec3 c=night(p+vec2(.004*t,.028*sin(.417*t)),.574,.843)*vec3(.918,.684,.816);
    c+=vec3(.276,.125,.081)*(1.-ss(.12,.78,p.y));
    c=over(c,vec4(b.rgb*vec3(.864,.843,.927),b.a));
    float t2=f<2572.?f-2557.:f-2572.;
    float run=ss(.0,7.,t2);
    float front=.971-.229*run+.374*(p.x-.273)*(p.x-.273);
    float aura=ss(-2.,1.,t2)*(1.-ss(5.,14.,t2));
    vec4 n=air(vec2(p.x*.62-.09*t2,p.y*1.317-.05*t2));
    float band=p.y-front+.045*(n.r-.497);
    c+=vec3(.993,.334,.013)*bloom(band,.069)*aura;
    c+=vec3(.977,.531,.051)*bloom(band,.018)*aura;
    c=over(c,vec4(a.rgb*vec3(.741,.698,.882)+vec3(.041,.018,.035),a.a));
    c=smother(c,.348*rmp(2557.,2567.),-.041*t2);
    c+=vec3(.782,.364,.078)*(.533*glow(radial(.359,.667),.443)*aura+.181*rmp(2557.,2567.))*n.r;
    c+=vec3(.964,.652,.093)*bloom(band,.033)*(.12+.62*aura)*(.273+.51*n.b);
    return c;
}

void main(){
    f=Frame;
    px=1./Viewport;
    p=vec2(.5+(uv.x-.5)*Viewport.x/(Viewport.y*gate),1.-uv.y);
    vec4 a=person(Sampler0,uv);
    vec4 b=person(Sampler1,uv);
    vec3 c;
    if(f<293.)c=woodFight(a,b);
    else if(f<578.)c=throughLines(a,b);
    else if(f<668.)c=palms(a,b);
    else if(f<950.)c=airReversal(a,b);
    else if(f<985.)c=flipSlash(a);
    else if(f<1053.)c=airReversal(a,b);
    else if(f<1082.)c=whirl(a,b);
    else if(f<1262.)c=warning(a,b);
    else if(f<1342.)c=emberRanks(a,b);
    else if(f<1442.)c=highTrail();
    else if(f<1520.)c=fireEye();
    else if(f<1556.)c=fall(a,b);
    else if(f<1848.)c=inGale(a,b);
    else if(f<1902.)c=somersault(a,b);
    else if(f<1962.)c=ward();
    else if(f<2008.)c=inGale(a,b);
    else if(f<2025.)c=shieldFace(a);
    else if(f<2209.)c=downstroke(a,b);
    else if(f<2257.)c=strike(a,b);
    else if(f<2279.)c=fireball(a,b);
    else if(f<2304.)c=fistOrbit(a,b);
    else if(f<2323.)c=impact(a,b);
    else if(f<2447.)c=fireball(a,b);
    else if(f<2524.)c=flood(a,b);
    else c=lastWave(a,b);
    // The same monotone response as white_grade.py. Clipping before the grade
    // keeps the bloom from turning into a black core on overexposed shots.
    c=clamp(c,0.,1.);
    c+=Grade*(.083+3.668*c*(1.-c));
    fragColor=vec4(clamp(c,0.,1.),1.);
}
