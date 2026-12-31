package com.guoman.dimension.nativeqa;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import com.guoman.dimension.volumes.qixia.prologue.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import static com.guoman.dimension.nativeqa.UnionEndProbe.*;
import static com.guoman.dimension.nativeqa.UnionProbe.*;
import java.util.*;

/** Only runs in the disposable EndTest quick-play world. */
final class UnionHomeProof {
    static boolean active(){return mode.contains("home");}
    static QixiaHeroEntity hong;
    static QixiaElder white;
    static BlockPos start;
    static final BlockPos porch=new BlockPos(175,175,176);
    static int shot=-1,lastId=-1,delay,countdown;
    static void reload(ServerPlayer p){
        if(ticks<120||finished)return;
        var level=p.serverLevel();
        if(ticks==120||ticks==200){
            var survivors=level.getEntitiesOfClass(QixiaElder.class,new AABB(porch).inflate(50),a->a.rescued()&&a.isAlive());
            var plan=BambooHome.plan(porch);
            long present=plan.stream().filter(b->level.getBlockState(b.p()).is(b.state().getBlock())).count();
            log("reload at "+ticks+" step="+EndVow.step(p)+" house="+present+"/"+plan.size()+" resident="+survivors.size()+" bamboo="+count(p,QixiaItems.BAMBOO.get())+" letter="+count(p,QixiaItems.FATHER_NOTE.get()));
            check(EndVow.step(p)==EndVisitor.COMPLETE&&level.dimension()==Level.OVERWORLD,"lost story state");
            check(present==plan.size()&&survivors.size()==1,"resident or cottage not saved");
            check(count(p,QixiaItems.BAMBOO.get())==1&&count(p,QixiaItems.SON_NOTE.get())==0&&count(p,QixiaItems.FATHER_NOTE.get())==0,"inventory state");
            if(finished)return;
            white=survivors.getFirst();
            if(ticks==120){
                face(p,white);empty(p);talk(p,white);
                check(count(p,QixiaItems.FATHER_NOTE.get())==0,"re-issued a closed quest");
            }
        }
        if(ticks==150)shot=830;
        if(ticks==215){desc="reopen and resave survival, mail complete, single resident and all building blocks";finished=true;}
    }
    static void hand(ServerPlayer p,Item item){
        int n=-1;
        for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(item)){n=i;break;}
        if(n<0){bad("missing "+item);return;}
        p.getInventory().selected=n<9?n:8;
        if(n>=9){
            ItemStack previous=p.getInventory().getItem(8);
            p.getInventory().setItem(8,p.getInventory().getItem(n));
            p.getInventory().setItem(n,previous);
        }
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(p.getInventory().selected));
        p.containerMenu.broadcastChanges();
    }
    static void empty(ServerPlayer p){
        for(int i=0;i<9;i++)if(p.getInventory().getItem(i).isEmpty()){
            p.getInventory().selected=i;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(i));
            return;
        }
        bad("test hotbar full");
    }
    static void face(ServerPlayer p,Entity e){
        var l=p.serverLevel();
        for(int radius:new int[]{2,1})for(int i=0;i<16;i++){
            double a=i*Math.PI/8;
            Vec3 dz=new Vec3(Math.sin(a)*radius,0,Math.cos(a)*radius);
            for(int y:new int[]{0,1,-1}){
                var dest=e.position().add(dz).add(0,y,0);var at=BlockPos.containing(dest);
                if(l.getBlockState(at.below()).getCollisionShape(l,at.below()).isEmpty()||
                    !l.noCollision(p,p.getBoundingBox().move(dest.subtract(p.position()))))continue;
                p.teleportTo(l,dest.x,dest.y,dest.z,(float)(180-Math.toDegrees(a)),(float)(13+22*y));
                p.fallDistance=0;
                if(p.canInteractWithEntity(e,0)&&p.hasLineOfSight(e))return;
            }
        }
        bad("no stance for "+e);
    }
    static QixiaElder guest(ServerPlayer p){
        var list=p.level().getEntitiesOfClass(QixiaElder.class,p.getBoundingBox().inflate(81),QixiaElder::rescued);
        if(list.size()>1)bad("duplicate white cat");return list.isEmpty()?null:list.getFirst();
    }
    static void track(ServerPlayer p,LivingEntity who){
        if(who==null||!who.isAlive()||who.level()!=p.level())return;
        if(p.distanceToSqr(who)>3.0*3.0||p.distanceToSqr(who)<1.68*1.68)face(p,who);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,who.position().add(0,who.getBbHeight()*.58,0));
    }
    static void talk(ServerPlayer p,Entity npc){
        log("interaction "+npc.getName().getString()+" "+p.getMainHandItem().getItem()+" "+p.interactOn(npc,InteractionHand.MAIN_HAND));
    }
    static void build(ServerPlayer p){
        var l=p.serverLevel();
        var hit=new BlockHitResult(Vec3.atBottomCenterOf(porch),Direction.UP,porch.below(),false);
        p.getMainHandItem().getItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit));
    }
    static void tick(ServerPlayer p){
        var l=p.serverLevel();late++;
        if(late>1100){bad("home phase "+phase+" stalled");return;}
        if(phase==6){
            if(late==2){l.setDayTime(1100);l.setWeatherParameters(12000,0,false,false);}
            if(late==45){
                check(count(p,QixiaItems.FATHER_NOTE.get())==1,"letter missing after travel");
                check(l.getEntitiesOfClass(QixiaElder.class,p.getBoundingBox().inflate(180)).isEmpty(),"elder at villa");
                var old=Set.of("qixia_seven_hall","qixia_duel_stage","qixia_blood_altar","qixia_lava_rift","qixia_qilin_terrace","hub");
                check(QixiaScenery.refs().stream().noneMatch(s->old.contains(s.path())),"old map point");
                check(Collections.disjoint(QixiaRoads.topologyNodes(),old),"old map route");
                log("map clean "+QixiaScenery.refs().size()+" sites, "+QixiaRoads.topologyNodes().size()+" road stops");
                shot=802;
            }
            if(late<80)return;
            if(!(JianghuPosts.member(l,JianghuRoster.hero(QixiaIdentity.HONGMAO)) instanceof QixiaHeroEntity actor)){
                if(late%100==0)log("waiting for roster "+JianghuPosts.report(l));
                return;
            }
            hong=actor;face(p,hong);hand(p,QixiaItems.FATHER_NOTE.get());log("actual Hongmao at "+hong.position());phase=61;late=0;
        }else if(phase==61){
            if(late%4==1)track(p,hong);
            if(late==13)shot=803;
            if(late==26){
                talk(p,hong);
                check(count(p,QixiaItems.SON_NOTE.get())==1&&count(p,QixiaItems.FATHER_NOTE.get())==0,"missing reply");
                check(QixiaPlayerData.flag(p,QixiaMeetings.INTRO),"missing chapter");
                if(!UnionEndReel.on){
                    QixiaPlayerData.setIdentity(p,QixiaIdentity.LANTU);
                    check(QixiaPlayerData.flag(p,QixiaMeetings.INTRO),"choosing a path erased the delivered letter");
                }
                log("delivered to real Hongmao and gained main story flag");
            }
            if(late==44)shot=804;
            if(late>=65&&!p.getCooldowns().isOnCooldown(QixiaItems.MIRROR.get())){
                hand(p,QixiaItems.MIRROR.get());QixiaItems.MIRROR.get().use(l,p,InteractionHand.MAIN_HAND);
                log("home returned "+p.level().dimension().location()+" "+p.position());phase=7;late=0;
            }
        }else if(phase==7){
            if(late<112)return;
            check(l.dimension()==Level.END&&EndVow.step(p)==EndVisitor.COMPLETE,"re-entry");
            white=guest(p);if(white==null)return;
            face(p,white);hand(p,QixiaItems.SON_NOTE.get());phase=8;late=0;
        }else if(phase==8){
            if(late%4==1)track(p,white);
            if(late==10)shot=805;
            if(late==20){
                talk(p,white);
                check(count(p,QixiaItems.SON_NOTE.get())==0&&count(p,QixiaItems.BAMBOO.get())==1,"bamboo sword reward");
            }
            if(late==39)shot=806;
            if(late==50){
                empty(p);p.setShiftKeyDown(true);talk(p,white);p.setShiftKeyDown(false);
                check(count(p,QixiaItems.HOME_CALL.get())==1,"invitation missing");hand(p,QixiaItems.HOME_CALL.get());
            }
            if(late==63)shot=807;
            if(late==79){
                var w=l.getServer().overworld();
                // A floating test plot in an empty slice of our isolated world.
                for(int x=-17;x<18;x++)for(int z=-16;z<18;z++){
                    var top=porch.offset(x,-1,z);
                    if(!w.getBlockState(top).isAir()){bad("QA plot not clear");return;}
                    w.setBlock(top,Blocks.GRASS_BLOCK.defaultBlockState(),2);
                    w.setBlock(top.below(),Blocks.DIRT.defaultBlockState(),2);
                }
                w.setDayTime(800);w.setWeatherParameters(12000,0,false,false);
                p.teleportTo(w,porch.getX()+.5,porch.getY(),porch.getZ()+3.6,180,24);p.fallDistance=0;
                late=0;phase=9;
            }
        }else if(phase==9){
            if(late==30){
                hand(p,QixiaItems.HOME_CALL.get());
                BlockPos obstacle=porch.offset(2,0,-3);
                l.setBlockAndUpdate(obstacle,Blocks.COBBLESTONE.defaultBlockState());build(p);
                check(l.getBlockState(obstacle).is(Blocks.COBBLESTONE)&&count(p,QixiaItems.HOME_CALL.get())==1,"build overwrote block");
                l.removeBlock(obstacle,false);
            }
            if(late==49)build(p);
            if(late==60)shot=808;
            if(late==72){
                build(p);
                check(count(p,QixiaItems.HOME_CALL.get())==0,"confirmation");
                p.teleportTo(l,porch.getX()+3.9,porch.getY(),porch.getZ()+9.5,164,-8);
                phase=10;late=0;
            }
        }else if(phase==10){
            if(late==21||late==63||late==114||late==152||late==216||late==254)shot=809+delay++;
            if(late%50==0){
                var plan=BambooHome.plan(porch);
                var missing=plan.stream().filter(part->!l.getBlockState(part.p()).is(part.state().getBlock())).toList();
                log("bamboo progress "+(plan.size()-missing.size())+"/"+plan.size()+" next="+(missing.isEmpty()?"done":missing.getFirst()));
                if(missing.isEmpty()&&late>=300){
                    white=guest(p);check(white!=null,"guest not in overworld");if(white==null)return;
                    check(p.getServer().getLevel(Level.END).getEntitiesOfClass(QixiaElder.class,
                            new AABB(new BlockPos(0,64,0)).inflate(118),QixiaElder::rescued).isEmpty(),"second guest");
                    p.teleportTo(l,porch.getX()+8.25,porch.getY(),porch.getZ()+9,148,-7);
                    phase=11;late=0;
                }
            }
        }else if(phase==11){
            if(late==16)shot=815;
            if(late==35){
                face(p,white);empty(p);p.setHealth(7f);
                talk(p,white);float healed=p.getHealth();talk(p,white);check(healed>7&&p.getHealth()==healed,"healing or cooldown");
                log("healed "+healed+" invitation and round trip OK");
            }
            if(late==50)shot=816;
            if(late==76){
                p.teleportTo(l,porch.getX()+.5,porch.getY()+1,porch.getZ()-.9,180,5);
            }
            if(late==103)shot=817;
            if(late==127){desc="survivor, invitation, home, letter, reply, rescue, portal, aid";finished=true;}
        }
    }
}