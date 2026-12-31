package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.wuyi.*;
import com.guoman.dimension.client.*;
import com.guoman.dimension.client.wuyi.*;
import net.minecraft.client.*;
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
public final class UnionWuyiProof {
    static final boolean RUN=Boolean.getBoolean("guoman.unionQA")&&"NativeTestWuyi33".equals(System.getProperty("guoman.nativePreview"))&&mode.startsWith("chordwu");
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
            mentor=QixiaHeroEntities.type(QixiaIdentity.LANTU).create(l);
            mentor.setNoAi(true);mentor.setPersistenceRequired();mentor.moveTo(144.5,226,-5,0,0);l.addFreshEntity(mentor);who=mentor.getId();
        }
        if(n==8||n==15)p.teleportTo(l,144.5,226,-2.5,180,6);
        if(t>7&&t<70&&t%3==0)log("pupil t="+t+" near="+(mentor==Mentors.near(p))+
                " avail="+Mentors.available(p,mentor)+" d="+p.distanceTo(mentor)+" seen="+p.hasLineOfSight(mentor)+
                " hurt="+p.hurtTime+" npc="+mentor.hurtTime+" pTarget="+p.getLastHurtMob()+
                " last="+p.getLastHurtByMob()+" teacher="+mentor.getTarget()+" provoke="+mentor.getLastHurtByMob()+
                " hate="+(mentor.getPersistentData().getLong("guoman:cp_hate_until")-l.getGameTime())+
                " using="+p.isUsingItem()+" charge="+QixiaSkillNet.charging(p)+" alive="+mentor.isAlive());
        if(t>=100&&dummy==null){
            log("mentor="+Mentors.name(mentor)+" met="+p.getPersistentData().getBoolean("qixia:met_lantu")+" equipped="+Manual.worn(p)
                    +" skill="+Manual.where(p,"lantu_core")+" passive="+Manual.where(p,"heart.hanxin"));
            check(Manual.worn(p)&&Manual.get(p,0)==Art.get("lantu_core")&&Manual.get(p,1)==Art.get("heart.hanxin"),"loadout");
            check(p.experienceLevel==22,"tuition "+p.experienceLevel);
            mentor.discard();
            dummy=EntityType.HUSK.create(l);dummy.setNoAi(true);dummy.setPersistenceRequired();
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(220);dummy.setHealth(220);
            dummy.moveTo(146.85,226,-5.35,0,0);l.addFreshEntity(dummy);
        }
        if(EpicArts.casting(p)&&cast<0){cast=t;log("cast "+t+" cost="+QixiaQi.get(p));}
        if(dummy!=null&&dummy.getHealth()<220&&hit<0){hit=t;log("hit "+hit+" hp="+dummy.getHealth());}
        if(t>=250&&!readyExit){
            check(cast>=0 && hit>cast,"R skill windup/damage "+cast+"/"+hit);
            check(!EpicArts.casting(p),"stuck casting");
            if(dummy!=null)dummy.discard();p.setGameMode(GameType.CREATIVE);
            readyExit=true;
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
        if(!reason.isEmpty()||readyExit){end(mc,reason.isEmpty(),"lesson / drag / inventory / press+release / damage "+reason);return;}
        try{
            switch(++t){
                case 3 -> mc.gameMode.useItem(p,InteractionHand.MAIN_HAND);
                case 13 -> {check(mc.screen instanceof SealScreen,"held right click");mc.setScreen(null);}
                case 17 -> {
                    var m=mc.level.getEntity(who);
                    mc.gameMode.interactAt(p,m,new EntityHitResult(m,m.getEyePosition()),InteractionHand.MAIN_HAND);
                }
                case 27 -> press(mc,330,182,-1);
                case 34 -> press(mc,36,73,0);
                case 40 -> press(mc,210,47,-1);
                case 44 -> press(mc,330,182,-1);
                case 50 -> press(mc,36,73,1);
                case 56 -> press(mc,169,47,-1);
                case 60 -> press(mc,76,221,1);
                case 64 -> press(mc,115,221,0);
                case 68 -> {mc.setScreen(null);mc.setScreen(new InventoryScreen(p));}
                case 74 -> mc.gameMode.handleInventoryMouseClick(0,36,0,ClickType.PICKUP,p);
                case 79 -> {
                    check(Manual.token(p.inventoryMenu.getCarried()),"cursor missing");
                    var w=ManualClient.window(mc.screen);check(w!=null,"missing slot");
                    NeoForge.EVENT_BUS.post(new ScreenEvent.MouseButtonPressed.Pre(mc.screen,w.x()+17,w.y()+30,0));
                }
                case 88 -> {check(ManualClient.worn()&&p.inventoryMenu.getCarried().isEmpty(),"equip failed");mc.screen.onClose();}
                case 90 -> {
                    var m=mc.level.getEntity(who);mc.gameMode.interact(p,m,InteractionHand.MAIN_HAND);
                }
                case 98 -> {check(mc.screen instanceof JournalScreen,"dialogue");mc.setScreen(null);}
                case 103 -> {p.getInventory().selected=1;mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);}
                case 115 -> QixiaKeybinds.SKILL_MAIN.setDown(true);
                case 145 -> QixiaKeybinds.SKILL_MAIN.setDown(false);
                case 232 -> {mc.options.setCameraType(CameraType.FIRST_PERSON);ManualClient.open(false);}
                case 246 -> mc.setScreen(null);
            }
        }catch(Exception ex){ex.printStackTrace();check(false,"client "+ex);}
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e){
        if(!RUN||done||last==t||t<=0)return;
        if(Arrays.binarySearch(takes,t)>=0){last=t;shot(Minecraft.getInstance(),t);}
    }
}
