package com.guoman.dimension.volumes.qixia.bestiary;

import com.guoman.dimension.volumes.qixia.QixiaIdentity;
import com.guoman.dimension.volumes.qixia.QixiaPlayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 异兽录总表。常驻地点与实际排班共用一份清单。
 *
 * <p>v16.60 起把"每一只能在册上出现的活物"都补齐了：五行旗兵、白衣兵、四类专兵、
 * 五位配角、玉蟾女仆。规矩很简单——蛋在创造栏里有一颗，这里就得有一页；
 * 反过来，册上有一页，玩家就一定能用某条路遇到（走位、刷怪、蛋或召唤）。
 *
 * <p>这份表是"唯一真值"：目录顺序、详情文字、立绘路径、收录键全部只在这里写一次。
 * 实体本身仍由各卷自己的注册类持有（{@code QixiaFoeEntities} / {@code QixiaHeroEntities} …），
 * 这里只按注册名查 {@code EntityType}——图鉴不该反过来决定实体怎么注册。
 *
 * <p>文字口径：跟着本工程的设定走（七侠的剑与被动、魔教的堂口、黑虎崖的妖兽），
 * 不引用动画里的具体桥段。原因是这类桥段一旦写错就会被玩家抓住，
 * 而"这个 mod 里它是什么"永远是我们说了算。
 */
public final class QixiaBestiaryCatalog {

    private static final String TEX = "guoman:textures/entity/qixia/";

