package com.guoman.dimension.volumes.qixia.journey;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.prologue.EndVow;
import net.minecraft.server.level.ServerPlayer;
import static com.guoman.dimension.volumes.qixia.prologue.EndVisitor.*;

/** Advice only. The introduction, mirror recipe and progress flags stay with EndVow and EndGuest. */
public final class Trailhead {
    private Trailhead(){}
    public static String approach(ServerPlayer p){
        if(QixiaDimension.inDimension(p))return "";
        if(p.getInventory().contains(i->i.is(QixiaItems.MIRROR.get())))
            return "右键同心镜打开圆门，在门心站定。进门后再用镜子可回到来处。";
        var at=EndVow.position(p);
        String spot=at==null?"末地主岛":"末地 "+EndVow.coords(at);
        return switch(EndVow.step(p)){
            case DUE -> "回到末地主岛，在空地站稳。看完白猫演武，等虚空裂开。";
            case PLAY -> "回到"+spot+"，看完白猫演武，等他从裂隙落下。";
            case FALL,WOUNDED -> "去"+spot+"找受伤的白猫。手持金苹果或附魔金苹果，靠近右键交给他。";
            case EATING -> "白猫正在运功疗伤。留在"+spot+"附近，等他告诉你铸镜地点。";
            case SITE -> "在"+spot+"铸镜。带"+EndVow.BILL+"，手持金锭右键星阵。";
            case FORGING -> "回到"+spot+"，等同心镜成形，背包留一格。";
            case COMPLETE -> "找到你的同心镜。若已遗失，手持镜坯右键"+spot+"的星阵重铸。";
            default -> "亲手击败末影龙，回到末地主岛看白猫演武。带一个金苹果，等他落地再交给他。";
        };
    }
    public static String lesson(ServerPlayer p){
        if(QixiaPlayerData.isBandit(p))return "身在魔教，七侠行笺暂不开放。若要改投七侠，先服洗心丹。";
        String approach=approach(p);
        String choose=p.getInventory().contains(s->s.is(QixiaItems.WHEEL.get()))?
            "右键七侠身份轮盘选择师门，领剑和武艺令。":"金锭 1、红石 2、纸 3 无序合成身份轮盘，右键选择师门。";
        return (approach.isEmpty()?"":approach+" ")+choose+" 去火枫林找虹猫，手持家书交信，或与别派侠客交谈。";
    }
    public static String open(ServerPlayer p,int op){
        if(p.isSpectator()||!p.isAlive()||p.containerMenu!=p.inventoryMenu||
            !p.inventoryMenu.getCarried().isEmpty()||p.isSleeping())return "请先放下手头的物品。";
        if(op==RoadMail.ATLAS){
            if(!p.getInventory().contains(i->i.is(QixiaItems.MAP.get())))return "纸 4、墨囊 1、指南针 1 合成七剑山河图。";
            QixiaAtlasMenu.open(p);
        }else if(op==RoadMail.SCHOOL){
            if(!p.getInventory().contains(i->i.is(QixiaItems.WHEEL.get())))return "金锭 1、红石 2、纸 3 合成身份轮盘。";
            if(QixiaIdentityService.settled(p))return "已有阵营。改投师门要先服洗心丹。";
            QixiaWheelItem.QixiaWheel.open(p);
        }
        return "";
    }
}
