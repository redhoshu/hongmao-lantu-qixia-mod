package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntities;
import com.mojang.authlib.GameProfile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import java.util.UUID;
import static com.guoman.dimension.volumes.qixia.QixiaPlayerData.*;

@EventBusSubscriber(modid="guoman", value=Dist.DEDICATED_SERVER)
public final class Stage03ServerProbe {
    public static void verify(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        System.out.println("QA06-PASS " + name);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void start(ServerStartedEvent e) {
        var server=e.getServer();
        try {
            var level=server.getLevel(QixiaDimension.DIMENSION);
            verify(level!=null && server.overworld()!=null, "dimensions");
            var template=server.getStructureManager().get(ResourceLocation.fromNamespaceAndPath("guoman","qixia_qilin_terrace")).orElseThrow();
            var size=template.getSize();
            verify(size.getX()==79 && size.getY()==32 && size.getZ()==79, "terrace-79x32x79");
            route(level);
            Stage06Probe.run(server.overworld());
            com.guoman.dimension.volumes.qixia.combat.Stage03ActionProbe.run(level);
            com.guoman.dimension.volumes.qixia.combat.Stage07Probe.run(level);
            Stage08Probe.run(level);
            com.guoman.dimension.volumes.qixia.combat.Duel10Probe.run(level);
            com.guoman.dimension.volumes.qixia.combat.Stroke11Probe.run(level);
        Stage12BowProbe.run(level);
        Atlas12Probe.run(level);
        Stage13ProjectionProbe.run(level);
        Stage13CollectionProbe.run(level);
        Stage13ItemsProbe.run(level);
        Stage13AirProbe.run(level);
        Stage13WuxiaProbe.run(level);
        Stage13QinProbe.run(level);
        Stage14AlliesProbe.run(level);
        Stage14BladeProbe.run(level);
        Stage14SongProbe.run(level);
        Stage14CourtProbe.run(level);
        Stage14JadeProbe.run(level);
        Stage14TrailProbe.run(level);
        Stage15TombProbe.run(level);
        Stage15ThunderProbe.run(level);
        Stage15ReverseProbe.run(level);
        Stage16TerrainProbe.run(level);
        Stage16InciteProbe.run(level);
        Stage16GoodsProbe.run(level);
        Stage16DisplayProbe.run(level);
        Stage16HeavyProbe.run(level);
        Stage16ArtProbe.run(level);

        QixiaScenery.ensureCourt(level);
        var yard=QixiaScenery.UMBRELLA_COURT;
        verify(level.getBlockState(yard.offset(-2,3,10)).is(net.minecraft.world.level.block.Blocks.BELL),"umbrella-bell");
        for(int x=-6;x<=6;x+=3)verify(level.getBlockState(yard.offset(x,3,0)).getBlock() instanceof PaperParasol,"umbrella-step-"+x);
            level.setChunkForced(0,0,true);
            waitPosts=1;
        } catch (Throwable ex) {
            System.out.println("QA06-FAIL " + ex);
            ex.printStackTrace();
            server.halt(false);
        }
    }

    private static int waitPosts;
    @SubscribeEvent public static void runPosts(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e){
        if(waitPosts<1)return;
        var server=e.getServer();
        var level=server.getLevel(QixiaDimension.DIMENSION);
        if(++waitPosts<200 && !PostFooting.loaded(level,new net.minecraft.core.BlockPos(8,270,8)))return;
        waitPosts=0;
        try{
            Stage16WatchProbe.run(level);
            System.out.println("QA06-END OK");
        }catch(Throwable ex){
            System.out.println("QA06-FAIL "+ex);
            ex.printStackTrace();
        }finally{
            level.setChunkForced(0,0,false);
            server.halt(false);
        }
    }

    private static void route(ServerLevel level) {
        var a=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"TestA"));
        var b=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"TestB"));
        a.setPos(QixiaDimension.hubAnchor().getCenter());
        b.setPos(a.position());
        a.tickCount=b.tickCount=20;
        var hong=QixiaHeroEntities.type(QixiaIdentity.HONGMAO).create(level);
        hong.setPos(a.position());
        hong.mobInteract(a, InteractionHand.MAIN_HAND);
        int once=reputation(a);
        verify(once==50 && !flag(a,QixiaMeetings.INTRO), "meet-before-identity");
        setIdentity(a,QixiaIdentity.LANTU);
        setIdentity(b,QixiaIdentity.HONGMAO);
        hong.mobInteract(b, InteractionHand.MAIN_HAND);
        verify(!flag(b,QixiaMeetings.INTRO), "same-identity-not-counted");
        for (int i=0;i<6;i++) QixiaChapterSystem.onFoeKilled(a,"lou_luo");
        QixiaChapterSystem.tick(a);
        verify(chapterIndex(a)==0 && objective(a,"S1",0)==6 && objective(a,"S1",1)==1,"visit-and-foes-require-dialogue");
        hong.mobInteract(a,InteractionHand.MAIN_HAND);
        hong.mobInteract(a,InteractionHand.MAIN_HAND);
        verify(flag(a,QixiaMeetings.INTRO) && reputation(a)==once, "dialogue-repeat-no-reward");
        QixiaChapterSystem.tick(a);
        verify(chapterIndex(a)==1 && pointsEarned(a)==2 && reputation(a)>=once+600, "chapter-one-settled");
        var view=QixiaJournal.snapshot(a,"","","");
        verify(view.chapter()==1 && view.points()==2 && view.identity().equals("lantu")
            && view.friends()!=0 && !view.goals().isEmpty(),"journal-server-snapshot");
        verify(QixiaJournal.snapshot(b,"","","").points()==0 && QixiaJournal.snapshot(b,"","","").chapter()==0,"journal-isolation");
        verify(QixiaJournal.learn(a,13).equals("无此心法") && pointsSpent(a)==0,"learn-invalid-denied");
        int rep=reputation(a);
        setChapter(a,0);
        QixiaChapterSystem.tick(a);
        verify(chapterIndex(a)==1 && pointsEarned(a)==2 && reputation(a)==rep, "replay-idempotent");
        verify(chapterIndex(b)==0 && pointsEarned(b)==0 && objective(b,"S1",0)==0 && !flag(b,QixiaMeetings.INTRO), "two-player-isolation");
        QixiaJournal.learn(a,10);
        verify(pointsSpent(a)==0, "skill-prerequisite");
        QixiaJournal.learn(a,9);
        QixiaJournal.learn(a,9);
        verify(QixiaJournal.snapshot(a,"","","").known(8) && pointsSpent(a)==1,"learn-repeat-idempotent");
        verify(pointsSpent(a)==1, "skill-unlocked-once");
        a.getPersistentData().putString("guoman:return_dim","minecraft:overworld");
        a.getPersistentData().putDouble("guoman:return_x",123.5);
        var clone=new FakePlayer(level,a.getGameProfile());
        QixiaVolume.onClone(new PlayerEvent.Clone(clone,a,true));
        verify(chapterIndex(clone)==1 && clone.getPersistentData().getDouble("guoman:return_x")==123.5
                && QixiaSkillTree.unlocked(clone,QixiaSkillTree.Branch.MOMENTUM,1),"respawn-progress-and-return");
        setIdentity(clone,QixiaIdentity.DADA);
        verify(!flag(clone,QixiaMeetings.INTRO) && flag(clone,"qixia:met_hongmao")
                && chapterIndex(clone)==0 && objective(clone,"S1",0)==0, "switch-route-preserves-acquaintance");
    }
}
