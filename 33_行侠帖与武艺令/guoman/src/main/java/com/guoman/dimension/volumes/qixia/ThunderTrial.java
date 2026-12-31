package com.guoman.dimension.volumes.qixia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** 水火开门。改编试炼使用每名玩家自己的机关进度，不改写陵园建筑。 */
@EventBusSubscriber(modid="guoman")
public final class ThunderTrial {
    private ThunderTrial(){}
    static final String DONE="qixia:thunder_trial_done";
    private static final String QUEST="qixia:thunder_trial", PROXY="qixia:thunder_loan", SIGN="thunder_owner";
    private static final String FOREST="qixia_kuailelin", TOMB="qixia_lingyuan";
    private static final String[] NAMES={"快活林","西 · 水印","东 · 火印","北 · 雷眼"};
    private static final DustParticleOptions BLUE=new DustParticleOptions(new Vector3f(.12f,.73f,1),1.2f);
    private static final DustParticleOptions RED=new DustParticleOptions(new Vector3f(1,.24f,.06f),1.2f);
    private record Rest(Vec3 at,int time,int count){}
    private static final Map<ServerPlayer,Rest> rests=new WeakHashMap<>();
    private static final Map<ServerPlayer,Integer> notices=new WeakHashMap<>();

    static int step(ServerPlayer p){return QixiaPlayerData.flag(p,DONE)?4:p.getPersistentData().getInt(QUEST);}
    static BlockPos mark(int stage){
        var base=QixiaScenery.plazaOf(stage==0?FOREST:TOMB);
        return switch(stage){case 1->base.offset(-6,0,0);case 2->base.offset(6,0,0);case 3->base.north(6);default->base;};
    }
    private static boolean near(BlockPos b,String path){
        var site=QixiaSites.of(path);
        return Math.abs((long)b.getX()-site.cx())<=site.w()/2+24 && Math.abs((long)b.getZ()-site.cz())<=site.d()/2+24
            && Math.abs((long)b.getY()-site.padY())<=20;
    }
    private static boolean normal(ItemStack s){
        if(s.isEmpty()||s.is(QixiaItems.WATER_FIRE.get()))return false;
        if(s.is(QixiaFoeGear.BENLEI_STAFF.get()))return true;
        for(var g:QixiaWeaponGrades.Grade.values())if(s.is(QixiaWeaponGrades.staff(g).get()))return true;
        return false;
    }
    private static boolean owned(ServerPlayer p,ItemStack s){
        if(!s.is(QixiaItems.WATER_FIRE.get()))return false;
        var data=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        return data.hasUUID(SIGN)&&p.getUUID().equals(data.getUUID(SIGN));
    }
    private static boolean carryingKey(ServerPlayer p){
        for(int i=0;i<p.getInventory().getContainerSize();i++)if(owned(p,p.getInventory().getItem(i)))return true;
        return false;
    }
    private static boolean gourd(ItemStack s,int depth){
        if(s.isEmpty())return false;
        if(s.getItem() instanceof QixiaWineVessels.Gourd)return true;
        if(depth>=6)return false;
        var c=s.get(DataComponents.CONTAINER);
        if(c!=null)for(var inside:c.nonEmptyItems())if(gourd(inside,depth+1))return true;
        var bundle=s.get(DataComponents.BUNDLE_CONTENTS);
        if(bundle!=null)for(var inside:bundle.items())if(gourd(inside,depth+1))return true;
        return false;
    }
    static boolean hasGourd(ServerPlayer p){
        for(int i=0;i<p.getInventory().getContainerSize();i++)if(gourd(p.getInventory().getItem(i),0))return true;
        return gourd(p.containerMenu.getCarried(),0);
    }
    private static boolean sober(ServerPlayer p){
        return QixiaWines.drunk(p)==0 && !p.hasEffect(MobEffects.CONFUSION);
    }
    private static void message(ServerPlayer p,String line){
        p.sendSystemMessage(Component.literal("§6【水火开门】 §f"+line));
    }
    private static void hint(ServerPlayer p,String line){
        p.displayClientMessage(Component.literal("§6水火开门 §f"+line),true);
    }
    private static void warning(ServerPlayer p,String line){
        hint(p,line);
        notices.put(p,p.tickCount+55);
    }
    private static void spark(ServerPlayer p,ParticleOptions kind,Vec3 at,int count,double spread){
        p.serverLevel().sendParticles(p,kind,false,at.x,at.y,at.z,count,spread,spread*.6,spread,.015);
    }
    private static void seal(ServerPlayer p,Vec3 origin,int phase){
        p.playNotifySound(switch(phase){
            case 1->SoundEvents.BUCKET_EMPTY;
            case 2->SoundEvents.FIRECHARGE_USE;
            case 3->SoundEvents.TRIDENT_THUNDER.value();
            default->SoundEvents.AMETHYST_BLOCK_RESONATE;
        },SoundSource.PLAYERS,phase==3?.38f:.68f,1.3f);
        for(int i=0;i<24;i++){
            double a=i*Math.PI/12;
            var spot=origin.add(Math.cos(a)*1.25,.16+.16*Math.sin(2*a),Math.sin(a)*1.25);
            spark(p,phase==1||phase!=2&&i<12?BLUE:RED,spot,1,.028);
        }
        if(phase==3){
            // 两缕交错的水火纹逐段合成一道雷光。
            for(int i=0;i<18;i++){
                double t=i/17d,r=1-t;
                var at=origin.add(0,3.2*t,0);
                var v=new Vec3(Math.cos(t*7)*r,0,Math.sin(t*7)*r);
                spark(p,BLUE,at.add(v),1,.035);
                spark(p,RED,at.subtract(v),1,.035);
            }
            spark(p,ParticleTypes.ELECTRIC_SPARK,origin.add(0,1.6,0),34,.85);
            spark(p,ParticleTypes.END_ROD,origin.add(0,2.6,0),15,.46);
        }else spark(p,phase==1?ParticleTypes.SPLASH:phase==2?ParticleTypes.FLAME:ParticleTypes.WAX_ON,origin.add(0,.4,0),12,.48);
    }
    private static void oath(ServerPlayer p,Vec3 at,int step){
        if(step!=0){
            if(!carryingKey(p)){
                QixiaPlayerData.setFlag(p,PROXY,true);
                message(p,"六嫂借你一道棍气。本次试炼可用奔雷棍代替遗失的水火棍，保留原进度。");
            }
            guide(p,step);
            return;
        }
        int slot=p.getInventory().getFreeSlot();
        if(slot<0){warning(p,"腾出一格行囊，再来立誓。");return;}
        var key=new ItemStack(QixiaItems.WATER_FIRE.get());
        CustomData.update(DataComponents.CUSTOM_DATA,key,tag->tag.putUUID(SIGN,p.getUUID()));
        key.set(DataComponents.LORE,new ItemLore(List.of(
            Component.literal("§6六嫂托付 · "+p.getGameProfile().getName()),
            Component.literal("§b陵园前 · 西水、东火、北雷"),
            Component.literal("§7收好酒葫芦，潜行右键地面开印"))));
        p.getInventory().setItem(slot,key);
        p.getInventory().setChanged();
        p.getPersistentData().putInt(QUEST,1);
        seal(p,at,0);
        message(p,"你在快活林立下戒酒誓言。六嫂取回水火棍，托你开陵园剑门。");
        message(p,"酒葫芦留在箱里。主手持水火棍去陵园门前，循光潜行右键地面，依次点亮西水、东火、北雷。");
        message(p,"水火棍若遗失，可持奔雷棍回快活林潜行右键地面借力。");
        guide(p,1);
    }
    private static void open(ServerPlayer p,Vec3 at,int step){
        if(hasGourd(p)){
            spark(p,ParticleTypes.SMOKE,at.add(0,.3,0),12,.3);
            p.playNotifySound(SoundEvents.IRON_TRAPDOOR_CLOSE,SoundSource.PLAYERS,.65f,.86f);
            warning(p,"机关震动！请把酒葫芦留在箱里，空葫芦也算。");
            return;
        }
        if(step<3){
            p.getPersistentData().putInt(QUEST,step+1);
            seal(p,at,step);
            message(p,step==1?"水印已亮。转向东侧，点燃火印。":"水火相济！向北叩击雷眼。");
            guide(p,step+1);
            return;
        }
        int slot=p.getInventory().getFreeSlot();
        if(slot<0){warning(p,"请腾出一格，再叩雷眼。");return;}
        var sword=QixiaWeaponGrades.swordOf(QixiaIdentity.DABEN,QixiaWeaponGrades.Grade.WOOD).get();
        p.getInventory().setItem(slot,new ItemStack(sword));
        p.getInventory().setChanged();
        QixiaPlayerData.setFlag(p,DONE,true);
        p.getPersistentData().remove(QUEST);
        p.getPersistentData().remove(PROXY);
        QixiaReputation.add(p,180,"水火开门");
        seal(p,at,3);
        message(p,"雷声落定，剑门应声而开。你接过木质奔雷剑，水火棍仍归你保管。");
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void strike(PlayerInteractEvent.RightClickBlock e){
        if(!(e.getEntity() instanceof ServerPlayer p) || p.level().dimension()!=QixiaDimension.DIMENSION
            || !p.isAlive() || p.isSpectator() || !p.isShiftKeyDown() || e.getHand()!=InteractionHand.MAIN_HAND
            || e.getHitVec().getDirection()!=Direction.UP || e.getUseItem()==TriState.FALSE || QixiaBarrier.blocked(p))return;
        int stage=step(p);
        if(stage<0||stage>3)return;
        var b=e.getPos();
        var hand=e.getItemStack();
        boolean forest=near(b,FOREST);
        if(forest){
            if(!normal(hand))return;
        }else if(stage==0 || !near(b,TOMB) || (!normal(hand)&&!hand.is(QixiaItems.WATER_FIRE.get())))return;
        if(!p.canInteractWithBlock(b,0) || !p.serverLevel().hasChunkAt(b) || p.level().getBlockEntity(b)!=null)return;
        var hit=p.level().clip(new ClipContext(p.getEyePosition(),e.getHitVec().getLocation().add(0,-.04,0),
            ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        if(hit.getType()!=HitResult.Type.BLOCK || !hit.getBlockPos().equals(b) || hit.getDirection()!=Direction.UP)return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.CONSUME);
        if(!sober(p)){warning(p,"酒意未散。持棍潜行静立五秒，待眩晕消退后再试。");return;}
        if(forest){oath(p,hit.getLocation(),stage);return;}
        if(!owned(p,hand) && !(QixiaPlayerData.flag(p,PROXY)&&normal(hand))){
            warning(p,"请持六嫂亲授的水火棍。遗失可回快活林持奔雷棍借力。");return;
        }
        var goal=mark(stage);
        if(Math.abs(goal.getX()-b.getX())>2||Math.abs(goal.getZ()-b.getZ())>2){guide(p,stage);return;}
        open(p,hit.getLocation(),stage);
    }

    private static void guide(ServerPlayer p,int stage){
        var b=mark(stage);
        int x=b.getX(),z=b.getZ();
        double dist=Math.hypot(x+.5-p.getX(),z+.5-p.getZ());
        hint(p,"陵园 "+NAMES[stage]+" §7("+x+", "+z+") §f"+(dist<=3?"潜行右键地面":Math.round(dist)+" 格"));
        if(dist>25 || !p.serverLevel().hasChunkAt(b))return;
        // 从门前台地向上下探测，兼容道路改高、台阶和旧地图。
        for(int k=0;k<=28;k++){
            var at=b.above((k%2==0?1:-1)*((k+1)/2));
            var shape=p.level().getBlockState(at).getCollisionShape(p.level(),at);
            if(shape.isEmpty() || !p.level().getBlockState(at.above()).getCollisionShape(p.level(),at.above()).isEmpty())continue;
            var tip=at.getCenter().add(0,shape.max(Direction.Axis.Y)-.35,0);
            for(int i=0;i<6;i++){
                double a=p.tickCount*.09+i*Math.PI/3;
                spark(p,stage==1?BLUE:stage==2?RED:ParticleTypes.ELECTRIC_SPARK,
                    tip.add(Math.cos(a)*.8,.15,Math.sin(a)*.8),1,.02);
            }
            spark(p,ParticleTypes.END_ROD,tip.add(0,.45,0),3,.1);
            break;
        }
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p) || p.tickCount%10!=0)return;
        int stage=step(p);
        if(stage==0 && p.level().dimension()==QixiaDimension.DIMENSION && p.isAlive() && !p.isSpectator()
            && p.tickCount%60==0 && near(p.blockPosition(),FOREST) && !QixiaBarrier.blocked(p)
            && !QixiaPlayerData.flag(p,"qixia:thunder_hint")){
            QixiaPlayerData.setFlag(p,"qixia:thunder_hint",true);
            message(p,"六嫂守着一根水火棍。带奔雷棍到快活林，保持清醒，潜行右键地面立誓。");
        }
        var s=p.getMainHandItem();
        if(p.level().dimension()!=QixiaDimension.DIMENSION || !p.isAlive() || p.isSpectator() || stage<0 || stage>3
            || (!normal(s) && !(stage>0&&owned(p,s)))){rests.remove(p);return;}
        boolean forest=near(p.blockPosition(),FOREST);
        if((forest||stage>0&&near(p.blockPosition(),TOMB)) && !QixiaBarrier.blocked(p) && p.isShiftKeyDown()
            && !p.isPassenger() && p.hurtTime==0 && p.onGround() && QixiaWines.drunk(p)>0){
            int drinks=QixiaWines.drunk(p);
            var old=rests.get(p);
            if(old==null || old.count()!=drinks || old.at().distanceToSqr(p.position())>.16 || old.time()>p.tickCount){
                old=new Rest(p.position(),p.tickCount,drinks);
                rests.put(p,old);
            }
            int elapsed=p.tickCount-old.time();
            if(elapsed>=100){
                p.getPersistentData().putInt("qixia:drunk",0);
                rests.remove(p);
                warning(p,"酒意散尽，潜行右键地面继续。");
                p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.7f,1.3f);
            }else{
                spark(p,ParticleTypes.CLOUD,p.position().add(0,.3,0),3,.32);
                hint(p,"静息醒酒 · "+(100-elapsed+19)/20+" 秒");
            }
            return;
        }
        rests.remove(p);
        if(notices.getOrDefault(p,0)>p.tickCount)return;
        if(stage==0 && forest && p.tickCount%80==0)hint(p,"主手持奔雷棍，潜行右键地面立誓。");
        else if(stage>0 && (owned(p,s)||QixiaPlayerData.flag(p,PROXY)))guide(p,stage);
    }
}
