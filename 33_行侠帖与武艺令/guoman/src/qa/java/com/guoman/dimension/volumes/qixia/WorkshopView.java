package com.guoman.dimension.volumes.qixia;

import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class WorkshopView extends Screen {
    WorkshopView(){super(Component.literal("百工阁"));}
    public boolean isPauseScreen(){return true;}
    @Override public void render(GuiGraphics g,int mx,int my,float time){
        g.fillGradient(0,0,width,height,0xff13252e,0xff203b3d);
        int gold=0xfff4d396;
        g.drawString(font,"百工阁    /    锻造炉",width/16,height/12,gold,false);
        g.drawString(font,"奔雷棍    /    八式外观",width*55/100,height/12,gold,false);
        var ps=g.pose();
        ps.pushPose();
        float scale=height*.125f;
        ps.translate(width*.257f,height*.86f,100);
        ps.scale(scale,-scale,scale);
        ps.mulPose(Axis.XP.rotationDegrees(18));ps.mulPose(Axis.YP.rotationDegrees(147));
        for(int h=0;h<9;h++)for(int v=0;v<6;v++){
            if(ForgeCells.shape(Direction.NORTH,h,v).isEmpty())continue;
            int x=h%3-1,z=h/3-1;
            var state=(h==4&&v==0)?QixiaForgeBlock.FORGE.get().defaultBlockState():QixiaForgePart.stateFor(x,z,v,Direction.NORTH);
            ps.pushPose();ps.translate(x-.5,v,z-.5);
            minecraft.getBlockRenderer().renderSingleBlock(state,ps,g.bufferSource(),15728880,OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
        g.flush();ps.popPose();
        int i=0;
        for(String s:new String[]{"","_wood","_stone","_iron","_gold","_diamond","_netherite","_true"}){
            int x=width*55/100+i%4*width/10,y=height/6+i/4*height*36/100;
            float size=Math.min(width*.092f,height*.3f);
            g.fill(x,y,x+(int)size,y+(int)size,0xff32494b);
            ps.pushPose();ps.translate(x,y,0);ps.scale(size/16,size/16,1);
            var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("guoman:qixia_benlei_staff"+s));
            g.renderItem(new ItemStack(item),0,0);ps.popPose();
            i++;
        }
    }
}
