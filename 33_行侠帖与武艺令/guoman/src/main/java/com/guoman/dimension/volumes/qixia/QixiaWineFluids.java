package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 八味酒的真身（v16.29）：每一味都是一支真正的流体，能进罐、进管、进缸。
 *
 * <p>只做"罐里的流体"：没有桶、没有液体方块。酒是作坊里的东西，不该泼在街上，
 * 所以这里不给它落地的地方——出了口子就只认容器。这句约束是刻意的：
 * 一旦能放地上，红石拆管子就会在地上留一片酒，存档越走越脏。
 *
 * <p>量：一缸 9000 mB（十八碗），一碗 500 mB，一瓶 750 mB。
 */
public final class QixiaWineFluids {

    /** 一缸：十八碗。 */
    public static final int VAT_MB = 9000;
    /** 一碗：缸里的十八分之一。 */
    public static final int BOWL_MB = 500;
    /** 一瓶：一碗半。玻璃不吸味，装得多，也醉得快。 */
    public static final int BOTTLE_MB = 750;

    private static final Map<String, DeferredHolder<FluidType, FluidType>> TYPES = new LinkedHashMap<>();
    private static final Map<String, DeferredHolder<Fluid, Fluid>> SOURCES = new LinkedHashMap<>();
    private static final Map<String, DeferredHolder<Fluid, Fluid>> FLOWINGS = new LinkedHashMap<>();

    static {
        for (QixiaWines.Wine wine : QixiaWines.all().values()) {
            register(wine.id());
        }
    }

    private QixiaWineFluids() {
    }

    public static void init() {
        // 静态块已在类加载时登记
    }

    private static void register(String id) {
        DeferredHolder<FluidType, FluidType> type = GuomanRegistries.FLUID_TYPES.register("qixia_wine_" + id,
                () -> new FluidType(FluidType.Properties.create()
                        .descriptionId("fluid.guoman.wine")
                        .density(1020)
                        .viscosity(1400)
                        .canConvertToSource(false)
                        .canPushEntity(false)
                        .canSwim(false)
                        .supportsBoating(false)));
        TYPES.put(id, type);
        SOURCES.put(id, GuomanRegistries.FLUIDS.register("qixia_wine_" + id,
                () -> new BaseFlowingFluid.Source(properties(id))));
        FLOWINGS.put(id, GuomanRegistries.FLUIDS.register("qixia_flowing_wine_" + id,
                () -> new BaseFlowingFluid.Flowing(properties(id))));
    }

    /**
     * 酒的物理参数：走得比水慢，不找坡，不换源。
     * block 留空——这支流体在世界上没有落脚点，只活在容器里。
     */
    private static BaseFlowingFluid.Properties properties(String id) {
        return new BaseFlowingFluid.Properties(TYPES.get(id), SOURCES.get(id), FLOWINGS.get(id))
                .bucket(() -> net.minecraft.world.item.Items.AIR)
                .block(() -> null)
                .slopeFindDistance(1)
                .levelDecreasePerBlock(3)
                .tickRate(25);
    }

    /** 某味酒的源流体；认不出的 id 给 null。 */
    public static Fluid source(String wineId) {
        DeferredHolder<Fluid, Fluid> holder = SOURCES.get(wineId);
        return holder == null ? null : holder.get();
    }

    /** 认流体是哪一味酒：不是酒就返回 null。 */
    public static String wineOf(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        Fluid fluid = stack.getFluid();
        for (Map.Entry<String, DeferredHolder<Fluid, Fluid>> entry : SOURCES.entrySet()) {
            if (entry.getValue().get() == fluid) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** 造一叠酒：id 认不出就返回空。 */
    public static FluidStack stack(String wineId, int mb) {
        Fluid fluid = source(wineId);
        return fluid == null || mb <= 0 ? FluidStack.EMPTY : new FluidStack(fluid, mb);
    }

    /** 是不是酒（任何一味）。 */
    public static boolean isWine(FluidStack stack) {
        return wineOf(stack) != null;
    }
}
