package com.guoman.dimension.client.rig;
import com.guoman.dimension.volumes.qixia.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class SpinningSilk extends EntityRenderer<ParasolFlight>{
    public SpinningSilk(EntityRendererProvider.Context ctx){super(ctx);}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(ParasolFlight.TYPE.get(),SpinningSilk::new);
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){
        e.enqueueWork(()->ItemProperties.register(QixiaItems.PARASOL.get(),ResourceLocation.fromNamespaceAndPath("guoman","drift"),
                (stack,world,user,seed)->user instanceof net.minecraft.world.entity.player.Player p
                    && p.getUseItem()==stack && SilkParasol.drifting(p)?1:0));
        e.enqueueWork(()->ItemProperties.register(QixiaItems.PARASOL.get(),ResourceLocation.fromNamespaceAndPath("guoman","spread"),
                (stack,world,user,seed)->user!=null&&user.isUsingItem()&&user.getUseItem()==stack?1:0));
    }
    @Override public ResourceLocation getTextureLocation(ParasolFlight q){
        return ResourceLocation.fromNamespaceAndPath("guoman","textures/item/qixia_silk_parasol.png");
    }
    @Override public void render(ParasolFlight e,float yaw,float partial,PoseStack pose,MultiBufferSource buf,int light){
        var v=e.getDeltaMovement();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float)Math.atan2(v.x,v.z)));
        pose.mulPose(Axis.XP.rotation((float)Math.atan2(v.horizontalDistance(),v.y)));
        pose.mulPose(Axis.YP.rotationDegrees((e.tickCount+partial)*44f));
        pose.scale(1.55f,1.55f,1.55f);
        Minecraft.getInstance().getItemRenderer().renderStatic(e.getItem(),ItemDisplayContext.NONE,light,OverlayTexture.NO_OVERLAY,pose,buf,e.level(),e.getId());
        pose.popPose();
        super.render(e,yaw,partial,pose,buf,light);
    }
}
