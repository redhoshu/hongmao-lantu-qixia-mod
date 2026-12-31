package com.guoman.dimension.client.rig;

import com.guoman.dimension.GuomanMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 带骨骼动画的角色渲染器（v12）。
 *
 * <p>与 {@code GuobaoMechaRenderer} 的分工：那台机甲是"摆件"，钉子一样钉在方块上晃两下；
 * 这里的八个角色要走路、要挥击、要挨打倒地，所以走 {@link RigModel} 的骨头树 + {@link RigState} 的状态机。
 *
 * <p>朝向沿用 ysm 引擎那套：geo 的 -Z 是正面，模型绕 Y 转 {@code 180 - yaw}。
 * 缩放按"模型单位高 / 实体碰撞箱高"现算，所以换体型不用改代码。
 */
public class RigRenderer extends EntityRenderer<Mob> {

    /** 自检时无视光照，不然夜里截图一片黑什么也看不出来。 */
    private static final boolean DEBUG_BRIGHT = "1".equals(System.getenv("GUOMAN_RIG_PROBE"));

    private final RigProfile profile;
    private final ResourceLocation rigId;
    private final ResourceLocation texture;
    private final Map<Mob, RigState> states =
            Collections.synchronizedMap(new WeakHashMap<>());

    private final RigEquipment equipment;
    private final RigMesh mesh = new RigMesh();
    private static final ResourceLocation EMBER=ResourceLocation.fromNamespaceAndPath("guoman","textures/huowu/echo.png");
    private static final ResourceLocation RIM=ResourceLocation.fromNamespaceAndPath("guoman","textures/huowu/ink_rim.png");
    private Mob renderEntity;
    private MultiBufferSource renderBuffer;
    private float unitToBlock = 1.0F / 16.0F;

    public RigRenderer(EntityRendererProvider.Context context, RigProfile profile, String texturePath) {
        this(context, profile, texturePath, profile.rig());
    }

