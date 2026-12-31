package com.guoman.dimension;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import com.guoman.dimension.volumes.qixia.QixiaVolume;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * 国漫次元 · 主入口。
 *
 * <p>本类只做"装配"：注册表挂载、卷加载。任何玩法逻辑都不许写在这里
 * （剧本章节 1.2）。
 */
@Mod(GuomanMod.MOD_ID)
public final class GuomanMod {

    public static final String MOD_ID = "guoman";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GuomanMod(IEventBus modEventBus, ModContainer modContainer) {
        GuomanRegistries.register(modEventBus);
        QixiaVolume.register(modEventBus);
        com.guoman.dimension.volumes.qixia.epic.EpicNpcPatches.install(modEventBus);
        com.guoman.dimension.volumes.qixia.QixiaSounds.register(modEventBus);
        // v16.8：附魔层跨两卷（七剑 / 侠装 / 果宝甲共用一套剑铭），所以挂在总入口而不是某一卷里
        com.guoman.dimension.enchant.GuomanEnchantments.init();
        LOGGER.info("[国漫次元] 框架启动完成，modid={}，《虹猫蓝兔七侠传》已加载", MOD_ID);
    }
}
