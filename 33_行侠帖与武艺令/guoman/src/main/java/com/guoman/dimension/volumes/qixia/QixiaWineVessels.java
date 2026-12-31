package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 酒器（v16.29）：木碗与玻璃瓶。
 *
 * <p>缸里装的是酒液，喝进嘴里的得有个东西盛——这是这一版把"一杯酒"拆开的理由。
 * 器皿只改一件事：时长。木碗吸味，一口就是一口；玻璃不吸味，装得多、走得也深。
 *
 * <p>量：碗 500 mB、瓶 750 mB。缸 9000 mB，正好十八碗、十二瓶。
 */
public final class QixiaWineVessels {

    /** 器皿里那味酒的 id。空器皿没有这个组件。 */
    public static final DeferredHolder<DataComponentType<?>,DataComponentType<Integer>> SERVINGS =
            GuomanRegistries.DATA_COMPONENTS.register("qixia_servings", () -> DataComponentType.<Integer>builder()
                .persistent(com.mojang.serialization.Codec.intRange(1,7))
                .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> WINE =
            GuomanRegistries.DATA_COMPONENTS.register("qixia_wine",
                    () -> DataComponentType.<String>builder()
                            .persistent(com.mojang.serialization.Codec.STRING)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                            .build());

    /** 精酿级数：0 新酒，1..6 出自哪一级缸。喝的时候按级加时长与那一味药。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GRADE =
            GuomanRegistries.DATA_COMPONENTS.register("qixia_wine_grade",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(com.mojang.serialization.Codec.INT)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredItem<Item> BOWL = GuomanRegistries.ITEMS.register("qixia_wine_bowl",
            () -> new Vessel(false, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> BOTTLE = GuomanRegistries.ITEMS.register("qixia_wine_bottle",
            () -> new Vessel(true, new Item.Properties().stacksTo(8)));

    /**
     * 大奔腰上那只葫芦（v16.50 从角色模型里抽出来做的独立物品）。
     *
     * <p>走的是同一套酒器体系：对缸右键装酒、右键喝。每口按瓶算（750 mB），
     * 但葫芦只有一个，所以 stacksTo(1)，喝完还原成空葫芦而不是玻璃瓶。
     */
    public static final DeferredItem<Item> GOURD = GuomanRegistries.ITEMS.register("qixia_wine_gourd",
            () -> new Gourd(new Item.Properties().stacksTo(1)
                    .rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    private QixiaWineVessels() {
    }

    public static void init() {
        // 静态字段已在类加载时登记
    }

    public static ItemStack bowl(String wineId) {
        return filled(BOWL.get(), wineId);
    }

    public static ItemStack bottle(String wineId) {
        return filled(BOTTLE.get(), wineId);
    }

    private static ItemStack filled(Item item, String wineId) {
        ItemStack stack = new ItemStack(item);
        if (QixiaWines.byId(wineId) != null) {
            stack.set(WINE.get(), wineId);
        }
        return stack;
    }

    /** 器皿能盛多少。 */
    public static int capacityOf(ItemStack stack) {
        if (stack.is(net.minecraft.world.item.Items.BOWL)) return QixiaWineFluids.BOWL_MB;
        if (stack.is(net.minecraft.world.item.Items.GLASS_BOTTLE)) return QixiaWineFluids.BOTTLE_MB;
        if (stack.getItem() instanceof Gourd g)return g.cups*QixiaWineFluids.BOTTLE_MB;
        if (stack.getItem() instanceof Vessel vessel) {
            return vessel.bottle ? QixiaWineFluids.BOTTLE_MB : QixiaWineFluids.BOWL_MB;
        }
        return 0;
    }

    /** 效果时长倍率。 */
    public static int servingOf(ItemStack s){
        return s.getItem() instanceof Gourd ? QixiaWineFluids.BOTTLE_MB : capacityOf(s);
    }
    public static int amountOf(ItemStack s){
        if(!isFilledVessel(s))return 0;
        // Earlier saves contained a single drink and no count. Never upgrade that drink to a full gourd.
        if(s.getItem() instanceof Gourd g)
            return Math.clamp(s.getOrDefault(SERVINGS.get(),1),1,g.cups)*QixiaWineFluids.BOTTLE_MB;
        return capacityOf(s);
    }
    static boolean transferGourd(ItemStack stack,FluidTank tank,int grade,boolean refill){
        if(!(stack.getItem() instanceof Gourd) || stack.getCount()!=1)return false;
        if(isFilledVessel(stack)&&!refill){
            if(!pourInto(stack,tank))return false;
            stack.remove(WINE.get());stack.remove(GRADE.get());stack.remove(SERVINGS.get());return true;
        }
        var filled=fillFrom(stack,tank,grade);
        if(filled.isEmpty())return false;
        stack.set(WINE.get(),wineOf(filled));stack.set(SERVINGS.get(),filled.get(SERVINGS.get()));
        if(grade>0)stack.set(GRADE.get(),grade);else stack.remove(GRADE.get());
        return true;
    }

    public static float durationMul(ItemStack stack) {
        return stack.getItem() instanceof Vessel vessel && vessel.bottle ? 1.4F : 1.0F;
    }

    public static boolean isVessel(ItemStack stack) {
        return stack.getItem() instanceof Vessel || stack.is(net.minecraft.world.item.Items.BOWL) || stack.is(net.minecraft.world.item.Items.GLASS_BOTTLE);
    }

    /** 空的碗或瓶——能接酒。 */
    public static boolean isEmptyVessel(ItemStack stack) {
        return isVessel(stack) && wineOf(stack).isEmpty();
    }

    /** 盛着酒的碗或瓶。 */
    public static boolean isFilledVessel(ItemStack stack) {
        return isVessel(stack) && !wineOf(stack).isEmpty();
    }

    public static String wineOf(ItemStack stack) {
        String id = stack.get(WINE.get());
        return id == null ? "" : id;
    }

    /** 精酿级数：0 新酒，1..6 级。 */
    public static int gradeOf(ItemStack stack) {
        Integer grade = stack.get(GRADE.get());
        return grade == null ? 0 : Math.max(0, grade);
    }

    /** 只取走一份酒，保留器皿的材质、铁砧改名及其他自定义组件。 */
    public static ItemStack emptyOf(ItemStack stack) {
        if (!(stack.getItem() instanceof Vessel vessel)) return ItemStack.EMPTY;
        ItemStack empty = vessel instanceof Gourd ? stack.copyWithCount(1)
                : stack.transmuteCopy(vessel.bottle ? net.minecraft.world.item.Items.GLASS_BOTTLE
                : net.minecraft.world.item.Items.BOWL, 1);
        empty.remove(WINE.get());
        empty.remove(GRADE.get());
        empty.remove(SERVINGS.get());
        return empty;
    }

    /**
     * 从罐里接一份到器皿上：接得下就扣罐、返回打好标记的器皿，接不下返回空。
     * 罐里酒不够一份也接不出来——半碗不算一碗。
     */
    public static ItemStack fillFrom(ItemStack emptyVessel, FluidTank tank) {
        return fillFrom(emptyVessel, tank, 0);
    }

    /**
     * 从罐里接一份到器皿上，顺便记下"这酒是几级的"。
     * 精酿的级数会跟着碗走：端着它走三条街再喝，还是那一级。
     */
    public static ItemStack fillFrom(ItemStack emptyVessel, FluidTank tank, int grade) {
        if (tank==null || !isVessel(emptyVessel))return ItemStack.EMPTY;
        String wineId=QixiaWineFluids.wineOf(tank.getFluid());
        if(wineId==null || QixiaWines.byId(wineId)==null)return ItemStack.EMPTY;
        boolean gourd=emptyVessel.getItem() instanceof Gourd;
        int have=amountOf(emptyVessel), unit=servingOf(emptyVessel);
        if(!isEmptyVessel(emptyVessel) && (!gourd || !wineId.equals(wineOf(emptyVessel)) || grade!=gradeOf(emptyVessel)))
            return ItemStack.EMPTY;
        int need=Math.min(capacityOf(emptyVessel)-have,tank.getFluidAmount());
        if(unit<=0 || need<unit)return ItemStack.EMPTY;
        need=need/unit*unit;
        if(tank.drain(need,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).getAmount()!=need)
            return ItemStack.EMPTY;
        FluidStack drained=tank.drain(need,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount()!=need)return ItemStack.EMPTY;
        ItemStack out = emptyVessel.is(net.minecraft.world.item.Items.BOWL) ? emptyVessel.transmuteCopy(BOWL.get(), 1) :
                emptyVessel.is(net.minecraft.world.item.Items.GLASS_BOTTLE) ? emptyVessel.transmuteCopy(BOTTLE.get(), 1) : emptyVessel.copyWithCount(1);
        out.set(WINE.get(), wineId);
        if(gourd)out.set(SERVINGS.get(),(have+need)/unit);
        if (grade > 0) {
            out.set(GRADE.get(), grade);
        } else {
            out.remove(GRADE.get());
        }
        return out;
    }

    /** 把器皿里的酒倒回罐里；罐装不下就原样留着。 */
    public static boolean pourInto(ItemStack vesselStack, FluidTank tank) {
        if (!isFilledVessel(vesselStack) || tank == null) {
            return false;
        }
        String wineId = wineOf(vesselStack);
        int amount = amountOf(vesselStack);
        if (amount<=0 || QixiaWines.byId(wineId)==null || tank.fill(QixiaWineFluids.stack(wineId, amount),
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE)!=amount) return false;
        int accepted = tank.fill(QixiaWineFluids.stack(wineId, amount),
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        return accepted >= amount;
    }

    /** 喝一口：器皿没了，换成空碗或空瓶。 */
    public static class Vessel extends Item {

        protected final boolean bottle;

        Vessel(boolean bottle, Properties properties) {
            super(properties);
            this.bottle = bottle;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            String wineId = wineOf(stack);
            QixiaWines.Wine wine = QixiaWines.byId(wineId);
            if (wine == null) {
                return InteractionResultHolder.pass(stack);
            }
            if (level.isClientSide) {
                return InteractionResultHolder.consume(stack);
            }
            if (!(player instanceof net.minecraft.server.level.ServerPlayer server)) {
                return InteractionResultHolder.consume(stack);
            }
            if(server.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(stack);
            int grade = gradeOf(stack);
            float mul = durationMul(stack) * QixiaVatTier.agedMul(grade);
            QixiaWines.quaff(server, wine, mul);
            if (grade > 0) {
                // 精酿多出来那一味：出自哪一级缸，就带那一级的药
                for (net.minecraft.world.effect.MobEffectInstance extra : QixiaVatTier.byGrade(grade).extra()) {
                    server.addEffect(new net.minecraft.world.effect.MobEffectInstance(extra.getEffect(),
                            Math.max(1, Math.round(extra.getDuration() * mul)), extra.getAmplifier()));
                }
            }
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK,
                    SoundSource.PLAYERS, 0.8F, 0.9F + player.getRandom().nextFloat() * 0.2F);
            server.getCooldowns().addCooldown(this, 40);
            if(this instanceof Gourd && !server.getAbilities().instabuild){
                int left=amountOf(stack)/QixiaWineFluids.BOTTLE_MB-1;
                if(left>0){
                    stack.set(SERVINGS.get(),left);
                    server.displayClientMessage(Component.literal("还余 "+left+" 份 · "+QixiaWines.name(wineId)),true);
                    return InteractionResultHolder.consume(stack);
                }
            }
            ItemStack empty = emptyOf(stack);
            if (!server.getAbilities().instabuild) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    return InteractionResultHolder.consume(empty);
                }
                if (!server.getInventory().add(empty)) {
                    server.drop(empty, false);
                }
            }
            return InteractionResultHolder.consume(stack);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.DRINK;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                    TooltipFlag flag) {
            String wineId = wineOf(stack);
            QixiaWines.Wine wine = QixiaWines.byId(wineId);
            if (wine == null) {
                lines.add(Component.literal(bottle ? "空瓶 · 可装 750 mB" : "空碗 · 可装 500 mB")
                        .withStyle(ChatFormatting.DARK_GRAY));
                return;
            }
            lines.add(Component.literal(wine.taste()).withStyle(ChatFormatting.GRAY));
            int grade = gradeOf(stack);
            if (grade > 0) {
                lines.add(Component.literal("精酿 · " + QixiaVatTier.byGrade(grade).cn()
                                + " · 时长 ×" + String.format("%.2f", QixiaVatTier.agedMul(grade)))
                        .withStyle(ChatFormatting.GOLD));
            }
            lines.add(Component.literal((bottle ? "玻璃瓶" : "木碗") + " · "
                            + (bottle ? QixiaWineFluids.BOTTLE_MB : QixiaWineFluids.BOWL_MB) + " mB · 时长 ×"
                            + (bottle ? "1.4" : "1.0"))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        @Override
        public Component getName(ItemStack stack) {
            String wineId = wineOf(stack);
            return Component.literal(wineId.isEmpty()
                    ? (bottle ? "玻璃瓶" : "木碗")
                    : QixiaWines.name(wineId) + (bottle ? "（瓶）" : "（碗）"));
        }
    }

    /**
     * 大奔那只牛皮葫芦。
     *
     * <p>只改三处"看上去像什么"：名字、容量说明、喝完还原成空葫芦。
     * 装酒的判定、精酿级数、喝下去的药效全都复用 {@link Vessel}，
     * 免得酒这一套逻辑出现第二份实现、日后改配方漏掉一只葫芦。
     */
    static final class Gourd extends Vessel {

        private final String cn;
        private final int cups;

        Gourd(Properties properties) {
            this("牛皮酒葫芦", 1, properties);
        }

        Gourd(String cn,int cups, Properties properties) {
            super(true, properties);
            this.cn = cn;
            this.cups=cups;
        }

        @Override
        public Component getName(ItemStack stack) {
            String wineId = wineOf(stack);
            return Component.literal(wineId.isEmpty()
                    ? cn
                    : QixiaWines.name(wineId) + "（" + cn + "）");
        }

        @Override public boolean isBarVisible(ItemStack s){return amountOf(s)>0;}
        @Override public int getBarWidth(ItemStack s){return Math.round(13f*amountOf(s)/capacityOf(s));}
        @Override public int getBarColor(ItemStack s){return 0xeeb347;}
        @Override public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx){
            if(ctx.getPlayer()!=null && ctx.getPlayer().isShiftKeyDown() &&
               ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof QixiaBrewBlockEntity keg){
                if(!ctx.getLevel().isClientSide)keg.useVessel(ctx.getItemInHand(),ctx.getPlayer());
                return net.minecraft.world.InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
            }
            return super.useOn(ctx);
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,TooltipFlag flag) {
            int amt=amountOf(stack);
            var wine=QixiaWines.byId(wineOf(stack));
            lines.add(Component.literal(amt/750+" / "+cups+" 份  ·  "+amt+" / "+capacityOf(stack)+" mB").withStyle(ChatFormatting.GOLD));
            if(wine!=null){
                int grade=gradeOf(stack);
                lines.add(Component.literal(wine.taste()+" · 时长 ×"+String.format(java.util.Locale.ROOT,"%.2f",1.4*QixiaVatTier.agedMul(grade))).withStyle(ChatFormatting.GRAY));
                if(grade>0)lines.add(Component.literal("精酿 · "+QixiaVatTier.byGrade(grade).cn()).withStyle(ChatFormatting.YELLOW));
                lines.add(Component.literal("右键饮一份 · 对缸倒回 · 潜行对缸续同酒").withStyle(ChatFormatting.AQUA));
            }else lines.add(Component.literal("右键接酒 · 不满也可装，每份 750 mB").withStyle(ChatFormatting.GRAY));
        }
    }
}
