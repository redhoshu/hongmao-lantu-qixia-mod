package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.rig.SevenStage;
import com.guoman.dimension.client.fx.MartialLibrary;
import com.guoman.dimension.volumes.qixia.epic.ArtScore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.epic.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import java.util.stream.IntStream;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ArtProbe {
    static final String mode=System.getenv().getOrDefault("GUOMAN_ART","");
    static final boolean ON=!mode.isBlank() && "NativeTest".equals(System.getProperty("guoman.nativePreview"));
    private static final int[] tests={0,15,33,52,61,65,69,72,74,76,79,82,86,88,91,92,94,99,107,113,117,123,126,127,128,130,142,154,179,191,196,203,216,233,256,263,268,270,272,273,274,275,276,277,281,294,310,321,338,353,377,396,405,411,417,423,431,438,451,474,488,523,543,572,591,596,599,602,603,604,606,610,617,625,631,637,655,672,684,697,710,711,712,713,714,715,716,720,729,742,755,770,781,786,788,790,792,794,795,796,797,798,799,800,801,802,803,815,819,822,825,827,829,831,833,839,843,849,854,856,857,859,861,862,864,866,867,868,870,871,872,873,874,876,879,881,891,909,924,942,957,969,981,983,994,1006,1027,1039,1047,1055,1075,1097,1125,1126,1127,1128,1129,1130,1131,1134,1154,1163,1172,1185,1193,1195,1197,1206,1225,1238,1253,1268,1286,1302,1322,1332,1351,1368,1382,1386,1392,1407,1416,1437,1456,1476};
    private static final int[] frames=(mode.equals("all")||mode.equals("movie"))?IntStream.range(0,ArtScore.COUNT).toArray():tests;
    static final boolean LIVE=mode.startsWith("live");
    static final boolean SIDE=mode.equals("side")||mode.equals("live_pair");
    static final List<ArtScore.Track> moves=ArtScore.all().stream().filter(t->!t.clip().isBlank()).toList();
    static final Map<String,BitSet> seen=new LinkedHashMap<>();
    static volatile boolean done;
    static int lane,age,hits;
    static double peak;
    static Mob hero,dummy;
    static volatile int dummyId=-1;
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void hideDummy(RenderLivingEvent.Pre<?,?> event){
        if(ON&&LIVE&&!SIDE&&event.getEntity().getId()==dummyId)event.setCanceled(true);
    }
    @SubscribeEvent public static void hurt(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e){
        if(!ON||!LIVE||hero==null||e.getEntity()!=dummy||e.getSource().getEntity()!=hero||e.getNewDamage()<=0)return;
        hits++;
        info("hit "+moves.get(lane).key()+" t="+age+" count="+hits+" damage="+e.getNewDamage()+" type="+e.getSource().getClass().getSimpleName());
    }
    static volatile int borrower=-1;
    static int borrowFrame;
    static boolean borrowed;
    private static void borrow(ServerLevel l){
        if(hero==null){
            var id=QixiaIdentity.HONGMAO;
            hero=QixiaHeroEntities.type(id).create(l);
            hero.moveTo(X+.5,226,-8,0,0);hero.setYRot(0);hero.yHeadRot=hero.yBodyRot=0;
            QixiaNpcLoadout.initial(hero);
            hero.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(id).get()));
            hero.setNoAi(true);
            hero.addTag("guoman_library_probe");
            l.addFreshEntity(hero);
            borrower=hero.getId();
        }
        hero.setAggressive(true);
        if(hero instanceof NpcStance a)a.carryMode(NpcStance.READY);
        if(done)hero.discard();
    }
    @SubscribeEvent public static void borrowed(RenderLevelStageEvent event){
        if(!ON||finished||!start||!mode.equals("library")||event.getStage()!=RenderLevelStageEvent.Stage.AFTER_SKY)return;
        var mc=Minecraft.getInstance();
        if(mc.level==null||!(mc.level.getEntity(borrower) instanceof Mob actor))return;
        int n=borrowFrame;
        boolean accepted=MartialLibrary.layer(actor,"ice","icefan",.43f,0xff651e,.89f);
        if(n>=8)accepted&=MartialLibrary.attach(actor,"purple",(891-806)/176f,.95f);
        if(n>=15)accepted&=MartialLibrary.layer(actor,"wind","arrows",.65f,0xf03232,1);
        if(!accepted)miss=true;
        if(n==5){
            verify(!MartialLibrary.attach(actor,"bogus",.5f,1)
                    &&!MartialLibrary.attach(actor,"rain",Float.NaN,1)
                    &&!MartialLibrary.attach(actor,"rain",.3f,Float.POSITIVE_INFINITY)
                    &&!MartialLibrary.layer(actor,"ice","fake",.3f,-1,1)
                    &&!MartialLibrary.layer(actor,"rain","palms.3",.3f,-1,1)
                    &&MartialLibrary.layer(actor,"rain","palms.2",.53f,-1,1)
                    &&MartialLibrary.layer(actor,"rain","pearl.2",.59f,-1,1)
                    &&!MartialLibrary.layer(actor,"ice","icefan",1.2f,-1,1)
                    &&!MartialLibrary.attach(null,"ice",.6f,1),"safe rejects");
        }
        borrowed=true;
    }
    private static void checkBorrow(Minecraft mc){
        if(!borrowed)return;
        borrowed=false;
        if(borrowFrame==6||borrowFrame==12||borrowFrame==19){
            var slot=sockets.stream().filter(s->s.entity()==borrower).findFirst().orElse(null);
            verify(slot!=null&&slot.recipe().equals("ice")&&!slot.rehearsal()&&slot.mainHand()!=null&&slot.freeHand()!=null
                    &&slot.tip()!=null&&slot.hilt()!=null&&slot.hilt().distanceTo(slot.mainHand())<.09,"borrowed sockets "+borrowFrame);
            shot(mc,borrowFrame);
        }
        if(++borrowFrame>19){
            done=true;
            info((!miss&&mc.getCameraEntity()==mc.player&&!SevenStage.active()?"PASS":"FAIL")+" library");
            finished=true;
        }
    }
    private static void live(ServerLevel l){
        if(done)return;
        var recipe=moves.get(lane);
        var strike=SwordSchools.all().get(recipe.owner()).stream().filter(s->s.motion().equals(recipe.clip())).findFirst().orElseThrow();
        if(age==0){
            var id=QixiaIdentity.valueOf(recipe.owner().toUpperCase(Locale.ROOT));
            hero=QixiaHeroEntities.type(id).create(l);
            hero.moveTo(X+.5,226,-8,0,0);hero.setYRot(0);hero.yHeadRot=hero.yBodyRot=0;
            QixiaNpcLoadout.initial(hero);
            hero.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(id).get()));
            if(hero instanceof NpcStance a)a.carryMode(NpcStance.READY);
            hero.setInvulnerable(true);hero.setPersistenceRequired();
            hero.goalSelector.removeAllGoals(g->true);hero.targetSelector.removeAllGoals(g->true);
            l.addFreshEntity(hero);
            dummy=net.minecraft.world.entity.EntityType.HUSK.create(l);
            dummy.moveTo(X+.5,226,-6.47,180,0);dummy.setNoAi(true);dummy.setInvisible(!SIDE);
            dummy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);dummy.setHealth(500);
            dummy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            if(!SIDE)dummy.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.INVISIBILITY,200,0,false,false));
            dummyId=dummy.getId();
            l.addFreshEntity(dummy);hits=0;peak=0;
        }
        hero.goalSelector.removeAllGoals(g->true);hero.targetSelector.removeAllGoals(g->true);
        hero.getNavigation().stop();hero.setAggressive(true);
        if(age==16){
            hero.setTarget(dummy);hero.setDeltaMovement(Vec3.ZERO);
            hero.setYRot(0);hero.yHeadRot=hero.yBodyRot=0;
            var patch=EpicFightCapabilities.getEntityPatch(hero,EpicNpcPatches.Patch.class);
            patch.playAnimationSynchronized(strike.animation(),0);
            info("cast "+recipe.key()+" at="+l.getGameTime()+" startup=16 load="+recipe.load()+" active="+recipe.active());
        }
        peak=Math.max(peak,hero.getY()-226);
        if(age>=16+strike.ticks()+7){
            info((hits==1&&peak>.7?"OK ":"ERROR ")+recipe.key()+" height="+peak+" hits="+hits);
            hero.discard();dummy.discard();hero=dummy=null;
            if(++lane==moves.size())done=true;
            age=0;return;
        }
        age++;
    }
    private static void record(Minecraft mc){
        if(mc.level==null||mc.getOverlay()!=null||mc.screen!=null)return;
        for(var s:sockets){
            if(s.rehearsal()){miss=true;continue;}
            if(s.mainHand()==null||s.freeHand()==null)miss=true;
            var bits=seen.computeIfAbsent(s.recipe(),x->new BitSet());
            int id=(int)s.frame();
            if(bits.get(id))continue;
            bits.set(id);
            var e=mc.level.getEntity(s.entity());
            if(e!=null)info("clock "+s.recipe()+" "+id+" y="+(e.getY()-226)+" at="+mc.level.getGameTime());
            shot(mc,id);
        }
        if(done){
            for(var t:moves)if(seen.getOrDefault(t.key(),new BitSet()).cardinality()<6)miss=true;
            info((!miss&&!SevenStage.active()&&mc.getCameraEntity()==mc.player?"PASS":"FAIL")+" mode="+mode+" shots="+
                    seen.values().stream().mapToInt(BitSet::cardinality).sum()+" moves="+seen.size());
            finished=true;
        }
    }
    record LayerView(String track,String shape,int f,String rgb){}
    static final List<LayerView> gallery=new ArrayList<>();
    static {
        if(ON&&mode.equals("solo")){
            for(var t:ArtScore.all())for(var l:t.layers()){
                int f=Math.clamp((l.rise()+l.fall())/2,t.first(),t.last());
                gallery.add(new LayerView(t.key(),t.cueName(l),f,""));
            }
            gallery.add(new LayerView("ice","icefan",431,"ff6720"));
        }
    }
    private static boolean request(int i){
        LayerView x=gallery.get(i);
        boolean accepted=SevenStage.solo(x.track(),x.shape(),x.rgb())==1&&SevenStage.seek(x.f())==1;
        info("layer "+i+" "+x.track()+" "+x.shape()+" "+x.f()+" accepted="+accepted);
        return accepted;
    }
    static void command(Minecraft mc,String word){
        info("command "+word);
        mc.player.connection.sendCommand("qixiafx "+word);
    }
    static void verify(boolean result,String name){
        if(!result)miss=true;
        info((result?"OK ":"ERROR ")+name);
    }
    static void controls(Minecraft mc){
        switch(clientTicks){
            case 24 -> command(mc,"film ice");
            case 29 -> {
                verify(SevenStage.active()&&SevenStage.frame(0)>=335&&mc.getCameraEntity()!=mc.player,"lens");
                command(mc,"frame 417");
            }
            case 33 -> {verify(SevenStage.frame(0)==417,"seek");shot(mc,417);command(mc,"next");}
            case 37 -> {verify(SevenStage.frame(0)==418,"next");command(mc,"prev");}
            case 41 -> {verify(SevenStage.frame(0)==417,"prev");command(mc,"speed 0.5");command(mc,"resume");}
            case 48 -> {verify(SevenStage.frame(0)>=420&&SevenStage.frame(0)<425,"slow");command(mc,"pause");}
            case 54 -> command(mc,"stop");
            case 58 -> {
                verify(mc.getCameraEntity()==mc.player&&!SevenStage.active(),"restore");
                command(mc,"solo ice icefan ff6720");
            }
            case 62 -> {verify(SevenStage.active(),"isolate");command(mc,"frame 431");}
            case 66 -> {verify(SevenStage.frame(0)==431,"recolor");shot(mc,431);command(mc,"play guard");}
            case 71 -> {verify(SevenStage.frame(0)>=441&&SevenStage.frame(0)<460,"guard");shot(mc,445);command(mc,"frame 1127");}
            case 76 -> {verify(SevenStage.frame(0)==1127,"piper");shot(mc,1127);command(mc,"stop");}
            case 81 -> command(mc,"solo rain pearl.2");
            case 85 -> {
                verify(SevenStage.active() && SevenStage.frame(0)>=688 && SevenStage.frame(0)<710,"second pearl");
                command(mc,"stop");
            }
            case 89 -> {
                verify(!SevenStage.active(),"end");
                verify(SevenStage.seek(-1)==0&&SevenStage.seek(1478)==0&&SevenStage.play("missing")==0&&
                        SevenStage.solo("ice","icefan","badhue")==0&&SevenStage.solo("ice","bogus","")==0,"reject invalid keys");
                info((miss?"FAIL":"PASS")+" commands");finished=true;
            }
        }
    }
    static int worldTicks,clientTicks,waiting,frame=-7;
    static volatile boolean ready,finished;
    static boolean start,miss;
    static final List<MartialLibrary.Sockets> sockets=new ArrayList<>();
    private static void info(String s){System.out.println("[ArtQA] "+s);}
    @SubscribeEvent public static void server(ServerTickEvent.Post ev){
        if(!ON||ev.getServer().getPlayerList().getPlayers().isEmpty())return;
        if(finished){
            if(mode.equals("library")&&hero!=null){hero.discard();hero=null;}
            return;
        }
        if(!ev.getServer().getWorldPath(LevelResource.ROOT).normalize().endsWith("NativeTest"))return;
        var p=ev.getServer().getPlayerList().getPlayers().getFirst();
        if(p.tickCount<16)return;
        var l=p.serverLevel();worldTicks++;l.setDayTime(12480);
        if(worldTicks==3)forest(l,p);
        if(worldTicks==22){
            // Remove only the stationary Hongmao used by the borrowing regression on NativeTest.
            for(var a:l.getEntitiesOfClass(QixiaHeroEntity.class,new net.minecraft.world.phys.AABB(X,226,-8.4,X+1,228,-7.6)))
                if(a.identity()==QixiaIdentity.HONGMAO&&a.isNoAi()&&a.getTags().contains("guoman_library_probe"))a.discard();
        }
        if(worldTicks==24||worldTicks==54)p.teleportTo(l,X+.5,226,-2.15,180,-9.2f);
        if(worldTicks>76)ready=true;
        if(SIDE&&worldTicks==108)p.teleportTo(l,X+6.3,226,-6.35,103,-7.5f);
        if(LIVE&&worldTicks>=125)live(l);
        if(mode.equals("library")&&worldTicks>=48)borrow(l);
    }
    @SubscribeEvent(priority=EventPriority.HIGH) public static void pose(RenderLevelStageEvent e){
        if(!ON||finished||!start||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES)return;
        sockets.clear();
        MartialLibrary.visit(sockets::add);
    }
    private static String pos(Vec3 v){return v==null?"-":String.format(Locale.ROOT,"%.4f,%.4f,%.4f",v.x,v.y,v.z);}
    private static void shot(Minecraft mc,int f){
        String id=String.format(Locale.ROOT,"arts27_%s_%04d.png",mode,f);
        try(var img=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            img.writeToFile(new java.io.File(mc.gameDirectory,"screenshots/"+id));
        }catch(java.io.IOException io){throw new java.io.UncheckedIOException(io);}
        for(var s:sockets)info("pose "+f+" "+s.recipe()+" "+s.frame()+" "+s.rehearsal()+" "+pos(s.mainHand())+" "+pos(s.freeHand())+" "+pos(s.hilt())+" "+pos(s.tip()));
    }
    @SubscribeEvent public static void rendered(RenderFrameEvent.Post ev){
        if(!ON||finished||!start)return;
        if(mode.equals("library")){checkBorrow(Minecraft.getInstance());return;}
        if(LIVE){record(Minecraft.getInstance());return;}
        if(!SevenStage.active())return;
        var mc=Minecraft.getInstance();
        if(mc.getOverlay()!=null || mc.level==null || mc.screen!=null || ++frame<0)return;
        if(!gallery.isEmpty()){
            var g=gallery.get(frame);
            if(!sockets.stream().anyMatch(s->s.frame()==g.f()&&s.recipe().equals(g.track())))miss=true;
            shot(mc,frame);
            if(frame+1==gallery.size()){
                SevenStage.stop();info((miss?"FAIL":"PASS")+" layers="+gallery.size());finished=true;
            }else if(!request(frame+1)){info("FAIL switching layers");finished=true;}
            return;
        }
        int f=frames[frame];
        String recipe=ArtScore.primary(f).key();
        boolean ok=SevenStage.frame(0)==f && sockets.stream().anyMatch(s->s.rehearsal()&&s.frame()==f&&s.recipe().equals(recipe));
        if((mode.equals("movie")||mode.startsWith("film"))&&
              !com.guoman.dimension.client.rig.ArtScenery.presented()){info("MISS composite "+f);ok=false;}
        if(!ok){info("MISS frame="+f+" "+recipe);miss=true;}
        shot(mc,f);
        if(frame+1<frames.length)SevenStage.seek(frames[frame+1]);
        else{
            SevenStage.stop();
            info((!miss&&!SevenStage.active()&&mc.getCameraEntity()==mc.player?"PASS":"FAIL")+" mode="+mode+" frames="+(frame+1));
            finished=true;
        }
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(!ON)return;
        var mc=Minecraft.getInstance();
        if(finished||++waiting>(mode.equals("library")?470:18700)){
            if(!finished)info("FAIL timeout "+mode);
            mc.stop();return;
        }
        if(!ready||mc.level==null||mc.player==null||mc.getOverlay()!=null||!mc.player.isCreative())return;
        if(mode.equals("controls")){
            clientTicks++;mc.options.hideGui=false;controls(mc);return;
        }
        mc.options.hideGui=!mode.equals("hud");
        mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        if(++clientTicks==20){
            new java.io.File(mc.gameDirectory,"screenshots").mkdirs();
            if(!gallery.isEmpty()){start=request(0);if(!start)finished=true;return;}
            start=mode.equals("library")||LIVE||(mode.startsWith("film")||mode.equals("movie")?SevenStage.film(""):SevenStage.play(""))==1&&SevenStage.seek(frames[0])==1;
            if(!LIVE&&SIDE)frame=-72;
            info("start="+start+" at="+mc.player.position()+" yaw="+mc.player.getYRot()+" tilt="+mc.player.getXRot()+" fov="+mc.options.fov().get());
            if(!start)finished=true;
        }
    }
    private static final int X=144;
    private static void set(ServerLevel l,int x,int y,int z,net.minecraft.world.level.block.Block block){
        l.setBlock(new BlockPos(x+X,y,z-8),block.defaultBlockState(),2);
    }
    static void forest(ServerLevel l,ServerPlayer p){
        p.teleportTo(l,X+.5,226,.75,180,6);
        for(int x=-25;x<=25;x++)for(int z=-25;z<=25;z++){
            double r=Math.hypot(x,z);
            if(r>25)continue;
            int n=Math.abs(x*823+z*979+x*z*3);
            set(l,x,225,z,r<5?n%7<4?Blocks.PACKED_MUD:n%7==5?Blocks.DIRT:Blocks.COARSE_DIRT:
                    n%6<4?Blocks.GRASS_BLOCK:Blocks.MOSS_BLOCK);
            if(r>=10){
                int bank=(int)Math.min(7,Math.max(0,(r-10)*(.26+.09*Math.cos(x*.52+z*.17)+.11*Math.sin(z*.57+x*.25))));
                for(int y=1;y<=bank;y++)set(l,x,225+y,z,y==bank?Blocks.MOSS_BLOCK:y==bank-1?Blocks.MOSSY_COBBLESTONE:Blocks.ANDESITE);
                if(n%4==1)set(l,x,226+bank,z,n%5<=1?Blocks.FERN:n%13==0?Blocks.LILY_OF_THE_VALLEY:Blocks.SHORT_GRASS);
                if(n%11==2)set(l,x,226+bank,z,Blocks.AZALEA);
                if(n%39==3)set(l,x,226+bank,z,Blocks.FLOWERING_AZALEA);
                if(n%54==0){
                    set(l,x,226+bank,z,Blocks.MOSSY_STONE_BRICKS);
                    set(l,x,227+bank,z,Blocks.LANTERN);
                }
            }
            if(r>=7 && r<10 && n%6==0)set(l,x,226,z,n%7==2?Blocks.RED_TULIP:Blocks.FERN);
            if(r>=10&&n%11==0)set(l,x,226,z,Blocks.MOSSY_COBBLESTONE);
        }
        for(int j=0;j<63;j++){
            double dir=j*2.39996323,r=11.7+j%10;
            int x=(int)Math.round(Math.cos(dir)*r),z=(int)Math.round(Math.sin(dir)*r);
            int h=6+(j*11)%7+(int)((r-11)*.53);
            for(int k=0;k<h;k++)set(l,x,226+k,z,Blocks.DARK_OAK_LOG);
            int branch=j%2==0?-1:1;
            set(l,x+branch,226+h-3,z,Blocks.DARK_OAK_LOG);
            set(l,x+branch,226+h-4,z,Blocks.DARK_OAK_LOG);
            set(l,x+2*branch,226+h-3,z,Blocks.DARK_OAK_LOG);
            if(j%3==1)set(l,x+branch,226+h-5,z,Blocks.SHROOMLIGHT);
            for(int i=0;i<=2;i++)for(int k=-1;k<=1;k++)for(int a=-1;a<=1;a++)
                if(i!=0 || k!=0 || a!=0)l.setBlock(new BlockPos(x+X+branch*(2+i),226+h-3+k,z-8+a),
                        (j%7==3?Blocks.FLOWERING_AZALEA_LEAVES:Blocks.OAK_LEAVES).defaultBlockState()
                                .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true),2);
            for(int y=h-2;y<=h+1;y++)for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++)
                if(u*u+v*v+(y-h)*(y-h)<=6&&(u!=0||v!=0||y>=h))
                    l.setBlock(new BlockPos(x+X+u,226+y,z+v-8),(j%4==0?Blocks.OAK_LEAVES:Blocks.SPRUCE_LEAVES).defaultBlockState()
                            .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true),2);
            if(j%3==0)set(l,x,227,z+(z<0?1:-1),Blocks.LANTERN);
        }
        p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=false;p.onUpdateAbilities();
        p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
        l.setWeatherParameters(18000,0,false,false);
        p.teleportTo(l,X+.5,226,.75,180,6);
    }
}
