package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 缸与塔的"随身账"（v16.29.1，v16.30 加了年份）。
 *
 * <p>拆下来的缸不该只剩一个空壳：酒跟着方块走。账是一行字，六段：
 * {@code 酒名|mB|阶段|剩余tick|陈了多久|精酿没}。缸写 1、2、5、6 段，塔写 1~4 段。
 *
 * <p>为什么用一行字不用复合标签：工程里已有先例（锻造记录），好处是网络同步白送——
 * 物品过手、掉地上、进箱子，账都不会掉。
 */
public final class QixiaTankTag {

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> TANK =
            GuomanRegistries.DATA_COMPONENTS.register("qixia_tank",
                    () -> DataComponentType.<String>builder()
                            .persistent(com.mojang.serialization.Codec.STRING)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                            .build());

    private QixiaTankTag() {
    }

    public static void init() {
        // 静态登记
    }

    /** 账：{@code 酒名|mB|阶段|剩余|陈|精酿}。 */
    private static String join(String wine, int mb, int stage, int left, int age, boolean refined) {
        return (wine == null ? "" : wine) + "|" + mb + "|" + stage + "|" + left
                + "|" + age + "|" + (refined ? 1 : 0);
    }

    private static String[] parts(ItemStack stack) {
        String raw = stack.get(TANK.get());
        if (raw == null || raw.isEmpty()) {
            return new String[0];
        }
        return raw.split("\\|", -1);
    }

    private static int num(String[] parts, int index) {
        if (index >= parts.length) {
            return 0;
        }
        try {
            return Integer.parseInt(parts[index]);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** 缸的账：酒、量、陈了多久、是不是精酿。 */
    public static ItemStack of(Item item, String wine, int mb, int age, boolean refined) {
        ItemStack stack = new ItemStack(item);
        if (wine != null && !wine.isEmpty() && mb > 0) {
            stack.set(TANK.get(), join(wine, mb, 0, 0, age, refined));
        }
        return stack;
    }

    /** 只有酒和量的简版（自检、旧路径用）。 */
    public static ItemStack of(Item item, String wine, int mb) {
        return of(item, wine, mb, 0, false);
    }

    /** 塔的账：酒、塔肚的量、走到哪一步、还剩多久。 */
    public static ItemStack withStill(ItemStack stack, String wine, int mb, int stage, int left) {
        if ((wine == null || wine.isEmpty()) && mb <= 0 && stage <= 0) {
            return stack;
        }
        stack.set(TANK.get(), join(wine, mb, stage, left, 0, false));
        return stack;
    }

    /** 原样的账（自检看用）。 */
    public static String raw(ItemStack stack) {
        String raw = stack.get(TANK.get());
        return raw == null ? "" : raw;
    }

    public static String wine(ItemStack stack) {
        String[] parts = parts(stack);
        return parts.length > 0 ? parts[0] : "";
    }

    public static int amount(ItemStack stack) {
        return num(parts(stack), 1);
    }

    /** 0 闲 / 1 发 / 2 蒸（塔用）。 */
    public static int stage(ItemStack stack) {
        return num(parts(stack), 2);
    }

    public static int left(ItemStack stack) {
        return num(parts(stack), 3);
    }

    /** 陈了多久（缸用）。 */
    public static int age(ItemStack stack) {
        return num(parts(stack), 4);
    }

    public static boolean refined(ItemStack stack) {
        return num(parts(stack), 5) != 0;
    }
}
