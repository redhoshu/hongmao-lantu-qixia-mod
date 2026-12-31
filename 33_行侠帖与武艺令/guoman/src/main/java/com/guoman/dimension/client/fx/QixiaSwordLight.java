package com.guoman.dimension.client.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import java.io.IOException;

/** One shared light layer for all active sword skills and valley encounters. */
final class QixiaSwordLight {
    private static final ResourceLocation SILK=ResourceLocation.fromNamespaceAndPath("guoman","textures/fx/triggered_silk.png");
    private static final ResourceLocation MIST=ResourceLocation.fromNamespaceAndPath("guoman","textures/fx/triggered_mist.png");
    private static ShaderInstance flow,echo,merge;
    private static TextureTarget light,soft;
    private static VertexBuffer geometry;
    private static int quality=2,idle;
    private static boolean failed,confirmed;

    static void register(RegisterShadersEvent event) {
        com.guoman.dimension.client.rig.FireFilm.register(event);
        com.guoman.dimension.client.rig.UnionFilm.register(event);
        com.guoman.dimension.client.rig.ArtScenery.register(event);
        FiveArts.register(event);
        flow=echo=merge=null;
        failed=confirmed=false;
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),ResourceLocation.fromNamespaceAndPath("guoman","sword_flow"),DefaultVertexFormat.POSITION_TEX_COLOR),s->flow=s);
            event.registerShader(new ShaderInstance(event.getResourceProvider(),ResourceLocation.fromNamespaceAndPath("guoman","sword_echo"),DefaultVertexFormat.POSITION),s->echo=s);
            event.registerShader(new ShaderInstance(event.getResourceProvider(),ResourceLocation.fromNamespaceAndPath("guoman","sword_merge"),DefaultVertexFormat.POSITION),s->merge=s);
        } catch(IOException | RuntimeException ex) {
            failed=true;
            LogUtils.getLogger().warn("Seven Swords: using basic effects after shader load failure",ex);
        }
    }
    static boolean available() {
        return quality>0&&!failed&&flow!=null&&echo!=null&&merge!=null;
    }
    static Component cycle() {
        quality=(quality+2)%3;
        return Component.translatable(quality!=0&&!available()?"seven.fx.fail":"seven.fx."+quality);
    }
    static void tick(boolean disconnected) {
        if(light!=null&&(disconnected||!available()||++idle>160))release();
    }
    private static void release() {
        if(light!=null)light.destroyBuffers();
        if(soft!=null)soft.destroyBuffers();
        if(geometry!=null)geometry.close();
        light=soft=null;
        geometry=null;
    }
    private static void targets(RenderTarget main) {
        idle=0;
        int w=main.width,h=main.height;
        if(light!=null&&light.width==w&&light.height==h&&light.isStencilEnabled()==main.isStencilEnabled())return;
        release();
        light=new TextureTarget(w,h,true,Minecraft.ON_OSX);
        if(main.isStencilEnabled())light.enableStencil();
        light.setFilterMode(GL11.GL_LINEAR);
        light.setClearColor(0,0,0,0);
        soft=new TextureTarget(Math.max(1,(w+1)/2),Math.max(1,(h+1)/2),false,Minecraft.ON_OSX);
        soft.setFilterMode(GL11.GL_LINEAR);
        geometry=new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
    }
    private static void screen(ShaderInstance shader) {
        RenderSystem.setShader(()->shader);
        var quad=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
        quad.addVertex(-1,-1,0);quad.addVertex(1,-1,0);quad.addVertex(1,1,0);quad.addVertex(-1,1,0);
        BufferUploader.drawWithShader(quad.buildOrThrow());
    }
    private static void useFlow(float time,float pass) {
        RenderSystem.setShaderTexture(0,SILK);
        RenderSystem.setShaderTexture(1,MIST);
        RenderSystem.setShader(()->flow);
        flow.safeGetUniform("FlowTime").set(time);
        flow.safeGetUniform("Pass").set(pass);
    }
    static void draw(MeshData mesh,boolean world,float time,boolean canopy) {
        var main=com.guoman.dimension.client.rig.ArtScenery.target();
        var previous=RenderSystem.getShader();
        int[] textures=new int[4];
        for(int i=0;i<4;i++)textures[i]=RenderSystem.getShaderTexture(i);
        // External pipelines may use their own FBO or resolution. Never redirect those draws.
        boolean post=world&&main.useDepth&&main.getDepthTextureId()>0&&main.viewWidth==main.width&&main.viewHeight==main.height
                &&GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)==main.frameBufferId;
        boolean submitted=false;
        try {
            if(!post) {
                useFlow(time,0);
                submitted=true;
                BufferUploader.drawWithShader(mesh);
                return;
            }
            var lens=new Matrix4f(RenderSystem.getProjectionMatrix());
            targets(main);
            RenderSystem.depthMask(true);
            light.clear(Minecraft.ON_OSX);
            light.copyDepthFrom(main);
            light.bindWrite(true);
            RenderSystem.depthMask(false);
            RenderSystem.enableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GL11.GL_ONE,GL11.GL_ONE_MINUS_SRC_COLOR);
            useFlow(time,1);
            geometry.bind();
            try {
                submitted=true;
                geometry.upload(mesh);
                if(canopy){
                    // Lay down the smoke under the emissive ridges. Screen-only blending
                    // turns saturated flame pink against a clear blue midday sky.
                    main.bindWrite(true);
                    RenderSystem.blendFuncSeparate(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA,GL11.GL_ZERO,GL11.GL_ONE);
                    flow.safeGetUniform("Pass").set(3f);
                    // Only the optically dense cloud writes depth. Subsequent vanilla
                    // clouds remain visible at the fringe and through wispy trails.
                    RenderSystem.depthMask(true);
                    try { geometry.drawWithShader(RenderSystem.getModelViewMatrix(),lens,flow); }
                    finally { RenderSystem.depthMask(false); }
                    light.bindWrite(true);
                    RenderSystem.blendFunc(GL11.GL_ONE,GL11.GL_ONE_MINUS_SRC_COLOR);
                    flow.safeGetUniform("Pass").set(1f);
                }
                geometry.drawWithShader(RenderSystem.getModelViewMatrix(),lens,flow);
                if(quality==2) {
                    // A second depth-only pass records the closest bright fragment without
                    // letting a faint, transparent halo hide a different sword behind it.
                    RenderSystem.depthMask(true);
                    RenderSystem.colorMask(false,false,false,false);
                    flow.safeGetUniform("Pass").set(2f);
                    geometry.drawWithShader(RenderSystem.getModelViewMatrix(),lens,flow);
                }
            } finally {
                RenderSystem.colorMask(true,true,true,true);
                VertexBuffer.unbind();
            }
            soft.bindWrite(true);
            RenderSystem.disableDepthTest();RenderSystem.depthMask(false);RenderSystem.disableBlend();
            RenderSystem.setShaderTexture(0,light.getColorTextureId());
            RenderSystem.setShaderTexture(1,main.getDepthTextureId());
            RenderSystem.setShaderTexture(2,light.getDepthTextureId());
            RenderSystem.setShaderTexture(3,main.getColorTextureId());
            echo.safeGetUniform("Lens").set(lens);
            echo.safeGetUniform("InverseLens").set(new Matrix4f(lens).invert());
            echo.safeGetUniform("Reflections").set(quality==2?1f:0f);
            screen(echo);
            main.bindWrite(true);
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GL11.GL_ONE,GL11.GL_ONE_MINUS_SRC_COLOR,GL11.GL_ZERO,GL11.GL_ONE);
            RenderSystem.setShaderTexture(0,light.getColorTextureId());
            RenderSystem.setShaderTexture(1,soft.getColorTextureId());
            screen(merge);
            if(!confirmed){LogUtils.getLogger().info("FX19 rendered sword_flow + sword_echo + sword_merge");confirmed=true;}
        } catch(RuntimeException ex) {
            failed=true;
            LogUtils.getLogger().warn("Seven Swords: restoring basic effects",ex);
        } finally {
            if(!submitted)mesh.close();
            if(post)main.bindWrite(true);
            for(int i=0;i<4;i++)RenderSystem.setShaderTexture(i,textures[i]);
            RenderSystem.setShader(()->previous);
        }
    }
}

