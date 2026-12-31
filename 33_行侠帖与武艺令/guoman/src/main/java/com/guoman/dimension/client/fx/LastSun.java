package com.guoman.dimension.client.fx;

import com.guoman.dimension.GuomanMod;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.joml.Matrix4f;
import java.io.IOException;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class LastSun {
    private LastSun(){}
    private static final ScreenFilm frame=new ScreenFilm();
    private static final ResourceLocation NOISE=ResourceLocation.fromNamespaceAndPath("guoman","textures/fx/last_sun.png");
    private static ShaderInstance program;
    private static boolean reported;
    static void register(RegisterShadersEvent e){
        reported=false;program=null;
        try{
            e.registerShader(new ShaderInstance(e.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath("guoman","last_sun"),DefaultVertexFormat.POSITION),p->program=p);
        }catch(IOException|RuntimeException ex){LogUtils.getLogger().warn("Last Sun using geometry only",ex);}
    }
    @SubscribeEvent public static void close(ClientPlayerNetworkEvent.LoggingOut e){
        frame.release();Pyre.reset();
    }
    @SubscribeEvent public static void tremor(ViewportEvent.ComputeCameraAngles e){
        var mc=Minecraft.getInstance();
        if(mc.level==null||BladeLight.quality()==0)return;
        var eye=e.getCamera().getPosition();
        var cut=Pyre.closest(eye);
        if(cut==null||!cut.packet().impact())return;
        double t=cut.time(mc.level.getGameTime(),(float)e.getPartialTick());
        double range=cut.packet().target().distanceTo(eye);
        double arrival=54*(1-Math.sqrt(Math.max(0,1-range/150)));
        double env=(1-Math.min(range/184,1))*Math.exp(-Math.max(0,t-arrival)*.18);
        if(t<arrival||env<.003)return;
        e.setPitch(e.getPitch()+(float)(env*(Math.sin(1.57*t)*.63+Math.sin(.59*t)*.32)));
        e.setRoll(e.getRoll()+(float)(env*Math.sin(t*1.401)*.68));
    }
    @SubscribeEvent(priority=EventPriority.LOW) public static void finish(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL)return;
        var mc=Minecraft.getInstance();
        if(mc.level==null||program==null){frame.release();return;}
        var eye=e.getCamera().getPosition();
        var shot=Pyre.closest(eye);
        if(shot==null){frame.release();return;}
        float part=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        var p=shot.packet();
        var dest=p.target().subtract(eye).toVector3f();
        var origin=p.blade().subtract(eye).toVector3f();
        float t=shot.time(mc.level.getGameTime(),part);
        Matrix4f view=new Matrix4f(e.getProjectionMatrix()).mul(e.getModelViewMatrix());
        var viewport=mc.getMainRenderTarget();
        try{
            program.safeGetUniform("Clock").set(t,(float)p.travel(),(float)BladeLight.quality(),mc.options.screenEffectScale().get().floatValue());
            program.safeGetUniform("Eye").set(dest.x,dest.y,dest.z,(float)viewport.width);
            program.safeGetUniform("Edge").set(origin.x,origin.y,origin.z,(float)viewport.height);
            program.safeGetUniform("World").set(view);
            program.safeGetUniform("Rays").set(view.invert());
            frame.draw(program,NOISE);
            if(!reported){
                LogUtils.getLogger().info("Last Sun live / stroke {} / quality {}",p.travel(),BladeLight.quality());
                reported=true;
            }
        }catch(RuntimeException ex){
            program=null;frame.release();LogUtils.getLogger().warn("Last Sun using geometry only",ex);
        }
    }
}
