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
public final class UnionFoot {
    private static final boolean RUN=Boolean.getBoolean("guoman.unionQA") && "NativeTestWuyi33".equals(System.getProperty("guoman.nativePreview")) && mode.startsWith("chordfoot");
    private static volatile int serverAge,frame=-1,number,completed;
    private static int last=-1,start,attack=-1,lead,impact;
    private static long prior;
    private static volatile boolean go,quit;
    private static volatile String error="";
    private static List<Art> entries;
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
    private static void setup(ServerPlayer p,Art a){
        var l=p.serverLevel();var data=p.getPersistentData();
        for(Mob foe:spar)foe.discard();spar.clear();
        for(var m:l.getEntitiesOfClass(Mob.class,new AABB(BlockPos.containing(HOME)).inflate(32)))m.discard();
        p.stopUsingItem();p.removeAllEffects();p.clearFire();p.resetFallDistance();
        p.teleportTo(l,HOME.x,HOME.y,HOME.z,180,9);
        p.setDeltaMovement(Vec3.ZERO);p.hurtMarked=true;
        p.setHealth(p.getMaxHealth());p.getFoodData().setFoodLevel(20);
        p.setItemSlot(EquipmentSlot.MAINHAND,UnionExam.gear(a));p.inventoryMenu.broadcastFullState();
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
        double ahead=code.endsWith("yizhaosanshi")?4.55:6.15;
        boolean multi=BladePath.of(code).relay();
        for(int i=0;i<(multi?3:1);i++){
            var foe=EntityType.HUSK.create(l);
            foe.setNoAi(true);foe.setPersistenceRequired();foe.setNoGravity(true);foe.setSilent(true);
            foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            foe.moveTo(HOME.x+(i==0?.18:i==1?2.74:-2.12),HOME.y,HOME.z-ahead-(i==0?0:i==1?1.3:2.9),i==0?0:i==1?29:-25,0);
            l.addFreshEntity(foe);foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
            foe.setHealth(HEALTH);spar.add(foe);
        }
        dummy=spar.getFirst();
        if(mode.contains("wall"))for(int x=-6;x<=6;x++)for(int y=0;y<6;y++)
            l.setBlock(BlockPos.containing(HOME).offset(x,y,-3),Blocks.STONE_BRICKS.defaultBlockState(),3);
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
            l.setDayTime(10900);l.setWeatherParameters(20000,0,false,false);
            for(int dx=-12;dx<=12;dx++)for(int dz=-19;dz<=7;dz++)l.setBlock(BlockPos.containing(HOME).offset(dx,-1,dz),Blocks.STONE_BRICKS.defaultBlockState(),3);
            for(int x=-6;x<=6;x++)for(int y=0;y<6;y++)l.setBlock(BlockPos.containing(HOME).offset(x,y,-3),Blocks.AIR.defaultBlockState(),3);
            for(int x=-7;x<=7;x++)for(int z=-16;z<=3;z++)
                l.setBlock(BlockPos.containing(HOME).offset(x,2,z),mode.contains("roof")?Blocks.SMOOTH_STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
            for(var m:l.getEntitiesOfClass(Mob.class,new AABB(BlockPos.containing(HOME)).inflate(30)))m.discard();
            for(String k:new HashSet<>(p.getPersistentData().getAllKeys()))if(k.startsWith("qixia:"))p.getPersistentData().remove(k);
            p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);
            p.getInventory().selected=0;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
            p.getPersistentData().put("qixia:wuyi_token",new ItemStack(QixiaItems.WUYI.get()).save(p.registryAccess()));
            entries=Art.ALL.stream().filter(a->!a.passive()).toList();
            check(entries.size()==119,"active skill count");
            List<String> ids=List.of("changhong.feilongzaitian","bingpo.tiannvsanhua","tiaotiao_core","mojiao.sanbanfu",
                    "xuanfeng.fengjuancanyun","changhong.yizhaosanshi","benlei.taijibaguagun","tiaotiao_ult");
            if(mode.contains("wall")||mode.contains("roof"))ids=List.of("changhong.feilongzaitian","tiaotiao_core","changhong.yizhaosanshi");
            if(mode.contains("axe"))ids=List.of("mojiao.sanbanfu");
            if(mode.contains("one"))ids=List.of("changhong.feilongzaitian");
            if(mode.contains("link"))ids=List.of("changhong.yizhaosanshi","benlei.taijibaguagun","tiaotiao_ult");
            var order=ids;
            entries=entries.stream().filter(a->order.contains(a.id())).sorted(Comparator.comparingInt(a->order.indexOf(a.id()))).toList();
            log("WUYI real server exam "+entries.size());
        }
        if(t<30||!go)return;
        if(!error.isEmpty()||number>=entries.size()){
            for(Mob foe:spar)foe.discard();spar.clear();
            p.setGameMode(GameType.CREATIVE);p.removeAllEffects();p.setHealth(p.getMaxHealth());
            p.teleportTo(l,HOME.x,HOME.y,HOME.z,180,4);p.getPersistentData().remove("qixia:wuyi_token");
            if(FILM)server.tickRateManager().setTickRate(20);
            quit=true;return;
        }
        var a=entries.get(number);
        if(start==0){setup(p,a);return;}
        if(attack<0){
            if(mode.contains("axe")&&t-start<33){
                if(t-start>=15){seq=4;since=t-start-15;}
                return;
            }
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
        since=k;seq=number;
        if(code.equals("changhong.feilongzaitian")&&k>=3&&k<22&&!mode.contains("wall"))
            dummy.setPos(dummy.getX()+.074,dummy.getY(),dummy.getZ());
        high=Math.max(high,p.getY()-HOME.y);
        far=Math.max(far,p.position().subtract(HOME).horizontalDistance());
        distance+=prev.distanceTo(p.position());prev=p.position();
        if(k%2==0)log("step "+k+" "+p.position()+" yaw="+p.getYRot());
        if(dummy.getHealth()<HEALTH&&impact<0)impact=k;
        if(k==Math.round(.5f*lead))frame=number*10+1;
        if(k==lead-2)frame=number*10+2;
        if(k==lead+2)frame=number*10+3;
        // Exercise interruption of the terrain-breaking taboo without detonating it.
        if(cancel&&k==Math.max(2,lead-7))p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        if(k>=lead+Math.max(19,BladePath.of(code).tail()+12)&&!EpicArts.casting(p)&&!QixiaArtGates.sealing(p.getUUID())){
            check(!CombatStroke.winding(p),"stuck release "+code);
            check(impact==-1||impact>=lead-1,"damage before contact "+impact+" "+code);
            check(UnionTrace.messages()>=prior+2,"no release "+code);
            check(p.isAlive(),"dead");
            if(cancel)check(impact<0,"taboo failed to abort");
            log("WUYI id="+code+" lead="+lead+" contact="+impact+" delta="+(HEALTH-dummy.getHealth())
                    +" lift="+high+" displacement="+far+" distance="+distance+" lock="+focusId+" cd="+a.left(p)+" type="+(cancel?"cancel":"cast")+" i="+number+" hp="+p.getHealth());
            String logline="feet "+code+" victims="+spar.stream().map(x->String.valueOf(HEALTH-x.getHealth())).toList()+" tick="+t;
            log(logline);
            if(mode.contains("wall"))check(impact<0&&far<3.6&&focusId<0,"crossed wall "+logline);
            else if(mode.contains("roof"))check(high<.19&&focusId==dummy.getId()&&far>1&&impact>=0,"roof "+logline);
            else if(!mode.contains("survey")){
                check(focusId==dummy.getId()&&impact>=0&&far>1&&high>.3,logline);
                if(spar.size()>1)check(spar.stream().allMatch(x->x.getHealth()<HEALTH),logline);
            }
            since=-1;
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
        Vec3 pos=HOME.add(8.4,2.17,-6.48);
        Vec3 aim=HOME.add(0,1.35,-3.77);
        if(seq==1||seq==3||seq==5){pos=HOME.add(-7.28,2.48,-5.69);aim=HOME.add(.19,1.24,-3.81);}
        if(seq==2||seq==6||seq==7){pos=HOME.add(7.23,3.48,-2.65);aim=HOME.add(0,1.35,-4.65);}
        if(seq==4){pos=HOME.add(-7.16,3.48,-8.91);aim=HOME.add(0,1,-4.75);}
        var body=p.getPosition(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)).add(0,1,0);
        aim=aim.lerp(body,.37);
        if(mode.contains("axe")){
            aim=body.add(0,.14,-.17);
            if(seq==4)p.yBodyRotO=p.yBodyRot=p.yHeadRotO=p.yHeadRot=180;
            pos=body.add(mode.contains("other")?-2.63:2.63,.26,-.69);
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
        if(stamp!=sample && (since%(mode.contains("axe")?1:3)==0||since==lead)){
            sample=stamp;shot(mc,stamp);
        }
    }
}
