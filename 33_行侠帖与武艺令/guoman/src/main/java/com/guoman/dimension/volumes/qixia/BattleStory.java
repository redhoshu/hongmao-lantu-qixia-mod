package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.fx.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;

/** Progress and rewards belong to the chapter system. These cues only tell its story. */
public final class BattleStory {
    private BattleStory(){}
    private static final String[] VOWS={
        "虹猫  ·  父亲，我会把大家带回来。","蓝兔  ·  玉蟾宫的灯还亮着，我们回去吧。",
        "莎丽  ·  这一次，紫云认出了我的手。","大奔  ·  干娘，听见这一声雷了吗？",
        "跳跳  ·  终于能在日头底下和你们并肩了。","逗逗  ·  一个也不许落下，都跟我回去。",
        "达达  ·  竹林有风了，家人还在等我。"};
    public static String verse(QixiaChapters.Chapter ch,QixiaIdentity hero,boolean end){
        return switch(ch.id()){
            case "S1"->end?"夜尽了。火枫林深处传来第二道剑鸣。":"白猫  ·  沿山道走，去找散落的六剑。";
            case "S2"->end?"玉铃响过三声，山门外终于静了。":"蓝兔  ·  宫门交给我，你去找回玉铃。";
            case "S3"->end?"擂台鼓歇，山下的聘礼无人再提。":"擂台上只分胜负。留意脚下的圈。";
            case "S4"->end?"奔雷残片在掌心震动，七剑相应。":"山谷里有两道雷声，第二道来自牛旋风。";
            case "S5"->end?VOWS[hero.ordinal()]:"麒麟在石台上等你。别让血月吞没它。";
            case "E1"->end?hero.swordCn()+"轻鸣，随身旧物重归故主。":hero.cn()+"  ·  回一趟旧地，找回遗落的东西。";
            case "E2"->end?"黑小虎的残影散了，"+hero.swordCn()+"终于归于平静。":"残影中有一道黑风。等它落地，再还手。";
            default->end?VOWS[hero.ordinal()]:"心印在手。回身看看，还有谁需要你守护。";
        };
    }
    public static void chapter(ServerPlayer p,QixiaChapters.Chapter ch,int index,boolean end){
        var hero=QixiaPlayerData.identity(p);if(hero==null)return;
        Beat.tell(p,Beat.SCENE,null,end?58:66,end?0xfed18b:0x9ce8db,
            (end?"卷末  ·  ":"第 "+(index+1)+" 章  ·  ")+ch.title(),verse(ch,hero,end));
        if(end)QixiaFx.ring(p.serverLevel(),p.position(),1.2,21,hero.color(),p.getY()+.32f,.18f);
    }
    public static void tiger(ServerPlayer p,int index){
        String[] head={"黑虎崖  ·  虎影初现","暗劲  ·  第二幕","七剑归心  ·  终幕","七剑归鞘"};
        String[] line={"蓝兔  ·  他要扑过来了，看脚下！","大奔  ·  让开火线，影卫交给我！",
                        "跳跳  ·  啸声有空隙，靠近内圈！","云开月白，林间又有了麒麟的足音。"};
        Beat.tell(p,Beat.SCENE,null,index==3?62:42,index==3?0xffd176:0xffae86,head[index],line[index]);
        p.playNotifySound(index==3?SoundEvents.AMETHYST_BLOCK_CHIME:SoundEvents.NOTE_BLOCK_BELL.value(),
            SoundSource.PLAYERS,.78f,.72f+.13f*index);
    }
    public static void milestone(ServerPlayer p,String variant){
        String text=switch(variant){
            case "hei_xiaohu"->"残影退去，试炼还差哪一步？";
            case "niu_xuanfeng"->"落雷处似乎有半片剑身在发光。";
            case "ying_wei"->"山口已清，听远处的玉铃。";
            default->"身后的路安全了。";
        };
        Beat.tell(p,Beat.SCENE,null,40,0x98dfce,"战局已定",text);
    }
}
