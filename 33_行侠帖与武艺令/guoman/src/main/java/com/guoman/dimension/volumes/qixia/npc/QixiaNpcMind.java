package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.List;

/** Non-combat life cycle of the original cast. TLM controls all converted companions. */
@EventBusSubscriber(modid = GuomanMod.MOD_ID)
public final class QixiaNpcMind {

    private QixiaNpcMind() {
    }

    /** 参与七侠养成的原生剧情角色。 */
    public static boolean isPatron(Entity entity) {
        return entity instanceof QixiaHeroEntity
                || entity instanceof QixiaCastEntity;
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob) || mob.isDeadOrDying()) {
            return;
        }
        if(mob.getTags().contains("guoman_parasol_duel"))return;
        boolean patron = isPatron(mob);
        // v16.45：妖物与长老也配了招。它们不进成长体系（妖物血攻仍按血条表），
        // 只借段位解锁 tier、借真气放招，所以单独走一支，不混进 isPatron。
        boolean caster = mob instanceof com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity
                || mob instanceof com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity
                || mob instanceof QixiaElder;
        if (!patron && !caster) {
            return;
        }
        QixiaNpcLoadout.ensure(mob);
        QixiaNpcCultivation.ensureApplied(mob);
        NpcStance.update(mob);
        if (CampLife.tick(mob,level)) return;
        if (patron) {
            QixiaNpcTuner.ensure(mob);
            if (mob.getTarget()==null) QixiaNpcFlight.tick(mob,level,QixiaNpcReturn.tick(mob,level));
            else if (QixiaNpcFlight.flying(mob)) QixiaNpcFlight.land(mob,level);
        }
        QixiaNpcCultivation.tickRegen(mob, patron && QixiaNpcFlight.flying(mob));
    }

    /** 打出去多少就吃多少经验：一半算在本体上，够慢了才有"长大了"的感觉。 */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || event.getNewDamage() < 1.0F) {
            return;
        }
        if (event.getSource().getEntity() instanceof Mob attacker && isPatron(attacker)) {
            QixiaNpcCultivation.gainExp(attacker, Math.max(1, Math.round(event.getNewDamage() * 0.5F)));
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Mob killer) || !isPatron(killer)) {
            return;
        }
        if (event.getEntity() instanceof Mob victim && isPatron(victim)) {
            return;
        }
        QixiaNpcCultivation.gainExp(killer, 30);
    }

    /** /qixia npc：把附近三十二格内的自己人报一遍，方便看飞行与成长有没有在跑。 */
    public static int report(ServerPlayer player) {
        List<Mob> list = player.serverLevel().getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(32.0), QixiaNpcMind::isPatron);
        if (list.isEmpty()) {
            player.displayClientMessage(Component.literal("三十二格内没有自己人。"), false);
            return 0;
        }
        player.displayClientMessage(Component.literal("—— 身边这些人 ——"), false);
        for (Mob mob : list) {
            String state = QixiaNpcFlight.flying(mob) ? "§b御气"
                    : (QixiaNpcReturn.returning(mob) ? "§e归位" : "§7在岗");
            String target = mob.getTarget() == null ? "　无目标" : "　追 " + mob.getTarget().getName().getString();
            String tactic = mob.getTarget()==null ? "" : "　史诗战斗";
            player.displayClientMessage(Component.literal(
                    QixiaNpcCultivation.describe(mob) + "　" + state + tactic + target), false);
        }
        return list.size();
    }
}
