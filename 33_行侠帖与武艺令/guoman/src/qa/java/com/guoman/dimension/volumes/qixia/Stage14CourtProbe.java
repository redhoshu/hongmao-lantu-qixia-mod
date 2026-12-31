package com.guoman.dimension.volumes.qixia;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.*;
import com.mojang.authlib.GameProfile;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

final class Stage14CourtProbe {
    static void run(ServerLevel w){
        var p=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"Parasols"));
        var key=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(QixiaItems.PARASOL.get());
        verify(w.getRecipeManager().byKey(key).isPresent()&&w.getServer().getAdvancements().get(key.withPrefix("recipes/"))!=null,"silk14-recipe");
        var o=new BlockPos(8,w.getMaxBuildHeight()-26,7);var b=o.south(4).above();
        if(!w.isEmptyBlock(b))throw new AssertionError("silk14 occupied");
        var area=new AABB(o).inflate(6);
        var hand=InteractionHand.MAIN_HAND;
        var stack=new ItemStack(QixiaItems.PARASOL.get());stack.setDamageValue(4);
        p.setItemInHand(hand,stack);p.moveTo(Vec3.atBottomCenterOf(o),0,0);
        p.setShiftKeyDown(true);
        var item=stack.getItem();
        item.use(w,p,hand);
        verify(p.isUsingItem()&&SilkParasol.blocking(p,p.getEyePosition().add(0,0,3))
                && !SilkParasol.blocking(p,p.getEyePosition().add(0,0,-3)),"silk14-forward-only");
        p.setOnGround(false);p.setDeltaMovement(0,-.82,.05);p.fallDistance=9;
        item.onUseTick(w,p,stack,71);
        verify(p.getDeltaMovement().y>=-.106&&p.getDeltaMovement().y<0&&p.fallDistance==0,"silk14-descent");
        p.setDeltaMovement(0,.26,.04);item.onUseTick(w,p,stack,70);
        verify(p.getDeltaMovement().y==.26,"silk14-no-updraft");
        p.setDeltaMovement(Vec3.ZERO);
        p.stopUsingItem();p.setShiftKeyDown(false);p.getCooldowns().removeCooldown(item);
        try{
            w.setBlockAndUpdate(b,Blocks.STONE.defaultBlockState());
            verify(item.use(w,p,hand).getResult().consumesAction()&&p.getMainHandItem().isEmpty(),"silk14-hand-to-world");
            var shots=w.getEntitiesOfClass(ParasolFlight.class,area);
            verify(shots.size()==1 && shots.getFirst().getOwner()==p,"silk14-single-server-entity");
            var q=shots.getFirst();
            for(int i=0;i<8&&!q.isRemoved();i++)q.tick();
            verify(q.isRemoved(),"silk14-wall-impact");
            q.settle(b.getCenter());
            var drops=w.getEntitiesOfClass(ItemEntity.class,area,it->it.getItem().is(item));
            verify(drops.size()==1&&drops.getFirst().getItem().getDamageValue()==5,"silk14-durability-single-drop");
            var it=drops.getFirst();it.setNoPickUpDelay();it.playerTouch(p);
            verify(it.isRemoved()&&p.getInventory().items.stream().anyMatch(st->st.is(item)),"silk14-lootable");
            var z=EntityType.ZOMBIE.create(w);
            z.moveTo(Vec3.atBottomCenterOf(o.south(2)),0,0);z.setNoAi(true);w.addFreshEntity(z);
            try{
                var r=ParasolFlight.launch(p,new ItemStack(item),p.getEyePosition(),new Vec3(0,0,1.2),false,false);
                float hp=z.getHealth();
                for(int i=0;i<5&&!r.isRemoved();i++)r.tick();
                verify(z.getHealth()<hp&&r.isRemoved()&&w.getEntitiesOfClass(ItemEntity.class,area,u->u.getItem().is(item)).isEmpty(),"silk14-damage-creative-no-copy");
            }finally{z.discard();}
        }finally{
            w.removeBlock(b,false);
            w.getEntitiesOfClass(ParasolFlight.class,area).forEach(Entity::discard);
            w.getEntitiesOfClass(ItemEntity.class,area,u->u.getItem().is(item)).forEach(Entity::discard);
        }
    }
}
