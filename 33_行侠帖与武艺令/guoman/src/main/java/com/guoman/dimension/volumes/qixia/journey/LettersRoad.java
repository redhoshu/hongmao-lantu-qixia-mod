package com.guoman.dimension.volumes.qixia.journey;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
import static com.guoman.dimension.volumes.qixia.boss.QixiaFoeVariant.*;

/** Immutable letters. Campaign clues share the existing objectives, roster and physical landmarks.
 * Selecting another identity cannot replay the one-time meridian gains. */
public final class LettersRoad {
    private LettersRoad(){}
    public static final int FINALE=7, MAIN=8, ALL=127;
    public enum Task { FIGHT, TRACE, PICK, ESCORT, TUNE }
    public record Part(Task kind,String name,List<QixiaFoeVariant> party){}
    private static Part fight(String name,QixiaFoeVariant... foes){return new Part(Task.FIGHT,name,List.of(foes));}
    private static Part task(Task t,String name){return new Part(t,name,List.of());}
    public record Letter(String from,String title,String icon,String site,String story,List<Part> parts,int gate){
        public boolean open(ServerPlayer p){return p.isCreative()||QixiaPlayerData.chapterIndex(p)>=gate;}
        public String place(){return QixiaScenery.titleOf(site);}
        public BlockPos point(){return QixiaScenery.plazaOf(site);}
    }
    private static Letter letter(String from,String title,String icon,String site,String story,Part... parts){
        String key="qixia_"+site;
        int ring=QixiaScenery.refs().stream().filter(s->s.path().equals(key)).findFirst().orElseThrow().ring();
        return new Letter(from,title,icon,key,story,List.of(parts),QixiaRingGuide.RING_CHAPTER_GATE[ring]);
    }
    public static final List<Letter> BOOK=List.of(
        letter("虹猫","火枫截路","hongmao_core","hongmao_villa",
            "火光惊了林中的鸟。你守山路，我带麒麟从溪边走。拦住两拨追兵，记得回来报个平安。",
            fight("截住前哨",LOU_LUO,LOU_LUO,LOU_LUO),fight("斩断追兵",LOU_LUO,LOU_LUO,LOU_LUO)),
        letter("蓝兔","玉蟾守夜","lantu_core","yuchan_palace",
            "宫门外又有脚步声。先挡下探路的两名影卫，再迎战后阵的三人。我的玉铃也许还在他们身上。",
            fight("挡住探路影卫",YING_WEI,YING_WEI),fight("护住宫门",YING_WEI,YING_WEI,YING_WEI)),
        letter("莎丽","客栈疑云","shali_core","jinbianxi_kezhan",
            "窗纸上有个针眼，楼外藏着两名弓手。沿紫痕找到暗哨，蹲下察看，抢在他们报信前出手。",
            task(Task.PICK,"查验紫色暗记"),fight("破弓手伏阵",GONG_SHOU,CHI_HOU,GONG_SHOU)),
        letter("大奔","快活林护运","daben_core","kuailelin",
            "这坛酒是给干娘留的。到金光处接酒，打退劫道的旗兵，再把酒坛稳稳送到下一处。",
            task(Task.PICK,"接过酒坛"),fight("打退劫道旗兵",MO_JIAO_JIN,MO_JIAO_HUO,LOU_LUO),
            task(Task.ESCORT,"把酒送到金光处")),
        letter("跳跳","塔下追风","tiaotiao_core","baota_shan",
            "探子只留了三处青光。我先去引开守卫。依次穿过三处光标，脚程够快就能抢到密信。跑慢了可重来。",
            task(Task.TRACE,"追第一道青光"),task(Task.TRACE,"穿过塔影"),task(Task.TRACE,"截下密信")),
        letter("逗逗","六奇寻药","doudou_core","liuqi_ge",
            "伤员还在等药。依次找到三处药香，在光圈里蹲下半秒便能采好。把药带回来，这一趟不用动剑。",
            task(Task.PICK,"采露珠草"),task(Task.PICK,"取石上苔"),task(Task.PICK,"收药引")),
        letter("达达","竹间回音","dada_core","baicao_gu",
            "竹声里有一小段曲子。到溪边听我弹过，用行笺上的五音或手中的琴应和。弹错了就从头再来。",
            task(Task.TUNE,"听曲应和")),
        letter("七侠","七剑守谷","hongmao_ult","seven_sword_valley",
            "七道信印合成一封急报。守住山谷，破掉旗阵和弓阵，最后亲手击败黑小虎的战影。得胜后七侠会再度传书。",
            fight("破五行阵",MO_JIAO_MU,MO_JIAO_HUO,MO_JIAO_SHUI,MO_JIAO_JIN,MO_JIAO_TU),
            fight("突入弓阵",GONG_SHOU,YING_WEI,GONG_SHOU,LEI_SHOU),fight("决胜谷口",HEI_XIAOHU))
    );
    public record Trail(String title,String clue,String place,BlockPos stand,Part challenge,int left, String missingKind){
        private Trail(String title,String clue,String place,BlockPos stand,Part challenge,int left){
            this(title,clue,place,stand,challenge,left,"");
        }
    }
    private static String home(int anchor){
        for(var who:QixiaIdentity.all())if(who.anchorIndex()==anchor)return QixiaChapters.anchorName(who);
        throw new IllegalArgumentException("No school at "+anchor);
    }
    private static Trail at(String title,String tip,String site,Part challenge,int left){
        String key="qixia_"+site;
        return new Trail(title,tip,QixiaScenery.titleOf(key),QixiaScenery.plazaOf(key),challenge,left);
    }
    public static Trail main(ServerPlayer p){
        var id=QixiaPlayerData.identity(p);
        int ch=QixiaPlayerData.chapterIndex(p);
        if(id==null)return new Trail("初入江湖",QixiaPlayerData.isBandit(p)?"身在魔教，服洗心丹后可改投七侠。":
            "金锭 1、红石 2、纸 3 无序合成身份轮盘，右键选师门。装备武艺令后找七侠学招。","火枫林",QixiaDimension.ANCHORS[0],null,0);
        if(ch>=8)return at("七剑同心","八章已毕。收齐七封行笺，再去七剑山谷守住谷口。","seven_sword_valley",null,0);
        var chapter=QixiaChapters.of(id).get(ch);
        String title=chapter.title();
        for(int i=0;i<chapter.goals().size();i++){
            var g=chapter.goals().get(i);
            int left=g.count()-QixiaChapters.progress(p,chapter.id(),i,g);
            if(left<=0)continue;
            String label=g.desc();
            if(g.kind()==QixiaChapters.Kind.VISIT){
                int n=Integer.parseInt(g.key());
                return new Trail(title,label+"。走进山门前十六格内。",home(n),QixiaDimension.ANCHORS[n],null,left);
            }
            if(ch==0&&g.kind()!=QixiaChapters.Kind.FOE){
                if(p.getInventory().contains(s->s.is(QixiaItems.FATHER_NOTE.get())))
                    return at(title,"手持白猫的家书，右键猫家庄前院的虹猫。回信可以带给白猫。","hongmao_villa",null,left);
                return id==QixiaIdentity.HONGMAO?at(title,"到正殿与蓝兔交谈，或把家书交给虹猫。","yuchan_palace",null,left):
                    at(title,"去猫家庄前院，右键与虹猫交谈。","hongmao_villa",null,left);
            }
            if((ch==1||ch==6)&&g.kind()==QixiaChapters.Kind.TOKEN){
                return new Trail(title,"回到本门故地，可在此补领遗失的信物。",home(id.anchorIndex()),QixiaDimension.anchorOf(id),null,left,ch==1?QixiaItems.KIND_SUISHEN:QixiaItems.KIND_XINYIN);
            }
            String tip=label+"。可寻常驻敌手，或到此迎战。最后一击须由你打出。";
            return switch(ch){
                case 0,6 -> at(title,tip,"hongmao_villa",fight("林间追兵",LOU_LUO,LOU_LUO,LOU_LUO),left);
                case 2 -> at(title,"影卫身上有蓝兔的玉铃。亲手击退影卫，还差 "+left+"。","yuchan_palace",
                    fight("宫门影卫",YING_WEI,YING_WEI,YING_WEI),left);
                case 3 -> at(title,"宫西有猪无戒坐镇。可在宫前约擂台战影，最后一击须由你打出。","yuchan_palace",
                    fight("擂台战影",ZHU_WUJIE),left);
                case 4 -> at(title,tip,"zhaozedi",g.key().equals("ying_wei")?
                    fight("沼泽影卫",YING_WEI,YING_WEI):fight("少主战影",HEI_XIAOHU),left);
                case 5 -> at(title,"击败客栈东侧的牛旋风或他的战影，夺回奔雷剑残片。","jinbianxi_kezhan",
                    fight("双斧战影",NIU_XUANFENG),left);
                default -> at(title,"黑心虎守在崖前。可在此唤战。准备好补给和真气，最后一击须由你打出。","heihu_ya",null,left);
            };
        }
        return new Trail(title,"本章目标已完成，等候结算。","",QixiaDimension.anchorOf(id),null,0);
    }
}