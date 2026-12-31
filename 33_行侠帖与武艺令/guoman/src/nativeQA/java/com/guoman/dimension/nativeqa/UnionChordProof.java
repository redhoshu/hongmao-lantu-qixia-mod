package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.chord.*;
import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.chord.Chord.*;
import static com.guoman.dimension.nativeqa.UnionProbe.*;

/** Scratch-save only. Real key mapping, real payloads and damage. Extra seats are test profiles. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class UnionChordProof {
    private static final boolean RUN=ON && mode.matches("chord[1-7].*");
    private static final int N=RUN?mode.charAt(5)-'0':0;
    private static final boolean JOINING=mode.contains("join"),CANCEL=mode.contains("break"),GRUNT=mode.contains("grunt");
    private static final Vec3 HOME=new Vec3(144.5,226,-2.5);
    private static final List<ServerPlayer> players=new ArrayList<>();
    private static volatile int serverAge,scene=-1;
    private static volatile boolean go,finished;
    private static volatile String fail="";
    private static Mob dummy;
    private static int localAge,call=-1,launch=-1,ended=-1,realShot,shotIndex;
    private static float health,lowest,highestY;
    private static double qi,lowQi;
    private static boolean entered;
    private static float breakHealth=-1;
    private static void check(boolean b,String why){
        if(!b && fail.isEmpty()){fail=why;log("t="+serverAge+" "+why);}
    }
    static void clear(ServerPlayer p){
        p.getServer().tickRateManager().setTickRate(20f);
        if(dummy!=null)dummy.discard();
        for(var partner:players){
            Gathering.logout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(partner));
            p.connection.send(new ClientboundRemoveEntitiesPacket(partner.getId()));
            p.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(partner.getUUID())));
        }
        p.setGameMode(GameType.CREATIVE);
        p.getPersistentData().remove("qixia:chord_wound");
        players.clear();finished=true;
    }
    private static void spawn(ServerPlayer p){
        var l=p.serverLevel();var site=BlockPos.containing(HOME);
        l.setDayTime(mode.contains("night")?13900:10950);l.setWeatherParameters(20000,0,false,false);
        p.setGameMode(GameType.CREATIVE);p.stopUsingItem();
        p.getPersistentData().remove("qixia:chord_wound");
        if(QixiaSwordFlight.flying(p))QixiaSwordFlight.stop(p,"");
        if(QixiaUltimatePerformance.active(p))QixiaUltimatePerformance.stopForCommand(p);
        for(int x=-15;x<=15;x++)for(int z=-15;z<=15;z++){
            int d=x*x+z*z;
            if(d>218)continue;
            var a=site.offset(x,-1,z-9);
            var b=d>=198?Blocks.DEEPSLATE_BRICKS:d>185 || d<=12 || (x==0||z==0) && d%3!=0
                    ?Blocks.POLISHED_BLACKSTONE:d>155 || d>23 && d<33?Blocks.SMOOTH_SANDSTONE:Blocks.STONE_BRICKS;
            l.setBlock(a,b.defaultBlockState(),3);
        }
        for(var e:l.getEntitiesOfClass(Mob.class,new net.minecraft.world.phys.AABB(site).inflate(32)))
            if(e.getTags().contains("qixia_union_test") || e instanceof net.minecraft.world.entity.monster.Monster)e.discard();
        p.teleportTo(l,HOME.x,HOME.y,HOME.z,180,mode.contains("close")?19f:3.1f);
        p.setGameMode(GameType.SURVIVAL);p.getFoodData().setFoodLevel(20);p.setHealth(p.getMaxHealth());
        p.getInventory().clearContent();p.getInventory().selected=0;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
        p.setItemSlot(EquipmentSlot.MAINHAND,QixiaItems.sword(QixiaIdentity.HONGMAO).get().getDefaultInstance());
        p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        QixiaQi.set(p,64);
        dummy=mode.contains("close")?EntityType.COW.create(l):QixiaFoeEntities.type(GRUNT?QixiaFoeVariant.MO_JIAO_JIN:QixiaFoeVariant.HEI_XIAOHU).create(l);
        dummy.setNoAi(true);dummy.setPersistenceRequired();dummy.addTag("qixia_union_test");
        dummy.moveTo(HOME.x,HOME.y,HOME.z-(mode.contains("close")?2.35:9),0,0);l.addFreshEntity(dummy);
        if(mode.contains("close"))dummy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        dummy.setHealth(dummy.getMaxHealth());
        QixiaNpcCultivation.setQi(dummy,QixiaNpcCultivation.maxQi(dummy));
        health=lowest=dummy.getHealth();qi=lowQi=QixiaNpcCultivation.qi(dummy);
        for(int i=1;i<N;i++){
            String name="QixiaTest"+i;
            var partner=new FakePlayer(l,new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)),name));
            Vec3 pos=HOME.add((i+1)/2*(i%2==0?-2:2),0,-i*.8);
            partner.setPos(pos);
            partner.setYRot((float)Math.toDegrees(Math.atan2(HOME.x-pos.x,pos.z-HOME.z+9))+180);
            partner.setXRot(4);partner.setShiftKeyDown(true);
            var who=mode.contains("same")?QixiaIdentity.HONGMAO:QixiaIdentity.values()[i];
            partner.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaWeaponGrades.swordOf(who,QixiaWeaponGrades.Grade.DIAMOND).get()));
            p.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(partner)));
            p.connection.send(new ClientboundAddEntityPacket(partner,0,partner.blockPosition()));
            p.connection.send(new ClientboundSetEquipmentPacket(partner.getId(),List.of(Pair.of(EquipmentSlot.MAINHAND,partner.getMainHandItem()))));
            players.add(partner);
        }
        log("PROBE n="+N+" local joins="+JOINING+" bots="+players.size()+" enemy="+dummy.getName().getString()+" hp="+health);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)public static void server(ServerTickEvent.Post e){
        var server=e.getServer();
        if(!RUN || finished || server.getPlayerList().getPlayers().isEmpty()
                || !server.getWorldPath(LevelResource.ROOT).normalize().endsWith("NativeTest"))return;
        var p=server.getPlayerList().getPlayers().getFirst();
        if(p.tickCount<10)return;
        int t=++serverAge;
        if(t==2)spawn(p);
        if(t==28 && mode.contains("film"))server.tickRateManager().setTickRate(mode.contains("quarter")?5f:10f);
        if(t==8||t==15)p.teleportTo(p.serverLevel(),HOME.x,HOME.y,HOME.z,180,mode.contains("close")?19f:3.1f);
        if(t<28 || !go)return;
        if(call<0){
            call=t;
            if(JOINING){
                var bot=players.getFirst();
                Gathering.key(bot,new SwordPackets.Intent(ASK,0));
                check(Gathering.group(bot)>0,"remote invitation failed");
            }
        }
        if(!fail.isEmpty()){clear(p);return;}
        if(!entered && Gathering.group(p)>0){
            entered=true;
            log("key accepted at "+t+" id="+Gathering.group(p)+" held="+p.getMainHandItem());
            check(QixiaWeaponGrades.swordIdentity(p.getMainHandItem())==QixiaIdentity.HONGMAO,"F swapped sword");
            if(N>1)for(var bot:players)if(Gathering.group(bot)==0)Gathering.key(bot,new SwordPackets.Intent(JOIN,Gathering.group(p)));
        }
        if(!entered && t>call+72)check(false,"F not accepted shift="+p.isShiftKeyDown()+" hand="+p.getMainHandItem()+" look="+p.getLookAngle()+" position="+p.position());
        if(N==1 && mode.contains("close") && t-call>=107 && t-call<=116){
            var eye=p.getEyePosition();
            log("close t="+(t-call)+" id="+Gathering.group(p)+" strength="+p.getAttackStrengthScale(.5f)
               +" reach="+p.canInteractWithEntity(dummy,0)+" d="+p.distanceTo(dummy)
               +" aimed="+dummy.getBoundingBox().inflate(.08).clip(eye,eye.add(p.getLookAngle().scale(100))).isPresent()
               +" hit="+p.getLastHurtMobTimestamp()+" hurtTime="+dummy.hurtTime+" pos="+p.position()+" enemy="+dummy.position());
        }
        if(Gathering.charging(p)){
            if(launch<0){launch=t;log("flight started t="+t);}
            highestY=Math.max(highestY,(float)p.getY());
            if(t==launch+50){
                float hp=p.getHealth();
                p.hurt(p.damageSources().magic(),1000f);
                check(p.getHealth()==hp,"charge interrupted by incoming damage");
            }
        }else if(launch>=0 && ended<0){ended=t;breakHealth=p.getHealth();log("touchdown HP="+breakHealth+" t="+t+" pos="+p.position()+" wound="+Gathering.wound(p));}
        if(launch>=0)scene=t-launch;else scene=t-call-200;
        if(dummy!=null){
            lowest=Math.min(lowest,dummy.getHealth());
            lowQi=Math.min(lowQi,QixiaNpcCultivation.qi(dummy));
        }
        if(ended>0 && t>ended+(CANCEL?60:30) || N==1 && t>=call+133 || t>call+320){
            log("impact n="+N+" initial="+health+" low="+lowest+" qi="+qi+" -> "+lowQi+" maxY="+highestY);
            if(N==1){
                check(launch<0 && Gathering.group(p)==0,"solo launched");
                check(mode.contains("close")?lowest<health && lowest>health*.5f:health==lowest,"ordinary reach damage "+lowest);
            }
            else if(CANCEL)check(launch>=0 && Gathering.wound(p)>=510 && breakHealth<=p.getMaxHealth()*.2f+.01,"force cancel did not injure "+p.getHealth());
            else{
                check(highestY>HOME.y+15 && !p.isNoGravity(),"flight or release");
                check(Math.abs(health*(1-percent(N)*.01)-lowest)<.05,"wrong hp "+lowest);
                check(GRUNT?lowQi==qi:lowQi<qi,"guard qi mismatch");
            }
            clear(p);
        }
    }
    private static void swap(Minecraft mc,boolean down){
        var key=mc.options.keySwapOffhand;
        KeyMapping.set(key.getKey(),down);if(down)KeyMapping.click(key.getKey());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)public static void local(ClientTickEvent.Post e){
        if(!RUN)return;
        var mc=Minecraft.getInstance();
        if(done){if(++after>5)mc.stop();return;}
        if(++age>2000){end(mc,false,"client timeout");return;}
        if(mc.player==null||serverAge<28 || mc.level==null || mc.getOverlay()!=null)return;
        if(++localAge==2){
            mc.options.hideGui=false;
            new java.io.File(mc.gameDirectory,"screenshots").mkdirs();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            go=true;
        }
        if(localAge==7 && !JOINING)mc.options.keyShift.setDown(true);
        if(localAge==(JOINING?32:13))swap(mc,true);
        if(localAge==(JOINING?35:17)){swap(mc,false);mc.options.keyShift.setDown(false);}
        if(CANCEL && scene>=12 && scene<50){
            mc.options.keyShift.setDown(true);
            if(scene>=18 && realShot==0){swap(mc,true);realShot++;}
        }
        if(CANCEL && scene>=50){mc.options.keyShift.setDown(false);swap(mc,false);}
        if(finished){
            if(mode.contains("film"))check(UnionScrollCapture.finish(),"video finish");
            check(mc.getCameraEntity()==mc.player,"lost camera");
            check(entered,"no key");
            end(mc,fail.isEmpty(),"local input + actor test, shots="+shotIndex+" "+fail);
        }
    }
    private static int previous=-500;
    @SubscribeEvent public static void snap(RenderFrameEvent.Post e){
        if(!RUN||done||!go||serverAge<29||finished)return;
        if(mode.contains("film") && call>=0){
            int frame=(serverAge-call)*3;
            if(frame+2>=num){
                var mc=Minecraft.getInstance();
                float alpha=mc.getTimer().getGameTimeDeltaPartialTick(false);
                frame+=Math.clamp((int)(alpha*3),0,2);
                if(frame>=num){
                    UnionScrollCapture.capture(mc,frame);num=frame+1;
                }
            }
        }
        int k=scene;
        if(k<=previous || k==-1 && previous==-500)return;
        var mc=Minecraft.getInstance();
        if(k<0){
            int t=k+200;
            if(t==20 || t==21 || t==49 || t==50 || t==78)shot(mc,t+500);
        }else if(shotIndex<takes.length && k>=takes[shotIndex]){
            shot(mc,takes[shotIndex++]);
            while(shotIndex<takes.length && takes[shotIndex]<=k)shotIndex++;
        }
        previous=k;
    }
}
