package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.fx.FormMotion;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.File;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Only the isolated, disposable run/saves/preview. No synthetic animation or FX packets. */
@EventBusSubscriber(modid="guoman", value=Dist.CLIENT)
public final class Stage19VisualProbe {
    static final boolean ENABLED=Boolean.getBoolean("guoman.qaPreview") && "1".equals(System.getenv("GUOMAN_FX19"));
    private static final boolean FRONT="1".equals(System.getenv("GUOMAN_FX19_FRONT"));
    private static final boolean FILM="1".equals(System.getenv("GUOMAN_FX19_FILM"));
    private record Shot(String name, String art, QixiaIdentity player) {
        boolean first(){ return !FRONT&&(name.equals("first")||player!=null&&basic()); }
        boolean basic(){ return art.equals("basic"); }
        boolean boss(){ return name.equals("heart_tiger"); }
        boolean closeup(){ return player==null&&!basic(); }
        String entity(){ return boss()||name.equals("hei_xiaohu")?name:"hero_"+(basic()?name.equals("npc_basic")?"hongmao":name.substring(4):name); }
    }
    private static final List<String> FILTER=Arrays.asList(System.getenv().getOrDefault("GUOMAN_FX19_ONLY","").split(","));
    private static final boolean BOARD=FILTER.contains("board") || "1".equals(System.getenv("GUOMAN_FX19_BOARD"));
    private static Stage19BladeBoard board;
    private static final List<Shot> CASES=List.of(
        new Shot("hongmao","huowu.shisan",null),
        new Shot("lantu","bingpo.bingfengqianli",null),
        new Shot("hei_xiaohu","mojiao.tianmoluanwu",null),
        new Shot("first","changhong.hongmao_core",QixiaIdentity.HONGMAO),
        new Shot("third","bingpo.lantu_core",QixiaIdentity.LANTU),
        new Shot("shali","ziyun.ziyuntianzhao",null),
        new Shot("daben","benlei.leitingwanjun",null),
        new Shot("tiaotiao","qingguang.qinglongjiangmo",null),
        new Shot("doudou","yuhua.baofengzhouyu",null),
        new Shot("dada","xuanfeng.tianxuandizhuan",null),
        new Shot("heart_tiger","mojiao.wanqiguizong",null),
        new Shot("npc_basic","basic",null),
        new Shot("basic_hongmao","basic",QixiaIdentity.HONGMAO),
        new Shot("basic_lantu","basic",QixiaIdentity.LANTU),
        new Shot("basic_shali","basic",QixiaIdentity.SHALI),
        new Shot("basic_daben","basic",QixiaIdentity.DABEN),
        new Shot("basic_tiaotiao","basic",QixiaIdentity.TIAOTIAO),
        new Shot("basic_doudou","basic",QixiaIdentity.DOUDOU),
        new Shot("basic_dada","basic",QixiaIdentity.DADA),
        new Shot("npc_lantu","basic",null),
        new Shot("npc_shali","basic",null),
        new Shot("npc_daben","basic",null),
        new Shot("npc_tiaotiao","basic",null),
        new Shot("npc_doudou","basic",null),
        new Shot("npc_dada","basic",null)
    ).stream().filter(s->!FRONT||s.player==null).filter(s->FRONT||!s.name.startsWith("npc_")||s.name.equals("npc_basic")).filter(s->FILTER.contains("")||FILTER.contains(s.name)
          ||FILTER.contains("basic")&&s.basic()||FILTER.contains("grips")&&s.closeup()).toList();
    private static volatile boolean ready,done;
    private static volatile String error;
    private record Frame(int index,int actor,int target,int tick,int contact){}
    private static volatile Frame frame;
    private static volatile int cameraReady=-1;
    private static int index,age,contact;
    private static Vec3 base;
    private static Mob npc,target;
    private static CloseDuelGoal duel;
    private static boolean zoom;
    private static float health;
    private static int elapsed,scene=-1,last=-100,frames,windFrames,releaseFrames,poseFrames,total,seen;
    private static File output;
    private static CompletableFuture<Void> writer=CompletableFuture.completedFuture(null);

