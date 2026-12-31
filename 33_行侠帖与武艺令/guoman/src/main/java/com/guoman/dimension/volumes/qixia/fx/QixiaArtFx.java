package com.guoman.dimension.volumes.qixia.fx;

import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook.ArtDef;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

/**
 * 招式 → 特效编号对照（v16.38，由 build_art_fx.py 生成，别手改）。
 *
 * <p>arts.json 里每条可施放的招式都对到 145 张特效图里的一张；对不上的（身法、被动、医术、
 * 阵法）就不放这段动画，交回原来的粒子层。表里没有的招式走 idOf 返回 null，
 * 调用方直接跳过，不会报错。
 */
public final class QixiaArtFx {

    private static final Map<String, String> MAP = new HashMap<>();

    static {
        MAP.put("changhong.yizhaosanshi", "001"); // tier 1
        MAP.put("changhong.caihongmantian", "002"); // tier 2
        MAP.put("changhong.rizhaojiuzhou", "009"); // tier 2
        MAP.put("changhong.foguangpuzhao", "010"); // tier 3
        MAP.put("changhong.wanfochaozong", "012"); // tier 4
        MAP.put("changhong.feilongzaitian", "013"); // tier 2
        MAP.put("changhong.chichuloulong", "017"); // tier 2
        MAP.put("changhong.qiguanchanghong", "018"); // tier 3
        MAP.put("changhong.changhonghuanying", "019"); // tier 3
        MAP.put("changhong.changhongdafa", "022"); // tier 4
        MAP.put("huowu.shier", "011"); // tier 4
        MAP.put("huowu.shisan", "024"); // tier 5
        MAP.put("huowu.tianditongshou", "025"); // tier 6
        MAP.put("huowu.xinfa", "024"); // tier 4
        MAP.put("combo.changhongguanri", "026"); // tier 6
        MAP.put("bingpo.bingtianxuedi", "039"); // tier 3
        MAP.put("bingpo.baifenghuichao", "029"); // tier 2
        MAP.put("bingpo.tiannvsanhua", "051"); // tier 2
        MAP.put("bingpo.liuyunfeixiu", "037"); // tier 1
        MAP.put("bingpo.xiunvshenzhen", "034"); // tier 2
        MAP.put("bingpo.shenzhensuomo", "032"); // tier 3
        MAP.put("bingpo.hanqizhen", "035"); // tier 3
        MAP.put("bingpo.jijihuozhuan", "030"); // tier 3
        MAP.put("bingpo.bingfengqianli", "031"); // tier 4
        MAP.put("bingpo.taijifengyin", "038"); // tier 5
        MAP.put("ziyun.ziqidonglai", "040"); // tier 3
        MAP.put("ziyun.zishuhuakai", "046"); // tier 3
        MAP.put("ziyun.zixuefeiyang", "042"); // tier 1
        MAP.put("ziyun.fengjuancanyun", "104"); // tier 2
        MAP.put("ziyun.yangliufufeng", "044"); // tier 1
        MAP.put("ziyun.zixiamantian", "047"); // tier 2
        MAP.put("ziyun.ziyuntianzhao", "041"); // tier 3
        MAP.put("yuhua.dayufenfei", "061"); // tier 2
        MAP.put("yuhua.bafangfengyu", "053"); // tier 2
        MAP.put("yuhua.luohuamantian", "051"); // tier 2
        MAP.put("yuhua.baofengzhouyu", "059"); // tier 3
        MAP.put("yuhua.yuguotianqing", "057"); // tier 3
        MAP.put("yuhua.baibaoxiang", "049"); // tier 4
        MAP.put("benlei.benleigungun", "078"); // tier 3
        MAP.put("benlei.leitingwanjun", "068"); // tier 4
        MAP.put("benlei.paishandaohai", "080"); // tier 3
        MAP.put("benlei.hengsaoqianjun", "138"); // tier 2
        MAP.put("benlei.geshandaniou", "079"); // tier 2
        MAP.put("benlei.qianlongchuhai", "137"); // tier 2
        MAP.put("benlei.shuangfengguaner", "073"); // tier 1
        MAP.put("benlei.taijibaguagun", "093"); // tier 2
        MAP.put("xuanfeng.tianxuandizhuan", "106"); // tier 3
        MAP.put("xuanfeng.fengpinglangjing", "095"); // tier 2
        MAP.put("xuanfeng.fengyujiaojia", "096"); // tier 2
        MAP.put("xuanfeng.xuanfengsiqi", "097"); // tier 3
        MAP.put("xuanfeng.caoyanfengxing", "099"); // tier 2
        MAP.put("xuanfeng.xingfengzuolang", "100"); // tier 2
        MAP.put("xuanfeng.fengjuancanyun", "104"); // tier 2
        MAP.put("xuanfeng.fengqiyunyong", "105"); // tier 3
        MAP.put("xuanfeng.xuanfengwudi", "103"); // tier 4
        MAP.put("xuanfeng.tianqinshengong", "108"); // tier 4
        MAP.put("xuanfeng.feihuadawu", "109"); // tier 2
        MAP.put("xuanfeng.xifushengong", "111"); // tier 2
        MAP.put("combo.xuanfengkuangwu", "107"); // tier 5
        MAP.put("qingguang.qinglongjiangmo", "094"); // tier 4
        MAP.put("qingguang.dianshanleiming", "083"); // tier 2
        MAP.put("qingguang.fengchidianche", "090"); // tier 2
        MAP.put("qingguang.yingjichangkong", "086"); // tier 3
        MAP.put("qingguang.qingguangzaitian", "088"); // tier 3
        MAP.put("qingguang.jinshiweikai", "089"); // tier 3
        MAP.put("qingguang.tiyunzong", "082"); // tier 3
        MAP.put("qingguang.fuguanglveying", "084"); // tier 3
        MAP.put("qingguang.zichuangbianfa", "091"); // tier 3
        MAP.put("qingguang.qingleiyin", "081"); // tier 3
        MAP.put("combo.qijianhebi", "140"); // tier 7
        MAP.put("combo.guangmingjianfa", "140"); // tier 8
        MAP.put("mojiao.heixinshazhang", "115"); // tier 5
        MAP.put("mojiao.wanqiguizong", "115"); // tier 5
        MAP.put("mojiao.tianmoluanwu", "112"); // tier 6
        MAP.put("mojiao.xixingdafa", "113"); // tier 5
        MAP.put("mojiao.kuafuzhuiri", "114"); // tier 4
        MAP.put("mojiao.heihutaoxin", "120"); // tier 3
        MAP.put("mojiao.heixineisha", "119"); // tier 3
        MAP.put("mojiao.heibaiwuchang", "117"); // tier 3
        MAP.put("mojiao.heiyingzhuangzhuang", "118"); // tier 3
        MAP.put("mojiao.anwutianri", "116"); // tier 4
        MAP.put("mojiao.hamagong", "121"); // tier 4
        MAP.put("mojiao.sanbanfu", "133a"); // tier 3
        MAP.put("mojiao.xuanfengzhan", "134"); // tier 2
        MAP.put("mojiao.qianlongchuhai", "137"); // tier 2
        MAP.put("mojiao.feifuzaitian", "136"); // tier 2
        MAP.put("mojiao.shexingjian", "129a"); // tier 3
        MAP.put("mojiao.qianshouguanyin", "128"); // tier 4
        MAP.put("mojiao.fenjinchuogushou", "125"); // tier 3
    }

