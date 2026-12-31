package com.guoman.dimension.volumes.qixia;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 七侠令：在身上右键即开「立身」界面（方案 5.2）。
 *
 * <p>v14 之前这里是把七张卡拍成可点击聊天组件推到左上角纸笺上——纸笺只画不接受点击，
 * 于是整块内容既看不懂也点不动。现在一律推 {@link QixiaIdentityOpenPayload}，
 * 由客户端 {@code QixiaIdentityScreen} 接管；定了身份的人再右键，只回一句当前身份。
 */
public class QixiaWheelItem extends Item {

    public QixiaWheelItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            QixiaWheel.open(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    /** 立身入口（七侠令与接引台共用）。 */
    public static final class QixiaWheel {

        private QixiaWheel() {
        }

        public static void open(ServerPlayer player) {
            QixiaIdentity current = QixiaPlayerData.identity(player);
            if (current != null) {
                QixiaNotice.push(player, Component.literal("当前身份：" + current.cn()
                                + "（" + current.swordCn() + " · " + current.element()
                                + "，第 " + (QixiaPlayerData.chapterIndex(player) + 1) + " 章）")
                        .withStyle(current.chatColor()));
                QixiaNotice.push(player, Component.literal("想换身份用洗心丹，声望图鉴留着。")
                        .withStyle(ChatFormatting.DARK_GRAY));
                return;
            }
            if (QixiaPlayerData.isBandit(player)) {
                QixiaNotice.push(player, Component.literal("你现在是恶贼帮众：七侠弟子见你就拔剑。")
                        .withStyle(ChatFormatting.DARK_RED));
                QixiaNotice.push(player, Component.literal("想回头，用洗心丹。")
                        .withStyle(ChatFormatting.DARK_GRAY));
                return;
            }
            // 没定过的人：直接把立身界面推过去，不再往聊天栏/纸笺里塞七行"选他"
            PacketDistributor.sendToPlayer(player, QixiaIdentityOpenPayload.INSTANCE);
        }
    }
}
