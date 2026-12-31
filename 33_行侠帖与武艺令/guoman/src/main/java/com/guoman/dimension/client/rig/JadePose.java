package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.fx.BladeLight;
import com.guoman.dimension.volumes.qixia.JadeItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class JadePose {
    private JadePose(){}
    public static boolean active(Player p){
        return p.isAlive()&&p.isUsingItem()&&p.getUseItem().getItem() instanceof JadeItem;
    }
    private static float ease(float t){
        float k=Mth.clamp(t/9f,0f,1f);return k*k*(3-2*k);
    }
    private static float height(float t){return 12.7f+1.6f*ease(t)+Mth.sin(t*.22f)*.33f;}
    private static void bend(ModelPart part,float strength,float y,float z,float pitch,float yaw,float roll){
        part.y=Mth.lerp(strength,part.y,y);
        part.z=Mth.lerp(strength,part.z,z);
        part.xRot=Mth.lerp(strength,part.xRot,pitch);
        part.yRot=Mth.lerp(strength,part.yRot,yaw);
        part.zRot=Mth.lerp(strength,part.zRot,roll);
    }
    public static void pose(PlayerModel<?> model,Player p,float partial){
        float t=p.getTicksUsingItem()+partial,k=ease(t);
        float breath=Mth.sin(t*.22f)*.22f,h=7.65f+breath;
        bend(model.body,k,h,0,.045f,0,0);
        bend(model.head,k,h,-.12f,.39f+breath*.17f,0,0);
        bend(model.rightLeg,k,18.75f,0,-1.61f,-.67f,0);
        bend(model.leftLeg,k,19.4f,-.27f,-1.56f,.71f,0);
        model.rightLeg.yScale=model.leftLeg.yScale=1-.21f*k;
        bend(model.rightArm,k,h+2,0,-1.318f,-.52f,0);
        bend(model.leftArm,k,h+2,0,-.885f,.54f,0);
    }
    private static void jewel(Player p,PoseStack ps,MultiBufferSource buf,float t,float size){
        float u=Mth.clamp(t/JadeItem.DURATION,0f,1f);
        ps.pushPose();
        ps.scale(size,size,size);
        ps.mulPose(Axis.ZP.rotationDegrees(5*Mth.sin(t*.14f)));
        Minecraft.getInstance().getItemRenderer().renderStatic(p.getUseItem(),ItemDisplayContext.NONE,
                LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,ps,buf,p.level(),p.getId());
        double s=.58+.12*u+.046*Mth.sin(t*.31f);
        for(int i=0;i<12;i++){
            double a=i*Math.PI/6+t*.07,b=a+Math.PI/7;
            var v=new Vec3(Math.cos(a),Math.sin(a),0);
            var w=new Vec3(Math.cos(b),Math.sin(b),0);
            var x=v.scale(s).add(0,0,-.09);
            var y=w.scale(s).add(0,0,-.09);
            BladeLight.trail(new org.joml.Matrix4f(ps.last().pose()),x,y,i%6<3?0xfdaaff:0x70fff4,.4f+.55f*u);
        }
        ps.popPose();
    }
    public static void third(Player p,PoseStack ps,MultiBufferSource buf){
        float t=p.getTicksUsingItem()+Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        ps.pushPose();
        ps.translate(0,height(t)/16,-.547);
        ps.mulPose(Axis.ZP.rotationDegrees(180));
        jewel(p,ps,buf,t,.245f+.066f*ease(t));
        ps.popPose();
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void first(RenderHandEvent e){
        var p=Minecraft.getInstance().player;
        if(p==null||!active(p))return;
        e.setCanceled(true);
        if(e.getHand()!=p.getUsedItemHand())return;
        float t=p.getTicksUsingItem()+e.getPartialTick();
        float y=-.38f+.24f*ease(t)+.012f*Mth.sin(t*.22f);
        var ps=e.getPoseStack();
        ps.pushPose();ps.translate(0,y,-.78);
        jewel(p,ps,e.getMultiBufferSource(),t,.278f);
        ps.popPose();
        for(int side:new int[]{-1,1})
            PlayerLongbow.hand(p,e,side,new Vector3f(.116f*side,y+.125f*side,-.768f),new Vector3f(.64f*side,-.53f,-.2f),.57f);
    }
}
