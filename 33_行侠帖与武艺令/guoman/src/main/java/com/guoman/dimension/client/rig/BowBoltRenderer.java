package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.boss.QixiaFoeBolt;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

/** Same 3D arrow on the string and in flight. The underlying entity still owns collision and damage. */
public final class BowBoltRenderer extends ThrownItemRenderer<QixiaFoeBolt> {
    private static final ResourceLocation WHITE=ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");
    public BowBoltRenderer(EntityRendererProvider.Context context){super(context,1,true);}
    @Override public void render(QixiaFoeBolt e,float yaw,float partial,PoseStack ps,MultiBufferSource out,int light){
        if(e.kind()!=QixiaFoeBolt.Kind.ARROW){
            super.render(e,yaw,partial,ps,out,light);
            return;
        }
        var v=e.getDeltaMovement().normalize();
        if(v.lengthSqr()<.01)return;
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotationTo(1,0,0,(float)v.x,(float)v.y,(float)v.z));
        ps.translate(-.46,0,0);
        arrow(ps,out,light);
        ps.popPose();
    }
    static void arrow(PoseStack ps,MultiBufferSource out,int light){
        var v=out.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        var t=ps.last();
        box(t,v,light,0,.82f,.016f,.016f,0xffab703a);
        box(t,v,light,.02f,.16f,.056f,.009f,0xffcb3b26);
        box(t,v,light,.02f,.16f,.009f,.056f,0xfff8d698);
        box(t,v,light,.16f,.19f,.023f,.023f,0xffe1a34d);
        box(t,v,light,.76f,.80f,.026f,.026f,0xff533833);
        box(t,v,light,.80f,.85f,.053f,.031f,0xff697890);
        box(t,v,light,.85f,.90f,.034f,.025f,0xffbbcfe3);
        box(t,v,light,.90f,.945f,.016f,.016f,0xffedfaff);
    }
    private static final int[][] FACES={
        {0,4,6,2,-1,0,0},{1,3,7,5,1,0,0},{0,1,5,4,0,-1,0},
        {2,6,7,3,0,1,0},{0,2,3,1,0,0,-1},{4,5,7,6,0,0,1}
    };
    private static void box(PoseStack.Pose t,VertexConsumer v,int light,float a,float b,float h,float d,int rgb){
        for(var face:FACES)for(int j=0;j<4;j++){
            int i=face[j];
            v.addVertex(t,(i&1)==0?a:b,(i&2)==0?-h:h,(i&4)==0?-d:d).setColor(rgb)
                .setUv(j==0||j==3?0:1,j<2?0:1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(t,face[4],face[5],face[6]);
        }
    }
}
