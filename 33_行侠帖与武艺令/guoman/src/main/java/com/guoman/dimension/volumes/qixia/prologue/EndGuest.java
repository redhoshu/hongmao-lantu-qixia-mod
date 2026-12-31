package com.guoman.dimension.volumes.qixia.prologue;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.npc.QixiaElder;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import com.guoman.dimension.volumes.qixia.prologue.EndLedger.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.prologue.EndVisitor.*;

/** One saved residence per world. Live NPCs, client cameras and letters have separate lifetimes. */
public final class EndGuest {
    private EndGuest(){}
    private static final ChatFormatting GOLD=ChatFormatting.GOLD,JADE=ChatFormatting.AQUA;
    static void say(ServerPlayer p,String line,ChatFormatting style){
        p.sendSystemMessage(Component.literal(line).withStyle(style));
    }
    static boolean owner(ServerPlayer p,EndLedger b){return p.getUUID().equals(b.host);}
    static boolean safe(ServerLevel l,BlockPos p){
        if(!l.hasChunkAt(p)||!l.getWorldBorder().isWithinBounds(p))return false;
        var base=l.getBlockState(p.below());
        if(!base.isFaceSturdy(l,p.below(),Direction.UP)||!base.getFluidState().isEmpty()
                ||base.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
                ||base.is(net.minecraft.world.level.block.Blocks.CACTUS))return false;
        return l.getBlockState(p).isAir()&&l.getBlockState(p.above()).isAir();
    }
    private static BlockPos feet(ServerLevel l,BlockPos origin){
        if(safe(l,origin))return origin;
        for(int dist=1;dist<=4;dist++)for(int i=-dist;i<=dist;i++)for(int j=-dist;j<=dist;j++){
            if(Math.max(Math.abs(i),Math.abs(j))!=dist)continue;
            for(int y:new int[]{0,1,-1,2,-2}){
                var test=origin.offset(i,y,j);
                if(safe(l,test))return test;
            }
        }
        return null;
    }
    private static void greet(QixiaElder npc,ServerPlayer p){
        if(npc.getTarget()!=null)return;
        float look=(float)Math.toDegrees(Math.atan2(npc.getX()-p.getX(),p.getZ()-npc.getZ()));
        npc.setYRot(look);npc.setYBodyRot(look);npc.setYHeadRot(look);
        npc.getLookControl().setLookAt(p,65,45);
    }
    static void settle(ServerPlayer owner,EndLedger b,Entry e){
        if(b.host==null){b.host=owner.getUUID();b.setDirty();}
        if(owner(owner,b)&&b.residence==null){
            b.residence=e.landing;b.setDirty();
            maintain(owner.getServer(),b);
            if(b.elder!=null)greet(b.elder,owner);
        }
        givePost(owner,b,e);
        say(owner,"白猫会留在这里。空手潜行右键他，可邀他去主世界。",JADE);
    }
    static void move(EndLedger b,BlockPos door,BlockPos porch){
        if(b.elder!=null)b.elder.discard();
        b.elder=null;b.house=door;b.residence=porch;b.blocksBuilt=0;b.design=null;b.setDirty();
    }
    static void maintain(MinecraftServer server,EndLedger b){
        if(b.residence==null||b.host==null)return;
        ServerLevel l=server.getLevel(b.house==null?Level.END:Level.OVERWORLD);
        if(l==null)return;
        var elder=b.elder;
        long now=l.getGameTime();
        if(elder!=null&&(elder.isRemoved()||elder.level()!=l||!elder.isAlive())){
            if(!elder.isAlive()&&elder.isDeadOrDying()){
                b.restsUntil=now+600;b.setDirty();
            }
            if(elder.isAlive()&&!elder.isRemoved())elder.discard();
            b.elder=null;elder=null;
        }
        if(elder==null){
            if(now<b.restsUntil||!l.hasChunkAt(b.residence))return;
            if(l.players().stream().noneMatch(p->p.isAlive()&&b.residence.closerToCenterThan(p.position(),82)))return;
            var a=feet(l,b.residence);
            if(a==null)return;
            var actual=QixiaElder.TYPE.get().create(l);
            if(actual==null)return;
            actual.getPersistentData().putBoolean("guoman:end_survivor",true);
            actual.setPersistenceRequired();
            actual.setCanPickUpLoot(false);
            actual.moveTo(a.getX()+.5,a.getY(),a.getZ()+.5,0,0);
            actual.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(QixiaItems.ELDER_SWORD.get()));
            actual.setDropChance(EquipmentSlot.MAINHAND,0f);
            actual.restrictTo(a,b.house==null?6:5);
            if(!l.addFreshEntity(actual))return;
            b.elder=elder=actual;
            var near=l.getNearestPlayer(actual,7);
            if(near instanceof ServerPlayer here)greet(actual,here);
        }
        if(now%20==0){
            double dist=elder.distanceToSqr(Vec3.atBottomCenterOf(b.residence));
            if(dist>15*15||elder.getY()<b.residence.getY()-5){
                var a=feet(l,b.residence);
                if(a!=null){
                    elder.stopRiding();elder.setTarget(null);elder.getNavigation().stop();
                    elder.teleportTo(a.getX()+.5,a.getY(),a.getZ()+.5);
                    elder.setDeltaMovement(Vec3.ZERO);elder.fallDistance=0;
                }
            }else if(dist>(b.house==null?25:9)&&elder.getTarget()==null){
                elder.getNavigation().moveTo(b.residence.getX()+.5,b.residence.getY(),b.residence.getZ()+.5,.85);
            }
            if(elder.getTarget()==null&&elder.hurtTime==0&&
                    (b.house==null||b.design!=null&&b.blocksBuilt>=b.design.size())&&elder.getNavigation().isDone()){
                var visitor=l.getNearestPlayer(elder,3.25);
                if(visitor instanceof ServerPlayer near)greet(elder,near);
            }
            if(elder.getTarget()==null&&elder.hurtTime==0&&elder.getHealth()<elder.getMaxHealth())elder.heal(1f);
        }
        if(b.house!=null&&now%2==0&&elder.getTarget()==null)BambooHome.work(l,b,elder);
    }
    static void report(ServerPlayer p,EndLedger b,Entry e){
        if(b.residence==null||e==null||e.stage<SITE||e.stage==PLAY)return;
        String area=b.house==null?"末地主岛":"主世界竹舍";
        say(p,"白猫  ·  "+area+"  "+EndVow.coords(b.residence),JADE);
        if(e.mail==0)say(p,"家书  ·  请空手右键白猫领取家书。",GOLD);
        else if(e.mail==1)say(p,"家书  ·  持信右键火枫林猫家庄的虹猫。信件遗失可找白猫补领。",GOLD);
        else if(e.mail==2)say(p,"回信  ·  把虹儿的回信交给白猫。遗失可找虹猫补领。",GOLD);
        else if(e.mail==3)say(p,"家书已送达。白猫愿意为你调息疗伤。",GOLD);
        if(b.house==null&&owner(p,b))say(p,"空手潜行右键白猫领青竹帖，在主世界选址。",JADE);
    }
    static boolean carrying(ServerPlayer p,Item item){return p.getInventory().contains(s->s.is(item));}
    static boolean give(ServerPlayer p,Item item){
        if(carrying(p,item))return true;
        if(!p.getInventory().add(new ItemStack(item))){
            say(p,"请留一个背包空位再来。",GOLD);return false;
        }
        p.getInventory().setChanged();p.containerMenu.broadcastChanges();return true;
    }
    static void givePost(ServerPlayer p,EndLedger b,Entry e){
        if(e.mail>1)return;
        if(give(p,QixiaItems.FATHER_NOTE.get())){
            e.mail=1;b.setDirty();
            say(p,"收到「白猫的家书」  ·  到火枫林猫家庄交给虹猫。",JADE);
        }
    }
    /** Coordinates come from the saved residence, never from a preview actor or an unloaded chunk. */
    public static String afterVictory(ServerPlayer p){
        var b=EndLedger.get(p.getServer());var e=b.story.get(p.getUUID());
        if(e==null||e.stage!=COMPLETE||b.residence==null)return "亲历末地相救并铸好同心镜后，带捷报回去找白猫。";
        String loc=(b.house==null?"末地主岛 ":"主世界竹舍 ")+EndVow.coords(b.residence);
        if(e.mail<2){
            if(carrying(p,QixiaItems.FATHER_NOTE.get()))return "持白猫的家书去火枫林找虹猫，带他的回信给白猫。";
            return "去"+loc+"，空手右键白猫领取家书。先送信，再报平安。";
        }
        if(e.mail==2)return carrying(p,QixiaItems.SON_NOTE.get())?
            "把虹儿的回信交到"+loc+"白猫手里。":"去火枫林找虹猫补领回信，再带给白猫。";
        return "去"+loc+"，空手右键白猫，告诉他虹儿和麒麟都平安。";
    }
    public static boolean canReport(ServerPlayer p, QixiaElder elder){
        var b=EndLedger.get(p.getServer());var e=b.story.get(p.getUUID());
        return e!=null&&!e.demo&&e.stage==COMPLETE&&e.mail==3&&b.elder==elder
            &&elder.rescued()&&elder.isAlive()&&elder.getTarget()==null&&p.isAlive()&&!p.isSpectator()
            &&elder.level()==p.level()&&p.canInteractWithEntity(elder,0)&&p.hasLineOfSight(elder);
    }
    public static boolean hasDelivered(ServerPlayer player){
        var e=EndLedger.get(player.getServer()).story.get(player.getUUID());
        return e!=null&&e.mail>=2;
    }
    public static boolean deliver(ServerPlayer p,QixiaHeroEntity h,InteractionHand hand){
        var stack=p.getItemInHand(hand);
        if(h.identity()!=QixiaIdentity.HONGMAO||!QixiaDimension.inDimension(p)
                ||h.level()!=p.level()||!h.isAlive()||!p.canInteractWithEntity(h,0)||!p.hasLineOfSight(h))return false;
        var b=EndLedger.get(p.getServer());var e=b.story.get(p.getUUID());
        if(e==null)return false;
        if(e.mail==2&&stack.isEmpty()&&!carrying(p,QixiaItems.SON_NOTE.get())){
            if(give(p,QixiaItems.SON_NOTE.get()))say(p,"虹猫  ·  回信我重写了一封。路上小心。",GOLD);
            return true;
        }
        if(!stack.is(QixiaItems.FATHER_NOTE.get()))return false;
        if(e.mail!=1){say(p,"虹猫  ·  这封信我已读过，劳烦替我报一声平安。",GOLD);return true;}
        p.setItemInHand(hand,new ItemStack(QixiaItems.SON_NOTE.get()));
        e.mail=2;b.setDirty();
        QixiaPlayerData.setFlag(p,QixiaMeetings.INTRO,true);
        QixiaMeetings.record(p,h.identity());
        QixiaReputation.add(p,30,"白猫家书");
        if(h.getTarget()==null){
            h.getNavigation().stop();
            float turn=(float)Math.toDegrees(Math.atan2(h.getX()-p.getX(),p.getZ()-h.getZ()));
            h.setYRot(turn);h.setYBodyRot(turn);h.setYHeadRot(turn);
        }
        h.getLookControl().setLookAt(p,55,40);h.swing(InteractionHand.MAIN_HAND,true);
        h.playSound(SoundEvents.BOOK_PAGE_TURN,.89f,.83f);
        say(p,"虹猫  ·  这道折痕……是爹的手笔。他真的还活着！",GOLD);
        say(p,"虹猫  ·  请把这封信带回去。告诉爹，我会护好麒麟，找到其余六剑。",JADE);
        p.containerMenu.broadcastChanges();
        return true;
    }
    public static InteractionResult talk(ServerPlayer p,QixiaElder elder,InteractionHand hand){
        var b=EndLedger.get(p.getServer());var e=b.story.get(p.getUUID());
        if(b.elder!=elder||elder.level()!=p.level()||!p.isAlive()||p.isSpectator()||
                !p.canInteractWithEntity(elder,0)||!p.hasLineOfSight(elder))return InteractionResult.CONSUME;
        var held=p.getItemInHand(hand);greet(elder,p);
        if(e==null||e.stage<SITE||e.stage==PLAY){
            say(p,"白猫  ·  若要替我入江湖，先去末地，亲手击败末影龙。",GOLD);
        }else if(p.isShiftKeyDown()&&held.isEmpty()){
            if(b.house!=null)say(p,"白猫  ·  竹舍已是我家。路过时，进来歇歇。",JADE);
            else if(!owner(p,b))say(p,"白猫  ·  我已和救我的小侠约定好去处。",GOLD);
            else if(give(p,QixiaItems.HOME_CALL.get())){
                e.invited=true;b.setDirty();
                say(p,"白猫  ·  把青竹帖带回主世界，替我在平地上挑一处住址吧。",GOLD);
                say(p,"右键选定门前的位置，复查后再右键确认。屋子朝南。",JADE);
            }
        }else if(held.is(QixiaItems.SON_NOTE.get())&&e.mail==2){
            p.setItemInHand(hand,new ItemStack(QixiaItems.BAMBOO.get()));
            e.mail=3;b.setDirty();
            QixiaReputation.add(p,60,"父子平安");
            say(p,"白猫  ·  虹儿平安，我就放心了。这柄竹剑，是他儿时练剑用的。",GOLD);
            say(p,"家书传情  ·  收到竹剑。空手右键白猫可请他运功疗伤。",JADE);
            elder.playSound(SoundEvents.PLAYER_LEVELUP,.71f,1.25f);p.containerMenu.broadcastChanges();
            if(e.stage==COMPLETE)com.guoman.dimension.volumes.qixia.journey.Journey.returnHome(p,elder);
        }else if(e.mail<2&&!carrying(p,QixiaItems.FATHER_NOTE.get())){
            givePost(p,b,e);
        }else if(held.isEmpty()&&e.mail==3&&e.stage==COMPLETE&&
                com.guoman.dimension.volumes.qixia.journey.Journey.returnHome(p,elder)){
            return InteractionResult.CONSUME;
        }else if(held.isEmpty()){
            long now=p.level().getGameTime();
            if(e.careUntil>now)say(p,"白猫  ·  容我再歇 "+((e.careUntil-now+19)/20)+" 秒。",JADE);
            else if(p.getHealth()<p.getMaxHealth()||p.hasEffect(MobEffects.POISON)||p.hasEffect(MobEffects.WITHER)){
                p.removeEffect(MobEffects.POISON);p.removeEffect(MobEffects.WITHER);
                p.heal(e.mail==3?10:6);p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,120,0));
                e.careUntil=now+1200;b.setDirty();
                elder.swing(InteractionHand.MAIN_HAND,true);
                p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER,p.getX(),p.getY()+1.1,p.getZ(),18,.43,.34,.43,.03);
                elder.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE,.87f,.9f);
                say(p,"白猫  ·  凝神静气。现在感觉如何？",JADE);
            }else if(e.mail==1||e.mail==2)report(p,b,e);
            else say(p,"白猫  ·  气息很稳。你若负了伤，来找我便是。",GOLD);
        }else report(p,b,e);
        return InteractionResult.CONSUME;
    }
}