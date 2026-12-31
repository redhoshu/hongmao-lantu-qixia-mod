package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * 酒器的贴图选择（v16.29）：碗和瓶各有一张底图，八味各挂一张 override。
 *
 * <p>用物品属性算"第几味"，客户端读的是组件里的酒名——不认识的酒返回 -1，
 * 模型就落回空碗／空瓶的底图，不会画出个错色。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class QixiaWineClient {

    private static final ResourceLocation WINE_INDEX =
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "wine_index");

    private QixiaWineClient() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(QixiaWineVessels.BOWL.get(), WINE_INDEX, QixiaWineClient::index);
            ItemProperties.register(QixiaWineVessels.BOTTLE.get(), WINE_INDEX, QixiaWineClient::index);
        });
    }

    private static float index(ItemStack stack, net.minecraft.client.multiplayer.ClientLevel level,
                               LivingEntity entity, int seed) {
        String id = QixiaWineVessels.wineOf(stack);
        if (id.isEmpty()) {
            return -1F;
        }
        int i = 0;
        for (String key : QixiaWines.all().keySet()) {
            if (key.equals(id)) {
                return i;
            }
            i++;
        }
        return -1F;
    }
}
