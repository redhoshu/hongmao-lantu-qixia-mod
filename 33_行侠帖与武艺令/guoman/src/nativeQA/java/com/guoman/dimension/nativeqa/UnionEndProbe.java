package com.guoman.dimension.nativeqa;
import com.guoman.dimension.client.rig.EndLens;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.prologue.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.prologue.EndVisitor.*;
import static com.guoman.dimension.nativeqa.UnionProbe.*;

@EventBusSubscriber(modid="guoman",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class UnionEndProbe {
    static final String SAVE=System.getProperty("guoman.nativePreview","");
    static final boolean enabled=Boolean.getBoolean("guoman.unionQA") && SAVE.matches("EndTest[0-9A-Za-z]+")&&mode.startsWith("end");
    static final boolean story=mode.startsWith("endstory");
    static volatile boolean finished,failed;
    static volatile int ticks,late,phase;
    static int rest,site,switches,prev=-1,shotCount,finalWait,landingCount;
    static long last=-1;
    static BlockPos gatePos;
    static volatile int camera;
    static float firstFrame=-1,finalFrame=-1;
    static int reelCount,copies;
    static boolean skipped;
    static final boolean fullIntro=mode.contains("full");
    static volatile boolean armed;
    static String desc="";
    static void bad(String msg){if(!finished){log("FAIL "+mode+" "+msg);failed=true;finished=true;}}
    static void check(boolean truth,String msg){if(!truth)bad(msg);}
    static void stand(ServerPlayer p,EndVisitor e){
        float ang=(float) Math.toRadians(e.bearing());
        double x=e.getX()+Math.sin(ang)*2.12,z=e.getZ()+Math.cos(ang)*2.12;
        var l=p.serverLevel();
        int y=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(int)Math.floor(x),(int)Math.floor(z));
        p.teleportTo(l,x,y,z,180-e.bearing(),25);
        p.fallDistance=0;
    }
    static void hold(ServerPlayer p,Item what,int count){
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(what,count));p.containerMenu.broadcastChanges();
    }
    static InteractionResult use(ServerPlayer p,EndVisitor v){return p.interactOn(v,InteractionHand.MAIN_HAND);}
    static int count(ServerPlayer p,Item i){return p.getInventory().countItem(i);}
    static void locate(ServerPlayer p){
        var end=p.getServer().getLevel(Level.END);
        int x=16,z=9;
        end.getChunk(x>>4,z>>4);
        int top=end.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
        if(top<24||top>91){bad("no End island at spawn, height="+top);return;}
        p.teleportTo(end,x+.5,top+.06,z+.5,-38,0);
        p.fallDistance=0;p.setDeltaMovement(Vec3.ZERO);
        log("player entered fresh End at "+p.position());
    }
    static void build(ServerPlayer p){
        var l=p.serverLevel();
        if(mode.startsWith("endrescue")){++ticks;UnionSaveProof.run(p);return;}
        if(mode.startsWith("endreload")){++ticks;UnionHomeProof.reload(p);return;}
        if(++ticks==1){
            p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();
            p.getServer().setDifficulty(Difficulty.PEACEFUL,true);
            p.getAbilities().flying=false;p.onUpdateAbilities();
        }
        if(ticks==18)locate(p);
        if(ticks<45)return;
        if(ticks==52){p.getAbilities().flying=false;p.onUpdateAbilities();p.setOnGround(true);}
        if(!p.isAlive()||p.getY()<-25){bad("lost test player "+p.position());return;}
        if(ticks>5250){bad("timeout "+phase+" / "+desc);return;}
        if(ticks%100==0)log("end test t="+ticks+" phase="+phase+" story="+EndVow.step(p)+" onGround="+p.onGround()+" pos="+p.position());
        if(ticks<80)return;
        if(phase==0){
            check(EndVow.step(p)==-1,"not a fresh save");
            if(!story){
                p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"baimao preview");
                log("creative preview requested");phase=1;return;
            }
            var fight=l.getDragonFight();
            if(fight==null||fight.getDragonUUID()==null||!(l.getEntity(fight.getDragonUUID()) instanceof EnderDragon dr))return;
            log("real dragon "+dr.getUUID()+" phase="+dr.getPhaseManager().getCurrentPhase().getPhase());
            p.setGameMode(GameType.SURVIVAL);
            if(mode.contains("sitting")){
                dr.moveTo(.5,p.getY()+9,.5,dr.getYRot(),0);
                dr.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
            }
            dr.hurt(dr.head,l.damageSources().playerAttack(p),5000);
            log("dragon hit hp="+dr.getHealth()+" phase="+dr.getPhaseManager().getCurrentPhase().getPhase()+" source="+dr.getPersistentData().hasUUID("guoman:dragon_blow"));
            check(dr.getPersistentData().hasUUID("guoman:dragon_blow"),"no lethal mark");
            check(EndVow.step(p)==-1,"quest fired before dragon removal");
            phase=1;return;
        }
        if(phase>=6&&UnionHomeProof.active()){UnionHomeProof.tick(p);return;}
        if(phase>=4){travel(p);return;}
        var list=l.getEntitiesOfClass(EndVisitor.class,p.getBoundingBox().inflate(90),v->v.belongs(p));
        if(list.isEmpty()){
            if(UnionEndReel.on&&phase==1){
                var fight=l.getDragonFight();
                if(fight!=null&&fight.getDragonUUID()!=null&&l.getEntity(fight.getDragonUUID()) instanceof EnderDragon dr
                        &&dr.dragonDeathTime>=30&&dr.dragonDeathTime<86&&dr.dragonDeathTime%10==0){
                    var dir=dr.position().add(0,1.85,0).subtract(p.getEyePosition());
                    p.teleportTo(l,p.getX(),p.getY(),p.getZ(),(float)Math.toDegrees(Math.atan2(-dir.x,dir.z)),(float)-Math.toDegrees(Math.atan2(dir.y,dir.horizontalDistance())));
                }
                if(EndVow.step(p)==0 && Math.abs(p.getYRot()+38)>.1)p.teleportTo(l,p.getX(),p.getY(),p.getZ(),-38,0);
            }
            if(story&&EndVow.step(p)==COMPLETE){
                check(count(p,QixiaItems.MIRROR.get())==1,"missing or duplicate mirror");
                check(count(p,Items.GOLD_INGOT)==0&&count(p,Items.AMETHYST_SHARD)==0&&count(p,Items.GLASS)==0&&
                        count(p,Items.ENDER_PEARL)==0,"wrong material charge");
                log("mirror granted, inventory exact, testing travel");phase=4;
            }else if(!story&&phase==3&&site>52){
                check(count(p,QixiaItems.MIRROR.get())==0&&EndVow.step(p)==-1,"preview changed progress");
                desc="creative preview harmless";finished=true;
            }
            return;
        }
        if(list.size()!=1){bad("duplicate actors");return;}
        var v=list.getFirst();
        if(v.stage()!=prev){
            log("stage="+v.stage()+" pos="+v.position()+" start="+v.start()+" tick="+ticks+" axis="+v.bearing());
            prev=v.stage();switches++;
        }
        if(v.stage()==PLAY){
            check(!v.isPickable(),"reel target");
            if(story)check(EndVow.step(p)==PLAY,"reel ownership");
            return;
        }
        if(v.stage()==FALL){
            check(!v.isPickable(),"can feed airborne visitor");landingCount++;return;
        }
        if(v.stage()==WOUNDED){
            if(mode.startsWith("endstorywait")){
                if(++rest==5){stand(p,v);hold(p,Items.GOLDEN_APPLE,2);}
                if(rest>=320){
                    check(v.stage()==WOUNDED&&p.getMainHandItem().is(Items.GOLDEN_APPLE)&&p.getMainHandItem().getCount()==2,
                            "gold fruit used without a click");
                    desc="wounded, 16s in range holding 2 golden apples, no auto-feeding";finished=true;
                }
                return;
            }
            switch(++rest){
                case 2->{
                    stand(p,v);hold(p,UnionEndReel.on?Items.GOLDEN_APPLE:Items.APPLE,1);
                }
                case 14->{
                    if(UnionEndReel.on)break;
                    use(p,v);
                    check(v.stage()==WOUNDED&&p.getMainHandItem().getCount()==1,"normal apple");
                }
                case 32->{if(!UnionEndReel.on)hold(p,mode.contains("gold")?Items.GOLDEN_APPLE:Items.ENCHANTED_GOLDEN_APPLE,2);}
                case 51->{
                    use(p,v);use(p,v);
                    check(v.stage()==EATING&&p.getMainHandItem().getCount()==(story?(UnionEndReel.on?0:1):2),"enchanted apple/debounce");
                    log(UnionEndReel.on?"apple accepted":"red apple rejected, gold fruit accepted once");phase=2;
                }
            }
        }
        if(v.stage()==SITE){
            switch(++site){
                case 13->{
                    stand(p,v);
                    if(story){
                        check(count(p,QixiaItems.FATHER_NOTE.get())==1,"no letter");
                        var residents=l.getEntitiesOfClass(com.guoman.dimension.volumes.qixia.npc.QixiaElder.class,
                                p.getBoundingBox().inflate(61),it->it.rescued());
                        check(residents.size()==1,"guests="+residents.size());
                    }
                    p.getInventory().selected=6;p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(6));hold(p,Items.GOLD_INGOT,2);
                }
                case 26->{
                    if(story&&!UnionEndReel.on){
                        use(p,v);check(v.stage()==SITE&&p.getMainHandItem().getCount()==2,"partial debit");
                    }
                }
                case 38->{
                    p.getInventory().add(new ItemStack(Items.AMETHYST_SHARD,2));
                    p.getInventory().add(new ItemStack(Items.ENDER_PEARL,1));
                    p.getInventory().add(new ItemStack(Items.GLASS,1));
                }
                case 54->{
                    use(p,v);use(p,v);
                    check(v.stage()==FORGING,"forging not started");
                    phase=3;
                }
            }
        }
    }
    static void travel(ServerPlayer p){
        var l=p.serverLevel();
        if(phase==4){
            if(late==1)p.teleportTo(l,p.getX(),p.getY(),p.getZ(),0,4);
            if(++late<18)return;
            var mirror=QixiaItems.MIRROR.get();
            for(int i=0;i<9;i++)if(p.getInventory().getItem(i).is(mirror))p.getInventory().selected=i;
            check(p.getMainHandItem().is(mirror),"mirror selection");
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(p.getInventory().selected));
            p.setYRot(0);p.setXRot(0);
            var gate=QixiaProjection.rift(p);gatePos=gate.origin();
            mirror.use(l,p,InteractionHand.MAIN_HAND);
            int n=0;for(var c:gate.cells())if(l.getBlockState(c.pos()).is(QixiaBlocks.RIFT.get()))n++;
            var rings=l.getEntitiesOfClass(EndVisitor.class,new AABB(gatePos).inflate(2),v->v.stage()==GATE);
            log("circular mirror gates="+rings.size()+" oldBlocks="+n+" anchor="+gatePos);
            check(n==0&&rings.size()==1,"rift formation");
            if(!rings.isEmpty()){
                var ring=rings.getFirst();
                check(ring.inside(ring.position(),1.8,.3)&&!ring.inside(ring.position().add(1.42,0,0),1.8,.3),"circle test");
            }phase=5;late=0;return;
        }
        if(phase==5){
            if(late==8){
                p.setYRot(0);p.setXRot(0);
            }
            if(++late==(UnionEndReel.on?53:38)&&l.dimension()==Level.END){
                var pos=gatePos;
                p.teleportTo(l,pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
            }
            if(l.dimension()==QixiaDimension.DIMENSION){log("travelled "+l.dimension().location()+" "+p.position());phase=6;late=0;}
            if(late>145)bad("gate did not transport");
            return;
        }
        if(phase==6){
            if(++late<(UnionEndReel.on?125:75)||p.getCooldowns().isOnCooldown(QixiaItems.MIRROR.get()))return;
            QixiaItems.MIRROR.get().use(l,p,InteractionHand.MAIN_HAND);phase=7;late=0;
            log("returned to "+p.level().dimension().location()+" at "+p.position());return;
        }
        if(++late>142){
            check(p.level().dimension()==Level.END&&!l.getBlockState(p.blockPosition()).is(QixiaBlocks.RIFT.get())&&EndVow.step(p)==COMPLETE,"bad return or progress");
            desc="dragon, rescue, material debit, forge, portal and return";finished=true;
        }
    }
    @SubscribeEvent public static void server(ServerTickEvent.Post event){
        if(!enabled||finished||!event.getServer().getWorldPath(LevelResource.ROOT).normalize().endsWith(SAVE)||
                event.getServer().getPlayerList().getPlayers().isEmpty())return;
        try{build(event.getServer().getPlayerList().getPlayers().getFirst());}
        catch(Throwable e){e.printStackTrace();bad("server "+e);}
    }
    @SubscribeEvent public static void client(ClientTickEvent.Post event){
        if(!enabled)return;
        var mc=Minecraft.getInstance();
        if(mc.level!=null && ticks>65)mc.getToasts().clear();
        if(finished&&++finalWait==12){
            UnionEndReel.end();
            log("reel samples="+reelCount+" first="+firstFrame+" last="+finalFrame+" skip="+skipped);
            if(mode.contains("letters")&&letters!=3){log("FAIL letters "+letters);failed=true;}
            if(!failed)log((mode.startsWith("endreload")||mode.startsWith("endrescue")||
                    mode.startsWith("endstorywait")&&switches==3&&rest>=320||switches==6&&landingCount>=LANDED-2&&camera==7&&reelCount>0&&
                    (!fullIntro||firstFrame<2&&finalFrame>=CUT-1)?"PASS ":"FAIL ")+mode+" "+desc+" stages="+switches+" air="+landingCount+" camera="+camera+" frames="+shotCount);
            mc.stop();
        }
    }
    private static int letters,reading;
    private static long until;
    private static void letters(Minecraft mc){
        if(!mode.contains("letters")||phase!=61)return;
        if(reading!=0){
            if(System.nanoTime()>=until){
                check(mc.screen instanceof com.guoman.dimension.client.HomewardLetter,"no reading screen");
                shot(mc,840+reading);
                if(mc.screen!=null)mc.screen.onClose();
                log("read letter "+reading+" without a handover");
                reading=0;
            }
            return;
        }
        if(mc.screen!=null||late<6)return;
        ItemStack hand=mc.player.getMainHandItem();
        int k=hand.is(QixiaItems.FATHER_NOTE.get())?1:hand.is(QixiaItems.SON_NOTE.get())?2:0;
        if(k>0&&(letters&k)==0){
            letters|=k;reading=k;
            hand.getItem().use(mc.level,mc.player,InteractionHand.MAIN_HAND);
            until=System.nanoTime()+670_000_000L;
        }
    }
    @SubscribeEvent public static void capture(RenderFrameEvent.Post ev){
        if(!enabled||finished)return;
        var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        letters(mc);
        if(UnionHomeProof.active()&&UnionHomeProof.shot>0&&UnionHomeProof.shot!=UnionHomeProof.lastId){
            shot(mc,UnionHomeProof.shot);UnionHomeProof.lastId=UnionHomeProof.shot;
        }
        var candidate=mc.level.getEntitiesOfClass(EndVisitor.class,mc.player.getBoundingBox().inflate(60),v->v.belongs(mc.player));
        if(!candidate.isEmpty()&&candidate.getFirst().stage()==PLAY&&com.guoman.dimension.client.rig.FireTheatre.rescuing()){
            var v=candidate.getFirst();
            float f=com.guoman.dimension.client.rig.FireTheatre.position();
            if(firstFrame<0)firstFrame=f;
            finalFrame=f;reelCount++;
            if(!skipped&&!fullIntro&&f>=59){
                skipped=true;
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new EndCurtain(v.getId(),v.start()));
            }
            if(!UnionEndReel.on&&f>=CUT-22&&f<CUT&&fullIntro&&(int)f!=copies){copies=(int)f;shot(mc,1000+(int)f);}
        }
        UnionEndReel.write(mc,candidate.isEmpty()?null:candidate.getFirst());
        if(candidate.isEmpty()){
            if(phase>=4&&late==15&&last!=phase*1000){
                last=phase*1000;shot(mc,760+phase);
            }
            return;
        }
        var v=candidate.getFirst();
        int s=v.stage();
        if(s==GATE){
            if(!UnionEndReel.on&&phase==5&&late>10&&late<26&&last!=795){last=795;shot(mc,795);}
            return;
        }
        if(s<1||s>5)return;
        if(EndLens.active())camera|=s==FALL?1:s==EATING?2:s==FORGING?4:0;
        if(UnionEndReel.on)return;
        int base=switch(s){case FALL->0;case WOUNDED->240;case EATING->300;case SITE->490;default->550;};
        float t=v.age(mc.getTimer().getGameTimeDeltaPartialTick(false));
        int ix=base+(int)t;
        if(ix<=last||ix-last<(s==FALL?5:7)&&ix!=base)return;
        last=ix;
        shot(mc,ix);shotCount++;
    }
}
