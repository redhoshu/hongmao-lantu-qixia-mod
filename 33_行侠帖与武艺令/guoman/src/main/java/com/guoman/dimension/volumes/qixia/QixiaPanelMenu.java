package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 通用纸界面（v10.5）：试剑簿、求艺、请战、战果共用这一套。
 *
 * <p>没有槽位——这些页面不搬东西，只写字和按钮。按钮只把一串动作字发回服务端，
 * 能不能办（够不够声望、有没有胜过、人还在不在）全在服务端重判。
 */
public final class QixiaPanelMenu extends AbstractContainerMenu {

    public static final DeferredHolder<MenuType<?>, MenuType<QixiaPanelMenu>> TYPE =
            GuomanRegistries.MENUS.register("qixia_panel",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new QixiaPanelMenu(id, inv, buf)));

    private final QixiaPanelData data;

    public QixiaPanelMenu(int id, Inventory inventory, QixiaPanelData data) {
        super(TYPE.get(), id);
        this.data = data;
    }

    public QixiaPanelMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(TYPE.get(), id);
        this.data = QixiaPanelData.read(buf);
    }

    public static void init() {
    }

    public QixiaPanelData data() {
        return data;
    }

    /** 打开：把整张纸写进 buf 交给客户端。 */
    public static void open(ServerPlayer player, QixiaPanelData data) {
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new QixiaPanelMenu(id, inv, data),
                        Component.literal(data.title())),
                data::write);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public net.minecraft.world.item.ItemStack quickMoveStack(Player player, int index) {
        return net.minecraft.world.item.ItemStack.EMPTY;
    }
}
