package com.guoman.dimension.client;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * 七侠的独立几何（由 七侠人物单体模型_v5 的 .bbmodel 转出，转换器 tools/modelgen/bb_to_java.py）。
 *
 * <p>每个人一个头身比、一套耳型、一条尾巴和一把兵器，不再共用一套 8×8×8 的方块人。
 * 贴图统一 128×128，脚底对齐 y=24（原版实体模型的脚位）。
 *
 * <p>不要手改这个文件：改 .bbmodel 或转换器，然后重跑
 * {@code python tools/modelgen/bb_to_java.py}。
 */
public final class QixiaHeroModels {

    private QixiaHeroModels() {
    }

    public static LayerDefinition layer(QixiaIdentity identity) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        switch (identity) {
            case HONGMAO -> buildHONGMAO(root);
            case LANTU -> buildLANTU(root);
            case SHALI -> buildSHALI(root);
            case DABEN -> buildDABEN(root);
            case TIAOTIAO -> buildTIAOTIAO(root);
            case DOUDOU -> buildDOUDOU(root);
            case DADA -> buildDADA(root);
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void buildHONGMAO(PartDefinition root) {
        PartDefinition leg_r = root.addOrReplaceChild("leg_r",
                CubeListBuilder.create(),
                PartPose.offset(1f, 15.4f, 0f));
        leg_r.addOrReplaceChild("leg_r_0",
                CubeListBuilder.create().texOffs(1, 1).addBox(0f, 5.6f, -2.8f, 3f, 3f, 5f),
                PartPose.ZERO);
        leg_r.addOrReplaceChild("leg_r_1",
                CubeListBuilder.create().texOffs(18, 1).addBox(0f, 0f, -2.8f, 3f, 6f, 5f),
                PartPose.ZERO);
        PartDefinition leg_l = root.addOrReplaceChild("leg_l",
                CubeListBuilder.create(),
                PartPose.offset(-1f, 15.4f, 0f));
        leg_l.addOrReplaceChild("leg_l_0",
                CubeListBuilder.create().texOffs(35, 1).addBox(-3f, 5.6f, -2.8f, 3f, 3f, 5f),
                PartPose.ZERO);
        leg_l.addOrReplaceChild("leg_l_1",
                CubeListBuilder.create().texOffs(52, 1).addBox(-3f, 0f, -2.8f, 3f, 6f, 5f),
                PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        body.addOrReplaceChild("body_0",
                CubeListBuilder.create().texOffs(69, 1).addBox(-4f, -10.2f, -2.8f, 8f, 2f, 5f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_1",
                CubeListBuilder.create().texOffs(96, 1).addBox(-4f, -18.8f, -2.8f, 8f, 9f, 5f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_2",
                CubeListBuilder.create().texOffs(123, 1).addBox(-1f, -18f, -3.3f, 2f, 7f, 1f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_3",
                CubeListBuilder.create().texOffs(130, 1).addBox(-4.1f, -10.6f, -2.5f, 9f, 2f, 5f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_4",
                CubeListBuilder.create().texOffs(159, 1).addBox(-4f, -18.8f, -2.8f, 8f, 1f, 5f),
                PartPose.ZERO);
        PartDefinition arm_r = root.addOrReplaceChild("arm_r",
                CubeListBuilder.create(),
                PartPose.offset(4f, 5.2f, 0f));
        arm_r.addOrReplaceChild("arm_r_0",
                CubeListBuilder.create().texOffs(186, 1).addBox(0f, 0f, -1.6f, 3f, 6f, 3f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_1",
                CubeListBuilder.create().texOffs(199, 1).addBox(0f, 6.4f, -1.6f, 3f, 2f, 3f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_2",
                CubeListBuilder.create().texOffs(212, 1).addBox(0.2f, 7.8f, -1.8f, 3f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition arm_l = root.addOrReplaceChild("arm_l",
                CubeListBuilder.create(),
                PartPose.offset(-3.6f, 5.2f, 0f));
        arm_l.addOrReplaceChild("arm_l_0",
                CubeListBuilder.create().texOffs(225, 1).addBox(-3.2f, 0f, -1.6f, 3f, 6f, 3f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_1",
                CubeListBuilder.create().texOffs(238, 1).addBox(-3.2f, 6.4f, -1.6f, 3f, 2f, 3f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_2",
                CubeListBuilder.create().texOffs(1, 8).addBox(-3f, 7.8f, -1.8f, 3f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create(),
                PartPose.offset(0f, 5.4f, 0f));
        head.addOrReplaceChild("head_0",
                CubeListBuilder.create().texOffs(14, 8).addBox(-4.2f, -9.0f, -4.8f, 9f, 9f, 9f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_1",
                CubeListBuilder.create().texOffs(51, 8).addBox(1.2f, -10.4f, -1.8f, 3f, 3f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_2",
                CubeListBuilder.create().texOffs(64, 8).addBox(1.6f, -11.8f, -1.8f, 2f, 2f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_3",
                CubeListBuilder.create().texOffs(75, 8).addBox(-4.2f, -10.4f, -1.8f, 3f, 3f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_4",
                CubeListBuilder.create().texOffs(88, 8).addBox(-3.6f, -11.8f, -1.8f, 2f, 2f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_5",
                CubeListBuilder.create().texOffs(99, 8).addBox(1.8f, -9.8f, -2f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_6",
                CubeListBuilder.create().texOffs(104, 8).addBox(-3.6f, -9.8f, -2f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_7",
                CubeListBuilder.create().texOffs(111, 8).addBox(3.7f, -5.0f, -1f, 1f, 2f, 2f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_8",
                CubeListBuilder.create().texOffs(118, 8).addBox(-4.5f, -5.0f, -1f, 1f, 2f, 2f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_9",
                CubeListBuilder.create().texOffs(162, 8).addBox(0.504f, -6.1f, -5.42f, 3f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_10",
                CubeListBuilder.create().texOffs(171, 8).addBox(0.941f, -5.8f, -5.72f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_11",
                CubeListBuilder.create().texOffs(178, 8).addBox(1.268f, -6.1f, -5.92f, 1f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_12",
                CubeListBuilder.create().texOffs(183, 8).addBox(0.897f, -5.6f, -5.92f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_13",
                CubeListBuilder.create().texOffs(188, 8).addBox(0.329f, -7.1f, -5.44f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_14",
                CubeListBuilder.create().texOffs(197, 8).addBox(-2.688f, -6.1f, -5.42f, 3f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_15",
                CubeListBuilder.create().texOffs(206, 8).addBox(-2.251f, -5.8f, -5.72f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_16",
                CubeListBuilder.create().texOffs(213, 8).addBox(-1.924f, -6.1f, -5.92f, 1f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_17",
                CubeListBuilder.create().texOffs(218, 8).addBox(-2.295f, -5.6f, -5.92f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_18",
                CubeListBuilder.create().texOffs(223, 8).addBox(-2.863f, -7.1f, -5.44f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_19",
                CubeListBuilder.create().texOffs(232, 8).addBox(-1.848f, -3.3f, -5.38f, 4f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_20",
                CubeListBuilder.create().texOffs(243, 8).addBox(-0.628f, -2.5f, -5.93f, 2f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_21",
                CubeListBuilder.create().texOffs(1, 11).addBox(-0.591f, -1.6f, -5.93f, 2f, 1f, 1f),
                PartPose.ZERO);
        PartDefinition back = root.addOrReplaceChild("back",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        back.addOrReplaceChild("back_0",
                CubeListBuilder.create().texOffs(125, 8).addBox(-1f, -12.4f, 1.6f, 2f, 2f, 4f),
                PartPose.ZERO);
        back.addOrReplaceChild("back_1",
                CubeListBuilder.create().texOffs(138, 8).addBox(-1f, -16.4f, 5.2f, 2f, 4f, 3f),
                PartPose.ZERO);
        back.addOrReplaceChild("back_2",
                CubeListBuilder.create().texOffs(149, 8).addBox(-1.2f, -18.8f, 5.6f, 3f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition weapon = root.addOrReplaceChild("weapon",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        PartDefinition weapon_0_w = weapon.addOrReplaceChild("weapon_0_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.8f, -9.6f, -1.6f,
                        0.000000f, -0.000000f, 0.244346f));
                weapon_0_w.addOrReplaceChild("weapon_0",
                        CubeListBuilder.create().texOffs(8, 11).addBox(-0.6f, -9.8f, -1.4f, 2f, 10f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_1_w = weapon.addOrReplaceChild("weapon_1_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.8f, -9.6f, -1.6f,
                        0.000000f, -0.000000f, 0.244346f));
                weapon_1_w.addOrReplaceChild("weapon_1",
                        CubeListBuilder.create().texOffs(17, 11).addBox(-0.3f, -11.8f, -1.6f, 1f, 2f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_2_w = weapon.addOrReplaceChild("weapon_2_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.8f, -9.6f, -1.6f,
                        0.000000f, -0.000000f, 0.244346f));
                weapon_2_w.addOrReplaceChild("weapon_2",
                        CubeListBuilder.create().texOffs(24, 11).addBox(-1.5f, 0.2f, -1f, 3f, 1f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_3_w = weapon.addOrReplaceChild("weapon_3_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.8f, -9.6f, -1.6f,
                        0.000000f, -0.000000f, 0.244346f));
                weapon_3_w.addOrReplaceChild("weapon_3",
                        CubeListBuilder.create().texOffs(35, 11).addBox(-0.45f, 1f, -0.5f, 1f, 3f, 1f),
                        PartPose.ZERO);
        PartDefinition weapon_4_w = weapon.addOrReplaceChild("weapon_4_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.8f, -9.6f, -1.6f,
                        0.000000f, -0.000000f, 0.244346f));
                weapon_4_w.addOrReplaceChild("weapon_4",
                        CubeListBuilder.create().texOffs(40, 11).addBox(-0.3f, 3f, -0.5f, 1f, 3f, 1f),
                        PartPose.ZERO);
    }
    private static void buildLANTU(PartDefinition root) {
        PartDefinition leg_r = root.addOrReplaceChild("leg_r",
                CubeListBuilder.create(),
                PartPose.offset(0.8f, 15.8f, 0f));
        leg_r.addOrReplaceChild("leg_r_0",
                CubeListBuilder.create().texOffs(1, 1).addBox(0f, 4.2f, -2.2f, 3f, 4f, 4f),
                PartPose.ZERO);
        leg_r.addOrReplaceChild("leg_r_1",
                CubeListBuilder.create().texOffs(16, 1).addBox(0f, 0f, -2.2f, 3f, 5f, 4f),
                PartPose.ZERO);
        PartDefinition leg_l = root.addOrReplaceChild("leg_l",
                CubeListBuilder.create(),
                PartPose.offset(-0.6f, 15.8f, 0f));
        leg_l.addOrReplaceChild("leg_l_0",
                CubeListBuilder.create().texOffs(31, 1).addBox(-3f, 4.2f, -2.2f, 3f, 4f, 4f),
                PartPose.ZERO);
        leg_l.addOrReplaceChild("leg_l_1",
                CubeListBuilder.create().texOffs(46, 1).addBox(-3f, 0f, -2.2f, 3f, 5f, 4f),
                PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        body.addOrReplaceChild("body_0",
                CubeListBuilder.create().texOffs(61, 1).addBox(-3.6f, -12.4f, -2.6f, 8f, 5f, 5f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_1",
                CubeListBuilder.create().texOffs(88, 1).addBox(-3.6f, -8.4f, -2.6f, 8f, 1f, 5f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_2",
                CubeListBuilder.create().texOffs(115, 1).addBox(-3f, -17.8f, -2f, 6f, 6f, 4f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_3",
                CubeListBuilder.create().texOffs(136, 1).addBox(-3f, -17.8f, -2.9f, 3f, 6f, 1f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_4",
                CubeListBuilder.create().texOffs(145, 1).addBox(0.4f, -17.8f, -2.9f, 3f, 6f, 1f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_5",
                CubeListBuilder.create().texOffs(154, 1).addBox(-3f, -12.6f, -2.8f, 6f, 2f, 5f),
                PartPose.ZERO);
        PartDefinition arm_r = root.addOrReplaceChild("arm_r",
                CubeListBuilder.create(),
                PartPose.offset(3f, 5.4f, 0f));
        arm_r.addOrReplaceChild("arm_r_0",
                CubeListBuilder.create().texOffs(177, 1).addBox(0f, 0f, -1.6f, 2f, 7f, 3f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_1",
                CubeListBuilder.create().texOffs(188, 1).addBox(0.2f, 6.4f, -1.8f, 2f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition arm_l = root.addOrReplaceChild("arm_l",
                CubeListBuilder.create(),
                PartPose.offset(-2.8f, 5.4f, 0f));
        arm_l.addOrReplaceChild("arm_l_0",
                CubeListBuilder.create().texOffs(199, 1).addBox(-2.2f, 0f, -1.6f, 2f, 7f, 3f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_1",
                CubeListBuilder.create().texOffs(210, 1).addBox(-2f, 6.4f, -1.8f, 2f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create(),
                PartPose.offset(0f, 5.8f, 0f));
        head.addOrReplaceChild("head_0",
                CubeListBuilder.create().texOffs(221, 1).addBox(-4f, -9.0f, -4f, 8f, 9f, 8f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_1",
                CubeListBuilder.create().texOffs(1, 10).addBox(1.1f, -12.2f, -1f, 2f, 6f, 2f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_2",
                CubeListBuilder.create().texOffs(10, 10).addBox(-2.9f, -12.2f, -1f, 2f, 6f, 2f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_3",
                CubeListBuilder.create().texOffs(18, 10).addBox(1.45f, -11.8f, -1.9f, 2f, 5f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_4",
                CubeListBuilder.create().texOffs(23, 10).addBox(-2.55f, -11.8f, -1.9f, 2f, 5f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_5",
                CubeListBuilder.create().texOffs(29, 10).addBox(-4f, -8.4f, -4.2f, 8f, 2f, 2f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_6",
                CubeListBuilder.create().texOffs(50, 10).addBox(-4f, -9.4f, -3f, 8f, 2f, 7f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_7",
                CubeListBuilder.create().texOffs(81, 10).addBox(3.6f, -6.4f, -2f, 1f, 4f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_8",
                CubeListBuilder.create().texOffs(88, 10).addBox(-4.4f, -6.4f, -2f, 1f, 4f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_9",
                CubeListBuilder.create().texOffs(97, 10).addBox(0.48f, -6.0f, -5.22f, 3f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_10",
                CubeListBuilder.create().texOffs(106, 10).addBox(0.921f, -5.7f, -5.52f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_11",
                CubeListBuilder.create().texOffs(113, 10).addBox(1.252f, -6.0f, -5.72f, 1f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_12",
                CubeListBuilder.create().texOffs(118, 10).addBox(0.877f, -5.5f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_13",
                CubeListBuilder.create().texOffs(121, 10).addBox(0.304f, -7.0f, -5.24f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_14",
                CubeListBuilder.create().texOffs(130, 10).addBox(2.845f, -3.5f, -5.24f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_15",
                CubeListBuilder.create().texOffs(135, 10).addBox(-2.685f, -6.0f, -5.22f, 3f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_16",
                CubeListBuilder.create().texOffs(144, 10).addBox(-2.244f, -5.7f, -5.52f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_17",
                CubeListBuilder.create().texOffs(151, 10).addBox(-1.913f, -6.0f, -5.72f, 1f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_18",
                CubeListBuilder.create().texOffs(156, 10).addBox(-2.288f, -5.5f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_19",
                CubeListBuilder.create().texOffs(161, 10).addBox(-2.861f, -7.0f, -5.24f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_20",
                CubeListBuilder.create().texOffs(170, 10).addBox(-3.645f, -3.5f, -5.24f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_21",
                CubeListBuilder.create().texOffs(175, 10).addBox(-1.76f, -2.3f, -5.18f, 4f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_22",
                CubeListBuilder.create().texOffs(186, 10).addBox(-0.598f, -2.5f, -5.73f, 2f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_23",
                CubeListBuilder.create().texOffs(193, 10).addBox(-0.563f, -1.6f, -5.73f, 2f, 1f, 1f),
                PartPose.ZERO);
        PartDefinition weapon = root.addOrReplaceChild("weapon",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        PartDefinition weapon_0_w = weapon.addOrReplaceChild("weapon_0_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.6f, -11.4f, -1.4f,
                        0.000000f, -0.000000f, 0.174533f));
                weapon_0_w.addOrReplaceChild("weapon_0",
                        CubeListBuilder.create().texOffs(199, 10).addBox(-0.6f, -9.8f, -1.4f, 2f, 10f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_1_w = weapon.addOrReplaceChild("weapon_1_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.6f, -11.4f, -1.4f,
                        0.000000f, -0.000000f, 0.174533f));
                weapon_1_w.addOrReplaceChild("weapon_1",
                        CubeListBuilder.create().texOffs(207, 10).addBox(-0.3f, -11.8f, -0.6f, 1f, 2f, 1f),
                        PartPose.ZERO);
        PartDefinition weapon_2_w = weapon.addOrReplaceChild("weapon_2_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.6f, -11.4f, -1.4f,
                        0.000000f, -0.000000f, 0.174533f));
                weapon_2_w.addOrReplaceChild("weapon_2",
                        CubeListBuilder.create().texOffs(212, 10).addBox(-1.5f, 0.2f, -1f, 3f, 1f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_3_w = weapon.addOrReplaceChild("weapon_3_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.6f, -11.4f, -1.4f,
                        0.000000f, -0.000000f, 0.174533f));
                weapon_3_w.addOrReplaceChild("weapon_3",
                        CubeListBuilder.create().texOffs(222, 10).addBox(-0.45f, 1f, -0.5f, 1f, 3f, 1f),
                        PartPose.ZERO);
    }
    private static void buildSHALI(PartDefinition root) {
        PartDefinition leg_r = root.addOrReplaceChild("leg_r",
                CubeListBuilder.create(),
                PartPose.offset(0.6f, 17f, 0f));
        leg_r.addOrReplaceChild("leg_r_0",
                CubeListBuilder.create().texOffs(1, 1).addBox(0f, 4f, -2.4f, 3f, 3f, 4f),
                PartPose.ZERO);
        leg_r.addOrReplaceChild("leg_r_1",
                CubeListBuilder.create().texOffs(16, 1).addBox(0f, 0f, -2.4f, 3f, 4f, 4f),
                PartPose.ZERO);
        PartDefinition leg_l = root.addOrReplaceChild("leg_l",
                CubeListBuilder.create(),
                PartPose.offset(-0.2f, 17f, 0f));
        leg_l.addOrReplaceChild("leg_l_0",
                CubeListBuilder.create().texOffs(31, 1).addBox(-3f, 4f, -2.4f, 3f, 3f, 4f),
                PartPose.ZERO);
        leg_l.addOrReplaceChild("leg_l_1",
                CubeListBuilder.create().texOffs(46, 1).addBox(-3f, 0f, -2.4f, 3f, 4f, 4f),
                PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        body.addOrReplaceChild("body_0",
                CubeListBuilder.create().texOffs(61, 1).addBox(-3.8f, -11.4f, -2.6f, 8f, 5f, 5f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_1",
                CubeListBuilder.create().texOffs(88, 1).addBox(-2.8f, -15.6f, -2.2f, 6f, 5f, 4f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_2",
                CubeListBuilder.create().texOffs(109, 1).addBox(-2.8f, -15.8f, -2.2f, 6f, 1f, 4f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_3",
                CubeListBuilder.create().texOffs(130, 1).addBox(-1.3f, -14.6f, -3f, 3f, 3f, 1f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_4",
                CubeListBuilder.create().texOffs(139, 1).addBox(-3.9f, -11.4f, -3.4f, 8f, 2f, 6f),
                PartPose.ZERO);
        PartDefinition arm_r = root.addOrReplaceChild("arm_r",
                CubeListBuilder.create(),
                PartPose.offset(2.8f, 8.4f, 0f));
        arm_r.addOrReplaceChild("arm_r_0",
                CubeListBuilder.create().texOffs(168, 1).addBox(0f, 0f, -1.8f, 2f, 5f, 3f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_1",
                CubeListBuilder.create().texOffs(179, 1).addBox(0.1f, 4.4f, -2f, 2f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition arm_l = root.addOrReplaceChild("arm_l",
                CubeListBuilder.create(),
                PartPose.offset(-2.5f, 8.4f, 0f));
        arm_l.addOrReplaceChild("arm_l_0",
                CubeListBuilder.create().texOffs(190, 1).addBox(-2.1f, 0f, -1.8f, 2f, 5f, 3f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_1",
                CubeListBuilder.create().texOffs(201, 1).addBox(-2f, 4.4f, -2f, 2f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create(),
                PartPose.offset(0f, 9.0f, 0f));
        head.addOrReplaceChild("head_0",
                CubeListBuilder.create().texOffs(212, 1).addBox(-4f, -8.0f, -4f, 8f, 8f, 8f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_1",
                CubeListBuilder.create().texOffs(1, 9).addBox(1.8f, -11.2f, -0.8f, 3f, 4f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_2",
                CubeListBuilder.create().texOffs(14, 9).addBox(-4.8f, -11.2f, -0.8f, 3f, 4f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_3",
                CubeListBuilder.create().texOffs(27, 9).addBox(2.3f, -10.6f, -1f, 2f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_4",
                CubeListBuilder.create().texOffs(34, 9).addBox(-4.3f, -10.6f, -1f, 2f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_5",
                CubeListBuilder.create().texOffs(40, 9).addBox(-2.4f, -9.6f, -4.6f, 5f, 2f, 2f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_6",
                CubeListBuilder.create().texOffs(90, 9).addBox(0.48f, -5.9f, -5.22f, 3f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_7",
                CubeListBuilder.create().texOffs(99, 9).addBox(0.904f, -5.6f, -5.52f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_8",
                CubeListBuilder.create().texOffs(106, 9).addBox(1.223f, -5.9f, -5.72f, 1f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_9",
                CubeListBuilder.create().texOffs(109, 9).addBox(0.862f, -5.3f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_10",
                CubeListBuilder.create().texOffs(114, 9).addBox(0.31f, -6.7f, -5.24f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_11",
                CubeListBuilder.create().texOffs(123, 9).addBox(2.762f, -3.4f, -5.24f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_12",
                CubeListBuilder.create().texOffs(128, 9).addBox(-2.602f, -5.9f, -5.22f, 3f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_13",
                CubeListBuilder.create().texOffs(137, 9).addBox(-2.177f, -5.6f, -5.52f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_14",
                CubeListBuilder.create().texOffs(144, 9).addBox(-1.859f, -5.9f, -5.72f, 1f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_15",
                CubeListBuilder.create().texOffs(149, 9).addBox(-2.22f, -5.3f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_16",
                CubeListBuilder.create().texOffs(154, 9).addBox(-2.771f, -6.7f, -5.24f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_17",
                CubeListBuilder.create().texOffs(163, 9).addBox(-3.562f, -3.4f, -5.24f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_18",
                CubeListBuilder.create().texOffs(168, 9).addBox(-1.76f, -2.3f, -5.18f, 4f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_19",
                CubeListBuilder.create().texOffs(179, 9).addBox(-0.598f, -2.4f, -5.73f, 2f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_20",
                CubeListBuilder.create().texOffs(186, 9).addBox(-0.563f, -1.6f, -5.73f, 2f, 1f, 1f),
                PartPose.ZERO);
        PartDefinition back = root.addOrReplaceChild("back",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        back.addOrReplaceChild("back_0",
                CubeListBuilder.create().texOffs(54, 9).addBox(-0.6f, -8f, 0.6f, 2f, 2f, 3f),
                PartPose.ZERO);
        back.addOrReplaceChild("back_1",
                CubeListBuilder.create().texOffs(65, 9).addBox(-0.6f, -6.4f, 2.8f, 2f, 4f, 2f),
                PartPose.ZERO);
        back.addOrReplaceChild("back_2",
                CubeListBuilder.create().texOffs(74, 9).addBox(-0.6f, -3.2f, -0.6f, 2f, 2f, 3f),
                PartPose.ZERO);
        back.addOrReplaceChild("back_3",
                CubeListBuilder.create().texOffs(85, 9).addBox(-0.4f, -6f, 5f, 1f, 3f, 1f),
                PartPose.ZERO);
        PartDefinition weapon = root.addOrReplaceChild("weapon",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        PartDefinition weapon_0_w = weapon.addOrReplaceChild("weapon_0_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2f, -9.6f, -1.2f,
                        0.000000f, -0.000000f, -0.139626f));
                weapon_0_w.addOrReplaceChild("weapon_0",
                        CubeListBuilder.create().texOffs(193, 9).addBox(-0.6f, -8.8f, -1.4f, 2f, 9f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_1_w = weapon.addOrReplaceChild("weapon_1_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2f, -9.6f, -1.2f,
                        0.000000f, -0.000000f, -0.139626f));
                weapon_1_w.addOrReplaceChild("weapon_1",
                        CubeListBuilder.create().texOffs(202, 9).addBox(-0.3f, -10.8f, -0.6f, 1f, 2f, 1f),
                        PartPose.ZERO);
        PartDefinition weapon_2_w = weapon.addOrReplaceChild("weapon_2_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2f, -9.6f, -1.2f,
                        0.000000f, -0.000000f, -0.139626f));
                weapon_2_w.addOrReplaceChild("weapon_2",
                        CubeListBuilder.create().texOffs(207, 9).addBox(-1.5f, 0.2f, -1f, 3f, 1f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_3_w = weapon.addOrReplaceChild("weapon_3_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.2f, -9.6f, -1.2f,
                        0.000000f, -0.000000f, -0.139626f));
                weapon_3_w.addOrReplaceChild("weapon_3",
                        CubeListBuilder.create().texOffs(218, 9).addBox(-0.45f, 1f, -0.5f, 1f, 3f, 1f),
                        PartPose.ZERO);
    }
    private static void buildDABEN(PartDefinition root) {
        PartDefinition leg_r = root.addOrReplaceChild("leg_r",
                CubeListBuilder.create(),
                PartPose.offset(1.6f, 15.4f, 0f));
        leg_r.addOrReplaceChild("leg_r_0",
                CubeListBuilder.create().texOffs(1, 1).addBox(0f, 5.6f, -3.4f, 4f, 3f, 6f),
                PartPose.ZERO);
        leg_r.addOrReplaceChild("leg_r_1",
                CubeListBuilder.create().texOffs(20, 1).addBox(0f, 0f, -2.6f, 4f, 6f, 5f),
                PartPose.ZERO);
        PartDefinition leg_l = root.addOrReplaceChild("leg_l",
                CubeListBuilder.create(),
                PartPose.offset(-1.6f, 15.4f, 0f));
        leg_l.addOrReplaceChild("leg_l_0",
                CubeListBuilder.create().texOffs(37, 1).addBox(-4f, 5.6f, -3.4f, 4f, 3f, 6f),
                PartPose.ZERO);
        leg_l.addOrReplaceChild("leg_l_1",
                CubeListBuilder.create().texOffs(58, 1).addBox(-4f, 0f, -2.6f, 4f, 6f, 5f),
                PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        body.addOrReplaceChild("body_0",
                CubeListBuilder.create().texOffs(77, 1).addBox(-6f, -10.2f, -3f, 12f, 2f, 6f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_1",
                CubeListBuilder.create().texOffs(114, 1).addBox(-6f, -20.2f, -3f, 12f, 10f, 6f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_2",
                CubeListBuilder.create().texOffs(151, 1).addBox(-6.1f, -20.2f, -4f, 2f, 10f, 1f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_3",
                CubeListBuilder.create().texOffs(158, 1).addBox(4.7f, -20.2f, -4f, 2f, 10f, 1f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_4",
                CubeListBuilder.create().texOffs(165, 1).addBox(-6f, -20.4f, -3f, 12f, 2f, 6f),
                PartPose.ZERO);
        PartDefinition arm_r = root.addOrReplaceChild("arm_r",
                CubeListBuilder.create(),
                PartPose.offset(6f, 3f, 0f));
        arm_r.addOrReplaceChild("arm_r_0",
                CubeListBuilder.create().texOffs(202, 1).addBox(0f, 0f, -2.6f, 3f, 7f, 5f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_1",
                CubeListBuilder.create().texOffs(219, 1).addBox(0.1f, 9f, -2.8f, 3f, 2f, 5f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_2",
                CubeListBuilder.create().texOffs(236, 1).addBox(0f, 10.4f, -2.2f, 3f, 3f, 4f),
                PartPose.ZERO);
        PartDefinition arm_l = root.addOrReplaceChild("arm_l",
                CubeListBuilder.create(),
                PartPose.offset(-5.9f, 3f, 0f));
        arm_l.addOrReplaceChild("arm_l_0",
                CubeListBuilder.create().texOffs(1, 14).addBox(-3.1f, 0f, -2.6f, 3f, 7f, 5f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_1",
                CubeListBuilder.create().texOffs(18, 14).addBox(-3f, 9f, -2.8f, 3f, 2f, 5f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_2",
                CubeListBuilder.create().texOffs(35, 14).addBox(-3.1f, 10.4f, -2.2f, 3f, 3f, 4f),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create(),
                PartPose.offset(0f, 3.6f, 0f));
        head.addOrReplaceChild("head_0",
                CubeListBuilder.create().texOffs(50, 14).addBox(-4.6f, -9.0f, -4.6f, 10f, 9f, 9f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_1",
                CubeListBuilder.create().texOffs(89, 14).addBox(2.6f, -10.0f, -0.8f, 3f, 2f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_2",
                CubeListBuilder.create().texOffs(100, 14).addBox(-5.2f, -10.0f, -0.8f, 3f, 2f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_3",
                CubeListBuilder.create().texOffs(113, 14).addBox(3.1f, -10.2f, -0.8f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_4",
                CubeListBuilder.create().texOffs(118, 14).addBox(-4.7f, -10.2f, -0.8f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_5",
                CubeListBuilder.create().texOffs(125, 14).addBox(0.552f, -6.1f, -5.62f, 3f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_6",
                CubeListBuilder.create().texOffs(134, 14).addBox(1.054f, -5.9f, -5.92f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_7",
                CubeListBuilder.create().texOffs(139, 14).addBox(1.431f, -6.2f, -6.12f, 1f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_8",
                CubeListBuilder.create().texOffs(142, 14).addBox(1.004f, -5.7f, -6.12f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_9",
                CubeListBuilder.create().texOffs(147, 14).addBox(0.351f, -7.2f, -5.64f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_10",
                CubeListBuilder.create().texOffs(156, 14).addBox(-3.064f, -6.1f, -5.62f, 3f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_11",
                CubeListBuilder.create().texOffs(165, 14).addBox(-2.561f, -5.9f, -5.92f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_12",
                CubeListBuilder.create().texOffs(172, 14).addBox(-2.185f, -6.2f, -6.12f, 1f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_13",
                CubeListBuilder.create().texOffs(177, 14).addBox(-2.612f, -5.7f, -6.12f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_14",
                CubeListBuilder.create().texOffs(182, 14).addBox(-3.265f, -7.2f, -5.64f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_15",
                CubeListBuilder.create().texOffs(191, 14).addBox(-2.024f, -3.3f, -5.58f, 5f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_16",
                CubeListBuilder.create().texOffs(204, 14).addBox(-0.688f, -2.5f, -6.13f, 2f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_17",
                CubeListBuilder.create().texOffs(211, 14).addBox(-0.648f, -1.6f, -6.13f, 2f, 1f, 1f),
                PartPose.ZERO);
        PartDefinition weapon = root.addOrReplaceChild("weapon",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        PartDefinition weapon_0_w = weapon.addOrReplaceChild("weapon_0_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-9.4f, -4f, -0.2f,
                        0.000000f, -0.000000f, 0.209440f));
                weapon_0_w.addOrReplaceChild("weapon_0",
                        CubeListBuilder.create().texOffs(218, 14).addBox(-1f, -25f, -1f, 2f, 27f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_1_w = weapon.addOrReplaceChild("weapon_1_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-9.4f, -4f, -0.2f,
                        0.000000f, -0.000000f, 0.209440f));
                weapon_1_w.addOrReplaceChild("weapon_1",
                        CubeListBuilder.create().texOffs(227, 14).addBox(-1.25f, 0.16f, -1.75f, 3f, 2f, 3f),
                        PartPose.ZERO);
        PartDefinition weapon_2_w = weapon.addOrReplaceChild("weapon_2_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-9.4f, -4f, -0.2f,
                        0.000000f, -0.000000f, 0.209440f));
                weapon_2_w.addOrReplaceChild("weapon_2",
                        CubeListBuilder.create().texOffs(240, 14).addBox(-1.25f, -12.8f, -1.75f, 3f, 2f, 3f),
                        PartPose.ZERO);
        PartDefinition weapon_3_w = weapon.addOrReplaceChild("weapon_3_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-9.4f, -4f, -0.2f,
                        0.000000f, -0.000000f, 0.209440f));
                weapon_3_w.addOrReplaceChild("weapon_3",
                        CubeListBuilder.create().texOffs(1, 20).addBox(-1.25f, -25.76f, -1.75f, 3f, 2f, 3f),
                        PartPose.ZERO);
    }
    private static void buildTIAOTIAO(PartDefinition root) {
        PartDefinition leg_r = root.addOrReplaceChild("leg_r",
                CubeListBuilder.create(),
                PartPose.offset(0.8f, 14.8f, 0f));
        leg_r.addOrReplaceChild("leg_r_0",
                CubeListBuilder.create().texOffs(1, 1).addBox(0f, 6.2f, -2f, 3f, 3f, 4f),
                PartPose.ZERO);
        leg_r.addOrReplaceChild("leg_r_1",
                CubeListBuilder.create().texOffs(16, 1).addBox(0f, 0f, -2f, 3f, 7f, 4f),
                PartPose.ZERO);
        PartDefinition leg_l = root.addOrReplaceChild("leg_l",
                CubeListBuilder.create(),
                PartPose.offset(-0.8f, 14.8f, 0f));
        leg_l.addOrReplaceChild("leg_l_0",
                CubeListBuilder.create().texOffs(31, 1).addBox(-3f, 6.2f, -2f, 3f, 3f, 4f),
                PartPose.ZERO);
        leg_l.addOrReplaceChild("leg_l_1",
                CubeListBuilder.create().texOffs(46, 1).addBox(-3f, 0f, -2f, 3f, 7f, 4f),
                PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        body.addOrReplaceChild("body_0",
                CubeListBuilder.create().texOffs(61, 1).addBox(-3.8f, -16.2f, -2.6f, 8f, 8f, 5f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_1",
                CubeListBuilder.create().texOffs(88, 1).addBox(-2.4f, -16.4f, -3.2f, 5f, 8f, 1f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_2",
                CubeListBuilder.create().texOffs(101, 1).addBox(-3.8f, -15.4f, -3.4f, 8f, 2f, 6f),
                PartPose.ZERO);
        PartDefinition arm_r = root.addOrReplaceChild("arm_r",
                CubeListBuilder.create(),
                PartPose.offset(3.6f, 5.4f, 0f));
        arm_r.addOrReplaceChild("arm_r_0",
                CubeListBuilder.create().texOffs(130, 1).addBox(0f, 0f, -2.4f, 3f, 6f, 4f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_1",
                CubeListBuilder.create().texOffs(143, 1).addBox(0.1f, 5.6f, -1.6f, 3f, 4f, 3f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_2",
                CubeListBuilder.create().texOffs(156, 1).addBox(0f, 8.6f, -1.8f, 3f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition arm_l = root.addOrReplaceChild("arm_l",
                CubeListBuilder.create(),
                PartPose.offset(-3.3f, 5.4f, 0f));
        arm_l.addOrReplaceChild("arm_l_0",
                CubeListBuilder.create().texOffs(167, 1).addBox(-3.1f, 0f, -2.4f, 3f, 6f, 4f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_1",
                CubeListBuilder.create().texOffs(182, 1).addBox(-3f, 5.6f, -1.6f, 3f, 4f, 3f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_2",
                CubeListBuilder.create().texOffs(195, 1).addBox(-3.1f, 8.6f, -1.8f, 3f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create(),
                PartPose.offset(0f, 5.6f, 0f));
        head.addOrReplaceChild("head_0",
                CubeListBuilder.create().texOffs(208, 1).addBox(-4f, -8.0f, -4f, 8f, 8f, 8f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_1",
                CubeListBuilder.create().texOffs(241, 1).addBox(-2.8f, -6.8f, -4.7f, 6f, 6f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_2",
                CubeListBuilder.create().texOffs(1, 10).addBox(3.8f, -7.4f, -1f, 2f, 5f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_3",
                CubeListBuilder.create().texOffs(12, 10).addBox(-5.6f, -7.4f, -1f, 2f, 5f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_4",
                CubeListBuilder.create().texOffs(23, 10).addBox(4.9f, -6.0f, -0.6f, 1f, 3f, 2f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_5",
                CubeListBuilder.create().texOffs(30, 10).addBox(-5.4f, -6.0f, -0.6f, 1f, 3f, 2f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_6",
                CubeListBuilder.create().texOffs(37, 10).addBox(-4.2f, -7.0f, -4.9f, 9f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_7",
                CubeListBuilder.create().texOffs(93, 10).addBox(0.48f, -5.9f, -5.52f, 3f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_8",
                CubeListBuilder.create().texOffs(102, 10).addBox(0.896f, -5.6f, -5.82f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_9",
                CubeListBuilder.create().texOffs(109, 10).addBox(1.208f, -5.8f, -6.02f, 1f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_10",
                CubeListBuilder.create().texOffs(114, 10).addBox(0.854f, -5.3f, -6.02f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_11",
                CubeListBuilder.create().texOffs(119, 10).addBox(0.314f, -6.7f, -5.54f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_12",
                CubeListBuilder.create().texOffs(128, 10).addBox(-2.56f, -5.9f, -5.52f, 3f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_13",
                CubeListBuilder.create().texOffs(137, 10).addBox(-2.144f, -5.6f, -5.82f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_14",
                CubeListBuilder.create().texOffs(144, 10).addBox(-1.832f, -5.8f, -6.02f, 1f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_15",
                CubeListBuilder.create().texOffs(149, 10).addBox(-2.186f, -5.3f, -6.02f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_16",
                CubeListBuilder.create().texOffs(154, 10).addBox(-2.726f, -6.7f, -5.54f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_17",
                CubeListBuilder.create().texOffs(163, 10).addBox(-1.76f, -2.3f, -5.48f, 4f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_18",
                CubeListBuilder.create().texOffs(174, 10).addBox(-0.598f, -2.4f, -6.03f, 2f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_19",
                CubeListBuilder.create().texOffs(181, 10).addBox(-0.563f, -1.6f, -6.03f, 2f, 1f, 1f),
                PartPose.ZERO);
        PartDefinition back = root.addOrReplaceChild("back",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        back.addOrReplaceChild("back_0",
                CubeListBuilder.create().texOffs(58, 10).addBox(-1f, -11.4f, 2f, 2f, 2f, 3f),
                PartPose.ZERO);
        back.addOrReplaceChild("back_1",
                CubeListBuilder.create().texOffs(69, 10).addBox(-1f, -15.2f, 4.6f, 2f, 4f, 3f),
                PartPose.ZERO);
        back.addOrReplaceChild("back_2",
                CubeListBuilder.create().texOffs(80, 10).addBox(-1.2f, -17.6f, 6f, 3f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition weapon = root.addOrReplaceChild("weapon",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        PartDefinition weapon_0_w = weapon.addOrReplaceChild("weapon_0_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.8f, -10f, -1.8f,
                        0.000000f, -0.000000f, -0.279253f));
                weapon_0_w.addOrReplaceChild("weapon_0",
                        CubeListBuilder.create().texOffs(188, 10).addBox(-0.6f, -8.8f, -1.4f, 2f, 9f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_1_w = weapon.addOrReplaceChild("weapon_1_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.8f, -10f, -1.8f,
                        0.000000f, -0.000000f, -0.279253f));
                weapon_1_w.addOrReplaceChild("weapon_1",
                        CubeListBuilder.create().texOffs(197, 10).addBox(-0.3f, -10.8f, -0.6f, 1f, 2f, 1f),
                        PartPose.ZERO);
        PartDefinition weapon_2_w = weapon.addOrReplaceChild("weapon_2_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.8f, -10f, -1.8f,
                        0.000000f, -0.000000f, -0.279253f));
                weapon_2_w.addOrReplaceChild("weapon_2",
                        CubeListBuilder.create().texOffs(202, 10).addBox(-1.5f, 0.2f, -1f, 3f, 1f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_3_w = weapon.addOrReplaceChild("weapon_3_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(5.8f, -10f, -1.8f,
                        0.000000f, -0.000000f, -0.279253f));
                weapon_3_w.addOrReplaceChild("weapon_3",
                        CubeListBuilder.create().texOffs(212, 10).addBox(-0.45f, 1f, -0.5f, 1f, 3f, 1f),
                        PartPose.ZERO);
        PartDefinition weapon_4_w = weapon.addOrReplaceChild("weapon_4_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.8f, -10f, -1.8f,
                        0.000000f, -0.000000f, 0.279253f));
                weapon_4_w.addOrReplaceChild("weapon_4",
                        CubeListBuilder.create().texOffs(216, 10).addBox(-0.6f, -8.8f, -1.4f, 2f, 9f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_5_w = weapon.addOrReplaceChild("weapon_5_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.8f, -10f, -1.8f,
                        0.000000f, -0.000000f, 0.279253f));
                weapon_5_w.addOrReplaceChild("weapon_5",
                        CubeListBuilder.create().texOffs(225, 10).addBox(-0.3f, -10.8f, -0.6f, 1f, 2f, 1f),
                        PartPose.ZERO);
        PartDefinition weapon_6_w = weapon.addOrReplaceChild("weapon_6_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.8f, -10f, -1.8f,
                        0.000000f, -0.000000f, 0.279253f));
                weapon_6_w.addOrReplaceChild("weapon_6",
                        CubeListBuilder.create().texOffs(230, 10).addBox(-1.5f, 0.2f, -1f, 3f, 1f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_7_w = weapon.addOrReplaceChild("weapon_7_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5.8f, -10f, -1.8f,
                        0.000000f, -0.000000f, 0.279253f));
                weapon_7_w.addOrReplaceChild("weapon_7",
                        CubeListBuilder.create().texOffs(240, 10).addBox(-0.45f, 1f, -0.5f, 1f, 3f, 1f),
                        PartPose.ZERO);
    }
    private static void buildDOUDOU(PartDefinition root) {
        PartDefinition leg_r = root.addOrReplaceChild("leg_r",
                CubeListBuilder.create(),
                PartPose.offset(0.8f, 16.4f, 0f));
        leg_r.addOrReplaceChild("leg_r_0",
                CubeListBuilder.create().texOffs(1, 1).addBox(0f, 4.6f, -2f, 3f, 3f, 4f),
                PartPose.ZERO);
        leg_r.addOrReplaceChild("leg_r_1",
                CubeListBuilder.create().texOffs(16, 1).addBox(0f, 0f, -2f, 3f, 5f, 4f),
                PartPose.ZERO);
        PartDefinition leg_l = root.addOrReplaceChild("leg_l",
                CubeListBuilder.create(),
                PartPose.offset(-0.8f, 16.4f, 0f));
        leg_l.addOrReplaceChild("leg_l_0",
                CubeListBuilder.create().texOffs(31, 1).addBox(-3f, 4.6f, -2f, 3f, 3f, 4f),
                PartPose.ZERO);
        leg_l.addOrReplaceChild("leg_l_1",
                CubeListBuilder.create().texOffs(46, 1).addBox(-3f, 0f, -2f, 3f, 5f, 4f),
                PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        body.addOrReplaceChild("body_0",
                CubeListBuilder.create().texOffs(61, 1).addBox(-4f, -14.8f, -2.4f, 8f, 8f, 5f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_1",
                CubeListBuilder.create().texOffs(88, 1).addBox(-4f, -14.8f, -3.3f, 2f, 8f, 1f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_2",
                CubeListBuilder.create().texOffs(95, 1).addBox(2.8f, -14.8f, -3.3f, 2f, 8f, 1f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_3",
                CubeListBuilder.create().texOffs(102, 1).addBox(-4f, -10f, -3.2f, 8f, 2f, 6f),
                PartPose.ZERO);
        PartDefinition arm_r = root.addOrReplaceChild("arm_r",
                CubeListBuilder.create(),
                PartPose.offset(4.2f, 7.4f, 0f));
        arm_r.addOrReplaceChild("arm_r_0",
                CubeListBuilder.create().texOffs(131, 1).addBox(0f, 0f, -2.2f, 3f, 6f, 4f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_1",
                CubeListBuilder.create().texOffs(146, 1).addBox(0.1f, 5.4f, -1.4f, 3f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition arm_l = root.addOrReplaceChild("arm_l",
                CubeListBuilder.create(),
                PartPose.offset(-3.5f, 7.4f, 0f));
        arm_l.addOrReplaceChild("arm_l_0",
                CubeListBuilder.create().texOffs(159, 1).addBox(-3.1f, 0f, -2.2f, 3f, 6f, 4f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_1",
                CubeListBuilder.create().texOffs(174, 1).addBox(-3f, 5.4f, -1.4f, 3f, 3f, 3f),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create(),
                PartPose.offset(0f, 8.4f, 0f));
        head.addOrReplaceChild("head_0",
                CubeListBuilder.create().texOffs(187, 1).addBox(-4f, -8.0f, -4f, 8f, 8f, 8f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_1",
                CubeListBuilder.create().texOffs(220, 1).addBox(3.2f, -7.0f, -1f, 2f, 4f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_2",
                CubeListBuilder.create().texOffs(231, 1).addBox(-5f, -7.0f, -1f, 2f, 4f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_3",
                CubeListBuilder.create().texOffs(1, 14).addBox(-4.4f, -9.8f, -4.8f, 9f, 3f, 9f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_4",
                CubeListBuilder.create().texOffs(38, 14).addBox(-4.5f, -7.5f, -4.7f, 9f, 1f, 9f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_5",
                CubeListBuilder.create().texOffs(75, 14).addBox(-1.6f, -11.0f, -2.4f, 4f, 2f, 4f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_6",
                CubeListBuilder.create().texOffs(92, 14).addBox(0.48f, -5.8f, -5.22f, 2f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_7",
                CubeListBuilder.create().texOffs(99, 14).addBox(0.879f, -5.5f, -5.52f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_8",
                CubeListBuilder.create().texOffs(106, 14).addBox(1.179f, -4.7f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_9",
                CubeListBuilder.create().texOffs(111, 14).addBox(0.839f, -5.2f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_10",
                CubeListBuilder.create().texOffs(116, 14).addBox(0.32f, -6.4f, -5.24f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_11",
                CubeListBuilder.create().texOffs(125, 14).addBox(-2.477f, -5.8f, -5.22f, 2f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_12",
                CubeListBuilder.create().texOffs(132, 14).addBox(-2.077f, -5.5f, -5.52f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_13",
                CubeListBuilder.create().texOffs(139, 14).addBox(-1.778f, -4.7f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_14",
                CubeListBuilder.create().texOffs(144, 14).addBox(-2.117f, -5.2f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_15",
                CubeListBuilder.create().texOffs(149, 14).addBox(-2.637f, -6.4f, -5.24f, 3f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_16",
                CubeListBuilder.create().texOffs(158, 14).addBox(-1.76f, -2.3f, -5.18f, 4f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_17",
                CubeListBuilder.create().texOffs(169, 14).addBox(-0.598f, -2.4f, -5.73f, 2f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_18",
                CubeListBuilder.create().texOffs(176, 14).addBox(-0.563f, -1.6f, -5.73f, 2f, 1f, 1f),
                PartPose.ZERO);
        PartDefinition weapon = root.addOrReplaceChild("weapon",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        PartDefinition weapon_0_w = weapon.addOrReplaceChild("weapon_0_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(2f, -12f, 3f,
                        0.000000f, -0.000000f, 0.139626f));
                weapon_0_w.addOrReplaceChild("weapon_0",
                        CubeListBuilder.create().texOffs(183, 14).addBox(-0.6f, -6f, -1.6f, 2f, 10f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_1_w = weapon.addOrReplaceChild("weapon_1_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6.4f, -12f, -0.2f,
                        0.000000f, -0.000000f, -0.139626f));
                weapon_1_w.addOrReplaceChild("weapon_1",
                        CubeListBuilder.create().texOffs(192, 14).addBox(-0.6f, -8.6f, -2f, 2f, 18f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_2_w = weapon.addOrReplaceChild("weapon_2_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(-6.4f, -12f, -0.2f,
                        0.000000f, -0.000000f, -0.139626f));
                weapon_2_w.addOrReplaceChild("weapon_2",
                        CubeListBuilder.create().texOffs(201, 14).addBox(-1f, -12.2f, -2.6f, 3f, 4f, 3f),
                        PartPose.ZERO);
    }
    private static void buildDADA(PartDefinition root) {
        PartDefinition leg_r = root.addOrReplaceChild("leg_r",
                CubeListBuilder.create(),
                PartPose.offset(0.8f, 16.6f, 0f));
        leg_r.addOrReplaceChild("leg_r_0",
                CubeListBuilder.create().texOffs(1, 1).addBox(0f, 4.4f, -2f, 3f, 3f, 4f),
                PartPose.ZERO);
        leg_r.addOrReplaceChild("leg_r_1",
                CubeListBuilder.create().texOffs(16, 1).addBox(0f, 0f, -2f, 3f, 5f, 4f),
                PartPose.ZERO);
        PartDefinition leg_l = root.addOrReplaceChild("leg_l",
                CubeListBuilder.create(),
                PartPose.offset(-0.8f, 16.6f, 0f));
        leg_l.addOrReplaceChild("leg_l_0",
                CubeListBuilder.create().texOffs(31, 1).addBox(-3f, 4.4f, -2f, 3f, 3f, 4f),
                PartPose.ZERO);
        leg_l.addOrReplaceChild("leg_l_1",
                CubeListBuilder.create().texOffs(46, 1).addBox(-3f, 0f, -2f, 3f, 5f, 4f),
                PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        body.addOrReplaceChild("body_0",
                CubeListBuilder.create().texOffs(61, 1).addBox(-4.4f, -15.2f, -3.4f, 9f, 8f, 6f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_1",
                CubeListBuilder.create().texOffs(92, 1).addBox(-1.8f, -14.4f, -3.4f, 4f, 7f, 1f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_2",
                CubeListBuilder.create().texOffs(103, 1).addBox(-3.6f, -17.6f, -2.8f, 8f, 3f, 5f),
                PartPose.ZERO);
        body.addOrReplaceChild("body_3",
                CubeListBuilder.create().texOffs(130, 1).addBox(-4.4f, -10.2f, -3.2f, 9f, 2f, 6f),
                PartPose.ZERO);
        PartDefinition arm_r = root.addOrReplaceChild("arm_r",
                CubeListBuilder.create(),
                PartPose.offset(4.4f, 6.8f, 0f));
        arm_r.addOrReplaceChild("arm_r_0",
                CubeListBuilder.create().texOffs(161, 1).addBox(0f, 0f, -2.2f, 3f, 6f, 4f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_1",
                CubeListBuilder.create().texOffs(176, 1).addBox(0f, 4.6f, -2.2f, 3f, 2f, 4f),
                PartPose.ZERO);
        arm_r.addOrReplaceChild("arm_r_2",
                CubeListBuilder.create().texOffs(191, 1).addBox(0.1f, 5.8f, -2.4f, 3f, 3f, 4f),
                PartPose.ZERO);
        PartDefinition arm_l = root.addOrReplaceChild("arm_l",
                CubeListBuilder.create(),
                PartPose.offset(-3.9f, 6.8f, 0f));
        arm_l.addOrReplaceChild("arm_l_0",
                CubeListBuilder.create().texOffs(206, 1).addBox(-3.1f, 0f, -2.2f, 3f, 6f, 4f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_1",
                CubeListBuilder.create().texOffs(221, 1).addBox(-3.1f, 4.6f, -2.2f, 3f, 2f, 4f),
                PartPose.ZERO);
        arm_l.addOrReplaceChild("arm_l_2",
                CubeListBuilder.create().texOffs(236, 1).addBox(-3f, 5.8f, -2.4f, 3f, 3f, 4f),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create(),
                PartPose.offset(0f, 7.2f, 0f));
        head.addOrReplaceChild("head_0",
                CubeListBuilder.create().texOffs(1, 18).addBox(-4f, -8.0f, -4f, 8f, 8f, 8f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_1",
                CubeListBuilder.create().texOffs(34, 18).addBox(2.4f, -6.8f, -4.9f, 2f, 4f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_2",
                CubeListBuilder.create().texOffs(41, 18).addBox(-3.9f, -6.8f, -4.9f, 2f, 4f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_3",
                CubeListBuilder.create().texOffs(48, 18).addBox(2.4f, -9.6f, -0.6f, 3f, 2f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_4",
                CubeListBuilder.create().texOffs(61, 18).addBox(-5.2f, -9.6f, -0.6f, 3f, 2f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_5",
                CubeListBuilder.create().texOffs(74, 18).addBox(-4.2f, -11.0f, -4.8f, 9f, 3f, 9f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_6",
                CubeListBuilder.create().texOffs(111, 18).addBox(-4.3f, -8.7f, -4.7f, 9f, 1f, 9f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_7",
                CubeListBuilder.create().texOffs(148, 18).addBox(-4.6f, -8.3f, -5.9f, 10f, 1f, 2f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_8",
                CubeListBuilder.create().texOffs(173, 18).addBox(-1.2f, -13.2f, -1.8f, 3f, 3f, 3f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_9",
                CubeListBuilder.create().texOffs(186, 18).addBox(-0.6f, -6.8f, -5.3f, 2f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_10",
                CubeListBuilder.create().texOffs(193, 18).addBox(0.48f, -5.9f, -5.22f, 2f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_11",
                CubeListBuilder.create().texOffs(200, 18).addBox(0.871f, -5.5f, -5.52f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_12",
                CubeListBuilder.create().texOffs(205, 18).addBox(1.164f, -4.8f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_13",
                CubeListBuilder.create().texOffs(210, 18).addBox(0.832f, -5.2f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_14",
                CubeListBuilder.create().texOffs(215, 18).addBox(2.595f, -3.4f, -5.24f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_15",
                CubeListBuilder.create().texOffs(220, 18).addBox(-2.435f, -5.9f, -5.22f, 2f, 3f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_16",
                CubeListBuilder.create().texOffs(227, 18).addBox(-2.044f, -5.5f, -5.52f, 2f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_17",
                CubeListBuilder.create().texOffs(234, 18).addBox(-1.751f, -4.8f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_18",
                CubeListBuilder.create().texOffs(239, 18).addBox(-2.083f, -5.2f, -5.72f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_19",
                CubeListBuilder.create().texOffs(244, 18).addBox(-3.395f, -3.4f, -5.24f, 1f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_20",
                CubeListBuilder.create().texOffs(1, 22).addBox(-1.76f, -2.3f, -5.18f, 4f, 2f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_21",
                CubeListBuilder.create().texOffs(12, 22).addBox(-0.598f, -2.4f, -5.73f, 2f, 1f, 1f),
                PartPose.ZERO);
        head.addOrReplaceChild("head_22",
                CubeListBuilder.create().texOffs(19, 22).addBox(-0.563f, -1.6f, -5.73f, 2f, 1f, 1f),
                PartPose.ZERO);
        PartDefinition weapon = root.addOrReplaceChild("weapon",
                CubeListBuilder.create(),
                PartPose.offset(0f, 24f, 0f));
        PartDefinition weapon_0_w = weapon.addOrReplaceChild("weapon_0_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(7.8f, -11f, 1.4f,
                        0.000000f, -0.000000f, -0.174533f));
                weapon_0_w.addOrReplaceChild("weapon_0",
                        CubeListBuilder.create().texOffs(26, 22).addBox(-0.6f, -8.8f, -1.4f, 2f, 9f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_1_w = weapon.addOrReplaceChild("weapon_1_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(7.8f, -11f, 1.4f,
                        0.000000f, -0.000000f, -0.174533f));
                weapon_1_w.addOrReplaceChild("weapon_1",
                        CubeListBuilder.create().texOffs(33, 22).addBox(-0.3f, -10.8f, -0.6f, 1f, 2f, 1f),
                        PartPose.ZERO);
        PartDefinition weapon_2_w = weapon.addOrReplaceChild("weapon_2_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(7.8f, -11f, 1.4f,
                        0.000000f, -0.000000f, -0.174533f));
                weapon_2_w.addOrReplaceChild("weapon_2",
                        CubeListBuilder.create().texOffs(38, 22).addBox(-1.5f, 0.2f, -1f, 4f, 1f, 2f),
                        PartPose.ZERO);
        PartDefinition weapon_3_w = weapon.addOrReplaceChild("weapon_3_w",
                CubeListBuilder.create(),
                PartPose.offsetAndRotation(7.8f, -11f, 1.4f,
                        0.000000f, -0.000000f, -0.174533f));
                weapon_3_w.addOrReplaceChild("weapon_3",
                        CubeListBuilder.create().texOffs(51, 22).addBox(-0.45f, 1f, -0.5f, 1f, 3f, 1f),
                        PartPose.ZERO);
    }
}