    private QixiaArtFx() {
    }

    /** 招式 id → 特效编号；没有对应图就返回 null。 */
    public static String idOf(String artId) {
        return artId == null ? null : MAP.get(artId);
    }

    public static InkPath palette(String skill){
        var palette=BY_FX.get(skill);if(palette!=null)return palette;
        return InkPath.values()[Math.floorMod(skill.hashCode(),InkPath.values().length)];
    }
    private static final Map<String,InkPath> BY_FX=new HashMap<>();
    static {MAP.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e->
        BY_FX.putIfAbsent(e.getValue(),InkPath.of(e.getKey())));}
    public static int size() {
        return MAP.size();
    }

    /**
     * 放招时调用：蓄能 → 命中 → 消散 三段串联。
     *
     * <p>尺寸按招式 tier 放大（tier 1 约 1.9 格，tier 8 约 4.4 格），蓄满力再加三成；
     * 特效点放在眼前 2.6 格，跟着视线走——不跟随施法者的位移，避免读到一半人冲出去、光留在原地。
     */
    public static void play(ServerLevel level, ServerPlayer player, ArtDef def, float charge) {
        String fx = idOf(def.id());
        if (fx == null) {
            return;
        }
        float scale = 1.55F + 0.36F * Math.min(8, Math.max(1, def.tier()));
        scale *= 0.9F + 0.3F * Math.max(0.0F, Math.min(1.0F, charge));
        QixiaSkillFx.cast(level, player, fx, scale);
    }
}
