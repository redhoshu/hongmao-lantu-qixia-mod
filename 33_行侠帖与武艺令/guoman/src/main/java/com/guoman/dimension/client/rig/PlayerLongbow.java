package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.QixiaFoeGear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The asset points along +X. Bow, string, arrow and wrist share the same nock in both views. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class PlayerLongbow {
    private PlayerLongbow(){}
    public static boolean active(Player p){
        return p.isAlive() && p.isUsingItem() && p.getUseItem().is(QixiaFoeGear.FOE_BOW.get());
    }
    private static float draw(Player p,float partial){
        float t=Math.clamp((p.getTicksUsingItem()+partial)/20f,0f,1f);
        return Math.round(t*(1.3f-.3f*t)*48)/48f;
    }
    private static boolean left(Player p){
        return (p.getUsedItemHand()==InteractionHand.MAIN_HAND)==(p.getMainArm()==HumanoidArm.LEFT);
    }
    private static Vector3f nock(float tension,boolean left){
        return new Vector3f(-.2340625f-.23f*tension,.055f,left?.055f:-.055f);
    }
    private static void render(Player e,ItemStack it,PoseStack ps,MultiBufferSource buf,int light,
                               boolean left,boolean pulling,float t,Vector3f grip,Quaternionf q,float size){
        var r=Minecraft.getInstance().getItemRenderer();
        ps.pushPose();
        ps.translate(grip.x,grip.y,grip.z);
        ps.mulPose(q);ps.scale(size,size,size);
        var base=r.getModel(it,e.level(),null,0);
        r.render(it,ItemDisplayContext.NONE,false,ps,buf,light,OverlayTexture.NO_OVERLAY,BowString.frame(base,t,left,pulling));
        if(pulling){
            var at=nock(t,left);
            ps.translate(at.x,at.y,at.z);
            BowBoltRenderer.arrow(ps,buf,light);
        }
        ps.popPose();
    }
    private record Aim(boolean left,float pull,Vector3f palm,Quaternionf rotation){}
    private static Aim aim(Player p,float partial){
        boolean left=left(p);
        int sign=left?1:-1;
        float draw=draw(p,partial);
        float yaw=Mth.wrapDegrees(Mth.rotLerp(partial,p.yHeadRotO,p.yHeadRot)-Mth.rotLerp(partial,p.yBodyRotO,p.yBodyRot));
        float pitch=p.getViewXRot(partial);
        var facing=new Quaternionf().rotationY(yaw*Mth.DEG_TO_RAD).rotateX(pitch*Mth.DEG_TO_RAD);
        var palm=facing.transform(new Vector3f(sign*(.178f-.054f*draw),.018f-.065f*draw,-.61f-.12f*draw));
        palm.add(0,p.isCrouching()?.33f:.132f,0);
        var rot=facing.rotateZ(sign*.10f).rotateY(Mth.HALF_PI).rotateX(Mth.PI);
        return new Aim(left,draw,palm,rot);
    }
    public static void third(Player p,PoseStack ps,MultiBufferSource buf,int light){
        var shot=aim(p,Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        render(p,p.getUseItem(),ps,buf,light,shot.left,true,shot.pull,shot.palm,shot.rotation,1.15f);
    }
    private static void point(ModelPart arm,Vector3f pos,int side){
        Vector3f d=new Vector3f(pos).mul(16).sub(arm.x+side*.66f,arm.y,arm.z);
        arm.zRot=0;
        arm.xRot=-(float)Math.acos(Math.clamp(d.y/Math.max(.01f,d.length()),-1f,1f));
        arm.yRot=(float)Math.atan2(-d.x,-d.z);
        arm.yScale=Math.clamp(d.length()/8.95f,.55f,1.14f);
    }
    public static void pose(PlayerModel<?> model,Player p,float partial){
        var a=aim(p,partial);
        int sign=a.left?1:-1;
        float twist=-sign*(.28f+.18f*a.pull);
        model.body.yRot=twist;
        float sx=Mth.cos(twist)*5,sz=Mth.sin(twist)*5;
        model.rightArm.x=-sx;model.leftArm.x=sx;model.rightArm.z=sz;model.leftArm.z=-sz;
        var palm=a.left?model.leftArm:model.rightArm;
        var finger=a.left?model.rightArm:model.leftArm;
        var string=a.rotation.transform(nock(a.pull,a.left)).mul(1.15f).add(a.palm);
        point(palm,a.palm,sign);
        point(finger,string,-sign);
        model.leftLeg.zRot-=.095f;model.rightLeg.zRot+=.095f;
    }
    public static void hand(AbstractClientPlayer e,RenderHandEvent event,int side,Vector3f end,Vector3f elbow,float size){
        if(e.isInvisible() || !(Minecraft.getInstance().getEntityRenderDispatcher().<AbstractClientPlayer>getRenderer(e) instanceof PlayerRenderer skin))return;
        var ps=event.getPoseStack();
        ps.pushPose();
        ps.translate(end.x,end.y,end.z);
        ps.mulPose(new Quaternionf().rotationTo(new Vector3f(0,1,0),new Vector3f(end).sub(elbow).normalize()));
        ps.scale(size,size,size);
        ps.translate(side*.375,-.677,0);
        if(side>0)skin.renderRightHand(ps,event.getMultiBufferSource(),event.getPackedLight(),e);
        else skin.renderLeftHand(ps,event.getMultiBufferSource(),event.getPackedLight(),e);
        ps.popPose();
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void first(RenderHandEvent event){
        var p=Minecraft.getInstance().player;
        if(p==null||!p.isAlive()||p.isSpectator())return;
        boolean pull=active(p);
        var item=event.getItemStack();
        if(pull){
            event.setCanceled(true);
            if(p.getUsedItemHand()!=event.getHand())return;
            item=p.getUseItem();
        }else{
            if(!item.is(QixiaFoeGear.FOE_BOW.get())||p.isUsingItem())return;
            event.setCanceled(true);
        }
        boolean left=(event.getHand()==InteractionHand.MAIN_HAND)==(p.getMainArm()==HumanoidArm.LEFT);
        int side=left?-1:1;
        float t=pull?draw(p,event.getPartialTick()):0;
        float ready=pull?DrawMotion.ease(p.getTicksUsingItem()+event.getPartialTick(),0,5):0;
        float sway=(float)Math.sin(event.getSwingProgress()*Math.PI);
        float dx=Mth.lerp(ready,.49f-.23f*sway,.306f-.078f*t);
        float dy=Mth.lerp(ready,-.31f-event.getEquipProgress()*.44f+.09f*sway,-.125f+.024f*t);
        var grip=new Vector3f(dx*side,dy,-.82f-.14f*t);
        var q=new Quaternionf().rotationZ(side*Mth.lerp(ready,-.62f+sway*.69f,-.205f))
                .rotateY(Mth.HALF_PI+side*Mth.lerp(ready,.77f,.273f)).rotateZ(.045f);
        render(p,item,event.getPoseStack(),event.getMultiBufferSource(),event.getPackedLight(),left,pull,t,grip,q,1.04f);
        hand(p,event,side,grip,new Vector3f(side*.59f,-.62f,-.13f),.64f);
        if(pull){
            var arrow=q.transform(nock(t,left)).mul(1.04f).add(grip);
            hand(p,event,-side,arrow.add(0,-.048f,0),new Vector3f(-side*.27f,-.655f,-.215f),.403f);
        }
    }
}
