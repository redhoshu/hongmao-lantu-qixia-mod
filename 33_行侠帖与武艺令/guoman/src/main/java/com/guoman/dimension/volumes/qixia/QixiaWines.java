package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 酒（v11）：八味酒 + 一味酒曲。
 *
 * <p>酒不是药。它给的是"短、猛、带后账"的东西：二十来秒的力气，换三四杯之后的头晕。
 * 越烈的酒效果越猛，也越容易把人喝到走不动路——这一条写在 {@link #drunk(ServerPlayer)} 里，
 * 是酒坊这套东西唯一"不划算"的地方，也是它跟药水真正的区别。
 *
 * <p>喝法：手持右键，一口一杯。醉了不劝，只让脚步发飘。
 */
public final class QixiaWines {

    private QixiaWines() {
    }

    /** 静态块已经登记了酒曲与八味酒，这里只是让类被加载一次。 */
    public static void init() {
    }

    /** 一杯酒：名字、滋味、酒色、回饱食、给的效果、醉度加多少。 */
    public record Wine(String id, String cn, String taste, int color, int nutrition,
                       List<MobEffectInstance> effects, int drunkAdd) {
    }

    /** 酒曲：小麦两份加一份糖，可得两份酒曲。没有它，粮泡到烂也出不了酒。 */
    public static final DeferredItem<Item> QU = GuomanRegistries.ITEMS.register("qixia_qu",
            () -> new Item(new Item.Properties().stacksTo(16)));

    private static final Map<String, Wine> TABLE = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<Item>> ITEMS = new LinkedHashMap<>();

    static {
        wine("shaodaozi", "烧刀子", "一口下去喉咙起火，胃里烧出一团暖", 0xFFB5432A, 2,
                List.of(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 0)), 1);
        wine("nverhong", "女儿红", "埋在桂花树下的老酒，甜里带一点土腥", 0xFF7A1E22, 3,
                List.of(new MobEffectInstance(MobEffects.REGENERATION, 300, 0)), 1);
        wine("zhuyeqing", "竹叶青", "青竹味，入口清，落肚慢", 0xFF9FBF4A, 2,
                List.of(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0)), 1);
        wine("guihuayun", "桂花酿", "一开坛满屋桂花，甜得不腻", 0xFFE0A93B, 4,
                List.of(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0),
                        new MobEffectInstance(MobEffects.SATURATION, 20, 0)), 1);
        wine("qingmei", "青梅煮酒", "酸得人一激灵，脚底下却轻了", 0xFF8FA84E, 2,
                List.of(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 0)), 1);
        wine("xuepo", "雪魄", "冷得像把雪含在嘴里，眼睛却亮", 0xFFBFE6EE, 2,
                List.of(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0),
                        new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0)), 1);
        wine("zuixian", "醉仙酿", "以紫颂果为引，酒色像晚霞", 0xFFE0703A, 5,
                List.of(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1),
                        new MobEffectInstance(MobEffects.ABSORPTION, 600, 1)), 2);
        wine("zhuojiu", "浊酒", "粮没配好，发出来浑，能喝，别多喝", 0xFFB9A476, 1,
                List.of(new MobEffectInstance(MobEffects.HUNGER, 200, 0)), 2);
    }

    private static void wine(String id, String cn, String taste, int color, int nutrition,
                             List<MobEffectInstance> effects, int drunkAdd) {
        Wine wine = new Wine(id, cn, taste, color, nutrition, effects, drunkAdd);
        TABLE.put(id, wine);
        ITEMS.put(id, GuomanRegistries.ITEMS.register("qixia_wine_" + id,
                () -> new WineItem(wine, new Item.Properties().stacksTo(8))));
    }

    public static Wine byId(String id) {
        return TABLE.get(id);
    }

    public static Wine of(ItemStack stack) {
        if (!(stack.getItem() instanceof WineItem wineItem)) {
            return null;
        }
        return wineItem.wine;
    }

    public static Map<String, Wine> all() {
        return TABLE;
    }

    /** 酒色：画缸里的酒面、瓶里那截液体都取这个值。 */
    public static int color(String id) {
        Wine wine = byId(id);
        return wine == null ? 0xFFB9A476 : wine.color();
    }

    public static String name(String id) {
        Wine wine = byId(id);
        return wine == null ? "浊酒" : wine.cn();
    }

    /** 粮配味，定酒名；配不上就是浊酒。 */
    public static String resolveWine(ItemStack grain, ItemStack flavor) {
        if (grain.isEmpty() || !isGrain(grain) || flavor.isEmpty()) {
            return "zhuojiu";
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(flavor.getItem());
        String path = id.getPath();
        return switch (path) {
            case "sugar" -> "shaodaozi";
            case "sweet_berries" -> "nverhong";
            case "bamboo" -> "zhuyeqing";
            case "honeycomb", "honey_bottle" -> "guihuayun";
            case "glow_berries" -> "xuepo";
            case "apple" -> "qingmei";
            case "chorus_fruit" -> "zuixian";
            default -> "zhuojiu";
        };
    }

    public static boolean isGrain(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.WHEAT) || stack.is(net.minecraft.world.item.Items.SUGAR_CANE);
    }

    public static boolean isFlavor(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.APPLE) || stack.is(net.minecraft.world.item.Items.CHORUS_FRUIT)
                || stack.is(net.minecraft.world.item.Items.SUGAR) || stack.is(net.minecraft.world.item.Items.SWEET_BERRIES)
                || stack.is(net.minecraft.world.item.Items.BAMBOO) || stack.is(net.minecraft.world.item.Items.HONEYCOMB)
                || stack.is(net.minecraft.world.item.Items.HONEY_BOTTLE) || stack.is(net.minecraft.world.item.Items.GLOW_BERRIES);
    }

    public static ItemStack cup(String id) {
        Wine wine = byId(id);
        DeferredItem<Item> item = ITEMS.get(id);
        return wine == null || item == null ? ItemStack.EMPTY : new ItemStack(item.get());
    }

    public static ItemStack qu() {
        return new ItemStack(QU.get());
    }

    // ------------------------------------------------------------------ 喝

    /**
     * 一口下去的身子变化。器皿只改时长，不改效果本身：
     * 木碗吸味，一口就是一口；玻璃不吸，装得多、走得也深。
     *
     * @param durationMul 效果时长倍率（木碗 1.0、玻璃瓶 1.4）
     */
    public static void quaff(ServerPlayer player, Wine wine, float durationMul) {
        player.getFoodData().eat(wine.nutrition(), 0.6F);
        for (MobEffectInstance effect : wine.effects()) {
            int ticks = Math.max(1, Math.round(effect.getDuration() * durationMul));
            player.addEffect(new MobEffectInstance(effect.getEffect(), ticks, effect.getAmplifier()));
        }
        sip(player);
    }

    // ------------------------------------------------------------------ 醉

    private static final String DRUNK_KEY = "qixia:drunk";

    public static int drunk(ServerPlayer player) {
        return player.getPersistentData().getInt(DRUNK_KEY);
    }

    /**
     * 记一杯。三杯往上，脚步就开始不听使唤：视线摇晃、手脚发沉，走两步要歇一歇。
     * 这一下会把人从"喝得痛快"打回"还是少喝点"，醉度清回去，重新算。
     */
    private static void sip(ServerPlayer player) {
        int level = drunk(player) + 1;
        player.getPersistentData().putInt(DRUNK_KEY, level);
        if (level < 3) {
            return;
        }
        player.getPersistentData().putInt(DRUNK_KEY, 0);
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
        QixiaNotice.push(player, Component.literal("酒意上来，眼前两片天。找条长凳坐一坐。")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    // ------------------------------------------------------------------ 物品

    /** 一杯酒。右键喝一口，酒杯留在手里——酒铺里的碗不是让你摔的。 */
    public static final class WineItem extends Item {

        private final Wine wine;

        WineItem(Wine wine, Properties properties) {
            super(properties);
            this.wine = wine;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide) {
                return InteractionResultHolder.consume(stack);
            }
            if (!(player instanceof ServerPlayer server)) {
                return InteractionResultHolder.consume(stack);
            }
            quaff(server, wine, 1.0F);
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK,
                    SoundSource.PLAYERS, 0.8F, 0.9F + player.getRandom().nextFloat() * 0.2F);
            QixiaNotice.push(server, Component.literal("饮一口" + wine.cn() + "：" + wine.taste())
                    .withStyle(ChatFormatting.GRAY));
            player.getCooldowns().addCooldown(this, 60);
            if (!server.getAbilities().instabuild) {
                stack.shrink(1);
            }
            return InteractionResultHolder.consume(stack);
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines,
                                    TooltipFlag flag) {
            lines.add(Component.literal(wine.taste()).withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("烈度 " + wine.drunkAdd() + "　三杯上头").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
