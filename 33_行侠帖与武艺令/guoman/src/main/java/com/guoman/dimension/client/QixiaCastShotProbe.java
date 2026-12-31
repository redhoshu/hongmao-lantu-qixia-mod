package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.rig.RigModel;
import com.guoman.dimension.client.rig.RigProfile;
import com.guoman.dimension.client.rig.RigProfiles;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastRole;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 三套新骨骼的实机验脸（只在 {@code GUOMAN_CAST_PROBE=1} 时动作）。
 *
 * <p>骨骼最容易出的错不是崩，是"脚陷进地里""脸朝后""某个零件飘在外面"，
 * 这几种只有真摆到镜头前才知道。所以这里在 y=200 现搭一块石台，把三只配角
 * 一字排开，让它们自己转身转一圈拍正面/侧面/背面，再补一张低头近景看脚。
 *
 * <p>数值也一并打出来：模型高、脚偏移、算出来的缩放、实体碰撞箱、
 * 配方里配的动画在 rig 里存不存在。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaCastShotProbe {

    private static final boolean ON = "1".equals(System.getenv("GUOMAN_CAST_PROBE"));

    private static final QixiaCastRole[] ROLES = {
            QixiaCastRole.MO_JIAO_XIAOBING,
            QixiaCastRole.ZI_TU_SHINV,
            QixiaCastRole.DA_BEN_GANNIAN,
    };

    /** 石台台面所在高度，实体脚底就踩在这上面。 */
    private static final int GROUND_Y = 199;
    private static final double FEET_Y = GROUND_Y + 1.0D;

    private static int ticks;
    private static int phase;
    private static double px;
    private static double pz;
    private static final List<Integer> IDS = new ArrayList<>();

    private QixiaCastShotProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ON) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            ticks = 0;
            phase = 0;
            IDS.clear();
            return;
        }
        ticks++;
        if (phase == 0 && ticks == 3) {
            growWindow(mc);
            mc.options.gamma().set(1.0D);
            setup(mc);
            next(1);
        } else if (phase == 1 && ticks == 14) {
            shot(mc, "空镜");
        } else if (phase == 1 && ticks == 20) {
            spawnAll(mc);
            next(2);
        } else if (phase == 2 && ticks == 16) {
            report(mc);
        } else if (phase == 2 && ticks == 26) {
            shot(mc, "正面");
            next(3);
        } else if (phase == 3 && ticks == 4) {
            face(mc, 90.0F);
            next(4);
        } else if (phase == 4 && ticks == 12) {
            shot(mc, "侧面");
            next(5);
        } else if (phase == 5 && ticks == 4) {
            face(mc, 180.0F);
            next(6);
        } else if (phase == 6 && ticks == 12) {
            shot(mc, "背面");
            next(7);
        } else if (phase == 7 && ticks == 4) {
            face(mc, 0.0F);
            swing(mc);
            next(8);
        } else if (phase == 8 && ticks == 8) {
            shot(mc, "出手");
            closeup(mc);
            next(9);
        } else if (phase == 9 && ticks == 14) {
            shot(mc, "近景脚");
            next(10);
        } else if (phase == 10 && ticks == 4) {
            // 那块白色平板到底是挂在谁身上的？把三只一个个撤掉看板子跟不跟着走
            cam(mc);
            next(11);
        } else if (phase == 11 && ticks == 8) {
            hideRole(mc, QixiaCastRole.DA_BEN_GANNIAN);
        } else if (phase == 11 && ticks == 10) {
            cam(mc);
        } else if (phase == 11 && ticks == 20) {
            shot(mc, "去掉干娘");
            next(12);
        } else if (phase == 12 && ticks == 8) {
            hideRole(mc, QixiaCastRole.ZI_TU_SHINV);
        } else if (phase == 12 && ticks == 10) {
            cam(mc);
        } else if (phase == 12 && ticks == 20) {
            shot(mc, "只剩小兵");
            next(13);
        } else if (phase == 13 && ticks == 20) {
            // 空镜里就有的那两条白色横杠：方块射线已经排除地形，剩下最像的是云层，
            // 直接把云关掉再拍一张对照
            if (mc.player != null) {
                GuomanMod.LOGGER.info("[CAST] 玩家眼高 {}", String.format("%.1f", mc.player.getEyeY()));
            }
            next(14);
        } else if (phase == 14 && ticks == 6) {
            // 往后撤 40 格再拍：如果那两条白杠几乎不长，说明它在几百格外（云层），
            // 如果明显变大，就是近处的东西
            if (mc.player != null) {
                mc.player.setPos(px, FEET_Y, pz + 40.0D);
                mc.player.setYRot(180.0F);
                mc.player.setXRot(-4.0F);
            }
            next(15);
        } else if (phase == 15 && ticks == 10) {
            shot(mc, "后退40格");
            next(16);
        } else if (phase == 16 && ticks == 20) {
            GuomanMod.LOGGER.info("[CAST] 收工");
            mc.stop();
        }
    }

    private static void next(int p) {
        phase = p;
        ticks = 0;
    }

    private static ServerLevel serverLevel(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || mc.level == null) {
            return null;
        }
        ResourceKey<net.minecraft.world.level.Level> key =
                ResourceKey.create(Registries.DIMENSION, mc.level.dimension().location());
        return server.getLevel(key);
    }

    /** 搭台子、把玩家摆到台前、生成三只配角。 */
    private static void setup(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        ServerLevel level = serverLevel(mc);
        if (server == null || level == null) {
            GuomanMod.LOGGER.warn("[CAST] 拿不到服务端世界");
            return;
        }
        px = Math.floor(mc.player.getX()) + 0.5D;
        pz = Math.floor(mc.player.getZ()) + 0.5D;

        // 骨骼侧数值在客户端线程读，资源管理器不跨线程
        for (QixiaCastRole role : ROLES) {
            String rig = role.rig();
            RigProfile profile = rig == null ? null : RigProfiles.of(rig);
            RigModel model = rig == null ? null
                    : RigModel.get(ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "rig/" + rig + ".json"));
            if (model == null || profile == null) {
                GuomanMod.LOGGER.warn("[CAST] {} rig={} 模型没读出来（profile={}）",
                        role.id(), rig, profile == null ? "null" : "ok");
                continue;
            }
            float scale = profile.targetHeight() * 16.0F / model.height();
            GuomanMod.LOGGER.info("[CAST] {} rig={} 模型高{} 脚{} 骨{} 图{}x{} 目标高{} 缩放{} 贴图{} 出生箱{}x{}",
                    role.id(), rig,
                    String.format("%.2f", model.height()), String.format("%.2f", model.foot()),
                    model.bones().length, model.texWidth(), model.texHeight(),
                    String.format("%.2f", profile.targetHeight()), String.format("%.3f", scale),
                    RigProfiles.texture(rig),
                    String.format("%.2f", role.width()), String.format("%.2f", role.height()));
            StringBuilder missing = new StringBuilder();
            checkClip(model, profile.idle(), missing);
            checkClip(model, profile.walk(), missing);
            checkClip(model, profile.run(), missing);
            checkClip(model, profile.attack(), missing);
            checkClip(model, profile.hurt(), missing);
            checkClip(model, profile.death(), missing);
            checkClip(model, profile.special(), missing);
            if (missing.length() > 0) {
                GuomanMod.LOGGER.warn("[CAST] {} 配方里这些动画在 rig 里找不到：{}", role.id(), missing);
            }
        }

        final double baseX = px;
        final double baseZ = pz;
        server.execute(() -> {
            level.setDayTime(6000L);
            // 石台：玩家脚下到身前 12 格，宽 13 格
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -13; dz <= 3; dz++) {
                    level.setBlockAndUpdate(new BlockPos((int) baseX + dx, GROUND_Y, (int) baseZ + dz),
                            Blocks.SMOOTH_STONE.defaultBlockState());
                }
            }
            if (level.getPlayerByUUID(mc.player.getUUID()) instanceof ServerPlayer sp) {
                sp.teleportTo(baseX, FEET_Y, baseZ);
                sp.setYRot(180.0F);
                sp.setYHeadRot(180.0F);
                sp.setXRot(-4.0F);
                sp.connection.teleport(baseX, FEET_Y, baseZ, 180.0F, -4.0F);
            }
            // 存档里可能留着上一轮探针的剑气/木桩，先清场，免得截图里多出白色的板子
            int cleared = clearYard(level, baseX, baseZ);
            GuomanMod.LOGGER.info("[CAST] 清场 {} 个旧实体", cleared);
        });
        // 客户端先跟上，免得镜头还在几百格外的半空
        mc.player.setPos(px, FEET_Y, pz);
        mc.player.setYRot(180.0F);
        mc.player.setYHeadRot(180.0F);
        mc.player.setXRot(-4.0F);
    }

    /** 把拍摄场里除玩家以外的东西全清掉：旧配角、训练木桩、残留剑气弹。返回清掉几个。 */
    private static int clearYard(ServerLevel level, double baseX, double baseZ) {
        AABB yard = new AABB(baseX - 24.0D, FEET_Y - 10.0D, baseZ - 30.0D,
                baseX + 24.0D, FEET_Y + 16.0D, baseZ + 12.0D);
        int cleared = 0;
        for (net.minecraft.world.entity.Entity e : level.getEntitiesOfClass(
                net.minecraft.world.entity.Entity.class, yard)) {
            if (e instanceof ServerPlayer) {
                continue;
            }
            e.discard();
            cleared++;
        }
        return cleared;
    }

    /** 三只配角一字排开。清场与拍照分开，是为了先拍一张空镜对照。 */
    private static void spawnAll(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        ServerLevel level = serverLevel(mc);
        if (server == null || level == null) {
            return;
        }
        final double baseX = px;
        final double baseZ = pz;
        server.execute(() -> {
            IDS.clear();
            // setup 里那次清场常常打在"区块还没加载完"的空窗上（getEntitiesOfClass 返回 0），
            // 旧实体等区块落盘后才冒出来，结果镜头里叠了两排人。这里再清一次，这次区块肯定已经好了。
            int again = clearYard(level, baseX, baseZ);
            if (again > 0) {
                GuomanMod.LOGGER.info("[CAST] 补清 {} 个旧实体", again);
            }
            for (int i = 0; i < ROLES.length; i++) {
                double side = (i - (ROLES.length - 1) / 2.0D) * 2.4D;
                Vec3 at = new Vec3(baseX + side, FEET_Y, baseZ - 5.5D);
                QixiaCastEntity cast = QixiaCastSystem.spawnAt(level, ROLES[i], at, 0.0F);
                if (cast == null) {
                    GuomanMod.LOGGER.warn("[CAST] 生不出来 {}", ROLES[i].id());
                    continue;
                }
                cast.setNoAi(true);
                cast.setInvulnerable(true);
                cast.setNoGravity(true);
                cast.setPersistenceRequired();
                cast.setYRot(0.0F);
                cast.setYHeadRot(0.0F);
                cast.setYBodyRot(0.0F);
                IDS.add(cast.getId());
            }
            // 这一轮新建的之外，场里还有没有别的配角：有就清掉（上一轮存档里留下来的幽灵）
            AABB yard = new AABB(baseX - 24.0D, FEET_Y - 10.0D, baseZ - 30.0D,
                    baseX + 24.0D, FEET_Y + 16.0D, baseZ + 12.0D);
            int ghosts = 0;
            for (QixiaCastEntity e : level.getEntitiesOfClass(QixiaCastEntity.class, yard)) {
                if (!IDS.contains(e.getId())) {
                    e.discard();
                    ghosts++;
                }
            }
            if (ghosts > 0) {
                GuomanMod.LOGGER.info("[CAST] 清掉 {} 只幽灵配角", ghosts);
            }
            GuomanMod.LOGGER.info("[CAST] 台面 y={}，摆好 {} 只，玩家 {}", FEET_Y, IDS.size(),
                    String.format("%.1f,%.1f,%.1f", baseX, FEET_Y, baseZ));
        });
    }

    private static void checkClip(RigModel model, String clip, StringBuilder missing) {
        if (clip == null || clip.isEmpty()) {
            return;
        }
        if (!model.has(clip)) {
            if (missing.length() > 0) {
                missing.append('/');
            }
            missing.append(clip);
        }
    }

    private static void report(Minecraft mc) {
        // 台面上方三格内不该有东西，有就说明白板子是方块不是模型
        StringBuilder solid = new StringBuilder();
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -10; dz <= 2; dz++) {
                for (int dy = 1; dy <= 3; dy++) {
                    BlockPos bp = new BlockPos((int) Math.floor(px) + dx, GROUND_Y + dy, (int) Math.floor(pz) + dz);
                    if (!mc.level.getBlockState(bp).isAir()) {
                        solid.append(bp.toShortString()).append('=').append(dy).append(';');
                    }
                }
            }
        }
        GuomanMod.LOGGER.info("[CAST] 台面上方非空气方块 {}", solid.length() == 0 ? "none" : solid.toString());
        AABB box = new AABB(px - 12, FEET_Y - 3, pz - 16, px + 12, FEET_Y + 4, pz + 6);
        for (net.minecraft.world.entity.Entity e : mc.level.getEntitiesOfClass(
                net.minecraft.world.entity.Entity.class, box)) {
            GuomanMod.LOGGER.info("[CAST] 场上 {} @ {} 类={}", e.getType().toShortString(),
                    String.format("%.1f,%.1f,%.1f", e.getX(), e.getY(), e.getZ()),
                    e.getClass().getSimpleName());
        }
        List<QixiaCastEntity> found = mc.level.getEntitiesOfClass(QixiaCastEntity.class, box);
        GuomanMod.LOGGER.info("[CAST] 镜头里数到 {} 只", found.size());
        for (QixiaCastEntity e : found) {
            String modelId = e.modelId();
            GuomanMod.LOGGER.info("[CAST] {} 皮肤='{}' 骨={} 脚y={} 箱{}x{} 眼高{}",
                    e.getType().toShortString(), modelId,
                    e.role().rig(),
                    String.format("%.3f", e.getY()),
                    String.format("%.2f", e.getBbWidth()), String.format("%.2f", e.getBbHeight()),
                    String.format("%.2f", e.getEyeHeight()));
        }
    }

    private static void face(Minecraft mc, float yaw) {
        MinecraftServer server = mc.getSingleplayerServer();
        ServerLevel level = serverLevel(mc);
        if (server == null || level == null) {
            return;
        }
        List<Integer> ids = List.copyOf(IDS);
        server.execute(() -> {
            for (int id : ids) {
                if (level.getEntity(id) instanceof Mob mob) {
                    mob.setYRot(yaw);
                    mob.setYHeadRot(yaw);
                    mob.setYBodyRot(yaw);
                    mob.yRotO = yaw;
                    mob.yHeadRotO = yaw;
                    mob.yBodyRotO = yaw;
                }
            }
        });
        GuomanMod.LOGGER.info("[CAST] 转向 {}", yaw);
    }

    private static void swing(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        ServerLevel level = serverLevel(mc);
        if (server == null || level == null) {
            return;
        }
        List<Integer> ids = List.copyOf(IDS);
        server.execute(() -> {
            int n = 0;
            for (int id : ids) {
                if (level.getEntity(id) instanceof Mob mob) {
                    mob.swing(InteractionHand.MAIN_HAND, true);
                    n++;
                }
            }
            GuomanMod.LOGGER.info("[CAST] 出手 {} 只", n);
        });
    }

    private static void closeup(Minecraft mc) {
        double z = pz - 3.2D;
        mc.player.setPos(px, FEET_Y, z);
        mc.player.setXRot(12.0F);
    }

    private static void restoreCam(Minecraft mc) {
        mc.player.setPos(px, FEET_Y, pz);
        mc.player.setYRot(180.0F);
        mc.player.setXRot(-4.0F);
    }

    /** 每拍一张前都重新摆一次机位，别指望上一次的 setPos 还留着。 */
    private static void cam(Minecraft mc) {
        mc.player.setPos(px, FEET_Y, pz);
        mc.player.setYRot(180.0F);
        mc.player.setYHeadRot(180.0F);
        mc.player.setXRot(-4.0F);
    }

    /** 按角色撤掉一只，同时从 IDS 里摘掉，免得后面再对它动手。 */
    private static void hideRole(Minecraft mc, QixiaCastRole role) {
        MinecraftServer server = mc.getSingleplayerServer();
        ServerLevel level = serverLevel(mc);
        if (server == null || level == null) {
            return;
        }
        List<Integer> ids = List.copyOf(IDS);
        server.execute(() -> {
            int n = 0;
            for (int id : ids) {
                if (level.getEntity(id) instanceof QixiaCastEntity e && e.role() == role) {
                    e.discard();
                    n++;
                }
            }
            GuomanMod.LOGGER.info("[CAST] 撤掉 {} 只 {}", n, role.id());
        });
    }

    /** 沿视线扇面打射线，把打到的第一块非空气方块打出来，看白色横杠是不是远处地形。 */
    private static void scanRays(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            return;
        }
        net.minecraft.world.phys.Vec3 eye = mc.player.getEyePosition();
        java.util.LinkedHashMap<String, String> hits = new java.util.LinkedHashMap<>();
        for (float yaw = 150.0F; yaw <= 210.0F; yaw += 2.0F) {
            for (float pitch = -14.0F; pitch <= 2.0F; pitch += 2.0F) {
                double y = Math.toRadians(yaw);
                double p = Math.toRadians(pitch);
                double dx = -Math.sin(y) * Math.cos(p);
                double dy = -Math.sin(p);
                double dz = Math.cos(y) * Math.cos(p);
                for (double t = 1.0D; t < 180.0D; t += 0.5D) {
                    net.minecraft.core.BlockPos bp = net.minecraft.core.BlockPos.containing(
                            eye.x + dx * t, eye.y + dy * t, eye.z + dz * t);
                    net.minecraft.world.level.block.state.BlockState st = mc.level.getBlockState(bp);
                    if (!st.isAir()) {
                        String key = bp.toShortString() + " " + st.getBlock().getName().getString();
                        if (!hits.containsKey(key)) {
                            hits.put(key, String.format("yaw%.0f/pitch%.0f 距离%.1f", yaw, pitch, t));
                        }
                        break;
                    }
                }
            }
        }
        int n = 0;
        for (var e : hits.entrySet()) {
            if (n++ >= 12) {
                break;
            }
            GuomanMod.LOGGER.info("[CAST] 射线命中 {}  {}", e.getKey(), e.getValue());
        }
        if (hits.isEmpty()) {
            GuomanMod.LOGGER.info("[CAST] 射线一百八十格内全是空气");
        }
    }

    private static void shot(Minecraft mc, String tag) {
        GuomanMod.LOGGER.info("[CAST] {} 截图…", tag);
        Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg ->
                GuomanMod.LOGGER.info("[CAST] {} {}", tag, msg.getString()));
    }

    private static void growWindow(Minecraft mc) {
        try {
            mc.getWindow().getClass()
                    .getMethod("setWindowed", int.class, int.class)
                    .invoke(mc.getWindow(), 1280, 800);
        } catch (Throwable ignored) {
            GuomanMod.LOGGER.info("[CAST] 窗口撑不开，按原尺寸出图");
        }
        mc.options.guiScale().set(2);
        mc.resizeDisplay();
    }
}