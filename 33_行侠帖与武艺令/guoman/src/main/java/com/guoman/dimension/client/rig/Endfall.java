package com.guoman.dimension.client.rig;
import com.guoman.dimension.client.fx.EndRays;
import com.guoman.dimension.volumes.qixia.prologue.EndVisitor;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static com.guoman.dimension.client.rig.EndScore.*;
import static com.guoman.dimension.client.rig.UnionScore.ease;
import static com.guoman.dimension.volumes.qixia.prologue.EndVisitor.*;
import static java.lang.Math.*;

/** Render the rescued swordsman on the same piece of End stone the player will actually approach. */
public final class Endfall extends EntityRenderer<EndVisitor> {
    private static final ResourceLocation HILLS=ResourceLocation.fromNamespaceAndPath("guoman","textures/prologue/beyond.png");
    private static final ResourceLocation EMBER=ResourceLocation.fromNamespaceAndPath("guoman","textures/prologue/ember.png");
    private static final int LIGHT=LightTexture.FULL_BRIGHT;
    private static final ResourceLocation SHADE=ResourceLocation.fromNamespaceAndPath("minecraft","textures/misc/shadow.png");
    private final ItemStack plain=new ItemStack(Items.GOLDEN_APPLE);
    private final ItemStack apple=new ItemStack(Items.ENCHANTED_GOLDEN_APPLE);
    private final ItemStack mirror=new ItemStack(QixiaItems.MIRROR.get());
    private final ItemStack blank=new ItemStack(QixiaItems.MIRROR_BLANK.get());
    private final ItemStack[] ingots={new ItemStack(Items.AMETHYST_SHARD),new ItemStack(Items.GOLD_INGOT),
            new ItemStack(Items.ENDER_PEARL),new ItemStack(Items.GLASS),new ItemStack(Items.AMETHYST_SHARD),new ItemStack(Items.GOLD_INGOT)};
    public Endfall(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public ResourceLocation getTextureLocation(EndVisitor v){return HILLS;}
    @Override public void render(EndVisitor actor,float yaw,float partial,PoseStack ps,MultiBufferSource buf,int light){
        int mode=actor.stage();
        if(mode<=DUE||mode>FORGING&&mode!=GATE)return;
        float t=actor.sceneTime(partial);
        ps.pushPose();ps.mulPose(Axis.YP.rotationDegrees(actor.bearing()));
        Matrix4f inverse=new Matrix4f(ps.last().pose()).invert();
        var fx=new EndRays.Pose(actor,t);
        if(mode==GATE||mode==FALL&&t<50)rift(ps,buf,t,mode==GATE);
        if(mode==FALL&&t>13&&t<IMPACT)flight(ps,buf,t,fx,inverse);
        else if(mode==FALL&&t>=IMPACT||mode==WOUNDED||mode==EATING)ground(ps,buf,mode,t,fx,inverse);
        else if(mode==SITE||mode==FORGING)forge(ps,buf,mode,t);
        ps.popPose();
        EndRays.queue(fx);
    }
    private static void vertex(VertexConsumer v,Matrix4f matrix,Vector3f p,float u,float w){
        v.addVertex(matrix,p.x,p.y,p.z).setColor(255,255,255,255).setUv(u,w)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIGHT).setNormal(0,0,1);
    }
    private static void rift(PoseStack ps,MultiBufferSource bufs,float t,boolean gate){
        if(split(t,gate)<.012f)return;
        var v=bufs.getBuffer(RenderType.entityCutoutNoCull(gate?HILLS:EMBER));
        Matrix4f m=ps.last().pose();
        Vector3f center=plane(0,0,0,gate),prev=edge(0,t,gate);
        float spin=gate?0:t*.051f;
        float sx=gate?.327f:.488f,sy=gate?.489f:.488f;
        float tx=gate?.50f+(float)sin(t*.02)*.076f:.5f;
        float lastU=tx+sx*(float)cos(spin),lastV=.5f-sy*(float)sin(spin);
        for(int i=1;i<=N;i++){
            var next=edge(i,t,gate);
            double a=2*PI*i/N+spin;
            float u=tx+sx*(float)cos(a),w=.5f-sy*(float)sin(a);
            vertex(v,m,center,tx,.5f);vertex(v,m,prev,lastU,lastV);
            vertex(v,m,next,u,w);vertex(v,m,center,tx,.5f);
            prev=next;lastU=u;lastV=w;
        }
    }
    /** The last fire fades. A small ember falls through the sky, revealing the unconscious swordsman. */
    private static void flight(PoseStack ps,MultiBufferSource buf,float t,EndRays.Pose f,Matrix4f inv){
        Vector3f p=white(t);
        float release=ease(t,28,52),brace=ease(t,53,68);
        float yaw=h(t,13,116,26,84,37,31,48,103,56,157,69,345);
        float pitch=h(t,13,78,22,27,42,-32,55,-118,61,-110,69,-76);
        float roll=h(t,13,142,25,178,38,205,52,288,67,362,69,363);
        var a=new UnionActor(UnionActor.ELDER,false,t).bare().body(yaw,pitch,roll)
            .chest(3-15*release+8*brace,-4+26*release-25*brace,5*(1-brace))
            .head(2+28*brace,4+14*brace,3+6*release-9*brace)
            .right(5+34*release-13*brace,6+61*release-28*brace,9+21*release)
            .off(5-19*release+38*brace,9+61*release-19*brace,13+18*release-22*brace)
            .legs(2+42*release-35*brace,4+31*release-25*brace,2-22*release+23*brace,3+22*release-11*brace,4+17*release-11*brace)
            .face(t<28?Mood.HURT:t<39?Mood.WEAK:t<57?Mood.HURT:Mood.WEAK)
            .air(1.45f-1.20f*brace,.54f);
        float size=1.95f*ease(t,13,18);
        a.draw(ps,buf,p.x,p.y,p.z,size);
        if(size>.04f)f.head=inv.transformPosition(a.face);
        if(t>23){
            float u=UnionScore.linear(t,23,69);
            Vector3f pos=white(t);
            float x=pos.x-.76f-.42f*(float)sin(u*PI);
            float y=max(.087f,pos.y+.51f*(1-u)-.4f*u);
            var m=new Matrix4f(ps.last().pose()).translate(x,y,pos.z-.16f+1.14f*u)
                .rotateY((float)toRadians(371+360*u)).rotateX((float)toRadians(-630+540*u))
                .rotateY(1.57f).scale(.049f,1.45f/SevenBlade.tip(SevenBlade.ELDER),.049f).scale(ease(t,23,28));
            SevenBlade.sword(buf,m,SevenBlade.ELDER,LIGHT);
            f.edge=inv.transformPosition(m.transformPosition(0,SevenBlade.tip(SevenBlade.ELDER),0,new Vector3f()));
        }
    }

