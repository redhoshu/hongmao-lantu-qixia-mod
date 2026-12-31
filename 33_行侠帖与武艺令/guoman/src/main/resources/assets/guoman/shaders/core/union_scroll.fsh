#version 150
// A 30:17 aperture, five consecutive encounters and six inset windows. The only animated images sampled here are two live, skinned render targets.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler3; // near pines
uniform sampler2D Sampler4; // shale
uniform sampler2D Sampler5; // peak
uniform sampler2D Sampler6; // seamless detail
uniform vec2 Viewport;
uniform sampler2D Sampler8,Sampler9,Sampler10,Sampler11;
uniform vec4 Motion,Cyan,Hands,Pair,Crossing,Cloud,Accent,Shield,Swipe,Cast;
uniform vec3 Lamp0,Lamp1,Lamp2,Lamp3,Lamp4,Lamp5,Lamp6,Lamp7,Lamp8;
uniform float Frame;
uniform float Power;

uniform vec4 ScrollStops,ScrollBalance;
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
vec2 metric(vec2 v){return v*vec2(1.764705882,1.);}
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
    if(seat==3)return vec3(.26,.5,1.);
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
    if((f>=95.&&f<314.)||f>4290.)light+=mix(tint,SNOW,.52)*star(spark,.151)*sin(PI*j);
    return strength*(light+mix(tint,SNOW,.46)*star(a-d,size*6.)*gleam);
}
vec3 swords(float power,float w){
    return glint(Sword0,0,power,w)+glint(Sword1,1,power,w)+glint(Sword2,2,power,w)
         +glint(Sword3,3,power,w)+glint(Sword4,4,power,w)+glint(Sword5,5,power,w)+glint(Sword6,6,power,w);
}

const vec3 PINK=vec3(1.,.19,.55);
const vec3 CELESTE=vec3(.1,.91,1.);
const vec3 FIRE=vec3(1.,.205,.044);
const vec3 AZURE=vec3(.21,.37,1.);
const vec3 PLUM=vec3(.617,.21,1.);
const vec3 MARIGOLD=vec3(1.,.84,.118);
const vec2 RATIO=vec2(1.764705882,1.);
vec3 key;
float noiseA;
float hasBodies;
bool during(float start,float stop){return f>=start&&f<stop;}
vec3 lanterns(){
    vec2 a=clamp(q*3.-.5,0.,2.);
    vec2 b=clamp(a-1.,0.,1.);
    vec3 top=mix(mix(Lamp0,Lamp1,sat(a.x)),Lamp2,b.x);
    vec3 center=mix(mix(Lamp3,Lamp4,sat(a.x)),Lamp5,b.x);
    vec3 foot=mix(mix(Lamp6,Lamp7,sat(a.x)),Lamp8,b.x);
    return mix(mix(top,center,sat(a.y)),foot,b.y);
}
vec2 atlas(int i,vec2 pos){
    return .5*(vec2(float(i%2),float(i/2))+clamp(pos,.0019,.9981));
}
vec3 night(int i,vec2 pos){return texture(Sampler8,atlas(i,pos)).rgb;}
vec3 gorge(int i,vec2 pos){return texture(Sampler10,atlas(i,pos)).rgb;}
vec3 weather(int i,vec2 pos){return texture(Sampler11,atlas(i,pos)).rgb;}
vec3 streamers(vec2 pos,vec3 tint,float angle,float scale){
    vec2 a=turn(angle)*pos;
    float g=stroke(vec2(.214*a.x-.033*f,scale*a.y));
    return (.26+g*1.06)*tint+SNOW*.174*smoothstep(.48,.95,g);
}
vec3 beam(vec2 a,vec2 b,float r,vec3 hue,float flicker){
    vec2 d=metric(b-a);
    float len=max(length(d),.001);
    vec2 slope=d/len;
    vec2 u=metric(q-a);
    float x=dot(slope,u);
    float y=dot(slope,vec2(u.y,-u.x));
    // Arcing strands, tight white centre and the bloom of the surrounding air.
    float w=max(r,.0022)*(.94+.067*sin(.421*f)+.12*noiseA);
    float fil=.95+.3*fb2(vec2(y*2.,x-.031*f));
    float warp=.53*sin(x*23.-f*.46)+.27*sin(x*9.+f*.31);
    float dist=length(vec2(max(max(-x,x-len),0.),y));
    float r1=length(vec2(max(max(-x,x-len),0.),y-w*warp*1.2));
    vec3 stroke1=hue*(.383*bump(dist,3.44*w)+.191*bump(dist,8.6*w))*fil
        +mix(hue,SNOW,.39)*.775*bump(dist,1.21*w)+SNOW*.719*bump(dist,.53*w);
    return stroke1+flicker*mix(hue,SNOW,.5)*.589*bump(r1,.103*w+.0013)*bump(dist,w*2.);
}
vec3 wind(vec2 d,float r,float k,vec3 hue,float squeeze,float tilt){
    if(k<.001||r<.0001)return vec3(0.);
    d=turn(tilt)*d;d.y/=squeeze;
    float angle=atan(d.y,d.x+.00001);
    float rr=length(d);
    float sp=(.37+.63*fb2(vec2(angle/PI+f*.007,rr*.9)));
    float m=(rr-r+sp*.003)/max(.007,min(.032,r*.093));
    float wake=exp(-abs(m)*.63)*sp;
    return k*(hue*(wake*.875+.187*exp(-abs(m)*.16)+.422*bump(m+2.3,.49)*sp)
        +mix(hue,SNOW,.674)*(bump(m,.26)*.9+.84*wake*sp));
}
vec3 glimmer(vec2 pos,float size,vec3 col,float k){
    if(size<.001||k<.001)return vec3(0.);
    vec2 v=metric(q-pos);
    float z=length(v)/size;
    float a=atan(v.y,v.x+.00001);
    float t=fb2(vec2(a*1.591549+.0008*f,.155*z+.0035*f));
    float m=.47+.64*fb(vec2(a*1.273+.004*f,z*.23-.081*f));
    float rays=(.12+t*t*t)*bump(z,.82)*m;
    vec3 edgeColor=mix(col,SNOW,.42);
    return k*(col*(.591*bump(z,.66)+.672*bump(z,.31)+rays)
         +edgeColor*(.356*star(v,size*1.48)+.37*streak(v,13.,5./size))
         +SNOW*(.915*bump(z,.218)+.56*star(turn(.005*f)*v,size*.63)));
}
vec3 swirl(vec2 center,vec3 c,float radius,float angle){
    vec2 d=metric(q-center);
    float l=length(d);
    float a=atan(d.y,d.x+.00001);
    float t=fract((a+angle*.01745329)/6.2831853);
    float r=radius*(.91-.512*t);
    float w=max(.003,r*.079);
    return (1.-t)*(c*(.23*bump(l-r,w*3.4)+.57*bump(l-r,w))
         +mix(c,SNOW,.477)*(.87*bump(l-r,w*.355)+.69*bump(l-r-.03,w*.156)));
}
vec3 aura(vec2 center,float size,vec3 c){
    if(center.x< -1.5||size<=.001)return vec3(0.);
    vec2 a=metric(q-center)/size;
    float z=length(a);
    float r=fb(turn(.091*f)*a*.7+.3);
    return c*(bump(z-.79+.236*(r-.475),.31)*.5+.299*bump(z,.884));
}
vec3 sphere(vec4 orb,vec3 cold,vec3 warm,float mask){
    if(orb.z<.003||orb.w<.001)return vec3(0.);
    vec2 a=metric(q-orb.xy)/orb.z;
    float l=length(a),an=atan(a.y,a.x+.00001);
    float n=fb(vec2(1.114*an+.031*f,.583*l-.037*f));
    float h=fb2(a*.587+vec2(.013*f,.043*f)+n*.246);
    float hot=.566*n+.434*h;
    float dst=l-1.+.137*(hot-.5);
    float band=.39*bump(dst,.65)+.34*bump(dst,.26)+.92*bump(dst,.089);
    float fill=(.25+.84*hot)*(1.-smoothstep(.42,1.28,l));
    vec3 rim=mix(cold,warm,sat(1.76*hot-.38));
    return orb.w*(rim*band*(.38+hot)+cold*fill*(1.-.711*mask)
         +warm*bump(l-.633,.263)*(.16+hot*hot)*(.94-.623*mask)
         +mix(warm,SNOW,.17)*bump(dst,.016)*(.59+.27*h));
}
vec3 wallRay(vec2 center,float size,vec3 cold,vec3 warm,float intensity){
    vec2 delta=metric(q-center)/max(.01,size);
    float r=length(delta),a=atan(delta.y,delta.x+.0001);
    float side=fb(vec2(a*.63662+.12,r*.18-f*.0351));
    float shine=bump(r,.831)*(.357+side*side*1.315);
    return intensity*(mix(cold,warm,side)*shine+.203*warm*bump(r,1.87));
}
// Cloud apertures follow the camera, not a fixed fade between two cards.
vec3 omen(int place){
    float first=place==0?713.:place==1?1690.:3114.;
    float reveal=place==0?808.:place==1?1751.:3201.;
    float last=place==0?893.:place==1?1847.:3290.;
    float enter=ramp(first,first+(place==0?37.:48.)),dolly=ramp(reveal-12.,reveal+11.),read=ramp(reveal+3.,last-8.);
    vec2 center=place==0?vec2(.5,.677):place==1?vec2(.576,.726):vec2(.466,.393);
    float zoom=(place==0?1.08:1.13)-.147*enter-.614*dolly-.143*read;
    vec2 p0=place==2?turn(.173*(1.-dolly))*p:p;
    vec2 a=mix(vec2(.5,place==0?.683:.496),center,.036*enter+.964*dolly)+p0/RATIO*zoom;
    vec3 scene=texture(Sampler9,atlas(place,a)).rgb;
    float open=enter*(1.-ramp(last+1.,last+39.));
    float cloud=brokenCloud(2.13*p+vec2(.02*f,.004*f));
    float fog=smoothstep(.45*open,.82*open+.257,length(p*vec2(.63,.98))+.48*cloud-.128);
    if(place==0)fog=max(fog,smoothstep(.298,.93,q.y+.13*cloud)*.87);
    vec3 tint=place==0?vec3(.98,.863,.977):place==1?vec3(1.,.76,.61):vec3(.973,.817,.934);
    vec2 ray=p-vec2(place==1?.091:0.,place==0?.049:-.121);
    float b=atan(ray.y,ray.x+.001);
    float filament=.73+.186*sin(43.*b-.04*f)+.175*sin(76.*b+.055*f);
    if(place!=0)scene+=filament*vec3(.26,.171,.028)*(.15+smoothstep(.05,.48,abs(ray.x)));
    if(place==2&&f<3165.){
        // Break through ivory backlit cloud directly into the tilted mountain gate.
        float pull=ramp(3119.,3158.);
        float plume=brokenCloud(p*1.63+vec2(-.0071*f,.0074*f));
        float grey=smoothstep(.342,.735,plume+.176*p.y);
        vec3 billow=mix(vec3(.204,.238,.371),vec3(.845,.793,.92),grey);
        float axis=q.x-.429-.031*p.y;
        billow+=vec3(.411,.469,.684)*bump(axis,.081)+SNOW*.836*edge(axis,.018);
        billow+=vec3(.983,.788,.452)*bump(q.y-.817-.148*cloud,.121);
        float mask=smoothstep(.138,.734,plume+.29*(.62-q.y)+pull*1.346-.68);
        return mix(billow,mix(scene,billow,.688*smoothstep(.678,.968,q.y)),mask);
    }
    float scale=place==1?.258+.033*read:place==0?.509+.214*read:.283+.146*read;
    vec2 sign=(q-.5)*vec2(scale,scale*3.84)+vec2(.5,.5);
    sign.x+=place==1?-.139+.309*read:place==2?-.14+.24*read:-.153*(1.-read);
    vec2 panel=vec2(sign.x,(float(place)*132.+clamp(sign.y,0.,1.)*131.)/544.);
    vec3 plaque=texture(Sampler9,atlas(3,panel)).rgb;
    float border=smoothstep(0.,.017,min(sign.y,1.-sign.y));
    vec3 line=vec3(1.,.56,.03)*bump(abs(sign.y-.5)-.472,.027);
    plaque+=line+wallRay(vec2(.16+.65*read,.5),.27,SUN,SNOW,.35);
    scene=mix(mix(scene,vec3(.633,.37,.226)*.58+scene*.42,dolly*.66),plaque,dolly*border);
    scene=mix(scene,tint*(.871+.24*cloud),sat(.686*fog+.72*(1.-open)-.381*dolly));
    if(place==2&&f>=3288.){
        // The last character on the sign is lost behind a blue bank within 16 exposures.
        float close=ramp(3288.,3306.);
        float shelf=brokenCloud(vec2(1.47,2.61)*p+vec2(.008*f,.0007*f));
        float shade=brokenCloud(2.43*p-vec2(.011*f,.002*f));
        float cloudTop=smoothstep(.29,.78,.62*shelf+.38*shade-.43*p.y);
        vec3 storm=mix(vec3(.052,.149,.259),vec3(.321,.448,.572),cloudTop);
        storm+=vec3(.034,.042,.061)*shade;
        float flash=span(3298.,3302.,3304.,3309.);
        storm+=flash*vec3(.723,.712,1.)*bump(length((q-vec2(.342,.334))*vec2(1.889,1.)),.163);
        return mix(scene,storm,smoothstep(.03,.448,close+.48*(shelf-.52)+.3*(q.y-.51)));
    }
    return scene+SNOW*.25*(1.-open);
}

