package com.guoman.dimension.client;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaBlocks;
import com.guoman.dimension.volumes.qixia.QixiaDimension;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * 同心镜自检（只在 {@code GUOMAN_MIRROR_PROBE=1} 时动作）。
 *
 * <p>四段：拿到镜子 → 按原版路径右键开紫光门 → 数门前实到的裂缝格数 → 把人挪进门里
 * → 等服务端把他送进次元 → 记落点、截一张图、退游戏。
 *
 * <p>这一步比"看代码对不对"重要：门的传送是靠 {@code entityInside} 蓄力 30 tick 触发的，
 * 只有真的站进去才会发生，所以自检必须把人放进去。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaMirrorProbe {

    private static int ticks = -1;
    private static int phase = 0;
    private static BlockPos gate = null;

    private QixiaMirrorProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_MIRROR_PROBE"))) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameMode == null) {
            ticks = -1;
            phase = 0;
            return;
        }
        ticks++;

        switch (phase) {
            case 0 -> {
                if (mc.player.getMainHandItem().is(QixiaItems.MIRROR.get())) {
                    phase = 1;
                    ticks = 0;
                    GuomanMod.LOGGER.info("[七侠] 同心镜自检：镜子已到手");
                }
            }
            case 1 -> {
                if (ticks == 20) {
                    var result = mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                    GuomanMod.LOGGER.info("[七侠] 同心镜自检：右键={}", result);
                } else if (ticks == 24) {
                    gate = findGate(mc);
                    GuomanMod.LOGGER.info("[七侠] 同心镜自检：门前裂缝格={} 位置={}",
                            gate == null ? 0 : countGate(mc, gate), gate);
                    if (gate == null) {
                        phase = 3;
                        ticks = 0;
                        return;
                    }
                    // 把人放进门口（脚下那一格）
                    mc.player.setPos(gate.getX() + 0.5D, gate.getY(), gate.getZ() + 0.5D);
                    phase = 2;
                    ticks = 0;
                }
            }
            case 2 -> {
                if (mc.level.dimension().equals(QixiaDimension.DIMENSION)) {
                    GuomanMod.LOGGER.info("[七侠] 同心镜自检：已入次元 维度={} 落点={}",
                            mc.level.dimension().location(), mc.player.blockPosition());
                    phase = 3;
                    ticks = 0;
                } else if (ticks > 120) {
                    GuomanMod.LOGGER.warn("[七侠] 同心镜自检：门没把人送走（维度={} 坐标={}）",
                            mc.level.dimension().location(), mc.player.blockPosition());
                    phase = 3;
                    ticks = 0;
                } else if (gate != null) {
                    // 门可能悬在坎上，人一放进去就掉出去；每 tick 把人钉回门里，直到服务端接手
                    mc.player.setPos(gate.getX() + 0.5D, gate.getY(), gate.getZ() + 0.5D);
                    mc.player.setDeltaMovement(0.0D, 0.0D, 0.0D);
                    mc.player.fallDistance = 0.0F;
                }
            }
            case 3 -> {
                if (ticks == 30) {
                    Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg ->
                            GuomanMod.LOGGER.info("[七侠] 同心镜自检：截图 {}", msg.getString()));
                } else if (ticks == 90) {
                    GuomanMod.LOGGER.info("[七侠] 同心镜自检：收工");
                    mc.stop();
                }
            }
            default -> {
            }
        }
    }

    /** 玩家身前 6 格内找一块裂缝，返回脚底那一格。 */
    private static BlockPos findGate(Minecraft mc) {
        BlockPos base = mc.player.blockPosition();
        BlockPos best = null;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                for (int dy = 0; dy <= 3; dy++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    if (mc.level.getBlockState(p).getBlock() instanceof QixiaBlocks.QixiaRiftBlock) {
                        if (best == null || p.distSqr(base) < best.distSqr(base)) {
                            best = p;
                        }
                    }
                }
            }
        }
        // 降到这一列最底的一格，免得把人放在门框顶上
        while (best != null
                && mc.level.getBlockState(best.below()).getBlock() instanceof QixiaBlocks.QixiaRiftBlock) {
            best = best.below();
        }
        return best;
    }

    private static int countGate(Minecraft mc, BlockPos around) {
        int n = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (mc.level.getBlockState(around.offset(dx, dy, dz)).getBlock()
                            instanceof QixiaBlocks.QixiaRiftBlock) {
                        n++;
                    }
                }
            }
        }
        return n;
    }
}
