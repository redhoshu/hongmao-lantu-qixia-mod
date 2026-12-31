package com.guoman.dimension.volumes.qixia.bestiary;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 * 「七侠全录」的容器菜单——那本书的服务端半身。
 *
 * <p>数据分两半走，界线很清楚：
 * <ul>
 *   <li><b>服务端现算</b>：收没收、气血、护甲、攻击。前三项是玩家进度，后三项是实体真值；
 *       之所以不在客户端算，是因为模组实体的属性注册在服务端事件里，
 *       客户端拿到的 {@code DefaultAttributes} 不保证全；</li>
 *   <li><b>客户端自带</b>：名字、行迹、传说、何处寻。这些是设定文字，写在
 *       {@link QixiaBestiaryCatalog} 里，客户端本就加载得到，没必要占网络带宽。</li>
 * </ul>
 *
 * <p>打开那一刻一次性塞满缓冲（二十一条，几十字节），之后不再同步：
 * 图鉴是查看类界面，不像血量那样每秒都变。
 */
public final class QixiaBestiaryMenu extends AbstractContainerMenu {

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaBestiaryMenu>> TYPE =
            GuomanRegistries.MENUS.register("qixia_bestiary",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new QixiaBestiaryMenu(id, inv, buf)));

    /** 一条在册条目在客户端要的全部动态信息。文字从 catalog 取，这里只有状态与数值。 */
    public record Row(String id, boolean unlocked, float health, float armor, float damage) {
    }

    public final java.util.Set<String> pins=new java.util.HashSet<>();
    public String recent="";
    private long nextRequest;
    private final List<Row> rows;
    private final int unlockedCount;

    /** 服务端：现场读进度与实体属性。 */
    public QixiaBestiaryMenu(int id, Inventory inventory, ServerPlayer player) {
        super(TYPE.get(), id);
        List<Row> list = new ArrayList<>(FieldIndex.size());
        int count = 0;
        for (QixiaBestiaryEntry entry : FieldIndex.all()) {
            boolean unlocked = QixiaBestiaryCatalog.unlocked(player, entry);
            if(unlocked && player.getPersistentData().getBoolean("qixia:pin:"+entry.id()))pins.add(entry.id());
            if (unlocked) {
                count++;
            }
            float[] stats = unlocked && !entry.item()?stats(player.serverLevel(), entry):new float[]{-1,-1,-1};
            list.add(new Row(entry.id(), unlocked, stats[0], stats[1], stats[2]));
        }
        this.rows = List.copyOf(list);
        this.unlockedCount = count;
        recent=player.getPersistentData().getString("qixia:last_seen");
        if(row(recent)==null || !row(recent).unlocked())recent="";
    }

    /** 客户端：从缓冲还原。 */
    public QixiaBestiaryMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(TYPE.get(), id);
        recent=buf.readUtf();
        int marks=buf.readVarInt();
        for(int i=0;i<marks;i++)pins.add(buf.readUtf());
        this.unlockedCount = buf.readVarInt();
        int n = buf.readVarInt();
        List<Row> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Row(buf.readUtf(), buf.readBoolean(), buf.readFloat(), buf.readFloat(), buf.readFloat()));
        }
        this.rows = List.copyOf(list);
    }

    /**
     * 读一只实体的三项数值。
     *
     * <p>造一个"没进世界"的样本再读：不 {@code addFreshEntity}、不初始化生成，
     * 所以不会触发刷怪逻辑、也不会留下实体。读不到（类型不是活物、构造抛错）就回 -1，
     * 客户端见到 -1 显示成"—"，不显示 0——0 点血看着像 bug。
     */
    private static float[] stats(ServerLevel level, QixiaBestiaryEntry entry) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(entry.key());
        if (type == null) {
            return new float[]{-1F, -1F, -1F};
        }
        if(!net.minecraft.world.entity.ai.attributes.DefaultAttributes.hasSupplier(type))return new float[]{-1,-1,-1};
        @SuppressWarnings("unchecked")
        var a=net.minecraft.world.entity.ai.attributes.DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>)type);
        return new float[]{a.hasAttribute(Attributes.MAX_HEALTH)?(float)a.getValue(Attributes.MAX_HEALTH):-1,
            a.hasAttribute(Attributes.ARMOR)?(float)a.getValue(Attributes.ARMOR):-1,
            a.hasAttribute(Attributes.ATTACK_DAMAGE)?(float)a.getValue(Attributes.ATTACK_DAMAGE):-1};
    }

    @Override public boolean clickMenuButton(Player p,int button) {
        if (!(p instanceof ServerPlayer player) || player.containerMenu!=this || !player.isAlive() || button<0) return false;
        int index=button/2;
        if(index>=rows.size())return false;
        var row=rows.get(index);
        if(!row.unlocked() || !QixiaBestiaryCatalog.unlocked(player,FieldIndex.get(row.id())))return false;
        if((button&1)==1) {
            if(!pins.remove(row.id())) pins.add(row.id());
            String key="qixia:pin:"+row.id();
            if (pins.contains(row.id()))player.getPersistentData().putBoolean(key,true);
            else player.getPersistentData().remove(key);
            return true;
        }
        if (FieldIndex.get(row.id()).item() || player.level().getGameTime()<nextRequest) return false;
        nextRequest=player.level().getGameTime()+2;
        BestiaryDetails.send(player,containerId,row.id());
        return true;
    }

    public static void init() {
        // 触发静态登记
    }

    /** 打开异兽录。 */
    public static void open(ServerPlayer player) {
        QixiaBestiaryEvents.scan(player);
        QixiaBestiaryMenu menu = new QixiaBestiaryMenu(0, player.getInventory(), player);
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> {
                    var result=new QixiaBestiaryMenu(id,menu.rows,menu.unlockedCount);
                    result.pins.addAll(menu.pins); result.recent=menu.recent;
                    return result;
                },
                        Component.literal("七侠全录")),
                buf -> menu.write(buf));
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(recent);
        buf.writeVarInt(pins.size());
        for(String mark:pins)buf.writeUtf(mark);
        buf.writeVarInt(unlockedCount);
        buf.writeVarInt(rows.size());
        for (Row row : rows) {
            buf.writeUtf(row.id());
            buf.writeBoolean(row.unlocked());
            buf.writeFloat(row.health());
            buf.writeFloat(row.armor());
            buf.writeFloat(row.damage());
        }
    }

    /**
     * 不连服务端的样本沿用未收录状态。
     *
     * <p>版式问题（字压线、卡片出血）只有真打开才看得见，这个方法让自检能在
     * 主菜单里就把书翻开截图，不必先开一个存档。
     */
    public static QixiaBestiaryMenu demo() {
        List<Row> list = new ArrayList<>();
        for (QixiaBestiaryEntry entry : FieldIndex.all()) {
            list.add(new Row(entry.id(), false, -1F, -1F, -1F));
        }
        return new QixiaBestiaryMenu(-1, list, 0);
    }

    private QixiaBestiaryMenu(int id, List<Row> rows, int unlockedCount) {
        super(TYPE.get(), id);
        this.rows = List.copyOf(rows);
        this.unlockedCount = unlockedCount;
    }

    public List<Row> rows() {
        return rows;
    }

    public int unlockedCount() {
        return unlockedCount;
    }

    public Row row(String entryId) {
        for (Row row : rows) {
            if (row.id().equals(entryId)) {
                return row;
            }
        }
        return null;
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
