#version 150
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec4 Lens;
uniform vec4 Floor;
uniform vec3 Weather;
in vec2 uv;
out vec4 fragColor;
float puff(vec2 p){return texture(Sampler1,p).r;}
float ridge(float x,float w){return exp2(-x*x*w);}
void main(){
    if(Weather.y<-.5){fragColor=vec4(texture(Sampler0,uv).rgb,Weather.z);return;}
    float frame=Weather.x;
    int art=int(Weather.y+.5);
    float t=frame/30.;
    float w=Lens.x,b=Lens.y,pan=Lens.w;
    vec2 q=vec2((uv.x-.5)*min(1.17,w*.5),.5-uv.y);
    q=mat2(cos(b),-sin(b),sin(b),cos(b))*q;
    vec2 a=q*(.64+.19*Lens.z)+.5;
    float x=pan*.042+.024*sin(t*.72);
    vec2 d=vec2(x,clamp(Floor.w*.078-.028*Floor.z,-.09,.087));
    vec2 layerUv=clamp(a+d*.53,.002,.998);
    vec2 frontUv=clamp(q*vec2(.86,.879)+.5+d,.002,.998);
    vec3 sky=texture(Sampler0,vec2(layerUv.x,layerUv.y*.5)).rgb;
    vec4 front=texture(Sampler0,vec2(frontUv.x,frontUv.y*.5+.5));
    float e=puff(a*vec2(.93,2.6)+vec2(.021*t,.08));
    float m=puff(frontUv*vec2(.48,1.5)+vec2(-.012*t,0.));
    vec3 color=sky*(.79+.18*e);
    color=mix(color,front.rgb*(.82+.21*m),front.a);
    float d2=dot(q,q);
    float radial=exp2(-4.6*d2);
    float fog=.4*e+.6*m;
    if(art==0){
        color+=vec3(.15,.21,.29)*fog*radial;
        color+=vec3(.18,.22,.56)*ridge(q.y-.04,132.)*(1.-smoothstep(56.,67.,frame))*(.43+e);
        color+=vec3(.85,.34,.06)*radial*ridge(frame-219.,.0048)*(.37+fog);
        float air=smoothstep(57.,68.,frame)*(1.-smoothstep(296.,306.,frame));
        color=mix(color,sky*(.93+.21*e)+vec3(.087,.184,.3)*fog,.86*air);
        color+=vec3(.84,.19,.025)*radial*ridge(frame-218.,.0025)*(.36+fog);
        color+=vec3(.38,.09,.04)*radial*ridge(frame-324.,.018)*(.31+fog);
        float overhead=smoothstep(64.,65.,frame)*(1.-smoothstep(93.,94.,frame));
        color=mix(color,vec3(.067,.132,.19)*(.57+fog),.91*overhead);
        color+=vec3(.16,.037,.019)*radial*overhead;
    }else if(art==1){
        float shaft=puff(vec2((a.x+.074*a.y)*2.73,.41+t*.06));
        color+=vec3(.55,.32,.075)*shaft*radial*(.52+m);
    }else if(art==2||art==7||art==5){
        color+=vec3(.36,.186,.093)*radial*fog;
        if(art==7){
            // Close rock face at the ravine. Alternating ridges slide along the cliff,
            // leaving the path and the foreground attackers in silhouette.
            vec2 rock=vec2(a.x+.32*a.y,a.y);
            float cracks=puff(vec2(rock.x*2.96,rock.y*.48)+vec2(0.,.021*t));
            float tone=sin(31.*rock.x+3.7*cracks+1.4*m);
            vec3 stone=mix(vec3(.092,.088,.112),vec3(.68,.47,.244),smoothstep(-.91,.68,tone)*(.5+.57*cracks));
            stone+=vec3(.29,.23,.13)*smoothstep(.86,1.,tone)*e;
            stone=mix(stone,vec3(.04,.13,.114),.68*smoothstep(.46,.97,a.y+.24*e));
            color=mix(color,stone,.81);
        }
        if(art==2){
            float sun=smoothstep(-.41,.34,-q.x+.24*q.y);
            color+=vec3(.26,.22,.12)*sun*(m+.11);
        }
        color+=vec3(.19,.175,.124)*e*smoothstep(-.04,.47,q.y);
        if(frame>1052.&&frame<1125.)color=mix(color,vec3(.85,.74,.71),min(.82,smoothstep(.12,.76,a.y)*fog*1.21));
    }else if(art==3){
        color+=vec3(.13,.09,.31)*fog*radial;
        float shafts=puff(vec2(1.9*(a.x-.1*a.y),.23+.06*t));
        color=mix(color,vec3(.135,.265,.57)+vec3(.34,.46,.46)*shafts*radial,.73*(1.-smoothstep(840.,880.,frame)));
        float skyFlash=smoothstep(935.,950.,frame);
        color=mix(color,vec3(.075,.21,.52)+vec3(.21,.37,.42)*fog*radial,skyFlash*.85);
        color+=vec3(.075,.051,.22)*ridge(q.x-.31+.051*q.y,127.)*(1.-skyFlash);
    }else if(art==4){
        float blink=.45*ridge(frame-1213.,.29)+.48*ridge(frame-1226.,.33)
                    +.53*ridge(frame-1332.,.166)+.55*ridge(frame-1351.,.165);
        float lift=smoothstep(1249.,1276.,frame)*(1.-smoothstep(1316.,1322.,frame));
        color+=vec3(.16,.37,1.)*(.07+.36*fog+blink)*radial;
        color+=vec3(.08,.17,.85)*lift*exp2(-10.*d2)*(.43+fog);
    }else if(art==6){
        float flush=smoothstep(1404.,1446.,frame);
        color=mix(color,vec3(1.,.63,.84),.89*flush*radial+.1);
        color+=vec3(.45,.075,.38)*flush*radial*(.41+m);
    }
    float h=Floor.y-uv.y+.038*Lens.z;
    float visible=1.-smoothstep(.1,1.43,Floor.z);
    if(art==6||art==3)visible=0.;
    if(h>-.03&&visible>.005){
        float depth=1./max(.11,.21+h);
        vec2 st=vec2((uv.x-Floor.x)*w*depth,depth);
        float dust=puff(st*vec2(.83,.68));
        float g=.64*puff(st*.21)+.36*dust;
        vec3 earth=mix(vec3(.167,.106,.103),vec3(.536,.382,.209),g);
        if(art==0||art==4)earth=earth.bgr*vec3(.77,.89,.73);
        else if(art==1)earth=mix(earth,vec3(.16,.33,.37),.48);
        else if(art==3||art==5)earth=mix(earth,vec3(.31,.21,.41),.5);
        float v=smoothstep(-.03,.022,h+(dust-.5)*.023)*visible;
        color=mix(color,earth,v);
        vec2 dist=(uv-Floor.xy)*vec2(w,3.51);
        color*=1.-.48*exp2(-36.*dot(dist,dist))*v;
    }
    color*=1.-.51*smoothstep(.07,.52,d2);
    color*=.965+.036*Weather.z;
    fragColor=vec4(color,1.);
}
