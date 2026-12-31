package com.guoman.dimension.volumes.qixia.wuyi;

import com.guoman.dimension.GuomanMod;
import com.guoman.dimension.volumes.qixia.QixiaQi;
import com.guoman.dimension.volumes.qixia.QixiaProficiency;
import com.guoman.dimension.volumes.qixia.QixiaWeaponGrades;
import com.guoman.dimension.volumes.qixia.chord.Gathering;
import com.guoman.dimension.volumes.qixia.combat.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Passive arts execute on the server. No permanent attribute modifiers or synthetic attacks. */
@EventBusSubscriber(modid=GuomanMod.MOD_ID)
public final class Heart {
    private Heart(){}
    private static boolean valid(ServerPlayer p){
        return p.isAlive()&&!p.isSpectator()&&!Gathering.bound(p)&&Manual.worn(p);
    }
    private static boolean trigger(ServerPlayer p,String id){
        if(!Manual.active(p,id))return false;
        Art a=Art.get(id);
        if(a==null||!a.passive()||a.left(p)>0)return false;
        if(a.recovery()>0){
            p.getPersistentData().putLong("qixia:heartcd:"+id,p.level().getGameTime()+a.recovery());
            Letters.changed(p);
        }
        return true;
    }
    public static void issued(ServerPlayer p,String id){
        if(!valid(p))return;
        Letters.changed(p);
        if(!id.startsWith("changhong.")&&!id.startsWith("hongmao_"))return;
        if(trigger(p,"heart.danxin"))QixiaQi.restore(p,4);
        if(trigger(p,"huowu.xinfa"))QixiaProficiency.add(p,QixiaArtGates.TECH_HUOWU,5);
    }
    private static boolean sword(ItemStack i){
        return i.is(ItemTags.SWORDS)||QixiaWeaponGrades.swordIdentity(i)!=null;
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void damage(LivingDamageEvent.Pre e){
        var source=e.getSource();
        var victim=e.getEntity();
        float raw=e.getNewDamage(),v=raw;
        if(raw<=0||source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)||source.is(DamageTypeTags.BYPASSES_EFFECTS))return;
        boolean melee=source.getDirectEntity() instanceof LivingEntity && source.getEntity()==source.getDirectEntity()
                && source.getEntity()!=victim && source.getEntity().distanceToSqr(victim)<=36;
        if(melee&&source.getEntity() instanceof ServerPlayer p&&valid(p)&&!p.isAlliedTo(victim)
                && !EpicArts.casting(p)){
            var main=p.getMainHandItem();
            var off=p.getOffhandItem();
            if(sword(main)){
                if(off.isEmpty()&&trigger(p,"heart.zuoshou"))v*=1.10f;
                if(sword(off)&&trigger(p,"qingguang.shuangshoujian"))v*=1.15f;
            }else if(main.isEmpty()&&trigger(p,"mojiao.heixinshazhang"))v+=2;
            else if(Art.get("mojiao.sanbanfu").move().arms().matches(main)&&trigger(p,"heart.pochen"))v+=3;
            if(trigger(p,"heart.sheqi"))QixiaQi.restore(p,6);
            if(trigger(p,"heart.qinggu"))victim.addEffect(new MobEffectInstance(MobEffects.POISON,60,0),p);
        }
        if(victim instanceof ServerPlayer p&&valid(p)){
            if(source.is(DamageTypeTags.IS_FALL)&&trigger(p,"heart.tanyun"))v=Math.max(0,v-6);
            if(source.getEntity() instanceof LivingEntity foe&&foe!=p){
                float incoming=v;
                if(trigger(p,"heart.hanxin"))v*=.75f;
                if(melee&&trigger(p,"heart.gangjin"))v-=2;
                if(incoming>=5&&v>1&&QixiaQi.has(p,8)&&trigger(p,"heart.xuanming")&&QixiaQi.consume(p,8))v-=3;
                if(melee&&trigger(p,"heart.chan"))foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,40,1),p);
                v=Math.max(incoming*.35f,v);
            }
        }
        if(v!=raw)e.setNewDamage(v);
    }
    @SubscribeEvent public static void sustain(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p)||p.tickCount%5!=0||!valid(p))return;
        if(p.hasEffect(MobEffects.POISON)&&trigger(p,"yuhua.duyao")){
            p.removeEffect(MobEffects.POISON);p.heal(2);
        }
        if(p.getHealth()<p.getMaxHealth()*.4f&&trigger(p,"heart.huichun"))p.heal(4);
    }
}
