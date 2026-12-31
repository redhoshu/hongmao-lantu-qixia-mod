package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.GuomanMod;
import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 御剑飞行（v16.20 改口径：<b>学会了就能按一下飞</b>）。
 *
 * <p>旧版（v13）走的是"御剑符 + 真气起剑 + 边飞边扣真气 + 剑脱手就落"，
 * 现在按玩家要的口径重做：<b>只要学会了，按一下「御剑」键就起，再按一下就收</b>；
 * 不扣真气、不要求握剑、不设高度与时长限制。创造 / 观察模式连学都不用学，按键即飞。
 *
 * <p>实现上仍然只改服务端 {@code abilities}（mayfly + flying），再 {@code onUpdateAbilities()}
 * 推给客户端——客户端改了不算数，落地瞬间会被服务器拽回去。
 * 只撤销自己给的那一份 mayfly（记在 {@link #GRANT_KEY}），创造模式自带的不动。
 */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaSwordFlight {

    /** 学会标记。 */
    public static final String LEARNED_KEY = "qixia:learned:yujian";
    /** 正在御剑。 */
    private static final String ON_KEY = "qixia:yujian_on";
    /** 这一份 mayfly 是我们给的吗（只撤自己给的）。 */
    private static final String GRANT_KEY = "qixia:yujian_grant";

    private static final String WAS="qixia:yujian_was", AT="qixia:yujian_at";
    private static final java.util.Map<ServerPlayer,Integer> last=new java.util.WeakHashMap<>();
    private QixiaSwordFlight() {
    }

    // ------------------------------------------------------------------ 学会 / 状态

    public static boolean learned(ServerPlayer player) {
        return QixiaPlayerData.flag(player, LEARNED_KEY);
    }

    public static boolean flying(ServerPlayer player) {
        return QixiaPlayerData.flag(player, ON_KEY);
    }

    /** 能不能起剑：学过就行；创造 / 观察模式不用学。 */
    public static boolean canFly(ServerPlayer player) {
        return learned(player) || player.isCreative() || player.isSpectator();
    }

    /** 在虹猫处消耗「御剑心诀」后调用；已经会了返回 false（不重复扣东西）。 */
    public static boolean learn(ServerPlayer player) {
        if (learned(player)) {
            return false;
        }
        QixiaPlayerData.setFlag(player, LEARNED_KEY, true);
        QixiaNotice.push(player, Component.literal("✎ 习得「御剑飞行」")
                .withStyle(ChatFormatting.AQUA));
        QixiaNotice.push(player, Component.literal("　按「御剑」键（默认 J）起剑，再按一次收剑。")
                .withStyle(ChatFormatting.GRAY));
        QixiaNotice.push(player, Component.literal("　学会了就随时能飞，不耗真气、不必握剑。")
                .withStyle(ChatFormatting.DARK_GRAY));
        if (player.level() instanceof ServerLevel level) {
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.9F, 1.5F);
            BladeSignal.shape(level, BladeSignal.RISE, player.position(), player.getEyePosition(), 0x94e6ff, 1.1f, 16, player.getId());
        }
        return true;
    }

    // ------------------------------------------------------------------ 起 / 收

    /** 按键（或御剑符右键）：起或收。 */
    public static void toggle(ServerPlayer player) {
        request(player,!flying(player));
    }

    public static void request(ServerPlayer player,boolean want) {
        if(want==flying(player)){FlightState.sync(player);return;}
        if (!want) {
            stop(player, "收剑落地");
            return;
        }
        if(player.tickCount-last.getOrDefault(player,-30)<4)return;
        last.put(player,player.tickCount);
        start(player);
    }

    public static boolean start(ServerPlayer player) {
        if(player!=null && com.guoman.dimension.volumes.qixia.chord.Gathering.bound(player))return false;
        if (flying(player)) {
            return true;
        }
        if (!canFly(player)) {
            QixiaNotice.push(player, Component.literal("「御剑飞行」还没学会：读一份「御剑心诀」，或去找虹猫。")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if(!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSleeping()) return false;
        player.getPersistentData().putBoolean(WAS,player.getAbilities().flying);
        player.getPersistentData().putInt(AT,player.tickCount);
        boolean granted = !player.getAbilities().mayfly;
        player.getPersistentData().putBoolean(GRANT_KEY, granted);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();

        QixiaPlayerData.setFlag(player, ON_KEY, true);
        player.fallDistance=0;
        if(player.onGround() && player.level().noCollision(player,player.getBoundingBox().move(0,.6,0))) {
            var v=player.getDeltaMovement();
            player.setDeltaMovement(v.x,.36,v.z);
            player.setOnGround(false);
            if (player.connection!=null) player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
        }
        FlightState.sync(player);
        if (player.level() instanceof ServerLevel level) {
            level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_FRAME_FILL,
                    SoundSource.PLAYERS, 0.8F, 1.6F);
            BladeSignal.shape(level, BladeSignal.SEAL, player.position(), player.position(), 0x72f8ff, 1.15f, 10, player.getId());
        }
        QixiaNotice.push(player, Component.literal("御剑起 · 再按一次收剑")
                .withStyle(ChatFormatting.AQUA));
        return true;
    }

    public static void stop(ServerPlayer player, String reason) {
        if (!flying(player)) return;
        clear(player);
        if (!player.getAbilities().flying && player.isAlive() && !player.onGround() && !player.isCreative()) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.SLOW_FALLING,100,0,false,false,true));
        }
        if (player.level() instanceof ServerLevel level) {
            level.playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK,
                    SoundSource.PLAYERS, 0.6F, 1.2F);
            BladeSignal.shape(level, BladeSignal.FADE, player.position(), player.position(), 0xe6fdff, .7f, 9, player.getId());
        }
        QixiaNotice.push(player, Component.literal(reason + " · 御剑收")
                .withStyle(ChatFormatting.GRAY));
    }

    // ------------------------------------------------------------------ tick

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !flying(player)) {
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSleeping()
                || !canFly(player) || !player.getAbilities().mayfly) {
            clear(player);
            return;
        }
        // 脚底剑光：只在飞的时候有，落地（收剑）就停
        player.fallDistance=0;
        int age=player.tickCount-player.getPersistentData().getInt(AT);
        if (!player.getAbilities().flying) {
            if (age>8) { stop(player,"落地"); return; }
            player.getAbilities().flying=true; player.onUpdateAbilities();
        }
        if (player.level() instanceof ServerLevel level && player.tickCount % 4 == 0) {
            var speed = player.getDeltaMovement();
            if (speed.lengthSqr() > .01) BladeSignal.shape(level, BladeSignal.ARC,
                    player.position().subtract(speed.scale(4)), player.position(), 0xbfe6ff, .25f, 6, player.getId());
        }
    }

    public static void clear(ServerPlayer player) {
        var data=player.getPersistentData();
        if (!flying(player) && !data.getBoolean(GRANT_KEY)) return;
        boolean granted=data.getBoolean(GRANT_KEY);
        QixiaPlayerData.setFlag(player, ON_KEY, false);
        var ability=player.getAbilities();
        if (granted && !player.isCreative() && !player.isSpectator()) ability.mayfly=false;
        ability.flying=player.isSpectator() || (ability.mayfly && data.getBoolean(WAS));
        data.remove(GRANT_KEY); data.remove(WAS); data.remove(AT);
        player.fallDistance=0;
        if(player.connection!=null) { player.onUpdateAbilities(); FlightState.sync(player); }
    }

    @SubscribeEvent public static void exit(PlayerEvent.PlayerLoggedOutEvent e){
        if (e.getEntity() instanceof ServerPlayer p) {clear(p);last.remove(p);}
    }
    @SubscribeEvent public static void change(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p) clear(p);
    }
    @SubscribeEvent public static void track(PlayerEvent.StartTracking e){
        if(e.getEntity() instanceof ServerPlayer watcher && e.getTarget() instanceof ServerPlayer p && flying(p))
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(watcher,FlightState.of(p));
    }

    public static String describe(ServerPlayer player) {
        return "御剑：学会=" + learned(player) + " 可飞=" + canFly(player) + " 在飞=" + flying(player)
                + " mayfly=" + player.getAbilities().mayfly + " 悬停=" + player.getAbilities().flying;
    }
}
