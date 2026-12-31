package com.guoman.dimension.volumes.qixia;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage14SongProbe {
    static void run(ServerLevel w){
        var p=new FakePlayer(w,new GameProfile(java.util.UUID.randomUUID(),"SongTest"));
        var qin=QixiaItems.QIN.get();
        verify(!QinItem.recite(p,0),"song14-empty-hand");
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(qin));
        verify(!QinItem.recite(p,-1)&&!QinItem.recite(p,8),"song14-range");
        p.startUsingItem(InteractionHand.OFF_HAND);
        verify(!QinItem.recite(p,1),"song14-combat-excluded");
        p.stopUsingItem();
        p.moveTo(8.5,w.getMaxBuildHeight()-45,8.5,0,0);QixiaQi.set(p,0);
        var zombie=EntityType.ZOMBIE.create(w);
        try{
            zombie.moveTo(p.getX(),p.getY(),p.getZ()+2,180,0);
            w.addFreshEntity(zombie);
            float hp=zombie.getHealth();
            for(int i=0;i<8;i++){
                p.tickCount++;
                verify(QinItem.recite(p,i) && !QinItem.recite(p,i),"song14-once-"+i);
            }
            verify(zombie.getHealth()==hp && !p.getCooldowns().isOnCooldown(qin) && QixiaQi.get(p)==0 &&
                    !p.isUsingItem(),"song14-free-no-hit");
        }finally{zombie.discard();}
    }
}
