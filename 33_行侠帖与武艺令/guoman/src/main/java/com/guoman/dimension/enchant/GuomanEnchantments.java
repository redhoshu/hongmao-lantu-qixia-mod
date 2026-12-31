package com.guoman.dimension.enchant;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.QixiaQi;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 国漫次元的附魔层（v16.8）：装备照原版那套走，特色效果自己写。
 *
 * <p>为什么不全塞进 {@code post_attack} 的数据驱动效果：1.21 的 {@code EnchantmentEntityEffect}
 * 只能覆盖"伤害/点燃/药水/粒子"这几件事，而这一卷要的是<b>跟本卷系统咬合</b>的效果——
 * 出刀回内力（{@link QixiaQi}）、用内力顶伤害。
 * 这些只有拿到 {@link ServerPlayer} 和本卷状态才做得了，所以效果写在代码里，
 * {@code data/guoman/enchantment/*.json} 只当"公告牌"：名字、适用物品、等级、代价、互斥。
 *
 * <p>于是有两条线：
 * <ol>
 *   <li><b>原版附魔</b>：七剑登记进 {@code #minecraft:swords}、侠装与果宝甲登记进
 *       {@code #minecraft:chest_armor} 等标签，锋利/耐久/保护这些原样可用——
 *       1.21 的附魔靠 {@code supported_items} 标签认物品，不认"是不是 SwordItem"。</li>
 *   <li><b>本命剑铭</b>：{@link #SIGS} 里的十条，剑七条、甲三条，进附魔台（{@code #minecraft:non_treasure}），
 *       数值只按等级算。</li>
 * </ol>
 *
 * <p>数值口径：所有平伤都加在 {@link LivingDamageEvent.Pre}（此时已经过护甲与抗性），
 * 所以"加 2 点"就是实打实多掉 2 点血，不会被护甲再吃一遍。状态类效果（点燃、冻结、拉拽）
 * 放在 {@link LivingDamageEvent.Post}，那时候伤害已经落定，不会影响本次结算。
 */
public final class GuomanEnchantments {

    private static final String NS = GuomanMod.MOD_ID;

    /** 冰魄的"冻透"阈值：原版冻满要 140 tick，100 就到了"一碰就碎"的程度。 */
    private static final int FROST_SHATTER = 100;

    /** 护体真气：每点伤害要吃几点内力。 */
    private static final float QI_PER_DAMAGE = 3.0F;

    /** 我们打出去的追加伤害会再次触发伤害事件，这个开关把它挡在门外。 */
    private static boolean applying = false;

    // ------------------------------------------------------------------ 十条剑铭

    public static final ResourceKey<Enchantment> CHANGHONG = key("changhong_sunburst");
    public static final ResourceKey<Enchantment> BINGPO = key("bingpo_frost");
    public static final ResourceKey<Enchantment> ZIYUN = key("ziyun_ascend");
    public static final ResourceKey<Enchantment> YUHUA = key("yuhua_petals");
    public static final ResourceKey<Enchantment> BENLEI = key("benlei_thunder");
    public static final ResourceKey<Enchantment> QINGGUANG = key("qingguang_afterimage");
    public static final ResourceKey<Enchantment> XUANFENG = key("xuanfeng_gale");
    public static final ResourceKey<Enchantment> XIAGU = key("xiagu");
    public static final ResourceKey<Enchantment> HUTI = key("huti_zhenqi");

    /** 一条剑铭的说明：id、中文名、一句话效果、tooltip 配色。 */
    public record Sig(String id, String cn, String line, ChatFormatting color) {
    }

    private static final Map<String, Sig> SIGS = new LinkedHashMap<>();

    /**
     * 七道剑铭各认哪一柄剑（v16.41）。
     *
     * <p>数据层的 {@code supported_items} 已经收窄成"单剑标签"，这里再兜一层：
     * 铁砧、命令、创造模式强行贴上去的附魔，只要剑种不对，{@link #level} 就按 0 级算。
     * 甲上的侠骨 / 护体真气不进这张表，不参与剑种判定。
     */
    private static final Map<String, QixiaIdentity> SIG_SWORD = Map.of(
            "changhong_sunburst", QixiaIdentity.HONGMAO,
            "bingpo_frost", QixiaIdentity.LANTU,
            "ziyun_ascend", QixiaIdentity.SHALI,
            "benlei_thunder", QixiaIdentity.DABEN,
            "qingguang_afterimage", QixiaIdentity.TIAOTIAO,
            "yuhua_petals", QixiaIdentity.DOUDOU,
            "xuanfeng_gale", QixiaIdentity.DADA);

    static {
        sig("changhong_sunburst", "长虹·贯日", "刀口带火；砍在正烧着的人身上，火会烧到旁边", ChatFormatting.GOLD);
        sig("bingpo_frost", "冰魄·封脉", "每一刀冻一层；冻透了再砍，冰壳炸开", ChatFormatting.AQUA);
        sig("ziyun_ascend", "紫云·东来", "出刀回内力；内力满时，紫气直接伤人", ChatFormatting.LIGHT_PURPLE);
        sig("yuhua_petals", "雨花·落英", "一剑落下，花瓣扫到身边一圈人", ChatFormatting.GREEN);
        sig("benlei_thunder", "奔雷·走脉", "雷从剑上走，跳到附近几个敌人身上", ChatFormatting.YELLOW);
        sig("qingguang_afterimage", "青光·掠影", "出手后身形不停：攻击间隔清零、脚下生风", ChatFormatting.WHITE);
        sig("xuanfeng_gale", "旋风·扫叶", "把身边人卷到一处，再把眼前这个人扫出去", ChatFormatting.GRAY);
        sig("xiagu", "侠骨", "血量掉到四成以下，护体劲自己绷起来", ChatFormatting.DARK_GRAY);
        sig("huti_zhenqi", "护体真气", "挨打先用内力顶，顶不住才掉血", ChatFormatting.BLUE);
    }

    private GuomanEnchantments() {
    }

    private static ResourceKey<Enchantment> key(String id) {
        return ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    private static void sig(String id, String cn, String line, ChatFormatting color) {
        SIGS.put(id, new Sig(id, cn, line, color));
    }

    public static Map<String, Sig> sigs() {
        return SIGS;
    }

    // ------------------------------------------------------------------ 装配

    public static void init() {
        NeoForge.EVENT_BUS.addListener(GuomanEnchantments::onDamagePre);
        NeoForge.EVENT_BUS.addListener(GuomanEnchantments::onDamagePost);
        NeoForge.EVENT_BUS.addListener(GuomanEnchantments::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(GuomanEnchantments::onTooltip);
        if ("1".equals(System.getenv("GUOMAN_ENCHANT_TEST"))) {
            NeoForge.EVENT_BUS.addListener(GuomanEnchantProbe::onServerStarted);
        }
        GuomanMod.LOGGER.info("[国漫次元] 附魔：{} 道本命剑铭已挂上，七剑 / 侠装 / 果宝甲吃原版附魔标签", SIGS.size());
    }

    // ------------------------------------------------------------------ 读级

    /**
     * 一件东西上某道附魔的等级：直接读 {@code ENCHANTMENTS} 组件。
     *
     * <p>不走 registry 查 {@code Holder}：附魔台、铁砧、{@code /enchant} 最终都写在这个组件里，
     * 按 key 的路径比一遍就够了，也免了 tooltip 那种"手上没有 RegistryAccess"的场合。
     */
    public static int level(ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack.isEmpty()) {
            return 0;
        }
        ItemEnchantments ench = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (ench.isEmpty()) {
            return 0;
        }
        String path = key.location().getPath();
        // v16.41：附魔也认剑。剑种对不上（铁砧硬敲、/enchant 硬上）一律按 0 级算，
        // 所以"冰魄剑上挂着长虹·贯日"既摇不出来，也打不出火。
        if (stack.getItem() instanceof QixiaItems.QixiaSwordItem sword) {
            QixiaIdentity bound = SIG_SWORD.get(path);
            if (bound != null && bound != sword.identity()) {
                return 0;
            }
        }
        for (Holder<Enchantment> holder : ench.keySet()) {
            if (holder.unwrapKey().map(k -> k.location().getPath().equals(path)).orElse(false)) {
                return ench.getLevel(holder);
            }
        }
        return 0;
    }

    /** 身上四件甲里这道附魔的最高级：一件就够，不做叠加。 */
    private static int wornLevel(ServerPlayer player, ResourceKey<Enchantment> key) {
        int best = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            best = Math.max(best, level(player.getItemBySlot(slot), key));
        }
        return best;
    }

    // ------------------------------------------------------------------ tooltip

    /**
     * 附魔的原版名字由 {@link ItemEnchantments#addToTooltip} 自己列出来（绿字），
     * 这里补的是"它到底干什么"——不然玩家只看到"长虹·贯日 III"，不知道砍下去会发生什么。
     */
    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        ItemEnchantments ench = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (ench.isEmpty()) {
            return;
        }
        // 折叠：名字与等级原版已经列了，效果说明只在按住 Shift 时才铺开
        if (!expanded()) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        for (Map.Entry<String, Sig> entry : SIGS.entrySet()) {
            int lv = level(stack, key(entry.getKey()));
            if (lv <= 0) {
                continue;
            }
            Sig sig = entry.getValue();
            lines.add(Component.translatable("enchantment.guoman." + sig.id())
                    .withStyle(sig.color())
                    .append(Component.literal(" " + roman(lv) + "｜").withStyle(sig.color()))
                    .append(Component.translatable("enchantment.guoman." + sig.id() + ".desc")
                            .withStyle(sig.color())));
        }
        if (!lines.isEmpty()) {
            event.getToolTip().add(Component.translatable("tooltip.guoman.enchant.header")
                    .withStyle(ChatFormatting.DARK_AQUA));
            event.getToolTip().addAll(lines);
        }
    }

    /**
     * 客户端是否按住 Shift：折叠/展开的唯一开关。
     *
     * <p>tooltip 只在客户端拼，所以这里直接问 {@code Screen}；服务端万一调到（自检、日志）
     * 会抛 {@code NoClassDefFoundError}，catch 住当折叠处理，不连累主流程。
     */
    public static boolean expanded() {
        try {
            return net.minecraft.client.gui.screens.Screen.hasShiftDown();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String roman(int lv) {
        return switch (lv) {
            case 1 -> "Ⅰ";
            case 2 -> "Ⅱ";
            case 3 -> "Ⅲ";
            case 4 -> "Ⅳ";
            default -> "Ⅴ";
        };
    }

    // ------------------------------------------------------------------ 出刀：加伤（Pre）

    /**
     * 平伤口径都在这里：此刻 {@code getNewDamage()} 已经过护甲、抗性与减伤，
     * 加多少就是实掉多少。
     */
    private static void onDamagePre(LivingDamageEvent.Pre event) {
        if (applying) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack sword = player.getMainHandItem();
        if (!(sword.getItem() instanceof QixiaItems.QixiaSwordItem)) {
            return;
        }

        float extra = 0.0F;

        // 长虹：目标已经在烧 → 火上加火
        int changhong = level(sword, CHANGHONG);
        if (changhong > 0 && victim.getRemainingFireTicks() > 0) {
            extra += 1.5F * changhong;
        }

        // 冰魄：冻透了再砍，冰壳炸开
        int bingpo = level(sword, BINGPO);
        if (bingpo > 0 && victim.getTicksFrozen() >= FROST_SHATTER) {
            extra += 2.0F * bingpo;
        }

        // 紫云：内力已满，紫气转成杀力
        int ziyun = level(sword, ZIYUN);
        if (ziyun > 0 && QixiaQi.get(player) >= QixiaQi.max(player)) {
            extra += ziyun;
        }

        if (extra > 0.0F) {
            event.setNewDamage(event.getNewDamage() + extra);
        }
    }

    // ------------------------------------------------------------------ 出刀：状态（Post）

    private static void onDamagePost(LivingDamageEvent.Post event) {
        if (applying) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack sword = player.getMainHandItem();
        if (!(sword.getItem() instanceof QixiaItems.QixiaSwordItem)) {
            return;
        }
        float dealt = event.getNewDamage();
        if (dealt <= 0.0F) {
            return;
        }

        changhong(level, player, victim, sword);
        bingpo(level, victim, sword);
        ziyun(level, player, sword);
        yuhua(level, player, victim, sword, dealt);
        benlei(level, player, victim, sword);
        qingguang(level, player, sword);
        xuanfeng(level, player, victim, sword);
    }

    /** 长虹：没烧着就点；已经烧着，就把火分给身边几个人。 */
    private static void changhong(ServerLevel level, ServerPlayer player, LivingEntity victim, ItemStack sword) {
        int lv = level(sword, CHANGHONG);
        if (lv <= 0) {
            return;
        }
        if (victim.getRemainingFireTicks() > 0) {
            int spread = 0;
            for (LivingEntity other : nearby(player, victim, 3.0D, lv)) {
                other.igniteForSeconds(3.0F);
                BladeSignal.shape(level, BladeSignal.ARC, victim.getBoundingBox().getCenter(),
                        other.getBoundingBox().getCenter(), QixiaIdentity.HONGMAO.color(), .43f, 8, other.getId());
                spread++;
            }
            if (spread > 0) {
                play(level, victim, SoundEvents.BLAZE_SHOOT, 0.45F, 1.25F);
            }
        } else {
            victim.igniteForSeconds(2.0F + 2.0F * lv);
        }
        BladeSignal.shape(level, BladeSignal.RISE, victim.position(), victim.getEyePosition(),
                QixiaIdentity.HONGMAO.color(), .32f + .06f * lv, 8, victim.getId());
    }

    /** 冰魄：冻得越深越慢；冻透的这一刀已经加过伤，这里把冰壳"炸"掉。 */
    private static void bingpo(ServerLevel level, LivingEntity victim, ItemStack sword) {
        int lv = level(sword, BINGPO);
        if (lv <= 0) {
            return;
        }
        if (victim.getTicksFrozen() >= FROST_SHATTER) {
            victim.setTicksFrozen(0);
            play(level, victim, SoundEvents.GLASS_BREAK, 0.55F, 1.7F);
            BladeSignal.shape(level, BladeSignal.FADE, victim.position(), victim.getEyePosition(),
                    QixiaIdentity.LANTU.color(), 1.1f, 11, victim.getId());
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * lv, 1));
        } else {
            victim.setTicksFrozen(Math.min(140, victim.getTicksFrozen() + 40 * lv));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40 * lv, 0));
            BladeSignal.shape(level, BladeSignal.WALL, victim.position(), victim.getEyePosition(),
                    QixiaIdentity.LANTU.color(), .56f, 9, victim.getId());
        }
    }

    /** 紫云：内力没满就补，满了这一刀已经在 Pre 里加过伤了。 */
    private static void ziyun(ServerLevel level, ServerPlayer player, ItemStack sword) {
        int lv = level(sword, ZIYUN);
        if (lv <= 0) {
            return;
        }
        if (QixiaQi.get(player) >= QixiaQi.max(player)) {
            return;
        }
        QixiaQi.restore(player, 2 * lv);
        BladeSignal.shape(level, BladeSignal.RISE, player.position(), player.getEyePosition(),
                QixiaIdentity.SHALI.color(), .4f + .06f * lv, 9, player.getId());
        play(level, player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.35F, 1.5F);
    }

    /** 雨花：按这一刀实际打出的伤害分红给身边一圈敌人。 */
    private static void yuhua(ServerLevel level, ServerPlayer player, LivingEntity victim, ItemStack sword, float dealt) {
        int lv = level(sword, YUHUA);
        if (lv <= 0) {
            return;
        }
        float share = 0.25F * lv * dealt;
        int hit = 0;
        for (LivingEntity other : nearby(player, victim, 2.5D, 8)) {
            extraDamage(player, other, share);
            hit++;
        }
        if (hit > 0) BladeSignal.shape(level, BladeSignal.SEAL, victim.position(), victim.position(),
                QixiaIdentity.DOUDOU.color(), 2.5f, 10, victim.getId());
        if (hit > 0) {
            play(level, victim, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.0F);
        }
    }

    /** 奔雷：雷电从主目标跳到附近几个，每个吃 2×级 的魔法伤（不过甲）。 */
    private static void benlei(ServerLevel level, ServerPlayer player, LivingEntity victim, ItemStack sword) {
        int lv = level(sword, BENLEI);
        if (lv <= 0) {
            return;
        }
        float damage = 2.0F * lv;
        int arcs = 0;
        for (LivingEntity other : nearby(player, victim, 3.5D, lv)) {
            extraDamage(player, other, damage);
            arc(level, victim, other);
            arcs++;
        }
        if (arcs == 0) BladeSignal.shape(level, BladeSignal.ARC, victim.getEyePosition(),
                victim.position(), QixiaIdentity.DABEN.color(), .52f, 6, victim.getId());
        play(level, victim, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.35F, 1.45F);
        if (arcs > 0) {
            play(level, victim, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.25F, 1.4F);
        }
    }

    /** 青光：出手后攻击间隔清零（下一刀不用等），脚下带 2×级 秒的风。 */
    private static void qingguang(ServerLevel level, ServerPlayer player, ItemStack sword) {
        int lv = level(sword, QINGGUANG);
        if (lv <= 0) {
            return;
        }
        player.resetAttackStrengthTicker();
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40 * lv, lv - 1));
        BladeSignal.shape(level, BladeSignal.HALO, player.position(), player.position(),
                QixiaIdentity.TIAOTIAO.color(), .64f, 8, player.getId());
        play(level, player, SoundEvents.BREEZE_SHOOT, 0.4F, 1.6F);
    }

    /** 旋风：身边人被卷到一处，眼前这个人被扫出去。 */
    private static void xuanfeng(ServerLevel level, ServerPlayer player, LivingEntity victim, ItemStack sword) {
        int lv = level(sword, XUANFENG);
        if (lv <= 0) {
            return;
        }
        victim.knockback(0.35D + 0.25D * lv, player.getX(), player.getZ());
        for (LivingEntity other : nearby(player, victim, 3.0D, 4)) {
            Vec3 pull = victim.position().subtract(other.position());
            if (pull.lengthSqr() < 1.0E-4D) {
                continue;
            }
            pull = pull.normalize();
            other.push(pull.x * 0.45D, 0.12D, pull.z * 0.45D);
            other.hurtMarked = true;
            other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 + 10 * lv, 0));
        }
        BladeSignal.shape(level, BladeSignal.SEAL, victim.position(), victim.position(),
                QixiaIdentity.DADA.color(), 3f, 9, victim.getId());
        play(level, victim, SoundEvents.BREEZE_SHOOT, 0.45F, 0.85F);
    }

    // ------------------------------------------------------------------ 挨打：甲（Incoming）

    /**
     * 甲的两条都在 {@link LivingIncomingDamageEvent}：这时还没算护甲，改 {@code setAmount}
     * 才改得动最终伤害。护体真气先扣（内力抵掉的部分完全不进血），侠骨再按比例减。
     */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.level().isClientSide()) {
            return;
        }
        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }
        ServerLevel level = player.serverLevel();

        int huti = wornLevel(player, HUTI);
        if (huti > 0 && QixiaQi.get(player) > 0) {
            float cap = 2.0F * huti;
            int affordable = (int) (QixiaQi.get(player) / QI_PER_DAMAGE);
            float absorb = Math.min(amount, Math.min(cap, affordable));
            absorb = (float) Math.floor(absorb);
            if (absorb > 0.0F) {
                QixiaQi.consume(player, Math.round(absorb * QI_PER_DAMAGE));
                amount -= absorb;
                event.setAmount(amount);
                BladeSignal.shape(level, BladeSignal.WALL, player.position(), player.getEyePosition(),
                        0xffcf72, .91f, 10, player.getId());
                play(level, player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5F, 1.05F);
            }
        }

        int xiagu = wornLevel(player, XIAGU);
        if (xiagu > 0 && player.getHealth() <= player.getMaxHealth() * 0.4F) {
            event.setAmount(amount * (1.0F - 0.08F * xiagu));
            BladeSignal.shape(level, BladeSignal.RISE, player.position(), player.getEyePosition(),
                    0x8effc3, .63f, 10, player.getId());
        }
    }

    // ------------------------------------------------------------------ 小工具

    /** 落在中心附近、站着、不是玩家自己的敌人：按距离取最近几个。 */
    private static List<LivingEntity> nearby(ServerPlayer player, LivingEntity center, double radius, int limit) {
        AABB box = center.getBoundingBox().inflate(radius);
        List<LivingEntity> list = center.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator() && e != center && e != player && hostile(player, e));
        list.sort((a, b) -> Double.compare(a.distanceToSqr(center), b.distanceToSqr(center)));
        if (list.size() > limit) {
            return new ArrayList<>(list.subList(0, limit));
        }
        return list;
    }

    /** 只打"该打的"：亡灵/怪物一类，以及刚刚打过玩家的人。宠物、村民不卷进来。 */
    private static boolean hostile(ServerPlayer player, LivingEntity entity) {
        if (entity instanceof Enemy) {
            return true;
        }
        return entity.getLastHurtByMob() == player;
    }

    /**
     * 追加伤害：先把这个人的无敌帧清零，否则同一 tick 里第二段伤害会被原版吞掉。
     * {@code applying} 挡住递归——我们自己的伤害又会触发同一套事件。
     */
    private static void extraDamage(ServerPlayer player, LivingEntity target, float amount) {
        if (amount <= 0.0F || !target.isAlive() || target == player) {
            return;
        }
        applying = true;
        try {
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), amount);
        } finally {
            applying = false;
        }
    }

    /** 每个实际跳转的目标只接收一条雷弧。 */
    private static void arc(ServerLevel level, LivingEntity from, LivingEntity to) {
        BladeSignal.shape(level, BladeSignal.ARC, from.getBoundingBox().getCenter(),
                to.getBoundingBox().getCenter(), QixiaIdentity.DABEN.color(), .78f, 9, to.getId());
    }

    private static void play(ServerLevel level, LivingEntity at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
