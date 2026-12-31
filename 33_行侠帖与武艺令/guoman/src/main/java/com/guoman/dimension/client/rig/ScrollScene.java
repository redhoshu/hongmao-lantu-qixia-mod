package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Arrays;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import static com.guoman.dimension.client.rig.UnionActor.*;
import static com.guoman.dimension.client.rig.UnionScore.*;
import static com.guoman.dimension.client.rig.UnionMoves.*;
import static com.guoman.dimension.client.rig.ScrollProps.*;
import static com.guoman.dimension.client.rig.RiverScroll.WIDE;

/** Virtual stage with a far ensemble and a foreground plane. Actors remain skinned meshes
 * all the way to the close-ups. The sword and the lights use the same posed joints. */
abstract class ScrollScene implements UnionFilm.Shot {
    private static final float D=UnionShots.D;
    private final PoseStack lens=new PoseStack();
    private final MultiBufferSource.BufferSource buf;
    private final boolean restored;
    final int f;
    private final float[][] edges=new float[7][4];
    private final float[] palms=empty(),focus=empty(),heart=empty(),hands=empty(),pair=empty();
    // XY, size in units of picture height, strength. z/w are zero off cue.
    private final float[] flash={.5f,.5f,0,0},cloud={.5f,.5f,0,0},accent={.5f,.5f,0,0},
        shield={.5f,.5f,0,0},swipe={.5f,.5f,0,0},cast={0,.012f,0,0};
    private record Figure(boolean near,UnionActor actor,float x,float y,float h,float z,int item,float tilt){}
    private record Prop(boolean near,int style,float x,float y,float h,float z,float pitch,float yaw,float roll){}
    private final ArrayList<Figure> castList=new ArrayList<>(8);
    private final ArrayList<Prop> debris=new ArrayList<>(6);
    private static final ResourceLocation[] PAINT={tex("night"),tex("shrines"),tex("cliffs"),tex("weather")};
    private static ResourceLocation tex(String key){return ResourceLocation.fromNamespaceAndPath("guoman","textures/union/"+key+".png");}
    static void sets(int pose){
        for(int i=0;i<PAINT.length;i++)RenderSystem.setShaderTexture(i+8,PAINT[i]);
    }
    ScrollScene(int tick,boolean alternate,MultiBufferSource.BufferSource buf){
        f=tick;restored=alternate;this.buf=buf;
        for(float[] edge:edges)Arrays.fill(edge,-5f);
    }
    static ScrollScene of(int f,boolean shali,MultiBufferSource.BufferSource out){
        ScrollScene shot=f<1318?new MoonBridge(f,shali,out):f<2504?new ThreeStorm(f,shali,out):
            f<4290?new FourSeats(f,shali,out):f<5726?new FiveWall(f,shali,out):new SixBamboo(f,shali,out);
        shot.compose();
        return shot;
    }
    abstract void compose();
    private static float[] empty(){return new float[]{-5,-5,-5,-5};}
    private static void vec(ShaderInstance shader,String name,float[] a){
        shader.safeGetUniform(name).set(a[0],a[1],a[2],a[3]);
    }
    @Override public void send(ShaderInstance shader){
        for(int i=0;i<7;i++)vec(shader,"Sword"+i,edges[i]);
        vec(shader,"Palms",palms);vec(shader,"Focus",focus);vec(shader,"Heart",heart);
        vec(shader,"Hands",hands);vec(shader,"Pair",pair);vec(shader,"Crossing",flash);
        vec(shader,"Cloud",cloud);vec(shader,"Accent",accent);vec(shader,"Swipe",swipe);
        vec(shader,"Cast",cast);vec(shader,"Shield",shield);
    }
    private void cue(float[] a,float x,float y,float z,float w){a[0]=x;a[1]=y;a[2]=z;a[3]=w;}
    void hit(float x,float y,float radius,float strength){cue(flash,x,y,radius,strength);}
    void ring(float x,float y,float radius,float strength){cue(cloud,x,y,radius,strength);}
    void beam(float x,float y,float radius,float strength){cue(accent,x,y,radius,strength);}
    void guard(float x,float y,float radius,float strength){cue(shield,x,y,radius,strength);}
    void sweep(float x,float y,float radius,float angle){cue(swipe,x,y,radius,angle);}
    void light(float power,float width){cast[0]=power;cast[1]=width;}
    void pan(float x,float y){cast[2]=x;cast[3]=y;}
    float v(float... track){return k(f,track);}
    float e(float a,float b){return ease(f,a,b);}
    float t(float a,float b){return linear(f,a,b);}
    float pulse(float a,float b,float c,float d){return e(a,b)-e(c,d);}
    float arc(float a,float b){return sin(t(a,b)*180);}
    UnionActor actor(int i){return new UnionActor(i,restored,f).wide();}
    void cast(UnionActor a,float x,float y,float h){place(true,a,x,y,h,1);}
    void rear(UnionActor a,float x,float y,float h){place(false,a,x,y,h,1.41f);}
    void face(UnionActor a,float x,float y,float height){cast(a.pinFace(x,y),.5f,.5f,height);}
    void hand(UnionActor a,float x,float y,float height){cast(a.pinGrip(x,y),.5f,.5f,height);}
    void place(boolean near,UnionActor a,float x,float y,float h,float z){
        equip(near,a,x,y,h,z,-1,0);
    }
    void equip(boolean near,UnionActor a,float x,float y,float h,float z,int item,float angle){
        if(z>.01f&&h>.002f)castList.add(new Figure(near,a,x,y,h,z,item,angle));
    }
    void prop(boolean near,int id,float x,float y,float h,float z,float pitch,float yaw,float roll){
        if(h>.001f&&z>.01f)debris.add(new Prop(near,id,x,y,h,z,pitch,yaw,roll));
    }
    private static void project(float[] a,int offset,Vector3f v){
        if(v.z>=-.038f)return;
        a[offset]=.5f-D*v.x/(v.z*WIDE);
        a[offset+1]=.5f+D*v.y/v.z;
    }
    @Override public void draw(boolean near){
        for(Figure h:castList)if(near==h.near){
            float z=h.z;
            UnionActor a=h.actor;
            a.draw(lens,buf,(h.x-.5f)*WIDE*z,(.5f-h.y)*z,-D*z,h.h*z);
            if(a.armed()&&a.role<7){project(edges[a.role],0,a.grip);project(edges[a.role],2,a.tip);}
            if(a.role==RED||a.role==ICE){
                project(focus,2*a.role,a.face);project(heart,2*a.role,a.heart);project(pair,2*a.role,a.left);
            }
            if(a.role==THUNDER&&f>=5505&&f<5545)project(palms,2,a.left);
            if(a.role==YOUNG||a.role==PIG||a.role==TIGER){
                project(palms,0,a.grip);project(palms,2,a.left);
                project(hands,0,a.face);project(hands,2,a.heart);
            }
            if(h.item>=0)ScrollProps.grip(buf,a,h.item,h.tilt,h.h*h.z);
        }
        for(Prop g:debris)if(near==g.near){
            float z=g.z;
            ScrollProps.draw(buf,g.style,(g.x-.5f)*WIDE*z,(.5f-g.y)*z,-D*z,g.h*z,g.pitch,g.yaw,g.roll);
        }
        buf.endBatch();
    }
    /** The same blade contact serves a full-width insert and a moving ensemble. An independent
     * plane for each wrist prevents crossed swords from detaching when the camera whips up. */
    void converge(int count,int entry,int clash,int ascent,int leave,float cx,float cy,float radius,float phase){
        float close=e(entry,clash),fly=t(ascent,leave),lift=e(clash,ascent);
        float dx=cx,dy=cy+.025f*(1-close)+1.07f*fly*fly;
        float rot=phase+12*close+17*lift+7*fly;
        float distance=radius*(1.52f-.55f*close-.41f*lift)*(1-.12f*fly);
        float flare=arc(clash-1,clash+10);
        for(int n=0;n<count;n++){
            int id=switch(count){
                case 3->new int[]{RED,PURPLE,ICE}[n];
                case 4->new int[]{RED,PURPLE,ICE,RAIN}[n];
                case 5->new int[]{RED,THUNDER,ICE,PURPLE,RAIN}[n];
                case 6->new int[]{RED,THUNDER,PURPLE,ICE,GREEN,RAIN}[n];
                default->n;
            };
            float a=rot+n*360f/count,s=sin(a),c=cos(a);
            float x=dx+c*distance/WIDE,y=dy+s*distance*(.52f-.27f*lift)+.177f*lift;
            float h=distance*(.98f+.062f*(id%3))*(.88f+.13f*s);
            float front=1.33f-.19f*s+.01f*n;
            float yaw=-s*73,bank=90*c+23*s+18*lift;
            // On the left, rotate the crown to screen right. The sword arm leads.
            var l=dive(actor(id),close)
                .body(yaw,-34+14*lift,bank*(1-.47f*lift))
                .head(23,11*c,-7*s)
                .reach(true,.16f,.68f,.63f)
                .off(-39+11*c,28+14*s,13+12*lift).legs(11+12*c,28+9*s,-23,25-15*s,11)
                .steel(.63f,.94f,5);
            l.meet(dx+(1-close)*.53f*c*distance/WIDE,dy+(1-close)*.41f*s*distance,.093f+.113f*s);
            place(s>=0,l,x,y,h,front);
        }
        light(1.03f,.011f+flare*.007f);
        hit(dx,dy,.133f+.45f*flare+.13f*close+.08f*lift,close*(.91f+.44f*flare));
        ring(dx,dy-.024f,t(clash,leave)*1.36f,e(clash,clash+3)*(1-.44f*fly));
        beam(dx,dy,.013f+.024f*lift,e(clash+3,ascent+2));
    }
    // Axial rushes in the first three chapters share a physical wrist and blade.
    // The rain sword swings out on the other side of the eye line as Doudou rolls.
    void corkscrew(int role,float angle,float x,float y,float h){
        float c=cos(angle),s=sin(angle);
        boolean rain=role==RAIN, ice=role==ICE, violet=role==PURPLE;
        float aim=rain?-.145f:violet?-.143f:-.191f;
        float wrist=rain?-.54f:violet?-.437f:ice?-.503f:-.43f;
        var a=actor(role).body(0,rain?-81:-77,angle).head(rain?82:76,0,0).chest(-1,0,0)
                .reach(true,wrist,.718f,rain?.492f:.518f).off(-42,65,22)
                .legs(-21,19,-19,25,13).air(1.48f,1.1f).face(Mood.FIGHT)
                .meet(x+aim*.564f*h*s,y+aim*h*c,.404f).steel(.56f,.813f,10);
        face(a,x,y,h);
        light(ice?.81f:1.03f,(ice?.023f:rain?.038f:.029f)*h);hit(x,y,.259f*h,.288f);
        sweep(x,y,.362f*h,angle);
    }
    void pointOnly(int n,float dx,float dy,int start,int meet){
        float u=e(start,meet),blast=arc(meet-2,meet+7);
        int[] ids={ICE,RED,PURPLE,RAIN};
        for(int i=0;i<n;i++){
            float x=i<2?i==0?-.79f:1.79f:.625f;
            float y=i<2?1.008f:i==2?1.947f:-.91f;
            float w=.79f+.19f*blast;
            var hand=actor(ids[i]).right(144,6,9).steel(.8f,w,0)
                .pinGrip(x,y).meet(dx+(x-dx)*(1-u)*.466f,dy+(y-dy)*(1-u)*.366f,.14f);
            // The hilt is just outside the gate. Only the foremost part of each blade is visible.
            float theta=i==0?-92:i==1?92:i==2?0:180;
            place(i==2,hand.body(0,0,theta),x,y,1.36f,1+i*.21f);
        }
        light(.93f,.042f);hit(dx,dy,.149f+.21f*blast,u*.97f);
    }

