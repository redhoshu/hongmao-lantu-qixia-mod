package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.rig.FireTheatre;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerEntities;
import com.guoman.dimension.volumes.qixia.epic.FireDuel;
import com.guoman.dimension.volumes.qixia.npc.QixiaElder;
import com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout;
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
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.epic.PlayerAscents;
import com.guoman.dimension.volumes.qixia.epic.Qinggong;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class TheatreProbe {
    static final String mode=System.getenv().getOrDefault("GUOMAN_FILM","");
    static final boolean ON=!mode.isBlank() && "NativeTest".equals(System.getProperty("guoman.nativePreview"));
    static final int[] F={578,581,584,587,592,597,601,608,614,617,621,626,634,640,647,651,656,660,664,667,950,952,954,956,958,960,962,964,966,968,970,972,974,976,978,980,982,984,1053,1056,1060,1067,1080,1442,1464,1488,1498,1507,1511,1515,1520,1528,1537,1544,1555,1902,1908,1913,1917,1921,1926,1934,1947,1958};
    private static final boolean ARENA=mode.startsWith("arena_");
    private static final boolean NATURAL=mode.equals("arena_natural") || mode.equals("arena_hud");
    private static final boolean LIVE=ARENA || mode.equals("live");
    static final boolean mini=mode.equals("mini") || mode.equals("draft");
    static final int[] preview=mode.equals("draft")?F:java.util.stream.IntStream.of(578,950,1053,1442,1902)
        .flatMap(start->java.util.stream.IntStream.range(start,switch(start){
            case 578->668;case 950->985;case 1053->1082;case 1442->1556;default->1962;
        })).toArray();
    static int playAt;
    static int seenTakes,leg;
    static boolean exclusive=true;
    private static void previewCommand(Minecraft mc, String cmd){
        info("command /huowu "+cmd);
        mc.player.connection.sendCommand("huowu "+cmd);
    }
    static int server,client,stage,wait;
    static int capture=-8;
    private static final java.util.Set<String> sounds=java.util.concurrent.ConcurrentHashMap.newKeySet();
    @SubscribeEvent public static void hear(net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent event){
        if(!ON)return;
        var sound=event.getSound().getLocation();
        if(sound.getNamespace().equals("guoman")){
            sounds.add(sound.getPath());
            info("source "+sound+" at="+FireTheatre.position()+" live="+live);
        }
    }
    private static final String RUN=System.getenv().getOrDefault("GUOMAN_SHOTS","").replaceAll("[^a-zA-Z0-9_-]","");
    private static int recent=-1;
    private static boolean wrongView;
    private static void observed(){
        var mc=Minecraft.getInstance();
        if(!ready || mc.player==null || mc.level==null || mc.getOverlay()!=null || a==null || live<0)return;
        wrongView|=FireTheatre.active()||mc.getCameraEntity()!=mc.player;
        if(!(mc.level.getEntity(a.getId()) instanceof Mob actor))return;
        var lead=(FireDuel.Lead)actor;
        float partial=mc.getTimer().getGameTimeDeltaPartialTick(false);
        float age=lead.fireClock()>0?mc.level.getGameTime()+1-lead.fireClock()+partial:live;
        if(lead.fireClock()==0 && live<195 || age<0 || age>204)return;
        int id=(int)(age*2);
        if(id<=recent)return;
        recent=id;
        shot(mc,RUN+mode+"_"+id);
        info("capture "+mode+" "+id+" "+age+" "+FireDuel.sample(actor,partial)+" "+actor.getY()+" "+mc.getCameraEntity().getId()+" "+mc.player.getId());
    }
    @SubscribeEvent public static void rendered(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event){
        if(ON && ARENA && !end){observed();return;}
        if(!ON || end || !mode.equals("reel") && (!mini || playAt>0) || !FireTheatre.active())return;
        var mc=Minecraft.getInstance();
        if(mc.getOverlay()!=null || mc.level==null || mc.screen!=null || ++capture<0)return;
        int id=mini?preview[capture]:capture;
        if((int)FireTheatre.position()!=id)throw new IllegalStateException("Unexpected source frame "+capture);
        try(var img=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            img.writeToFile(new java.io.File(mc.gameDirectory,"screenshots/"+(mini?mode+"_":"forest_")+id+".png"));
        }catch(java.io.IOException io){throw new java.io.UncheckedIOException(io);}
        if(mini){
            if(capture==0 || id!=preview[capture-1]+1 && mode.equals("mini"))info("shot "+id);
            if(capture==preview.length-1){
                FireTheatre.stop();
                info((mc.getCameraEntity()==mc.player?"PASS ":"FAIL ")+mode+" frames="+(capture+1));
                if(mode.equals("mini")){playAt=client;previewCommand(mc,"sample");}else end=true;
            }else FireTheatre.seek(preview[capture+1]);
            return;
        }
        if(capture%180==0)info("reel "+capture);
        if(capture==2583){
            FireTheatre.stop();end=true;
            info((mc.getCameraEntity()==mc.player?"PASS ":"FAIL ")+"reel "+(capture+1));
        }else FireTheatre.seek(capture+1);
    }
    static volatile boolean ready,end;
    static volatile float fight=-1;
    static volatile int live=-1;
    static float hp;
    static int began=-1;
    static Mob a,b;
    static boolean far,near;
    static double topA,topB;
    static final java.util.Set<net.minecraft.world.level.ChunkPos> tickets=new java.util.HashSet<>();
    private static void info(String s){System.out.println("[TheatreQA] "+s);}
    // A different column of chunks from the blade-height dojo.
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
    @SubscribeEvent public static void server(ServerTickEvent.Post ev){
        if(!ON||end||ev.getServer().getPlayerList().getPlayers().isEmpty())return;
        if(!ev.getServer().getWorldPath(LevelResource.ROOT).normalize().endsWith("NativeTest"))return;
        var p=ev.getServer().getPlayerList().getPlayers().getFirst();
        if(p.tickCount<16)return;
        var l=p.serverLevel();server++;l.setDayTime(mode.equals("players")?3500:12480);
        if(server==3)forest(l,p);
        if(ARENA && server==123 && a!=null)info("precast targets="+(a.getTarget()==b && b.getTarget()==a));
        if(ARENA && live==50 && a!=null)info("takeoff yaw="+a.getYRot()+" head="+a.getYHeadRot());
        if(server==24||server==54)p.teleportTo(l,X+.5,226,.75,180,7);
        if(server==74 && LIVE){
            switch(mode){
                case "arena_cat" -> p.teleportTo(l,X+1.65,226,-6.58,103,-15);
                case "arena_tiger" -> p.teleportTo(l,X-.87,226,-6.56,-103,-5);
                case "arena_up" -> {
                    p.getAbilities().flying=true;p.onUpdateAbilities();
                    p.teleportTo(l,X-2.32,234,-6.54,180,80);
                }
                case "arena_sky" -> {
                    p.getAbilities().flying=true;p.onUpdateAbilities();
                    p.teleportTo(l,X+.5,244,49,180,-29);
                }
                default -> p.teleportTo(l,X+.5,226,-.53,180,-8);
            }
        }
        if(server>78)ready=true;
        if(mode.equals("keymatrix") && server>=89){classicMatrix(l,p,server-89);return;}
        if(mode.equals("learned") && server>=89){techniqueTest(l,p,server-89);return;}
        if(mode.equals("skillinput") && server>=89){keyTest(l,p,server-89);return;}
        if(mode.equals("players") && server>=89){playerTest(l,p,server-89);return;}
        if(mode.equals("duel")||LIVE){
            if(server==112){
                for(int x=8;x<=9;x++)for(int z=-1;z<=0;z++){
                    var chunk=new net.minecraft.world.level.ChunkPos(x,z);
                    if(!l.getForcedChunks().contains(chunk.toLong()) && l.setChunkForced(x,z,true))tickets.add(chunk);
                }
                var area=new net.minecraft.world.phys.AABB(X-10,222,-16,X+10,235,2);
                for(var m:l.getEntitiesOfClass(Mob.class,area))m.discard();
                if(ARENA)for(var drop:l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area))drop.discard();
                a=QixiaElder.TYPE.get().create(l);b=HeartTigerEntities.type().create(l);
                a.moveTo(X-2.32,226,-7.5,-90,0);b.moveTo(X+3.32,226,-7.5,90,0);
                for(var m:new Mob[]{a,b}){
                    QixiaNpcLoadout.initial(m);l.addFreshEntity(m);
                    if(!NATURAL)m.targetSelector.removeAllGoals(g->true);
                }
                if(!NATURAL){a.setTarget(b);b.setTarget(a);}
                if(ARENA)info("self-targeting="+NATURAL);
            }
            if(a!=null){
                fight=FireDuel.sample(a,0);
                if(LIVE){
                    if(ARENA && server==113)info("actor positions "+a.position()+" / "+b.position());
                    if(began<0 && fight>=0){began=server;hp=b.getHealth();}
                    if(began>=0)live=server-began;
                }
                if(server%10==0)info("combat frame="+fight+" target="+b.getHealth()+" mutual="+(a.getTarget()==b && b.getTarget()==a)+" d="+a.distanceTo(b));
                if(ARENA && live==169)info("contact health="+b.getHealth()+" self-targeting="+NATURAL);
                topA=Math.max(topA,a.getY()-226);topB=Math.max(topB,b.getY()-226);
                if(mode.equals("duel")&&!far && fight>=1280){
                    far=true;
                    p.getAbilities().flying=true;p.onUpdateAbilities();
                    p.teleportTo(l,X+.5,238,312.5,180,-17);
                    info("remote start 320");
                }
                if(mode.equals("duel")&&!near && (fight>=2000 || server>=330)){
                    near=true;p.teleportTo(l,X+.5,226,.75,180,7);
                    p.getAbilities().flying=false;p.onUpdateAbilities();info("remote end");
                }
                if(server>=(NATURAL?Math.max(370,began+213):370)){
                    if(ARENA)info((recent>382 && !wrongView?"PASS ":"FAIL ")+"arena view="+mode+" last="+recent+" cameraChanged="+wrongView+" hp="+hp+" -> "+b.getHealth());
                    a.discard();b.discard();
                    for(var c:tickets)l.setChunkForced(c.x,c.z,false);
                    info((topA>3.4 && topB>1.30 && (far && near || live>=198 && b.getHealth()<hp)?"PASS ":"FAIL ")+"Duel cat="+topA+" tiger="+topB+" sources="+sounds);end=true;
                }
            }
        }
    }
    private static int matrixPass;
    private static double matrixPeak;
    private static void classicMatrix(ServerLevel l,ServerPlayer p,int clock){
        int i=clock/122,t=clock%122;
        if(i>=14){
            info((matrixPass==14?"PASS ":"FAIL ")+"matrix total="+matrixPass+"/14");
            press=-1;p.setGameMode(GameType.CREATIVE);p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);end=true;
            return;
        }
        var sword=QixiaIdentity.values()[i%7];
        var tech=QixiaTechnique.Tech.byId(sword.id()+(i<7?"_core":"_ult"));
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        if(t==0){
            matrixPeak=0;held=seen=false;launched=finishAt=-1;
            p.teleportTo(l,X+.5,226,-6.5,180,0);
            p.setGameMode(GameType.SURVIVAL);p.getAbilities().flying=false;p.onUpdateAbilities();
            p.setHealth(p.getMaxHealth());p.getFoodData().setFoodLevel(20);p.removeAllEffects();
            p.getPersistentData().remove("qixia:techcd:"+tech.id());
            QixiaArts.clearCooldown(p,QixiaArts.of(sword));
            p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaWeaponGrades.swordOf(sword,
                    i<7 ? QixiaWeaponGrades.Grade.WOOD:QixiaWeaponGrades.Grade.TRUE).get()));
            QixiaPlayerData.setIdentity(p,sword);
            QixiaTechnique.learn(p,tech);QixiaTechnique.select(p,tech);
            QixiaQi.fill(p);
            patch.toEpicFightMode(true);patch.setStamina(patch.getMaxStamina());
        }
        press=t;
        if(QixiaSkillNet.charging(p) && t>=16 && t<29)held=true;
        if(launched<0 && QixiaTechnique.remaining(p,tech)>0)launched=t;
        if(launched>=0 && finishAt<0){
            if(!QixiaUltimateWindup.active(p))finishAt=t-launched;
            else matrixPeak=Math.max(matrixPeak,p.getY()-226);
            var clip=patch.getAnimator().getPlayerFor(null).getRealAnimation().get().getRegistryName();
            if(String.valueOf(clip).contains("qixia/ascent/"))seen=true;
        }
        if(t==118){
            double expected=switch(sword){
                case HONGMAO->2.22;case LANTU->2.52;case SHALI->1.95;case DABEN->1.82;
                case TIAOTIAO->2.68;case DOUDOU->i<7?2.14:0;case DADA->2.01;
            };
            boolean ok=held && launched>=29 && launched<=39 && seen==(expected>0)
                    && Math.abs(matrixPeak-expected)<.17 && finishAt>=42 && finishAt<=62 &&
                    !EpicArts.casting(p) && p.isAlive() && !p.getAbilities().flying;
            if(ok)matrixPass++;
            info((ok?"PASS ":"FAIL ")+"matrix "+tech.id()+" held="+held+" started="+launched+" peak="+matrixPeak+" contact="+finishAt+" aerial="+seen+" hp="+p.getHealth());
        }
    }
    // Only the new aerial paths are included. The destructive technique is
    // intentionally interrupted at its apex, before detonation in the QA world.
    private static List<QixiaArtBook.ArtDef> arts;
    private static boolean accepted;
    private static int successes,finishAt;
    private static void techniqueTest(ServerLevel l,ServerPlayer p,int clock){
        if(arts==null)arts=QixiaArtBook.all().stream().filter(a->!PlayerAscents.move(a.id()).isEmpty()).toList();
        int index=clock/106,t=clock%106;
        if(index>=arts.size()){
            info((successes==25?"PASS ":"FAIL ")+"learned total="+successes+"/"+arts.size());
            p.setGameMode(GameType.CREATIVE);p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);end=true;
            return;
        }
        var art=arts.get(index);
        var name=PlayerAscents.move(art.id());
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        var req=art.arms();
        boolean taboo=art.id().equals("huowu.tianditongshou");
        if(t==0){
            peak=0;accepted=seen=false;finishAt=-1;
            p.teleportTo(l,X+.5,226,-6.5,180,0);
            p.setGameMode(GameType.SURVIVAL);p.getAbilities().flying=false;p.onUpdateAbilities();
            p.setHealth(p.getMaxHealth());p.getFoodData().setFoodLevel(20);p.removeAllEffects();
            p.getPersistentData().remove("qixia:artcd:"+art.id());
            p.setItemSlot(EquipmentSlot.MAINHAND,req.bare()?ItemStack.EMPTY:
                    new ItemStack(QixiaWeaponGrades.swordOf(req.swords().getFirst(),QixiaWeaponGrades.Grade.TRUE).get()));
            QixiaProficiency.set(p,"huowu",100);
            QixiaQi.fill(p);
            patch.toEpicFightMode(true);patch.setStamina(patch.getMaxStamina());
        }
        if(t==13)accepted=QixiaArtCast.cast(p,art.id(),1);
        if(t==44 && taboo)p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        if(t>=13){
            if(finishAt<0 && !QixiaUltimateWindup.active(p))finishAt=t-13;
            if(finishAt<0)peak=Math.max(peak,p.getY()-226);
            var clip=patch.getAnimator().getPlayerFor(null).getRealAnimation().get().getRegistryName();
            if(String.valueOf(clip).endsWith("qixia/ascent/"+name))seen=true;
        }
        if(t==101){
            double expected=Math.min(2.68,Qinggong.profile(name).height());
            boolean ok=accepted && seen && !EpicArts.casting(p) && !p.getAbilities().flying && p.isAlive()
                    && Math.abs(peak-expected)<.18 && finishAt>=17 && (!taboo || finishAt<40 && p.getHealth()==p.getMaxHealth());
            if(ok)successes++;
            info((ok?"PASS ":"FAIL ")+"learned "+art.id()+" accepted="+accepted+" clip="+name+" seen="+seen+" peak="+peak+" end="+finishAt+" cancelled="+taboo+" hp="+p.getHealth());
        }
    }
    // Full path through the actual key binding, not a call to the effect scheduler.
    private static volatile int press=-1;
    private static Mob dummy;
    private static int launched=-1,hit=-1;
    private static boolean held;
    @SubscribeEvent public static void pressTest(ClientTickEvent.Pre ev){
        if(ON && mode.equals("keymatrix")){
            com.guoman.dimension.client.QixiaKeybinds.SKILL_MAIN.setDown(press>=14 && press<29);
        }else if(ON && mode.equals("skillinput")){
            com.guoman.dimension.client.QixiaKeybinds.SKILL_MAIN.setDown(press>=16 && press<65);
        }
    }
    private static volatile int keyRound;
    private static int inputShot=-1;
    private static void keyTest(ServerLevel l,ServerPlayer p,int clock){
        int t=clock%174;
        keyRound=clock/174;
        if(t>163)return;
        var main=QixiaIdentity.HONGMAO;
        var art=QixiaArts.Art.HONGMAO;
        if(t==0){
            p.teleportTo(l,X+.5,226,-6.5,180,0);
            p.setGameMode(GameType.SURVIVAL);p.getAbilities().flying=false;p.onUpdateAbilities();
            p.setHealth(p.getMaxHealth());
            p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(keyRound==1 ? QixiaItems.sword(main).get() : QixiaWeaponGrades.swordOf(main,QixiaWeaponGrades.Grade.IRON).get()));
            launched=hit=-1;held=false;
            if(keyRound==3)p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
            QixiaPlayerData.setIdentity(p,main);
            QixiaTechnique.select(p,keyRound==0 ? QixiaTechnique.Tech.LANTU_CORE : QixiaTechnique.Tech.HONGMAO_CORE);
            QixiaArts.clearCooldown(p,art);
            QixiaQi.fill(p);
            var patch=EpicFightCapabilities.getServerPlayerPatch(p);
            patch.toEpicFightMode(true);patch.setStamina(patch.getMaxStamina());
            dummy=net.minecraft.world.entity.EntityType.HUSK.create(l);
            dummy.moveTo(X+5.1,226,-6.5,90,0);dummy.setNoAi(true);dummy.setPersistenceRequired();
            l.addFreshEntity(dummy);hp=dummy.getHealth();peak=0;
        }
        if(t==43 && keyRound==2)p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(QixiaIdentity.LANTU).get()));
        press=t;
        if(QixiaSkillNet.charging(p) && t>28 && t<65)held=true;
        int cd=QixiaArts.cooldownTicks(p,art);
        if(launched<0 && cd>0)launched=t;
        if(hit<0 && dummy.getHealth()<hp)hit=t;
        peak=Math.max(peak,p.getY()-226);
        if(t%10==0)info("input="+t+" key="+QixiaSkillNet.charging(p)+" use="+p.isUsingItem()+" cd="+cd+" qi="+QixiaQi.get(p)+" cast="+EpicArts.casting(p)+" target="+dummy.getHealth()+" peak="+peak);
        if(t==163){
            boolean ok=held && launched>=65 && launched<75 && hit>=launched+54 && hit<=launched+60 &&
                    Math.abs(peak-2.22)<.08 && !EpicArts.casting(p) && Math.abs(p.getY()-226)<.03 && cd>0;
            if(keyRound>=2)ok=held==(keyRound==2) && launched<0 && hit<0 && cd==0 && peak<.01 && !QixiaSkillNet.charging(p)
                    && !EpicArts.casting(p) && QixiaQi.get(p)==QixiaQi.max(p) && !p.isUsingItem();
            info((ok?"PASS ":"FAIL ")+"skillinput round="+keyRound+" held="+held+" start="+launched+" impact="+hit+" cd="+cd+" peak="+peak+" target="+hp+"->"+dummy.getHealth());
            dummy.discard();press=-1;p.setGameMode(GameType.CREATIVE);p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            if(keyRound==3)end=true;
        }
    }
    private static volatile int playerFrame=-1;
    private static double peak;
    private static int releases;
    private static boolean seen;
    private static void playerTest(ServerLevel l,ServerPlayer p,int clock){
        int page=clock/101,tick=clock%101;
        if(page==10){
            info("players complete");end=true;
            p.setGameMode(GameType.CREATIVE);p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            return;
        }
        var form=QixiaIdentity.values()[page%7];
        if(page>6)form=QixiaIdentity.HONGMAO;
        var patch=EpicFightCapabilities.getServerPlayerPatch(p);
        if(tick==0){
            peak=0;releases=0;seen=false;
            for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
                l.setBlockAndUpdate(new BlockPos(X+i,228,j-7),(page==9?Blocks.STONE:Blocks.AIR).defaultBlockState());
            p.teleportTo(l,X+.5,226,-6.5,180,page==7?-78:0);
            p.setGameMode(GameType.SURVIVAL);p.getAbilities().flying=false;p.onUpdateAbilities();
            p.setHealth(p.getMaxHealth());
            p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaWeaponGrades.swordOf(form,QixiaWeaponGrades.Grade.IRON).get()));
            patch.toEpicFightMode(true);
        }
        if(tick==11){
            info("player start "+form+" ground="+p.onGround()+" y="+p.getY()+" held="+p.getMainHandItem());
            EpicArts.classic(p,form,form.id()+"_core",1,()->releases++);
        }
        if(tick==38 && page==8)p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        if(tick>=11){
            peak=Math.max(peak,p.getY()-226);
            var clip=patch.getAnimator().getPlayerFor(null).getRealAnimation().get().getRegistryName();
            if(String.valueOf(clip).contains("qixia/ascent/"))seen=true;
            if(tick%5==0)info("p="+page+" t="+(tick-11)+" y="+p.getY()+" "+clip);
        }
        if(tick==92){
            double planned=switch(form){
                case HONGMAO->2.22;case LANTU->2.52;case SHALI->1.95;case DABEN->1.82;
                case TIAOTIAO->2.68;case DOUDOU->2.14;case DADA->2.01;
            };
            boolean ok=!EpicArts.casting(p) && p.getHealth()==p.getMaxHealth() && Math.abs(p.getY()-226)<.05 && releases==(page==8?0:1)
                    && (page==9?peak<.05 && !seen:Math.abs(peak-planned)<.16 && seen) && !p.getAbilities().flying;
            info((ok?"PASS ":"FAIL ")+"player "+page+" peak="+peak+" seen="+seen+" y="+p.getY()+" hits="+releases+" hp="+p.getHealth());
        }
        if(page==9 && tick==95)for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
            l.setBlockAndUpdate(new BlockPos(X+i,228,j-7),Blocks.AIR.defaultBlockState());
        playerFrame=clock;
    }
    static int saved=-1;
    static void shot(Minecraft mc,String id){
        Screenshot.grab(mc.gameDirectory,id+".png",mc.getMainRenderTarget(),msg->{});
    }
    @SubscribeEvent public static void client(ClientTickEvent.Post e){
        if(!ON)return;
        Minecraft mc=Minecraft.getInstance();
        if(end||++wait>(mode.equals("reel")?29000:4300)){mc.stop();return;}
        if(mode.equals("learned") || mode.equals("keymatrix"))return;
        if(mode.equals("skillinput")){
            if(mc.player!=null && mc.level!=null && mc.getOverlay()==null){
                mc.options.hideGui=false;
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                int f=press;
                if(keyRound==0 && f>=12 && f<=151 && f!=inputShot){
                    shot(mc,"press_"+f);inputShot=f;
                }
            }
            return;
        }
        if(mode.equals("players")){
            int f=playerFrame;
            if(f<0 || mc.player==null || mc.level==null || mc.getOverlay()!=null || f==saved)return;
            saved=f;
            mc.options.hideGui=true;
            mc.options.setCameraType(f/101==7?net.minecraft.client.CameraType.FIRST_PERSON:net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            if(f%101>=8 && f%101<90)shot(mc,"rise_"+(f/101)+"_"+(f%101-11));
            return;
        }
        if(!ready||mc.level==null||mc.player==null||mc.getOverlay()!=null||!mc.player.isCreative())return;
        mc.options.hideGui=!mode.equals("listen") && !mode.equals("arena_hud");
        if(ARENA){
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            return;
        }
        if(++client<24)return;
        if(mode.equals("live")){
            if(live>=0 && live<=208 && saved!=live){
                saved=live;shot(mc,"battle_"+saved);
            }
            return;
        }
        if(mode.equals("duel")){
            if(fight>=0){
                boolean remote=mc.player.getZ()>300;
                if(remote && client%7==0)info("remote observing frame="+fight+" actorTracked="+(mc.level.getEntity(a.getId())!=null));
                shot(mc,(remote?"remote_":"duel_")+(int)fight);
            }
            return;
        }
        if(mini){
            if(client==24){
                new java.io.File(mc.gameDirectory,"screenshots").mkdirs();
                FireTheatre.start(true,preview[0],true);info(mode+" begins");
            }else if(playAt>0){
                if(leg==2){
                    if(client-playAt<4)return;
                    boolean still=FireTheatre.active() && FireTheatre.position()==975;
                    previewCommand(mc,"stop");
                    info((still&&!FireTheatre.active()&&mc.getCameraEntity()==mc.player?"PASS ":"FAIL ")+"freeze 975 and stop");
                    end=true;
                }else if(FireTheatre.active()){
                    float f=FireTheatre.visualFrame(0);
                    int bit=f>=578&&f<668?1:f>=950&&f<985?2:f>=1053&&f<1082?4:f>=1442&&f<1556?8:f>=1902&&f<1962?16:0;
                    if(bit==0)throw new IllegalStateException("Frame escaped shot "+f);
                    seenTakes|=bit;if(leg==1&&bit!=4)exclusive=false;
                }else{
                    int t=client-playAt;
                    if(leg==0){
                        info((mc.getCameraEntity()==mc.player && seenTakes==31 && Math.abs(t-220)<=2?"PASS ":"FAIL ")+
                             "sample playback ticks="+t+" mask="+seenTakes+" sounds="+sounds);
                        leg=1;playAt=client;seenTakes=0;
                        previewCommand(mc,"sample 3");
                    }else{
                        info((exclusive && seenTakes==4 && mc.getCameraEntity()==mc.player && Math.abs(t-20)<=2?"PASS ":"FAIL ")+
                             "single sample ticks="+t+" mask="+seenTakes);
                        leg=2;playAt=client;
                        previewCommand(mc,"frame 975");
                    }
                }
            }
            return;
        }
        if(mode.equals("reel")){
            if(client==24){
                new java.io.File(mc.gameDirectory,"screenshots").mkdirs();
                FireTheatre.start(true,0,true);info("reel begins");
            }
            return;
        }
        if(mode.equals("movie")||mode.equals("listen")){
            if(client==24){FireTheatre.start(true,0,false);info("movie begins");return;}
            if(FireTheatre.active()){
                if(mode.equals("movie"))shot(mc,"cinema_"+(client-25));
                if(mode.equals("listen") && client%30==0){
                    mc.options.hideGui=false;shot(mc,"listen_"+(client-25));
                }
                return;
            }
            if(client>1756){
                info("sounds="+sounds);
                info("movie "+(mc.getCameraEntity()==mc.player?"PASS":"FAIL")+" frames="+(client-25));end=true;
            }
            return;
        }
        int t=client-24,i=t/6;
        if(i<F.length){
            if(t%6==0){FireTheatre.seek(F[i]);info("seek "+F[i]);}
            if(t%6==4)shot(mc,"key_"+F[i]);
        }else if(i==F.length && t%6==0){
            FireTheatre.stop();FireTheatre.start(false,1934,true);
        }else if(i==F.length && t%6==4){
            shot(mc,"key_free");FireTheatre.stop();
        }else if(i>F.length){
            info((!FireTheatre.active()&&mc.getCameraEntity()==mc.player?"PASS ":"FAIL ")+"frames="+F.length);end=true;
        }
    }
}
