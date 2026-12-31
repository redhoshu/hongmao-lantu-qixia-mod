package com.guoman.dimension.nativeqa;

import com.guoman.dimension.client.rig.*;
import com.guoman.dimension.volumes.qixia.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import static com.guoman.dimension.nativeqa.UnionProbe.*;

/** A scratch client follows a held seal from a locked use into an actual site, then returns. */
final class UnionMemoryProbe {
    static final boolean active=mode.startsWith("memoryscroll");
    static volatile int phase;
    static int frames,elapsed;
    static String issue="";
    static ItemStack previous;
    static Tag tokens,chapter;
    static final String site="qixia_seven_sword_valley";
    static void to(int next){
        log("memory "+phase+" -> "+next);
        frames=0;phase=next;
    }
    static void server(ServerPlayer p){
        if(!started)return;
        var tag=p.getPersistentData();
        if(phase==0){
            var level=p.getServer().getLevel(QixiaDimension.DIMENSION);
            if(level==null){issue="missing qixia";to(90);return;}
            var pos=QixiaScenery.refs().stream().filter(r->r.path().equals(site)).findFirst().orElseThrow().center();
            previous=p.getMainHandItem().copy();tokens=tag.get(QixiaPlayerData.TOKENS);chapter=tag.get(QixiaPlayerData.CHAPTER);
            tag.remove(QixiaPlayerData.TOKENS);
            QixiaPlayerData.setChapter(p,8);
            var id=QixiaIdentity.DADA.tokenItemId(QixiaItems.KIND_XINYIN);
            QixiaPlayerData.grantToken(p,id);
            p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.token(id).get()));
            p.teleportTo(level,pos.getX()+.5,pos.getY()+21,pos.getZ()+.5,0,0);
            p.setGameMode(GameType.SURVIVAL);
            p.setNoGravity(true);
            p.setDeltaMovement(0,0,0);
            p.fallDistance=0;p.inventoryMenu.broadcastChanges();
            log("memory dimension="+level.dimension().location()+" site="+pos+" count="+QixiaUnionMemory.at(pos));
            to(1);
        }
        if(phase>0&&phase<10){
            p.setDeltaMovement(0,0,0);p.fallDistance=0;
            if(QixiaUltimatePerformance.active(p))issue="preview changed combat";
        }
        if(phase==3){
            for(var owner:QixiaIdentity.all())QixiaPlayerData.grantToken(p,owner.tokenItemId(QixiaItems.KIND_XINYIN));
            p.inventoryMenu.broadcastChanges();
            to(4);
        }
        if(phase==6){
            if(p.getCooldowns().isOnCooldown(p.getMainHandItem().getItem()))return;
            p.setShiftKeyDown(true);
            QixiaUnionMemory.use(p,InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            to(7);
        }
        if(phase==9){
            if(p.getMainHandItem().getCount()!=1)issue="consumed seal";
            p.getCooldowns().removeCooldown(p.getMainHandItem().getItem());
            if(previous!=null)p.setItemSlot(EquipmentSlot.MAINHAND,previous);
            tag.remove(QixiaPlayerData.TOKENS);tag.remove(QixiaPlayerData.CHAPTER);
            if(tokens!=null)tag.put(QixiaPlayerData.TOKENS,tokens);
            if(chapter!=null)tag.put(QixiaPlayerData.CHAPTER,chapter);
            p.setGameMode(GameType.CREATIVE);p.setNoGravity(false);p.fallDistance=0;
            p.getAbilities().flying=true;p.onUpdateAbilities();
            p.teleportTo(p.getServer().overworld(),144.5,226,-2.15,180,-9);
            to(10);
        }
    }
    static void client(Minecraft mc){
        if(++elapsed>1300&&phase<9){issue="timeout phase "+phase;to(9);}
        if(phase==90){end(mc,false,issue);return;}
        if(phase==10&&mc.player.isCreative()&&mc.level.dimension()==net.minecraft.world.level.Level.OVERWORLD){
            end(mc,issue.isEmpty(),"seal gate, film, personal field and return "+issue);return;
        }
        if(mc.level.dimension()!=QixiaDimension.DIMENSION||mc.player.isCreative()||phase==0)return;
        frames++;
        if(phase==1&&frames>=25&&mc.screen==null&&mc.player.getMainHandItem().getItem() instanceof QixiaItems.QixiaTokenItem){
            mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);to(2);
        }else if(phase==2&&frames>14){
            if(UnionStage.current()!=null||UnionField.pending()){issue="viewer open with missing seals";to(9);return;}
            shot(mc,0);to(3);
        }else if(phase==4&&frames>10){
            mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);to(5);
        }else if(phase==5&&UnionStage.current()!=null){
            var s=UnionStage.current();
            if(!s.isScroll()||s.broken()||s.first()!=6249||s.limit()!=7250){issue="wrong chapter";s.onClose();to(9);return;}
            if(s.index()>=6275&&!s.paused())s.seek(6525,true);
            else if(s.index()==6525&&s.paused()){
                shot(mc,1);s.onClose();to(6);
            }
        }else if(phase==7&&UnionField.seats(mc.player.getId())==7&&frames>67){
            shot(mc,2);to(8);
        }else if(phase==8&&frames>=61&&!UnionField.pending())to(9);
    }
}
