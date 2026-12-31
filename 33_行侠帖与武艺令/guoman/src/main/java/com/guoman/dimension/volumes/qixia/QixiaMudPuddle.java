package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.Echoes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 水桶浇土（v16.37）：拿装满水的水桶右键泥土，泥就成泥巴，桶里的水不洒。
 *
 * <p>为什么加这个：原版只有"水瓶右键泥土"一条路，一瓶换一块。一座塔要三十二块泥砖，
 * 一路折算下去是一百二十八次泥土变泥巴、再加十几次合成——盖一座塔先浇半天土，这不合理。
 * 水桶一次装三瓶的水，就让它管一片地。
 *
 * <p>桶不消耗也不变空：倒的是水，水不该凭空没了，泥也不该白变。
 */
@EventBusSubscriber(modid = "guoman")
public final class QixiaMudPuddle {

    private QixiaMudPuddle() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        ItemStack held = event.getItemStack();
        if (!held.is(Items.WATER_BUCKET) || player.isSpectator()) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!softEarth(state)) {
            return;
        }
        if (level.isClientSide) {
            // 客户端只表态、不拦：拦下来这个包就发不出去，服务端永远改不了方块
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        level.setBlockAndUpdate(pos, Blocks.MUD.defaultBlockState());
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.0F);
        if (level instanceof ServerLevel server) {
            Echoes.send(server, ParticleTypes.SPLASH,
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    12, 0.35, 0.1, 0.35, 0.02);
        }
        // 桶原样留在手上：这就是"水不洒"
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** 浇得动的土：泥土、砂土、缠根泥土，连带草的也一并算。 */
    public static boolean softEarth(BlockState state) {
        return state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.GRASS_BLOCK);
    }
}
