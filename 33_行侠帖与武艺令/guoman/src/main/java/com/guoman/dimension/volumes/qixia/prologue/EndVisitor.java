package com.guoman.dimension.volumes.qixia.prologue;

import com.guoman.dimension.framework.registry.GuomanRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** One temporary interaction point. Neither combatant is spawned as a boss during the cutscene. */
public final class EndVisitor extends Entity {
    public static final int DUE=0, FALL=1, WOUNDED=2, EATING=3, SITE=4, FORGING=5, COMPLETE=6;
    public static final int IMPACT=69, LANDED=112, SWALLOW=55, HEALED=185, POLISHED=104;
    // Use every exposure of the existing film including the full aftershock.
    public static final int PLAY=7, GATE=8, GATE_TIME=400, CUT=com.guoman.dimension.volumes.qixia.epic.WhiteTiming.COUNT, PLAY_LIMIT=(CUT*20+29)/30+100;
    public static final int SKY=17;
    public static final net.neoforged.neoforge.registries.DeferredHolder<EntityType<?>, EntityType<EndVisitor>> TYPE =
        GuomanRegistries.ENTITY_TYPES.register("qixia_end_visitor", () ->
            EntityType.Builder.<EndVisitor>of(EndVisitor::new,MobCategory.MISC)
            .sized(1.94f,1.08f).eyeHeight(.58f).noSave().noSummon().fireImmune()
            .clientTrackingRange(10).updateInterval(20)
            .build(ResourceLocation.fromNamespaceAndPath("guoman","qixia_end_visitor").toString()));
    public static void init(){}
    private static final EntityDataAccessor<Optional<UUID>> OWNER=SynchedEntityData.defineId(EndVisitor.class,EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> MODE=SynchedEntityData.defineId(EndVisitor.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> SINCE=SynchedEntityData.defineId(EndVisitor.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> TURN=SynchedEntityData.defineId(EndVisitor.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> GOLDEN=SynchedEntityData.defineId(EndVisitor.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SHOW=SynchedEntityData.defineId(EndVisitor.class,EntityDataSerializers.BOOLEAN);

    public EndVisitor(EntityType<? extends EndVisitor> type,Level level){
        super(type,level);
        noPhysics=true;setNoGravity(true);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        b.define(OWNER,Optional.empty());b.define(MODE,DUE);b.define(SINCE,0L);
        b.define(TURN,0f);b.define(SHOW,false);b.define(GOLDEN,false);
    }
    @Override protected void readAdditionalSaveData(CompoundTag t){}
    @Override protected void addAdditionalSaveData(CompoundTag t){}
    void place(UUID id,float angle,boolean preview){
        entityData.set(OWNER,Optional.of(id));entityData.set(TURN,angle);entityData.set(SHOW,preview);
    }
    void sync(int stage,long start,float angle){
        entityData.set(SINCE,start);entityData.set(TURN,angle);entityData.set(MODE,stage);
    }
    public boolean belongs(Player p){return p!=null&&entityData.get(OWNER).filter(p.getUUID()::equals).isPresent();}
    /** The same ring is rendered in the sky and at the mirror. The latter never changes blocks. */
    public static boolean open(ServerPlayer p,net.minecraft.core.BlockPos base,net.minecraft.core.Direction facing){
        var l=p.serverLevel();
        var at=Vec3.atBottomCenterOf(base);
        if(!l.getEntitiesOfClass(EndVisitor.class,new AABB(base).inflate(2.1,2.5,2.1),e->e.stage()==GATE).isEmpty())return false;
        var v=TYPE.get().create(l);
        if(v==null)return false;
        v.setPos(at);
        float angle=(float)Math.toDegrees(Math.atan2(-facing.getStepX(),-facing.getStepZ()));
        v.place(p.getUUID(),angle,false);
        v.sync(GATE,l.getGameTime(),angle);
        return l.addFreshEntity(v);
    }
    public boolean inside(Vec3 feet,double height,double halfWidth){
        Vec3 d=feet.subtract(position());
        double theta=Math.toRadians(bearing());
        double normal=d.x*Math.sin(theta)+d.z*Math.cos(theta);
        double tangent=d.x*Math.cos(theta)-d.z*Math.sin(theta);
        double up=d.y+Math.min(1.1,height*.54)-1.48;
        double radius=1.49-Math.min(.27,halfWidth*.5);
        return Math.abs(normal)<=halfWidth+.37&&tangent*tangent+up*up<radius*radius;
    }
    @Override public void tick(){
        super.tick();
        if(stage()!=GATE||!(level() instanceof net.minecraft.server.level.ServerLevel l))return;
        long t=l.getGameTime()-start();
        if(t>=GATE_TIME){discard();return;}
        if(t<7||t>GATE_TIME-6)return;
        for(ServerPlayer p:l.getEntitiesOfClass(ServerPlayer.class,getBoundingBox().inflate(2,2.5,2))){
            if(!p.isAlive()||p.isSpectator()||p.isPassenger()||!inside(p.position(),p.getBbHeight(),p.getBbWidth()*.5))continue;
            com.guoman.dimension.volumes.qixia.QixiaBlocks.QixiaPortalBlock.portalCheck(l,p);
        }
    }
    void enchanted(boolean enchanted){entityData.set(GOLDEN,enchanted);}
    public boolean enchanted(){return entityData.get(GOLDEN);}
    public float sceneTime(float partial){
        float t=age(partial);
        // Both variants retain the three bites. An enchanted fruit shortens only the breathing loop.
        return stage()==EATING&&enchanted()&&t>=78 ? t+Math.min(36,t-78):t;
    }
    public boolean preview(){return entityData.get(SHOW);}
    public int stage(){return entityData.get(MODE);}
    public long start(){return entityData.get(SINCE);}
    public float bearing(){return entityData.get(TURN);}
    public float age(float partial){return Math.max(0,level().getGameTime()-start()+partial);}
    public boolean inScene(){return stage()==FALL||stage()==EATING||stage()==FORGING;}
    @Override public boolean isPickable(){return stage()==WOUNDED||stage()==EATING||stage()==SITE||stage()==FORGING;}
    @Override public boolean isAttackable(){return false;}
    @Override public boolean canUsePortal(boolean passengers){return false;}
    @Override public boolean shouldRenderAtSqrDistance(double d){return d<128*128;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(10,28,10);}
    @Override public InteractionResult interact(Player player,InteractionHand hand){
        if(player.isSpectator())return InteractionResult.PASS;
        if(player instanceof ServerPlayer p)EndVow.touch(p,this,hand);
        // Always claim this gesture. An incorrect item must not start a vanilla eat/use action.
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
