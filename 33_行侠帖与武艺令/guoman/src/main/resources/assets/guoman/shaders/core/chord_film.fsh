#version 150
uniform sampler2D Sampler0; // the real level with participants and world effects
uniform sampler2D Sampler1; // matching depth
uniform sampler2D Sampler2; // painted wash
uniform sampler2D Sampler3; // the theatre's cloud atlas
uniform sampler2D Sampler4; // pillar mountains
uniform sampler2D Sampler5; // night sky atlas
uniform vec4 Take, Point, Lens, Hue;
in vec2 uv;
out vec4 fragColor;
const float PI=3.141592654;
float sat(float x){return clamp(x,0.,1.);}
float sq(float x){return x*x;}
float pulse(float t,float b,float r){return exp(-sq((t-b)/r));}
float rand1(float x){return fract(sin(x*17.147+3.3)*3414.171);}
float key(vec3 col){return max(max(col.r,col.b),col.g);}
vec3 sampleColor(vec2 p){return texture(Sampler0,clamp(p,vec2(.002),vec2(.998))).rgb;}
vec3 halo(vec2 p){
    vec3 v=sampleColor(p);
    return v*smoothstep(.58,.98,key(v));
}
vec3 spect(float t){return .56+.44*cos(2.*PI*(t+vec3(.01,-.32,.32)));}
vec3 sky(vec2 p,float t,float n,vec3 blue,vec3 sun){
    float up=smoothstep(4.,36.,t),rise=smoothstep(54.,85.,t);
    vec2 q=clamp(p,0.,1.);
    vec3 cloud=texture(Sampler3,.5+.5*clamp(vec2(.033+.91*q.x+.019*sin(t*.056),
                    .9-.81*q.y+.064*sin(t*.057)),0.01,.99)).rgb;
    vec3 ridge=texture(Sampler4,clamp(vec2(.04+.89*q.x+.037*sin(t*.051),1.11-q.y*.99+.086*sin(.102*t)),.012,.988)).rgb;
    vec3 night=texture(Sampler5,.5+.5*clamp(vec2(.042+.87*q.x+.041*cos(t*.044),1.-q.y*.94),.01,.99)).rgb;
    vec2 flow=vec2(.078*t*.052, .007*t);
    vec3 wash=texture(Sampler2,fract(q*vec2(.79,.63)+flow)).rgb-.5;
    float height=sat(q.y+.33*wash.g);
    vec3 air=blue*(.20+.48*height+.22*wash.r)+sun*(.37+.68*wash.b)*pow(1.-height,1.6);
    air+=mix(ridge*(.79-.4*rise),night*.88,smoothstep(15.,26.,t)*(1.-smoothstep(56.,77.,t)));
    air+=cloud*.66*up;
    air+=.04*spect(p.y+.038*t+wash.g*.32);
    // Six skies echo the progression in the theatre without replacing player skins.
    float l=dot(air,vec3(.259,.572,.169));
    vec3 dusk=mix(vec3(.025,.036,.155),vec3(.411,.68,1.),smoothstep(.23,1.26,l));
    float wind=wash.r*.32+.68*cloud.r;
    vec3 veil=vec3(0.);
    if(n<2.5){
        veil=dusk+vec3(.82,.15,.29)*(1.-height)*(.62+wind);
    }else if(n<3.5){
        veil=dusk*vec3(.53,.93,.92)+vec3(.04,.61,.53)*(.11+l*.49+wind*.18);
    }else if(n<4.5){
        veil=dusk*vec3(1.35,.85,1.09)+vec3(.59,.051,.32)*(.4+wind);
    }else if(n<5.5){
        veil=dusk*vec3(.35,1.09,.65)+vec3(.89,.67,.11)*(.05+wind*.49+l*.17);
    }else if(n<6.5){
        veil=dusk*vec3(.79,.61,.43)+vec3(.83,.33,.035)*(.43+wind*.57-l*.09)+vec3(.28,.05,.18)*height;
    }else{
        veil=dusk+vec3(.131,.35,.31)*(.22+wind*.39)+spect(.85*q.x+.26*height+flow.x)*(.06+.18*rise);
    }
    return mix(air,veil,.73);
}
void main(){
    float t=Take.x,n=Take.y,aspect=Take.z/Take.w;
    vec2 screen=vec2(aspect,1.), px=1./Take.zw;
    vec2 q=(uv-.5)*screen;
    float rise=smoothstep(3.,18.,t)*(1.-smoothstep(25.,32.,t));
    float meet=smoothstep(28.,48.,t)*(1.-smoothstep(65.,76.,t));
    float rush=smoothstep(78.,102.,t)*(1.-smoothstep(121.,127.,t));
    float strike=Hue.w*smoothstep(124.,127.,t);
    float boom=strike*pulse(t,128.,3.7);
    float fold=pulse(t,75.,3.8);
    float opening=smoothstep(0.,4.,t)*(1.-smoothstep(136.,142.,t));
    float flare=.1*(pulse(t,14.,1.2)+pulse(t,30.,1.3)+pulse(t,50.,1.6)+pulse(t,63.,1.3)+pulse(t,110.,1.1)+pulse(t,121.,1.1));
    vec3 gold=vec3(1.,.53,.115),ice=vec3(.22,.78,1.);
    vec3 sun=mix(gold,ice,.23+.42*sin(n*2.4)*sin(n*2.4));
    vec3 blue=vec3(.09,.19,.53)+spect(n*.123)*.146;
    vec3 accent=mix(Hue.rgb,sun,.55);
    vec2 centre=mix(vec2(.5),Point.xy,smoothstep(31.,43.,t));
    centre=clamp(centre,vec2(-.3),vec2(1.3));
    vec2 d=(uv-centre)*screen;
    float r=length(d),a=atan(d.y,d.x+.00001);
    vec2 dir=d/max(.001,r);
    vec2 vel=(Point.xy-Point.zw)*screen;
    vel=vel/max(.01,length(vel));
    float lens=smoothstep(.18,.92,length(q));
    float force=(.41*rise+rush+.64*boom)*lens;
    float impact=max(t-126.,0.);
    float shock=.055+sqrt(impact)*.225;
    float wave=exp(-sq((r-shock)*25.))*strike*(1.-smoothstep(129.,138.,t));
    vec2 trail=mix(dir,vel,.76*step(78.,t)*(1.-step(110.,t)));
    vec2 base=uv+dir*(.017*wave+.002*fold)/screen;
    vec3 raw=sampleColor(uv);
    vec3 col=sampleColor(base);
    float zraw=texture(Sampler1,uv).r;
    float depth=abs(Lens.y/min(-.00001,2.*zraw-1.+Lens.x));
    float farGate=smoothstep(Lens.z+3.5,Lens.z+10.,depth);
    float distanceFade=smoothstep(3.,19.,t)*(1.-smoothstep(107.,123.,t));
    float protect=1.-smoothstep(.48,.97,key(col));
    // Keep terrain and the moving target on the approach. Veil only distant depth, never a player.
    float mist=farGate*(.31+.67*distanceFade)*mix(protect,1.,.88*smoothstep(.9977,1.,zraw));
    if(mist>.001){
        vec3 ink=sky(uv,t,n,blue,sun);
        col=mix(col,ink,mist);
    }
    float sep=(.0012*force+.0018*wave);
    if(force>.015&&mist<.5){
        vec3 blur=vec3(0.);
        for(int i=1;i<=5;i++)blur+=sampleColor(base+trail*(float(i)*.0065*force)/screen);
        col=mix(col,.2*blur,.6*force);
        col.rb=mix(col.rb,vec2(sampleColor(base+trail*sep).r,sampleColor(base-trail*sep).b),force*.48);
    }
    // Raking edge light, limited to foreground depth discontinuities.
    float backd=texture(Sampler1,uv+px*vec2(2.,2.)).r;
    float rim=smoothstep(.00019,.00152,backd-zraw)*(1.-farGate);
    col+=rim*mix(ice,gold,rush)*(.48+.27*meet);
    vec2 delta=px*vec2(2.35,2.35);
    vec3 bloom=vec3(0.);
    for(int j=0;j<6;j++){
        vec2 w=vec2(cos(1.0472*float(j)),sin(1.0472*float(j)))*delta;
        bloom+=halo(base+w)+.72*halo(base+w*4.)+.46*halo(base+w*9.);
    }
    // A bright daytime sky must not bloom over the real subject.
    float day=smoothstep(.51,.91,min(raw.r,min(raw.g,raw.b)))*farGate;
    float flood=clamp(dot(bloom,vec3(.028)),0.,1.)*farGate;
    col*=1.-.27*day-.12*flood;
    col+=bloom*(.028-.011*meet-.007*fold)*(1.-.8*flood);
    // Concentric hand-drawn arcs of colour and radiating sword rays.
    float b=fract(a*7./(2.*PI)+t*.018);
    float spokes=pow(max(0.,cos(a*n+t*.155)),10.);
    float glare=exp(-r*7.)*(.7+.45*spokes);
    float power=smoothstep(30.,48.,t)*(1.-smoothstep(56.,63.,t))+.53*pulse(t,70.,6.)+.79*rush+boom;
    vec3 bright=mix(ice,vec3(1.,.73,.29),smoothstep(54.,74.,t));
    col+=bright*power*glare*.65;
    col+=vec3(.9,.93,1.)*power*exp(-abs(d.y)*172.-abs(d.x)*3.9)*.63;
    col+=sun*power*exp(-abs(d.x)*129.-abs(d.y)*7.)*.47;
    if(t>29.&&t<50.){
        float rr=.308+.052*sin(.16*t);
        float glow=exp(-sq(9.*(r-rr)));
        float ribbon=exp(-sq(115.*(r-rr-.016*sin(a*n+.21*t))));
        vec3 ca=spect(a/6.283+.11*t);
        col+=ca*(.22*glow+.45*ribbon)*meet*(.24+.76*spokes);
    }
    if(force>.005){
        float ray=a*53.476;
        float seed=rand1(floor(ray));
        float run=fract(6.*r-.225*t+seed*9.);
        float speed=smoothstep(.18,.95,r)*force*(pow(run,5.)+.26)*pow(seed,4.)*exp(-sq(6.*(fract(ray)-.5)));
        col+=speed*mix(ice,vec3(1.,.92,.69),seed)*2.7;
    }
    // Solar corona, split light on the travelling point, final pressure wave.
    col+=(.18+.26*spokes)*spect(b)*exp(-sq((r-.265)*16.))*fold;
    col+=wave*(.33+.28*spect(a/6.283));
    col+=vec3(1.,.72,.42)*boom*(.21+exp(-r*4.));
    col+=vec3(1.,.89,.73)*(.11*fold+flare*.75);
    col=pow(max(vec3(0.),col),vec3(.90,.92,.95));
    col+=.023*vec3(.02,.55,.62);
    col*=1.-.42*smoothstep(.28,1.1,length(q));
    float bars=min(.09,max(.038,(1.-aspect/2.19)*.45));
    col*=smoothstep(bars*opening-.002,bars*opening+.001,min(uv.y,1.-uv.y));
    fragColor=vec4(mix(raw,col,opening),1.);
}
