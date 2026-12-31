package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 卷二物品总表（方案附 A 的命名口径）。
 *
 * <p>三类东西：
 * <ul>
 *   <li><b>七剑</b>：普通 {@link Item} + 攻击属性修正。不继承 {@code SwordItem}——
 *       1.21.1 的剑靠 {@code Tier} 反算伤害，而七把剑的数值来自方案表（+7 伤/-2.4 速 这种绝对值），
 *       直接用属性修正更直白，也不会被 Tier 的"木剑 +0"口径稀释；</li>
 *   <li><b>七套侠装</b>：每身份一件胸甲 + 独立装甲材质（贴图层按身份分色），穿上立刻能认出是谁；</li>
 *   <li><b>21 件信物</b>：7 角色 × 3 类别（随身物 / 兵器残片 / 心印），心印兼任"剑魂"与山门钥匙。</li>
 * </ul>
 */
public final class QixiaItems {

    /** 信物三类：方案 8.2。 */
    public static final String KIND_SUISHEN = "suishen";
    public static final String KIND_CANPIAN = "canpian";
    public static final String KIND_XINYIN = "xinyin";
    public static final String[] TOKEN_KINDS = {KIND_SUISHEN, KIND_CANPIAN, KIND_XINYIN};

    private static final Map<String, DeferredItem<Item>> SWORDS = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<Item>> TOKENS = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<Item>> RAIMENTS = new LinkedHashMap<>();
    private static final Map<String, DeferredHolder<ArmorMaterial, ArmorMaterial>> MATERIALS = new LinkedHashMap<>();

