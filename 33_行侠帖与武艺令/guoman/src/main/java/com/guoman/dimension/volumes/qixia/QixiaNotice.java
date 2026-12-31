package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 七侠次元的"开口"：所有给玩家看的话都从这里走纸笺，不再往聊天栏丢。
 *
 * <p>v10.4 之前有 143 处 {@code sendSystemMessage}：投一份料、敲一锤、切一次招式都刷一行，
 * 打一把剑能把聊天栏推到看不见别的东西。现在换成同签名的 {@link #push}，
 * 调用点的文案一个字不用改，屏幕左上角飘一张纸笺就散了。
 *
 * <p>颜色沿用原来 {@code ChatFormatting} 的语义：金=进度、朱=挡回、灰=说明。
 */
public final class QixiaNotice {

    /** 墨色，没写颜色时的默认。 */
    public static final int INK = 0xFF3E2E1E;

    private QixiaNotice() {
    }

    /** 发给某位玩家。 */
    public static void push(ServerPlayer player, Component message) {
        if (player == null || message == null) {
            return;
        }
        // 假玩家没有连接，发出去就是空指针（自检、指令执行器都会碰到）
        if (player instanceof net.neoforged.neoforge.common.util.FakePlayer) {
            return;
        }
        String text = message.getString();
        if (text.isEmpty()) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new QixiaNoticePayload(text, colorOf(message)));
    }

    /** 直接给一句白话。 */
    public static void push(ServerPlayer player, String text) {
        push(player, Component.literal(text));
    }

    /** 收 `Player` 的调用点：服务端这边实际都是 ServerPlayer，转一手就行。 */
    public static void push(Player player, Component message) {
        if (player instanceof ServerPlayer serverPlayer) {
            push(serverPlayer, message);
        }
    }

    /** 从样式里取颜色；没写就用墨色。 */
    private static int colorOf(Component message) {
        TextColor color = message.getStyle().getColor();
        if (color == null) {
            return INK;
        }
        return 0xFF000000 | color.getValue();
    }

    @EventBusSubscriber(modid = GuomanMod.MOD_ID)
    public static final class Net {

        private Net() {
        }

        @SubscribeEvent
        public static void onRegister(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(QixiaNoticePayload.TYPE,
                    QixiaNoticePayload.STREAM_CODEC, Net::handle);
        }

        private static void handle(QixiaNoticePayload payload, IPayloadContext context) {
            // 只有客户端 JVM 才碰 GUI 类：服务端注册时这行不会被执行，类也不会被解析
            if (FMLEnvironment.dist == Dist.CLIENT) {
                context.enqueueWork(() -> com.guoman.dimension.client.QixiaNoticeHud.accept(payload));
            }
        }
    }
}
