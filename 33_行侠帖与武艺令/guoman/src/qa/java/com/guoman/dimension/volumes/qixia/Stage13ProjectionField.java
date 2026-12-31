package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.qixia.still.QixiaStillHologram;
import com.guoman.dimension.volumes.qixia.QixiaProjection.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Disposable integrated test only. Captures the production world pass and HUD, never a
 * synthetic GUI. The render fence also works when several client ticks share one frame. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class Stage13ProjectionField {
    private Stage13ProjectionField(){}
    private static final InteractionHand MAIN=InteractionHand.MAIN_HAND;
    private static final Direction FRONT=Direction.SOUTH;
    private static final List<BlockPos> placed=new ArrayList<>();
    private static volatile int arrived;
    private static int step,age,frames,timeout;
    private static Vec3 home,lookout;
    private static float yaw,pitch;
    private static ItemStack saved;
    private static boolean hidden;
    private static CameraType camera;
    private static BlockPos base;
    private static long oldTime;
    private static Plan forge,tower;
    private static volatile ServerLevel fixture;
    private static volatile Throwable failure;
    private static UUID owner;
    private static int originalSlot;
    private static boolean waitingForCleanup;
    private static int cleanupTicks;

    @SubscribeEvent public static void frame(RenderGuiEvent.Post e){
        if(step>0 && step<10)frames++;
    }
    private static void next(){step++;age=0;frames=0;}
    private static boolean settled(){return age>=8 && frames>=4;}
    private static void put(ServerLevel w,BlockPos p,BlockState s){
        placed.add(p);
        w.setBlockAndUpdate(p,s);
    }
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError("projection13 "+message);
    }
    private static BlockHitResult floor(BlockPos origin){
        return new BlockHitResult(Vec3.atBottomCenterOf(origin),Direction.UP,origin.below(),false);
    }
    private static void equip(ServerPlayer player,ItemStack stack){
        player.setItemInHand(MAIN,stack);
        player.inventoryMenu.broadcastChanges();
    }
    private static void aim(ServerPlayer player,double dx,double dy,double dz,double y){
        lookout=Vec3.atBottomCenterOf(base).add(dx,dy,dz);
        BlockPos foot=BlockPos.containing(lookout).below();
        put(player.serverLevel(),foot,Blocks.GLASS.defaultBlockState());
        float heading=(float)Math.toDegrees(Math.atan2(dx,-dz));
        float tilt=(float)Math.toDegrees(Math.atan2(dy+1.62-y,Math.hypot(dx,dz)));
        player.teleportTo(player.serverLevel(),lookout.x,lookout.y,lookout.z,heading,tilt);
    }
    private static void start(ServerPlayer player){
        var w=player.serverLevel();
        home=player.position();
        yaw=player.getYRot();
        pitch=player.getXRot();
        saved=player.getMainHandItem().copy();
        oldTime=w.getDayTime();
        base=new BlockPos(player.getBlockX(),w.getMaxBuildHeight()-32,player.getBlockZ()-3);
        for(var p:BlockPos.betweenClosed(base.offset(-6,-1,-6),base.offset(6,6,7)))
            check(w.isEmptyBlock(p),"camera site must be empty at "+p);
        owner=player.getUUID();
        originalSlot=player.getInventory().selected;
        fixture=w;
        w.setDayTime(2700);
        for(int x=-6;x<=6;x++)for(int z=-6;z<=7;z++){
            int ring=Math.max(Math.abs(x),Math.abs(z));
            var material=ring==6 || z==7 ? Blocks.DEEPSLATE_TILES :
                    ring==2 ? Blocks.POLISHED_ANDESITE : ring<2 ? Blocks.SMOOTH_STONE : Blocks.SPRUCE_PLANKS;
            put(w,base.offset(x,-1,z),material.defaultBlockState());
        }
        for(int x:new int[]{-4,4})for(int z:new int[]{-4,3}){
            var p=base.offset(x,0,z);
            put(w,p,Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
            put(w,p.above(),Blocks.LANTERN.defaultBlockState());
        }
        forge=QixiaProjection.plan(Kind.FORGE,base,FRONT);
        tower=QixiaProjection.plan(Kind.STILL,base.south(),FRONT);
        check(QixiaProjection.inspect(w,forge).canBuild(),"server clearance");
        equip(player,new ItemStack(QixiaForgeBlock.FORGE_ITEM.get()));
        aim(player,3,3,6,2.7);
        arrived=1;
    }
    private static void actualForge(ServerPlayer player){
        var held=player.getMainHandItem();
        var ctx=new BlockPlaceContext(player,MAIN,held,floor(base));
        check(forge.equals(QixiaProjection.fromItem(ctx)),"server facing");
        // Track even partially placed cells, before the item has a chance to fail.
        for(Cell cell:forge.cells())placed.add(cell.pos());
        check(((BlockItem)held.getItem()).place(ctx).consumesAction(),"block item rejected");
        check(QixiaProjection.inspect(player.serverLevel(),forge).complete(),"server forge");
        equip(player,ItemStack.EMPTY);
        arrived=2;
    }
    private static void damagedStill(ServerPlayer player){
        var w=player.serverLevel();
        w.removeBlock(base,false);
        for(Cell c:tower.cells()){
            int z=c.pos().getZ()-base.getZ(),y=c.pos().getY()-base.getY();
            if(y==0 || (y==1 && z==-1))put(w,c.pos(),c.wanted());
        }
        put(w,base.south().east(),Blocks.RED_TERRACOTTA.defaultBlockState());
        put(w,base.above(),Blocks.OAK_LOG.defaultBlockState());
        check(QixiaProjection.inspect(w,tower).wrong()==2,"two server faults");
        aim(player,2,3,5,1.7);
        arrived=3;
    }
    private static void repair(ServerPlayer player){
        var w=player.serverLevel();
        for(Cell c:tower.cells())put(w,c.pos(),c.wanted());
        check(QixiaStillStructure.check(w,tower.origin(),FRONT).isEmpty(),"repaired still");
        arrived=4;
    }
    /** Runs on the integrated server. Always clean the world in which the rig was created. */
    private static void restore(ServerPlayer player){restore(player,false);}
    private static void restore(ServerPlayer player,boolean leaving){
        var w=fixture;
        if(w==null)return;
        try{
            w.getServer().tickRateManager().setTickRate(20);
            if(player!=null && owner.equals(player.getUUID())){
                player.getInventory().selected=originalSlot;
                if(leaving){
                    player.setItemInHand(MAIN,saved.copy());
                    if(player.serverLevel()==w)player.moveTo(home.x,home.y,home.z,yaw,pitch);
                }else{
                    equip(player,saved.copy());
                    player.teleportTo(w,home.x,home.y,home.z,yaw,pitch);
                }
            }
        }finally{
            w.setDayTime(oldTime);
            if(w.getBlockState(base).is(QixiaForgeBlock.FORGE.get()))w.removeBlock(base,false);
            for(int i=placed.size()-1;i>=0;i--)w.removeBlock(placed.get(i),false);
            placed.clear();
            fixture=null;
            arrived=5;
        }
    }
    // NeoForge fires this before PlayerList saves a departing player.
    @SubscribeEvent public static void leaving(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e){
        if(fixture!=null && e.getEntity() instanceof ServerPlayer p && p.getUUID().equals(owner))restore(p,true);
    }
    @SubscribeEvent public static void stopping(net.neoforged.neoforge.event.server.ServerStoppingEvent e){
        if(fixture!=null && fixture.getServer()==e.getServer())restore(e.getServer().getPlayerList().getPlayer(owner));
    }
    private static void server(net.minecraft.server.MinecraftServer host,UUID id,
                               java.util.function.Consumer<ServerPlayer> work){
        host.execute(()->{
            var p=host.getPlayerList().getPlayer(id);
            try{
                check(p!=null && (fixture==null || fixture==p.serverLevel()),"fixture player changed world");
                work.accept(p);
            }catch(Throwable t){
                try{restore(p);}catch(Throwable cleanup){t.addSuppressed(cleanup);}
                failure=t;
            }
        });
    }
    private static void shot(Minecraft mc,String name) throws Exception {
        try(var screenshot=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            screenshot.writeToFile(new File(mc.gameDirectory,"projection13-"+name+".png"));
        }
        System.out.println("QA06-PASS projection13-"+name);
    }
    public static boolean sample(Minecraft mc) throws Exception {
        if(step==10)return true;
        if(failure!=null){
            QixiaStillHologram.close();
            if(camera!=null){mc.options.hideGui=hidden;mc.options.setCameraType(camera);}
            if(waitingForCleanup && arrived!=5 && ++cleanupTicks<120)return false;
            throw new AssertionError("projection13 interrupted at "+step,failure);
        }
        try{return advance(mc);}
        catch(Throwable t){
            failure=t;
            var host=mc.getSingleplayerServer();
            if(host!=null){
                waitingForCleanup=true;
                host.execute(()->{
                    try{if(fixture!=null)restore(host.getPlayerList().getPlayer(owner));}
                    catch(Throwable cleanup){t.addSuppressed(cleanup);}
                    finally{arrived=5;}
                });
            }
            return false;
        }
    }
    private static boolean advance(Minecraft mc) throws Exception {
        if(++timeout>1000)throw new AssertionError("projection13 timeout step "+step+" server "+arrived);
        var host=mc.getSingleplayerServer();
        if(host==null || mc.player==null || mc.level==null || mc.screen!=null || mc.getOverlay()!=null)return false;
        UUID id=mc.player.getUUID();
        age++;
        switch(step){
            case 0 -> {
                check(host.isSingleplayer() && host.getPlayerCount()==1,"singleplayer QA only");
                hidden=mc.options.hideGui;
                camera=mc.options.getCameraType();
                mc.options.hideGui=false;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                QixiaStillHologram.close();
                server(host,id,p->{
                    host.tickRateManager().setTickRate(20);
                    start(p);
                });
                next();
            }
            case 1 -> {
                if(arrived!=1 || !settled() || mc.player.distanceToSqr(lookout)>.16
                        || !mc.player.getMainHandItem().is(QixiaForgeBlock.FORGE_ITEM.get())
                        || !mc.level.getBlockState(base.below()).is(Blocks.SMOOTH_STONE))return false;
                var hit=floor(base);
                var event=new PlayerInteractEvent.RightClickBlock(mc.player,MAIN,hit.getBlockPos(),hit);
                boolean was=mc.player.input.shiftKeyDown;
                mc.player.input.shiftKeyDown=true;
                try{QixiaProjectionEvents.block(event);}finally{mc.player.input.shiftKeyDown=was;}
                check(event.isCanceled() && QixiaStillHologram.active(),"client gesture");
                var report=QixiaStillHologram.report();
                check(forge.equals(report.plan()) && report.canBuild(),"matching server projection");
                next();
            }
            case 2 -> {
                if(!settled() || age<15)return false;
                shot(mc,"01-forge-ghost");
                server(host,id,Stage13ProjectionField::actualForge);
                next();
            }
            case 3 -> {
                if(arrived!=2 || !settled() || !QixiaStillHologram.report().complete())return false;
                if(age<18)return false;
                shot(mc,"02-forge-built");
                QixiaStillHologram.close();
                server(host,id,Stage13ProjectionField::damagedStill);
                next();
            }
            case 4 -> {
                if(arrived!=3 || !settled() || mc.player.distanceToSqr(lookout)>.16
                        || QixiaProjection.inspect(mc.level,tower).wrong()!=2)return false;
                var actual=QixiaProjection.existing(mc.level,tower.origin());
                check(tower.equals(actual),"tower anchor");
                QixiaStillHologram.preview(actual);
                next();
            }
            case 5 -> {
                if(!settled())return false;
                var report=QixiaStillHologram.report();
                check(report.wrong()==2 && report.missing()>0 && report.right()>0,"mixed tower states");
                shot(mc,"03-still-errors");
                KeyMapping.click(QixiaStillHologram.LAYER.getKey());
                KeyMapping.click(QixiaStillHologram.LAYER.getKey());
                next();
            }
            case 6 -> {
                if(!settled())return false;
                check(QixiaStillHologram.layer()==1,"second layer binding");
                shot(mc,"04-still-layer");
                server(host,id,Stage13ProjectionField::repair);
                next();
            }
            case 7 -> {
                if(arrived!=4 || !settled() || !QixiaStillHologram.report().complete())return false;
                shot(mc,"05-still-ready");
                KeyMapping.click(QixiaStillHologram.CLOSE.getKey());
                next();
            }
            case 8 -> {
                if(!settled())return false;
                check(!QixiaStillHologram.active(),"close binding");
                shot(mc,"06-closed");
                mc.options.hideGui=hidden;
                mc.options.setCameraType(camera);
                server(host,id,Stage13ProjectionField::restore);
                next();
            }
            case 9 -> {
                if(arrived!=5 || age<6 || mc.player.distanceToSqr(home)>.5
                        || !ItemStack.matches(mc.player.getMainHandItem(),saved))return false;
                System.out.println("QA06-PASS projection13-home-hand-restored");
                next();
                return true;
            }
        }
        return false;
    }
}
