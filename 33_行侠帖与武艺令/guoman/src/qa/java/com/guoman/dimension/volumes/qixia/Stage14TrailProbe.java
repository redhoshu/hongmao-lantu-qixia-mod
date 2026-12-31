package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.UUID;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

public final class Stage14TrailProbe {
    private static final InteractionHand MAIN=InteractionHand.MAIN_HAND;
    private static boolean talk(FakePlayer p,QixiaHeroEntity h){
        p.moveTo(h.getX(),h.getY(),h.getZ()-2,0,0);
        p.setShiftKeyDown(false);
        var e=new PlayerInteractEvent.EntityInteract(p,MAIN,h);
        HuanhuanTrail.talk(e);
        return e.isCanceled();
    }
    private static boolean search(FakePlayer p,BlockPos b,boolean crouch){
        p.moveTo(b.getX()+.5,b.getY()+1,b.getZ()+.5,0,90);
        p.setShiftKeyDown(crouch);
        var e=new PlayerInteractEvent.RightClickBlock(p,MAIN,b,new BlockHitResult(b.getCenter().add(0,.5,0),Direction.UP,b,false));
        HuanhuanTrail.examine(e);
        return e.isCanceled();
    }
    public static void run(ServerLevel w){
        var a=HuanhuanTrail.mark(HuanhuanTrail.KNOT);
        var b=HuanhuanTrail.mark(HuanhuanTrail.JADE);
        ShiliGalleryRuntime.forceBuild(w,a.getX(),b.getX());
        verify(w.getBlockState(a).is(Blocks.SMOOTH_STONE) && w.getBlockState(b).is(Blocks.SMOOTH_STONE),
            "jade14-gallery-floor-"+a.toShortString()+"-"+b.toShortString());
        var profile=new GameProfile(UUID.randomUUID(),"JadeWalker");
        var p=new FakePlayer(w,profile);
        var other=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"JadeReader"));
        var h=(QixiaHeroEntity)Stage08Probe.mob(w,"hero_dada");
        h.moveTo(8.5,w.getMaxBuildHeight()-24,10.5,180,0);
        p.setItemInHand(MAIN,new ItemStack(Items.STRING));
        verify(!talk(p,h) && HuanhuanTrail.stage(p)==0,"jade14-preserve-qin");
        p.setItemInHand(MAIN,new ItemStack(Items.BAMBOO));
        verify(talk(p,h) && HuanhuanTrail.stage(p)==1 && !search(p,a,true),"jade14-gate");
        QixiaPlayerData.setIdentity(p,QixiaIdentity.HONGMAO);
        QixiaPlayerData.setChapter(p,2);
        verify(!search(p,b,true)&&!search(p,a,false)&&search(p,a,true)
            && HuanhuanTrail.stage(p)==2 && !search(p,a,true),"jade14-knot-first");
        QixiaPlayerData.setIdentity(other,QixiaIdentity.HONGMAO);
        QixiaPlayerData.setChapter(other,2);
        other.setItemInHand(MAIN,new ItemStack(Items.BAMBOO));
        verify(!search(other,b,true) && talk(other,h) && search(other,a,true)
            && w.getBlockState(a).is(Blocks.SMOOTH_STONE),"jade14-private-clues");
        var respawn=new FakePlayer(w,profile);
        QixiaVolume.onClone(new PlayerEvent.Clone(respawn,p,true));
        respawn.setItemInHand(MAIN,new ItemStack(Items.BAMBOO));
        verify(HuanhuanTrail.stage(respawn)==2 && search(respawn,b,true) && HuanhuanTrail.stage(respawn)==3
            && HuanhuanTrail.stage(other)==2,"jade14-clone-and-recover");
        int before=QixiaPlayerData.reputation(respawn);
        var inv=respawn.getInventory();
        for(int i=1;i<36;i++)inv.setItem(i,new ItemStack(Items.STONE));
        verify(talk(respawn,h) && HuanhuanTrail.stage(respawn)==3 && QixiaPlayerData.reputation(respawn)==before,
            "jade14-full-inventory-retry");
        inv.setItem(8,ItemStack.EMPTY);
        verify(talk(respawn,h) && HuanhuanTrail.stage(respawn)==4 && !talk(respawn,h)
            && inv.countItem(QixiaItems.HUANHUAN.get())==1 && respawn.getMainHandItem().is(Items.BAMBOO)
            && QixiaPlayerData.reputation(respawn)==before+HuanhuanTrail.REWARD,"jade14-one-reward");
        var keepsake=inv.removeItemNoUpdate(8);
        other.setItemInHand(InteractionHand.OFF_HAND,keepsake.copy());
        other.setHealth(10);other.tickCount=200;
        HuanhuanTrail.tick(new PlayerTickEvent.Post(other));
        respawn.setItemInHand(InteractionHand.OFF_HAND,keepsake);
        respawn.setHealth(10);respawn.tickCount=200;
        HuanhuanTrail.tick(new PlayerTickEvent.Post(respawn));
        verify(other.getHealth()==10 && respawn.getHealth()==11,"jade14-wearer-heal");
    }
}
