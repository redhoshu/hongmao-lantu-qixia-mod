package com.guoman.dimension.volumes.qixia;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage14JadeProbe {
    static void run(ServerLevel w){
        var jade=QixiaItems.JADE.get();
        verify(jade instanceof JadeItem,"jade14-registered");
        for(int i=0;i<5;i++){
            var p=new FakePlayer(w,new GameProfile(java.util.UUID.randomUUID(),"Jade"+i));
            p.moveTo(8.5,w.getMaxBuildHeight()-22,8.5,0,0);
            p.setOnGround(true);
            p.setShiftKeyDown(true);
            var stack=new ItemStack(jade);
            p.setItemInHand(MAIN_HAND,stack);
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,260));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,260));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,260));
            QixiaQi.set(p,90);
            verify(jade.use(w,p,MAIN_HAND).getResult().consumesAction()&&p.isUsingItem(),"jade14-start-"+i);
            for(int t=0;t<JadeItem.DURATION&&p.isUsingItem();t++){
                p.tickCount++;
                if(t==22){
                    if(i==0){p.releaseUsingItem();break;}
                    if(i==1)p.setPos(p.getX()+.11,p.getY(),p.getZ());
                    if(i==2)p.hurtTime=9;
                    if(i==3)p.setShiftKeyDown(false);
                }
                jade.onUseTick(w,p,stack,JadeItem.DURATION-t);
            }
            if(i<4){
                verify(!p.isUsingItem()&&QixiaQi.get(p)==90&&p.hasEffect(MobEffects.WEAKNESS)&&p.getCooldowns().isOnCooldown(jade),"jade14-break-"+i);
            }else{
                jade.finishUsingItem(stack,w,p);p.stopUsingItem();
                verify(QixiaQi.get(p)==100&&!p.hasEffect(MobEffects.WEAKNESS)&&!p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                    &&p.hasEffect(MobEffects.MOVEMENT_SPEED)&&stack.getCount()==1,"jade14-regain-cleanse-limit");
                verify(p.getCooldowns().isOnCooldown(jade)&&!jade.use(w,p,MAIN_HAND).getResult().consumesAction(),"jade14-once");
            }
        }
    }
}
