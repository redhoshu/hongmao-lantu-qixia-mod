package com.guoman.dimension.volumes.qixia.chord;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.npc.QixiaRescue;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.*;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.item.Item;
import java.util.EnumSet;
import static com.guoman.dimension.volumes.qixia.chord.Chord.*;

/** A sword seat belongs to one player, never to a sword type. Gravity is leased until touchdown. */
final class SwordSeat {
    private static final String RETURN="guoman:chord_return";
    final ServerPlayer player;
    final QixiaIdentity sword;
    final Item item;
    final int slot, previousHit;
    Vec3 start,landing;
    int breaking=-1;

    SwordSeat(ServerPlayer p) {
        player=p; sword=QixiaWeaponGrades.swordIdentity(p.getMainHandItem());
        slot=p.getInventory().selected; item=p.getMainHandItem().getItem(); start=p.position();
        previousHit=p.getLastHurtMobTimestamp();
    }
    static boolean ready(ServerPlayer p){
        return p.isAlive() && !p.isRemoved() && !p.isSpectator() && !p.isPassenger() && !p.isSleeping()
            && !p.isFallFlying() && !p.isUsingItem() && p.containerMenu==p.inventoryMenu
            && QixiaWeaponGrades.swordIdentity(p.getMainHandItem())!=null
            && !QixiaRescue.isDown(p) && !QixiaUltimatePerformance.active(p)
            && !QixiaSwordFlight.flying(p) && !QixiaSkillNet.charging(p)
            && !EpicArts.casting(p) && !CombatStroke.winding(p) && !Gathering.bound(p);
    }
    boolean equipped(){
        return player.getInventory().selected==slot && player.getMainHandItem().is(item);
    }
    SwordPackets.Seat state(){
        return new SwordPackets.Seat(player.getId(),sword.ordinal(),start,player.position());
    }
    void launch(){
        var p=player;start=p.position();QixiaArts.cancelPulses(p);p.stopUsingItem();p.stopFallFlying();
        CompoundTag saved=new CompoundTag();
        saved.putBoolean("noGravity",p.isNoGravity());
        saved.putString("level",p.level().dimension().location().toString());
        saved.putDouble("x",start.x);saved.putDouble("y",start.y);saved.putDouble("z",start.z);
        p.getPersistentData().put(RETURN,saved);
        p.setNoGravity(true);
        still(p);
    }
    static void still(ServerPlayer p){
        p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;
    }
    /** Never place feet inside a wall, in lava or beyond the border, including in low caves. */
    private static boolean clear(ServerPlayer p,Vec3 v){
        var world=p.serverLevel();
        var pos=BlockPos.containing(v);
        if(v.y<world.getMinBuildHeight() || v.y+p.getBbHeight()>=world.getMaxBuildHeight()
                || !world.getWorldBorder().isWithinBounds(pos) || !world.hasChunkAt(pos))return false;
        AABB bounds=new AABB(v.x-.31,v.y+.001,v.z-.31,v.x+.31,v.y+1.82,v.z+.31);
        return world.noCollision(p,bounds) && world.getFluidState(pos).isEmpty()
                && world.getFluidState(pos.above()).isEmpty();
    }
    private static Vec3 settle(ServerPlayer p,Vec3 dest,int up,int down){
        ServerLevel level=p.serverLevel();
        for(int dy=up;dy>=-down;dy--){
            BlockPos pos=BlockPos.containing(dest).offset(0,dy,0);
            if(!level.hasChunkAt(pos))continue;
            var floor=level.getBlockState(pos);
            if(!floor.isFaceSturdy(level,pos,net.minecraft.core.Direction.UP) || !floor.getFluidState().isEmpty())continue;
            Vec3 v=new Vec3(dest.x,pos.getY()+1,dest.z);
            if(clear(p,v))return v;
        }
        return null;
    }
    private Vec3 touchdown(Vec3 aim,double angle,int count){
        for(int i=0;i<7;i++){
            Vec3 point=aim.add(radial(angle+((i%2==1)?-.32:.32)*((i+1)/2)).scale(1.65+count*.08+i*.42));
            Vec3 v=settle(player,point,2,6);
            if(v!=null)return v;
        }
        return home(player,start);
    }
    private static Vec3 home(ServerPlayer p,Vec3 start){
        if(clear(p,start))return start;
        for(int i=0;i<9;i++){
            Vec3 v=settle(p,i==0?start:start.add(radial(i*Math.PI/4).scale(1.6)),4,6);
            if(v!=null)return v;
        }
        return start;
    }
    /** Yaw and pitch stay local. Holding a direction cannot steer the server's locked attack. */
    private static void slide(ServerPlayer p,Vec3 v,boolean connected){
        still(p);
        if(p.connection!=null && connected)
            p.connection.teleport(v.x,v.y,v.z,0,0,EnumSet.of(RelativeMovement.Y_ROT,RelativeMovement.X_ROT));
        else p.absMoveTo(v.x,v.y,v.z,p.getYRot(),p.getXRot());
    }
    void move(Vec3 sky,Vec3 aim,int age,int count,int seat,double heading){
        if(age>TOUCH)return;
        var p=player;
        if(p.isPassenger())p.stopRiding();
        p.setNoGravity(true);
        Vec3 v=route(start,sky,aim,age,count,seat,heading).feet();
        if(age>=STRIKE){
            if(landing==null || age==TOUCH)landing=touchdown(aim,angle(STRIKE,count,seat,heading),count);
            v=Chord.landing(v,landing,age);
        }
        still(p);
        if(clear(p,v))slide(p,v,true);
        else if(age==TOUCH)slide(p,home(p,start),true);
    }
    static boolean leased(ServerPlayer p){return p.getPersistentData().contains(RETURN);}
    static void release(ServerPlayer p,boolean rewind,boolean connected){
        if(!leased(p))return;
        var data=p.getPersistentData().getCompound(RETURN);
        p.getPersistentData().remove(RETURN);
        p.setNoGravity(data.getBoolean("noGravity"));
        still(p);
        if(rewind && p.isAlive() && !p.isRemoved() && data.getString("level").equals(p.level().dimension().location().toString())){
            Vec3 start=new Vec3(data.getDouble("x"),data.getDouble("y"),data.getDouble("z"));
            slide(p,home(p,start),connected);
        }
    }
}
