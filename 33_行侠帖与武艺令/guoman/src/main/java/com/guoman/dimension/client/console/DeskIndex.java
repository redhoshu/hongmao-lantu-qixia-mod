package com.guoman.dimension.client.console;

import com.guoman.dimension.client.fx.PlayerFolio;
import com.guoman.dimension.client.rig.UnionScore;
import com.guoman.dimension.client.rig.RiverScroll;
import com.guoman.dimension.volumes.qixia.*;
import net.minecraft.world.item.Item;
import java.util.*;
import static com.guoman.dimension.client.rig.UnionScore.*;

/** Pure selection data. IDs are stable across filtering, scrolling, GUI scale changes and a return from the film. */
final class DeskIndex {
    static final int MOVIE=0,FIELD=1,ACTOR=2,ARTS=3,CUES=4,GEAR=5,BOOK=6;
    static final String[] HEAD={"合璧","剑阵","试镜","招式","画谱","兵甲","江湖"};
    static final String[] SUB={"逐帧镜卷","原地演示","角色试镜","玩家招式","特效画谱","演武兵甲","江湖调配"};
    static final String[][] FILTER={
        {"六卷","分镜","七剑原卷","原卷分镜"},{"剑阵"},{"人物"},
        {"全部","长虹","冰魄","紫云","雨花","奔雷","青光","旋风","火舞","合璧","魔教"},
        {"全部","整段","七侠","白猫"},{"佩剑","侠装","道具"},{"调配"}
    };
    private static final String[] FAMILY={"","changhong","bingpo","ziyun","yuhua","benlei","qingguang","xuanfeng","huowu","combo","mojiao"};
    static final String[] ROLE={"虹猫","蓝兔","马三娘","逗逗","大奔","跳跳","达达","黑心虎","莎丽"};
    static final String[] PORT={"hero_hongmao","hero_lantu","cast_ma_sanniang","hero_doudou","hero_daben","hero_tiaotiao","hero_dada","heart_tiger","hero_shali"};
    static final String[] BLADE={"长虹剑","冰魄剑","紫云剑","雨花剑","奔雷剑","青光剑","旋风剑","黑心煞掌","紫云剑"};
    static final int[] RGB={0xff7545,0x61d8ff,0xd384f3,0x70a2fd,0xf7c654,0x57e5a4,0x89d7d6,0xea6082,0xcf71ea};
    static final String[] PROPS={"练功木桩","离间令","白猫佩剑","虹猫的竹剑","奔雷棍","流星锤","竹林七弦琴","芭蕉扇","桃花油纸伞","灵溪玉璧","七侠同心镜","蛇形剑"};
    static final String[] PLACE={"双剑","三剑","四剑","五剑","六剑","七剑"};
    static final String[] SERVICE={"打坐调息","重置冷却","山河图","江湖图鉴","七侠演武","白猫演武","画面精度","收起演示","末地奇遇"};
    static final String[] INFO={"补满本人的真气和耐力。","清除本人的招式与合璧冷却。正在施法时不能重置。",
        "查看地标、路线与落点。","查看已有收录和信物。不会补发任何进度。",
        "播放七侠招式镜卷。","播放白猫演武和原有声轨。","控制战斗特效的细节密度。只影响本机。",
        "收起演示剑阵、停止试放并卸下附加画层。",
        "在末地主岛试演。手持金苹果右键救白猫，再持镜坯或金锭铸镜。不消耗物品，不领取奖励。"};
    static final String[] ACT={"转身","亮剑","腾空","合击","表情"};
    static final String[] ANGLE={"正面","右侧","背面","左侧"};
    static final String[] VIEW={"当前视角","正面试放","背后试放"};
    static final String[] QUALITY={"随游戏","简约","标准","精细"};
    static final String[] TONE={"原色","朱砂","冰蓝","藤紫","靛青","琥珀","竹青","青瓷","银白"};
    static final int[] INK={-1,0xff5029,0x55dfff,0xd77bff,0x619aff,0xffb536,0x36ffad,0x8beddf,0xfffbe1};
    static final float[] RATE={.25f,.5f,.75f,1,1.25f,1.5f,2};
    static final String[] INTENSITY={"柔和","标准","浓烈"};
    static final float[] LIGHT={.58f,1,1.18f};
    static String number(int n){return n<10?"0"+n:""+n;}
    static String stamp(int f){
        if(f<FPS)return f+" 帧";
        int seconds=(f+FPS/2)/FPS;
        return seconds/60+":"+number(seconds%60);
    }
    record Entry(int id,String title,String minor,int color,String match) {
        Entry(int id,String title,String minor,int color){this(id,title,minor,color,title+minor);}
    }
    static int[] range(int id,int filter){
        if(id<0)return new int[]{0,filter<2?RiverScroll.LENGTH:END};
        int[] a=switch(filter){
            case 0->RiverScroll.PART;case 1->RiverScroll.CUT;
            case 2->CHAPTER;default->UnionScore.CUES;
        };
        return new int[]{a[id],a[id+1]};
    }
    static Item gear(int f,int i,int grade){
        if(f==2)return QixiaConsole.Prop.values()[i].item();
        var who=QixiaIdentity.values()[i];
        return f==1?QixiaItems.raiment(who).get():QixiaConsole.blade(who,grade);
    }
    static List<Entry> list(int tab,int group,String query){
        var rows=new ArrayList<Entry>();
        switch(tab){
            case MOVIE->{
                if(group==0){
                    rows.add(new Entry(-1,"合璧全卷",stamp(RiverScroll.LENGTH),0xd79740));
                    for(int i=1;i<RiverScroll.ACT.length;i++){
                        int[] bounds=range(i,group);
                        rows.add(new Entry(i,RiverScroll.ACT[i],stamp(bounds[1]-bounds[0]),RGB[i]));
                    }
                }else{
                    String[] names=group==1?RiverScroll.NAME:group==2?TITLE:NAMES;
                    int[] cuts=group==1?RiverScroll.CUT:group==2?CHAPTER:UnionScore.CUES;
                    if(group==2)rows.add(new Entry(-1,"七剑合璧","全片",0xd79740));
                    for(int i=0;i<names.length;i++)rows.add(new Entry(i,names[i],(cuts[i]/(FPS*60))+":"+number(cuts[i]/FPS%60),0x489182));
                }
            }
            case FIELD->{
                for(int n=7;n>=2;n--)rows.add(new Entry(n,PLACE[n-2]+"合璧",n+" 人",RGB[n-1]));
            }
            case ACTOR->{
                for(int n:new int[]{5,6,8,0,1,2,3,4,7})rows.add(new Entry(n,ROLE[n],BLADE[n],RGB[n]));
            }
            case ARTS->{
                var a=PlayerFolio.acts();
                for(int i=0;i<a.size();i++){
                    var t=a.get(i);
                    int family=Arrays.asList(FAMILY).indexOf(t.id().split("\\.")[0]);
                    if(group!=0&&family!=group)continue;
                    String simple=t.title().split(" / |（")[0];
                    String school=FILTER[ARTS][Math.max(0,family)];
                    rows.add(new Entry(i,simple,school,t.ink(),t.id()+" "+t.title()+school));
                }
            }
            case CUES->{
                var cues=PlayerFolio.cues();
                for(int i=0;i<cues.size();i++){
                    var c=cues.get(i);
                    if(group==1&&!c.whole()||group==2&&c.white()||group==3&&!c.white())continue;
                    rows.add(new Entry(i,c.whole()?c.title():c.name(),c.whole()?"整段":c.title(),
                        c.white()?0xe79145:0x469f94,c.id()+c.title()+c.name()+(c.white()?"白猫":"七侠")));
                }
            }
            case GEAR->{
                if(group==2){
                    for(int i=0;i<PROPS.length;i++)rows.add(new Entry(i,PROPS[i],"",0x509584));
                }else for(var h:QixiaIdentity.values()){
                    rows.add(new Entry(h.ordinal(),group==1?h.cn()+"侠装":h.swordCn(),h.cn(),h.color()));
                }
            }
            case BOOK->{
                for(int i=0;i<SERVICE.length;i++)rows.add(new Entry(i,SERVICE[i],i<2?"练功":i<4?"卷册":i<6||i==8?"演出":"调配",0x559b8b));
            }
        }
        if(!query.isBlank()){
            String q=query.strip().toLowerCase(Locale.ROOT);
            rows.removeIf(row->!row.match().toLowerCase(Locale.ROOT).contains(q));
        }
        return List.copyOf(rows);
    }
}
