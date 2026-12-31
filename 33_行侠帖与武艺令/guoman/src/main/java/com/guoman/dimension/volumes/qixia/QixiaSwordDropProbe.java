package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 剑落地插土的进程内自检（{@code GUOMAN_SWORD_DROP_TEST=1} 时随服务器启动跑一次）。
 *
 * <p>只查四件玩家真正感觉得到的事，查不出结论就直说，不假装通过：
 * <ol>
 *   <li>七把剑丢到地上之后还躺在那儿（没被踩走、没 5 分钟消失、没跟别的掉落物合并）；</li>
 *   <li>把假玩家贴到剑身上触发 {@code playerTouch}，剑仍在原地、背包里没有多出东西；</li>
 *   <li>站在两格外对着剑身右键，{@link PlayerInteractEvent.RightClickBlock} 会被取消（说明拾取入口真的接住了）；</li>
 *   <li>半秒后剑进背包、地上的实体消失。</li>
 * </ol>
 *
 * <p>用 {@code world_sword_test} 这类临时世界跑，别拿玩家自己的存档做实验。
 */
public final class QixiaSwordDropProbe {

    private QixiaSwordDropProbe() {
    }

    private static boolean running;
    private static int stage;
    private static int timer;
    private static ServerLevel level;
    private static final List<ItemEntity> DROPS = new ArrayList<>();
    private static final List<String> REPORT = new ArrayList<>();
    private static int pass;
    private static int fail;
    private static FakePlayer fake;
    /** 被右键拔起的那一把：阶段 4 只认它，其余六把本来就该留在地上。 */
    private static ItemEntity lifted;

    public static void start(MinecraftServer server) {
        if (!"1".equals(System.getenv("GUOMAN_SWORD_DROP_TEST"))) {
            return;
        }
        running = true;
        stage = 1;
        timer = 0;
        GuomanMod.LOGGER.info("[七侠] 剑落地自检：开始（每 1 秒推进一阶段）");
    }

