package com.guoman.dimension.volumes.qixia;

import java.util.*;
import net.minecraft.core.BlockPos;

/** Offsets are measured from the floor origin of the actual structure, not sea level.
 * Keys, unlike indexes or translations, survive reordering and server restarts. */
public final class JianghuRoster {
    private JianghuRoster() {}
    public enum Rank { RESIDENT, WARD, BEAST, COMMAND, BANNER, POINT, LEFT, RIGHT, BOW, BOMB, MEDIC, SENTRY, RESERVE }
    public enum Order {
        WATCH("守望","",0,0), PINCER("双钩围门阵","避开两翼，抢断中路",22,110),
        WEDGE("旋风破门阵","避开斧锋，先破后队",18,106),
        CROSS("交错雁翎阵","贴近弓手，躲开交叉火力",25,128),
        SPRING("伏雷锁谷阵","先避落雷，再追雷手",26,130),
        FIVE("五旗护坛阵","击破金旗，截断援阵",24,136),
        HUNT("雁行搜山阵","截住斥候，阻断合围",20,110),
        BLOCK("铁壁截道阵","绕开前排，抢攻医师",24,120);
        public final String name,counter;
        public final int wind,cycle;
        Order(String name,String counter,int wind,int cycle){
            this.name=name;this.counter=counter;this.wind=wind;this.cycle=cycle;
        }
    }
    public record Slot(String key,String site,String actor,String group,Order order,Rank rank,
                       int x,int y,int z,float yaw,String where) {
        public boolean unit(){return order!=Order.WATCH;}
        public boolean leads(){return rank==Rank.COMMAND||rank==Rank.BANNER;}
        public boolean unique(){return rank==Rank.RESIDENT || rank==Rank.BEAST || switch(actor){
            case "niu_xuanfeng","zhu_wujie","hei_xiaohu","cast_ma_sanniang","heart_tiger" -> true;
            default -> false;
        };}
        public String type(){return "qixia_"+actor;}
        public BlockPos guess(){
            var siteData=QixiaSites.of(site);
            var origin=QixiaScenery.originOf(site);
            return origin.offset(siteData.w()/2+x,y,siteData.d()/2+z);
        }
    }
    public record Band(String id,String site,Order order,String sign,List<Slot> members) {}
    private static final Map<String,Slot> KEYS=new LinkedHashMap<>();
    private static final Map<String,List<Slot>> SITES=new LinkedHashMap<>();
    private static final Map<String,Band> BANDS=new LinkedHashMap<>();
    private static final class Station {
        final String site,id,sign;
        final Order order;
        final float yaw;
        final List<Slot> members=new ArrayList<>();
        Station(String site,String id,Order order,float yaw,String sign){
            this.site="qixia_"+site;this.id=id;this.order=order;this.yaw=yaw;this.sign=sign;
        }
        Station at(String call,String actor,Rank rank,int x,int y,int z){
            String key=id+"/"+call;
            var s=new Slot(key,site,actor,id,order,rank,x,y,z,yaw,sign);
            if(KEYS.putIfAbsent(key,s)!=null)throw new IllegalStateException(key);
            SITES.computeIfAbsent(site,k->new ArrayList<>()).add(s);
            members.add(s);return this;
        }
        void seal(){
            if(members.stream().filter(Slot::leads).count()!=1 || !members.getFirst().leads())
                throw new IllegalStateException(id);
            if(BANDS.putIfAbsent(id,new Band(id,site,order,sign,List.copyOf(members)))!=null)
                throw new IllegalStateException(id);
        }
    }
    private static void home(String site,String actor,int x,int y,int z,int yaw,String where){
        Rank rank=switch(actor){
            case "ju_mang","qi_cai_zhu" -> Rank.BEAST;
            case "zheng_pai_bing","cast_heihu_guard" -> Rank.WARD;
            default -> Rank.RESIDENT;
        };
        new Station(site,"home",Order.WATCH,yaw,where).at(actor,actor,rank,x,y,z);
    }
    private static void ward(String site,String code,String actor,int x,int y,int z,int yaw,String where){
        new Station(site,"gate",Order.WATCH,yaw,where).at(code,actor,Rank.WARD,x,y,z);
    }
    static {
        home("hongmao_villa","hero_hongmao",-4,2,12,0,"猫家庄前院");
        home("hongmao_villa","qilin",6,2,10,20,"猫家庄东院");
        home("yuchan_palace","hero_lantu",0,8,5,0,"玉蟾宫正殿");
        home("yuchan_palace","cast_zi_tu_shinv",6,6,10,30,"玉蟾宫东廊");
        home("yuchan_palace","maid",-6,6,9,-30,"玉蟾宫西廊");
        home("jinbianxi_kezhan","hero_shali",-8,7,17,0,"金鞭溪客栈前堂");
        home("jinbianxi_kezhan","cast_ma_sanniang",15,5,-23,40,"金鞭溪客栈后院");
        home("kuailelin","hero_daben",0,3,13,0,"快活林酒坊外");
        home("kuailelin","cast_da_ben_ganniang",12,2,-4,40,"快活林酒坊旁");
        home("liuqi_ge","hero_doudou",0,4,19,0,"六奇阁丹墀");
        home("baota_shan","hero_tiaotiao",3,10,20,20,"宝塔山塔前暗哨");
        home("baicao_gu","hero_dada",10,5,10,38,"百草谷溪东竹径");
        home("heihu_ya","heart_tiger",0,1,2,0,"黑虎崖虎口下");
        home("yezhulin","ju_mang",4,3,13,0,"野猪林腹地");
        home("zhangqi","qi_cai_zhu",8,4,17,0,"瘴气地带南侧");
        ward("yuchan_palace","palace_west","zheng_pai_bing",-7,3,17,0,"玉蟾宫前阶");
        ward("yuchan_palace","palace_east","zheng_pai_bing",7,3,17,0,"玉蟾宫前阶");
        ward("liuqi_ge","clinic","zheng_pai_bing",-10,4,35,0,"六奇阁山门");
        ward("baicao_gu","herbs","zheng_pai_bing",-10,4,19,0,"百草谷溪西");
        ward("kuailelin","wood","zheng_pai_bing",-12,2,23,0,"快活林小径");
        ward("heihu_ya","throne_west","cast_heihu_guard",-4,1,4,0,"黑虎崖教主左卫");
        ward("heihu_ya","throne_east","cast_heihu_guard",4,1,4,0,"黑虎崖教主右卫");
        // Keep a clear approach from the south plaza. The palace's eastern ramp belongs to the parasol event.
        new Station("yuchan_palace","wedding",Order.PINCER,-90,"宫西围门")
            .at("pig","zhu_wujie",Rank.COMMAND,-52,0,14)
            .at("shield","ying_wei",Rank.POINT,-47,0,14)
            .at("l","lou_luo",Rank.LEFT,-48,0,7)
            .at("r","lou_luo",Rank.RIGHT,-48,0,21)
            .at("bow","gong_shou",Rank.BOW,-56,0,9)
            .at("bomb","lei_shou",Rank.BOMB,-56,0,19)
            .at("follower","cast_mo_jiao_xiaobing",Rank.RESERVE,-60,0,14).seal();
        new Station("jinbianxi_kezhan","inn",Order.WEDGE,90,"客栈东围")
            .at("ox","niu_xuanfeng",Rank.COMMAND,35,5,19)
            .at("axe","mo_jiao_huo",Rank.POINT,29,5,19)
            .at("l","lou_luo",Rank.LEFT,33,5,24)
            .at("r","lou_luo",Rank.RIGHT,33,5,14)
            .at("knife","chi_hou",Rank.SENTRY,38,5,27)
            .at("bow","gong_shou",Rank.BOW,40,5,14)
            .at("herbs","yi_shi",Rank.MEDIC,41,5,21).seal();
        new Station("zhaozedi","marsh",Order.SPRING,0,"沼泽东岸")
            .at("tiger","hei_xiaohu",Rank.COMMAND,16,7,4)
            .at("l","ying_wei",Rank.LEFT,9,7,11)
            .at("r","ying_wei",Rank.RIGHT,23,7,11)
            .at("lead","mo_jiao_shui",Rank.POINT,16,7,13)
            .at("torch","lei_shou",Rank.BOMB,12,7,1)
            .at("spark","lei_shou",Rank.BOMB,23,6,1)
            .at("bow","gong_shou",Rank.BOW,26,6,4)
            .at("watch","chi_hou",Rank.SENTRY,18,5,20).seal();
        new Station("heihu_ya","temple",Order.FIVE,0,"虎口五旗")
            .at("gold","mo_jiao_jin",Rank.BANNER,0,1,8)
            .at("earth","mo_jiao_tu",Rank.POINT,-2,1,13)
            .at("fire","mo_jiao_huo",Rank.POINT,2,1,13)
            .at("wood","mo_jiao_mu",Rank.LEFT,-9,1,11)
            .at("water","mo_jiao_shui",Rank.RIGHT,8,1,11)
            .at("west","gong_shou",Rank.BOW,-12,1,5)
            .at("east","gong_shou",Rank.BOW,12,1,5)
            .at("healer","yi_shi",Rank.MEDIC,-8,1,2)
            .at("bomb","lei_shou",Rank.BOMB,7,1,2)
            .at("guard","ying_wei",Rank.RESERVE,0,1,5).seal();
        new Station("hongmao_villa","fire",Order.HUNT,0,"山庄北路")
            .at("scout","chi_hou",Rank.BANNER,0,2,-40)
            .at("road","lou_luo",Rank.POINT,0,3,-33)
            .at("left","lou_luo",Rank.LEFT,-7,3,-34)
            .at("right","lou_luo",Rank.RIGHT,7,3,-34)
            .at("torch","lou_luo",Rank.RESERVE,-6,2,-39)
            .at("reed","lou_luo",Rank.RESERVE,6,2,-39).seal();
        new Station("taohualin","petal",Order.CROSS,0,"桃林东径")
            .at("crest","mo_jiao_nv",Rank.BANNER,20,4,7)
            .at("bow1","gong_shou",Rank.BOW,12,4,1)
            .at("bow2","gong_shou",Rank.BOW,28,4,1)
            .at("left","mo_jiao_nv",Rank.LEFT,16,4,13)
            .at("right","lou_luo",Rank.RIGHT,24,4,13).seal();
        new Station("chuanyun_dong","scroll",Order.BLOCK,0,"穿云洞取书路")
            .at("crest","ying_wei",Rank.BANNER,0,4,13)
            .at("left","mo_jiao_tu",Rank.LEFT,-5,4,18)
            .at("right","mo_jiao_jin",Rank.RIGHT,5,4,18)
            .at("rear","yi_shi",Rank.MEDIC,-5,4,10)
            .at("cover","gong_shou",Rank.BOW,6,4,10).seal();
        new Station("duanbi_shan","tomb",Order.PINCER,0,"断臂山关隘")
            .at("crest","ying_wei",Rank.BANNER,0,4,7)
            .at("chase","chi_hou",Rank.SENTRY,0,4,18)
            .at("l","lou_luo",Rank.LEFT,-8,4,10)
            .at("r","lou_luo",Rank.RIGHT,8,4,10)
            .at("bow","gong_shou",Rank.BOW,5,4,3).seal();
        new Station("shili_gallery","gallery",Order.BLOCK,90,"画廊东口")
            .at("crest","ying_wei",Rank.BANNER,39,2,-6)
            .at("road","mo_jiao_jin",Rank.POINT,32,2,-6)
            .at("l","mo_jiao_mu",Rank.LEFT,36,2,0)
            .at("r","mo_jiao_shui",Rank.RIGHT,36,2,-12)
            .at("medic","yi_shi",Rank.MEDIC,45,2,-6)
            .at("bow","gong_shou",Rank.BOW,46,2,-12).seal();
        new Station("jade_gate","snow",Order.CROSS,0,"雪山关口")
            .at("chief","ying_wei",Rank.BANNER,0,5,4)
            .at("l","ying_wei",Rank.LEFT,-6,5,7)
            .at("r","ying_wei",Rank.RIGHT,6,5,7)
            .at("west","gong_shou",Rank.BOW,-9,5,-2)
            .at("east","gong_shou",Rank.BOW,9,5,-2).seal();
        new Station("hanbing_cave","ice",Order.HUNT,90,"冰洞东哨")
            .at("eye","chi_hou",Rank.BANNER,26,1,-5)
            .at("front","mo_jiao_shui",Rank.POINT,19,1,-5)
            .at("l","ying_wei",Rank.LEFT,22,1,1)
            .at("r","lou_luo",Rank.RIGHT,22,1,-11)
            .at("bomb","lei_shou",Rank.BOMB,32,1,-6).seal();
        new Station("shuilian_cave","falls",Order.SPRING,0,"水帘西岸")
            .at("eye","mo_jiao_shui",Rank.BANNER,-26,2,11)
            .at("l","lou_luo",Rank.LEFT,-32,2,16)
            .at("r","mo_jiao_nv",Rank.RIGHT,-20,2,16)
            .at("bomb","lei_shou",Rank.BOMB,-28,2,6).seal();
        new Station("longquan_pubu","river",Order.HUNT,90,"龙泉东渡")
            .at("eye","chi_hou",Rank.BANNER,24,6,18)
            .at("l","lou_luo",Rank.LEFT,20,6,23)
            .at("r","lou_luo",Rank.RIGHT,20,6,13)
            .at("bow","gong_shou",Rank.BOW,29,6,18).seal();
        new Station("liuqi_ge","pass",Order.BLOCK,90,"阁东封山")
            .at("chief","ying_wei",Rank.BANNER,44,4,26)
            .at("front","mo_jiao_tu",Rank.POINT,39,4,26)
            .at("l","mo_jiao_huo",Rank.LEFT,42,4,33)
            .at("r","mo_jiao_mu",Rank.RIGHT,42,4,19)
            .at("medic","yi_shi",Rank.MEDIC,49,4,26)
            .at("bow","gong_shou",Rank.BOW,47,4,33).seal();
        SITES.replaceAll((key,rows)->List.copyOf(rows));
    }
    public static Collection<Slot> all(){return Collections.unmodifiableCollection(KEYS.values());}
    public static Collection<Band> bands(){return Collections.unmodifiableCollection(BANDS.values());}
    public static List<Slot> at(String site){return SITES.getOrDefault(site,List.of());}
    public static Slot byKey(String key){return KEYS.get(key);}
    public static Band band(String id){return BANDS.get(id);}
    public static Slot hero(QixiaIdentity identity){return KEYS.get("home/hero_"+identity.id());}
    public static String first(String actor){
        for (Slot slot:KEYS.values()) if(slot.actor.equals(actor))return slot.site;
        throw new IllegalArgumentException(actor);
    }
    public static int visits(net.minecraft.server.level.ServerLevel w){
        int bits=0;
        for(var id:QixiaIdentity.values())if(QixiaSeat.isSeated(w,id))bits|=1<<id.ordinal();
        if(JianghuPosts.recruited(w,"home/cast_ma_sanniang"))bits|=128;
        if(JianghuPosts.throneEmpty(w))bits|=256;
        return bits;
    }
    public static String note(String path,int visits) {
        var hints=new ArrayList<String>();
        for(var id:QixiaIdentity.values()) {
            if(path.equals(hero(id).site()))hints.add(id.cn());
        }
        if(path.equals("qixia_jinbianxi_kezhan") && (visits&128)==0)hints.add("马三娘");
        if(path.equals("qixia_heihu_ya") && (visits&256)==0)hints.add("黑心虎");
        if(path.equals("qixia_kuailelin"))hints.add("六嫂");
        if(path.equals("qixia_yuchan_palace"))hints.add("紫兔");
        for(var b:bands())if(b.site().equals(path))hints.add(b.order().name);
        if(hints.size()>4)return String.join(" ",hints.subList(0,3))+" 等"+hints.size()+"人";
        return String.join(" · ",hints);
    }
    public static String locate(String type){
        if(type.equals("qixia_elder"))return "救治后常驻末地主岛，受邀后住在主世界竹舍。/baimao 查询位置";
        var hints=new LinkedHashSet<String>();
        for(var s:KEYS.values())if(s.type().equals(type)){
            var place=QixiaScenery.titleOf(s.site);
            hints.add(s.unit()?place+"·"+s.where:s.where);
        }
        return String.join("、",hints.stream().limit(3).toList());
    }
}
