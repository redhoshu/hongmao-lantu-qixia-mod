package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.client.rig.SevenBlade;
import org.joml.Matrix4f;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class CloudStep {
    private static final java.util.Map<Integer,ItemStack> items=new java.util.HashMap<>();
    public static boolean riding(int id){return items.containsKey(id);}
    public static void accept(FlightState p) {
        if (p.blade()<0 || p.blade()>=QixiaIdentity.values().length) items.remove(p.entity());
        else items.put(p.entity(), new ItemStack(QixiaItems.sword(QixiaIdentity.values()[p.blade()]).get()));
    }
    @SubscribeEvent public static void exit(ClientPlayerNetworkEvent.LoggingOut e){items.clear();}
    @SubscribeEvent public static void leave(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent e){
        if (e.getLevel().isClientSide) items.remove(e.getEntity().getId());
    }
    @SubscribeEvent public static void draw(RenderPlayerEvent.Post event) {
        var p=event.getEntity();
        var blade=items.get(p.getId());
        if(blade==null || p.isInvisible() || p.isSpectator() || p.isPassenger()) return;
        int slot=SevenBlade.slot(blade);
        if(slot<0)return;
        // 把剑身而非护手放在双脚下，剑尖沿玩家身体的朝向延伸。
        float tip=SevenBlade.tip(slot);
        float scale=2.15f/(tip+SevenBlade.tail(slot));
        float yaw=Mth.rotLerp(event.getPartialTick(),p.yBodyRotO,p.yBodyRot);
        Matrix4f mat=new Matrix4f(event.getPoseStack().last().pose())
                .translate(0,-.045f,0)
                .rotateY(-yaw*Mth.DEG_TO_RAD)
                .rotateX(90f*Mth.DEG_TO_RAD)
                .scale(1.45f*scale,scale,scale)
                .translate(0,-.49f*tip,0);
        SevenBlade.sword(event.getMultiBufferSource(),mat,slot,event.getPackedLight(),blade);
    }
}
