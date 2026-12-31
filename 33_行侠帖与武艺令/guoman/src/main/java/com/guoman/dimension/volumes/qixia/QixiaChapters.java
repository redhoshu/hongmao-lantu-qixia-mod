package com.guoman.dimension.volumes.qixia;

import java.util.ArrayList;
import java.util.List;

/**
 * 七侠章节表（方案 6.1 的 5+3 矩阵，用编译期 Java 表而非 datapack）。
 *
 * <p>为什么不做 JSON：章节的推进每 20 tick 就要问一次"这一条满足了没"，
 * 和实体存活、背包、持久数据强耦合；放进 Java 表能直接调 {@link QixiaPlayerData}，
 * 出问题是在编译期而不是在别人的存档里刷红字。代价是策划改章节要重编译——
 * 本卷只有 56 条，改一次不过是 30 秒的事。
 *
 * <p>矩阵：<b>S1 破局之夜 → E1 身份起源 → S2 玉蟾七日 → S3 玉蟾比武 →
 * E2 身份试炼 → S4 江湖寻剑 → E3 身份心结 → S5 血月决战</b>。
 * 五人共享的 S 章只写一份，E 章按身份替换文本与目标点，8 章 × 7 人 = 56，但代码只有 11 份。
 */
public final class QixiaChapters {

    /** 特殊奖励标记：不发某一类信物，而是补一枚"还缺的心印"（七侠残影代授）。 */
    public static final String REWARD_XINYIN_ANY = "xinyin_any";

    /** 目标类型：击杀 / 信物 / 标记 / 到点。 */
    public enum Kind {
        FOE, TOKEN, FLAG, VISIT
    }

    /**
     * 一条目标。
     *
     * @param kind   判定方式
     * @param key    击杀=变体 id；信物=物品 id；标记=persistent flag；到点=锚点序号
     * @param count  需要次数（FLAG 类恒为 1）
     * @param desc   给玩家看的一句话
     */
    public record Objective(Kind kind, String key, int count, String desc) {

        public static Objective foe(String variant, int count, String desc) {
            return new Objective(Kind.FOE, variant, count, desc);
        }

        public static Objective token(String tokenId, String desc) {
            return new Objective(Kind.TOKEN, tokenId, 1, desc);
        }

        public static Objective flag(String flagKey, String desc) {
            return new Objective(Kind.FLAG, flagKey, 1, desc);
        }

        public static Objective visit(int anchorIndex, String desc) {
            return new Objective(Kind.VISIT, String.valueOf(anchorIndex), 1, desc);
        }
    }

    /**
     * 一章。
     *
     * @param id      S1/E1 这类编号，进持久数据与日志
     * @param title   章名
     * @param brief   开场旁白（进聊天栏，最多两三行）
     * @param goals   完成条件
     * @param reward  结算信物类别（null = 不给信物）
     */
    public record Chapter(String id, String title, String brief, List<Objective> goals, String reward) {
    }

    private QixiaChapters() {
    }

    /** 某身份的八章。E 章的目标点与文案按身份替换，其余五章共用。 */
    public static List<Chapter> of(QixiaIdentity identity) {
        List<Chapter> list = new ArrayList<>(8);
        list.add(sharedS1());
        list.add(e1(identity));
        list.add(sharedS2());
        list.add(sharedS3());
        list.add(e2(identity));
        list.add(sharedS4());
        list.add(e3(identity));
        list.add(sharedS5());
        return List.copyOf(list);
    }

    // ------------------------------------------------------------------ 共享章

    private static Chapter sharedS1() {
        return new Chapter("S1", "破局之夜",
                "魔教夜袭，火光映红了火枫林。世人都以为白猫已殒，虹猫正护着麒麟逃离重围。",
                List.of(
                        Objective.foe("lou_luo", 6, "击退 6 名魔教喽啰"),
                        Objective.visit(0, "前往火枫林猫家庄，寻访虹猫"),
                        Objective.flag(QixiaMeetings.INTRO, "把家书交给虹猫，或与侠客交谈")),
                REWARD_XINYIN_ANY);
    }

    private static Chapter sharedS2() {
        return new Chapter("S2", "玉蟾七日",
                "玉蟾宫被围七日。猪无戒在山下摆开聘礼，蓝兔的冰魄剑结了霜。",
                List.of(
                        Objective.foe("ying_wei", 5, "击退 5 名影卫"),
                        Objective.token("qixia_token_lantu_suishen", "取回蓝兔的随身玉铃")),
                REWARD_XINYIN_ANY);
    }

    private static Chapter sharedS3() {
        return new Chapter("S3", "玉蟾比武",
                "玉蟾宫前，猪无戒步步紧逼。替蓝兔解围，打退这门亲事。",
                List.of(
                        Objective.flag(QixiaPlayerData.ARENA_WIN, "在玉蟾宫附近击败猪无戒")),
                QixiaItems.KIND_XINYIN);
    }

