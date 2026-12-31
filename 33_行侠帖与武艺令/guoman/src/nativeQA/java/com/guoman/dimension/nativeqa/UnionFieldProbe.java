package com.guoman.dimension.nativeqa;

import com.guoman.dimension.client.rig.UnionField;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import static com.guoman.dimension.nativeqa.UnionProbe.*;
import static com.guoman.dimension.volumes.qixia.QixiaUltimatePerformance.*;

final class UnionFieldProbe {
    static final boolean ORBIT=mode.contains("orbit");
    static final boolean SCROLL=mode.startsWith("worldscroll");
    static final int[] displayed=new int[8];
    static int orbitFrames;
    static volatile int tick=-45;
    static volatile boolean next,complete;
    static volatile String failure;
    static Entity eye;
    static Mob dummy,cow;
    static int damage=-1,seen2,seen7,seenReal;
    static float health;
    static void check(boolean b,String text){
        if(!b&&failure==null){failure="t="+tick+" "+text;log(failure);}
    }
    static void prepare(ServerPlayer p){
        var level=p.serverLevel();
        p.getPersistentData().remove(ACTIVE);
        p.getPersistentData().remove(QixiaUltimate.COOLDOWN_KEY);
        p.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        p.removeEffect(MobEffects.GLOWING);
        QixiaPlayerData.setIdentity(p,QixiaIdentity.HONGMAO);
        QixiaPlayerData.setReputation(p,QixiaReputation.MAX);
        for(var i:QixiaIdentity.all())QixiaPlayerData.grantToken(p,i.tokenItemId("xinyin"));
        p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get()));
        p.teleportTo(level,144.5,226,-10.4,0f,-4f);
        dummy=EntityType.HUSK.create(level);
        cow=EntityType.COW.create(level);
        for(var m:new Mob[]{dummy,cow}){
            m.moveTo(m==cow?149.5:139.5,226,-11.4,0,0);
            m.setNoAi(true);m.setNoGravity(true);
            m.setPersistenceRequired();m.addTag("qixia_union_test");
            level.addFreshEntity(m);
        }
        health=dummy.getHealth();
    }
    static void server(ServerPlayer p){
        if(!next||complete)return;
        int t=++tick;
        if(SCROLL){
            if(t==-44){
                if(previewing(p))stopForCommand(p);
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(p.serverLevel(),144.5,226,-10.4,0f,-4f);
                p.setDeltaMovement(0,0,0);
                p.getAbilities().flying=true;p.onUpdateAbilities();
            }
            if(t>=0&&t<810){
                int count=2+t/135;
                if(t%135==0){
                    check(!active(p)&&!CombatStroke.winding(p),"previous cue remains");
                    check(start(p,count,"",true)&&previewing(p),"rehearsal rejected "+count);
                    log("world / "+count+" / "+t);
                }
                if(t%135==128)check(!active(p)&&!CombatStroke.winding(p),"late tail");
            }
            if(t>=815)complete=true;
            return;
        }
        if(t==-44)prepare(p);
        if(t==-28){
            p.setGameMode(GameType.SURVIVAL);
            check(!start(p,7,"",true)&&!previewing(p),"noncreative preview");
            check(!QixiaUltimate.cast(p),"survival wrong location");
            p.setGameMode(GameType.CREATIVE);
        }
        if(t==0||t==45){
            check(start(p,t==0?2:7,"",true),"creative denied");
            check(previewing(p)&&!CombatStroke.winding(p),"real wind during demo");
        }
        if(t==34){stopForCommand(p);check(!active(p),"stop failed");}
        if(t==171){
            check(!active(p)&&!CombatStroke.winding(p),"lingering demo");
            check(!p.hasEffect(MobEffects.DAMAGE_RESISTANCE)&&!p.hasEffect(MobEffects.GLOWING),"demo granted buff");
            check(QixiaUltimate.remainingSeconds(p)==0,"demo spent cooldown");
            log("demo HP="+dummy.getHealth()+" friendly="+cow.getHealth()+" cd="+QixiaUltimate.remainingSeconds(p));
        }
        if(t==179){
            check(QixiaArtCast.cast(p,ART,1),"skill-bar rejected, sword="+p.getMainHandItem()+" ready="+QixiaUltimate.ready(p));
            check(CombatStroke.winding(p,ART)&&!previewing(p)&&!start(p,7,"",true),"preview preempted real");
            stopForCommand(p);
            check(active(p),"preview stop interrupted real");
        }
        if(t==192){
            p.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        }
        if(t==197){
            check(!active(p)&&!CombatStroke.winding(p),"disarm did not interrupt");
            check(QixiaUltimate.remainingSeconds(p)>1700,"no real cooldown");
            p.getPersistentData().remove(QixiaUltimate.COOLDOWN_KEY);
            p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.sword(QixiaIdentity.HONGMAO).get()));
        }
        if(t==210){
            check(QixiaArtCast.cast(p,ART,1),"real cast failed");
        }
        if(t>=0&&dummy.getHealth()!=health&&damage<0)damage=t;
        if(t==343){
            log("impact at "+damage+" delta="+(damage-210)+" mob="+dummy.getHealth()+" bystander="+cow.getHealth()+" cd="+QixiaUltimate.remainingSeconds(p));
            check(damage==323&&dummy.getHealth()<=0&&cow.getHealth()==cow.getMaxHealth(),"incorrect impact");
            check(p.hasEffect(MobEffects.DAMAGE_RESISTANCE)&&p.hasEffect(MobEffects.GLOWING),"real buff missing");
            check(!active(p)&&!CombatStroke.winding(p)&&!QixiaUltimate.cast(p),"real state lingered or cd bypassed");
            p.getPersistentData().remove(QixiaUltimate.COOLDOWN_KEY);
            p.removeEffect(MobEffects.DAMAGE_RESISTANCE);p.removeEffect(MobEffects.GLOWING);
            if(!dummy.isRemoved())dummy.discard();
            cow.discard();
            complete=true;
        }
    }
    static void camera(Minecraft mc,double radius,double polar,double height,double target){
        if(eye==null){
            eye=EntityType.MARKER.create(mc.level);
            mc.setCameraEntity(eye);
        }
        eye.moveTo(144.5+radius*Math.sin(polar),height+226,-10.4+radius*Math.cos(polar),
            (float)(180-Math.toDegrees(polar)),(float)Math.toDegrees(Math.atan2(height-target,radius)));
        eye.xOld=eye.xo=eye.getX();eye.yOld=eye.yo=eye.getY();eye.zOld=eye.zo=eye.getZ();
        eye.yRotO=eye.getYRot();eye.xRotO=eye.getXRot();
    }
    static void reset(Minecraft mc){
        if(eye==null)return;
        mc.setCameraEntity(mc.player);
        eye=null;
    }
    static void client(Minecraft mc){
        if(!next){
            mc.options.hideGui=true;
            if(ORBIT){
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                if(!UnionField.follow())UnionField.toggle();
            }
            next=true;return;
        }
        int t=tick,a=t<45?t:t<179?t-45:t<210?t-179:t-210;
        if(SCROLL){
            if(t>=-27&&!ORBIT){
                int u=Math.floorMod(t,135);
                double s=Math.min(1,Math.max(0,(u-13)/38.));
                camera(mc,8.66+.96*s,mode.contains("side")?1.54:.117,2.77+3.651*s,1.423+2.873*s);
            }
            if(ORBIT&&com.guoman.dimension.client.fx.QixiaUnionCamera.tracking())orbitFrames++;
            if(complete||age>4000){
                for(int i=2;i<=7;i++)check(displayed[i]>2,"missing seat count "+i);
                check(!UnionField.pending(),"unreleased formation");
                if(ORBIT){
                    check(orbitFrames>606,"camera released too early "+orbitFrames);
                    check(mc.getCameraEntity()==mc.player,"unreleased lens");
                    if(UnionField.follow())UnionField.toggle();
                    mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                }
                check(num==takes.length,"missing shots");
                reset(mc);mc.options.hideGui=false;
                end(mc,complete&&failure==null,"field scroll "+java.util.Arrays.toString(displayed)+" orbit="+orbitFrames+" "+failure);
            }
            return;
        }
        if(ORBIT){
            boolean watching=com.guoman.dimension.client.fx.QixiaUnionCamera.tracking();
            if(t>48&&t<158&&watching)orbitFrames++;
            if(t==40||t==175||t>210)check(!watching&&mc.getCameraEntity()==mc.player&&mc.options.getCameraType()==net.minecraft.client.CameraType.THIRD_PERSON_BACK,"unreleased camera");
        }else if(t>-28)camera(mc,a<30?9.2:11.3,mode.contains("side")?1.2:.1,a<30?3.5:5.6,a<30?1.58:3.45);
        if(complete||age>3000){
            check(seen2>0&&seen7>0&&seenReal>0&&!UnionField.pending(),"client timings");
            if(ORBIT){
                log("orbit ticks="+orbitFrames);
                check(orbitFrames>96,"camera left early");
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            }
            reset(mc);
            end(mc,complete&&failure==null,"2/7/real samples="+seen2+"/"+seen7+"/"+seenReal+" "+failure);
        }
    }
    static void frame(Minecraft mc){
        int t=tick, seats=UnionField.seats(mc.player.getId());
        if(SCROLL&&seats>=2&&seats<=7)displayed[seats]++;
        if(t<35&&seats==2)seen2++;
        if(t>=45&&t<170&&seats==7)seen7++;
        if(t>=210&&seats==7)seenReal++;
        if(num<takes.length&&t>=takes[num]){
            log("frame="+takes[num]+" t="+t+" seats="+seats);shot(mc,takes[num++]);
        }
    }
}