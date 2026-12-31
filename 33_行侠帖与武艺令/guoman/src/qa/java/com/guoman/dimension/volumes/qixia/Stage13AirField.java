package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.AirDuel;
import com.guoman.dimension.volumes.qixia.npc.*;
import java.io.File;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Integrated QA only. Tick the real combat goals and record the tracked actors at normal speed. */
@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class Stage13AirField {
    private Stage13AirField(){}
    private static final ArrayList<BlockPos> placed=new ArrayList<>();
    private static final String[] SHOTS={"01-ready","02-rise","03-bind","04-pass","05-land"};
    private static volatile int server,red=-1,black=-1;
    private static volatile String fault;
    private static UUID viewer;
    private static BlockPos centre;
    private static Vec3 home,eye;
    private static float yaw,pitch;
    private static long daytime;
    private static ItemStack held;
    private static boolean hidden;
    private static CameraType camera;
    private static Mob hero,foe;
    private static int step,ticks,wait,frames,taken,tries,elapsed;
    private static double peak;
    private static float redBefore,blackBefore;
    private static CompletableFuture<Void> saves=CompletableFuture.completedFuture(null);

    static void put(ServerLevel level,int x,int y,int z,Block block){
        var pos=centre.offset(x,y,z);
        placed.add(pos);
        level.setBlockAndUpdate(pos,block.defaultBlockState());
    }
    private static Mob fighter(ServerLevel level,String id,double dx,float heading){
        var type=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("guoman","qixia_"+id));
        var actor=(Mob)type.create(level);
        actor.moveTo(centre.getX()+.5+dx,centre.getY(),centre.getZ()+.5,heading,0);
        actor.setYBodyRot(heading);actor.setYHeadRot(heading);
        actor.setNoAi(true);
        actor.setPersistenceRequired();
        actor.setCanPickUpLoot(false);
        QixiaNpcLoadout.ensure(actor);
        actor.getAttribute(Attributes.MAX_HEALTH).setBaseValue(380);
        actor.setHealth(350);
        QixiaNpcCultivation.setQi(actor,30);
        if(!level.addFreshEntity(actor))throw new AssertionError("air13 spawn "+id);
        return actor;
    }
    private static void pair(ServerLevel level){
        if(hero!=null)hero.discard();
        if(foe!=null)foe.discard();
        hero=fighter(level,"hero_hongmao",-2,-90);
        foe=fighter(level,"lou_luo",2,90);
        red=hero.getId();black=foe.getId();
        elapsed=0;peak=0;
        server=1;
    }
    private static void set(ServerPlayer p){
        stage(p);
        pair(p.serverLevel());
    }
    static void stage(ServerPlayer p){
        var level=p.serverLevel();
        home=p.position();yaw=p.getYRot();pitch=p.getXRot();held=p.getMainHandItem().copy();
        daytime=level.getDayTime();
        // A snow layer or a previous floating test fixture may occupy the upper band.
        // Pick a fully empty volume, never clear a block we did not place.
        centre=null;
        bands:for(int h=40;h<=100;h+=12){
            var candidate=new BlockPos(p.getBlockX(),level.getMaxBuildHeight()-h,p.getBlockZ()-5);
            for(var pos:BlockPos.betweenClosed(candidate.offset(-9,-1,-5),candidate.offset(9,7,11))){
                if(!level.isEmptyBlock(pos))continue bands;
            }
            centre=candidate;
            break;
        }
        if(centre==null)throw new AssertionError("air13 no free stage");
        level.setDayTime(2200);
        for(int x=-8;x<=8;x++){
            for(int z=-4;z<=4;z++)
                put(level,x,-1,z,Math.abs(z)==3?Blocks.DEEPSLATE_TILES:
                        Math.abs(x)==4?Blocks.POLISHED_ANDESITE:Blocks.SMOOTH_STONE);
            boolean pillar=x%5==0 && x!=0;
            for(int y=0;y<=5;y++)
                put(level,x,y,-4,pillar?Blocks.STRIPPED_DARK_OAK_LOG:y==0?Blocks.DEEPSLATE_BRICKS:
                        y==5?Blocks.DARK_OAK_PLANKS:Blocks.CYAN_TERRACOTTA);
            put(level,x,6,-4,Blocks.DEEPSLATE_TILES);
            put(level,x,6,-3,Blocks.DEEPSLATE_TILES);
        }
        for(int x:new int[]{-5,5}){
            put(level,x,5,-3,Blocks.DARK_OAK_PLANKS);
            put(level,x,4,-3,Blocks.RED_WOOL);
            put(level,x,3,-3,Blocks.SHROOMLIGHT);
            put(level,x,2,-3,Blocks.RED_WOOL);
            put(level,x,1,-3,Blocks.OAK_FENCE);
        }
        put(level,2,0,5,Blocks.GLASS);
        eye=Vec3.atBottomCenterOf(centre).add(2,1,5);
        p.teleportTo(level,eye.x,eye.y,eye.z,(float)Math.toDegrees(Math.atan2(2,-5)),2.2f);
    }
    static void restore(ServerPlayer player){
        if(hero!=null)hero.discard();
        if(foe!=null)foe.discard();
        hero=foe=null;
        var level=player.serverLevel();
        if(home!=null){
            player.teleportTo(level,home.x,home.y,home.z,yaw,pitch);
            level.setDayTime(daytime);
        }
        for(int i=placed.size()-1;i>=0;i--)level.removeBlock(placed.get(i),false);
        placed.clear();
        server=4;
    }
    @SubscribeEvent public static void monitor(ServerTickEvent.Post event){
        if(server!=2 || !event.getServer().isSingleplayer())return;
        ++elapsed;
        peak=Math.max(peak,Math.min(hero.getY(),foe.getY())-centre.getY());
        if(elapsed>45){fault="air13 landing timeout";server=-1;return;}
        if(AirDuel.active(hero) || AirDuel.active(foe) || !hero.onGround() || !foe.onGround())return;
        if(peak<2 || hero.getX()<=foe.getX() || hero.isNoGravity() || foe.isNoGravity()
                || (hero.getHealth()>=redBefore && foe.getHealth()>=blackBefore)){
            fault="air13 failed pass peak="+peak+" t="+elapsed+" hp="+hero.getHealth()+"/"+foe.getHealth();
        }
        for(var m:new Mob[]{hero,foe}){
            m.setTarget(null);m.setNoAi(true);m.getNavigation().stop();
        }
        if(fault==null)System.out.println("QA06-PASS air13-real-contact apex="+peak+" duration="+elapsed);
        server=3;
    }
    private static void capture(Minecraft mc,int slot){
        int bit=1<<slot;
        if((taken&bit)!=0)return;
        taken|=bit;
        var image=Screenshot.takeScreenshot(mc.getMainRenderTarget());
        File file=new File(mc.gameDirectory,"air13-"+SHOTS[slot]+".png");
        saves=saves.thenRunAsync(()->{
            try(image){image.writeToFile(file);}
            catch(Exception ex){throw new java.util.concurrent.CompletionException(ex);}
        });
        System.out.println("QA06-PASS air13-view-"+SHOTS[slot]);
    }
    @SubscribeEvent public static void rendered(RenderFrameEvent.Post event){
        if(step!=1 && step!=2)return;
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.screen!=null || mc.getOverlay()!=null)return;
        frames++;
        if(step!=2 || !(mc.level.getEntity(red) instanceof Mob a) || !(mc.level.getEntity(black) instanceof Mob b))return;
        int phase=AirDuel.age(a);
        if(phase<0 || !AirDuel.active(b))return;
        if(phase>=2 && phase<=5)capture(mc,1);
        else if(phase>=6 && phase<=10)capture(mc,2);
        else if(phase>=11 && phase<=16)capture(mc,3);
    }
    private static void next(int n){step=n;wait=frames=0;}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}

    public static boolean sample(Minecraft mc) throws Exception{
        if(step==4)return true;
        var host=mc.getSingleplayerServer();
        if(host==null || mc.player==null || mc.level==null)return false;
        if(++ticks>700 && step<3)fault="air13 client timeout "+step;
        if(fault!=null && step<3){
            mc.options.setCameraType(camera);mc.options.hideGui=hidden;
            host.execute(()->restore(host.getPlayerList().getPlayer(viewer)));
            next(3);return false;
        }
        if(mc.screen!=null || mc.getOverlay()!=null)return false;
        wait++;
        switch(step){
            case 0->{
                check(host.isSingleplayer() && host.getPlayerCount()==1 && mc.level.dimension()==Level.OVERWORLD,"air13 isolated overworld");
                viewer=mc.player.getUUID();camera=mc.options.getCameraType();hidden=mc.options.hideGui;
                mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=true;
                host.execute(()->{
                    host.tickRateManager().setTickRate(20);
                    try{set(host.getPlayerList().getPlayer(viewer));}
                    catch(Throwable t){fault=t.toString();}
                });
                next(1);
            }
            case 1->{
                if(server!=1 || wait<22+tries*3 || frames<8 || mc.player.distanceToSqr(eye)>.3
                        || mc.level.getEntity(red)==null || mc.level.getEntity(black)==null)return false;
                capture(mc,0);
                host.execute(()->{
                    // No-AI mobs skip vanilla travel. Let block collisions establish support on the stage.
                    for(var fighter:new Mob[]{hero,foe}){
                        fighter.setNoAi(false);
                        fighter.move(net.minecraft.world.entity.MoverType.SELF,new Vec3(0,-.08,0));
                    }
                    hero.setTarget(foe);foe.setTarget(hero);
                    redBefore=hero.getHealth();blackBefore=foe.getHealth();
                    if(!AirDuel.launch(hero,foe)){fault="air13 takeoff refused "+hero.onGround()+"/"+foe.onGround();return;}
                    server=2;
                });
                next(2);
            }
            case 2->{
                if(server!=3 || wait<26 || frames<6)return false;
                if(!(mc.level.getEntity(red) instanceof Mob a) || !(mc.level.getEntity(black) instanceof Mob b)
                        || AirDuel.active(a) || AirDuel.active(b) || !a.onGround() || !b.onGround())return false;
                if((taken&14)!=14 && ++tries<3){
                    server=0;
                    host.execute(()->pair(host.overworld()));
                    next(1);return false;
                }
                capture(mc,4);
                mc.options.setCameraType(camera);mc.options.hideGui=hidden;
                host.execute(()->restore(host.getPlayerList().getPlayer(viewer)));
                next(3);
            }
            case 3->{
                if(server!=4 || wait<6)return false;
                if(fault!=null)throw new AssertionError(fault);
                check(mc.level.dimension()==Level.OVERWORLD && mc.player.distanceToSqr(home)<.7
                        && ItemStack.matches(mc.player.getMainHandItem(),held),"air13 home and hand");
                saves.join();
                check(Integer.bitCount(taken&14)>=2,"air13 insufficient distinct flight samples "+taken);
                System.out.println("QA06-PASS air13-return frames="+taken);
                next(4);return true;
            }
        }
        return false;
    }
}
