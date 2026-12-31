package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 从角色模型里拆出来、单独成件的家伙什（v16.50）。
 *
 * <p>三件都出自 GPT 版骨骼：大奔的奔雷棍（{@code benlei_staff} 组，7 个 cube）、
 * 大奔腰上的酒葫芦（{@code gourd} 组；装酒逻辑在 {@link QixiaWineVessels}）、
 * 以及专兵手里那五件兵器。模型由
 * {@code tools/bb_extract_item.py} 生成，坐标已居中缩放到 MC 的元素上限内。
 */
public final class QixiaFoeGear {

    /**
     * 奔雷棍：九尺铁棍，靠重量换伤害。
     *
     * <p>数值上比七剑低半档（8.0 攻 / -2.9 速），但耐久给到 900——
     * 棍是钝器，不靠刃口吃饭，砸一场下来不该先断。
     */
    public static final DeferredItem<Item> BENLEI_STAFF = GuomanRegistries.ITEMS.register("qixia_benlei_staff",
            () -> new Item(new Item.Properties().stacksTo(1).durability(900).rarity(Rarity.RARE)
                    .attributes(bluntAttributes(8.0D, -2.9D))));

    private QixiaFoeGear() {
    }

    // ------------------------------------------------------------------ 专兵兵器（v16.59）

    /**
     * 魔教朴刀：喽啰 / 五行旗兵 / 影卫手上那把。
     *
     * <p>模型是一把宽背单刀（不是方块片），三人共用一种，只是旗兵的刀穗按背包色走。
     * 伤害比七剑低一档，是"能砍人的杂兵刀"而不是名器。
     */
    public static final DeferredItem<Item> NIU_AXE=GuomanRegistries.ITEMS.register("qixia_xuanfeng_axe",
            ()->new net.minecraft.world.item.AxeItem(net.minecraft.world.item.Tiers.IRON,
                new Item.Properties().stacksTo(1).durability(640).attributes(bladeAttributes(9.0,-3.02))));

