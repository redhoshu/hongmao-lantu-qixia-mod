package com.guoman.dimension.datagen;

import com.guoman.dimension.GuomanMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * 数据生成入口（只在 runData 时触发，正式运行不会执行）。
 *
 * <p>v16.22 起卷一下线，这里只剩七侠一套 provider。
 * 本类刻意不出现任何 Moonlight 类型的字段或方法签名，这样即使玩家没装 Moonlight 也不会在启动时炸掉。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class GuomanDatagen {

    private GuomanDatagen() {
    }

    @SubscribeEvent
    public static void onGatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(
                true,
                new QixiaAssetProvider(event.getGenerator().getPackOutput())
        );
    }
}