    public static void tick(MinecraftServer server) {
        if (!running) {
            return;
        }
        if (level == null) {
            level = server.overworld();
        }
        if (level == null) {
            return;
        }
        timer++;
        switch (stage) {
            case 1 -> {
                if (timer >= 20) {
                    spawnDrops();
                    timer = 0;
                    stage = DROPS.isEmpty() ? 0 : 2;
                    if (DROPS.isEmpty()) {
                        GuomanMod.LOGGER.warn("[七侠] 剑落地自检：出生点附近找不到干地，跳过（不算通过）");
                        running = false;
                    }
                }
            }
            case 2 -> {
                if (timer >= 100) {
                    checkSealed();
                    timer = 0;
                    stage = 3;
                }
            }
            case 3 -> {
                if (timer >= 20) {
                    checkRightClick();
                    timer = 0;
                    stage = 4;
                }
            }
            case 4 -> {
                if (timer >= 25) {
                    checkLifted();
                    finish();
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ 各阶段

    /** 在出生点附近找一片实心地面，把七把剑一字排开丢下去。 */
    private static void spawnDrops() {
        ServerLevel overworld = level;
        BlockPos spawn = overworld.getSharedSpawnPos();
        BlockPos ground = null;
        for (int r = 0; r <= 8 && ground == null; r++) {
            for (int dx = -r; dx <= r && ground == null; dx++) {
                for (int dz = -r; dz <= r && ground == null; dz++) {
                    BlockPos column = spawn.offset(dx, 0, dz);
                    BlockPos top = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                    if (isDryGround(overworld, top)) {
                        ground = top;
                    }
                }
            }
        }
        if (ground == null) {
            return;
        }
        fake = FakePlayerFactory.getMinecraft(overworld);
        fake.getInventory().clearContent();

        for (QixiaIdentity identity : QixiaIdentity.values()) {
            int x = ground.getX() + identity.ordinal() * 2;
            BlockPos top = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    new BlockPos(x, ground.getY(), ground.getZ()));
            if (!isDryGround(overworld, top)) {
                continue;
            }
            ItemEntity drop = new ItemEntity(overworld, x + 0.5D, top.getY() + 1.4D, top.getZ() + 0.5D,
                    new ItemStack(QixiaItems.sword(identity).get()));
            drop.setDeltaMovement(0.0D, 0.0D, 0.0D);
            overworld.addFreshEntity(drop);
            DROPS.add(drop);
        }
        GuomanMod.LOGGER.info("[七侠] 剑落地自检：丢下 {} 把剑于 {}/{}/{}", DROPS.size(),
                ground.getX(), ground.getY(), ground.getZ());

        // v16.54：工具与原版兵器也要插地——再丢几件不同形制、不同握法的验证封存与姿态分档
        // 只验本 mod 的兵器：分档剑两种、真品奔雷棍、锻造锤
        net.minecraft.world.item.Item[] extras = {
                com.guoman.dimension.volumes.qixia.QixiaWeaponGrades
                        .swordOf(QixiaIdentity.HONGMAO,
                                com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.Grade.IRON).get(),
                com.guoman.dimension.volumes.qixia.QixiaWeaponGrades
                        .swordOf(QixiaIdentity.LANTU,
                                com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.Grade.TRUE).get(),
                com.guoman.dimension.volumes.qixia.QixiaWeaponGrades
                        .staff(com.guoman.dimension.volumes.qixia.QixiaWeaponGrades.Grade.TRUE).get(),
                com.guoman.dimension.volumes.qixia.QixiaForgeParts.hammer().get()
        };
        for (int i = 0; i < extras.length; i++) {
            int x = ground.getX() + (QixiaIdentity.values().length + i) * 2;
            BlockPos top = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    new BlockPos(x, ground.getY(), ground.getZ()));
            if (!isDryGround(overworld, top)) {
                continue;
            }
            ItemEntity drop = new ItemEntity(overworld, x + 0.5D, top.getY() + 1.4D, top.getZ() + 0.5D,
                    new ItemStack(extras[i]));
            drop.setDeltaMovement(0.0D, 0.0D, 0.0D);
            overworld.addFreshEntity(drop);
            DROPS.add(drop);
        }
        GuomanMod.LOGGER.info("[七侠] 落地自检：合计 {} 件（含斧镐锹、铁长虹、真品奔雷棍）", DROPS.size());
    }

    private static boolean isDryGround(ServerLevel overworld, BlockPos top) {
        BlockState below = overworld.getBlockState(top.below());
        return !below.isAir() && below.isFaceSturdy(overworld, top.below(), Direction.UP) && !below.liquid();
    }

    /** 阶段 2：剑还在、拾取被钉死、寿命无上限；踩上去（playerTouch）也捡不走。 */
    private static void checkSealed() {
        for (ItemEntity drop : DROPS) {
            String name = drop.getItem().getHoverName().getString();
            if (drop.isRemoved()) {
                fail("「" + name + "」已不在地上（被移除了）");
                continue;
            }
            if (!drop.onGround()) {
                fail("「" + name + "」没落地（onGround=false）");
            }
            if (!drop.hasPickUpDelay()) {
                fail("「" + name + "」没有拾取延迟，靠近会被捡走");
            }
            if (drop.getAge() != -32768) {
                fail("「" + name + "」会随时间消失（age=" + drop.getAge() + "）");
            }
            if (!drop.getTags().contains("guoman_sword_sealed")) {
                fail("「" + name + "」没打封剑标记");
            }
            if (!drop.getTags().contains("guoman_sword_landed")) {
                fail("「" + name + "」没触发落地那一刻");
            }
            // 直接把玩家贴到剑身上走一遍原版拾取判定
            fake.getInventory().clearContent();
            fake.setPos(drop.getX(), drop.getY(), drop.getZ());
            drop.playerTouch(fake);
            if (drop.isRemoved()) {
                fail("「" + name + "」被 playerTouch 捡走了（靠近就能拿）");
            }
            if (!fake.getInventory().isEmpty()) {
                fail("「" + name + "」踩上去进了背包（拾取没挡住）");
                fake.getInventory().clearContent();
            }
            pass();
        }
    }

    /** 阶段 3：站两格外对着剑身右键，拾取入口要接住并取消事件。 */
    private static void checkRightClick() {
        if (DROPS.isEmpty()) {
            return;
        }
        ItemEntity drop = null;
        for (ItemEntity candidate : DROPS) {
            if (!candidate.isRemoved() && candidate.onGround()) {
                drop = candidate;
                break;
            }
        }
        if (drop == null) {
            fail("找不到可以拔的剑");
            return;
        }
        // 站到剑前 2.2 格、眼睛对准剑身中段。
        // 七把剑是沿 X 轴每 2 格排开的，所以必须站到 Z 侧——站到 +X 侧等于站在第二把剑身上，
        // 准星会先打到它（2.2 格 vs 0.2 格），拔起来的就不是这一段要验的那把。
        Vec3 target = drop.position().add(0.0D, 0.7D, 0.0D);
        double px = drop.getX();
        double pz = drop.getZ() + 2.2D;
        double py = drop.getY();
        fake.setPos(px, py, pz);
        Vec3 eye = fake.getEyePosition();
        Vec3 dir = target.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(dir.z, dir.x)) - 90.0F;
        float pitch = (float) -Math.toDegrees(Math.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)));
        fake.moveTo(px, py, pz, yaw, pitch);
        fake.setYHeadRot(yaw);

