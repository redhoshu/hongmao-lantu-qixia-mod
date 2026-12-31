package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntities;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntities;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeEntity;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import com.guoman.dimension.volumes.qixia.mount.QixiaQilinEntity;
import com.guoman.dimension.volumes.qixia.mount.QixiaQilinSystem;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 卷二《虹猫蓝兔七侠传·次元冒险》的装配点。
 *
 * <p>这里只做四件事：登记内容、挂事件、把 tick 分发给四个系统、打一行启动日志。
 * 玩法数值一律不在本类出现——章节在 {@link QixiaChapters}、声望在 {@link QixiaReputation}、
 * 师承在 wuyi，Boss 在 boss 包里。
 */
public final class QixiaVolume {

    public static final String VOLUME_ID = "qixia";

    private QixiaVolume() {
    }

    public static void register(IEventBus modEventBus) {
        // 静态登记：物品/方块/实体
        // v10.3 锻造链要在 QixiaItems 之前登记：创造栏的 displayItems 会直接引用它们的 Deferred 持有者
        com.guoman.dimension.volumes.qixia.prologue.EndVisitor.init();
        PaperParasol.init(); ParasolFlight.init();
        QixiaForgeParts.init();
        QixiaForgeBlock.init();
        // v14.0 丹药与炼丹炉：物品要在 QixiaItems 之前登记（创造栏会引用它们的持有者）
        QixiaPills.init();
        QixiaDanFang.init();
        QixiaAlchemyFurnace.init();
        QixiaItems.init();
        QixiaAtlasMenu.init();
        QixiaForgeMenu.init();
        QixiaDanMenu.init();
        QixiaAltarMenu.init();
        QixiaPanelMenu.init();
        // v16.49：练功木桩面板
        QixiaDummyMenu.init();
        QixiaBlocks.init();
        // v11.0 酒坊与铭剑台：站台方块 + 两个菜单 + 铭石物品表
        QixiaWines.init();
        QixiaVatBlock.init();
        QixiaBrewKeg.init();
        // v16.29：八味酒注册成真流体 + 木碗玻璃瓶 + 蒸馏塔（塔要在创造栏之前登记）
        QixiaWineFluids.init();
        QixiaWineVessels.init();
        Showpiece.init();
        // v16.50：从角色模型里拆出来的三件（奔雷棍 / 魔教旗）
        QixiaFoeGear.init();
        // v16.51：兵器七档（八剑 + 棍 + 葫芦，共 69 件）
        QixiaWeaponGrades.init();
        QixiaStillBlock.init();
        QixiaTankTag.init();
        QixiaInscribes.init();
        // v16.41：招式谱提前读一次——兵器口径要在启动日志里就能验收，而不是等玩家放第一招
        com.guoman.dimension.volumes.qixia.combat.QixiaArtBook.ensureLoaded();
        // v16.45：NPC 配装（谁拿什么、会哪一家、能放几式）一并打进启动日志
        com.guoman.dimension.GuomanMod.LOGGER.info("[七侠] NPC 配装：{}",
                com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout.audit());
        QixiaInscribeTable.init();
        QixiaBrewMenu.init();
        QixiaStillMenu.init();
        QixiaInscribeMenu.init();
        // v19：异兽录（生物图鉴）的菜单类型
        com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryMenu.init();
        QixiaGuide.init();
        QixiaSwordBolt.init();
        // v16.59：专兵的箭 / 雷 / 飞刀共用一个抛射物
        com.guoman.dimension.volumes.qixia.boss.QixiaFoeBolt.init();
        QixiaFoeEntities.init();
        HeartTigerEntities.init();
        QixiaQilinSystem.init();
        QixiaHeroEntities.init();
        // v16.19：练功木桩（打不坏的靶子，用来试招与看伤害数字）
        QixiaTrainingDummy.init();
        // v18：配角基座（brain 作息 + 数据驱动的骨骼名），名录见 QixiaCastRole
        com.guoman.dimension.volumes.qixia.cast.QixiaCastSystem.init(modEventBus);
        // TLM owns the entity, inventory, AI and menus. Register the recruitment item and skin pack.
        com.guoman.dimension.volumes.qixia.maid.QixiaMaidSystem.init(modEventBus);
        // v18.1：离间令运行时（Hostility Staff 移植，服务端每 tick 复述强制目标）
        com.guoman.dimension.volumes.qixia.incite.QixiaInciteSystem.init(modEventBus);
        com.guoman.dimension.volumes.qixia.npc.QixiaElder.init();
        com.guoman.dimension.volumes.qixia.npc.QixiaNpcEffects.init();
        com.guoman.dimension.volumes.qixia.mist.QixiaMistSystem.init();
        com.guoman.dimension.volumes.qixia.fx.QixiaParticles.init();
        // v17：RoadArchitect 接入——转发 feature（路网由外部 mod 铺，缺 RA 时自动退化成空壳）
        com.guoman.dimension.volumes.qixia.road.QixiaRaRoadFeatures.init(modEventBus);
        // v16.2：群系源包一层——每座建筑的核心圈用它自己的群系（暮色森林式"为建筑改造群系"）
        QixiaBiomeSource.register(modEventBus);

        modEventBus.addListener(QixiaVolume::onEntityAttributes);

        NeoForge.EVENT_BUS.addListener(QixiaVolume::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(QixiaVolume::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(QixiaVolume::afterDamage);
        NeoForge.EVENT_BUS.addListener(QixiaVolume::applySwordBonuses);
        NeoForge.EVENT_BUS.addListener(QixiaVolume::onDeath);
        NeoForge.EVENT_BUS.addListener(QixiaVolume::onLogin);
        NeoForge.EVENT_BUS.addListener(QixiaVolume::onClone);
        NeoForge.EVENT_BUS.addListener(QixiaVolume::onServerStarted);
        NeoForge.EVENT_BUS.addListener(QixiaVolume::onServerTick);
        // v16.5：路网改成"区块一加载就铺"，玩家走到哪、路就跟着哪出现
        NeoForge.EVENT_BUS.addListener(QixiaVolume::onChunkLoad);
        // v13.0：阵营规则表从数据包读，/reload 生效
        NeoForge.EVENT_BUS.addListener(QixiaVolume::onAddReloadListeners);

        // v16.7：七剑落地插土——踩上去不捡，得对着剑右键拔起来
        NeoForge.EVENT_BUS.addListener(QixiaSwordDrops::onJoin);
        NeoForge.EVENT_BUS.addListener(QixiaSwordDrops::onEntityTick);
        NeoForge.EVENT_BUS.addListener(QixiaSwordDrops::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(QixiaSwordDrops::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(QixiaSwordDrops::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(QixiaSwordDrops::onServerTick);

        GuomanMod.LOGGER.info("[国漫次元] 卷二《虹猫蓝兔七侠传·次元冒险》已挂载：7 身份 / 56 章 / 21 信物 / 三阶段黑心虎 / 七侠本体");
    }

    // ------------------------------------------------------------------ 属性

    private static void onEntityAttributes(EntityAttributeCreationEvent event) {
        for (QixiaFoeVariant variant : QixiaFoeVariant.values()) {
            event.put(QixiaFoeEntities.type(variant), QixiaFoeEntity.attributes(variant).build());
        }
        event.put(HeartTigerEntities.type(), HeartTigerEntity.attributes().build());
        event.put(QixiaQilinSystem.TYPE.get(), QixiaQilinEntity.attributes().build());
        event.put(com.guoman.dimension.volumes.qixia.npc.QixiaElder.TYPE.get(),
                com.guoman.dimension.volumes.qixia.npc.QixiaElder.attributes().build());
        for (QixiaIdentity identity : QixiaIdentity.values()) {
            event.put(com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities.type(identity),
                    com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity.attributes().build());
        }
        // v16.19：练功木桩的属性（血极厚、完全不吃击退）
        event.put(QixiaTrainingDummy.TYPE.get(), QixiaTrainingDummy.attributes().build());
    }

    // ------------------------------------------------------------------ tick

    private static void onAddReloadListeners(net.neoforged.neoforge.event.AddReloadListenerEvent event) {
        event.addListener(new com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules());
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // Only a deliberate mirror cast opens an overworld rift.
        QixiaAmbushSystem.tick(player);
        QixiaChapterSystem.tick(player);
        QixiaPassiveSystem.onTick(player);
        QixiaUltimate.tickCooldown(player);
        QixiaUltimate.tickPerformance(player);
        QixiaInscribes.tickPassive(player);
        // v8.0 同心环：近邻补场景 + 雾障门禁 + 下一目标提示
        if (player.level() instanceof net.minecraft.server.level.ServerLevel level
                && level.dimension().equals(QixiaDimension.DIMENSION)) {
            QixiaScenery.tickPlayer(level, player);
            QixiaRingGuide.tick(player);
            // v16.1 光幕：不再拽人，只在幕里禁交互（创造/旁观整类豁免）
            QixiaBarrier.tick(player);
            // v17：RA 在场时把 37 座建筑登记进它的路网图（一次即止，读的是我们自己的拓扑）
            com.guoman.dimension.volumes.qixia.road.QixiaRaLink.tick(level);
        }
    }

    /** 导出清单：与落位表同源（{@link QixiaScenery#boxes()}），改 SCALE 不需要维护第二份坐标。 */
    private static final QixiaScenery.Box[] DUMPS = QixiaScenery.boxes();

    // ------------------------------------------------------------------ 战斗事件

    /** One hit, one damage source. Guarded, missed and cancelled swings grant no passives. */
    private static void applySwordBonuses(LivingDamageEvent.Pre event) {
        if (event.getNewDamage()<=0 || !(event.getSource() instanceof EpicFightDamageSource)
                || !(event.getSource().getDirectEntity() instanceof ServerPlayer p)) return;
        var victim=event.getEntity();
        float bonus=QixiaInscribes.hitBonus(p,victim);
        if (QixiaPassiveSystem.backstab(p,victim)) bonus+=4;
        var parts=QixiaForgedSword.materialsOf(p.getMainHandItem());
        if(parts!=null)bonus+=QixiaForgedSword.boltFactorOf(parts[3]);
        if(bonus>0)event.setNewDamage(event.getNewDamage()+bonus);
    }

    private static void afterDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage()<=0) return;
        if (event.getSource() instanceof EpicFightDamageSource &&
                event.getSource().getDirectEntity() instanceof ServerPlayer p) {
            QixiaPassiveSystem.onAttack(p,event.getEntity());
            QixiaInscribes.onAttack(p,event.getEntity());
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            QixiaPassiveSystem.onHurt(player,event.getNewDamage());
            if (!event.getSource().is(net.minecraft.world.damagesource.DamageTypes.THORNS)
                    && event.getSource().getEntity() instanceof LivingEntity attacker) {
                QixiaInscribes.onHurt(player,attacker,event.getNewDamage());
            }
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player
                && event.getEntity() instanceof LivingEntity victim) {
            QixiaPassiveSystem.onKill(player, victim);
            QixiaInscribes.onKill(player, victim);
        }
    }

    // ------------------------------------------------------------------ 档案

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // v13.0：上次退出时若正御着剑，能力位不会被存盘，这里把状态与 mayfly 一起收干净
            QixiaSwordFlight.clear(player);
            if (QixiaPlayerData.identity(player) != null
                    && !QixiaPlayerData.flag(player, "qixia:welcomed")) {
                QixiaPlayerData.setFlag(player, "qixia:welcomed", true);
                QixiaNotice.push(player, net.minecraft.network.chat.Component.literal(
                        "── 虹猫蓝兔七侠传 · 次元冒险 ──").withStyle(net.minecraft.ChatFormatting.GOLD));
                QixiaNotice.push(player, net.minecraft.network.chat.Component.literal(
                        "手持同心镜右键开门，再用可回程。输入 /baimao 查询铸镜奇遇。").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }
    }

    /** 死亡重生复制 qixia:* 键：进度不因一次战死清零（声望商店的洗心丹才是重置入口）。 */
    static void onClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        Player respawned = event.getEntity();
        CompoundTag from = original.getPersistentData();
        CompoundTag to = respawned.getPersistentData();
        for (String key : from.getAllKeys()) {
            if (key.startsWith("qixia:") || switch (key) {
                case "guoman:return_dim", "guoman:return_x", "guoman:return_y", "guoman:return_z" -> true;
                default -> false;
            }) {
                to.put(key, from.get(key).copy());
            }
        }
        if (respawned instanceof ServerPlayer player) {
            // 重生会把这些键原样抄过来，但"正在御剑"这件事不能跟着复活——能力位没人给
            QixiaSwordFlight.clear(player);
        }
    }

    // ------------------------------------------------------------------ 命令

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        QixiaCommands.register(event.getDispatcher());
    }

    private static void onServerStarted(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        roadPass=0;
        probeOnce=true;
        QixiaScenery.resetSession();
        QixiaTerrainBlend.resetSession();
        QixiaSelfTest.log(event.getServer());
        QixiaScenery.selftest(event.getServer());
        QixiaRingGuide.onServerStarted(event.getServer());
        com.guoman.dimension.volumes.qixia.road.QixiaRaLink.onServerStarted(event.getServer());
        // v16.7：剑落地插土 —— 踩上去捡不走 / 对着剑右键才拔得起来
        QixiaSwordDropProbe.start(event.getServer());
        if ("1".equals(System.getenv("GUOMAN_SCENERY_TEST"))) {
            QixiaScenery.worldTest(event.getServer());
            var level = event.getServer().getLevel(QixiaDimension.DIMENSION);
            if (level != null) {
                GuomanMod.LOGGER.info(ShiliGalleryRuntime.selfTest(level));
                GuomanMod.LOGGER.info(ShiliGalleryRuntime.export(level,
                        ShiliGalleryRuntime.X_MIN, ShiliGalleryRuntime.X_MIN + 48));
                // 楼阁 / 灯塔 / 瀑布 / 索桥都落在 960 的倍数附近，另铺一段并对图
                ShiliGalleryRuntime.forceBuild(level, ShiliGalleryRuntime.X_MIN+464, ShiliGalleryRuntime.X_MIN+528);
                GuomanMod.LOGGER.info(ShiliGalleryRuntime.export2(level, ShiliGalleryRuntime.X_MIN+464, ShiliGalleryRuntime.X_MIN+528));
                // 东段三层重檐大殿（m=600）单独铺一段对图
                ShiliGalleryRuntime.forceBuild(level, ShiliGalleryRuntime.X_MIN+584, ShiliGalleryRuntime.X_MIN+648);
                GuomanMod.LOGGER.info(ShiliGalleryRuntime.export2(level, ShiliGalleryRuntime.X_MIN+584, ShiliGalleryRuntime.X_MIN+648));
                // 落成后的真实方块导出。v10：窗口改取实际落点（见 dumpScene），
                // 原来是 v8 同心环写死坐标，落点跟着地形走之后就整体错位了。
                for (QixiaScenery.Box spec : DUMPS) {
                    GuomanMod.LOGGER.info(QixiaScenery.dumpScene(level, spec.path(),
                            spec.path() + "_export.txt"));
                }
                // v10：挑战/入驻/技能书这条链的硬检查（席位站不站得住、21 本书齐不齐）
                GuomanMod.LOGGER.info(QixiaTrial.selfTest(level));
                // v10.3：锻造链（材料几档、四件部件、台子与锤、样剑数值）
                GuomanMod.LOGGER.info("[七侠] " + QixiaForgeParts.selfTest());
                // v12.1：十颗刷怪蛋（物品 / 模型 / 贴图 三样齐不齐）
                GuomanMod.LOGGER.info(QixiaItems.eggSelfTest());
            }
        }
    }

    /** 七侠维度里某个区块一加载，就把落在它里面的路面铺好。 */
    private static void onChunkLoad(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)) {
            return;
        }
        if (!level.dimension().equals(QixiaDimension.DIMENSION)) {
            return;
        }
        if (!(event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk)) {
            return;
        }
        // 注意：这个事件在区块生成线程上发，不能在这里碰别的方块（会死锁），只登记，主线程再铺
        QixiaRoads.onChunkLoad(chunk);
    }

    /** 十里画廊的区块级铺设：玩家走到哪，就把身边那几个区块按公式长出来。 */
    private static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server == null) {
            return;
        }
        // v16.7：剑落地自检（只在 GUOMAN_SWORD_DROP_TEST=1 的时候动）
        QixiaSwordDropProbe.tick(server);
        var level = server.getLevel(QixiaDimension.DIMENSION);
        if (level != null) {
            // v16.5：区块驱动自铺的硬检查（第一次 tick 跑一次；ServerStarted 那会儿这维度还没建好）
            if (probeOnce && "1".equals(System.getenv("GUOMAN_ROAD_PROBE"))) {
                probeOnce = false;
                GuomanMod.LOGGER.info(QixiaRoads.probeChunkPaint(level));
            }
            ShiliGalleryRuntime.tick(level);
            // v16.5：区块一加载就把路铺进那个区块（主线程，每 tick 4 个区块）
            QixiaRoads.drain(level, 4);
            QixiaScenery.tick(level);
            QixiaTerrainBlend.tick(level);
            // v16.2 场地台地：裙边缓坡逐 tick 铺
            QixiaSiteShelf.tick(level);
            // v16.3 路网：包内自己铺（不再让 RA 抢走），每 tick 6 段；自检模式下铺完再回读 + 落地统计 + 走廊导出
            // v16.3 路网：包内自铺，两遍。第一遍让玩家走近就有路；场地裙边全部铺完后再整网重铺一遍，
            // 把被坡面盖住的、被上方方块压成泥土的路面重新铺回来（dirt_path 顶上压方块会变 dirt）。
            boolean selfCheck = "1".equals(System.getenv("GUOMAN_SCENERY_TEST"));
            // v16.5：正常游玩不再整网硬铺（那会把 3300 格圈里所有区块强行生成，玩家根本等不到）。
            // 整网铺只在自检里跑，用来出统计；真实体验走 {@link QixiaRoads#paintChunk} 的区块驱动。
            if (!selfCheck) {
                return;
            }
            switch (roadPass) {
                case 0 -> {
                    if (QixiaRoads.step(level, 6) == 0) {
                        GuomanMod.LOGGER.info("[七侠] 路网第一遍：{} 段 / {} 个路面方块",
                                QixiaRoads.totalSegments(), QixiaRoads.placed());
                        QixiaRoads.reset();
                        roadPass = 1;
                    }
                }
                case 1 -> {
                    if (QixiaSiteShelf.pending(level) == 0) {
                        roadPass = 2;
                    }
                }
                case 2 -> {
                    if (QixiaRoads.step(level, 6) == 0) {
                        GuomanMod.LOGGER.info("[七侠] 路网第二遍（裙边铺完后重铺）：{} 个路面方块", QixiaRoads.placed());
                        roadPass = 3;
                        if (selfCheck) {
                            GuomanMod.LOGGER.info(QixiaRoads.verifyReport());
                            GuomanMod.LOGGER.info(QixiaRoads.survey(level));
                            GuomanMod.LOGGER.info(QixiaRoads.connectivityReport());
                            GuomanMod.LOGGER.info(QixiaV16Probe.reportAll(level));
                        }
                    }
                }
                default -> {
                }
            }
        }
    }

    private static int roadPass;
    private static boolean probeOnce = true;
}




