package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 内力（真气）。
 *
 * <p>骨架对着《小翔的修仙世界》：施法消耗独立资源、脱战自动回充、界内回得更快、
 * 施法后有一段回气真空。数值不照搬——那边是修仙，这边是武侠：一百点一管，
 * 一门本命剑法满蓄要三十点上下，刚好"三招一停、等两口气"。
 *
 * <p>资源不落盘到 capability，直接走 persistentData 的整数键，和七侠其它数据同源，
 * 身份重选、死亡重生都不会丢。
 *
 * <p>v14.0 三处改动：
 * <ol>
 *   <li><b>上限变成个人的。</b>原本全服一个 {@link #DEFAULT_MAX}，现在每人一个 {@code qixia:qi_max}，
 *       吃「真气丹」往上加、没有封顶。招式消耗照旧是绝对值，所以丹田越大、能连的招越多。</li>
 *   <li><b>回气要吃谷气。</b>自然回气每补一点扣一点饱食消耗，饿到 6 格以下就不再回——
 *       武侠里叫"辟谷则气不生"，游戏里就是不能一边饿着一边回蓝。</li>
 *   <li><b>回气丹。</b>服下后在几秒内把真气补满，走丹力、不吃饱食，也不受施法后的回气真空限制。</li>
 * </ol>
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaQi {

    public static final String KEY = "qixia:qi";
    /** 施法后的回气延迟（tick）：这段时间一点不回。 */
    public static final String DELAY_KEY = "qixia:qi_delay";
    /** 个人真气上限（v14.0）。没有这个键的老存档按 {@link #DEFAULT_MAX} 算。 */
    public static final String MAX_KEY = "qixia:qi_max";
    /** 回气丹剩余丹力（tick）。 */
    public static final String PILL_KEY = "qixia:qi_pill";

    /** 初始上限（没有上限封顶，这只是起跑线）。 */
    public static final int DEFAULT_MAX = 100;
    /** 兼容旧调用：默认上限。 */
    public static final int MAX = DEFAULT_MAX;

    /** 每多少 tick 回一次。 */
    private static final int REGEN_EVERY = 8;
    private static final int REGEN_IN_VOLUME = 2;
    private static final int REGEN_OUTSIDE = 1;
    private static final int REGEN_DELAY = 40;

    /** 每回一点真气的饱食消耗（4.0 消耗 = 1 点饥饿值，所以约 27 点气吃一格）。 */
    private static final float REGEN_EXHAUSTION = 0.15F;
    /** 饿到这个数以下就不再自然回气。 */
    public static final int HUNGER_FLOOR = 6;

    /** 回气丹：总时长与每段间隔。 */
    public static final int PILL_TICKS = 100;
    private static final int PILL_STEP = 10;

    private QixiaQi() {
    }

    // ------------------------------------------------------------------ 上限

    /** 这个人的真气上限。 */
    public static int max(ServerPlayer player) {
        int stored = rawMax(player);
        return Math.max(DEFAULT_MAX, stored + capacitySkillBonus(player));
    }

    /** 丹田容量与武艺令的临时上限分开保存。 */
    private static int rawMax(ServerPlayer player) {
        int stored = player.getPersistentData().getInt(MAX_KEY);
        return Math.max(DEFAULT_MAX, stored);
    }

    private static int capacitySkillBonus(ServerPlayer player) {
        return com.guoman.dimension.volumes.qixia.wuyi.Manual.active(player,"heart.songtao")?20:0;
    }

    /** 扩丹田：真气丹走这里，不设封顶。 */
    public static int addMax(ServerPlayer player, int amount) {
        int now = rawMax(player);
        int next = Math.max(DEFAULT_MAX, now + amount);
        player.getPersistentData().putInt(MAX_KEY, next);
        // 扩完顺手把新多出来的那一截补满，不然"吃了丹没感觉"
        if (amount > 0) {
            set(player, get(player) + amount);
        }
        return next;
    }

    /**
     * 回气间隔：基准 8 tick，手上的锻造剑剑穗内劲越足回得越快，最快 3 tick 一次。
     *
     * <p>只认主手剑——把剑收起来就按身体本身算。这样"剑穗"不是纸面数字，
     * 而是真的决定"打完一套还要等多久"。
     */
    public static int regenEvery(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof QixiaItems.QixiaSwordItem) {
            float bonus = QixiaItems.QixiaSwordItem.regenBonus(main);
            return Math.max(3, REGEN_EVERY - Math.round(bonus * 2.5F));
        }
        return REGEN_EVERY;
    }

    public static int get(ServerPlayer player) {
        return Math.max(0, Math.min(max(player), player.getPersistentData().getInt(KEY)));
    }

    public static void set(ServerPlayer player, int value) {
        if (com.guoman.dimension.volumes.qixia.chord.Gathering.wound(player)>0 && value>get(player)) return;
        player.getPersistentData().putInt(KEY, Math.max(0, Math.min(max(player), value)));
    }

    public static void fill(ServerPlayer player) {
        set(player, max(player));
        player.getPersistentData().putInt(DELAY_KEY, 0);
    }

    public static boolean has(ServerPlayer player, int amount) {
        return get(player) >= amount;
    }

    public static boolean consume(ServerPlayer player, int amount) {
        if (com.guoman.dimension.volumes.qixia.chord.Gathering.bound(player)) return false;
        int now = get(player);
        if (now < amount) {
            return false;
        }
        set(player, now - amount);
        player.getPersistentData().putInt(DELAY_KEY, REGEN_DELAY);
        return true;
    }

    public static void restore(ServerPlayer player, int amount) {
        set(player, get(player) + amount);
    }

    /** 界内（七侠次元）判定，只用维度路径，不拉 World 依赖。 */
    public static boolean inVolume(ServerPlayer player) {
        return player.level().dimension().location().getPath().equals("qixia");
    }

    /** 手上是不是七侠剑（用于常驻 HUD，不握剑就不打扰）。 */
    public static boolean holdingSword(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        return QixiaWeaponGrades.swordIdentity(main) != null;
    }

    // ------------------------------------------------------------------ 回气丹

    /** 服下回气丹：丹力走满，期间按段把真气推到上限。 */
    public static void startPill(ServerPlayer player) {
        player.getPersistentData().putInt(PILL_KEY, PILL_TICKS);
        player.getPersistentData().putInt(DELAY_KEY, 0);
    }

    public static boolean onPill(ServerPlayer player) {
        return player.getPersistentData().getInt(PILL_KEY) > 0;
    }

    /** 每 tick 推进一步丹力；返回这一拍有没有补上真气。 */
    private static boolean tickPill(ServerPlayer player) {
        int left = player.getPersistentData().getInt(PILL_KEY);
        if (left <= 0) {
            return false;
        }
        left--;
        player.getPersistentData().putInt(PILL_KEY, left);
        boolean healed = false;
        // 每满 PILL_STEP 补一段，十段推满整管
        if (left % PILL_STEP == 0 || left == 0) {
            int step = Math.max(1, Math.round(max(player) / 10.0F));
            if (get(player) < max(player)) {
                restore(player, step);
                healed = true;
            }
        }
        return healed;
    }

    // ------------------------------------------------------------------ 条

    /** 内力条：「██████░░░░」十格，颜色按余量走绿→黄→红。 */
    public static String bar(int qi) {
        return bar(qi, DEFAULT_MAX);
    }

    public static String bar(ServerPlayer player) {
        return bar(get(player), max(player));
    }

    public static String bar(int qi, int max) {
        int safeMax = Math.max(1, max);
        int filled = Math.round(qi * 10.0F / safeMax);
        int percent = Math.round(qi * 100.0F / safeMax);
        String color = percent >= 60 ? "§a" : percent >= 30 ? "§e" : "§c";
        StringBuilder sb = new StringBuilder(color);
        for (int i = 0; i < 10; i++) {
            sb.append(i < filled ? "█" : "░");
        }
        sb.append("§7 ").append(qi).append("/").append(safeMax);
        return sb.toString();
    }

    /** 同步内力数值给客户端画长剑气条，不带任何文字。 */
    public static void syncBar(ServerPlayer player) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                new com.guoman.dimension.net.QixiaQiPayload(get(player),max(player)));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        QixiaArts.tickCooldowns(player);
        QixiaTechnique.tickCooldowns(player);

        if(player.tickCount%5==0 && !player.isSpectator() && !player.isCreative()
                && !(player instanceof net.neoforged.neoforge.common.util.FakePlayer))syncBar(player);
        if (com.guoman.dimension.volumes.qixia.chord.Gathering.wound(player)>0) return;
        // 丹力优先：回气丹补的部分不吃饱食、也不管施法后的回气真空
        if (tickPill(player)) {
            if (player.tickCount % 20 == 0 && !(player instanceof net.neoforged.neoforge.common.util.FakePlayer)) {
                player.displayClientMessage(Component.literal("丹力 · " + bar(player))
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            return;
        }

        int delay = player.getPersistentData().getInt(DELAY_KEY);
        if (delay > 0) {
            player.getPersistentData().putInt(DELAY_KEY, delay - 1);
        } else if (player.tickCount % regenEvery(player) == 0) {
            // 谷气不足则气不生：饿着不回真气
            int food = player.getFoodData().getFoodLevel();
            boolean fed = food > HUNGER_FLOOR || player.isCreative() || player.isSpectator();
            if (fed && get(player) < max(player)) {
                int per = inVolume(player) ? REGEN_IN_VOLUME : REGEN_OUTSIDE;
                restore(player, per);
                if (!player.isCreative() && !player.isSpectator()) {
                    player.causeFoodExhaustion(REGEN_EXHAUSTION * per);
                }
            }
        }

    }

    /** 自检/调试用的一句话。 */
    public static Component debugLine(ServerPlayer player) {
        return Component.literal("内力 " + get(player) + "/" + max(player)).withStyle(ChatFormatting.AQUA);
    }
}
