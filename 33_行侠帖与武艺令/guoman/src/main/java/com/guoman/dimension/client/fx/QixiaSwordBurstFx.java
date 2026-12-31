package com.guoman.dimension.client.fx;

import com.guoman.dimension.volumes.qixia.fx.*;
import static com.guoman.dimension.volumes.qixia.fx.BladeSignal.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** Triggered performance geometry. Only combat packets select a hit or advance the cast. */
final class QixiaSwordBurstFx {
    static final QixiaSwordRenderer FX=new QixiaSwordRenderer();
    private static final int[] PALETTE={0xff5029,0x55ebff,0xc972ff,0x659aff,0xffd349,0x46ff98,0xe8ffff,0xffcf65,0xd333e3};
    private static final InkPath[] PATHS={InkPath.FIRE,InkPath.ICE,InkPath.PURPLE,InkPath.RAIN,InkPath.THUNDER,InkPath.FLASH,InkPath.WIND,InkPath.CHORUS,InkPath.SHADOW};
    private static final int[] IDENTITIES={0xeb5e0e,0x4fafc4,0xc64ba0,0x7fb6d8,0xe0a32a,0xa5794e,0xe8e4f2};
    private static int slot(int hue){
        hue&=0xffffff;
        for(int i=0;i<PATHS.length;i++)
            if(hue==PATHS[i].tint||hue==PALETTE[i]||(i<7&&hue==IDENTITIES[i]))return i;
        return -1;
    }
    private static float seconds(float partial){
        float reel=com.guoman.dimension.client.rig.SevenStage.frame(partial);
        if(reel>=0)return com.guoman.dimension.volumes.qixia.epic.ArtScore.cel(reel)/30f;
        float theatre=com.guoman.dimension.client.rig.FireTheatre.visualFrame(partial);
        if(theatre>=0)return theatre/30f;
        var w=Minecraft.getInstance().level;
        return w==null?0:(w.getGameTime()%2560+partial)*.05f;
    }
    static void begin(Matrix4f matrix,float partial,boolean world){
        FX.begin(matrix,world,seconds(partial));
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
    }
    static void trail(Matrix4f m,Vec3 hilt,Vec3 tip,int hue,float power){
        trail(m,hilt,tip,hue,power,null,0,0);
    }
    static void trail(Matrix4f m,Vec3 hilt,Vec3 tip,int hue,float power,net.minecraft.world.entity.LivingEntity owner,int hand,float phase){
        if(power<.015f||hilt.distanceToSqr(tip)<1e-6)return;
        int index=slot(hue),col=index<0?hue:color(index);
        float len=(float)hilt.distanceTo(tip);
        begin(m,0,false);
        try{
            if(index==0 && owner!=null && tip.y>0)PrismStyle.edge(m,(float)tip.y,phase,sat(power),hand==2);
            if(owner!=null)BladeSweep.paint(owner,hand,phase,m,(float)tip.y,col,sat(power)*(hand==2?.57f:.91f));
            ray(m,hilt,tip,.039f*len,col,sat(power)*.79f);
            flare(m,tip,col,.104f*len,sat(power)*.67f,seconds(0)*20);
        }finally{ FX.end(); }
    }
    // The orientation is always +Z forward. Camera space is applied once at submission.
    static void draw(BladeSignal msg,float age,Vec3 eye,Matrix4f camera,float partial){
        float u=sat(age/msg.life()),alpha=1-u;
        if(alpha<=0)return;
        int kind=msg.kind(),idx=slot(msg.color()),col=idx<0?msg.color():color(idx);
        Vec3 src=msg.start(),line=msg.end().subtract(src);
        float size=min(6,msg.scale());
        var mc=Minecraft.getInstance();
        var actor=mc.level==null?null:mc.level.getEntity(msg.actor());
        boolean near=actor!=null&&actor==mc.getCameraEntity()&&mc.options.getCameraType().isFirstPerson();
        if(kind==FOCUS && actor!=null){
            src=actor.getPosition(partial);
            line=actor.getViewVector(partial);
        }
        float yaw=(float)atan2(line.x,line.z);
        Matrix4f root=at(camera,src.subtract(eye));
        Matrix4f feet=new Matrix4f(root).rotateY(yaw);
        Matrix4f end=at(camera,msg.end().subtract(eye));
        if(kind==FOCUS){
            Form form=idx==7?Form.UNION:idx>=0&&idx<7?Form.SCHOOL[idx]:Form.BREAK;
            if(!near)gather(feet,form,idx,u*form.hit);
            if(msg.target()==-5){
                // Ascending ribbons leave a sightline through the torso during the held sword gesture.
                float pulse=sn(PI*sat(u*1.08f)),gain=.48f*pulse+.39f*u;
                float radius=1.28f-.49f*u;
                for(int j=0;j<(idx==2?3:2);j++){
                    float sign=j==0?1:-1;
                    arc(feet,radius+j*.16f,.08f+j*.035f,sign*age*.18f,sign*5.22f,.06f,.05f,.29f,col,gain);
                    if(near)continue;
                    float height=(idx==0?3.8f:2.68f)*(.42f+.58f*u);
                    FX.setView(feet);
                    for(int k=0;k<=36;k++){
                        float v=k/36f,theta=v*(idx==2?9.4f:5.1f)+age*.19f+TAU*j/(idx==2?3:2);
                        float r=radius*(1-.46f*v),q=.5f+.5f*cs(theta);
                        c.set(sn(theta)*r,height*v,cs(theta)*r);
                        d.set(c.x+.18f*sn(theta),c.y+(.14f+.27f*v),c.z+.19f*cs(theta));
                        if(k>0)FX.silk(a,b,c,d,(k-1)/12f,k/12f,j==1&&idx==0?0xffb527:col,
                            gain*sn(PI*(k-1)/36)*(.95f-.74f*q),gain*sn(PI*v)*(.95f-.74f*q));
                        a.set(c);b.set(d);
                    }
                }
                if(!near)for(int j=0;j<18;j++){
                    float v=(j*.618f+age*.039f)%1f,theta=j*2.4f+.08f*age;
                    face(feet,sn(theta)*radius,.12f+v*(idx==0?3.6f:2.5f),cs(theta)*radius);
                    float p=gain*sn(PI*v);
                    if(idx==1)FX.facet(0,0,.04f,.19f,col,p);
                    else FX.streak(0,0,.04f,.17f+u*.16f,.038f,col,p);
                }
            }
            return;
        }
        switch(kind){
            case CAST -> {
                float offset=actor==null?1:actor.getBbHeight()*.57f;
                feet.translate(0,-offset,0);
                if(idx>=0&&idx<7) release(feet,Form.SCHOOL[idx],u*16);
                if(idx==8){
                    for(int j=0;j<3;j++)arc(feet,(.7f+out(u*2)*2.3f),.55f+j*.48f,j*2+u*4,4.1f,.27f,.25f,.82f,col,alpha);
                }
                if(idx>=0&&(idx==7||line.lengthSqr()>34))
                    rangedCast(root,line,idx,u*(idx==7?34:18));
                else if(line.lengthSqr()>.12)ray(root,Vec3.ZERO,line,.13f,col,alpha*alpha*.55f);
                if(msg.target()!=-2)impact(end,idx,u*11,true);
            }
            case CUT,HEAVY -> {
                float side=(msg.variation()&1)==0?1:-1;
                float rad=max(.66f,min(3.35f,(float)line.length()));
                Matrix4f axis=aim(root,line);
                float span=kind==HEAVY?2.92f:1.96f;
                arc(axis,rad,0,side*span*(out(u*1.6f)-1.23f),side*span*.84f,side*.34f,-.17f,
                        (kind==HEAVY?.69f:.37f)*size,col,alpha);
                if(kind==HEAVY)arc(axis,rad*.89f,.06f,-1.35f,2.7f,-.25f,0,.42f,msg.accent(),alpha*.65f);
            }
            case HIT,BIND,BLOCK,CRUSH -> {
                impact(end,idx,11*u,kind!=HIT);
                if(kind!=HIT)flare(end,Vec3.ZERO,msg.accent(),.43f*size,alpha*alpha,age);
            }
            case THUNDERBOMB -> {
                lightning(end,u*16,alpha);
                wave(end,Vec3.ZERO,age,msg.life(),size);
                flare(end,Vec3.ZERO,0xffbc44,size*.6f,alpha*alpha,age);
            }
            case SEAL,WALL -> {
                float radius=msg.scale();
                for(int j=0;j<(kind==WALL?3:1);j++)arc(feet,radius,.06f+j*.62f,age*.075f+j*2,TAU,0,0,
                        min(1,radius*.23f),col,alpha*.74f);
            }
            case ARC,STRINGS -> {
                if(line.lengthSqr()>.001)ray(root,Vec3.ZERO,line,min(.15f,.064f*size),col,alpha);
                if(kind==STRINGS)for(int k=0;k<3;k++){
                    FX.setView(aim(root,line).translate(0,0,(float)line.length()*sat((u-k*.09f)*1.4f)));
                    FX.ring(0,0,.38f+u,.38f+u,u*3,col,alpha,.047f);
                }
            }
            case HALO,FADE,RISE -> {
                for(int j=0;j<8;j++){
                    float theta=j*2.4f+u*2,r=size*(.4f+.53f*u);
                    face(root,cs(theta)*r,(kind==FADE?1-u:u)*size+sn(theta)*.24f,sn(theta)*r);
                    FX.glow(0,0,.086f,.17f,col,alpha*.8f);
                }
            }
        }
    }
    /** Silhouettes trace the actual close-range opening. Keep the centre clear. */
    static void stroke(Matrix4f root,int family,int ink,float t,float load,float active,float reach,float h,int quality){
        boolean drawing=t<load;
        float warm=sat(t/load),after=sat((t-load)/(active+7)),progress=out((t-load)/active);
        float power=drawing?.18f+.58f*warm:1-after;
        if(power<.015f)return;
        float r=drawing?.6f+.22f*warm:reach*(.42f+.58f*progress);
        if(quality==0){
            arc(root,r,.08f,-.85f,1.7f,0,0,.16f,ink,power);
            return;
        }
        if(drawing){
            switch(family){
                case 0,7 -> { // A rising double helix, clearing the sword side.
                    for(int i=0;i<2;i++){
                        arc(root,r,.06f+t*.013f,TAU*.5f*i+t*.25f,4.3f,.14f,
                            h*(.14f+.55f*warm),.32f,i==0?ink:0xffd632,power);
                    }
                }
                case 1 -> {
                    for(int j=0;j<6;j++){
                        float a=j*TAU/6-t*.127f;
                        face(root,r*sn(a),.15f+.9f*warm+.23f*sn(a),r*cs(a));
                        FX.facet(0,0,.046f,.17f+.14f*warm,0x8cffff,power);
                    }
                }
                case 2,13 -> {
                    for(int j=0;j<3;j++){
                        float a=j*TAU/3-t*.21f;
                        arc(root,r,.2f+h*warm*.38f,a,2.2f,.46f,.31f,.19f,j==1?0xffb5dd:ink,power);
                    }
                }
                case 3 -> { // Open fan of suspended rain swords.
                    for(int j=-3;j<=3;j++){
                        float x=j*.29f*(1.2f-.3f*warm);
                        float y=h*(.62f+warm*.47f)+(.4f-.071f*abs(j));
                        FX.setView(plane.set(root).translate(x,y,-.26f).rotateZ(-.13f*j));
                        FX.facet(0,0,.056f,.71f,0x98eaff,power);
                        FX.streak(-.10f,.04f,.10f,.04f,.03f,0xf9ffff,power);
                        FX.streak(0,-.12f,0,.71f,.017f,0xe9ffff,power);
                    }
                }
                case 5 -> {
                    FX.setView(plane.set(root).translate(.21f,h*.95f,.1f));
                    bolt((int)t/2,0,2.4f,.049f,0x5899ff,power);
                    FX.glow(0,.24f,.28f,.32f,0x67efff,power*.66f);
                }
                case 6 -> {
                    for(int j=0;j<4;j++){
                        float y=.57f+.13f*j+.05f*sn(t*.49+j);
                        ray(root,new Vec3(-.93,y,-.35),new Vec3(.93,y,.25),.012f,ink,.55f*power);
                    }
                }
                case 8,9,10 -> {
                    for(int j=-1;j<=1;j+=2){
                        var p=new Vec3(j*(.83f-.69f*warm),h*(.63f-.11f*warm),.37f);
                        flare(root,p,ink,.16f+.11f*warm,power,t);
                        arc(root,r+.03f,h*.45f,j*t*.20f,j*3.4f,j*.25f,.24f,.21f,ink,power*.8f);
                    }
                }
                case 11 -> {
                    for(int j=-1;j<=1;j+=2)
                        arc(root,.78f,h*(.35f+.35f*warm),1.4f*j,1.28f*j,.22f,.28f,.24f,ink,power);
                }
                case 12 -> arc(root,1.06f,h*.52f,-.4f*t,4.8f,.44f,.2f,.12f,ink,power);
                default -> arc(root,.5f+.48f*warm,.077f,t*.17f,5.1f,.03f,.075f,.25f,ink,power);
            }
            return;
        }
        // Release grows only as far as the melee reach. There is no second hit.
        if(family<=6 && family!=1 && quality>1) {
            var move=Form.SCHOOL[family];
            float scale=reach/(float)move.reach(false);
            var local=new Matrix4f(root).scale(scale,.84f,scale);
            release(local,move,after*15.98f);
        }
        switch(family){
            case 0 -> {
                for(int j=0;j<3;j++){
                    float a=j*TAU/3+progress*3.1f;
                    arc(root,.78f+.17f*j,.1f+j*.085f,a,3.6f,.18f,h*.72f,.43f,
                            j==1?0xffc134:0xff431c,power*.91f);
                }
            }
            case 1 -> {
                // Keep gaps between ice splinters and a sight line down the centre.
                int n=quality==2?7:4;
                for(int i=-n;i<=n;i++){
                    if(i==0)continue;
                    float theta=1.27f*i/n,dist=r*(.85f+.12f*cs(i*39));
                    float peak=(.61f+.5f*sn(7*i)*sn(i*7))*sat((t-load-.14f*abs(i))/2.1f)*power;
                    face(root,dist*sn(theta),.04f,dist*cs(theta));plane.rotateZ(-theta*.32f);
                    FX.facet(0,0,.09f,peak,0x28c0ef,.91f*power);
                    FX.glow(0,peak*.23f,.13f,peak*.51f,0x51ccff,.48f*power);
                }
                arc(root,r,.18f,-1.4f,2.8f,.065f,0,.37f,ink,power);
            }
            case 5 -> {
                FX.setView(plane.set(root).translate(0,.05f,r*.79f));
                bolt(17+(int)t/2,0,3.1f,.077f,0x4c98ff,power);
                FX.star(0,.46f,.36f,0x9feeff,power,t*.31f);
            }
            case 6 -> arc(root,r,.53f,t*.28f,4.8f,.21f,.52f,.35f,0x56ffc1,power);
            case 7 -> {
                ray(root,new Vec3(.16,.7,0),new Vec3(-.12,1.52,r),.09f,ink,power);
                arc(root,r,.51f,-1.2f,2.4f,-.25f,.66f,.59f,ink,power);
            }
            case 8,9,10 -> {
                float base=family==9?.18f:h*(family==8?.51f:.63f);
                float radius=.38f+progress*.36f;
                flare(root,new Vec3(0,base,r*.77),ink,radius*.64f,power,t);
                if(family==10){
                    for(int i=-1;i<=1;i++){
                        float dx=.58f*i;
                        ray(root,new Vec3(dx*.25f,h*.57f,.3f),new Vec3(dx,base+.23f*i,r),.054f,ink,power);
                    }
                    break;
                }
                for(int j=0;j<3;j++){
                    float theta=j*TAU/3+t*.26f;
                    arc(root,r-.14f*j,base,theta,3.5f,.18f*j,.19f,.49f,
                            j==2?0xff749b:ink,power*(1-j*.19f));
                }
            }
            case 11,14 -> {
                for(int j=-1;j<=1;j+=2){
                    float x=(family==11?.37f:.11f)*j;
                    ray(root,new Vec3(x,.87,0),new Vec3(x*1.7,.08,r),.059f,ink,power);
                    arc(root,r,.071f,.13f*j,1.09f*j,0,.12f,.31f,ink,power);
                }
            }
            case 12 -> arc(root,r,h*.46f,4.6f+progress*2.8f,-3.72f,.22f,-.42f,.18f,ink,power);
            case 13 -> {
                arc(root,r,.37f,-1.32f,2.7f,.18f,.7f,.34f,ink,power);
                arc(root,r*.88f,.98f,1.32f,-2.7f,-.15f,-.49f,.22f,0xa462ff,power);
            }
            default -> {if(quality<2)arc(root,r,.57f,-.98f,1.96f,.21f,.25f,.41f,ink,power);}
        }
    }
    private enum Form {
    REST(0,0,0), GUARD(200,0,0), PARRY(10,0,0), STAGGER(25,0,0), STEP(12,0,22),
    CUT(10,4,8), RETURN(11,5,9), THRUST(14,6,13), BREAK(22,10,32), RIPOSTE(14,4,0),
    ART(20,7,25), UNION(24,9,40),
    SUN(18,6,29), FROST(19,7,27), VIOLET(20,8,28), RAIN(22,9,31),
    THUNDER(25,12,36), FLASH(15,5,24), GALE(21,8,30);
    static final Form[] SCHOOL={SUN,FROST,VIOLET,RAIN,THUNDER,FLASH,GALE};
    static final Form[] CHAIN={CUT,RETURN,THRUST};
    final int length,hit,cost;
    Form(int length,int hit,int cost){this.length=length;this.hit=hit;this.cost=cost;}
    boolean school(){return ordinal()>=SUN.ordinal();}
    boolean heavy(){return this==BREAK||this==THUNDER;}
    boolean light(){return this==CUT||this==RETURN||this==THRUST;}
    double reach(boolean enemy){return switch(this){case THUNDER,GALE->5;case VIOLET,FROST->5.8;case SUN,FLASH->4.5;case RAIN->4;default->enemy?3.8:3.35;};}
    double cone(){return switch(this){case GALE,THUNDER,RAIN->-1.1;case VIOLET,BREAK->0;case FLASH,SUN,THRUST->.65;default->.28;};}
    String clip(){return "school_"+name().toLowerCase(java.util.Locale.ROOT);}
}
    private static final float HALF_PI=1.57079633f,TAU=6.2831853f;
    private static final Vector3f a=new Vector3f(),b=new Vector3f(),c=new Vector3f(),d=new Vector3f();
    private static final Matrix4f plane=new Matrix4f();
    private static float sn(double x){return (float)sin(x);}
    private static float cs(double x){return (float)cos(x);}
    private static float sat(float x){return max(0,min(1,x));}
    private static float out(float x){x=1-sat(x);return 1-x*x*x;}
    private static int color(int slot){return slot<0?0xff6541:slot==7?0xffcf65:PALETTE[slot];}
    private static Matrix4f at(Matrix4f camera,Vec3 p){return new Matrix4f(camera).translate((float)p.x,(float)p.y,(float)p.z);}
    private static void face(Matrix4f m,float x,float y,float z){
        plane.set(m).translate(x,y,z);plane.translation(plane.m30(),plane.m31(),plane.m32());FX.setView(plane);
    }
    private static void impact(Matrix4f m,int slot,float t,boolean heavy){
        float u=t/11,r=.09f+out(u)*(heavy?1.18f:.86f),power=(1-u)*(1-u);
        int col=color(slot);
        face(m,0,0,0);
        FX.star(0,0,(heavy?1.12f:.69f)*(.45f+power),col,power,.35f+u*.36f);
        for(int j=0;j<13;j++){
            float angle=j*2.4f,dist=r*(.75f+.31f*sn(37*j)),x=cs(angle)*dist,y=sn(angle)*dist;
            int tint=slot==7?color(j%7):j%3==0?0xfff9cd:col;
            if(slot==1)FX.facet(x,y-u*u*.6f,.054f,.27f,tint,1-u);
            else if(slot==3||slot==6)FX.glow(x,y+u,.09f,.18f,tint,1-u);
            else FX.streak(x*.58f,y*.58f-u*u*.24f,x,y-u*u*.55f,.041f,tint,1-u);
        }
        if(slot==2||slot==5||slot==7){
            FX.streak(-1,-.47f,1,.47f,.091f,col,power);FX.streak(-.63f,.83f,.63f,-.83f,.066f,0xffffff,power);
        }
    }
    private static void wave(Matrix4f root,Vec3 p,float age,float life,float limit) {
        if(age<0||age>=life)return;
        float f=age/life,r=.12f+limit*(1-(1-f)*(1-f)),alpha=(1-f)*.61f;
        Matrix4f plane=at(root,p).translate(0,.069f,0).rotateX(1.5707964f);
        FX.setView(plane);
        // Light catching the leading edge of the pressure front; no sword colours or magic glyphs.
        for(int j=0;j<128;j++) {
            float a=j*.049087385f,b=a+.049087385f;
            float u=r*(1+.017f*s(a*13+age*.24)+.012f*c(a*23)),v=r*(1+.017f*s(b*13+age*.24)+.012f*c(b*23));
            float opacity=alpha*(.62f+.3f*c(a*9+f*7));
            FX.streak(u*c(a),u*s(a),v*c(b),v*s(b),.19f+.09f*r,0xffffff,opacity*.51f);
            FX.streak(u*c(a),u*s(a),v*c(b),v*s(b),.04f+.016f*r,0xffffff,opacity);
            if(j%2==0) {
                float tail=u*(.62f+.28f*s(j*21));
                FX.streak(u*c(a),u*s(a),tail*c(a+.024f),tail*s(a+.024f),.053f,0xffffff,opacity*.68f);
            }
        }
        for(int j=0;j<33;j++) {
            float a=j*2.4f,w=.32f+.25f*c(j*32),y=.03f+s(f*PI)*(.08f+w);
            FX.setView(new Matrix4f(plane).translate(r*c(a),r*s(a),-y).rotateZ(a).rotateX(1.57f));
            FX.glow(0,0,w*.97f,w*.48f,0xffffff,alpha*.47f);
        }
    }
    static void ray(Matrix4f root,Vec3 src,Vec3 dest,float width,int color,float alpha) {
        Vec3 d=dest.subtract(src);
        Matrix4f axis=at(root,src).rotateY((float)atan2(d.x,d.z)).rotateX((float)-atan2(d.y,d.horizontalDistance()));
        float len=(float)d.length();
        for(int j=0;j<3;j++) {
            FX.setView(new Matrix4f(axis).rotateZ(j*1.0472f).rotateY(-1.5708f));
            FX.streak(0,0,len,0,width*2.5f,color,.37f*alpha);
            FX.streak(0,0,len,0,width,color,.88f*alpha);
            FX.streak(0,0,len,0,width*.18f,0xffffff,alpha);
        }
    }
    static void flare(Matrix4f root,Vec3 src,int color,float radius,float alpha,float tick) {
        for(int j=0;j<3;j++) {
            FX.setView(at(root,src).rotateY(j*1.0472f+.018f*tick));
            FX.glow(0,0,radius*1.55f,radius*1.55f,color,alpha*.8f);
            FX.glow(0,0,radius*.46f,radius*.46f,0xffffff,alpha);
            for(int k=0;k<7;k++) {
                float a=k*.8976f+tick*.074f;
                FX.streak(0,0,c(a)*radius*1.3f,s(a)*radius*1.3f,radius*.072f,color,alpha*.75f);
            }
        }
    }
    private static float s(double a){return (float)sin(a);}
    private static float c(double a){return (float)cos(a);}
    private static Matrix4f aim(Matrix4f m,Vec3 v) {
        return new Matrix4f(m).rotateY((float)atan2(v.x,v.z)).rotateX((float)-atan2(v.y,v.horizontalDistance()));
    }
    private static void ribbon(Matrix4f m,float len,float width,float spin,int color,float a) {
        FX.setView(new Matrix4f(m).rotateZ(spin).rotateY(-(float)PI/2));
        FX.streak(0,0,len,0,width*2.4f,color,a*.48f);
        FX.streak(0,0,len,0,width,color,a);
        FX.streak(0,0,len,0,width*.23f,0xfff9ef,a);
    }
    private static void rangedCast(Matrix4f root,Vec3 line,int slot,float t) {
        boolean combo=slot==7;
        int col=combo?0xffb637:PALETTE[slot];
        float f=min(1,t/(combo?11:5)),a=max(0,1-max(0,t-(combo?15:5))/(combo?19:13));
        if(a<=0)return;
        float distance=(float)line.length(),len=distance*f;
        Matrix4f axis=aim(root,line);
        // Damage is instantaneous. Show a narrow leading ray immediately, then the travelling crest.
        if(f<1)for(int j=0;j<2;j++)ribbon(axis,distance,.081f,j*1.57f,col,(1-f)*.86f);
        Matrix4f end=new Matrix4f(root).translate((float)line.x,(float)line.y,(float)line.z);
        ranged(axis,end,slot,distance,t,a);
        if(combo)FX.braid(axis,len,1.35f,t*.23f,a);
        for(int j=0;j<(combo?7:slot==2?5:3);j++) {
            float angle=j*2.39996f+t*.17f;
            Matrix4f ray=new Matrix4f(axis);
            if(slot==2)ray.rotateY((j-2)*.096f);
            if(combo)ray.translate(c(angle)*.56f,s(angle)*.56f,0);
            ribbon(ray,len,combo?.7f:.37f,angle,combo?PALETTE[j]:col,a);
        }
        int loops=combo?19:slot==6?10:6;
        for(int j=0;j<loops;j++) {
            float u=(j+t*.19f)%loops/loops;
            float radius=slot==6?1.85f*u+.47f:combo?1.1f+u*.72f:.3f+u*.57f;
            FX.setView(new Matrix4f(axis).translate(0,0,len*u).rotateY(.15f*s(j+t*.21)));
            if(slot==6||combo||slot==3)FX.ring(0,0,radius,radius,t*.12f+j,combo?PALETTE[j%7]:col,a,.065f);
            int sparks=combo?8:5;
            for(int k=0;k<sparks;k++) {
                float b=j*5+k*1.257f+t*.16f;
                float x=c(b)*radius,y=s(b)*radius;
                if(slot==1){FX.star(x,y,.38f,col,a,b);}
                else FX.glow(x,y,combo?.24f:.19f,combo?.24f:.19f,combo?PALETTE[(j+k)%7]:col,a);
            }
        }
        if(combo) {
            float pulse=.72f+.28f*s(t*.34f);
            for(int j=0;j<4;j++) {
                float u=.18f+j*.22f,rad=(.65f+j*.34f)*pulse;
                FX.setView(new Matrix4f(axis).translate(0,0,len*u).rotateY(j*.19f+t*.11f));
                FX.ring(0,0,rad,rad*.78f,t*.18f+j*.82f,PALETTE[(j+(int)floor(t/3))%7],a*.85f,.09f);
                FX.ring(0,0,rad*.62f,rad*.48f,-t*.13f-j,0xfff8dc,a*.62f,.035f);
            }
        }
        Matrix4f impact=new Matrix4f(axis).translate(0,0,len);
        FX.setView(impact);
        FX.star(0,0,combo?4.4f:2.1f,col,a,t*.13f);
        FX.ring(0,0,(1-a)*4+.3f,(1-a)*4+.3f,0,col,a,.16f);
        if(combo) {
            Vec3 tip=line;
            for(int k=0;k<4;k++) {
                FX.setView(new Matrix4f(root).translate((float)tip.x,(float)tip.y,(float)tip.z).rotateY(k*1.57f));
                float x=0;
                for(int j=0;j<14;j++) {
                    float next=s(j*13.8+k*19+floor(t/2)*31)*1.2f;
                    FX.streak(x,j,next,j+1,.42f,col,a);FX.streak(x,j,next,j+1,.13f,0xffffff,a);x=next;
                }
            }
        }
    }
    static void gather(Matrix4f root,Form move,int slot,float age){
        float u=sat(age/move.hit);if(u>=1)return;
        int count=move==Form.UNION?7:4;
        for(int j=0;j<count;j++){
            float angle=TAU*j/count+u*3.1f,r=(1-u)*1.24f+.19f;
            int col=move==Form.UNION?color(j):color(slot);
            face(root,r*cs(angle),.91f+r*sn(angle)*.6f,.61f+.33f*sn(angle+1.6f));
            FX.streak(r*.33f*cs(angle-.67),r*.25f*sn(angle-.67),0,0,.053f,col,u);
            FX.glow(0,0,.14f,.14f,col,u);
        }
    }
    // Polar cutting edge. theta=0 is straight ahead, +Z in the attack frame.
    static void arc(Matrix4f m,float radius,float height,float from,float sweep,float slope,float rise,float width,int col,float alpha){
        FX.setView(m);
        int steps=16+(int)(abs(sweep)*6);
        float last=0;
        for(int i=0;i<=steps;i++){
            float u=i/(float)steps,theta=from+u*sweep,x=sn(theta),z=cs(theta),k=sn(PI*u);
            float y=height+slope*x+rise*u,r=radius*(.94f+.06f*k);
            c.set(x*(r-width*k),y-.27f*width*k,z*(r-width*k));d.set(x*r,y,z*r);
            float power=alpha*min(1,k*3);
            if(i>0)FX.silk(a,b,c,d,(u-1f/steps)*2,u*2,col,last,power);
            a.set(c);b.set(d);last=power;
        }
    }
    private static void release(Matrix4f m,Form move,float t){
        float u=t/16,p=out(t/6),fade=(1-u)*(1-u),radius=(float)move.reach(false),r=radius*(.38f+.62f*p);
        float half=(float)acos(max(-1,move.cone()));
        int col=color(move.ordinal()-Form.SUN.ordinal());
        switch(move){
            case SUN,FLASH->{
                boolean fire=move==Form.SUN;
                FX.setView(m);
                for(int j=-2;j<=2;j++){
                    float last=0;
                    for(int i=0;i<=26;i++){
                        float v=i/26f,k=sn(PI*v),z=.53f+(r-.53f)*v,wave=v*6.7f+t*.42f+j*1.25f;
                        if(fire){
                            float x=r*(j*.24f*v+.095f*k*sn(wave));
                            float base=.3f+v*.45f+.24f*cs(wave);
                            float h=k*(.74f+.22f*sn(wave*2)+.21f*cs(wave*3.1f));
                            c.set(x,base,z);d.set(x+.29f*cs(wave),base+h,z-.31f*h);
                        }else{
                            float x=(.48f-v)*j*.94f+.13f*sn(PI*v),y=.94f+j*.16f*cs(v*PI);
                            c.set(x,y-.18f*k,z);d.set(x+.11f*k,y+.08f*k,z);
                        }
                        float power=k*(1-u);
                        if(i>0)FX.silk(a,b,c,d,(v-1/26f)*2,v*2,fire&&j%2==0?0xffac27:col,last,power);
                        a.set(c);b.set(d);last=power;
                    }
                }
                arc(m,r,.78f,-half,half*2,fire?.48f:-.27f,0,fire?1.2f:.61f,col,fade);
                if(!fire)arc(m,r*.92f,.93f,-half,half*2,.52f,0,.52f,0xa0ffce,fade);
                for(int j=0;j<24;j++){
                    float k=.5f+.5f*sn(j*42),ang=half*sn(j*33)*.82f,q=r*(.3f+.7f*k);
                    face(m,sn(ang)*q,.46f+.45f*cs(17*j)+u*(fire?1.5f:.48f),q*cs(ang));
                    FX.streak(0,0,fire?.08f:.46f,fire?.25f+k*.5f:.12f,.058f,fire?0xffab35:0x84ffcc,fade);
                }
            }
            case FROST->{
                arc(m,r,.51f,-half,half*2,-.34f,.45f,1.43f,col,fade);
                arc(m,r*.94f,.4f,-half,half*2,.41f,.13f,.61f,0xcefbff,fade);
                for(int i=-12;i<=12;i++){
                    float angle=i*half/12,dist=radius*(.69f+.21f*cs(i*15)),k=sat((t-abs(i)*.12f)/3);
                    float h=(1.34f+.74f*sn(32*i))*k*(1-u*u);
                    face(m,dist*sn(angle),.07f,dist*cs(angle));plane.rotateZ(.39f*sn(i*77));
                    FX.facet(0,0,.19f,h,col,1-u);FX.glow(0,h*.21f,.33f,h*.65f,col,fade*.63f);
                }
            }
            case VIOLET->{
                for(int j=-2;j<=2;j++){
                    float theta=j*half*.39f;
                    arc(m,r,.96f,theta-.34f,.68f,j*.15f,.29f*sn(j*7),1.6f,col,1-u);
                    FX.setView(plane.set(m).rotateY(theta).translate(0,.96f,0).rotateY(-HALF_PI));
                    FX.streak(.6f,0,r,0,.28f,col,fade*.75f);FX.streak(.95f,0,r,0,.052f,0xffdfff,fade);
                }
                arc(m,r*.78f,.84f,-half,half*2,-.42f,0,.64f,0xf5a7ff,fade);
            }
            case RAIN->{
                arc(m,r,.11f,u*3,TAU,0,0,.91f,col,1-u);
                arc(m,r*.8f,.17f,-u*4,-TAU,0,0,.53f,0x74ffe3,fade);
                rain(m,t,r,1-u);
            }
            case THUNDER->{
                arc(m,r,.12f,t*.23f,TAU,0,0,1.2f,0xffab24,fade);
                for(int j=0;j<9;j++){
                    float angle=j*TAU/9;FX.setView(plane.set(m).rotateY(angle).translate(0,.11f,0).rotateX(HALF_PI));
                    bolt(j,0,r,.088f,col,fade);
                }
                lightning(m,t,fade);
            }
            case GALE->wind(m,t,r,1-u);
            default->{}
        }
    }
    private static void bolt(int seed,float y,float height,float width,int col,float alpha){
        float x=0;
        for(int i=1;i<=13;i++){
            float next=i==13?0:(sn(seed*67+i*2.52f)+.61f*sn(seed*.41f+i*i*.77f))*height*.056f;
            float lo=y+height*(i-1)/13,hi=y+height*i/13;
            FX.streak(x,lo,next,hi,width*3,col,alpha*.48f);FX.streak(x,lo,next,hi,width,0xfff8cf,alpha);
            if(i%4==0){
                float branch=(i==8?-1:1)*height*.115f;
                FX.streak(x,lo,x+branch,lo+height*.065f,width*.67f,col,alpha);
                FX.streak(x+branch,lo+height*.065f,x+branch*.8f,lo+height*.112f,width*.49f,col,alpha);
                FX.streak(x+branch*.8f,lo+height*.112f,x+branch*1.7f,lo+height*.168f,width*.29f,col,alpha);
            }
            x=next;
        }
    }
    private static void lightning(Matrix4f m,float t,float alpha){
        for(int j=0;j<3;j++){
            float angle=TAU*j/3+.27f;
            // Keep bolts vertical, with the zigzag transverse to the camera even in side view.
            FX.setView(plane.set(m).translate(1.58f*sn(angle),.12f,1.58f*cs(angle)).rotateY((float)atan2(-m.m20(),m.m00())));
            bolt(j*47+(int)(t/3),0,6.7f,.112f,0xffae26,alpha);
            face(m,1.58f*sn(angle),.15f,1.58f*cs(angle));FX.star(0,0,1.08f,0xffbc28,alpha,.19f*t);
        }
    }
    private static void rain(Matrix4f m,float t,float radius,float alpha){
        for(int i=0;i<36;i++){
            float k=(i*.41733f+t*.112f)%1,theta=i*2.39996f,r=radius*(.58f+.4f*sn(i*55));
            FX.setView(plane.set(m).translate(sn(theta)*r,.08f,r*cs(theta)));
            if(k<.84f){
                float y=3*(.84f-k);face(m,sn(theta)*r,y,r*cs(theta));
                FX.streak(0,0,.04f,.52f,.048f,0xa5efff,alpha*sat(k*5));
            }else{
                float s=(k-.84f)*1.87f;plane.rotateX(HALF_PI);FX.ring(0,0,s,s,theta,0x5dfed1,alpha*(1-k)*6,.017f);
            }
        }
    }
    private static void wind(Matrix4f m,float t,float r,float alpha){
        FX.setView(m);
        for(int j=0;j<3;j++){
            float last=0;
            for(int i=0;i<=52;i++){
                float u=i/52f,angle=t*.47f+j*TAU/3-u*7.8f,k=sn(u*PI);
                float y=.1f+u*3.2f+.25f*sn(angle*2)*k,radius=r*(.28f+.72f*u);
                c.set(radius*cs(angle),y,radius*sn(angle));
                d.set((radius+.39f*k)*cs(angle),y+.38f*k,(radius+.39f*k)*sn(angle));
                if(i>0)FX.silk(a,b,c,d,(u-1/52f)*3,u*3,j==1?0x85e9d8:0xeaffff,last,alpha*k);
                a.set(c);b.set(d);last=alpha*k;
            }
        }
        arc(m,r,.1f,t*.23f,TAU,0,0,.7f,0x98f1e5,alpha);
        for(int i=0;i<24;i++){
            float k=(i*.386f+t*.055f)%1,theta=i*2.4f-t*.41f,q=r*(.42f+k*.56f);
            face(m,q*sn(theta),k*3,q*cs(theta));plane.rotateZ(theta);
            FX.facet(0,0,.069f,.35f,i%2==0?0x98f775:0xccfff5,alpha*sn(PI*k));
        }
    }
    static void ranged(Matrix4f axis,Matrix4f end,int slot,float length,float t,float alpha){
        if(length<.1f)return;
        int col=color(slot);
        if(slot==6)wind(end,t,2.95f,alpha);
        if(slot==3)rain(end,t,2.3f,alpha);
        if(slot==4)lightning(end,t,alpha);
        if(slot==7)for(int j=0;j<7;j++)arc(end,(1.6f+3.4f*out(t/7)),0,t*.12f+j*TAU/7,TAU/7,.18f,.22f,.81f,color(j),alpha);
        if(slot==2||slot==7)return;
        for(int j=0;j<3;j++){
            float start=TAU*j/3+t*.31f;FX.setView(axis);
            for(int i=0;i<=38;i++){
                float u=i/38f,angle=start-u*length*(slot==5?.84f:.52f),k=sn(PI*u);
                float radius=(.17f+k*(slot==6?1.6f:.73f))*(slot==0?1+.16f*sn(u*37+t):1);
                c.set(cs(angle)*radius*.55f,sn(angle)*radius*.55f,u*length);
                d.set(cs(angle)*radius,sn(angle)*radius,u*length);
                if(i>0)FX.silk(a,b,c,d,(u-1/38f)*4,u*4,j==1&&slot==0?0xffb52c:col,alpha*sn(PI*(u-1/38f)),alpha*k);
                a.set(c);b.set(d);
            }
        }
        if(slot==1)for(int i=1;i<=18;i++){
            float z=length*i/18,angle=i*2.4f+t*.08f;
            face(axis,cs(angle),sn(angle),z);plane.rotateZ(angle);FX.facet(0,-.25f,.12f,.72f,col,alpha);
        }
    }
}
