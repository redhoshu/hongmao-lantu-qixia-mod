package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaProficiency;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook.ArtDef;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 施法门槛、反噬与禁忌（规则层）。
 *
 * <p>七侠原著里最能体现「武功不是数值」的三处，全部落在这里：
 * <ol>
 *   <li><b>火舞旋风第十层</b>：白猫强行运足十成功力，当场反噬而亡。
 *       这里用「火舞熟练度 / 10 = 层数」判定，未满十层硬放火舞系招式 → 直接打死自己。</li>
 *   <li><b>天地同寿</b>：同归于尽的禁忌技，消耗 80% 当前生命，施放后长时间虚弱。</li>
 *   <li><b>太极封印</b>：8 秒封印法，<b>施法中被打断则反噬自身 30% 生命</b>——
 *       所以它不能在敌人脸上无脑按，得有人护法。</li>
 * </ol>
 *
 * <p>三条都遵守同一原则：<b>代价要能看见</b>。玩家被打死/被反噬时都会有明确的聊天栏提示，
 * 而不是莫名其妙掉血。
 */
public final class QixiaArtGates {

    public static final String ID_TABOO = "huowu.tianditongshou";
    public static final String ID_GATE_PASSIVE = "huowu.xinfa";
    public static final String ID_SEAL = "bingpo.taijifengyin";

    /** 火舞旋风的熟练度技术键（层数 = 熟练度 / 10）。 */
    public static final String TECH_HUOWU = "huowu";
    /** 十层门槛。 */
    public static final int GATE_LAYERS = 10;

    /** 太极封印时长：8 秒。 */
    public static final int SEAL_TICKS = 160;
    /** 封印被打断时的反噬比例。 */
    public static final float SEAL_BACKLASH = 0.30F;

    public record Gate(boolean allow, String reason) {
        static Gate ok() {
            return new Gate(true, "");
        }

        static Gate no(String reason) {
            return new Gate(false, reason);
        }
    }

    private record Seal(ServerLevel level, long endTick, int slot, net.minecraft.world.item.Item held, Runnable finish) {
    }

    private static final Map<UUID, Seal> SEALS = new HashMap<>();

    private QixiaArtGates() {
    }

    /** 火舞旋风已修到第几层（0~10）。 */
    public static int huowuLayers(ServerPlayer player) {
        return Math.min(GATE_LAYERS, QixiaProficiency.get(player, TECH_HUOWU) / 10);
    }

    /**
     * 施法前的门槛检查。返回 {@code allow=false} 时调用方必须中止，并把 reason 发给玩家。
     */
    public static Gate check(ServerPlayer player, ArtDef def) {
        // 天地同寿：生命太低时不许用，否则等于自杀按钮
        if (ID_TABOO.equals(def.id())) {
            if(QixiaCataclysm.isActive(player.getUUID()))return Gate.no("§c上一剑的余焰尚未散去");
            float need = player.getMaxHealth() * 0.35F;
            if (player.getHealth() <= need) {
                return Gate.no("§c气血不足，天地同寿需三成五以上气血才可起手");
            }
            return Gate.ok();
        }
        // 火舞系招式：未满十层强行运功 → 反噬而亡（白猫第一集）
        if (def.id().startsWith("huowu.") && !ID_GATE_PASSIVE.equals(def.id())) {
            int layers = huowuLayers(player);
            if (layers < GATE_LAYERS) {
                float backlash = player.getMaxHealth() * 2.0F;
                player.hurt(player.damageSources().magic(), backlash);
                player.displayClientMessage(Component.literal(
                        "§4火舞旋风仅至第 " + layers + " 层，强运十成功力——经脉尽断。"), false);
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_DEATH,
                        SoundSource.PLAYERS, 1.0F, 0.6F);
                GuomanMod.LOGGER.info("[七侠] 火舞门槛反噬：{} 层数 {} 招式 {}",
                        player.getGameProfile().getName(), layers, def.id());
                return Gate.no("");
            }
        }
        return Gate.ok();
    }

    /** 开一个封印。期间受击即算被打断。 */
    public static void beginSeal(ServerPlayer player, int ticks, Runnable finish) {
        SEALS.put(player.getUUID(), new Seal((ServerLevel) player.level(),
                player.level().getGameTime()+ticks,player.getInventory().selected,player.getMainHandItem().getItem(),finish));
        CombatStroke.wind(player,ID_SEAL,-1,1,ticks,player.position());
        player.displayClientMessage(Component.literal("§b太极封印·起手，八息之内不可受击"), true);
    }

    public static boolean sealing(UUID playerId) {
        return SEALS.containsKey(playerId);
    }

    static void cancel(UUID id) { SEALS.remove(id); }
    static void clear() { SEALS.clear(); }

    /** 服务端每 tick 检查封印是否被打断 / 完成。 */
    public static void tick(ServerLevel level) {
        if (SEALS.isEmpty()) {
            return;
        }
        var it = SEALS.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            ServerPlayer player = level.getServer() == null ? null
                    : level.getServer().getPlayerList().getPlayer(entry.getKey());
            Seal seal=entry.getValue();
            if(seal.level()!=level)continue;
            if(player==null||player.level()!=level||player.isRemoved()||!player.isAlive()||player.isSpectator()){
                it.remove();
                if(player!=null)CombatStroke.interruptSeal(player);
                continue;
            }
            if (player.hurtTime > 0) {
                // 被打断：反噬三成生命，封印不成立
                it.remove();
                CombatStroke.interruptSeal(player);
                player.hurt(player.damageSources().magic(), player.getMaxHealth() * SEAL_BACKLASH);
                player.displayClientMessage(Component.literal("§c封印被打断，真气逆冲反噬己身！"), false);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                        SoundSource.PLAYERS, 0.7F, 1.4F);
                continue;
            }
            if(player.getInventory().selected!=seal.slot() || player.getMainHandItem().getItem()!=seal.held()
                    || EpicArts.staggered(player) || !CombatStroke.winding(player)){
                it.remove();
                CombatStroke.interruptSeal(player);
                player.displayClientMessage(Component.literal("§7收势过早，太极封印已散。"),true);
                continue;
            }
            if (level.getGameTime() >= seal.endTick()) {
                it.remove();
                // 封印成立：立起一片冰域，把周围敌人定住
                CombatStroke.finishSeal(player,()->QixiaDomains.open(player,6.0,0x8FE3FF,160,QixiaDomains.Kind.FREEZE,true));
                seal.finish.run();
                player.displayClientMessage(Component.literal("§b太极封印·成"), false);
            }
        }
    }

    /** 施放禁忌技的代价结算（天地同寿）。 */
    public static void payTaboo(ServerPlayer player) {
        float cost = player.getHealth() * 0.80F;
        player.setHealth(Math.max(1.0F, player.getHealth() - cost));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 2, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 1, false, true));
        player.displayClientMessage(Component.literal("§4天地同寿——以命换命，三十息内虚弱"), false);
    }
}
