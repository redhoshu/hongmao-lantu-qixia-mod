package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.QixiaSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import com.guoman.dimension.volumes.qixia.epic.PlayerAscents;

/** 前摇音效跟随服务器的读招时间。画面统一由 CombatStroke 的起手、释放和中断包驱动。 */
public final class QixiaUltimateWindup {
    private QixiaUltimateWindup() {}

    private record State(long start, int total, int stage, PlayerAscents.Flight flight) {}
    private static final WeakHashMap<LivingEntity, State> ACTIVE = new WeakHashMap<>();

    public static boolean active(LivingEntity actor) {
        return actor != null && ACTIVE.containsKey(actor);
    }

    public static void clear() { ACTIVE.clear(); }

    public static void begin(LivingEntity actor, String art, int color, float scale, int total) {
        if (!(actor.level() instanceof ServerLevel level) || total <= 0) return;
        var flight=actor instanceof ServerPlayer p ? PlayerAscents.begin(p,art,total):null;
        ACTIVE.put(actor, new State(level.getGameTime(), total, 0, flight));
        // NPC 在选招时已有一次 art.gather。
        if (actor instanceof Player) emit(actor, 0);
    }

    public static void tick(LivingEntity actor) {
        State state = ACTIVE.get(actor);
        if (state == null) return;
        if (!(actor.level() instanceof ServerLevel level) || !actor.isAlive() || actor.isRemoved()) {
            cancel(actor);
            return;
        }
        long elapsed = level.getGameTime() - state.start();
        if (elapsed < 0 || elapsed > state.total() + 4L) {
            cancel(actor);
            return;
        }
        // 到点等待实际判定，打断、失去目标或真气不足都不能提前播放命中声。
        if (elapsed >= state.total()) return;
        // 视频里的读招分成预备、聚气、锁定和最高点停顿四段。
        // 最高点从 76% 开始，直到实际接触帧都不再推进姿态。
        long progress = 100L * elapsed / state.total();
        int next = progress < 16 ? 0 : progress < 42 ? 1 : progress < 76 ? 2 : 3;
        if (next <= state.stage()) return;
        ACTIVE.put(actor, new State(state.start(), state.total(), next,state.flight));
        emit(actor, next);
    }

    public static void release(LivingEntity actor) {
        if (ACTIVE.remove(actor) != null && actor.isAlive() && !actor.isRemoved()) emit(actor, 4);
    }

    public static void cancel(LivingEntity actor) {
        var state=ACTIVE.remove(actor);
        if(state!=null && state.flight!=null && actor instanceof ServerPlayer p)state.flight.cancel(p);
    }

    private static void emit(LivingEntity actor, int stage) {
        if (!(actor.level() instanceof ServerLevel level)) return;
        var sound = QixiaSounds.effect(switch (stage) {
            case 0 -> "art.gather";
            case 1, 2 -> "combat.windup";
            case 3 -> "blade.union";
            default -> "combat.impact";
        });
        if (sound != null) {
            level.playSound(null, actor.getX(), actor.getY() + actor.getBbHeight() * .5, actor.getZ(), sound,
                    actor instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE,
                    stage == 4 ? .82f : .52f, stage == 3 ? .82f : 1f + stage * .04f);
        }
    }
}