    public static final DeferredItem<Item> MO_DAO = GuomanRegistries.ITEMS.register("qixia_mo_dao",
            () -> new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON,
                    new Item.Properties().stacksTo(1).durability(420)
                            .attributes(bladeAttributes(6.0D, -2.4D))));

    /** 魔教角弓：弓手的主手。真能拉——玩家拿它一样能射。 */
    public static final DeferredItem<Item> FOE_BOW = GuomanRegistries.ITEMS.register("qixia_foe_bow",
            () -> new net.minecraft.world.item.BowItem(new Item.Properties().stacksTo(1).durability(384)));

    /** 霹雳雷：雷手扔的那颗。右键也扔得出去。 */
    public static final DeferredItem<Item> THUNDER_BOMB = GuomanRegistries.ITEMS.register("qixia_thunder_bomb",
            () -> new BombItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    /** 药囊：医师背着的那只。右键给自己敷一剂。 */
    public static final DeferredItem<Item> MEDIC_POUCH = GuomanRegistries.ITEMS.register("qixia_medic_pouch",
            () -> new PouchItem(new Item.Properties().stacksTo(1).durability(64).rarity(Rarity.UNCOMMON)));

    /** 飞刀：斥候的主手，也是远程手段——一刀在手，近砍远掷。
     *  不带耐久：它是要被扔出去消耗的，properties.durability() 会把堆叠压成 1。 */
    public static final DeferredItem<Item> FEI_DAO = GuomanRegistries.ITEMS.register("qixia_fei_dao",
            () -> new ThrowingKnife(new Item.Properties().stacksTo(16)
                    .attributes(bladeAttributes(6.5D, -1.9D))));

    /** 创造栏用：五件专兵兵器一起列出。 */
    public static java.util.List<DeferredItem<Item>> weapons() {
        return java.util.List.of(MO_DAO, NIU_AXE, FOE_BOW, THUNDER_BOMB, MEDIC_POUCH, FEI_DAO);
    }

    /**
     * 给某只妖物配主手。
     *
     * <p>走的是真实物品而不是模型里拼出来的方块剑——玩家一眼能看出"这是有合成表的刀"。
     * 掉落率设 0：这些刀是编制的一部分，打死一只就掉一把会满地都是。
     */
    public static void equip(com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity foe) {
        if (foe == null) {
            return;
        }
        if(foe.variant()==com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.NIU_XUANFENG){
            var data=foe.getPersistentData();
            if(data.getBoolean("guoman:bull_issued"))return;
            data.putBoolean("guoman:bull_issued",true);
            var old=foe.getMainHandItem();
            if(old.isEmpty() || old.is(net.minecraft.world.item.Items.IRON_AXE) && !old.isEnchanted() && !old.isDamaged()
                    && !old.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)){
                foe.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new ItemStack(NIU_AXE.get()));
                foe.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND,0);
            }
            if(foe.getOffhandItem().isEmpty() && foe.getMainHandItem().is(NIU_AXE.get())){
                foe.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND,new ItemStack(NIU_AXE.get()));
                foe.setDropChance(net.minecraft.world.entity.EquipmentSlot.OFFHAND,0);
            }
            return;
        }
        if(!foe.getMainHandItem().isEmpty())return;
        ItemStack stack=standard(foe);
        if(stack.isEmpty())return;
        foe.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,stack);
        foe.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND,0.0F);
    }
    public static ItemStack standard(com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity foe) {
        return switch (foe.variant()) {
            case ZHU_WUJIE -> new ItemStack(QixiaItems.METEOR.get());
            case NIU_XUANFENG -> new ItemStack(NIU_AXE.get());
            case GONG_SHOU -> new ItemStack(FOE_BOW.get());
            case LEI_SHOU -> new ItemStack(THUNDER_BOMB.get());
            case YI_SHI -> new ItemStack(MEDIC_POUCH.get());
            case CHI_HOU -> new ItemStack(FEI_DAO.get());
            case LOU_LUO, YING_WEI, MO_JIAO_NV, MO_JIAO_JIN, MO_JIAO_MU, MO_JIAO_SHUI, MO_JIAO_HUO,
                 MO_JIAO_TU -> new ItemStack(MO_DAO.get());
            // 白衣兵是正派，拿原版铁剑即可，不动原版逻辑
            case ZHENG_PAI_BING -> new ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
            default -> ItemStack.EMPTY;
        };
    }

    /**
     * 这把兵器在骨骼空间里的握把点（模型单位，1 = 1/16 格）。
     *
     * <p>骨骼渲染是按"模型原点 = 掌心"画的，而物品模型的原点在网格角上；
     * 不把握把搬过去，兵器就会从手边飘出去半格——v16.52 那批剑就是被这个坑咬过的。
     *
     * @return {x, y, z}；null 表示不是本类兵器，按原来那套细剑补偿走
     */
    public static float[] gripOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        if (item == FOE_BOW.get()) {
            return new float[]{8.0F, 8.0F, 8.0F};
        }
        if (item == THUNDER_BOMB.get()) {
            return new float[]{8.0F, 7.0F, 8.0F};
        }
        if (item == MEDIC_POUCH.get()) {
            return new float[]{8.0F, 6.0F, 8.0F};
        }
        if (item == FEI_DAO.get()) {
            return new float[]{8.0F, 4.0F, 8.0F};
        }
        if (item == NIU_AXE.get())return new float[]{8f,3.12f,8f};
        if (item == MO_DAO.get()) {
            return new float[]{8.0F, 4.0F, 8.0F};
        }
        return null;
    }

    private static ItemAttributeModifiers bladeAttributes(double damage, double speed) {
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

    /** 霹雳雷：扔出去。 */
    public static class BombItem extends Item {

        public BombItem(Properties properties) {
            super(properties);
        }

        @Override
        public net.minecraft.world.InteractionResultHolder<ItemStack> use(
                net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player,
                net.minecraft.world.InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                com.guoman.dimension.volumes.qixia.boss.QixiaFoeBolt bolt =
                        new com.guoman.dimension.volumes.qixia.boss.QixiaFoeBolt(level, player,
                                com.guoman.dimension.volumes.qixia.boss.QixiaFoeBolt.Kind.THUNDER);
                bolt.setPos(player.getX(), player.getEyeY() - 0.15D, player.getZ());
                bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.35F, 0.8F);
                level.addFreshEntity(bolt);
                level.playSound(null, player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.SNOWBALL_THROW,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 0.7F);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            player.getCooldowns().addCooldown(this, 20);
            return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    /** 药囊：敷一剂，回血解毒。 */
    public static class PouchItem extends Item {

        public PouchItem(Properties properties) {
            super(properties);
        }

        @Override
        public net.minecraft.world.InteractionResultHolder<ItemStack> use(
                net.minecraft.world.level.Level level,
                net.minecraft.world.entity.player.Player player,
                net.minecraft.world.InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                player.heal(6.0F);
                player.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
                player.removeEffect(net.minecraft.world.effect.MobEffects.WITHER);
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.REGENERATION, 80, 0));
                if (level instanceof net.minecraft.server.level.ServerLevel server) {
                    BladeSignal.shape(server, BladeSignal.RISE, player.position(), player.getEyePosition(), 0x6cf9a4, .7f, 13, player.getId());
                }
                level.playSound(null, player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.HONEY_DRINK,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F);
                if (!player.getAbilities().instabuild) {
                    stack.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
                }
            }
            player.getCooldowns().addCooldown(this, 200);
            return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    /** 飞刀：右键掷一把，近身当短刃砍。
     *  不继承 SwordItem：它会把堆叠压回 1，还要额外吃一套耐久逻辑；
     *  伤害已经在 attributes 里给全了，这里只要"能扔 + 能砍"。 */
    public static class ThrowingKnife extends Item {

        public ThrowingKnife(Properties properties) {
            super(properties);
        }

        @Override
        public net.minecraft.world.InteractionResultHolder<ItemStack> use(
                net.minecraft.world.level.Level level,
                net.minecraft.world.entity.player.Player player,
                net.minecraft.world.InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                com.guoman.dimension.volumes.qixia.boss.QixiaFoeBolt bolt =
                        new com.guoman.dimension.volumes.qixia.boss.QixiaFoeBolt(level, player,
                                com.guoman.dimension.volumes.qixia.boss.QixiaFoeBolt.Kind.KNIFE);
                bolt.setPos(player.getX(), player.getEyeY() - 0.1D, player.getZ());
                bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.9F, 0.6F);
                level.addFreshEntity(bolt);
                level.playSound(null, player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.TRIDENT_THROW.value(),
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.6F);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            player.getCooldowns().addCooldown(this, 10);
            return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    public static void init() {
        // 静态字段已在类加载时登记
    }

    /** 钝器属性：伤害按"总伤害"给，速度是相对 4.0 的修正。 */
    private static ItemAttributeModifiers bluntAttributes(double damage, double speed) {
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

    /** 是不是奔雷棍（给招式武器限制用）。 */
    public static boolean isStaff(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == BENLEI_STAFF.get();
    }
}
