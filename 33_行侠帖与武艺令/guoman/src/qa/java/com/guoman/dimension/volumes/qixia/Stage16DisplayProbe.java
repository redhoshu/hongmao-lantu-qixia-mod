package com.guoman.dimension.volumes.qixia;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;
import static com.guoman.dimension.volumes.qixia.QixiaWineVessels.*;

final class Stage16DisplayProbe {
    private static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    private static final BlockPos BASE=new BlockPos(12,263,12),POS=BASE.above();
    public static class Veto {
        @SubscribeEvent public void forbid(BlockEvent.EntityPlaceEvent e){if(e.getPos().equals(POS))e.setCanceled(true);}
        @SubscribeEvent public void forbidBreak(BlockEvent.BreakEvent e){if(e.getPos().equals(POS))e.setCanceled(true);}
    }
    static List<ItemStack> pieces(){
        List<ItemStack> list=new ArrayList<>();
        list.add(new ItemStack(GOURD.get()));
        for(var tier:QixiaWeaponGrades.Grade.values()){
            if(tier==QixiaWeaponGrades.Grade.TRUE)continue;
            var stack=new ItemStack(QixiaWeaponGrades.gourd(tier).get());
            stack.set(WINE.get(),"nverhong");stack.set(GRADE.get(),2);
            stack.set(SERVINGS.get(),capacityOf(stack)/750-1);
            list.add(stack);
        }
        list.add(new ItemStack(QixiaItems.QIN.get()));
        list.add(new ItemStack(QixiaItems.JADE.get()));
        list.add(new ItemStack(QixiaItems.FAN.get()));
        list.add(new ItemStack(QixiaItems.ANTIDOTE.get()));
        list.add(new ItemStack(QixiaFoeGear.MEDIC_POUCH.get()));
        list.add(new ItemStack(BOTTLE.get()));
        list.add(new ItemStack(BOWL.get()));
        for(String wine:new String[]{"nverhong","zhuyeqing","qingmei","xuepo","shaodaozi","zhuojiu","guihuayun","zuixian"}){
            list.add(bottle(wine));list.add(bowl(wine));
        }
        return list;
    }
    static BlockHitResult top(BlockPos pos){return new BlockHitResult(Vec3.atBottomCenterOf(pos.above()),Direction.UP,pos,false);}
    private static PlayerInteractEvent.RightClickBlock place(FakePlayer p){
        var event=new PlayerInteractEvent.RightClickBlock(p,HAND,BASE,top(BASE));
        NeoForge.EVENT_BUS.post(event);return event;
    }
    private static void pick(FakePlayer p){p.level().getBlockState(POS).useWithoutItem(p.level(),p,top(POS));}
    static void run(ServerLevel w){
        var player=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"Table"));
        player.moveTo(12.5,264,14.5,180,20);player.setShiftKeyDown(true);
        verify(w.isEmptyBlock(BASE)&&w.isEmptyBlock(POS),"display-test-vacant");
        w.setBlockAndUpdate(BASE,Blocks.OAK_PLANKS.defaultBlockState());
        var stacks=pieces();int i=0;
        for(var item:stacks){
            item.set(DataComponents.CUSTOM_NAME,Component.literal("试摆"+i));
            player.setItemInHand(HAND,item.copy());
            var e=place(player);
            if(!e.isCanceled()||!e.getCancellationResult().consumesAction()||!player.getMainHandItem().isEmpty()
              ||!(w.getBlockEntity(POS) instanceof Showpiece.Stand stand))throw new AssertionError("display-place "+item);
            var copy=BlockEntity.loadStatic(POS,w.getBlockState(POS),stand.saveWithFullMetadata(w.registryAccess()),w.registryAccess());
            if(!(copy instanceof Showpiece.Stand after)||!ItemStack.matches(item,after.held()))throw new AssertionError("display-reload "+item);
            pick(player);
            if(!ItemStack.matches(player.getMainHandItem(),item)||!w.isEmptyBlock(POS))throw new AssertionError("display-read "+item);
            i++;
        }
        verify(i==30,"display-14-types-30-forms-data-roundtrip");
        var veto=new Veto();NeoForge.EVENT_BUS.register(veto);
        var bottle=bottle("xuepo");bottle.setCount(3);
        player.setItemInHand(HAND,bottle.copy());
        try{
            place(player);
            verify(w.isEmptyBlock(POS)&&ItemStack.matches(player.getMainHandItem(),bottle),"display-place-veto-preserves-original");
        }finally{NeoForge.EVENT_BUS.unregister(veto);}
        player.getAbilities().instabuild=true;
        place(player);place(player);
        verify(player.getMainHandItem().getCount()==2&&w.getBlockEntity(POS) instanceof Showpiece.Stand,"display-creative-moves-one-never-overwrites");
        player.setItemInHand(HAND,ItemStack.EMPTY);
        NeoForge.EVENT_BUS.register(veto);
        try{
            pick(player);
            verify(player.getMainHandItem().isEmpty()&&w.getBlockEntity(POS) instanceof Showpiece.Stand,"display-break-veto");
        }finally{NeoForge.EVENT_BUS.unregister(veto);}
        w.removeBlock(BASE,false);
        var drops=w.getEntitiesOfClass(ItemEntity.class,new AABB(POS).inflate(1.5));
        verify(w.isEmptyBlock(POS)&&drops.size()==1&&ItemStack.matches(drops.getFirst().getItem(),bottle.copyWithCount(1)),"display-support-one-drop");
        drops.forEach(ItemEntity::discard);
        w.setBlockAndUpdate(BASE,QixiaBrewKeg.KEG.get().defaultBlockState());
        player.setItemInHand(HAND,stacks.getFirst().copy());
        verify(!place(player).isCanceled()&&w.isEmptyBlock(POS),"display-keg-refill-untouched");
        w.removeBlock(BASE,false);
    }
}
