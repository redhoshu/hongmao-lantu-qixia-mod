package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.bestiary.*;
import com.guoman.dimension.volumes.qixia.cast.*;
import com.guoman.dimension.volumes.qixia.maid.*;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

@net.neoforged.fml.common.EventBusSubscriber(modid="guoman",value=net.neoforged.api.distmarker.Dist.DEDICATED_SERVER)
public final class Stage06Probe {
    private static final List<QixiaMaidEntity> friends=new ArrayList<>();
    @net.neoforged.bus.api.SubscribeEvent public static void entity(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event){
        if(event.getEntity() instanceof QixiaMaidEntity maid)friends.add(maid);
    }
    static void run(ServerLevel level) {
        var player=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"Lotus"));
        var pos=new BlockPos(8,level.getMaxBuildHeight()-24,8);
        player.setPos(pos.getCenter());player.tickCount=100;
        var hand=InteractionHand.MAIN_HAND;
        QixiaPlayerData.setIdentity(player,QixiaIdentity.LANTU);
        var menu=new QixiaBestiaryMenu(8,player.getInventory(),player);
        verify(menu.rows().size()==FieldIndex.size() && menu.row("minecraft:cow")==null
                && menu.row("item/minecraft:diamond")==null && menu.row("qixia_hero_lantu")!=null,
                "index-custom-only-"+menu.rows().size());
        var cow=FieldIndex.byType(EntityType.COW);
        verify(cow==null && FieldIndex.byItem(Items.DIAMOND)==null
                && FieldIndex.xp(5)>FieldIndex.xp(4),"external-content-denied");
        var sheep=EntityType.SHEEP.create(level);sheep.setPos(pos.getCenter().add(1,0,0));
        player.setShiftKeyDown(true);player.setItemInHand(hand,new ItemStack(QixiaItems.BESTIARY.get()));
        int xp=player.totalExperience;
        for(int i=0;i<2;i++)QixiaBestiaryEvents.onObserve(
            new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract(player,hand,sheep));
        verify(player.totalExperience==xp && FieldIndex.count(player)==0,"external-observation-denied");
        player.setShiftKeyDown(false);player.setItemInHand(hand,ItemStack.EMPTY);
        int count=0;
        for(var e:FieldIndex.all()){
            if(e.item())continue;
            var doc=BestiaryDetails.collect(player,e);
            if(doc.length()>28000)throw new AssertionError("page size "+e.id());
            if(doc.contains("\"partial\":true"))System.out.println("QA06-NOTE partial "+e.id());
            count++;
        }
        verify(count==FieldIndex.all().stream().filter(e->!e.item()).count(),"query-all-creatures-"+count);
        QixiaPlayerData.setFlag(player,QixiaSwordFlight.LEARNED_KEY,true);
        player.getAbilities().mayfly=false;
        verify(QixiaSwordFlight.start(player)&&player.getAbilities().flying && player.getAbilities().mayfly,"flight-start");
        QixiaSwordFlight.clear(player);
        verify(!player.getAbilities().flying && !player.getAbilities().mayfly && !QixiaSwordFlight.flying(player),"flight-reset");
        player.getAbilities().mayfly=true;
        QixiaSwordFlight.start(player);QixiaSwordFlight.clear(player);
        verify(player.getAbilities().mayfly&&!player.getAbilities().flying,"flight-external-grant");
        for(var role:List.of(QixiaCastRole.MA_SANNIANG,QixiaCastRole.MO_JIAO_XIAOBING)){
            var cast=QixiaCastEntities.type(role).create(level);
            cast.setPos(pos.getCenter().add(1,0,0));level.addFreshEntity(cast);
            verify(QixiaFactionRules.hostile(player,cast),"faction-before-"+role);
            player.setItemInHand(hand,new ItemStack(QixiaMaidItems.CAKE.get(),2));
            cast.mobInteract(player,hand);
            System.out.println("QA06-RECRUIT added="+friends.size()+" cost="+player.getItemInHand(hand).getCount()+" removed="+cast.isRemoved());
            verify(cast.isRemoved()&&friends.size()==1&&player.getItemInHand(hand).getCount()==1,"convert-once-"+role);
            var m=friends.getFirst();
            verify(player.getUUID().equals(m.getOwnerUUID())&&QixiaFactionRules.friendly(m,player)&&m.model().name().equals(role.name()),"owned-ally-"+role);
            player.setItemInHand(hand,new ItemStack(Items.DIAMOND_BOOTS));
            m.mobInteract(player,hand);
            verify(m.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).is(Items.DIAMOND_BOOTS) && player.getItemInHand(hand).isEmpty(),"wear-owner-fit-"+role);
            player.setShiftKeyDown(true);player.setItemInHand(hand,new ItemStack(Items.STICK));
            m.mobInteract(player,hand);
            verify(m.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).isEmpty() && player.getInventory().countItem(Items.DIAMOND_BOOTS)>0,"wear-owner-reclaim-"+role);
            player.setShiftKeyDown(false);
            m.insertIntoBag(new ItemStack(Items.EMERALD,3));
            player.setItemInHand(hand,ItemStack.EMPTY);m.mobInteract(player,hand);
            var tag=new CompoundTag();m.saveWithoutId(tag);
            var restored=QixiaMaidEntities.TYPE.get().create(level);restored.load(tag);
            verify(restored.bag().countItem(Items.EMERALD)==3 && restored.isOrderedToSit()&&restored.model()==m.model()&&player.getUUID().equals(restored.getOwnerUUID()),"companion-bag-reload-"+role);
            m.discard(); friends.clear();
        }
        for(Direction d:Direction.Plane.HORIZONTAL){
            int cells=0;
            if(!QixiaForgeBlock.roomFor(level,pos,d))throw new AssertionError("room "+pos);
            level.setBlock(pos,QixiaForgeBlock.FORGE.get().defaultBlockState().setValue(QixiaForgeBlock.FACING,d),3);
            QixiaForgeBlock.placeParts(level,pos,d);
            for(int h=0;h<9;h++)for(int v=0;v<6;v++){
                var p=pos.offset(h%3-1,v,h/3-1);var state=level.getBlockState(p);
                var shape=state.getCollisionShape(level,p);
                if(!shape.isEmpty())cells++;
                if (shape.isEmpty()!=ForgeCells.shape(d,h,v).isEmpty())throw new AssertionError("collision "+h+","+v);
            }
            level.removeBlock(pos,false);
            verify(cells>30 && QixiaForgeBlock.roomFor(level,pos,d),"forge-"+d+"-"+cells+"-cells-and-clear");
        }
        var p=pos.offset(-4,0,0);
        level.setBlock(p,QixiaAlchemyFurnace.FURNACE.get().defaultBlockState(),3);
        var furnace=(QixiaAlchemyFurnaceEntity)level.getBlockEntity(p);
        furnace.setItem(0,new ItemStack(Items.GLOW_BERRIES,4));furnace.setItem(1,new ItemStack(Items.SUGAR,2));
        furnace.setItem(3,new ItemStack(Items.COBBLESTONE));furnace.tick();
        verify(furnace.getItem(0).getCount()==4&&!furnace.busy(),"invalid-fuel-no-consume");
        furnace.setItem(3,new ItemStack(Items.COAL,6));furnace.tick();
        verify(furnace.getItem(3).getCount()==5&&furnace.busy(),"one-coal");
        for(int i=0;i<1400;i++)furnace.tick();
        verify(furnace.getItem(4).getCount()>=2 && furnace.getItem(3).getCount()==5 && furnace.burnLeft()>0,"two-batches-remaining-heat");
        for(var recipe:QixiaDanFang.ALL){
            var m=new java.util.ArrayList<ItemStack>();
            for(var part:recipe.parts())m.add(new ItemStack(part.item(),part.count()));
            verify(QixiaDanFang.matchLoose(m)==recipe,"dan-match-"+recipe.id());
        }
        var keg=new QixiaBrewBlockEntity(pos,QixiaBrewKeg.KEG.get().defaultBlockState());
        keg.fillFromPipe(QixiaWineFluids.stack("shaodaozi",4500));keg.restoreAge(12000,true);
        keg.fillFromPipe(QixiaWineFluids.stack("shaodaozi",4250));
        verify(!keg.refined() && keg.ageTicks()==6171,"fresh-wine-age-weighting");
        verify(!QixiaWineVessels.pourInto(QixiaWineVessels.bowl("shaodaozi"),keg.tank()) && keg.amount()==8750,"full-tank-no-dup");
        keg.setLevel(level);
        keg.action("open",player);
        int age=keg.ageTicks();keg.tick();
        verify(keg.isOpen() && keg.ageTicks()==age,"open-vat-pauses");
        keg.action("open",player);keg.tick();
        verify(keg.ageTicks()==age+1,"sealed-vat-resumes");
        var drink=QixiaWineVessels.fillFrom(new ItemStack(Items.GLASS_BOTTLE),keg.tank());
        verify(drink.is(QixiaWineVessels.BOTTLE.get())&&keg.amount()==8000&&QixiaWineVessels.pourInto(drink,keg.tank())&&keg.amount()==8750,"vanilla-bottle-roundtrip");
        Direction north=Direction.NORTH;
        for(int x=-1;x<=1;x++)for(int z=0;z<=2;z++)for(int y=0;y<4;y++){
            var target=QixiaStillStructure.at(pos,north,x,y,z);
            level.setBlock(target,switch(QixiaStillStructure.partAt(x,y,z)){
                case SPOUT->QixiaStillBlock.STILL.get().defaultBlockState().setValue(QixiaStillBlock.FACING,north);
                case FURNACE->Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT,true);
                case HOLLOW->Blocks.AIR.defaultBlockState();
                case BRICK->Blocks.MUD_BRICKS.defaultBlockState();
            },3);
        }
        var still=(QixiaStillBlockEntity)level.getBlockEntity(pos);
        var heatSource=QixiaStillStructure.at(pos,north,0,0,1);
        level.setBlock(heatSource,Blocks.BLAST_FURNACE.defaultBlockState(),3);
        var fuel=new ItemStack(Items.CHARCOAL,4);
        verify(still.stoke(fuel,player) && fuel.getCount()==3 && still.reserve()==1600, "still-fuel-front");
        var flavors=new HashSet<String>();
        for(var flavor:List.of(Items.AIR,Items.SUGAR,Items.SWEET_BERRIES,Items.BAMBOO,Items.HONEY_BOTTLE,Items.APPLE,Items.GLOW_BERRIES,Items.CHORUS_FRUIT)){
            var name=QixiaWines.resolveWine(new ItemStack(Items.WHEAT),new ItemStack(flavor));
            if(QixiaWines.byId(name)!=null && !QixiaWineFluids.stack(name,500).isEmpty())flavors.add(name);
        }
        verify(flavors.size()==8 && !QixiaWines.isFlavor(new ItemStack(Items.DIAMOND)),"all-eight-wine-recipes");
        still.setItem(0,new ItemStack(Items.WHEAT));still.setItem(1,QixiaWines.qu());still.setItem(2,new ItemStack(Items.SUGAR));
        still.tick();verify(still.stage()==1,"tower-start");
        still.removeItem(0,1);still.tick();verify(still.stage()==0&&still.outTank().isEmpty(),"interrupted-no-free-wine");
        still.setItem(0,new ItemStack(Items.WHEAT));for(int t=0;t<1002;t++)still.tick();
        verify(still.reserve()==600 && still.outTank().getFluidAmount()==3000 && still.outWineId().equals("shaodaozi"),"distill-sugar-3000mb");
    }
}