vec3 chamber(vec2 a){
    if(during(713.,893.))return omen(0);
    if(during(893.,925.)||during(1212.,1305.)){
        vec3 wood=night(2,.5+turn(.38)*(a-.5)*vec2(.41,.714));
        return wood*vec3(.792,.314,.256)+FIRE*(.26+.29*fb(a*1.2+vec2(0.,.026*f)));
    }
    if(during(462.,497.)||during(983.,1072.)){
        float z=f<497.?1.17-.93*ramp(466.,497.):1.2-.41*ramp(985.,1014.)+.454*ramp(1036.,1071.);
        vec3 water=night(2,.5+vec2(.076,0.)+turn(f<497.?0.:-.231)*(q-.5)*z);
        return (f>=983.)?water*vec3(.633,.219,.228)+vec3(.015,.01,.064):water;
    }
    if(during(314.,347.))return night(0,a*vec2(.787,.881)+vec2(.01,.21));
    if(during(424.,437.))return vec3(.91,.441,.25)+.069*noiseA;
    if(during(437.,462.)||during(372.,396.)){
        vec3 col=night(1,vec2(.003,.291)+vec2(.35,.41)*a);
        return mix(col,vec3(.018,.047,.29),ramp(385.,400.)*.586);
    }
    if(f<497.){
        int id=(f<156.||during(314.,347.))?0:1;
        return night(id,a);
    }
    if(during(1072.,1212.)||f>=1305.){
        vec3 blurs=streamers(p,mix(vec3(.074,.143,.449),vec3(.435,.286,.053),noiseA),.073,.78);
        return blurs+vec3(.15,.22,.43)*stroke(vec2(.257*q.x+.077*f,q.y*1.347))
            +FIRE*bump(q.y-.833,.44)*(.18+.4*fb(p+.011*f));
    }
    if(during(636.,661.)){
        vec2 moon=metric(q-vec2(.865,.083));
        float l=length(moon);
        return night(3,a)+vec3(.796,.721,1.)*(.696*bump(l,.163)+.493*edge(l,.137)+.131*noiseA*bump(l,.265));
    }
    if(f>=661.&&f<713.){
        float blend=ramp(679.,693.);
        return night(3,q)*.725+vec3(.047,.158,.37)*brokenCloud(p*.81+vec2(0.,f*.024))+
            vec3(.54,.087,.561)*blend*q.y;
    }
    return night(3,vec2(q.x+Cast.z,.052+.39*q.y+.018*cos(f*.046)))*(.653+.331*ramp(532.,580.));
}
vec3 waterfall(){
    float drop=ramp(4696.,4766.);
    vec2 a=vec2(q.x*.91+.045,q.y*.538+.462*drop);
    float n=stroke(vec2(.19*q.y-.041*f,q.x*.68));
    float streak=fb2(vec2(2.*q.x,q.y*.067-f*.019));
    return weather(0,a)*.883+SNOW*(n*.147+.062*streak)*bump(q.x-.54,.35)
        +vec3(.11,.14,.197)*bump(q.y-.78+noiseA*.24,.296);
}
vec3 revealSword(bool bamboo){
    float rise=bamboo?.724+.092*ramp(6046.,6113.):.67*ramp(4760.,4788.)+.33*ramp(4788.,4857.);
    vec2 a=(q-.5)*vec2(.946,.791)+vec2(.486,.32+.218*rise);
    float h=fb(vec2(q.x*.919,q.y*1.13+.013*f));
    float n=fb2(vec2(q.x*.53,q.y*3.1+.02*f));
    if(!bamboo)a.x+=.013*(n-.5);
    if(bamboo)a.y-=.043;
    vec3 backdrop=weather(bamboo?2:1,a)*(bamboo?vec3(.814,.771,.845):vec3(.868,1.,1.));
    float line=q.x-(bamboo?.585:.615)+.005*(n-.5);
    float shaft=bump(line,.029)*.593+bump(line,.098)*.366;
    backdrop+=vec3(.61,.814,1.)*shaft*(.841+.374*h);
    if(!bamboo)for(int j=0;j<8;j++){
        float s=float(j);
        vec2 bubble=vec2(fract(.83114*s+.03*sin(.072*f+s)),1.-fract(.213*s+.0057*f));
        vec2 d=metric(q-bubble);float l=length(d);float r=.016+.037*rnd(vec2(s,2.));
        backdrop+=vec3(.33,.99,1.)*(.31*bump(l-r,.0027)+.53*bump(length(d-.55*r),r*.31));
    }
    if(bamboo)backdrop*=1.-.248*ramp(6114.,6158.);
    return backdrop;
}
vec3 terrain(){
    vec2 a=.5+(q-.5)*.95+Cast.zw*.31+clamp(Motion.xy,-.048,.048)*.64;
    a.x=1.-abs(mod(a.x,2.)-1.);
    if(f<1318.)return chamber(a);
    if(during(1690.,1847.))return omen(1);
    if(during(3114.,3336.))return omen(2);
    if(during(4696.,4760.))return waterfall();
    if(during(4760.,4867.))return revealSword(false);
    if(f>=6046.)return revealSword(true);
    if(f<2504.){
        if(f>=1650.&&f<1690.)return mix(weather(3,vec2(a.x,1.-a.y)*.811),vec3(.243,.534,.819),.429);
        if(f<1463.||during(2069.,2203.)||f>=2408.){
            vec2 c=vec2(.112,.165)+.724*turn(-.066)*a;
            vec3 rock=texture(Sampler5,clamp(c,.004,.994)).rgb*vec3(.54,.72,1.08);
            return mix(rock,gorge(0,a),.225)+.034*AZURE;
        }
        if(during(1463.,1690.)||during(1887.,2005.)){
            vec3 sky=weather(3,a);
            if(f<1690.)return sky*.45+vec3(.017,.153,.299)*(.64+.74*noiseA);
            vec4 bush=texture(Sampler3,vec2(a.x,clamp(a.y-.473,.005,.994)));
            float floor=smoothstep(.775,.897,a.y+.112*noiseA);
            return mix(mix(sky,gorge(0,a)*.46,floor),bush.rgb*.66,bush.a);
        }
        return gorge(0,a);
    }
    if(f<4290.){
        if(during(2651.,3094.)){
            vec3 sky=mix(vec3(.005,.484,.969),vec3(.212,.807,.971),q.y);
            float billow=smoothstep(.48,.826,brokenCloud(a*1.24)+.159*q.y);
            return mix(sky,SNOW,billow*.268);
        }
        if(f<2651.)return gorge(1,a);
        if(f<3114.)return mix(weather(3,a),vec3(.206,.606,.933),.364);
        if(during(4171.,4244.)){
            vec3 valley=texture(Sampler5,clamp(a,.005,.995)).rgb;
            return mix(valley,gorge(1,a)*.65,.24)*vec3(1.,.721,.677);
        }
        if(during(3551.,3566.)||during(3604.,3653.)){
            vec2 stone=.5+turn(-.31)*p*.53;
            return texture(Sampler4,clamp(stone,.004,.996)).rgb*.855+vec3(.123,.105,.045);
        }
        if(during(3859.,3903.)||during(4058.,4089.))
            return streamers(p,vec3(.098,.487,.86),.778,.56)+.161;
        vec3 b=gorge(1,a)*vec3(.563,.563,.674);
        float crown=smoothstep(.039,.21,a.y*a.y+.118*noiseA);
        return mix(weather(3,a*.761)*.86,b,.27+.73*crown);
    }
    if(f<5726.){
        if(during(4378.,4410.)){
            vec2 pt=vec2(p.x,p.y*.62)+vec2(-.006*(f-4378.),.021);
            float c=brokenCloud(pt*1.8);
            float cloud=smoothstep(.34,.95,c+.462*bump(pt.x,.417)-.1+.079*cos(9.*pt.x+4.*pt.y));
            return mix(vec3(.035,.038,.119),vec3(.99,.904,.736)*(.631+.372*c),cloud);
        }
        if(during(4410.,4439.)){
            float terrain=fb(vec2(.196*q.x+.021*f,.43*q.y));
            return streamers(p,mix(vec3(.117,.12,.036),vec3(.473,.326,.029),terrain),-.061,.426);
        }
        if(during(4479.,4501.)||during(4517.,4549.)){
            vec2 c=.5+turn(-.191)*(q-.5);
            vec3 rock=texture(Sampler5,clamp(c,.003,.997)).rgb;
            float vegetation=1.-smoothstep(.25,.479,length(p*vec2(.76,1.)));
            return mix(rock*vec3(.416,.716,.244),vec3(.91,.31,.074),vegetation);
        }
        if(during(4679.,4696.))return mix(vec3(.011,.354,.777),vec3(.077,.551,.887),noiseA);
        if(during(4439.,4479.)){
            vec3 tint=f<4459.?vec3(.019,.251,.32):vec3(.049,.026,.256);
            return mix(tint,weather(3,a)+vec3(.081,.104,.097),.38+.42*noiseA);
        }
        if(during(4439.,4655.))return weather(3,a)*.831+vec3(.034,.073,.207);
        if(during(5152.,5173.)||during(5505.,5545.)||during(5720.,5726.)){
            vec3 color=mix(vec3(.24,.233,.264),vec3(.937,.452,.238),.09+.891*smoothstep(.12,1.,q.y));
            return color*(.829+.337*brokenCloud(p*.8+vec2(.002*f,0.)));
        }
        if(during(4909.,4999.))return mix(gorge(3,a),vec3(.974,.612,.538),.557);
        vec3 low=gorge(3,a);
        float s=smoothstep(.16,.51,q.y+.18*noiseA);
        if(f<4439.)return mix(weather(3,a),gorge(1,a)*vec3(.76,.51,.33),.169+.551*s);
        float cloud=brokenCloud(p+vec2(.01*f,0.));
        vec3 flame=mix(vec3(.316,.163,.352),vec3(.962,.357,.206),cloud);
        return mix(flame,low,.12+.84*s);
    }
    if(during(5747.,5795.)||during(5910.,5942.)){
        bool hot=f>=5910.;
        vec2 stone=vec2(q.x*.78+.095,q.y*.4+.44);
        if(hot)stone=.5+turn(-.012*(f-5910.))*(stone-.5);
        float v=texture(Sampler5,clamp(stone,.003,.997)).g;
        float soil=sat(.55*noiseA+.47*v+.224*sin(q.y*16.));
        vec3 dirt=hot?mix(vec3(.741,.077,.009),vec3(1.,.564,.231),soil):
            mix(vec3(.383,.102,.027),vec3(.978,.66,.309),soil);
        float edge=smoothstep(.32,.51,q.y+.22*noiseA+.04*ramp(5747.,5795.));
        return hot?dirt:mix(gorge(2,a*vec2(1.,.51)+vec2(0.,.49)),dirt,edge);
    }
    float climb=during(5829.,5851.)?ramp(5829.,5851.):during(5851.,5884.)?ramp(5851.,5884.):ramp(5942.,5971.);
    vec2 sc=q*vec2(.93,2.31)+vec2(.001*f,-.58*climb);
    float haze=brokenCloud(sc);
    vec3 sun=mix(vec3(1.,.54,.064),vec3(1.,.963,.202),sat(.06+.56*q.y+.512*haze));
    if(during(5829.,5884.)||during(5942.,5971.)){
        vec3 ruby=mix(vec3(.33,.031,.44),vec3(1.,.282,.174),sat(.29*q.y+.723*haze));
        vec3 dusk=mix(sun,ruby,smoothstep(.24,.88,climb+.31*(1.-q.y)));
        float can=during(5942.,5971.)?1.-smoothstep(.21,.58,q.y-climb*.482):
                 during(5851.,5857.)?smoothstep(.51,.81,q.x+climb*2.):1.;
        return mix(gorge(2,a),dusk,can);
    }
    if(f<5971.)return gorge(2,a);
    float clouds=.51+.22*sin(11.*q.y+.4*noiseA-.016*f)+.232*haze;
    vec3 warm=mix(vec3(.836,.33,.226),vec3(.987,.661,.502),clouds);
    vec3 sky=mix(sun,warm,ramp(5997.,6016.));
    if(f<6008.)sky+=vec3(.141,.139,.095)*smoothstep(.618,.752,haze);
    if(f>=6041.)sky=mix(sky,revealSword(true),ramp(6041.,6048.));
    return sky;
}

