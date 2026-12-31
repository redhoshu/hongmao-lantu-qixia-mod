package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Vector3f;
import java.util.WeakHashMap;
import java.util.HashMap;

@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class QinPerformance {
    private static final WeakHashMap<Mob,Float> samples=new WeakHashMap<>();
    private static final HashMap<String,RigPins.Pin[]> pins=new HashMap<>();
    public static void preview(Mob mob,float tick){
        if(tick<0)samples.remove(mob);else samples.put(mob,tick);
    }
    private static final WeakHashMap<Player,Integer> heard=new WeakHashMap<>();
    public static void listen(int actor){
        var mc=Minecraft.getInstance();
        if(mc.level!=null && mc.level.getEntity(actor) instanceof Player p && p!=mc.player)heard.put(p,p.tickCount);
    }
    private static boolean recital(Player p){
        var mc=Minecraft.getInstance();
        return com.guoman.dimension.volumes.qixia.QinItem.canRecite(p) &&
            (p==mc.player ? mc.screen instanceof RecitalScreen : p.tickCount-heard.getOrDefault(p,-30)<13);
    }
    public static boolean active(LivingEntity e){
        return e.isAlive() && (e.isUsingItem()&&e.getUseItem().is(QixiaItems.QIN.get()) ||
            e instanceof Mob m && samples.containsKey(m) || e instanceof Player p && recital(p));
    }
    private static float time(LivingEntity e,float p){
        if(e instanceof Mob m && samples.containsKey(m))return samples.get(m);
        if(e instanceof Player musician && recital(musician)){
            int age=Minecraft.getInstance().screen instanceof RecitalScreen screen && musician==Minecraft.getInstance().player
                ? screen.age() : musician.tickCount-heard.get(musician);
            return 3.2f+Math.min(5,age+p);
        }
        return e.getTicksUsingItem()+p;
    }
    private static float pluck(float t){
        float u=((t+1)%10)*.1f;
        return (float)Math.exp(-75*(u-.52f)*(u-.52f));
    }
    private static float slide(float t){return (float)Math.sin(t*.185);}
    private static float wave(float t){return (float)Math.cos(t*.6283);}
    static void perform(Mob e,float p,RigModel model,RigPose pose,String rig){
        var pin=pins.computeIfAbsent(rig,RigPins::of);
        if(pin.length<10)return;
        float t=time(e,p),h=model.height(),foot=model.foot();
        for(int k:new int[]{2,3,4,6}){
            var index=model.indexOf(pin[k].bone());
            if(index!=null){
                var r=pose.rot[index];
                r[0]=k==2?-8+3*wave(t):k==3?-3:4;
                r[1]=k==2?slide(t)*6:0;
                r[2]=k==2?2*slide(t):k==3?0:3*Math.signum(pin[k].x()-pin[3].x());
            }
        }
        for(int i=0;i<2;i++){
            float sign=Math.signum(pin[i].x()-pin[3].x());
            boolean picking=sign>0;
            float x=pin[3].x()+sign*h*(picking?.174f+.017f*wave(t):.13f+.058f*slide(t));
            float y=foot+h*(.482f+(picking?.067f*(1-pluck(t)):.019f));
            float z=pin[3].z()-h*(.222f+(picking?.041f*wave(t):.027f*slide(t)));
            DrawMotion.aim(model,pose,pin,i,new Vector3f(x,y,z),1);
        }
    }
    static void renderNpc(Mob e,PoseStack stack,MultiBufferSource buf,int light,float unit,RigModel model,float partial){
        float t=time(e,partial),h=model.height();
        stack.pushPose();
        stack.translate(0,model.foot()+h*.431,-h*.225);
        stack.scale(1/unit,1/unit,1/unit);
        draw(e,stack,buf,light,.85f,t);
        stack.popPose();
    }
    private static void draw(LivingEntity e,PoseStack stack,MultiBufferSource buf,int light,float size,float t){
        stack.pushPose();
        stack.mulPose(Axis.ZP.rotationDegrees(.84f*slide(t)));
        stack.mulPose(Axis.XP.rotationDegrees(-6f+1.1f*wave(t)));
        stack.scale(size,size,size);
        var it=e.getUseItem().is(QixiaItems.QIN.get())?e.getUseItem():new ItemStack(QixiaItems.QIN.get());
        Minecraft.getInstance().getItemRenderer().renderStatic(it,ItemDisplayContext.NONE,
             light,OverlayTexture.NO_OVERLAY,stack,buf,e.level(),e.getId());
        stack.popPose();
    }
    public static boolean player(PlayerModel<?> model,Player e,float partial){
        if(!active(e))return false;
        float t=time(e,partial);
        model.body.yRot=.035f*slide(t);
        model.head.xRot=.22f+.033f*wave(t);
        model.rightArm.xRot=-.695f+.093f*pluck(t);
        model.leftArm.xRot=-.63f-.025f*wave(t);
        model.rightArm.yRot=-.17f+.055f*wave(t);
        model.leftArm.yRot=.24f+.148f*slide(t);
        model.rightArm.zRot=.03f;model.leftArm.zRot=-.064f;
        return true;
    }
    public static void playerInstrument(Player player,PoseStack stack,MultiBufferSource buf,int light){
        stack.pushPose();
        stack.translate(0,.665+(player.isCrouching()?.18:0),-.414);
        stack.mulPose(Axis.ZP.rotationDegrees(180));
        draw(player,stack,buf,light,.94f,time(player,0));
        stack.popPose();
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void view(RenderHandEvent event){
        var mc=Minecraft.getInstance();var e=mc.player;
        if(e==null||!active(e))return;
        event.setCanceled(true);
        if(event.getHand()!=(e.isUsingItem()?e.getUsedItemHand():InteractionHand.MAIN_HAND))return;
        float t=time(e,event.getPartialTick());
        var stack=event.getPoseStack();var buf=event.getMultiBufferSource();
        stack.pushPose();
        stack.translate(0,-.305,-.782);
        stack.mulPose(Axis.XP.rotationDegrees(29));
        draw(e,stack,buf,event.getPackedLight(),.754f,t);
        stack.popPose();
        if(!e.isInvisible() && mc.getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(e) instanceof PlayerRenderer skin){
            for(int sign:new int[]{-1,1}){
                stack.pushPose();
                stack.translate(sign*(sign>0?.245:.211+.065*slide(t)),-.254+(sign>0?.050*(1-pluck(t)):.012),-.749+.027*wave(t));
                stack.mulPose(Axis.YP.rotationDegrees(sign*22f));
                stack.mulPose(Axis.XP.rotationDegrees(-87f));
                stack.scale(.62f,.62f,.62f);
                stack.translate(sign*.367,-.745,0);
                if(sign==1)skin.renderRightHand(stack,buf,event.getPackedLight(),e);
                else skin.renderLeftHand(stack,buf,event.getPackedLight(),e);
                stack.popPose();
            }
        }
    }
}
