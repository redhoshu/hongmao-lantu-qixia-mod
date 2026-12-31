package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaAltarMenu;
import com.guoman.dimension.volumes.qixia.QixiaAltarScreen;
import com.guoman.dimension.volumes.qixia.QixiaBrewKeg;
import com.guoman.dimension.volumes.qixia.QixiaBrewMenu;
import com.guoman.dimension.volumes.qixia.QixiaBrewScreen;
import com.guoman.dimension.volumes.qixia.QixiaDanMenu;
import com.guoman.dimension.volumes.qixia.QixiaDanScreen;
import com.guoman.dimension.volumes.qixia.QixiaDummyMenu;
import com.guoman.dimension.volumes.qixia.QixiaDummyScreen;
import com.guoman.dimension.volumes.qixia.QixiaDanDu;
import com.guoman.dimension.volumes.qixia.QixiaDanFang;
import com.guoman.dimension.volumes.qixia.QixiaQi;
import com.guoman.dimension.volumes.qixia.QixiaPills;
import com.guoman.dimension.volumes.qixia.QixiaArts;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.QixiaProficiency;
import com.guoman.dimension.volumes.qixia.QixiaTrainingDummy;
import com.guoman.dimension.volumes.qixia.QixiaSwordFlight;
import com.guoman.dimension.volumes.qixia.QixiaForgeBlock;
import com.guoman.dimension.volumes.qixia.QixiaForgeMaterial;
import com.guoman.dimension.volumes.qixia.QixiaForgeMenu;
import com.guoman.dimension.volumes.qixia.QixiaForgeParts;
import com.guoman.dimension.volumes.qixia.QixiaForgeScreen;
import com.guoman.dimension.volumes.qixia.QixiaGuide;
import com.guoman.dimension.volumes.qixia.QixiaGuideScreen;
import com.guoman.dimension.volumes.qixia.QixiaInscribeMenu;
import com.guoman.dimension.volumes.qixia.QixiaInscribeScreen;
import com.guoman.dimension.volumes.qixia.QixiaInscribeTable;
import com.guoman.dimension.volumes.qixia.QixiaInscribes;
import com.guoman.dimension.volumes.qixia.QixiaPanelData;
import com.guoman.dimension.volumes.qixia.QixiaPanelMenu;
import com.guoman.dimension.volumes.qixia.QixiaPanelScreen;
import com.guoman.dimension.volumes.qixia.QixiaWines;
import com.guoman.dimension.volumes.qixia.QixiaForgeParts.Kind;
import com.guoman.dimension.volumes.qixia.QixiaGuide.QixiaGuideMenu;
import com.guoman.dimension.volumes.qixia.QixiaSkillNet.QixiaSkillPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "guoman",
   value = {Dist.CLIENT}
)
public final class QixiaUiProbe {
   private static int ticks;
   private static int phase;
   private static final String[] SWEEP_KEYS = new String[]{"changhong", "bingpo", "ziyun", "yuhua", "benlei", "qingguang", "xuanfeng"};
   private static int sweepShot = 0;
   private static int sweepIndex = 0;

   private QixiaUiProbe() {
   }

