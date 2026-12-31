package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.bestiary.FieldIndex;
import com.guoman.dimension.volumes.qixia.bestiary.QixiaBestiaryCatalog;
import com.guoman.dimension.volumes.qixia.faction.QixiaFactionRules;
import com.guoman.dimension.volumes.qixia.npc.QixiaHeroEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.List;

/** 据欢欢蓝玉、紫绳与达达的参考图改编。线索只对本人可见，沿用本卷存档和死亡继承规则。 */
@EventBusSubscriber(modid="guoman")
public final class HuanhuanTrail {
    private HuanhuanTrail() {}
    private static final String QUEST="qixia:huanhuan_trail";
    private static final String HOME="qixia:huanhuan_from";
    static final int KNOT=1, JADE=2, RETURN=3, DONE=4;
    static final int REWARD=120;
    static int stage(ServerPlayer p){return p.getPersistentData().getInt(QUEST);}
    static BlockPos mark(int step){
        int x=ShiliGalleryRuntime.X_MIN+(step==KNOT?24:56);
        return new BlockPos(x,ShiliGalleryRuntime.GROUND+1,ShiliGalleryRuntime.Z_BASE+ShiliGalleryRuntime.walkZ(x));
    }
    private static boolean present(ServerPlayer p){
        return p.level().dimension()==QixiaDimension.DIMENSION && p.isAlive() && !p.isSpectator();
    }
    private static void tell(ServerPlayer p,String line){
        p.sendSystemMessage(Component.literal("§b【欢欢的玉佩】 §f"+line));
    }
    private static void tone(ServerPlayer p,float pitch){
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.75f,pitch);
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void talk(PlayerInteractEvent.EntityInteract e){
        if(!(e.getEntity() instanceof ServerPlayer p) || !present(p) || e.getHand()!=InteractionHand.MAIN_HAND
            || !(e.getTarget() instanceof QixiaHeroEntity hero) || hero.identity()!=QixiaIdentity.DADA
            || !hero.isAlive() || hero.level()!=p.level() || !p.canInteractWithEntity(hero,0) || !p.hasLineOfSight(hero)
            || QixiaBarrier.blocked(p) || hero.getTags().contains("guoman_parasol_duel")
            || QixiaFactionRules.hostile(p,hero) || QixiaFactionRules.hostile(hero,p))return;
        int step=stage(p);
        if(!e.getItemStack().is(Items.BAMBOO)){
            if(step==0 && e.getItemStack().isEmpty() && !hero.isDueling() && hero.getTarget()==null
                && !QixiaPlayerData.flag(p,"qixia:huanhuan_hint")){
                tell(p,"达达正在寻找欢欢的玉佩。拿一根竹子右键达达，可以替他探查。");
                QixiaPlayerData.setFlag(p,"qixia:huanhuan_hint",true);
            }
            return;
        }
        if(step==DONE)return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.CONSUME);
        if(hero.getTarget()!=null || hero.isDueling() || hero.isRescuing() || hero.isUsingItem()){
            p.displayClientMessage(Component.literal("待达达收势再来交谈"),true);
            return;
        }
        if(step==0){
            QixiaMeetings.record(p,QixiaIdentity.DADA);
            QixiaBestiaryCatalog.unlock(p,FieldIndex.byType(hero.getType()));
            p.getPersistentData().putLong(HOME,hero.blockPosition().asLong());
            p.getPersistentData().putInt(QUEST,KNOT);
            tell(p,"达达　欢欢的蓝玉用紫绳系着。上回经过十里画廊，我听见石缝里有声轻响……");
            tell(p,"从十里画廊东栈道起点沿路向东。手持竹子循光，潜行右键光点下的白石路面。");
            tone(p,.8f);
            guide(p,KNOT);
        }else if(step==RETURN){
            var pocket=p.getInventory();
            int free=pocket.getFreeSlot();
            if(free<0){
                tell(p,"你替欢欢保管着失玉。请先腾出一格，再同达达交谈。");
                return;
            }
            var keepsake=new ItemStack(QixiaItems.HUANHUAN.get());
            keepsake.set(DataComponents.LORE,new ItemLore(List.of(
                Component.literal("§d紫绳系蓝玉 · 达达回赠的纪念佩"),
                Component.literal("§7完成寻玉后，副手佩戴于七侠次元"),
                Component.literal("§b脱战后每十秒恢复一点气血"))));
            pocket.setItem(free,keepsake);
            pocket.setChanged();
            p.getPersistentData().putInt(QUEST,DONE);
            p.getPersistentData().remove(HOME);
            QixiaReputation.add(p,REWARD,"欢欢的玉佩");
            tell(p,"达达　是欢欢的字迹！我这就把失玉送回去。这枚同心玉佩，留给你作纪念。");
            tell(p,"七侠次元内副手佩戴，脱战后每十秒恢复一点气血。");
            sparkle(p,hero.position().add(0,1.25,0),JADE,14);
            tone(p,1.65f);
        }else guide(p,step);
    }

    // 在路面中心前后三格内允许使用相邻石板，避免单个方块损毁后支线失效。
    private static boolean road(ServerPlayer p,BlockPos b,int step){
        if(Math.abs((long)b.getX()-mark(step).getX())>3 || b.getY()!=ShiliGalleryRuntime.GROUND+1
            || Math.abs((long)b.getZ()-ShiliGalleryRuntime.Z_BASE-ShiliGalleryRuntime.walkZ(b.getX()))>1
            || !p.serverLevel().hasChunkAt(b))return false;
        var state=p.serverLevel().getBlockState(b);
        return state.is(Blocks.SMOOTH_STONE)||state.is(Blocks.POLISHED_DIORITE);
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void examine(PlayerInteractEvent.RightClickBlock e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!present(p)||!p.isShiftKeyDown()
            || e.getHand()!=InteractionHand.MAIN_HAND || !e.getItemStack().is(Items.BAMBOO)
            || QixiaBarrier.blocked(p))return;
        int step=stage(p);
        var b=e.getPos();
        if((step!=KNOT && step!=JADE) || !p.canInteractWithBlock(b,0) || !road(p,b,step))return;
        var hit=p.level().clip(new ClipContext(p.getEyePosition(),b.getCenter(),
            ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        if(hit.getType()!=HitResult.Type.BLOCK || !hit.getBlockPos().equals(b))return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.CONSUME);
        p.getPersistentData().putInt(QUEST,step+1);
        sparkle(p,b.getCenter().add(0,.7,0),step,12);
        tone(p,step==KNOT?1:1.3f);
        if(step==KNOT)tell(p,"一截紫绳挂在石边。再向东走三十二格，循蓝光寻找玉佩。");
        else tell(p,"蓝玉上刻着「欢欢」。失玉已收进任务记录，持竹子右键达达归还。");
        guide(p,step+1);
    }
    private static void sparkle(ServerPlayer p,Vec3 pos,int step,int count){
        p.serverLevel().sendParticles(p,step==KNOT?ParticleTypes.WITCH:ParticleTypes.SOUL_FIRE_FLAME,
            false,pos.x,pos.y,pos.z,count,.16,.11,.16,.014);
    }
    private static void guide(ServerPlayer p,int step){
        if(step!=RETURN && !QixiaBarrier.exempt(p) && !QixiaRingGuide.unlocked(p,3)){
            p.displayClientMessage(Component.literal("§b寻玉 · 先选七侠身份并推进本线至第 2 章，开启十里画廊"),true);
            return;
        }
        var pos=step==RETURN?BlockPos.of(p.getPersistentData().getLong(HOME)):mark(step);
        var at=pos.getCenter().add(0,.7,0);
        double dx=at.x-p.getX(),dz=at.z-p.getZ();
        int distance=(int)Math.round(Math.hypot(dx,dz));
        String direction=(Math.abs(dz)<2?"":dz>0?"南":"北")+(Math.abs(dx)<2?"":dx>0?"东":"西");
        String goal=step==RETURN?"持竹交还达达 · 接取处":step==KNOT?"十里画廊 · 紫绳":"十里画廊 · 蓝玉";
        if(step!=RETURN && distance<30)sparkle(p,at,step,4);
        String hint=step!=RETURN && distance<5?"潜行持竹右键白石路面":direction+" "+distance+" 格";
        p.displayClientMessage(Component.literal("§b"+goal+" §f"+hint+" §7("+pos.getX()+", "+(pos.getY()+1)+", "+pos.getZ()+")"),true);
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p) || p.tickCount%10!=0 || !present(p))return;
        int step=stage(p);
        if(step>=KNOT && step<=RETURN && p.getMainHandItem().is(Items.BAMBOO))guide(p,step);
        if(step==DONE && p.tickCount>0 && p.tickCount%200==0 && p.getOffhandItem().is(QixiaItems.HUANHUAN.get())
            && p.getHealth()<p.getMaxHealth() && p.hurtTime==0 && !QixiaBarrier.blocked(p)
            && p.tickCount-Math.max(p.getLastHurtByMobTimestamp(),p.getLastHurtMobTimestamp())>=100){
            p.heal(1);
            sparkle(p,p.position().add(0,1,0),JADE,3);
        }
    }
}
