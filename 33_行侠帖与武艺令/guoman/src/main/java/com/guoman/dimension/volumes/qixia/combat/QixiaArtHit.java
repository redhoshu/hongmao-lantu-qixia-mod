package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.fx.QixiaFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

/**
 * 命中判定与轨迹绘制（几何层）。
 *
 * <p>三个原版做不了、但突进/直线类招式必须有的东西：
 * <ol>
 *   <li>{@link #capsule}：沿「起点→落点」线段的<b>胶囊体</b>命中，而不是圆形范围。
 *       只看投影参数 {@code t∈[0,1]} 且垂距小于半径的目标——不然贴脸放突进会漏人。</li>
 *   <li>{@link #trail}：发送与判定线段一致的剑光轨迹。</li>
 *   <li>{@link #cone}：扇形（角度 + 距离）判定，七侠的挥砍都是扇形不是圆形。</li>
 * </ol>
 */
public final class QixiaArtHit {

    /** Check both the line of sight and current allegiance at contact, including delayed effects. */
    public static boolean permitted(LivingEntity from, LivingEntity to) {
        return mayHarm(from,to) && from.hasLineOfSight(to);
    }

    // An expanding pressure wave ignores cover but still obeys friendly-fire and PvP rules.
    static boolean mayHarm(LivingEntity from, LivingEntity to) {
        if(from==to || !to.isAlive() || to.isSpectator() || to.level()!=from.level())return false;
        // A player may deliberately strike any Qixia NPC, even one in the
        // player's current hero faction.  The hit is what starts the personal
        // feud and CP assist response, so do not let the faction-friendly check
        // silently turn same-camp NPCs into protected targets.
        if(to instanceof net.minecraft.world.entity.OwnableEntity owner && from.getUUID().equals(owner.getOwnerUUID()))return false;
        if (from instanceof ServerPlayer && to instanceof com.guoman.dimension.volumes.qixia.npc.NpcStance
                && !from.isAlliedTo(to)) return true;
        if(from instanceof ServerPlayer p && to instanceof com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity hero
                && p.getUUID().equals(hero.duelTarget()))return true;
        if(to instanceof ServerPlayer p && (p.isCreative() || from instanceof ServerPlayer source && !source.canHarmPlayer(p)))return false;
        return !from.isAlliedTo(to) && !com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.friendly(from,to);
    }
    public static Vec3 travel(ServerPlayer player,Vec3 destination) {
        Vec3 start=player.position(), diff=destination.subtract(start), safe=start;
        int count=Math.max(1,(int)Math.ceil(diff.length()/.23));
        for(int i=1;i<=count;i++) {
            Vec3 offset=diff.scale((double)i/count), at=start.add(offset);
            var level=player.level();
            var cell=net.minecraft.core.BlockPos.containing(at);
            var box=player.getBoundingBox().move(offset);
            if(!level.hasChunkAt(cell)||level.isOutsideBuildHeight(cell)||!level.getWorldBorder().isWithinBounds(box))break;
            // Looking slightly down toward a mob's chest should not end a rush on the first floor tile.
            if(!level.noCollision(player,box)){
                if(diff.y>=0)break;
                at=new Vec3(at.x,safe.y,at.z);
                if(!level.noCollision(player,player.getBoundingBox().move(at.subtract(start))))break;
            }
            safe=at;
        }
        return safe;
    }

    private QixiaArtHit() {
    }

    /**
     * 线段胶囊命中。
     *
     * @param radius 剑身半径（0.8~1.5 手感最好）
     */
    public static List<LivingEntity> capsule(ServerLevel level, Vec3 from, Vec3 to, double radius,
                                             LivingEntity exclude) {
        List<LivingEntity> out = new ArrayList<>();
        Vec3 seg = to.subtract(from);
        double lenSqr = seg.lengthSqr();
        AABB box = new AABB(from, to).inflate(radius + 1.5);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> permitted(exclude,e))) {
            Vec3 mid = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
            double t = lenSqr < 1.0E-6 ? 0.0 : mid.subtract(from).dot(seg) / lenSqr;
            // A capsule includes the round ends, even when a dash stops just before its target.
            t = Math.clamp(t, 0.0, 1.0);
            Vec3 closest = from.add(seg.scale(t));
            double reach = radius + target.getBbWidth() * 0.5;
            if (closest.distanceToSqr(mid) <= reach * reach) {
                out.add(target);
            }
        }
        return out;
    }

    /** 扇形命中：{@code halfAngleDeg} 半张角，{@code range} 半径。 */
    public static List<LivingEntity> cone(ServerLevel level, ServerPlayer player, double range,
                                         double halfAngleDeg) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = Footwork.aim(player);
        double cos = Math.cos(Math.toRadians(halfAngleDeg));
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range), e -> permitted(player,e))) {
            Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(eye);
            double dist = to.length();
            if (dist < 0.4 || dist > range) {
                continue;
            }
            if (to.normalize().dot(look) >= cos) {
                out.add(target);
            }
        }
        return out;
    }

    /** 一条路线只发一个信号，由客户端插值绘制。 */
    public static void trail(ServerLevel level, Vec3 from, Vec3 to, int color, double width) {
        if (from.distanceToSqr(to) < 1.e-8) return;
        BladeSignal.shape(level, BladeSignal.ARC, from, to, color, (float)(width * 2), 8, 0);
    }

    public static void shock(ServerLevel level, Vec3 center, double radius, int color) {
        QixiaFx.ring(level, center, radius, 0, color, center.y + .15, 1f);
    }

    public static void arcWave(ServerLevel level, ServerPlayer player, double range, double halfAngleDeg,
                               int color) {
        Vec3 from = player.getEyePosition().add(0, -.4, 0);
        Vec3 to = player.pick(range, 1, false).getLocation().add(0, -.4, 0);
        BladeSignal.shape(level, BladeSignal.ARC, from, to, color,
                (float)Math.clamp(halfAngleDeg / 60, .5, 1.65), 9, (int)halfAngleDeg);
    }
}
