package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.mist.QixiaMistEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * 竹雾渲染器：什么也不画。
 *
 * <p>实体本身不可见，所有观感都交给它喷的粒子；但 NeoForge 要求每种实体都有渲染器，
 * 缺了会在实体进视野时刷 "Rendering entity without renderer"。
 */
public class QixiaMistRenderer extends EntityRenderer<QixiaMistEntity> {

    private static final ResourceLocation EMPTY =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public QixiaMistRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(QixiaMistEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        // 不画几何体
    }

    @Override
    public ResourceLocation getTextureLocation(QixiaMistEntity entity) {
        return EMPTY;
    }
}
