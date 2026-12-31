#version 150
uniform sampler2D Sampler0; // silk
uniform sampler2D Sampler1; // mist
uniform float FlowTime;
uniform float Pass; // 0: film/direct, 1: emitted light, 2: reflective cores only, 3: fire cloud albedo
in vec2 uv;
in vec4 tint;
out vec4 fragColor;

void main() {
    float t = FlowTime;
    float density = 1.0;
    float heat = 0.0;
    float seed = dot(tint.rgb, vec3(0.37, 0.67, 0.19));
    // UV bands: ribbons 0..1, billows 2..3, unlit solids 4, annuli 6..7.
    // 8..9: a stroke with a bright cutting edge and a frayed, receding inner rim.
    // Polar noise sampled on an in-world plane. 10 flame, 12 cyclone mouth,
    // 14 concave ward, 16 expanding dust. All modes use a soft outer edge.
    // 40: inked solid props. Render the dyed surface once, with only a small emissive part.
    if(uv.y>39.5){
        if(Pass>2.5||Pass<.5){
            if(tint.a<.03)discard;
            fragColor=tint;
        }else{
            if(Pass>1.5)discard;
            fragColor=vec4(tint.rgb*(.076*tint.a),.076*tint.a);
        }
        return;
    }
    if (uv.y > 9.5) {
        int band = int(floor((uv.y-9.5)*0.5));
        vec2 p = 2.0*(uv-vec2(0.5,10.5+2.0*float(band)));
        float r = length(p);
        if(r>=1.0) discard;
        float a = atan(p.y,p.x);
        vec2 dir = p/max(0.001,r);
        float w = r*4.7-t*1.62;
        vec2 spin = mat2(cos(w),sin(w),-sin(w),cos(w))*p;
        float grain=texture(Sampler1,spin*.67+vec2(seed,-.26*t)).r;
        float grit=texture(Sampler1,spin*1.92-vec2(t*.18,.17)).r;
        float fog=texture(Sampler1,p*.62-vec2(t*.1,t*.35)).r;
        float clump=grain*.62+grit*.38;
        float feather=1.0-smoothstep(.67,.99,r);
        if(band==0){
            float flicker=1.0-smoothstep(.19,.85,r+(fog-.49)*.44+grit*.16);
            float inner=exp2(-8.0*r*r);
            density = feather*(.23+.76*fog+.63*clump)*(.31+.83*flicker) + inner*.53;
            heat=inner*.48*flicker;
        }else if(band==1){
            float arm = .5+.5*sin(5.0*a-15.0*r+4.7*t+grain*3.6);
            float filament=pow(arm,4.0)*(.41+.79*grit);
            float eye=exp2(-42.0*r*r);
            density=feather*(.34+.71*grain+.36*filament)*(.35+.77*arm)+eye*.91;
            heat=.54*eye+.35*filament;
        }else if(band==4){
            // Multiple spiral ridges share the same axis, with a rolling, darker outer lip.
            // Angular warping vanishes at the eye, so no visible polar seam travels over the core.
            float t0=t*.25;
            vec2 q=mat2(cos(t0),sin(t0),-sin(t0),cos(t0))*p;
            float b=texture(Sampler1,q*1.1+vec2(.01*t,.4)).r;
            float warp=texture(Sampler1,q*3.13-vec2(.027*t,.21)).r;
            float ma=5.0*a-20.0*r+1.2*t+2.03*b+warp;
            float ring=.5+.5*sin(ma);
            float lip=.5+.5*sin(2.0*ma+3.9*warp+.54);
            float cap=1.0-smoothstep(.82+.11*b,.9999,r);
            float eye=exp2(-90.0*r*r);
            float ridges=ring*.49+lip*.17+.34*warp;
            density=cap*(.40+.44*b+.6*ridges+.2*(1.0-r))+.55*eye;
            heat=.42*eye;
            vec3 warm=mix(vec3(.52,.065,.016),vec3(1.0,.41,.046),.53+.41*ring);
            warm=mix(warm,vec3(1.,.77,.25),.92*pow(ridges,2.3)+.52*eye);
            float opacity=clamp(density*tint.a,0.,1.);
            if(Pass>2.5){
                if(opacity<.085) discard;
                // The eye stays luminous. Red ochre at the rim separates its
                // silhouette from the sky even before the additive pass.
                vec3 ash=mix(vec3(.26,.019,.005),vec3(.96,.235,.019),.13+.73*pow(ring,1.04)+.13*warp);
                vec3 ember=mix(ash,warm,.13+.30*ridges);
                fragColor=vec4(ember,min(.94,opacity*1.1)*smoothstep(.085,.22,opacity));
                return;
            }
            if(opacity<(Pass>1.5?.17:.003)) discard;
            if(Pass>.5)opacity*=.28+.44*pow(ridges,2.7)+.28*eye;
            vec3 cloud=mix(warm,vec3(1.,.95,.61),heat);
            fragColor=vec4(Pass>.5?cloud*opacity:cloud,opacity);
            return;
        }else if(band==5){
            // The paired cast grows from violet vapour to a red-hot spiral.
            // tint.r and .g are ignition and contraction, authored in film frames.
            float rise=tint.r,ignite=tint.g;
            float angle=4.*a-17.8*r+grain*2.25+2.49*t;
            float wake=.5+.5*sin(angle+1.21*grit);
            float torus=pow(wake,2.31);
            float horizon=1.-smoothstep(.702+.165*grain,.999,r);
            vec2 trail=mat2(cos(2.*w),sin(2.*w),-sin(2.*w),cos(2.*w))*p;
            vec3 ice=vec3(.218,.161,.376)+vec3(.263,.195,.286)*fog;
            vec3 cinder=mix(vec3(.412,.103,.053),vec3(.976,.455,.167),.13+.643*wake+.26*grit);
            float face=exp2(-5.8*r*r);
            vec3 warm=mix(cinder,vec3(1.,.647,.275),(.27+.3*grain)*face);
            float dust=texture(Sampler1,trail*5.4+vec2(.025*t,.26)).r;
            float sparks=smoothstep(.62,.92,dust+.16*torus)*smoothstep(.36,.8,grit+.21*grain);
            float flare=ignite*exp2(-86.*r*r);
            vec3 color=mix(ice,warm,rise)+vec3(.483,.312,.149)*flare;
            float opacity=clamp((.51+.34*clump+.31*torus)*horizon*tint.a,0.,1.);
            if(Pass>2.5){
                if(opacity<.085)discard;
                fragColor=vec4(color,min(.979,1.21*opacity)*smoothstep(.085,.19,opacity));
                return;
            }
            float corona=.058+.23*torus+.23*face+ignite*(sparks*face*1.87+.54*flare);
            opacity*=Pass>.5?min(1.,corona):1.;
            if(opacity<(Pass>1.5?.17:.003))discard;
            color+=vec3(1.,.575,.15)*sparks*ignite+vec3(.13,.25,.078)*torus;
            fragColor=vec4(Pass>.5?color*opacity:color,opacity);
            return;
        }else if(band==6){
            // Radial speed strokes. Integer harmonics keep the left seam closed.
            float s1=sin(29.*a+2.6*cos(6.*a)+.26*sin(5.*t));
            float s2=sin(53.*a-1.39*cos(9.*a)+.2*cos(3.*t));
            float fragment=smoothstep(.12,.56,r+.09*s2)*feather;
            float beam=.75*pow(max(0.,s1),5.)+.58*pow(max(0.,s2),13.);
            density=fragment*(.14+beam)*(.73+.23*cos(9.*r-17.*t+3.*s2)+.31*grit);
            heat=.45*beam;
        }else if(band==7){
            float z=sqrt(max(.0001,1.-r*r));
            vec2 map=p/(.39+z);
            float cloud=texture(Sampler1,map*.45+vec2(.26*t,.21*t)).r;
            float arch=sin(3.4*map.y+9.*grain+5.7*cloud+1.6*t);
            float rim=exp2(-483.*(r-.923)*(r-.923));
            float charge=pow(.5+.5*arch,5.)*(.16+grit);
            float vein=texture(Sampler1,map*.92+vec2(-.47*t,.19*t)).r;
            float d=abs(.5-cloud+.26*(vein-.5));
            float pulse=pow(max(0.,.5+.5*sin(16.*d+4.*vein+t*7.9)),5.);
            density=(1.-smoothstep(.925,.996,r))*(.11+.69*cloud+.18*grain+.48*rim+.49*charge+.32*pulse);
            heat=.31*pow(cloud,3.)+.13*rim+.36*charge+.32*pulse*grit;
        }else if(band==8){
            float tongue=texture(Sampler1,vec2(2.81*p.x+.49*fog,.39*p.y-.7*t)).r;
            float blaze=abs(p.x)+.34*(tongue-.5)+.14*(grain-.5)+.22*abs(p.y);
            float taper=1.-smoothstep(.36,.86,blaze);
            density=(1.-smoothstep(.53,.997,r))*taper*(.58+.67*grain+.6*tongue);
            heat=.51*exp2(-8.*blaze*blaze);
        }else if(band==9){
            float eddy=6.*a-23.*r+6.*t+1.55*grain;
            float rib=pow(.5+.5*sin(eddy),5.);
            float whorl=.5+.5*cos(2.*eddy+4.*grit);
            density=(.19+rib*.87+.24*whorl)*smoothstep(.11,.28,r)*feather*(.23+.91*grain);
            heat=.45*pow(rib,3.);
        }else if(band==11){
            // Billowing coloured shell. Flow bends with depth and splits the wall into cells.
            float z=sqrt(max(.0001,1.-r*r));
            vec2 bend=p/(.64+.42*z)+vec2(.22*grain-.11,.06*grit-.03);
            float a0=texture(Sampler1,bend*.63+vec2(t*.24,.1*t)).r;
            float a1=texture(Sampler1,bend*1.67+vec2(-t*.31,t*.23)).r;
            float cells=clamp(.66*a0+.34*a1+.31*(fog-.5),0.,1.);
            float edge=r+.10*(cells-.48);
            float rim=exp2(-192.*(edge-.861)*(edge-.861));
            float billow=smoothstep(.29,.71,cells);
            density=(1.-smoothstep(.871,1.,edge))*(.18+.83*billow+.36*rim+.19*grit);
            heat=.48*billow*billow+.14*rim;
        }else if(band==12){
            // A flaming drop folds into a tight wheel rather than a uniform halo.
            float whorl=sin(5.*a-19.*r-4.8*t+2.28*grain);
            float wick=exp2(-14.*abs(whorl)*abs(whorl));
            float core=abs(p.x)+.24*(fog-.42)+.18*abs(p.y);
            float trace=exp2(-195.*(core-.46)*(core-.46));
            float glow=(1.-smoothstep(.25,.69,core))*(.32+.42*grain);
            density=feather*(glow+.44*trace+wick*(.37+.52*grit));
            heat=.2*trace+.43*wick+.21*glow;
        }else if(band==10){
            float chine=abs(p.y)+.07*grit;
            float frost=texture(Sampler1,vec2(.27*p.x-.74*t,2.3*p.y+grain*.35)).r;
            density=feather*(.18+.92*frost)*(.32+.65*grain)*exp2(-5.*chine*chine);
            heat=.64*exp2(-22.*chine*chine);
        }else if(band==2){
            float rim=exp2(-104.0*pow(abs(r-.835+.057*(fog-.43)),2.0));
            float volt=sin((grain+grit)*7.2+a*3.0+t*4.5);
            density=(1.0-smoothstep(.82,.989,r))*(.78*rim+.13+.42*clump*clump+.23*pow(abs(volt),12.0));
            heat=.43*rim;
        }else{
            float b=length(p)-.74+.32*(fog-.5)+.17*(grit-.53);
            density=(1.0-smoothstep(-.28,.09,b))*(.31+.81*clump+.27*fog);
            heat=.24*exp2(-5.0*r*r);
        }
    } else if (uv.y > 7.5) {
        float x = uv.x + seed;
        float y = clamp(uv.y - 8.0, 0.0, 1.0);
        float vapor = texture(Sampler1, vec2(x * 0.47 - t * 0.5, y * 0.8 + seed)).r;
        float thread = texture(Sampler0, vec2(x - t * 1.5, y + vapor * (1.0-y) * 0.3)).r;
        float h = y + (vapor - 0.48) * 0.42 * (1.0-y);
        float edge = 1.0 - smoothstep(0.012, 0.065 + min(0.08, fwidth(y)), abs(y-0.925));
        float cut = smoothstep(0.125, 0.94, h) * (1.0 - smoothstep(0.96, 1.0, y));
        float hair = exp2(-1950.0 * pow(abs(h-0.66-0.03*sin(x*11.0-t*7.0)),2.0));
        density = cut * (0.32 + thread * 0.84 + vapor * 0.46) + 0.84*edge + hair*0.52;
        heat = 0.87*edge + 0.2*hair;
    } else if (uv.y < 1.5 || uv.y > 5.5) {
        bool ring = uv.y > 5.5;
        float y = (uv.y - (ring ? 6.5 : 0.5)) * 2.0;
        float x = uv.x + seed;
        float mist = texture(Sampler1, vec2(x - t * 0.25, y * 0.48 + t * 0.125)).r;
        float bend = (mist - 0.5) * 0.22;
        float threads = texture(Sampler0, vec2(x - t * 1.25, y * 0.67 + bend + seed)).r;
        float d = abs(y + bend * 0.3);
        float core = exp2(-(ring ? 82.0 : 14.0) * d*d);
        float skirt = 1.0 - smoothstep(0.0, 1.0, abs(y));
        density = skirt * (0.17 + mist * 0.37 + threads * 1.42) + core * 0.53;
        heat = core * (0.18 + threads * 0.32);
        if (ring) {
            density *= 0.87 + 0.13 * sin(6.283185 * (x * 3.0 - t));
            heat += core * 0.42;
        }
    } else if (uv.y < 3.5) {
        vec2 p = (uv - vec2(0.5, 2.5)) * 2.0;
        float r = length(p);
        if (r >= 1.0) discard;
        float a = t * 0.785398 - r * 2.5;
        vec2 swirl = mat2(cos(a), sin(a), -sin(a), cos(a)) * p;
        float mist = texture(Sampler1, swirl * 0.64 + seed + t * 0.125).r;
        float rays = texture(Sampler0, vec2(r - t * 0.75, swirl.y + mist * 0.16)).r;
        density = (1.0 - smoothstep(0.0, 1.0, r)) * (0.28 + mist * 0.69 + rays * 0.51)
                + 0.55 * exp2(-18.0 * r*r);
        heat = 0.64 * exp2(-26.0 * r*r);
    }
    // Attenuate overlapping ribbons as the first-person camera crosses the emitter.
    if (Pass > 0.5) density *= smoothstep(0.18, 0.94, 1.0 / max(gl_FragCoord.w, 0.0001));
    float opacity = clamp(tint.a * density, 0.0, 1.0);
    if (opacity < (Pass > 1.5 ? 0.17 : 0.003)) discard;
    vec3 rgb = mix(tint.rgb, vec3(1.0), clamp(heat, 0.0, 1.0));
    fragColor = vec4(Pass > 0.5 ? rgb * opacity : rgb, opacity);
}
