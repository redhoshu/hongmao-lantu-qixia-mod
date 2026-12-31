package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.GuomanMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 七剑落地（v16.7）：剑掉到地上是"插进土里"，走过去不会自动上身，得对着剑右键拔起来。
 *
 * <p>为什么不是"靠近三秒自动捡"：剑在本卷里是身份的实物，不是普通战利品。原版的
 * {@link ItemEntity#playerTouch} 会在玩家踩到的一瞬间把东西塞进背包，剑的落地姿态
 * （{@code QixiaSwordDropRenderer} 里剑尖入土 0.15 格、剑身歪 8~16°）根本来不及被看见。
 * 这一版把"拾取"从碰撞改成主动动作，跟拔刀剑、暮色森林那类"地上的东西要自己动手"的手感一致。
 *
 * <p>服务端只做三件事：
 * <ol>
 *   <li><b>封剑</b>：剑的掉落物一生成就 {@link ItemEntity#setNeverPickUp()} + {@link ItemEntity#setUnlimitedLifetime()}。
 *       前者把 {@code pickupDelay} 钉在 32767（原版 tick 不会递减这个值，{@code isMergable()} 也会因此拒绝合并），
 *       所以踩上去不捡、也不跟别的掉落物合并；后者让剑永不过期——插在地上的剑不该 5 分钟后自己消失。</li>
 *   <li><b>拔剑</b>：玩家对着剑右键（射线点到剑身，或者干脆点到物品实体），服务端在 4 格内找那一把，
 *       演一段 10 tick 的出土、归手动画，按剑色绘制光轨。
 *       手上正握着七剑之一时不做这件事——那会儿右键是放剑气，不能被抢。</li>
 *   <li><b>提示</b>：玩家视线落在插地的剑上时，动作栏给一行"右键拔起 XXX"，5 秒一次，不刷屏。</li>
 * </ol>
 *
 * <p>落地的剑不会被"重新捡起来"，但漏斗仍然能抽走——那是红石机关的搬运，不算"人靠近顺手拿"，
 * 也没必要为它单独拦一遍 {@code HopperBlockEntity}。
 */
public final class QixiaSwordDrops {

    /** 剑掉落物上的两个标记，存在实体 tag 里，存档读档都在。 */
    private static final String TAG_SEALED = "guoman_sword_sealed";
    private static final String TAG_LANDED = "guoman_sword_landed";

    /** 找剑的半径（格）：以玩家包围盒往外扩一圈，够"站在剑旁边"这个距离。 */
    private static final double RADIUS = 4.0D;
    /** 玩家与剑的实际最远距离（格）：防止隔着墙把剑隔空吸过来。 */
    private static final double REACH_SQR = 5.0D * 5.0D;
    /** 视线判定：准星射线离剑身（脚下到上 1.25 格那条线段）的垂距容差（格）。 */
    private static final double AIM_TOLERANCE = 0.42D;

    /** 拔剑动画：先升 3 tick 出土，再飞 2 tick 进手，一共 5 tick = 0.25 秒。 */
    private static final int RISE_TICKS = 3;
    private static final int FLY_TICKS = 2;
    private static final int TOTAL_TICKS = RISE_TICKS + FLY_TICKS;
    /** 出土高度（格）：跟渲染里的剑尖入土深度对得上，看着就是"被拔出来"。 */
    private static final double RISE_HEIGHT = 0.45D;
    /**
     * 下坠速度（格/tick）：剑不是纸片，不该跟原版掉落物一样"飘"着落地。
     *
     * <p>原版 {@code ItemEntity} 的重力只有 0.04、每 tick 还乘 0.98 阻尼，从胸口高度掉到地上要
     * 十几 tick，中间那段还是直立浮着的姿态——玩家看到的就是"丢出去半天插不下去"。
     * 这里给封了剑的掉落物一个固定下坠速度，两三 tick 就砸进土里，落地那一刻定格。
     */
    private static final double SLAM_SPEED = 0.55D;

    /** 正在拔的剑：一次最多几把同时飞（正常只有一把，这里只是兜底）。 */
    private static final List<Lift> LIFTS = new ArrayList<>();
    /** 动作栏提示的冷却，按玩家算；归零就从表里删掉，不留垃圾。 */
    private static final Map<UUID, Integer> HINT_COOLDOWN = new HashMap<>();

    private QixiaSwordDrops() {
    }

    // ------------------------------------------------------------------ 判定

    /**
     * 是不是"该插在地上的东西"——只认本 mod 自己的兵器与工具，原版物件一概不碰。
     *
     * <p>范围：七侠剑（含七档改色）、蛇形剑、奔雷棍各档、锻造锤。
     * 原版的剑斧镐锹锄、三叉戟、重锤保持原样（照旧飘着转、照旧 5 分钟消失）——
     * 玩家的原版装备不该被本 mod 改掉手感。
     */
    public static boolean isBlade(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof QixiaItems.QixiaSwordItem) {
            return true;
        }
        // 分档剑（铁长虹 / 真品长虹 / 蛇形剑各档）与分档奔雷棍
        if (QixiaWeaponGrades.isGradedSword(stack) || QixiaWeaponGrades.isStaff(stack)) {
            return true;
        }
        return stack.is(QixiaForgeParts.hammer().get());
    }

    /** 刀剑类（剑尖朝下扎进去）；棍与锤是柄朝下、头朝上。 */
    public static boolean isBladedTip(ItemStack stack) {
        return stack.getItem() instanceof QixiaItems.QixiaSwordItem
                || QixiaWeaponGrades.isGradedSword(stack);
    }

    /** 手上正握着七剑：这时候右键会放剑气，拾取逻辑必须让路。 */
    // Renderer, server ray and frustum share the same planted shaft, including its tilt.
    public static float plantedLength(ItemStack stack) {
        // 棍类落地模型与手持模型共用长柄比例，避免掉落后看起来像短棒。
        if (QixiaWeaponGrades.isStaff(stack)) return stack.is(QixiaItems.WATER_FIRE.get()) ? 2.48f : 2.72f;
        return isBladedTip(stack) ? 1.52f : 1.15f;
    }
    public static final float DEPTH = .15f;
    private static long seed(ItemEntity e) { return e.getUUID().getMostSignificantBits() ^ e.getUUID().getLeastSignificantBits(); }
    public static float yaw(ItemEntity e) { return ((seed(e) >>> 32) & 65535) * (360f / 65535f); }
    public static float tilt(ItemEntity e) {
        float t=((seed(e) >>> 16) & 65535) / 65535f;
        return QixiaWeaponGrades.isStaff(e.getItem()) ? 2.2f + t*3.1f : 8f + t*8f;
    }

    private static boolean holdingSword(ServerPlayer player) {
        return isBlade(player.getMainHandItem()) && !player.isShiftKeyDown();
    }

    // ------------------------------------------------------------------ 封剑与落地

    /** 掉落物生成时（丢出去、死亡掉落、漏斗口溢出、读档回来）立刻封剑。 */
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof ItemEntity item && isBlade(item.getItem())) {
            seal(item);
        }
    }

    /**
     * 每 tick 看一眼：剑落地的那一下扬土、出声；顺便兜底把封剑状态钉回去
     * （有的逻辑会 setPickUpDelay 覆盖掉 32767）。
     */
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item) || item.level().isClientSide()) {
            return;
        }
        if (!isBlade(item.getItem())) {
            return;
        }
        seal(item);
        if (!item.getTags().contains(TAG_LANDED)) {
            slam(item);
            if (item.onGround() && item.tickCount > 1) {
                item.addTag(TAG_LANDED);
                // 定格：砸进土里就钉在那儿，别再顺着惯性滑、也别再弹一下
                item.setDeltaMovement(Vec3.ZERO);
                landFx(item);
            }
        }
    }

    /** 让还没落地的剑快点掉下去（见 {@link #SLAM_SPEED}）；正在被拔的剑由动画接管位置，不抢。 */
    private static void slam(ItemEntity item) {
        if (isLifting(item) || item.isNoGravity()) {
            return;
        }
        Vec3 m = item.getDeltaMovement();
        if (m.y > -SLAM_SPEED) {
            item.setDeltaMovement(m.x * 0.9D, -SLAM_SPEED, m.z * 0.9D);
        }
    }

    private static void seal(ItemEntity item) {
        if (!item.getTags().contains(TAG_SEALED)) {
            item.addTag(TAG_SEALED);
            item.setNeverPickUp();
            item.setUnlimitedLifetime();
            return;
        }
        // 已封过：只把被外力改掉的拾取延迟钉回去，别的什么都不做
        if (!item.hasPickUpDelay()) {
            item.setNeverPickUp();
        }
    }

    /** 剑尖扎进土的那一下。 */
    private static void landFx(ItemEntity item) {
        if (!(item.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 p = item.position();
        String name = item.getItem().getHoverName().getString();
        GuomanMod.LOGGER.debug("[七侠] {} 落地插土于 {}/{}/{}", name,
                String.format("%.1f", p.x), String.format("%.1f", p.y), String.format("%.1f", p.z));
        if (QixiaWeaponGrades.isStaff(item.getItem())) {
            BladeSignal.shape(level, BladeSignal.HIT, p, p.add(0,.09,0), 0xd8a465, .5f, 7, item.getId());
            boolean hard=level.getBlockState(BlockPos.containing(p.add(0,-.15,0))).requiresCorrectToolForDrops();
            level.playSound(null, p.x,p.y,p.z,QixiaSounds.effect("staff.plant"),SoundSource.BLOCKS,.91f,
                    (hard?1.07f:.92f)+(item.getId()&3)*.016f);
            return;
        }
        BladeSignal.shape(level, BladeSignal.HIT, p, p.add(0,.08,0), BladeSignal.color(item.getItem()), .39f, 6, item.getId());
        level.playSound(null, p.x, p.y, p.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.BLOCKS, 0.55F, 1.15F);
    }

    /**
     * 对方块右键：玩家正对着插地的剑时，把他的"右键"吞掉，改成拔剑。
     *
     * <p>只认射线点到剑身的，不认"站在剑旁边随便点一下地"——否则在剑脚边想放方块、想吃饭
     * 都会被吸走，很烦。取消事件同时会把 {@code useBlock}/{@code useItem} 置 FALSE，
     * 所以这一下不会顺手把方块放出去，也不会放剑气。
     */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || holdingSword(player)) {
            return;
        }
        ItemEntity sword = findAimedSword(player);
        if (sword == null) {
            return;
        }
        if (beginLift(sword, player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** 准星直接点在物品实体上（碰撞箱很小，但确实会命中）：也认。 */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || holdingSword(player)) {
            return;
        }
        if (!(event.getTarget() instanceof ItemEntity item) || !isBlade(item.getItem()) || isLifting(item)) {
            return;
        }
        if (player.distanceToSqr(item) > REACH_SQR) {
            return;
        }
        if (beginLift(item, player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /**
     * 视线落在剑身上的那一把。
     *
     * <p>排序看的是"射线先碰到谁"（{@link #aimAlong}），不是"准星离谁最近"，也不是"离玩家最近"：
     * 几把剑挤在一起时，站在后面那把的剑身同样落在容差圈里，只比垂距会挑错人，
     * 玩家看到的就是"我点的是这把，捡起来的是旁边那把"。射线距离最近的那把才是玩家真正看到的。
     *
     * <p>容差从 0.55 收到 {@link #AIM_TOLERANCE}，剑与剑之间隔着一格就不会互相"帮忙"。
     * 包内可见，自检要用同一套判定来预测结果。
     */
    static ItemEntity findAimedSword(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB box = player.getBoundingBox().inflate(RADIUS, RADIUS, RADIUS);
        ItemEntity best = null;
        double bestAlong = Double.MAX_VALUE;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box,
                e -> isBlade(e.getItem()) && !e.isRemoved() && !isLifting(e))) {
            if (item.distanceToSqr(player) > REACH_SQR) {
                continue;
            }

            double along = aimAlong(player, item);
            if (along < 0.0D) {
                continue;
            }
            if (along < bestAlong - 0.02D) {
                best = item;
                bestAlong = along;
            }
        }
        return best;
    }

    private static double aimAlong(ServerPlayer player, ItemEntity item) {
        Vec3 eye=player.getEyePosition(), dir=player.getLookAngle();
        double pitch=Math.toRadians(tilt(item)), rot=Math.toRadians(yaw(item));
        Vec3 axis=new Vec3(Math.sin(rot)*Math.sin(pitch), Math.cos(pitch), Math.cos(rot)*Math.sin(pitch));
        double height=plantedLength(item.getItem());
        Vec3 base=item.position().add(0,-DEPTH,0);
        double best=AIM_TOLERANCE*AIM_TOLERANCE, distance=-1;
        Vec3 hit=null;
        int count=(int)Math.ceil((height-.2)/.19);
        for(int i=0;i<=count;i++) {
            Vec3 point=base.add(axis.scale(.20+(height-.2)*i/count));
            Vec3 v=point.subtract(eye);
            double along=v.dot(dir);
            if(along<.2 || along>4.5) continue;
            double d=v.subtract(dir.scale(along)).lengthSqr();
            if(d<=best) { best=d; distance=along; hit=point; }
        }
        if(hit==null) return -1;
        var trace=player.level().clip(new net.minecraft.world.level.ClipContext(eye,hit,
            net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,player));
        return trace.getType()==net.minecraft.world.phys.HitResult.Type.MISS ? distance : -1;
    }

    private static boolean isLifting(ItemEntity item) {
        for (Lift lift : LIFTS) {
            if (lift.entity == item) {
                return true;
            }
        }
        return false;
    }

    /** 这个玩家手上已经有一把在拔了：挡住连点、挡住两个交互入口同一帧各起一次动画。 */
    private static boolean liftingFor(ServerPlayer player) {
        for (Lift lift : LIFTS) {
            if (lift.player == player) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从一叠里拆出最上面的一把单独交给动画。
     *
     * <p>{@code count > 1} 的剑掉落物（/give 一次七把、漏斗塞进去、同一点合并）如果整叠抬起来，
     * 玩家右键一下手里就多出好几把——这正是"右键把旁边的也捡起来"的另一条来源。
     * 拆出来的新实体同样走 {@link #seal}，所以它不会被挨着的人顺手捡走。
     */
    private static ItemEntity splitOne(ItemEntity item) {
        ItemStack stack = item.getItem();
        if (stack.getCount() <= 1) {
            return item;
        }
        if (!(item.level() instanceof ServerLevel level)) {
            return item;
        }
        ItemStack one = stack.copyWithCount(1);
        stack.shrink(1);
        ItemEntity single = new ItemEntity(level, item.getX(), item.getY(), item.getZ(), one);
        single.setDeltaMovement(Vec3.ZERO);
        single.setNoGravity(item.isNoGravity());
        level.addFreshEntity(single);
        seal(single);
        single.addTag(TAG_LANDED);
        return single;
    }

    // ------------------------------------------------------------------ 拔剑动画

    private static boolean beginLift(ItemEntity item, ServerPlayer player) {
        if (LIFTS.size() >= 4 || isLifting(item) || liftingFor(player)
                || !(item.level() instanceof ServerLevel level)) {
            return false;
        }
        // 一叠剑只拔最上面那把：一次 /give 七把、漏斗塞进来的，落地后是同一叠，不能整叠收走
        item = splitOne(item);
        item.setNeverPickUp();
        item.setNoGravity(true);
        item.setDeltaMovement(Vec3.ZERO);
        LIFTS.add(new Lift(item, player, item.position()));

        Vec3 p = item.position();
        BladeSignal.shape(level, BladeSignal.RISE, p, p.add(0,RISE_HEIGHT,0),
                BladeSignal.color(item.getItem()), .4f, RISE_TICKS + 2, item.getId());
        level.playSound(null, p.x, p.y, p.z, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.9F, 1.15F);
        GuomanMod.LOGGER.info("[七侠] 拔剑开始：{} {} @ {}/{}/{}", item.getItem().getHoverName().getString(),
                item.getUUID().toString().substring(0, 8),
                String.format("%.2f", p.x), String.format("%.2f", p.y), String.format("%.2f", p.z));
        return true;
    }

    /** 每 tick 推进一次拔剑动画：先把剑从土里抬出来，再让它飞到玩家手边。 */
    public static void onServerTick(ServerTickEvent.Post event) {
        if (LIFTS.isEmpty()) {
            return;
        }
        Iterator<Lift> it = LIFTS.iterator();
        while (it.hasNext()) {
            Lift lift = it.next();
            ItemEntity item = lift.entity;
            ServerPlayer player = lift.player;
            if (item == null || item.isRemoved() || player == null || player.isRemoved()
                    || item.level() != player.level()) {
                GuomanMod.LOGGER.info("[七侠] 拔剑中断：item存在={} item已移除={} player存在={} player已移除={} 同维度={}",
                        item != null, item != null && item.isRemoved(), player != null,
                        player != null && player.isRemoved(),
                        item != null && player != null && item.level() == player.level());
                abort(lift);
                it.remove();
                continue;
            }
            lift.tick++;
            if (lift.tick <= RISE_TICKS) {
                double f = lift.tick / (double) RISE_TICKS;
                double ease = f * f * (3.0D - 2.0D * f);
                item.setPos(lift.from.x, lift.from.y + RISE_HEIGHT * ease, lift.from.z);
            } else if (lift.tick <= TOTAL_TICKS) {
                double f = (lift.tick - RISE_TICKS) / (double) FLY_TICKS;
                Vec3 start = lift.from.add(0.0D, RISE_HEIGHT, 0.0D);
                Vec3 hand = handOf(player);
                item.setPos(start.x + (hand.x - start.x) * f,
                        start.y + (hand.y - start.y) * f,
                        start.z + (hand.z - start.z) * f);
            } else {
                finish(lift);
                it.remove();
                continue;
            }
            item.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** 玩家胸前那一点：剑最后落在这里，看着像被握回手里。 */
    private static Vec3 handOf(ServerPlayer player) {
        return player.getEyePosition().add(player.getLookAngle().scale(0.55D)).add(0.0D, -0.25D, 0.0D);
    }

    /** 剑进背包（背包满就丢在脚下），配一个金属入手的响声。 */
    private static void finish(Lift lift) {
        ItemEntity item = lift.entity;
        ServerPlayer player = lift.player;
        ItemStack stack = item.getItem().copy();
        GuomanMod.LOGGER.info("[七侠] 拔剑收手：{} {} → 背包", stack.getHoverName().getString(),
                item.getUUID().toString().substring(0, 8));
        item.discard();
        if (stack.isEmpty()) {
            return;
        }
        int color = BladeSignal.color(stack);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        if (player.isAlive()) {
            Vec3 hand = handOf(player);
            if (player.level() instanceof ServerLevel level) {
                BladeSignal.shape(level, BladeSignal.ARC, lift.from.add(0,RISE_HEIGHT,0), hand, color, .3f, 4, player.getId());
            }
            player.playSound(SoundEvents.ITEM_PICKUP, 0.75F, 1.35F);
        }
    }

    /** 动画中断（玩家下线、剑被别的东西移走）：把剑放回原处，继续保持"插在地上等右键"。 */
    private static void abort(Lift lift) {
        ItemEntity item = lift.entity;
        GuomanMod.LOGGER.info("[七侠] 拔剑中断：{} {}", item == null ? "null" : item.getUUID().toString().substring(0, 8),
                item == null ? "" : (item.isRemoved() ? "已移除" : "回到地上"));
        if (item != null && !item.isRemoved()) {
            item.setNoGravity(false);
            item.setNeverPickUp();
        }
    }

    private static final class Lift {
        final ItemEntity entity;
        final ServerPlayer player;
        final Vec3 from;
        int tick;

        Lift(ItemEntity entity, ServerPlayer player, Vec3 from) {
            this.entity = entity;
            this.player = player;
            this.from = from;
        }
    }

    // ------------------------------------------------------------------ 提示

    /** 视线落在插地的剑上时给一行动作栏提示：右键拔起，5 秒内不重复。 */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        Integer cooldown = HINT_COOLDOWN.get(id);
        if (cooldown != null) {
            if (cooldown <= 1) {
                HINT_COOLDOWN.remove(id);
            } else {
                HINT_COOLDOWN.put(id, cooldown - 1);
            }
            return;
        }
        if (player.tickCount % 4 != 0 || holdingSword(player)) {
            return;
        }
        ItemEntity sword = findAimedSword(player);
        if (sword == null) {
            return;
        }
        String verb = (isBladedTip(sword.getItem()) || QixiaWeaponGrades.isStaff(sword.getItem())) ? "◈ 右键拔起 " : "◈ 右键拾起 ";
        player.displayClientMessage(Component.literal(verb).withStyle(ChatFormatting.DARK_GRAY)
                .append(sword.getItem().getHoverName().copy().withStyle(ChatFormatting.GOLD)), true);
        HINT_COOLDOWN.put(id, 100);
    }
}



