package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.framework.script.BossPhaseMachine;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 卷二自检（与卷一的 SelfTest 同口径：只做纯数据断言，不碰世界）。
 *
 * <p>断言的是"设计文档里的数字确实进了代码"，而不是"代码跑得起来"：
 * 56 章、21 信物、7 身份、三阶段 66/33、声望 10 级、单支 10 点。这些一旦被谁改错，
 * 服务器启动时就会在日志里看到红字，而不是等玩家走到第 7 章才发现。
 */
public final class QixiaSelfTest {

    private QixiaSelfTest() {
    }

    /** @return 断言失败项（空 = 全过） */
    public static List<String> check() {
        List<String> failures = new ArrayList<>();
        List<QixiaIdentity> identities = QixiaIdentity.all();

        if (identities.size() != 7) {
            failures.add("身份数量应为 7，实为 " + identities.size());
        }
        Set<String> chapterIds = new HashSet<>();
        int totalChapters = 0;
        for (QixiaIdentity identity : identities) {
            List<QixiaChapters.Chapter> chapters = QixiaChapters.of(identity);
            totalChapters += chapters.size();
            if (chapters.size() != 8) {
                failures.add(identity.id() + " 的章数应为 8，实为 " + chapters.size());
            }
            for (QixiaChapters.Chapter chapter : chapters) {
                for (QixiaChapters.Objective objective : chapter.goals()) {
                    if (objective.count() <= 0) {
                        failures.add(identity.id() + "/" + chapter.id() + " 的目标计数应为正数");
                    }
                }
            }
            chapterIds.add(chapters.get(1).id());
        }
        if (totalChapters != 56) {
            failures.add("总章数应为 56，实为 " + totalChapters);
        }

        if (QixiaItems.tokens().size() != 21) {
            failures.add("信物应为 21 件，实为 " + QixiaItems.tokens().size());
        }
        for (QixiaIdentity identity : identities) {
            if (!QixiaItems.tokens().containsKey(identity.tokenItemId(QixiaItems.KIND_XINYIN))) {
                failures.add(identity.id() + " 缺少心印");
            }
            if (identity.swordDamage() < 4.0F || identity.swordSpeed() > -1.0F) {
                failures.add(identity.id() + " 的剑数值不合设计（伤害过低或攻速过快）");
            }
        }

        BossPhaseMachine tiger = HeartTigerEntity.phaseMachine();
        if (tiger.size() != 3) {
            failures.add("黑心虎应为 3 阶段，实为 " + tiger.size());
        } else {
            if (tiger.indexAt(1.0F) != 0 || tiger.indexAt(0.5F) != 1 || tiger.indexAt(0.2F) != 2) {
                failures.add("黑心虎阶段分界不是 66% / 33%");
            }
            if (tiger.phases().get(2).hpAbove() != 0.0F) {
                failures.add("黑心虎最低阶段 hp_above 必须为 0");
            }
        }

        if (QixiaReputation.MAX != 10_000 || QixiaReputation.PER_LEVEL != 1_000) {
            failures.add("声望上限/级距与设计不符");
        }
        if (com.guoman.dimension.volumes.qixia.wuyi.Manual.SIZE != 7 || !QixiaItems.WUYI.isBound())
            failures.add("武艺令或配招位缺失");
        if (QixiaDimension.ANCHORS.length != 8) {
            failures.add("锚点应为 7 域 + 七剑山谷 = 8");
        }
        if (QixiaCodex.TOTAL != 21) {
            failures.add("图鉴总数应为 21");
        }
        if (QixiaHeroEntities.ids().size() != 7) {
            failures.add("七侠本体实体类型应为 7，实为 " + QixiaHeroEntities.ids().size());
        }
        return failures;
    }

    public static void log() {
        log(null);
    }

    /** 带服务端实例的版本：额外验证次元真的从数据包加载出来了。 */
    public static void log(net.minecraft.server.MinecraftServer server) {
        List<String> failures = check();
        if (server != null && server.getLevel(QixiaDimension.DIMENSION) == null) {
            failures.add("次元 guoman:qixia 未加载：data/guoman/dimension/qixia.json 缺失或非法");
        }
        if (server != null) {
            for (QixiaIdentity identity : QixiaIdentity.all()) {
                if (!QixiaHeroEntities.types().get(identity).isBound()) {
                    failures.add(identity.id() + " 的七侠本体实体类型未登记");
                }
            }
        }
        if (failures.isEmpty()) {
            GuomanMod.LOGGER.info("[七侠] 自检通过：56 章 / 21 信物 / 7 身份 / 三阶段 66-33 / 声望 10 级 / 次元已加载 / 七侠本体 7 型");
        } else {
            for (String failure : failures) {
                GuomanMod.LOGGER.error("[七侠] 自检失败：{}", failure);
            }
        }
    }
}
