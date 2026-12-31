package com.guoman.dimension.volumes.qixia.journey;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.*;
import static com.guoman.dimension.volumes.qixia.journey.LettersRoad.*;
import static com.guoman.dimension.volumes.qixia.journey.RoadMail.*;

@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class UnionRoadTest {
    private static ServerPlayer actor(GameTestHelper h,QixiaIdentity id){
        var p=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"TripTest"));
        p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        if(id!=null)p.getPersistentData().putString(QixiaPlayerData.IDENTITY,id.id());
        return p;
    }
    @GameTest(template="native_arena",batch="journey")
    public static void patrol_spares_only_personal_encounters(GameTestHelper h){
        var l=h.getLevel();
        var guard=QixiaFoeEntities.type(QixiaFoeVariant.ZHENG_PAI_BING).create(l);
        var victim=QixiaFoeEntities.type(QixiaFoeVariant.YING_WEI).create(l);
        var visitor=actor(h,QixiaIdentity.LANTU);
        var help=l.damageSources().mobAttack(guard);
        h.assertTrue(QixiaFactions.isHero(guard),"palace patrol faction");
        victim.getPersistentData().putUUID("guoman:road_challenge",UUID.randomUUID());
        RoadBattle.prepare(victim,0);
        victim.hurt(help,400);
        h.assertTrue(victim.getHealth()==1f&&victim.isAlive(),"friendly hit "+victim.getHealth());
        victim.invulnerableTime=0;
        victim.hurt(help,400);
        h.assertTrue(victim.getHealth()==1f&&victim.invulnerableTime==0,"ally keeps interrupting");
        victim.hurt(l.damageSources().playerAttack(visitor),400);
        h.assertTrue(victim.getHealth()<=0,"other players can hit normally");
        var normal=QixiaFoeEntities.type(QixiaFoeVariant.YING_WEI).create(l);
        normal.hurt(help,400);
        h.assertTrue(normal.getHealth()<=0,"unrelated world encounter protected");
        h.succeed();
    }

    @GameTest(template="native_arena",batch="journey")
    public static void challenge_gear_not_elite(GameTestHelper h){
        for(var variant:QixiaFoeVariant.values()){
            var actor=QixiaFoeEntities.type(variant).create(h.getLevel());
            h.assertTrue(actor!=null&&actor.variant()==variant,"variant "+variant);
            double initial=switch(variant){
                case LOU_LUO -> 12;
                case YING_WEI -> 24;
                default -> variant.health();
            };
            double raw=actor.getAttributeValue(Attributes.ATTACK_DAMAGE);
            double ratio=variant.isBossLike()||variant.isRanged()?1:switch(variant){
                case LOU_LUO -> .45;
                case YING_WEI -> .60;
                default -> .74;
            };
            for(int round:new int[]{-1,0,1,2,3,4,9999,0}){
                RoadBattle.prepare(actor,round);
                double total=initial*(1+Math.min(3,Math.max(round,0))*.10);
                h.assertTrue(Math.abs(actor.getMaxHealth()-total)<.001&&actor.getHealth()==actor.getMaxHealth(),
                        "life "+variant+" round "+round+" "+actor.getMaxHealth()+" expected "+total);
                h.assertTrue(QixiaFoeGrade.shieldOf(actor)==0&&!RoadBattle.challenger(actor),"no implicit grade");
                h.assertTrue(Math.abs(actor.getAttributeValue(Attributes.ATTACK_DAMAGE)-raw*ratio)<.001,
                        "weapon "+variant+" round "+round);
            }
        }
        var patrol=QixiaFoeEntities.type(QixiaFoeVariant.LOU_LUO).create(h.getLevel());
        double old=patrol.getMaxHealth();
        QixiaFoeGrade.BAI_LI_TIAO_YI.apply(patrol);
        h.assertTrue(patrol.getMaxHealth()>old&&!RoadBattle.challenger(patrol),"wild elite kept");
        h.succeed();
    }

    @GameTest(template="native_arena",batch="journey")
    public static void seven_schools_eight_chapters(GameTestHelper h){
        int count=0;
        for(var who:QixiaIdentity.all()){
            var p=actor(h,who);
            var chapters=QixiaChapters.of(who);
            h.assertTrue(chapters.size()==8,"chapters "+who);
            for(int i=0;i<8;i++){
                var chapter=chapters.get(i);
                QixiaPlayerData.setChapter(p,i);
                var goals=chapter.goals();
                for(int n=0;n<goals.size();n++){
                    var obj=goals.get(n);
                    if(QixiaChapters.progress(p,chapter.id(),n,obj)>=obj.count()){
                        // An earlier encounter may already have put this permanent token in the album.
                        h.assertTrue(obj.kind()==QixiaChapters.Kind.TOKEN,"unexpected pre-completion "+who+" "+i+"/"+n);
                        continue;
                    }
                    var clue=main(p);
                    var scene=QixiaScenery.refs().stream().filter(x->x.title().equals(clue.place())).findFirst().orElse(null);
                    h.assertTrue(scene!=null,"atlas name "+who+" "+i+" "+n+" "+clue);
                    h.assertTrue(!clue.clue().isBlank()&&clue.stand().equals(scene.plaza()),"atlas "+who+" "+clue.place());
                    h.assertTrue(QixiaRingGuide.RING_CHAPTER_GATE[scene.ring()]<=i,"fog "+i+" "+scene.title());
                    h.assertTrue(clue.left()==obj.count(),"remaining "+i+"/"+n);
                    switch(obj.kind()){
                        case FOE,VISIT -> {
                            if(obj.kind()==QixiaChapters.Kind.FOE) h.assertTrue(clue.challenge()!=null,"unreachable");
                            QixiaPlayerData.addObjective(p,chapter.id(),n,obj.count());
                        }
                        case TOKEN -> QixiaPlayerData.grantToken(p,obj.key());
                        case FLAG -> QixiaPlayerData.setFlag(p,obj.key(),true);
                    }
                    h.assertTrue(QixiaChapters.progress(p,chapter.id(),n,obj)==obj.count(),"goal");
                }
                h.assertTrue(main(p).left()==0,"all done "+who+" "+i);count++;
            }
            QixiaPlayerData.setChapter(p,8);
            h.assertTrue(main(p).stand().equals(BOOK.get(7).point()),"ending");
        }
        h.assertTrue(count==56,"school count");h.succeed();
    }

    @GameTest(template="native_arena",batch="journey")
    public static void no_remote_payout_and_no_stale_order(GameTestHelper h){
        var p=actor(h,null);
        h.assertTrue(!Journey.act(p,new Intent(ACCEPT,0,0)).isEmpty()&&Journey.active(p)<0,"unaffiliated");
        p.getPersistentData().putString(QixiaPlayerData.IDENTITY,"hongmao");
        for(int n:new int[]{-1,8,7,3,127}){
            Journey.act(p,new Intent(ACCEPT,n,0));
            h.assertTrue(Journey.active(p)<0,"invalid or behind fog "+n);
        }
        Journey.act(p,new Intent(ACCEPT,0,0));
        h.assertTrue(Journey.active(p)==0,"first letter");
        int rev=Journey.revision(p);
        Journey.act(p,new Intent(QUIT,0,0));
        h.assertTrue(Journey.active(p)==0&&rev>0,"stale withdrawal");
        Journey.data(p).putInt("leg",2);
        var old=QixiaQi.max(p);
        for(int op:new int[]{SUPPLY,STUDY,QUIT})Journey.act(p,new Intent(op,0,rev));
        h.assertTrue(Journey.ready(p)&&old==QixiaQi.max(p)&&Journey.data(p).getInt("first")==0,"reward outside dimension");
        Journey.data(p).putInt("first",255);Journey.data(p).putInt("round",2);
        Journey.resetRoute(p);
        h.assertTrue(Journey.active(p)<0&&Journey.data(p).getInt("first")==255&&Journey.data(p).getInt("round")==2,"reset");
        h.succeed();
    }

    @GameTest(template="native_arena",batch="journey")
    public static void music_aid_and_permanent_album(GameTestHelper h){
        var p=actor(h,QixiaIdentity.DADA);
        var d=Journey.data(p);
        for(int round=0;round<=6;round++){
            d.putInt("round",round);Echo.begin(p);var notes=d.getString("tune");
            h.assertTrue(notes.length()==Math.min(6,4+round)&&d.getInt("listen")==notes.length()*9+7,"duration");
            for(int n=0;n<notes.length();n++)
                h.assertTrue(Echo.NAMES.indexOf(notes.charAt(n))>=0&&(n==0||notes.charAt(n)!=notes.charAt(n-1)),"scale");
        }
        for(int pack=0;pack<512;pack++){
            int[] choices={pack%8,pack/8%8,pack/64};
            for(int k=0;k<3;k++)h.assertTrue(ValleyAid.choice(pack,k)==choices[k],"wave");
            for(int n=1;n<=7;n++)
                h.assertTrue(ValleyAid.used(pack,n)==(choices[0]==n||choices[1]==n||choices[2]==n),"aid bitmap");
        }
        for(int n=0;n<21;n++){
            var id=Keepsakes.PEOPLE.get(n/3).tokenItemId(QixiaItems.TOKEN_KINDS[n%3]);
            h.assertTrue(!Keepsakes.kept(n).isEmpty()&&QixiaPlayerData.grantToken(p,id),"new token");
            h.assertTrue(Keepsakes.collected(p)==(1<<(n+1))-1,"album");
        }
        Journey.resetRoute(p);
        h.assertTrue(Keepsakes.collected(p)==2097151,"album reset");
        h.succeed();
    }
}
