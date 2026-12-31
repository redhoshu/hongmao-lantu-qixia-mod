package com.guoman.dimension.volumes.qixia;
import com.guoman.dimension.framework.registry.GuomanRegistries;
import com.guoman.dimension.volumes.qixia.fx.BladeSignal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.registries.DeferredHolder;

/** One network-tracked projectile. No inventory is copied on a parry. */
public final class ParasolFlight extends ThrowableItemProjectile {
    public static final DeferredHolder<EntityType<?>,EntityType<ParasolFlight>> TYPE=
            GuomanRegistries.ENTITY_TYPES.register("qixia_flying_parasol",()->EntityType.Builder.<ParasolFlight>of(
                ParasolFlight::new,MobCategory.MISC).sized(.44f,.44f).clientTrackingRange(10).updateInterval(1)
                .build("guoman:qixia_flying_parasol"));
    public static void init(){}
    private boolean recover,challenge;
    private int age;
    public ParasolFlight(EntityType<? extends ParasolFlight> type,Level level){super(type,level);}
    @Override protected Item getDefaultItem(){return QixiaItems.PARASOL.get();}
    @Override protected double getDefaultGravity(){return .022;}
    public static ParasolFlight launch(LivingEntity from,ItemStack stack,Vec3 start,Vec3 velocity,boolean recover,boolean challenge){
        if(!(from.level() instanceof ServerLevel w)||!stack.is(QixiaItems.PARASOL.get()))return null;
        var q=new ParasolFlight(TYPE.get(),w);
        q.setOwner(from);q.setItem(stack.copyWithCount(1));q.setPos(start);
        q.recover=recover;q.challenge=challenge;
        q.shoot(velocity.x,velocity.y,velocity.z,(float)velocity.length(),0);
        if(!w.addFreshEntity(q))return null;
        SilkParasol.cue(w,start,"hiss",.9f,challenge?.86f:1.2f);
        return q;
    }
    @Override public void addAdditionalSaveData(CompoundTag n){
        super.addAdditionalSaveData(n);n.putBoolean("Recover",recover);n.putBoolean("Duel",challenge);n.putInt("Age",age);
    }
    @Override public void readAdditionalSaveData(CompoundTag n){
        super.readAdditionalSaveData(n);recover=n.getBoolean("Recover");challenge=n.getBoolean("Duel");age=n.getInt("Age");
    }
    @Override protected boolean canHitEntity(Entity e){
        if(e==getOwner() || !super.canHitEntity(e))return false;
        if(challenge)return ParasolCourt.opponent(this,e);
        if(!(getOwner() instanceof ServerPlayer p))return false;
        return ParasolCourt.attackable(p,e)||e instanceof Mob m&&QinItem.enemy(p,m);
    }
    @Override public void tick(){
        super.tick();
        if(isRemoved()||!(level() instanceof ServerLevel w))return;
        if(++age>60||isInWater()||getY()<=w.getMinBuildHeight()+1){settle(position());return;}
        if(age%2==1)BladeSignal.shape(w,BladeSignal.ARC,position().subtract(getDeltaMovement()),position(),
                challenge?0xaf5aff:0xff769e,.64f,6,age);
    }
    @Override protected void onHitEntity(EntityHitResult hit){
        if(!(level() instanceof ServerLevel w)||isRemoved())return;
        var e=hit.getEntity(); var from=getOwner();var at=hit.getLocation();
        if(challenge && ParasolCourt.intercept(this,e,at))return;
        if(e instanceof ServerPlayer p && challenge){
            p.hurt(w.damageSources().thrown(this,from),w.getDifficulty().getId()+2);
        }else if(e instanceof LivingEntity target && from instanceof ServerPlayer p){
            if(ParasolCourt.attackable(p,target))ParasolCourt.strike(p,target,true);
            else if(QinItem.enemy(p,target) && target.hurt(w.damageSources().thrown(this,p),8f))
                target.knockback(.45,-getDeltaMovement().x,-getDeltaMovement().z);
        }
        settle(at);
    }
    @Override protected void onHitBlock(BlockHitResult hit){
        if(level() instanceof ServerLevel)settle(hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(.21)));
    }
    void settle(Vec3 where){
        if(isRemoved()||!(level() instanceof ServerLevel w))return;
        BladeSignal.shape(w,BladeSignal.HIT,where,where.add(0,.42,0),0xff86ba,.93f,10,age);
        SilkParasol.cue(w,where,"snap",.69f,1.13f);
        if(recover){
            var drop=getItem().copyWithCount(1);
            if(!challenge && drop.isDamageableItem()){
                drop.setDamageValue(drop.getDamageValue()+1);
                if(drop.getDamageValue()>=drop.getMaxDamage())drop=ItemStack.EMPTY;
            }
            if(!drop.isEmpty()){
                var item=new ItemEntity(w,where.x,where.y+.06,where.z,drop);
                item.setDeltaMovement(0,.08,0);item.setPickUpDelay(4);w.addFreshEntity(item);
            }
            recover=false;
        }
        discard();
    }
}
