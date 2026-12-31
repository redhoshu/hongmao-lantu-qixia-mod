package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.QixiaSwordBolt;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * 剑气渲染器：把剑本体真画出来。
 *
 * <p>v9.2 起这里是"什么都不画"的空实现——剑气只有一串拖尾粒子，实体本身隐形。
 * 结果剑丢出去在空中基本看不见，只在地上留一个火星点。现在改成：
 * 取这道剑气对应的那把剑的模型，<b>剑身拉到 1.3 格长</b>，剑锋顺着飞行方向，
 * 绕剑身轴以 24°/tick 自转，飞起来就是一把转着走的飞剑；拖尾粒子照旧保留。
 */
public class QixiaBoltRenderer extends EntityRenderer<QixiaSwordBolt> {

    /** 剑身总长（格）。模型基高 1 格，所以这里直接是缩放系数。 */
    private static final float LENGTH = 1.3F;

    /** 自转速度（度 / tick）。 */
    private static final float SPIN_PER_TICK = 24.0F;

    private static final ResourceLocation EMPTY =
            ResourceLocation.fromNamespaceAndPath("guoman", "textures/entity/qixia/qixia_sword_bolt.png");

    public QixiaBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.2F;
        this.shadowStrength = 0.4F;
    }

    @Override
    public ResourceLocation getTextureLocation(QixiaSwordBolt entity) {
        return EMPTY;
    }

    @Override
    public void render(QixiaSwordBolt entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getItemRenderer().getModel(stack, entity.level(), null, entity.getId());

        float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float spin = (entity.tickCount + partialTick) * SPIN_PER_TICK;

        poseStack.pushPose();
        // 先对齐飞行方向，再把模型 +Y（剑尖）掰到 +Z（前方），最后绕剑身轴自转
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
        poseStack.scale(LENGTH, LENGTH, LENGTH);
        // 用 NONE 上下文：不叠包里 ground 档的 0.5 缩放，几何就是 1 格高的剑，缩放按格子直算
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, poseStack, buffer,
                packedLight, OverlayTexture.NO_OVERLAY, model);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }
}
