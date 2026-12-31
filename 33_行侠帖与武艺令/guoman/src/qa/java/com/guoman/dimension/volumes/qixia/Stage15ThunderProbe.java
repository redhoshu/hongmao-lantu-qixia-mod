package com.guoman.dimension.volumes.qixia;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

public final class Stage15ThunderProbe {
    private static final InteractionHand MAIN=InteractionHand.MAIN_HAND, OFF=InteractionHand.OFF_HAND;
    private static boolean tap(FakePlayer p,int n){
        var b=ThunderTrial.mark(n);
        p.moveTo(b.getX()+.5,b.getY()+1,b.getZ()+.5,0,90);
        p.setShiftKeyDown(true);p.setOnGround(true);
        var e=new PlayerInteractEvent.RightClickBlock(p,MAIN,b,new BlockHitResult(b.getCenter().add(0,.5,0),Direction.UP,b,false));
        ThunderTrial.strike(e);
        return e.isCanceled();
    }
    private static FakePlayer player(ServerLevel w,String name){
        var p=new FakePlayer(w,new GameProfile(UUID.randomUUID(),name));
        QixiaPlayerData.setIdentity(p,QixiaIdentity.DABEN);
        QixiaPlayerData.setChapter(p,1);
        return p;
    }
    private static void equip(FakePlayer p,int slot){
        var tmp=p.getMainHandItem();
        p.setItemInHand(MAIN,p.getInventory().getItem(slot));
        p.getInventory().setItem(slot,tmp);
    }
    public static void run(ServerLevel w){
        var old=new LinkedHashMap<BlockPos,BlockState>();
        try{
            // 隔离 QA 世界临时落脚石，结束时恢复。
            for(int n=0;n<4;n++)for(int h=0;h<=3;h++){
                var at=ThunderTrial.mark(n).above(h);
                if(w.getBlockEntity(at)!=null)throw new AssertionError("occupied "+at);
                old.put(at,w.getBlockState(at));
                w.setBlock(at,(h==0?Blocks.SMOOTH_STONE:Blocks.AIR).defaultBlockState(),2);
            }
            var p=player(w,"ThunderKey");
            var other=player(w,"ThunderLoan");
            var staff=QixiaWeaponGrades.staff(QixiaWeaponGrades.Grade.STONE).get();
            var key=QixiaItems.WATER_FIRE.get();
            var sword=QixiaWeaponGrades.swordOf(QixiaIdentity.DABEN,QixiaWeaponGrades.Grade.WOOD).get();
            p.setItemInHand(MAIN,new ItemStack(key));
            verify(!tap(p,0)&&ThunderTrial.step(p)==0,"thunder15-key-not-benlei");
            p.setItemInHand(MAIN,new ItemStack(staff));
            QixiaWines.quaff(p,QixiaWines.byId("qingmei"),1);
            verify(tap(p,0)&&ThunderTrial.step(p)==0 && QixiaWines.drunk(p)==1,"thunder15-drink-locked");
            for(int t=10;t<=110;t+=10){p.tickCount=t;ThunderTrial.tick(new PlayerTickEvent.Post(p));}
            verify(QixiaWines.drunk(p)==0 && tap(p,0) && tap(p,0) && ThunderTrial.step(p)==1
                && p.getMainHandItem().is(staff) && p.getInventory().countItem(key)==1,"thunder15-rest-oath-once");
            equip(p,1);
            other.setItemInHand(MAIN,new ItemStack(QixiaFoeGear.BENLEI_STAFF.get()));
            verify(tap(other,0)&&other.getInventory().getItem(1).is(key),"thunder15-base-staff");
            var backup=other.getMainHandItem();
            other.setItemInHand(MAIN,p.getMainHandItem().copy());
            verify(tap(other,1)&&ThunderTrial.step(other)==1,"thunder15-personal");
            other.setItemInHand(MAIN,backup);
            other.getInventory().removeItemNoUpdate(1);
            verify(tap(other,0)&&tap(other,1)&&ThunderTrial.step(other)==2
                && other.getInventory().countItem(key)==0 && ThunderTrial.step(p)==1,"thunder15-lost-key-no-copy");
            verify(tap(p,3)&&ThunderTrial.step(p)==1,"thunder15-order");
            var flask=new ItemStack(QixiaWineVessels.GOURD.get());
            p.setItemInHand(OFF,flask);
            verify(tap(p,1)&&ThunderTrial.step(p)==1 && p.getOffhandItem()==flask,"thunder15-no-gourd");
            p.setItemInHand(OFF,ItemStack.EMPTY);
            for(var g:QixiaWeaponGrades.Grade.values())if(g!=QixiaWeaponGrades.Grade.TRUE){
                p.getInventory().setItem(5,new ItemStack(QixiaWeaponGrades.gourd(g).get()));
                if(!ThunderTrial.hasGourd(p))throw new AssertionError("unseen flask "+g);
            }
            var box=new ItemStack(Items.SHULKER_BOX);
            box.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(flask)));
            p.getInventory().setItem(5,box);
            verify(tap(p,1)&&ThunderTrial.step(p)==1,"thunder15-packed-and-graded");
            p.getInventory().removeItemNoUpdate(5);
            verify(tap(p,1)&&tap(p,2)&&ThunderTrial.step(p)==3,"thunder15-water-fire");
            int rep=QixiaPlayerData.reputation(p);
            for(int i=2;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE));
            verify(tap(p,3) && ThunderTrial.step(p)==3 && QixiaPlayerData.reputation(p)==rep,"thunder15-retry");
            p.getInventory().removeItemNoUpdate(7);
            verify(tap(p,3) && !tap(p,3) && p.getInventory().countItem(sword)==1
                && QixiaPlayerData.reputation(p)==rep+180 && QixiaPlayerData.flag(p,"qixia:thunder_trial_done")
                && p.getMainHandItem().is(key) && p.getInventory().getItem(1).is(staff),"thunder15-key-sword-reputation");
            var again=new FakePlayer(w,p.getGameProfile());
            QixiaVolume.onClone(new PlayerEvent.Clone(again,p,true));
            again.setItemInHand(MAIN,new ItemStack(staff));
            verify(!tap(again,0)&&ThunderTrial.step(again)==4,"thunder15-death-retains-done");
        }finally{
            old.forEach((b,state)->w.setBlock(b,state,2));
        }
    }
}
