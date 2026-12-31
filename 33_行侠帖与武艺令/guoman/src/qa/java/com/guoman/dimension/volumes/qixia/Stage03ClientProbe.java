package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.client.JournalClient;
import com.guoman.dimension.client.JournalScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.io.File;

@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class Stage03ClientProbe {
    private static int elapsed,clock,step,stable,prevShot;
    private static java.util.concurrent.CompletableFuture<Void> writer=java.util.concurrent.CompletableFuture.completedFuture(null);
    static boolean rendered;
    static volatile boolean ready,finishedTalk;
    private static boolean heard,localCut;
    // Only the integrated, disposable preview. Restore the selected stack before relogging.
    private static net.minecraft.world.item.ItemStack original;
    private static void swap(Minecraft mc,int stage){
        var server=mc.getSingleplayerServer();
        if(server==null)throw new AssertionError("integrated preview only");
        var id=mc.player.getUUID();
        server.execute(()->{
            var p=server.getPlayerList().getPlayer(id);
            if(stage==0)original=p.getMainHandItem().copy();
            var item=switch(stage){
                case 0 -> new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);
                case 1 -> new net.minecraft.world.item.ItemStack(QixiaItems.BAMBOO.get());
                case 2 -> new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
                case 4 -> new net.minecraft.world.item.ItemStack(QixiaItems.sword(QixiaIdentity.LANTU).get());
                default -> original;
            };
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,item);
            p.inventoryMenu.broadcastChanges();
        });
    }
    private static final java.util.Map<String,Integer> cues=new java.util.concurrent.ConcurrentHashMap<>();
    @SubscribeEvent public static void audio(net.neoforged.neoforge.client.event.sound.PlaySoundEvent e) {
        if(e.getSound()!=null && "guoman".equals(e.getSound().getLocation().getNamespace()))
            cues.merge(e.getSound().getLocation().getPath(),1,Integer::sum);
    }
    private static boolean large=Boolean.getBoolean("guoman.qaLarge");
    private static void snap(Minecraft mc,String file) throws Exception {
        try (var shot=Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            shot.writeToFile(new File(mc.gameDirectory,(large?"large-":"wide-")+file+".png"));
        }
        System.out.println("QA06-PASS screenshot-"+file+" "+mc.getWindow().getWidth()+"x"+mc.getWindow().getHeight()+
                " gui="+mc.getWindow().getGuiScale()+" area="+mc.getWindow().getGuiScaledWidth()+"x"+mc.getWindow().getGuiScaledHeight());
    }
    private static void require(boolean v,String label){
        if(!v)throw new AssertionError(label);
        System.out.println("QA06-PASS "+label);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        try {
            if(++elapsed>("1".equals(System.getenv("GUOMAN_WATCH15"))?42000:18000)){throw new AssertionError("timeout "+step+" "+mc.screen);}
            if(!Boolean.getBoolean("guoman.qaPreview")){
                if(mc.screen instanceof TitleScreen && mc.getOverlay()==null){
                    System.out.println("QA06-END OK");mc.stop();
                }
                return;
            }
            // Only for the disposable QA world, never included in the normal build.
            if(mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen warning
                    && warning.getTitle().getString().contains("实验性")
                    && new File(mc.gameDirectory,"qa_stage06/level.dat").isFile()
                    && new File(mc.gameDirectory,"saves/preview/level.dat").isFile()) {
                for(var child:warning.children()) if(child instanceof net.minecraft.client.gui.components.Button btn
                        && btn.getMessage().getString().contains("创建备份") && btn.active){
                    btn.onPress();System.out.println("QA06-PASS disposable-backup");return;
                }
            }
            if(Stage19VisualProbe.ENABLED){
                Stage19VisualProbe.client(mc);
                return;
            }
            if(step==10 && rendered) {
                mc.setScreen(null);
                clock=0;
                step=11;
                return;
            }
            if(step==13){
                if(!Stage13ProjectionField.sample(mc))return;
                step=15;
            }
            if(step==15){
                if(!Stage13AirField.sample(mc))return;
                step=16;
            }
            if(step==16){
                if(!Stage13QinField.sample(mc))return;
                step=131;
            }
            if(step==131){
                if(!Stage14BladeField.sample(mc))return;
                step=132;
            }
            if(step==132){
                if(!Stage14AlliesField.sample(mc))return;
                step=133;
            }
            if(step==133){
                if(!Stage14SongField.sample(mc))return;
                step=134;
            }
            if(step==134){
                if(!Stage14JadeField.sample(mc))return;
                step=150;
            }
            if(step==150){
                if(!Stage15ReverseField.sample(mc))return;
                step=135;
            }
            if(step==135){
                if(!Stage14GlideField.sample(mc))return;
                step=136;
            }
            if(step==136){
                if(!Stage14CourtField.sample(mc))return;
                step=160;
            }
            if(step==160){
                if(!Stage16LandField.sample(mc))return;
                step=161;
            }
            if(step==161){
                if(!Stage16ArmoryField.sample(mc))return;
                step=162;
            }
            if(step==162){
                if(!Stage16DressField.sample(mc))return;
                step=163;
            }
            if(step==163){
                if(!Stage16DisplayField.sample(mc))return;
                step=164;
            }
            if(step==164){
                if(!Stage16WatchField.sample(mc))return;
                step=17;
            }
            if(step==17){
                if(!Stage12Field.sample(mc))return;
                step=14;
            }
            if(step==11) {
                ++clock;
                if(!large && mc.level!=null && mc.player!=null){
                    if(clock==1){
                      // Slow only the disposable world to sample short swings even during chunk rebuilds.
                      var host=mc.getSingleplayerServer();
                      host.execute(()->{Stage11Field.perch(host,true);host.tickRateManager().setTickRate(6);});
                  }
                  if(clock==6){mc.player.setXRot(-68);mc.options.hideGui=true;}
                    if(clock>=18 && clock<117){
                        int sub=(clock-18)%33,idx=(clock-18)/33;
                        String art=new String[]{"changhong.yizhaosanshi","bingpo.tiannvsanhua","yuhua.dayufenfei"}[idx];
                        if(sub==0){
                            var eye=mc.gameRenderer.getMainCamera().getPosition();
                            var dir=mc.player.getLookAngle();
                            var side=new net.minecraft.world.phys.Vec3(-dir.z,0,dir.x).normalize();
                            var center=eye.add(dir.scale(5.4));
                            var from=center.add(side.scale(-3.25)).add(0,-.48,0);
                            var to=center.add(side.scale(3.0)).add(0,.28,0);
                            com.guoman.dimension.client.fx.InkTrail.burst(mc.level,art,from,to);
                        }
                        if(sub==2 || sub==4 || sub==6)snap(mc,"fx-"+idx+"-"+sub);
                    }
                    if(clock==119){mc.player.setYRot(0);mc.player.setXRot(-28);Stage10Field.request=true;}
                    if(clock>=120 && clock<206){
                        int frame=Stage10Field.sample();
                        if(frame>=0)snap(mc,"live10-"+frame);
                    }
                    if(clock==206){
                        require(Stage10Field.cuts && Stage10Field.hit,"wire-real-swing-and-clash");
                        mc.options.hideGui=false;mc.player.setXRot(-14);
                    swap(mc,0);
                  }
                  if(clock==222)swap(mc,1);
                  if(clock>=223 && clock<=235)snap(mc,"hand10-"+(clock-223));
                  if(clock==240){
                      require(mc.player.getMainHandItem().is(QixiaItems.BAMBOO.get()),"bamboo-equipped");
                      mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                  }
                  if(clock>=241 && clock<=252){
                      localCut|=com.guoman.dimension.client.fx.BladeLight.active(mc.player.getId(),
                          com.guoman.dimension.volumes.qixia.fx.BladeSignal.CUT);
                      snap(mc,"sword10-"+(clock-241));
                  }
                  if(clock==254)swap(mc,2);
                  if(clock>=255 && clock<=266)snap(mc,"vanilla10-"+(clock-255));
                  if(clock==270){
                      require(mc.player.getMainHandItem().is(net.minecraft.world.item.Items.IRON_SWORD),"vanilla-equipped");
                      swap(mc,3);mc.player.setXRot(0);
                  }
                  if(clock==282){
                      var host=mc.getSingleplayerServer();
                      host.execute(()->host.tickRateManager().setTickRate(9));
                      require(localCut,"bamboo-swing-received");
                      mc.player.setYRot(0);mc.player.setXRot(-44);
                      mc.options.hideGui=true;
                      swap(mc,4);
                  }
                  if(clock==292)Stage11Field.request=true;
                  if(clock>292){
                      if(Stage11Field.index==9)mc.options.hideGui=false;
                      String shot=Stage11Field.sample(mc);
                      if(shot!=null)snap(mc,shot);
                      if(Stage11Field.request && clock<750)return;
                      if(clock<302)return;
                      var host=mc.getSingleplayerServer();
                      host.execute(()->{Stage11Field.perch(host,false);host.tickRateManager().setTickRate(20);});
                      swap(mc,3);mc.options.hideGui=false;mc.player.setXRot(0);
                      require(Stage11Field.poseMask==1023 && Stage11Field.lightMask==1023,
                              "form11-world-focus-release-"+Stage11Field.poseMask+"-"+Stage11Field.lightMask);
                  }
                }
                if(clock<(large?30:302))return;
                if(!large){step=13;return;}
            }
            if(step==14&&!large){
                step=141;
                var server=mc.getSingleplayerServer();
                server.execute(()->Stage03TripProbe.suspend(server));
                return;
            }
            if(step==141&&!Stage03TripProbe.checkpoint)return;
            if(step==14||step==11||step==141){
                mc.level.disconnect();
                mc.disconnect();
                mc.setScreen(new TitleScreen());
                System.out.println("QA06-PASS return-title");
                System.out.println("QA06-END OK");
                mc.stop();
                step=12;
                return;
            }
            if(mc.player==null || mc.level==null || mc.getOverlay()!=null || mc.player.tickCount<6)return;
            if (mc.level.dimension().equals(QixiaDimension.DIMENSION) && mc.screen==null)ready=true;
            if(!heard && com.guoman.dimension.client.RiverMusic.playing()){
                heard=true;System.out.println("QA06-PASS music-active");
            }
            if(step==0 && large && Stage03TripProbe.done && mc.screen==null && JournalClient.snapshot()!=null) {
                require(JournalClient.snapshot().known(0),"reopen-learned");
                JournalClient.open();step=2;clock=0;return;
            }
            if(step==1 && finishedTalk && Stage03TripProbe.done && mc.screen==null && !mc.level.dimension().equals(QixiaDimension.DIMENSION)){
                if(++stable<19)return;
                JournalClient.open();step=2;clock=0;return;
            }
            if(step==9 && mc.screen==null){
                if(++clock<12)return;
                snap(mc,"hud");
                for (String snd:new String[]{"portal.cross","npc.greet","music.explore","ui.page","action.contact"})
                    require(com.guoman.dimension.client.RiverMusic.available(snd),"sound-"+snd);
                require(!com.guoman.dimension.client.RiverMusic.playing(),"music-left-dimension");
                System.out.println("QA06-AUDIO "+cues);
                if(!large) {
                    require(heard && cues.getOrDefault("music.explore",0)==1,"music-start-once");
                    require(cues.getOrDefault("action.contact",0)==1,"network-contact-once");
                    require(cues.getOrDefault("npc.greet",0)==1 && cues.getOrDefault("portal.cross",0)==1 &&
                            cues.getOrDefault("ui.page",0)>0,"greet-portal-page");
                }
                // Detached empty collection. No existing save, rewards or pins are changed by the locked previews.
                mc.setScreen(new com.guoman.dimension.client.bestiary.FieldGuideScreen(
                        com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryMenu.demo(),mc.player.getInventory(),
                        net.minecraft.network.chat.Component.literal("七侠全录")));
                step=110;clock=0;return;
            }
            if(step>=110 && step<=120 && mc.screen instanceof com.guoman.dimension.client.bestiary.FieldGuideScreen guide){
                if(++clock<9)return;
                clock=0;
                float z=Math.min(1.45f,Math.min((guide.width-6f)/448,(guide.height-4f)/286));
                java.util.function.BiConsumer<Integer,Integer> click=(x,y)->guide.mouseClicked((guide.width-448*z)/2+x*z,(guide.height-286*z)/2+y*z,0);
                switch(step){
                    case 110->{snap(mc,"collection13-locked");click.accept(49,94);}
                    case 111->{snap(mc,"collection13-actor");click.accept(42,32);}
                    case 112->click.accept(360,55);
                    case 113->{snap(mc,"collection13-items");click.accept(49,94);}
                    case 114->{snap(mc,"collection13-object");click.accept(42,32);}
                    case 115->{
                        click.accept(265,31);
                        for(char k:"qixia_".toCharArray())guide.charTyped(k,0);
                        guide.keyPressed(257,0,0);
                    }
                    case 116->{snap(mc,"collection13-hidden-search");mc.setScreen(null);step=121;return;}
                    case 117->{
                        click.accept(265,31);
                        for(char k:"qixia_dada_qin".toCharArray())guide.charTyped(k,0);
                        guide.keyPressed(257,0,0);
                    }
                    case 118->click.accept(49,94);
                    case 119->{snap(mc,"collection13-qin");click.accept(42,32);}
                    case 120->{click.accept(355,30);step=20;return;}
                }
                step++;return;
            }
            if(step==121 && mc.screen==null){
                var server=mc.getSingleplayerServer();
                server.execute(()->{
                    var player=server.getPlayerList().getPlayers().getFirst();
                    if(large && !player.getPersistentData().getBoolean("qixia:pin:qixia_hero_lantu"))
                        throw new AssertionError("pin missing after reload");
                    if(large)System.out.println("QA06-PASS pin-reopened");
                    QixiaPlayerData.setFlag(player,QixiaSwordFlight.LEARNED_KEY,true);
                    for(var entry:com.guoman.dimension.volumes.qixia.bestiary.FieldIndex.all())
                        if(!entry.id().equals("minecraft:warden")) com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryCatalog.unlock(player,entry);
                    com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryMenu.open(player);
                });
                step=117;clock=0;return;
            }
            if(step>=20 && step<=30 && mc.screen instanceof com.guoman.dimension.client.bestiary.FieldGuideScreen guide) {
                if(++clock<12)return;
                clock=0;
                float z=Math.min(1.45f,Math.min((guide.width-6f)/448,(guide.height-4f)/286));
                java.util.function.BiConsumer<Integer,Integer> click=(x,y)->guide.mouseClicked((guide.width-448*z)/2+x*z,(guide.height-286*z)/2+y*z,0);
                switch(step) {
                    case 20->{snap(mc,"directory");click.accept(154,100);}
                    case 21->{snap(mc,"blue");click.accept(182,32);click.accept(42,32);}
                    case 22->{click.accept(266,32);for(char k:"cow".toCharArray())guide.charTyped(k,0);guide.keyPressed(257,0,0);}
                    case 23->{snap(mc,"search");click.accept(52,94);}
                    case 24->{click.accept(326,33);}
                    case 25->{snap(mc,"drops");click.accept(290,30);}
                    case 26->{snap(mc,"habitats");click.accept(42,30);}
                    case 27->{click.accept(355,30);click.accept(305,54);}
                    case 28->{snap(mc,"cult");click.accept(265,174);}
                    case 29->{snap(mc,"foe");click.accept(42,32);}
                    case 30->{
                        click.accept(355,30);click.accept(249,54);click.accept(266,32);
                        for(char k:"iron_golem".toCharArray())guide.charTyped(k,0);guide.keyPressed(257,0,0);
                        step=70;return;
                    }
                }
                step++;return;
            }
            if(step>=70 && step<77 && mc.screen instanceof com.guoman.dimension.client.bestiary.FieldGuideScreen guide){
                if(++clock<9)return;
                clock=0;
                float z=Math.min(1.45f,Math.min((guide.width-6f)/448,(guide.height-4f)/286));
                java.util.function.BiConsumer<Integer,Integer> click=(x,y)->guide.mouseClicked((guide.width-448*z)/2+x*z,(guide.height-286*z)/2+y*z,0);
                switch(step){
                    case 70->click.accept(52,94);
                    case 71,72,73->click.accept(45,175);
                    case 74->{snap(mc,"flower");click.accept(42,30);}
                    case 75->{click.accept(355,30);click.accept(380,29);step=31;return;}
                }
                step++;return;
            }
            if(step==31 && mc.screen instanceof com.guoman.dimension.client.bestiary.FieldGuideScreen guide) {
                if(++clock<10)return;
                snap(mc,"manual");guide.onClose();
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                PacketDistributor.sendToServer(new QixiaFlightPayload(true));
                step=32;clock=0;return;
            }
            if(step==32){
                if(++clock<17 || (clock<80 && !com.guoman.dimension.client.CloudStep.riding(mc.player.getId())))return;
                require(com.guoman.dimension.client.CloudStep.riding(mc.player.getId()),"sword-render-state");
                require(mc.player.getAbilities().flying,"live-flight-17t");
                snap(mc,"flight");
                PacketDistributor.sendToServer(new QixiaFlightPayload(false));
                step=33;clock=0;return;
            }
            if(step==33){
                if(++clock<12 || (clock<80 && com.guoman.dimension.client.CloudStep.riding(mc.player.getId())))return;
                System.out.println("QA06-FLIGHT mayfly="+mc.player.getAbilities().mayfly+" flying="+mc.player.getAbilities().flying+" active="+com.guoman.dimension.client.CloudStep.riding(mc.player.getId()));
                require(!com.guoman.dimension.client.CloudStep.riding(mc.player.getId()) && !mc.player.getAbilities().flying && !mc.player.getAbilities().mayfly,"live-flight-off");
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                mc.setScreen(new WorkshopView());step=34;clock=0;return;
            }
            if(step==34 && mc.screen instanceof WorkshopView) {
                if(++clock<13)return;
                snap(mc,"forge");
                mc.setScreen(null);
                Stage07Director.ready=true;step=39;clock=0;return;
            }
            if(step==39){
                int frame=Stage07Director.frame;
                if(large && frame>4 && frame<117 && frame!=prevShot){
                    prevShot=frame;
                    var folder=new File(mc.gameDirectory,"motion");folder.mkdirs();
                    var shot=Screenshot.takeScreenshot(mc.getMainRenderTarget());
                    writer=writer.thenRunAsync(()->{
                        try(shot){shot.writeToFile(new File(folder,String.format(java.util.Locale.ROOT,"%03d.png",frame)));}
                        catch(java.io.IOException ex){throw new java.util.concurrent.CompletionException(ex);}
                    });
                }
                int[] times={26,51,58,83,98,106};
                if(clock<times.length&&frame>=times[clock]){
                    snap(mc,new String[]{"story-opening","boss-line","evade","poise","finisher","impact"}[clock]);clock++;
                }
                if(frame>=118){
                    writer.join();require(clock==6,"live-scene-captures");
                    mc.setScreen(new Stage03RenderProbe());step=10;clock=0;
                }
                return;
            }
            if(!(mc.screen instanceof JournalScreen j) || ++clock<7)return;
            clock=0;
            int w=Math.min(420,j.width-24),h=Math.min(254,j.height-20);
            int x=(j.width-w)/2,y=(j.height-h)/2;
            if (step==0){
                snap(mc,"talk");
                j.keyPressed(262,0,0);
                j.keyPressed(256,0,0);
                require(mc.screen==null,"dialogue-escape");
                finishedTalk=true;step=1;
            } else if(step==2){
                snap(mc,"story");
                require(JournalClient.snapshot().goals().size()==3 && JournalClient.snapshot().goals().get(2).done(),"live-goals");
                require(j.mouseClicked(x+30,y+h-22,0) && JournalClient.tracking(),"mouse-tracking");
                j.keyPressed(50,0,0);step=3;
            } else if(step==3) {
                snap(mc,"skills");
                require(j.mouseClicked(x+34,y+65,0),"skill-preview");step=4;
            } else if(step==4) {
                snap(mc,"modal");
                require(JournalClient.snapshot().known(0)==large,"preview-no-spend");
                if(!large){
                    j.keyPressed(258,0,0);j.keyPressed(257,0,0);
                }else j.keyPressed(256,0,0);
                step=5;
            } else if(step==5){
                if(!JournalClient.snapshot().known(0))return;
                require(JournalClient.snapshot().points()==2,"server-only-learn");
                if(!large)PacketDistributor.sendToServer(new QixiaJournal.Request(1));
                j.keyPressed(51,0,0);step=6;
            } else if(step==6){
                snap(mc,"gallery");
                require(JournalClient.snapshot().points()==2,"repeat-keeps-points");
                j.keyPressed(263,0,0);j.keyPressed(263,0,0);step=7;
            } else if(step==7){
                snap(mc,"guest");
                require(j.keyPressed(82,0,0),"gallery-expression-R");
                require(j.mouseClicked(x+w*2/3,y+h-26,0),"gallery-turn");
                j.keyPressed(256,0,0);
                require(mc.screen instanceof JournalScreen,"gallery-back");step=8;
            } else if(step==8) {
                if(!large){
                    require(j.mouseClicked(x+w/2,y+h-20,0),"reread");
                }
                j.keyPressed(256,0,0);
                require(mc.screen==null,"return-to-play");step=9;clock=0;
            }
        } catch(Throwable e){
            System.out.println("QA06-FAIL "+e);e.printStackTrace();mc.stop();
        }
    }
}
