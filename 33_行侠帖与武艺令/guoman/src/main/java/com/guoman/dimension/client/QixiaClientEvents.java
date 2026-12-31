package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntities;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import com.guoman.dimension.volumes.qixia.mount.QixiaQilinSystem;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * 卷二客户端装配：一层模型 + 七种渲染器。
 *
 * <p>只有一张模型层：小怪、黑心虎、玉麒麟共用 {@link QixiaBeastModel}，
 * 差别全在渲染器的缩放与贴图。这样新增一个敌人不需要碰客户端代码，
 * 只要在 {@code QixiaFoeVariant} 里加一行，再补一张贴图。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaClientEvents {

    public static final ModelLayerLocation BEAST_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_beast"), "main");

    /** 七侠模型层：一个身份一层，每层是自己的一套几何（v4 的 .bbmodel 转出）。 */
    public static ModelLayerLocation heroLayer(QixiaIdentity identity) {
        return new ModelLayerLocation(
                ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "qixia_hero_" + identity.id()), "main");
    }

    private QixiaClientEvents() {
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BEAST_LAYER, QixiaBeastModel::createBodyLayer);
        event.registerLayerDefinition(QixiaDummyRenderer.LAYER, QixiaDummyRenderer.DummyModel::createLayer);
        for (QixiaIdentity identity : QixiaIdentity.values()) {
            event.registerLayerDefinition(heroLayer(identity), () -> QixiaHeroModels.layer(identity));
        }
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(com.guoman.dimension.volumes.qixia.Showpiece.BE.get(),ctx->new ShowpieceRenderer());
        for (QixiaFoeVariant variant : QixiaFoeVariant.values()) {
            if (variant.rig() != null) {
                // v12：GPT 版骨骼模型（猪无戒 / 牛旋风 / 黑小虎 / 巨蟒 / 七彩蜘蛛）
                event.registerEntityRenderer(QixiaFoeEntities.type(variant),
                        context -> new com.guoman.dimension.client.rig.RigRenderer(context,
                                com.guoman.dimension.client.rig.RigProfiles.of(variant.rig()),
                                com.guoman.dimension.client.rig.RigProfiles.texture(variant.tex()), variant.tex()));
                continue;
            }
            event.registerEntityRenderer(QixiaFoeEntities.type(variant),
                    context -> new QixiaBeastRenderer<>(context, 0.5F, variant.scale(),
                            entity -> texture("qixia_" + variant.id())));
        }
        event.registerEntityRenderer(HeartTigerEntities.type(),
                com.guoman.dimension.client.rig.HeartTigerRenderer::new);
        event.registerEntityRenderer(QixiaQilinSystem.TYPE.get(),
                context -> new com.guoman.dimension.client.rig.RigRenderer(context,
                        com.guoman.dimension.client.rig.RigProfiles.of("qi_lin"),
                        com.guoman.dimension.client.rig.RigProfiles.texture("qi_lin")));
        event.registerEntityRenderer(com.guoman.dimension.volumes.qixia.prologue.EndVisitor.TYPE.get(),
                com.guoman.dimension.client.rig.Endfall::new);
        event.registerEntityRenderer(com.guoman.dimension.volumes.qixia.npc.QixiaElder.TYPE.get(),
                context -> new com.guoman.dimension.client.rig.RigRenderer(context,
                        com.guoman.dimension.client.rig.RigProfiles.of("bai_mao"),
                        com.guoman.dimension.client.rig.RigProfiles.texture("bai_mao")));
        event.registerEntityRenderer(com.guoman.dimension.volumes.qixia.mist.QixiaMistSystem.TYPE.get(),
                QixiaMistRenderer::new);
        // v16.19：练功木桩（自建几何 + 木纹皮）
        event.registerEntityRenderer(com.guoman.dimension.volumes.qixia.QixiaTrainingDummy.TYPE.get(),
                QixiaDummyRenderer::new);
        for (QixiaIdentity identity : QixiaIdentity.values()) {
            // v16.50：GPT 版那几副精细骨骼（虹猫 169 元素 / 大奔 86 / 跳跳·莎莉各一副）进来后，
            // 有 rig 的走骨骼渲染，蓝兔、逗逗、达达还是手写几何
            if (com.guoman.dimension.client.rig.RigProfiles.of(identity.id()) != null) {
                String rig = identity.id();
                event.registerEntityRenderer(QixiaHeroEntities.type(identity),
                        context -> new com.guoman.dimension.client.rig.RigRenderer(context,
                                com.guoman.dimension.client.rig.RigProfiles.of(rig),
                                com.guoman.dimension.client.rig.RigProfiles.texture(rig)));
                continue;
            }
            event.registerEntityRenderer(QixiaHeroEntities.type(identity),
                    context -> new QixiaHeroRenderer(context, identity));
        }
        // 剑气是"纯粒子"实体：必须占一个渲染器，否则残留剑气会把客户端渲染线程打崩
        event.registerEntityRenderer(com.guoman.dimension.volumes.qixia.QixiaSwordBolt.SWORD_BOLT.get(),
                QixiaBoltRenderer::new);
        // v16.59：专兵抛射物（箭 / 霹雳雷 / 飞刀）——按手里的物品画，箭就是箭、雷就是雷
        event.registerEntityRenderer(com.guoman.dimension.volumes.qixia.boss.QixiaFoeBolt.TYPE.get(),
                com.guoman.dimension.client.rig.BowBoltRenderer::new);
        GuomanMod.LOGGER.info("[七侠] 5 类敌人 + 黑心虎 + 玉麒麟 + 竹雾 + 七侠本体 + 剑气 渲染器已注册");
    }

    /**
     * 背剑（v16.4）：给玩家渲染器补一层 {@link QixiaSheathedSwordLayer}。
     *
     * <p>两种皮肤模型（default / slim）各有一份渲染器，都要挂；这个事件在渲染器注册完之后、
     * 进游戏之前触发，挂上去就是全存档生效，不需要任何实体自己声明。
     */
    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (net.minecraft.client.resources.PlayerSkin.Model skin : event.getSkins()) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new QixiaSheathedSwordLayer(renderer));
            }
        }
        GuomanMod.LOGGER.info("[七侠] 背剑渲染层已挂到玩家模型（{} 种皮肤）", event.getSkins().size());
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "textures/entity/qixia/" + name + ".png");
    }
}