    static {
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            SWORDS.put(identity.id(), registerSword(identity));
            for (String kind : TOKEN_KINDS) {
                TOKENS.put(identity.tokenItemId(kind), registerToken(identity, kind));
            }
            MATERIALS.put(identity.id(), registerMaterial(identity));
            RAIMENTS.put(identity.id(), registerRaiment(identity));
        }
    }

    // ------------------------------------------------------------------ 通用道具

    /** 洗心丹：清身份（保留声望/图鉴）。 */
    public static final DeferredItem<Item> XIXIN_DAN = GuomanRegistries.ITEMS.register("qixia_xixin_dan",
            () -> new ResetItem(true));

    /** 蛇形剑（v16.46）：马三娘的软剑——剑身走蛇形波，护手是一条昂头的蛇。
     *  七剑之外唯一认"任意剑法"的兵器：紫云剑被玩家占着时，她换这一柄。 */
    public static final DeferredItem<Item> SHEXING_SWORD = GuomanRegistries.ITEMS.register("qixia_shexing_sword",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON,
                    new Item.Properties().stacksTo(1).durability(1400).rarity(Rarity.RARE)
                            .attributes(plainSwordAttributes(8.0D, -2.2D))));

    private static ItemAttributeModifiers plainSwordAttributes(double damage, double speed) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                                damage - 1.0D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                                speed, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /** 悟道石仅精进已学招式。 */
    public static final DeferredItem<Item> WUDAO_STONE = GuomanRegistries.ITEMS.register("qixia_wudao_stone",
            () -> new ResetItem(false));

    private static final class ResetItem extends Item {
        private final boolean identityReset;

        ResetItem(boolean identityReset) {
            super(new Item.Properties().stacksTo(8).rarity(Rarity.UNCOMMON));
            this.identityReset = identityReset;
        }

        private String hint() {
            return identityReset ? "潜行右键清除身份、阵营和章节，保留声望、图鉴和师承"
                    : "潜行右键提升已佩戴的当前招式 5 点熟练度";
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal(hint()).withStyle(ChatFormatting.YELLOW));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
            ItemStack stack = user.getItemInHand(hand);
            if (user instanceof ServerPlayer player) {
                if (!player.isShiftKeyDown()) {
                    player.displayClientMessage(Component.literal(hint()), true);
                    return InteractionResultHolder.fail(stack);
                }
                if (identityReset) {
                    if (!QixiaIdentityService.settled(player)) {
                        player.displayClientMessage(Component.literal("尚未选择身份或阵营，无需洗心。"), true);
                        return InteractionResultHolder.fail(stack);
                    }
                    QixiaPlayerData.clearIdentity(player);
                } else {
                    var active=com.guoman.dimension.volumes.qixia.wuyi.Manual.current(player);
                    if(active==null||!com.guoman.dimension.volumes.qixia.wuyi.Manual.active(player,active.id())){
                        player.displayClientMessage(Component.literal("请先佩令并选定已学招式。"),true);
                        return InteractionResultHolder.fail(stack);
                    }
                    String key=active.classic()!=null&&active.classic().tier()==QixiaTechnique.Tier.CORE?
                            active.classic().identity().id():active.id();
                    if(QixiaProficiency.mastered(player,key)){
                        player.displayClientMessage(Component.literal("此招已臻化境。"),true);
                        return InteractionResultHolder.fail(stack);
                    }
                    int value=QixiaProficiency.add(player,key,5);
                    QixiaNotice.push(player, Component.literal("「"+active.name()+"」熟练度 "+value+"/100"));
                }
                if (!player.getAbilities().instabuild) stack.shrink(1);
                player.getCooldowns().addCooldown(this, 20);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    /** 练功木桩（v16.19）：立在地上给人试招、看伤害。 */
    public static final DeferredItem<Item> TRAINING_DUMMY = GuomanRegistries.ITEMS.register("qixia_training_dummy",
            () -> new QixiaDummyItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<QixiaConsoleItem> CONSOLE = GuomanRegistries.ITEMS.register("qixia_console",
            QixiaConsoleItem::new);

    /** 灵溪玉璧与流星锤各自有独立的物品模型。 */
    public static final DeferredItem<Item> JADE = GuomanRegistries.ITEMS.register("qixia_lingxi_yubi", JadeItem::new);
    public static final DeferredItem<Item> HUANHUAN = GuomanRegistries.ITEMS.register("qixia_huanhuan_jade",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> WATER_FIRE = GuomanRegistries.ITEMS.register("qixia_water_fire_staff",
            () -> new Item(new Item.Properties().durability(720).rarity(Rarity.RARE)
                    .attributes(QixiaWeaponGrades.blunt(QixiaWeaponGrades.Grade.IRON))));
    public static final DeferredItem<Item> LEFT_MANUAL = GuomanRegistries.ITEMS.register("qixia_left_manual",SwordTomb::new);
    public static final DeferredItem<SilkParasol> PARASOL = GuomanRegistries.ITEMS.register("qixia_silk_parasol",SilkParasol::new);
    public static final DeferredItem<QinItem> QIN = GuomanRegistries.ITEMS.register("qixia_dada_qin",QinItem::new);
    public static final DeferredItem<Item> FAN = GuomanRegistries.ITEMS.register("qixia_bajiao_shan",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> ANTIDOTE = GuomanRegistries.ITEMS.register("qixia_zhaohunyin_jieyao",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<SwordItem> BAMBOO = GuomanRegistries.ITEMS.register("qixia_zhu_jian",
            () -> new SwordItem(Tiers.WOOD,new Item.Properties()
                    .attributes(SwordItem.createAttributes(Tiers.WOOD,3,-2.4f))));
    /** Ordinary sidearm. Deliberately outside the seven identities and their graded blades. */
    public static final DeferredItem<SwordItem> ELDER_SWORD = GuomanRegistries.ITEMS.register("bai_mao_sword",
            () -> new SwordItem(Tiers.IRON, new Item.Properties()
                    .attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4f))));
    public static final DeferredItem<Item> METEOR = GuomanRegistries.ITEMS.register("qixia_liuxing_chui",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> WHEEL = GuomanRegistries.ITEMS.register("qixia_wheel",
            () -> new QixiaWheelItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    /** 伏击战利品：剧情道具，用于兑换他人信物。 */
    public static final DeferredItem<Item> AMBUSH_RELIC = GuomanRegistries.ITEMS.register("qixia_ambush_relic",
            () -> new Item(new Item.Properties().stacksTo(32)));

    /**
     * 试剑帖：v10.2 起挑战七侠的唯一入口。
     *
     * <p>不靠命令：拿它对着某位七侠右键 = 请教一剑；对着空气右键 = 翻开试剑簿看进度。
     */
    public static final DeferredItem<Item> CHALLENGE = GuomanRegistries.ITEMS.register("qixia_challenge",
            () -> new QixiaChallengeItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    /** 玉麒麟笛：21 件信物全收的奖励，次元内吹响即召坐骑。 */
    public static final DeferredItem<Item> YULIN_WHISTLE = GuomanRegistries.ITEMS.register("qixia_yulin_whistle",
            () -> new QixiaWhistleItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    /** 七侠山河图：右键展开同心环地图（暮色森林式的书本式地图）。 */
    public static final DeferredItem<Item> MAP = GuomanRegistries.ITEMS.register("qixia_map",
            () -> new QixiaMapItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    /** 镜坯需要白猫指引的星位才能开光。成镜沿用原注册名和回程数据。 */
    public static final DeferredItem<Item> HOME_CALL=GuomanRegistries.ITEMS.register("qixia_bamboo_invitation",
            ()->new com.guoman.dimension.volumes.qixia.prologue.Couriers(0));
    public static final DeferredItem<Item> FATHER_NOTE=GuomanRegistries.ITEMS.register("qixia_elder_letter",
            ()->new com.guoman.dimension.volumes.qixia.prologue.Couriers(1));
    public static final DeferredItem<Item> SON_NOTE=GuomanRegistries.ITEMS.register("qixia_hongmao_reply",
            ()->new com.guoman.dimension.volumes.qixia.prologue.Couriers(2));
    public static final DeferredItem<Item> MIRROR_BLANK = GuomanRegistries.ITEMS.register("qixia_mirror_blank",
            com.guoman.dimension.volumes.qixia.prologue.MirrorBlankItem::new);
    public static final DeferredItem<Item> MIRROR = GuomanRegistries.ITEMS.register("qixia_mirror",
            () -> new QixiaMirrorItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // ------------------------------------------------------------------ 御剑（v13.0）

    /**
     * 御剑心诀：一次性消耗品。
     *
     * <p>它是"拜师礼"而不是"技能书"：拿它去找虹猫、对他右键，东西没了，人学会了。
     * 之所以不做成右键自学的书，是因为这一门不是七剑里的招，得有人教——
     * 这也是原作里虹猫"教"这件事最省事的落地方式。
     */
    public static final DeferredItem<Item> YUJIAN_SCROLL = GuomanRegistries.ITEMS.register("qixia_yujian_scroll",
            () -> new QixiaYujianScrollItem(new Item.Properties().stacksTo(4).rarity(Rarity.RARE)));

    /**
     * 御剑符：学会之后右键起剑 / 收剑。
     *
     * <p>为什么不挂按键：本作一路都是"实物触发"，加一个 keybind 就要多一张网络包、
     * 还要处理"按键冲突/未安装"的一堆边角；一张符随身带着，按右键即可，联机也一致。
     */
    public static final DeferredItem<Item> YUJIAN_TALISMAN = GuomanRegistries.ITEMS.register("qixia_yujian_talisman",
            () -> new QixiaYujianTalismanItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<Item> WUYI = GuomanRegistries.ITEMS.register("qixia_wuyi_ling",
            com.guoman.dimension.volumes.qixia.wuyi.Pendant::new);

    // ------------------------------------------------------------------ 魔教法器（v18.1）

    /**
     * 离间令：挑动范围内的妖物群起围攻一只被点名的生物。
     *
     * <p>来源是对 {@code kinhirozane/hostility-staff}（MIT）的架构移植——交互流程、
     * 追击距离加成、Brain 记忆三件事照搬，"不往 {@code Mob} 挂混入"改成每 tick 复述。
     * 为什么是魔教的东西：原作里魔教最擅长的从来不是正面砍，是让对面自己先乱。
     */
    public static final DeferredItem<Item> INCITE_TOKEN = GuomanRegistries.ITEMS.register("qixia_incite_token",
            () -> new com.guoman.dimension.volumes.qixia.incite.QixiaInciteStaffItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // ------------------------------------------------------------------ 图谱（v19）

    /**
     * 营造尺（v16.36）：右键地面，就地起一座蒸馏塔。
     *
     * <p>形制跟投影共用 {@link QixiaStillStructure}，料从背包里出。
     */
    public static final DeferredItem<Item> STILL_KIT = GuomanRegistries.ITEMS.register("qixia_still_kit",
            () -> new QixiaStillKitItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    /**
     * 七侠全录：一册分九章——入门、立身、剑、内功、招式、江湖、酒与器、异兽、疑难。
     *
     * <p>书里正文来自 {@code assets/guoman/tome/qixia.json}（59 页），改文案不必编译；
     * 异兽那一章收二十一册：亲手击败，或拿着书潜行右键看它一眼。服务端半身是 {@code QixiaBestiaryMenu}。
     */
    public static final DeferredItem<Item> BESTIARY = GuomanRegistries.ITEMS.register("qixia_bestiary",
            () -> new com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryItem(
                    new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // ------------------------------------------------------------------ 刷怪蛋（v12.1）

    /** 十只妖物的刷怪蛋，id → 蛋。顺序就是创造栏里的顺序。 */
    public static final Map<String, DeferredItem<Item>> EGGS = new LinkedHashMap<>();

    static {
        egg("qixia_egg_lou_luo", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.LOU_LUO));
        egg("qixia_egg_ying_wei", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.YING_WEI));
        egg("qixia_egg_zhu_wujie", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.ZHU_WUJIE));
        egg("qixia_egg_niu_xuanfeng", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.NIU_XUANFENG));
        egg("qixia_egg_hei_xiaohu", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.HEI_XIAOHU));
        egg("qixia_egg_ju_mang", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.JU_MANG));
        egg("qixia_egg_qi_cai_zhu", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.QI_CAI_ZHU));
        // v16.59：四类专兵
        egg("qixia_egg_gong_shou", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.GONG_SHOU));
        egg("qixia_egg_lei_shou", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.LEI_SHOU));
        egg("qixia_egg_yi_shi", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.YI_SHI));
        egg("qixia_egg_chi_hou", () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities
                .type(com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.CHI_HOU));
        // v16.60：五行旗兵 + 白衣兵
        for (com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant flag : new com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant[]{
                com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.MO_JIAO_NV,
                com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.MO_JIAO_JIN,
                com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.MO_JIAO_MU,
                com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.MO_JIAO_SHUI,
                com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.MO_JIAO_HUO,
                com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.MO_JIAO_TU,
                com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.ZHENG_PAI_BING}) {
            egg("qixia_egg_" + flag.id(), () -> com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities.type(flag));
        }
        // v16.60：七侠本人
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            egg("qixia_egg_hero_" + identity.id(),
                    () -> com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities.type(identity));
        }
        // v16.60：五位配角
        for (com.guoman.dimension.volumes.qixia.cast.QixiaCastRole role
                : com.guoman.dimension.volumes.qixia.cast.QixiaCastRole.values()) {
            egg("qixia_egg_cast_" + role.id(),
                    () -> com.guoman.dimension.volumes.qixia.cast.QixiaCastEntities.type(role));
        }
        egg("qixia_egg_heart_tiger", () -> com.guoman.dimension.volumes.qixia.boss.HeartTigerEntities.type());
        egg("qixia_egg_qilin", () -> com.guoman.dimension.volumes.qixia.mount.QixiaQilinSystem.TYPE.get());
        egg("qixia_egg_elder", () -> com.guoman.dimension.volumes.qixia.npc.QixiaElder.TYPE.get());
    }

    private static void egg(String id, java.util.function.Supplier<net.minecraft.world.entity.EntityType<?>> type) {
        EGGS.put(id, GuomanRegistries.ITEMS.register(id,
                () -> new QixiaSpawnEggItem(type, new Item.Properties().stacksTo(16).rarity(Rarity.COMMON))));
    }

    /**
     * 刷怪蛋自检：物品真的注册上了、模型与贴图真的在包里。
     *
     * <p>三种失败各不相同：物品没注册——创造栏里那一格是空的；
     * 缺模型——游戏里显示成紫黑格；缺贴图——模型指向的图找不到，还是紫黑格。
     * 所以分开数，报错时才看得出该补哪一样。
     */
    public static String eggSelfTest() {
        int ok = 0;
        java.util.List<String> bad = new java.util.ArrayList<>();
        for (Map.Entry<String, DeferredItem<Item>> entry : EGGS.entrySet()) {
            String id = entry.getKey();
            boolean bound = entry.getValue().isBound();
            boolean model = QixiaItems.class.getResource("/assets/guoman/models/item/" + id + ".json") != null;
            boolean texture = QixiaItems.class.getResource("/assets/guoman/textures/item/" + id + ".png") != null;
            if (bound && model && texture) {
                ok++;
            } else {
                bad.add(id + (bound ? "" : "(物品)") + (model ? "" : "(模型)") + (texture ? "" : "(贴图)"));
            }
        }
        return "[七侠] 刷怪蛋自检：" + ok + "/" + EGGS.size()
                + (bad.isEmpty() ? " 全部可用" : " 缺 " + String.join("、", bad));
    }

    /** 卷二创造栏。 */    public static final Supplier<CreativeModeTab> TAB = GuomanRegistries.CREATIVE_TABS.register("qixia",
            () -> CreativeModeTab.builder()
                    .title(Component.literal("虹猫蓝兔七侠传"))
                    .icon(() -> new ItemStack(sword(QixiaIdentity.HONGMAO).get()))
                    .displayItems((params, output) -> {
                        for (QixiaIdentity identity : QixiaIdentity.all()) {
                            output.accept(sword(identity).get());
                            // v16.1：剑台（OBJ 立剑用）
                            output.accept(QixiaSwordAltars.item(identity).get());
                            output.accept(raiment(identity).get());
                        }
                        TOKENS.values().forEach(item -> output.accept(item.get()));
                        // v16.52：兵器七档——八剑 ×7 + 奔雷棍 ×7 + 酒葫芦 ×6，共 69 件
                        QixiaWeaponGrades.allStacks().forEach(output::accept);
                        output.accept(XIXIN_DAN.get());
                        output.accept(WUDAO_STONE.get());
                        // v16.19：练功木桩
                        output.accept(TRAINING_DUMMY.get());
        output.accept(SHEXING_SWORD.get());
        output.accept(ELDER_SWORD.get());
                        // v16.59：魔教专兵的兵器（朴刀 / 角弓 / 霹雳雷 / 药囊 / 飞刀）
                        for (var weapon : QixiaFoeGear.weapons()) {
                            output.accept(weapon.get());
                        }
                        output.accept(WHEEL.get());
                        output.accept(JADE.get());output.accept(HUANHUAN.get());output.accept(METEOR.get());
                        output.accept(WATER_FIRE.get());output.accept(LEFT_MANUAL.get());
        output.accept(PARASOL.get());output.accept(QIN.get());output.accept(FAN.get());output.accept(ANTIDOTE.get());output.accept(BAMBOO.get());
                        output.accept(MIRROR_BLANK.get());
            output.accept(HOME_CALL.get());output.accept(FATHER_NOTE.get());output.accept(SON_NOTE.get());
                        output.accept(MIRROR.get());
                        output.accept(MAP.get());
                        output.accept(AMBUSH_RELIC.get());
                        output.accept(YULIN_WHISTLE.get());
                        // v10.2：试剑帖（挑战七侠的实物入口）
                        output.accept(CHALLENGE.get());
                        // v13.0：御剑心诀 + 御剑符
                        output.accept(YUJIAN_SCROLL.get());
                        output.accept(YUJIAN_TALISMAN.get());
                        // v18.1：离间令（魔教法器，Hostility Staff 移植）
                        output.accept(CONSOLE.get());
                        output.accept(INCITE_TOKEN.get());
                        // v20：玉蟾桂花糕（召唤 / 认主）
                        output.accept(com.guoman.dimension.volumes.qixia.maid.QixiaMaidItems.CAKE.get());
                        // v19：七侠异兽录（生物图鉴）
                        output.accept(BESTIARY.get());
                        output.accept(WUYI.get());
                        // v16.29：蒸馏塔、酒缸、酒器
                        output.accept(QixiaStillBlock.STILL_ITEM.get());
                        // v16.36：营造尺（右键一键起塔）
                        output.accept(STILL_KIT.get());
                        output.accept(QixiaBrewKeg.KEG_ITEM.get());
                        for (var vat : QixiaVatBlock.items()) {
                            output.accept(vat.get());
                        }
                        output.accept(QixiaWineVessels.BOWL.get());
                        output.accept(QixiaWineVessels.BOTTLE.get());
                        for (QixiaWines.Wine wine : QixiaWines.all().values()) {
                            output.accept(QixiaWineVessels.bowl(wine.id()));
                            output.accept(QixiaWineVessels.bottle(wine.id()));
                        }
                        output.accept(QixiaWines.qu());
                        // v14.0：两种丹 + 炼丹炉
                        output.accept(QixiaPills.ZHENQI_DAN.get());
                        output.accept(QixiaPills.HUIQI_DAN.get());
                        // v16.18：洗脉丹
                        output.accept(QixiaPills.XIMAI_DAN.get());
                        output.accept(QixiaAlchemyFurnace.FURNACE_ITEM.get());
                        // v10.3：锻造台 / 锻造锤 / 四件剑的部件
                        output.accept(com.guoman.dimension.volumes.qixia.QixiaForgeBlock.FORGE_ITEM.get());
                        output.accept(com.guoman.dimension.volumes.qixia.QixiaForgeParts.hammer().get());
                        for (com.guoman.dimension.volumes.qixia.QixiaForgeParts.Kind kind
                                : com.guoman.dimension.volumes.qixia.QixiaForgeParts.Kind.values()) {
                            output.accept(com.guoman.dimension.volumes.qixia.QixiaForgeParts.part(kind).get());
                        }
                        // v12.1：十只妖物的刷怪蛋
                        EGGS.values().forEach(item -> output.accept(item.get()));
                    })
                    .build());

    private QixiaItems() {
    }

    public static void init() {
        // 触发静态登记
        QixiaSwordAltars.init();
    }

    // ------------------------------------------------------------------ 查询

    public static DeferredItem<Item> sword(QixiaIdentity identity) {
        return SWORDS.get(identity.id());
    }

    public static DeferredItem<Item> raiment(QixiaIdentity identity) {
        return RAIMENTS.get(identity.id());
    }

    public static DeferredItem<Item> token(String tokenId) {
        return TOKENS.get(tokenId);
    }


    public static Map<String, DeferredItem<Item>> tokens() {
        return Map.copyOf(TOKENS);
    }

    public static DeferredHolder<ArmorMaterial, ArmorMaterial> material(QixiaIdentity identity) {
        return MATERIALS.get(identity.id());
    }

    /** 是不是某位七侠的本命信物（用于判定"本命/他者"）。 */
    public static boolean isToken(String itemId) {
        return TOKENS.containsKey(itemId);
    }

    public static String tokenKind(String tokenId) {
        for (String kind : TOKEN_KINDS) {
            if (tokenId.endsWith("_" + kind)) {
                return kind;
            }
        }
        return "";
    }

    public static QixiaIdentity tokenOwner(String tokenId) {
        for (QixiaIdentity identity : QixiaIdentity.all()) {
            if (tokenId.startsWith("qixia_token_" + identity.id() + "_")) {
                return identity;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ 注册实现


    private static DeferredItem<Item> registerSword(QixiaIdentity identity) {        return GuomanRegistries.ITEMS.register(identity.swordItemId(),
                () -> new QixiaSwordItem(identity,
                        new Item.Properties().stacksTo(1).durability(1561).rarity(Rarity.RARE)
                                .attributes(swordAttributes(identity))));
    }

    private static ItemAttributeModifiers swordAttributes(QixiaIdentity identity) {
        // 玩家空手 1 伤 / 4.0 攻速，所以这里填的是"相对空手"的增量
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                                identity.swordDamage() - 1.0D, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                                identity.swordSpeed(), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    private static DeferredItem<Item> registerToken(QixiaIdentity identity, String kind) {
        Rarity rarity = KIND_XINYIN.equals(kind) ? Rarity.EPIC : Rarity.UNCOMMON;
        return GuomanRegistries.ITEMS.register(identity.tokenItemId(kind),
                () -> new QixiaTokenItem(identity, kind, new Item.Properties().stacksTo(1).rarity(rarity)));
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> registerMaterial(QixiaIdentity identity) {
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 0);
        defense.put(ArmorItem.Type.LEGGINGS, 0);
        defense.put(ArmorItem.Type.CHESTPLATE, 6);
        defense.put(ArmorItem.Type.HELMET, 0);
        ResourceLocation layer = ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, identity.armorMaterialId());
        return GuomanRegistries.ARMOR_MATERIALS.register(identity.armorMaterialId(),
                () -> new ArmorMaterial(defense, 12, SoundEvents.ARMOR_EQUIP_LEATHER,
                        () -> Ingredient.of(net.minecraft.world.item.Items.LEATHER),
                        List.of(new ArmorMaterial.Layer(layer)), 0.0F, 0.0F));
    }

    private static DeferredItem<Item> registerRaiment(QixiaIdentity identity) {
        ResourceLocation base = ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "raiment_" + identity.id());
        // v9.3：原来只有 material 给的 6 点护甲，tooltip 里一片空白，穿上也感觉不到区别。
        // 现在把属性写成显式 component：护甲 8 / 韧性 3 / 生命 +4 / 击退抗性 5% / 移速按身份微调。
        ItemAttributeModifiers mods = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR,
                        new AttributeModifier(base.withSuffix("_armor"), 8.0D,
                                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                .add(Attributes.ARMOR_TOUGHNESS,
                        new AttributeModifier(base.withSuffix("_toughness"), 3.0D,
                                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                .add(Attributes.MAX_HEALTH,
                        new AttributeModifier(base.withSuffix("_health"), 4.0D,
                                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                .add(Attributes.KNOCKBACK_RESISTANCE,
                        new AttributeModifier(base.withSuffix("_kb"), 0.05D,
                                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST)
                .add(Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(base.withSuffix("_speed"), identity.raimentSpeed(),
                                AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.CHEST)
                .build();
        return GuomanRegistries.ITEMS.register(identity.raimentItemId(),
                () -> new QixiaRaimentItem(identity, MATERIALS.get(identity.id()),
                        new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(20))
                                .rarity(Rarity.UNCOMMON)
                                .component(DataComponents.ATTRIBUTE_MODIFIERS, mods)));
    }

    /**
     * 给玩家发一套"入门包"：本命素剑 + 侠装 + 七侠令。选身份、洗心丹后都走这里。
     *
     * <p>v10.3 起试剑帖不再随包发放——它要自己合成（纸×2 + 金粒 + 红石 + 墨囊），
     * 本命剑也可以自己上锻造台打一把更强的出来。入门包只保证"能立刻开始玩"，
     * 不再替玩家把整条线走完。
     */
    public static List<String> giveStarterKit(net.minecraft.server.level.ServerPlayer player, QixiaIdentity identity) {
        List<String> given = new ArrayList<>();
        given.add(addOrDrop(player, new ItemStack(sword(identity).get())));
        given.add(addOrDrop(player, new ItemStack(raiment(identity).get())));
        if (!player.getInventory().contains(new ItemStack(WHEEL.get()))) {
            given.add(addOrDrop(player, new ItemStack(WHEEL.get())));
        }
        if(!com.guoman.dimension.volumes.qixia.wuyi.Manual.present(player)&&!player.getPersistentData().getBoolean("qixia:wuyi_first")){
            given.add(addOrDrop(player,new ItemStack(WUYI.get())));
            player.getPersistentData().putBoolean("qixia:wuyi_first",true);
        }
        return given;
    }

    private static String addOrDrop(net.minecraft.server.level.ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        return stack.getHoverName().getString();
    }

    // ------------------------------------------------------------------ 两个自定义物品

    /**
     * 侠装：一件胸甲，数值写在 {@code ATTRIBUTE_MODIFIERS} 组件里。
     *
     * <p>这样穿上有实效、tooltip 里也列得出来——旧版只靠 ArmorMaterial 的防御值，
     * 玩家看到的就是一件"写着侠装、穿上没感觉"的皮甲。
     */
    public static class QixiaRaimentItem extends ArmorItem {

        private final QixiaIdentity identity;

        public QixiaRaimentItem(QixiaIdentity identity, Holder<ArmorMaterial> material, Properties properties) {
            super(material, Type.CHESTPLATE, properties);
            this.identity = identity;
        }

        public QixiaIdentity identity() {
            return identity;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack, context, lines, flag);
            lines.add(Component.literal(identity.cn() + " 的侠装 · " + identity.element())
                    .withStyle(identity.chatColor()));
            lines.add(Component.literal("护甲 +8　韧性 +3　生命 +4　击退抗性 5%")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            int speed = (int) Math.round(identity.raimentSpeed() * 100.0D);
            lines.add(Component.literal("移速 " + (speed >= 0 ? "+" : "") + speed + "%")
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            lines.add(Component.literal("本命：" + identity.passive())
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    }

    /** 七剑：名字、tooltip、挥剑音效都带身份信息。 */
    public static class QixiaSwordItem extends Item {

        private final QixiaIdentity identity;

        public QixiaSwordItem(QixiaIdentity identity, Properties properties) {
            super(properties);
            this.identity = identity;
        }

        public QixiaIdentity identity() {
            return identity;
        }

        /**
         * 附魔值（v16.8）：七剑按下界合金剑那档给 15。
         *
         * <p>1.21 的附魔台只看两件事：物品的 {@code getEnchantmentValue()} 大于 0，
         * 以及它落在附魔的 {@code supported_items} 标签里。七剑是自定义 {@code Item}，
         * 这两件原本一件都不占——不写这一行，附魔台上摆着剑也摇不出任何东西。
         */
        @Override
        public int getEnchantmentValue() {
            return 15;
        }

        /** 剑穗内劲带来的回气加速（成）：QixiaQi 每 tick 读一次。 */
        public static float regenBonus(ItemStack stack) {
            QixiaForgeMaterial[] mats = QixiaForgedSword.materialsOf(stack);
            return mats == null ? 0.0F : QixiaForgedSword.regenBonusOf(mats[3]);
        }

        /** 格挡与普通攻击交给史诗战斗。七侠技能键由 QixiaSkillNet 计时。 */
        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }

        /**
         * tooltip（v16.9 收口）：折叠状态只留"伤害（原版属性行）+ 技能一行 + 附魔名（原版绿字）"，
         * 其余说明一律按住 Shift 才铺开。
         *
         * <p>之前这里一次铺八行（元素、被动、招式描述、内力区间、冷却、两条右键说明、落地说明、
         * 七剑归属），再叠原版的属性与附魔、再叠本命剑铭的逐条说明，鼠标停一秒能盖住半屏——
         * 玩家真正每次都看的只有三样：伤害、这一剑放什么招、上面附了什么。
         */
        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            QixiaArts.Art art = QixiaArts.of(identity);
            boolean open = com.guoman.dimension.enchant.GuomanEnchantments.expanded();

            tooltip.add(Component.literal("⟡ " + art.cn()
                            + (open ? "" : " · 内力 " + art.minCost() + "–" + art.qiCost()))
                    .withStyle(identity.chatColor()));

            if (!open) {
                tooltip.add(Component.literal("按住 Shift 看详情")
                        .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
                return;
            }

            tooltip.add(Component.literal("  " + art.desc())
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            String castKey = "R";
            try {
                castKey = com.guoman.dimension.client.QixiaSkillKey.label();
            } catch (Throwable ignored) {
                // 服务端（或键位还没初始化）就拿默认 R 顶上，tooltip 不该因为这一行报错
            }
            tooltip.add(Component.literal("  按住 " + castKey + " 蓄力出招 · 内力 " + art.minCost() + "–" + art.qiCost()
                            + " · 冷却 " + (art.cooldownTicks() / 20) + " 秒")
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            tooltip.add(Component.literal("  持武艺令请教师父，装配后可出招")
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            QixiaForgedSword.appendForgedLines(stack, tooltip);
            if (QixiaForgedSword.isForged(stack)) {
                // v16.41：字认剑。这柄剑只吃这几道铭，别的刻上去也不生效
                tooltip.add(Component.literal("剑铭可刻：" + QixiaInscribes.swordMarksText(stack))
                        .withStyle(net.minecraft.ChatFormatting.DARK_AQUA));
            }
            tooltip.add(Component.literal("掉在地上会插进土里 · 走近对着剑右键拔起")
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }

    }


    /**
     * 试剑帖（v10.2）：挑战七侠的实物入口，不再需要任何命令。
     *
     * <ul>
     *   <li>对着某位七侠右键 → 请教一剑（那位当场转成剑影）</li>
     *   <li>对着空气右键 → 翻开试剑簿（谁胜过、谁授艺、各学了几门）</li>
     * </ul>
     */
    public static class QixiaChallengeItem extends Item {

        public QixiaChallengeItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide() || !(player instanceof ServerPlayer server)) {
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }
            QixiaIdentity duel = QixiaTrial.currentDuel(server);
            if (duel != null) {
                QixiaNotice.push(server, Component.literal("你正在与「" + duel.cn() + "」比剑，先分个高下。")
                        .withStyle(ChatFormatting.RED));
                return InteractionResultHolder.fail(stack);
            }
            QixiaPanels.openCodex(server);
            return InteractionResultHolder.success(stack);
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                      net.minecraft.world.entity.LivingEntity target,
                                                      InteractionHand hand) {
            if (!(player instanceof ServerPlayer server)
                    || !(target instanceof com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity hero)) {
                return InteractionResult.PASS;
            }
            if (hero.isDueling()) {
                QixiaNotice.push(server, Component.literal("剑出鞘了，先分高下。")
                        .withStyle(ChatFormatting.GOLD));
                return InteractionResult.SUCCESS;
            }
            QixiaIdentity identity = hero.identity();
            QixiaPanels.openDuel(server, identity);
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                    TooltipFlag flag) {
            lines.add(Component.literal("七侠试剑帖").withStyle(ChatFormatting.GOLD));
            lines.add(Component.literal("  对着七侠右键，就是请教一剑")
                    .withStyle(ChatFormatting.WHITE));
            lines.add(Component.literal("  对着空气右键：翻开试剑簿")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("  胜出可得声望。持武艺令可向师父请教。")
                    .withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.literal("  合成：纸 ×2 + 金粒 + 红石 + 墨囊")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** 信物：图鉴条目，tooltip 说明用途（心印 = 剑魂 = 山门钥匙）。 */
    public static class QixiaTokenItem extends Item {

        private final QixiaIdentity owner;
        private final String kind;

        public QixiaTokenItem(QixiaIdentity owner, String kind, Properties properties) {
            super(properties);
            this.owner = owner;
            this.kind = kind;
        }

        public QixiaIdentity owner() {
            return owner;
        }

        public String kind() {
            return kind;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            if(!KIND_XINYIN.equals(kind))return super.use(level,player,hand);
            if(player instanceof ServerPlayer server)QixiaUnionMemory.use(server,hand);
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            String line = switch (kind) {
                case KIND_SUISHEN -> "随身物 · 记着一段旧事";
                case KIND_CANPIAN -> "兵器残片 · 断口还留着当年的力道";
                default -> "心印·剑魂：七枚开玉蟾宫山门，七枚合璧";
            };
            tooltip.add(Component.literal(line).withStyle(net.minecraft.ChatFormatting.GRAY));
            tooltip.add(Component.literal("信物图鉴 · " + owner.cn()).withStyle(owner.chatColor()));
            if(KIND_XINYIN.equals(kind)){
                tooltip.add(Component.literal(QixiaUnionMemory.hint(owner)).withStyle(ChatFormatting.GOLD));
                tooltip.add(Component.literal("集齐本卷心印后，右键回看 · 潜行右键看场内剑阵").withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /**
     * 玉麒麟笛：21 件信物全收的坐骑入口。
     *
     * <p>吹响时先找 16 格内已有的玉麒麟——重复吹不会刷第二只，避免"笛子当刷怪器"；
     * 没有则召一只，并把玩家上次骑的坐骑卸下。
     */
    public static class QixiaWhistleItem extends Item {

        public QixiaWhistleItem(Properties properties) {
            super(properties);
        }

        @Override
        public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level,
                                                                          net.minecraft.world.entity.player.Player player,
                                                                          net.minecraft.world.InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide()) {
                return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, true);
            }
            if (!QixiaPlayerData.flag((net.minecraft.server.level.ServerPlayer) player, QixiaCodex.MOUNT_FLAG)) {
                player.displayClientMessage(Component.literal("笛声空落：玉麒麟只认集齐二十一件信物的人。")
                        .withStyle(net.minecraft.ChatFormatting.GRAY), true);
                return net.minecraft.world.InteractionResultHolder.consume(stack);
            }
            if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
                return net.minecraft.world.InteractionResultHolder.consume(stack);
            }
            com.guoman.dimension.volumes.qixia.mount.QixiaQilinEntity.call(serverLevel,
                    (net.minecraft.server.level.ServerPlayer)player,stack);
            return net.minecraft.world.InteractionResultHolder.consume(stack);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.literal("二十一件信物的回礼 · 次元内吹响召玉麒麟")
                    .withStyle(net.minecraft.ChatFormatting.GOLD));
        }
    }

    /**
     * 御剑心诀（v13.0）：交给虹猫，换「御剑飞行」。
     *
     * <p>两个入口都留着：对着虹猫右键（主流），或者拿在手上右键自己看一眼提示（找不着人时）。
     * 学过一次再交就不消耗了——不能让人把第二份也搭进去。
     */
    public static class QixiaYujianScrollItem extends Item {

        public QixiaYujianScrollItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer server) {
                if (QixiaSwordFlight.learned(server)) {
                    QixiaNotice.push(server, Component.literal("「御剑飞行」你已经会了，这份心诀留着送人吧。")
                            .withStyle(ChatFormatting.GRAY));
                } else {
                    QixiaNotice.push(server, Component.literal("这一卷要当面交给虹猫：对着他右键。")
                            .withStyle(ChatFormatting.GOLD));
                    QixiaNotice.push(server, Component.literal("　他仍在自己的驻地，山河图中可查所在。")
                            .withStyle(ChatFormatting.DARK_GRAY));
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                      net.minecraft.world.entity.LivingEntity target,
                                                      InteractionHand hand) {
            if (!(player instanceof ServerPlayer server)
                    || !(target instanceof com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity hero)) {
                return InteractionResult.PASS;
            }
            if (hero.identity() != QixiaIdentity.HONGMAO) {
                QixiaNotice.push(server, Component.literal("「" + hero.identity().cn()
                        + "」摇头：御剑这一门是虹猫的，得找他。").withStyle(ChatFormatting.GRAY));
                return InteractionResult.CONSUME;
            }
            if (QixiaSwordFlight.learned(server)) {
                QixiaNotice.push(server, Component.literal("虹猫笑：这一手你早会了。心诀收着吧。")
                        .withStyle(ChatFormatting.GRAY));
                return InteractionResult.CONSUME;
            }
            if (!QixiaSwordFlight.learn(server)) {
                return InteractionResult.CONSUME;
            }
            stack.shrink(1);
            QixiaNotice.push(server, Component.literal("虹猫收下心诀，抬手在剑身上一点——")
                    .withStyle(ChatFormatting.GOLD));
            if (!hasTalisman(server)) {
                ItemStack talisman = new ItemStack(QixiaItems.YUJIAN_TALISMAN.get());
                if (!server.getInventory().add(talisman)) {
                    server.drop(talisman, false);
                }
                QixiaNotice.push(server, Component.literal("　他递来一枚「御剑符」：拿着，剑在人在。")
                        .withStyle(ChatFormatting.AQUA));
            }
            return InteractionResult.CONSUME;
        }

        private static boolean hasTalisman(ServerPlayer player) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.getItem() == QixiaItems.YUJIAN_TALISMAN.get()) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("虹猫手书的御剑要诀").withStyle(ChatFormatting.GOLD));
            lines.add(Component.literal("  找到虹猫、对他右键，可学「御剑飞行」").withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("  一次一份，学成即消").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** 御剑符（v13.0）：右键起剑 / 收剑，飞行期间按 tick 扣真气。 */
    public static class QixiaYujianTalismanItem extends Item {

        public QixiaYujianTalismanItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer server) {
                QixiaSwordFlight.toggle(server);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("御剑 · 右键起剑 / 收剑").withStyle(ChatFormatting.AQUA));
            lines.add(Component.literal("  与「御剑」键（默认 J）等价：学会就起，不耗真气")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("  留着当个念想，丢了也不影响飞")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

