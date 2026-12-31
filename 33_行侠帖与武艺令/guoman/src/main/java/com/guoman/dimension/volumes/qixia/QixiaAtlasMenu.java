package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * 「七侠山河图」的容器菜单（GUI 的服务端半身）。
 *
 * <p>这张图不做逐帧同步：打开那一刻把 26 座地标的位置、归属环、踏足状态、
 * 玩家坐标与解锁进度一次性塞进菜单的附加数据，客户端照着画就行。
 * 地图是"查看类"界面，不随玩家移动实时刷新——真要看实时方位，actionbar 一直在报。
 *
 * <p>之所以走 {@link AbstractContainerMenu} 而不是纯自定义网络包：
 * 原版已经替我们处理了开/关、跨维度自动关闭、单人/多人一致，
 * 只需要一个空槽位的菜单壳子。
 */
public final class QixiaAtlasMenu extends AbstractContainerMenu {

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaAtlasMenu>> TYPE =
            GuomanRegistries.MENUS.register("qixia_atlas",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new QixiaAtlasMenu(id, inv, buf)));

    /** 一座地标在客户端要的全部信息。{@code path} 用于点选后回传传送请求。 */
    public record Entry(String path, String title, int ring, int cx, int cz, int w, int d, boolean seen) {
    }

    private final List<Entry> entries;
    private final boolean inDimension;
    private final int playerX;
    private final int playerZ;
    private final int playerRing;
    private final int chapter;
    private final int unlockedMask;
    private final boolean creative;
    private long readyAt;
    private int visits;
    public String occupants(String path){return JianghuRoster.note(path,visits);}

    /** 服务端：从玩家身上取现场数据。 */
    public QixiaAtlasMenu(int id, Inventory inventory, ServerPlayer player) {
        super(TYPE.get(), id);
        List<Entry> list = new ArrayList<>();
        BlockPos pos = player.blockPosition();
        for (QixiaScenery.SceneRef ref : QixiaScenery.refs()) {
            list.add(new Entry(ref.path(), ref.title(), ref.ring(), ref.center().getX(), ref.center().getZ(),
                    ref.w(), ref.d(),
                    QixiaPlayerData.flag(player, "qixia:seen:" + ref.path())));
        }
        this.entries = List.copyOf(list);
        this.inDimension = QixiaDimension.inDimension(player);
        this.playerX = pos.getX();
        this.playerZ = pos.getZ();
        this.playerRing = QixiaRingGuide.ringAt(pos);
        this.chapter = QixiaPlayerData.chapterIndex(player);
        int mask = 0;
        for (int r = 0; r < QixiaRingGuide.RING_NAME.length; r++) {
            if (QixiaRingGuide.unlocked(player, r)) {
                mask |= 1 << r;
            }
        }
        this.unlockedMask = mask;
        this.creative = player.isCreative();
        var world=player.serverLevel().getServer().getLevel(QixiaDimension.DIMENSION);
        if(world!=null)visits=JianghuRoster.visits(world);
        this.readyAt=player.getPersistentData().getLong("guoman:portal_until");
    }

    /** 客户端：从附加数据还原。 */
    public QixiaAtlasMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(TYPE.get(), id);
        this.creative = buf.readBoolean();
        this.readyAt=buf.readLong();
        visits=buf.readVarInt();
        int n = buf.readVarInt();
        List<Entry> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Entry(buf.readUtf(), buf.readUtf(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));
        }
        this.entries = List.copyOf(list);
        this.inDimension = buf.readBoolean();
        this.playerX = buf.readVarInt();
        this.playerZ = buf.readVarInt();
        this.playerRing = buf.readVarInt();
        this.chapter = buf.readVarInt();
        this.unlockedMask = buf.readVarInt();
    }

    private QixiaAtlasMenu(int id, List<Entry> entries, boolean inDimension,
                          int playerX, int playerZ, int playerRing, int chapter, int unlockedMask) {
        super(TYPE.get(), id);
        this.entries = List.copyOf(entries);
        this.inDimension = inDimension;
        this.playerX = playerX;
        this.playerZ = playerZ;
        this.playerRing = playerRing;
        this.chapter = chapter;
        this.unlockedMask = unlockedMask;
        this.creative = false;
    }

    /**
     * 一份不连服务端的样本数据，只给界面自检用。
     *
     * <p>版式问题（字挤了、点画到页外）在真实打开前看不出来，
     * 而这个方法能在主菜单里就把书翻开截一张图。
     */
    public static QixiaAtlasMenu demo() {
        List<Entry> list = new ArrayList<>();
        int i = 0;
        for (QixiaScenery.SceneRef ref : QixiaScenery.refs()) {
            // 掺三分之一的"已踏足"，好让自检图里三档颜色都能看见
            list.add(new Entry(ref.path(), ref.title(), ref.ring(), ref.center().getX(), ref.center().getZ(),
                    ref.w(), ref.d(), (i++ % 3) == 0));
        }
        return new QixiaAtlasMenu(-1, list, false, 0, 0, 0, 0, 0b11);
    }

    /** 触发静态登记（菜单类型要在注册表事件前就建好 holder）。 */
    public static void init() {
    }

    /** 打开山河图。 */
    public static void open(ServerPlayer player) {
        // v9.4：创造模式视为"开发/巡场"，打开图即点亮全部地点
        QixiaAtlasMenu menu = new QixiaAtlasMenu(0, player.getInventory(), player);
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new QixiaAtlasMenu(id, inv, player),
                        Component.literal("七侠山河图")),
                buf -> menu.write(buf));
        GuomanMod.LOGGER.debug("[七侠] {} 打开山河图（{} 座地标）", player.getGameProfile().getName(),
                menu.entries.size());
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(creative);
        buf.writeLong(readyAt);
        buf.writeVarInt(visits);
        buf.writeVarInt(entries.size());
        for (Entry e : entries) {
            buf.writeUtf(e.path());
            buf.writeUtf(e.title());
            buf.writeVarInt(e.ring());
            buf.writeVarInt(e.cx());
            buf.writeVarInt(e.cz());
            buf.writeVarInt(e.w());
            buf.writeVarInt(e.d());
            buf.writeBoolean(e.seen());
        }
        buf.writeBoolean(inDimension);
        buf.writeVarInt(playerX);
        buf.writeVarInt(playerZ);
        buf.writeVarInt(playerRing);
        buf.writeVarInt(chapter);
        buf.writeVarInt(unlockedMask);
    }

    public List<Entry> entries() {
        return entries;
    }

    public boolean inDimension() {
        return inDimension;
    }

    /** 创造模式：全图可去、且所有点视为已点亮。 */
    public long readyAt(){return readyAt;}

    public boolean creative() {
        return creative;
    }

    public int playerX() {
        return playerX;
    }

    public int playerZ() {
        return playerZ;
    }

    public int playerRing() {
        return playerRing;
    }

    public int chapter() {
        return chapter;
    }

    public boolean unlocked(int ring) {
        return creative || (unlockedMask & (1 << ring)) != 0;
    }

    /** 已踏足数（按环统计）。 */
    public int seenCount(int ring) {
        int n = 0;
        for (Entry e : entries) {
            if (e.ring() == ring && e.seen()) {
                n++;
            }
        }
        return n;
    }

    public int ringSize(int ring) {
        int n = 0;
        for (Entry e : entries) {
            if (e.ring() == ring) {
                n++;
            }
        }
        return n;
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
