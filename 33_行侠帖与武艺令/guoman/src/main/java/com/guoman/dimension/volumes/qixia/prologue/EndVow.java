package com.guoman.dimension.volumes.qixia.prologue;

import com.guoman.dimension.volumes.qixia.QixiaItems;
import com.guoman.dimension.volumes.qixia.bestiary.*;
import com.guoman.dimension.volumes.qixia.npc.QixiaElder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.prologue.EndVisitor.*;
import static com.guoman.dimension.volumes.qixia.prologue.EndLedger.Entry;

/** 末地序章 · 剑落异乡. All authority and inventory changes stay on the server. */
@EventBusSubscriber(modid="guoman")
public final class EndVow {
    private EndVow(){}
    private static final String FINAL_BLOW="guoman:dragon_blow";
    private static final ChatFormatting GOLD=ChatFormatting.GOLD,BLUE=ChatFormatting.AQUA;
    public static final String BILL="金锭×2、紫水晶碎片×2、末影珍珠×1、玻璃×1";
    private static final Item[] METAL={Items.GOLD_INGOT,Items.AMETHYST_SHARD,Items.ENDER_PEARL,Items.GLASS};
    private static final int[] COUNTS={2,2,1,1};
    private static final String[] NAMES={"金锭","紫水晶碎片","末影珍珠","玻璃"};

