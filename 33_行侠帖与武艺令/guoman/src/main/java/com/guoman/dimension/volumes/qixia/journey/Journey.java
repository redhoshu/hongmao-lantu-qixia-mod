package com.guoman.dimension.volumes.qixia.journey;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.HeartTigerSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;
import java.util.*;
import static com.guoman.dimension.volumes.qixia.journey.LettersRoad.*;
import static com.guoman.dimension.volumes.qixia.journey.RoadMail.*;

/** One private itinerary per player. The existing player clone path copies all qixia: keys. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class Journey {
    private Journey(){}
    public static final String KEY="qixia:journey";
    public static final int ARRIVE=41, TRACE_TIME=300;
    static final int[] COLORS={0xff6230,0x57dbff,0xc78aff,0xffcf43,0x32fbbf,0x81fc85,0x9ecaec,0xffee96};
    static CompoundTag data(ServerPlayer p){
        var root=p.getPersistentData();
        if(!root.contains(KEY,10))root.put(KEY,new CompoundTag());
        return root.getCompound(KEY);
    }
    public static int active(ServerPlayer p){return data(p).getInt("ticket")-1;}
    public static int leg(ServerPlayer p){return data(p).getInt("leg");}
    static int revision(ServerPlayer p){return data(p).getInt("rev");}
    static void dirty(ServerPlayer p){data(p).putInt("rev",revision(p)+1);}
    static boolean ready(ServerPlayer p){
        int id=active(p);
        return id>=0&&id<MAIN&&leg(p)>=BOOK.get(id).parts().size();
    }
    static Part part(ServerPlayer p){
        int id=active(p),n=leg(p);
        return id<0||id>=MAIN||n<0||n>=BOOK.get(id).parts().size()?null:BOOK.get(id).parts().get(n);
    }
    static boolean near(ServerPlayer p,BlockPos place,int radius){
        if(place==null||!QixiaDimension.inDimension(p))return false;
        double dx=place.getX()+.5-p.getX(),dz=place.getZ()+.5-p.getZ();
        return dx*dx+dz*dz<=radius*radius&&Math.abs(place.getY()-p.getY())<=52;
    }
    /** After a dimension or atlas landing the movement bit may lag until the next step.
     * Also allow still feet on an actual collision surface. Air, wings and mounts don't count. */
    static boolean grounded(ServerPlayer p){
        if(p.isPassenger()||p.getAbilities().flying||p.isFallFlying())return false;
        if(p.onGround())return true;
        var box=p.getBoundingBox();
        return Math.abs(p.getDeltaMovement().y)<.09 && p.level().hasChunkAt(p.blockPosition())
            && p.level().getBlockCollisions(p,new net.minecraft.world.phys.AABB(box.minX+.03,box.minY-.055,box.minZ+.03,
                box.maxX-.03,box.minY+.001,box.maxZ-.03)).iterator().hasNext();
    }
    static void sound(ServerPlayer p,float pitch){
        p.playNotifySound(SoundEvents.BOOK_PAGE_TURN,p.getSoundSource(),.55f,pitch);
    }
    static void tell(ServerPlayer p,String text){
        if(!(p instanceof FakePlayer))QixiaNotice.push(p,text);
    }
    static void unset(ServerPlayer p){
        RoadBattle.halt(p);
        CompoundTag d=data(p);
        for(String k:List.of("ticket","leg","down","pin","base","mark","trace","held","tune","listen","answer","wrong","silent","milestone"))
            d.remove(k);
        dirty(p);
    }
    public static void resetRoute(ServerPlayer p){
        if(p.getPersistentData().contains(KEY))unset(p);
    }
    static void breakOff(ServerPlayer p,String tip){
        if(active(p)==MAIN){unset(p);data(p).putBoolean("pin",true);}
        else dirty(p);
        if(!tip.isEmpty())tell(p,tip);
    }
    static String accept(ServerPlayer p,int id){
        if(id<0||id>=BOOK.size())return "没有这封行笺。";
        if(active(p)>=0)return "先把手头的事做完。";
        if(!BOOK.get(id).open(p))return "先完成第 "+BOOK.get(id).gate()+" 章，待雾障散开再接笺。";
        var d=data(p);
        int seals=d.getInt("seals");
        if(id==FINALE&&seals!=ALL)return "得先集齐七道信印。";
        if((seals&(1<<id))!=0)return "这一轮已回过信了。";
        boolean pin=d.getBoolean("pin");
        unset(p);d.putInt("ticket",id+1);
        if(pin)d.putBoolean("pin",true);
        sound(p,.91f);
        return "已接笺。前往"+BOOK.get(id).place()+"，可用山河图赶路。";
    }
    static void pieces(ServerPlayer p,Item item,int count){
        var stack=new ItemStack(item,count);
        p.getInventory().add(stack);
        if(!stack.isEmpty()){
            var drop=p.drop(stack,false);
            if(drop!=null){drop.setTarget(p.getUUID());drop.setNoPickUpDelay();}
        }
    }
    static String deliver(ServerPlayer p,boolean study){
        if(!ready(p))return "先完成这封行笺。";
        int id=active(p);var letter=BOOK.get(id);
        if(!near(p,letter.point(),ARRIVE))return "回到"+letter.place()+"山门前交信。";
        var d=data(p);int bit=1<<id;
        int seals=d.getInt("seals"),round=d.getInt("round");
        if((id==FINALE&&seals!=ALL)||(seals&bit)!=0)return "这封信已经结过。";
        int bonus=(d.getInt("first")&bit)==0?(id==FINALE?5:3):0;
        // Commit the seal and close the letter before granting anything or invoking hooks.
        boolean pin=d.getBoolean("pin");
        unset(p);
        if(pin)d.putBoolean("pin",true);
        d.putInt("first",d.getInt("first")|bit);
        d.putInt("seals",id==FINALE?0:seals|bit);
        if(id==FINALE){
            d.remove(ValleyAid.KEY);
            d.putInt("round",Math.min(9999,round+1));
            QixiaPlayerData.setTitle(p,"七剑守望者");
        }
        if(bonus>0)QixiaQi.addMax(p,bonus);
        QixiaQi.restore(p,id==FINALE?60:20);
        int fame=id==FINALE?180:40;
        QixiaReputation.add(p,fame,letter.title());
        if(study){
            p.giveExperienceLevels(id==FINALE?3:1);
            pieces(p,QixiaItems.WUDAO_STONE.get(),id==FINALE?3:1);
        }else{
            pieces(p,QixiaPills.HUIQI_DAN.get(),id==FINALE?4:2);
            pieces(p,QixiaItems.AMBUSH_RELIC.get(),id==FINALE?5:2);
        }
        p.containerMenu.broadcastChanges();
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP,p.getSoundSource(),.52f,id==FINALE?.82f:1.28f);
        p.serverLevel().sendParticles(ParticleTypes.END_ROD,p.getX(),p.getY()+1,p.getZ(),18,.48,.48,.48,.04);
        String next=id==FINALE?"守谷成功，七侠再次传书。":d.getInt("seals")==ALL?"七印齐，赴七剑山谷！":
            "得"+letter.from()+"信印，已集 "+Integer.bitCount(d.getInt("seals"))+"/7。";
        String result=next+(bonus>0?" 真气上限 +"+bonus:"");
        if(id==FINALE&&news(p))tell(p,"报平安  ·  主线路引已写下白猫的去处。");
        tell(p,result);
        return result;
    }
    private static boolean news(ServerPlayer p){
        var d=data(p);
        return d.getInt("round")>0&&!d.getBoolean("returned")&&QixiaPlayerData.chapterIndex(p)>=8
                &&QixiaPlayerData.flag(p,HeartTigerSystem.TIGER_DOWN);
    }
    static String homeGuide(ServerPlayer p){
        return news(p)?com.guoman.dimension.volumes.qixia.prologue.EndGuest.afterVictory(p):"";
    }
    /** Optional epilogue for the player who actually completed both arcs and the fathers' correspondence. */
    public static boolean returnHome(ServerPlayer p,com.guoman.dimension.volumes.qixia.npc.QixiaElder elder){
        if(!news(p)||!com.guoman.dimension.volumes.qixia.prologue.EndGuest.canReport(p,elder))return false;
        var d=data(p);d.putBoolean("returned",true);dirty(p);
        pieces(p,QixiaItems.WUDAO_STONE.get(),7);
        p.containerMenu.broadcastChanges();
        elder.swing(net.minecraft.world.InteractionHand.MAIN_HAND,true);
        elder.playSound(SoundEvents.BOOK_PAGE_TURN,.9f,.97f);
        p.serverLevel().sendParticles(ParticleTypes.CHERRY_LEAVES,elder.getX(),elder.getEyeY()+.6,elder.getZ(),20,.7,.28,.7,.02);
        tell(p,"山河无恙  ·  白猫赠悟道石七枚，留书收入信物册。");
        RoadMail.home(p);
        return true;
    }
    static String campaign(ServerPlayer p){
        var g=main(p);
        if(active(p)>=0)return "先完成眼前的委托。";
        if(!near(p,g.stand(),ARRIVE))return "先到"+g.place()+"地标附近。";
        if(g.left()<=0)return "当前没有待办的章回任务。";
        int index=QixiaPlayerData.chapterIndex(p);
        var d=data(p);
        if(g.challenge()!=null){
            int n=Math.min(g.challenge().party().size(),g.left());
            var err=RoadBattle.start(p,MAIN,index,g.challenge().party().subList(0,n),0,0);
            if(!err.isEmpty())return err;
            d.putInt("ticket",MAIN+1);d.putInt("leg",index);dirty(p);
            return "战帖已发，亲手打出最后一击。";
        }
        if(index==7){
            if(HeartTigerSystem.summon(p.serverLevel(),p)==null)return "崖前暂无回应，请到开阔处再试。";
            d.putBoolean("pin",true);dirty(p);return "黑虎崖应战。";
        }
        if(!g.missingKind().isEmpty()){
            var me=QixiaPlayerData.identity(p);
            if(me!=null&&QixiaCodex.grant(p,me,g.missingKind(),"故地寻回")){
                dirty(p);return "信物已收录。";
            }
        }
        return g.clue();
    }
    static String depart(ServerPlayer p,int aid){
        int id=active(p);
        if(id==-1)return campaign(p);
        if(id==MAIN||RoadBattle.active(p))return "战阵未散。";
        var letter=BOOK.get(id);
        if(!letter.open(p))return "本门章回尚未开放此地，先撤回行笺完成主线。";
        if(!near(p,letter.point(),ARRIVE))return "先到"+letter.place()+"地标附近。";
        if(ready(p))return "请选择一种谢礼。";
        var d=data(p);var part=part(p);
        if(part==null)return "行笺内容有误。";
        if(d.contains("mark")||d.contains("tune"))return "已在途中。";
        if(part.kind()==Task.FIGHT){
            if(id==FINALE){
                var refused=ValleyAid.check(p,aid);
                if(!refused.isEmpty())return refused;
            }
            String error=RoadBattle.start(p,id,leg(p),part.party(),d.getInt("down"),d.getInt("round"));
            if(!error.isEmpty())return error;
            if(id==FINALE)ValleyAid.apply(p,aid);
        }else{
            if(!grounded(p))return "请先在地面站稳。";
            d.putLong("base",p.blockPosition().asLong());
            if(part.kind()==Task.TUNE)Echo.begin(p);
            else if(!mark(p))return "请到稍宽阔的路面再试。";
        }
        sound(p,1.24f);dirty(p);
        return part.name();
    }
    static boolean mark(ServerPlayer p){
        var d=data(p);var base=BlockPos.of(d.getLong("base"));
        var l=p.serverLevel();
        var task=part(p);
        if(task==null||task.kind()==Task.FIGHT||task.kind()==Task.TUNE)return false;
        double a=Math.toRadians(p.getYRot())+leg(p)*2.13;
        for(int i=0;i<17;i++){
            double turn=a+i*2.4,dist=i<9?9:6;
            BlockPos at=base.offset((int)Math.round(-Math.sin(turn)*dist),0,(int)Math.round(Math.cos(turn)*dist));
            var dest=PostFooting.find(l,null,at,1,2);
            if(dest==null||!near(p,dest,24)||p.distanceToSqr(Vec3.atBottomCenterOf(dest))<20)continue;
            if(l.clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(),Vec3.atCenterOf(dest).add(0,.7,0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p))
                .getType()!=net.minecraft.world.phys.HitResult.Type.MISS)continue;
            d.putLong("mark",dest.asLong());d.remove("held");
            if(task.kind()==Task.TRACE&&!d.contains("trace"))d.putInt("trace",TRACE_TIME);
            return true;
        }
        return false;
    }
    static void winSlot(ServerPlayer p,int index){
        var d=data(p);int page=active(p);
        if(page==MAIN){
            if(!RoadBattle.active(p))breakOff(p,"这一拨已退。江湖志会标出下个目标。");
            else dirty(p);
            return;
        }
        var part=part(p);
        if(part==null||part.kind()!=Task.FIGHT)return;
        int mask=d.getInt("down")|(1<<index);d.putInt("down",mask);
        if(Integer.bitCount(mask)>=part.party().size())advance(p);
        else if(!RoadBattle.active(p))breakOff(p,"还差几名敌手，可补战。");
        else dirty(p);
    }
    static void missed(ServerPlayer p){
        if(!RoadBattle.active(p))breakOff(p,"最后一击由旁人打出，未计入。可补战。");
        else {dirty(p);tell(p,"这一击由旁人打出，未计入。");}
    }
    static void advance(ServerPlayer p){
        var d=data(p);var last=part(p);int id=active(p);
        if(last==null)return;
        d.putInt("leg",leg(p)+1);
        for(var k:List.of("down","mark","held","answer","wrong","tune","listen"))d.remove(k);
        var next=part(p);
        if(next==null){
            d.remove("trace");
            tell(p,BOOK.get(id).from()+"等你回信，回到地标，按 N 选择谢礼。");
        }else if(last.kind()==Task.TRACE||last.kind()==Task.PICK&&next.kind()==Task.PICK){
            if(mark(p))tell(p,next.name());
            else {if(last.kind()==Task.TRACE){d.putInt("leg",0);d.remove("trace");}tell(p,"前方无路。换到空地按 N 继续。");}
        }else tell(p,next.name()+"，按 N 继续。");
        dirty(p);
        p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP,p.getSoundSource(),.82f,1+leg(p)*.19f);
    }
    public static String act(ServerPlayer p,Intent action){
        if(!p.isAlive()||p.isRemoved()||p.isSpectator())return "请先回到江湖。";
        if(action.rev()!=revision(p))return "行笺已更新。";
        int op=action.op(),id=active(p);
        if(op==QUIT&&id>=0){
            if(ready(p))return "信已送达，尚未领取谢礼。";
            boolean pin=data(p).getBoolean("pin")||id==MAIN;
            unset(p);
            if(pin)data(p).putBoolean("pin",true);
            return "已撤回行笺。";
        }
        if(!QixiaPlayerData.hasIdentity(p))return "先用身份轮盘选择七侠师门。";
        if(op==PIN&&id<0){
            var d=data(p);d.putBoolean("pin",!d.getBoolean("pin"));dirty(p);
            return d.getBoolean("pin")?"已标出主线方位。":"收起路引。";
        }
        if(op==REDEEM)return Keepsakes.buy(p,action.value());
        if(op==ACCEPT)return accept(p,action.value());
        if(!QixiaDimension.inDimension(p))return "持镜进入七侠次元再赴约。";
        if(QixiaBarrier.blocked(p))return "请先离开雾障。";
        if(op==STUDY||op==SUPPLY)return deliver(p,op==STUDY);
        if(op==PLAY||op==LISTEN)return Echo.reply(p,op==PLAY?action.value():-1,true);
        if(op==RETRACE&&data(p).contains("mark")){
            pause(p);return "已保留进度，在空旷地面重新寻路。";
        }
        if(op!=DEPART)return "这封信没有这个选项。";
        if(id<0&&action.value()!=QixiaPlayerData.chapterIndex(p))return "章回已更新。";
        if(QixiaTrial.currentDuel(p)!=null||p.isSleeping()||p.isPassenger())return "请先结束眼下的行动。";
        return depart(p,action.value());
    }
    static void pause(ServerPlayer p){
        if(!p.getPersistentData().contains(KEY))return;
        var d=data(p);
        if(active(p)<0)return;
        if(RoadBattle.active(p))RoadBattle.halt(p);
        if(active(p)==MAIN){breakOff(p,"");return;}
        if(d.contains("trace"))d.putInt("leg",0);
        d.remove("trace");d.remove("held");d.remove("mark");d.remove("base");
        d.remove("tune");d.remove("listen");d.remove("answer");d.remove("wrong");
        dirty(p);
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){pause(p);RoadMail.forget(p);}
    }
    @SubscribeEvent public static void world(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p)pause(p);
    }
    @SubscribeEvent public static void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p)pause(p);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            pause(p);
            if(active(p)>=0)tell(p,"行笺仍在，按 N 继续。");
        }
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)||p instanceof FakePlayer||!p.isAlive()||p.isRemoved())return;
        if(!p.getPersistentData().contains(KEY))return;
        step(p);
        if(p.tickCount%5==0)RoadMail.push(p);
    }
    private static boolean supported(net.minecraft.server.level.ServerLevel level,BlockPos pos){
        var floor=pos.below();
        return level.getBlockState(floor).isFaceSturdy(level,floor,net.minecraft.core.Direction.UP)
            &&level.getBlockState(pos).getCollisionShape(level,pos).isEmpty()
            &&level.getBlockState(pos.above()).getCollisionShape(level,pos.above()).isEmpty()
            &&level.getFluidState(pos).isEmpty()&&level.getFluidState(pos.above()).isEmpty();
    }
    public static void step(ServerPlayer p){
        int id=active(p);if(id<0)return;
        var d=data(p);
        if(!QixiaPlayerData.hasIdentity(p)||id>MAIN||leg(p)<0||id<MAIN&&leg(p)>BOOK.get(id).parts().size()){
            unset(p);return;
        }
        if(id==MAIN&&(!RoadBattle.active(p)||leg(p)!=QixiaPlayerData.chapterIndex(p))){
            breakOff(p,"");RoadBattle.halt(p);return;
        }
        if(RoadBattle.active(p)){
            if(p.tickCount%5==0)RoadBattle.tick(p);
            return;
        }
        if(!d.contains("mark")&&!d.contains("tune"))return;
        if(!near(p,BlockPos.of(d.getLong("base")),37)||p.isSpectator()||p.getAbilities().flying||p.isPassenger()){
            pause(p);tell(p,"离开了约定的地方，回到地标按 N 继续。");return;
        }
        if(d.contains("tune")){Echo.tick(p);return;}
        var task=part(p);
        if(task==null){pause(p);return;}
        if(task.kind()==Task.TRACE){
            int left=d.getInt("trace")-1;
            if(left<1){pause(p);tell(p,"错过了密信。按 N 再试，不消耗信印。");return;}
            d.putInt("trace",left);
        }
        var at=BlockPos.of(d.getLong("mark"));
        if(p.tickCount%6==0){
            // An entrance can be graded after a player starts tracing it. Follow the same
            // column when it settles, even if its intended recipient is standing on it.
            var level=p.serverLevel();
            if(PostFooting.loaded(level,at)&&!supported(level,at)){
                for(int dy:new int[]{-1,1,-2,2,-3,3}){
                    BlockPos candidate=at.offset(0,dy,0);
                    if(!supported(level,candidate))continue;
                    at=candidate;
                    d.putLong("mark",at.asLong());dirty(p);break;
                }
            }
            int rgb=COLORS[id];
            var tint=new DustParticleOptions(new Vector3f((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f),1.35f);
            for(int i=0;i<9;i++){
                double theta=i*2*Math.PI/9+p.tickCount*.09;
                p.serverLevel().sendParticles(p,tint,false,at.getX()+.5+1.25*Math.cos(theta),at.getY()+.22,
                        at.getZ()+.5+1.25*Math.sin(theta),1,0,0,0,0);
            }
            p.serverLevel().sendParticles(p,ParticleTypes.END_ROD,false,at.getX()+.5,at.getY()+1.12,at.getZ()+.5,3,.15,.68,.15,.005);
        }
        boolean reached=near(p,at,2)&&Math.abs(at.getY()-p.getY())<2.6;
        if(task.kind()==Task.PICK){
            int hold=reached&&p.isShiftKeyDown()&&grounded(p)?d.getInt("held")+1:0;
            d.putInt("held",hold);
            if(hold<10)return;
        }else if(!reached)return;
        advance(p);
    }
}
