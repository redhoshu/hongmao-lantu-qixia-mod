package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.rig.RigProfile;
import com.guoman.dimension.client.rig.RigProfiles;
import com.guoman.dimension.client.rig.RigRenderer;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastRole;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.HashMap;
import java.util.Map;

/**
 * 配角渲染器：一个类，按"这一只现在穿哪套骨骼"分派。
 *
 * <p>这是从车万女仆的 {@code EntityMaidRenderer} 学来的结构——那边是一个渲染器里并排三条路：
 * 基岩模型、GeckoLib 模型、YSM 模型，运行时按 {@code maid.getModelId()} 决定走哪条，
 * 而不是"每种模型注册一个渲染器"。这里同样只有两条路：
 *
 * <ul>
 *   <li>骨骼在（{@code assets/guoman/rig/<rig>.json} 存在）→ {@link RigRenderer}，会走会打会倒；</li>
 *   <li>骨骼缺位（美术没到）→ {@link QixiaBeastRenderer} 的方块兽形，保证第一次进游戏就能看见人。</li>
 * </ul>
 *
 * <p>骨骼名优先读实体自己的 {@code DATA_MODEL_ID}（同步数据），空了才回落到名录表的计划骨骼。
 * 所以"临时换一身皮"是给实体写个字符串的事，不用新增实体类型、不用改渲染注册。
 */
public class QixiaCastRenderer extends EntityRenderer<QixiaCastEntity> {

    private final EntityRendererProvider.Context context;
    private final QixiaCastRole role;
    private final EntityRenderer<Mob> fallback;
    private final Map<String, EntityRenderer<Mob>> rigs = new HashMap<>();

    public QixiaCastRenderer(EntityRendererProvider.Context context, QixiaCastRole role) {
        super(context);
        this.context = context;
        this.role = role;
        this.fallback = new QixiaBeastRenderer<Mob>(context, 0.5F, role.beastScale(), mob -> beastTexture(role));
        this.shadowRadius = 0.5F;
        this.shadowStrength = 0.7F;
    }

    @Override
    public void render(QixiaCastEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        pick(entity).render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(QixiaCastEntity entity) {
        return pick(entity).getTextureLocation(entity);
    }

    private EntityRenderer<Mob> pick(QixiaCastEntity entity) {
        String rig = entity.modelId().isEmpty() ? role.rig() : entity.modelId();
        RigProfile profile = rig == null ? null : RigProfiles.of(rig);
        if (profile == null) {
            return fallback;
        }
        return rigs.computeIfAbsent(rig, id -> new RigRenderer(context, profile, RigProfiles.texture(id)));
    }

    private static ResourceLocation beastTexture(QixiaCastRole role) {
        return ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID,
                "textures/entity/qixia/" + role.texture() + ".png");
    }
}