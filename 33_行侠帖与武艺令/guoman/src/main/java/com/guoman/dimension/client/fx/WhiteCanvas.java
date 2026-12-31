package com.guoman.dimension.client.fx;

import com.google.gson.Gson;
import com.guoman.dimension.client.rig.FirePose;
import com.guoman.dimension.volumes.qixia.epic.ArtScore;
import com.guoman.dimension.volumes.qixia.epic.WhiteScore;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import static java.lang.Math.*;

/** Local-space version of the film choreography. No state between frames; it is safe to
 * move backward, render a mirrored caster or borrow a single cue at a different speed. */
final class WhiteCanvas extends ArtGeometry {
    private static final int IVORY=0xffffdf;
    private final MartialLibrary.Drawing draw;
    private final Vector3f body,foot,palm,other,heel,edge,boot,back;
    private final float f,angle,scale;
    private final int samples;
    private static Vector3f local(Vector3f raw,float yaw,Vector3f fallback){
        return raw==null?fallback:new Vector3f(raw).rotateY(yaw);
    }
    WhiteCanvas(Matrix4f axes,float yaw,int quality,MartialLibrary.Drawing drawing){
        super(axes,quality);
        draw=drawing;f=draw.source;angle=f*.125f;samples=8+quality*5;
        float h=draw.actor.getBbHeight();
        scale=Math.clamp(h/1.95f,.62f,1.44f);
        body=v(0,h*.54f+draw.lift,0);foot=v(0,.06,0);
        palm=local(draw.right,yaw,off(body,-.42,.03,.49));
        other=local(draw.left,yaw,off(body,.42,.03,.49));
        heel=local(draw.hilt,yaw,palm);
        edge=local(draw.tip,yaw,off(heel,-.24,1.17,.38));
        var a=local(draw.bootR,yaw,v(-.26,.27+draw.lift,.31));
        var b=local(draw.bootL,yaw,v(.26,.27+draw.lift,.31));
        if(a.z+.38f*a.y>b.z+.38f*b.y){boot=a;back=b;}
        else{boot=b;back=a;}
    }
    void paint(){
        if(draw.single!=null){paint(draw.single);return;}
        for(var layer:draw.white.layers()){
            if(draw.duel && draw.defender!=WhiteScore.defender(layer))continue;
            if(f>layer.on()&&f<layer.off())paint(layer);
        }
    }
    private void paint(ArtScore.Layer l){
        float k=draw.opacity*l.strength(f),u=l.progress(f);
        if(k<.005f)return;
        int rgb=draw.override<0?l.color():draw.override;
        // In the real duel the sky and the large-area wind field are independent of the
        // two limbs. Keep them legible instead of drawing a second opaque caster cloud.
        if(draw.duel)k*=switch(l.shape()){
            case "mist_dome","wind_spout","sun_pillar","solar_eye","wind_skirt","fire_shell","ash_billows"->.42f;
            case "echo_ring","echo_rank","white_flash","light_lance"->.52f;
            default->1f;
        };
        switch(l.shape()){
            case "splinters" -> {
                var cut=mix(heel,edge,.56f);
                for(int j=0;j<samples;j++){
                    float t=sat(u*1.34-.28*noise(j+8)),side=(j%2==0?1:-1),a=noise(j+14)*2-1;
                    var piece=off(cut,side*(.06+2.5*t*(.44+noise(j+4))),t*(1.8+a*2)-2.65*t*t,.22+t*(1.2-2*noise(j+63)));
                    chip(piece,.024f+j%4*.008f,.044f+.21f*noise(j+56),j+t*8,a+t*5,rgb,k);
                    line(piece,off(piece,-.45*side*t,.35*t*t,.05),.028f,rgb,k*.65f);
                }
            }
            case "blade_glint" -> {
                core(heel,edge,.055f,rgb,k);
                var glint=mix(heel,edge,.03f+u*.956f);
                flash(glint,.48f*scale,rgb,k*1.16f,u*2);
                line(off(glint,-.58,.03,0),off(glint,.58,-.03,0),.022f,IVORY,k);
                mist(glint,.42f,.32f,rgb,.73f*k);
            }
            case "parry_sparks" -> sparks(l.on()==391?boot:mix(heel,edge,.64f),u,rgb,k);
            case "blade_arc" -> {
                int id=l.on();
                boolean rise=id==1848,flat=id==1305;
                var guide=flat?v(.1,1,-.22):rise?v(.88,.16,.2):
                        id==1874?v(.59,-.47,.33):v(.13,.62,.69);
                float arc=id==456||id==1874?-2.49f:rise?2.21f:2.79f;
                slash(heel,edge,guide,arc,rgb,k);
                // Foreshortened strokes need a soft transverse arc seen down the blade.
                if(flat||id==1874){
                    mist(edge,.374f,.20f,rgb,.48f*k);
                    crescent(mix(heel,edge,.61f),.674f,.349f,angle*.44f,3.10f,.13f,.33f,.28f,.125f,rgb,.76f*k);
                }
                if(id==456)slash(other,off(other,-1.13,.32,.61),v(.15,.62,-.7),-arc,rgb,k*.81f);
                core(mix(heel,edge,.23f),edge,.053f,rgb,k*.85f);
                flash(edge,.28f,rgb,k,angle);
            }
            case "ground_pulse" -> {
                var p=l.on()==132?v(edge.x,foot.y,edge.z):foot;
                float rad=.24f+(l.on()>1000?4.41f:2.43f)*u;
                ground(p,rad,.93f,rgb,k,.13f);
                ground(p,rad*.76f,.93f,rgb,.64f*k,.035f);
                for(int j=0;j<samples;j++){
                    float a=j*PI2/samples,t=.23f+noise(j)*.55f;
                    var point=off(p,c(a)*rad,.12+s(u*PI)*t*.45,s(a)*rad);
                    veil(point,3,t,.43f,rgb,.47f*k,a,true);
                    if(j%3==0)line(p,point,.032f,rgb,k*.58f);
                }
                flash(p,.71f,rgb,k*(1-u),angle);
            }
            case "foot_sweep" -> {
                crescent(mix(boot,body,.36f),.93f,.79f,4.32f*u,3.23f,.19f,.51f,.26f,.17f,rgb,k);
                if(l.on()>300)crescent(back,.71f,.56f,2.2f-4*u,-2.45f,.3f,-.41f,.38f,.19f,rgb,k);
                mist(boot,.56f,.22f,rgb,.68f*k);
            }
            case "kick_train","kick_impact" -> {
                float age=FirePose.kickAge(f);
                float beat=sat(1-abs(age-.24)*.29);
                if(l.shape().equals("kick_impact")){
                    sparks(boot,sat((age+1)/4),rgb,beat*k);
                    ellipse(boot,.27f+.04f*age,.24f+.04f*age,.32f,.25f,rgb,k*beat,.055f);
                }else{
                    float z=1.2f+s(u*23)*.36f;
                    slash(mix(body,back,.58f),boot,v(.72,-.1,.66),1.6f,rgb,k*(.58f+.42f*beat));
                    mist(boot,.26f,.18f,rgb,.78f*k);
                    for(int i=0;i<3;i++){
                        float d=i*.1f;
                        var hook=off(boot,-.4+.22*i,-.17+d,.06);
                        crescent(hook,.48f+d,.55f+d,z+angle*.67f-i*.22f,2.57f,.36f,.47f,.52f,.126f,rgb,k*(.54f+beat*.46f));
                    }
                    core(back,boot,.062f,rgb,.51f*k);
                }
            }
            case "knockback" -> {
                for(int j=0;j<3;j++){
                    float t=sat(u*1.42-.19*j);
                    if(t<=0)continue;
                    var p=off(body,0,0,.38+2.83*t);
                    ellipse(p,.24f+1.47f*t,.29f+1.24f*t,.12f,-.12f,rgb,(1-.58f*t)*k,.09f);
                    if(j==0){veil(p,6,2.21f,2.08f,rgb,k*.45f,t,false);helix(p,t,.76f,1.78f,rgb,k*.4f,2,.06f,.89f);}
                }
            }
            case "flying_steel" -> {
                for(int i=0;i<8;i++){
                    float a=i*PI2/8+angle*.77f;
                    float r=.67f+1.88f*sat(3*u);
                    var root=off(body,c(a)*r,.47*s(a*2)+u*.84,s(a)*r);
                    var point=off(root,.96*c(a+.73),.74*s(3*a+angle),.96*s(a+.73));
                    sword(root,point,.07f,rgb,k,true,false);
                    line(root,off(root,s(a)*.49,-.17,-c(a)*.49),.055f,rgb,k);
                }
            }
            case "ember_coil" -> {
                helix(body,angle,1.39f,2.65f,rgb,k,3,.156f,.91f);
                for(int j=0;j<samples;j++){
                    float t=wrap(f*.027+j*.618),a=angle+PI2*t;
                    var p=off(body,1.32*c(a),2.5*(t-.5),1.32*s(a));
                    flash(p,.14f,rgb,k*.83f,a);
                }
            }
            case "wind_skirt" -> {
                for(int i=0;i<4;i++){
                    float a=-angle*1.14f+i*1.57f;
                    var anchor=off(foot,0,.12+i*.31,0);
                    crescent(anchor,2.15f-.23f*i,1.89f-.22f*i,a,-4.73f,1.43f,.13f,.52f,.28f,rgb,.91f*k);
                    veil(off(anchor,c(a)*1.71,.05,s(a)*1.71),3,1.46f,.59f,rgb,.52f*k,.14f*s(a),true);
                }
            }
            case "gravel","log_swarm","leaf_sheet" -> debris(l.shape(),rgb,k,u,l.on());
            case "wind_eye","solar_eye" -> {
                boolean sun=l.shape().equals("solar_eye");
                var hub=sun?off(body,0,2.79,0):off(body,0,.48,-.05);
                float rad=sun?2.1f+u:1.98f-.7f*u;
                veil(hub,sun?9:1,rad*1.4f,rad*1.33f,rgb,k*.88f,angle*.44f,true);
                for(int j=0;j<4;j++){
                    float a=angle+j*1.57f;
                    crescent(hub,rad,rad,a,3.94f,sun?.92f:.51f,.39f,.53f,.47f,rgb,.79f*k);
                    crescent(hub,rad*.87f,rad*.84f,a,2.66f,sun?.94f:.49f,.38f,.63f,.083f,IVORY,.68f*k);
                }
                mist(hub,rad*.48f,rad*.42f,rgb,k);
            }
            case "wind_spout","sun_pillar" -> {
                boolean fire=l.shape().equals("sun_pillar");
                // Birth of the funnel, soldiers caught in the wall, shield under pressure,
                // then the cap descends. The radius and direction change at each of the cuts.
                boolean caught=l.on()==1797,guard=l.on()==1962,descend=l.on()==2046;
                float reach=caught?5.57f:guard?4.48f:descend?6.98f-2.38f*u:fire?7.53f:6.47f;
                float bottom=caught?1.24f:guard?1.92f:descend?1.63f-.83f*u:fire?.39f:.65f;
                float top=caught?.37f:guard?2.29f:descend?1.69f:fire?2.42f:2.58f;
                float turns=guard?.89f:descend?-1.28f:fire?1.73f:2.3f;
                var axis=new Matrix4f(base).translate(foot);
                for(int i=0;i<3+detail;i++){
                    float a=i*PI2/(3+detail)-angle*(descend?-1:fire?1.32f:1);
                    FireLight.coil(axis,a,turns,.03f,reach,bottom,top,guard?.24f:.41f,rgb,k*.74f,24+detail*12);
                    FireLight.coil(axis,a+.13f,turns,.03f,reach,bottom-.03f,top-.04f,.09f,IVORY,k*.64f,24+detail*12);
                }
                for(int i=0;i<samples;i++){
                    float t=wrap(f*.013+i*.618),a=angle+i*2.4f;
                    if(descend)t=1-t;
                    float arm=(bottom+(top-bottom)*t)*(guard?1:.83f);
                    var center=off(foot,c(a)*arm,reach*t,s(a)*arm);
                    veil(center,fire?8:3,fire?.8f:1.42f,fire?1.5f:.5f,rgb,k*.46f,-.24f,true);
                }
                if(fire&&!guard)core(foot,off(foot,0,reach,0),caught?.127f:.2f,rgb,k*.59f);
                if(descend||guard)ground(foot,bottom,.97f,rgb,k*.85f,.16f);
                if(caught||guard)helix(off(foot,0,.51*reach,0),-angle,bottom,reach,rgb,k*.68f,2,.084f,-1.51f);
            }
            case "gust_streak" -> {
                for(int i=0;i<samples;i++){
                    float t=wrap(i*.61+f*(.041+.014*noise(i)));
                    var p=off(body,(t-.5)*7,(noise(i+7)-.49)*3.38+.21*s(angle+i),noise(i+17)*3.48-1.74);
                    line(p,off(p,-.52-noise(i+2)*1.47,-.23*s(i+angle),.24),.016f+noise(i+8)*.025f,rgb,k*s(PI*t));
                    if(i%5==0)veil(p,10,1.5f,.11f,rgb,k*.57f,.1f,true);
                }
            }
            case "drag_rings" -> {
                for(int i=-1;i<=1;i+=2){
                    var a=i==1?boot:back;
                    var p=v(a.x,.055,a.z);
                    ground(p,.28f+u*.43f,.74f,rgb,.87f*k,.07f);
                    for(int j=0;j<3;j++){
                        var out=off(p,.35*i*(j-1),.015,-u*(1.24+j*.42));
                        bolt(p,out,16+j+i,.16f,.032f,rgb,.72f*k);
                        veil(out,3,.58f,.45f,rgb,.47f*k,.1f*j,true);
                    }
                }
            }
            case "violet_core" -> {
                var core=off(mix(palm,other,.5f),0,.08,.17);
                float r=.49f+.15f*s(angle*1.27);
                veil(core,4,2.11f*r,2.13f*r,rgb,k*.83f,angle,true);
                mist(core,r*.87f,r*.74f,IVORY,k);
                for(int i=0;i<4;i++){
                    float a=angle+i*1.57f;
                    bolt(core,off(core,r*1.2*c(a),r*s(a),.26*c(i)),(int)f/2+i,.19f,.024f,rgb,.83f*k);
                    crescent(core,r,r,a,2.44f,.5f*i,a,.17f,.14f,rgb,k);
                }
            }
            case "flame_hook" -> hook(rgb,k);
            case "slit" -> {
                var p=off(body,0,0,.38);
                float r=.056f+.49f*abs(c(u*PI));
                veil(p,8,r,2.27f,rgb,k,0,true);mist(p,r,1.89f,rgb,k*.84f);
                core(off(p,0,-1.54,0),off(p,0,1.54,0),.053f,rgb,k);
                for(int i=0;i<4;i++){
                    float a=i*1.57f+angle;
                    ellipse(p,r,1.22f,.12f*c(a),.07f,rgb,.57f*k,.05f);
                }
            }
            case "echo_ring","echo_rank","twin_ghost" -> echoes(l.shape(),rgb,k,u);
            case "light_lance","sky_blade" -> {
                boolean blade=l.shape().equals("sky_blade");
                boolean down=l.on()>=2220;
                Vector3f low=down?foot:blade?off(body,0,.3,0):l.on()==1319?edge:palm;
                Vector3f high=off(low,0,5.29+1.08*u,0);
                core(low,high,blade?.084f:.19f,rgb,k);
                veil(mix(low,high,.5f),8,blade?.41f:.68f,3.61f,rgb,.73f*k,0,true);
                Vector3f flyer=mix(low,high,down?1-u:u);
                if(blade){
                    sword(off(flyer,0,-.82,0),off(flyer,0,.92,0),.102f,rgb,k,true,false);
                    helix(flyer,angle*2,.28f,2.77f,rgb,.97f*k,2,.11f,1.36f);
                }
                flash(flyer,.57f,rgb,k,angle);
                if(down)ground(foot,.87f+.74f*u,.83f,rgb,k,.13f);
            }
            case "solar_dust" -> {
                var p=off(body,0,2.79,0);
                for(int i=0;i<samples*2;i++){
                    float t=wrap(f*.014+i*.381966),a=angle*.6f+7.46f*t+i*2.4f,r=.28f+3.24f*(1-t);
                    var speck=off(p,c(a)*r,(t-.51)*1.16+s(a)*r*.58,s(a)*r*.83);
                    line(speck,off(speck,s(a)*.34,-.17,-c(a)*.29),.027f,rgb,k*.92f);
                    if(i%3==0)flash(speck,.124f,rgb,k,a);
                }
            }
            case "mist_dome" -> {
                var hub=mix(body,mix(palm,other,.5f),.25f);
                float r=1.48f*scale+.055f*s(f*.52);
                veil(hub,2,r*1.34f,r*1.34f,rgb,.72f*k,.2f*angle,true);
                for(int i=0;i<5;i++){
                    float a=angle*.34f+PI2*i/5;
                    ellipse(hub,r,r,a,a,rgb,k*.48f,.063f);
                    crescent(hub,r*1.05f,r*1.03f,a*.56f,2.54f,a,a*.74f,.16f,.186f,rgb,k*.83f);
                }
                for(var from:new Vector3f[]{palm,other}){
                    var to=off(hub,from.x>.0f?r*.8:-r*.8,r*.34,.43*r);
                    bolt(from,to,7+(int)f/2,.16f,.026f,rgb,k);
                }
            }
            case "gold_fist" -> punch(rgb,k,u);
            case "fire_shell" -> {
                float r=.68f+2.39f*u;
                var hub=off(foot,0,.35+r*.32,0);
                veil(hub,11,r*1.14f,r*1.14f,rgb,k*.89f,angle*.28f,true);
                for(int i=0;i<6;i++){
                    float a=i*PI2/6+angle*.29f;
                    var p=off(hub,c(a)*r*.83,r*.33*s(a*2),s(a)*r*.83);
                    veil(p,0,.68f,.89f,rgb,k*.62f,a,true);
                    crescent(hub,r,r,a+.8f,2.71f,a,angle*.43f,.46f,.29f,rgb,.81f*k);
                }
                ground(foot,r*1.22f,1,rgb,k,.19f);
            }
            case "ash_billows","front_wave" -> shock(rgb,k,u,l.shape().equals("front_wave"));
            case "white_flash" -> {
                float r=1.74f+2.44f*u;
                var p=off(body,0,.43,-.25);
                veil(p,6,r,r,rgb,.88f*k,angle*.071f,true);
                mist(p,r,r*.79f,rgb,.76f*k);
                flash(p,r*.72f,rgb,.85f*k,.05f);
            }
            default -> throw new IllegalArgumentException("Missing white art "+l.shape());
        }
    }
    // A skewed cutting plane ending at the measured blade tip. The tight white edge
    // remains visible even if the observer is looking straight along the swing plane.
    private void slash(Vector3f pivot,Vector3f tip,Vector3f guide,float arc,int rgb,float k){
        var dir=new Vector3f(tip).sub(pivot);
        if(dir.lengthSquared()<.006f)return;
        var across=new Vector3f(guide).cross(dir);
        if(across.lengthSquared()<.001f)across.set(-dir.y,dir.x,0);
        if(across.lengthSquared()<.001f)across.set(0,1,0);
        across.normalize(dir.length()*.89f);
        var up=new Vector3f(dir).cross(across).normalize();
        int n=15+detail*8;
        Vector3f inner=null,outer=null;
        for(int i=0;i<=n;i++){
            float t=i/(float)n,a=arc*(t-1),width=s(t*PI)*.22f+.04f*t;
            var vec=new Vector3f(dir).mul(c(a)).fma(s(a),across);
            var rim=new Vector3f(pivot).add(vec).fma(.32f*(t-1),up);
            var root=new Vector3f(rim).fma(-width,vec);
            if(i>0){
                fx.setView(base);
                fx.silk(inner,outer,root,rim,t-1f/n,t,rgb,k*(t-1f/n),k*t);
                line(outer,rim,.028f+.028f*t,IVORY,t*k*.85f);
                if(i%3==0)mist(root,.19f,.14f,rgb,t*k*.42f);
            }
            inner=root;outer=rim;
        }
    }
    private void sparks(Vector3f p,float u,int rgb,float k){
        if(k<=.005f)return;
        float r=.16f+.86f*u;
        for(int j=0;j<samples;j++){
            float a=j*2.4f+.63f*noise(j+41),reach=r*(.45f+.56f*noise(j+53));
            var tip=off(p,c(a)*reach,s(a)*reach-.25*u*u,(noise(j+8)-.5)*r*1.4);
            line(mix(p,tip,.33f),tip,.033f,rgb,k*.89f);
            if(j%3==0)mist(tip,.075f,.061f,IVORY,k);
        }
        flash(p,.34f*(1.29f-u),IVORY,k,angle);
    }
    private void debris(String type,int rgb,float k,float u,int start){
        boolean leaf=type.equals("leaf_sheet"),wood=type.equals("log_swarm");
        boolean outward=start>=2304;
        int count=wood?5+detail*2:leaf?samples*2:samples;
        for(int i=0;i<count;i++){
            float a=i*2.4f+angle*(outward?.06f:.52f);
            float t=outward?sat(u*1.39-noise(i+19)*.31):wrap(f*(leaf?.022f:.011f)+i*.618);
            float d=outward?.33f+t*3.62f:3.12f-t*2.02f;
            float y=outward?s(t*PI)*(1.13f+noise(i+14)*1.9f):t*t*3.84f;
            var p=off(foot,c(a)*d,.14+y,s(a)*d);
            if(leaf){
                var q=off(p,.17*c(a),.21*s(a*2),.13*s(a));
                var normal=v(.073*s(a),.05*c(a),-.048);
                fx.setView(base);
                var half=mix(p,q,.5f);
                fx.painted(new Vector3f[]{p,new Vector3f(half).add(normal),q,new Vector3f(half).sub(normal)},rgb,k);
                line(p,off(p,-.38*s(a),-.18,.16*c(a)),.031f,rgb,k*.89f);
            }else{
                float size=(wood?.089f:.043f)*(.78f+noise(i+9));
                chip(p,size,size*(wood?4.27f:1.16f),a+angle*.97f,a,rgb,k);
                if(wood){
                    veil(p,outward?0:3,.43f,.61f,outward?0xff8621:rgb,k*.52f,a,true);
                }else line(p,off(p,.23*s(a),-.32,-.23*c(a)),.023f,rgb,k*.63f);
            }
        }
    }
    private void shock(int rgb,float k,float u,boolean front){
        float r=.38f+3.68f*u;
        if(front){
            ground(foot,r,.96f,rgb,k,.26f);
            ground(foot,r*.85f,.97f,IVORY,k*.64f,.085f);
        }
        for(int i=0;i<samples;i++){
            float a=i*PI2/samples+.11f*s(angle+i);
            var p=off(foot,r*c(a),.16+u*(.6+noise(i)),r*s(a));
            float d=.63f+noise(i+23)*.61f;
            veil(p,front?0:3,d,front?.68f:d*1.21f,rgb,k*(front?.52f:.42f),a-.47f*angle,true);
            if(front)line(p,off(p,-.58*c(a),.21,-.58*s(a)),.079f,rgb,.92f*k);
            else if(i%2==0)chip(p,.047f,.08f,a,angle,0xab7854,.78f*k);
        }
    }
    // The fist leaves a low shoulder, loops over the opposite shoulder and drives out.
    // Draw the four folded fingers and thumb with independent reflected highlights.
    private void punch(int rgb,float k,float u){
        var p=fist(u);
        for(int i=1;i<=9;i++){
            var a=fist(max(0,u-.033f*i));
            var b=fist(max(0,u-.033f*(i-1)));
            core(a,b,.24f-.018f*i,rgb,k*(1-.09f*i));
        }
        var wrist=off(p,-.07*c(u*PI2),-.11,-.35);
        rod(wrist,p,.145f,rgb,k);
        for(int i=0;i<4;i++){
            float x=(i-1.5f)*.163f;
            var top=off(p,x,.23-.028*abs(i-1),.15);
            var base=off(p,x,-.08,.08);
            rod(base,top,.067f,rgb,k);
            core(off(top,-.041,-.035,.064),off(top,.04,-.026,.064),.023f,IVORY,k);
            line(off(top,.055,-.023,.064),off(base,.056,0,.065),.017f,IVORY,k*.9f);
        }
        rod(off(p,-.23,-.11,.16),off(p,.03,-.08,.17),.078f,IVORY,k*.96f);
        mist(p,.65f,.49f,rgb,k*.41f);
        veil(wrist,8,.32f,.69f,rgb,.49f*k,angle,true);
        if(u>.79f)flash(p,.39f,rgb,k,angle);
    }
    private Vector3f fist(float t){
        float a=PI2*1.32f*t-.44f;
        var loop=off(body,1.12*c(a),1.19*s(a),.99+.46*s(2*a));
        var r=mix(palm,loop,sat(t*4));
        return mix(r,off(body,-.42,.29,2.4),sat((t-.77)*4.4));
    }
    // Distinct silhouettes: ring of swords, a receding rank, and two mirrored diving streaks.
    private void echoes(String type,int rgb,float k,float u){
        boolean ring=type.equals("echo_ring"),twins=type.equals("twin_ghost");
        int n=ring?8:twins?2:6;
        for(int i=0;i<n;i++){
            float a=i*PI2/n+angle*.32f;
            float side=i%2==0?1:-1,d=side*(1+i/2);
            Vector3f p;
            if(ring)p=off(body,2.09*c(a),.42*s(a),2.09*s(a));
            else if(twins)p=off(body,side*(.42+1.27*s(PI*u)),.67*c(PI*u),-.5);
            else p=off(body,d*.89,.11*abs(d),-.61-.22*abs(d));
            float tilt=twins?side*1.25f*c(PI*u):ring?-.32f:.15f*side;
            var top=off(p,-.37*s(tilt),.47*c(tilt),0);
            var low=off(p,.35*s(tilt),-.38*c(tilt),0);
            mist(top,.27f,.31f,rgb,k*.65f);
            line(top,low,.22f,rgb,k*.62f);
            var arm=off(p,.36*side,.16*s(angle),.2);
            var point=off(arm,side*(twins?.83:.51),.83*c(tilt),.14);
            line(p,arm,.069f,rgb,.71f*k);
            sword(arm,point,.051f,rgb,k*.94f,false,true);
            line(low,off(low,.16,-.41,.07),.058f,rgb,.74f*k);
            line(low,off(low,-.23,-.32,-.13),.063f,rgb,.83f*k);
            veil(p,8,.54f,1.28f,rgb,.22f*k,tilt,true);
        }
    }
    private record Brush(int f,float[][][] paths){}
    private static final class Ink {
        static final Brush[] STROKES;
        static {
            try(var f=Objects.requireNonNull(WhiteCanvas.class.getResourceAsStream("/guoman/white_ribbons.json"));
                var r=new InputStreamReader(f,StandardCharsets.UTF_8)){
                STROKES=new Gson().fromJson(r,Brush[].class);
            }catch(IOException e){throw new UncheckedIOException(e);}
        }
    }
    private void hook(int rgb,float k){
        var art=Ink.STROKES[0];
        for(var cell:Ink.STROKES){if(cell.f>f)break;art=cell;}
        core(heel,edge,.082f,rgb,.9f*k);
        if(art.paths.length==0)return;
        var root=art.paths[0][0];
        var socket=mix(heel,edge,.64f);
        // The silhouette comes from the cel. Place its root on the weapon then introduce
        // curvature in depth so a side view doesn't collapse to a flat sprite.
        float d=Math.clamp(edge.distance(heel)/1.29f,.78f,1.21f);
        for(int j=0;j<art.paths.length;j++){
            float power=k*(j==0?1f:.76f);
            var path=art.paths[j];
            Vector3f prev=null;
            float width=0;
            for(int i=0;i<path.length;i++){
                var x=path[i];
                float u=i/(float)(path.length-1);
                var p=off(socket,d*(x[0]-root[0]),d*(x[1]-root[1]),.13*j+.31*s(PI*u)+u*(edge.z-heel.z)*.38);
                float r=.014f+x[2]*d*1.35f;
                if(prev!=null){
                    float w=(r+width)*.5f;
                    line(prev,p,w*1.72f,rgb,power*.47f);
                    line(prev,p,w*.94f,rgb,power);
                    line(prev,p,w*.37f,IVORY,power*.96f);
                    if(i%4==2&&r>.04f)veil(p,0,2.46f*r,2.99f*r,rgb,power*.59f,angle+u,true);
                }
                prev=p;width=r;
            }
        }
        flash(edge,.27f,rgb,k,angle);
    }
}
