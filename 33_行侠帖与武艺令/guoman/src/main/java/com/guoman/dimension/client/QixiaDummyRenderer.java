package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.fx.QixiaHitNumbers;
import com.guoman.dimension.volumes.qixia.QixiaTrainingDummy;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import com.mojang.math.Axis;
import org.joml.Matrix4f;

import java.util.List;

/**
 * 练功木桩的样子（v16.19）：自己的几何，不是借玩家那层人形。
 *
 * <p>一根实心方木（8×8 断面、28 单位高）立在带底座的桩基上，胸口左右各伸一根桩手，
 * 顶上一块稍宽的桩帽——这就是武侠里那种"木人桩"的影子，但没有脸，因为它不是人。
 *
 * <p>挨打时整根桩子往后一仰再弹回来，让人看得出这一剑落到了哪。
 */
public final class QixiaDummyRenderer
        extends LivingEntityRenderer<QixiaTrainingDummy, QixiaDummyRenderer.DummyModel> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_training_dummy"), "main");

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            GuomanMod.MOD_ID, "textures/entity/qixia/training_dummy.png");

    public QixiaDummyRenderer(EntityRendererProvider.Context context) {
        super(context, new DummyModel(context.bakeLayer(LAYER)), 0.62F);
    }

    /**
     * 头顶名字牌一律不画：面板一开，那块大字就压在纸上。
     *
     * <p>它叫「练功木桩」，玩家对着一根木桩也认得出，不必再挂一块牌。
     */
    @Override
    protected boolean shouldShowName(QixiaTrainingDummy entity) {
        return false;
    }

    /**
     * 桩子身上的装备（v16.48）。
     *
     * <p>它没有人的骨架，所以不套人形甲层——甲胄和兵器都以"实物挂上去"的方式渲染：
     * 头盔扣在桩帽上，胸甲护在桩身正面，护腿与靴子落在下半截，兵器交在两根桩手之间。
     * 这样看得出穿了什么，也不至于把一根木桩画成人。
     */
    private void renderGear(QixiaTrainingDummy entity, PoseStack pose, MultiBufferSource buffer, int light) {
        ItemRenderer items = Minecraft.getInstance().getItemRenderer();
        // 桩子被反击推出去的那一下，装备跟着一起前倾
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(-8.0F * entity.attackAnim));

        draw(items, entity.getMainHandItem(), pose, buffer, light, entity,
                0.44, 1.24, 0.02, 0.55F, 180.0F, 20.0F);
        draw(items, entity.getOffhandItem(), pose, buffer, light, entity,
                -0.44, 1.24, 0.02, 0.55F, 0.0F, 20.0F);
        draw(items, entity.getItemBySlot(EquipmentSlot.HEAD), pose, buffer, light, entity,
                0.0, 2.02, 0.0, 0.62F, 0.0F, 0.0F);
        draw(items, entity.getItemBySlot(EquipmentSlot.CHEST), pose, buffer, light, entity,
                0.0, 1.30, -0.30, 0.60F, 0.0F, 0.0F);
        draw(items, entity.getItemBySlot(EquipmentSlot.LEGS), pose, buffer, light, entity,
                0.0, 0.78, -0.30, 0.54F, 0.0F, 0.0F);
        draw(items, entity.getItemBySlot(EquipmentSlot.FEET), pose, buffer, light, entity,
                0.0, 0.20, -0.30, 0.46F, 0.0F, 0.0F);
        pose.popPose();
    }

    private void draw(ItemRenderer items, ItemStack stack, PoseStack pose, MultiBufferSource buffer,
                      int light, QixiaTrainingDummy entity,
                      double x, double y, double z, float scale, float yaw, float pitch) {
        if (stack.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.scale(scale, -scale, scale);
        items.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                pose, buffer, entity.level(), entity.getId());
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(QixiaTrainingDummy entity) {
        return TEXTURE;
    }

    /**
     * 伤害数字：借原版名牌那套姿势（entity 局部坐标 + cameraOrientation + 0.025 缩放），
     * 所以字的朝向、遮挡、光照都和名牌一致，桩子挨打时才看得出这一剑下了多少。
     */
    @Override
    public void render(QixiaTrainingDummy entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
        renderGear(entity, pose, buffer, packedLight);
        List<QixiaHitNumbers.Hit> hits = QixiaHitNumbers.near(entity.getX(), entity.getY() + 1.6D,
                entity.getZ(), 1.8D);
        if (hits.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        long now = System.currentTimeMillis();
        int slot = 0;
        for (QixiaHitNumbers.Hit hit : hits) {
            float age = (now - hit.born()) / (float) QixiaHitNumbers.LIFE_MS;
            slot++;
            if (age < 0.0F || age > 1.0F) {
                continue;
            }
            float shown = Math.round(hit.damage() * 10.0F) / 10.0F;
            String text = shown == Math.round(shown) ? String.valueOf(Math.round(shown)) : String.valueOf(shown);
            int alpha = (int) (255.0F * (1.0F - age * age));
            // 大伤害偏朱、小伤害偏米白，远处也分得清
            int rgb = hit.damage() >= 8.0F ? 0xFF5A32 : 0xFFE9C4;
            int color = (alpha << 24) | rgb;

            pose.pushPose();
            // 连击时一条一条往上错开，不然三行字叠成一坨看不清
            pose.translate(0.0F, (float) (1.12D + age * 0.45D + slot * 0.40D), 0.0F);
            pose.mulPose(minecraft.gameRenderer.getMainCamera().rotation());
            pose.scale(0.040F, -0.040F, 0.040F);
            Matrix4f matrix = pose.last().pose();
            float width = -font.width(text) / 2.0F;
            font.drawInBatch(Component.literal(text).getVisualOrderText(), width, 0.0F, color, true,
                    matrix, buffer, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
            pose.popPose();
        }
    }

    /** 一根桩：底座 + 方木 + 桩帽 + 两根桩手，全部长在同一个部件上。 */
    public static final class DummyModel extends EntityModel<QixiaTrainingDummy> {

        private final ModelPart post;

        public DummyModel(ModelPart root) {
            this.post = root.getChild("post");
        }

        public static LayerDefinition createLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            // 坐标口径与玩家模型一致：脚底在 y=24，桩顶在 y=-8（约 2 格高）
            root.addOrReplaceChild("post", CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-4.0F, -6.0F, -4.0F, 8, 28, 8)      // 桩身
                            .texOffs(0, 36).addBox(-6.0F, 22.0F, -6.0F, 12, 2, 12)    // 底座
                            .texOffs(0, 50).addBox(-5.0F, -8.0F, -5.0F, 10, 2, 10)     // 桩帽
                            .texOffs(32, 0).addBox(4.0F, 2.0F, -2.0F, 7, 3, 4)         // 右桩手
                            .texOffs(32, 8).addBox(-11.0F, 2.0F, -2.0F, 7, 3, 4),      // 左桩手
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public void setupAnim(QixiaTrainingDummy entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            // 挨打就往后仰；反击时往前顶；没事就立正——桩子不会自己动
            float lean = 0.16F * entity.attackAnim;
            if (entity.hurtTime > 0) {
                float shake = entity.hurtTime / 10.0F;
                this.post.xRot = -0.10F * shake + lean;
                this.post.zRot = 0.03F * shake;
            } else {
                this.post.xRot = lean;
                this.post.zRot = 0.0F;
            }
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int packedLight, int packedOverlay,
                                   int color) {
            this.post.render(pose, buffer, packedLight, packedOverlay, color);
        }
    }
}
