package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.fx.MartialLibrary;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** Wrist keys for the forward roll. The jian stays straight; only its wake bends. */
final class WhiteCrescent {
    private WhiteCrescent(){}
    private static final ResourceLocation WHITE_PIXEL=ResourceLocation.fromNamespaceAndPath("guoman","textures/item/bai_mao_sword.png");
    static boolean shown(float f){return f>=1848&&f<1902||f>=2025&&f<2047;}
    // Exposure, grip in the original gate, free hand, projected tangent,
    // depth of the tangent, amount of bend toward screen down, arc in radians.
    // A side-on grip and a foreshortened one need different depth, even at the same x/y.
    private record Roll(int f, float x, float y, float otherX, float otherY,
                        float angle, float depth, float bend, float curl){}
    private static final RigPins.Pin[] WHITE=RigPins.of("bai_mao");
    private static final Roll[] ROLL={
        new Roll(1848,.548f,.437f,.395f,.322f, -32,.12f,-.291f,3.62f),
        new Roll(1850,.674f,.357f,.348f,.32f, 15,.05f,.79f,2.83f),
        new Roll(1852,.298f,.37f,.684f,.344f, 173,.05f,-.39f,2.91f),
        new Roll(1854,.331f,.365f,.691f,.311f, 186,.09f,-.37f,2.89f),
        new Roll(1855,.519f,.389f,.64f,.313f, 199,.34f,-.33f,1.26f),
        new Roll(1856,.658f,.413f,.339f,.343f, -1,.09f,.47f,2.69f),
        new Roll(1857,.66f,.398f,.335f,.316f, 5,-.16f,.47f,2.73f),
        new Roll(1858,.63f,.273f,.337f,.294f, 16,-.12f,.49f,2.86f),
        new Roll(1860,.586f,.255f,.363f,.357f, 11,-.04f,.45f,2.74f),
        new Roll(1862,.335f,.368f,.65f,.301f, 224,.11f,.772f,2.42f),
        new Roll(1863,.372f,.422f,.612f,.35f, 234,.12f,.828f,2.44f),
        new Roll(1865,.414f,.455f,.603f,.451f, 241,.13f,.841f,2.56f),
        new Roll(1867,.44f,.472f,.693f,.461f, 113,.49f,.596f,2.64f),
        new Roll(1869,.461f,.548f,.672f,.472f, 162,.487f,.827f,2.75f),
        new Roll(1870,.498f,.624f,.663f,.411f, 211,.57f,.673f,2.85f),
        new Roll(1872,.299f,.356f,.682f,.328f, 228,.223f,.739f,2.599f),
        new Roll(1874,.36f,.426f,.695f,.328f, 148,.11f,-.606f,2.51f),
        new Roll(1875,.253f,.485f,.728f,.326f, 159,.29f,-.583f,2.51f),
        new Roll(1876,.311f,.562f,.692f,.385f, 168,.186f,-.487f,2.38f),
        new Roll(1878,.309f,.517f,.721f,.508f, 177,.036f,-.408f,2.19f),
        new Roll(1882,.307f,.385f,.691f,.379f, 178,.037f,-.48f,1.97f),
        new Roll(1884,.308f,.368f,.687f,.359f, 175,.035f,-.538f,1.93f),
        new Roll(1885,.5f,.391f,.687f,.344f, 185,.04f,.195f,.885f),
        new Roll(1887,.503f,.391f,.691f,.352f, 184,.07f,.25f,.885f),
        new Roll(1888,.649f,.38f,.393f,.219f, 202,.33f,.31f,1.04f),
        new Roll(1889,.716f,.263f,.307f,.273f, 9,.14f,.604f,2.57f),
        new Roll(1890,.657f,.371f,.354f,.35f, 10,.29f,.325f,1.61f),
        new Roll(1892,.664f,.444f,.382f,.352f, -39,.697f,.2f,2.46f),
        new Roll(1893,.297f,.411f,.72f,.417f, 178,.058f,.601f,2.33f),
        new Roll(1894,.299f,.42f,.72f,.413f, 177,.06f,.617f,2.21f),
        new Roll(1895,.669f,.404f,.423f,.333f, -12,.261f,.402f,2.86f),
        new Roll(1897,.71f,.482f,.404f,.442f, 3,.12f,.403f,2.73f),
        new Roll(1898,.562f,.455f,.363f,.376f, -26,.828f,.246f,1.33f),
        new Roll(1899,.503f,.451f,.421f,.424f, -53,.852f,.337f,1.29f),
        new Roll(1901,.485f,.455f,.611f,.394f, -52,.89f,.206f,1.37f)
    };
    private static float blend(float a,float b,float k){return a+k*(b-a);}
    private static Roll path(float f){
        int i=0;
        while(i<ROLL.length-1 && f>=ROLL[i+1].f)i++;
        var a=ROLL[i];
        if(f<=a.f||i==ROLL.length-1)return a;
        var b=ROLL[i+1];float k=(f-a.f)/(b.f-a.f);
        float turn=(b.angle-a.angle+540)%360-180;
        return new Roll((int)f,blend(a.x,b.x,k),blend(a.y,b.y,k),blend(a.otherX,b.otherX,k),
                blend(a.otherY,b.otherY,k),a.angle+k*turn,blend(a.depth,b.depth,k),
                blend(a.bend,b.bend,k),blend(a.curl,b.curl,k));
    }
    private static void transform(RigModel m,RigPose pose,int index,Matrix4f dest){
        var b=m.bones()[index];var p=new Vector3f(b.pivot);var r=pose.rot[index];
        if(b.parent>=0)transform(m,pose,b.parent,dest);
        var s=pose.scl[index];var a=pose.pos[index];
        dest.translate(p).rotateZYX((float)toRadians(r[2]),(float)toRadians(r[1]),(float)toRadians(r[0]))
                .scale(s[0],s[1],s[2]).translate(a[0]-p.x,a[1]-p.y,a[2]-p.z);
    }
    // A camera ray constrains the wrist; depth is solved on the arm's reach
    // sphere. Beyond reach, take the closest direction with no bone stretch.
    static void hands(RigModel m,RigPose pose,Matrix4f view,float f){
        if(!FireTheatre.inTake()||f<1848||f>=1902)return;
        Vector3f root=view.transformPosition(0,m.foot()+.5f*m.height(),0,new Vector3f());
        if(root.z< -7)return; // translucent echoes retain their own pose
        var pins=WHITE;
        var matrix=new Matrix4f(view);
        transform(m,pose,m.indexOf(pins[3].bone()),matrix);
        var inv=new Matrix4f(matrix).invert();
        Roll r=path(f);
        float unit=(float)(2*tan(ForestShots.FOV*.5));
        for(int i=0;i<2;i++){
            boolean blade=pins[i].x()>pins[3].x();
            float x=blade?r.x:r.otherX,y=blade?r.y:r.otherY;
            Vector3f start=new Vector3f(m.bones()[m.indexOf(pins[8+i].bone())].pivot);
            var shoulder=matrix.transformPosition(start,new Vector3f());
            float length=start.distance(pins[i].x(),pins[i].y(),pins[i].z())*matrix.getScale(new Vector3f()).x;
            var ray=new Vector3f((x-.5f)*unit*896/720,(.5f-y)*unit,-1).normalize();
            var target=ray.mul(ray.dot(shoulder),new Vector3f());
            float extra=(float)sqrt(max(0,length*length-target.distanceSquared(shoulder)));
            float clearance=FirePose.pulse(f,1872,1874,1876,1878);
            target.fma(blade?-(.891f+.092f*clearance)*extra:-.581f*extra,ray);
            // The long horizontal hold is at full extension, so let the
            // authored shoulders take over, then resume the two-bone reach.
            float hold=FirePose.pulse(f,1876,1877.75f,1883.8f,1885);
            DrawMotion.aim(m,pose,pins,i,inv.transformPosition(target),(blade?1:.787f)*(1-hold));
        }
    }
    private static void streak(Matrix4f mat,VertexConsumer buf,int overlay,float length,float curl,float t,float offset){
        float theta=t*curl;
        float r=length*(.825f+offset*(float)sin(PI*t)*.134f);
        int alpha=(int)((1-t)*(offset==0?172:0));
        buf.addVertex(mat,r*(float)cos(theta),0,-r*(float)sin(theta))
            .setColor(214,238,255,alpha).setUv(.0625f,.125f)
            .setOverlay(overlay).setLight(0xf000f0).setNormal(0,1,0);
    }
    static void draw(Mob mob,float f,float height,Matrix4f hand,Matrix4f feet,Quaternionf held,
                     MultiBufferSource buffers,int light,int overlay){
        var m=new Matrix4f(hand);
        float pitch=FirePose.ramp(f,1858,1865);
        // The first turn is a high, wide horizontal sweep. In the dive the wrist
        // rolls back into the interpolated cut, with the flat facing outwards.
        float lean=(float)(.29*sin(.77*(f-1851))+.31);
        var free=new Quaternionf().rotateZ(lean).rotateX(.42f);
        var cut=new Quaternionf(held).rotateZ((float)PI*.5f).rotateX(1.27f);
        var spin=free.slerp(cut,pitch);

        if(FireTheatre.inTake() && f>=1848 && f<1902 && m.m32()>-7.37f){
            Roll key=path(f);
            var inv=new Matrix4f(m).invert();
            float tx=(float)cos(toRadians(key.angle)),ty=(float)sin(toRadians(key.angle));
            float span=(float)sqrt(1-key.depth*key.depth);
            float arc=(float)sqrt(1-key.bend*key.bend);
            if(f<1851 || f>=1862 && f<1889 || f>=1893)arc=-arc;
            Vector3f tangent=inv.transformDirection(new Vector3f(tx*span,ty*span,key.depth)).normalize();
            Vector3f normal=inv.transformDirection(new Vector3f(-ty*key.bend-tx*arc*key.depth,
                    tx*key.bend-ty*arc*key.depth,span*arc)).normalize();
            Vector3f middle=normal.cross(tangent,new Vector3f()).normalize();
            tangent.cross(middle,normal);
            var basis=new org.joml.Matrix3f().setColumn(0,tangent).setColumn(1,middle).setColumn(2,normal);
            spin.setFromNormalized(basis);
        }
        m.rotate(spin);
        var blade=new Matrix4f(m).rotateZ(-(float)PI*.5f).scale(.022f*height);
        SevenBlade.sword(buffers,blade,SevenBlade.ELDER,light,mob.getMainHandItem());
        float tip=SevenBlade.tip(SevenBlade.ELDER);
        if(MartialLibrary.queued(mob))MartialLibrary.edge(mob,feet,blade,tip);
        // The cinema pass composites a projected silver wake after actor lighting.
        if(FireTheatre.inTake())return;
        var buf=buffers.getBuffer(RenderType.entityTranslucent(WHITE_PIXEL));
        float curl=f<1902?path(f).curl:2.75f-1.72f*pitch;
        float reach=.022f*height*tip;
        for(int j=0;j<20;j++){
            float a=j*.05f,b=(j+1)*.05f;
            for(int side=-1;side<=0;side++){
                streak(m,buf,overlay,reach,curl,a,side);
                streak(m,buf,overlay,reach,curl,b,side);
                streak(m,buf,overlay,reach,curl,b,side+1);
                streak(m,buf,overlay,reach,curl,a,side+1);
            }
        }
    }
}
