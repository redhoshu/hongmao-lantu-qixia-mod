package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.Showpiece;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;

/** 使用陈设中保存的原物渲染，酒色、附魔、模型覆盖都来自该栈。 */
final class ShowpieceRenderer implements BlockEntityRenderer<Showpiece.Stand> {
    @Override public void render(Showpiece.Stand stand,float partial,PoseStack ps,MultiBufferSource out,int light,int overlay){
        var item=stand.held();
        var f=Showpiece.form(item);
        if(f==null)return;
        ps.pushPose();
        ps.translate(.5,(8-f.base)/16.0*f.scale+.002,.5);
        ps.mulPose(Axis.YP.rotationDegrees(switch(stand.getBlockState().getValue(Showpiece.FACING)){
            case EAST -> -90;case SOUTH -> 180;case WEST -> 90;default -> 0;
        }));
        if(f.flat)ps.mulPose(Axis.XP.rotationDegrees(90));
        ps.scale(f.scale,f.scale,f.scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(item,ItemDisplayContext.NONE,light,overlay,ps,out,stand.getLevel(),0);
        ps.popPose();
    }
}
