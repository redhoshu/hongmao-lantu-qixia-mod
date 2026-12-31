package com.guoman.dimension.nativeqa;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.journey.*;
import com.guoman.dimension.volumes.qixia.journey.RoadMail.Page;
import com.guoman.dimension.client.*;
import com.guoman.dimension.client.journey.*;
import net.minecraft.client.*;
import com.guoman.dimension.volumes.qixia.wuyi.*;
import com.guoman.dimension.volumes.qixia.combat.EpicArts;
import com.guoman.dimension.client.wuyi.SealScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;
import java.util.function.*;
import static com.guoman.dimension.nativeqa.UnionProbe.*;
import static com.guoman.dimension.volumes.qixia.journey.LettersRoad.*;
import static com.guoman.dimension.volumes.qixia.journey.RoadMail.*;

/** Only compiled under -PnativeQA -PunionQA. Uses an isolated, explicitly marked test world and a real local client.
 * Skip walking between landmarks, use real damage sources to finish actors, and click the live screens. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class UnionJourney {
    static final boolean RUN=Boolean.getBoolean("guoman.unionQA")&&(mode.startsWith("chordtriphomeislandfresh")?"NativeTestIslandFresh33":mode.startsWith("chordtriphomeisland")?"NativeTestIsland33":mode.startsWith("chordtriphome")?"NativeTestHome33":mode.startsWith("chordtripstress")?"NativeTestInn33":"NativeTestRoad33").equals(System.getProperty("guoman.nativePreview"))&&mode.startsWith("chordtrip");
    static final String OWNER="guoman:road_challenge";
    static volatile String fail="",tune="";
    static volatile int srv,awake,win,story,mask,enemy,heal;
    static volatile Page page;
    static volatile Consumer<ServerPlayer> todo;
    static int pos,stall,cool,age,after;
    static volatile int finishing;
    static boolean first=true;
    static Minecraft mc;
    static void ok(boolean v,String text){if(!v)throw new IllegalStateException(text);}
    static List<QixiaFoeEntity> foes(ServerPlayer p){
        return p.serverLevel().getEntitiesOfClass(QixiaFoeEntity.class,p.getBoundingBox().inflate(70),
            f->f.isAlive()&&f.getPersistentData().hasUUID(OWNER)&&f.getPersistentData().getUUID(OWNER).equals(p.getUUID()));
    }
    static void idle(ServerPlayer p){
        p.setHealth(p.getMaxHealth());p.getFoodData().setFoodLevel(20);p.setInvulnerable(true);
    }
    static void fresh(ServerPlayer p){
        var s=p.getServer();var w=s.getLevel(QixiaDimension.DIMENSION);
        ok(w!=null,"no qixia dimension");
        s.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
        w.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false,s);
        w.setDayTime(3900);w.setWeatherParameters(20000,0,false,false);
        Journey.resetRoute(p);
        var d=p.getPersistentData();
        for(String k:new HashSet<>(d.getAllKeys()))if(k.startsWith("qixia:"))d.remove(k);
        p.stopUsingItem();p.getInventory().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);
        p.setGameMode(GameType.SURVIVAL);idle(p);p.experienceLevel=12;
        if(mode.contains("intro")){
            p.getInventory().add(QixiaItems.WHEEL.get().getDefaultInstance());
            p.getInventory().add(QixiaItems.MAP.get().getDefaultInstance());
        }else QixiaIdentityService.choose(p,"lantu");
        p.getInventory().selected=0;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
        p.inventoryMenu.broadcastFullState();awake=QixiaQi.max(p);
        if(mode.contains("intro"))p.teleportTo(s.overworld(),144.5,226,-2.5,180,6);
        else travel(p,BOOK.get(0).point());
    }
    static void travel(ServerPlayer p,BlockPos pos){
        var w=p.getServer().getLevel(QixiaDimension.DIMENSION);
        ok(QixiaDimension.teleportToAnchor(p,w,pos,null),"teleport "+pos);
        p.setYRot(0);p.teleportTo(p.getX(),p.getY(),p.getZ());p.resetFallDistance();
        log("LETTER at "+pos+" player "+p.position()+" #"+Journey.active(p));
    }
    static void strike(ServerPlayer p,QixiaFoeEntity f,boolean credit){
        f.invulnerableTime=0;f.hurtTime=0;f.setHealth(1);
        var source=credit?p.damageSources().playerAttack(p):p.damageSources().generic();
        f.hurt(source,120f);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void server(ServerTickEvent.Post e){
        var s=e.getServer();
        if(!RUN||done||!fail.isEmpty()||s.getPlayerList().getPlayers().isEmpty()||
           !java.nio.file.Files.exists(s.getWorldPath(LevelResource.ROOT).resolve("guoman_qa33.flag")))return;
        var p=s.getPlayerList().getPlayers().getFirst();
        if(p.tickCount<10)return;
        try{
            int n=++srv;
            if(n==2&&!mode.contains("load"))fresh(p);
            if(n<3)return;
            if(p.isAlive()&&!FIELD_RUN)idle(p);
            if(FIELD_RUN&&n>32)lowest=Math.min(lowest,p.getHealth());
            var job=todo;
            if(job!=null)job.accept(p);
            page=RoadMail.read(p,-1,"");
            var d=p.getPersistentData().getCompound(Journey.KEY);
            tune=d.getString("tune");mask=d.getInt("down");story=QixiaPlayerData.chapterIndex(p);
            if(page.phase()==MARK&&page.id()!=4&&n%8==0&&page.pos().closerToCenterThan(p.position(),2.8))
                log("FOOT pos="+p.position()+" step="+page.id()+" sneak="+p.isShiftKeyDown()+" ground="+p.onGround()+" v="+p.getDeltaMovement().y+" block="+p.level().getBlockState(p.blockPosition().below())+" progress="+d.getInt("held"));
            var enemies=foes(p);enemy=enemies.size();
            if(roadLesson())observeLesson(p,enemies);
            if(FIELD_RUN&&enemy>0&&n%30==0)
                log("FIELD current hp="+enemies.stream().map(x->x.getHealth()+"/"+x.getMaxHealth()).toList()+" atk="+enemies.getFirst().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
            if(finishing>0&&!enemies.isEmpty()){
                var foe=enemies.getFirst();
                strike(p,foe,true);
                if(!foe.isAlive()){win++;finishing--;}
            }
            if(hitTiger>0)tiger(p);
            if(job!=null)todo=null;
        }catch(Throwable t){t.printStackTrace();fail=t.toString();}
    }

    private record Act(String name,BooleanSupplier ready,Runnable action,int pause){}
    static final List<Act> steps=new ArrayList<>();
    static void step(String name,BooleanSupplier ok,Runnable action,int delay){steps.add(new Act(name,ok,action,delay));}
    static void waitFor(String name,BooleanSupplier ready){step(name,ready,()->{},4);}
    static void s(String name,Consumer<ServerPlayer> action,int delay){step(name,()->true,()->todo=action,delay);}
    static void picture(int n){step("shot"+n,()->true,()->shot(mc,n),3);}
    static void key(){step("press journal",()->mc.screen==null,()->KeyMapping.click(JournalClient.KEY.getKey()),6);}
    static void close(){step("close",()->true,()->{if(mc.screen!=null)mc.setScreen(null);},5);}
    static void journal(int n){
        key();
        if(n>0){waitFor("journal",()->mc.screen instanceof JournalScreen);picture(n);}
        step("open letters",()->mc.screen instanceof JournalScreen||mc.screen instanceof LetterScreen,()->{
            if(mc.screen instanceof JournalScreen j){
                int w=Math.min(420,j.width-24),h=Math.min(254,j.height-20);
                ok(j.mouseClicked((j.width+w)/2-142,(j.height-h)/2+16,0),"journal link");
            }
        },7);
        waitFor("letter opened",()->mc.screen instanceof LetterScreen);
    }
    static void click(String name,int x,int y){
        step(name,()->mc.screen instanceof LetterScreen,()->{
            var l=mc.screen;float sc=Math.min(1.4f,Math.min((l.width-14f)/442,(l.height-10f)/278));
            double pixels=mc.getWindow().getGuiScale();
            if(sc>=1f)sc=(float)(Math.floor(sc*pixels)/pixels);
            ok(l.mouseClicked(Math.round((l.width-442*sc)*.5f)+sc*x,Math.round((l.height-278*sc)*.5f)+sc*y,0),"click "+name+" "+x+","+y);
        },7);
    }
    static void row(int id){click("row "+id,60,50+(id==MAIN?0:id+1)*25);}
    static void accept(int id){
        row(id);picture(100+id);click("accept "+id,353,235);
        waitFor("id="+id,()->page.id()==id);
        close();
        if(id!=0)s("travel "+id,p->travel(p,BOOK.get(id).point()),14);
        waitFor("site "+id,()->page.near()&&mc.screen==null&&mc.player.onGround());
    }
    static void depart(int id,int phase){
        journal(0);click("begin "+id,365,235);waitFor("phase "+phase,()->page.phase()==phase);
        if(phase!=MUSIC)waitFor("auto-close",()->mc.screen==null);
    }
    static void strikeAll(int count){
        waitFor("combat enemies="+count,()->enemy==count);s("finish "+count,p->finishing=count,3);
        waitFor("wave done",()->enemy==0&&page.phase()!=WAVE);
    }
    static void marker(boolean sneak){
        waitFor("marker",()->page.phase()==MARK);
        s("go to "+(sneak?"herb":"light"),p->{
            var at=page.pos();p.teleportTo(at.getX()+.5,at.getY(),at.getZ()+.5);
        },3);
        if(sneak){
            int[] start={0};
            step("crouch",()->mc.player.onGround(),()->{start[0]=page.leg();mc.options.keyShift.setDown(true);},2);
            step("release",()->page.leg()!=start[0],()->mc.options.keyShift.setDown(false),3);
        }
    }
    static int expectedSeals,expectedFirst,expectedCap,beforeLevel,beforeCap,beforeItems;
    static RoadMail.Intent repeated;
    static int amount(ServerPlayer p,boolean learn){
        return p.getInventory().countItem(learn?QixiaItems.WUDAO_STONE.get():QixiaPills.HUIQI_DAN.get());
    }
    static void turnIn(int id,boolean learn){
        waitFor("return "+id,()->page.id()==id&&page.phase()==REWARD);
        step("ensure letter",()->true,()->{if(!(mc.screen instanceof LetterScreen))Doves.open();},9);
        waitFor("reward screen",()->mc.screen instanceof LetterScreen);picture(200+id);
        s("save payout",p->{
            beforeLevel=p.experienceLevel;beforeCap=QixiaQi.max(p);beforeItems=amount(p,learn);
            repeated=new RoadMail.Intent(learn?STUDY:SUPPLY,0,page.rev());
        },2);
        click("return "+id,learn?209:358,235);
        waitFor("settled "+id,()->page.id()<0);
        s("check payout "+id,p->{
            int gain=(expectedFirst&(1<<id))==0?(id==7?5:3):0;
            expectedFirst|=1<<id;expectedSeals=id==7?0:expectedSeals|1<<id;
            expectedCap+=gain;
            ok(page.first()==expectedFirst&&page.seals()==expectedSeals,"seal mismatch");
            ok(QixiaQi.max(p)==beforeCap+gain,"capacity mismatch "+QixiaQi.max(p)+" instead of "+(beforeCap+gain));
            ok(amount(p,learn)-beforeItems==(learn?(id==7?3:1):(id==7?4:2)),"payout missing");
            int xp=p.experienceLevel,c=amount(p,learn);
            ok(!learn||xp>=beforeLevel+(id==7?3:1),"no xp");
            Journey.act(p,repeated);
            Journey.act(p,new RoadMail.Intent(learn?SUPPLY:STUDY,0,page.rev()));
            ok(p.experienceLevel==xp&&amount(p,learn)==c&&QixiaQi.max(p)==beforeCap+gain,"payout replay");
            log("LETTER id="+id+" seal="+page.seals()+" first="+page.first()+" round="+page.round()+" cap="+beforeCap+"+"+gain+" reward="+(learn?"study":"supply")+" replay=blocked");
        },5);
        if(id==7||id==3)picture(300+id);
    }
    static void music(boolean wrong){
        waitFor("end listening",()->page.time()==0);
        if(wrong)for(int j=0;j<2;j++){
            step("wrong tone",()->page.time()==0,()->{
                int index=(Echo.NAMES.indexOf(tune.charAt(0))+1)%5;
                ok(mc.screen.keyPressed(49+Echo.KEYS[index],0,0),"wrong key");
            },8);
        }
        waitFor("music ready",()->page.time()==0);
        picture(406);
        for(int j=0;j<4;j++){
            int k=j;
            step("note "+k,()->page.beat()==k&&page.time()==0,()->{
                int index=Echo.NAMES.indexOf(tune.charAt(k));
                ok(mc.screen.keyPressed(49+Echo.KEYS[index],0,0),"answer key");
            },7);
        }
    }
    static void waypoint(int ch,int photo){
        waitFor("chapter "+ch,()->story==ch&&page.id()<0);
        s("waypoint "+ch,p->{
            var main=LettersRoad.main(p);
            log("CHAPTER "+ch+" site="+main.stand()+" left="+main.left()+" button="+page.button());
            travel(p,main.stand());
        },18);
        waitFor("near chapter "+ch,()->mc.player.onGround()&&mc.screen==null);
        if(photo>0){journal(0);row(MAIN);picture(photo);close();}
    }
    static void challenge(int ch,int count){
        waitFor("page chapter "+ch,()->page.near()&&story==ch&&!page.button().isEmpty());
        journal(0);row(MAIN);click("main encounter "+ch,364,236);
        waitFor("main enemies "+ch,()->page.phase()==WAVE&&mc.screen==null);
        strikeAll(count);
    }
    static volatile int teacher=-1,hitTiger,seenPhase;
    static void greet(){
        s("seek real resident",p->{
            var roster=JianghuRoster.hero(QixiaIdentity.HONGMAO);
            var aim=roster.guess().south(7);
            log("VILLA target "+aim+" "+roster.where());
            var feet=QixiaDimension.debugStand(p.serverLevel(),aim);
            p.teleportTo(feet.getX()+.5,feet.getY(),feet.getZ()+.5);
            JianghuPosts.refresh(p.serverLevel());
        },35);
        awaitResident(QixiaIdentity.HONGMAO);
        s("find resident",p->{
            var l=p.serverLevel();
            var people=l.getEntitiesOfClass(com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity.class,p.getBoundingBox().inflate(144),a->a.isAlive()&&a.identity()==QixiaIdentity.HONGMAO);
            ok(!people.isEmpty(),"no resident at villa");
            var a=people.getFirst();teacher=a.getId();
            BlockPos spot=PostFooting.find(l,null,a.blockPosition().south(2),1,3);
            if(spot==null)spot=PostFooting.find(l,null,a.blockPosition().east(2),1,3);
            ok(spot!=null,"resident boxed in");
            p.teleportTo(l,spot.getX()+.5,spot.getY(),spot.getZ()+.5,180,6);
            if(mode.contains("island")){
                int room=p.getInventory().getFreeSlot();
                ok(room>=0,"no room for note");
                if(!p.getInventory().getItem(8).isEmpty())p.getInventory().setItem(room,p.getInventory().getItem(8));
                p.getInventory().setItem(8,QixiaItems.FATHER_NOTE.get().getDefaultInstance());
                p.inventoryMenu.broadcastFullState();
            }
            p.getInventory().selected=8;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(8));
            log("INTRO resident "+a.position()+" player "+p.position()+" "+a.getId());
        },12);
        step("speak to hongmao",()->mc.level.getEntity(teacher)!=null,()->{
            var a=mc.level.getEntity(teacher);mc.player.getInventory().selected=8;
            mc.gameMode.interact(mc.player,a,net.minecraft.world.InteractionHand.MAIN_HAND);
        },9);
        picture(601);close();
    }
    static void storySteps(){
        journal(1);row(MAIN);click("track",175,235);waitFor("tracked",()->page.pinned());close();
        challenge(0,3);challenge(0,3);
        waitFor("introduction",()->page.button().isEmpty()&&page.chapter()==0);
        greet();
        waypoint(1,0);
        waitFor("own home",()->story==2);
        waypoint(2,602);challenge(2,3);challenge(2,2);
        later();
    }
    static void later(){
        waypoint(3,603);challenge(3,1);
        waypoint(4,604);challenge(4,2);challenge(4,2);challenge(4,1);
        waypoint(5,605);challenge(5,1);
        waitFor("chapter 6",()->story==6);
        s("resolve identity seal",p->{travel(p,page.pos());},16);
        step("if missing claim",()->true,()->{
            if(page.button().equals("寻回信物"))
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new RoadMail.Intent(DEPART,6,page.rev()));
        },16);
        waitFor("last 8",()->page.button().equals("迎战"));
        waypoint(6,606);challenge(6,3);challenge(6,3);challenge(6,2);
        waypoint(7,607);waitFor("summon available",()->page.near()&&!page.button().isEmpty());
        journal(0);row(MAIN);click("blood moon",364,235);waitFor("gate",()->mc.screen==null);
        picture(608);
        s("trigger boss phases",p->{
            var a=JianghuPosts.atAltar(p.serverLevel());ok(a!=null,"no altar");
            hitTiger=1;seenPhase=0;
        },10);
        waitFor("boss final hit",()->story==8);
        s("all goals",p->{
            ok(QixiaPlayerData.flag(p,HeartTigerSystem.TIGER_DOWN)&&QixiaPlayerData.flag(p,QixiaPlayerData.ARENA_WIN),"legitimate boss completion");
            ok(QixiaPlayerData.flag(p,QixiaMeetings.INTRO)&&seenPhase==7,"intro or phases "+seenPhase);
            log("CHAPTER all eight, INTRO=true ARENA=true tiger=true phases="+seenPhase+" story="+story);
            if(!mode.contains("home")){p.setInvulnerable(false);p.setGameMode(GameType.CREATIVE);}
        },9);journal(0);row(MAIN);picture(609);close();
    }
    static void tiger(ServerPlayer p){
        var t=JianghuPosts.atAltar(p.serverLevel());
        if(t==null){hitTiger=0;return;}
        if((seenPhase&1<<t.phaseIndex())==0){
            log("CHAPTER tiger phase="+t.phaseIndex()+" hp="+t.getHealth());
            seenPhase|=1<<t.phaseIndex();hitTiger=1;
        }
        if(++hitTiger%8==0){
            t.invulnerableTime=0;
            t.hurt(p.damageSources().playerAttack(p),t.getMaxHealth()*.16f);
        }
    }
    static int point(String key,int...idx){
        try{
            var l=mc.screen.getClass();
            var m=idx.length==0?l.getDeclaredMethod(key):l.getDeclaredMethod(key,int.class);
            m.setAccessible(true);
            return (int)(idx.length==0?m.invoke(mc.screen):m.invoke(mc.screen,idx[0]));
        }catch(ReflectiveOperationException ex){throw new IllegalArgumentException(ex);}
    }
    static void initial(){
        journal(710);row(MAIN);picture(711);
        click("wheel",174,234);
        step("choose school",()->mc.screen instanceof QixiaIdentityScreen,()->{
            ok(mc.screen.mouseClicked(point("cardX",1)+16,point("cardY",1)+16,0),"choose");
        },8);picture(712);
        step("confirm school",()->mc.screen instanceof QixiaIdentityScreen,()->{
            ok(mc.screen.mouseClicked(point("confirmX")+15,point("btnY")+6,0),"confirm");
        },9);
        waitFor("enrolled",()->page.enrolled()&&mc.screen==null);
        s("starter",p->{ok(QixiaPlayerData.identity(p)==QixiaIdentity.LANTU&&p.getInventory().countItem(QixiaItems.WUYI.get())==1,"wrong starter");},4);
        journal(713);row(5);picture(714);
        click("open atlas",295,18);
        waitFor("atlas",()->mc.screen instanceof QixiaAtlasScreen);
        picture(715);
        s("map menu",p->ok(p.containerMenu instanceof QixiaAtlasMenu,"server map absent"),2);
        step("atlas focus",()->mc.screen instanceof QixiaAtlasScreen,()->{
            try{
                var f=QixiaAtlasScreen.class.getDeclaredField("selected");f.setAccessible(true);
                var menu=((QixiaAtlasScreen)mc.screen).getMenu();
                ok(menu.entries().get(f.getInt(mc.screen)).path().equals(BOOK.get(5).site()),"atlas wrong entry");
                mc.screen.onClose();
            }catch(ReflectiveOperationException ex){throw new IllegalArgumentException(ex);}
        },5);
        s("outside gate",p->{
            ok(Journey.active(p)==-1,"unexpected ticket");
            String ans=Journey.act(p,new RoadMail.Intent(ACCEPT,5,page.rev()));
            ok(Journey.active(p)<0&&ans.contains("雾障"),"opened before unlock "+ans);
            p.setInvulnerable(false);p.setGameMode(GameType.CREATIVE);
            log("INTRO wheel map fog verified");
        },6);
    }
    static void saveGame(){
        journal(0);accept(0);depart(0,WAVE);
        waitFor("three bandits",()->enemy==3);s("one kill",p->finishing=1,3);
        waitFor("only one final hit",()->Integer.bitCount(mask)==1&&enemy==2);
        s("logged state",p->{
            ok(page.leg()==0&&page.id()==0,"incorrect partial");
            log("SAVE chapter="+story+" letter="+page.id()+" mask="+mask+" remaining="+enemy);
        },3);picture(800);
    }
    static void resumeGame(){
        waitFor("rehydrated",()->page.id()==0&&Integer.bitCount(mask)==1&&page.phase()==IDLE&&enemy==0);
        s("verify no orphans",p->{
            ok(QixiaPlayerData.objective(p,"S1",0)==1,"chapter hit did not persist");
            log("RELOADED mask="+mask+" enemies="+enemy+" foes credit="+QixiaPlayerData.objective(p,"S1",0));
        },7);
        picture(801);
        depart(0,WAVE);strikeAll(2);
        waitFor("wave2",()->page.leg()==1);depart(0,WAVE);
        waitFor("new 3",()->enemy==3);s("before death",p->finishing=1,3);
        waitFor("2 alive",()->Integer.bitCount(mask)==1&&enemy==2);
        s("death",p->{
            p.getServer().overworld().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY).set(true,p.getServer());
            p.setInvulnerable(false);p.hurt(p.damageSources().genericKill(),Float.MAX_VALUE);
            ok(!p.isAlive(),"kill command failed");
        },25);
        step("respawn",()->mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen,()->mc.player.respawn(),26);
        s("after respawn",p->{
            ok(p.isAlive()&&Journey.active(p)==0&&Journey.leg(p)==1&&Integer.bitCount(mask)==1,"progress lost at death");
            log("RESPAWN mask="+mask+" leg="+Journey.leg(p)+" kills="+QixiaPlayerData.objective(p,"S1",0));
            travel(p,BOOK.get(0).point());
        },25);
        waitFor("back at villa",()->page.near()&&mc.screen==null&&mc.player.onGround());
        depart(0,WAVE);strikeAll(2);turnIn(0,false);
        s("no replay",p->{
            ok(QixiaPlayerData.objective(p,"S1",0)==6&&page.seals()==1,"credits after death");
            log("PERSIST complete kill credits=6 paid once");
            p.setInvulnerable(false);p.setGameMode(GameType.CREATIVE);
        },4);
    }
    static void collection(){
        s("setup exchange",p->{
            ok(QixiaPlayerData.tokenCount(p)==1,"initial slot");
            var no=Journey.act(p,new RoadMail.Intent(REDEEM,0,page.rev()));
            ok(QixiaPlayerData.tokenCount(p)==1&&no.contains("不够"),"failed trade charged "+no);
            p.getInventory().add(new ItemStack(QixiaItems.AMBUSH_RELIC.get(),63));
            p.containerMenu.broadcastChanges();
        },5);
        journal(0);click("ledger",242,18);picture(900);
        int cnt=1;
        for(int i=0;i<21;i++){
            if(i==3)continue;
            int slots=++cnt,n=i;
            click("choose "+n,194+34*(n/3),96+28*(n%3));
            if(i==0||i==10||i==20)picture(910+i);
            click("buy "+n,331,235);
            waitFor("collected "+n,()->Integer.bitCount(page.keepsakes())==slots);
            s("safe trade "+n,p->{
                ok(QixiaPlayerData.tokenCount(p)==slots,"server count");
                var msg=Journey.act(p,new RoadMail.Intent(REDEEM,n,page.rev()));
                ok(msg.contains("已收录"),"not blocked "+msg);
                ok(p.getInventory().countItem(QixiaItems.AMBUSH_RELIC.get())==63-(slots-1)*3,"wrong inventory");
                ok(p.getInventory().countItem(QixiaItems.YULIN_WHISTLE.get())==(slots==21?1:0),"unexpected whistle");
            },2);
        }
        picture(941);
        s("lose flute",p->{
            var inv=p.getInventory();
            ok(QixiaPlayerData.flag(p,QixiaCodex.MOUNT_FLAG)&&QixiaPlayerData.xinyinCount(p)==7,"unlock");
            for(int i=0;i<inv.getContainerSize();i++)if(inv.getItem(i).is(QixiaItems.YULIN_WHISTLE.get()))inv.setItem(i,ItemStack.EMPTY);
            p.inventoryMenu.broadcastFullState();
        },10);
        click("replace flute",329,235);close();
        s("put in hand",p->{
            var inv=p.getInventory();ok(inv.countItem(QixiaItems.YULIN_WHISTLE.get())==1&&
              inv.countItem(QixiaItems.AMBUSH_RELIC.get())==0,"replacement");
            for(int i=0;i<inv.getContainerSize();i++)if(inv.getItem(i).is(QixiaItems.YULIN_WHISTLE.get())){
                var old=inv.getItem(0);inv.setItem(0,inv.getItem(i));inv.setItem(i,old);break;
            }
            inv.selected=0;p.inventoryMenu.broadcastFullState();
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
            log("VAULT 21 collected 20 exchanges + 1 reissue. Retries cost 0. 7 hearts.");
        },9);
        step("real whistle",()->mc.player.getMainHandItem().is(QixiaItems.YULIN_WHISTLE.get())&&mc.player.onGround(),()->{
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.player.setXRot(5);
            mc.gameMode.useItem(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND);
        },15);
        waitFor("mounted",()->mc.player.getVehicle() instanceof com.guoman.dimension.volumes.qixia.mount.QixiaQilinEntity);
        picture(942);
        UUID[] firstMount={null};
        s("dismount",p->{
            firstMount[0]=p.getVehicle().getUUID();p.stopRiding();
            log("DISMOUNT "+firstMount[0]+" grounded="+p.onGround());
        },50);
        step("call again",()->!mc.player.isPassenger()&&mc.player.onGround()&&!mc.player.getCooldowns().isOnCooldown(QixiaItems.YULIN_WHISTLE.get()),()->{
            mc.gameMode.useItem(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND);
        },9);
        s("recall after dismount",p->{
            var animal=p.getVehicle();
            ok(animal!=null,"missing on recall "+p.onGround()+" held="+p.getMainHandItem());
            ok(animal.getUUID().equals(firstMount[0]),"wrong identity "+animal.getUUID());
            log("MOUNT same after recall "+animal.getUUID());
            p.stopRiding();p.setInvulnerable(false);p.setGameMode(GameType.CREATIVE);
        },7);
    }
    static void help(int n,int slot,int photo){
        journal(0);
        if(slot==1){
            step("cannot borrow twice",()->mc.screen instanceof LetterScreen,
                ()->ok(mc.screen.keyPressed(50,0,0),"used key"),3);
            s("server rejects duplicate",p->{
                String result=Journey.act(p,new RoadMail.Intent(DEPART,2,page.rev()));
                ok(!RoadBattle.active(p)&&result.contains("已经出过手"),"used support "+result);
            },4);
        }
        if(slot==2)step("support using keyboard",()->mc.screen instanceof LetterScreen,
            ()->ok(mc.screen.keyPressed(48+n,0,0),"support key"),4);
        else click("choose helper "+n,163+(n-1)*39,141);
        picture(photo);
        click("launch with seal",359,236);
        waitFor("in battle with aid",()->page.phase()==WAVE&&mc.screen==null);
        s("confirm aid",p->{
            ok(ValleyAid.choice(page.aids(),slot)==n,"wrong stance "+page.aids()+" choice="+n);
            if(n==2)ok(foes(p).stream().allMatch(a->a.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)),"not slowed");
            log("AID slot="+slot+" choice="+n+" formation="+enemy+" record="+page.aids());
        },4);
    }
    static volatile boolean wentHome;
    static volatile int oldStones;
    static void home(){
        close();waitFor("ready for duels",()->story==3);
        later();
        waitFor("white cat route",()->!page.letterHome().isEmpty());
        s("return to saved residence",p->{
            var house=mode.contains("island")?new BlockPos(22,63,17):new BlockPos(176,176,173);
            ok(p.gameMode.getGameModeForPlayer()==GameType.SURVIVAL&&page.round()==1&&page.chapter()==8&&!page.returned(),"ending state");
            log("HOME chapter=8 round=1 outro pending. cave="+mode.contains("island")+" amount="+amount(p,true));
            var srv=p.getServer();
            var world=mode.contains("island")?srv.getLevel(net.minecraft.world.level.Level.END):srv.overworld();
            if(!mode.contains("island"))world.setDayTime(4700);
            p.teleportTo(world,house.getX()+.5,house.getY(),house.getZ()-2.5,0,2);wentHome=true;
        },38);
        s("locate survivor",p->{
            var l=p.serverLevel();
            var a=l.getEntitiesOfClass(com.guoman.dimension.volumes.qixia.npc.QixiaElder.class,p.getBoundingBox().inflate(30),
                  e->e.isAlive()&&e.rescued()).stream().findFirst().orElseThrow();
            teacher=a.getId();
            BlockPos spot=PostFooting.find(l,null,a.blockPosition().north(2),2,3);
            ok(spot!=null,"white cat enclosed");
            p.teleportTo(l,spot.getX()+.5,spot.getY(),spot.getZ()+.5,0,6);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,a.getEyePosition());
            int slot=-1;
            for(int z=0;z<9;z++){
                ItemStack it=p.getInventory().getItem(z);
                if(mode.contains("island")?it.is(QixiaItems.SON_NOTE.get()):it.isEmpty()){slot=z;break;}
            }
            if(!mode.contains("island")&&slot<0){
                int empty=p.getInventory().getFreeSlot();
                ok(empty>=0,"no space");
                p.getInventory().setItem(empty,p.getInventory().getItem(8));p.getInventory().setItem(8,ItemStack.EMPTY);slot=8;
            }
            ok(slot>=0,"no hand to return SON_NOTE");
            p.getInventory().selected=slot;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(slot));
            p.inventoryMenu.broadcastFullState();oldStones=amount(p,true);
            ok(p.hasLineOfSight(a)&&p.canInteractWithEntity(a,.25),"white cat too far");
            log("HOME elder="+teacher+" post="+a.position()+" equipped="+p.getMainHandItem());
        },19);
        step("report victory",()->mc.screen==null&&mc.level.getEntity(teacher)!=null,()->{
            shot(mc,610);
            mc.gameMode.interact(mc.player,mc.level.getEntity(teacher),net.minecraft.world.InteractionHand.MAIN_HAND);
        },15);
        waitFor("letter in hand",()->mc.screen instanceof HomewardLetter&&page.returned());picture(611);close();
        s("epilogue payment only once",p->{
            var a=(com.guoman.dimension.volumes.qixia.npc.QixiaElder)p.level().getEntity(teacher);
            ok(a!=null&&page.returned()&&page.letterHome().isEmpty()&&amount(p,true)==oldStones+7,"ending missing");
            if(mode.contains("island"))ok(p.getMainHandItem().is(QixiaItems.BAMBOO.get()),"old reward missing");
            ok(!Journey.returnHome(p,a)&&amount(p,true)==oldStones+7,"repeated payment");
            log("HOME saved letter=true stones="+oldStones+"->"+amount(p,true)+" replay refused");
        },3);
        journal(0);click("keepsakes",239,21);picture(612);click("revisit the letter",186,236);
        waitFor("reread",()->mc.screen instanceof HomewardLetter);picture(613);close();
        s("still paid once",p->{
            ok(amount(p,true)==oldStones+7,"reading gave items");
            p.setInvulnerable(false);p.setGameMode(GameType.CREATIVE);
        },5);
    }
    static String take(ServerPlayer p,int op,int n){
        return Journey.act(p,new RoadMail.Intent(op,n,RoadMail.read(p,-1,"").rev()));
    }
    static float impact(LivingEntity target,net.minecraft.world.damagesource.DamageSource src){
        var e=new net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre(target,
                new net.neoforged.neoforge.common.damagesource.DamageContainer(src,20f));
        ValleyAid.damage(e);return e.getNewDamage();
    }
    private static final boolean FIELD_RUN=mode.startsWith("chordtripfield");
    private static int taps,runner,lastTap,follow=0;
    private static float lowest=100;
    private static boolean rollFilm;
    @SubscribeEvent public static void video(RenderFrameEvent.Post e){
        if(!RUN||!rollFilm||done||mc==null||mc.player==null||!mode.contains("film"))return;
        int stamp=age*3+Math.clamp((int)(mc.getTimer().getGameTimeDeltaPartialTick(false)*3),0,2);
        if(stamp>=num){UnionScrollCapture.capture(mc,stamp);num=stamp+1;}
    }
    static void walk(boolean front,boolean back,boolean side){
        mc.options.keyUp.setDown(front);mc.options.keyDown.setDown(back);
        mc.options.keyLeft.setDown(side);mc.options.keySprint.setDown(front);
    }
    static void unlock(){
        walk(false,false,false);mc.options.keyAttack.setDown(false);follow=0;
    }
    static double range(QixiaFoeEntity e){return e.distanceToSqr(mc.player);}
    static boolean playFight(int wave){
        var p=mc.player;
        ok(p!=null&&p.isAlive(),"defeated. taps="+taps+" remaining="+enemy);
        mc.options.keyAttack.setDown(false);
        if(page.phase()!=WAVE){
            unlock();
            ok(page.leg()>wave,"combat credit missing "+page);
            log("FIELD cleared "+wave+" taps="+taps+" hp="+p.getHealth()+" lowest="+lowest+" clock="+age);
            return true;
        }
        if(mc.screen!=null){unlock();return false;}
        var variant=page.id()==1?QixiaFoeVariant.YING_WEI:QixiaFoeVariant.LOU_LUO;
        var choices=mc.level.getEntitiesOfClass(QixiaFoeEntity.class,p.getBoundingBox().inflate(24),
                x->x.isAlive()&&x.variant()==variant&&p.hasLineOfSight(x));
        var target=choices.stream().min(Comparator.comparingDouble(x->range(x)+(x.getId()==follow?-.7:0))).orElse(null);
        if(++runner%24==0)log("FIELD light "+age+" targets="+choices.size()+" hp="+p.getHealth()+" taps="+taps+
                " closest="+(target==null?"-":target.getHealth()+" @ "+target.distanceTo(p))+" lock="+page.leg());
        if(target==null){unlock();return false;}
        follow=target.getId();
        var aim=target.position().add(0,target.getBbHeight()*.64,0).subtract(p.getEyePosition());
        float yaw=(float)Math.toDegrees(Math.atan2(-aim.x,aim.z));
        float pitch=(float)-Math.toDegrees(Math.atan2(aim.y,Math.max(.4,aim.horizontalDistance())));
        float turn=net.minecraft.util.Mth.wrapDegrees(yaw-p.getYRot());
        p.setYRot(p.getYRot()+net.minecraft.util.Mth.clamp(turn,-26,26));
        p.setXRot(p.getXRot()+net.minecraft.util.Mth.clamp(pitch-p.getXRot(),-14,14));
        double dist=aim.horizontalDistance();
        walk(dist>2.75&&Math.abs(turn)<50,dist<1.8&&Math.abs(turn)<50,dist<2.25&&choices.size()>1&&runner%38<16);
        if(age-lastTap>=11&&p.getAttackStrengthScale(.5f)>.86f&&
                mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult h&&h.getEntity() instanceof QixiaFoeEntity f&&
                f.variant()==variant&&f.isAlive()&&p.hasLineOfSight(f)&&p.distanceTo(f)<3.22){
            KeyMapping.click(mc.options.keyAttack.getKey());mc.options.keyAttack.setDown(true);lastTap=age;taps++;
        }
        return false;
    }
    static void outdoor(){
        s("survival gear",p->{
            p.setInvulnerable(false);p.setHealth(p.getMaxHealth());
            p.removeAllEffects();p.experienceLevel=0;p.experienceProgress=0;p.totalExperience=0;
            p.getServer().overworld().setDayTime(4200);
            p.getServer().overworld().setWeatherParameters(24000,0,false,false);
            for(int i=0;i<36;i++){
                var item=p.getInventory().getItem(i);
                if(item.is(QixiaItems.raiment(QixiaIdentity.LANTU).get()))p.setItemSlot(EquipmentSlot.CHEST,p.getInventory().removeItem(i,1));
                if(item.is(QixiaItems.sword(QixiaIdentity.LANTU).get()))p.getInventory().selected=i;
            }
            ok(!p.getAbilities().invulnerable&&p.getMainHandItem().is(QixiaItems.sword(QixiaIdentity.LANTU).get()),"gear missing");
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(p.getInventory().selected));
            p.inventoryMenu.broadcastFullState();lowest=p.getHealth();
            log("FIELD start "+p.getMainHandItem()+" coat="+p.getItemBySlot(EquipmentSlot.CHEST)+" hp="+p.getHealth()+" invulnerable="+p.isInvulnerable()+" difficulty="+p.level().getDifficulty());
        },100);
        step("camera",()->mc.screen==null,()->{
            mc.player.setYRot(180);mc.player.setXRot(6);rollFilm=true;log("FIELD village "+age);
        },22);
        journal(1);row(0);picture(100);
        step("hold 1",()->true,()->log("FIELD ticket "+age),34);
        click("accept",353,235);waitFor("active",()->page.id()==0);close();
        for(int i=0;i<2;i++){
            int wave=i;depart(0,WAVE);
            step("clear "+i,()->playFight(wave),()->log("FIELD finish "+age),21);
        }
        turnIn(0,true);
        step("count",()->true,()->log("FIELD sealed "+age),32);
        close();
        s("check unassisted",p->{
            ok(!p.isInvulnerable()&&p.isAlive()&&page.seals()==1&&win==0&&p.experienceLevel>=1&&
                QixiaPlayerData.objective(p,"S1",0)==6&&QixiaQi.max(p)==awake+3,"first letter");
            log("FIELD natural 6/6 seal=1 hp="+p.getHealth()+" min="+lowest+" exp="+p.experienceLevel+" xpBefore="+beforeLevel+
                " clicks="+taps+" scriptedKills="+win+" cap="+QixiaQi.max(p));
        },24);
        if(!roadLesson())stopFilm();
    }
    static void stopFilm(){
        step("stop film",()->true,()->{
            unlock();rollFilm=false;if(mode.contains("film"))ok(UnionScrollCapture.finish(),"film close");
        },3);
    }
    private static void awaitResident(QixiaIdentity id){
        // Actual world construction and actor tracking run on different clocks.
        // Keep out of the spawn cell and wait for the client to see the real resident.
        waitFor("wait for "+id.id(),()->!mc.level.getEntitiesOfClass(
                com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity.class,
                mc.player.getBoundingBox().inflate(130),a->a.isAlive()&&a.identity()==id).isEmpty());
    }
    private static boolean roadLesson(){return FIELD_RUN&&mode.contains("link");}
    private static volatile int xpOnArrival,stoneSkill,guardsHit;
    private static volatile boolean started,finishedCast;
    private static final Set<UUID> targets=new HashSet<>();
    private static void observeLesson(ServerPlayer p,List<QixiaFoeEntity> enemies){
        if(page.id()!=1||started&&finishedCast)return;
        if(EpicArts.casting(p))started=true;
        else if(started)finishedCast=true;
        if(!started)return;
        for(var enemy:enemies)if(enemy.variant()==QixiaFoeVariant.YING_WEI&&enemy.getHealth()<enemy.getMaxHealth()){
            if(targets.add(enemy.getUUID())){
                guardsHit++;
                log("LINK skill hit hp="+enemy.getHealth()+"/"+enemy.getMaxHealth()+" qi="+QixiaQi.get(p));
            }
        }
    }
    private static void useSlot(ServerPlayer p,net.minecraft.world.item.Item what){
        int at=-1;var inv=p.getInventory();
        for(int i=0;i<36;i++)if(inv.getItem(i).is(what)){at=i;break;}
        ok(at>=0,"missing "+what);
        if(at>=9){
            var temp=inv.getItem(8);inv.setItem(8,inv.getItem(at));inv.setItem(at,temp);at=8;
        }
        inv.selected=at;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(at));
        p.inventoryMenu.broadcastFullState();
    }
    private static void roadPress(String desc,int x,int y,int to){
        step(desc,()->mc.screen instanceof SealScreen,()->{
            UnionWuyiProof.press(mc,x,y,to);
            ok(UnionWuyiProof.reason.isBlank(),UnionWuyiProof.reason);
        },7);
    }
    private static void face(Entity e){
        var p=mc.player;
        var look=e.position().add(0,e.getBbHeight()*.65,0).subtract(p.getEyePosition());
        p.setYRot((float)Math.toDegrees(Math.atan2(-look.x,look.z)));
        p.setXRot((float)-Math.toDegrees(Math.atan2(look.y,Math.max(.001,look.horizontalDistance()))));
    }
    static void fieldLesson(){
        greet();
        waitFor("first chapter and meeting",()->story>=1);
        s("palace visit",p->{
            log("LINK met after letter chapter="+story+" stones="+amount(p,true)+" level="+p.experienceLevel);
            travel(p,BOOK.get(1).point());
        },65);
        s("look for teacher",p->{
            var spot=QixiaDimension.debugStand(p.serverLevel(),JianghuRoster.hero(QixiaIdentity.LANTU).guess().south(7));
            p.teleportTo(spot.getX()+.5,spot.getY(),spot.getZ()+.5);
            useSlot(p,QixiaItems.WUYI.get());
            JianghuPosts.refresh(p.serverLevel());
        },39);
        awaitResident(QixiaIdentity.LANTU);
        s("find resident Lantu",p->{
            var l=p.serverLevel();
            var heroes=l.getEntitiesOfClass(com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity.class,p.getBoundingBox().inflate(144),
                    a->a.isAlive()&&a.identity()==QixiaIdentity.LANTU);
            ok(!heroes.isEmpty(),"no mentor at palace");
            var a=heroes.getFirst();teacher=a.getId();
            var spot=PostFooting.find(l,null,a.blockPosition().south(2),1,3);
            if(spot==null)spot=PostFooting.find(l,null,a.blockPosition().east(2),1,3);
            ok(spot!=null,"no approach");
            p.teleportTo(l,spot.getX()+.5,spot.getY(),spot.getZ()+.5,180,6);
            xpOnArrival=p.experienceLevel;
            log("LINK at palace teacher @ "+a.position()+" student "+p.position()+" story="+story+
                    " level="+xpOnArrival+" valid="+Mentors.available(p,a)+" item="+p.getMainHandItem());
        },10);
        step("face teacher",()->mc.level.getEntity(teacher)!=null,()->face(mc.level.getEntity(teacher)),2);
        step("present token",()->mc.screen==null&&Manual.token(mc.player.getMainHandItem()),()->{
            var npc=mc.level.getEntity(teacher);
            mc.gameMode.interactAt(mc.player,npc,new net.minecraft.world.phys.EntityHitResult(npc,npc.getEyePosition()),
                    net.minecraft.world.InteractionHand.MAIN_HAND);
        },9);
        picture(851);
        step("hold teacher",()->true,()->{},15);
        roadPress("learn ice",330,182,-1);
        roadPress("drag ice to slot one",36,73,0);
        roadPress("wear token",363,18,-1);
        picture(852);step("hold token slot",()->true,()->{},14);close();
        s("linked technique",p->{
            var a=Manual.current(p);
            log("LINK lesson slot 1="+(a==null?"none":a.id())+" worn="+Manual.worn(p)+" xp="+p.experienceLevel);
            ok(a==Art.get("lantu_core")&&Manual.active(p,a.id())&&Manual.worn(p),"skill not equipped");
            ok(xpOnArrival==p.experienceLevel,"free starter");
            useSlot(p,QixiaItems.WUDAO_STONE.get());stoneSkill=QixiaProficiency.get(p,"lantu");
        },7);
        step("crouch with reward",()->mc.player.getMainHandItem().is(QixiaItems.WUDAO_STONE.get()),
                ()->mc.options.keyShift.setDown(true),6);
        step("spend reward",()->mc.player.isShiftKeyDown(),
                ()->mc.gameMode.useItem(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND),6);
        step("rise",()->true,()->mc.options.keyShift.setDown(false),5);
        s("check earned proficiency",p->{
            int after=QixiaProficiency.get(p,"lantu");
            log("LINK stone used="+(amount(p,true)==beforeItems)+" proficiency="+stoneSkill+"->"+after);
            ok(after==stoneSkill+5&&amount(p,true)==beforeItems,"stone not applied");
            useSlot(p,QixiaItems.sword(QixiaIdentity.LANTU).get());
            travel(p,BOOK.get(1).point());
        },28);
        journal(0);accept(1);depart(1,WAVE);
        step("aim ice",()->mc.screen==null&&enemy==2&&mc.player.getMainHandItem().is(QixiaItems.sword(QixiaIdentity.LANTU).get())&&
                !mc.level.getEntitiesOfClass(QixiaFoeEntity.class,mc.player.getBoundingBox().inflate(18),
                        x->x.variant()==QixiaFoeVariant.YING_WEI).isEmpty(),()->{
            var aim=mc.level.getEntitiesOfClass(QixiaFoeEntity.class,mc.player.getBoundingBox().inflate(18),
                    x->x.variant()==QixiaFoeVariant.YING_WEI).getFirst();
            face(aim);
            QixiaKeybinds.SKILL_MAIN.setDown(true);
        },20);
        step("let go",()->true,()->QixiaKeybinds.SKILL_MAIN.setDown(false),8);
        picture(853);
        waitFor("ice cast",()->started);
        waitFor("hit before any sword attack",()->guardsHit>0);
        picture(854);
        waitFor("cast ended",()->finishedCast);
        for(int i=0;i<2;i++){
            int wave=i;
            if(i>0)depart(1,WAVE);
            step("clear guards "+i,()->playFight(wave),()->log("LINK clear "+wave+" hp="+mc.player.getHealth()),12);
        }
        turnIn(1,false);step("hold second seal",()->true,()->{},35);close();
        s("check use and resupply",p->{
            log("LINK finish cast="+started+" hit="+guardsHit+" hp="+p.getHealth()+" lowest="+lowest+
                    " chapter="+QixiaPlayerData.chapterIndex(p)+" seals="+page.seals()+" qiCap="+QixiaQi.max(p)+" pills="+amount(p,false)+" scriptedKills="+win);
            ok(p.isAlive()&&!p.isInvulnerable()&&win==0&&page.seals()==3&&QixiaQi.max(p)==awake+6,"second result");
        },16);
        stopFilm();
    }
    static void stress(){
        s("travel to fresh inn",p->{
            QixiaPlayerData.setChapter(p,3);travel(p,BOOK.get(2).point());
        },19);
        waitFor("inn landing",()->mc.player.onGround());
        journal(0);row(2);click("investigate",371,236);waitFor("sealed",()->page.id()==2);close();
        depart(2,MARK);marker(true);
        s("snapshot",p->log("INN grounded="+p.onGround()+" at "+p.position()+" under "+p.level().getBlockState(p.blockPosition().below())),22);
        depart(2,WAVE);strikeAll(3);
        s("move to valley",p->{
            ok(page.phase()==REWARD,"inn broken");
            take(p,STUDY,0);
            p.getPersistentData().getCompound(Journey.KEY).putInt("seals",127);
            travel(p,BOOK.get(7).point());
            String answer=take(p,ACCEPT,7);
            ok(Journey.active(p)==7,"failed: "+answer);
        },114);
        waitFor("landed",()->mc.player.onGround()&&page.near()&&page.leg()==0);
        s("full and invalid guards",p->{
            QixiaQi.fill(p);
            for(int i:new int[]{6,7,-1,8,180}){
                take(p,DEPART,i);
                ok(!RoadBattle.active(p)&&RoadMail.read(p,-1,"").aids()==0,"refusal "+i);
            }
        },4);
        for(int k=1;k<=7;k++){
            int n=k;
            s("aid "+n,p->{
                var d=p.getPersistentData().getCompound(Journey.KEY);
                // A new test round for each choice.
                d.remove("valley_aid");d.putInt("leg",n==3?1:0);
                if(n==6)p.setHealth(10f);
                if(n==7)QixiaQi.set(p,15);
                String answer=take(p,DEPART,n);
                var cp=RoadMail.read(p,-1,"");
                ok(RoadBattle.active(p)&&ValleyAid.choice(cp.aids(),cp.leg())==n,"missing "+n+" "+answer);
                var mobs=foes(p);
                var foe=mobs.getFirst();
                if(n==1)ok(Math.abs(impact(foe,p.damageSources().playerAttack(p))-23)<.01,"15% attack");
                if(n==2)ok(mobs.stream().allMatch(m->m.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)),"slow");
                if(n==3){
                    for(var a:mobs){
                        float actual=impact(p,a.damageSources().mobAttack(a));
                        ok(Math.abs(actual-(a.variant()==QixiaFoeVariant.GONG_SHOU?10:20))<.01,"archer guard");
                    }
                }
                if(n==4)ok(Math.abs(impact(p,foe.damageSources().mobAttack(foe))-17)<.01,"15% guard");
                if(n==5)ok(p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED)&&p.hasEffect(net.minecraft.world.effect.MobEffects.JUMP),"speed");
                if(n==6)ok(Math.abs(p.getHealth()-16)<.01,"healing "+p.getHealth());
                if(n==7)ok(QixiaQi.get(p)==60,"qi "+QixiaQi.get(p));
                take(p,QUIT,0);
                ok(!RoadBattle.active(p)&&foes(p).isEmpty(),"no residue");
                take(p,ACCEPT,7);d.putInt("leg",cp.leg());
                take(p,DEPART,n);
                ok(!RoadBattle.active(p),"reuse "+n);
                take(p,DEPART,0);
                ok(RoadBattle.active(p)&&RoadMail.read(p,-1,"").aids()==cp.aids(),"no resume");
                if(n==6)ok(Math.abs(p.getHealth()-16)<.01,"healing twice");
                if(n==7)ok(QixiaQi.get(p)==60,"qi twice");
                take(p,QUIT,0);take(p,ACCEPT,7);
                log("AID Verified "+n+" lock, resume & clear");
            },14);
        }
        s("cleanup",p->{take(p,QUIT,0);p.setInvulnerable(false);p.setGameMode(GameType.CREATIVE);},6);
    }
    static void sequence(){
        step("inventory",()->mc.screen==null,()->mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)),6);
        picture(10);
        step("shortcut",()->mc.screen!=null,()->{
            var w=com.guoman.dimension.client.wuyi.ManualClient.window(mc.screen);
            ok(w!=null,"missing inventory side panel");
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new ScreenEvent.MouseButtonPressed.Pre(mc.screen,w.x()+19,w.y()-13,0));
        },7);
        waitFor("shortcut open",()->mc.screen instanceof LetterScreen);picture(11);close();
        journal(1);
        row(FINALE);picture(2);
        s("early blocked",p->{
            String blocked=Journey.act(p,new RoadMail.Intent(ACCEPT,3,page.rev()));
            ok(Journey.active(p)<0&&blocked.contains("雾障"),"locked region accepted "+blocked);
            var msg=Journey.act(p,new RoadMail.Intent(ACCEPT,7,page.rev()));
            ok(Journey.active(p)<0&&msg.contains("七道信印"),"unearned final "+msg);
        },2);
        row(MAIN);click("pin",176,235);waitFor("pinned",()->page.pinned());picture(3);close();picture(4);
        journal(0);accept(0);
        depart(0,WAVE);waitFor("first 3",()->enemy==3);picture(400);
        s("outsider",p->strike(p,foes(p).getFirst(),false),6);
        waitFor("outsider did not count",()->enemy==2&&mask==0);
        strikeAll(2);waitFor("retain slots",()->Integer.bitCount(mask)==2&&page.leg()==0);
        depart(0,WAVE);strikeAll(1);depart(0,WAVE);strikeAll(3);turnIn(0,true);
        close();greet();
        waitFor("chapter gate cleared",()->story==1);
        s("return village",p->travel(p,BOOK.get(0).point()),18);
        journal(0);
        accept(1);depart(1,WAVE);strikeAll(2);depart(1,WAVE);strikeAll(3);turnIn(1,false);
        accept(2);depart(2,MARK);picture(402);marker(true);waitFor("found scouts",()->page.leg()==1);
        depart(2,WAVE);strikeAll(3);turnIn(2,true);
        accept(3);depart(3,MARK);marker(true);waitFor("found wine",()->page.leg()==1);depart(3,WAVE);strikeAll(3);
        depart(3,MARK);marker(false);turnIn(3,false);
        accept(4);depart(4,MARK);picture(404);
        for(int n=0;n<3;n++){
            int k=n;waitFor("follow "+k,()->page.leg()==k);marker(false);
        }
        turnIn(4,true);
        accept(5);depart(5,MARK);picture(405);
        for(int n=0;n<3;n++){int k=n;waitFor("collect "+k,()->page.leg()==k);marker(true);}
        turnIn(5,false);
        accept(6);depart(6,MUSIC);music(true);turnIn(6,true);
        accept(7);help(2,0,431);picture(407);strikeAll(5);
        help(3,1,432);strikeAll(4);help(1,2,433);picture(417);strikeAll(1);turnIn(7,true);
        waitFor("new round",()->page.seals()==0&&page.first()==255&&page.round()==1&&page.aids()==0);
        accept(5);depart(5,MARK);
        for(int n=0;n<3;n++){int k=n;waitFor("recollect "+k,()->page.leg()==k);marker(true);}
        turnIn(5,false);picture(510);
        s("final check",p->{
            ok(expectedCap==26&&page.seals()==32&&page.first()==255&&page.round()==1,"no second gain");
            log("JOURNEY REMATCH first="+page.first()+" seals="+page.seals()+" new round="+page.round()+" increase="+expectedCap+" campaign="+story+" #foes="+win);
            if(!mode.contains("home")){p.setInvulnerable(false);p.setGameMode(GameType.CREATIVE);}
        },6);
        if(mode.contains("home"))home();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void client(ClientTickEvent.Post e){
        if(!RUN)return;
        mc=Minecraft.getInstance();
        if(done){if(rollFilm&&FIELD_RUN){rollFilm=false;unlock();if(mode.contains("film"))UnionScrollCapture.finish();}if(++after>6)mc.stop();return;}
        if(++age>11200){end(mc,false,"hard timeout");return;}
        if(!fail.isBlank()){end(mc,false,"server "+fail);return;}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null||srv<22||page==null||(!mode.contains("intro")&&!mode.contains("load")&&!wentHome&&!mc.level.dimension().equals(QixiaDimension.DIMENSION)))return;
        if(first){
            first=false;
            new java.io.File(mc.gameDirectory,"screenshots").mkdirs();
            mc.options.hideGui=false;mc.options.pauseOnLostFocus=false;mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.setScreen(null);
            if(FIELD_RUN){outdoor();if(roadLesson())fieldLesson();}else if(mode.contains("stress"))stress();else if(mode.contains("vault"))collection();else if(mode.contains("intro"))initial();else if(mode.contains("story"))storySteps();
            else if(mode.contains("save"))saveGame();else if(mode.contains("load"))resumeGame();else sequence();
            cool=9;
        }
        if(todo!=null||cool-->0)return;
        if(pos>=steps.size()){end(mc,true,"all "+pos+" checkpoints");return;}
        var a=steps.get(pos);
        try{
            if(a.name.equals("release")&&page.phase()==MARK)mc.options.keyShift.setDown(true);
            if(!a.ready.getAsBoolean()){
                if(stall==19&&mc.screen instanceof LetterScreen){
                    shot(mc,997);
                    try{
                        var f=LetterScreen.class.getDeclaredField("message");f.setAccessible(true);
                        var msg=""+f.get(mc.screen);
                        log("blocked at "+pos+" msg "+msg.codePoints().mapToObj(Integer::toHexString).toList()+" flying="+mc.player.getAbilities().flying+" ground="+mc.player.onGround());
                    }catch(ReflectiveOperationException ex){log(ex.toString());}
                }
                if(++stall>(FIELD_RUN?1000:mode.contains("story")?370:245)){
                    shot(mc,999);
                    end(mc,false,"timeout "+a.name+" p="+page+" screen="+mc.screen+" enemies="+enemy+" pos="+mc.player.position()+" held="+mask);
                }
                return;
            }
            log("TRIP "+(FIELD_RUN?"film="+age+" ":"")+pos+" "+a.name+" srv="+srv+" state="+page.id()+"."+page.leg()+"."+page.phase()+" live="+enemy);
            a.action.run();cool=a.pause;pos++;stall=0;
        }catch(Throwable t){
            t.printStackTrace();shot(mc,998);end(mc,false,"client "+a.name+" p="+page+" err="+t);
        }
    }
}
