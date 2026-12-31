package com.guoman.dimension.volumes.qixia.journey;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryCatalog;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The three rows use the same 1..21 order and the same price as the existing codex slips. */
public final class Keepsakes {
    private Keepsakes(){}
    public static final int PRICE=3, FLUTE=21;
    public static final List<QixiaIdentity> PEOPLE=QixiaIdentity.all();
    private static final String[] IDS=new String[FLUTE];
    static {
        for(int n=0;n<FLUTE;n++)IDS[n]=PEOPLE.get(n/3).tokenItemId(QixiaItems.TOKEN_KINDS[n%3]);
    }
    public static ItemStack kept(int n){
        return n<0||n>=FLUTE?ItemStack.EMPTY:QixiaItems.token(IDS[n]).get().getDefaultInstance();
    }
    static int collected(ServerPlayer p){
        var bag=QixiaPlayerData.tokens(p);
        int flags=0;
        for(int n=0;n<FLUTE;n++)if(bag.getBoolean(IDS[n]))flags|=1<<n;
        return flags;
    }
    static int known(ServerPlayer p){
        int flags=0;
        for(int i=0;i<PEOPLE.size();i++){
            var h=PEOPLE.get(i);
            if(QixiaBestiaryCatalog.unlocked(p,QixiaBestiaryCatalog.ofIdentity(h)))flags|=1<<i;
        }
        return flags;
    }
    static String buy(ServerPlayer p,int slot){
        if(slot<0||slot>FLUTE)return "没有这张信物签。";
        if(p.containerMenu!=p.inventoryMenu||!p.inventoryMenu.getCarried().isEmpty())return "请先收好手里的物品。";
        if(RoadBattle.active(p)||Journey.data(p).contains("mark")||Journey.data(p).contains("tune"))return "先完成当前一步。";
        boolean whistle=slot==FLUTE;
        if(whistle&&(!QixiaPlayerData.flag(p,QixiaCodex.MOUNT_FLAG)||Integer.bitCount(collected(p))<FLUTE))
            return "先集齐二十一件信物。";
        if(whistle&&p.getInventory().countItem(QixiaItems.YULIN_WHISTLE.get())>0)return "玉麒麟笛还在背包里。";
        if(!whistle&&QixiaPlayerData.hasToken(p,IDS[slot]))return "这件信物已收录。";
        if(p.getInventory().getFreeSlot()<0)return "请先腾出一个背包空位。";
        String result=whistle?QixiaCodex.restoreWhistle(p):QixiaCodex.redeem(p,IDS[slot],PRICE);
        if(whistle?p.getInventory().countItem(QixiaItems.YULIN_WHISTLE.get())>0:QixiaPlayerData.hasToken(p,IDS[slot])){
            Journey.dirty(p);Journey.sound(p,1.31f);p.containerMenu.broadcastChanges();
        }
        return result==null?"信物已收录。":result;
    }
}
