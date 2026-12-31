package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.rig.FireTheatre;
import com.guoman.dimension.client.rig.SevenStage;
import com.guoman.dimension.client.fx.MartialLibrary;
import com.guoman.dimension.client.fx.WhiteControl;
import com.guoman.dimension.volumes.qixia.epic.WhiteScore;
import com.guoman.dimension.volumes.qixia.epic.ArtScore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;
import java.util.stream.IntStream;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class WhiteProbe {
    static final String mode=System.getenv().getOrDefault("GUOMAN_WHITE","");
    static final boolean ON=mode.matches("[a-z0-9_]+") && "NativeTest".equals(System.getProperty("guoman.nativePreview"));
    static final boolean CONTINUOUS=mode.startsWith("continuous");
    static final boolean LIVE=mode.startsWith("live");
    static final boolean BORROW=mode.startsWith("borrow");
    static final boolean SOLO=mode.startsWith("solo");
    static final boolean LIBRARY=mode.startsWith("library");
    static final boolean ANGLE=mode.contains("side");
    static final int[] testFrames=samples();
    static int[] samples(){
        String list=System.getenv().getOrDefault("WHITE_FRAMES","");
        if(!ON||list.isBlank())return IntStream.range(0,BORROW?9:SOLO?cues().size():LIBRARY?WhiteScore.all().size():2584).toArray();
        return Arrays.stream(list.split(",")).flatMapToInt(k->{
            var a=k.split("-");int start=Integer.parseInt(a[0]);
            return a.length==1?IntStream.of(start):IntStream.rangeClosed(start,Integer.parseInt(a[1]));
        }).toArray();
    }
    static volatile boolean ready,finished;
    static boolean started;
    static int clock,wait,age,frame=-6,after;
    static void info(String s){System.out.println("[WhiteQA] "+s);}
    @SubscribeEvent public static void server(ServerTickEvent.Post e){
        if(!ON||e.getServer().getPlayerList().getPlayers().isEmpty()||
            !e.getServer().getWorldPath(LevelResource.ROOT).normalize().endsWith("NativeTest"))return;
        var p=e.getServer().getPlayerList().getPlayers().getFirst();
        if(p.tickCount<8)return;
        if(++clock==1)p.setGameMode(GameType.CREATIVE);
        var l=p.serverLevel();l.setDayTime(12480);
        if(clock==1)l.setWeatherParameters(12000,0,false,false);
        if(clock==7||clock==14)p.teleportTo(l,144.5,226,-2.15,180,-9.2f);
        if(clock>=28)ready=true;
        if(LIVE)duel(l);
        if(WhiteMoveProbe.ON)WhiteMoveProbe.server(l);
    }
    static volatile boolean complete,pass;
    static volatile int ageLive=-1;
    static int start=-1,captured;
    static volatile int lastLive=-1;
    static double hiA,hiB;
    static float hp;
    static com.guoman.dimension.volumes.qixia.npc.QixiaElder lead;
    static com.guoman.dimension.volumes.qixia.boss.HeartTigerEntity foe;
    static final java.util.Set<String> heard=java.util.concurrent.ConcurrentHashMap.newKeySet();
    static final java.util.Set<String> casts=new java.util.HashSet<>();
    static void duel(net.minecraft.server.level.ServerLevel l){
        if(complete)return;
        if(clock==(mode.startsWith("livefull")?116:79)){
            lead=com.guoman.dimension.volumes.qixia.npc.QixiaElder.TYPE.get().create(l);
            foe=com.guoman.dimension.volumes.qixia.boss.HeartTigerEntities.type().create(l);
            lead.moveTo(141.68,226,-9.5,-90,0);foe.moveTo(147.32,226,-9.5,90,0);
            for(var m:new net.minecraft.world.entity.Mob[]{lead,foe}){
                com.guoman.dimension.volumes.qixia.npc.QixiaNpcLoadout.initial(m);
                l.addFreshEntity(m);
                m.targetSelector.removeAllGoals(g->true);
            }
            lead.setTarget(foe);foe.setTarget(lead);
        }
        if(lead==null)return;
        if(start<0&&com.guoman.dimension.volumes.qixia.epic.FireDuel.active(lead)){
            start=clock;hp=foe.getHealth();
        }
        if(start>=0){
            hiA=Math.max(hiA,lead.getY()-226);hiB=Math.max(hiB,foe.getY()-226);ageLive=clock-start;
            if(mode.startsWith("livefull")&&ageLive<198){
                // Bound the capture lag in the dedicated preview save only. Never block indefinitely
                // if the render thread is waiting for a chunk, the menu opens or a frame is lost.
                long deadline=System.nanoTime()+800_000_000L;
                while(!finished && lastLive<ageLive && System.nanoTime()<deadline)
                    java.util.concurrent.locks.LockSupport.parkNanos(420_000);
            }
        }
        if(clock>=440||ageLive>=207){
            pass=ageLive>=198&&hiA>3&&hiB>1&&hp>foe.getHealth();
            info("server height="+hiA+"/"+hiB+" hp="+hp+"->"+foe.getHealth());
            lead.discard();foe.discard();complete=true;
        }
    }
    @SubscribeEvent public static void localSound(net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent event){
        if(!ON||(!LIVE&&!WhiteMoveProbe.ON))return;
        var id=event.getSound().getLocation();
        if("guoman".equals(id.getNamespace())&&id.getPath().startsWith("huowu.")){
            info("mixer "+id.getPath()+" tick="+ageLive+" gain="+event.getSound().getVolume()+" pitch="+event.getSound().getPitch());
            if(WhiteMoveProbe.ON&&id.getPath().startsWith("huowu.swing_")){
                WhiteMoveProbe.sound.add(id.getPath());WhiteMoveProbe.swings.incrementAndGet();
            }
            if(!id.getPath().startsWith("huowu.live_"))return;
            heard.add(id.getPath());info("OpenAL "+id+" age="+ageLive);
        }
    }
    // Asynchronous capture is for the isolated integration world only. No disk stalls on the render thread.
    static final java.util.ArrayDeque<java.util.concurrent.CompletableFuture<Void>> writes=new java.util.ArrayDeque<>();
    static void enqueue(Minecraft mc,int tick){
        while(!writes.isEmpty() && (writes.getFirst().isDone() || writes.size()>=6))writes.removeFirst().join();
        var target=new java.io.File(mc.gameDirectory,String.format(Locale.ROOT,"screenshots/white28_%s_%04d.png",mode,tick));
        var image=Screenshot.takeScreenshot(mc.getMainRenderTarget());
        writes.addLast(java.util.concurrent.CompletableFuture.runAsync(()->{
            try(image){image.writeToFile(target);}
            catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}
        }));
    }
    static void liveView(Minecraft mc){
        if(complete){
            while(!writes.isEmpty())writes.removeFirst().join();
            end(mc,pass&&heard.size()==9&&casts.size()>=10&&(mode.startsWith("livefull")?captured==198:captured>=15)&&mc.getCameraEntity()==mc.player,
                    "live duel sounds="+heard.size()+" casts="+casts+" shots="+captured);
            return;
        }
        if(ageLive<0||ageLive>=198||ageLive<=lastLive)return;
        if(!mode.equals("live1")){
            int observed=ageLive;enqueue(mc,observed);lastLive=observed;captured++;return;
        }
        boolean dense=ageLive<15||ageLive>=130&&ageLive<=182;
        if(lastLive>=0&&ageLive-lastLive<(dense?2:5))return;
        lastLive=ageLive;shot(mc,lastLive);captured++;
    }
    static void shot(Minecraft mc,int f){
        var file=new java.io.File(mc.gameDirectory,String.format(Locale.ROOT,"screenshots/white28_%s_%04d.png",mode,f));
        try(var img=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            img.writeToFile(file);
        }catch(java.io.IOException io){throw new java.io.UncheckedIOException(io);}
    }
    static net.minecraft.world.entity.Entity look;
    static void camera(Minecraft mc,int i){
        if(look==null){
            look=net.minecraft.world.entity.EntityType.MARKER.create(mc.level);
            mc.setCameraEntity(look);
        }
        double polar=ANGLE?1.22:0;
        double distance=i<20?4.74:i>=59?6.42:5.92;
        double focus=i>=58?2.65:i>=20?1.84:1.04;
        if(current!=null){
            String primary=current.layer==null?"":current.layer.shape();
            if(primary.equals("wind_spout")||primary.equals("sun_pillar")||primary.equals("solar_eye")
                || primary.equals("light_lance")||primary.equals("sky_blade")
                ||LIBRARY && Set.of(4,7,8,10,11,12).contains(testFrames[trail])){
                distance=8.94;focus=4.13;
            }
            if(primary.equals("blade_arc")&&i>=50){distance=5.93;focus=3.57;}
            if(i<20&&!LIBRARY){distance=4.27;focus=1.05;}
            if((i==40||i==67||i==65)&&!LIBRARY){distance=9.57;focus=4.73;}
        }
        if(ANGLE&&distance>=7){distance=7.21;focus=Math.min(focus,4.15);}
        double y=distance>=7?(ANGLE?228.09:229.91):227.85;
        look.moveTo(144.5+distance*Math.sin(polar),y,-10.4+distance*Math.cos(polar),
               (float)(180-Math.toDegrees(polar)),(float)Math.toDegrees(Math.atan2(y-226-focus,distance)));
        look.xOld=look.xo=look.getX();look.yOld=look.yo=look.getY();look.zOld=look.zo=look.getZ();
        look.yRotO=look.getYRot();look.xRotO=look.getXRot();
    }
    static void end(Minecraft mc,boolean ok,String message){
        if(look!=null){mc.setCameraEntity(mc.player);look=null;}
        if(guest!=null){guest.discard();guest=null;}
        FireTheatre.stop();SevenStage.stop();
        info((ok&&mc.getCameraEntity()==mc.player?"PASS ":"FAIL ")+mode+" "+message);
        finished=true;
    }
    static java.util.Set<String> stems=java.util.concurrent.ConcurrentHashMap.newKeySet();
    static volatile int streams;
    @SubscribeEvent public static void hear(net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent e){
        if(!ON)return;
        String id=e.getSound().getLocation().toString();
        if(!id.startsWith("guoman:huowu.film_"))return;
        stems.add(id.substring(id.indexOf("film_")+5));++streams;
        info("OpenAL "+id+" at="+FireTheatre.position()+" samples="+FireTheatre.soundSamples());
    }
    static final int[] firstFrames=new int[2584],targets={87,215,310,630,768,966,1138,1283,1520,1670,1934,2127,2286,2412};
    static final StringBuilder review=new StringBuilder("ns,frame,queuedSamples\n");
    static int nextTarget,previousFrame=-1,submitted,renders;
    static long firstTime,deadline;
    static void uninterrupted(Minecraft mc){
        if(!FireTheatre.active()){
            while(!writes.isEmpty())writes.removeFirst().join();
            int covered=0;
            for(int v:firstFrames)if(v>0)covered++;
            double seconds=(System.nanoTime()-firstTime)*1e-9;
            try{
                var log=mc.gameDirectory.toPath().resolve("screenshots/white28_"+mode+"_runtime.csv");
                java.nio.file.Files.writeString(log,review);
            }catch(java.io.IOException err){throw new java.io.UncheckedIOException(err);}
            end(mc,streams==1&&stems.contains("mix")&&nextTarget==targets.length&&submitted==2584*1470
                &&seconds>=84.5&&seconds<=89&&previousFrame>=2575&&mc.getCameraEntity()==mc.player,
                "elapsed="+seconds+" samples="+submitted+" streams="+streams+" last="+previousFrame
                 +" cuts="+nextTarget+" presented="+covered+" draws="+renders);
            return;
        }
        long now=System.nanoTime();
        if(now>deadline){end(mc,false,"playback timed out");return;}
        float pos=FireTheatre.position();
        int i=(int)pos;
        if(i<previousFrame||!FireTheatre.filmReady()){end(mc,false,"time reversal or no composite "+pos);return;}
        int delivered=FireTheatre.soundSamples();
        if(delivered<submitted){end(mc,false,"stream restarted "+submitted+" -> "+delivered);return;}
        if(delivered==0)return;
        if(firstTime==0)firstTime=now;
        submitted=delivered;
        firstFrames[i]++;renders++;
        review.append(now-firstTime).append(',').append(pos).append(',').append(submitted).append('\n');
        if(nextTarget<targets.length&&i>=targets[nextTarget]){
            info("playing cut="+(++nextTarget)+" frame="+pos+" sound="+submitted);
            if(!mode.contains("perf"))enqueue(mc,i);
        }
        previousFrame=i;
    }
    static int phase,ticks,anchor;
    static void order(Minecraft mc,String op){
        info("command /huowu "+op);mc.player.connection.sendCommand("huowu "+op);ticks=0;++phase;
    }
    static void audioTest(Minecraft mc){
        int p=(int)FireTheatre.position(),s=FireTheatre.soundSamples();
        if(++ticks>100){end(mc,false,"audio phase "+phase+" f="+p+" samples="+s);return;}
        if(phase==0)order(mc,"play 8");
        else if(phase==1&&p>=1272&&p<1315&&s>0){anchor=p;order(mc,"pause");}
        else if(phase==2&&ticks>=6&&Math.abs(p-anchor)<=2&&s==0){anchor=p;order(mc,"next");}
        else if(phase==3&&p==anchor+1)order(mc,"prev");
        else if(phase==4&&p==anchor)order(mc,"audio voice");
        else if(phase==5)order(mc,"resume");
        else if(phase==6&&p>anchor+5&&s>0&&stems.contains("voice"))order(mc,"frame 2523");
        else if(phase==7&&p==2523&&s==0)order(mc,"audio bed");
        else if(phase==8)order(mc,"resume");
        else if(phase==9&&p>2527&&s==61*1470&&stems.contains("bed"))order(mc,"speed 0.25");
        else if(phase==10&&p>2532&&s==0)order(mc,"stop");
        else if(phase==11&&p<0)order(mc,"audio mix");
        else if(phase==12)order(mc,"play 1");
        else if(phase==13&&p>=7&&p<100&&s>=117*1470&&s<=132*1470)order(mc,"frame 2582");
        else if(phase==14&&p==2582)order(mc,"resume");
        else if(phase==15&&ticks>=5&&p<0)end(mc,stems.size()==3&&streams==5,"audio playback "+stems+" streams="+streams);
    }
    private record Check(WhiteScore.Chapter ch, ArtScore.Layer layer,int frame){}
    static List<Check> cues(){
        var result=new ArrayList<Check>();
        int[] peaks={87,215,396,622,756,969,1157,1298,1512,1754,1929,2142,2291,2499};
        for(var c:WhiteScore.all()){
            if(LIBRARY){
                result.add(new Check(c,null,peaks[result.size()]));continue;
            }
            for(var layer:c.layers()){
                int peak=(layer.rise()+layer.fall())/2;
                if(layer.shape().equals("kick_impact"))peak=215;
                result.add(new Check(c,layer,peak));
            }
        }
        return result;
    }
    static int trail,side,found,sockets,hands,tips;
    static Check current;
    static void nextCapture(Minecraft mc){
        current=cues().get(testFrames[trail]);
        var ch=current.ch;
        String command=LIBRARY?"qixiafx play "+ch.key():"qixiafx solo "+ch.key()+" "+ch.cueName(current.layer);
        if(SOLO&&mode.contains("tint"))command+=" 34ff98";
        mc.player.connection.sendCommand(command);
        mc.player.connection.sendCommand("qixiafx frame "+current.frame);
        if(!FireTheatre.libraryMode() || FireTheatre.position()!=current.frame){end(mc,false,command+" at "+current.frame);return;}
        camera(mc,LIBRARY?Math.min(84,testFrames[trail]*6):testFrames[trail]);
        frame=trail==0?-5:-2;side=0;found=0;
    }
    static com.guoman.dimension.volumes.qixia.npc.QixiaElder guest;
    static void enlist(Minecraft mc){
        guest=com.guoman.dimension.volumes.qixia.npc.QixiaElder.TYPE.get().create(mc.level);
        int id=-12677;while(mc.level.getEntity(id)!=null)--id;
        guest.setId(id);guest.setNoAi(true);guest.setNoGravity(true);guest.setSilent(true);
        guest.setAggressive(true);
        guest.moveTo(144.5,226,-10.4,0,0);
        guest.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
            new net.minecraft.world.item.ItemStack(com.guoman.dimension.volumes.qixia.QixiaItems.ELDER_SWORD.get()));
        guest.carryMode(com.guoman.dimension.volumes.qixia.npc.NpcStance.READY);
        mc.level.addEntity(guest);
        frame=-6;started=true;camera(mc,1);
    }
    private static void borrow(RenderLevelStageEvent e){
        var i=testFrames[trail];
        if(e.getStage()==RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS){
            guest.yBodyRot=guest.yBodyRotO=guest.yHeadRot=guest.yHeadRotO=guest.yRotO=0;guest.setYRot(0);
            guest.tickCount=144;
            switch(i){
                case 0 -> MartialLibrary.attach(guest,"fire_ten",.28f,.93f);
                case 1 -> MartialLibrary.layer(guest,"fire_ten","flame_hook",.48f,0x21efec,1);
                case 2 -> MartialLibrary.attach(guest,"ice",.85f,.96f);
                case 3 -> MartialLibrary.layer(guest,"changhong","arc",.5f,0xff34a8,.99f);
                case 4,5,6,7 -> {
                    String name=new String[]{"old_sun","falling_sun","gate","burning_sky"}[i-4];
                    var key=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("guoman","qixia/bai_mao/"+name);
                    com.guoman.dimension.client.fx.StrikeGlow.sample(guest,key,new float[]{13,14,11,16}[i-4]);
                }
                case 8 -> {
                    MartialLibrary.layer(guest,"fire_kick","ground_pulse",.51f,0x55ff7f,1);
                    MartialLibrary.layer(guest,"fire_ten","flame_hook.2",.41f,0xffd329,1);
                    MartialLibrary.layer(guest,"ice","ripple",.51f,0x79cfff,.72f);
                }
            }
        }
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES)return;
        found=0;
        MartialLibrary.visit(sock->{
            if(sock.rehearsal()||sock.entity()!=guest.getId())return;
            found++;
            if(side==1){
                sockets++;if(sock.mainHand()!=null&&sock.freeHand()!=null)hands++;
                if(sock.tip()!=null&&sock.hilt()!=null)tips++;
                info("guest "+i+" "+sock.recipe()+" "+sock.frame()+" wrists="+(sock.mainHand()!=null&&sock.freeHand()!=null)+" edge="+(sock.tip()!=null));
            }
        });
        if(side==1)WhiteControl.omit();
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void verify(RenderLevelStageEvent e){
        if(ON&&WhiteMoveProbe.ON&&started&&!finished&&e.getStage()==RenderLevelStageEvent.Stage.AFTER_ENTITIES){
            WhiteMoveProbe.bindings();return;
        }
        if(ON&&LIVE&&started&&!finished&&e.getStage()==RenderLevelStageEvent.Stage.AFTER_ENTITIES){
            MartialLibrary.visit(s->{if(!s.rehearsal()&&s.recipe().startsWith("fire_")&&s.mainHand()!=null&&s.freeHand()!=null)
                casts.add(s.recipe());});
            return;
        }
        if(ON&&BORROW&&started&&!finished&&guest!=null){borrow(e);return;}
        if(!ON||!started||finished||current==null||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES)return;
        found=0;
        MartialLibrary.visit(sock->{
            if(!sock.rehearsal()||!sock.recipe().equals(current.ch.key())||sock.frame()!=current.frame)return;
            found++;
            if(side==1){
                sockets++;if(sock.mainHand()!=null&&sock.freeHand()!=null)hands++;
                if(sock.tip()!=null&&sock.hilt()!=null)tips++;
                info("anchor "+testFrames[trail]+" "+current.ch.key()+" "+sock.frame()+" wrists="+(sock.mainHand()!=null&&sock.freeHand()!=null)+" edge="+(sock.tip()!=null));
            }
        });
        if(side==1)WhiteControl.omit();
    }
    @SubscribeEvent public static void moveView(RenderFrameEvent.Pre e){
        if(ON&&WhiteMoveProbe.ON&&started&&!finished)WhiteMoveProbe.follow(Minecraft.getInstance());
    }
    static int heldSamples;
    static boolean correctSword(int sample){
        try {
            var scene=FireTheatre.class.getDeclaredField("show");
            var actors=FireTheatre.class.getDeclaredField("cast");
            scene.setAccessible(true);
            actors.setAccessible(true);
            var white=((net.minecraft.world.entity.Mob[])actors.get(scene.get(null)))[0];
            var main=white.getMainHandItem();
            boolean plain=main.is(com.guoman.dimension.volumes.qixia.QixiaItems.ELDER_SWORD.get());
            if(plain)heldSamples++;
            boolean required=sample==48||sample==180||sample==352||sample==408||sample==1323||
                    sample==1848||sample==1879||sample==1885||sample==1893||sample==2034;
            if(required)info("weapon f="+sample+" main="+main+" off="+white.getOffhandItem());
            return white.getOffhandItem().isEmpty()&&(plain||main.isEmpty()&&!required);
        }catch(ReflectiveOperationException ex){throw new AssertionError(ex);}
    }
    @SubscribeEvent public static void snap(RenderFrameEvent.Post e){
        if(!ON||finished||!started||mode.startsWith("audio"))return;
        var mc=Minecraft.getInstance();
        if(mc.getOverlay()!=null||mc.level==null||mc.screen!=null||++frame<0)return;
        if(CONTINUOUS){uninterrupted(mc);return;}
        if(WhiteMoveProbe.ON){WhiteMoveProbe.capture(mc);return;}
        if(LIVE){liveView(mc);return;}
        if(BORROW||SOLO||LIBRARY){
            if((!BORROW&&!FireTheatre.libraryMode())||found!=1){end(mc,false,"missing socket "+testFrames[trail]+" count="+found);return;}
            shot(mc,testFrames[trail]+1000*side);
            if(++side==1)return;
            if(++trail==testFrames.length){end(mc,true,"stages="+trail+" sockets="+sockets+" wrists="+hands+" blades="+tips);return;}
            if(BORROW){frame=-1;side=0;return;}
            nextCapture(mc);return;
        }
        if(!mode.startsWith("world")&&!FireTheatre.filmReady()){end(mc,false,"missing Huowu stage");return;}
        int i=testFrames[frame];
        if(!FireTheatre.active() || (int)FireTheatre.position()!=i){end(mc,false,"bad index "+i);return;}
        if(!correctSword(i)){end(mc,false,"unexpected White Cat equipment at "+i);return;}
        shot(mc,i);
        if(frame%100==0)info("capture "+mode+" "+frame+" f="+i);
        if(frame==testFrames.length-1)end(mc,true,"frames="+testFrames.length+" equippedSamples="+heldSamples);
        else FireTheatre.seek(testFrames[frame+1]);
    }
    @SubscribeEvent public static void client(ClientTickEvent.Post e){
        if(!ON)return;
        var mc=Minecraft.getInstance();
        if(finished||++age>26000){
            if(!finished)end(mc,false,"timeout");
            if(++after>=5)mc.stop();
            return;
        }
        if(!ready||mc.level==null||mc.player==null||mc.getOverlay()!=null||!mc.player.isCreative())return;
        if(mc.level.getRainLevel(1)>0){mc.level.setRainLevel(0);mc.level.setThunderLevel(0);return;}
        mc.options.hideGui=!CONTINUOUS;
        if(mode.startsWith("audio")&&++wait>=16){started=true;audioTest(mc);return;}
        if(mode.startsWith("audio")||started||++wait<16)return;
        mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        new java.io.File(mc.gameDirectory,"screenshots").mkdirs();
        if(CONTINUOUS){
            frame=0;started=true;deadline=System.nanoTime()+105_000_000_000L;
            mc.player.connection.sendCommand("qixiafx film white");return;
        }
        if(WhiteMoveProbe.ON){WhiteMoveProbe.prepare(mc);return;}
        if(LIVE){started=true;return;}
        if(BORROW){enlist(mc);return;}
        if(SOLO||LIBRARY){started=true;nextCapture(mc);return;}
        started=FireTheatre.start(!mode.startsWith("world"),testFrames[0],true)==1;
        info("started "+mode+" count="+testFrames.length);
        if(!started)end(mc,false,"start");
    }
}
