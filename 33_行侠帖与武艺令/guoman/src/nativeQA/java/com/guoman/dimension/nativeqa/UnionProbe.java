package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.client.rig.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;
import java.util.stream.IntStream;

/** Never included in a jar. Explicit test property, environment switch and scratch save are all required. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class UnionProbe {
    static final String mode=System.getenv().getOrDefault("GUOMAN_UNION","");
    static final boolean ON=Boolean.getBoolean("guoman.unionQA")&&mode.matches("[a-z0-9_]+")&&"NativeTest".equals(System.getProperty("guoman.nativePreview"));
    static UnionMaidStudio companions;
    static final boolean ROSTER=mode.startsWith("roster");
    static com.guoman.dimension.client.console.RosterScreen album;
    static void nextSubject(){
        int i=takes[num],view=i/100;
        int mood=view>=10?(view-10)%12:switch(view){case 1,4->5;case 2->2;case 3->10;case 5->6;default->0;};
        int act=switch(view){case 1->2;case 3->4;case 5->3;case 6->1;case 9->5;default->0;};
        float turn=view==7?9:view==8?-25:0;
        album.select(i%100,mood,act,turn,view==4||view>=10&&view<=21);
        if(view>=30){
            // Deterministic silent action preview, all three in-engine views, evenly sampled.
            int ix=i%100;
            int pose=switch(ix){case 0,1,2,3->4;case 4->1;default->0;};
            album.select(switch(ix){case 1->3;case 2->5;case 3->7;default->0;},ix<=3?5:0,pose,0,false);
            album.seek((view-30)/90.0f);
        }
        if(view==22)try{
            var sample=(net.minecraft.world.entity.Mob)UnionDeskProbe.get(album,"sample");
            for(var item:new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.IRON_HELMET,
                    net.minecraft.world.item.Items.IRON_CHESTPLATE,net.minecraft.world.item.Items.IRON_LEGGINGS,net.minecraft.world.item.Items.IRON_BOOTS}){
                var armor=new net.minecraft.world.item.ItemStack(item);
                sample.setItemSlot(sample.getEquipmentSlotForItem(armor),armor);
            }
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
        log("roster "+i+" "+album.subject());exposed=album.drawn();
    }
    static final boolean DESK=mode.startsWith("desk");
    static final boolean FIELD=mode.startsWith("world");
    static final boolean STUDIO=mode.startsWith("studio"),AUDIO=mode.startsWith("sound"),ALT=mode.startsWith("alt");
    static int[] frames(){
        String v=System.getenv().getOrDefault("UNION_FRAMES","");
        if(v.isBlank())return IntStream.range(0,mode.startsWith("reel")?RiverScroll.LENGTH:UnionScore.END).toArray();
        return Arrays.stream(v.split(",")).flatMapToInt(k->{
            var pair=k.split("-");int x=Integer.parseInt(pair[0]);
            return pair.length<2?IntStream.of(x):IntStream.rangeClosed(x,Integer.parseInt(pair[1]));
        }).toArray();
    }
    static final int[] takes=frames();
    static volatile boolean ready,done;
    static volatile boolean started;
    static boolean oldGui;
    static int clock,wait,age,after,num,exposed;
    static int highest=-1,seen,dropped,start,sent;
    static long time;
    static UnionStage screen;
    static void log(String text){System.out.println("[UnionQA] "+text);}
    @SubscribeEvent public static void level(ServerTickEvent.Post event){
        var server=event.getServer();
        if(!ON||mode.startsWith("chord")||done||server.getPlayerList().getPlayers().isEmpty()||
            !server.getWorldPath(LevelResource.ROOT).normalize().endsWith("NativeTest"))return;
        var p=server.getPlayerList().getPlayers().getFirst();
        if(p.tickCount<8)return;
        if(++clock==1)p.setGameMode(GameType.CREATIVE);
        var l=p.serverLevel();
        if(clock==7||clock==14)p.teleportTo(l,144.5,226,-2.15,180,-9.2f);
        if(clock>=28)ready=true;
        if(UnionMemoryProbe.active)UnionMemoryProbe.server(p);
        if(DESK)UnionDeskProbe.server(p);
        if(FIELD)UnionFieldProbe.server(p);
        if(UnionPaintProbe.ENABLED)UnionPaintProbe.server(p);
    }
    static void shot(Minecraft mc,int frame){
        var file=new java.io.File(mc.gameDirectory,String.format(Locale.ROOT,"screenshots/union29_%s_%04d.png",mode,frame));
        try(var img=Screenshot.takeScreenshot(mc.getMainRenderTarget())){img.writeToFile(file);}
        catch(java.io.IOException io){throw new IllegalStateException(io);}
    }
    static void end(Minecraft mc,boolean ok,String reason){
        if(done)return;
        done=true;
        if(UnionScrollCapture.movie&&!UnionScrollCapture.finish())ok=false;
        if(screen!=null&&mc.screen==screen)screen.onClose();
        mc.options.hideGui=oldGui;
        log((ok?"PASS ":"FAIL ")+mode+" "+reason);
    }
    static void next(){
        int i=takes[num];
        if(STUDIO){
            int role=i/1000;
            screen=UnionStage.view(null,0,240,1,role==8,true,false,true,role==8?2:role,1);
            if(screen!=null){
                screen.studioState((i%100)*3,(i/100)%10,(i/100)%10==4?i%12:-1);
                screen.seek(0,true);screen.hud(false);exposed=0;
            }
        }else{
            screen.seek(i,true);
            exposed=screen.exposed();
        }
    }
    @SubscribeEvent public static void client(ClientTickEvent.Post e){
        if(!ON||mode.startsWith("chord"))return;
        var mc=Minecraft.getInstance();
        if(done||++age>23000){
            if(!done)end(mc,false,"timeout");
            if(++after>=7)mc.stop();return;
        }
        if(!ready||mc.player==null||mc.level==null||mc.getOverlay()!=null||(!mc.player.isCreative()&&!UnionMemoryProbe.active))return;
        if(started){if(UnionMemoryProbe.active){UnionMemoryProbe.client(mc);return;}
            if(DESK)UnionDeskProbe.client(mc);
            if(FIELD)UnionFieldProbe.client(mc);
            if(UnionPaintProbe.ENABLED)UnionPaintProbe.client(mc);return;}
        if(++wait<16)return;
        oldGui=mc.options.hideGui;mc.options.hideGui=false;
        new java.io.File(mc.gameDirectory,"screenshots").mkdirs();
        started=true;time=System.nanoTime();
        if(mode.startsWith("companions")){
            companions=new UnionMaidStudio();mc.setScreen(companions);return;
        }
        if(ROSTER){
            album=new com.guoman.dimension.client.console.RosterScreen(null,"hongmao");
            mc.setScreen(album);log("gallery= "+album.count());nextSubject();return;
        }
        if(UnionPaintProbe.ENABLED||DESK||UnionMemoryProbe.active)return;
        if(FIELD){UnionFieldProbe.client(mc);return;}
        if(AUDIO)screen=UnionStage.view(null,0,mode.contains("scroll")?RiverScroll.LENGTH:UnionScore.END,1,mode.contains("alt"),false,true,false,-1,1,mode.contains("scroll"));
        else if(STUDIO)next();
        else{
            if(UnionScrollCapture.enabled){
                screen=UnionStage.view(null,0,RiverScroll.LENGTH,1,mode.contains("alt"),false,false,true,-1,1,true);
                if(screen!=null)screen.seek(takes[0],true);
            }else screen=UnionStage.frame(takes[0],ALT);
            if(screen!=null){
                screen.hud(mode.contains("hud"));
                screen.captions(!mode.contains("clean"));
            }
        }
        if(screen==null)end(mc,false,"screen not available, shader="+UnionStage.ready());
    }
    @SubscribeEvent public static void snap(RenderFrameEvent.Post e){
        if(!ON||!started||done)return;
        if(UnionMemoryProbe.active)return;
        if(companions!=null){companions.sample(Minecraft.getInstance());return;}
        if(DESK){UnionDeskProbe.frame(Minecraft.getInstance());return;}
        if(FIELD){UnionFieldProbe.frame(Minecraft.getInstance());return;}
        if(UnionPaintProbe.ENABLED){UnionPaintProbe.frame(Minecraft.getInstance());return;}
        if(ROSTER&&album!=null&&!done){
            var c=Minecraft.getInstance();
            if(!album.available()||c.screen!=album){end(c,false,"missing "+album.subject());return;}
            if(album.drawn()<=exposed+1)return;
            shot(c,takes[num]);
            if(++num==takes.length){
                c.setScreen(null);end(c,true,"roster="+album.count()+" shots="+num);album=null;
            }else nextSubject();
            return;
        }
        if(screen==null)return;
        var mc=Minecraft.getInstance();
        if(mc.screen!=screen||screen.broken()){end(mc,false,"stage stopped");return;}
        if(exposed==screen.exposed())return;
        if(AUDIO){
            int i=screen.index();sent=Math.max(sent,screen.samples());
            if(i!=highest){seen++;dropped+=Math.max(0,i-highest-1);highest=i;}
            if(i>0&&start==0){start=1;time=System.nanoTime();}
            if(i>=screen.limit()-1&&screen.paused()){
                double t=(System.nanoTime()-time)/1.e9;
                double span=screen.limit()/30.;
                end(mc,t>span-1&&t<span+2&&sent>=1470*(screen.limit()-11),"s="+t+" unique="+seen+" dropped="+dropped+" audio="+sent);
            }
            return;
        }
        if(!STUDIO&&screen.index()!=takes[num]){end(mc,false,"seek misalignment "+screen.index());return;}
        if(UnionScrollCapture.movie)UnionScrollCapture.capture(mc,takes[num]);else shot(mc,takes[num]);
        if(++num%100==0)log(mode+" "+num+"/"+takes.length);
        if(num==takes.length){end(mc,true,num+" frames "+(System.nanoTime()-time)/1.e9+"s");return;}
        next();
    }
}
