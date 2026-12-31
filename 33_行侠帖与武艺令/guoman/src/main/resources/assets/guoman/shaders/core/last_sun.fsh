#version 150
// Camera-relative world space. A single depth sample bounds the heat, luminous front and ash.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;  // local, periodic density / curls / veins / grain
uniform vec4 Clock,Eye,Edge;
uniform mat4 World,Rays;
in vec2 uv;
out vec4 fragColor;
float sat(float x){return clamp(x,0.,1.);}
float sq(float x){return x*x;}
float gauss(float x){return exp2(-1.4427*x*x);}
float hash(vec2 p){return fract(52.982*fract(dot(p,vec2(.06711056,.00583715))));}
vec3 fire(float x){
    return mix(vec3(.25,.018,.026),vec3(.98,.18,.013),smoothstep(.01,.4,x))+
           vec3(.21,.59,.085)*smoothstep(.32,.81,x)+vec3(.04,.22,.88)*smoothstep(.71,1.09,x);
}
vec4 vapour(vec3 p){
    vec2 a=p.xz*mat2(.91,-.44,.44,.91)+vec2(.58,-.29)*p.y;
    vec2 b=p.xy*mat2(-.3,-.92,.93,-.3)+vec2(.54,.79)*p.z;
    vec4 n=texture(Sampler2,a);
    vec4 m=texture(Sampler2,b+(n.rg-.5)*.23);
    return .43*n+.38*m+.19*texture(Sampler2,(a+b)*2.07+(m.rg-.5)*.41);
}
vec2 safeUV(vec2 p){return clamp(p,vec2(.001),vec2(.999));}
vec2 projectPoint(vec3 p){
    vec4 tip=World*vec4(p,1.);
    return .5+.5*tip.xy/max(.08,abs(tip.w));
}
// Intersect the glowing shell analytically. Fade each half into the scene's depth independently.
void flame(inout vec3 rgb,vec3 rd,float z,vec3 at,vec3 ext,float flow,float heat,float amount,float quality) {
    vec3 src=-at/ext,vel=rd/ext;
    float a=dot(vel,vel);
    float mid=-dot(src,vel)/a;
    float r2=dot(src+vel*mid,src+vel*mid);
    if(r2>1.44||mid< -length(ext))return;
    float halfRay=sqrt(max(.001,1.44-r2)/a);
    float enter=max(0.,mid-halfRay);
    float exitAt=min(z,mid+halfRay);
    if(exitAt<=enter)return;
    float visibility=sat((exitAt-enter)/(ext.x*.29));
    float inner=smoothstep(.22,1.2,length(src));
    float scale=mix(.32,.94,inner);
    float density=0.,warm=0.,detail=0.;
    int steps=quality>1.5?5:quality>.5?3:2;
    for(int i=0;i<5;i++){
        if(i>=steps)break;
        float s=(float(i)+.46)/float(steps);
        vec3 p=src+vel*mix(enter,exitAt,s);
        float h=p.y*.5+.5;
        float angle=flow+.75*p.y;
        float sn=sin(angle),cs=cos(angle);
        p.xz=mat2(cs,sn,-sn,cs)*p.xz;
        vec3 d=p*vec3(.76,.62,.76)-vec3(0.,flow*.48,0.);
        d.xz+=.047*vec2(sin(6.*p.y+flow),cos(8.*p.y-flow));
        vec4 n=vapour(d);
        float lip=1.-length(p);
        float raw=lip+(n.r-.5)*1.52+(n.g-.5)*.64+.05*(n.a-.5);
        float f=smoothstep(-.07,.16,raw);
        float opacity=(1.-density)*f;
        warm+=opacity*sat(heat+.44*raw-.60*h+(.54-n.g)*1.09);
        detail+=opacity*n.b;
        density+=opacity;
    }
    float skin=warm/max(density,.005);
    vec3 ash=mix(vec3(.068,.040,.068),vec3(.32,.119,.070),sat(skin*4.));
    float hot=skin*1.14+detail*.24*heat;
    vec3 body=mix(ash,fire(hot),smoothstep(.09,.39,skin));
    float opacity=amount*visibility*density*scale;
    rgb=mix(rgb,body,sat(opacity));
    rgb+=vec3(1.,.37,.045)*(detail*.23+.034)*heat*visibility*amount*gauss(r2-.3);
}
// Three expanding crests, including a grazing-angle refraction band hugging the terrain.
float front(vec3 delta,float radius,float width,float z,vec3 rd,vec3 hub,float age,out float haze){
    float along=dot(rd,hub);
    float nearest=length(hub-rd*max(along,0.));
    float limb=nearest-radius;
    float hot=gauss(limb/width)*smoothstep(0.,2.,along)*smoothstep(-2.,3.,z-along);
    float skin=length(delta)-radius;
    float crossSection=gauss(skin/max(width*1.45,.1))*smoothstep(.08,1.9,z);
    float glow=max(hot,crossSection);
    haze=glow*.72+.57*gauss((limb+.8*width)/(4.5*width))*smoothstep(-2.,1.,z-along)*step(.1,along);
    return glow*smoothstep(0.,1.9,age);
}
vec3 ashes(vec3 rgb, vec2 coord, float t,float strength){
    for(int j=0;j<2;j++){
        float layer=float(j);
        vec2 q=coord*vec2(30.,18.)*(1.+layer*.53)+vec2(t*.018,-t*.042)*(1.+layer*.6);
        q.x+=sin(q.y*.33+t*.063)*1.45;
        vec2 key=floor(q);
        float n=hash(key);
        vec2 p=fract(q)-.5-vec2(n-.5,hash(key.yx+61.)-.5)*.73;
        float a=n*12.+t*.095;
        p=mat2(sin(a),cos(a),-cos(a),sin(a))*p;
        float d=length(p*vec2(1.,2.4));
        float fleck=(1.-smoothstep(.017,.064,d))*smoothstep(.59,.86,n);
        rgb=mix(rgb,mix(vec3(.06,.027,.021),vec3(1.,.395,.07),step(.91,n)),fleck*strength);
    }
    return rgb;
}
void main(){
    float t=Clock.x,level=Clock.z,user=sat(Clock.w);
    vec3 hub=Eye.xyz,origin=Edge.xyz;
    vec2 aspect=vec2(Eye.w/Edge.w,1.);
    vec4 ray=Rays*vec4(uv*2.-1.,.8,1.);
    vec3 rd=normalize(ray.xyz/ray.w);
    float depth=texture(Sampler1,uv).r;
    vec4 p=Rays*vec4(uv*2.-1.,2.*depth-1.,1.);
    float z=depth>.999998?1024.:length(p.xyz/max(.000001,p.w));
    vec3 rgb=texture(Sampler0,uv).rgb;
    float d=length(hub);
    float range=1.-smoothstep(168.,224.,d);
    float strength=mix(.43,1.,sat(level))*(.18+.82*user);
    float flight=sat(1.+t/Clock.y);
    if(t<0.){
        vec3 head=mix(origin,hub,flight);
        float h=dot(rd,head);
        float width=.72+2.4*flight;
        float radial=length(head-rd*max(.0,h))/width;
        float fit=smoothstep(.02,1.7,h)*smoothstep(-1.2,0.,z-h);
        vec2 v=(uv-projectPoint(head))*aspect;
        vec2 axis=v/max(.0001,length(v));
        float band=gauss((radial-1.1)*2.8);
        float bend=(band*.64+gauss(radial*.56)*.41)*sin(radial*14.-t*.82);
        vec2 shift=axis*fit*bend*.026*strength/aspect;
        vec3 f=texture(Sampler0,safeUV(uv+shift)).rgb;
        rgb=mix(rgb,f,range);
        rgb+=fit*range*vec3(1.,.37,.06)*(.25*gauss(radial)+.16*band);
        fragColor=vec4(rgb,1.);return;
    }
    float burn=1.-smoothstep(38.,104.,t);
    float after=1.-smoothstep(61.,111.,t);
    float nearEye=1.-smoothstep(8.,46.,d);
    vec3 where=rd*z-hub;
    float dist=length(where);
    vec2 center=projectPoint(hub);
    vec2 xy=(uv-center)*aspect;
    float len=length(xy);
    vec2 dir=xy/max(.001,len);
    float phase=1.-sq(1.-sat(t/54.));
    float radius=phase*150.;
    float echo=150.*(1.-sq(1.-sat((t-4.8)/54.)));
    float haze,echoHaze;
    float edge=front(where,radius,1.+radius*.017,z,rd,hub,t,haze)*(1.-smoothstep(30.,54.,t));
    float second=front(where,echo,1.3+radius*.024,z,rd,hub,t-4.8,echoHaze)*(1.-smoothstep(31.,58.,t));
    float ripple=gauss((d-radius)/3.5)*smoothstep(.1,1.4,t);
    vec2 distortion=dir*(edge-.62*second)*.023+(.5-uv)*ripple*.058;
    vec4 n=texture(Sampler2,uv*vec2(1.,.52)-vec2(t*.002,t*.019));
    distortion+=(n.rg-.5)*(.009+.017*haze)*burn;
    vec2 shaken=safeUV(uv+distortion*range*strength);
    rgb=texture(Sampler0,shaken).rgb;
    if(level>.5)rgb.rb=mix(rgb.rb,vec2(texture(Sampler0,safeUV(shaken+dir*.004)).r,
                    texture(Sampler0,safeUV(shaken-dir*.005)).b),sat((edge+ripple)*strength));
    float dark=smoothstep(0.,6.,t)*after*(.43-.18*nearEye);
    vec3 burnt=rgb*(1.-dark)*vec3(1.,1.-.41*burn,1.-.64*burn);
    float dawn=gauss(dist/(11.+phase*115.))*smoothstep(-3.,2.,radius-dist);
    float sky=step(.999998,depth);
    float toward=sat(dot(rd,normalize(hub+vec3(.0002))));
    float occlusion=smoothstep(-3.,1.,z-dot(rd,hub));
    float aura=gauss(length(rd*d-hub)/max(2.,21.+16.*phase))*occlusion;
    float tail=burn*smoothstep(0.,3.,t);
    burnt+=vec3(1.,.27,.045)*(dawn*.63+sky*(.045+.23*toward+.18*gauss(rd.y*6.)))*tail;
    burnt+=vec3(1.,.32,.037)*aura*burn*.41;
    burnt+=vec3(1.,.63,.22)*(edge*.56+second*.23)+vec3(1.,.20,.015)*(.18*haze+.12*echoHaze)*burn;
    // A torch giving way to a rolling cap. Reconstruct in world coordinates even when the viewer moves.
    float open=1.-exp(-t*.112);
    float flow=.028*t;
    float flare=1.-smoothstep(9.,52.,t);
    float up=2.+13.*open+.31*t;
    float size=(2.+open*20.+.088*t);
    {
        flame(burnt,rd,z,hub+vec3(0.,up*.61,0.),vec3(size*.63,up*.87,size*.63),
              flow*.67,1.04*burn+.16,after*.91,level);
    }
    if(level>.5){
        for(int i=0;i<3;i++){
            float turn=float(i)*2.09+.27*flow;
            vec3 lobe=hub+vec3(size*.75*cos(turn),up+size*.28*sin(2.*turn),size*.76*sin(turn));
            flame(burnt,rd,z,lobe,vec3(size*.56,size*.51,size*.52),flow*1.23+turn,
                  1.03-.95*smoothstep(3.,63.,t),after*.84,0.);
        }
    }
    flame(burnt,rd,z,hub+vec3(.014*t,up,-.031*t),size*vec3(1.08,.66,1.),
          flow,1.06-1.07*smoothstep(2.,72.,t),after,level);
    flame(burnt,rd,z,hub+vec3(0.,1.8+3.7*open,0.),vec3(size*1.53,size*.34,size*1.53),
          flow+.49,.39*burn+.64*flare,burn*.86,level);
    float white=gauss((t-1.5)/3.7);
    float centerRay=gauss(len/(.058+2.8/(1.+d)))*toward*occlusion;
    float streak=gauss(xy.y/(.0018+.007*white))*gauss(xy.x*1.4)*toward*occlusion;
    float bleaching=sat((.31+.35*nearEye)*white*(.36+.64*toward)*strength);
    burnt=mix(burnt,vec3(1.,.928,.8),bleaching);
    burnt+=vec3(1.,.88,.59)*(aura*white*.64+streak*(white+flare*.4)+centerRay*(white+flare*.7))*strength;
    if(level>.5)burnt=ashes(burnt,uv*aspect,t,smoothstep(7.,26.,t)*after*(.17+.74*nearEye));
    burnt=max(burnt,vec3(0.));
    burnt=1.02*burnt/(1.+.31*burnt);
    fragColor=vec4(mix(rgb,burnt,range*after*mix(.66,1.,sat(level))),1.);
}
