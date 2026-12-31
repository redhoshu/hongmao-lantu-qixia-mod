package com.guoman.dimension.client.rig;

import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A short skin-and-sleeve reach next to the vanilla equip motion.
 * Never cancels the vanilla item render or leaks transforms into the other hand. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class DrawHand {
    private static final class Reach {
        Item shown;
        float started=-100f,seen=-100f;
    }
    private static final WeakHashMap<AbstractClientPlayer,Reach[]> tracked=new WeakHashMap<>();

    public static boolean accepts(ItemStack stack){
        return !stack.isEmpty() && "guoman".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onHand(RenderHandEvent event){
        var mc=Minecraft.getInstance();
        var player=mc.player;
        if(player==null)return;
        boolean main=event.getHand()==InteractionHand.MAIN_HAND;
        var reach=tracked.computeIfAbsent(player,key->new Reach[]{new Reach(),new Reach()})[main?0:1];
        float time=player.tickCount+event.getPartialTick();
        var stack=event.getItemStack();
        if(reach.shown!=stack.getItem()){
            reach.started=time-reach.seen<8 && accepts(stack)?time:-100f;
            reach.shown=stack.getItem();
        }
        reach.seen=time;
        float t=(time-reach.started)/5.5f;
        if(t<0||t>=1)return;
        if(player.isUsingItem()||player.swinging||player.isInvisible()||player.isSpectator()||player.isScoping()
            ||player.isAutoSpinAttack()||event.getSwingProgress()>0
            ||!player.getItemInHand(event.getHand()).is(stack.getItem())){
            reach.started=-100f;return;
        }
        var renderer=mc.getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(player);
        if(!(renderer instanceof PlayerRenderer skin))return;
        int sign=(main==(player.getMainArm()==HumanoidArm.RIGHT))?1:-1;
        float lift=DrawMotion.ease(t,0,.44f)*(1-DrawMotion.ease(t,.52f,1f));
        var ps=event.getPoseStack();
        ps.pushPose();
        try {
            ps.translate((.57f-.19f*lift)*sign,-.67f+.404f*lift-.062f*event.getEquipProgress(),-.61f-.135f*lift);
            ps.mulPose(new Quaternionf().rotationTo(new Vector3f(0,1,0),new Vector3f(-sign*.35f,.62f,-.73f)));
            ps.scale(.91f,.91f,.91f);
            ps.translate(sign*.375f,-.64f,0);
            if(sign>0)skin.renderRightHand(ps,event.getMultiBufferSource(),event.getPackedLight(),player);
            else skin.renderLeftHand(ps,event.getMultiBufferSource(),event.getPackedLight(),player);
        } finally {ps.popPose();}
    }
    private DrawHand(){}
}
