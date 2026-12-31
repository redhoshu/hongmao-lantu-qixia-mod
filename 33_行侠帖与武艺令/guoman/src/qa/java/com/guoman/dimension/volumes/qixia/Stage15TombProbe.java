package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.*;
import java.util.UUID;
import static net.minecraft.world.InteractionHand.*;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

public final class Stage15TombProbe {
    private static int read(FakePlayer p,BlockPos b,float yaw,float pitch){
        p.moveTo(b.getX()+.5,b.getY()+2,b.getZ()+.5,yaw,pitch);
        QixiaItems.LEFT_MANUAL.get().use(p.level(),p,MAIN_HAND);
        return p.getPersistentData().getInt(SwordTomb.STEP);
    }
    static void run(ServerLevel w){
        var profile=new GameProfile(UUID.randomUUID(),"VioletReader");
        var p=new FakePlayer(w,profile);
        var h=(QixiaHeroEntity)Stage08Probe.mob(w,"hero_shali");
        h.moveTo(5.5,w.getMaxBuildHeight()-23,2.5,180,0);
        p.moveTo(5.5,h.getY(),.5,0,0);
        var sword=new ItemStack(QixiaWeaponGrades.swordOf(QixiaIdentity.SHALI,QixiaWeaponGrades.Grade.WOOD).get());
        p.setItemInHand(MAIN_HAND,sword);
        SwordTomb.teacher(new PlayerInteractEvent.EntityInteract(p,MAIN_HAND,h));
        SwordTomb.teacher(new PlayerInteractEvent.EntityInteract(p,MAIN_HAND,h));
        var scroll=QixiaItems.LEFT_MANUAL.get();
        verify(p.getInventory().countItem(scroll)==1&&p.getMainHandItem().is(sword.getItem()),"tomb15-single-copy");
        p.getInventory().clearContent();
        p.setItemInHand(MAIN_HAND,new ItemStack(Items.BOOK));
        SwordTomb.teacher(new PlayerInteractEvent.EntityInteract(p,MAIN_HAND,h));
        verify(p.getMainHandItem().is(scroll),"tomb15-book-recovery");
        var cave=QixiaScenery.plazaOf(SwordTomb.CAVE);
        var peak=QixiaScenery.plazaOf(SwordTomb.PEAK);
        p.setItemInHand(OFF_HAND,sword.copy());
        verify(read(p,cave,0,0)==1,"tomb15-progress-gate");
        QixiaPlayerData.setIdentity(p,QixiaIdentity.HONGMAO);QixiaPlayerData.setChapter(p,2);
        verify(read(p,peak,0,41)==1&&read(p,cave,0,0)==2,"tomb15-cave-first");
        p.setItemInHand(OFF_HAND,new ItemStack(Items.IRON_SWORD));
        verify(read(p,peak,0,45)==2,"tomb15-offhand-required");
        p.setItemInHand(OFF_HAND,sword.copy());
        verify(read(p,peak,20,50)==3,"tomb15-lower");
        p.getPersistentData().putLong(SwordTomb.UNTIL,w.getGameTime()-1);
        verify(read(p,peak,0,-45)==2,"tomb15-expire");
        int before=QixiaPlayerData.reputation(p);
        verify(read(p,peak,-15,42)==3&&read(p,peak,-15,-30)==4&&read(p,peak,12,0)==4&&read(p,peak,158,0)==5,"tomb15-look-turn");
        verify(read(p,peak,158,0)==5 && QixiaPlayerData.reputation(p)==before+120,"tomb15-one-reward");
        var after=new FakePlayer(w,profile);
        QixiaVolume.onClone(new PlayerEvent.Clone(after,p,true));
        verify(after.getPersistentData().getBoolean(ReverseSword.LEARNED),"tomb15-persistent");
    }
}
