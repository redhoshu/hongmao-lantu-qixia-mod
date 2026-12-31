package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 七侠剑自检的服务端半身（{@code GUOMAN_SWORD_PROBE=1}）。
 *
 * <p>两件事：把七把剑按身份顺序塞进快捷栏 1–7 格（客户端负责截图）；
 * 再逐张核对合成表——不是"文件存在"，而是把材料按表摆进 3×3 工作台，
 * 问配方管理器"这张表认不认"，最后比对吐出来的产物是不是对应那把剑。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaSwordProbeServer {

    private static final Set<UUID> GIVEN = new HashSet<>();

    private QixiaSwordProbeServer() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!"1".equals(System.getenv("GUOMAN_SWORD_PROBE"))) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !GIVEN.add(player.getUUID())) {
            return;
        }
        int slot = 0;
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            player.getInventory().setItem(slot++, new ItemStack(QixiaItems.sword(identity).get()));
        }
        player.getInventory().selected = 0;
        QixiaNotice.push(player, Component.literal("[自检] 七把七侠剑已放进快捷栏"));
        GuomanMod.LOGGER.info("[七侠] 七侠剑自检：已按身份顺序放入 7 把剑给 {}",
                player.getGameProfile().getName());
        checkRecipes(player);
    }

    /** 逐张合成表：查得到 → 材料摆进 3×3 → 配方管理器能匹配 → 产物对。 */
    private static void checkRecipes(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int ok = 0;
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(
                    GuomanMod.MOD_ID, identity.swordItemId());
            Optional<RecipeHolder<?>> holder = player.server.getRecipeManager().byKey(rl);
            if (holder.isEmpty()) {
                GuomanMod.LOGGER.warn("[七侠] 合成表自检：{} 没被加载", rl);
                continue;
            }
            if (!(holder.get().value() instanceof CraftingRecipe crafting)) {
                GuomanMod.LOGGER.warn("[七侠] 合成表自检：{} 不是工作台配方", rl);
                continue;
            }
            NonNullList<Ingredient> ingredients = crafting.getIngredients();
            List<ItemStack> grid = new ArrayList<>(9);
            for (Ingredient ingredient : ingredients) {
                ItemStack[] options = ingredient.getItems();
                grid.add(options.length == 0 ? ItemStack.EMPTY : options[0]);
            }
            while (grid.size() < 9) {
                grid.add(ItemStack.EMPTY);
            }
            CraftingInput input = CraftingInput.of(3, 3, grid);
            Optional<RecipeHolder<CraftingRecipe>> matched =
                    player.server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            if (matched.isEmpty()) {
                GuomanMod.LOGGER.warn("[七侠] 合成表自检：{} 材料摆进去匹配不上", rl);
                continue;
            }
            ItemStack out = matched.get().value().assemble(input, level.registryAccess());
            boolean right = out.is(QixiaItems.sword(identity).get());
            if (right) {
                ok++;
            }
            GuomanMod.LOGGER.info("[七侠] 合成表自检：{} → {} ×{} {}",
                    rl.getPath(), out.getHoverName().getString(), out.getCount(),
                    right ? "OK" : "产物不对");
        }
        GuomanMod.LOGGER.info("[七侠] 合成表自检：{}/{} 张可用（材料→产物 全链路）",
                ok, QixiaIdentity.all().size());
        QixiaNotice.push(player, Component.literal("[自检] 七侠剑合成表 " + ok + "/7 可用"));
    }
}

