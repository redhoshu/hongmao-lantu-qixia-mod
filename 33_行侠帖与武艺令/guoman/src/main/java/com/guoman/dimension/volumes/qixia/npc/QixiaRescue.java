package com.guoman.dimension.volumes.qixia.npc;
import com.guoman.dimension.volumes.qixia.QixiaNotice;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaReputation;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 倒地待援（v8.9）。
 *
 * <p>规则很简单：<b>只在七侠次元里</b>，玩家被一击打死时不真死，改成倒地 13 秒；
 * 同时从七侠里随机挑一位赶来，走到身边把人拉起来。
 *
 * <p>为什么自己写而不接 PlayerRevive：那个 mod 是"倒地等人救"的通用框架，
 * 需要它自己的倒地状态、救援物品、队友配合；这里的诉求是"单人也有侠士来救"，
 * 接过来反而要跟着它的状态机走。所以只借它的<b>形态</b>（倒地 → 待援 → 被拉起），
 * 判定、计时、救援者全部自持。
 *
 * <p>倒地期间再挨打不会死（不然 13 秒里被小怪补刀就白设计了），
 * 但也不会回血——被围住就还是危险。救起来后 3 分钟冷却，避免把"倒地"当免死金牌刷。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaRescue {

    /** 剩余倒地 tick（persistentData，掉线重连也认得出）。 */
    public static final String KEY_DOWNED = "qixia:downed";
    /** 救援冷却（tick）。 */
    public static final String KEY_COOLDOWN = "qixia:rescue_cd";

    /** 倒地总时长：13 秒。够侠士从 6~7 格走过来，又不至于让人干等。 */
    private static final int DOWN_TICKS = 260;
    /** 救起后的冷却：3 分钟。 */
    private static final int COOLDOWN_TICKS = 3600;

    /** 每位侠士赶来时说的第一句。 */
    private static final String[][] CRY = {
            {"虹猫", "收剑！这一招我替你接。"},
            {"蓝兔", "别动，冰魄护住你心脉。"},
            {"莎丽", "紫云缠住了他，你先喘口气。"},
            {"大奔", "哈哈，来得早不如来得巧！"},
            {"跳跳", "青光无声——我到了他还没察觉。"},
            {"逗逗", "让开，医者先看伤。"},
            {"达达", "旋风替你挡着，起来再说。"}
    };

    /** 拉起时说的第二句。 */
    private static final String[][] RISE = {
            {"虹猫", "站得住就还能打。这一剑，别丢长虹的脸。"},
            {"蓝兔", "血止住了。回去把伤养透，别逞强。"},
            {"莎丽", "看清对手的节奏再出手，别再挨第二下。"},
            {"大奔", "命硬是好事，但别拿命试刀。"},
            {"跳跳", "下次绕背，别正面撞。"},
            {"逗逗", "伤口我处理了。三日之内别碰水。"},
            {"达达", "护盾还有半刻，趁现在走。"}
    };

    private QixiaRescue() {
    }

    // ------------------------------------------------------------------ 判定

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!inQixia(level) || player.isCreative() || player.isSpectator()) {
            return;
        }

        float amount = event.getAmount();
        boolean lethal = amount >= player.getHealth() + player.getAbsorptionAmount();

        // 倒地期间：补刀不致死，但也不再触发新一次救援
        if (isDown(player)) {
            if (lethal) {
                event.setCanceled(true);
                player.setHealth(Math.max(1.0F, player.getHealth()));
            }
            return;
        }

        if (!lethal || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) {
            return;
        }
        if (player.getPersistentData().getInt(KEY_COOLDOWN) > 0) {
            return;
        }

        event.setCanceled(true);
        player.setHealth(Math.max(1.0F, player.getHealth()));
        beginDown(level, player);
    }

    /** 进入倒地并派出一位侠士。 */
    public static void beginDown(ServerLevel level, ServerPlayer player) {
        player.getPersistentData().putInt(KEY_DOWNED, DOWN_TICKS);
        player.addEffect(new MobEffectInstance(QixiaNpcEffects.DOWNED, DOWN_TICKS, 0,
                false, false, true));
        player.setSprinting(false);
        player.stopUsingItem();
        player.setDeltaMovement(0.0D, player.getDeltaMovement().y, 0.0D);

        QixiaIdentity hero = pickHero(level);
        QixiaHeroEntity entity = spawnHero(level, player, hero);
        if (entity == null) {
            // 极端情况（找不到落点）：直接判救援成功，别把玩家卡在倒地状态里
            finish(player, hero, null);
            return;
        }

        QixiaNotice.push(player, Component.literal("【" + hero.cn() + "】").withStyle(hero.chatColor())
                .append(Component.literal(CRY[hero.ordinal()][1]).withStyle(ChatFormatting.WHITE)));
        QixiaNotice.push(player, Component.literal("　你倒下了，但还没死。撑住 " + (DOWN_TICKS / 20) + " 秒。")
                .withStyle(ChatFormatting.GRAY));
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT,
                SoundSource.PLAYERS, 1.0F, 0.6F);
        GuomanMod.LOGGER.info("[七侠] {} 在七侠次元倒地，{} 前往救援", player.getGameProfile().getName(), hero.cn());
    }

    // ------------------------------------------------------------------ 计时

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.getPersistentData().getInt(KEY_COOLDOWN) > 0) {
            int cd = player.getPersistentData().getInt(KEY_COOLDOWN) - 1;
            player.getPersistentData().putInt(KEY_COOLDOWN, Math.max(0, cd));
        }

        int down = player.getPersistentData().getInt(KEY_DOWNED);
        if (down <= 0) {
            return;
        }

        // 离界 / 死亡 / 换维度：立刻清状态，避免带着"倒地"到处跑
        if (player.isDeadOrDying() || !inQixia(player.serverLevel())) {
            clear(player);
            return;
        }

        down--;
        player.getPersistentData().putInt(KEY_DOWNED, down);

        if (down % 20 == 0) {
            int secs = (down + 19) / 20;
            player.displayClientMessage(Component.literal(secs > 4
                    ? "§c倒地待援 §7· 侠士正赶来 " + secs + "s"
                    : "§c倒地待援 §7· 撑住 " + secs + "s"), true);
        }
        if (down <= 0) {
            // 兜底：侠士被地形卡死也会在这里强制赶到（beginDown 里若没生成则已直接结算）
            clearDownedOnly(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clear(player);
        }
    }

    // ------------------------------------------------------------------ 结算

    /** 侠士走到身边：回血 + 三种护体 + 环状气劲，然后侠士告辞。 */
    public static void finish(ServerPlayer player, QixiaIdentity hero, QixiaHeroEntity entity) {
        float floor = player.getMaxHealth() * 0.6F;
        player.setHealth(Math.max(player.getHealth(), floor));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0));

        clear(player);
        player.getPersistentData().putInt(KEY_COOLDOWN, COOLDOWN_TICKS);
        QixiaReputation.add(player, 15, "侠士相救");

        ServerLevel level = player.serverLevel();
        Vec3 at = player.position();
        QixiaFx.core(level, at.add(0.0, 1.1, 0.0), hero.color(), 1.1F);
        QixiaFx.ring(level, at, 1.5D, 26, hero.color(), at.y + 0.15D, 0.55F);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE,
                SoundSource.PLAYERS, 0.8F, 1.2F);

        QixiaNotice.push(player, Component.literal("【" + hero.cn() + "】").withStyle(hero.chatColor())
                .append(Component.literal(RISE[hero.ordinal()][1]).withStyle(ChatFormatting.WHITE)));
        QixiaNotice.push(player, Component.literal("　侠义 +15。一炷香内不会再有喊救命的")
                .withStyle(ChatFormatting.GOLD));
        if (entity != null) {
            entity.startLeaving();
        }
        GuomanMod.LOGGER.info("[七侠] {} 已由 {} 救起（血量 {}/{}）",
                player.getGameProfile().getName(), hero.cn(),
                String.format("%.1f", player.getHealth()), String.format("%.1f", player.getMaxHealth()));
    }

    /** 清掉倒地状态（保留冷却）。 */
    public static void clear(ServerPlayer player) {
        player.getPersistentData().putInt(KEY_DOWNED, 0);
        player.removeEffect(QixiaNpcEffects.DOWNED);
    }

    private static void clearDownedOnly(ServerPlayer player) {
        clear(player);
    }

    public static boolean isDown(ServerPlayer player) {
        return player.getPersistentData().getInt(KEY_DOWNED) > 0;
    }

    public static int downTicks(ServerPlayer player) {
        return player.getPersistentData().getInt(KEY_DOWNED);
    }

    public static int downTotal() {
        return DOWN_TICKS;
    }

    private static boolean inQixia(ServerLevel level) {
        return level.dimension().location().getPath().equals("qixia");
    }

    // ------------------------------------------------------------------ 生成

    private static QixiaIdentity pickHero(ServerLevel level) {
        QixiaIdentity[] all = QixiaIdentity.values();
        return all[level.random.nextInt(all.length)];
    }

    private static QixiaHeroEntity spawnHero(ServerLevel level, ServerPlayer player, QixiaIdentity identity) {
        BlockPos spot = findSpot(level, player);
        if (spot == null) {
            return null;
        }
        QixiaHeroEntity hero = QixiaHeroEntities.type(identity).create(level);
        if (hero == null) {
            return null;
        }
        hero.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D,
                player.getYRot() + 180.0F, 0.0F);
        // 剧情 NPC 平时移速是 0（站着不动），救援这一趟临时给个步速
        var speed = hero.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(0.16D);
        }
        hero.beginRescue(player.getUUID(), DOWN_TICKS);
        level.addFreshEntity(hero);

        level.playSound(null, hero.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.NEUTRAL, 0.7F, 1.4F);
        QixiaFx.core(level, hero.position().add(0.0, 1.0, 0.0), identity.color(), 0.9F);
        return hero;
    }

    /** 先在玩家正前方 5.5 格找（侠士"从天而降"落在你眼前最像救人），找不到再绕圈找。 */
    private static BlockPos findSpot(ServerLevel level, ServerPlayer player) {
        BlockPos base = player.blockPosition();
        var look = player.getLookAngle();
        int fx = base.getX() + (int) Math.round(look.x * 5.5D);
        int fz = base.getZ() + (int) Math.round(look.z * 5.5D);
        BlockPos front = groundAt(level, new BlockPos(fx, base.getY(), fz));
        if (front != null) {
            return front;
        }

        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double radius = 4.0D + level.random.nextDouble() * 3.0D;
            int x = base.getX() + (int) Math.round(Math.cos(angle) * radius);
            int z = base.getZ() + (int) Math.round(Math.sin(angle) * radius);
            BlockPos spot = groundAt(level, new BlockPos(x, base.getY(), z));
            if (spot != null) {
                return spot;
            }
        }
        BlockPos fallback = base.offset(2, 0, 2);
        return level.getBlockState(fallback.below()).isSolid() ? fallback : null;
    }

    private static BlockPos groundAt(ServerLevel level, BlockPos column) {
        for (int dy = 3; dy >= -3; dy--) {
            BlockPos pos = column.offset(0, dy, 0);
            if (!level.getBlockState(pos.below()).isSolid()) {
                continue;
            }
            if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) {
                continue;
            }
            return pos;
        }
        return null;
    }
}