    /** Faction troops share the animation profile but have their own model and UV layout. */
    public RigRenderer(EntityRendererProvider.Context context, RigProfile profile, String texturePath, String geometry) {
        super(context);
        this.profile = profile;
        this.equipment = new RigEquipment(context,profile.rig());
        this.rigId = ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "rig/" + geometry + ".json");
        this.texture = ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, texturePath);
        this.shadowRadius = 0.6F;
        this.shadowStrength = 0.8F;
    }

    @Override
    public ResourceLocation getTextureLocation(Mob entity) {
        return texture;
    }

    @Override
    public void render(Mob entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        if(SevenStage.current(entity)==null && FireTheatre.current(entity)==null && UmbrellaPlay.action(entity)==null)super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        RigModel model = RigModel.get(rigId);
        if (DEBUG_BRIGHT) {
            String k = "call:" + entity.getType().toShortString();
            if (DEBUG_SEEN.add(k)) {
                GuomanMod.LOGGER.info("[七侠] 骨骼自检：render 被调用 {} 模型={} 光照={}",
                        k, model == null ? "NULL" : "ok", packedLight);
            }
        }
        if (model == null) {
            return;
        }
        RigState state = states.get(entity);
        if (state == null) {
            state = new RigState(model);
            states.put(entity, state);
        }
        boolean topple = state.update(model, profile, entity, partialTick);
        if (DEBUG_BRIGHT) {
            packedLight = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
        }

        float scale = entity instanceof com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity && equipment.hasPins()
                ? entity.getBbHeight()*16f/model.height() : profile.targetHeight() > 0.0F
                ? profile.targetHeight() * 16.0F / model.height()
                : entity.getBbHeight() * 0.97F * 16.0F / model.height();
        if (DEBUG_BRIGHT) {
            debugOnce(model, entity, scale);
        }

        equipment.anchor(poseStack);
        poseStack.pushPose();
        // 模型正面朝 -Z（鼻子、眼睛、脸皮都在 -Z 一侧，跟原版人形一致），
        // 所以要用原版那套 180-yaw，写 -yaw 会整只生物背对玩家。
        // 背包/图鉴渲染器传入的 entityYaw 固定为 0，实际身体角度来自实体。
        float bodyYaw=FirePose.bodyYaw(entity,partialTick);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        unitToBlock = scale / 16.0F;
        poseStack.scale(unitToBlock, unitToBlock, unitToBlock);
        // The two figures were authored together around X=-16 and X=16.
        // Recenter the whole hierarchy, including palms, around the entity's feet.
        float originX=switch(profile.rig()){case "shali"->-16f;case "tiaotiao"->16f;default->0f;};
        if (topple) {
            // 没有倒地动画的角色（黑心虎、牛旋风）用整体前倾兜底，总比站着死强
            float t = Math.min(1.0F, entity.deathTime / 12.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-84.0F * t));
        } else if (entity.hurtTime > 0) {
            // 挨打时整个人往后一顿：局部 +X 一转，头顶朝 +Z（模型脸朝 -Z，+Z 就是背后）
            // 曲线起手快、回中慢，7 度够用，再多就会跟 hurt 动作打架
            float u = (10.0F - entity.hurtTime) / 10.0F;
            float recoil = (float) Math.sin(Math.PI * u) * 7.0F;
            poseStack.mulPose(Axis.XP.rotationDegrees(recoil));
        }

        int r = 255;
        int g = 255;
        int b = 255;
        if (entity.hurtTime > 0 && !entity.isDeadOrDying()) {
            r = 255;
            g = 110;
            b = 110;
        }
        int overlay = entity.hurtTime > 0 ? OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(true))
                : OverlayTexture.NO_OVERLAY;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        this.renderEntity = entity;
        this.renderBuffer = buffer;
        RigPose pose = state.pose();
        CastPreview.apply(entity,model,pose);
        equipment.begin(entity,model,pose,state,partialTick,unitToBlock,
                CastPreview.posed(entity)?CastPreview.drawing(entity):state.attacking(),
                CastPreview.phase(entity,model,state.propPhase(model,profile,entity,partialTick)));
        var cue=equipment.cue();
        if(profile.rig().equals("bai_mao"))WhiteGarb.move(model,pose,cue,entity.tickCount+partialTick);
        boolean circle=cue!=null && !cue.theatre() && cue.role()==FirePose.CAT && cue.f()>=940 && cue.f()<1110;
        if(circle)poseStack.pushPose();
        equipment.step(poseStack,model.height());
        if(cue!=null && !cue.theatre()){
            float power=cue.role()==FirePose.CAT?
                    Math.max(FirePose.pulse(cue.f(),552,578,1100,1370),FirePose.pulse(cue.f(),1470,1520,2294,2348)):
                    FirePose.pulse(cue.f(),1884,1902,2250,2286);
            int glow=Math.round(power*12);
            packedLight=net.minecraft.client.renderer.LightTexture.pack(
                    Math.max(glow,net.minecraft.client.renderer.LightTexture.block(packedLight)),
                    net.minecraft.client.renderer.LightTexture.sky(packedLight));
        }
        if(!equipment.schoolPose() || com.guoman.dimension.client.chord.GatherView.resistance(entity,partialTick)>0)
            StageDance.adjust(entity,partialTick,poseStack,model,pose,profile.rig());
        // Resolve after the preview/animation layers so an idle emote never bleeds into a duel.
        mesh.portrait = Mood.animate(entity, model, pose, state, partialTick);
        poseStack.translate(-originX,-model.foot(),0f);
        if(cue!=null && cue.theatre() && cue.role()==FirePose.CAT)
            WhiteCrescent.hands(model,pose,poseStack.last().pose(),cue.f());
        RigModel.Bone[] bones = model.bones();
        // 两遍走：先铺完所有皮肤几何，再补手上的物品。
        // 物品渲染会切 RenderType、把当前顶点缓冲 flush 掉，混在一起写就会 "Not building!"。
        for (int pass = 0, count=equipment.active(entity)?2:1; pass < count; pass++) {
            for (int i = 0; i < bones.length; i++) {
                if (bones[i].parent < 0) {
                    drawBone(model, i, poseStack, vc, packedLight, overlay, pose, r, g, b, pass == 1);
                }
            }
        }
        var art=equipment.art();
        // A modest fill on the visible skin keeps brows and pupils legible in low reverse
        // angles. No second hand or item pass, and no world-lighting change in a fight.
        if(art!=null && art.stage() && SevenStage.inLens()){
            float cel=art.key().f();
            int fill=cel>=254 && cel<277 ? 137 : 71;
            var keyLight=buffer.getBuffer(RenderType.entityTranslucentEmissive(texture));
            mesh.skinAlpha=fill;
            try{
                for(int i=0;i<bones.length;i++)if(bones[i].parent<0)
                    drawBone(model,i,poseStack,keyLight,15728880,OverlayTexture.NO_OVERLAY,pose,r,g,b,false);
            }finally{mesh.skinAlpha=255;}
        }
        if(art!=null && (!art.stage()||SevenStage.solo()==null||SevenStage.solo().equals("aura")) && (art.stage() || Minecraft.getInstance().player!=null&&entity.distanceToSqr(Minecraft.getInstance().player)<100)){
            var sample=art.key();
            float power=0;
            for(var layer:sample.track().layers())if(layer.shape().equals("aura"))
                power=Math.max(power,layer.strength(sample.f()));
            if(power>.055f&&com.guoman.dimension.client.fx.BladeLight.quality()>0){
                var rim=buffer.getBuffer(RenderType.entityTranslucentEmissive(RIM));
                int hue=sample.track().palette()[0];
                // Expand in screen axes behind the skin. Internal seams are depth occluded.
                mesh.skinAlpha=Math.round(238*power);
                try{
                    var face=new org.joml.Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix()).invert();
                    for(int n=0;n<4;n++){
                        poseStack.pushPose();
                        float radius=.011f+.015f*power;
                        var offset=face.transformDirection(n<2?(n==0?radius:-radius):0,
                            n<2?0:(n==2?radius:-radius),-.037f,new org.joml.Vector3f());
                        poseStack.last().pose().translateLocal(offset.x,offset.y,offset.z);
                        for(int i=0;i<bones.length;i++)if(bones[i].parent<0)
                            drawBone(model,i,poseStack,rim,15728880,OverlayTexture.NO_OVERLAY,pose,
                                (hue>>16)&255,(hue>>8)&255,hue&255,false);
                        poseStack.popPose();
                    }
                }finally{mesh.skinAlpha=255;}
            }
        }
        if(circle){
            poseStack.popPose();
            float f=cue.f(), power=FirePose.doubles(f);
            if(power>.02f){
                // A tilted circle relative to the fighter. Four translucent skins, no gear,
                // new hitboxes, replicated combat callbacks or secondary emitters.
                poseStack.pushPose();
                poseStack.translate(0,model.height()*.5f,0);
                poseStack.mulPose(Axis.YP.rotation(FirePose.ORBIT_Y));
                poseStack.mulPose(Axis.XP.rotation(FirePose.ORBIT_X));
                var image=equipment.reflection(model,f);
                var ghost=buffer.getBuffer(RenderType.entityTranslucent(EMBER));
                try{
                    float radius=FirePose.distance(f)/unitToBlock;
                    for(int k=0;k<4;k++){
                        float angle=FirePose.orbit(f)+k*1.57079633f;
                        poseStack.pushPose();
                        poseStack.mulPose(Axis.ZP.rotation(angle));
                        poseStack.translate(radius,0,0);
                        poseStack.mulPose(Axis.ZP.rotationDegrees(-86f));
                        poseStack.mulPose(Axis.XP.rotationDegrees(31+10*(float)Math.sin(f*.42)));
                        poseStack.mulPose(Axis.YP.rotationDegrees(153+21*(float)Math.sin(FirePose.orbit(f)*2)));
                        float size=.66f*(.69f+.31f*power);
                        poseStack.scale(size,size,size);
                        poseStack.translate(-originX,-model.foot()-.5f*model.height(),0);
                        mesh.skinAlpha=Math.round(235*power);
                        for(int i=0;i<bones.length;i++)if(bones[i].parent<0)
                            drawBone(model,i,poseStack,ghost,15728880,OverlayTexture.NO_OVERLAY,image,255,255,255,false);
                        poseStack.popPose();
                    }
                }finally{mesh.skinAlpha=255;poseStack.popPose();}
            }
        }else if(!FireTheatre.inTake() && cue!=null && (!cue.theatre()||!FireTheatre.libraryMode())
                && cue.role()==FirePose.CAT && FirePose.echo(cue.f())>.02f){
            // Only replay the skin. The real weapon, hand sockets and light trail are single-pass.
            int count=cue.f()<1110?4:cue.f()<2010?2:4;
            float strength=FirePose.echo(cue.f()), phase=cue.f()*.125f;
            var ghost=buffer.getBuffer(RenderType.entityTranslucent(texture));
            try{
                for(int k=0;k<count;k++){
                    float sign=k%2==0?1:-1;
                    float arc=phase-k*.92f;
                    float distance=(k<2?.84f:1.59f)*(.7f+strength*.3f);
                    // Enter from the sides behind the opaque performer, never between the lens and the face.
                    var offset=new org.joml.Vector3f(sign*distance*(1+.16f*(float)Math.sin(arc)),
                            .18f*(float)Math.sin(arc*1.42),-.58f-.2f*k);
                    new org.joml.Matrix3f(poseStack.last().pose()).invert().transform(offset);
                    poseStack.pushPose();
                    poseStack.translate(offset.x,offset.y,offset.z);
                    poseStack.mulPose(Axis.YP.rotationDegrees(sign*(23+11*k)));
                    mesh.skinAlpha=(int)(strength*(k<2?47:27));
                    for(int i=0;i<bones.length;i++)if(bones[i].parent<0)
                        drawBone(model,i,poseStack,ghost,15728880,OverlayTexture.NO_OVERLAY,pose,255,227,188,false);
                    poseStack.popPose();
                }
            }finally{mesh.skinAlpha=255;}

        }
        if(QinPerformance.active(entity))
            QinPerformance.renderNpc(entity,poseStack,buffer,packedLight,unitToBlock,model,partialTick);
        renderEntity=null;renderBuffer=null;
        poseStack.popPose();
    }

    private static final java.util.Set<String> DEBUG_SEEN = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void debugOnce(RigModel model, Mob entity, float scale) {
        String key = rigIdOf(entity);
        if (!DEBUG_SEEN.add(key)) {
            return;
        }
        GuomanMod.LOGGER.info("[七侠] 骨骼自检：{} 高{} 脚{} 缩放{} 骨头{} 眼{}",
                key, String.format("%.2f", model.height()), String.format("%.2f", model.foot()),
                String.format("%.3f", scale), model.bones().length,
                String.format("%.2f", entity.getEyeHeight()));
    }

    private static String rigIdOf(Mob entity) {
        return entity.getType().toShortString();
    }

    private void drawBone(RigModel model, int index, PoseStack poseStack, VertexConsumer vc,                          int light, int overlay, RigPose pose, int r, int g, int b, boolean itemPass) {
        RigModel.Bone bone = model.bones()[index];
        float[] pivot = bone.pivot;
        float[] rot = pose.rot[index];
        float[] pos = pose.pos[index];
        float[] scl = pose.scl[index];

        poseStack.pushPose();
        poseStack.translate(pivot[0], pivot[1], pivot[2]);
        if (rot[2] != 0.0F) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(rot[2]));
        }
        if (rot[1] != 0.0F) {
            poseStack.mulPose(Axis.YP.rotationDegrees(rot[1]));
        }
        if (rot[0] != 0.0F) {
            poseStack.mulPose(Axis.XP.rotationDegrees(rot[0]));
        }
        if (scl[0] != 1.0F || scl[1] != 1.0F || scl[2] != 1.0F) {
            poseStack.scale(scl[0], scl[1], scl[2]);
        }
        if (pos[0] != 0.0F || pos[1] != 0.0F || pos[2] != 0.0F) {
            poseStack.translate(pos[0], pos[1], pos[2]);
        }
        poseStack.translate(-pivot[0], -pivot[1], -pivot[2]);

        if(!itemPass){
            var fire=equipment.cue();
            float jaw=mesh.skinAlpha==255 && bone.name.equals("head") && fire!=null && fire.role()==FirePose.CAT
                    ?WhiteSpeech.open(fire):0;
            boolean eyeShot=bone.name.equals("face_normal") && WhiteSpeech.eyeShot(fire);
            for (RigModel.Cube cube : bone.cubes) {
                if(eyeShot && cube.max[1]>36)continue;
                if(bone.name.equals("face_normal") && cube.max[1]<33 && WhiteSpeech.open(fire)>.01f)continue;
                mesh.drawCube(model, cube, poseStack, vc, light, overlay, r, g, b);
            }
            if(fire!=null&&fire.role()==FirePose.GUARD&&bone.name.equals("head"))
                WhiteSpeech.recoil(model,poseStack,vc,fire,profile.rig(),light,overlay);
            if(eyeShot)WhiteSpeech.eyes(model,poseStack,vc,fire,light,overlay);
            WhiteSpeech.mouth(model,poseStack,vc,jaw,false,light,overlay);
        }
        for (RigModel.Poly poly : bone.polys) {
            if (!itemPass) {
                mesh.drawPoly(model, poly, poseStack, vc, light, overlay, r, g, b);
            }
        }
        if (!itemPass && mesh.skinAlpha==255) { equipment.capture(renderEntity,bone.name,poseStack);
            if (UmbrellaPlay.action(renderEntity)!=null) UmbrellaPlay.palm(renderEntity,bone.name,poseStack,profile.rig());
        }
        if (itemPass) equipment.draw(bone.name,renderEntity,poseStack,renderBuffer,light,overlay,unitToBlock,model,pose);
        for (int child : bone.children) {
            drawBone(model, child, poseStack, vc, light, overlay, pose, r, g, b, itemPass);
        }
        poseStack.popPose();
    }

}
