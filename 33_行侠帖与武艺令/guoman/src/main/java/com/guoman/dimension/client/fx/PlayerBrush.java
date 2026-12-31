package com.guoman.dimension.client.fx;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import com.guoman.dimension.client.fx.PlayerFolio.Form;

/** Small, directional continuation of a named library cue into the world.
 * All points are relative to the caster. Only a positive server hit may mark the victim. */
final class PlayerBrush extends ArtGeometry {
    private final float u,alpha,angle,yaw;
    private final int color;
    private final PlayerSockets held;
    private final Vector3f eyeLine,palm,tip,forward,side,goal,ground;
    private final boolean close;
    PlayerBrush(Matrix4f base,int detail,PlayerSockets held,Player actor,float partial,Vec3 target,
                float u,float gain,int color){
        super(base,detail);
        this.u=u;this.color=color;this.held=held;close=held.first();
        alpha=gain;angle=PI2*u;
        forward=actor.getViewVector(partial).toVector3f().normalize();
        yaw=(float)Math.atan2(forward.x,forward.z);
        side=v(-c(yaw),0,s(yaw));
        palm=held.main();tip=held.tip();
        eyeLine=v(0,actor.getBbHeight()*.58f,0);
        ground=v(0,.076f,0);
        goal=target.toVector3f();
    }
    private Vector3f vector(Vector3f from,double x,double y,double z){
        return off(from,side.x*x+s(yaw)*z,y,side.z*x+c(yaw)*z);
    }
    private void cut(Vector3f center,float size,float tilt,float phase,int rgb,float a){
        if(a<.01f)return;
        float sweep=-yaw+phase+3.62f*(1-(1-u)*(1-u));
        crescent(center,size,.84f*size,sweep,3.64f,1.53f,tilt,.34f,.234f,rgb,a);
        if(detail>0)crescent(center,size*1.017f,.856f*size,sweep-.07f,3.04f,1.53f,tilt,.34f,.048f,0xfff8df,.84f*a);
    }
    private void rings(Vector3f center,float radius,float fade,int hue){
        ground(center,radius,1,hue,.93f*fade,.11f);
        if(detail>0)ground(center,.896f*radius,1,hue,.59f*fade,.057f);
    }
    void prepare(Form style){
        float charge=sat(u*4)*alpha,spin=angle+.27f;
        var p=switch(style){
            case PALM,PULL,HEAL,GUARD,MUSIC->mix(palm,held.other(),.5f);
            case LEFT->held.other();
            default->tip;
        };
        boolean bare=style==Form.PALM||style==Form.LOCK||style==Form.HEAL;
        if(!bare)core(palm,tip,.066f,color,.85f*charge);
        flash(p,(close?.154f:.24f)+.158f*u,color,.95f*charge,spin);
        if(detail>0)mist(p,.29f,.41f,color,.49f*charge);
        float r=1.58f-.74f*u;
        rings(ground,r,charge*.83f,color);
        if(style==Form.THUNDER||style==Form.CHAIN){
            bolt(vector(p,.32f,.93f,.46f),p,(int)(u*7),.52f,.038f,color,charge*.9f);
        }
        int n=3+2*detail;
        for(int i=0;i<n;i++){
            float f=wrap(1.37f*u+i/(float)n),a=spin+2.4f*i,spread=(1-f)*1.56f+.12f;
            var start=off(p,spread*c(a),spread*(noise(i*23+12)-.4f)*1.72,spread*s(a));
            core(start,mix(start,p,.37f),.048f,color,.85f*charge*s(f*3.1416f));
        }
        if(u>.73f)ellipse(p,.39f-.29f*u,.47f-.33f*u,spin,1.11f,0xffecb0,charge,.055f);
    }
    void release(Form form,boolean hit){
        float ease=1-(1-u)*(1-u)*(1-u);
        float f=alpha*(1-sat((u-.28)*1.44)),pulse=f*(.55f+.45f*s(u*3.142f));
        var from=switch(form){
            case LEFT->held.other();
            case PALM,TWIN,PULL,LOCK,MUSIC->palm;
            default->tip;
        };
        var hub=vector(eyeLine,0,0,close?1.43:.68);
        var end=new Vector3f(goal);
        if(!hit&&end.distanceSquared(eyeLine)<1.05f)end.set(eyeLine).fma(3.64f,forward);
        if(close&&from.distanceSquared(eyeLine)<.16f)from=vector(eyeLine,.27,.31,.88);
        float reach=end.distance(from);
        if(reach<.0001f)return;
        if(!close||form!=Form.HEAL){
            flash(from,close?.169f:.31f,color,f,angle);
            if(form!=Form.LEFT&&form!=Form.PALM&&form!=Form.MUSIC)core(palm,tip,.067f,color,.7f*pulse);
        }
        switch(form){
            case TRIPLE,AXE,STAFF->{
                boolean heavy=form!=Form.TRIPLE;
                for(int i=0;i<3;i++){
                    float w=(u-i*.132f)*2.45f;
                    if(w>=0&&w<1)cut(hub,(heavy?2.45f:1.98f)+i*.18f,heavy?.26f*(i-1):-.71f+i*.61f,
                        (i+1)*1.92f,i==2?0xffd18c:color,f*s(w*3.14159f));
                }
                if(heavy&&detail>0)rings(ground,.59f+ease*2.64f,pulse*.71f,color);
            }
            case FAN,LEFT->{
                cut(hub,1.1f+ease*1.54f,form==Form.LEFT?-.61f:.29f,form==Form.LEFT?1.97f:-.5f,color,f);
                cutLine(hub,-yaw,form==Form.LEFT?-1:1,sat(1.4f*u),2.14f,form==Form.LEFT?-.7f:.4f,color,pulse);
                if(detail>0)cut(vector(hub,0,.31f,.92f),1.43f+ease*.87f,-.16f,.254f,color,.64f*pulse);
            }
            case PALM,LINE,DASH,NEEDLE,THROW,DUAL->{
                int n=form==Form.NEEDLE?4+detail*2:form==Form.DUAL?2:1;
                for(int i=0;i<n;i++){
                    boolean dual=form==Form.DUAL;
                    int rgb=dual&&i>0?0x57e6ff:color;
                    float phase=i*2.4f,offset=dual?(i==0?-.53f:.53f):n==1?0:.61f*c(phase);
                    var root=vector(from,offset,n<=2?0:.52f*s(phase),0);
                    var tail=mix(root,end,sat(ease-.49f));var point=mix(root,end,ease);
                    if(n==1&&form!=Form.THROW)core(root,point,.196f,rgb,.71f*f);
                    else core(tail,point,.082f,rgb,.94f*f);
                    if(form==Form.THROW)cut(point,.75f,angle*2,angle,rgb,f);
                    if(form==Form.PALM||dual||form==Form.DASH){
                        var pin=mix(root,end,.31f+.53f*u);
                        ellipse(pin,.38f+.62f*u,.38f+.62f*u,angle,0,rgb,.91f*f,.087f);
                        mist(pin,.47f,.46f,rgb,.41f*pulse);
                    }
                }
            }
            case LIFT,FALL,BEAM,THUNDER,CHAIN->{
                var foot=hit?end:form==Form.LIFT?hub:vector(eyeLine,0,-.56f,2.53f);
                var top=off(foot,0,form==Form.LIFT?3.42:7.12,0);
                if(form==Form.THUNDER||form==Form.CHAIN){
                    int b=(int)(u*9);
                    bolt(form==Form.CHAIN?from:top,foot,12+b,1.32f,.146f,color,.97f*f);
                    if(detail>0)bolt(off(top,-.48,.7,.52),foot,35+b,1.66f,.078f,color,.81f*f);
                    if(form==Form.CHAIN)bolt(held.other(),mix(from,foot,.71f),b,.48f,.06f,color,f*.76f);
                }else{
                    core(top,foot,form==Form.BEAM?.31f:.178f,color,f);
                    helix(mix(top,foot,.5f),angle,.53f+u,top.y-foot.y,color,pulse,1+detail,.135f,1.63f);
                }
                rings(off(foot,0,-.28,0),.39f+ease*1.81f,f,color);
            }
            case RAIN,CLOUD,ICE,GROUND->{
                int n=6+4*detail;
                rings(ground,.49f+ease*3.11f,pulse,color);
                for(int i=0;i<n;i++){
                    float r=1.17f+2.34f*noise(7*i+4),a=i*2.4f;
                    var toe=v(c(a)*r,.064f,s(a)*r);
                    float phase=sat((u-noise(i+11)*.22f)*1.54f);
                    float h=.67f+1.51f*noise(i*37+41),power=f*s(phase*3.14159f);
                    if(form==Form.ICE||form==Form.GROUND){
                        var head=off(toe,.39*c(a),h*sat(phase*3),.39*s(a));
                        if(power>.01)sword(toe,head,form==Form.ICE?.16f:.085f,color,power,false,false);
                    }else{
                        var head=off(toe,0,5*(1-phase)+.33f,0);
                        if(form==Form.RAIN)core(head,off(head,-.21f,1.04f,.04f),.073f,color,power);
                        else mist(off(toe,0,2.94f+.47f*c(phase*4),0),1.24f,.72f,color,power*.62f);
                    }
                }
            }
            case SPIN,PULL,GUARD->{
                float w=form==Form.PULL?3.74f-3.34f*u:1.12f+ease*1.27f;
                helix(eyeLine,angle*1.44f,w,2.52f,color,.92f*pulse,2+detail,.17f,1.15f);
                if(form==Form.GUARD)ellipse(eyeLine,w,w,angle,1.16f,color,pulse,.14f);
                if(form==Form.SPIN)cut(eyeLine,w+.24f,.14f,angle,color,pulse);
                rings(ground,w*.95f,f,color);
            }
            case FADE,TWIN->{
                for(int j:new int[]{-1,1}){
                    var n=vector(hub,j*(.55f+ease*1.11f),.12f,.42f);
                    mist(n,.88f,1.38f,color,pulse*.64f);
                    cut(n,1.1f,j*.66f,angle*j,color,pulse);
                }
            }
            case LOCK,SNAKE->{
                for(int j=0;j<(form==Form.LOCK?2:1);j++){
                    Vector3f last=from;
                    int segments=13+detail*5;
                    for(int i=1;i<=segments;i++){
                        float p=i*ease/segments,r=s(p*3.14159f)*.63f;
                        float turn=2.67f*PI2*p-angle*1.52f+j*3.14159f;
                        var next=vector(mix(from,end,p),r*c(turn),r*s(turn),0);
                        core(last,next,.108f,color,f);last=next;
                    }
                }
            }
            case MUSIC->{
                for(int j=0;j<3+detail;j++){
                    float progress=wrap(u+j*.19f);
                    var crest=mix(palm,end,progress);
                    float r=.36f+progress*1.67f;
                    ellipse(crest,r,r*.87f,angle,.25f,color,pulse*s(progress*3.14f),.09f);
                }
            }
            case HEAL,SEAL,HALO,BURST->{
                float radius=.49f+ease*(form==Form.BURST?3.86f:2.61f);
                rings(ground,radius,pulse,color);
                if(form==Form.SEAL)ellipse(eyeLine,radius,radius,angle,.46f,color,f,.09f);
                for(int i=0;i<5+detail*4;i++){
                    float t=i*2.4f,fraction=wrap(u+i*.167f);
                    var mote=v(radius*c(t),.19+2.17f*fraction,radius*s(t));
                    int hue=form==Form.HEAL?0x6affcb:color;
                    flash(mote,.165f,hue,pulse*s(fraction*3.14159f),angle);
                    core(mote,off(mote,0,-.45f,0),.06f,hue,.71f*pulse);
                }
            }
            default->{}
        }
        // A miss gets a passing stroke, never an impact flash or a shower of hit sparks.
        if(!hit||u>.58f)return;
        float power=alpha*(1-sat(u/.58f));
        flash(goal,.81f,color,power,-angle);
        mist(goal,.71f,.54f,color,.57f*power);
        for(int i=0;i<5+2*detail;i++){
            float a=2.4f*i,l=ease*(.54f+noise(i*21+31)*1.31f);
            var spark=vector(goal,c(a)*l,s(a)*l,.24*noise(i*27+5));
            core(mix(goal,spark,.52f),spark,.056f,i%3==0?0xffebb5:color,power);
        }
    }
}
