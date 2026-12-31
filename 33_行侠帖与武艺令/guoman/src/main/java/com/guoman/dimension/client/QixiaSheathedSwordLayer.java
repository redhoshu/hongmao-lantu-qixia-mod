package com.guoman.dimension.client;

import com.guoman.dimension.client.rig.SevenBlade;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Mesh coordinates are already centered on the hilt. */
public class QixiaSheathedSwordLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final float TILT = -31.0F;
    /** 剑面贴背的微小俯仰，避免完全平行导致 z-fighting。 */
    private static final float HUG = 4.0F;

    /** 剑柄落点（{@code body} 枢轴在肩线，模型空间 y 向下；+Z 指向背后）。 */
    private static final float HILT_X = -0.13F;   // 模型 -X = 玩家左侧
    private static final float HILT_Y = 0.06F;
    private static final float HILT_Z = 0.205F;    // 躯干半厚 0.125 + 一点余量

    /** OBJ 模型 0..1 空间里握把中心的 y。 */

    /** 多把剑并列：横向间距、每把再扇开的角度、每把再往后错开的深度。 */
    private static final float SPREAD = 0.07F;
    private static final float FAN = 3.5F;
    private static final float DEPTH_STEP = 0.012F;
    private static final int MAX = 7;

    public QixiaSheathedSwordLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        List<ItemStack> swords = carried(player);
        int count = swords.size();
        for (int i = 0; i < count; i++) {
            drawSword(player, pose, buffer, light, swords.get(i), i, count);
        }
    }

    private void drawSword(AbstractClientPlayer player, PoseStack pose, MultiBufferSource buffer, int light,
                           ItemStack sword, int index, int count) {
        float slot = index - (count - 1) * 0.5F;

        pose.pushPose();
        this.getParentModel().body.translateAndRotate(pose);
        
        pose.translate(HILT_X + slot * SPREAD, HILT_Y, HILT_Z + index * DEPTH_STEP);
        pose.mulPose(Axis.ZP.rotationDegrees(TILT - slot * FAN));
        pose.mulPose(Axis.XP.rotationDegrees(HUG));
        int blade=SevenBlade.slot(sword);
        float scale=.87f/(SevenBlade.tip(blade)+SevenBlade.tail(blade));
        SevenBlade.sword(buffer,new org.joml.Matrix4f(pose.last().pose()).scale(scale),blade,light,sword);
        pose.popPose();
    }

    /**
     * 收集要背的剑：物品栏里所有七剑，去掉两只手里的（手里那把在手上画）。
     *
     * <p>顺序按原版物品栏槽位（0~8 是快捷栏），所以快捷栏里的剑排在背架最外侧那把。
     */
    private static List<ItemStack> carried(AbstractClientPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        // v16.71：手上那把只画在手上。原来只比对象引用，物品栏一旦给出的是副本，
        // 同一把剑就会被"手上一层 + 背上一层"画两遍，看起来像剑从手里飞出去。
        int selected = player.getInventory().selected;
        List<ItemStack> swords = new ArrayList<>(MAX);
        for (int slot = 0; slot < player.getInventory().getContainerSize() && swords.size() < MAX; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty() || stack == main || stack == off) {
                continue;
            }
            if (slot == selected && ItemStack.isSameItemSameComponents(stack, main)) {
                continue;
            }
            if (SevenBlade.slot(stack)>=0) {
                swords.add(stack);
            }
        }
        return swords;
    }
}