    private static void shade(PoseStack ps,MultiBufferSource buf,float x,float z,float w,float d,float opacity){
        if(opacity<=0)return;
        var v=buf.getBuffer(RenderType.entityTranslucent(SHADE));
        Matrix4f m=ps.last().pose();
        for(int i=0;i<4;i++){
            int u=i>1?1:0,t=i==1||i==2?1:0;
            v.addVertex(m,x+(u*2-1)*w,.011f,z+(t*2-1)*d).setColor(5,3,20,(int)(opacity*255))
             .setUv(u,t).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIGHT).setNormal(0,1,0);
        }
    }

    private void ground(PoseStack ps,MultiBufferSource buf,int stage,float clock,EndRays.Pose f,Matrix4f inv){
        boolean impact=stage==FALL,eat=stage==EATING;
        float t=eat?clock:0;
        float down=impact?1-ease(clock,IMPACT,IMPACT+18):0;
        float breath=(float)sin((impact?clock-LANDED:clock)*.157f);
        float rise=ease(t,3,25),sit=ease(t,52,72),stand=ease(t,132,154);
        float meditate=sit*(1-stand),fold=ease(t,51,70)*(1-ease(t,123,142));
        float dip=ease(t,155,164)*(1-ease(t,164,176));
        float bite=t>24&&t<52?(float)pow(sin((t-24)*PI/9),2):0;
        float chewing=ease(t,23,29)*(1-ease(t,47,54));
        Vector3f p=white(impact?clock:LANDED);
        p.y+=.023f+.009f*breath+.195f*rise+.024f*sit+.414f*stand-.026f*dip;
        float height=1.95f;
        float roll=3+2*down+breath-3*rise;
        float pitch=h(t,0,-76,9,-68,24,-55,50,-53,64,-9,72,-3,125,-3,135,-24,154,0)-10*dip;
        float tilt=h(t,0,39,11,44,23,46,50,41,65,0,75,-7,117,-7,137,12,151,1,164,-9,181,3)+2*breath-7*bite;
        float elbow=h(t,0,9,8,21,23,62,37,82,51,73,63,38,76,31,90,48,100,62,111,32);
        float high=h(t,0,.36f,9,-.24f,18,.06f,28,.54f,50,.56f,61,-.35f,73,-.4f,86,.02f,104,.07f,120,-.34f);
        float across=h(t,0,.34f,14,.35f,25,-.42f,51,-.39f,61,.12f,79,.25f,93,-.56f,105,-.46f,119,.28f);
        var mood=impact?Mood.HURT:!eat?(breath<-.87f?Mood.BLINK:Mood.WEAK):
                t<20?Mood.SURPRISE:t<54?(bite>.45?Mood.BLINK:Mood.TALK):t<122?Mood.BLINK:
                t<154?Mood.ALERT:t<165?Mood.FRIENDLY:Mood.TALK;
        var a=new UnionActor(UnionActor.ELDER,false,clock).bare().face(mood)
            .body(-15+12*stand,pitch,roll)
            .head(tilt,18*(1-rise)-6*rise+7*stand,-3+breath)
            .chest(-4+6*rise-2*stand-6*dip,-5+3*rise,-1)
            .reach(true,across,high,h(t,0,.53f,10,.59f,24,.72f,30,.58f,49,.57f,65,.68f,90,.38f,105,.38f,120,.49f)-.051f*chewing*bite)
            .off(24-15*rise+27*sit+5*stand,51-40*rise,elbow)
            .legs(9+42*sit-47*stand,10+92*sit-99*stand,3+21*sit-25*stand,14+103*sit-114*stand,10-4*stand)
            .lotus(fold).air(.25f,.4f);
        if(t>=55){
            float channel=ease(t,58,76)*(1-ease(t,115,138));
            float pulse=(float)sin((t-75)*.175f);
            float lift=-.71f+channel*(.78f+.115f*pulse)+.46f*dip;
            float width=.18f-channel*.63f-.49f*dip;
            a.reach(true,width,lift,.38f+.24f*channel+.33f*dip)
             .reach(false,-width,lift-.095f*channel,.39f+.23f*channel+.27f*dip);
        }
        // Lift the hilt with the open hand. Once it reaches the shoulder, let the hands meet to salute.
        if(t>119&&t<159){
            float lean=ease(t,119,130)*(1-ease(t,138,150));
            float sheath=ease(t,130,146)*(1-ease(t,146,159));
            a.reach(true,.18f+.40f*lean+.44f*sheath,-.71f+.10f*lean+1.13f*sheath,
                    .38f+.15f*lean-.57f*sheath);
        }
        shade(ps,buf,0,0,.87f,1.50f-.8f*sit,.76f);
        shade(ps,buf,-.10f,.6f,.64f,.67f,.58f*(1-rise));
        a.draw(ps,buf,p.x,p.y,p.z,height);
        f.head=inv.transformPosition(a.face);f.hand=inv.transformPosition(a.grip);
        {
            float pickup=ease(t,120,130),carry=ease(t,141,155);
            float bounce=impact?.103f*(float)sin(PI*ease(clock,IMPACT,IMPACT+10)):0;
            var handle=new Vector3f(-.76f,.087f+bounce,.68f).lerp(f.hand,pickup);
            // Let the blade trail to the outside before sweeping behind the right shoulder.
            handle.lerp(new Vector3f(-.325f,1.325f,-.38f),carry);
            float az=h(t,0,11,121,11,130,45,141,39,148,7,155,-71);
            float dipBlade=h(t,0,-90,122,-90,132,-92,139,-120,147,-141,155,-151);
            var m=new Matrix4f(ps.last().pose()).translate(handle)
                    .rotateY((float)toRadians(az)).rotateX((float)toRadians(dipBlade))
                    .rotateY(1.57f).scale(.049f,1.40f/SevenBlade.tip(SevenBlade.ELDER),.049f);
            SevenBlade.sword(buf,m,SevenBlade.ELDER,LIGHT);
        }
        if(eat&&t<55){
            var appleAt=new Vector3f(f.hand).add(.02f,.056f,.083f);
            appleAt.lerp(new Vector3f(f.head).add(-.059f,-.158f,.389f),chewing*(.66f+.29f*bite));
            appleAt.lerp(new Vector3f(-.04f,.82f,1.57f),1-ease(t,0,11));
            float size=.369f*(1-.16f*ease(t,28,31)-.18f*ease(t,37,40))*(1-ease(t,46,54));
            item(ps,buf,f.enchanted()?apple:plain,appleAt,size,16+6*breath,-19+19*bite);
            f.apple=appleAt;
        }
    }
    private void forge(PoseStack ps,MultiBufferSource buf,int mode,float clock){
        boolean active=mode==FORGING;
        float t=active?clock:0;
        float gather=ease(t,0,17),fold=ease(t,26,74);
        float y=.91f+.094f*(float)sin(.112f*clock)+.49f*gather-.36f*fold;
        float yaw=active?360*ease(t,0,51)+360*ease(t,51,91):clock*2;
        if(active&&t<=76){
            for(int j=0;j<6;j++){
                float r=(1.15f-.64f*(1-gather))*(1-fold);
                float theta=(float)(t*.118+PI*j/3);
                var p=new Vector3f((float)cos(theta)*r,y+.34f*(float)sin(2*theta)*(1-fold),(float)sin(theta)*r);
                item(ps,buf,ingots[j],p,.36f*(1-fold),t*5+30*j,t*2);
            }
        }
        item(ps,buf,t>72?mirror:blank,new Vector3f(0,y,0),.78f+.23f*fold,yaw,0);
    }
    private static void item(PoseStack ps,MultiBufferSource buf,ItemStack item,Vector3f p,float size,float yaw,float angle){
        if(size<.008f)return;
        ps.pushPose();ps.translate(p.x,p.y,p.z);
        ps.mulPose(Axis.YP.rotationDegrees(yaw));ps.mulPose(Axis.ZP.rotationDegrees(angle));
        ps.scale(size,size,size);
        var mc=Minecraft.getInstance();
        mc.getItemRenderer().renderStatic(item,ItemDisplayContext.NONE,LIGHT,OverlayTexture.NO_OVERLAY,ps,buf,mc.level,174);
        ps.popPose();
    }
}
