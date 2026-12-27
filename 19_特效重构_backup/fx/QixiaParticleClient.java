package com.guoman.dimension.client.fx;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.fx.QixiaParticles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * 两类自定义粒子的客户端工厂登记。
 *
 * <p>贴图不在这里写死：{@code assets/guoman/particles/qixia_glow.json} 指向哪张图，
 * {@code SpriteSet} 就把哪张图送进来——换贴图只改 json，不动代码。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID, value = Dist.CLIENT)
public final class QixiaParticleClient {

    private QixiaParticleClient() {
    }

    @SubscribeEvent
    public static void onRegisterProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(QixiaParticles.GLOW.get(), QixiaGlowParticle.Provider::new);
        event.registerSpriteSet(QixiaParticles.SHARD.get(), QixiaShardParticle.Provider::new);
    }

    private static long tick=Long.MIN_VALUE;
    private static int remaining;
    private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel> current =
        new java.lang.ref.WeakReference<>(null);

    static boolean accept(net.minecraft.client.multiplayer.ClientLevel level,double x,double y,double z) {
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(mc.level!=level || mc.gameRenderer==null)return false;
        double dist=mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(x,y,z);
        if(!Double.isFinite(dist)||dist<.18||dist>56*56)return false;
        long now=level.getGameTime();
        if(current.get()!=level || tick!=now){
            tick=now;
            if(current.get()!=level)current=new java.lang.ref.WeakReference<>(level);
            remaining=switch(mc.options.particles().get()){
                case MINIMAL -> 12;
                case DECREASED -> 56;
                default -> 128;
            };
        }
        int cost=dist>24*24?3:1;
        if(cost>remaining)return false;
        remaining-=cost;
        return true;
    }
}
