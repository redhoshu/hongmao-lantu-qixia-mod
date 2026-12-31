package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntities;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import com.guoman.dimension.volumes.qixia.mount.QixiaQilinSystem;
import com.guoman.dimension.volumes.qixia.npc.QixiaElder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色模型自检（只在 {@code GUOMAN_RIG_PROBE=1} 时动作，v12）。
 *
 * <p>骨头模型最容易出的错不是崩，是"看着像个零件"：贴图对不上、朝向反了、
 * 动起来关节断成两截。这种错只有真把它摆到面前看一眼才知道，所以这里把八只
 * 实体排成两排、各截一张站姿、一张出手。
 *
 * <p>实体走一体机服务端生成（客户端直接 addFreshEntity 的假实体在 1.21 里
 * 不会进实体表，渲染都轮不到），生成完顺手把时间拨到正午，不然夜里一片黑。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaRigProbe {

    private static int ticks;
    private static int phase;
    private static final List<EntityType<?>> TYPES = new ArrayList<>();
    private static final List<Integer> IDS = new ArrayList<>();

    private QixiaRigProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_RIG_PROBE"))) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            ticks = 0;
            phase = 0;
            TYPES.clear();
            IDS.clear();
            return;
        }
        ticks++;
        if (phase == 0 && ticks == 3) {
            growWindow(mc);
            mc.options.gamma().set(1.0);
            phase = 1;
            ticks = 0;
        } else if (phase == 1 && ticks == 4) {
            lineup(mc);
            GuomanMod.LOGGER.info("[七侠] 模型自检：摆好 {} 只", IDS.size());
        } else if (phase == 1 && ticks == 45) {
            shot(mc, "站姿");
            phase = 2;
            ticks = 0;
        } else if (phase == 2 && ticks == 4) {
            MinecraftServer server = mc.getSingleplayerServer();
            ServerLevel level = serverLevel(mc);
            if (server != null && level != null) {
                List<Integer> ids = List.copyOf(IDS);
                server.execute(() -> {
                    int swung = 0;
                    for (int id : ids) {
                        if (level.getEntity(id) instanceof Mob mob) {
                            mob.swing(InteractionHand.MAIN_HAND, true);
                            swung++;
                        }
                    }
                    GuomanMod.LOGGER.info("[七侠] 模型自检：出手 {} 只", swung);
                });
            }
        } else if (phase == 2 && ticks == 12) {
            shot(mc, "出手");
            phase = 3;
            ticks = 0;
        } else if (phase == 3 && ticks == 26) {
            GuomanMod.LOGGER.info("[七侠] 模型自检：收工");
            mc.stop();
        }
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

    private static void lineup(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        ServerLevel level = serverLevel(mc);
        if (server == null || level == null) {
            GuomanMod.LOGGER.warn("[七侠] 模型自检：拿不到服务端世界");
            return;
        }

        Vec3 look = mc.player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        if (flat.lengthSqr() < 0.001) {
            flat = new Vec3(0.0, 0.0, 1.0);
        }
        flat = flat.normalize();
        Vec3 right = new Vec3(-flat.z, 0.0, flat.x);
        Vec3 base = mc.player.position().add(flat.scale(8.0));
        // 抬到高空摆台：probe 存档在室内，原地排会被石墙挡成一堵灰墙
        double feetY = 320.0;
        float yaw = mc.player.getYRot() + 180.0F;

        TYPES.clear();
        // 四个体型各不相同的角色并排：验证握剑位置是不是都贴手
        TYPES.add(com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities.type(
                com.guoman.dimension.volumes.qixia.QixiaIdentity.DABEN));
        TYPES.add(com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities.type(
                com.guoman.dimension.volumes.qixia.QixiaIdentity.TIAOTIAO));
        TYPES.add(com.guoman.dimension.volumes.qixia.cast.QixiaCastEntities.type(
                com.guoman.dimension.volumes.qixia.cast.QixiaCastRole.MA_SANNIANG));


        // v16.51：七侠与马三娘也要上台——手持真武器的姿态只在这些人身上看得出来
        TYPES.add(com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities.type(
                com.guoman.dimension.volumes.qixia.QixiaIdentity.HONGMAO));





        // 摆位置算在客户端，真正生成必须回服务端线程，不然实体表会被两个线程同时改
        List<Vec3> spots = new ArrayList<>();
        int perRow = 4;
        for (int i = 0; i < TYPES.size(); i++) {
            int row = i / perRow;
            int col = i % perRow;
            double side = (col - (perRow - 1) / 2.0) * 1.4;
            spots.add(base.add(right.scale(side)).add(flat.scale(row * 5.0)));
        }
        Vec3 camBase = base;
        Vec3 camDir = flat;
        List<EntityType<?>> types = List.copyOf(TYPES);
        server.execute(() -> {
            level.setDayTime(6000L);
            IDS.clear();
            // 上一轮探针留下的同款实体先清掉，不然画面里一堆重复的虹猫，看不清谁是谁
            for (Mob old : level.getEntitiesOfClass(Mob.class,
                    new net.minecraft.world.phys.AABB(camBase.x - 24, 300, camBase.z - 24,
                            camBase.x + 24, 340, camBase.z + 24))) {
                old.discard();
            }
            for (int i = 0; i < types.size(); i++) {
                net.minecraft.world.entity.Entity created = types.get(i).create(level);
                if (!(created instanceof Mob mob)) {
                    continue;
                }
                Vec3 pos = spots.get(i);
                mob.moveTo(pos.x, feetY, pos.z, yaw, 0.0F);
                mob.setYHeadRot(yaw);
                mob.setNoAi(true);
                mob.setInvulnerable(true);
                if (!level.addFreshEntity(mob)) {
                    GuomanMod.LOGGER.warn("[七侠] 模型自检：生不出来 {}", mob.getType());
                    continue;
                }
                // 站桩不会触发 aiStep 里的配装，得手动发一次兵器
                com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout.ensure(mob);
                GuomanMod.LOGGER.info("[七侠] 兵器：{} 手持 {}", mob.getType().getDescription().getString(),
                        mob.getMainHandItem().getHoverName().getString());
                IDS.add(mob.getId());
                GuomanMod.LOGGER.info("[七侠] 模型自检：{} @ {}", mob.getType().getDescription().getString(),
                        String.format("%.1f,%.1f,%.1f", pos.x, feetY, pos.z));
            }
            // 相机架到阵列正前方上空，谁也挡不住
            if (level.getServer() != null && !level.getServer().getPlayerList().getPlayers().isEmpty()) {
                net.minecraft.server.level.ServerPlayer sp = level.getServer().getPlayerList().getPlayers().get(0);
                Vec3 target = spots.isEmpty() ? camBase : spots.get(0);
                Vec3 cam = new Vec3(target.x - camDir.x * 5.0, 321.8, target.z - camDir.z * 5.0);
                // 机位必须真的对准那一位，不然人挤出画面（上一版就是靠玩家旧朝向瞎眼拍的）
                double vx = target.x - cam.x;
                double vy = 321.2 - cam.y;
                double vz = target.z - cam.z;
                float camYaw = (float) (Math.toDegrees(Math.atan2(vz, vx)) - 90.0D);
                float camPitch = (float) -Math.toDegrees(Math.atan2(vy, Math.sqrt(vx * vx + vz * vz)));
                sp.teleportTo(level, cam.x, cam.y, cam.z, camYaw, camPitch);
                GuomanMod.LOGGER.info("[七侠] 模型自检：相机 @ {}",
                        String.format("%.1f,%.1f,%.1f", cam.x, cam.y, cam.z));
            }
        });
        // 第三人称：让玩家也举起同一把剑，对照原版手持渲染是否正常
        mc.player.setXRot(-6.0F);
    }

    private static void shot(Minecraft mc, String tag) {
        GuomanMod.LOGGER.info("[七侠] 模型自检：{} 截图…", tag);
        if (mc.level != null && mc.player != null) {
            int seen = 0;
            for (int id : IDS) {
                if (mc.level.getEntity(id) != null) {
                    seen++;
                }
            }
            GuomanMod.LOGGER.info("[七侠] 模型自检：客户端看得见 {} / {} 只，可见实体总数 {}",
                    seen, IDS.size(), mc.level.entitiesForRendering().spliterator().estimateSize());
        }
        Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg ->
                GuomanMod.LOGGER.info("[七侠] 模型自检：{} {}", tag, msg.getString()));
    }

    private static void growWindow(Minecraft mc) {
        try {
            mc.getWindow().getClass()
                    .getMethod("setWindowed", int.class, int.class)
                    .invoke(mc.getWindow(), 1280, 800);
        } catch (Throwable ignored) {
            GuomanMod.LOGGER.info("[七侠] 模型自检：窗口撑不开，按原尺寸出图");
        }
        mc.options.guiScale().set(2);
        mc.resizeDisplay();
    }
}











