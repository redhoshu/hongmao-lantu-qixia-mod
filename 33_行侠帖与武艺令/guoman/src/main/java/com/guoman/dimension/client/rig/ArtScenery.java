package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.epic.ArtScore;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.guoman.dimension.client.fx.MartialLibrary;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import java.io.IOException;
import static java.lang.Math.*;

/** Painted distance and foreground planes in the optional lens only. They never contain
 * an actor or a frame of the video. All characters and FX still use in-world perspective.
 * Do not erase the user's world depth, replace an external shader pipeline, or touch terrain. */
public final class ArtScenery {
    private ArtScenery(){}
    private static ShaderInstance brush;
    private static boolean logged;
    private static TextureTarget stage,transition;
    private static boolean writing,ready,presented;
    public static boolean presented(){return presented;}
    /** During a film, both the caster and its light must test against the stage's own depth. */
    public static RenderTarget target(){
        return writing?stage:Minecraft.getInstance().getMainRenderTarget();
    }
    static void release(){
        ready=false;
        if(stage!=null)stage.destroyBuffers();
        if(transition!=null)transition.destroyBuffers();
        stage=transition=null;
    }
    static void beginFrame(){
        ready=false;presented=false;
        if(transition!=null && (SevenStage.frame(0)<1124||SevenStage.frame(0)>1132)){
            transition.destroyBuffers();transition=null;
        }
    }
    private static boolean bound(RenderTarget t){
        return GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)==t.frameBufferId;
    }
    static void present(){
        if(!ready||stage==null)return;
        ready=false;
        var main=Minecraft.getInstance().getMainRenderTarget();
        if(main.viewWidth!=stage.width||main.viewHeight!=stage.height||!bound(main))return;
        int before=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        try{
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,stage.frameBufferId);
            GL30.glBlitFramebuffer(0,0,stage.width,stage.height,0,0,stage.width,stage.height,
                                  GL11.GL_COLOR_BUFFER_BIT,GL11.GL_NEAREST);
            presented=true;
        }finally{GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,before);}
    }
    private static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath("guoman",name);}
    private static final ResourceLocation[] locations=java.util.stream.Stream.of(
            "storm","forest","cliffs","violet","cavern","valley","sunset","ravine")
            .map(a->id("textures/seven/"+a+".png")).toArray(ResourceLocation[]::new);
    private static final ResourceLocation noise=id("textures/fx/triggered_mist.png");
    public static void register(RegisterShadersEvent e){
        brush=null;logged=false;
        try{
            e.registerShader(new ShaderInstance(e.getResourceProvider(),id("seven_scenery"),DefaultVertexFormat.POSITION),s->brush=s);
        }catch(IOException|RuntimeException ex){
            LogUtils.getLogger().warn("Seven arts: keeping the world horizon",ex);
        }
    }
    private static int which(float f){
        return f<335?0:f<441?1:f<509?7:f<806?2:f<1053?3:f<1125?5:f<1199?7:f<1377?4:6;
    }
    private static void quad(){
        var quad=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
        quad.addVertex(-1,-1,0);quad.addVertex(1,-1,0);
        quad.addVertex(1,1,0);quad.addVertex(-1,1,0);
        BufferUploader.drawWithShader(quad.buildOrThrow());
    }
    private static void draw(RenderLevelStageEvent e,Vec3 floor,ArtLens lens,float f,float lift,Runnable actors){
        var main=Minecraft.getInstance().getMainRenderTarget();
        int w=main.viewWidth,h=main.viewHeight;
        if(brush==null||w<1||h<1||!bound(main)){actors.run();return;}
        var before=RenderSystem.getShader();
        int[] active=new int[12];
        for(int i=0;i<active.length;i++)active[i]=RenderSystem.getShaderTexture(i);
        boolean submitted=false;
        try{
            if(stage==null||stage.width!=w||stage.height!=h){
                release();
                stage=new TextureTarget(w,h,true,Minecraft.ON_OSX);
                stage.setClearColor(0,0,0,1);
            }
            writing=true;
            RenderSystem.depthMask(true);
            RenderSystem.colorMask(true,true,true,true);
            stage.clear(Minecraft.ON_OSX);
            stage.bindWrite(true);
            int key=which(f);
            var p=floor.subtract(e.getCamera().getPosition());
            Vector4f screen=new Matrix4f(RenderSystem.getProjectionMatrix()).mul(e.getModelViewMatrix())
                    .transform(new Vector4f((float)p.x,(float)p.y,(float)p.z,1));
            float cx=screen.w<=0?.5f:.5f+.5f*screen.x/screen.w,cy=screen.w<=0?-1:.5f+.5f*screen.y/screen.w;
            RenderSystem.disableBlend();RenderSystem.disableDepthTest();RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShaderTexture(0,locations[key]);RenderSystem.setShaderTexture(1,noise);
            brush.safeGetUniform("Lens").set((float)w/h,(float)toRadians(lens.bank),lens.field/58f,lens.pan);
            brush.safeGetUniform("Floor").set(cx,cy,lift,lens.height);
            brush.safeGetUniform("Weather").set(ArtScore.cel(f),(float)key,ArtScore.gain(f));
            RenderSystem.setShader(()->brush);
            quad();
            RenderSystem.depthMask(true);RenderSystem.enableDepthTest();
            RenderSystem.enableCull();RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(()->before);
            submitted=true;
            actors.run();
            MartialLibrary.captureFilm(e.getCamera().getPosition(),new Matrix4f(e.getModelViewMatrix()),
                    e.getPartialTick().getGameTimeDeltaPartialTick(false));
            ready=true;
            if(!logged){LogUtils.getLogger().info("Seven arts: tracking lens active {}x{}",w,h);logged=true;}
        }catch(RuntimeException ex){
            if(submitted)throw ex;
            brush=null;LogUtils.getLogger().warn("Seven arts: restoring the world horizon",ex);
        }finally{
            writing=false;main.bindWrite(true);
            RenderSystem.depthMask(true);RenderSystem.enableDepthTest();
            RenderSystem.enableCull();RenderSystem.disableBlend();RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(()->before);
            for(int i=0;i<active.length;i++)RenderSystem.setShaderTexture(i,active[i]);
        }
        if(!submitted)actors.run();
    }
    static void paint(RenderLevelStageEvent e,Vec3 floor,ArtLens lens,float f,float lift,Runnable actors,Runnable overlap){
        draw(e,floor,lens,f,lift,actors);
        if(overlap==null)return;
        if(!ready){overlap.run();return;}
        // Short double exposures. Each independent 3-D body gets its own depth,
        // so opaque voxels never punch holes through the other silhouette.
        if(transition==null){
            // TextureTarget creation unbinds the current FBO. Restore it before checking
            // whether the second pass still owns the vanilla target, including the first cut frame.
            try{transition=new TextureTarget(stage.width,stage.height,true,Minecraft.ON_OSX);}
            finally{Minecraft.getInstance().getMainRenderTarget().bindWrite(true);}
        }
        var temp=transition;transition=stage;stage=temp;
        ready=false;
        draw(e,floor,lens,f,lift,overlap);
        if(!ready)return;
        var main=Minecraft.getInstance().getMainRenderTarget();
        var previous=RenderSystem.getShader();
        int tex=RenderSystem.getShaderTexture(0);
        try{
            stage.bindWrite(true);
            RenderSystem.disableDepthTest();RenderSystem.depthMask(false);
            RenderSystem.disableCull();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderTexture(0,transition.getColorTextureId());
            float alpha=f<715?.65f*(1-ArtScore.ramp(f,709,715)):.94f*(1-ArtScore.ramp(f,1124.5f,1131.32f));
            brush.safeGetUniform("Weather").set(f,-1f,alpha);
            RenderSystem.setShader(()->brush);
            quad();
        }finally{
            RenderSystem.setShaderTexture(0,tex);
            RenderSystem.setShader(()->previous);
            RenderSystem.enableCull();RenderSystem.disableBlend();
            RenderSystem.depthMask(true);RenderSystem.enableDepthTest();
            main.bindWrite(true);
        }
    }
}