    // EnderDragon temporarily restores one health and flies to the fountain after a lethal airborne hit.
    // Remember the source here, before that reset, then wait until vanilla has opened the exit.
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void strike(LivingDamageEvent.Post event){
        if(!(event.getEntity() instanceof EnderDragon dragon)||!(dragon.level() instanceof ServerLevel end)
                ||end.dimension()!=Level.END||event.getNewDamage()<=0)return;
        var tag=dragon.getPersistentData();
        tag.remove(FINAL_BLOW);
        if(dragon.getHealth()>0 || !(event.getSource().getEntity() instanceof ServerPlayer p)
                || p.isSpectator()||p.level()!=end || p instanceof net.neoforged.neoforge.common.util.FakePlayer)return;
        var fight=end.getDragonFight();
        if(fight!=null&&dragon.getUUID().equals(fight.getDragonUUID()))tag.putUUID(FINAL_BLOW,p.getUUID());
    }
    @SubscribeEvent
    public static void dragonGone(EntityLeaveLevelEvent event){
        if(!(event.getEntity() instanceof EnderDragon dragon)||!(event.getLevel() instanceof ServerLevel end)
                ||end.dimension()!=Level.END||dragon.getRemovalReason()!=Entity.RemovalReason.KILLED
                ||dragon.dragonDeathTime<200||!dragon.getPersistentData().hasUUID(FINAL_BLOW))return;
        var fight=end.getDragonFight();
        if(fight==null||!fight.hasPreviouslyKilledDragon()||!dragon.getUUID().equals(fight.getDragonUUID()))return;
        UUID id=dragon.getPersistentData().getUUID(FINAL_BLOW);
        var book=EndLedger.get(end.getServer());
        if(book.story.containsKey(id))return;
        var preview=book.previews.remove(id);if(preview!=null)preview.hide();
        var e=new Entry();e.since=end.getGameTime();
        if(book.host==null)book.host=id;
        book.story.put(id,e);book.setDirty();
        var player=end.getServer().getPlayerList().getPlayer(id);
        if(player!=null)tell(player,"龙吟渐息。主岛上空，传来一声剑鸣……",GOLD);
    }
    @SubscribeEvent
    public static void server(ServerTickEvent.Post event){
        var server=event.getServer();
        if(server.overworld()==null)return;
        var book=EndLedger.get(server);
        EndGuest.maintain(server,book);
        for(var p:server.getPlayerList().getPlayers()){
            Entry e=book.story.get(p.getUUID());
            if(e!=null&&e.stage!=COMPLETE)tick(book,p,e);
            Entry d=book.previews.get(p.getUUID());
            if(d!=null){
                if(!p.isCreative()||!p.isAlive()||p.level().dimension()!=Level.END||d.stage==COMPLETE){
                    d.hide();book.previews.remove(p.getUUID());
                }else tick(book,p,d);
            }
        }
    }
    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event){
        if(!(event.getEntity() instanceof ServerPlayer p)||p.getServer()==null)return;
        var book=EndLedger.get(p.getServer());
        var e=book.story.get(p.getUUID());if(e!=null)e.hide();
        var d=book.previews.remove(p.getUUID());if(d!=null)d.hide();
    }
    @SubscribeEvent
    public static void onEntry(PlayerEvent.PlayerChangedDimensionEvent event){
        if(event.getEntity() instanceof ServerPlayer p&&event.getTo()==Level.END)remind(p);
    }
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event){
        if(event.getEntity() instanceof ServerPlayer p)remind(p);
    }
    private static void remind(ServerPlayer p){
        var e=EndLedger.get(p.getServer()).story.get(p.getUUID());
        if(e!=null&&e.stage!=COMPLETE)status(p,e);
    }
    private static void tell(ServerPlayer p,String text,ChatFormatting col){
        p.sendSystemMessage(Component.literal(text).withStyle(col));
    }
    private static void hint(ServerPlayer p,String text){
        p.displayClientMessage(Component.literal(text).withStyle(GOLD),true);
    }
    public static String coords(BlockPos a){return a.getX()+"  "+a.getY()+"  "+a.getZ();}
    private static void status(ServerPlayer p,Entry e){
        if(e==null){tell(p,"异乡剑鸣  ·  在末地亲手击败末影龙。",BLUE);return;}
        switch(e.stage){
            case DUE->tell(p,"回到末地主岛，找一处空地落脚，听听天上的动静。",BLUE);
            case PLAY->tell(p,"白猫演武  ·  返回末地主岛  "+coords(e.landing)+"  继续。按退格可跳至穿越。",GOLD);
            case FALL,WOUNDED->tell(p,"白猫倒在末地  "+coords(e.landing)+"。手持金苹果或附魔金苹果，靠近后右键救他。",GOLD);
            case EATING->tell(p,"白猫正在调息。回到末地  "+coords(e.landing)+"  等他醒来。",BLUE);
            case SITE,FORGING->{
                tell(p,"末地  ·  铸镜星位    "+coords(e.anvil)+"    /baimao 可重查",BLUE);
                if(e.stage==SITE){
                    tell(p,"带上"+BILL+"。手持金锭右键星阵，也可先在工作台合成镜坯。",GOLD);
                }else tell(p,"镜光正在凝聚。请回到星阵旁，并留出一个背包空位。",GOLD);
            }
            case COMPLETE->tell(p,"同心镜已成。右键开门，站在圆心进入七侠世界。若遗失，带镜坯到末地  "+coords(e.anvil)+"  右键重铸。",BLUE);
        }
    }
    public static int step(ServerPlayer p){
        var e=EndLedger.get(p.getServer()).story.get(p.getUUID());return e==null?-1:e.stage;
    }
    public static BlockPos position(ServerPlayer p){
        var e=EndLedger.get(p.getServer()).story.get(p.getUUID());return e==null?null:e.site();
    }
    public static void recall(ServerPlayer p,boolean blank){
        var b=EndLedger.get(p.getServer());var e=b.story.get(p.getUUID());
        if(blank&&e!=null&&e.stage==COMPLETE&&!b.previews.containsKey(p.getUUID())&&p.serverLevel().dimension()==Level.END&&
                e.anvil.closerToCenterThan(p.position(),5)&&p.isAlive()&&!p.isSpectator()){
            e.mark(SITE,p.level().getGameTime());b.setDirty();
            tell(p,"星阵重现。手持镜坯右键星阵即可重铸。",GOLD);return;
        }
        status(p,e);
        EndGuest.report(p,b,e);
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.literal("baimao").executes(c->{
            recall(c.getSource().getPlayerOrException(),false);return 1;
        }).then(Commands.literal("preview").requires(s->s.getEntity() instanceof ServerPlayer p && p.isCreative()).executes(c->{
            ServerPlayer p=c.getSource().getPlayerOrException();
            if(!p.isCreative()||p.level().dimension()!=Level.END){hint(p,"请在末地主岛用创造模式试演。");return 0;}
            var book=EndLedger.get(p.getServer());
            var current=book.story.get(p.getUUID());
            if(current!=null&&current.stage!=COMPLETE){status(p,current);return 0;}
            var prior=book.previews.remove(p.getUUID());if(prior!=null)prior.hide();
            Entry demo=new Entry();demo.demo=true;book.previews.put(p.getUUID(),demo);
            tell(p,"试演  ·  不扣物品，不发奖励。/baimao stop 结束试演。",BLUE);
            return 1;
        })).then(Commands.literal("stop").executes(c->{
            var p=c.getSource().getPlayerOrException();
            var d=EndLedger.get(p.getServer()).previews.remove(p.getUUID());
            if(d!=null)d.hide();
            return d==null?0:1;
        })));
    }

    private static void tick(EndLedger b,ServerPlayer p,Entry e){
        final ServerLevel l=p.serverLevel();
        if(l.dimension()!=Level.END||!p.isAlive()||p.isSpectator()){e.hide();return;}
        long now=l.getGameTime();
        if(!e.demo&&b.host!=null&&!b.host.equals(p.getUUID())&&e.stage==DUE){
            // A second dragon slayer can forge a personal mirror, never a second survivor.
            if(b.residence==null){
                var first=b.story.get(b.host);
                if(first==null){b.host=p.getUUID();b.setDirty();}
                else if(first.stage!=EATING&&l.getServer().getPlayerList().getPlayer(b.host)==null&&
                        p.onGround()&&p.getX()*p.getX()+p.getZ()*p.getZ()<=86*86){
                    first.hide();first.mark(DUE,now);
                    b.host=p.getUUID();b.setDirty();
                }else if(first.stage==WOUNDED){
                    if(p.tickCount%180==0)hint(p,"白猫倒在  "+coords(first.landing)+"，正等待救援。");
                    return;
                }else return;
            }else{
                if(!p.onGround()||p.getX()*p.getX()+p.getZ()*p.getZ()>86*86)return;
                var anvil=EndSites.choose(l,p.position(),p.getYRot(),false,false);
                if(anvil==null)return;
                e.landing=b.residence;e.anvil=anvil;e.mark(SITE,now);b.setDirty();
                status(p,e);EndGuest.report(p,b,e);
            }
        }
        if(e.stage==DUE){
            if(now-e.since<14||p.tickCount%10!=0)return;
            if(!p.onGround()||p.isPassenger()||(!e.demo&&p.getX()*p.getX()+p.getZ()*p.getZ()>86*86)){
                if(p.tickCount%120==0)hint(p,"请到末地主岛上落脚，天空中传来了剑鸣。");
                return;
            }
            BlockPos fall=EndSites.choose(l,p.position(),p.getYRot(),true,e.demo);
            BlockPos anvil=fall==null?null:EndSites.choose(l,Vec3.atBottomCenterOf(fall),p.getYRot()+65,false,e.demo);
            if(anvil==null){
                if(p.tickCount%120==0)hint(p,"往主岛开阔的末地石上走几步。");
                return;
            }
            e.landing=fall;e.anvil=anvil;e.angle=EndSites.facing(fall,p);
            e.mark(PLAY,now+6);b.setDirty();
        }
        if(!e.site().closerToCenterThan(p.position(),68)||!l.hasChunkAt(e.site())){
            e.hide();
            if(p.tickCount%140==0)hint(p,(e.site()==e.anvil?"铸镜星位   ":"白猫   ")+coords(e.site()));
            return;
        }
        if(e.stage==PLAY&&e.actor!=null&&!e.site().closerToCenterThan(p.position(),32)){
            if(p.tickCount%100==0)hint(p,"白猫演武   "+coords(e.landing)+"   靠近后继续");
            return;
        }
        if(e.actor==null||e.actor.isRemoved()){
            // If the shelf was altered while the player was away, relocate only the temporary set.
            if(!EndSites.clear(l,e.site(),1,false)){
                var replacement=EndSites.choose(l,p.position(),p.getYRot(),e.site()==e.landing,e.demo);
                if(replacement==null){
                    if(p.tickCount%100==0)hint(p,"原处已被阻挡，移步末地石开阔处可继续。");
                    return;
                }
                if(e.site()==e.anvil)e.anvil=replacement;else e.landing=replacement;
                b.setDirty();status(p,e);
            }
            if(e.stage==PLAY||e.stage==FALL||e.stage==EATING||e.stage==FORGING){
                e.angle=EndSites.facing(e.site(),p);e.mark(e.stage,now+8);b.setDirty();
            }
            EndVisitor actor=TYPE.get().create(l);
            if(actor==null)return;
            actor.setPos(Vec3.atBottomCenterOf(e.site()));
            actor.place(p.getUUID(),e.angle,e.demo);
            actor.enchanted(e.enchanted);
            actor.sync(e.stage,e.since,e.angle);
            if(!l.addFreshEntity(actor))return;
            e.actor=actor;
        }
        long t=now-e.since;
        if(t<0)return;
        if(e.stage==PLAY){
            // An elapsed server timer cannot tell if a client has seen the last frame.
            if(e.demo&&t>20*300){e.hide();e.stage=COMPLETE;}
            else if(t>PLAY_LIMIT&&p.tickCount%200==0)hint(p,"回到白猫演武的地点  "+coords(e.landing)+"。退格可跳至穿越。");
            return;
        }
        if(e.stage==WOUNDED||e.stage==SITE){
            if(e.demo&&t>20*120){e.hide();e.stage=COMPLETE;return;}
            if(p.tickCount%120==0){
                if(e.stage==SITE&&e.site().closerToCenterThan(p.position(),6))hint(p,"铸镜用料  ·  "+BILL);
            }
            return;
        }
        if(e.stage==EATING&&e.enchanted&&t>=78)t+=Math.min(36,t-78);
        if(t<=HEALED && t!=e.lastSound){e.lastSound=(int)t;sound(l,e,(int)t);}
        if(e.stage==FALL&&t>=LANDED){
            e.mark(WOUNDED,now);b.setDirty();
            status(p,e);
        }else if(e.stage==EATING&&t>=HEALED){
            if(!e.demo){
                var hero=FieldIndex.byType(QixiaElder.TYPE.get());
                if(hero!=null)QixiaBestiaryCatalog.unlock(p,hero);
            }
            e.hide();e.mark(SITE,now);b.setDirty();
            if(!e.demo)EndGuest.settle(p,b,e);
            tell(p,"白猫  ·  虹儿还以为我葬身火海。循星痕铸镜，替我捎封家书吧。",GOLD);
            status(p,e);
        }else if(e.stage==FORGING&&t>=POLISHED){
            if(!e.demo){
                if(!e.site().closerToCenterThan(p.position(),7)||p.getInventory().getFreeSlot()<0){
                    if(p.tickCount%60==0)hint(p,"镜已铸成。到星阵旁，背包留一个空位即可收取。");
                    return;
                }
                if(!p.getInventory().add(new ItemStack(QixiaItems.MIRROR.get())))return;
            }
            e.mark(COMPLETE,now);e.hide();b.setDirty();
            if(e.demo)tell(p,"试演完毕。正式序章由击败末影龙触发。",BLUE);
            else{
                p.getInventory().setChanged();
                tell(p,"七侠同心镜已入背包。朝空地右键开门，在圆心站定。再用镜子便能回来。",GOLD);
            }
        }
    }
    private static void cross(EndLedger book,Entry e,long now){
        e.mark(FALL,now+3);book.setDirty();
    }
    static void next(ServerPlayer p,int id,long start){
        if(!p.isAlive()||p.isSpectator()||p.level().dimension()!=Level.END)return;
        var book=EndLedger.get(p.getServer());
        Entry e=book.previews.getOrDefault(p.getUUID(),book.story.get(p.getUUID()));
        if(e==null||e.actor==null||e.actor.getId()!=id||e.actor.isRemoved()||e.stage!=PLAY||
                e.since!=start||!e.actor.belongs(p)||e.actor.level()!=p.level()||p.distanceToSqr(e.actor)>68*68||
                e.demo&&!p.isCreative())return;
        cross(book,e,p.level().getGameTime());
    }

    private static boolean fruit(ItemStack stack){
        return stack.is(Items.GOLDEN_APPLE)||stack.is(Items.ENCHANTED_GOLDEN_APPLE);
    }
    static void touch(ServerPlayer p,EndVisitor actor,InteractionHand hand){
        if(!p.isAlive()||p.isSpectator()||actor.isRemoved()||p.level()!=actor.level()
                ||p.level().dimension()!=Level.END||p.distanceToSqr(actor)>25
                ||!p.canInteractWithEntity(actor,0)||!p.hasLineOfSight(actor))return;
        if(!actor.belongs(p)){hint(p,"这段奇遇属于击败末影龙的侠客。");return;}
        var b=EndLedger.get(p.getServer());
        Entry e=(actor.preview()?b.previews:b.story).get(p.getUUID());
        if(e==null||e.actor!=actor||e.stage!=actor.stage()||e.demo&&!p.isCreative())return;
        var held=p.getItemInHand(hand);
        var other=p.getItemInHand(hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND);
        long now=p.level().getGameTime();
        if(e.stage==WOUNDED){
            if(!fruit(held))held=other;
            if(!fruit(held)){
                hint(p,"白猫气息微弱  ·  手持金苹果或附魔金苹果，右键递给他。");
                return;
            }
            e.enchanted=held.is(Items.ENCHANTED_GOLDEN_APPLE);actor.enchanted(e.enchanted);
            if(!p.isCreative())held.shrink(1);
            e.mark(EATING,now+4);
        }else if(e.stage==SITE){
            if(!held.is(QixiaItems.MIRROR_BLANK.get())&&!held.is(Items.GOLD_INGOT))held=other;
            if(held.is(QixiaItems.MIRROR_BLANK.get())){
                if(!p.isCreative())held.shrink(1);
            }else if(held.is(Items.GOLD_INGOT)){
                if(!p.isCreative()&&!takeMetal(p))return;
            }else{
                hint(p,"手持镜坯或金锭右键  ·  "+BILL);return;
            }
            e.angle=EndSites.facing(e.anvil,p);
            e.mark(FORGING,now+4);
        }else return;
        b.setDirty();p.getInventory().setChanged();p.containerMenu.broadcastChanges();
    }
    /** Plan the debit before touching any stack. Never inspect or consume another container. */
    private static boolean takeMetal(ServerPlayer player){
        var inv=player.getInventory();
        int[] need=COUNTS.clone();
        int[] cost=new int[inv.getContainerSize()];
        for(int i=0;i<cost.length;i++){
            var stack=inv.getItem(i);
            for(int j=0;j<need.length;j++)if(need[j]>0&&stack.is(METAL[j])){
                cost[i]=Math.min(stack.getCount(),need[j]);need[j]-=cost[i];break;
            }
        }
        var missing=new StringJoiner("、");
        for(int j=0;j<need.length;j++)if(need[j]>0)missing.add(NAMES[j]+"×"+need[j]);
        if(missing.length()!=0){
            hint(player,"还缺 "+missing+"，材料已保留。");return false;
        }
        for(int i=0;i<cost.length;i++)if(cost[i]>0)inv.removeItem(i,cost[i]);
        return true;
    }
    private static void sound(ServerLevel level,Entry e,int t){
        SoundEvent id=null;
        float pitch=1,vol=.9f;
        if(e.stage==FALL){
            id=switch(t){
                case 1 ->SoundEvents.LIGHTNING_BOLT_IMPACT;
                case 6,38->SoundEvents.AMETHYST_CLUSTER_BREAK;
                case 13->SoundEvents.DRAGON_FIREBALL_EXPLODE;
                case 24,47->SoundEvents.ENDER_DRAGON_FLAP;
                case IMPACT->SoundEvents.GENERIC_EXPLODE.value();
                case 77,86->SoundEvents.STONE_HIT;
                default->null;
            };
            pitch=switch(t){case 1,24->.62f;case 47->.89f;default->1;};
            vol=t<58?1.45f:.92f;
        }else if(e.stage==EATING){
            id=switch(t){
                case 12->SoundEvents.ITEM_PICKUP;
                case 28,37,47->SoundEvents.GENERIC_EAT;
                case SWALLOW->SoundEvents.AMETHYST_BLOCK_CHIME;
                case 71->SoundEvents.BEACON_POWER_SELECT;
                case 122->SoundEvents.AMETHYST_BLOCK_RESONATE;
                case 157->SoundEvents.ARMOR_EQUIP_LEATHER.value();
                default->null;
            };
            pitch=t>=SWALLOW?1.3f:.94f;vol=.69f;
        }else if(e.stage==FORGING){
            id=switch(t){
                case 0->SoundEvents.BEACON_ACTIVATE;
                case 16,35,52->SoundEvents.ANVIL_USE;
                case 62,68,74,80->SoundEvents.AMETHYST_BLOCK_CHIME;
                case 88->SoundEvents.END_PORTAL_FRAME_FILL;
                case 100->SoundEvents.PLAYER_LEVELUP;
                default->null;
            };
            pitch=.73f+.008f*t;vol=.53f;
        }
        if(id!=null){
            BlockPos pos=e.stage==FALL&&t<42?e.landing.above(11):e.site();
            level.playSound(null,pos,id,SoundSource.AMBIENT,vol,pitch);
        }
    }
}
