package com.guoman.dimension.volumes.qixia;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.npc.NpcStance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.CourtPath.ORIGIN;
import static com.guoman.dimension.volumes.qixia.fx.BladeSignal.*;

@EventBusSubscriber(modid="guoman")
public final class ParasolCourt {
    public static final String TAG="guoman_parasol_duel";
    private static final String REWARD="qixia:silk_victory";
    static final BlockPos BELL=QixiaScenery.UMBRELLA_COURT.offset(-2,3,10);
    private static ParasolCourt live;
    private static long next;
    private final ServerLevel w;
    private final Mob[] cast=new Mob[3];
    private final Map<UUID,Long> contacts=new HashMap<>();
    private final Set<UUID> helpers=new HashSet<>();
    private final ServerBossEvent meter=new ServerBossEvent(Component.literal("伞坊之战"),BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.NOTCHED_10);
    private int tick,breach;
    private final int goal;
    private boolean won;
    private String line="迎战黑小虎 · 近战或飞伞破势";
    private ParasolCourt(ServerLevel w){
        this.w=w;goal=switch(w.getDifficulty()){case PEACEFUL,EASY->3;case NORMAL->5;case HARD->7;};
    }
    private static boolean actor(Entity e){return e!=null&&e.getTags().contains(TAG);}
    @SubscribeEvent public static void stale(EntityJoinLevelEvent e){
        if(!e.getLevel().isClientSide()&&e.loadedFromDisk()&&actor(e.getEntity()))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void bell(PlayerInteractEvent.RightClickBlock e){
        var p=e.getEntity();var l=p.level();
        if(l.dimension()!=QixiaDimension.DIMENSION||!e.getPos().equals(BELL)||!l.getBlockState(BELL).is(Blocks.BELL)||p.isSpectator())return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.sidedSuccess(l.isClientSide));
        if(!(p instanceof ServerPlayer sp)||p.distanceToSqr(Vec3.atCenterOf(BELL))>36)return;
        if(l.getDifficulty()==Difficulty.PEACEFUL||p.isShiftKeyDown()){
            if(live==null)((BellBlock)Blocks.BELL).attemptToRing(p,l,BELL,null);
            else sp.displayClientMessage(Component.literal("伞阵正在交战，稍后可观演"),true);
            return;
        }
        start(sp);
    }
    static boolean start(ServerPlayer p){
        var world=p.serverLevel();
        if(world.dimension()!=QixiaDimension.DIMENSION || p.isSpectator() || world.getDifficulty()==Difficulty.PEACEFUL)return false;
        if(live!=null || next>world.getGameTime()){
            p.displayClientMessage(Component.literal(live!=null?"伞阵已开 · 请直接入场":"稍候，正在重整伞阵"),true);
            return false;
        }
        var match=new ParasolCourt(world);
        live=match;
        if(!match.add(0,"hero_hongmao")||!match.add(1,"hei_xiaohu")){
            match.close();return false;
        }
        match.meter.addPlayer(p);
        p.sendSystemMessage(Component.literal("§6伞坊之战  §f协助虹猫！攻击黑小虎破势，正面潜行空手接伞，撑伞可反弹。"));
        SilkParasol.cue(world,ORIGIN,"spiral",1,.78f);
        return true;
    }
    private boolean add(int i,String id){
        var type=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("guoman","qixia_"+id));
        if(!(type.create(w) instanceof Mob m) || !(m instanceof NpcStance))return false;
        cast[i]=m;
        m.addTag(TAG);m.setNoAi(true);m.setNoGravity(true);m.setCanPickUpLoot(false);
        // 临时演员仍沿用演出路径和无 AI 控制，但不再拥有伤害免疫。
        // 玩家主动攻击时，通用受击事件可以照常触发反击与 CP 仇恨。
        m.setPersistenceRequired();m.setInvulnerable(false);m.setSilent(true);
        m.getPersistentData().putBoolean("guoman:equipped08",true);
        for(var slot:EquipmentSlot.values())if(slot!=EquipmentSlot.BODY)m.setItemSlot(slot,ItemStack.EMPTY);
        move(i);
        return w.addFreshEntity(m);
    }
    private void move(int i){
        var m=cast[i];if(m==null)return;
        var f=CourtPath.at(i,tick);
        if(f==null){m.discard();cast[i]=null;return;}
        var p=f.point();
        if(won && i==1)p=ORIGIN.add(-3,0,0);
        m.setPos(p);m.setDeltaMovement(Vec3.ZERO);m.fallDistance=0;
        float yaw=f.yaw();
        if(i==1 && !won && ((tick>=74&&tick<=98)||(tick>=274&&tick<=299)||(tick>=484&&tick<=515))){
            var viewer=meter.getPlayers().stream().min(Comparator.comparingDouble(v->v.distanceToSqr(m))).orElse(null);
            if(viewer!=null)yaw=(float)Math.toDegrees(Math.atan2(m.getX()-viewer.getX(),viewer.getZ()-m.getZ()));
        }
        m.setYRot(yaw);m.setYBodyRot(yaw);m.setYHeadRot(yaw);m.setXRot(0);
        ((NpcStance)m).carryMode((byte)(-1-(won&&i==1?116:tick/6)));
    }
    private void equip(int i,boolean yes){
        var m=cast[i];if(m!=null)m.setItemInHand(InteractionHand.MAIN_HAND,yes?new ItemStack(QixiaItems.PARASOL.get()):ItemStack.EMPTY);
    }
    private void tell(String s){
        line=s;
        for(var p:meter.getPlayers())p.displayClientMessage(Component.literal(s),true);
    }
    private void throwAt(int i,LivingEntity v,boolean keep){
        Mob a=cast[i];
        if(a==null||v==null)return;
        ItemStack it=a.getMainHandItem();if(!it.is(QixiaItems.PARASOL.get()))return;
        var start=a.position().add(0,a.getBbHeight()*.58,0);
        Vec3 d=v.getBoundingBox().getCenter().subtract(start);
        double speed=(v==cast[1])?.67:.60+w.getDifficulty().getId()*.08;
        double len=d.length()/speed;
        Vec3 aim=d.add(0,.011*len*len,0).normalize().scale(speed);
        a.swing(InteractionHand.MAIN_HAND,true);
        if(ParasolFlight.launch(a,it,start,aim,keep,true)!=null)equip(i,false);
    }
    static boolean attackable(ServerPlayer player,Entity e){
        return live!=null && !live.won && live.cast[1]==e && e!=null && live.w==player.level() && !player.isSpectator()
                && player.isAlive() && player.distanceToSqr(ORIGIN)<24*24;
    }
    static boolean opponent(ParasolFlight f,Entity e){
        if(live==null||f.level()!=live.w)return false;
        if(f.getOwner()==live.cast[0])return e==live.cast[1];
        if(f.getOwner()==live.cast[1])return e instanceof ServerPlayer p&&!p.isSpectator()&&p.distanceToSqr(ORIGIN)<24*24;
        return f.getOwner() instanceof ServerPlayer p&&attackable(p,e);
    }
    static boolean intercept(ParasolFlight f,Entity target,Vec3 impact){
        if(live==null||live.w!=f.level())return false;
        if(target==live.cast[1]&&f.getOwner()==live.cast[0]){
            live.equip(1,true);live.tell("黑小虎夺伞 · 逼近破势");f.discard();return true;
        }
        if(target==live.cast[1]&&f.getOwner() instanceof ServerPlayer p){
            strike(p,target,true);return false;
        }
        if(!(target instanceof ServerPlayer p)||live.cast[1]!=f.getOwner())return false;
        var face=f.getDeltaMovement().normalize().reverse();
        if(p.getViewVector(1).dot(face)<.18)return false;
        if(SilkParasol.blocking(p,p.getEyePosition().add(face))){
            SilkParasol.wear(p);
            var aim=live.cast[1].getBoundingBox().getCenter().subtract(impact);
            f.setOwner(p);f.setDeltaMovement(aim.add(0,.009*aim.lengthSqr(),0).normalize().scale(1.15));
            f.hurtMarked=true;f.hasImpulse=true;
            SilkParasol.cue(live.w,impact,"snap",.97f,1.16f);
            shape(live.w,BIND,impact,impact.add(face),0xffd66a,1.45f,9,1);
            live.tell("借力返伞 · 击中可破两重护势");return true;
        }
        if(p.isShiftKeyDown()&&p.getMainHandItem().isEmpty()){
            var it=f.getItem().copyWithCount(1);
            p.setItemInHand(InteractionHand.MAIN_HAND,it);
            p.inventoryMenu.broadcastChanges();
            f.discard();live.tell("空手接伞 · 对准黑小虎右键回掷");
            SilkParasol.cue(live.w,impact,"spiral",.78f,1.32f);
            return true;
        }
        return false;
    }
    static void strike(ServerPlayer p,Entity e,boolean ranged){
        if(!attackable(p,e))return;
        var q=live;long now=q.w.getGameTime();
        if(q.contacts.getOrDefault(p.getUUID(),-100L)>now)return;
        q.contacts.put(p.getUUID(),now+(ranged?5:11));
        q.helpers.add(p.getUUID());
        q.breach=Math.min(q.goal,q.breach+(ranged?2:1));
        var at=e.getBoundingBox().getCenter();
        q.cast[1].hurtTime=5;
        q.w.broadcastEntityEvent(e,(byte)2);
        shape(q.w,ranged?CRUSH:HIT,at,at.add(0,.8,0),0xffc856,1.35f,11,1);
        SilkParasol.cue(q.w,at,"snap",1,.86f);
        if(q.breach==q.goal){
            q.won=true;q.equip(1,false);q.tell("护势尽破 · 蓝兔接应，护送虹猫退场");
            if(q.tick<532)q.tick=531;
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void hit(AttackEntityEvent event){
        if(!actor(event.getTarget()))return;
        event.setCanceled(true);
        if(event.getEntity() instanceof ServerPlayer p && p.canInteractWithEntity(event.getTarget(),0)
                && p.hasLineOfSight(event.getTarget()) && p.getAttackStrengthScale(.5f)>.56f){
            strike(p,event.getTarget(),false);
            p.resetAttackStrengthTicker();p.swing(InteractionHand.MAIN_HAND,true);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void guard(LivingIncomingDamageEvent e){
        if(actor(e.getEntity())){e.setCanceled(true);return;}
        if(!(e.getEntity() instanceof ServerPlayer p)||!(e.getSource().getDirectEntity() instanceof LivingEntity src)
                ||!SilkParasol.blocking(p,src.getEyePosition())||p.getTicksUsingItem()<3
                ||e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD))return;
        e.setCanceled(true);SilkParasol.wear(p);
        shape(p.serverLevel(),BLOCK,p.getEyePosition(),src.getEyePosition(),0xff93cf,.83f,7,0);
        SilkParasol.cue(p.serverLevel(),p.position(),"snap",.6f,1.2f);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void interact(PlayerInteractEvent.EntityInteract event){
        if(actor(event.getTarget())){event.setCanceled(true);event.setCancellationResult(InteractionResult.PASS);}
    }
    static int frame(ServerLevel level){return live!=null&&level==live.w?live.tick:-1;}
    static int progress(ServerLevel level){return live!=null&&level==live.w?live.breach:-1;}
    private void tick(){
        for(var p:List.copyOf(meter.getPlayers()))if(p.isRemoved()||!p.isAlive()||p.level()!=w||p.isSpectator()||p.distanceToSqr(ORIGIN)>24*24)meter.removePlayer(p);
        for(var p:w.players())if(!p.isSpectator()&&p.isAlive()&&p.distanceToSqr(ORIGIN)<22*22)meter.addPlayer(p);
        if(meter.getPlayers().isEmpty()||cast[1]==null||!cast[1].isAlive()||w.getDifficulty()==Difficulty.PEACEFUL){close();return;}
        ++tick;
        if(tick==532)add(2,"hero_lantu");
        for(int i=0;i<3;i++)move(i);
        if(!won)switch(tick){
            case 60,264,475->{
                equip(1,true);tell("飞伞将至 · 面向黑小虎潜行接伞或撑伞");
                var a=cast[1].getBoundingBox().getCenter();
                shape(w,FOCUS,a,a.add(0,.75,0),0xab63ff,1.2f,20,tick);
                SilkParasol.cue(w,a,"spiral",.92f,.76f);
            }
            case 93,294,510->{
                var p=meter.getPlayers().stream().min(Comparator.comparingDouble(v->v.distanceToSqr(cast[1]))).orElse(null);
                throwAt(1,p,true);tell("旋伞破空 · 接伞回掷或躲开捡伞");
            }
            case 365->{equip(0,true);tell("虹猫取伞 · 掩护虹猫突进");}
            case 443->{throwAt(0,cast[1],false);tell("合伞突刺 · 防备夺伞");}
            case 532->tell("蓝兔来援 · 趁撤离前合击破势");
            case 78,105,112,184,229,247,317,425,432,605,621->{
                if(cast[0]!=null){
                    var a=cast[tick>=605&&cast[2]!=null?2:0].getBoundingBox().getCenter();
                    var b=cast[1].getBoundingBox().getCenter();
                    shape(w,BIND,a,b,0xffc642,1.28f,10,tick);
                    SilkParasol.cue(w,a,"shock",.86f,1+tick%6*.05f);
                }
            }
        }
        if(!won && tick>=475 && tick<510 && tick%5==0){
            // The violet light contracts onto the raised parasol before the last cast.
            var a=cast[1].getBoundingBox().getCenter().add(0,.29,0);
            double f=(510-tick)/35.0, angle=tick*.43;
            for(int i=0;i<2;i++,angle+=Math.PI){
                var u=new Vec3(Math.cos(angle),Math.sin(angle),.19);
                shape(w,ARC,a.add(u.scale(1.6*f+.25)),a.add(u.scale(.13)),i==0?0xcd78ff:0xf7e4ff,.91f,7,tick+i);
            }
            if(tick==495){
                tell("紫电聚伞 · 正面接伞，或侧身闪避");
                SilkParasol.cue(w,a,"spiral",.85f,1.35f);
            }
        }
        if(tick==631&&cast[2]!=null){
            tell(won?"蓝兔接应 · 虹猫脱险":"蓝兔接应 · 黑小虎护势未破");
            shape(w,HALO,cast[2].position(),cast[0].position().add(0,1.9,0),0x9afaff,1.14f,16,3);
            SilkParasol.cue(w,cast[2].position(),"hiss",.77f,1.16f);
        }
        if(tick==554&&cast[2]!=null){
            var a=cast[2].getBoundingBox().getCenter();
            shape(w,HALO,a,a.add(0,1,0),0x71f3ff,1.65f,15,0);
        }
        meter.setProgress(1f-(float)breach/goal);
        meter.setName(Component.literal("伞坊之战 · "+line+"  "+breach+"/"+goal));
        if(tick>=689){
            for(var p:meter.getPlayers()){
                boolean helped=won&&helpers.contains(p.getUUID());
                p.sendSystemMessage(Component.literal(helped?"§6合力破势 · 救援成功":won?"§b援手已至 · 虹猫脱险":"§7蓝兔带走虹猫，未能破势。可再次敲钟。"));
                if(helped&&!p.getPersistentData().getBoolean(REWARD)){
                    p.getPersistentData().putBoolean(REWARD,true);
                    var prize=new ItemStack(QixiaItems.PARASOL.get());
                    if(!p.getInventory().add(prize))p.drop(prize,false);
                    p.giveExperiencePoints(18);
                }
            }
            close();
        }
    }
    private void close(){
        for(var a:cast)if(a!=null)a.discard();
        meter.removeAllPlayers();live=null;next=w.getGameTime()+160;
    }
    @SubscribeEvent public static void server(ServerTickEvent.Post event){
        if(live!=null&&live.w.getServer()==event.getServer())live.tick();
    }
    @SubscribeEvent public static void stop(ServerStoppingEvent e){if(live!=null)live.close();next=0;}
}
