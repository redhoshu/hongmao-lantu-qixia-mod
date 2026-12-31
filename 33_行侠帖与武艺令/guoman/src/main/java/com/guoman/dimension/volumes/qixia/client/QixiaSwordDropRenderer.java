package com.guoman.dimension.volumes.qixia.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.rig.SevenBlade;
import org.joml.Matrix4f;
import com.guoman.dimension.volumes.qixia.QixiaSwordDrops;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 插地七剑按动态网格的剑尖和柄尾确定落点，其他兵器按烘焙模型的顶点范围缩放。
 * 姿态与服务端选取射线共用同一把武器的入土深度、长度、偏航和倾角。
 */
public class QixiaSwordDropRenderer extends EntityRenderer<ItemEntity> {

    /** 与服务端判定共用入土深度。 */
    private static final float TIP_DEPTH = QixiaSwordDrops.DEPTH;

    private static final Map<Item, float[]> BOUNDS = new HashMap<>();

    private final ItemEntityRenderer vanilla;

    public QixiaSwordDropRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.vanilla = new ItemEntityRenderer(context);
        this.shadowRadius = 0.24F;
        this.shadowStrength = 0.7F;
    }

    @Override
    public ResourceLocation getTextureLocation(ItemEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(ItemEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        ItemStack stack = entity.getItem();
        if (!isBlade(stack) || stack.getCount() > 1) {
            this.vanilla.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
            return;
        }

        int slot = SevenBlade.slot(stack);
        if (slot >= 0) {
            // 自定义物品渲染器不提供 baked quads。直接让网格局部的剑尖落在入土点。
            float tip = SevenBlade.tip(slot);
            float scale = QixiaSwordDrops.plantedLength(stack) / (tip + SevenBlade.tail(slot));
            Matrix4f matrix = new Matrix4f(pose.last().pose())
                    .translate(0, -TIP_DEPTH, 0)
                    .rotateY((float)Math.toRadians(QixiaSwordDrops.yaw(entity)))
                    .rotateX((float)Math.toRadians(180f + QixiaSwordDrops.tilt(entity)))
                    .scale(scale)
                    .translate(0, -tip, 0);
            SevenBlade.sword(buffer, matrix, slot, packedLight, stack);
            super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getItemRenderer().getModel(stack, entity.level(), null, entity.getId());
        float[] bounds = boundsOf(stack.getItem(), model);
        float modelHeight = Math.max(0.001F, bounds[3] - bounds[2]);
        // 刀剑扎得深一点、立得长一点；斧镐锹锄短一些，柄插进土里、头露在外面
        boolean tipDown = isTipDown(stack);
        boolean staff=QixiaWeaponGrades.isStaff(stack);
        float length = QixiaSwordDrops.plantedLength(stack);
        float scale = length / modelHeight;
        float centerX = staff ? .5f : (bounds[0] + bounds[1]) * 0.5F;
        float centerZ = staff ? .5f : (bounds[4] + bounds[5]) * 0.5F;
        // 刀剑拿"剑尖"当原点（翻过来朝下）；工具拿"柄底"当原点（不翻）
        float pivotY = tipDown ? bounds[3] : bounds[2];

        // 一个实体一把姿态：用 UUID 派生，坐下不动时就一直保持这个歪法，不会每帧抖动。
        float yaw=QixiaSwordDrops.yaw(entity);
        float tilt=QixiaSwordDrops.tilt(entity);
        float width=staff?scale*1.09f:scale;
        pose.pushPose();
        // 用 NONE 上下文：不叠包里 ground 那档 0.5 缩放与抬高，几何就是模型文件里的原始尺度。
        // 顶点从内往外走：模型原点挪到剑尖 → 翻 180° 让剑尖朝下、剑把朝上 → 按高度归一化缩放
        // → 剑尖沉到地表以下 TIP_DEPTH → 剑身歪 tilt 度、朝 yaw 指的方位。
        //
        // 空中与落地共用同一套姿态（v16.2 之后）：以前空着是"直立居中"、一落地突然下沉半格再歪过去，
        // 那一帧的跳变就是玩家说的"插下去有延迟"。现在只有位置在变，姿态从头到尾不变，
        // 剑一落地就是插好的样子，没有补间可等。
        pose.translate(0.0F, -TIP_DEPTH, 0.0F);
        pose.scale(width, scale, width);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(tipDown ? 180.0F + tilt : tilt));
        pose.translate(-centerX, -pivotY, -centerZ);
        // ItemRenderer.render 里有一句无条件的 translate(-0.5,-0.5,-0.5)（把所有物品模型从 0..1 的
        // 角点空间挪到以原点为中心）。它在 NONE 上下文中照样执行，这里补回 +0.5，否则整把剑会再被
        // 平移 (-0.5,-0.5,-0.5)×scale，落地后剑尖离实体原点约 0.7 格、和脚下那团影子完全对不上。
        pose.translate(0.5F, 0.5F, 0.5F);
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffer,
                packedLight, OverlayTexture.NO_OVERLAY, model);
        pose.popPose();

        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    /**
     * 剑有 1.52 格高、掉落物自身的碰撞箱只有 0.25，站在剑旁边往下看时原版的视锥剔除会把整把剑裁掉。
     * 这里把剔除用的包围盒按剑身撑大，剑尖到剑把都留在可见范围内。
     */
    @Override
    public boolean shouldRender(ItemEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        if (!isBlade(entity.getItem())) {
            return super.shouldRender(entity, frustum, camX, camY, camZ);
        }
        AABB box = entity.getBoundingBox();
        double length = QixiaSwordDrops.plantedLength(entity.getItem());
        double reach = length * Math.sin(Math.toRadians(QixiaSwordDrops.tilt(entity))) + .24;
        AABB tall = new AABB(box.minX - reach, box.minY - TIP_DEPTH - .1, box.minZ - reach,
                box.maxX + reach, box.minY + length + .1, box.maxZ + reach);
        return frustum.isVisible(tall);
    }

    /** 量模型包围盒（按物品缓存，只算一次）。 */
    private static float[] boundsOf(Item item, BakedModel model) {
        return BOUNDS.computeIfAbsent(item, key -> {
            RandomSource random = RandomSource.create(0L);
            List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, random));
            // 有的模型只按朝向存面片，null 朝向拿不全，这里把六个方向也并进来（只算一次，不在乎重复）
            for (Direction direction : Direction.values()) {
                quads.addAll(model.getQuads(null, direction, random));
            }
            float minX = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
            float minZ = Float.MAX_VALUE;
            float maxZ = -Float.MAX_VALUE;
            for (BakedQuad quad : quads) {
                int[] data = quad.getVertices();
                int stride = data.length / 4;
                if (stride < 3) {
                    continue;
                }
                for (int i = 0; i < 4; i++) {
                    float x = Float.intBitsToFloat(data[i * stride]);
                    float y = Float.intBitsToFloat(data[i * stride + 1]);
                    float z = Float.intBitsToFloat(data[i * stride + 2]);
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                    minZ = Math.min(minZ, z);
                    maxZ = Math.max(maxZ, z);
                }
            }
            if (quads.isEmpty() || maxY - minY < 0.001F) {
                GuomanMod.LOGGER.warn("[七侠] {} 掉落模型包围盒量不出来，按 1 格高、居中兜底", key);
                return new float[] {-0.5F, 0.5F, -0.5F, 0.5F, -0.5F, 0.5F};
            }
            GuomanMod.LOGGER.info(
                    "[七侠] {} 掉落模型包围盒 X{}/{} Y{}/{} Z{}/{}（高 {} 格），落地按 {} 格归一化",
                    key, minX, maxX, minY, maxY, minZ, maxZ, maxY - minY, QixiaSwordDrops.plantedLength(key.getDefaultInstance()));
            return new float[] {minX, maxX, minY, maxY, minZ, maxZ};
        });
    }

    private static boolean isBlade(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        // 只认本 mod 的兵器与工具，原版物件交给原版渲染（照旧飘着转、照旧会消失）
        if (stack.getItem() instanceof com.guoman.dimension.volumes.qixia.QixiaItems.QixiaSwordItem) {
            return true;
        }
        return com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.isGradedSword(stack)
                || com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.isStaff(stack)
                || stack.is(com.guoman.dimension.volumes.qixia.QixiaForgeParts.hammer().get());
    }

    /** 刀剑类：剑尖朝下扎进去；棍与锤是柄朝下、头朝上。 */
    private static boolean isTipDown(ItemStack stack) {
        if (stack.getItem() instanceof com.guoman.dimension.volumes.qixia.QixiaItems.QixiaSwordItem) {
            return true;
        }
        return com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.isGradedSword(stack);
    }
}
