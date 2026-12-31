package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 山河图的服务器侧入口：接"点选传送"请求。
 *
 * <p>客户端只负责把玩家点的那一座的地图路径发上来；三件事全部在服务端判定：
 * 人在不在次元里、那座所在环的雾障开没开、传送冷却过没过。三重都过才动位置，
 * 免得客户端被改过就能满图乱飞。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaAtlasNet {

    /** 传送冷却，与接引台/回程门保持同一节奏（80 tick = 4 秒）。 */
    private static final int TELEPORT_COOLDOWN = 80;

    private QixiaAtlasNet() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(QixiaAtlasTeleportPayload.TYPE,
                QixiaAtlasTeleportPayload.STREAM_CODEC, QixiaAtlasNet::handle);
    }

    private static void handle(QixiaAtlasTeleportPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        context.enqueueWork(() -> {
            if(player.containerMenu instanceof QixiaAtlasMenu && player.isAlive())
                travel(player,payload.path());
        });
    }

    static void travel(ServerPlayer player, String path) {
        // v9.4：创造模式在哪都能点、且所有点默认点亮；生存只认"亲自踏足过"的地点。
        boolean creative = player.isCreative();
        if (!creative && !QixiaDimension.inDimension(player)) {
            hint(player, "山河图只在七侠世界里可用。救下末地的白猫，铸成同心镜后再来。");
            return;
        }

        // 冷却存"可用的世界时刻"，而不是一个没人递减的计数器——旧写法 portal_cd 只写不读，
        // 玩家第一次传送之后山河图会永远提示"脚还没站稳"。
        long now = player.level().getGameTime();
        long until = player.getPersistentData().getLong("guoman:portal_until");
        if (now < until) {
            hint(player, "脚还没站稳，稍等 " + ((until - now) / 20 + 1) + " 秒再点。");
            return;
        }

        if("return_home".equals(path)){
            if(QixiaDimension.inDimension(player) && QixiaDimension.leave(player)){
                player.getPersistentData().putLong("guoman:portal_until",now+TELEPORT_COOLDOWN);
                hint(player,"已回到入境前的落脚处。");
            }
            return;
        }
        QixiaScenery.SceneRef target = null;
        for (QixiaScenery.SceneRef ref : QixiaScenery.refs()) {
            if (ref.path().equals(path)) {
                target = ref;
                break;
            }
        }
        if (target == null) {
            return;
        }

        if (!creative) {
            if (!QixiaPlayerData.flag(player, "qixia:seen:" + target.path())) {
                hint(player, target.title() + "还没点亮：先走到跟前，图上的灰点才会变成金色。");
                return;
            }
            if (!QixiaRingGuide.unlocked(player, target.ring())) {
                hint(player, target.title() + "还在雾障里，图上只是一团灰。先往外环走。");
                return;
            }
        }

        ServerLevel level = player.serverLevel();
        if (!QixiaDimension.inDimension(player)) {
            // 创造模式在别的维度点图：先进次元，再落到目标门前
            net.minecraft.server.MinecraftServer server = player.getServer();
            ServerLevel qixiaLevel = server == null ? null : server.getLevel(QixiaDimension.DIMENSION);
            if (qixiaLevel == null) {
                hint(player, "七侠次元未加载。");
                return;
            }
            level = qixiaLevel;
        }
        BlockPos anchor = target.plaza();
        if (QixiaDimension.teleportToAnchor(player, level, anchor, QixiaPlayerData.identity(player))) {
            player.getPersistentData().putLong("guoman:portal_until", now + TELEPORT_COOLDOWN);
            hint(player, "踏云落至 " + target.title() + " 门前。");
            GuomanMod.LOGGER.info("[七侠] {} 用山河图传送至 {}（{}，{}）",
                    player.getGameProfile().getName(), target.title(), path, creative ? "创造" : "生存");
        }
    }

    private static void hint(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }
}
