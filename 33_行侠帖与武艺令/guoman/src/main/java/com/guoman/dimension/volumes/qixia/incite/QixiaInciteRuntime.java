package com.guoman.dimension.volumes.qixia.incite;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 离间令的"强制执行"层：把 Hostility Staff 的 forced targeting 搬到 1.21.1 服务端。
 *
 * <p>为什么要有一层独立于物品的运行时？原点模（{@code kinhirozane/hostility-staff}，MIT）
 * 靠 {@code @Mixin(Mob.class)} 往 {@code asValidTarget / canAttack / tick} 里插三针，
 * 于是"被点名的生物永远打指定目标"是引擎级事实。本工程不往 {@code Mob} 上挂混入：
 * 那等于给全服每一只原版生物加字段，出问题时排查面太大，且 {@code asValidTarget}
 * 这类方法名在不同版本线里搬过家，混入失配只会在运行时才炸。
 *
 * <p>改用的办法是"每 tick 复述"：指令只进这张表，{@link #tick} 在实体 tick 之后
 * 重新把 {@code setTarget}、{@code ATTACK_TARGET} 记忆、追击距离写回去。
 * 效果与混入等价（AI 下一 tick 看到的就是被强制的目标），代价是每只被挑动的生物
 * 每 tick 一次赋值——表里通常只有几十只、且有时长上限，可以接受。
 *
 * <p>三条从原点模照搬的设计：
 * <ol>
 *   <li><b>追击距离 +128</b>：不抬 {@code FOLLOW_RANGE}，被挑动的生物追出 16 格就丢目标，
 *       玩家看到的是"挑动了但没打起来"；</li>
 *   <li><b>时长而非永久</b>：原点模靠"目标死亡即解除"，我们额外加硬超时，
 *       免得存档里留下永远愤怒的妖物；</li>
 *   <li><b>不认人</b>：目标为玩家时直接拒（见 {@code QixiaInciteStaffItem}），
 *       这条不是技术限制，是联机礼貌——不然它就是个远程 PK 器。</li>
 * </ol>
 */
public final class QixiaInciteRuntime {

    /** 一次施法的默认时长：600 tick = 30 秒，够打完一场小规模内讧。 */
    public static final int DEFAULT_DURATION = 600;

    /** 追击距离加成。原点模取 1584（几乎全图），这里收成 128，够跨半场又不至于全图追人。 */
    private static final double FOLLOW_BONUS = 24.0D;

    private static final ResourceLocation RANGE_ID =
            ResourceLocation.fromNamespaceAndPath(GuomanMod.MOD_ID, "incite_follow_range");

    private static final AttributeModifier RANGE = new AttributeModifier(
            RANGE_ID, FOLLOW_BONUS, AttributeModifier.Operation.ADD_VALUE);

    /**
     * 一条离间指令。
     *
     * @param target    被围攻的那一位（只存 UUID，跨 tick 重新查实体，避免拿到失效引用）
     * @param until     失效的游戏刻
     * @param dimension 指令所在维度——不登记维度的话，另一维度的同名 UUID 查不到实体会被误清
     */
    private record Order(UUID target,long until,ResourceKey<Level> dimension,
                         java.lang.ref.WeakReference<net.minecraft.server.level.ServerPlayer> caller) {
        boolean authorized(){
            var p=caller.get();
            return p!=null && p.isAlive()&&!p.isRemoved()&&!p.hasDisconnected()&&p.isCreative()
                    && p.level().dimension().equals(dimension);
        }
    }

    private static final Map<UUID, Order> ORDERS = new HashMap<>();

    private QixiaInciteRuntime() {
    }

    /** 表里还有没有指令（空表时连 tick 都不进）。 */
    public static boolean hasOrders() {
        return !ORDERS.isEmpty();
    }

    /** 当前被挑动的生物数。 */
    public static int activeCount() {
        return ORDERS.size();
    }

    /** 某只生物是否正被挑动。 */
    public static boolean isIncited(Mob mob) {
        return mob != null && ORDERS.containsKey(mob.getUUID());
    }

    /** 让一只生物把 {@code target} 当敌人。 */
    public static boolean opposed(net.minecraft.world.entity.Entity a,net.minecraft.world.entity.Entity b){
        if(ORDERS.isEmpty())return false;
        return matches(a,b)||matches(b,a);
    }
    private static boolean matches(net.minecraft.world.entity.Entity a,net.minecraft.world.entity.Entity b){
        Order o=ORDERS.get(a.getUUID());
        return o!=null && o.authorized() && o.dimension().equals(a.level().dimension()) && o.until()>a.level().getGameTime()
                && o.target().equals(b.getUUID());
    }
    public static boolean eligible(Mob m){
        return m!=null && m.isAlive() && !m.isRemoved() && !m.isNoAi() && !m.isInvulnerable()
          && !m.getTags().contains("guoman_parasol_duel")
          && !(m instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame())
          && !(m instanceof com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity h && (h.isDueling()||h.isRescuing()))
          && m.getAttribute(Attributes.ATTACK_DAMAGE)!=null;
    }
    static boolean incite(net.minecraft.world.entity.player.Player player,ServerLevel level,Mob m,LivingEntity target,int duration) {
        if(!(player instanceof net.minecraft.server.level.ServerPlayer sender)|| !sender.isCreative()|| sender.level()!=level ||
                level==null || target==m || !eligible(m) || !(target instanceof Mob foe) || !eligible(foe)
            || level!=m.level() || target.level()!=level || m.isAlliedTo(foe))return false;
        release(m);
        ORDERS.put(m.getUUID(),new Order(target.getUUID(),level.getGameTime()+Math.clamp(duration,20,DEFAULT_DURATION),level.dimension(),new java.lang.ref.WeakReference<>(sender)));
        enforce(m,target);
        if(m.getTarget()!=target){release(m);return false;}
        var mark = m.position().add(0, m.getBbHeight()+.28, 0);
        BladeSignal.shape(level, BladeSignal.HALO, mark, mark, 0xff6f54, .34f, 9, m.getId());
        return true;
    }
    static int inciteAll(net.minecraft.world.entity.player.Player player,ServerLevel level,AABB area,LivingEntity target,int duration){
        if(level==null||area==null||!(target instanceof Mob foe)||!eligible(foe))return 0;
        var mobs=level.getEntitiesOfClass(Mob.class,area,m->m!=foe&&eligible(m)&&m.distanceToSqr(foe)<=32*32);
        mobs.sort(java.util.Comparator.comparingDouble(m->m.distanceToSqr(foe)));
        int count=0;
        for(Mob m:mobs){
            if(count>=12)break;
            if(incite(player,level,m,foe,duration)){
                if(count==0)incite(player,level,foe,m,duration);
                count++;
            }
        }
        return count;
    }
    private static void forget(Mob m,Order o){
        if(m.getTarget()!=null && o.target().equals(m.getTarget().getUUID())){
            m.setTarget(null);m.getNavigation().stop();
        }
        if(m.getLastHurtByMob()!=null && o.target().equals(m.getLastHurtByMob().getUUID()))m.setLastHurtByMob(null);
        if(m instanceof QixiaCastEntity c && c.brain().getMemory(MemoryModuleType.ATTACK_TARGET)
                .map(e->o.target().equals(e.getUUID())).orElse(false))c.brain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        dropRange(m);
    }
    public static void reset(){ORDERS.clear();}
    public static void release(Mob mob) {
        if (mob == null) {
            return;
        }
        Order o=ORDERS.remove(mob.getUUID());
        if(o!=null)forget(mob,o);
    }

    /** 清空某一维度的所有指令（维度卸载、玩家收令时用）。 */
    public static void releaseAll(ServerLevel level) {
        if (level == null) {
            return;
        }
        ResourceKey<Level> dimension = level.dimension();
        List<UUID> dropped = new ArrayList<>();
        for (Map.Entry<UUID, Order> entry : ORDERS.entrySet()) {
            if (!entry.getValue().dimension().equals(dimension)) {
                continue;
            }
            dropped.add(entry.getKey());
            if (level.getEntity(entry.getKey()) instanceof Mob mob) {
                forget(mob,entry.getValue());
            }
        }
        dropped.forEach(ORDERS::remove);
    }

    /**
     * 每 tick 复述一次（由 {@code QixiaInciteSystem} 挂在 {@code ServerTickEvent.Post}）。
     *
     * <p>放在 Post 而不是 Pre：本 tick 所有实体的 AI 已经跑完，
     * 这里写回去的值会在下一 tick 被 AI 读到，不会被当 tick 的目标选择器覆盖。
     */
    public static void tick(ServerLevel level) {
        if (level == null || ORDERS.isEmpty()) {
            return;
        }
        ResourceKey<Level> dimension = level.dimension();
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Order>> iterator = ORDERS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Order> entry = iterator.next();
            Order order = entry.getValue();
            if (!order.dimension().equals(dimension)) {
                continue;
            }
            // 到点、或施法者没了：摘掉加成并出表
            if(!(level.getEntity(entry.getKey()) instanceof Mob mob)){
                iterator.remove();continue;
            }
            if(!order.authorized() || now>=order.until() || !eligible(mob) || !(level.getEntity(order.target()) instanceof Mob target)
                || !eligible(target) || target.distanceToSqr(mob)>40*40){
                iterator.remove();forget(mob,order);continue;
            }
            enforce(mob, target);
            // 每 20 tick 冒一颗怒粒子：既提示玩家，也方便排查"到底还生不生效"
            if (now % 20L == 0L && !com.guoman.dimension.volumes.qixia.combat.CombatStroke.winding(mob)) {
                var mark = mob.position().add(0, mob.getBbHeight()+.28, 0);
                BladeSignal.shape(level, BladeSignal.HALO, mark, mark, 0xff6f54, .34f, 6, mob.getId());
            }
        }
    }

    /** 把"打他"这件事写进这只生物的三种状态：目标、Brain 记忆、追击距离。 */
    private static void enforce(Mob mob, LivingEntity target) {
        if(mob.getTarget()!=target)mob.setTarget(target);
        AttributeInstance followRange = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (followRange != null && !followRange.hasModifier(RANGE_ID)) {
            followRange.addTransientModifier(RANGE);
        }
        // Brain 生物（本工程的配角、原版猪灵/监守者一脉）根本不看 Mob.target，
        // 必须把 ATTACK_TARGET 记忆写进去，否则"挑了但不动"。
        if (mob instanceof QixiaCastEntity cast) {
            cast.brain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        }
    }

    private static void dropRange(Mob mob) {
        AttributeInstance followRange = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (followRange != null && followRange.hasModifier(RANGE_ID)) {
            followRange.removeModifier(RANGE_ID);
        }
    }
}