vec3 fireAndSnow(){
    vec3 c=vec3(0.);
    if(f<314.){
        vec3 aura0=f<156.?FIRE:CELESTE;
        c+=swirl(Swipe.xy,aura0,Swipe.z,Swipe.w)*.488;
        if(during(185.,199.))c+=aura(Pair.zw,.094,CELESTE);
        if(during(95.,151.))c+=aura(Sword0.xy,.137,FIRE)*.76;
        return c;
    }
    if(f<497.){
        c+=glimmer(Crossing.xy,Crossing.z,DAWN,Crossing.w);
        c+=wind(metric(q-Cloud.xy),Cloud.z,Cloud.w,SNOW,.836,0.);
        if(Swipe.z>.001)c+=swirl(Swipe.xy,FIRE,Swipe.z,Swipe.w)*.68;
        if(during(462.,497.))c+=wallRay(vec2(.408,.614),.31,FIRE,DAWN,span(468.,474.,480.,492.)*.881);
        return c;
    }
    if(f<636.){
        vec3 col=f<594.?FIRE:CELESTE;
        if(Swipe.z>.001){
            c+=swirl(Swipe.xy,col,Swipe.z,Swipe.w)*.31;
            c+=aura(Swipe.xy,Swipe.z*.69,col)*.873*(1.-.731*hasBodies);
            c+=glimmer(Crossing.xy,Crossing.z,col,Crossing.w*.342);
        }
        return c;
    }
    if(f<893.){
        if(f<661.){
            for(int n=0;n<2;n++){
                vec4 seg=n==0?Sword0:Sword1;
                vec3 col=n==0?FIRE:ICE;
                vec2 s=metric(q-seg.zw);
                s.x*=n==0?1.:-1.;
                float dist=length(s);
                float spread=1.-ramp(653.,657.);
                col*=.511+.51*spread;
                c+=col*(.67*bump(dist,.143)+.739*bump(dist,.048)+.514*bump(dist-.069,.04));
                c+=SNOW*(.23+.38*spread)*bump(dist,.026);
                c+=col*.339*bump(s.y,.064)*bump(s.x-.128,.274)*smoothstep(-.029,.169,s.x);
                c+=mix(col,SNOW,.48)*bump(s.x-.053-.058*cos(s.y*11.),.046)*bump(s.y,.115)*.68;
            }
        }
        float light=span(660.,664.,679.,687.);
        c+=glimmer(Crossing.xy,Crossing.z,mix(ICE,LILAC,ramp(670.,679.)),Crossing.w);
        c+=wallRay(Crossing.xy,.482,mix(ICE,LILAC,ramp(670.,679.)),SNOW,light*.38)*(1.-.567*hasBodies);
        c+=wind(metric(q-Cloud.xy),Cloud.z,Cloud.w,ICE,.641,.19);
        if(Accent.w>.001)c+=beam(Accent.xy,vec2(.498,-.18),Accent.z,mix(AZURE,PLUM,ramp(686.,703.)),1.)*Accent.w;
        float blossom=span(691.,700.,707.,731.);
        if(blossom>.0){
            vec2 origin=vec2(.5,.49-.249*ramp(696.,707.));
            c+=glimmer(origin,1.13,PINK,blossom);
            c+=beam(vec2(-.19,origin.y),vec2(1.29,origin.y),.044,LILAC,1.)*blossom;
        }
        return c;
    }
    if(during(893.,925.)||f>=1072.){
        c+=sphere(Shield,FIRE,vec3(1.,.915,.049),hasBodies);
        if(Shield.w>.002){
            vec2 g=metric(q-Shield.xy)/max(Shield.z,.01);
            float r=length(g),b=atan(g.y,g.x+.0001);
            float n=fb2(vec2(b*.797+.1,r*.58-f*.049));
            float temp=fb(g*.743+vec2(n*.54,f*.063));
            vec3 hue=mix(vec3(1.,.049,.003),vec3(1.,.977,.013),sat(1.84*temp-.324));
            c+=Shield.w*hue*(.29+1.03*n*n)*bump(r-.817-.292*(n-.4),.513)*(1.-.635*hasBodies);
        }
        if(f>=1212.&&f<1305.){
            c+=beam(vec2(.476,-.13),Accent.xy,Accent.z,ICE,.87)*.606;
            c+=beam(vec2(.528,-.17),Accent.xy,Accent.z,FIRE,.9)*.52;
            c+=aura(Palms.xy,.144,MARIGOLD)+aura(Palms.zw,.144,MARIGOLD);
            c+=DAWN*(.69+noiseA)*bump(radius(Hands.xy),.342)*(.58-.32*hasBodies);
        }
        if(during(1072.,1212.)){
            float u=span(1081.,1087.,1105.,1116.);
            c+=wallRay(Crossing.xy,.631,FIRE,DAWN,u*.965);
            c+=wind(metric(q-Cloud.xy),Cloud.z,Cloud.w,SNOW,.81,-.08);
            if(f>=1116.){
                c+=beam(Focus.xy,vec2(.257,1.26),.104,FIRE,.21)*.233;
                c+=beam(Focus.zw,vec2(.707,1.24),.104,CELESTE,.21)*.237;
            }
        }
        c+=glimmer(Crossing.xy,Crossing.z,DAWN,Crossing.w);
        return c;
    }
    if(f<983.){
        c+=glimmer(Crossing.xy,Crossing.z,DAWN,Crossing.w);
        float v=bump(f-926.,4.)+bump(f-937.,4.)+bump(f-946.,3.)+bump(f-957.,6.);
        c+=glimmer(Crossing.xy,.231,ICE,.472*v);
    }else{
        if(Accent.w>.001){
            float t=f<1013.?1.:-1.;
            float sway=sin(f*.47)*.057;
            vec2 l=vec2(.249+sway,-.26),r=vec2(.744-sway,-.26);
            vec2 target=vec2(.51,Accent.y);
            c+=.69*(beam(l,target,.133,CELESTE,.169)+beam(r,target,.131,FIRE,.187))*(1.-.79*hasBodies);
            c+=.169*CELESTE*bump((p.x+.138*t),.21)+.21*FIRE*bump((p.x-.148*t),.21);
        }else if(during(1013.,1036.)){
            vec2 h=metric(q-vec2(.58,.72));
            float s=abs(abs(h.x)-.173)-.196+.283*abs(h.y);
            c+=mix(CELESTE,FIRE,smoothstep(-.079,.07,h.x))*
               (1.-smoothstep(-.06,.013,s))*smoothstep(.19,.462,q.y)*1.85;
        }
        c+=glimmer(Crossing.xy,Crossing.z,SNOW,Crossing.w*.618);
    }
    return c;
}
// A blade seen end-on is almost invisible in projection. Build a tapered lozenge from
// the two actual joints and the width of the exposed blade, never a camera-facing rectangle.
vec3 facet(vec4 s,float w,vec3 hue){
    if(s.x<-2.)return vec3(0.);
    vec2 delta=metric(s.zw-s.xy);
    float l=max(.022,length(delta));
    vec2 e=delta/l;
    vec2 d=metric(q-s.zw);
    float t=-dot(e,d)/l;
    float m=dot(e,vec2(-d.y,d.x));
    float k=1.-abs(1.-2.*sat(t));
    float r=max(.0008,w*k);
    float v=smoothstep(-.026,.016,t)*(1.-smoothstep(.99,1.03,t));
    float shape=v*edge(m,r);
    return hue*(shape*.967+.423*v*bump(m,w*.82))+
        SNOW*(.431*shape+.347*v*bump(abs(m)-r,.004));
}
vec3 storm(){
    vec3 c=vec3(0.);
    if(f<1350.)return c;
    if(during(1463.,1576.)){
        vec4 sword=f<1529.?Sword0:f<1552.?Sword1:Sword2;
        vec3 bright=f<1529.?FIRE:f<1552.?CELESTE:LILAC;
        c+=facet(sword,Cast.y*1.412,bright)*1.17;
    }
    if(f<1463.){
        if(f<1394.){
            vec2 g=Heart.xy;
            c+=wallRay(g,.586,FIRE,DAWN,ramp(1356.,1364.)*.78)*(1.-.91*hasBodies);
        }else if(f<1418.){
            c+=aura(Focus.zw,.307,ICE)*.34;
            c+=streamers(p,ICE,1.53,.483)*.267*(1.-hasBodies);
        }else{
            c+=wind(metric(q-vec2(.48,.47)),.405,.73*span(1427.,1432.,1443.,1454.),LILAC,.54,.316);
        }
    }
    if(during(1650.,1690.)){
        float mist=brokenCloud(1.773*p-vec2(0.,f*.0443));
        c+=mix(vec3(.439,.556,.799),SNOW,mist)*ramp(1660.,1673.)*.583;
    }
    if(during(1690.,1729.)){
        vec2 v=q-vec2(.562,.246);
        float ridge=abs(v.x)*1.296+.071*fb(v*1.75)+.063*sin(32.*v.x+f*.017);
        float light=bump(v.y-ridge,.037);
        c+=vec3(1.,.93,.033)*(light+.38*bump(v.y-ridge,.124))*span(1688.,1696.,1714.,1729.);
    }
    if(during(1847.,1887.)){
        float torches=0.;
        for(int i=0;i<3;i++){
            vec2 r=metric(q-vec2(.173+float(i)*.337,.728+.026*cos(f*.46+float(i))));
            r.y*=.75;
            torches+=bump(length(r),.073);
        }
        c+=vec3(1.,.523,.027)*torches*1.157*(1.-ramp(1855.,1872.));
        c+=vec3(.442,.94,.053)*ramp(1849.,1884.)*(.316+q.x*.64);
    }
    if(during(1932.,2005.)){
        vec2 d=metric(q-vec2(.518,1.123));
        float r=length(d),a=atan(d.y,d.x+.0001);
        float b=ramp(1932.,1974.);
        float cloud=fb2(vec2(a*1.59155+f*.004,r*.48+f*.0086));
        float rim=bump(r-.723-b*.458+.262*(cloud-.5),.317);
        c+=mix(AZURE,SNOW,cloud)*(.433+.57*b)*bump(r,1.49)+SNOW*rim*.647;
    }
    if(during(2005.,2046.)){
        c+=mix(CELESTE,LILAC,ramp(2018.,2034.))*.47*span(2005.,2016.,2042.,2048.);
    }
    if(during(2046.,2069.))c+=SNOW*streak(metric(q-vec2(.514,.411)),251.,.9)*.48*(1.-hasBodies);
    if(during(2069.,2203.)||during(2285.,2328.)||during(2369.,2487.)){
        float wind=brokenCloud(p*2.786+vec2(.027*f,.009*f));
        float w=.551+.274*wind;
        vec3 tint=during(2369.,2408.)?vec3(.535,.157,.729):vec3(.077,.472,.77);
        c+=tint*wind*w*(1.-.41*hasBodies);
    }
    if(during(2203.,2243.)||during(2328.,2369.)){
        vec2 joint=(Palms.xy+Palms.zw)*.5;
        c+=glimmer(joint,.127,CELESTE,.83);
        c+=wind(metric(q-joint),.064+.011*sin(f*.433),.842,CELESTE,.869,0.);
        if(f>=2336.)c+=wind(metric(q-Hands.zw),.153+.436*ramp(2338.,2352.),.698,CELESTE,1.,0.);
    }
    return c;
}
vec3 eightCorners(){
    vec3 c=vec3(0.);
    if(f<2560.){
        if(f>=2516.)c+=beam(Palms.xy,Palms.zw,.026,ICE,.23)*.466;
        c+=wind(metric(q-vec2(.501,.554)),.547,.773,CELESTE,.183,.037*sin(f*.41));
        c+=aura(Palms.xy,.159,PLUM)*.68;
    }
    if(during(2651.,2726.)){
        c+=wallRay(Crossing.xy,.738,SUN,SNOW,span(2686.,2692.,2722.,2726.)*.984)*(1.-hasBodies*.953);
        c+=wind(metric(q-vec2(.53,.31)),.241,1.-ramp(2681.,2695.),DAWN,.897,.031);
    }
    if(during(2726.,2792.)||during(2866.,2889.))
        c+=aura(Focus.zw,.201,CELESTE)*.43*(1.-hasBodies*.834);
    if(during(2792.,2840.)){
        c+=vec3(.067,.697,.209)*.217*bump(q.x-.556,.39)*ramp(2821.,2839.);
        c+=swirl(vec2(.524,.479),vec3(.062,1.,.31),.526,12.*f)*ramp(2809.,2838.);
    }
    if(during(2889.,3018.)){
        vec4 s=f<2928.?Sword2:f<2961.?Sword3:f<2988.?Sword0:Sword1;
        vec3 hue=f<2928.?LILAC:f<2961.?vec3(.361,1.,.094):f<2988.?FIRE:ICE;
        c+=facet(s,1.372*Cast.y,hue)*1.38;
    }
    if(during(3092.,3133.)){
        float t=brokenCloud(p*1.391+vec2(.0061*f,.022*f));
        c+=(.131+.769*ramp(3092.,3113.))*mix(vec3(.314,.396,.516),SNOW,t);
    }
    if(during(3336.,3510.)){
        c+=aura(Palms.xy,.16,PLUM)*.497+aura(Palms.zw,.14,PLUM)*.524;
        if(during(3405.,3462.)){
            vec2 anchor=f<3433.?(Palms.xy+Palms.zw)*.5:Shield.xy;
            c+=beam(anchor,Crossing.xy,.032,LILAC,1.)*.66;
            c+=glimmer(Crossing.xy,.187,PINK,.507);
        }
        if(f>=3462.)c+=PINK*(.356+.237*noiseA)*span(3461.,3467.,3487.,3497.);
    }
    if(during(3540.,3566.))c+=MARIGOLD*bump(q.y-.88,.231)*.431;
    if(during(3604.,3703.)){
        float r=fb2(q*1.17+vec2(0.,.011*f));
        c+=vec3(.38,.25,.053)*bump(q.y-.772,.344)*r;
        c+=vec3(.179,.231,.487)*r;
    }
    if(during(3703.,3823.)||during(3903.,3944.)||during(4089.,4150.)){
        vec2 d=metric(q-Shield.xy);
        float a=atan(d.y,d.x+.0001);
        float l=length(d);
        c+=mix(AZURE,CELESTE,noiseA)*bump(l,.436)*(.293+.293*fb2(vec2(l*.9-f*.03,a*.31831)));
        if(f>=3783.)c+=beam(vec2(.093,.953),Shield.xy,.011,CELESTE,.71)*.381;
        c+=wind(d,.526,.59,ICE,1.,.182)*(.12+.631*ramp(4092.,4124.));
    }
    if(during(3823.,3859.)||during(4003.,4058.)){
        c+=mix(PLUM,CELESTE,.43)*.417*bump(q.x-.508,.574)*(.581+noiseA);
        c+=aura(Palms.xy,.311,ICE)*.566+aura(Palms.zw,.319,ICE)*.526;
    }
    if(during(3859.,3903.)||during(4058.,4089.)){
        c+=(PINK*.341+FIRE*.561)*bump(p.y,.74)*(.931-.489*hasBodies);
        c+=SNOW*stroke(vec2(.13*p.y-f*.012,p.x))*bump(p.x,.62)*.27;
    }
    if(during(3944.,4003.)){
        float billow=fb2(.73*p+vec2(.011*f,0.));
        c+=mix(vec3(.31,.26,.26),vec3(.73,.32,.15),q.y)*(.419+.328*billow)*ramp(3949.,3982.);
    }
    if(f>=4130.){
        vec2 d=metric(q-vec2(.515,.436));
        float shock=span(4171.,4182.,4191.,4217.);
        c+=FIRE*shock*wallRay(vec2(.51,.425),.92,DAWN,SNOW,.971);
        float ash=brokenCloud(d*1.21+vec2(f*.037,0.));
        c+=vec3(.989,.071,.048)*span(4183.,4196.,4265.,4288.)*(.271+.72*ash)*(1.-.717*hasBodies);
        c+=SNOW*shock*streak(d,99.,1.69)*.524;
    }
    return c;
}
float discharge(vec2 pos,float time){
    float b=fb(pos*1.79+time);
    return (bump(pos.x-.17*b+.097,.009)+.293*bump(pos.x-.23*b+.136,.037))*bump(pos.y,.37);
}
vec3 cavalry(){
    vec3 c=vec3(0.);
    if(f<4325.){
        float dust=fb(q*.61+vec2(.037*f,.027*f));
        c+=vec3(.421,.329,.037)*bump(p.y-.46+.191*dust,.219);
    }
    if(during(4410.,4439.)){
        float u=ramp(4418.,4438.);
        float sx=.559+Cast.z-.14+.337*(q.y-.632)*(q.y-.632)-.035*noiseA;
        float dist=q.x-sx;
        c+=mix(CELESTE,SNOW,.812)*bump(dist,.027)*.567;
        c+=CELESTE*(.511*bump(dist+.064,.053)+.18*bump(dist+.124,.027)+.25*bump(dist,.219))*(1.-u);
    }
    if(during(4400.,4410.)){
        // The previous one-cel sword trace trails the turn, while the steel remains in the right hand.
        c+=beam(vec2(.733,.755),vec2(1.013,.475),.012,vec3(.793,.183,.119),.11)*.37*(1.-hasBodies);
    }
    bool plan=during(4479.,4501.)||during(4517.,4549.);
    if(plan){
        vec2 a=metric(q-vec2(.499,.472));
        c+=mix(FIRE,DAWN,noiseA)*(.19+.423*bump(length(a),.739))*(1.-.714*hasBodies);
        c+=SNOW*streak(a,39.,1.542)*.279;
        c+=wind(a,Cloud.z,.76,SNOW,1.,-.06);
    }
    if(during(4606.,4655.)){
        float veil=brokenCloud(p*.81+vec2(0.,.018*f));
        c+=vec3(.187,.464,.767)*veil*ramp(4613.,4631.);
    }
    if(during(4897.,4909.)){
        float u=span(4895.,4900.,4905.,4909.);
        c+=beam(Hands.xy+vec2(.062,-.016),Hands.xy+vec2(.143,-.127),.0087,CELESTE,.44)*u;
    }
    if(during(4909.,4999.)){
        vec3 tint=vec3(1.,.361,.176);
        c+=wallRay(vec2(.643,.386),.774,tint,SNOW,.778)*(1.-.911*hasBodies);
        vec2 vortex=metric(q-Cloud.xy);
        float charge=span(4915.,4923.,4933.,4947.);
        c+=(PINK*.79+SNOW*.413)*charge*discharge(vortex,.018*f);
        c+=LILAC*charge*.679*bump(length(vortex)-.164,.081);
        if(f>=4952.){
            vec3 spark[3]=vec3[3](vec3(.81,.55,.96),SNOW,vec3(1.,.601,.083));
            for(int i=0;i<3;i++){
                vec2 k=metric(q-vec2(.553+.342*float(i-1),.483+.069*abs(float(i-1))));
                float glow=span(4950.+float(i),4954.+float(i),4957.+float(i),4964.+float(i));
                c+=spark[i]*glow*(1.79*streak(k,45.+90.*float(i),26.)+.897*bump(length(k),.071));
            }
            c+=glimmer(vec2(.426,.498),.431,DAWN,span(4952.,4957.,4962.,4967.));
            c+=glimmer(vec2(.811,.435),.48,MARIGOLD,span(4957.,4961.,4965.,4972.));
        }
    }
    if(during(4999.,5131.)||during(5173.,5258.)||during(5433.,5485.)||during(5545.,5720.)){
        vec3 tint=vec3(.81,.017,.797);
        bool barrier=during(4999.,5046.)||during(5104.,5131.)||during(5173.,5234.)||during(5545.,5584.);
        if(barrier){
            // Repeating strokes along the rank, with separate pulse times on each buckler.
            
            if(f<5046.){
                vec2 p0=metric(q-vec2(.239+.134*ramp(4999.,5046.),.886));
                c+=PINK*1.07*discharge(p0,.0133*f)*bump(p0.x,.59);
                c+=mix(DAWN,SNOW,.29)*(discharge(p0,.026*f)*.996+bump(length(p0),.329))*
                   span(5012.,5027.,5046.,5051.);
            }
            float fall=f<5046.?.809-.24*q.x:during(5211.,5234.)||f>5545.?.65:.937-.09*q.x;
            float stripe=f<5046.?10.:during(5211.,5234.)||f>5545.?2.1:12.;
            float x=(p.x+.731)*stripe-.52*ramp(5211.,5234.)-.48*ramp(5545.,5584.);
            float k=sin(2.3*floor(x)-.21*f);
            vec2 s=vec2(fract(x)-.47,q.y-fall+.027*k);
            s.x=s.x/stripe+.093*s.y;
            float u=abs(s.x)-.357/stripe;
            float h=f<5046.?.281:stripe<3.?.611:.12;
            float rim=(.336*bump(u,.041)+.481*bump(u,.013))*bump(s.y,h);
            if(stripe<3.)rim*=.51*(1.-.62*hasBodies);
            c+=tint*bump(s.y,h*1.76)*.596+mix(PINK,SNOW,.55)*rim;
            if(stripe<3.)c+=vec3(.841,.491,.027)*rim+DAWN*discharge(s,.012*f);
        }
        if(during(5046.,5104.)){
            if(f<5061.){
                vec2 origin=vec2(.139+.147*ramp(5048.,5054.),.383);
                vec2 v=metric(q-origin);
                c+=vec3(1.,.398,.059)*(.843*bump(length(v),.36)+1.718*discharge(v,.014*f));
                c+=vec3(.286,.84,.239)*bump(radius(vec2(.213,.842)),.289)*.717;
            }else if(f<5074.){
                vec2 v=metric(q-Crossing.xy);
                float ray=atan(v.y,v.x+.001);
                float r=length(v);
                float speed=fb2(vec2(6.366197*ray,.217*r-.187*f));
                vec3 shade=mix(vec3(.992,.379,.091),vec3(.185,.583,.991),ramp(5062.,5068.));
                c+=mix(shade,SNOW,smoothstep(.21,.797,speed))*(.396+1.211*smoothstep(.536,.827,speed));
                c+=vec3(.147,.836,.412)*ramp(5066.,5071.)*bump(speed-.451,.044);
            }else if(f<5089.){
                c+=vec3(.928,.107,.652)*(.713+discharge(metric(q-Shield.xy),.013*f));
                c+=MARIGOLD*bump(radius(Shield.xy),.214);
            }else{
                vec2 v=metric(q-vec2(.52,.886));
                float r=length(v);
                c+=mix(PLUM,SNOW,.43)*bump(r-.243-.127*(f-5089.),.059)*1.286;
            }
            float u=f<5074.?.48:.661;
            c+=swirl(vec2(.453,.557),vec3(.414,.641,1.),.721,-12.*f)*u;
            c+=wind(vec2(p.x,p.y+.041),.487,u,PLUM,.91,0.);
        }
        if(during(5433.,5485.)||during(5647.,5681.)){
            vec2 d=metric(q-Shield.xy);
            float r=length(d);float v=atan(d.y,d.x+.0001);
            float n=fb2(vec2(v*1.273239,.93*r-.061*f));
            float hush=bump(r,.426);
            c+=tint*hush*(.313+.54*n);
            c+=mix(LILAC,SNOW,.314)*bump(r-Shield.z,.073)*(.273+.661*n);
            c+=discharge(d,.007*f)*LILAC*.81;
            c+=streamers(p,vec3(.211,.03,.088),1.57,1.32)*ramp(5453.,5477.);
        }
        if(during(5584.,5647.)||f>=5681.)c+=LILAC*.543*fb2(p*.834+vec2(.021*f,-.016*f));
    }
    if(during(5211.,5234.)||during(5545.,5584.)){
        vec2 a=vec2(q.x-.293+.132*ramp(f<5300.?5211.:5545.,f<5300.?5233.:5567.),q.y-.748);
        a.x=mod(a.x+.245,.489)-.245;
        a.x+=.111*a.y;
        float e=bump(abs(a.x)-.112-.029*cos(12.*a.y),.013);
        c+=PINK*e*bump(a.y,.51)+DAWN*bump(a.x+.038*cos(11.*a.y),.024)*bump(a.y,.256);
        c+=vec3(.014,.682,1.)*bump(abs(a.x)-.104+.031*cos(7.*a.y),.012)*bump(a.y-.134,.17);
    }
    if(during(5289.,5380.)){
        float k=sin(f*.091);
        c+=vec3(.076,.541,.974)*wallRay(Hands.zw,.83,CELESTE,SNOW,.877)*(1.-.598*hasBodies);
        if(f>=5367.){
            c+=discharge(metric(q-Palms.xy),.016*f)*.741*ICE;
            c+=discharge(metric(q-Palms.zw),-.013*f)*.718*PLUM;
        }
    }
    if(during(5385.,5393.)){
        c+=mix(vec3(.153,.056,.74),PINK,q.y)*.583*(1.-hasBodies);
        c+=aura(Palms.zw,.271,DAWN)*.14;
    }
    return c;
}
vec3 chorus(){
    vec3 c=vec3(0.);
    vec3 tone=f<2504.?vec3(.457,.618,1.):f<4290.?vec3(.688,.33,1.):f<5726.?PINK:LILAC;
    vec3 col=tone;
    if(f>=1318.&&f<1576.)col=f<1394.||during(1463.,1529.)?FIRE:f<1418.||during(1529.,1552.)?CELESTE:LILAC;
    if(during(2651.,3018.))col=f<2726.||during(2961.,2988.)?FIRE:f<2792.||during(2866.,2889.)||f>=2988.?CELESTE:
        during(2840.,2928.)?LILAC:AZURE;
    if(Swipe.z>.001){
        c+=swirl(Swipe.xy,col,Swipe.z,Swipe.w)*.687;
        c+=aura(Swipe.xy,Swipe.z*.74,col)*(.891-.412*hasBodies);
    }
    if(during(1847.,1887.))col=vec3(.51,.81,.093);
    bool contract=during(1595.,1690.)||during(3040.,3114.)||during(4606.,4655.)||during(5971.,6046.);
    if(Cloud.w>.001){
        float squeeze=contract?.248:during(1887.,2005.)?.896:.73;
        vec2 d=metric(q-Cloud.xy);
        c+=wind(d,Cloud.z,Cloud.w,contract?CELESTE:col,squeeze,contract?-.019:.1);
        c+=wind(d,.929*Cloud.z,Cloud.w*.38,SNOW,squeeze*1.13,contract?.013:-.076);
    }
    if(Crossing.w>.001){
        c+=glimmer(Crossing.xy,Crossing.z,col,Crossing.w);
        if(contract)c+=glimmer(Crossing.xy,Crossing.z*1.21,LILAC,Crossing.w*.33);
    }
    if(Accent.w>.001){
        vec2 from=vec2(Accent.x,-.25);
        if(during(1650.,1690.))from=vec2(Accent.x,1.38);
        if(during(3365.,4290.))from=vec2(1.136,-.173);
        if(during(4867.,5726.))from=vec2(-.143,-.155);
        if(during(5433.,5485.)||during(5647.,5681.))from=vec2(.289,.296);
        c+=beam(from,Accent.xy,Accent.z,col,1.)*Accent.w;
        if(contract||during(1887.,2005.))c+=beam(from,Accent.xy,.347*Accent.z,SNOW,.481)*Accent.w*.74;
    }
    if(Shield.w>.001){
        bool magic=during(1318.,4171.)||during(4867.,5131.)||during(5173.,5485.)||during(5545.,5720.);
        vec3 cold=magic?(f<4290.?vec3(.116,.324,1.):vec3(.692,.052,1.)):SUN;
        vec3 warm=magic?(f<4290.?CELESTE:LILAC):MARIGOLD;
        c+=sphere(Shield,cold,warm,hasBodies);
        if(Palms.x>-.76){
            c+=Shield.w*.631*(aura(Palms.xy,.43*Shield.z,warm)+aura(Palms.zw,.43*Shield.z,warm));
        }
    }
    return c;
}

