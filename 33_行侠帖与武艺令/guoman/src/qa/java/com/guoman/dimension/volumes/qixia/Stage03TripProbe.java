package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid="guoman",value=Dist.CLIENT)
public final class Stage03TripProbe {
    static volatile boolean done,checkpoint;
    static void suspend(net.minecraft.server.MinecraftServer server){
        var p=server.getPlayerList().getPlayers().getFirst();
        var w=server.getLevel(QixiaDimension.DIMENSION);
        if(!w.players().isEmpty())throw new AssertionError("must pause after return");
        // 一次冒险足以完成所有旧任务。显式建立未完工行，不依赖机器快慢。
        if(QixiaSiteShelf.pending(w)==0)QixiaSiteShelf.queueApron(w,QixiaSites.of("qixia_seven_hall"));
        if(QixiaSiteShelf.currentColumn(w)==0)QixiaSiteShelf.advance(w,37,150000000L);
        int k=QixiaSiteShelf.currentColumn(w);
        String path=QixiaSiteShelf.currentSite(w);
        if(k<=0||path.isEmpty())throw new AssertionError("no queued apron at checkpoint");
        p.getPersistentData().putString("qa15_site",path);
        p.getPersistentData().putInt("qa15_cursor",k);
        System.out.println("QA06-PASS suspended-terrain-queue "+path+" cursor="+k);
        checkpoint=true;
    }
    private static int stage, ticks;
    private static Vec3 origin;
    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (!Boolean.getBoolean("guoman.qaPreview") || Stage19VisualProbe.ENABLED) return;
        if(done) {
            Stage10Field.server(event.getServer());
            Stage11Field.server(event.getServer());
            for(var p:event.getServer().getPlayerList().getPlayers()) if(p.tickCount%5==0 && QixiaSwordFlight.learned(p))
                System.out.println("QA06-ABILITY "+p.tickCount+" "+QixiaSwordFlight.describe(p));
            return;
        }
        var server=event.getServer();
        if (!server.isSingleplayer() || server.getPlayerCount()!=1) return;
        var player=server.getPlayerList().getPlayers().getFirst();
        try {
            if (++ticks>1200) throw new AssertionError("timeout at stage "+stage);
            if (ticks<15) return;
            if (stage==0) {
                if (player.level()!=server.overworld()) throw new AssertionError("expected fresh overworld");
                if (QixiaPlayerData.identity(player)!=null) {
                    if (QixiaPlayerData.identity(player)!=QixiaIdentity.LANTU
                            || !QixiaPlayerData.flag(player,QixiaMeetings.INTRO)
                            || !QixiaPlayerData.flag(player,"qixia:met_hongmao")) throw new AssertionError("reopen identity");
                    System.out.println("QA06-PASS reopened-player-progress");
                    var qixia=server.getLevel(QixiaDimension.DIMENSION);
                    int expected=player.getPersistentData().getInt("qa15_posts");
                    if("1".equals(System.getenv("GUOMAN_WATCH15"))) {
                        var book=Watchbook.get(qixia);
                        var actors=new java.util.HashSet<java.util.UUID>();
                        for(var slot:JianghuRoster.all()){
                            var claim=book.posts.get(slot.key());
                            if(claim==null||claim.actor()==null||!actors.add(claim.actor()) ||
                                    !book.sites.containsKey(slot.site()))throw new AssertionError("lost post "+slot.key());
                        }
                        if(expected!=actors.size())throw new AssertionError("reopen roster "+expected+" "+actors.size());
                        System.out.println("QA06-PASS reopened-unique-posts "+expected);
                    }
                    int stored=player.getPersistentData().getInt("qa15_cursor");
                    String site=player.getPersistentData().getString("qa15_site");
                    if(stored<=0||!site.equals(QixiaSiteShelf.currentSite(qixia))||QixiaSiteShelf.currentColumn(qixia)!=stored)
                        throw new AssertionError("wrong saved terrain cursor "+site+" "+stored+" "+QixiaSiteShelf.currentColumn(qixia));
                    int before=QixiaSiteShelf.pending(qixia);
                    QixiaSiteShelf.advance(qixia,1,150000000L);
                    if(QixiaSiteShelf.pending(qixia)==before&&QixiaSiteShelf.currentColumn(qixia)!=stored+1)
                        throw new AssertionError("saved apron did not resume");
                    player.getPersistentData().remove("qa15_site");player.getPersistentData().remove("qa15_cursor");
                    System.out.println("QA06-PASS reopened-terrain-queue "+site+" cursor="+stored);
                    done=true;
                    return;
                }
                origin=player.position();
                if (!QixiaDimension.enter(player) || !QixiaDimension.inDimension(player)) throw new AssertionError("enter");
                System.out.println("QA06-PASS overworld-to-qixia");
                stage=1; ticks=0;
            } else if (stage==1) {
                if(!Stage03ClientProbe.ready)return;
                var hub=QixiaDimension.hubAnchor();
                var level=player.serverLevel();
                if(QixiaScenery.originOf("qixia_seven_hall").getY()!=97 ||
                    QixiaScenery.originOf("qixia_duel_stage").getY()!=97)return;
                if(!level.getEntitiesOfClass(QixiaHeroEntity.class,new AABB(hub).inflate(44),
                        h->h.identity()==QixiaIdentity.HONGMAO).isEmpty()) throw new AssertionError("old hub double");
                System.out.println("QA06-PASS prefetched-hall-and-arena");
                QixiaDimension.teleportToAnchor(player,level,QixiaDimension.anchorOf(QixiaIdentity.HONGMAO),null);
                ticks=0;stage=11;
            } else if (stage==11) {
                var level=player.serverLevel();
                if(!(JianghuPosts.member(level,JianghuRoster.hero(QixiaIdentity.HONGMAO)) instanceof QixiaHeroEntity npc)) return;
                var feet=JianghuPosts.home(npc);
                if(feet==null||!JianghuRoster.hero(QixiaIdentity.HONGMAO).guess().closerThan(feet,6))
                    throw new AssertionError("missing cat manor home");
                player.teleportTo(level,npc.getX(),npc.getY(),npc.getZ()+2.5,180,0);
                QixiaPlayerData.setIdentity(player,QixiaIdentity.LANTU);
                QixiaPlayerData.grantPoints(player,3);
                npc.mobInteract(player,InteractionHand.MAIN_HAND);
                if (!QixiaPlayerData.flag(player,QixiaMeetings.INTRO)) throw new AssertionError("meeting");
                System.out.println("QA06-PASS villa-hongmao-dialogue");
                stage=2; ticks=0;
            } else if (stage==2) {
                if(ticks==30 || ticks==36) {
                    com.guoman.dimension.volumes.qixia.fx.StrokePayload.send(player,
                      "bingpo.tiannvsanhua",QixiaIdentity.LANTU.ordinal(),.65f,ticks==30?6:0,
                      player.getEyePosition().add(player.getLookAngle().scale(3.5)));
                }
                if(!Stage03ClientProbe.finishedTalk || ticks<90)return;
                if (!QixiaDimension.leave(player) || player.level()!=server.overworld()
                        || origin.distanceToSqr(player.position())>.01
                        || !QixiaPlayerData.flag(player,QixiaMeetings.INTRO)) throw new AssertionError("return");
                System.out.println("QA06-PASS overworld-return-position-and-flag");
                done=true;
            }
        } catch(Throwable ex) {
            System.out.println("QA06-FAIL journey "+ex);
            ex.printStackTrace();
            done=true;
        }
    }
}
