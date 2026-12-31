package com.guoman.dimension.client.fx;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** Reusable post pass. The color and depth come from the same main framebuffer, including real terrain. */
public final class ScreenFilm {
    private TextureTarget frame;
    public void release(){
        if(frame!=null){frame.destroyBuffers();frame=null;}
    }
    public void draw(ShaderInstance shader, ResourceLocation... plates){
        var main=Minecraft.getInstance().getMainRenderTarget();
        if(main.width<=0||main.height<=0||!main.useDepth)return;
        int[] active=new int[2+plates.length];
        for(int i=0;i<active.length;i++)active[i]=RenderSystem.getShaderTexture(i);
        var saved=RenderSystem.getShader();
        int w=main.width,h=main.height;
        try{
            if(frame==null||frame.width!=w||frame.height!=h||main.isStencilEnabled()!=frame.isStencilEnabled()){
                release();
                frame=new TextureTarget(w,h,true,Minecraft.ON_OSX);
                if(main.isStencilEnabled())frame.enableStencil();
            }
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,frame.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0,0,w,h,0,0,w,h,GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT,GL11.GL_NEAREST);
            main.bindWrite(true);
            RenderSystem.disableDepthTest();RenderSystem.depthMask(false);
            RenderSystem.disableCull();RenderSystem.disableBlend();
            RenderSystem.setShaderTexture(0,frame.getColorTextureId());
            RenderSystem.setShaderTexture(1,frame.getDepthTextureId());
            for(int i=0;i<plates.length;i++)RenderSystem.setShaderTexture(i+2,plates[i]);
            RenderSystem.setShader(()->shader);
            var quad=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
            quad.addVertex(-1,-1,0);quad.addVertex(1,-1,0);quad.addVertex(1,1,0);quad.addVertex(-1,1,0);
            BufferUploader.drawWithShader(quad.buildOrThrow());
        }finally{
            main.bindWrite(true);
            RenderSystem.depthMask(true);RenderSystem.enableDepthTest();
            RenderSystem.enableCull();RenderSystem.disableBlend();RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1,1,1,1);RenderSystem.setShader(()->saved);
            for(int i=0;i<active.length;i++)RenderSystem.setShaderTexture(i,active[i]);
        }
    }
}
