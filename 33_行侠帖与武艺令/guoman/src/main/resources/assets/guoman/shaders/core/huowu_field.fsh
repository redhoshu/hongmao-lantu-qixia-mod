#version 150
uniform sampler2D Sampler0; // signed brush atlas, 18 cels
uniform sampler2D Sampler1; // turbulent air
uniform vec4 PassData; // material, source frame, envelope, cel / angle / inside
uniform mat4 View;
in vec2 uv;
in vec3 normal;
in vec3 pos;
out vec4 fragColor;

float band(float d,float w){float v=d/w;return exp2(-1.44*v*v);}
mat2 rot(float a){return mat2(cos(a),sin(a),-sin(a),cos(a));}
vec4 air(vec2 x){return texture(Sampler1,fract(x));}
vec4 brush(){
    float cel=PassData.w;
    vec2 cell=vec2(mod(cel,4.),floor(cel/4.));
    vec3 field=texture(Sampler0,(cell+clamp(uv,.005,.995))/vec2(4,5)).rgb;
    float d=(.5-field.r)*42.5;
    float w=(.5-field.g)*42.5;
    float pixel=min(3.3,.44*fwidth(d));
    float halo=field.b*(.71+.24*air(uv*2.23+PassData.y*.11).r)+.49*band(max(0.,w),4.7);
    float rind=1.-smoothstep(2.4,7.3+pixel,d);
    float amber=1.-smoothstep(-.61,2.82+pixel,d);
    float hot=1.-smoothstep(-1.57-pixel,1.04+pixel,d);
    float ash=1.-smoothstep(-.51,1.55,w);
    vec3 flame=mix(vec3(1.,.085,.008),vec3(1.,.594,.206),.79*ash);
    flame=mix(flame,vec3(1.,.062,.011),rind*.953);
    flame=mix(flame,vec3(1.,.526,.071),amber);
    flame=mix(flame,vec3(1.,.98,.498),hot);
    return vec4(flame,min(1.,max(ash*.887,rind)+.67*halo+hot));
}
vec4 wheel(){
    float f=PassData.y-1053.;
    vec2 p=(uv-.5)*1.082;
    float r=length(p);
    if(r>.539)discard;
    float a=atan(p.y,p.x),turn=a+.74*r-.104*f;
    vec2 q=rot(-.119*f+3.65*r)*p;
    vec4 n=air(q*1.42+.616);
    float w=r+.016*sin(a*3.+.35*f)+.022*cos(a-4.*r+.31*f)+.012*(n.r-.5);
    float streak=0.,fog=.16*n.g;
    float aa=min(.013,.5*fwidth(r));
    for(int j=0;j<12;j++){
        float i=float(j);
        float phase=turn+i*1.964+.5*sin(f*.34+i);
        float arc=.5+.5*cos(phase);
        float e=.051+.039*i+.013*sin(phase*2.+i)+.026*cos(phase+.11*f);
        float d=w-e;
        float thickness=.0026+.005*arc*arc+.007*smoothstep(.28,.59,r)+aa;
        streak+=band(d,thickness)*(.12+.7*arc*arc*arc);
        fog+=band(d,.028)*(.066+.13*arc*arc);
    }
    float link=pow(.5+.5*cos(4.*(a+PassData.w)),3.);
    float flare=band(w-.301,.038)*(.5+.61*link);
    vec3 color=mix(vec3(.52,.21,.623),vec3(.961,.561,1.),flare);
    color=mix(color,vec3(1.,.918,.989),smoothstep(.05,.79,streak));
    float fade=(1.-smoothstep(.413,.537,r))*smoothstep(.04,.154,r);
    return vec4(color,min(.91,streak+.66*fog+.31*flare)*fade);
}
vec4 ward(){
    vec3 n=normalize(normal);
    vec3 v=normalize(mat3(View)*n);
    float facing=dot(v,normalize(-pos));
    bool inside=PassData.w>.5;
    if((facing<0.)!=inside)discard;
    float f=PassData.y;
    // Follow the measured formation, then slow the texture clock during the
    // reaction cut. The dome stays attached to the world as the viewer orbits.
    float t=min(f,1962.)-1902.+max(f-1962.,0.)*.089;
    vec3 m=n;
    m.xz=rot(.043*t)*m.xz;
    m.xy=rot(.29*sin(.086*t))*m.xy;
    vec2 q=m.xy*.553+.31*m.z+vec2(.035*t,-.014*t);
    vec4 dust=air(q);
    vec4 vapour=air(.748*m.yz+vec2(-.021*t,.019*t)+.113*dust.r);
    float smoke=.64*dust.r+.36*vapour.g;
    float lid=-.91+2.22*smoothstep(1902.,1925.,f);
    float d=-n.y+.332*(dust.r-.5)-lid;
    float cap=1.-smoothstep(-.241,.176,d);
    float edge=pow(1.-clamp(abs(facing),0.,1.),1.76);
    float glint=band(d,.08);
    float ripple=band(abs(facing)-.38,.198)*(.5+.48*dust.r);
    vec3 cloud=mix(vec3(.274,.081,.574),vec3(.148,.862,.973),smoothstep(.301,.727,smoke));
    cloud+=vec3(.204,.207,.181)*smoothstep(.596,.859,smoke);
    cloud+=vec3(.226,.117,.227)*(.12+.58*vapour.b);
    cloud+=vec3(.147,.38,.364)*(ripple+.82*edge+1.12*glint);
    cloud+=vec3(.082,.272,.286)*smoothstep(.52,.93,n.y);
    float gain=.18+.393*smoothstep(.267,.773,.54*dust.g+.46*smoke);
    float strength=gain*(1.-.57*smoothstep(.66,.99,abs(facing)))+.432*edge+.32*ripple+.31*glint;
    return vec4(clamp(cloud,0.,1.),min(.94,cap*strength)*(.94+.06*cos(.97*t))*(inside?.29:1.));
}
vec4 shaft(){
    float f=PassData.y;
    float h=1.-uv.y;
    float t=.014*(f-1520.);
    float glow=1.-smoothstep(1547.,1800.,f);
    float crown=smoothstep(.77,1.,h);
    float foot=exp2(-42.*h);
    float w=(.075+.041*glow+.068*foot+.047*crown);
    float x=2.*(uv.x-.5)*2.26/(1.+1.41*h);
    vec4 n=air(vec2(x*.21+.172*t,uv.y*6.44-1.24*t));
    float smudge=air(vec2(x*.88-.14*t,h*19.31+.45*t+.14*n.r)).r;
    float d=abs(x+(.021+.026*glow)*(n.r-.5));
    float e=d/w-(n.r-.5)*.37-(smudge-.34)*.29;
    float aa=min(.45,fwidth(e)*.62);
    float core=1.-smoothstep(.49-aa,.84+aa,e);
    float red=1.-smoothstep(.68-aa,1.74+aa,e);
    float wide=band(d,.38+.17*crown+.19*foot);
    float gain=(.289+.43*n.g+.151*smudge)*wide;
    vec3 c=mix(vec3(1.,.133,.022),vec3(1.,.563,.009),red);
    c=mix(c,vec3(1.,.991,.237+.236*smudge),core);
    float tip=band(uv.y-PassData.w,.024);
    c+=vec3(.271,.223,.107)*(tip+foot*red);
    float v=(max(red*.752,core)+gain*.64+.12*tip*wide)*(1.-smoothstep(.74,.994,d));
    c=mix(c,vec3(1.,.95,.52),smoothstep(.921,.999,h));
    v*=smoothstep(.002,.048,uv.y);
    if(PassData.w<.999)v*=1.-smoothstep(PassData.w-.018,PassData.w,uv.y);
    return vec4(c,min(.992,v)*(.81+.169*glow));
}
vec4 flare(){
    vec2 p=uv*2.-1.;
    float r=length(p);
    float t=.032*(PassData.y-1520.);
    float v=air(rot(.454*t+r)*p*1.42+.5).r;
    float d=r+.092*(v-.5);
    float spark=band(d-.714,.065);
    float lava=1.-smoothstep(.513,.865,d);
    vec3 fire=mix(vec3(1.,.064,.014),vec3(1.,.905,.063),lava);
    fire+=vec3(.12,.44,.16)*spark;
    return vec4(fire,(1.-smoothstep(.738,.979,d))*(.487+.337*v+.176*spark));
}
void main(){
    vec4 c;
    if(PassData.x<.5)c=brush();
    else if(PassData.x<1.5)c=wheel();
    else if(PassData.x<2.5)c=ward();
    else if(PassData.x<3.5)c=shaft();
    else if(PassData.x<4.5)c=flare();
    else{
        vec2 cell=floor(uv*7.)/7.;
        float grain=.72+.51*air(cell*.82).r;
        c=vec4((normal*.5+.5)*grain,1.);
    }
    c.a*=PassData.z;
    if(c.a<.004)discard;
    fragColor=c;
}