    private static void check(boolean pass,String what){
        if(!pass)throw new AssertionError("FX19 "+what);
    }
    private static void prepare(ServerPlayer p,Shot shot){
        var w=p.serverLevel();
        p.setInvulnerable(shot.player==null);
        p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        if(shot.player==null){
            p.teleportTo(w,base.x,base.y,base.z+(FRONT?3.92:shot.basic()?3.08:3.92),180,shot.boss()?1:FRONT?6:4);
            npc=Stage08Probe.mob(w,shot.entity());
            npc.addTag(ParasolCourt.TAG); // Suppress ambient AI choosing a different attack during the shot.
            float yaw=FRONT?0:shot.basic()?-82:shot.boss()?-23:-47;
            npc.moveTo(base.x-(!FRONT&&shot.basic()?.71:0),base.y,base.z,yaw,0);
            npc.setYHeadRot(yaw);npc.setYBodyRot(yaw);
            npc.setNoAi(true);npc.setAggressive(true);npc.setPersistenceRequired();
            QixiaNpcLoadout.ensure(npc);
            QixiaNpcCultivation.setLevel(npc,9);
            npc.setHealth(npc.getMaxHealth());
            QixiaNpcCultivation.setQi(npc,QixiaNpcCultivation.maxQi(npc));
            // Only the requested move is off cooldown. The real NPC selector still validates it.
            for(var def:QixiaArtBook.all()) if(!def.id().equals(shot.art))
                npc.getPersistentData().putLong("guoman:art_ready/"+def.id(),w.getGameTime()+1000);
            NpcStance.update(npc);
            check(w.addFreshEntity(npc),"spawn "+shot.name);
            if(shot.basic())duel=new CloseDuelGoal((PathfinderMob)npc,1,40);
        }else{
            p.teleportTo(w,base.x,base.y,base.z+(shot.first()?2.3:0),shot.first()?180:0,shot.first()?8:-6);
            QixiaQi.fill(p);
            QixiaArts.clearCooldown(p,QixiaArts.of(shot.player));
            p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(shot.player).get()));
        }
        p.inventoryMenu.broadcastChanges();
        target=EntityType.HUSK.create(w);
        double dx=FRONT||shot.first()?0:shot.basic()?.71:shot.boss()?1.05:1.98;
        double dz=FRONT?(shot.basic()?1.45:2.65):shot.first()?(shot.basic()?-.32:-1.56):shot.basic()?.18:shot.boss()?2.40:1.85;
        target.moveTo(base.x+dx,base.y,base.z+dz,FRONT?180:shot.first()?0:shot.basic()?98:133,0);
        target.setYBodyRot(target.getYRot());target.setYHeadRot(target.getYRot());
        target.setNoAi(true);target.setPersistenceRequired();
        if(!FRONT&&!shot.first()&&!shot.basic())target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
            net.minecraft.world.effect.MobEffects.INVISIBILITY,1200,0,false,false,false));
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        target.setHealth(400);
        check(w.addFreshEntity(target),"target "+shot.name);
        health=target.getHealth();
        age=0;contact=0;
        frame=new Frame(index,npc==null?p.getId():npc.getId(),target.getId(),-1,0);
        System.out.println("FX19-READY "+shot.name+" "+shot.art);
    }
    private static void advance(ServerPlayer p,Shot shot){
        var actor=npc==null?p:npc;
        if(shot.basic()){
            // Player attacks arrive through the vanilla interaction packet. NPCs use their real goal.
            if(npc!=null&&age<=3){
                npc.setNoAi(false);
                try{
                    if(age==0){npc.setTarget(target);check(duel.canUse(),"NPC melee target");duel.start();}
                    duel.tick();
                }finally{npc.setNoAi(true);}
            }
            if(age==0)contact=npc!=null?3:-1;
            if(npc==null&&contact<0&&health>target.getHealth())contact=age;
            if(age==contact){
                check(health>target.getHealth(),"melee contact "+shot);
                System.out.println("FX19-MELEE "+shot.name+" tick="+age+" HP="+health+"->"+target.getHealth());
            }
            if(age>9)check(contact>=0,"client attack not received "+shot.name);
            frame=new Frame(index,actor.getId(),target.getId(),age,contact);
            return;
        }
        if(npc!=null && (age==0||QixiaNpcArts.preparing(npc))){
            // One server tick per actual game tick. Keep navigation and boss goals out of this fixture.
            npc.setNoAi(false);
            try{
                if(age==0)npc.setTarget(target);
                QixiaNpcArts.tick(npc,p.serverLevel());
            }finally{npc.setNoAi(true);}
        }
        if(age==0){
            if(npc==null)check(QixiaArts.cast(p,QixiaArts.of(shot.player),1),"cast "+shot);
            var payload=Stage19StrokeProbe.latest();
            check(payload!=null&&payload.caster()==actor.getId()&&payload.art().equals(shot.art)
                  &&payload.ticks()>0&&CombatStroke.winding(actor),"wind "+shot+" actual="+payload);
            contact=payload.ticks();
            System.out.println("FX19-WIND "+shot.name+" "+payload.art()+" ticks="+contact+" actor="+actor.getId());
        }
        if(age<contact){
            check(CombatStroke.winding(actor)&&health==target.getHealth(),"precontact "+shot.name+" t="+age);
        }else if(age==contact){
            check(!CombatStroke.winding(actor)&&health>target.getHealth(),"contact "+shot.name+" t="+age+" HP="+target.getHealth());
            System.out.println("FX19-RELEASE "+shot.name+" "+shot.art+" tick="+age+" HP="+health+"->"+target.getHealth());
        }
        frame=new Frame(index,actor.getId(),target.getId(),age,contact);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void server(ServerTickEvent.Post event){
        if(!ENABLED||!ready||done||error!=null)return;
        var server=event.getServer();
        if(!server.isSingleplayer()||server.getPlayerCount()!=1)return;
        var p=server.getPlayerList().getPlayers().getFirst();
        try{
            if(base==null){
                check(server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().endsWith("preview"),"use a disposable preview save");
                check(!CASES.isEmpty(),"no matching scenes");
                Stage13AirField.stage(p);
                base=p.position().add(-2,-1,-5);
                prepare(p,CASES.getFirst());
            }
            if(cameraReady!=index)return;
            advance(p,CASES.get(index));
            if(age++<contact+(CASES.get(index).basic()?15:27))return;
            if(npc!=null){npc.discard();npc=null;}
            target.discard();
            if(++index==CASES.size()){
                p.setInvulnerable(false);
                Stage13AirField.restore(p);
                done=true;
            }else prepare(p,CASES.get(index));
        }catch(Throwable t){t.printStackTrace();error=t.toString();}
    }
    @SubscribeEvent
    public static void hideTarget(net.neoforged.neoforge.client.event.RenderLivingEvent.Pre<?,?> e){
        var f=frame;
        if(ENABLED&&FRONT&&f!=null&&e.getEntity().getId()==f.target)e.setCanceled(true);
    }
    private static void verifyScene(){
        if(scene<0)return;
        String name=CASES.get(scene).name;
        System.out.println("FX19-SCENE "+name+" images="+frames+" wind="+windFrames+
                " poses="+poseFrames+" released="+releaseFrames);
        check(CASES.get(scene).basic()?frames>=4:windFrames>=3&&releaseFrames>=2&&(FRONT||poseFrames>=2),
                "client frames "+name);
    }
    static void client(Minecraft mc){
        if(error!=null)throw new AssertionError(error);
        if(++elapsed>4800)throw new AssertionError("FX19 timeout "+frame+" "+mc.screen);
        if(done || BOARD && CASES.isEmpty()){
            if(BOARD){
                if(mc.level==null||mc.player==null||mc.getOverlay()!=null||mc.getSingleplayerServer()==null)return;
                if(board==null){
                    if(mc.screen!=null)return;
                    output=new File(mc.gameDirectory,"fx19");
                    check(output.isDirectory()||output.mkdirs(),"board output");
                    board=new Stage19BladeBoard(mc);
                    mc.setScreen(board);
                    return;
                }
                if(board.frames<5)return;
                board.capture(mc,new File(output,"20-seven-blades-56.png"));
                total++;
            }
            verifyScene();writer.join();
            check(scene+1==CASES.size(),"missing captures");
            System.out.println("FX19-END OK scenes="+CASES.size()+" png="+total+" dir="+output);
            System.out.println("QA06-END OK");
            mc.stop();
            return;
        }
        if(mc.level==null||mc.player==null||mc.screen!=null||mc.getOverlay()!=null||mc.getSingleplayerServer()==null)return;
        if(!ready){
            output=new File(mc.gameDirectory,"fx19");
            check(output.isDirectory()||output.mkdirs(),"output directory");
            mc.options.fov().set(57);
            ready=true;
        }
        var f=frame;
        if(f==null)return;
        if(f.index!=scene){
            verifyScene();
            scene=f.index;
            var shot=CASES.get(scene);
            zoom=shot.closeup();
            mc.options.fov().set(zoom?(shot.boss()?42:31):57);
            mc.options.hideGui=!shot.first();
            if(FRONT&&!zoom)mc.options.fov().set(shot.player!=null?49:shot.basic()?34:42);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            frames=windFrames=releaseFrames=poseFrames=seen=0;last=-100;
        }
        if(cameraReady==scene||mc.level.getEntity(f.actor)==null||mc.level.getEntity(f.target)==null)return;
        var shot=CASES.get(scene);
        if(++seen>=(scene==0?60:15)){
            if(zoom){
                // Wait for an actual rendered frame before resetting the lens.
                if(last!=-1)return;
                zoom=false;last=-100;seen=0;mc.options.fov().set(FRONT?42:57);
                return;
            }
            if(shot.basic()&&shot.player!=null){
                check(mc.player.getMainHandItem().is(QixiaItems.sword(shot.player).get()),"equipped "+shot.name);
                mc.gameMode.attack(mc.player,mc.level.getEntity(f.target));
                mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            cameraReady=scene;
        }
    }

    @SubscribeEvent
    public static void rendered(RenderFrameEvent.Post ignored){
        if(!ENABLED||done||error!=null)return;
        var f=frame;
        var mc=Minecraft.getInstance();
        if(f==null||f.index!=scene||f.tick==last||mc.level==null||mc.screen!=null||mc.getOverlay()!=null||
           !(mc.level.getEntity(f.actor) instanceof LivingEntity actor))return;
        if(f.tick<0&&seen<(scene==0?52:11))return;
        int offset=f.tick-f.contact;
        var shot=CASES.get(scene);
        if(!FILM&&f.tick>0&&f.tick-last<3&&Math.abs(offset)>2&&!(shot.basic()&&f.tick<9))return;
        var pose=FormMotion.sample(actor,0f);
        if(f.tick>=0&&offset<0){
            windFrames++;
            if(pose!=null)poseFrames++;
        }
        if(offset>=0)releaseFrames++;
        String phase=f.tick<0?(zoom?(shot.boss()?"portrait":"grip"):"ready"):shot.basic()?"melee":offset>=14?"recover":offset>=0?"release":
            f.tick<f.contact*.22?"focus":f.tick<f.contact*.52?"gather":f.tick<f.contact*.80?"rise":"hold";
        String name=String.format(Locale.ROOT,"%02d-%s-%03d-%s",scene+1,CASES.get(scene).name,f.tick+1,phase);
        last=f.tick;frames++;total++;
        var file=new File(output,name+".png");
        var image=Screenshot.takeScreenshot(mc.getMainRenderTarget());
        writer=writer.thenRunAsync(()->{
            try(image){image.writeToFile(file);}
            catch(Exception e){throw new CompletionException(e);}
        });
        System.out.println("FX19-SNAP "+name+" serverAge="+f.tick+" contact="+f.contact+" motion="+pose);
    }
}

