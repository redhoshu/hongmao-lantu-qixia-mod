package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.*;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

/** The same key request and tick used in play, on a cleared disposable sky lane. */
public final class Stage13WuxiaProbe {
    private Stage13WuxiaProbe(){}
    private static FakePlayer actor(ServerLevel w,BlockPos p,boolean air,boolean shift){
        var a=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"Yanzi"));
        QixiaPlayerData.setIdentity(a,QixiaIdentity.HONGMAO);
        a.setPos(Vec3.atBottomCenterOf(p).add(0,air?1:0,0));
        a.setYRot(0);a.setXRot(0);a.setOnGround(!air);a.setShiftKeyDown(shift);
        a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(QixiaItems.BAMBOO.get()));
        return a;
    }
    public static void run(ServerLevel w){
        w.getChunk(0,0);
        var p=new BlockPos(8,w.getMaxBuildHeight()-16,8);
        long t=w.getGameTime();
        var from=p.offset(-2,-1,-4);
        var to=p.offset(2,-1,5);
        for(var b:BlockPos.betweenClosed(from,to.above(6)))
            if(!w.isEmptyBlock(b))throw new AssertionError("occupied lane "+b);
        if(!w.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new net.minecraft.world.phys.AABB(p).inflate(5)).isEmpty())throw new AssertionError("occupied sparring lane");
        var foe=EntityType.ZOMBIE.create(w);
        var peaceful=EntityType.COW.create(w);
        try {
            for(var b:BlockPos.betweenClosed(from,to))w.setBlock(b,Blocks.STONE.defaultBlockState(),3);
            var leap=actor(w,p,false,false);
            verify(WuxiaStep.request(leap) && leap.getDeltaMovement().y>.55
                    && !WuxiaStep.request(leap) && QixiaActions.energy(leap,t)==82,"step-rise-cost-once");
            QixiaActions.cancel(leap);
            var dodge=actor(w,p,false,true);
            verify(WuxiaStep.request(dodge) && dodge.getDeltaMovement().z<-.6
                    && QixiaActions.energy(dodge,t)==85,"step-backstep");
            QixiaActions.cancel(dodge);
            var low=actor(w,p,false,false);
            w.setBlock(p.above(2),Blocks.STONE.defaultBlockState(),3);
            verify(!WuxiaStep.request(low) && QixiaActions.energy(low,t)==100,"step-ceiling-no-debit");
            w.removeBlock(p.above(2),false);
            var music=actor(w,p,false,false);
            music.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(QixiaItems.QIN.get()));
            verify(!WuxiaStep.request(music),"step-yields-to-qin");
            foe.setNoAi(true);
            foe.setPos(Vec3.atBottomCenterOf(p.south(2)));
            w.addFreshEntity(foe);
            peaceful.setNoAi(true);
            peaceful.setPos(Vec3.atBottomCenterOf(p.east()));
            w.addFreshEntity(peaceful);
            var cut=actor(w,p,true,false);
            verify(w.getEntity(foe.getUUID())==foe && w.getEntity(peaceful.getUUID())==peaceful,"step-visible");
            verify(WuxiaStep.enemy(cut,foe),"step-foe");
            verify(WuxiaStep.weapon(cut.getMainHandItem()),"step-weapon");
            verify(!WuxiaStep.enemy(cut,peaceful) && WuxiaStep.request(cut)
                    && cut.getDeltaMovement().z>.3 && Math.abs(cut.getDeltaMovement().x)>.08,"step-pass-lateral");
            float health=foe.getHealth();
            QixiaActions.tick(cut,t+3);
            var once=foe.getHealth();
            foe.invulnerableTime=0;
            QixiaActions.tick(cut,t+4);
            verify(once<health && foe.getHealth()==once,"step-cut-delayed-single-contact");
            QixiaActions.cancel(cut);
            var dive=actor(w,p,true,true);
            verify(WuxiaStep.request(dive) && dive.getDeltaMovement().y<-.7,"step-dive");
            QixiaActions.tick(dive,t+1);
            verify(foe.getHealth()==once,"step-no-midair-burst");
            dive.setPos(Vec3.atBottomCenterOf(p));dive.setOnGround(true);
            QixiaActions.tick(dive,t+3);
            verify(foe.getHealth()<once && peaceful.getHealth()==peaceful.getMaxHealth(),"step-landing-hostile-only");
            QixiaActions.cancel(dive);
            var home=actor(w.getServer().overworld(),p,false,false);
            verify(!WuxiaStep.request(home),"step-dimension-only");
        } finally {
            if(foe!=null)foe.discard();
            if(peaceful!=null)peaceful.discard();
            if(w.getBlockState(p.above(2)).is(Blocks.STONE))w.removeBlock(p.above(2),false);
            for(var b:BlockPos.betweenClosed(from,to))
                if(w.getBlockState(b).is(Blocks.STONE))w.removeBlock(b,false);
        }
    }
}
