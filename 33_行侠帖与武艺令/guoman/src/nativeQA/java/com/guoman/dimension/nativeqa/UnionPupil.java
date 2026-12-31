package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.wuyi.*;
import com.guoman.dimension.client.*;
import com.guoman.dimension.client.wuyi.*;
import net.minecraft.client.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;
import static com.guoman.dimension.nativeqa.UnionProbe.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class UnionPupil {
    static final boolean RUN=Boolean.getBoolean("guoman.unionQA")&&"NativeTestWuyi33".equals(System.getProperty("guoman.nativePreview"))&&mode.startsWith("chordpupil");
    static volatile int srv,t,who,cast=-1,hit=-1;static volatile boolean readyExit;
    static int last=-1;
    static Mob mentor,dummy;
    static volatile String reason="";
    static void check(boolean ok,String message){
        if(!ok&&reason.isEmpty()){reason=message;log("FAIL t="+t+" "+reason);}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void server(ServerTickEvent.Post e){
        var s=e.getServer();
        if(!RUN||done||s.getPlayerList().getPlayers().isEmpty()||!java.nio.file.Files.exists(s.getWorldPath(LevelResource.ROOT).resolve("guoman_qa33.flag")))return;
        var p=s.getPlayerList().getPlayers().getFirst();
        if(p.tickCount<10)return;
        int n=++srv;
        var l=p.serverLevel();
        if(n==2){
            l.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false,s);
            l.setDayTime(11720);l.setWeatherParameters(20000,0,false,false);
            for(int dx=-10;dx<=10;dx++)for(int dz=-10;dz<=8;dz++)
                l.setBlock(new BlockPos(144+dx,225,-3+dz),Blocks.STONE_BRICKS.defaultBlockState(),3);
            for(var m:l.getEntitiesOfClass(Mob.class,new net.minecraft.world.phys.AABB(new BlockPos(144,226,-3)).inflate(24)))m.discard();
            var data=p.getPersistentData();
            for(String k:new HashSet<>(data.getAllKeys()))if(k.startsWith("qixia:"))data.remove(k);
            p.stopUsingItem();p.getInventory().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);
            p.setGameMode(GameType.SURVIVAL);p.getFoodData().setFoodLevel(20);p.setHealth(p.getMaxHealth());
            p.experienceLevel=24;p.getInventory().selected=0;p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
            data.putString(QixiaPlayerData.IDENTITY,"lantu");
            p.getInventory().setItem(0,QixiaItems.WUYI.get().getDefaultInstance());
            p.getInventory().setItem(1,QixiaItems.sword(QixiaIdentity.LANTU).get().getDefaultInstance());
            p.inventoryMenu.broadcastFullState();
            QixiaQi.fill(p);Letters.changed(p);
            mentor=QixiaFoeEntities.type(QixiaFoeVariant.HEI_XIAOHU).create(l);
            mentor.setPersistenceRequired();mentor.moveTo(144.5,226,-5.1,0,0);l.addFreshEntity(mentor);who=mentor.getId();
        }
        if(n==8||n==15)p.teleportTo(l,144.5,226,-2.5,180,6);
        if(mentor==null)return;
        if(t==1)log("greeting "+Mentors.name(mentor)+" available="+Mentors.available(p,mentor)+" target="+mentor.getTarget()+" distance="+p.distanceTo(mentor));
        if(t>=1&&t<30)check(mentor.getTarget()!=p,"attacked before greeting");
        if(t>=36&&dummy==null){
            boolean learned=Art.ALL.stream().anyMatch(a->a.teacher().equals("黑小虎")&&Manual.knows(p,a.id()));
            log("pupil hostile mentor AI="+!mentor.isNoAi()+" learned="+learned+" level="+p.experienceLevel+" target="+mentor.getTarget());
            check(learned,"no lesson");mentor.discard();
            dummy=QixiaHeroEntities.type(QixiaIdentity.LANTU).create(l);
            dummy.setPersistenceRequired();dummy.moveTo(144.5,226,-5,0,0);l.addFreshEntity(dummy);who=dummy.getId();
            p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.CHALLENGE.get()));
            p.inventoryMenu.broadcastFullState();
        }
        if(t>=73||!reason.isEmpty()){
            mentor.discard();if(dummy!=null)dummy.discard();p.setGameMode(GameType.CREATIVE);readyExit=true;
        }
    }
    static int xpos(Minecraft mc,int a,boolean v){
        float m=Math.min((mc.screen.width-8f)/432,(mc.screen.height-8f)/260);
        float scale=m>=1.5?Math.min(2f,(float)Math.floor(m*2)/2):Math.min(1,m);
        return Math.round(((v?mc.screen.height:mc.screen.width)-(v?260:432)*scale)/2+a*scale);
    }
    static void press(Minecraft mc,int a,int b,int to){
        if(!(mc.screen instanceof SealScreen screen)){check(false,"missing manual, got "+mc.screen);return;}
        int x=xpos(mc,a,false),y=xpos(mc,b,true),ex=to<0?x:xpos(mc,76+39*to,false),ey=to<0?y:xpos(mc,222,true);
        check(screen.mouseClicked(x,y,0),"click "+a+" "+b);
        if(to>=0)screen.mouseDragged(ex,ey,0,ex-x,ey-y);
        screen.mouseReleased(ex,ey,0);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void local(ClientTickEvent.Post e){
        if(!RUN)return;
        var mc=Minecraft.getInstance();
        if(done){if(++after>6)mc.stop();return;}
        if(++age>=1700){end(mc,false,"timeout");return;}
        if(mc.player==null||srv<29||mc.level==null||mc.getOverlay()!=null)return;
        var p=mc.player;
        if(t==0){
            if(mc.level.getEntity(who)==null)return;
            new java.io.File(mc.gameDirectory,"screenshots").mkdirs();
            mc.options.hideGui=false;mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if(!reason.isEmpty()||readyExit){end(mc,reason.isEmpty(),"real hostile lesson and duel "+reason);return;}
        try{
            switch(++t){
                case 5 -> {
                    var m=mc.level.getEntity(who);
                    mc.gameMode.interactAt(p,m,new EntityHitResult(m,m.getEyePosition()),InteractionHand.MAIN_HAND);
                }
                case 17 -> press(mc,330,182,-1);
                case 31 -> mc.setScreen(null);
                case 52 -> {
                    var m=mc.level.getEntity(who);
                    check(m instanceof QixiaHeroEntity&&p.getMainHandItem().is(QixiaItems.CHALLENGE.get()),"challenge missing");
                    mc.gameMode.interact(p,m,InteractionHand.MAIN_HAND);
                }
                case 64 -> check(mc.screen instanceof QixiaPanelScreen,"challenge "+mc.screen);
                case 70 -> {if(mc.screen!=null)mc.screen.onClose();}
            }
        }catch(Exception ex){ex.printStackTrace();check(false,"client "+ex);}
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e){
        if(!RUN||done||last==t||t<=0)return;
        if(Arrays.binarySearch(takes,t)>=0){last=t;shot(Minecraft.getInstance(),t);}
    }
}
