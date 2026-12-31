package com.guoman.dimension.client.chord;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import com.guoman.dimension.volumes.qixia.chord.*;
import com.guoman.dimension.volumes.qixia.chord.SwordPackets.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.chord.Chord.*;

@EventBusSubscriber(modid=GuomanMod.MOD_ID,value=Dist.CLIENT)
public final class GatherView {
    private GatherView(){}
    static final Map<Integer,Ring> rings=new LinkedHashMap<>();
    static ClientLevel level;
    static int wound,hold;
    private static int waiting=-1,group;
    private static boolean captured;
    static final class Ring {
        Frame f;
        long tick;
        Ring(Frame data){update(data);}
        void update(Frame data){
            f=data;tick=level.getGameTime();
        }
        float time(float part){
            return f.age()+Math.clamp(level.getGameTime()-tick+part,0f,f.kind()==HIT?10f:6f);
        }
        int local(){
            var p=Minecraft.getInstance().player;
            return p==null?-1:f.index(p.getId());
        }
        Vec3 point(float part){
            Entity enemy=level.getEntity(f.target());
            return enemy!=null && f.kind()!=HIT ? enemy.getPosition(part).add(0,enemy.getBbHeight()*.5,0):f.aim();
        }
    }
    private static void clear(){
        SkyLens.reset();
        rings.clear();wound=hold=group=0;level=null;
        waiting=-1;captured=false;
    }
    public static void receive(Frame f){
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || !mc.level.dimension().location().equals(f.world()))return;
        if(level!=mc.level){clear();level=mc.level;}
        if(f.kind()==WOUND){wound=f.age();return;}
        if(f.kind()==STOP){
            rings.remove(f.group());if(SkyLens.group==f.group())SkyLens.stop();
            if(group==f.group()){hold=0;group=0;}
            return;
        }
        Ring r=rings.get(f.group());
        if(r==null){r=new Ring(f);rings.put(f.group(),r);}else r.update(f);
        if(f.kind()==FLIGHT && r.local()>=0)SkyLens.open(r);
    }
    static Ring local(){
        for(Ring r:rings.values())if(r.local()>=0)return r;
        return null;
    }
    static Ring offer(){
        var p=Minecraft.getInstance().player;
        if(p==null || wound>0)return null;
        Ring best=null;double nearest=RANGE*RANGE;
        for(Ring r:rings.values()){
            if(r.f.kind()!=INVITE || r.f.seats().isEmpty() || r.f.seats().size()>=LIMIT || r.f.target()==p.getId())continue;
            double d=p.distanceToSqr(r.f.seats().getFirst().feet());
            if(d<=nearest && (d<nearest || best==null)){best=r;nearest=d;}
        }
        return best;
    }
    static boolean sword(){
        var p=Minecraft.getInstance().player;
        return p!=null && QixiaWeaponGrades.swordIdentity(p.getMainHandItem())!=null;
    }
    public static float resistance(Entity entity,float part){
        if(level==null || entity.level()!=level)return 0;
        for(Ring r:rings.values())if(r.f.kind()==FLIGHT && r.f.guarding() && r.f.target()==entity.getId())
            return (float)ease((r.time(part)-LIFT)/10.);
        return 0;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){clear();}
    private static void request(int kind,int number){
        PacketDistributor.sendToServer(new Intent((byte)kind,number));
    }
    // Read vanilla's remappable swap action before Minecraft.handleKeybinds and Epic Fight.
    // Consume a click only in context. Never create a second competing binding for F.
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void input(ClientTickEvent.Pre event){
        var mc=Minecraft.getInstance();var p=mc.player;
        if(level!=null && level!=mc.level)clear();
        if(p==null || mc.level==null || mc.screen!=null || p.isSpectator() || !p.isAlive())return;
        var key=mc.options.keySwapOffhand;
        boolean sneak=p.isShiftKeyDown() || mc.options.keyShift.isDown();
        Ring own=local(),near=offer();
        if(!captured && own==null && (!sword() || (!sneak && near==null)))return;
        if(!key.consumeClick())return;
        while(key.consumeClick()){}
        if(captured)return;
        captured=true;
        if(own!=null){
            group=own.f.group();
            if(own.f.kind()==INVITE)waiting=LEAVE;
            else if(own.f.kind()==FLIGHT && sneak){waiting=LEAVE;hold=1;}
        }else if(sneak){waiting=ASK;group=0;}
        else if(near!=null){waiting=JOIN;group=near.f.group();}
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();var p=mc.player;
        if(mc.level==null || p==null || (level!=null && mc.level!=level)){clear();return;}
        if(!mc.options.keySwapOffhand.isDown())captured=false;
        if(mc.isPaused())return;
        if(wound>0)wound--;
        rings.values().removeIf(r->mc.level.getGameTime()-r.tick>(r.f.kind()==HIT?22:35));
        if(SkyLens.group!=0 && (!rings.containsKey(SkyLens.group)||!p.isAlive()))SkyLens.stop();
        if(waiting>=0){
            // LocalPlayer sends PRESS_SHIFT_KEY earlier in the tick.
            request(waiting,group);waiting=-1;
        }
        if(hold>0){
            Ring own=local();
            if(own==null || own.f.kind()!=FLIGHT || own.f.group()!=group || !captured || mc.screen!=null
                  || !(p.isShiftKeyDown()||mc.options.keyShift.isDown())){
                request(WITHDRAW,group);hold=0;
            }else{
                // A jittery connection can compress the two requests into fewer server ticks.
                // Keep confirming only while the physical key is still held.
                if(hold>=HOLD+1 && (hold-HOLD-1)%3==0)request(BREAK,group);
                hold++;
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void block(InputEvent.InteractionKeyMappingTriggered e){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return;
        var own=local();
        if(own!=null && (own.f.kind()==FLIGHT || own.f.kind()==HIT && own.f.age()<TOUCH) || wound>0 && (e.isAttack() || e.isUseItem()
                && BrokenMeridians.weapon(mc.player.getItemInHand(e.getHand())))){
            e.setSwingHand(false);e.setCanceled(true);
        }
    }
}
