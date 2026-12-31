package com.guoman.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * 卷二所有非人形单位共用的方块模型（小怪 / 黑心虎 / 玉麒麟）。
 *
 * <p>刻意做成"兽形"而不是人形：魔教喽啰与影卫在设定里是有兽相的杂兵，
 * 而黑心虎与玉麒麟本来就不是人。体型差别靠渲染器里的 {@code poseStack.scale}，
 * 动画靠一个 walk/head/tail 三段式——这套造型能一眼分清"这是敌人"，
 * 又不至于让玩家误以为是七个主角之一。
 */
public class QixiaBeastModel<T extends LivingEntity> extends EntityModel<T> {

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart tail;

    public QixiaBeastModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.tail = this.body.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 5.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        body.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, -1.0F));
        body.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(40, 16).addBox(-2.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F),
                PartPose.offset(-4.0F, 1.0F, 0.0F));
        body.addOrReplaceChild("left_arm",
                CubeListBuilder.create().mirror().texOffs(40, 16).addBox(0.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F),
                PartPose.offset(4.0F, 1.0F, 0.0F));
        body.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(40, 0).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 8.0F, 2.0F),
                PartPose.offset(0.0F, 11.0F, 2.0F));

        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 33).addBox(-2.0F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offset(-2.0F, 16.0F, 0.0F));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().mirror().texOffs(0, 33).addBox(-1.0F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offset(2.0F, 16.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        float walk = Mth.cos(limbSwing * 0.6662F) * 1.3F * limbSwingAmount;
        this.rightLeg.xRot = walk;
        this.leftLeg.xRot = -walk;
        this.rightArm.xRot = -walk * 0.8F;
        this.leftArm.xRot = walk * 0.8F;
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        this.tail.zRot = Mth.sin(ageInTicks * 0.15F) * 0.25F;
        this.body.y = 6.0F + Math.abs(Mth.sin(limbSwing * 0.6662F)) * limbSwingAmount * 0.8F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
