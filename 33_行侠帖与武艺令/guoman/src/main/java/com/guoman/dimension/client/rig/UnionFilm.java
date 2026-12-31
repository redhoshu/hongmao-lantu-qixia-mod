package com.guoman.dimension.client.rig;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import java.io.IOException;

/** A local, two-depth-layer camera. Only the shot screen allocates these two targets. */
public final class UnionFilm {
    private UnionFilm(){}
    interface Shot {
        void draw(boolean near);
        void send(ShaderInstance program);
    }
    private static ShaderInstance standard,wide;
    private static TextureTarget lead,company;
    private static boolean painting,reported;
    private static final ResourceLocation[] SET={
        image("ridge"),image("grove"),image("floor"),image("summit"),image("wash"),image("dust")
    };
    private static ResourceLocation image(String id){
        return ResourceLocation.fromNamespaceAndPath("guoman","textures/union/"+id+".png");
    }
    public static void register(RegisterShadersEvent e){
        standard=null;wide=null;reported=false;
        com.guoman.dimension.client.chord.SwordCinema.register(e);
        try{
            e.registerShader(new ShaderInstance(e.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath("guoman","union_stage"),
                    DefaultVertexFormat.POSITION),s->standard=s);
        }catch(IOException|RuntimeException ex){
            LogUtils.getLogger().warn("Union: stage unavailable, shot viewer unavailable",ex);
        }
        try{
            e.registerShader(new ShaderInstance(e.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath("guoman","union_scroll"),
                    DefaultVertexFormat.POSITION),s->wide=s);
        }catch(IOException|RuntimeException ex){
            LogUtils.getLogger().warn("Union scroll: cannot initialize the wide gate",ex);
        }
    }
    static boolean scrollReady(){return available()&&wide!=null;}
    static boolean drawing(){return painting;}
    static boolean available(){return standard!=null;}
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
    private static void take(TextureTarget target,Shot shot,boolean near){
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
    static boolean expose(float frame,boolean shali,int studio,float effect){
        return expose(frame,shali,studio,effect,false);
    }
    static boolean expose(float frame,boolean shali,int studio,float effect,boolean scroll){
        int cursor=Math.max(0,Math.min((scroll?RiverScroll.LENGTH:UnionScore.END)-1,(int)frame));
        boolean newScene=scroll&&cursor<RiverScroll.SEVEN;
        int index=scroll&&!newScene?RiverScroll.seven(cursor):cursor;
        int pose=newScene?RiverScroll.pose(index):studio<0?UnionScore.cel(index):index;
        final ShaderInstance shader=newScene?wide:standard;
        Minecraft mc=Minecraft.getInstance();
        var main=mc.getMainRenderTarget();
        if(GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)!=main.frameBufferId){
            LogUtils.getLogger().warn("Union: foreign render target, skipping the insert");
            return false;
        }
        int w=main.viewWidth,h=main.viewHeight;
        if(w<=0||h<=0||shader==null)return false;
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
            float aspect=w/(float)h;
            float gate=scroll?RiverScroll.WIDE:4f/3f;
            float view=Math.min(1,aspect/gate);
            // Off-centre reframe of the final sequence's 4:3 master. Only the aperture
            // changes. Neither blades nor faces are stretched to fit the screen.
            float[] crop=scroll&&!newScene?RiverScroll.window(cursor):new float[]{0,0,1,1};
            float near=.04f/UnionShots.D;
            float dx=(crop[0]+.5f*crop[2]-.5f)*4f/3f,dy=.5f-crop[1]-.5f*crop[3];
            float sy=.5f*crop[3]/view,sx=sy*aspect;
            RenderSystem.setProjectionMatrix(new Matrix4f().frustum((dx-sx)*near,(dx+sx)*near,
                    (dy-sy)*near,(dy+sy)*near,.04f,96),VertexSorting.DISTANCE_TO_ORIGIN);
            if(!reported){
                // Upload props and armatures before starting the audio clock.
                for(int preview:new int[]{397,285}){
                    var prep=new UnionShots(preview,shali,buffers,-1);
                    take(company,prep,false);take(lead,prep,true);
                }
            }
            Shot shot=newScene?ScrollScene.of(pose,shali,buffers):new UnionShots(pose,shali,buffers,studio,scroll?cursor:-1);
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
            if(newScene)ScrollScene.sets(pose);
            else{
                shader.safeGetUniform("Gate").set(crop[0],crop[1],crop[2],crop[3]);
                shader.safeGetUniform("Recut").set(scroll?(float)cursor:-1f);
            }
            shader.safeGetUniform("Viewport").set((float)w,(float)h);
            shader.safeGetUniform("Frame").set((float)(newScene?cursor:pose));
            shader.safeGetUniform("Studio").set((float)studio);
            shader.safeGetUniform("Power").set(effect);
            shot.send(shader);
            if(newScene)RiverScroll.light(shader,index);else UnionScore.light(shader,index);
            if(scroll)RiverScroll.grade(shader,cursor);
            else{
                shader.safeGetUniform("ScrollStops").set(.25f,.5f,.75f,1f);
                shader.safeGetUniform("ScrollBalance").set(0f,0f,0f,1f);
            }
            RenderSystem.setShader(()->shader);
            var quad=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
            quad.addVertex(-1,-1,0);quad.addVertex(1,-1,0);
            quad.addVertex(1,1,0);quad.addVertex(-1,1,0);
            BufferUploader.drawWithShader(quad.buildOrThrow());
            if(!reported){reported=true;LogUtils.getLogger().info("Seven Swords 31: two depth layers and stage rendered at {} x {}",w,h);}
            return true;
        } catch(RuntimeException ex){
            if(newScene)wide=null;else standard=null;
            LogUtils.getLogger().warn("Union: restoring the in-world camera",ex);
            return false;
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