        String name = drop.getItem().getHoverName().getString();
        // 用跟服务端同一套判定预测会拔起哪一把（剑挨得近时未必是脚下这一把，以准星为准）
        ItemEntity aimed = QixiaSwordDrops.findAimedSword(fake);
        if (aimed == null) {
            fail("视线对着「" + name + "」却找不到目标（瞄准判定过严）");
            return;
        }
        PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(fake,
                InteractionHand.MAIN_HAND, drop.blockPosition().below(),
                new BlockHitResult(drop.position(), Direction.UP, drop.blockPosition().below(), false));
        NeoForge.EVENT_BUS.post(event);
        if (!event.isCanceled()) {
            fail("对着「" + name + "」右键没有被拾取逻辑接住");
            return;
        }
        if (event.getCancellationResult() != InteractionResult.SUCCESS) {
            fail("右键被接住了，但返回的不是 SUCCESS");
            return;
        }
        lifted = aimed;
        pass();
        GuomanMod.LOGGER.info("[七侠] 剑落地自检：对着「{}」右键，被拔起的是「{}」（uuid {} / 距 {} 格）",
                name, aimed.getItem().getHoverName().getString(),
                aimed.getUUID().toString().substring(0, 8),
                String.format("%.2f", Math.sqrt(aimed.distanceToSqr(fake))));
    }

    /** 阶段 4：半秒后那一把该在背包里、地上的实体该没了；其余六把应该还插在原地。 */
    private static void checkLifted() {
        if (lifted == null) {
            fail("没有记录到被拔起的剑");
            return;
        }
        if (!lifted.isRemoved()) {
            fail("拔剑动画跑完「" + lifted.getItem().getHoverName().getString() + "」还在地上");
        } else {
            pass();
        }
        boolean hasSword = false;
        for (int slot = 0; slot < fake.getInventory().getContainerSize(); slot++) {
            if (QixiaSwordDrops.isBlade(fake.getInventory().getItem(slot))) {
                hasSword = true;
            }
        }
        if (!hasSword) {
            fail("拔起来的剑没进背包");
        } else {
            pass();
        }
        int remain = 0;
        for (ItemEntity drop : DROPS) {
            if (drop == lifted) {
                continue;
            }
            if (!drop.isRemoved() && drop.hasPickUpDelay()) {
                remain++;
            }
        }
        if (remain != DROPS.size() - 1) {
            StringBuilder who = new StringBuilder();
            for (ItemEntity drop : DROPS) {
                who.append(drop.getUUID().toString(), 0, 8).append(drop.isRemoved() ? "(没了)" : "")
                        .append(drop.hasPickUpDelay() ? "" : "(可捡)").append(' ');
            }
            fail("没被拔的剑里少了几把（应为 " + (DROPS.size() - 1) + " 把，实际 " + remain + " 把）· " + who);
        } else {
            pass();
        }
    }

    private static void finish() {
        running = false;
        fake.getInventory().clearContent();
        GuomanMod.LOGGER.info("[七侠] 剑落地自检：{} 项通过 / {} 项失败", pass, fail);
        for (String line : REPORT) {
            GuomanMod.LOGGER.info("[七侠] 剑落地自检 · {}", line);
        }
        if (fail == 0) {
            GuomanMod.LOGGER.info("[七侠] 剑落地自检：OK（靠近捡不走 / 右键能拔起 / 落地插土生效）");
        } else {
            GuomanMod.LOGGER.error("[七侠] 剑落地自检：FAIL（{} 项）", fail);
        }
    }

    private static void pass() {
        pass++;
    }

    private static void fail(String line) {
        fail++;
        REPORT.add(line);
    }
}


