package com.guoman.dimension.nativeqa;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.chord.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.*;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.chord.Chord.*;

/** Run only on a disposable GameTest server. Repeated blades deliberately use the same identity. */
@GameTestHolder("guoman")
@PrefixGameTestTemplate(false)
public final class UnionChordTests {
    static class Scene {
        final GameTestHelper h;
        final Mob enemy;
        final Vec3 pos;
        final ServerPlayer[] players=new ServerPlayer[8];
        Scene(GameTestHelper h,int gap,EntityType<? extends Mob> type){
            this.h=h;
            var level=h.getLevel();
            pos=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1,12,1)));
            var to=pos.add(0,0,gap);
            enemy=type.create(level);
            enemy.setNoAi(true);enemy.setNoGravity(true);
            enemy.moveTo(to.x,to.y,to.z,180,0);
            enemy.setPersistenceRequired();
            enemy.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE));
            enemy.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.TOTEM_OF_UNDYING));
            level.addFreshEntity(enemy);
            enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            enemy.setHealth(200);
            enemy.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(60);
            enemy.setAbsorptionAmount(30);
            for(int i=0;i<players.length;i++){
                var p=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"Partner"+i));
                p.setShiftKeyDown(true);p.setPos(pos.add(i,0,0));
                Item item=i%2==0?QixiaItems.sword(QixiaIdentity.HONGMAO).get():
                    QixiaWeaponGrades.swordOf(QixiaIdentity.HONGMAO,QixiaWeaponGrades.Grade.IRON).get();
                p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(item));
                players[i]=p;
            }
            var host=players[0];
            host.setYRot(0);
            host.setXRot((float)Math.toDegrees(Math.atan2(host.getEyeY()-enemy.getBoundingBox().getCenter().y,gap)));
        }
        void call(int n){
            var p=players[0];key(p,ASK,0);
            int id=Gathering.group(p);
            h.assertTrue(id!=0,"no invite "+n+" sword="+p.getMainHandItem());
            key(p,JOIN,id);
            for(int i=1;i<n;i++){
                key(players[i],JOIN,id);key(players[i],JOIN,id);
                h.assertTrue(Gathering.group(players[i])==id,"member "+i);
            }
        }
        void finish(){
            enemy.discard();h.succeed();
        }
    }
    static void key(ServerPlayer p,byte action,int id){Gathering.key(p,new SwordPackets.Intent(action,id));}
    static void strike(GameTestHelper h,int n,float expected){
        var s=new Scene(h,5,EntityType.COW);s.call(n);
        var p=s.players[0];
        if(n==7){
            key(s.players[7],JOIN,Gathering.group(p));
            h.assertTrue(Gathering.group(s.players[7])==0,"eighth seat");
        }
        int begin=n==7?1:CALL;
        h.runAfterDelay(begin+36,()->{
            h.assertTrue(Gathering.charging(p) && p.isNoGravity(),"not aloft "+n);
            s.enemy.setPos(s.pos.add(4,0,-1));s.enemy.setInvulnerable(true);s.enemy.invulnerableTime=200;
            h.assertTrue(s.enemy.getHealth()==200,"hit before dive");
        });
        h.runAfterDelay(begin+TOUCH+1,()->{
            h.assertTrue(!Gathering.charging(p) && !p.isNoGravity(),"gravity not restored");
            h.assertTrue(Math.abs(expected-s.enemy.getHealth())<.01,"chord "+n+" observed "+s.enemy.getHealth()+" expected "+expected);
            h.assertTrue(s.enemy.getLastHurtByMob()==p,"wrong finisher "+n);
            if(n==7)h.assertTrue(!s.enemy.isAlive(),"totem blocked execution");
            System.out.println("[ChordQA] swords="+n+" initial=200 final="+s.enemy.getHealth()+" alive="+s.enemy.isAlive());
        });
        h.runAfterDelay(begin+END+4,()->{
            h.assertTrue(Gathering.group(p)==0 && Gathering.wound(p)==0,"unclean end");
            s.finish();
        });
    }
    @GameTest(template="native_arena",batch="chord",timeoutTicks=256)
    public static void live_2(GameTestHelper h){strike(h,2,80);}
    @GameTest(template="native_arena",batch="chord",timeoutTicks=256)
    public static void live_3(GameTestHelper h){strike(h,3,50);}
    @GameTest(template="native_arena",batch="chord",timeoutTicks=256)
    public static void live_4(GameTestHelper h){strike(h,4,30);}
    @GameTest(template="native_arena",batch="chord",timeoutTicks=256)
    public static void live_5(GameTestHelper h){strike(h,5,20);}
    @GameTest(template="native_arena",batch="chord",timeoutTicks=256)
    public static void live_6(GameTestHelper h){strike(h,6,10);}
    @GameTest(template="native_arena",batch="chord",timeoutTicks=256)
    public static void live_7(GameTestHelper h){strike(h,7,0);}

    @GameTest(template="native_arena",batch="chord",timeoutTicks=148)
    public static void solo_and_distance(GameTestHelper h){
        var s=new Scene(h,7,EntityType.COW);
        var host=s.players[0];host.setShiftKeyDown(false);
        key(host,ASK,0);h.assertTrue(Gathering.group(host)==0,"ordinary F");
        host.setShiftKeyDown(true);s.call(1);
        int id=Gathering.group(host);
        var other=s.players[1];
        other.setPos(s.pos.add(100.01,0,0));key(other,JOIN,id);
        h.assertTrue(Gathering.group(other)==0,"accepted beyond 100");
        other.setPos(s.pos.add(100.,0,0));key(other,JOIN,id);
        h.assertTrue(Gathering.group(other)==id,"100 included");
        key(other,LEAVE,id);
        h.runAfterDelay(CALL+4,()->{
            h.assertTrue(!Gathering.charging(host)&&Gathering.group(host)==0,"solo launched");
            h.assertTrue(s.enemy.getHealth()==200 && Gathering.wound(other)==0,"solo ranged damage or penalty");
            s.finish();
        });
    }
    @GameTest(template="native_arena",batch="chord",timeoutTicks=270)
    public static void break_offline(GameTestHelper h){
        var s=new Scene(h,5,EntityType.COW);s.call(3);
        var host=s.players[0];var quitting=s.players[1];int id=Gathering.group(quitting);
        QixiaQi.set(quitting,25);
        h.runAfterDelay(CALL+10,()->{
            key(quitting,LEAVE,id);key(quitting,BREAK,id);
            h.assertTrue(Gathering.charging(quitting),"brief tap aborted");
        });
        h.runAfterDelay(CALL+34,()->{
            key(quitting,BREAK,id);
            h.assertTrue(Gathering.wound(quitting)==600 && !Gathering.charging(quitting),"expected 30 s");
            h.assertTrue(Math.abs(quitting.getHealth()-.2f*quitting.getMaxHealth())<.001,"health cap");
            h.assertTrue(Gathering.wound(host)==0 && Gathering.charging(host),"other participants penalised");
            QixiaQi.fill(quitting);QixiaQi.restore(quitting,99);
            h.assertTrue(!QixiaQi.consume(quitting,5) && QixiaQi.get(quitting)==25,"qi lock");
            float hp=s.enemy.getHealth();s.enemy.hurt(quitting.damageSources().playerAttack(quitting),60f);
            h.assertTrue(hp==s.enemy.getHealth(),"attack lock");
            Gathering.logout(new PlayerEvent.PlayerLoggedOutEvent(quitting));
        });
        h.runAfterDelay(CALL+67,()->{
            Gathering.login(new PlayerEvent.PlayerLoggedInEvent(quitting));
            h.assertTrue(Gathering.wound(quitting)==600,"offline consumed time");
            var tick=new PlayerTickEvent.Post(quitting);
            for(int i=0;i<599;i++)Gathering.online(tick);
            h.assertTrue(Gathering.bound(quitting),"early unseal");
            Gathering.online(tick);h.assertTrue(!Gathering.bound(quitting),"late unseal");
            QixiaQi.restore(quitting,1);h.assertTrue(QixiaQi.get(quitting)==26,"qi did not return");
        });
        h.runAfterDelay(CALL+END+4,()->{
            h.assertTrue(s.enemy.getHealth()==80,"lost member should change 3 to 2");
            s.finish();
        });
    }
    @GameTest(template="native_arena",batch="chord",timeoutTicks=200)
    public static void disconnect_duo(GameTestHelper h){
        var s=new Scene(h,4,EntityType.COW);s.call(2);
        var p=s.players[0];var ally=s.players[1];
        h.runAfterDelay(CALL+5,()->{
            p.setHealth(1);
            Gathering.logout(new PlayerEvent.PlayerLoggedOutEvent(p));
            h.assertTrue(p.getHealth()==1 && Gathering.wound(p)==600 && !p.isNoGravity(),"disconnect cap");
            h.assertTrue(!Gathering.bound(ally)&&!ally.isNoGravity()&&Gathering.group(ally)==0,"partner should be safe");
            h.assertTrue(s.enemy.getHealth()==200,"one remaining must not land");s.finish();
        });
    }

    @GameTest(template="native_arena",batch="chord",timeoutTicks=254)
    public static void landing_logout(GameTestHelper h){
        var s=new Scene(h,4,EntityType.COW);s.call(2);
        var p=s.players[0];var ally=s.players[1];
        h.runAfterDelay(CALL+STRIKE+3,()->{
            h.assertTrue(s.enemy.getHealth()==80 && Gathering.charging(p),"missing touchdown");
            Gathering.logout(new PlayerEvent.PlayerLoggedOutEvent(p));
            h.assertTrue(!Gathering.bound(p) && !Gathering.bound(ally) && !ally.isNoGravity(),"landing logoff stranded someone");
            h.assertTrue(Gathering.group(ally)==0 && Gathering.group(p)==0,"watchers left");
        });
        h.runAfterDelay(CALL+END+3,()->{
            h.assertTrue(s.enemy.getHealth()==80 && s.players[1].position().distanceTo(s.pos)<3,"repeat impact or unsafe position");
            s.finish();
        });
    }
    @GameTest(template="native_arena",batch="chord",timeoutTicks=60)
    public static void turning_body(GameTestHelper h){
        // Check sub-tick tangent, lag and body rotation, including every weapon seat and heading.
        int samples=0;
        Vec3 sky=new Vec3(45,95,14);
        for(int n=2;n<=7;n++)for(double a:new double[]{0,.7,2.2,-2.8}){
            Vec3 aim=sky.subtract(radial(a).scale(16.5)).add(1,-16-n*1.75,.7);
            var prev=new Route[n];
            for(int k=JOINED*4;k<=STRIKE*4;k++){
                double t=k/4.;
                var nose=guide(sky,aim,t,a);
                h.assertTrue(Math.abs(nose.axis().length()-1)<1e-6,"degenerate flight axis");
                if(t==TURN+1)h.assertTrue(nose.axis().y<.999,"nose failed to turn first");
                if(t==STRIKE)h.assertTrue(aim.distanceTo(nose.point())<1e-6,"lead missed");
                for(int i=0;i<n;i++){
                    Route pose=route(sky,sky,aim,t,n,i,a);
                    var tail=pose.feet().add(0,.9,0).subtract(nose.point());
                    h.assertTrue(tail.dot(nose.axis())< -1.8 && tail.length()<5.1,"formation separated");
                    h.assertTrue(Math.abs(pose.out().dot(pose.axis()))<1e-5,"wrong cross-section");
                    if(t==TURN+1)h.assertTrue(pose.axis().y>.9999,"body turned before point");
                    if(t==97)h.assertTrue(pose.axis().y<.3 && Math.abs(pose.axis().y)<.45,"flat translation");
                    if(t==STRIKE)h.assertTrue(pose.axis().y<-.93 && pose.sword().y<-.7,"did not dive");
                    if(prev[i]!=null)h.assertTrue(prev[i].axis().dot(pose.axis())>.995 && prev[i].feet().distanceTo(pose.feet())<1,"motion discontinuity");
                    prev[i]=pose;samples++;
                }
            }
        }
        System.out.println("[ChordQA] tip first, all seats rotate and dive, checked "+samples+" poses");
        h.succeed();
    }
}
