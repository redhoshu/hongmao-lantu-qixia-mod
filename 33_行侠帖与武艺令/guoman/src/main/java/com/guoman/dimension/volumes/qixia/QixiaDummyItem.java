package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 练功木桩的放置物（v16.19）：对着地面右键，就地立一根。
 *
 * <p>落地先把脚下垫实、头上空出来——桩子半截埋进台阶里就打不着了。
 */
public class QixiaDummyItem extends Item {

    public QixiaDummyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos base = context.getClickedPos().relative(context.getClickedFace());
        BlockState below = level.getBlockState(base);
        if (!below.isAir() && !below.canBeReplaced()) {
            return InteractionResult.FAIL;
        }
        if (!level.getBlockState(base.above()).isAir()) {
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            QixiaTrainingDummy dummy = QixiaTrainingDummy.TYPE.get().create(server);
            if (dummy == null) {
                return InteractionResult.FAIL;
            }
            float yaw = context.getPlayer() == null ? 0.0F : context.getPlayer().getYRot();
            dummy.moveTo(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D, yaw, 0.0F);
            dummy.setYHeadRot(yaw);
            if (!server.addFreshEntity(dummy)) {
                return InteractionResult.FAIL;
            }
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
