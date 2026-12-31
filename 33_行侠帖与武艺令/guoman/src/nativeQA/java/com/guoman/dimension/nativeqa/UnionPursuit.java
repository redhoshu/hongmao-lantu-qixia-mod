package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.fx.PlayerFolio;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.wuyi.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import java.util.*;
import static com.guoman.dimension.nativeqa.UnionProbe.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class UnionPursuit {
    private static final boolean RUN=Boolean.getBoolean("guoman.unionQA") && "NativeTestWuyi33".equals(System.getProperty("guoman.nativePreview")) && mode.startsWith("chordchase");
    private static volatile int serverAge,frame=-1,number,completed;
    private static int last=-1,start,attack=-1,lead,impact;
    private static long prior;
    private static volatile boolean go,quit;
    private static volatile String error="";
    private static final String[] entries=mode.contains("axe")?new String[]{"niu_xuanfeng ox_right","niu_xuanfeng ox_left",
        "niu_xuanfeng broadside","niu_xuanfeng both_axes"}:new String[]{"hongmao fire_wheel","tiaotiao swallow_dive","lantu moon_cross","dada bamboo_bend",
            "daben cloud_hammer","doudou rain_drop","shali cloud_hook","hei_xiaohu demon_palm","hei_xinhu black_sun"};
    private static Mob actor;
    private static SwordSchools.Strike move;
    private static volatile int star;
    private static Mob dummy;
    private static final Vec3 HOME=new Vec3(144.5,242,-2.5);
    private static final float HEALTH=500;
    private static String code;
    private static boolean cancel;
    private static double high,far,distance;
    private static Vec3 prev;
    private static int focusId;
    private static void check(boolean flag,String issue){
        if(!flag&&error.isEmpty()){error=issue;log("exam issue "+issue+" number="+number+" id="+code);}
    }
    private static final List<Mob> spar=new ArrayList<>();
    private static final boolean FILM=mode.contains("film");
    private static final boolean POV=mode.contains("pov");
    private static volatile int since=-1,seq=-1;
    private static Entity eye;
    private static int sample=-1;
    private static void setup(ServerPlayer p){
        var l=p.serverLevel();
        for(Mob foe:spar)foe.discard();spar.clear();
        code=entries[number];String school=code.split(" ")[0];
        if(school.equals("niu_xuanfeng")){
            actor=QixiaFoeEntities.type(QixiaFoeVariant.NIU_XUANFENG).create(l);
            actor.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaFoeGear.NIU_AXE.get()));
            actor.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(QixiaFoeGear.NIU_AXE.get()));
        }else if(school.equals("hei_xiaohu"))actor=QixiaFoeEntities.type(QixiaFoeVariant.HEI_XIAOHU).create(l);
        else if(school.equals("hei_xinhu")) actor=HeartTigerEntities.type().create(l);
        else {
            var key=QixiaIdentity.valueOf(school.toUpperCase(Locale.ROOT));
            actor=QixiaHeroEntities.type(key).create(l);
            actor.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(key).get()));
        }
        actor.setPersistenceRequired();actor.moveTo(HOME.x,HOME.y,HOME.z,180,0);
        actor.yHeadRot=actor.yBodyRot=180;
        l.addFreshEntity(actor);star=actor.getId();
        move=SwordSchools.strikes(actor).stream().filter(v->v.motion().equals(code.split(" ")[1])).findFirst().orElseThrow();
        lead=move.load();
        dummy=EntityType.HUSK.create(l);
        dummy.setNoAi(true);dummy.setPersistenceRequired();dummy.setNoGravity(true);dummy.setSilent(true);
        dummy.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        dummy.moveTo(HOME.x,HOME.y,HOME.z-(school.equals("niu_xuanfeng")&&!move.motion().equals("both_axes")?2.34:Math.min(5.24,1.35+lead*.26)),0,0);
        l.addFreshEntity(dummy);dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        dummy.setHealth(HEALTH);spar.add(dummy);spar.add(actor);
        if(!mode.contains("auto")){actor.goalSelector.removeAllGoals(g->true);actor.targetSelector.removeAllGoals(g->true);}
        start=serverAge;attack=-1;impact=-1;frame=-1;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void server(ServerTickEvent.Post e){
        var server=e.getServer();
        if(!RUN||done||quit||server.getPlayerList().getPlayers().isEmpty()
                || !java.nio.file.Files.exists(server.getWorldPath(LevelResource.ROOT).resolve("guoman_qa33.flag")))return;
        var p=server.getPlayerList().getPlayers().getFirst();
        if(p.tickCount<15)return;
        var l=p.serverLevel();int t=++serverAge;
        if(t==2){
            l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,server);
            l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,server);
            if(FILM)server.tickRateManager().setTickRate(10);
            l.setDayTime(9000);l.setWeatherParameters(20000,0,false,false);
            for(int dx=-12;dx<=12;dx++)for(int dz=-19;dz<=7;dz++)l.setBlock(BlockPos.containing(HOME).offset(dx,-1,dz),Blocks.STONE_BRICKS.defaultBlockState(),3);
            for(int x=-6;x<=6;x++)for(int y=0;y<6;y++)l.setBlock(BlockPos.containing(HOME).offset(x,y,-3),Blocks.AIR.defaultBlockState(),3);
            for(int x=-7;x<=7;x++)for(int z=-16;z<=3;z++)
                l.setBlock(BlockPos.containing(HOME).offset(x,2,z),mode.contains("roof")?Blocks.SMOOTH_STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
            for(var m:l.getEntitiesOfClass(Mob.class,new AABB(BlockPos.containing(HOME)).inflate(30)))m.discard();
            for(String k:new HashSet<>(p.getPersistentData().getAllKeys()))if(k.startsWith("qixia:"))p.getPersistentData().remove(k);
            p.setGameMode(GameType.CREATIVE);
            p.teleportTo(l,HOME.x,HOME.y,HOME.z-15,0,4);
        }
        if(t<30||!go)return;
        if(!error.isEmpty()||number>=entries.length){
            for(Mob foe:spar)foe.discard();spar.clear();
            p.setGameMode(GameType.CREATIVE);p.removeAllEffects();p.setHealth(p.getMaxHealth());
            p.teleportTo(l,HOME.x,HOME.y,HOME.z,180,4);p.getPersistentData().remove("qixia:wuyi_token");
            if(FILM)server.tickRateManager().setTickRate(20);
            quit=true;return;
        }
        if(start==0){setup(p);return;}
        if(attack<0){
            if(t-start<20){
                if(mode.contains("axe")&&t-start>=9){seq=number+4;since=t-start-9;}
                actor.getNavigation().stop();
                actor.yHeadRot=actor.yBodyRot=180;
                return;
            }
            var patch=EpicFightCapabilities.getEntityPatch(actor,EpicNpcPatches.Patch.class);
            if(patch==null){check(false,"missing patch");return;}
            actor.setTarget(dummy);
            actor.getNavigation().stop();actor.setDeltaMovement(Vec3.ZERO);
            actor.setYRot(180);actor.yHeadRot=actor.yBodyRot=180;
            prev=actor.position();high=far=distance=0;attack=t;
            if(!mode.contains("auto"))patch.playAnimationSynchronized(move.animation(),0);
        }
        int k=t-attack;since=k;seq=number;
        if(mode.contains("auto")&&actor.getTarget()!=dummy)actor.setTarget(dummy);
        high=Math.max(high,actor.getY()-HOME.y);
        far=Math.max(far,actor.position().subtract(HOME).horizontalDistance());
        distance+=prev.distanceTo(actor.position());prev=actor.position();
        if(dummy.getHealth()<HEALTH&&impact<0)impact=k;
        if(k<=lead+7)log("pos "+k+" "+prev.subtract(HOME)+" yaw="+actor.getYRot()+" near="+actor.distanceTo(dummy));
        if(k>=(mode.contains("auto")?85:move.ticks()+6)){
            String stats="pursuit "+code+" h="+high+" far="+far+" length="+distance+" impact="+impact+" hp="+(HEALTH-dummy.getHealth());
            log(stats);
            if(!mode.contains("survey"))check((mode.contains("axe")||high>.55&&far>1)&&impact>=0,stats);
            since=-1;number++;completed++;start=0;
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void local(ClientTickEvent.Post e){
        if(!RUN)return;
        var mc=Minecraft.getInstance();
        if(done){if(++after>7)mc.stop();return;}
        if(++age>15000){end(mc,false,"exam timeout");return;}
        if(mc.player==null||serverAge<25||mc.level==null||mc.getOverlay()!=null)return;
        if(!go){
            new java.io.File(mc.gameDirectory,"screenshots").mkdirs();
            oldGui=mc.options.hideGui;
            mc.options.hideGui=!mode.contains("hud");mc.options.setCameraType(CameraType.FIRST_PERSON);
            if(!POV){eye=EntityType.MARKER.create(mc.level);}
            go=true;
        }
        if(quit){
            if(eye!=null){mc.setCameraEntity(mc.player);eye=null;}
            if(FILM)check(UnionScrollCapture.finish(),"film");
            end(mc,error.isEmpty(),"movement "+completed+" "+error);
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Pre e){
        if(!RUN||!go||quit||done||eye==null)return;
        var p=Minecraft.getInstance().player;
        if(p==null)return;
        var mc=Minecraft.getInstance();
        Entity who=mc.level.getEntity(star);
        if(who==null)return;
        var body=who.getPosition(mc.getTimer().getGameTimeDeltaPartialTick(false)).add(0,1,0);
        Vec3 pos=HOME.add(seq%2==0?4.63:-4.63,1.48,-4.26);
        Vec3 aim=HOME.add(0,1.47,-3.61).lerp(body,.54);
        if(mode.contains("axe")){
            aim=body.add(0,.23,-.06);
            double side=seq%4==1?-3.34:seq%4==3?1.46:3.34;
            pos=body.add(side,.39,seq%4==3?-3.32:-.95);
        }
        Vec3 d=aim.subtract(pos);
        Minecraft.getInstance().setCameraEntity(eye);
        eye.setPos(pos);eye.xOld=eye.xo=pos.x;eye.yOld=eye.yo=pos.y;eye.zOld=eye.zo=pos.z;
        eye.setYRot(eye.yRotO=(float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        eye.setXRot(eye.xRotO=(float)Math.toDegrees(Math.atan2(-d.y,d.horizontalDistance())));
    }
    @SubscribeEvent public static void capture(RenderFrameEvent.Post e){
        if(eye!=null&&Minecraft.getInstance().getCameraEntity()==eye)Minecraft.getInstance().setCameraEntity(Minecraft.getInstance().player);
        if(!RUN||!go||quit||done||since<0||seq<0)return;
        int stamp=seq*100+since;
        var mc=Minecraft.getInstance();
        if(FILM){
            int frame=stamp*3+Math.clamp((int)(mc.getTimer().getGameTimeDeltaPartialTick(false)*3),0,2);
            if(frame>=num){UnionScrollCapture.capture(mc,frame);num=frame+1;}
        }
        if(stamp!=sample && (since%2==0||since==lead)){
            sample=stamp;shot(mc,stamp);
        }
    }
}
