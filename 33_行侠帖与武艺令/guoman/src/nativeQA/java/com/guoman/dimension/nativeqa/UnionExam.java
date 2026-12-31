package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.fx.PlayerFolio;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.epic.PlayerAscents;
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
public final class UnionExam {
    private static final boolean RUN=Boolean.getBoolean("guoman.unionQA") && "NativeTestWuyi33".equals(System.getProperty("guoman.nativePreview")) && mode.startsWith("chordexam");
    private static volatile int serverAge,frame=-1,number,completed;
    private static int last=-1,start,attack=-1,lead,impact;
    private static long prior;
    private static volatile boolean go,quit;
    private static volatile String error="";
    private static List<Art> entries;
    private static Mob dummy;
    private static final Vec3 HOME=new Vec3(144.5,226,-2.5);
    private static final float HEALTH=500;
    private static String code;
    private static boolean cancel;
    private static double high,far,distance;
    private static Vec3 prev;
    private static int focusId;
    private static void check(boolean flag,String issue){
        if(!flag&&error.isEmpty()){error=issue;log("exam issue "+issue+" number="+number+" id="+code);}
    }
    static ItemStack gear(Art a){
        var req=a.classic()==null?a.move().arms():QixiaArms.ofSword(a.classic().identity());
        return switch(req.grip()){
            case BARE -> ItemStack.EMPTY;
            case SWORD -> new ItemStack(Items.DIAMOND_SWORD);
            case AXE -> new ItemStack(QixiaFoeGear.NIU_AXE.get());
            case LUTE -> new ItemStack(QixiaItems.QIN.get());
            case STAFF -> new ItemStack(QixiaWeaponGrades.staff(QixiaWeaponGrades.Grade.NETHERITE).get());
            case WHIP -> new ItemStack(QixiaItems.METEOR.get());
            case SEVEN_SWORD -> new ItemStack(QixiaItems.sword(req.swords().isEmpty()?QixiaIdentity.HONGMAO:req.swords().getFirst()).get());
        };
    }
    private static void setup(ServerPlayer p,Art a){
        var l=p.serverLevel();var data=p.getPersistentData();
        if(dummy!=null)dummy.discard();
        for(var m:l.getEntitiesOfClass(Mob.class,new AABB(BlockPos.containing(HOME)).inflate(32)))m.discard();
        p.stopUsingItem();p.removeAllEffects();p.clearFire();p.resetFallDistance();
        p.teleportTo(l,HOME.x,HOME.y,HOME.z,180,9);
        p.setDeltaMovement(Vec3.ZERO);p.hurtMarked=true;
        p.setHealth(p.getMaxHealth());p.getFoodData().setFoodLevel(20);
        p.setItemSlot(EquipmentSlot.MAINHAND,gear(a));p.inventoryMenu.broadcastFullState();
        data.putString(QixiaPlayerData.IDENTITY,a.classic()==null?"hongmao":a.classic().identity().id());
        data.putBoolean("qixia:taught:"+a.id(),true);
        data.putString("qixia:wuyi_slot:0",a.id());
        data.putInt("qixia:wuyi_index",0);
        data.putInt(QixiaQi.MAX_KEY,350);
        QixiaQi.fill(p);Letters.changed(p);
        QixiaProficiency.set(p,QixiaArtGates.TECH_HUOWU,100);
        if(a.id().equals("yuhua.baibaoxiang")||a.id().equals("yuhua.yuguotianqing")||a.id().equals("doudou_ult"))p.setHealth(p.getMaxHealth()*.45f);
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        if(patch!=null)patch.setStamina(patch.getMaxStamina());
        code=a.classic()==null?a.id():CombatStroke.id(a.classic().identity(),a.id());
        cancel=QixiaArtGates.ID_TABOO.equals(code);
        double ahead=mode.contains("five")?6.15:code.endsWith("huoyunmantian")?5:2.88;
        dummy=EntityType.HUSK.create(l);
        dummy.setPersistenceRequired();dummy.setNoAi(true);dummy.setNoGravity(true);dummy.setSilent(true);
        dummy.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        dummy.moveTo(HOME.x+.68,HOME.y,HOME.z-ahead,0,0);
        l.addFreshEntity(dummy);
        dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        dummy.setHealth(HEALTH);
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
            l.setDayTime(8000);l.setWeatherParameters(20000,0,false,false);
            for(int dx=-12;dx<=12;dx++)for(int dz=-19;dz<=7;dz++)l.setBlock(BlockPos.containing(HOME).offset(dx,-1,dz),Blocks.STONE_BRICKS.defaultBlockState(),3);
            for(var m:l.getEntitiesOfClass(Mob.class,new AABB(BlockPos.containing(HOME)).inflate(30)))m.discard();
            for(String k:new HashSet<>(p.getPersistentData().getAllKeys()))if(k.startsWith("qixia:"))p.getPersistentData().remove(k);
            p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);
            p.getInventory().selected=0;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
            p.getPersistentData().put("qixia:wuyi_token",new ItemStack(QixiaItems.WUYI.get()).save(p.registryAccess()));
            entries=Art.ALL.stream().filter(a->!a.passive()).toList();
            check(entries.size()==119,"active skill count");
            if(mode.contains("demon"))entries=entries.stream().skip(87).toList();
            if(mode.contains("five"))entries=entries.stream().filter(a->List.of("changhong.feilongzaitian","bingpo.tiannvsanhua","tiaotiao_core","mojiao.sanbanfu","xuanfeng.fengjuancanyun").contains(a.id())).toList();
            if(mode.contains("windcheck"))entries=entries.stream().filter(a->a.id().equals("tiaotiao_core")).toList();
            if(mode.contains("sample"))entries=entries.stream().filter(a->List.of("changhong.yizhaosanshi",
                  "benlei.taijibaguagun","xuanfeng.tianqinshengong","mojiao.hamagong","mojiao.sanbanfu","bingpo.polian",
                  "mojiao.zhaohun","changhong.huoyunmantian","changhong.jilang","mojiao.jinshe").contains(a.id())).toList();
            log("WUYI real server exam "+entries.size());
        }
        if(t<30||!go)return;
        if(!error.isEmpty()||number>=entries.size()){
            if(dummy!=null)dummy.discard();
            p.setGameMode(GameType.CREATIVE);p.removeAllEffects();p.setHealth(p.getMaxHealth());
            p.teleportTo(l,HOME.x,HOME.y,HOME.z,180,4);p.getPersistentData().remove("qixia:wuyi_token");
            quit=true;return;
        }
        var a=entries.get(number);
        if(start==0){setup(p,a);return;}
        if(attack<0){
            if(t-start<8)return;
            if(!EpicArts.free(p)){check(t-start<150,"stuck before next cast "+a.id());return;}
            check(Manual.current(p)==a&&Manual.worn(p),"slot "+a.id());
            check(PlayerAscents.hasAnimation(code),"missing animation "+code);
            prior=UnionTrace.messages();
            check(a.perform(p,1),"cast rejected "+a.id()+" main="+p.getMainHandItem()+" qi="+QixiaQi.get(p));
            lead=UnionTrace.lead();attack=t;high=far=distance=0;prev=p.position();
            var focus=Footwork.focus(p);focusId=focus==null?-1:focus.getId();
            check(UnionTrace.messages()>prior&&code.equals(UnionTrace.lastId())&&lead>0,"missing wind "+code+" -> "+UnionTrace.lastId()+" t="+lead);
        }
        int k=t-attack;
        high=Math.max(high,p.getY()-HOME.y);
        far=Math.max(far,p.position().subtract(HOME).horizontalDistance());
        distance+=prev.distanceTo(p.position());prev=p.position();
        if(mode.contains("five")&&k%4==0)log("step "+k+" "+p.position()+" yaw="+p.getYRot());
        if(dummy.getHealth()<HEALTH&&impact<0)impact=k;
        if(k==Math.round(.5f*lead))frame=number*10+1;
        if(k==lead-2)frame=number*10+2;
        if(k==lead+2)frame=number*10+3;
        // Exercise interruption of the terrain-breaking taboo without detonating it.
        if(cancel&&k==Math.max(2,lead-7))p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        if(k>=lead+19&&!EpicArts.casting(p)&&!QixiaArtGates.sealing(p.getUUID())){
            check(!CombatStroke.winding(p),"stuck release "+code);
            check(impact==-1||impact>=lead-1,"damage before contact "+impact+" "+code);
            check(UnionTrace.messages()>=prior+2,"no release "+code);
            check(p.isAlive(),"dead");
            if(cancel)check(impact<0,"taboo failed to abort");
            log("WUYI id="+code+" lead="+lead+" contact="+impact+" delta="+(HEALTH-dummy.getHealth())
                    +" lift="+high+" displacement="+far+" distance="+distance+" lock="+focusId+" cd="+a.left(p)+" type="+(cancel?"cancel":"cast")+" i="+number+" hp="+p.getHealth());
            if(!mode.contains("survey")&&!cancel&&a.power()>0&&impact<0)check(false,"WUYI MISS "+code+" pos="+p.position()+" dummy="+dummy.position()+" sight="+p.hasLineOfSight(dummy)+" look="+p.getLookAngle());
            number++;completed++;start=0;
        }
        check(k<lead+120,"stuck cast "+code);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void local(ClientTickEvent.Post e){
        if(!RUN)return;
        var mc=Minecraft.getInstance();
        if(done){if(++after>7)mc.stop();return;}
        if(++age>15000){end(mc,false,"exam timeout");return;}
        if(mc.player==null||serverAge<25||mc.level==null||mc.getOverlay()!=null)return;
        if(!go){
            new java.io.File(mc.gameDirectory,"screenshots").mkdirs();
            mc.options.hideGui=false;mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            for(var a:Art.ALL)if(!a.passive()){
                String k=a.classic()==null?a.id():CombatStroke.id(a.classic().identity(),a.id());
                var style=PlayerFolio.style(k);
                check(style!=null&&style.active()&&!style.ritual()&&style.start()!=null&&style.follow()!=null,"VFX "+k);
            }
            go=true;
        }
        if(quit){mc.options.setCameraType(CameraType.FIRST_PERSON);end(mc,error.isEmpty(),"skill exam "+completed+" "+error);}
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void hide(net.neoforged.neoforge.client.event.RenderLivingEvent.Pre<?,?> event){
        if(RUN&&dummy!=null&&event.getEntity().getId()==dummy.getId())event.setCanceled(true);
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e){
        if(!RUN||!go||done||frame<0||frame==last)return;
        int k=frame;last=k;
        if(!mode.contains("lean")||k%10==2)shot(Minecraft.getInstance(),k);
    }
}
