package com.guoman.dimension.volumes.qixia.npc;

import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;

/** Group aggro only. The attack itself is selected by the mob's registered goals. */
public final class NpcFeud {
    private NpcFeud() {}
    public static LivingEntity attacker(DamageSource source) {
        if (source == null) return null;
        Entity direct = source.getEntity();
        if (direct instanceof LivingEntity living) return living;
        if (direct instanceof Projectile projectile && projectile.getOwner() instanceof LivingEntity owner) {
            return owner;
        }
        return null;
    }

    private static boolean validThreat(Mob victim, LivingEntity attacker) {
        if (victim == null || attacker == null || victim == attacker || !victim.isAlive()
                || !attacker.isAlive() || victim.level() != attacker.level()
                || attacker.isSpectator() || victim.isAlliedTo(attacker)
                // A player attack is an explicit hostile act even when the
                // player's identity is currently in the same hero faction.
                || !(attacker instanceof Player) && QixiaFactionRules.friendly(victim, attacker)) return false;
        // Players are always a deliberate threat when they strike an NPC. For
        // NPC-vs-NPC hits retain the canon faction table and do not turn neutral
        // wildlife into a global aggro source.
        return attacker instanceof Player || QixiaFactionRules.hostile(victim, attacker)
                || attacker instanceof NpcStance;
    }

    private static void markThreat(Mob victim, LivingEntity attacker, long now) {
        if (!validThreat(victim, attacker) || !victim.canAttack(attacker)) return;
        victim.getPersistentData().putLong("guoman:cp_hate_until", now + 240);
        if (victim instanceof QixiaHeroEntity hero) hero.markRetaliation(attacker);
        else victim.setTarget(attacker);
        
    }

    /**
     * Start the victim's retaliation and propagate CP/faction hatred to nearby
     * allies.  The propagation is deliberately local and capped at eight
     * actors, so a single accidental hit creates a readable assist response
     * instead of an unbounded server-wide target storm.
     */
    public static void retaliate(Mob victim, LivingEntity attacker) {
        if (!(victim.level() instanceof ServerLevel level) || !validThreat(victim, attacker)) return;
        long now = level.getGameTime();
        long until = victim.getPersistentData().getLong("guoman:cp_hate_until");
        if (until > now && victim.getTarget() == attacker) return;
        markThreat(victim, attacker, now);

        String faction = QixiaFactionRules.factionOf(victim);
        if (faction == null) return;
        int assists = 0;
        AABB nearby = victim.getBoundingBox().inflate(14.0D, 8.0D, 14.0D);
        for (Mob ally : level.getEntitiesOfClass(Mob.class, nearby,
                mob -> mob != victim && mob.isAlive() && mob instanceof NpcStance
                        && !mob.isNoAi() && !mob.isAlliedTo(attacker)
                        && faction.equals(QixiaFactionRules.factionOf(mob)))) {
            if (assists >= 8 || !ally.canAttack(attacker)) continue;
            if (!(attacker instanceof Player)
                    && !QixiaFactionRules.hostile(ally, attacker)) continue;
            markThreat(ally, attacker, now);
            assists++;
        }
    }
}
