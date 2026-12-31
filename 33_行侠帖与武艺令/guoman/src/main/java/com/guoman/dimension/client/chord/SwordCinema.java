package com.guoman.dimension.client.chord;

import com.guoman.dimension.GuomanMod;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.joml.*;
import java.io.IOException;
import static com.guoman.dimension.volumes.qixia.chord.Chord.*;

/** Depth-aware live compositing. Every pixel starts with this player's actual level and live poses. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class SwordCinema {
    private SwordCinema(){}
    private static final com.guoman.dimension.client.fx.ScreenFilm film=new com.guoman.dimension.client.fx.ScreenFilm();
    private static ShaderInstance program;
    private static boolean reported;
    private static final ResourceLocation[] PLATES={ink("wash"),ink("weather"),ink("ridge"),ink("night")};
    private static ResourceLocation ink(String id){
        return ResourceLocation.fromNamespaceAndPath("guoman","textures/union/"+id+".png");
    }
    public static void register(RegisterShadersEvent e){
        program=null;reported=false;
        try{
            e.registerShader(new ShaderInstance(e.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath("guoman","chord_film"),DefaultVertexFormat.POSITION),s->program=s);
        }catch(IOException|RuntimeException ex){LogUtils.getLogger().warn("Sword film unavailable, keeping world VFX",ex);}
    }
    @SubscribeEvent public static void close(ClientPlayerNetworkEvent.LoggingOut e){film.release();}
    private static Vector2f project(Vec3 p,Matrix4f toClip){
        Vector4f xy=toClip.transform(new Vector4f((float)p.x,(float)p.y,(float)p.z,1));
        if(xy.w<=.01f)return new Vector2f(3,3);
        return new Vector2f(.5f+.5f*xy.x/xy.w,.5f+.5f*xy.y/xy.w);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void compose(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL||program==null)return;
        if(!SkyLens.watching()){
            film.release();
            return;
        }
        var ring=GatherView.rings.get(SkyLens.group);
        if(ring==null||ring.local()<0)return;
        var mc=Minecraft.getInstance();
        var main=mc.getMainRenderTarget();
        if(main.width<=0||main.height<=0||!main.useDepth)return;
        float part=e.getPartialTick().getGameTimeDeltaPartialTick(false),t=ring.time(part);
        var f=ring.f;
        var eye=e.getCamera().getPosition();
        var aim=ring.point(part);
        Vec3 point=focus(f.sky(),aim,t,f.heading());
        var nose=guide(f.sky(),aim,t,f.heading());
        var projection=e.getProjectionMatrix();
        var m=new Matrix4f(projection).mul(e.getModelViewMatrix());
        var hub=project((t>=STRIKE?aim:point).subtract(eye),m);
        var back=project(point.subtract(nose.axis().scale(3)).subtract(eye),m);
        int n=f.seats().size(),tint=TONES[f.seats().getFirst().sword()];
        int w=main.width,h=main.height;
        final var shader=program;
        try{
            shader.safeGetUniform("Take").set(t,(float)n,(float)w,(float)h);
            shader.safeGetUniform("Point").set(hub.x,hub.y,back.x,back.y);
            shader.safeGetUniform("Lens").set(projection.m22(),projection.m32(),(float)SkyLens.range,f.heading());
            shader.safeGetUniform("Hue").set((tint>>16&255)/255f,(tint>>8&255)/255f,(tint&255)/255f,
                    f.kind()==HIT?1f:0f);
            film.draw(shader,PLATES);
            if(!reported){
                reported=true;
                LogUtils.getLogger().info("Sword film live depth {}x{} / {} swords",w,h,n);
            }
        }catch(RuntimeException ex){
            program=null;LogUtils.getLogger().warn("Reverting to world effects",ex);
            film.release();
        }
    }
}
