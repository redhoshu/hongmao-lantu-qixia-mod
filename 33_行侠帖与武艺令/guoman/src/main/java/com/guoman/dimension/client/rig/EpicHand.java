package com.guoman.dimension.client.rig;

import com.guoman.dimension.client.anim.ChainCast;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.epic.EpicWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.*;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import java.lang.Math;

/** View-space projection of Epic Fight's Tool_R. No input handling or hit simulation here. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class EpicHand {
    private EpicHand() {}
    public record Hand(Vector3f grip, Vector3f axis, float time, boolean swing, float lift){}
    /** World effects and the hand renderer use exactly the same projected Epic Fight tool. */
    public static Hand pose(net.minecraft.client.player.LocalPlayer player,float f,float equip,boolean two,boolean rod){
        var patch=EpicFightCapabilities.getPlayerPatch(player);
        var anim=patch.getAnimator();
        var layer=anim.getPlayerFor(null);
        var motion=layer.getRealAnimation().get();
        boolean swing=motion instanceof AttackAnimation;
        
        float t=Mth.clamp(Mth.lerp(f,layer.getPrevElapsedTime(),layer.getElapsedTime())/
                Math.max(.01f,motion.getTotalTime()),0,1);
        int side=player.getMainArm()==HumanoidArm.RIGHT?1:-1;
        float lift=DrawMotion.ease(t,0,.15f)*(1-DrawMotion.ease(t,.79f,1));
        float w=swing?lift:0;
        float drift=.008f*(float)Math.sin((player.tickCount+f)*.14f);
        Vector3f grip=new Vector3f(side*(rod?.303f:two?.27f:.329f),-.26f+drift-equip*.24f,-.79f);
        Vector3f axis=new Vector3f(side*(rod?-.54f:.21f),rod?.38f:.735f,rod?-.748f:-.64f).normalize();
        if(player.getMainHandItem().is(QixiaFoeGear.NIU_AXE.get())){
            grip.set(side*.278f,-.264f+drift-equip*.24f,-.80f);
            axis.set(side*.15f,.814f,-.56f).normalize();
        }
        boolean guard=player.isUsingItem()||patch.getSkill(SkillSlots.GUARD).isActivated()||patch.getEntityState().hurt();
        if(guard){
            grip.add(-side*.14f,.07f,-.07f);
            axis.set(-side*.63f,.68f,-.28f).normalize();
        }
        if(w>0 && patch.getArmature() instanceof yesman.epicfight.model.armature.HumanoidArmature a){
            var tool=a.getBoundTransformFor(anim.getPose(f),a.toolR);
            var projected=new Vector3f(side*(.095f+Math.clamp(tool.m30,-.79f,.79f)*.50f),
                    Math.clamp((tool.m31-1.43f)*.365f,-.276f,.134f),-.785f+Math.clamp(tool.m32,-.93f,.82f)*.18f);
            var edge=new Vector3f(-side*tool.m20,-tool.m21,-Math.max(.35f,Math.abs(tool.m22)));
            if(projected.isFinite() && edge.isFinite()){
                grip.lerp(projected,w);
                axis.lerp(edge.normalize(),w*.93f).normalize();
            }
        }
        if(!guard && !player.getMainHandItem().is(QixiaItems.METEOR.get()) &&
                !player.getMainHandItem().is(QixiaFoeGear.FOE_BOW.get())){
            var skill=com.guoman.dimension.client.fx.PlayerPaint.hand(player,f,side,rod,grip,axis);
            if(skill!=null)return skill;
        }
        return new Hand(grip,axis,t,swing,w);
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void render(RenderHandEvent e) {
        var mc=Minecraft.getInstance();
        var player=mc.player;
        if(player==null || !player.isAlive() || player.isSpectator() || player.isScoping())return;
        var stack=player.getMainHandItem();
        if(!EpicWeapons.handles(stack) || stack.is(QixiaFoeGear.FOE_BOW.get()))return;
        var patch=EpicFightCapabilities.getPlayerPatch(player);
        if(patch==null||!patch.isEpicFightMode())return;
        var style=EpicFightCapabilities.getItemStackCapability(stack).getStyle(patch);
        boolean rod=QixiaWeaponGrades.isStaff(stack);
        boolean meteor=stack.is(QixiaItems.METEOR.get());
        boolean two=rod||!meteor&&style==CapabilityItem.Styles.TWO_HAND;
        if(e.getHand()!=InteractionHand.MAIN_HAND){
            if(two)e.setCanceled(true);
            return;
        }
        if(!stack.is(e.getItemStack().getItem()))return;
        e.setCanceled(true);
        var view=pose(player,e.getPartialTick(),e.getEquipProgress(),two,rod);
        var grip=view.grip();
        var axis=view.axis();
        int side=player.getMainArm()==HumanoidArm.RIGHT?1:-1;
        boolean swing=view.swing();
        float t=view.time(),w=view.lift();
        var ps=e.getPoseStack();
        var buffer=e.getMultiBufferSource();
        int light=e.getPackedLight();
        ps.pushPose();
        try{
            ps.translate(grip.x,grip.y,grip.z);
            if(!meteor || !ChainCast.draw(player,stack,ps,buffer,light,side,swing?t:0,swing,true)){
                boolean axe=stack.is(QixiaFoeGear.NIU_AXE.get());
                Quaternionf facing=axe?AxeGrip.pose(axis,new Vector3f(grip).add(0,.4f,.08f),side,true):
                        new Quaternionf().rotationTo(new Vector3f(0,1,0),axis).rotateY(side*.83f);
                ps.mulPose(facing);
                if(axe)ps.scale(.81f,.81f,.81f);
                int blade=SevenBlade.slot(stack);
                if(blade>=0){
                    SevenBlade.sword(buffer,new Matrix4f(ps.last().pose()).scale(.036f),blade,light,stack);
                    if(swing && w>.035f){
                        com.guoman.dimension.client.fx.BladeLight.sweep(player,2,t,new Matrix4f(ps.last().pose()),
                                SevenBlade.tip(blade)*.036f,SevenBlade.ink(blade),.54f*w);
                    }
                }else{
                    if(rod){ps.scale(.84f,.84f,.84f);ps.translate(0,.36f,0);}
                    else if(stack.is(QixiaItems.BAMBOO.get())){
                        ps.mulPose(new Quaternionf().rotationZ(.7854f));ps.translate(.32f,.32f,0);
                    }else if(stack.is(QixiaItems.SHEXING_SWORD.get()) ||
                            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().startsWith("qixia_shexing_sword")){ps.translate(0,.369f,0);}
                    else{
                        var h=QixiaFoeGear.gripOf(stack);
                        if(h!=null)ps.translate((8-h[0])/16,(8-h[1])/16,(8-h[2])/16);
                    }
                    mc.getItemRenderer().renderStatic(player,stack,ItemDisplayContext.NONE,side<0,ps,buffer,
                            player.level(),light,OverlayTexture.NO_OVERLAY,player.getId());
                }
            }
        }finally{ps.popPose();}
        PlayerLongbow.hand(player,e,side,grip,new Vector3f(side*.48f,-.60f,-.195f),.695f);
        if(two){
            var other=new Vector3f(grip).fma(rod?.425f:-.145f,axis);
            PlayerLongbow.hand(player,e,-side,other,new Vector3f(-side*.215f,-.62f,-.175f),.74f);
        }
    }
}
