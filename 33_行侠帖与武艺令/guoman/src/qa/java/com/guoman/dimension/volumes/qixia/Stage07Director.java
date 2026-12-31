package com.guoman.dimension.volumes.qixia;
import net.minecraft.server.level.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.fx.Beat;
import net.neoforged.api.distmarker.Dist;

@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class Stage07Director {
    static volatile int frame;
    static volatile boolean ready;
    static Vec3 back;
    static BlockPos floor;
    static QixiaFoeEntity foe;
    static ItemStack held;
    static BossDance dance;
    static float rx,ry;
    @SubscribeEvent public static void tick(ServerTickEvent.Post e){
        if(!Boolean.getBoolean("guoman.qaPreview") || !ready || !e.getServer().isSingleplayer())return;
        var p=e.getServer().getPlayerList().getPlayers().getFirst();
        var level=p.serverLevel();
        int n=frame+1;
        if(n==1){
            back=p.position();rx=p.getXRot();ry=p.getYRot();held=p.getMainHandItem();
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            floor=new BlockPos(p.getBlockX()+19,230,p.getBlockZ()+8);
            for(int x=-8;x<=8;x++)for(int z=-6;z<=13;z++){
                var loc=floor.offset(x,0,z);
                var block=(z==-6||z==13||Math.abs(x)==8)?Blocks.DEEPSLATE_TILES:
                    (x==0 || z==4)?Blocks.CHISELED_STONE_BRICKS:Blocks.STONE_BRICKS;
                level.setBlock(loc,block.defaultBlockState(),2);
                if(Math.abs(x)==8 && z%4==0 || Math.abs(x)==5 && z==13){
                    for(int h=1;h<=4;h++)level.setBlock(loc.above(h),(h==4?Blocks.DARK_PRISMARINE:Blocks.MANGROVE_LOG).defaultBlockState(),2);
                    level.setBlock(loc.above(5),Blocks.LANTERN.defaultBlockState(),2);
                }
            }
            p.teleportTo(level,floor.getX()+.5,231,floor.getZ()+.5,0f,7f);
            p.fallDistance=0;
            foe=QixiaFoeEntities.type(QixiaFoeVariant.HEI_XIAOHU).create(level);
            foe.moveTo(p.getX(),231,p.getZ()+6,180,0);foe.yBodyRot=foe.yHeadRot=180;
            foe.setNoAi(true);level.addFreshEntity(foe);foe.setTarget(p);
            dance=new BossDance();
        }
        if(n==9)BattleStory.chapter(p,QixiaChapters.of(QixiaIdentity.LANTU).get(0),0,false);
        if(n==44)dance.tick(foe,level);
        if(n==53){
            if(!dance.charging())throw new AssertionError("no live windup");
            p.teleportTo(level,floor.getX()+3.7,231,floor.getZ()+.5,26,7);
        }
        if(n>44 && n<=60)dance.tick(foe,level);
        if(n==62){
            if(dance.step()!=1)throw new AssertionError("live boss step");
            System.out.println("QA06-PASS drama-boss-frame");
            foe.discard();
            p.teleportTo(level,floor.getX()+.5,231,floor.getZ()+.5,0f,7f);
            foe=QixiaFoeEntities.type(QixiaFoeVariant.LOU_LUO).create(level);
            foe.moveTo(p.getX(),231,p.getZ()+2.6,180,0);foe.yBodyRot=foe.yHeadRot=180;
            foe.setNoAi(true);level.addFreshEntity(foe);
            QixiaFoeGrade.SHI_FEN_CHANG_JIAN.apply(foe);
            foe.setHealth(foe.getMaxHealth()*.23f);
        }
        if(n==74){
            QixiaActions.pressure(foe,56);
            DuelFlow.feedback(p,foe,3,0);
        }
        if(n==89){
            p.setShiftKeyDown(true);
            if(QixiaActions.strike(p,foe)||!DuelFlow.busy(p))throw new AssertionError("live begin "+p.distanceTo(foe));
            p.setShiftKeyDown(false);
        }
        if(n==104){
            if(!foe.isDeadOrDying())throw new AssertionError("live contact "+foe.getHealth());
            System.out.println("QA06-PASS drama-live-finish");
        }
        if(n==118){
            if(DuelFlow.busy(p))throw new AssertionError("live recovery");
            if(!foe.isRemoved())foe.discard();
            p.setItemInHand(InteractionHand.MAIN_HAND,held);
            p.teleportTo(level,back.x,back.y,back.z,ry,rx);
            ready=false;
            System.out.println("QA06-PASS drama-live-release");
        }
        frame=n;
    }
}
