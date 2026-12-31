package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import com.guoman.dimension.volumes.qixia.epic.WhiteTiming;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import java.io.IOException;

/**
 * Perspective stage for /huowu play only. Primary and supporting actors have their
 * own depth buffers, so the wind, moving set and silhouettes can be interleaved.
 * All performers come from RigRenderer, even the four doubles seen from above.
 * There is no movie player, network or access to an external file here.
 */
public final class FireFilm {
    private FireFilm(){}
    private static ShaderInstance shader;
    private static TextureTarget lead,company;
    private static boolean painting,reported;
    private static final ResourceLocation[] SET={
        image("wind"),image("crags"),image("copse"),image("pine"),image("earth")
    };
    private static final ResourceLocation BRUSH=image("brush"), TEN=image("ten");
    private static ResourceLocation image(String id){
        return ResourceLocation.fromNamespaceAndPath("guoman","textures/huowu/"+id+".png");
    }
    public static void register(RegisterShadersEvent e){
        shader=null;reported=false;
        try{
            e.registerShader(new ShaderInstance(e.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath("guoman","huowu_stage"),
                    DefaultVertexFormat.POSITION),s->shader=s);
        }catch(IOException|RuntimeException ex){
            LogUtils.getLogger().warn("Huowu: stage unavailable, using the world camera",ex);
        }
    }
    static boolean drawing(){return painting;}
    static boolean available(){return shader!=null;}
    static void release(){
        if(lead!=null)lead.destroyBuffers();
        if(company!=null)company.destroyBuffers();
        lead=company=null;
    }
    private static TextureTarget layer(int w,int h){
        var target=new TextureTarget(w,h,true,Minecraft.ON_OSX);
        target.setClearColor(0,0,0,0);
        target.setFilterMode(GL11.GL_LINEAR);
        return target;
    }
    private static void setup(int w,int h){
        if(lead!=null&&company!=null&&lead.width==w&&lead.height==h)return;
        release();
        lead=layer(w,h);company=layer(w,h);
    }
    private static void take(TextureTarget target,ForestShots shot,boolean near){
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(true,true,true,true);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();RenderSystem.disableBlend();
        painting=true;
        try{ shot.draw(near); }
        finally{painting=false;}
    }
    static void expose(FireTheatre play,float frame){
        Minecraft mc=Minecraft.getInstance();
        var main=mc.getMainRenderTarget();
        if(GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)!=main.frameBufferId){
            shader=null;
            LogUtils.getLogger().warn("Huowu: foreign render target, switching to the world camera");
            return;
        }
        int w=main.viewWidth,h=main.viewHeight;
        if(w<=0||h<=0)return;
        var saved=RenderSystem.getShader();
        var projection=new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorting=RenderSystem.getVertexSorting();
        var model=RenderSystem.getModelViewStack();
        int[] active=new int[12];
        for(int i=0;i<active.length;i++)active[i]=RenderSystem.getShaderTexture(i);
        var buffers=mc.renderBuffers().bufferSource();
        buffers.endBatch();
        model.pushMatrix().identity();
        RenderSystem.applyModelViewMatrix();
        try{
            setup(w,h);
            RenderSystem.setShaderColor(1,1,1,1);
            // A longer lens keeps rapidly approaching heads and swords out of the near plane.
            RenderSystem.setProjectionMatrix(new Matrix4f().perspective(ForestShots.FOV,(float)w/h,.04f,96),
                    VertexSorting.DISTANCE_TO_ORIGIN);
            // Warm only once after shader registration. The opening timber shot
            // contains no actors. First use of the rigs, weapons and the second
            // fire atlas can otherwise skip their first beats on a cold client.
            // Both depth targets are cleared again for the actual shot below.
            if(!reported){
                RenderSystem.setShaderTexture(9,TEN);
                for(int preview:new int[]{49,87,310,1934}){
                    var prep=new WhiteChapters(play,preview,buffers);
                    FireContact.clear();
                    take(company,prep,false);
                    take(lead,prep,true);
                }
            }
            var shot=new WhiteChapters(play,frame,buffers);
            FireContact.clear();
            take(company,shot,false);
            take(lead,shot,true);
            main.bindWrite(true);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.disableBlend();
            RenderSystem.setShaderTexture(0,lead.getColorTextureId());
            RenderSystem.setShaderTexture(1,company.getColorTextureId());
            for(int i=0;i<SET.length;i++)RenderSystem.setShaderTexture(i+2,SET[i]);
            RenderSystem.setShaderTexture(7,lead.getDepthTextureId());
            RenderSystem.setShaderTexture(8,company.getDepthTextureId());
            RenderSystem.setShaderTexture(9,frame>=1262&&frame<1342?TEN:BRUSH);
            shader.safeGetUniform("Cel").set((float)ForestShots.cel(frame));
            shader.safeGetUniform("Viewport").set((float)w,(float)h);
            shader.safeGetUniform("Frame").set(WhiteTiming.cel(frame));
            FireContact.send(shader);
            int index=WhiteTiming.index(frame);
            shader.safeGetUniform("Plate").set(WhiteTiming.light(index,0),WhiteTiming.light(index,1),
                    WhiteTiming.light(index,2),WhiteTiming.light(index,3));
            shader.safeGetUniform("Grade").set(WhiteTiming.grade(index,0),WhiteTiming.grade(index,1),WhiteTiming.grade(index,2));
            RenderSystem.setShader(()->shader);
            var quad=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
            quad.addVertex(-1,-1,0);quad.addVertex(1,-1,0);
            quad.addVertex(1,1,0);quad.addVertex(-1,1,0);
            BufferUploader.drawWithShader(quad.buildOrThrow());
            if(!reported){reported=true;LogUtils.getLogger().info("Huowu 28: two depth layers and weather rendered at {} x {}",w,h);}
        } catch(RuntimeException ex){
            shader=null;
            LogUtils.getLogger().warn("Huowu: restoring the in-world camera",ex);
        } finally {
            painting=false;
            main.bindWrite(true);
            RenderSystem.depthMask(true);RenderSystem.enableDepthTest();
            RenderSystem.enableCull();RenderSystem.disableBlend();RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1,1,1,1);
            RenderSystem.setProjectionMatrix(projection,sorting);
            model.popMatrix();RenderSystem.applyModelViewMatrix();
            RenderSystem.setShader(()->saved);
            for(int i=0;i<active.length;i++)RenderSystem.setShaderTexture(i,active[i]);
        }
    }
}