    private static Chapter sharedS4() {
        return new Chapter("S4", "江湖寻剑",
                "七剑散落江湖，每一把都压着一段旧账。",
                List.of(
                        Objective.foe("niu_xuanfeng", 1, "击败牛旋风"),
                        Objective.token("qixia_token_daben_canpian", "取回奔雷剑残片")),
                REWARD_XINYIN_ANY);
    }

    private static Chapter sharedS5() {
        return new Chapter("S5", "血月决战",
                "七剑齐聚，前往黑虎崖。护下麒麟，阻止黑心虎。",
                List.of(
                        Objective.flag("qixia:tiger_down", "击败三阶段黑心虎")),
                null);
    }

    // ------------------------------------------------------------------ 身份专属章

    private static Chapter e1(QixiaIdentity identity) {
        return new Chapter("E1", "身份起源·" + identity.cn(),
                originBrief(identity),
                List.of(
                        Objective.visit(identity.anchorIndex(), "回到" + anchorName(identity)),
                        Objective.token(identity.tokenItemId(QixiaItems.KIND_SUISHEN),
                                "找回自己的随身物（" + identity.cn() + "）")),
                REWARD_XINYIN_ANY);
    }

    private static Chapter e2(QixiaIdentity identity) {
        return new Chapter("E2", "身份试炼·" + identity.swordCn(),
                "影卫从" + anchorName(identity) + "一路退到沼泽地。循着脚印追过去，黑小虎已在雾里等你。",
                List.of(
                        Objective.foe("ying_wei", 4, "在试炼中击退 4 名影卫"),
                        Objective.foe("hei_xiaohu", 1, "击败黑小虎的投影")),
                REWARD_XINYIN_ANY);
    }

    private static Chapter e3(QixiaIdentity identity) {
        return new Chapter("E3", "身份心结·" + identity.cn(),
                mindBrief(identity),
                List.of(
                        Objective.token(identity.tokenItemId(QixiaItems.KIND_XINYIN),
                                "直面心结，取回本命心印"),
                        Objective.foe("lou_luo", 8, "护住身边的人（击退 8 名喽啰）")),
                REWARD_XINYIN_ANY);
    }

    private static String originBrief(QixiaIdentity identity) {
        return switch (identity) {
            case HONGMAO -> "火枫林的叶子落了一地。父亲的白披风还挂在树上，风一吹，像有人在招手。";
            case LANTU -> "玉蟾宫的雪停了。宫门下压着七日的婚书，冰魄剑在鞘里轻轻响。";
            case SHALI -> "紫云渡的水是紫的。莎丽把断了的剑穗接好，说：「这次不躲了。」";
            case DABEN -> "奔雷谷的雷声比往年低。大奔把水火棍插进土里：「谁动我兄弟，我劈谁。」";
            case TIAOTIAO -> "青光林的雾里有人笑。跳跳把猴尾一甩：「偷东西我在行，偷心就算了。」";
            case DOUDOU -> "雨花药谷的药草全开了。逗逗背起药箱：「救人和打架，我今天都干。」";
            case DADA -> "旋风山庄的旗子换了三面。达达摸着熊猫眼圈：「慢一点，也能到。」";
        };
    }

    private static String mindBrief(QixiaIdentity identity) {
        return switch (identity) {
            case HONGMAO -> "心结里，父亲又问了一遍：「你为什么要拔剑？」";
            case LANTU -> "心结里，玉蟾宫的火烧了七天七夜，她在火里听见自己的名字。";
            case SHALI -> "心结里，那根断掉的剑穗怎么也接不上——直到她不再用力。";
            case DABEN -> "心结里，雷声停了。他第一次听见自己心跳的声音。";
            case TIAOTIAO -> "心结里，他偷过的每一样东西都回来了，唯独少了一样。";
            case DOUDOU -> "心结里，药箱空了。他蹲下来，开始用双手止血。";
            case DADA -> "心结里，他走得很慢，但每一步都踩在实处。";
        };
    }

    public static String anchorName(QixiaIdentity identity) {
        return switch (identity) {
            case HONGMAO -> "火枫林";
            case LANTU -> "玉蟾宫";
            case SHALI -> "紫云渡";
            case DABEN -> "奔雷谷";
            case TIAOTIAO -> "青光林";
            case DOUDOU -> "雨花药谷";
            case DADA -> "旋风山庄";
        };
    }

    /** 目标当前值（FOE 走持久计数，TOKEN 走图鉴，FLAG 走标记，VISIT 走最近到点记录）。 */
    public static int progress(net.minecraft.server.level.ServerPlayer player, String chapterId,
                               int index, Objective objective) {
        return switch (objective.kind()) {
            case FOE -> QixiaPlayerData.objective(player, chapterId, index);
            case TOKEN -> QixiaPlayerData.hasToken(player, objective.key()) ? 1 : 0;
            case FLAG -> QixiaPlayerData.flag(player, objective.key()) ? 1 : 0;
            case VISIT -> QixiaPlayerData.objective(player, chapterId, index);
        };
    }
}

