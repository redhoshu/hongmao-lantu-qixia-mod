package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 七侠渲染器：一个身份一套几何、一张贴图。
 *
 * <p>v8.6 起不再按身份拉伸同一副骨架——v4 的模型本身就是不同体型
 * （达达矮宽、跳跳细高、大奔最壮），缩放交给模型，这里只负责贴图。
 */
public class QixiaHeroRenderer extends MobRenderer<QixiaHeroEntity, QixiaHeroModel<QixiaHeroEntity>> {

    private final QixiaIdentity identity;

    public QixiaHeroRenderer(EntityRendererProvider.Context context, QixiaIdentity identity) {
        super(context, new QixiaHeroModel<>(context.bakeLayer(QixiaClientEvents.heroLayer(identity))), 0.45F);
        this.identity = identity;
    }

    @Override
    public ResourceLocation getTextureLocation(QixiaHeroEntity entity) {
        return ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,
                "textures/entity/qixia/hero_" + identity.id() + ".png");
    }

    /** 根据《虹猫蓝兔七侠传》原著体型差异设置缩放比例。 */
    private static float scaleOf(QixiaIdentity identity) {
        return switch (identity) {
            case DABEN -> 1.32F;
            case TIAOTIAO -> 1.18F;
            case HONGMAO -> 1.12F;
            case SHALI -> 1.10F;
            case LANTU -> 1.06F;
            case DOUDOU -> 0.98F;
            case DADA -> 0.96F;
        };
    }

    @Override
    protected void scale(QixiaHeroEntity entity, PoseStack poseStack, float partialTick) {
        float s = scaleOf(this.identity);
        poseStack.scale(s, s, s);
    }
}
