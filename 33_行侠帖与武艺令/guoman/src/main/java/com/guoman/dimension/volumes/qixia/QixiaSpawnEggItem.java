package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

import java.util.function.Supplier;

/**
 * 七侠世界的刷怪蛋（v12.1）。
 *
 * <p>没用原版 {@code SpawnEggItem}：它在 1.21 上改过两回构造参数，而且颜色靠贴图模板吃 tint，
 * 十只角色各要一个颜色还得另配渲染类型。这里就一个普通物品，右键地面直接交给
 * {@link EntityType} 自己生成，颜色画在自己的 16×16 贴图上，谁也管不着。
 *
 * <p>放出来的都标成持久实体，免得走远一趟回来发现擂台空了。
 */
public class QixiaSpawnEggItem extends Item {

    private final Supplier<EntityType<?>> type;

    public QixiaSpawnEggItem(Supplier<EntityType<?>> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public EntityType<?> type() {
        return this.type.get();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Entity created = this.type().create(level);
        if (!(created instanceof Mob mob)) {
            return InteractionResult.PASS;
        }
        mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D,
                context.getPlayer() == null ? 0.0F : context.getPlayer().getYRot(), 0.0F);
        mob.setYHeadRot(mob.getYRot());
        mob.setPersistenceRequired();
        if (!level.addFreshEntity(mob)) {
            return InteractionResult.FAIL;
        }
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        level.playSound(null, pos, SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 0.7F, 1.0F);
        return InteractionResult.sidedSuccess(false);
    }
}