    private static final List<QixiaBestiaryEntry> ALL = List.of(

            // ---------------------------------------------------------------- 卷一 · 七侠
            new QixiaBestiaryEntry("qixia_hero_hongmao", "虹猫", QixiaBestiaryKind.HERO,
                    "正面强攻，火劲缠在剑上；连击到第四下会掀起一圈灼烧，把贴脸的杂兵一起燎了。",
                    "长虹剑主，七剑之首。父亲白猫战死后接过剑，从玉蟾宫一路打到黑虎崖。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_hero_hongmao") + "。试剑胜出后仍可在此请教。",
                    TEX + "hero_hongmao.png"),
            new QixiaBestiaryEntry("qixia_hero_lantu", "蓝兔", QixiaBestiaryKind.HERO,
                    "受击后冰甲自护：三秒内减伤两成，并缓慢回血。拖时间的仗她最不怕。",
                    "冰魄剑主，玉蟾宫宫主。宫门要七枚心印才开，钥匙一半在她手里。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_hero_lantu") + "。试剑胜出后仍可在此请教。",
                    TEX + "hero_lantu.png"),
            new QixiaBestiaryEntry("qixia_hero_shali", "莎丽", QixiaBestiaryKind.HERO,
                    "剑上带缚，四层叠满定身一息半；她自己不快，但被她缠住的人更慢。",
                    "紫云剑主。性烈，出手不留余地。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_hero_shali") + "。试剑胜出后仍可在此请教。",
                    TEX + "hero_shali.png"),
            new QixiaBestiaryEntry("qixia_hero_daben", "大奔", QixiaBestiaryKind.HERO,
                    "血薄到三成以下反而更硬：霸体上身，击退抗性拉满，撞不飞也推不动。",
                    "奔雷剑主。力沉，一剑下去地面要裂一道。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_hero_daben") + "。试剑胜出后仍可在此请教。",
                    TEX + "hero_daben.png"),
            new QixiaBestiaryEntry("qixia_hero_tiaotiao", "跳跳", QixiaBestiaryKind.HERO,
                    "潜行时没有脚步声，背刺伤害近乎翻倍；正面打不如绕后一刀。",
                    "青光剑主，潜伏魔教的七侠之一。与黑虎崖的人同行时，他也在等七剑重聚。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_hero_tiaotiao") + "。试剑胜出后仍可在此请教。",
                    TEX + "hero_tiaotiao.png"),
            new QixiaBestiaryEntry("qixia_hero_doudou", "逗逗", QixiaBestiaryKind.HERO,
                    "击杀后药灵四散，给附近的同伴回一口血。带着他打群架，队伍不容易倒。",
                    "雨花剑主，也是这一行里唯一懂医的。剑是兵器，也是药引。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_hero_doudou") + "。试剑胜出后仍可在此请教。",
                    TEX + "hero_doudou.png"),
            new QixiaBestiaryEntry("qixia_hero_dada", "达达", QixiaBestiaryKind.HERO,
                    "每半分钟给自己和八格内的同伴罩一层护盾；不擅长收割，擅长把队伍扛住。",
                    "旋风剑主。剑走圆转，护人比伤人更拿手。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_hero_dada") + "。试剑胜出后仍可在此请教。",
                    TEX + "dada.png"),

            // ---------------------------------------------------------------- 卷二 · 乡亲
            new QixiaBestiaryEntry("qixia_elder", "白猫", QixiaBestiaryKind.ALLY,
                    "不下场、不挨打、不追人。你走近他就看着你；点他一下翻一页行纪。",
                    "虹猫之父，长虹剑的前任主人。七剑的旧账，都是从他手里交出去的。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_elder"),
                    TEX + "bai_mao.png"),
            new QixiaBestiaryEntry("qixia_cast_da_ben_ganniang", "大奔干娘", QixiaBestiaryKind.ALLY,
                    "白天在村里劳作，从不主动动手；真被惹到了才会还手。",
                    "把大奔拉扯大的老人。她不知道奔雷剑是什么，只知道那孩子力气大、饭量大。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_cast_da_ben_ganniang"),
                    TEX + "qixia_cast_da_ben_ganniang.png"),
            new QixiaBestiaryEntry("qixia_cast_zi_tu_shinv", "紫兔侍女", QixiaBestiaryKind.ALLY,
                    "不打人，也不躲人；手里总端着一只盘，见你走近会停下来行个礼。",
                    "玉蟾宫里的旧人。蓝兔出门时，宫门就是交给她们看的。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_cast_zi_tu_shinv"),
                    TEX + "zi_tu_shi_nv.png"),
            new QixiaBestiaryEntry("qixia_zheng_pai_bing", "正派白衣兵", QixiaBestiaryKind.ALLY,
                    "持铁剑，攻不高但肯顶在前面；混编在七侠的队伍里当肉盾。",
                    "山下各村凑起来的乡勇，一身白衣是自己缝的。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_zheng_pai_bing"),
                    TEX + "mo_jiao_bing_bai.png"),

            // ---------------------------------------------------------------- 卷三 · 魔教
            new QixiaBestiaryEntry("qixia_lou_luo", "魔教喽啰", QixiaBestiaryKind.CULT,
                    "成群出现，单体不强；麻烦的是它们不会单独来。",
                    "魔教最底下那一层。穿一样的黑衣，拿一样的刀。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_lou_luo"),
                    null),
            new QixiaBestiaryEntry("qixia_ying_wei", "魔教影卫", QixiaBestiaryKind.CULT,
                    "护甲四点，出手比喽啰快一截；贴身近战时最难缠。",
                    "蒙面黑衣，替堂主们办不肯留名的事。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_ying_wei"),
                    null),
            new QixiaBestiaryEntry("qixia_zhu_wujie", "猪无戒", QixiaBestiaryKind.CULT,
                    "护甲八点，一记横冲能推开一排；被围住时会先撞开缺口再回头。",
                    "魔教堂主之一。贪功、好面子，惯用毒。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_zhu_wujie"),
                    TEX + "zhu_wujie.png"),
            new QixiaBestiaryEntry("qixia_niu_xuanfeng", "牛旋风", QixiaBestiaryKind.CULT,
                    "血最厚、攻最慢的一个；站着跟他换血是下策，绕圈等他自己撞空。",
                    "魔教悍将。力沉如牛，转身却慢。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_niu_xuanfeng"),
                    TEX + "niu_xuanfeng.png"),
            new QixiaBestiaryEntry("qixia_hei_xiaohu", "黑小虎", QixiaBestiaryKind.CULT,
                    "攻速快，血量过半后追着打不放；拉开距离只会让他更急。",
                    "黑心虎之子。自负剑术，认定自己才是该拿七剑的人。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_hei_xiaohu"),
                    TEX + "hei_xiaohu.png"),
            new QixiaBestiaryEntry("qixia_cast_ma_sanniang", "马三娘", QixiaBestiaryKind.CULT,
                    "夜间值守。用玉蟾桂花糕结伴，空手右键安排任务。",
                    "魔教派来的卧底，曾冒充紫云剑主。真正的剑主是莎丽。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_cast_ma_sanniang") + "。可用玉蟾桂花糕结伴。",
                    TEX + "qixia_cast_ma_sanniang.png"),
            new QixiaBestiaryEntry("qixia_cast_mo_jiao_xiaobing", "魔教小兵", QixiaBestiaryKind.CULT,
                    "白衣红带的魔教守卫。可用玉蟾桂花糕结伴，空手右键管理装备。",
                    "魔教最寻常的一张脸。换个地方站岗，仍是同一批人。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_cast_mo_jiao_xiaobing") + "。可用玉蟾桂花糕结伴。",
                    TEX + "qixia_cast_mo_jiao_xiaobing.png"),
            new QixiaBestiaryEntry("qixia_cast_heihu_guard", "黑虎崖亲兵", QixiaBestiaryKind.CULT,
                    "守在内庭门口的精锐，血厚、甲厚、不肯让路。",
                    "黑心虎的贴身护卫。能站在那道门里的，都不是喽啰出身。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_cast_heihu_guard"),
                    TEX + "qixia_cast_heihu_guard.png"),
            new QixiaBestiaryEntry("qixia_mo_jiao_nv", "魔教女小兵", QixiaBestiaryKind.CULT,
                    "紫衣藏在山影里，交手时留意她的回身。","与白衣小兵分属不同的巡逻队。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_mo_jiao_nv"),TEX+"mo_jiao_nv.png"),
            new QixiaBestiaryEntry("qixia_mo_jiao_jin", "魔教金甲兵", QixiaBestiaryKind.CULT,
                    "旗色为金，刀穗也缀金；结阵时站最前，挨打最多。",
                    "五行旗按旗色分五行，金旗管号令——旗一倒，这条线就散了。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_mo_jiao_jin"),
                    TEX + "mo_jiao_jin.png"),
            new QixiaBestiaryEntry("qixia_mo_jiao_mu", "魔教·木旗兵", QixiaBestiaryKind.CULT,
                    "刀法横抡，收势慢；被绕到侧后就很难转身。",
                    "木旗多从山民里抓来，训三个月就往前推。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_mo_jiao_mu"),
                    TEX + "mo_jiao_bing_mu.png"),
            new QixiaBestiaryEntry("qixia_mo_jiao_shui", "魔教·水旗兵", QixiaBestiaryKind.CULT,
                    "脚程比同袍快一线，喜欢贴着水边走、从侧面摸上来。",
                    "水旗守渡口与溪谷，是魔教在七侠地界上最靠前的一双眼睛。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_mo_jiao_shui"),
                    TEX + "mo_jiao_bing_shui.png"),
            new QixiaBestiaryEntry("qixia_mo_jiao_huo", "魔教·火旗兵", QixiaBestiaryKind.CULT,
                    "出手最急的一类，连砍三下才收刀；血薄，敢跟你换。",
                    "火旗是魔教的尖刀，冲阵时排第一排。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_mo_jiao_huo"),
                    TEX + "mo_jiao_bing_huo.png"),
            new QixiaBestiaryEntry("qixia_mo_jiao_tu", "魔教·土旗兵", QixiaBestiaryKind.CULT,
                    "最沉的那一类，走一步算一步；挨打不吭声，也不退。",
                    "土旗管土工与埋桩，黑虎崖的桩子多半是他们立的。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_mo_jiao_tu"),
                    TEX + "mo_jiao_bing_tu.png"),
            new QixiaBestiaryEntry("qixia_gong_shou", "魔教弓手", QixiaBestiaryKind.CULT,
                    "站定十 tick 才放箭，箭速快、按距离抬着打；贴到四格以内他就只会退。",
                    "角弓是从猎户手里收来的旧物，弓弦换过三回。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_gong_shou"),
                    TEX + "gong_shou.png"),
            new QixiaBestiaryEntry("qixia_lei_shou", "魔教雷手", QixiaBestiaryKind.CULT,
                    "五到十四格开外抛雷，落点带一圈火；雷没砸中也会把地烧一块。",
                    "霹雳雷是魔教匠人配的，装药多、引线短，扔的人自己也得小心。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_lei_shou"),
                    TEX + "mo_jiao_bing_lei.png"),
            new QixiaBestiaryEntry("qixia_yi_shi", "魔教医师", QixiaBestiaryKind.CULT,
                    "不追人，只救自己人：十四格内谁掉到七成血，他就给谁续一口；被贴近五格会先跑。",
                    "药囊里装的是止血草与蜜，治得了伤，也压得住痛。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_yi_shi"),
                    TEX + "mo_jiao_bing_yi.png"),
            new QixiaBestiaryEntry("qixia_chi_hou", "魔教斥候", QixiaBestiaryKind.CULT,
                    "跑得最快，四到十五格掷飞刀，边扔边绕；追不上他，就只能等他没刀。",
                    "飞刀一把一把扔，扔完就抽短刃贴身——近身反而更凶。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_chi_hou"),
                    TEX + "mo_jiao_bing_chi.png"),

            // ---------------------------------------------------------------- 卷四 · 妖兽
            new QixiaBestiaryEntry("qixia_ju_mang", "巨蟒", QixiaBestiaryKind.BEAST,
                    "体长三格有余，一撞能把人顶下崖；血腥味会把它引来。",
                    "黑虎崖下的老蟒。谁喂过它，崖上的人都不肯说。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_ju_mang"),
                    TEX + "ju_mang.png"),
            new QixiaBestiaryEntry("qixia_qi_cai_zhu", "七彩蜘蛛", QixiaBestiaryKind.BEAST,
                    "吐丝缠足，被粘住就跑不动；壳硬，正面砍不如绕到背后。",
                    "崖洞里成片结网的那种。颜色越艳，毒性越烈。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_qi_cai_zhu"),
                    TEX + "qi_cai_zhu.png"),

            // ---------------------------------------------------------------- 卷五 · 异兽
            new QixiaBestiaryEntry("qixia_heart_tiger", "黑心虎", QixiaBestiaryKind.RARE,
                    "本作唯一带独立血条的巨兽：三格半高，扑击带震地；血线越低，出手越急。",
                    "魔教教主。名字里那个'心'字，是他自己改的。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_heart_tiger") + "。开门后在血月祭坛迎战。",
                    TEX + "hei_xinhu.png"),
            new QixiaBestiaryEntry("qixia_qilin", "玉麒麟", QixiaBestiaryKind.RARE,
                    "不主动攻击，被打会跑；骑上之后能踏云越涧，速度远胜步行。",
                    "二十一作信物全收齐，它才肯露面。传说是七侠留给后人的脚力。",
                    com.guoman.dimension.volumes.qixia.JianghuRoster.locate("qixia_qilin"),
                    TEX + "qi_lin.png"));

    private QixiaBestiaryCatalog() {
    }

    public static List<QixiaBestiaryEntry> all() {
        return ALL;
    }

    public static int size() {
        return ALL.size();
    }

    public static QixiaBestiaryEntry byId(String id) {
        for (QixiaBestiaryEntry entry : ALL) {
            if (entry.id().equals(id)) {
                return entry;
            }
        }
        return null;
    }

    /** 按分卷取出（目录页按卷画，不重新排序）。 */
    public static List<QixiaBestiaryEntry> of(QixiaBestiaryKind kind) {
        List<QixiaBestiaryEntry> list = new ArrayList<>();
        for (QixiaBestiaryEntry entry : ALL) {
            if (entry.kind() == kind) {
                list.add(entry);
            }
        }
        return list;
    }

    /** 某个实体类型对应哪一条（不在册就返回 null，外部模组的生物不会被硬塞进来）。 */
    public static QixiaBestiaryEntry byType(EntityType<?> type) {
        var key = EntityType.getKey(type);
        if (key == null || !key.getNamespace().equals(entryNamespace())) {
            return null;
        }
        return byId(key.getPath());
    }

    private static String entryNamespace() {
        return com.guoman.dimension.GuomanMod.MOD_ID;
    }

    public static boolean unlocked(ServerPlayer player, QixiaBestiaryEntry entry) {
        return player != null && entry != null && QixiaPlayerData.flag(player, entry.flag());
    }

    /** 收录一条；返回 true 表示这是第一次（调用方才提示、才播放动作）。 */
    public static boolean unlock(ServerPlayer player, QixiaBestiaryEntry entry) {
        if (player == null || entry == null || QixiaPlayerData.flag(player, entry.flag())) {
            return false;
        }
        QixiaPlayerData.setFlag(player, entry.flag(), true);
        return true;
    }

    public static int unlockedCount(ServerPlayer player) {
        int n = 0;
        for (QixiaBestiaryEntry entry : ALL) {
            if (unlocked(player, entry)) {
                n++;
            }
        }
        return n;
    }

    /** 把七侠按身份名对齐：{@code hongmao} → {@code qixia_hero_hongmao}，给章节结算等处用。 */
    public static QixiaBestiaryEntry ofIdentity(QixiaIdentity identity) {
        return byId("qixia_hero_" + identity.id().toLowerCase(Locale.ROOT));
    }
}