package com.guoman.dimension.volumes.qixia.wuyi;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.combat.QixiaArtBook.ArtDef;
import com.guoman.dimension.volumes.qixia.QixiaTechnique.Tech;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

/** Persistent IDs are names, never list offsets. Seven-sword rituals have a separate group contract. */
public record Art(String id, String name, String teacher, String description, int rank, int qi,
                  int recovery, float power, Tech classic, ArtDef move) {
    public static final List<String> TEACHERS = List.of("虹猫","蓝兔","莎丽","大奔","跳跳","逗逗","达达",
            "黑心虎","黑小虎","猪无戒","牛旋风","马三娘");
    public static final List<Art> ALL;
    private static final Map<String,Art> BY_NAME;

    static {
        List<Art> list = new ArrayList<>();
        for (Tech t:Tech.values()) {
            int rank = switch(t.tier()){case CORE -> 2; case ADVANCED -> 3; case ULTIMATE -> 4;};
            list.add(new Art(t.id(),t.cn(),t.identity().cn(),t.desc(),rank,t.qiCost(),t.cooldownTicks(),
                    t.baseDamage()+t.chargeDamage(),t,null));
        }
        for(ArtDef m:QixiaArtBook.all()) {
            if(m.id().startsWith("combo.")) continue;
            String teacher=m.owner().split("/")[0];
            String name=switch(m.id()){
                case "huowu.xinfa" -> "火舞心法";
                case "huowu.shier" -> "金光降魔";
                case "huowu.shisan" -> "凤凰涅槃";
                case "mojiao.heixinshazhang" -> "黑心内劲";
                case "mojiao.sanbanfu" -> "三板斧";
                case "mojiao.hamagong" -> "蛤蟆神功";
                case "bingpo.bingtianxuedi","ziyun.ziqidonglai","benlei.leitingwanjun",
                     "xuanfeng.tianxuandizhuan","xuanfeng.fengjuancanyun","qingguang.fengchidianche" -> m.name().split("（")[0]+"·变";
                default -> m.name().split("[/（]")[0].trim();
            };
            String note=switch(m.id()){
                case "huowu.xinfa" -> "佩上后，每次完成长虹剑招增长半层火舞心法。十层方可安全施展十二、十三式。";
                case "huowu.shier","huowu.shisan" -> "火舞旋风第"+(m.id().endsWith("er")?"十二":"十三")+"式。未练满十层强运会致命。"+m.desc();
                case "huowu.tianditongshou" -> "气血须超三成五。斩出时消耗八成现有气血，虚弱30秒。直射32格，伤害半径150格，开启生物破坏时爆心毁地。";
                case "yuhua.duyao" -> "中毒时自行解毒并恢复两点气血，每十五秒一次。";
                case "qingguang.shuangshoujian" -> "双手各执一剑时，近身剑击威力提高一成五。";
                case "mojiao.heixinshazhang" -> "赤手击中敌人时附加两点掌劲，三秒一次。";
                case "mojiao.sanbanfu" -> "力劈华山、拨云见月、翻江倒海。三斧连击。";
                case "xuanfeng.tianqinshengong" -> "按弦成阵，琴音挟花雨击退四周敌人。";
                case "changhong.changhongdafa" -> "阳气护体，六秒内提升膂力并抵御火焰。";
                case "yuhua.baibaoxiang" -> "开箱敷药，清除附近同伴的中毒与虚弱，恢复四点气血。";
                default -> m.desc();
            };
            int cd=switch(m.id()){case "mojiao.heixinshazhang" -> 60; case "yuhua.duyao" -> 300; default -> m.cd();};
            list.add(new Art(m.id(),name,teacher,note,m.tier(),m.passive()?0:Math.max(1,m.qi()),cd,
                    base(m),null,m));
        }
        Map<String,Art> index=new LinkedHashMap<>();
        for(Art a:list){
            if(!TEACHERS.contains(a.teacher)||index.putIfAbsent(a.id,a)!=null)
                throw new IllegalStateException("Unassigned or duplicate wuyi entry "+a.id+" / "+a.teacher);
        }
        BY_NAME=Map.copyOf(index);
        ALL=List.copyOf(list);
    }
    public static float base(ArtDef d){return (2.5F+d.tier()*1.2F)*d.dmg();}
    public static Art get(String id){return BY_NAME.get(id);}
    public static Art at(int n){return n<0||n>=ALL.size()?null:ALL.get(n);}
    public boolean passive(){return move!=null&&move.passive();}
    public boolean charge(){return classic!=null || "charge".equals(move.cast());}
    public String weapon(){return passive()?"随身心法":classic!=null?classic.identity().swordCn():move.arms().cn();}
    public int tuition(){
        if(passive())return 2;
        return Math.max(0,rank-2);
    }
    public int left(ServerPlayer p){
        if(classic!=null)return QixiaTechnique.remaining(p,classic);
        long t=p.getPersistentData().getLong((passive()?"qixia:heartcd:":"qixia:artcd:")+id);
        return (int)Math.max(0,Math.min(72000,t-p.level().getGameTime()));
    }
    public boolean perform(ServerPlayer p,float fraction){
        return classic!=null ? QixiaTechnique.cast(p,classic,fraction) : QixiaArtCast.cast(p,id,fraction);
    }
}
