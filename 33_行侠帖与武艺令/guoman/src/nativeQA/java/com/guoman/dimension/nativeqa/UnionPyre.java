package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.wuyi.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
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
import java.nio.file.Files;
import java.util.*;
import static com.guoman.dimension.nativeqa.UnionProbe.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class UnionPyre {
    private static final boolean RUN=Boolean.getBoolean("guoman.unionQA") && mode.startsWith("chordpyre")
            && "NativeTestPyre33".equals(System.getProperty("guoman.nativePreview"));
    private static final boolean GRIEF=mode.contains("crater"), MOVIE=mode.contains("film");
    private static final Vec3 HOME=new Vec3(144.5,246,-2.5);
    private static volatile int serverAge,k=-99;
    private static int call=-1,contact=-1,last=-1,index;
    private static Mob core,edge,far,pet;
    private static final float HP=500;
    private static volatile boolean quit,go;
    private static volatile String error="";
    private static Entity eye;
    private static void check(boolean ok,String msg){
        if(!ok&&error.isEmpty()){error=msg;log("pyre issue "+msg);}
    }
    private static Mob enemy(ServerLevel l,double x,double z,boolean tame){
        Mob m=tame?EntityType.WOLF.create(l):EntityType.HUSK.create(l);
        m.setNoAi(true);m.setPersistenceRequired();m.setSilent(true);m.setNoGravity(true);
        m.moveTo(HOME.x+x,HOME.y,HOME.z-z,0,0);l.addFreshEntity(m);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HP);
        m.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        m.setHealth(HP);return m;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void server(ServerTickEvent.Post e){
        if(!RUN||done||quit)return;
        var server=e.getServer();
        var world=server.getWorldPath(LevelResource.ROOT).normalize();
        if(!world.endsWith("NativeTestPyre33")||!Files.exists(world.resolve("guoman_qa33.flag"))
                ||server.getPlayerList().getPlayers().isEmpty())return;
        var p=server.getPlayerList().getPlayers().getFirst();if(p.tickCount<20)return;
        int t=++serverAge;var l=p.serverLevel();
        if(t==2){
            for(var key:List.of(GameRules.RULE_DOMOBSPAWNING,GameRules.RULE_NATURAL_REGENERATION,GameRules.RULE_DAYLIGHT,GameRules.RULE_DOFIRETICK))
                l.getGameRules().getRule(key).set(false,server);
            l.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(GRIEF,server);
            l.setDayTime(mode.contains("day")?5800:12350);l.setWeatherParameters(18000,0,false,false);
            l.setChunkForced(18,-2,true);l.setChunkForced(19,-2,true);
            for(int x=-13;x<=13;x++)for(int z=-34;z<=6;z++){
                var pos=BlockPos.containing(HOME).offset(x,-1,z);
                var tile=z<-7?Blocks.STONE_BRICKS:Blocks.DEEPSLATE_BRICKS;
                if(x==0&&z%4==0)tile=Blocks.CHISELED_STONE_BRICKS;
                l.setBlock(pos,tile.defaultBlockState(),3);
            }
            for(var m:l.getEntitiesOfClass(Mob.class,new AABB(BlockPos.containing(HOME)).inflate(216)))m.discard();
            for(var id:new HashSet<>(p.getPersistentData().getAllKeys()))if(id.startsWith("qixia:"))p.getPersistentData().remove(id);
            p.getInventory().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);
            p.getInventory().selected=0;p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(l,HOME.x,HOME.y,HOME.z,180,1.7f);
            p.setDeltaMovement(Vec3.ZERO);p.hurtMarked=true;p.resetFallDistance();
            p.removeAllEffects();p.clearFire();p.setHealth(p.getMaxHealth());p.getFoodData().setFoodLevel(20);
            String id=QixiaArtGates.ID_TABOO;
            p.getPersistentData().put("qixia:wuyi_token",new ItemStack(QixiaItems.WUYI.get()).save(p.registryAccess()));
            p.getPersistentData().putBoolean("qixia:taught:"+id,true);
            p.getPersistentData().putString("qixia:wuyi_slot:0",id);
            p.getPersistentData().putInt(QixiaQi.MAX_KEY,350);
            p.getPersistentData().putString(QixiaPlayerData.IDENTITY,"hongmao");
            QixiaQi.fill(p);
            p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get()));
            p.inventoryMenu.broadcastFullState();Letters.changed(p);
            core=enemy(l,0,24,false);edge=enemy(l,146,24,false);far=enemy(l,154,24,false);pet=enemy(l,4,23,true);
            ((TamableAnimal)pet).tame(p);pet.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HP);pet.setHealth(HP);
            check(pet.getHealth()==HP,"pet baseline");
            if(MOVIE)server.tickRateManager().setTickRate(10);
        }
        if(!go||t<50)return;
        if(call<0){
            var patch=EpicFightCapabilities.getServerPlayerPatch(p);
            if(patch!=null)patch.setStamina(patch.getMaxStamina());
            check(Manual.current(p).perform(p,1),"cast denied");
            call=t;log("native taboo lead="+UnionTrace.lead()+" grief="+GRIEF);
        }
        k=t-call;
        if(k==55)check(p.getHealth()==20&&core.getHealth()==HP,"early HP loss");
        if(k==57){
            log("release hp="+p.getHealth()+" position="+p.position()+" qi="+QixiaQi.get(p));
            check(Math.abs(p.getHealth()-4)<.1&&p.hasEffect(MobEffects.WEAKNESS),"cost or weakness");
        }
        if(contact<0&&core.getHealth()<HP){
            contact=k;log("real impact tick="+k+" damage="+(HP-core.getHealth())+" edge="+(HP-edge.getHealth())+
                    " outside="+(HP-far.getHealth())+" pet="+(HP-pet.getHealth())+" actor="+p.getHealth());
        }
        if(k==83){
            check(contact>=60&&contact<72&&core.getHealth()<HP-65,"strike timing/damage "+contact);
            check(edge.getHealth()<HP&&far.getHealth()==HP&&pet.getHealth()==HP,"radius or friendly fire");
            check(core.getLastHurtByMob()==p,"credit");
        }
        if(k>186){
            int holes=0;
            for(int x=-9;x<=9;x++)for(int z=-33;z<=-14;z++)
                if(l.getBlockState(BlockPos.containing(HOME).offset(x,-1,z)).isAir())holes++;
            log("crater holes="+holes+" active="+QixiaCataclysm.isActive(p.getUUID()));
            check((holes>0)==GRIEF,"grief gamerule");check(!QixiaCataclysm.isActive(p.getUUID()),"leaked blast");
            core.discard();edge.discard();far.discard();pet.discard();
            l.setChunkForced(18,-2,false);l.setChunkForced(19,-2,false);
            p.setGameMode(GameType.CREATIVE);p.removeAllEffects();p.setHealth(20);
            if(MOVIE)server.tickRateManager().setTickRate(20);
            quit=true;
        }
    }
    @SubscribeEvent public static void local(ClientTickEvent.Post e){
        if(!RUN)return;
        var mc=Minecraft.getInstance();
        if(done){if(++after>8)mc.stop();return;}
        if(++age>2100){end(mc,false,"pyre timeout");return;}
        if(mc.level==null||mc.player==null||serverAge<23||mc.getOverlay()!=null)return;
        if(!go){
            new java.io.File(mc.gameDirectory,"screenshots").mkdirs();oldGui=mc.options.hideGui;
            mc.options.hideGui=!mode.contains("hud");
            mc.options.setCameraType(mode.contains("first")?CameraType.FIRST_PERSON:CameraType.THIRD_PERSON_BACK);
            if(mode.contains("wide")||mode.contains("side")){
                eye=EntityType.MARKER.create(mc.level);mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            go=true;
        }
        if(quit){
            if(eye!=null){mc.setCameraEntity(mc.player);eye=null;}
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            if(MOVIE)check(UnionScrollCapture.finish(),"encode");
            end(mc,error.isEmpty(),"live pyre "+error);
        }
    }
    @SubscribeEvent public static void view(RenderFrameEvent.Pre e){
        if(!RUN||!go||done||eye==null)return;
        boolean far=mode.contains("wide");
        Vec3 pos=far?HOME.add(45,18,34):HOME.add(6.1,2.55,-3.33);
        Vec3 aim=far?HOME.add(0,10,-22):HOME.add(.46,1.45,-1.38);
        var caster=Minecraft.getInstance().player;
        if(!far&&caster!=null){
            float dt=Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
            aim=aim.lerp(caster.getPosition(dt).add(0,1.14,-.25),.68);
        }
        Vec3 d=aim.subtract(pos);
        Minecraft.getInstance().setCameraEntity(eye);
        eye.setPos(pos);eye.xOld=eye.xo=pos.x;eye.yOld=eye.yo=pos.y;eye.zOld=eye.zo=pos.z;
        eye.setYRot(eye.yRotO=(float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        eye.setXRot(eye.xRotO=(float)Math.toDegrees(Math.atan2(-d.y,d.horizontalDistance())));
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e){
        if(eye!=null&&Minecraft.getInstance().getCameraEntity()==eye)Minecraft.getInstance().setCameraEntity(Minecraft.getInstance().player);
        if(!RUN||!go||done||quit||k<0)return;
        var mc=Minecraft.getInstance();
        if(MOVIE){
            int frame=k*3+Math.clamp((int)(mc.getTimer().getGameTimeDeltaPartialTick(false)*3),0,2);
            if(frame>=num){UnionScrollCapture.capture(mc,frame);num=frame+1;}
        }
        if(last!=k&&index<takes.length&&k>=takes[index]){
            last=k;shot(mc,takes[index++]);
            while(index<takes.length&&takes[index]<=k)index++;
        }
    }
}
