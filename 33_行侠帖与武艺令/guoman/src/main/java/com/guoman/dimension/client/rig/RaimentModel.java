package com.guoman.dimension.client.rig;

import com.guoman.dimension.volumes.qixia.*;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.*;

/** A chest-slot robe. The belt and two independently hinged skirt panels belong to the torso;
 * they never replace the player's boots, leggings, head or skin. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class RaimentModel extends HumanoidModel<LivingEntity> {
    private final ModelPart rightHem,leftHem;
    private RaimentModel(ModelPart root){
        super(root);
        rightHem=body.getChild("right_hem");
        leftHem=body.getChild("left_hem");
    }
    private static RaimentModel make(QixiaIdentity who){
        MeshDefinition mesh=HumanoidModel.createMesh(new CubeDeformation(.53f),0);
        var root=mesh.getRoot();
        var body=root.getChild("body");
        body.addOrReplaceChild("girdle",CubeListBuilder.create()
            .texOffs(0,0).addBox(-4,9.1f,-2,8,2,4,new CubeDeformation(.77f,.13f,.77f))
            .texOffs(24,0).addBox(-1,9.1f,-3.11f,2,2,1,new CubeDeformation(.08f,.16f,.04f)),PartPose.ZERO);
        int len=switch(who){case DOUDOU,SHALI->5;case TIAOTIAO,DABEN->3;default->4;};
        for(int i=0;i<2;i++){
            boolean left=i!=0;
            int side=left?1:-1;
            var hem=CubeListBuilder.create().texOffs(16*i,6)
                .addBox(-2,-.45f,-2,4,len,4,new CubeDeformation(.38f,.19f,.63f));
            body.addOrReplaceChild(left?"left_hem":"right_hem",hem,PartPose.offset(side*2.10f,12,0));
            float x=left?-1:-3;
            var arm=CubeListBuilder.create().texOffs(left?32:40,left?0:16)
                .addBox(x,-2,-2,4,12,4,new CubeDeformation(.48f));
            arm.texOffs(0,16).addBox(x,6.45f,-2,4,2,4,new CubeDeformation(.66f,.18f,.66f));
            if(who==QixiaIdentity.DABEN&&!left||who==QixiaIdentity.TIAOTIAO)
                arm.texOffs(48,0).addBox(x,-2,-2,4,3,4,new CubeDeformation(.76f,.73f,.76f));
            root.addOrReplaceChild(left?"left_arm":"right_arm",arm,PartPose.offset(5*side,2,0));
        }
        return new RaimentModel(LayerDefinition.create(mesh,64,32).bakeRoot());
    }
    private void drape(float speed,float clock){
        float wave=(float)Math.sin(clock*.17f)*(.016f+.024f*speed);
        float bend=crouching?.18f:.035f;
        rightHem.xRot=.58f*rightLeg.xRot-body.xRot*.47f-bend+wave;
        leftHem.xRot=.58f*leftLeg.xRot-body.xRot*.47f-bend-wave;
        rightHem.zRot=.068f+.05f*speed;
        leftHem.zRot=-rightHem.zRot;
    }
    private static final java.util.Map<QixiaIdentity,RaimentModel> cuffs=new java.util.EnumMap<>(QixiaIdentity.class);
    public static void sleeve(LivingEntity player,boolean left,ModelPart hand,com.mojang.blaze3d.vertex.PoseStack ps,
                               net.minecraft.client.renderer.MultiBufferSource buf,int light){
        var item=player.getItemBySlot(EquipmentSlot.CHEST);
        if(!(item.getItem() instanceof QixiaItems.QixiaRaimentItem garment)||player.isInvisible())return;
        var model=cuffs.computeIfAbsent(garment.identity(),RaimentModel::make);
        var arm=left?model.leftArm:model.rightArm;
        arm.copyFrom(hand);arm.visible=hand.visible;
        var loc=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("guoman",
                "textures/models/armor/"+garment.identity().armorMaterialId()+"_layer_1.png");
        arm.render(ps,buf.getBuffer(net.minecraft.client.renderer.RenderType.armorCutoutNoCull(loc)),light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    }
    @SubscribeEvent public static void robes(RegisterClientExtensionsEvent event){
        for(var who:QixiaIdentity.values()){
            event.registerItem(new IClientItemExtensions(){
                private RaimentModel robe;
                @Override public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer,ItemStack stack,
                        EquipmentSlot slot,HumanoidModel<?> original){
                    if(slot!=EquipmentSlot.CHEST)return original;
                    if(robe==null)robe=make(who);
                    return robe;
                }
                @Override public void setupModelAnimations(LivingEntity wearer,ItemStack stack,EquipmentSlot slot,
                        Model model,float swing,float speed,float partial,float ticks,float yaw,float pitch){
                    if(model instanceof RaimentModel r)r.drape(Math.clamp(speed,0,1),ticks);
                }
            },QixiaItems.raiment(who).get());
        }
    }
}