vec3 preface(vec4 front,vec4 back){
    if(f>=94.)return vec3(0.);
    vec2 pane=floor(q*vec2(3.,2.));
    int id=int(pane.y)*3+int(pane.x);
    vec2 s=fract(q*vec2(3.,2.));
    vec3 bg=id==0?night(3,s*.71):id==1?weather(3,s):id==2?vec3(.012,.63,.993):
        id==3?vec3(.5,.78,.912):id==4?vec3(1.,.811,.103):vec3(.11,.347,.587);
    vec3 rgb=mix(mix(bg,back.rgb,back.a),front.rgb,front.a);
    vec2 center=vec2((pane.x+.5)/3.,pane.y*.5+.166);
    vec2 d=metric(q-center);
    float pulse=sin(.149*f+float(id)*2.813);
    float rise=ramp(3.,49.);
    if(id>0){
        rgb+=wind(d,.148+.061*pulse,.76,CELESTE,.33,0.);
        rgb+=beam(center,vec2(center.x,pane.y*.5),.006,PLUM,.55)*rise;
    }
    rgb+=glimmer(center,.072+.041*rise,LILAC,.752+.247*pulse);
    float y=s.y-.812;
    if(abs(y)<.119){
        vec2 coords=vec2(.5+(s.x-.5)*1.22,(432.+pane.y*74.+y*269.)/544.);
        coords.x=(clamp(coords.x,.03,.97)+pane.x)/3.;
        vec3 sign=texture(Sampler9,atlas(3,coords)).rgb;
        float ink=smoothstep(.18,.511,sign.r);
        vec3 shadow=rgb*(1.-.45*bump(y,.119)*bump(s.x-.5,.364));
        rgb=mix(shadow,sign,ink);
    }
    return rgb;
}
// The gold front is a moving lens, with a displaced inner reflection of the
// current models. The second close shot has three successive pulses, not a loop.
bool defending(){return during(5152.,5173.)||during(5505.,5545.)||during(5720.,5726.);}
vec4 waveAt(vec2 pos){
    float frame=f;
    if(f>=5720.)frame=5161.+(f-5720.)*1.161;
    bool palm=during(5505.,5545.);
    float t=palm?(frame<5521.?frame-5505.:frame<5535.?frame-5520.:frame-5535.):
            frame<5157.?frame-5147.:frame-5157.;
    vec2 origin=palm?vec2(.701,.991):vec2(.663,1.016);
    vec2 v=metric(pos-origin);
    float r=length(v),ang=atan(v.y,v.x+.0001);
    float rip=.5+.241*sin(ang*7.-.33*frame+.16*r)+.133*sin(ang*13.+.47*frame+2.6*r)
        +.074*sin(ang*27.-.36*frame+4.*r);
    float radius=.116+t*(palm?.092:.128);
    if(palm&&frame>=5535.)radius+=.03*t;
    float dist=r-radius+.068*(rip-.47);
    return vec4(v,dist,rip);
}
vec2 waveShift(vec4 w){
    float h=w.z,l=length(w.xy);
    vec2 normal=w.xy/max(.02,l);
    float ripple=w.w;
    float lens=bump(h,.138)*(.061+.038*ripple)-bump(h+.11,.046)*.082;
    return normal*vec2(.566667,1.)*lens*smoothstep(.121,.39,l)*sat(Power);
}
vec3 refractGold(vec3 color,vec4 w){
    float d=w.z,r=length(w.xy);
    float angle=atan(w.y,w.x+.0001);
    float flare=.48+.29*cos(4.*angle+.141*f)+.22*cos(7.*angle-.211*f);
    float flame=.52+.26*sin(11.*angle+.307*f+11.*d)+.21*cos(6.*angle-.267*f-17.*d);
    float ink=.46+.221*cos(18.*angle-.351*f+7.*d)+.273*sin(13.*angle+.183*f-16.*d)
                +.129*sin(33.*angle-.217*f+33.*d);
    float ridge=.021*(ink-.5);
    float h=d+.023*flame;
    float slope=smoothstep(.45,.741,flame*.56+.52*ink);
    float a=bump(h,.112),core=bump(h+.079+ridge,.039);
    float fine=edge(h-.112+.027*flare,.009)*smoothstep(.32,.74,w.w);
    vec3 ember=vec3(1.,.17,.018);
    vec3 silk=mix(ember,vec3(1.,.785,.172),slope);
    vec3 light=mix(vec3(.992,.524,.069),vec3(1.,.989,.76),sat(.58+flare*.43));
    vec3 col=mix(color,silk,(.38+.412*slope)*a);
    col+=vec3(.251,.079,.021)*bump(h,.226);
    col+=vec3(.348,.253,.188)*bump(h+.092,.064);
    col=mix(col,light,sat(.923*core*(.41+flare)+fine+.62*edge(h+.117,.023)*flame));
    col=mix(col,vec3(.876,.061,.013),.77*bump(h+.018+ridge,.019)*smoothstep(.691,.827,ink));
    if(during(5505.,5545.)){
        float power=ramp(5516.,5521.);
        float len=radius(Palms.zw);
        float shaft=abs(q.x-.696-.096*sin(.16*f+.57*q.y));
        col+=DAWN*(.197*bump(shaft,.012)+.076*bump(shaft+.005,.046));
        col+=power*(.611*DAWN*bump(len,.126)+.366*SNOW*bump(len,.111));
        col+=power*DAWN*edge(len-.151+.027*w.w,.012)*(.21+flare);
    }
    return mix(color,col,sat(Power));
}
vec3 live(vec4 a,vec4 b,vec2 stageUV){
    vec3 bg=terrain();
    vec2 px=vec2(1.36)/Viewport;
    float mask=a.a+b.a*(1.-a.a);
    hasBodies=mask;
    vec3 matte=mix(b.rgb,a.rgb,a.a);
    float contour=abs(a.a-texture(Sampler0,stageUV+px).a)+abs(b.a-texture(Sampler1,stageUV+px).a);
    float fog=brokenCloud(p*.98+vec2(f*.003,.002*f));
    bg=mix(bg,key,.187);
    float foggy=span(674.,704.,717.,762.)*.583+span(1915.,1932.,1992.,2005.)*.34;
    bg=mix(bg,SNOW,foggy*sat(fog+.1));
    vec2 drift=clamp(Motion.xy,vec2(-.053),vec2(.053))*vec2(1.,-1.);
    bool move=during(95.,156.)||during(199.,314.)||during(372.,396.)||during(437.,518.)||during(636.,661.)||
        during(925.,983.)||during(1350.,1576.)||during(2651.,3018.)||during(4378.,4578.)||during(5829.,5971.);
    if(move){
        vec2 track=drift*1.164;
        if(during(372.,396.)||during(437.,462.)||during(497.,518.)||during(1350.,1463.)||during(2651.,2840.)||
            during(4378.,4578.)||during(5829.,5971.))track=vec2(.004,-.043);
        if(during(636.,661.))track=vec2(q.x<.5?-.066:.066,.001);
        if(during(925.,983.))track=vec2(.002,.046*cos((f-925.)*.284));
        for(int i=3;i>=1;i--){
            vec2 loc=uv+track*float(i);
            if(loc.x>.001&&loc.y>.001&&loc.x<.999&&loc.y<.999){
                vec4 e=texture(Sampler0,loc);
                bg=mix(bg,e.rgb+.145*key,e.a*(.246-float(i)*.048));
            }
        }
    }
    // Keep the moving faces in focus. A trace of the lamp behind the actor lights the fur.
    vec3 actor=matte*vec3(1.153,1.124,1.114)+.025;
    actor*=.869+.244*key;
    actor+=min(.228,.13*contour)*(.37+.94*key);
    if(during(4174.,4198.))actor*=vec3(.39,.11,.15);
    if(during(4655.,4679.)||during(5104.,5131.)||during(5173.,5234.)||during(5545.,5584.)){
        float eyes=smoothstep(.487,.731,dot(matte,vec3(.33)));
        actor=actor*vec3(.418,.223,.601)+vec3(.826,.181,.089)*eyes;
    }
    if(during(4909.,4999.))actor=mix(actor,actor*vec3(1.,.15,.04)+.193*FIRE,.791);
    if(during(4952.,4967.)&&q.x>.697)actor+=.548*MARIGOLD;
    if(during(4999.,5046.)){
        float detail=dot(matte,vec3(.282,.564,.154));
        vec3 glowing=vec3(.244,.016,.361)+vec3(.849,.229,.848)*detail+.163*PINK*contour;
        actor=mix(glowing,actor*vec3(1.287,.326,.053)+.211*FIRE,b.a<.5?1.:a.a);
    }
    if(during(5046.,5061.))actor+=FIRE*max(0.,1.-q.x*1.926)*.532;
    if(during(5074.,5089.))actor+=mix(vec3(.486,.168,.023),DAWN,.461)*.827;
    if(during(3783.,3823.)||during(3903.,3944.)||during(4089.,4132.))actor*=vec3(.421,.56,.811);
    if(during(1318.,1350.)||during(1847.,1887.)||during(2243.,2328.))
        actor*=vec3(.531,.611,.849);
    if(during(2046.,2069.))actor*=vec3(.153,.193,.297);
    float mask0=mask;
    if(f>=6109.){
        float dissolve=span(6109.,6116.,6132.,6144.)+span(6144.,6152.,6170.,6184.)
            +span(6186.,6193.,6209.,6223.)+span(6225.,6234.,6243.,6253.);
        actor=mix(actor,actor*vec3(.78,.952,1.136)+vec3(.034,.128,.26),1.-a.a);
        mask0=a.a*.794+b.a*(1.-a.a)*.536*dissolve;
    }
    vec3 rgb=mix(bg,actor,mask0);
    if(f>=6109.)rgb+=bg*.071*mask+vec3(.01,.029,.078);
    if(during(5797.,5829.)){
        float mist=span(5797.,5806.,5819.,5829.);
        float drift=brokenCloud(p*3.+vec2(.017*f,.054*f));
        float front=smoothstep(.51,1.28,q.y+.667*drift+.327*mist);
        rgb=mix(rgb,vec3(.962,.727,.309)*(.699+.366*drift),.942*mist*front);
    }
    if(during(6017.,6036.)){
        float g=span(6017.,6024.,6032.,6036.);
        float m=smoothstep(.346,.633,brokenCloud(p*1.67+vec2(0.,.018*f)));
        rgb=mix(rgb,vec3(1.,.849,.589),(.299+.587*m)*g);
    }
    vec3 radiance=f<1318.?fireAndSnow():chorus();
    if(during(1318.,2504.))radiance+=storm();
    if(during(2504.,4290.))radiance+=eightCorners();
    if(during(4290.,5726.))radiance+=cavalry();
    if(Cast.x>.001)radiance+=swords(Cast.x,Cast.y);
    if(during(5726.,5971.))radiance*=.589;
    if(during(5971.,5998.))radiance*=.729-.399*mask;
    if(during(5998.,6036.))radiance*=.782;
    if(during(6036.,6051.))radiance*=.758;
    if(during(5910.,5937.)){
        float scale=.16+.09*sin(.327*f);
        radiance+=DAWN*bump(radius(Cloud.xy),scale+.094)*span(5909.,5914.,5921.,5937.)*(1.-.86*hasBodies);
    }
    if(during(6031.,6051.)){
        float glow=span(6031.,6037.,6039.,6051.);
        float bar=bump(q.y-.578,.036+.103*glow);
        radiance+=vec3(.147,.469,1.)*bump(q.y-.578,.411)*glow;
        radiance+=SNOW*(bar*1.122+.261)*glow;
    }
    vec3 hotspot=vec3(0.);
    if(White.w>.014){
        vec2 u=metric(q-White.xy);
        hotspot+=SNOW*min(.24,White.w*.761)*bump(length(u),.16+White.z*1.45);
    }
    if(Cyan.w>.021)hotspot+=CELESTE*min(.136,Cyan.w*.69)*bump(radius(Cyan.xy),.17+Cyan.z*1.2);
    if(Gold.w>.017)hotspot+=FIRE*min(.132,Gold.w*.73)*bump(radius(Gold.xy),.18+Gold.z*1.412);
    if(Violet.w>.011)hotspot+=LILAC*min(.313,1.42*Violet.w)*bump(radius(Violet.xy),.107+Violet.z*1.38);
    // A specular reflection may veil an arm, but a close-up must keep its expression.
    float limit=mask*(1.-smoothstep(.176,.84,White.w));
    float faces=0.;
    if(Focus.x>-.31)faces=max(faces,bump(radius(Focus.xy),.107));
    if(Focus.z>-.31)faces=max(faces,bump(radius(Focus.zw),.11));
    if(Hands.x>-.31)faces=max(faces,bump(radius(Hands.xy),.12));
    radiance*=1.-limit*(.276+.538*faces);
    if(during(713.,893.)||during(1690.,1847.)||during(3114.,3336.)){hotspot*=.243;radiance*=.531;}
    if(during(713.,777.))radiance*=.279;
    if(during(636.,661.))radiance*=.667*(1.-.646*mask);
    if(during(925.,983.))radiance*=.757;
    if(during(5061.,5074.))radiance*=.534;
    if(during(5074.,5089.))radiance*=1.-.624*mask;
    if(during(1240.,1318.))radiance*=.88-.418*mask;
    if(during(1576.,1595.)||during(3018.,3040.)){
        vec4 segs[4]=vec4[4](Sword0,Sword1,Sword2,Sword3);
        for(int k=0;k<4;k++){
            vec4 g=segs[k];if(g.x<-2.)continue;
            vec3 hue=k==0?FIRE:k==1?CELESTE:k==2?LILAC:vec3(.1,1.,.49);
            float r=radius(g.zw);
            radiance+=hue*bump(r,.148)*.743;
            radiance+=hue*bump(r,.269)*.471;
        }
        float dx=radius(Crossing.xy);
        radiance*=.697+.257*smoothstep(.016,.241,dx);
    }
    if(during(983.,1318.))radiance*=.723;
    if(during(2504.,4290.))radiance*=.762;
    if(during(2504.,2560.)||during(2792.,3018.)||during(3387.,3433.)||during(3703.,4171.))radiance*=.784;
    if(during(4199.,4258.))radiance*=.71;
    if(during(4290.,5726.))radiance*=.803;
    if(during(4479.,4501.)||during(4517.,4549.)||during(4999.,5046.)||during(5104.,5234.)||
       during(5433.,5485.)||during(5647.,5681.))radiance*=.748;
    if(during(5104.,5131.)||during(5173.,5211.))radiance*=.832;
    if(during(5211.,5234.)||during(5545.,5584.))radiance*=.818-.327*mask;
    if(during(5367.,5393.)||during(5131.,5152.)||during(5485.,5505.))radiance*=.683-.416*mask;
    if(during(5505.,5545.))radiance*=.791-.51*mask;
    if(defending()) {
        float mist=smoothstep(.44,.967,q.y);
        rgb=mix(rgb,vec3(.984,.682,.376),.133+.139*mist);
        radiance+=vec3(.283,.162,.068)*mist;
    }
    if(during(4909.,4999.)||during(5046.,5104.))radiance*=1.-.479*mask;
    if(during(2792.,2840.)||during(2928.,2961.))radiance=mix(radiance,radiance.rbg,.736);
    if(during(1318.,2504.))radiance*=.846;
    if(during(1932.,2005.)){
        float s=ramp(1932.,1967.);
        vec2 pos=metric(q-vec2(.582,1.008));
        float radius=length(pos);
        vec2 axis=vec2(atan(pos.y,pos.x+.0001),radius);
        float veil=brokenCloud(p*3.128+vec2(.04*f,.051*f));
        float edgeR=.625+.512*s+.179*(veil-.5);
        float rim=bump(radius-edgeR,.064+.147*veil);
        float rays=sat(sin(157.*axis.x+3.2*fb(p)+.167*f));
        vec3 center=mix(vec3(.079,.231,.551),vec3(.742,.885,1.),sat(.43+1.26*(veil-.43)));
        vec3 outSky=mix(vec3(.032,.074,.209),vec3(.16,.477,.765),noiseA);
        rgb=mix(center,outSky,smoothstep(edgeR-.051,edgeR+.151,radius));
        rgb=mix(rgb,SNOW,.671*rim+.31*ramp(1974.,1994.));
        rgb+=vec3(.187,.569,1.)*rays*rim*.229;
        radiance*=.193;
        hotspot*=.437;
    }
    if(during(2687.,2726.))radiance*=.911-.791*mask;
    if(during(1576.,1595.)||during(3018.,3040.))radiance*=.906;
    if(during(518.,636.)||during(1463.,1576.)||during(2889.,3018.)){
        vec4 h=f<594.?Sword0:f<636.?Sword1:f<1529.?Sword0:f<1552.?Sword1:f<1576.?Sword2:
              f<2928.?Sword2:f<2961.?Sword3:f<2988.?Sword0:Sword1;
        vec3 color=f<594.?FIRE:f<636.?ICE:f<1529.?FIRE:f<1552.?ICE:f<1576.?LILAC:
              f<2928.?LILAC:f<2961.?vec3(.27,1.,.146):f<2988.?FIRE:CELESTE;
        radiance*=1.-.473*mask;
        if(Cast.x>.1){
            float k=during(2928.,2961.)?3.49:f<636.?3.41:2.99;
            radiance+=facet(h,Cast.y*k,color)*(f<636.?2.24:1.69);
        }
    }
    if(during(2203.,2243.)||during(2328.,2369.))radiance*=.746;
    if(during(1350.,1394.)||during(1847.,1887.)||during(2069.,2203.))radiance*=.693;
    if(during(1463.,1576.))radiance*=.543;
    if(during(518.,636.)||during(1463.,1576.)||during(2889.,3018.)){
        radiance*=1.-.324*mask;
    }
    // The glowing edge widens around the mass centre of an oncoming sword.
    // Use the same roll and eye-level pivot as the rig, even on held drawings.
    if((during(537.,636.)||during(1463.,1529.)||during(1552.,1576.)||during(2889.,3018.))&&Swipe.z>.003){
        bool rain=during(2928.,2961.);
        bool blue=during(594.,636.)||during(2988.,3018.);
        bool plum=during(1552.,1576.)||during(2889.,2928.);
        vec3 fire=vec3(1.,.237,.033);
        vec3 hue=blue?vec3(.069,.655,1.):rain?vec3(.162,1.,.024):plum?vec3(.891,.082,1.):fire;
        float a=radians(Swipe.w);
        vec2 v=metric(q-Swipe.xy)/Swipe.z;
        vec2 r=vec2(dot(v,vec2(cos(a),-sin(a))),dot(v,vec2(sin(a),cos(a))));
        r.y-=(plum?.0:.098);
        float d=abs(r.x)/(plum?.284:blue?.254:.246)+abs(r.y)/(plum?.47:.611);
        float k=1.-smoothstep(.872,1.043,d);
        float h=1.-smoothstep(.888,1.409,d);
        vec3 core=blue?vec3(.156,.629,1.):rain?vec3(.331,1.,.866):plum?vec3(.993,.23,1.):vec3(1.,.783,.701);
        float trans=clamp(Power,0.,1.);
        rgb=mix(rgb,hue,.787*h*trans);
        rgb=mix(rgb,core,.93*k*trans);
        radiance*=1.-.967*h;
        radiance+=hue*(.537*bump(d-1.,.196)+.142*bump(d,1.2))+.191*k*core;
    }
    if(during(4171.,4244.)){
        float blast=ramp(4171.,4189.);
        float kick=ramp(4182.,4205.);
        vec2 v=(p+vec2(.02,.12))*vec2(.864,1.731);
        float r=length(v),tw=atan(v.y,v.x+.001);
        float w=fb(vec2(tw*1.592,.63*r-.036*f));
        float shock=bump(r-.096-1.232*ramp(4174.,4236.)+.397*(w-.5),.327);
        float ash=brokenCloud(v*2.72+vec2(.003*f,.017*f));
        vec3 c=mix(vec3(.33,.011,.036),vec3(1.,.021,.124),smoothstep(.151,.739,ash));
        float horizon=bump(q.y-.285+.063*(w-.5),.135)*bump(q.x-.484,.253);
        float fill=bump(r-.236*(w-.5),.19+.253*blast);
        vec3 fire=c+.274*vec3(.971,.141,.067)*shock+vec3(1.399,.613,.361)*fill+vec3(1.692,1.486,.994)*horizon;
        fire+=bump(q.y-.715,.322)*vec3(.41,.041,.197)*w;
        vec3 soot=actor*vec3(.31,.076,.033)+vec3(.156,.012,.032)*(.694+.538*w);
        rgb=mix(rgb,fire,kick*(1.-mask));
        float wave=bump(r-.69*ramp(4173.,4196.),.114)*span(4171.,4181.,4193.,4202.);
        rgb+=vec3(.994,.68,.276)*wave*(1.-mask);
        rgb=mix(rgb,soot,mask*blast);
        radiance=(radiance*vec3(.494,.193,.107)+(.574+.714*w)*fill*vec3(1.,.644,.225)*blast*(1.-kick))*(1.-.942*mask);
        hotspot*=1.-.94*mask;
        float strata=bump(q.y-.585+.143*(ash-.45),.102+.069*noiseA)*bump(p.x,.617);
        rgb*=1.-.596*strata*kick*(1.-mask);
    }
    if(during(4244.,4258.)){
        float dust=brokenCloud(p*2.34+vec2(0.,.018*f));
        float light=sat(1.-q.y*1.007+1.311*(dust-.431));
        rgb=mix(vec3(.67,.147,.036)+light*vec3(.698,1.127,.839),matte*1.102,mask);
        radiance*=.27*(1.-mask);
        hotspot*=1.-mask;
    }
    if(during(4258.,4287.)){
        vec3 grit=vec3(.817,.376,.263)*(.83+.43*brokenCloud(p*.86+vec2(.003*f,.03*f)));
        rgb=mix(rgb*vec3(.784,.312,.29),grit,.136+.79*ramp(4263.,4279.));
        radiance*=1.-ramp(4263.,4280.);
    }
    if(during(2243.,2285.)||during(2369.,2408.))radiance*=.618;
    float intensity=clamp(Power,0.,1.36);
    rgb+=(hotspot*(1.-.49*mask)+radiance)*intensity;
    float light=dot(rgb,vec3(.298,.587,.115));
    if(light>.737)rgb*= (.737+.301*(1.-exp(-3.39*(light-.737))))/light;
    rgb+=.076*(Exposure.rgb-.329)*(.639+.481*noiseA);
    float vignette=1.-.133*smoothstep(.462,1.083,length(p));
    return rgb*vignette;
}
void main(){
    float aspect=Viewport.x/Viewport.y;
    q=(vec2(uv.x,1.-uv.y)-.5)*max(vec2(1.),vec2(aspect/RATIO.x,RATIO.x/aspect))+.5;
    if(any(lessThan(q,vec2(0.)))||any(greaterThan(q,vec2(1.)))){fragColor=vec4(0.,0.,0.,1.);return;}
    p=metric(q-.5);
    f=Frame;
    key=lanterns();
    noiseA=fb2(.583*p+vec2(.00755*f,.0131*f));
    vec4 surface=vec4(0.);
    vec2 plane=uv;
    if(defending()){
        surface=waveAt(q);
        vec2 newQ=clamp(q+waveShift(surface),.001,.999);
        vec2 delta=(newQ-q)/max(vec2(1.),vec2(aspect/RATIO.x,RATIO.x/aspect));
        plane+=delta*vec2(1.,-1.);
        q=newQ;p=metric(q-.5);
    }
    vec4 a=texture(Sampler0,plane),b=texture(Sampler1,plane);
    vec3 rgb=f<95.?preface(a,b):live(a,b,plane);
    if(defending())rgb=refractGold(rgb,surface);
    vec3 lin=clamp(rgb,0.,1.);
    float y0=dot(lin,vec3(.299,.587,.114));
    vec4 at=clamp(vec4(4.*y0)-vec4(0.,1.,2.,3.),0.,1.);
    float y1=dot(at,ScrollStops-vec4(0.,ScrollStops.xyz));
    vec3 graded=y1+(lin-y0)*ScrollBalance.w+ScrollBalance.rgb*sat(.24+3.69*y1*(1.-y1));
    fragColor=vec4(clamp(graded+.004*(rnd(gl_FragCoord.xy+f)-.5),0.,1.),1.);
}