   @SubscribeEvent
   public static void onClientTick(Post event) {
      String mode = System.getenv("GUOMAN_UI_PROBE");
      boolean stationOnly = "station".equals(mode);
      boolean handOnly = "hand".equals(mode);
      boolean sweep = "sweep".equals(mode);
      boolean chargeOnly = "charge".equals(mode);
      boolean useOnly = "use".equals(mode);
      boolean forgeOnly = "forge".equals(mode);
      boolean pillOnly = "pill".equals(mode);
      boolean trainOnly = "train".equals(mode);
      boolean flyOnly = "fly".equals(mode);
      boolean profOnly = "prof".equals(mode);
      boolean dummyOnly = "dummy".equals(mode);
      if ("1".equals(mode) || stationOnly || handOnly || sweep || chargeOnly || useOnly || forgeOnly || pillOnly
            || trainOnly || flyOnly || profOnly || dummyOnly) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.level != null) {
            ticks++;
            if (sweep) {
               handSweep(mc, ticks);
            } else if (chargeOnly) {
               runChargeProbe(mc, ticks);
            } else if (useOnly) {
               runUseProbe(mc, ticks);
            } else if (pillOnly) {
               runPillProbe(mc, ticks);
            } else if (trainOnly) {
               runTrainProbe(mc, ticks);
            } else if (flyOnly) {
               runFlyProbe(mc, ticks);
            } else if (profOnly) {
               runProfProbe(mc, ticks);
            } else if (dummyOnly) {
               runDummyProbe(mc, ticks);
            } else if (forgeOnly) {
               runForgeProbe(mc, ticks);
            } else if (handOnly) {
               runHandProbe(mc, ticks);
            } else {
               if (phase == 0 && ticks == 3) {
                  QixiaForgeScreen.HIDE_TIPS = true;
                  growWindow(mc);
                  phase = 1;
                  ticks = 0;
               } else if (phase == 1 && ticks == 2) {
                  QixiaNoticeHud.demo("★ 你胜了「虹猫」", -2074038);
                  QixiaNoticeHud.demo("虹猫已入驻七侠殿，七席又亮了一位（3/7）", -3696070);
                  QixiaNoticeHud.demo("长虹剑·火｜本命 长虹贯日 已随剑自带", -9655150);
               } else if (phase == 1 && ticks == 16) {
                  Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 界面自检：纸笺截图 {}", msg.getString()));
               } else if (phase == 1 && ticks == 24) {
                  QixiaNoticeHud.clear();
                  fillHotbar(mc);
                  phase = 2;
                  ticks = 0;
               } else if (phase == 2 && ticks == 10) {
                  mc.setScreen(new QixiaForgeScreen(QixiaForgeMenu.demo(mc.player.getInventory()), mc.player.getInventory(), Component.literal("七侠锻造台")));
                  GuomanMod.LOGGER.info("[七侠] 界面自检：锻造台已开");
               } else if (phase == 2 && ticks == 50) {
                  GuomanMod.LOGGER
                     .info(
                        "[七侠] 界面自检：锻造台 screen={} guiScale={} 窗口={}×{}",
                        new Object[]{
                           mc.screen == null ? "null" : mc.screen.getClass().getSimpleName(),
                           mc.options.guiScale().get(),
                           mc.getWindow().getWidth(),
                           mc.getWindow().getHeight()
                        }
                     );
                  Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 界面自检：锻造台截图 {}", msg.getString()));
                  phase = stationOnly ? 21 : 3;
                  ticks = 0;
               } else if (phase == 21 && ticks == 12) {
                  QixiaDanScreen.HIDE_TIPS = true;
                  mc.setScreen(new QixiaDanScreen(QixiaDanMenu.demo(mc.player.getInventory()), mc.player.getInventory(), Component.literal("九窍金丹炉")));
                  GuomanMod.LOGGER.info("[七侠] 界面自检：金丹炉已开");
               } else if (phase == 21 && ticks == 20) {
                  if (mc.screen instanceof QixiaDanScreen screen) {
                     screen.probeLockClick();
                     GuomanMod.LOGGER
                        .info(
                           "[七侠] 界面自检：丹炉点锁后 locked={}，药槽堆叠上限={}",
                           ((QixiaDanMenu)screen.getMenu()).lockedSlot(),
                           ((Slot)((QixiaDanMenu)screen.getMenu()).slots.get(0)).getMaxStackSize()
                        );
                  }
               } else if (phase == 21 && ticks == 50) {
                  GuomanMod.LOGGER.info("[七侠] 界面自检：金丹炉 screen={}", mc.screen == null ? "null" : mc.screen.getClass().getSimpleName());
                  Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 界面自检：金丹炉截图 {}", msg.getString()));
                  phase = 22;
                  ticks = 0;
               } else if (phase == 22 && ticks == 25) {
                  GuomanMod.LOGGER.info("[七侠] 界面自检：两座工作台出图完毕，收工");
                  mc.stop();
               } else if (phase == 3 && ticks == 12) {
                  mc.setScreen(new QixiaAltarScreen(QixiaAltarMenu.demo(), mc.player.getInventory(), Component.literal("接引台")));
                  GuomanMod.LOGGER.info("[七侠] 界面自检：接引台已开");
               } else if (phase == 3 && ticks == 50) {
                  GuomanMod.LOGGER.info("[七侠] 界面自检：接引台 screen={}", mc.screen == null ? "null" : mc.screen.getClass().getSimpleName());
                  Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 界面自检：接引台截图 {}", msg.getString()));
                  phase = 4;
                  ticks = 0;
               } else if (phase == 4 && ticks == 12) {
                  openPanel(mc, QixiaPanelData.demo());
               } else if (phase == 4 && ticks == 50) {
                  GuomanMod.LOGGER.info("[七侠] 界面自检：试剑簿 screen={}", mc.screen == null ? "null" : mc.screen.getClass().getSimpleName());
                  Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 界面自检：试剑簿截图 {}", msg.getString()));
                  phase = 5;
                  ticks = 0;
               } else if (phase == 5 && ticks == 12) {
                  openPanel(mc, QixiaPanelData.demoDuel());
               } else if (phase == 5 && ticks == 50) {
                  GuomanMod.LOGGER.info("[七侠] 界面自检：请战 screen={}", mc.screen == null ? "null" : mc.screen.getClass().getSimpleName());
                  Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 界面自检：请战截图 {}", msg.getString()));
                  phase = 6;
                  ticks = 0;
               } else if (phase == 6 && ticks == 12) {
                  mc.setScreen(new QixiaBrewScreen(QixiaBrewMenu.demo(mc.player.getInventory()), mc.player.getInventory(), Component.literal("七侠酒坊")));
                  GuomanMod.LOGGER.info("[七侠] 界面自检：酒坊已开");
               } else if (phase == 6 && ticks == 50) {
                  GuomanMod.LOGGER.info("[七侠] 界面自检：酒坊 screen={}", mc.screen == null ? "null" : mc.screen.getClass().getSimpleName());
                  Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 界面自检：酒坊截图 {}", msg.getString()));
                  phase = 7;
                  ticks = 0;
               } else if (phase == 7 && ticks == 12) {
                  mc.setScreen(new QixiaInscribeScreen(QixiaInscribeMenu.demo(mc.player.getInventory()), mc.player.getInventory(), Component.literal("铭剑台")));
                  GuomanMod.LOGGER.info("[七侠] 界面自检：铭剑台已开");
               } else if (phase == 7 && ticks == 50) {
                  GuomanMod.LOGGER.info("[七侠] 界面自检：铭剑台 screen={}", mc.screen == null ? "null" : mc.screen.getClass().getSimpleName());
                  Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 界面自检：铭剑台截图 {}", msg.getString()));
                  phase = 8;
                  ticks = 0;
               } else if (phase == 8 && ticks == 12) {
                  mc.setScreen(new QixiaGuideScreen(new QixiaGuideMenu(0, mc.player.getInventory()), mc.player.getInventory(), Component.literal("七侠行纪")));
                  GuomanMod.LOGGER.info("[七侠] 界面自检：行纪已开");
               } else if (phase == 8 && ticks == 50) {
                  GuomanMod.LOGGER.info("[七侠] 界面自检：行纪 screen={}", mc.screen == null ? "null" : mc.screen.getClass().getSimpleName());
                  Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 界面自检：行纪截图 {}", msg.getString()));
                  phase = 9;
                  ticks = 0;
               } else if (phase == 9 && ticks == 30) {
                  GuomanMod.LOGGER.info("[七侠] 界面自检：收工");
                  mc.stop();
               }
            }
         } else {
            ticks = 0;
            phase = 0;
         }
      }
   }

   private static void solveHandSweep(Minecraft mc) {
      try {
         EntityRenderDispatcher disp = mc.getEntityRenderDispatcher();
         if (!(disp.getRenderer(mc.player) instanceof LivingEntityRenderer<?, ?> living)) {
            GuomanMod.LOGGER.warn("[七侠] 姿态求解：拿不到玩家渲染器");
            return;
         }

         if (!(living.getModel() instanceof HumanoidModel<?> humanoid)) {
            GuomanMod.LOGGER.warn("[七侠] 姿态求解：玩家模型不是 HumanoidModel");
            return;
         }

         ResourceLocation itemId = ResourceLocation.fromNamespaceAndPath("guoman", "qixia_changhong_sword");
         ModelResourceLocation mr = new ModelResourceLocation(itemId, "inventory");
         ItemTransform tp = mc.getModelManager().getModel(mr).getTransforms().thirdPersonRightHand;
         float[] grip = new float[]{0.5F, 0.075F, 0.5F};
         float[] tip = new float[]{0.5F, 0.95F, 0.5F};
         PoseStack base = new PoseStack();
         base.pushPose();
         humanoid.translateToHand(HumanoidArm.RIGHT, base);
         Matrix4f handM = base.last().pose();
         float hx = handM.m30();
         float hy = handM.m31();
         float hz = handM.m32();
         float tx = hx;
         float ty = hy + 0.72F;
         float tz = hz + 0.08F;
         float[] rxs = new float[]{60.0F, 70.0F, 80.0F, 90.0F, 100.0F};
         float[] rys = new float[]{90.0F, 135.0F, 180.0F};

         for (float rx : rxs) {
            for (float ry : rys) {
               PoseStack ps = new PoseStack();
               ps.pushPose();
               humanoid.translateToHand(HumanoidArm.RIGHT, ps);
               ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
               ps.mulPose(Axis.YP.rotationDegrees(180.0F));
               ps.translate(0.0625F, 0.125F, -0.625F);
               ps.pushPose();
               ps.mulPose(Axis.XP.rotationDegrees(rx));
               ps.mulPose(Axis.YP.rotationDegrees(ry));
               ps.scale(2.105F, 2.105F, 2.105F);
               ps.translate(-0.5F, -0.5F, -0.5F);
               Matrix4f m0 = ps.last().pose();
               float gx0 = m0.m00() * grip[0] + m0.m10() * grip[1] + m0.m20() * grip[2] + m0.m30();
               float gy0 = m0.m01() * grip[0] + m0.m11() * grip[1] + m0.m21() * grip[2] + m0.m31();
               float gz0 = m0.m02() * grip[0] + m0.m12() * grip[1] + m0.m22() * grip[2] + m0.m32();
               ps.popPose();
               Matrix4f inv = new Matrix4f(ps.last().pose()).invert();
               Vector3f dv = inv.transformDirection(new Vector3f(tx - gx0, ty - gy0, tz - gz0));
               float dx = dv.x;
               float dy = dv.y;
               float dz = dv.z;
               ps.translate(dx, dy, dz);
               ps.mulPose(Axis.XP.rotationDegrees(rx));
               ps.mulPose(Axis.YP.rotationDegrees(ry));
               ps.scale(2.105F, 2.105F, 2.105F);
               ps.translate(-0.5F, -0.5F, -0.5F);
               Matrix4f m = ps.last().pose();
               float ex = m.m00() * tip[0] + m.m10() * tip[1] + m.m20() * tip[2] + m.m30();
               float ey = m.m01() * tip[0] + m.m11() * tip[1] + m.m21() * tip[2] + m.m31();
               float ez = m.m02() * tip[0] + m.m12() * tip[1] + m.m22() * tip[2] + m.m32();
               float vx = ex - tx;
               float vy = ey - ty;
               float vz = ez - tz;
               float len = (float)Math.sqrt((double)(vx * vx + vy * vy + vz * vz));
               GuomanMod.LOGGER
                  .info(
                     String.format(
                        "[七侠] 姿态求解：rx=%.0f ry=%.0f T=(%.2f %.2f %.2f)px 尖=(%.2f %.2f %.2f) 方向=(%.2f %.2f %.2f) 长=%.2f",
                        rx,
                        ry,
                        dx * 16.0F,
                        dy * 16.0F,
                        dz * 16.0F,
                        ex,
                        ey,
                        ez,
                        vx / len,
                        vy / len,
                        vz / len,
                        len
                     )
                  );
               ps.popPose();
            }
         }
      } catch (Throwable var47) {
         GuomanMod.LOGGER.warn("[七侠] 姿态求解失败：{}", var47.toString());
      }
   }

   private static void dumpHandFrame(Minecraft mc) {
      try {
         EntityRenderDispatcher disp = mc.getEntityRenderDispatcher();
         EntityRenderer<? super LocalPlayer> renderer = disp.getRenderer(mc.player);
         if (!(renderer instanceof LivingEntityRenderer<?, ?> living)) {
            GuomanMod.LOGGER.warn("[七侠] 手部框架：拿不到玩家渲染器 {}", renderer);
            return;
         }

         if (!(living.getModel() instanceof HumanoidModel<?> humanoid)) {
            GuomanMod.LOGGER.warn("[七侠] 手部框架：玩家模型不是 HumanoidModel");
            return;
         }

         ResourceLocation itemId = ResourceLocation.fromNamespaceAndPath("guoman", "qixia_changhong_sword");
         ModelResourceLocation mr = new ModelResourceLocation(itemId, "inventory");
         ItemTransform tp = mc.getModelManager().getModel(mr).getTransforms().thirdPersonRightHand;
         PoseStack ps = new PoseStack();
         ps.pushPose();
         humanoid.translateToHand(HumanoidArm.RIGHT, ps);
         Matrix4f hand = ps.last().pose();
         GuomanMod.LOGGER
            .info(
               "[七侠] 手部框架：到手的位置 {} {} {}",
               new Object[]{String.format("%.3f", hand.m30()), String.format("%.3f", hand.m31()), String.format("%.3f", hand.m32())}
            );
         ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
         ps.mulPose(Axis.YP.rotationDegrees(180.0F));
         ps.translate(0.0625F, 0.125F, -0.625F);
         tp.apply(false, ps);
         ps.translate(-0.5F, -0.5F, -0.5F);
         Matrix4f m = ps.last().pose();
         float[][] pts = new float[][]{{0.5F, 0.075F, 0.5F}, {0.5F, 0.0F, 0.5F}, {0.5F, 0.95F, 0.5F}};
         String[] names = new String[]{"剑柄中点", "柄底", "剑尖"};

         for (int i = 0; i < pts.length; i++) {
            float x = m.m00() * pts[i][0] + m.m10() * pts[i][1] + m.m20() * pts[i][2] + m.m30();
            float y = m.m01() * pts[i][0] + m.m11() * pts[i][1] + m.m21() * pts[i][2] + m.m31();
            float z = m.m02() * pts[i][0] + m.m12() * pts[i][1] + m.m22() * pts[i][2] + m.m32();
            GuomanMod.LOGGER
               .info("[七侠] 手部框架：{} → ({} {} {})", new Object[]{names[i], String.format("%.3f", x), String.format("%.3f", y), String.format("%.3f", z)});
         }

         ps.popPose();
      } catch (Throwable var18) {
         GuomanMod.LOGGER.warn("[七侠] 手部框架失败：{}", var18.toString());
      }
   }

   private static void dumpSwordModel(Minecraft mc) {
      try {
         dumpHandFrame(mc);
         ResourceLocation id = ResourceLocation.fromNamespaceAndPath("guoman", "qixia_changhong_sword");
         ModelResourceLocation mr = new ModelResourceLocation(id, "inventory");
         BakedModel model = mc.getModelManager().getModel(mr);
         GuomanMod.LOGGER.info("[七侠] 模型自检：{} → {}", mr, model);
         ItemTransforms tr = model.getTransforms();
         ItemTransform tp = tr.thirdPersonRightHand;
         if (tp != null) {
            GuomanMod.LOGGER.info("[七侠] 模型自检：第三人称右 rot={} trans={} scale={}", new Object[]{tp.rotation, tp.translation, tp.scale});
         } else {
            GuomanMod.LOGGER.warn("[七侠] 模型自检：第三人称右 display 为空");
         }

         ItemTransform fp = tr.firstPersonRightHand;
         if (fp != null) {
            GuomanMod.LOGGER.info("[七侠] 模型自检：第一人称右 rot={} trans={} scale={}", new Object[]{fp.rotation, fp.translation, fp.scale});
         }

         float minX = 1.0E9F;
         float minY = 1.0E9F;
         float minZ = 1.0E9F;
         float maxX = -1.0E9F;
         float maxY = -1.0E9F;
         float maxZ = -1.0E9F;
         RandomSource rnd = RandomSource.create(42L);
         int n = 0;
         ArrayList<BakedQuad> all = new ArrayList<>();

         for (Direction dir : Direction.values()) {
            all.addAll(model.getQuads(null, dir, rnd));
         }

         all.addAll(model.getQuads(null, null, rnd));

         for (BakedQuad q : all) {
            int[] v = q.getVertices();

            for (int i = 0; i + 7 < v.length; i += 8) {
               float x = Float.intBitsToFloat(v[i]);
               float y = Float.intBitsToFloat(v[i + 1]);
               float z = Float.intBitsToFloat(v[i + 2]);
               minX = Math.min(minX, x);
               maxX = Math.max(maxX, x);
               minY = Math.min(minY, y);
               maxY = Math.max(maxY, y);
               minZ = Math.min(minZ, z);
               maxZ = Math.max(maxZ, z);
            }

            n++;
         }

         GuomanMod.LOGGER.info("[七侠] 模型自检：quads={} x[{}..{}] y[{}..{}] z[{}..{}]", new Object[]{n, minX, maxX, minY, maxY, minZ, maxZ});
      } catch (Throwable var23) {
         GuomanMod.LOGGER.warn("[七侠] 模型自检失败：{}", var23.toString());
      }
   }

   private static void handSweep(Minecraft mc, int t) {
      if (t == 6) {
         IntegratedServer server = mc.getSingleplayerServer();
         if (server != null) {
            ServerLevel world = server.overworld();
            world.setDayTime(6000L);

            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
               BlockPos base = sp.blockPosition();
               int topY = base.getY() + 120;

               for (int dx = -3; dx <= 3; dx++) {
                  for (int dz = -3; dz <= 3; dz++) {
                     world.setBlockAndUpdate(new BlockPos(base.getX() + dx, topY - 1, base.getZ() + dz), Blocks.SMOOTH_STONE.defaultBlockState());
                  }
               }

               sp.teleportTo((double)base.getX() + 0.5, (double)topY, (double)base.getZ() + 0.5);
               sp.setDeltaMovement(0.0, 0.0, 0.0);
               sp.setNoGravity(false);
            }
         }

         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         if (mc.player != null) {
            mc.player.setXRot(-10.0F);
            mc.player.setYRot(35.0F);
         }

         GuomanMod.LOGGER.info("[七侠] 姿态扫描：站上石台，开始七连拍");
      } else if (t > 25) {
         int step = t - 26;
         if (step % 9 == 0 && sweepIndex < SWEEP_KEYS.length) {
            String key = SWEEP_KEYS[sweepIndex];
            IntegratedServer serverx = mc.getSingleplayerServer();
            if (serverx != null) {
               Item item = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("guoman", "qixia_" + key + "_sword"));

               for (ServerPlayer sp : serverx.getPlayerList().getPlayers()) {
                  ItemStack stack = new ItemStack(item);
                  sp.setItemInHand(InteractionHand.MAIN_HAND, stack);
                  sp.getInventory().setItem(sp.getInventory().selected, stack);
                  sp.containerMenu.broadcastChanges();
               }
            }

            GuomanMod.LOGGER.info("[七侠] 姿态扫描：第 {} 把 {}", sweepIndex + 1, key);
         } else if (step % 9 == 4 && sweepIndex < SWEEP_KEYS.length) {
            int idx = sweepIndex;
            String key = SWEEP_KEYS[idx];
            Screenshot.grab(
               mc.gameDirectory,
               mc.getMainRenderTarget(),
               msg -> GuomanMod.LOGGER.info("[七侠] 姿态扫描：第 {} 把 {} → {}", new Object[]{idx + 1, key, msg.getString()})
            );
            sweepIndex++;
         } else if (sweepIndex >= SWEEP_KEYS.length && step % 9 == 2) {
            GuomanMod.LOGGER.info("[七侠] 姿态扫描：七张拍完，收工");
            mc.stop();
         }
      }
   }

   private static void runHandProbe(Minecraft mc, int t) {
      if (t == 3) {
         solveHandSweep(mc);
         dumpSwordModel(mc);
      }

      if (t == 6) {
         IntegratedServer server = mc.getSingleplayerServer();
         if (server != null) {
            ServerLevel world = server.overworld();
            world.setDayTime(6000L);

            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
               Item item = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("guoman", "qixia_changhong_sword"));
               ItemStack stack = new ItemStack(item);
               sp.setItemInHand(InteractionHand.MAIN_HAND, stack);
               sp.getInventory().setItem(sp.getInventory().selected, stack);
               sp.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
               sp.containerMenu.broadcastChanges();
               BlockPos base = sp.blockPosition();
               int topY = base.getY() + 120;

               for (int dx = -3; dx <= 3; dx++) {
                  for (int dz = -3; dz <= 3; dz++) {
                     world.setBlockAndUpdate(new BlockPos(base.getX() + dx, topY - 1, base.getZ() + dz), Blocks.SMOOTH_STONE.defaultBlockState());
                  }
               }

               sp.teleportTo((double)base.getX() + 0.5, (double)topY, (double)base.getZ() + 0.5);
               sp.setDeltaMovement(0.0, 0.0, 0.0);
               sp.setNoGravity(false);
            }
         }

         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         if (mc.player != null) {
            mc.player.setXRot(-12.0F);
            mc.player.setYRot(35.0F);
         }

         GuomanMod.LOGGER.info("[七侠] 手持自检：长虹剑已入手，站在石台上，切第三人称背面");
      } else if (t == 34) {
         Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 手持自检：第三人称背面 {}", msg.getString()));
         mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      } else if (t == 44) {
         Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 手持自检：第三人称正面 {}", msg.getString()));
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      } else if (t == 54) {
         Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 手持自检：第一人称 {}", msg.getString()));
      } else if (t == 68) {
         GuomanMod.LOGGER.info("[七侠] 手持自检：出图完毕，收工");
         mc.stop();
      }
   }

   private static void runChargeProbe(Minecraft mc, int t) {
      LocalPlayer player = mc.player;
      if (player != null) {
         if (t != 6) {
            if (t >= 9 && t <= 24) {
               QixiaKeybinds.SKILL_MAIN.setDown(true);
               GuomanMod.LOGGER
                  .info(
                     "[七侠] 蓄力自检 段1 t={} down=true using={} remain={} used={}",
                     new Object[]{t, player.isUsingItem(), player.getUseItemRemainingTicks(), player.getTicksUsingItem()}
                  );
            } else if (t == 25) {
               QixiaKeybinds.SKILL_MAIN.setDown(false);
               GuomanMod.LOGGER.info("[七侠] 蓄力自检 段1 松手：using={} used={}", player.isUsingItem(), player.getTicksUsingItem());
            } else if (t >= 27 && t <= 42) {
               QixiaKeybinds.SKILL_MAIN.setDown(true);
               GuomanMod.LOGGER
                  .info(
                     "[七侠] 蓄力自检 段2 t={} down=true using={} remain={} used={} cd={}",
                     new Object[]{
                        t,
                        player.isUsingItem(),
                        player.getUseItemRemainingTicks(),
                        player.getTicksUsingItem(),
                        player.getCooldowns().getCooldownPercent(player.getMainHandItem().getItem(), 0.0F)
                     }
                  );
               if (t >= 39 && t <= 41) {
                  int n = t - 38;
                  Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 蓄力自检 连拍{} {}", n, msg.getString()));
               }
            } else if (t == 43) {
               QixiaKeybinds.SKILL_MAIN.setDown(false);
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            } else if (t == 47) {
               QixiaKeybinds.SKILL_MAIN.setDown(true);
            } else if (t == 52) {
               Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 蓄力自检 第三人称 {}", msg.getString()));
            } else {
               if (t == 58) {
                  QixiaKeybinds.SKILL_MAIN.setDown(false);
                  GuomanMod.LOGGER.info("[七侠] 蓄力自检：收工");
                  mc.stop();
               }
            }
         } else {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
               ServerLevel world = server.overworld();
               world.setDayTime(6000L);
               Item item = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("guoman", "qixia_qingguang_sword"));
               ItemStack stack = new ItemStack(item);

               for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                  sp.setItemInHand(InteractionHand.MAIN_HAND, stack);
                  sp.getInventory().setItem(sp.getInventory().selected, stack);
                  sp.containerMenu.broadcastChanges();
                  BlockPos base = sp.blockPosition();
                  int topY = base.getY() + 120;

                  for (int dx = -3; dx <= 3; dx++) {
                     for (int dz = -3; dz <= 3; dz++) {
                        world.setBlockAndUpdate(new BlockPos(base.getX() + dx, topY - 1, base.getZ() + dz), Blocks.SMOOTH_STONE.defaultBlockState());
                     }
                  }

                  sp.teleportTo((double)base.getX() + 0.5, (double)topY, (double)base.getZ() + 0.5);
                  sp.setDeltaMovement(0.0, 0.0, 0.0);
                  sp.setNoGravity(false);
               }
            }

            mc.options.setCameraType(CameraType.FIRST_PERSON);
            player.setXRot(-8.0F);
            player.setYRot(35.0F);
            GuomanMod.LOGGER.info("[七侠] 蓄力自检：青光剑入手，第一人称就位");
         }
      }
   }

   private static void runUseProbe(Minecraft mc, int t) {
      LocalPlayer p = mc.player;
      if (p != null) {
         if (t == 6) {
            setupSwordScene(mc);
         } else if (t == 10) {
            p.startUsingItem(InteractionHand.MAIN_HAND);
            GuomanMod.LOGGER.info("[七侠] 使用态自检 A 段起手：using={} remain={}", p.isUsingItem(), p.getUseItemRemainingTicks());
         } else if (t >= 11 && t <= 18) {
            GuomanMod.LOGGER
               .info(
                  "[七侠] 使用态自检 A t={} using={} remain={} used={} useItemEmpty={} 同对象={} mainId={} useId={}",
                  new Object[]{
                     t,
                     p.isUsingItem(),
                     p.getUseItemRemainingTicks(),
                     p.getTicksUsingItem(),
                     p.getUseItem().isEmpty(),
                     p.getUseItem() == p.getMainHandItem(),
                     System.identityHashCode(p.getMainHandItem()),
                     System.identityHashCode(p.getUseItem())
                  }
               );
         } else if (t == 19) {
            p.releaseUsingItem();
            GuomanMod.LOGGER.info("[七侠] 使用态自检 A 段收手：using={}", p.isUsingItem());
         } else if (t == 22) {
            p.startUsingItem(InteractionHand.MAIN_HAND);
            PacketDistributor.sendToServer(new QixiaSkillPayload(true, 0), new CustomPacketPayload[0]);
            GuomanMod.LOGGER.info("[七侠] 使用态自检 B 段起手（带包）：using={} remain={}", p.isUsingItem(), p.getUseItemRemainingTicks());
         } else if (t >= 23 && t <= 30) {
            GuomanMod.LOGGER
               .info(
                  "[七侠] 使用态自检 B t={} using={} remain={} used={} useItemEmpty={} 同对象={} mainId={} useId={}",
                  new Object[]{
                     t,
                     p.isUsingItem(),
                     p.getUseItemRemainingTicks(),
                     p.getTicksUsingItem(),
                     p.getUseItem().isEmpty(),
                     p.getUseItem() == p.getMainHandItem(),
                     System.identityHashCode(p.getMainHandItem()),
                     System.identityHashCode(p.getUseItem())
                  }
               );
         } else {
            if (t == 32) {
               p.releaseUsingItem();
               GuomanMod.LOGGER.info("[七侠] 使用态自检：收工");
               mc.stop();
            }
         }
      }
   }

   private static void runForgeProbe(Minecraft mc, int t) {
      LocalPlayer player = mc.player;
      if (player != null) {
         if (t != 6) {
            if (t == 100) {
               BlockPos base = player.blockPosition();
               BlockPos pos = new BlockPos(base.getX(), base.getY(), base.getZ() + 2);
               GuomanMod.LOGGER
                  .info(
                     "[七侠] 锻造台自检：点击前客户端方块={}，screen={}",
                     mc.level.getBlockState(pos).getBlock(),
                     mc.screen == null ? "null" : mc.screen.getClass().getSimpleName()
                  );
               BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
               InteractionResult result = mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
               GuomanMod.LOGGER.info("[七侠] 锻造台自检：空手右键返回 {}，screen={}", result, mc.screen == null ? "null" : mc.screen.getClass().getSimpleName());
            } else if (t == 108) {
               GuomanMod.LOGGER.info("[七侠] 锻造台自检：t=108 screen={}", mc.screen == null ? "null" : mc.screen.getClass().getSimpleName());
               Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 锻造台自检：截图 {}", msg.getString()));
            } else if (t == 112) {
               if (mc.screen instanceof QixiaForgeScreen screen) {
                  GuomanMod.LOGGER
                     .info(
                        "[七侠] 锻造台自检：料槽堆叠上限={}，点锁前 locked={}",
                        ((Slot)((QixiaForgeMenu)screen.getMenu()).slots.get(0)).getMaxStackSize(),
                        ((QixiaForgeMenu)screen.getMenu()).lockedSlot()
                     );
                  screen.probeLockClick();
                  GuomanMod.LOGGER.info("[七侠] 锻造台自检：点锁后 locked={}", ((QixiaForgeMenu)screen.getMenu()).lockedSlot());
               }
            } else if (t == 116) {
               Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> GuomanMod.LOGGER.info("[七侠] 锻造台自检：锁态截图 {}", msg.getString()));
            } else if (t == 118) {
               if (mc.screen instanceof QixiaForgeScreen screen) {
                  GuomanMod.LOGGER.info("[七侠] 锻造台自检：再点一次（解锁），locked={}", ((QixiaForgeMenu)screen.getMenu()).lockedSlot());
                  screen.probeLockClick();
                  GuomanMod.LOGGER.info("[七侠] 锻造台自检：解锁后 locked={}", ((QixiaForgeMenu)screen.getMenu()).lockedSlot());
               }
            } else {
               if (t == 122) {
                  GuomanMod.LOGGER.info("[七侠] 锻造台自检：收工");
                  mc.stop();
               }
            }
         } else {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
               for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                  ServerLevel world = sp.serverLevel();
                  world.setDayTime(6000L);
                  BlockPos base = sp.blockPosition();
                  int topY = Math.min(base.getY() + 120, 250);

                  for (int dx = -3; dx <= 3; dx++) {
                     for (int dz = -3; dz <= 4; dz++) {
                        world.setBlockAndUpdate(new BlockPos(base.getX() + dx, topY - 1, base.getZ() + dz), Blocks.SMOOTH_STONE.defaultBlockState());
                     }
                  }

                  sp.teleportTo((double)base.getX() + 0.5, (double)topY, (double)base.getZ() + 0.5);
                  sp.setDeltaMovement(0.0, 0.0, 0.0);
                  sp.setNoGravity(false);
                  BlockPos forgePos = new BlockPos(base.getX(), topY, base.getZ() + 2);
                  world.setBlockAndUpdate(
                     forgePos, (BlockState)((Block)QixiaForgeBlock.FORGE.get()).defaultBlockState().setValue(QixiaForgeBlock.FACING, Direction.NORTH)
                  );
                  sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                  sp.getInventory().setItem(sp.getInventory().selected, ItemStack.EMPTY);
                  sp.containerMenu.broadcastChanges();
                  GuomanMod.LOGGER
                     .info(
                        "[七侠] 锻造台自检：台子 {} @ {} 维度 {}，人 @ {}",
                        new Object[]{world.getBlockState(forgePos).getBlock(), forgePos, world.dimension().location(), sp.blockPosition()}
                     );
               }
            }

            player.setYRot(0.0F);
            player.setXRot(18.0F);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            GuomanMod.LOGGER.info("[七侠] 锻造台自检：台子摆好、空手就位");
         }
      }
   }

   private static void setupSwordScene(Minecraft mc) {
      IntegratedServer server = mc.getSingleplayerServer();
      if (server != null) {
         ServerLevel world = server.overworld();
         world.setDayTime(6000L);
         Item item = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("guoman", "qixia_qingguang_sword"));
         ItemStack stack = new ItemStack(item);

         for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.setItemInHand(InteractionHand.MAIN_HAND, stack);
            sp.getInventory().setItem(sp.getInventory().selected, stack);
            sp.containerMenu.broadcastChanges();
            BlockPos base = sp.blockPosition();
            int topY = base.getY() + 120;

            for (int dx = -3; dx <= 3; dx++) {
               for (int dz = -3; dz <= 3; dz++) {
                  world.setBlockAndUpdate(new BlockPos(base.getX() + dx, topY - 1, base.getZ() + dz), Blocks.SMOOTH_STONE.defaultBlockState());
               }
            }

            sp.teleportTo((double)base.getX() + 0.5, (double)topY, (double)base.getZ() + 0.5);
            sp.setDeltaMovement(0.0, 0.0, 0.0);
            sp.setNoGravity(false);
         }
      }

      mc.options.setCameraType(CameraType.FIRST_PERSON);
      if (mc.player != null) {
         mc.player.setXRot(-8.0F);
         mc.player.setYRot(35.0F);
      }

      GuomanMod.LOGGER.info("[七侠] 使用态自检：青光剑入手，第一人称就位");
   }

   private static void openPanel(Minecraft mc, QixiaPanelData data) {
      mc.setScreen(new QixiaPanelScreen(new QixiaPanelMenu(0, mc.player.getInventory(), data), mc.player.getInventory(), Component.literal(data.title())));
      GuomanMod.LOGGER.info("[七侠] 界面自检：纸界面 {} 已开（{}×{}）", new Object[]{data.title(), 272, data.height()});
   }

   private static void growWindow(Minecraft mc) {
      try {
         mc.getWindow().getClass().getMethod("setWindowed", int.class, int.class).invoke(mc.getWindow(), 1280, 800);
      } catch (Throwable var2) {
         GuomanMod.LOGGER.info("[七侠] 界面自检：窗口撑不开，按原尺寸出图");
      }

      mc.options.guiScale().set(2);
      mc.resizeDisplay();
   }

   private static void fillHotbar(Minecraft mc) {
      ItemStack[] show = new ItemStack[]{
         new ItemStack((ItemLike)QixiaBrewKeg.KEG_ITEM.get()),
         new ItemStack((ItemLike)QixiaInscribeTable.TABLE_ITEM.get()),
         QixiaWines.qu(),
         QixiaWines.cup("shaodaozi"),
         QixiaInscribes.stone("duanjin"),
         new ItemStack((ItemLike)QixiaGuide.BOOK.get()),
         new ItemStack((ItemLike)QixiaForgeParts.hammer().get()),
         QixiaForgeParts.partStack(Kind.BLADE, QixiaForgeMaterial.FOREIGN),
         QixiaForgeParts.partStack(Kind.GUARD, QixiaForgeMaterial.FOREIGN)
      };

      for (int i = 0; i < show.length; i++) {
         mc.player.getInventory().setItem(i, show[i]);
      }
   }
   // ------------------------------------------------------------------ 丹自检（v16.18）

   /**
    * 丹自检：合成配方在不在包里、三味药认不认得出洗脉丹、服丹记不记丹毒、洗脉丹洗得干不干净。
    *
    * <p>吃的这一步必须拿真 ServerPlayer 跑——Item#use 只在服务端那半边生效，
    * 在客户端玩家身上调一次等于什么都没发生。
    */
   private static void runPillProbe(Minecraft mc, int t) {
      if (t == 110) {
         mc.player.getInventory().setItem(0, new ItemStack(QixiaPills.XIMAI_DAN.get(), 2));
         mc.player.getInventory().setItem(1, new ItemStack(QixiaPills.ZHENQI_DAN.get(), 2));
         mc.player.getInventory().setItem(2, new ItemStack(QixiaPills.HUIQI_DAN.get(), 2));
         return;
      }
      if (t == 120) {
         Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(),
               msg -> GuomanMod.LOGGER.info("[七侠] 丹自检：丹药截图 {}", msg.getString()));
         return;
      }
      if (t == 124) {
         mc.stop();
         return;
      }
      if (t != 8) {
         return;
      }
      IntegratedServer server = mc.getSingleplayerServer();
      if (server == null) {
         return;
      }
      var players = server.getPlayerList().getPlayers();
      if (players.isEmpty()) {
         return;
      }
      ServerPlayer player = players.get(0);
      try {
         var res = server.getResourceManager()
               .getResource(ResourceLocation.fromNamespaceAndPath("guoman", "recipe/qixia_ximai_dan.json"));
         int bytes = 0;
         if (res.isPresent()) {
            try (var in = res.get().open()) {
               bytes = in.readAllBytes().length;
            }
         }
         GuomanMod.LOGGER.info("[七侠] 丹自检：合成配方 {}（{} B）", res.isPresent() ? "在包内" : "不在包内", bytes);

         GuomanMod.LOGGER.info("[七侠] 丹自检：药槽 浆果1/糖1/蜜脾1 → {}", name(QixiaDanFang.matchLoose(List.of(
               new ItemStack(Items.GLOW_BERRIES, 1),
               new ItemStack(Items.SUGAR, 1),
               new ItemStack(Items.HONEYCOMB, 1)))));
         GuomanMod.LOGGER.info("[七侠] 丹自检：药槽 浆果2/糖1 → {}", name(QixiaDanFang.matchLoose(List.of(
               new ItemStack(Items.GLOW_BERRIES, 2),
               new ItemStack(Items.SUGAR, 1)))));
         GuomanMod.LOGGER.info("[七侠] 丹自检：药槽 紫水晶1/蜜脾1/浆果1 → {}", name(QixiaDanFang.matchLoose(List.of(
               new ItemStack(Items.AMETHYST_SHARD, 1),
               new ItemStack(Items.HONEYCOMB, 1),
               new ItemStack(Items.GLOW_BERRIES, 1)))));
         GuomanMod.LOGGER.info("[七侠] 丹自检：药槽 浆果1/糖2（凑不出方子）→ {}", name(QixiaDanFang.matchLoose(List.of(
               new ItemStack(Items.GLOW_BERRIES, 1),
               new ItemStack(Items.SUGAR, 2)))));

         QixiaDanDu.set(player, 0);
         player.getPersistentData().putInt(QixiaQi.MAX_KEY, QixiaQi.DEFAULT_MAX);
         eat(player, new ItemStack(QixiaPills.ZHENQI_DAN.get(), 1));
         GuomanMod.LOGGER.info("[七侠] 丹自检：吃一颗真气丹 · 丹田={} 丹毒={}", QixiaQi.max(player),
               QixiaDanDu.get(player));
         eat(player, new ItemStack(QixiaPills.HUIQI_DAN.get(), 1));
         GuomanMod.LOGGER.info("[七侠] 丹自检：再吃一颗回气丹 · 丹毒={}", QixiaDanDu.get(player));

         QixiaDanDu.set(player, 120);
         eat(player, new ItemStack(QixiaPills.XIMAI_DAN.get(), 1));
         GuomanMod.LOGGER.info("[七侠] 丹自检：丹毒 120 服洗脉丹 → {}", QixiaDanDu.get(player));
         QixiaDanDu.set(player, 5);
         eat(player, new ItemStack(QixiaPills.XIMAI_DAN.get(), 1));
         GuomanMod.LOGGER.info("[七侠] 丹自检：丹毒 5 服洗脉丹 → {}（见底，不会负）", QixiaDanDu.get(player));

         player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
         GuomanMod.LOGGER.info("[七侠] 丹自检：收工");
      } catch (Throwable error) {
         GuomanMod.LOGGER.warn("[七侠] 丹自检炸了：{}", error.toString());
      }
   }

   private static void eat(ServerPlayer player, ItemStack stack) {
      player.setItemInHand(InteractionHand.MAIN_HAND, stack);
      stack.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
   }

   private static String name(QixiaDanFang.Dan dan) {
      return dan == null ? "空（不起火）" : dan.cn();
   }

   // ------------------------------------------------------------------ 练功自检（v16.19）

   private static QixiaTrainingDummy dummy;
   private static ServerPlayer trainer;
   private static QixiaArts.Art probeArt;
   private static int profStage = -1;
   private static int profTry;
   private static float profD0 = -1.0F;

   /**
    * 练功自检：熟练度折冷却、满熟练能不能连放、木桩收不收剑、伤害数字有没有发出去。
    *
    * <p>挥剑那一下必须落到服务端——{@code hurt} 在客户端调只会被自己挡回来。
    */
   private static void runTrainProbe(Minecraft mc, int t) {
      if (t == 2) {
         // 自检是无人值守的，窗口一失焦就弹暂停菜单，截图就废了
         mc.options.pauseOnLostFocus = false;
         return;
      }
      if (t == 8) {
         IntegratedServer server = mc.getSingleplayerServer();
         if (server == null) {
            return;
         }
         var players = server.getPlayerList().getPlayers();
         if (players.isEmpty()) {
            return;
         }
         ServerPlayer player = players.get(0);
         trainer = player;
         // v16.41：剑法认剑，自检先把长虹剑塞手里，否则硬门禁会把这一轮全挡掉
         player.setItemInHand(InteractionHand.MAIN_HAND,
               new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get()));
         try {
            String techId = QixiaIdentity.HONGMAO.id();
            int base = QixiaArts.of(QixiaIdentity.HONGMAO).cooldownTicks();
            QixiaProficiency.set(player, techId, 0);
            GuomanMod.LOGGER.info("[七侠] 练功自检：熟练 0 → 本命冷却 {} tick（基准 {}）",
                  QixiaProficiency.scaledCooldown(player, techId, base), base);
            QixiaProficiency.set(player, techId, 40);
            GuomanMod.LOGGER.info("[七侠] 练功自检：熟练 40 → 冷却 {} tick",
                  QixiaProficiency.scaledCooldown(player, techId, base));
            QixiaProficiency.set(player, techId, 100);
            GuomanMod.LOGGER.info("[七侠] 练功自检：熟练 100 → 冷却 {} tick",
                  QixiaProficiency.scaledCooldown(player, techId, base));

            QixiaArts.Art art = QixiaArts.of(QixiaIdentity.HONGMAO);
            QixiaArts.clearCooldown(player, art);
            QixiaQi.fill(player);
            boolean first = QixiaArts.cast(player, art, 1.0F);
            int cd1 = QixiaArts.cooldownTicks(player, art);
            QixiaQi.fill(player);
            boolean second = QixiaArts.cast(player, art, 1.0F);
            int cd2 = QixiaArts.cooldownTicks(player, art);
            GuomanMod.LOGGER.info("[七侠] 练功自检：满熟练连放两剑 {} / {}，冷却 {} / {}，熟练 {}",
                  first, second, cd1, cd2, QixiaProficiency.get(player, techId));

            QixiaProficiency.set(player, techId, 0);
            QixiaArts.clearCooldown(player, art);
            QixiaQi.fill(player);
            QixiaArts.cast(player, art, 1.0F);
            GuomanMod.LOGGER.info("[七侠] 练功自检：零熟练放一剑 → 冷却 {} tick",
                  QixiaArts.cooldownTicks(player, art));

            // 刚才那两剑在镜头正前方留了剑光；把镜头转 180°，桩子立到另一边去，截图才干净
            float yaw = player.getYRot() + 180.0F;
            player.setYRot(yaw);
            player.setYHeadRot(yaw);
            player.setXRot(6.0F);
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), yaw, 6.0F);

            spawnDummy(player);
            dumpNeighbours(player, "放桩后");
         } catch (Throwable error) {
            GuomanMod.LOGGER.warn("[七侠] 练功自检炸了：{}", error.toString());
         }
         return;
      }
      if (t == 100) {
         clearSkillFx();
         return;
      }
      if (t == 117) {
         strike();
         return;
      }
      if (t == 118) {
         Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(),
               msg -> GuomanMod.LOGGER.info("[七侠] 练功自检：木桩截图 {}", msg.getString()));
         return;
      }
      if (t == 124) {
         mc.stop();
      }
   }

   /** 把自检脚本自己放出来的剑气/残留清掉，截图才干净。 */   private static void clearSkillFx() {
      if (trainer == null || !(trainer.level() instanceof ServerLevel level)) {
         return;
      }
      var box = trainer.getBoundingBox().inflate(24.0D);
      int cleared = 0;
      for (var bolt : level.getEntitiesOfClass(
            com.guoman.dimension.volumes.qixia.QixiaSwordBolt.class, box)) {
         bolt.discard();
         cleared++;
      }
      GuomanMod.LOGGER.info("[七侠] 练功自检：清掉残留剑气 {} 道", cleared);
   }

   /** 把附近实体列出来，专治"桩子头顶那几块黑东西到底是什么"。 */
   private static void dumpNeighbours(ServerPlayer player, String tag) {
      if (!(player.level() instanceof ServerLevel level)) {
         return;
      }
      var list = level.getEntities(player, player.getBoundingBox().inflate(8.0D));
      StringBuilder sb = new StringBuilder();
      for (var entity : list) {
         sb.append(entity.getClass().getSimpleName()).append('@')
               .append(String.format("%.1f/%.1f/%.1f", entity.getX(), entity.getY(), entity.getZ()))
               .append(' ');
      }
      GuomanMod.LOGGER.info("[七侠] 练功自检：{} 附近实体 {} 个 → {}", tag, list.size(), sb);
      GuomanMod.LOGGER.info("[七侠] 练功自检：手持 {} / 副手 {}",
            player.getMainHandItem().getItem(), player.getOffhandItem().getItem());
   }

   private static void spawnDummy(ServerPlayer player) {
      if (!(player.level() instanceof ServerLevel level)) {
         return;
      }
      Vec3 look = player.getLookAngle();
      BlockPos spot = BlockPos.containing(player.getX() + look.x * 3.0D, player.getY(),
            player.getZ() + look.z * 3.0D);
      if (!level.getBlockState(spot).isAir() || !level.getBlockState(spot.above()).isAir()) {
         spot = player.blockPosition().relative(player.getDirection(), 2);
      }
      QixiaTrainingDummy made = QixiaTrainingDummy.TYPE.get().create(level);
      if (made == null) {
         GuomanMod.LOGGER.warn("[七侠] 练功自检：木桩造不出来");
         return;
      }
      made.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, player.getYRot(), 0.0F);
      level.addFreshEntity(made);
      dummy = made;
      boolean hit = made.hurt(level.damageSources().playerAttack(player), 7.5F);
      GuomanMod.LOGGER.info("[七侠] 练功自检：木桩立在 {}，一剑 7.5 命中={} 血量={}/{}",
            spot, hit, String.format("%.1f", made.getHealth()), String.format("%.1f", made.getMaxHealth()));
   }

   private static void strike() {
      if (dummy == null || trainer == null || dummy.isRemoved()) {
         GuomanMod.LOGGER.warn("[七侠] 练功自检：要挥第二剑时找不到木桩了");
         return;
      }
      boolean hit = dummy.hurt(dummy.level().damageSources().playerAttack(trainer), 12.5F);
      GuomanMod.LOGGER.info("[七侠] 练功自检：第二剑 12.5 命中={} 血量={}", hit,
            String.format("%.1f", dummy.getHealth()));
   }

   // ------------------------------------------------------------------ 御剑自检（v16.20）

   /**
    * 御剑自检：没学过拒飞、学会就飞、不扣真气不必握剑、创造模式免学。
    *
    * <p>最后真飞一次并升高 25 格，截图里看得到人在天上、脚下有剑光。
    */
   private static void runFlyProbe(Minecraft mc, int t) {
      if (t == 2) {
         mc.options.pauseOnLostFocus = false;
         GuomanMod.LOGGER.info("[七侠] 御剑自检：按键表里 {} 条国漫键位",
               java.util.Arrays.stream(mc.options.keyMappings)
                     .filter(k -> k.getName().startsWith("key.guoman.")).count());
         return;
      }
      if (t == 8) {
         IntegratedServer server = mc.getSingleplayerServer();
         if (server == null) {
            return;
         }
         var players = server.getPlayerList().getPlayers();
         if (players.isEmpty()) {
            return;
         }
         ServerPlayer player = players.get(0);
         try {
            // 探针世界本身是创造模式，所以"生存口径"要用假玩家测：假玩家恒为生存
            ServerLevel level = player.serverLevel();
            var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                  new com.mojang.authlib.GameProfile(
                        java.util.UUID.nameUUIDFromBytes("guoman_yujian_probe".getBytes()), "御剑自检"));
            fake.setPos(player.getX(), player.getY(), player.getZ());
            QixiaSwordFlight.clear(fake);
            fake.getPersistentData().putBoolean(QixiaSwordFlight.LEARNED_KEY, false);
            QixiaQi.set(fake, 0);
            fake.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            fake.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

            boolean noLearnStart = QixiaSwordFlight.start(fake);
            boolean learned = QixiaSwordFlight.learn(fake);
            // 真气 0 + 空手：按新口径照样能起
            boolean startZeroQi = QixiaSwordFlight.start(fake);
            boolean fakeFlying = QixiaSwordFlight.flying(fake)
                  && fake.getAbilities().mayfly && fake.getAbilities().flying;
            int qiLeft = QixiaQi.get(fake);
            QixiaSwordFlight.stop(fake, "自检收剑");
            boolean mayflyOff = !fake.getAbilities().mayfly;
            fake.discard();

            GuomanMod.LOGGER.info("[七侠] 御剑自检：生存口径 · 没学过 起={}（期望 false）| 学={} | "
                        + "真气0+空手 起={} 在飞={} 真气余={}（期望 true/true/0）| 收剑撤掉 mayfly={}",
                  noLearnStart, learned, startZeroQi, fakeFlying, qiLeft, mayflyOff);

            // 创造口径：抹掉学习标记，真人（创造）按一下就该飞
            player.getPersistentData().putBoolean(QixiaSwordFlight.LEARNED_KEY, false);
            QixiaSwordFlight.clear(player);
            boolean creativeCanFly = QixiaSwordFlight.canFly(player);
            QixiaSwordFlight.toggle(player);
            boolean creativeFly = QixiaSwordFlight.flying(player) && player.getAbilities().flying;
            GuomanMod.LOGGER.info("[七侠] 御剑自检：创造口径 · 学会={} 可飞={} 按一下 在飞={}",
                  QixiaSwordFlight.learned(player), creativeCanFly, creativeFly);

            // 升到 25 格高，让截图看得到人在天上
            player.setXRot(38.0F);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            player.connection.teleport(player.getX(), player.getY() + 3.0D, player.getZ(),
                  player.getYRot(), 5.0F);
            GuomanMod.LOGGER.info("[七侠] 御剑自检：升空 → {}", QixiaSwordFlight.describe(player));
         } catch (Throwable error) {
            GuomanMod.LOGGER.warn("[七侠] 御剑自检炸了：{}", error.toString());
         }
         return;
      }
      if (t == 118) {
         Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(),
               msg -> GuomanMod.LOGGER.info("[七侠] 御剑自检：空中截图 {}", msg.getString()));
         return;
      }
      if (t == 124) {
         mc.stop();
      }
   }

   // ------------------------------------------------------------------ 木桩面板自检（v16.49）

   /**
    * 木桩面板自检：真走一遍「服务端 openMenu → 客户端收到 → 截屏」。
    *
    * <p>桩子上先塞好四件铁甲和一柄长虹剑、切到反击，所以图上六个槽都该是满的，
    * 右栏护甲 15、攻击力也该是带剑的数——空槽或数值为 0 就是同步没接上。
    */
   private static void runDummyProbe(Minecraft mc, int t) {
      if (t == 2) {
         mc.options.pauseOnLostFocus = false;
         growWindow(mc);
         return;
      }
      if (t == 8) {
         IntegratedServer server = mc.getSingleplayerServer();
         if (server == null) {
            return;
         }
         var players = server.getPlayerList().getPlayers();
         if (players.isEmpty()) {
            return;
         }
         ServerPlayer player = players.get(0);
         ServerLevel world = player.serverLevel();
         world.setDayTime(6000L);
         BlockPos base = player.blockPosition();
         int topY = Math.min(base.getY() + 120, 250);

         for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
               world.setBlockAndUpdate(new BlockPos(base.getX() + dx, topY - 1, base.getZ() + dz),
                     Blocks.SMOOTH_STONE.defaultBlockState());
            }
         }

         player.connection.teleport((double)base.getX() + 0.5, (double)topY, (double)base.getZ() + 0.5, 0.0F, 10.0F);

         QixiaTrainingDummy made = QixiaTrainingDummy.TYPE.get().create(world);
         if (made == null) {
            GuomanMod.LOGGER.warn("[七侠] 木桩面板自检：木桩造不出来");
            return;
         }
         made.moveTo((double)base.getX() + 0.5, (double)topY, (double)base.getZ() + 2.5, 180.0F, 0.0F);
         world.addFreshEntity(made);
         made.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
         made.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
         made.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
         made.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
         made.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get()));
         made.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
         made.setCounterMode(true);
         QixiaDummyMenu.open(player, made);
         dummy = made;
         GuomanMod.LOGGER.info("[七侠] 木桩面板自检：面板已下发 · 护甲={} 攻击={} 模式={}",
               made.getArmorValue(), made.getAttributeValue(Attributes.ATTACK_DAMAGE), made.counterMode());
         return;
      }
      if (t == 16 && dummy != null) {
         GuomanMod.LOGGER.info("[七侠] 木桩面板自检：十六拍后 服端 护甲={} 护甲属性={} 攻击属性={} 主手={} 胸甲={}",
               dummy.getArmorValue(), dummy.getAttributeValue(Attributes.ARMOR),
               dummy.getAttributeValue(Attributes.ATTACK_DAMAGE),
               dummy.getMainHandItem().getItem(), dummy.getItemBySlot(EquipmentSlot.CHEST).getItem());
         return;
      }
      if (t == 40) {
         GuomanMod.LOGGER.info("[七侠] 木桩面板自检：screen={}",
               mc.screen == null ? "null" : mc.screen.getClass().getSimpleName());
         if (mc.screen instanceof QixiaDummyScreen screen) {
            QixiaDummyMenu menu = screen.getMenu();
            GuomanMod.LOGGER.info("[七侠] 木桩面板自检：槽位 {} 个 · 护甲={} 攻击={} 还手={} 反击={}",
                  menu.slots.size(), menu.armor(), menu.attack(), menu.counterCount(), menu.counterMode());
         }
         return;
      }
      if (t == 46) {
         Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(),
               msg -> GuomanMod.LOGGER.info("[七侠] 木桩面板自检：截图 {}", msg.getString()));
         return;
      }
      if (t == 56) {
         mc.stop();
      }
   }

   // ------------------------------------------------------------------ 熟练→伤害自检（v16.21）

   /**
    * 熟练伤害自检：五档的档名与倍率，再拿桩子真打两剑（熟练 0 与 100）比原始伤害。
    *
    * <p>桩子不吃击退、不消散，挨打只记数——正好当刻度尺用。
    */
   private static void runProfProbe(Minecraft mc, int t) {
      if (t == 2) {
         mc.options.pauseOnLostFocus = false;
         return;
      }
      if (t == 8) {
         IntegratedServer server = mc.getSingleplayerServer();
         if (server == null) {
            return;
         }
         var players = server.getPlayerList().getPlayers();
         if (players.isEmpty()) {
            return;
         }
         ServerPlayer player = players.get(0);
         trainer = player;
         try {
            StringBuilder table = new StringBuilder();
            for (int prof : new int[]{0, 20, 40, 60, 80, 100}) {
               table.append(prof).append("=").append(QixiaProficiency.stageName(prof))
                     .append(" x").append(String.format("%.2f", QixiaProficiency.damageFactor(prof)))
                     .append(" ").append(QixiaProficiency.damageLabel(prof)).append("   ");
            }
            GuomanMod.LOGGER.info("[七侠] 熟练伤害自检：档位表 {}", table.toString().trim());
            GuomanMod.LOGGER.info("[七侠] 熟练伤害自检：屏幕上那行 · 零熟练 [{}] · 半途 [{}] · 满熟练 [{}]",
                  QixiaProficiency.label(0), QixiaProficiency.label(45), QixiaProficiency.label(100));

            spawnDummy(player);
            player.setItemInHand(InteractionHand.MAIN_HAND,
                  new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get()));
            probeArt = QixiaArts.of(QixiaIdentity.HONGMAO);
            QixiaProficiency.set(player, QixiaIdentity.HONGMAO.id(), 0);
            profStage = 0;
            profTry = 0;
            profD0 = -1.0F;
            GuomanMod.LOGGER.info("[七侠] 熟练伤害自检：桩已就位，之后每 3 tick 放一剑（刚生成时桩可能还没进实体索引）");
         } catch (Throwable error) {
            GuomanMod.LOGGER.warn("[七侠] 熟练伤害自检炸了：{}", error.toString());
         }
         return;
      }
      if (profStage == 2) {
         if (t == 60) {
            Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(),
                  msg -> GuomanMod.LOGGER.info("[七侠] 熟练伤害自检：截图 {}", msg.getString()));
         } else if (t == 66) {
            mc.stop();
         }
         return;
      }
      if (probeArt == null || profStage < 0 || t < 10 || t % 3 != 0) {
         return;
      }
      IntegratedServer server = mc.getSingleplayerServer();
      if (server == null || server.getPlayerList().getPlayers().isEmpty()) {
         return;
      }
      ServerPlayer player = server.getPlayerList().getPlayers().get(0);
      try {
         QixiaArts.clearCooldown(player, probeArt);
         QixiaQi.fill(player);
         QixiaTrainingDummy.LAST_HIT = 0.0F;
         boolean cast = QixiaArts.cast(player, probeArt, 1.0F);
         float hit = QixiaTrainingDummy.LAST_HIT;
         int wantProf = profStage == 0 ? 0 : 100;
         if (hit > 0.0F) {
            if (profStage == 0) {
               profD0 = hit;
               GuomanMod.LOGGER.info("[七侠] 熟练伤害自检：熟练 0 一剑 放出={} 桩吃伤={}（第 {} 次打上）",
                     cast, String.format("%.2f", hit), profTry + 1);
               profStage = 1;
               profTry = 0;
               QixiaProficiency.set(player, QixiaIdentity.HONGMAO.id(), 100);
            } else {
               GuomanMod.LOGGER.info("[七侠] 熟练伤害自检：熟练 100 一剑 放出={} 桩吃伤={}（第 {} 次打上）",
                     cast, String.format("%.2f", hit), profTry + 1);
               GuomanMod.LOGGER.info("[七侠] 熟练伤害自检：熟练 0 = {} → 熟练 100 = {}，倍率={}（期望 1.40），"
                           + "单发多出 {} · 桩累计挨 {} 下",
                     String.format("%.2f", profD0), String.format("%.2f", hit),
                     String.format("%.2f", profD0 <= 0.0F ? 0.0F : hit / profD0),
                     String.format("%.2f", hit - profD0), QixiaTrainingDummy.HIT_COUNT);
               profStage = 2;
            }
         } else {
            profTry++;
            if (profTry >= 6) {
               GuomanMod.LOGGER.warn("[七侠] 熟练伤害自检：熟练 {} 连放 6 次都没落到桩上，停在这里", wantProf);
               profStage = 2;
            }
         }
      } catch (Throwable error) {
         GuomanMod.LOGGER.warn("[七侠] 熟练伤害自检打桩时炸了：{}", error.toString());
         profStage = 2;
      }
   }
}
