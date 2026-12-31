package com.guoman.dimension.volumes.qixia.chord;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import com.guoman.dimension.volumes.qixia.combat.CombatStroke;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.neoforge.event.tick.*;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;

import static com.guoman.dimension.volumes.qixia.chord.Chord.*;
import static com.guoman.dimension.volumes.qixia.chord.SwordPackets.*;

/** Live multiplayer cast. Every mutation is on the server thread. No seats, flags, actions or clocks
 * from the seven tokens, replay desk, preview cameras or scripted NPC ultimate are reused. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class Gathering {
    private static final String WOUNDED="qixia:chord_wound";
    private static final Map<Integer,Gathering> GROUPS=new LinkedHashMap<>();
    private static final Map<UUID,Gathering> MEMBERS=new HashMap<>(), LOCKS=new HashMap<>();
    private static int serial;
    private final int id=++serial;
    private final ServerLevel level;
    private final LivingEntity enemy;
    private final ArrayList<SwordSeat> team=new ArrayList<>(LIMIT);
    private final Set<UUID> viewers=new HashSet<>();
    private final String title;
    private final boolean guard;
    private final float heading;
    private Vec3 sky,aim;
    private int age;
    private byte stage=INVITE;
    private boolean closed;

    private Gathering(ServerPlayer p, LivingEntity target){
        level=p.serverLevel();enemy=target;aim=target.getBoundingBox().getCenter();sky=aim;
        heading=(float)Math.atan2(p.getZ()-target.getZ(),p.getX()-target.getX());
        String text=target.getDisplayName().getString();
        title=text.substring(0,Math.min(64,text.length()));
        guard=Judgement.defends(enemy);
        GROUPS.put(id,this);LOCKS.put(target.getUUID(),this);add(p);
    }
    private ServerPlayer leader(){return team.getFirst().player;}
    private SwordSeat find(ServerPlayer p){
        for(SwordSeat seat:team)if(seat.player==p)return seat;
        return null;
    }
    public static int group(ServerPlayer p){
        var g=MEMBERS.get(p.getUUID());return g==null ? 0 : g.id;
    }
    public static int wound(ServerPlayer p){return p.getPersistentData().getInt(WOUNDED);}
    public static boolean charging(ServerPlayer p){return SwordSeat.leased(p);}
    public static boolean bound(ServerPlayer p){return wound(p)>0 || charging(p);}
    public static boolean bracing(LivingEntity npc){
        var g=LOCKS.get(npc.getUUID());
        return g!=null && g.enemy==npc && g.guard && g.stage==FLIGHT && g.age>=LIFT;
    }
    private static void note(ServerPlayer p,String message){
        if(p.connection!=null)p.displayClientMessage(Component.literal(message).withStyle(ChatFormatting.GOLD),true);
    }
    private static void send(ServerPlayer p,Frame f){
        if(p.connection!=null && !p.isRemoved())PacketDistributor.sendToPlayer(p,f);
    }
    private static void injuryHud(ServerPlayer p,int ticks){
        send(p,new Frame(p.level().dimension().location(),WOUND,0,ticks,0,"",Vec3.ZERO,Vec3.ZERO,0,false,List.of()));
    }
    private static void injure(ServerPlayer p,boolean connected){
        p.stopUsingItem(); p.getPersistentData().putInt(WOUNDED,INJURY);
        if(p.isAlive())p.setHealth(Math.min(p.getHealth(),p.getMaxHealth()*.2f));
        if(connected){
            injuryHud(p,INJURY);
            note(p,"剑势逆冲 · 重伤三十秒，暂不能出招、运功或回气");
        }
    }
    private Frame frame(byte kind){
        return new Frame(level.dimension().location(),kind,id,age,enemy.getId(),title,aim,sky,heading,guard,
            team.stream().map(SwordSeat::state).toList());
    }
    private boolean invited(ServerPlayer p){
        return p.level()==level && p.isAlive() && p!=enemy && !p.isSpectator()
            && p.distanceToSqr(leader())<=RANGE*RANGE;
    }
    private void publish(){
        var f=frame(stage);
        var was=new HashSet<>(viewers);
        viewers.clear();
        for(ServerPlayer p:level.players()){
            boolean inside=find(p)!=null || (stage==INVITE ? invited(p) && !MEMBERS.containsKey(p.getUUID())
                    && !LOCKS.containsKey(p.getUUID()) : p.distanceToSqr(aim)<=160*160 || p.distanceToSqr(sky)<=160*160);
            if(inside){viewers.add(p.getUUID());send(p,f);}
            else if(was.contains(p.getUUID()))send(p,frame(STOP));
        }
    }
    private void add(ServerPlayer p){
        team.add(new SwordSeat(p));MEMBERS.put(p.getUUID(),this);
        publish();
    }
    private void sound(SoundEvent sound,float volume,float pitch){
        level.playSound(null,aim.x,aim.y,aim.z,sound,SoundSource.PLAYERS,volume,pitch);
    }
    private static void ask(ServerPlayer p){
        if(!p.isShiftKeyDown() || MEMBERS.containsKey(p.getUUID()) || LOCKS.containsKey(p.getUUID()))return;
        if(!SwordSeat.ready(p)){note(p,wound(p)>0?"重伤未愈，暂不能邀剑":"请持七剑之一，收招后再邀剑");return;}
        LivingEntity target=Judgement.sight(p);
        if(target==null){note(p,"请对准百格内可攻击的目标");return;}
        if(LOCKS.containsKey(target.getUUID()) || MEMBERS.containsKey(target.getUUID())){
            note(p,"此人已在剑阵中");return;
        }
        new Gathering(p,target);
    }
    public static void key(ServerPlayer p,Intent msg){
        if(!p.isAlive() || p.isRemoved() || p.isSpectator())return;
        if(msg.action()==ASK){ask(p);return;}
        Gathering g=GROUPS.get(msg.group());
        if(g==null || g.closed || g.level!=p.level())return;
        var seat=g.find(p);
        if(msg.action()==JOIN){
            if(g.stage!=INVITE || g.team.size()>=LIMIT || MEMBERS.containsKey(p.getUUID())
                    || LOCKS.containsKey(p.getUUID()) || !g.invited(p) || !Judgement.allowed(p,g.enemy))return;
            if(!SwordSeat.ready(p)){note(p,"请持七剑之一，收招后加入");return;}
            g.add(p);return;
        }
        if(seat==null)return;
        if(msg.action()==LEAVE){
            if(g.stage==INVITE){g.leave(p,false,true);return;}
            if(g.stage==FLIGHT && p.isShiftKeyDown() && seat.breaking<0)seat.breaking=g.age;
        }else if(msg.action()==BREAK && g.stage==FLIGHT && seat.breaking>=0 && p.isShiftKeyDown()
                && g.age-seat.breaking>=HOLD){
            g.leave(p,true,true);
        }else if(msg.action()==WITHDRAW)seat.breaking=-1;
    }
    private void leave(ServerPlayer p,boolean forced,boolean connected){
        var seat=find(p);
        if(seat==null || closed)return;
        boolean host=seat==team.getFirst();
        team.remove(seat);MEMBERS.remove(p.getUUID(),this);
        if(stage==HIT){
            // The hit is final. Do not renumber seats midway through the seven landing ticks.
            SwordSeat.release(p,true,connected);
            if(connected)send(p,frame(STOP));
            viewers.remove(p.getUUID());
            end(null);
            return;
        }
        if(stage==FLIGHT){
            SwordSeat.release(p,true,connected);
            if(forced)injure(p,connected);
        }
        if(connected)send(p,frame(STOP));
        viewers.remove(p.getUUID());
        if(team.isEmpty() || (host && stage==INVITE) || (stage==FLIGHT && team.size()<2)){
            end(stage==FLIGHT?"剑阵不足两人，已安全收势":"邀剑已结束");
        }else if(stage!=HIT)publish();
    }
    private void end(String reason){
        if(closed)return;
        closed=true;GROUPS.remove(id);LOCKS.remove(enemy.getUUID(),this);
        var finish=frame(STOP);
        for(ServerPlayer p:level.players())if(viewers.contains(p.getUUID()))send(p,finish);
        for(SwordSeat seat:team){
            var p=seat.player;
            MEMBERS.remove(p.getUUID(),this);
            SwordSeat.release(p,stage==FLIGHT || stage==HIT && age<TOUCH,true);
            if(reason!=null)note(p,reason);
        }
        viewers.clear();team.clear();
    }
    private void launch(){
        if(team.size()<2){
            var seat=team.getFirst();
            boolean hit=seat.previousHit==seat.player.getLastHurtMobTimestamp() && SwordSeat.ready(seat.player)
                    && Judgement.single(seat.player,enemy);
            end(hit?"无人应剑 · 普通一击":"无人应剑 · 保持普通攻击");
            return;
        }
        stage=FLIGHT;age=0;
        double y=aim.y;
        for(SwordSeat seat:team)y=Math.max(y,seat.player.getY());
        sky=new Vec3(aim.x,Math.min(level.getMaxBuildHeight()-13,y+16+team.size()*1.75),aim.z)
                .add(radial(heading).scale(16.5));
        for(SwordSeat seat:team){
            seat.launch();
            if(seat.player.connection!=null)seat.player.displayClientMessage(Component.empty(),true);
        }
        sound(SoundEvents.TRIDENT_RIPTIDE_2.value(),1.15f,1.25f);
        publish();
    }
    private void tick(){
        if(closed)return;
        if(stage==HIT){
            ++age;
            if(age<=TOUCH)for(int i=0;i<team.size();i++){
                SwordSeat s=team.get(i);
                if(s.player.isAlive() && s.player.level()==level && !s.player.isRemoved())
                    s.move(sky,aim,age,team.size(),i,heading);
                if(age==TOUCH)SwordSeat.release(s.player,false,true);
            }
            if(age==TOUCH)publish();
            if(age>=END)end(null);
            return;
        }
        if(!Judgement.allowed(leader(),enemy)){end("目标已离场 · 收势");return;}
        // Iterate a snapshot: the leader may change or the whole group may disperse.
        for(SwordSeat s:List.copyOf(team)){
            ServerPlayer p=s.player;
            if(p.level()!=level || p.isRemoved() || !p.isAlive() || p.isSpectator()
                    || !s.equipped() || !Judgement.allowed(p,enemy)
                    || stage==INVITE && (!invited(p) || !SwordSeat.ready(p))){
                leave(p,stage==FLIGHT,!p.isRemoved());
                if(closed)return;
            }
        }
        aim=enemy.getBoundingBox().getCenter();
        ++age;
        if(stage==INVITE){
            if(team.size()==LIMIT || age>=CALL)launch();
            else if(age%4==0)publish();
            return;
        }
        int count=team.size();
        for(int i=0;i<count;i++){
            SwordSeat seat=team.get(i);
            if(seat.breaking>=0 && !seat.player.isShiftKeyDown())seat.breaking=-1;
            seat.move(sky,aim,age,count,i,heading);
        }
        if(guard && enemy instanceof Mob mob && age>=LIFT){
            if(age==LIFT)CombatStroke.cancel(enemy);
            if((age-LIFT)%10==0)Judgement.guard(mob,count);
            mob.getLookControl().setLookAt(sky.x,sky.y,sky.z,60f,60f);
        }
        if(age==LIFT)sound(SoundEvents.BEACON_POWER_SELECT,1.05f,1.6f);
        if(age==FOCUS)sound(SoundEvents.TRIDENT_THUNDER.value(),1.1f,1.65f);
        if(age==FALL)sound(SoundEvents.TRIDENT_RIPTIDE_3.value(),1.35f,.90f);
        if(age>=STRIKE){
            // Resolve exactly once, prior to any death, clone or rewards callbacks.
            stage=HIT;
            ServerPlayer finisher=leader();
            publish();
            sound(SoundEvents.GENERIC_EXPLODE.value(),1.6f,.87f);
            sound(SoundEvents.AMETHYST_BLOCK_BREAK,2f,.72f);
            Judgement.land(finisher,enemy,count);
        }else if(age%3==0 || age==FALL || age==FOCUS)publish();
    }

    @SubscribeEvent public static void tick(ServerTickEvent.Post event){
        for(var g:List.copyOf(GROUPS.values()))if(g.level.getServer()==event.getServer())g.tick();
    }
    @SubscribeEvent public static void online(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        int left=wound(p);
        if(left<=0 || !p.isAlive() || p.isRemoved())return;
        if(--left<=0){
            p.getPersistentData().remove(WOUNDED);
            note(p,"气脉已通 · 可以出招了");
        }else p.getPersistentData().putInt(WOUNDED,left);
        if(left%20==0)injuryHud(p,left);
    }
    private static void exit(ServerPlayer p,boolean connected){
        var g=MEMBERS.get(p.getUUID());
        if(g!=null)g.leave(p,true,connected);
        var aimed=LOCKS.get(p.getUUID());
        if(aimed!=null && aimed.stage!=HIT)aimed.end("目标已离场 · 收势");
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getEntity() instanceof ServerPlayer p)exit(p,false);
    }
    @SubscribeEvent public static void change(PlayerEvent.PlayerChangedDimensionEvent event){
        if(event.getEntity() instanceof ServerPlayer p){
            exit(p,true);if(wound(p)>0)injuryHud(p,wound(p));
        }
    }
    @SubscribeEvent public static void clone(PlayerEvent.Clone event){
        if(event.getOriginal() instanceof ServerPlayer p && event.getEntity() instanceof ServerPlayer clone){
            exit(p,false);
            if(wound(p)>0)clone.getPersistentData().putInt(WOUNDED,wound(p));
        }
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event){
        if(event.getEntity() instanceof ServerPlayer p && wound(p)>0)injuryHud(p,wound(p));
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event){
        if(event.getEntity() instanceof ServerPlayer p){
            // Recovery from an unclean shutdown must not leave gravity disabled.
            SwordSeat.release(p,true,true);
            if(wound(p)>0)injuryHud(p,wound(p));
        }
    }
    @SubscribeEvent public static void shutdown(ServerStoppingEvent event){
        for(var g:List.copyOf(GROUPS.values()))if(g.level.getServer()==event.getServer())g.end(null);
    }
}
