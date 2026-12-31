package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 「行纪碑」面板的容器菜单（v10.4）。
 *
 * <p>行纪碑原来的"有身份就刷四行进度到聊天栏"太窄：看一眼记不住，翻记录还容易漏。
 * 改成一块竖版碑面板——身份、章节、声望、信物、心印一次排开，进度用刻度条，
 * 玩家站在台前就能看清自己走到哪一步。
 *
 * <p>这里一个槽位都没有，纯查看；数据在打开那一刻一次性下发，不做逐帧同步。
 */
public final class QixiaAltarMenu extends AbstractContainerMenu {

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaAltarMenu>> TYPE =
            GuomanRegistries.MENUS.register("qixia_altar",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new QixiaAltarMenu(id, inv, buf)));

    public static final int W = 236;
    public static final int H = 246;

    public static final int TOKEN_TOTAL = 21;
    public static final int XINYIN_TOTAL = 7;
    public static final int CHAPTER_TOTAL = 8;

    private final String identityCn;
    private final String identityElement;
    private final String identityPassive;
    private final String swordCn;
    private final int chapter;
    private final int reputation;
    private final int repLevel;
    private final int repMax;
    private final int tokens;
    private final int xinyin;

    /** 服务端：从玩家身上取现场数据。 */
    public QixiaAltarMenu(int id, Inventory inventory, ServerPlayer player) {
        super(TYPE.get(), id);
        QixiaIdentity identity = QixiaPlayerData.identity(player);
        this.identityCn = identity == null ? "" : identity.cn();
        this.identityElement = identity == null ? "" : identity.element();
        this.identityPassive = identity == null ? "" : identity.passive();
        this.swordCn = identity == null ? "" : identity.swordCn();
        this.chapter = Math.min(CHAPTER_TOTAL, QixiaPlayerData.chapterIndex(player) + 1);
        this.reputation = QixiaPlayerData.reputation(player);
        this.repLevel = QixiaReputation.level(player);
        this.repMax = QixiaReputation.MAX;
        this.tokens = QixiaPlayerData.tokenCount(player);
        this.xinyin = QixiaPlayerData.xinyinCount(player);
    }

    /** 客户端：从附加数据还原。 */
    public QixiaAltarMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(TYPE.get(), id);
        this.identityCn = buf.readUtf();
        this.identityElement = buf.readUtf();
        this.identityPassive = buf.readUtf();
        this.swordCn = buf.readUtf();
        this.chapter = buf.readVarInt();
        this.reputation = buf.readVarInt();
        this.repLevel = buf.readVarInt();
        this.repMax = buf.readVarInt();
        this.tokens = buf.readVarInt();
        this.xinyin = buf.readVarInt();
    }

    private QixiaAltarMenu(int id) {
        super(TYPE.get(), id);
        // 离线样本：虹猫走到第三章，声望一千四，信物十二、心印四
        this.identityCn = "虹猫";
        this.identityElement = "火";
        this.identityPassive = "长虹贯日";
        this.swordCn = "长虹剑";
        this.chapter = 3;
        this.reputation = 1420;
        this.repLevel = 2;
        this.repMax = QixiaReputation.MAX;
        this.tokens = 12;
        this.xinyin = 4;
    }

    /** 离线样本：界面自检不连服务端也能截图。 */
    public static QixiaAltarMenu demo() {
        return new QixiaAltarMenu(-1);
    }

    public static void init() {
    }

    public static void open(ServerPlayer player) {
        QixiaAltarMenu menu = new QixiaAltarMenu(0, player.getInventory(), player);
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new QixiaAltarMenu(id, inv, (ServerPlayer) p),
                        Component.literal("行纪碑")),
                menu::write);
        GuomanMod.LOGGER.debug("[七侠] {} 站在行纪碑前看进度", player.getGameProfile().getName());
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(identityCn);
        buf.writeUtf(identityElement);
        buf.writeUtf(identityPassive);
        buf.writeUtf(swordCn);
        buf.writeVarInt(chapter);
        buf.writeVarInt(reputation);
        buf.writeVarInt(repLevel);
        buf.writeVarInt(repMax);
        buf.writeVarInt(tokens);
        buf.writeVarInt(xinyin);
    }

    public boolean hasIdentity() {
        return !identityCn.isEmpty();
    }

    public String identityCn() {
        return identityCn;
    }

    public String identityElement() {
        return identityElement;
    }

    public String identityPassive() {
        return identityPassive;
    }

    public String swordCn() {
        return swordCn;
    }

    public int chapter() {
        return chapter;
    }

    public int reputation() {
        return reputation;
    }

    public int repLevel() {
        return repLevel;
    }

    public int repMax() {
        return repMax;
    }

    public int tokens() {
        return tokens;
    }

    public int xinyin() {
        return xinyin;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }
}