    /** Manually animated debris, variable depth. The same seed gives a stable shard after a seek. */
    void shatter(int count,int birth,int stop,float cx,float cy,float burst,int type){
        for(int i=0;i<count;i++){
            float g=t(birth+i%5,stop+i%5);
            if(g<.001f||g>=.998f)continue;
            float theta=137.508f*i+birth%53,u=sin(theta*.29f),l=.68f+.34f*cos(theta*.377f);
            float x=cx+cos(theta)*g*burst*l*.741f;
            float y=cy+sin(theta)*g*burst*l+g*g*.26f-.07f*g;
            float h=(.025f+.124f*(u*.5f+.5f))*(.33f+g*(.814f+.52f*u));
            prop(u>.33f,type==0?i%7==0?LOG:i%5==0?BRANCH:ROCK:type,
                x,y,h,1.17f-.51f*u,theta*g*1.04f,theta*1.73f,43*i+g*(211+250*u));
        }
    }
    void soldiers(int n,boolean row,float x,float y,float gap,float size,float shock,float flee){
        for(int i=0;i<n;i++){
            float s=sin(i*119),c=cos(i*173),h=size*(1+.119f*c),k=i-(n-1)*.5f;
            float sign=s<0?1:-1;
            var a=actor(row?GUARD:SCOUT)
                .body((-11+19*s)*(1-flee)+flee*sign*74,-6+21*shock-56*flee,11*c+flee*s*98)
                .chest(-11+12*shock,17*s,9*c).head(9+32*shock,23*c,4*s)
                .right(29+63*shock,31+32*c,22).off(27+64*shock,28-12*c,32)
                .legs(13+flee*72,22+47*flee,-16,27+35*flee,19+8*s)
                .air(flee,.5f).face(shock>.44f?Mood.SURPRISE:Mood.GUARD);
            equip(false,a,x+k*gap+s*.051f*flee,
                y+size*(.052f*c+.048f*s)+.096f*flee*s,h,2.6f+s*.13f,KNIFE,-11+21*s+32*shock);
        }
    }
}
