package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.boss.HeartTigerSystem;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeSystem;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * {@code /qixia} 命令树（方案 5.2 的无 GUI 交互口径）。
 *
 * <p>身份选择、查看进度、点树、图鉴、商店、终极奥义全部有命令——不是为了"给会打命令的人用"，
 * 而是为了让所有 GUI 都能是它的皮肤：聊天菜单点一下执行的就是这些命令。
 *
 * <p>权限：玩家指令全 0 级；{@code reset} 与 {@code boss} 要 2 级（防误触把存档洗了）。
 */
public final class QixiaCommands {

    private QixiaCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("qixia")
                .then(Commands.literal("choose")
                        .then(Commands.argument("identity", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        java.util.stream.Stream.concat(
                                                QixiaIdentity.all().stream().map(QixiaIdentity::id),
                                                java.util.stream.Stream.of(QixiaIdentityService.BANDIT)).toList(),
                                        builder))
                                .executes(context -> choose(context.getSource(),
                                        StringArgumentType.getString(context, "identity")))))
                .then(Commands.literal("status").executes(context -> status(context.getSource())))
                .then(Commands.literal("chapter").executes(context -> chapter(context.getSource())))
                .then(Commands.literal("codex")
                        .executes(context -> codex(context.getSource()))
                        .then(Commands.literal("missing").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            QixiaCodex.printMissing(player);
                            return 1;
                        }))
                        .then(Commands.literal("redeem")
                                .then(Commands.argument("token", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                QixiaCodex.slips(), b))
                                        .executes(context -> redeem(context.getSource(),
                                                StringArgumentType.getString(context, "token"))))))
                .then(Commands.literal("shop")
                        .executes(context -> shop(context.getSource()))
                        .then(Commands.literal("buy")
                                .then(Commands.argument("item", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                List.of("xixin", "wudao", "relic"), b))
                                        .executes(context -> buy(context.getSource(),
                                                StringArgumentType.getString(context, "item"))))))
                .then(Commands.literal("ultimate").executes(context -> ultimate(context.getSource())))
                // 创造模式舞台控制：可自由演示录像里的二至七剑合璧，不改变生存地点限制。
                .then(Commands.literal("union")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("stop")
                                .executes(context -> unionStop(context.getSource())))
                        .then(Commands.argument("count", IntegerArgumentType.integer(2, 7))
                                .executes(context -> union(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "count"), ""))
                                .then(Commands.argument("location", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                QixiaUltimatePerformance.locations().keySet(), b))
                                        .executes(context -> union(context.getSource(),
                                                IntegerArgumentType.getInteger(context, "count"),
                                                StringArgumentType.getString(context, "location"))))))
                .then(Commands.literal("enter").executes(context -> enter(context.getSource())))
                .then(Commands.literal("leave").executes(context -> leave(context.getSource())))
                .then(Commands.literal("reset").requires(source -> source.hasPermission(2))
                        .executes(context -> adminReset(context.getSource())))
                .then(Commands.literal("boss").requires(source -> source.hasPermission(2))
                        .executes(context -> adminBoss(context.getSource())))
                .then(Commands.literal("ambush").requires(source -> source.hasPermission(2))
                        .executes(context -> adminAmbush(context.getSource())))
                // v16.57：头目带队的两条线，各给一个立刻触发的口子
                .then(Commands.literal("raid").requires(source -> source.hasPermission(2))
                        .executes(context -> adminRaid(context.getSource())))
                .then(Commands.literal("hu").requires(source -> source.hasPermission(2))
                        .executes(context -> adminHuRaid(context.getSource())))
                .then(Commands.literal("grades").requires(source -> source.hasPermission(2))
                        .executes(context -> adminGrades(context.getSource())))
                // v12：把某只妖物叫到面前，用来验模型 / 认招
                .then(Commands.literal("foe").requires(source -> source.hasPermission(2))
                        .executes(context -> adminFoe(context.getSource(), "zhu_wujie"))
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(QixiaFoeVariant.values())
                                                .map(QixiaFoeVariant::id).toList(), builder))
                                .executes(context -> adminFoe(context.getSource(),
                                        StringArgumentType.getString(context, "id")))
                                // v16.57：第三段指定资质档，验数值与名牌用
                                .then(Commands.argument("grade", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                java.util.Arrays.stream(
                                                                com.guoman.dimension.volumes.qixia.boss.QixiaFoeGrade.values())
                                                        .map(com.guoman.dimension.volumes.qixia.boss.QixiaFoeGrade::id)
                                                        .toList(), builder))
                                        .executes(context -> adminFoe(context.getSource(),
                                                StringArgumentType.getString(context, "id"),
                                                StringArgumentType.getString(context, "grade"))))))
                // v18：配角名录（马三娘 / 大奔干娘 / 魔教小兵 / 黑虎崖亲兵），验脸与验作息用
                .then(Commands.literal("cast").requires(source -> source.hasPermission(2))
                        .executes(context -> adminCast(context.getSource(), "mo_jiao_xiaobing"))
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(
                                                        com.guoman.dimension.volumes.qixia.cast.QixiaCastRole.values())
                                                .map(com.guoman.dimension.volumes.qixia.cast.QixiaCastRole::id)
                                                .toList(), builder))
                                .executes(context -> adminCast(context.getSource(),
                                        StringArgumentType.getString(context, "id")))))
                // v16.27：自己人的修为（真气、段位、飞行、放招），看一眼现状用
                .then(Commands.literal("npc")
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayer();
                            return player == null ? 0
                                    : com.guoman.dimension.volumes.qixia.npc.QixiaNpcMind.report(player);
                        })
                        // 离间令的调参面板点一下执行的就是这条：<npc=UUID> <项> <加减量>
                        .then(Commands.literal("tune")
                                .requires(source -> {
                                    ServerPlayer player = source.getPlayer();
                                    return (player != null && player.isCreative()) || source.hasPermission(2);
                                })
                                .then(Commands.argument("npc", StringArgumentType.word())
                                        .then(Commands.argument("key", StringArgumentType.word())
                                                .then(Commands.argument("delta",
                                                                IntegerArgumentType.integer(-999, 999))
                                                        .executes(context -> tuneNpc(context.getSource(),
                                                                StringArgumentType.getString(context, "npc"),
                                                                StringArgumentType.getString(context, "key"),
                                                                IntegerArgumentType.getInteger(context, "delta"))))))))
                // 车万女仆，形态见 QixiaMaidModels
                .then(Commands.literal("maid").requires(source -> source.hasPermission(2))
                        .executes(context -> adminMaid(context.getSource(), "zi_tu_shi_nv"))
                        .then(Commands.argument("model", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(
                                                        com.guoman.dimension.volumes.qixia.maid.QixiaMaidModels.values())
                                                .map(com.guoman.dimension.volumes.qixia.maid.QixiaMaidModels::rig)
                                                .toList(), builder))
                                .executes(context -> adminMaid(context.getSource(),
                                        StringArgumentType.getString(context, "model")))))
                // v16.24：三类会生长的特效（冲击波 / 聚气 / 音爆锥），现场看一眼效果
                .then(Commands.literal("vfx").requires(source -> source.hasPermission(2))
                        .executes(context -> vfx(context.getSource(), "wave"))
                        .then(Commands.argument("kind", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        List.of("wave", "ring", "gather", "cone"), b))
                                .executes(context -> vfx(context.getSource(),
                                        StringArgumentType.getString(context, "kind")))))
                // v19：数据驱动招式谱（91 条剑法/合璧/魔功）。art 看目录，art <id> [charge] 放招
                .then(Commands.literal("art")
                        .executes(context -> artList(context.getSource()))
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        com.guoman.dimension.volumes.qixia.combat.QixiaArtBook.ids(), builder))
                                .executes(context -> artCast(context.getSource(),
                                        StringArgumentType.getString(context, "id"), 1.0F))
                                .then(Commands.argument("charge",
                                                com.mojang.brigadier.arguments.FloatArgumentType.floatArg(0.0F, 1.0F))
                                        .executes(context -> artCast(context.getSource(),
                                                StringArgumentType.getString(context, "id"),
                                                com.mojang.brigadier.arguments.FloatArgumentType
                                                        .getFloat(context, "charge"))))))
                .then(Commands.literal("umbrella").executes(context -> umbrella(context.getSource())))
                .then(Commands.literal("gallery").executes(context -> gallery(context.getSource())))
                // v13.0：把阵营规则表摊开给人看；改表走数据包，不用命令
                .then(Commands.literal("faction").executes(context -> faction(context.getSource())))
                .then(Commands.literal("map").executes(context -> map(context.getSource())))
                .then(Commands.literal("ring").executes(context -> ring(context.getSource())))
                .then(Commands.literal("atlas").executes(context -> atlas(context.getSource())))
                // v10.2：挑战七侠与求艺全部改为"手持实物右键"，不再提供 trial / book 命令
                // v17：RoadArchitect 接入状态 / 重建（RA 不在时只报状态，不报错）
                .then(Commands.literal("road").requires(source -> source.hasPermission(2))
                        .executes(context -> roadStatus(context.getSource()))
                        .then(Commands.literal("rebuild").executes(context -> roadRebuild(context.getSource())))
                        .then(Commands.literal("nodes").executes(context -> roadNodes(context.getSource())))
                        .then(Commands.literal("fallback").executes(context -> roadFallback(context.getSource())))
                        .then(Commands.literal("repave").executes(context -> roadRepave(context.getSource())))
                        .then(Commands.literal("orphans").executes(context -> roadOrphans(context.getSource()))))
                .then(Commands.literal("gates").requires(source -> source.hasPermission(2))
                        .executes(context -> gates(context.getSource()))));
    }

    // ------------------------------------------------------------------ 身份

    /** 改一只 NPC 的一项数值，改完把面板重开一遍，方便接着点下一项。 */
    private static int tuneNpc(CommandSourceStack source, String uuid, String key, int delta) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("这条只有玩家能敲。"));
            return 0;
        }
        net.minecraft.world.entity.Mob mob =
                com.guoman.dimension.volumes.qixia.npc.QixiaNpcTuner.find(player, uuid);
        if (mob == null) {
            player.sendSystemMessage(Component.literal("找不到这只 NPC——它可能已经走远，或者被清掉了。")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        String result = com.guoman.dimension.volumes.qixia.npc.QixiaNpcTuner.tune(mob, key, delta);
        player.sendSystemMessage(Component.literal(result).withStyle(ChatFormatting.GOLD));
        com.guoman.dimension.volumes.qixia.npc.QixiaNpcTuner.openPanel(player, mob);
        return 1;
    }

    private static int choose(CommandSourceStack source, String raw) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家能选身份"));
            return 0;
        }
        // 与界面同一套裁决：弟子、恶贼两种走法都从这里进
        if (QixiaIdentity.byName(raw) == null && !QixiaIdentityService.BANDIT.equalsIgnoreCase(raw)) {
            source.sendFailure(Component.literal("没有这个身份：" + raw));
            return 0;
        }
        if (QixiaIdentityService.settled(player)) {
            source.sendFailure(Component.literal("你已经有身份。想换，先用洗心丹：/qixia shop buy xixin"));
            return 0;
        }
        QixiaIdentityService.choose(player, raw);
        source.sendSuccess(() -> Component.literal("立身已定。"), false);
        return 1;
    }

    private static int status(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        QixiaIdentity identity = QixiaPlayerData.identity(player);
        source.sendSuccess(() -> Component.literal("── 七侠次元 · 档案 ──").withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.literal("身份：" + (identity == null ? "未选择"
                : identity.cn() + "（" + identity.swordCn() + " · " + identity.element() + "）")), false);
        source.sendSuccess(() -> Component.literal("章节：" + QixiaPlayerData.chapterIndex(player) + "/8　称号："
                + (QixiaPlayerData.title(player).isEmpty() ? "无" : QixiaPlayerData.title(player))), false);
        source.sendSuccess(() -> Component.literal("声望：" + QixiaPlayerData.reputation(player) + "/"
                + QixiaReputation.MAX + "（" + QixiaReputation.level(player) + " 级）"), false);
        source.sendSuccess(() -> Component.literal("图鉴：" + QixiaPlayerData.tokenCount(player) + "/21　心印："
                + QixiaPlayerData.xinyinCount(player) + "/7"), false);
        var current=com.guoman.dimension.volumes.qixia.wuyi.Manual.current(player);
        long count=com.guoman.dimension.volumes.qixia.wuyi.Art.ALL.stream()
                .filter(a->com.guoman.dimension.volumes.qixia.wuyi.Manual.knows(player,a.id())).count();
        source.sendSuccess(() -> Component.literal("试剑胜场 "+QixiaTrial.beatenCount(player)+"/7  习得 "+count+
                " 门  "+(current==null?"尚未选招":current.name()+" · 冷却 "+current.left(player)+" 刻")),false);
        return 1;
    }

    private static int chapter(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        QixiaChapterSystem.print(player);
        return 1;
    }

    // ------------------------------------------------------------------ 图鉴

    private static int codex(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        QixiaCodex.print(player);
        com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryMenu.open(player);
        return 1;
    }

    private static int redeem(CommandSourceStack source, String tokenId) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        String result = QixiaCodex.redeem(player, tokenId, 3);
        source.sendSuccess(() -> Component.literal(result), false);
        return result.startsWith("✔") ? 1 : 0;
    }

    // ------------------------------------------------------------------ 声望商店

    private static int shop(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        int level = QixiaReputation.level(player);
        QixiaNotice.push(player, Component.literal("── 声望商店（" + level + " 级 · 声望 "
                + QixiaPlayerData.reputation(player) + "）──").withStyle(ChatFormatting.GOLD));
        QixiaNotice.push(player, Component.literal("洗心丹　500 声望　/qixia shop buy xixin　清身份，声望图鉴留着"));
        QixiaNotice.push(player, Component.literal("悟道石　800 声望　/qixia shop buy wudao　"
                + (level >= QixiaReputation.SHOP_BASIC_LEVEL ? "可买" : "需 3 级")));
        QixiaNotice.push(player, Component.literal("伏击战利品　300 声望　/qixia shop buy relic　"
                + (level >= QixiaReputation.SHOP_ADVANCED_LEVEL ? "可买" : "需 7 级")));
        QixiaNotice.push(player, Component.literal("伏击战利品 3 个可换 1 件缺失信物：/qixia codex redeem <信物id>")
                .withStyle(ChatFormatting.DARK_GRAY));
        return 1;
    }

    private static int buy(CommandSourceStack source, String item) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        int level = QixiaReputation.level(player);
        switch (item) {
            case "xixin" -> {
                if (!spend(player, 500)) {
                    return 0;
                }
                give(player, QixiaItems.XIXIN_DAN.get());
                source.sendSuccess(() -> Component.literal("购入洗心丹"), false);
                return 1;
            }
            case "wudao" -> {
                if (level < QixiaReputation.SHOP_BASIC_LEVEL) {
                    source.sendFailure(Component.literal("声望 3 级才开放"));
                    return 0;
                }
                if (!spend(player, 800)) {
                    return 0;
                }
                give(player, QixiaItems.WUDAO_STONE.get());
                source.sendSuccess(() -> Component.literal("购入悟道石"), false);
                return 1;
            }
            case "relic" -> {
                if (level < QixiaReputation.SHOP_ADVANCED_LEVEL) {
                    source.sendFailure(Component.literal("声望 7 级才开放"));
                    return 0;
                }
                if (!spend(player, 300)) {
                    return 0;
                }
                give(player, QixiaItems.AMBUSH_RELIC.get());
                source.sendSuccess(() -> Component.literal("购入伏击战利品"), false);
                return 1;
            }
            default -> {
                source.sendFailure(Component.literal("只有 xixin / wudao / relic"));
                return 0;
            }
        }
    }

    private static boolean spend(ServerPlayer player, int cost) {
        if (QixiaPlayerData.reputation(player) < cost) {
            player.displayClientMessage(Component.literal("声望不够，差 " + cost).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        QixiaPlayerData.setReputation(player, QixiaPlayerData.reputation(player) - cost);
        return true;
    }

    private static void give(ServerPlayer player, net.minecraft.world.item.Item item) {
        ItemStack stack = new ItemStack(item);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    // ------------------------------------------------------------------ 终极 / 进出

    private static int ultimate(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        return QixiaUltimate.cast(player) ? 1 : 0;
    }

    private static int union(CommandSourceStack source, int count, String location) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !player.isCreative()) {
            source.sendFailure(Component.literal("合璧舞台控制只允许创造模式玩家使用。"));
            return 0;
        }
        boolean ok = QixiaUltimatePerformance.start(player, count, location, true);
        if (!ok) {
            source.sendFailure(Component.literal("合璧演出无法开始。"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已开始 " + count + " 剑合璧自由演示"), false);
        return 1;
    }

    private static int unionStop(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !player.isCreative()) {
            source.sendFailure(Component.literal("合璧舞台控制只允许创造模式玩家使用。"));
            return 0;
        }
        if(!QixiaUltimatePerformance.previewing(player)){
            source.sendFailure(Component.literal("当前没有进行中的自由演示。"));
            return 0;
        }
        QixiaUltimatePerformance.stopForCommand(player);
        source.sendSuccess(() -> Component.literal("已停止合璧演出"), false);
        return 1;
    }

    private static int enter(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        return QixiaDimension.enter(player) ? 1 : 0;
    }

    private static int leave(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        return QixiaDimension.leave(player) ? 1 : 0;
    }

    private static int umbrella(CommandSourceStack source) {
        ServerPlayer player=source.getPlayer();
        if(player==null)return 0;
        var level=source.getServer().getLevel(QixiaDimension.DIMENSION);
        if(level==null)return 0;
        if(!QixiaDimension.toUmbrella(player,level)){
            source.sendFailure(Component.literal("看台暂时无法落脚，请从玉蟾宫向东沿石路进入。"));
            return 0;
        }
        source.sendSuccess(()->Component.literal("右键钟加入伞坊之战，潜行右键钟观演。玉蟾宫在西侧。"),false);
        return 1;
    }

    /** 直达十里画廊起点；没在次元里的先送进去。 */
    private static int gallery(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家能进画廊"));
            return 0;
        }
        var level = player.getServer().getLevel(QixiaDimension.DIMENSION);
        if (level == null) {
            source.sendFailure(Component.literal("次元未加载"));
            return 0;
        }
        var pos=QixiaScenery.plazaOf(ShiliGalleryRuntime.ENTRANCE);
        if(!QixiaDimension.teleportToAnchor(player,level,pos,QixiaPlayerData.identity(player)))return 0;
        source.sendSuccess(() -> Component.literal(
                "十里画廊：全长 " + ShiliGalleryRuntime.LENGTH + " 格，从门前沿石路向东进入长廊")
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        return 1;
    }

    // ------------------------------------------------------------------ 同心环 · 引导

    /** /qixia faction：阵营规则表摊在聊天框里，一眼看出谁跟谁打。 */
    private static int faction(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("─ 阵营规则 ─").withStyle(ChatFormatting.GOLD), false);
        for (String line : com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules.describe()) {
            source.sendSuccess(() -> Component.literal("  " + line).withStyle(ChatFormatting.GRAY), false);
        }
        source.sendSuccess(() -> Component.literal(
                "  改法：数据包 data/<命名空间>/qixia_factions/*.json，/reload 生效（内置表永远兜底）")
                .withStyle(ChatFormatting.DARK_GRAY), false);
        return 1;
    }

    /** /qixia map：五环地图摊在聊天框里，带方位、距离、已踏足与解锁状态。 */
    private static int map(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家能看地图"));
            return 0;
        }
        QixiaRingGuide.printMap(player);
        return 1;
    }

    /** /qixia ring：我在哪一环、本环有哪些地标。 */
    private static int ring(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        QixiaRingGuide.printHere(player);
        return 1;
    }

    /** /qixia atlas：直接翻开山河图（物品丢失或不合手时的兜底入口）。 */
    private static int atlas(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家能翻开山河图"));
            return 0;
        }
        QixiaAtlasMenu.open(player);
        return 1;
    }

    /** /qixia gates：管理员重铺四道雾障的环门（改半径后不用重建存档）。 */
    private static int gates(CommandSourceStack source) {
        var server = source.getServer();
        var level = server.getLevel(QixiaDimension.DIMENSION);
        if (level == null) {
            source.sendFailure(Component.literal("次元未加载"));
            return 0;
        }
        QixiaRingGuide.buildGates(level);
        source.sendSuccess(() -> Component.literal("环门重铺了：3 道雾障，每道 4 座"), true);
        return 1;
    }

    // ------------------------------------------------------------------ 管理员

    private static int adminReset(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        QixiaPlayerData.clearIdentity(player);
        source.sendSuccess(() -> Component.literal("身份和专属进度清了，声望图鉴留着"), true);
        return 1;
    }

    private static int adminBoss(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !(player.level() instanceof net.minecraft.server.level.ServerLevel level)) {
            return 0;
        }
        HeartTigerSystem.summon(level, player);
        return 1;
    }

    private static int adminAmbush(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !(player.level() instanceof net.minecraft.server.level.ServerLevel level)) {
            return 0;
        }
        QixiaFoeSystem.ambush(level, player, 3);
        return 1;
    }

    /** /qixia foe [id]：把一只妖物放到玩家正前方四格，认脸用。 */
    private static int adminFoe(CommandSourceStack source, String raw) {
        return adminFoe(source, raw, null);
    }

    /** /qixia foe <id> <grade>：指定资质档放一只，验数值与名牌。 */
    private static int adminFoe(CommandSourceStack source, String raw, String gradeRaw) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !(player.level() instanceof net.minecraft.server.level.ServerLevel level)) {
            return 0;
        }
        QixiaFoeVariant variant = QixiaFoeVariant.byId(raw);
        if (variant == null) {
            source.sendFailure(Component.literal("没有这只妖物：" + raw));
            return 0;
        }
        com.guoman.dimension.volumes.qixia.boss.QixiaFoeGrade grade = null;
        if (gradeRaw != null) {
            for (com.guoman.dimension.volumes.qixia.boss.QixiaFoeGrade g
                    : com.guoman.dimension.volumes.qixia.boss.QixiaFoeGrade.values()) {
                if (g.id().equalsIgnoreCase(gradeRaw) || g.cn().equals(gradeRaw)) {
                    grade = g;
                    break;
                }
            }
            if (grade == null) {
                source.sendFailure(Component.literal("没有这一档资质：" + gradeRaw));
                return 0;
            }
        }
        net.minecraft.world.phys.Vec3 at = player.position().add(player.getLookAngle().scale(4.0));
        QixiaFoeEntity foe = QixiaFoeSystem.spawnFor(level, variant, at, player);
        if (foe == null) {
            source.sendFailure(Component.literal("放不出来，换个地儿试试"));
            return 0;
        }
        if (grade != null) {
            grade.apply(foe);
        }
        com.guoman.dimension.volumes.qixia.boss.QixiaFoeGrade now =
                com.guoman.dimension.volumes.qixia.boss.QixiaFoeGrade.of(foe);
        source.sendSuccess(() -> Component.literal("放出来了：" + variant.cn() + "　" + now.describe()), false);
        return 1;
    }

    /** /qixia raid：立刻叫猪无戒带随从来一趟（不看村子与冷却）。 */
    private static int adminRaid(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !(player.level() instanceof net.minecraft.server.level.ServerLevel level)) {
            return 0;
        }
        QixiaFoeEntity boss = QixiaRaidSystem.spawn(level, player);
        if (boss == null) {
            source.sendFailure(Component.literal("这一趟没落脚的地方，挪两步再试"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("猪无戒带着随从到了（" + boss.grade().cn() + "）"), false);
        return 1;
    }

    /** /qixia hu：立刻让黑小虎带影卫压上来。 */
    private static int adminHuRaid(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !(player.level() instanceof net.minecraft.server.level.ServerLevel level)) {
            return 0;
        }
        if (!com.guoman.dimension.volumes.qixia.boss.QixiaBossRaids.force(level, player)) {
            source.sendFailure(Component.literal("这一趟没堵上，挪两步再试"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("黑小虎带着影卫压上来了"), false);
        return 1;
    }

    /** /qixia grades：七档资质表，给策划抄数值用。 */
    private static int adminGrades(CommandSourceStack source) {
        for (com.guoman.dimension.volumes.qixia.boss.QixiaFoeGrade grade
                : com.guoman.dimension.volumes.qixia.boss.QixiaFoeGrade.values()) {
            source.sendSuccess(() -> Component.literal("· " + grade.describe()), false);
        }
        return com.guoman.dimension.volumes.qixia.boss.QixiaFoeGrade.values().length;
    }

    /** /qixia cast [id]：把一位配角放到玩家正前方四格，认脸与验作息用。 */
    private static int adminCast(CommandSourceStack source, String raw) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        com.guoman.dimension.volumes.qixia.cast.QixiaCastRole role =
                com.guoman.dimension.volumes.qixia.cast.QixiaCastRole.byId(raw);
        if (role == null) {
            source.sendFailure(Component.literal("名录里没有这位：" + raw));
            return 0;
        }
        com.guoman.dimension.volumes.qixia.cast.QixiaCastEntity cast =
                com.guoman.dimension.volumes.qixia.cast.QixiaCastSystem.spawnInFront(player, role);
        if (cast == null) {
            source.sendFailure(Component.literal("放不出来，换个地儿试试"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("放出来了：" + role.cn() + "（作息 "
                + role.duty() + "，值守半径 " + role.postRadius() + "）"), false);
        return 1;
    }

    // ------------------------------------------------------------------ 特效（fx 包）

    /** /qixia vfx <wave|ring|gather|cone>：现场看三种"会生长"的特效，验手感用。 */
    private static int vfx(CommandSourceStack source, String kind) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !(player.level() instanceof net.minecraft.server.level.ServerLevel level)) {
            return 0;
        }
        net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
        net.minecraft.world.phys.Vec3 look = player.getLookAngle();
        int color = com.guoman.dimension.volumes.qixia.QixiaIdentity.HONGMAO.color();
        switch (kind.toLowerCase(java.util.Locale.ROOT)) {
            case "wave" -> com.guoman.dimension.volumes.qixia.fx.QixiaWave.groundRing(
                    level, player.position(), color, 8.0D, 22, 0.9F);
            case "ring" -> com.guoman.dimension.volumes.qixia.fx.QixiaWave.verticalRing(
                    level, eye.add(look.scale(2.0D)), 0x66CCFF, 5.0D, 18, 1.0F);
            case "gather" -> com.guoman.dimension.volumes.qixia.fx.QixiaWave.gather(
                    level, eye.add(look.scale(2.5D)), 0xFFD966, 4.0D, 26, 0.9F);
            case "cone" -> com.guoman.dimension.volumes.qixia.fx.QixiaWave.cone(
                    level, eye, look, 0xFFAA33, 6.0D, 20, 1.0F);
            default -> {
                source.sendFailure(Component.literal("没有这种特效：" + kind));
                return 0;
            }
        }
        source.sendSuccess(() -> Component.literal("放了：" + kind
                + "（客户端绘制）"), false);
        return 1;
    }

    // ------------------------------------------------------------------ 女仆（maid 包）
    /** /qixia maid [形态]：在面前摆一位女仆并认主，验脸与验跟随用。 */
    private static int adminMaid(CommandSourceStack source, String raw) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        com.guoman.dimension.volumes.qixia.maid.QixiaMaidModels model =
                com.guoman.dimension.volumes.qixia.maid.QixiaMaidModels.byRig(raw);
        if (model == null) {
            source.sendFailure(Component.literal("没有这套形态：" + raw));
            return 0;
        }
        var maid =
                com.guoman.dimension.volumes.qixia.maid.QixiaMaidSystem.spawnInFront(player, model);
        if (maid == null) {
            source.sendFailure(Component.literal("放不出来，换个地儿试试"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已结伴 · " + model.cn() + "，空手右键打开女仆面板"), false);
        return 1;
    }

    // ------------------------------------------------------------------ 招式谱（combat 包）
    /** /qixia art：把 91 条招式的 id 摊开，每行 6 条，方便复制去试。 */
    private static int artList(CommandSourceStack source) {
        List<String> ids = com.guoman.dimension.volumes.qixia.combat.QixiaArtBook.ids();
        source.sendSuccess(() -> Component.literal("§d招式谱 " + ids.size() + " 条（/qixia art <id> [蓄力0~1]）"), false);
        StringBuilder line = new StringBuilder("§7");
        for (int i = 0; i < ids.size(); i++) {
            line.append(ids.get(i)).append("  ");
            if ((i + 1) % 6 == 0) {
                String text = line.toString();
                source.sendSuccess(() -> Component.literal(text), false);
                line.setLength(0);
                line.append("§7");
            }
        }
        if (line.length() > 2) {
            String text = line.toString();
            source.sendSuccess(() -> Component.literal(text), false);
        }
        return 1;
    }

    /** /qixia art <id> [0~1]：真放一招，门槛/冷却/真气全走正式流程。 */
    private static int artCast(CommandSourceStack source, String id, float charge) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家能施招"));
            return 0;
        }
        boolean ok = com.guoman.dimension.volumes.qixia.combat.QixiaArtCast.cast(player, id, charge);
        if (!ok) {
            return 0;
        }
        var def = com.guoman.dimension.volumes.qixia.combat.QixiaArtBook.get(id);
        String name = def == null ? id : def.name();
        source.sendSuccess(() -> Component.literal("§a已施放：" + name), false);
        return 1;
    }

    // ------------------------------------------------------------------ 路网（RoadArchitect）

    /** /qixia road：RA 接没接上、设计拓扑多大、RA 图里登记了多少。 */
    private static int roadStatus(CommandSourceStack source) {
        net.minecraft.server.level.ServerLevel level =
                source.getServer().getLevel(QixiaDimension.DIMENSION);
        source.sendSuccess(() -> Component.literal(
                com.guoman.dimension.volumes.qixia.road.QixiaRaLink.status(level)), false);
        return 1;
    }

    /** /qixia road rebuild：清掉我方节点重登记一遍，并让 RA 重算折线。 */
    private static int roadRebuild(CommandSourceStack source) {
        net.minecraft.server.level.ServerLevel level =
                source.getServer().getLevel(QixiaDimension.DIMENSION);
        if (level == null) {
            source.sendFailure(Component.literal("七侠次元没加载，先 `/qixia enter` 进去一次"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(
                com.guoman.dimension.volumes.qixia.road.QixiaRaLink.rebuild(level)), true);
        return 1;
    }

    /** /qixia road nodes：把 RA 图里我方的节点逐条列出来（查坐标用）。 */
    private static int roadNodes(CommandSourceStack source) {
        net.minecraft.server.level.ServerLevel level =
                source.getServer().getLevel(QixiaDimension.DIMENSION);
        java.util.List<String> nodes = level == null ? java.util.List.of()
                : com.guoman.dimension.volumes.qixia.road.QixiaRaLink.describe(level);
        if (nodes.isEmpty()) {
            source.sendSuccess(() -> Component.literal("[七侠] RA 图里暂时没有我方节点"), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("[七侠] RA 图里的我方节点（" + nodes.size() + " 个）"),
                false);
        for (String node : nodes) {
            source.sendSuccess(() -> Component.literal("  " + node), false);
        }
        return 1;
    }

    /** /qixia road fallback：RA 的路没铺出来时，把整张网交回包内自绘。 */
    private static int roadFallback(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(
                com.guoman.dimension.volumes.qixia.road.QixiaRaLink.handBackAll()), true);
        return 1;
    }

    /** /qixia road repave：就地让 RA 把身边半径 32 里还没铺的段补铺一遍。 */
    private static int roadRepave(CommandSourceStack source) {
        net.minecraft.server.level.ServerLevel level = source.getLevel();
        int paved = com.guoman.dimension.volumes.qixia.road.QixiaRaLink.repave(level, 32);
        source.sendSuccess(() -> Component.literal("[七侠] RA 补铺了 " + paved + " 个区块的路面"), true);
        return 1;
    }

    /** /qixia road orphans：设计拓扑里没被点到名的场景（有漏接就该补表）。 */
    private static int roadOrphans(CommandSourceStack source) {
        java.util.List<String> orphans =
                com.guoman.dimension.volumes.qixia.road.QixiaRaLink.orphans();
        if (orphans.isEmpty()) {
            source.sendSuccess(() -> Component.literal("[七侠] 37 座场景全部在设计拓扑里"), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("[七侠] 没连进设计拓扑的场景：" + orphans.size() + " 座"),
                false);
        for (String path : orphans) {
            source.sendSuccess(() -> Component.literal("  " + path
                    + "（" + QixiaScenery.titleOf(path) + "）"), false);
        }
        return 1;
    }
}
