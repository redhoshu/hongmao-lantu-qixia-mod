package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.*;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.registries.*;

/** 实物陈设。每座仅保管一件，无方块物品、无额外掉落表、无逐刻扫描。 */
@EventBusSubscriber(modid="guoman")
public final class Showpiece extends BaseEntityBlock {
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    private static final IntegerProperty STYLE=IntegerProperty.create("style",0,7);
    public static final DeferredBlock<Block> BLOCK=GuomanRegistries.BLOCKS.register("qixia_display",
        ()->new Showpiece(Properties.of().strength(.65f).noOcclusion().noLootTable()
           .pushReaction(PushReaction.BLOCK).sound(SoundType.WOOD)));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<Stand>> BE=
        GuomanRegistries.BLOCK_ENTITIES.register("qixia_display",
            ()->BlockEntityType.Builder.of(Stand::new,BLOCK.get()).build(null));
    public static void init(){}

    // 模型坐标以 16 为一格。根部高度均按各模型实际最低点计算。
    public enum Form {
        GOURD(.88f,.1f,false,Shapes.or(box(3.56,0,3.56,12.44,6.34,12.44),box(5.1,6.34,5.1,10.9,11.1,10.9),box(6.35,11.1,6.35,9.65,13.3,9.65))),
        BOTTLE(.71f,0,false,Shapes.or(box(5.24,0,5.24,10.76,6.1,10.76),box(6.53,6.1,6.53,9.47,10.25,9.47))),
        BOWL(.66f,0,false,box(3.6,0,3.6,12.4,3.45,12.4)),
        QIN(.54f,2.58f,false,box(.54,0,6.3,15.46,3.5,9.7)),
        FAN(.76f,7.57f,true,Shapes.or(box(4.1,0,5.25,11.9,.95,15.1),box(7.47,0,.8,8.53,.95,5.25))),
        JADE(.72f,7.18f,true,box(2.94,0,2.94,13.06,1.38,13.06)),
        CURATIVE(.72f,.29f,false,Shapes.or(box(5.45,0,5,10.55,5.8,10.56),box(6.32,5.8,6.32,9.68,10.76,9.68))),
        POUCH(.82f,3.5f,false,box(5.12,0,5.37,10.88,7.25,9.23));
        public final float scale,base;
        public final boolean flat;
        final VoxelShape[] shape;
        Form(float scale,float base,boolean flat,VoxelShape outline){
            this.scale=scale;this.base=base;this.flat=flat;shape=QixiaShapes.fourWays(outline);
        }
    }
    public static Form form(ItemStack s){
        if(s.isEmpty())return null;
        if(s.is(QixiaWineVessels.BOTTLE.get()))return Form.BOTTLE;
        if(s.is(QixiaWineVessels.BOWL.get()))return Form.BOWL;
        if(s.getItem() instanceof QixiaWineVessels.Gourd)return Form.GOURD;
        if(s.is(QixiaItems.QIN.get()))return Form.QIN;
        if(s.is(QixiaItems.FAN.get()))return Form.FAN;
        if(s.is(QixiaItems.JADE.get()))return Form.JADE;
        if(s.is(QixiaItems.ANTIDOTE.get()))return Form.CURATIVE;
        if(s.is(QixiaFoeGear.MEDIC_POUCH.get()))return Form.POUCH;
        return null;
    }
    private static final Form[] FORMS=Form.values();
    private Showpiece(Properties properties){
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(STYLE,0));
    }
    @Override protected MapCodec<Showpiece> codec(){return simpleCodec(Showpiece::new);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,STYLE);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new Stand(pos,state);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.INVISIBLE;}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext context){
        return QixiaShapes.pick(FORMS[s.getValue(STYLE)].shape,s.getValue(FACING));
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p){
        return w.getBlockState(p.below()).isFaceSturdy(w,p.below(),Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState s,Direction dir,BlockState adjacent,LevelAccessor w,BlockPos pos,BlockPos other){
        if(dir==Direction.DOWN&&!s.canSurvive(w,pos))return Blocks.AIR.defaultBlockState();
        return super.updateShape(s,dir,adjacent,w,pos,other);
    }
    @Override protected void onRemove(BlockState s,Level w,BlockPos pos,BlockState next,boolean moving){
        if(!next.is(this)&&!w.isClientSide&&!w.restoringBlockSnapshots&&w.getBlockEntity(pos) instanceof Stand stand){
            ItemStack item=stand.take();
            if(!item.isEmpty())popResource(w,pos,item);
        }
        super.onRemove(s,w,pos,next,moving);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos pos,Player p,BlockHitResult hit){
        if(!p.getMainHandItem().isEmpty()||p.isSpectator()||!p.mayBuild()||!w.mayInteract(p,pos)
          ||!p.canInteractWithBlock(pos,0)||QixiaBarrier.blocked(p))return InteractionResult.PASS;
        if(!w.isClientSide&&w.getBlockEntity(pos) instanceof Stand stand){
            // 玩家取回也遵守领地与方块破坏保护。
            if(net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(w,pos,s,p)).isCanceled())
                return InteractionResult.FAIL;
            if(w.getBlockEntity(pos)!=stand)return InteractionResult.FAIL;
            var stack=stand.take();
            if(!w.removeBlock(pos,false)){stand.store(stack);return InteractionResult.FAIL;}
            if(!stack.isEmpty())p.setItemInHand(InteractionHand.MAIN_HAND,stack);
            w.playSound(null,pos,SoundEvents.ITEM_PICKUP,SoundSource.BLOCKS,.56f,1.05f);
        }
        return InteractionResult.sidedSuccess(w.isClientSide);
    }
    @Override public ItemStack getCloneItemStack(BlockState s,HitResult target,LevelReader w,BlockPos pos,Player p){
        return w.getBlockEntity(pos) instanceof Stand stand?stand.held().copy():ItemStack.EMPTY;
    }
    static BlockState pose(Form f,Direction front){
        return BLOCK.get().defaultBlockState().setValue(STYLE,f.ordinal()).setValue(FACING,front);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void place(PlayerInteractEvent.RightClickBlock ev){
        var p=ev.getEntity();
        if(ev.getHand()!=InteractionHand.MAIN_HAND||!p.isShiftKeyDown()||ev.getFace()!=Direction.UP||
            p.isSpectator()||ev.getUseItem()==TriState.FALSE||ev.getUseBlock()==TriState.FALSE)return;
        ItemStack stack=ev.getItemStack();
        Form f=form(stack);
        if(f==null)return;
        Level w=ev.getLevel();
        BlockPos below=ev.getPos(),pos=below.above();
        if(w.getBlockState(below).hasBlockEntity()||!w.getBlockState(below).isFaceSturdy(w,below,Direction.UP))return;
        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.FAIL);
        BlockState state=pose(f,p.getDirection().getOpposite());
        if(!p.mayBuild()||!p.canInteractWithBlock(below,0)||!w.mayInteract(p,below)||!w.mayInteract(p,pos)
            ||!p.mayUseItemAt(pos,Direction.UP,stack)||!w.isInWorldBounds(pos)||!w.getWorldBorder().isWithinBounds(pos)
            ||QixiaBarrier.blocked(p))return;
        if(!w.isEmptyBlock(pos)||!w.isUnobstructed(state,pos,CollisionContext.empty())){
            if(p instanceof ServerPlayer sp)sp.displayClientMessage(Component.literal("上方要空一格才能摆放"),true);
            return;
        }
        if(!w.isClientSide){
            var snapshot=BlockSnapshot.create(w.dimension(),w,pos);
            if(!w.setBlock(pos,state,Block.UPDATE_CLIENTS))return;
            // 先询问放置事件，再装入原物。回滚时空座不会产生任何掉落。
            if(EventHooks.onBlockPlace(p,snapshot,Direction.UP)||!(w.getBlockEntity(pos) instanceof Stand stand)
             ||p.getMainHandItem()!=stack||form(stack)!=f||!state.canSurvive(w,pos)){
                snapshot.restore();return;
            }
            stand.store(stack.split(1));
            w.sendBlockUpdated(pos,state,state,Block.UPDATE_ALL);
            w.updateNeighborsAt(pos,state.getBlock());
            w.playSound(null,pos,SoundEvents.WOOD_PLACE,SoundSource.BLOCKS,.53f,f.flat?1.12f:.87f);
        }
        ev.setCancellationResult(InteractionResult.sidedSuccess(w.isClientSide));
    }
    @SubscribeEvent
    public static void tips(ItemTooltipEvent ev){
        if(form(ev.getItemStack())!=null)ev.getToolTip().add(Component.literal("§7潜行右键实心顶面摆放 · 空手右键取回"));
    }
    public static final class Stand extends BlockEntity {
        private ItemStack stack=ItemStack.EMPTY;
        Stand(BlockPos pos,BlockState state){super(BE.get(),pos,state);}
        public ItemStack held(){return stack;}
        void store(ItemStack item){stack=item;setChanged();}
        private ItemStack take(){var s=stack;stack=ItemStack.EMPTY;setChanged();return s;}
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider reg){
            super.saveAdditional(tag,reg);
            if(!stack.isEmpty())tag.put("Piece",stack.save(reg));
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider reg){
            super.loadAdditional(tag,reg);
            ItemStack s=ItemStack.parseOptional(reg,tag.getCompound("Piece"));
            var f=form(s);stack=f!=null&&f.ordinal()==getBlockState().getValue(STYLE)?s.copyWithCount(1):ItemStack.EMPTY;
        }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider reg){return saveWithoutMetadata(reg);}
    }
}
