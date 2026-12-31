package com.guoman.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import net.minecraft.world.entity.Mob;

import java.util.function.Function;

/**
 * 卷二非人形单位的共用渲染器：模型同一套，贴图与缩放由构造参数给。
 *
 * <p>贴图路径统一 {@code textures/entity/qixia/<name>.png}，由
 * {@link com.guoman.dimension.datagen.QixiaAssetProvider} 生成纯色块——
 * 这一步不是"糊弄"，而是保证第一次进游戏就能看清谁是谁；
 * 精细贴图后续按资源清单第 12–18 项逐张替换，不影响代码。
 */
public class QixiaBeastRenderer<T extends Mob> extends MobRenderer<T, QixiaBeastModel<T>> {

    private final Function<T, ResourceLocation> texture;
    private final float scale;

    public QixiaBeastRenderer(EntityRendererProvider.Context context, float shadow, float scale,
                              Function<T, ResourceLocation> texture) {
        super(context, new QixiaBeastModel<>(context.bakeLayer(QixiaClientEvents.BEAST_LAYER)), shadow);
        this.texture = texture;
        this.scale = scale;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return this.texture.apply(entity);
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(this.scale, this.scale, this.scale);
    }
}

