package com.guoman.dimension.volumes.qixia.incite;

import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import com.guoman.dimension.volumes.qixia.QixiaNotice;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import java.util.List;
import java.util.UUID;

/** Two direct picks for a duel, or one pick plus a point on the ground for a group. */
public final class QixiaInciteStaffItem extends Item {
    private static final String TAG_TARGET="incite_target";
    private static final String LABEL="guoman:marked_label";
    private static final String UNTIL="guoman:marked_until";
    private static final String OWNER="guoman:marked_owner";
    private static final String DIM="guoman:marked_dim";
    public QixiaInciteStaffItem(Properties properties){super(properties);}
    private static void hint(Player p,String msg){
        p.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD),true);
    }
    private static boolean check(Player p,ItemStack stack){
        if(!p.isCreative()){if(tag(stack).contains(TAG_TARGET))clear(stack);hint(p,"离间令是创造模式调试工具");return false;}
        return !p.getCooldowns().isOnCooldown(stack.getItem());
    }
    private static void clear(ItemStack s){
        CustomData.update(DataComponents.CUSTOM_DATA,s,d->{
            for(String k:new String[]{TAG_TARGET,LABEL,UNTIL,OWNER,DIM,"incite_from","incite_to"})d.remove(k);
        });
    }
    private static CompoundTag tag(ItemStack s){return s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();}
    private static Mob marked(ServerLevel level,Player player,ItemStack stack){
        var t=tag(stack);
        if(!t.contains(TAG_TARGET))return null;
        if(t.hasUUID(TAG_TARGET)&&t.hasUUID(OWNER)&&player.getUUID().equals(t.getUUID(OWNER))
                &&level.getGameTime()<t.getLong(UNTIL)&&level.dimension().location().toString().equals(t.getString(DIM))
                &&level.getEntity(t.getUUID(TAG_TARGET)) instanceof Mob m && QixiaInciteRuntime.eligible(m)
                &&m.distanceToSqr(player)<48*48)return m;
        clear(stack);return null;
    }
    public static void choose(Player player,ItemStack stack,Entity picked){
        if(!(player.level() instanceof ServerLevel w)||!check(player,stack))return;
        if(!(picked instanceof Mob m)||m.level()!=w||m.distanceToSqr(player)>25*25||!player.hasLineOfSight(m)){
            hint(player,"请点选视野内的战斗 NPC 或怪物");return;
        }
        if(player.isShiftKeyDown() && player instanceof net.minecraft.server.level.ServerPlayer p){
            com.guoman.dimension.volumes.qixia.npc.QixiaNpcTuner.openPanel(p,m);return;
        }
        if(!QixiaInciteRuntime.eligible(m)){hint(player,"这位无法应战，请换个目标");return;}
        Mob first=marked(w,player,stack);
        if(first==m){clear(stack);hint(player,"已撤令");return;}
        String title=m.getName().getString();
        if(first==null){
            CustomData.update(DataComponents.CUSTOM_DATA,stack,d->{
                d.putUUID(TAG_TARGET,m.getUUID());d.putString(LABEL,title);d.putLong(UNTIL,w.getGameTime()+500);
                d.putUUID(OWNER,player.getUUID());d.putString(DIM,w.dimension().location().toString());
            });
            var mark = m.position().add(0, m.getBbHeight()+.28, 0);
            BladeSignal.shape(w, BladeSignal.HALO, mark, mark, 0xff6f54, .34f, 9, m.getId());
            hint(player,"已点 "+title+"  ·  再点一位交战，点地召集附近战士");return;
        }
        if(first.distanceToSqr(m)>32*32){hint(player,"两人相距超过 32 格，请选近些");return;}
        if(!QixiaInciteRuntime.incite(player,w,m,first,600)||!QixiaInciteRuntime.incite(player,w,first,m,600)){
            QixiaInciteRuntime.release(m);hint(player,"无法交战，请换个人");return;
        }
        finish(player,stack,first.getName().getString()+"  对阵  "+title+"  ·  30 秒");
    }
    private static void finish(Player p,ItemStack s,String message){
        clear(s);p.getCooldowns().addCooldown(s.getItem(),12);hint(p,message);
        p.level().playSound(null,p.blockPosition(),net.minecraft.sounds.SoundEvents.TRIDENT_RETURN,net.minecraft.sounds.SoundSource.PLAYERS,.7f,.75f);
    }
    @Override public boolean onLeftClickEntity(ItemStack stack,Player p,Entity e){
        choose(p,stack,e);return true;
    }
    @Override public InteractionResult interactLivingEntity(ItemStack s,Player p,LivingEntity e,InteractionHand hand){
        choose(p,s,e);return InteractionResult.sidedSuccess(p.level().isClientSide);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand){
        var s=p.getItemInHand(hand);
        if(level instanceof ServerLevel w && check(p,s)){
            var eye=p.getEyePosition();var ray=p.getViewVector(1).scale(24);
            var hit=net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(p,eye,eye.add(ray),
                p.getBoundingBox().expandTowards(ray).inflate(1),e->e instanceof Mob && e.isPickable(),24*24);
            if(hit!=null&&p.hasLineOfSight(hit.getEntity()))choose(p,s,hit.getEntity());
            else {boolean marked=tag(s).contains(TAG_TARGET);clear(s);hint(p,marked?"已撤令":"先对准一位战斗 NPC 右键");}
        }
        return InteractionResultHolder.sidedSuccess(s,level.isClientSide);
    }
    @Override public InteractionResult useOn(UseOnContext context){
        Player p=context.getPlayer();var stack=context.getItemInHand();
        if(p!=null && context.getLevel() instanceof ServerLevel w && check(p,stack)){
            var first=marked(w,p,stack);
            if(first==null||p.isShiftKeyDown()){clear(stack);hint(p,first==null?"先右键一位战斗 NPC，再点地召集附近战士":"已撤令");}
            else{
                int n=QixiaInciteRuntime.inciteAll(p,w,new AABB(context.getClickedPos()).inflate(10,6,10),first,600);
                if(n>0)finish(p,stack,n+" 位围攻 "+first.getName().getString()+"  ·  30 秒");
                else hint(p,"十格内没有可应战者，点名仍保留");
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }
    @Override public void inventoryTick(ItemStack stack,Level level,Entity user,int slot,boolean active){
        if(level instanceof ServerLevel w && user instanceof Player p && tag(stack).contains(TAG_TARGET)){
            if(!p.isCreative())clear(stack);
            else if(user.tickCount%10==0)marked(w,p,stack);
        }
    }
    @Override public boolean isFoil(ItemStack s){return tag(s).contains(TAG_TARGET);}
    @Override public void appendHoverText(ItemStack s,TooltipContext context,List<Component> lines,TooltipFlag f){
        lines.add(Component.literal("创造模式 · NPC 对战调试工具").withStyle(ChatFormatting.LIGHT_PURPLE));
        String name=tag(s).getString(LABEL);
        lines.add(Component.literal(name.isEmpty()?"右键点两位战士，交战 30 秒":"已点 "+name+" · 再点对手").withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal("点名后右键地面，可召集附近战士").withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal("重复点名撤销 · 潜行右键调属性").withStyle(ChatFormatting.GRAY));
    }
}
