package com.guoman.dimension.volumes.qixia.combat;

import com.guoman.dimension.volumes.qixia.*;
import com.guoman.dimension.volumes.qixia.boss.*;
import com.guoman.dimension.volumes.qixia.fx.StrokePayload;
import com.guoman.dimension.volumes.qixia.npc.*;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

/** Isolated server-side action timeline and packet round-trip. No client classes. */
public final class Stroke11Probe {
    private Stroke11Probe(){}
    private static boolean last(LivingEntity actor,String art,int ticks){
        var packet=CombatStroke.latest();
        return packet!=null && packet.caster()==actor.getId() && packet.art().equals(art) && packet.ticks()==ticks;
    }
    private static QixiaFoeEntity foe(ServerLevel l,QixiaFoeVariant type,double z){
        var m=QixiaFoeEntities.type(type).create(l);
        m.moveTo(9.5,l.getMaxBuildHeight()-12,z,180,0);
        m.setTarget(null);
        return m;
    }
    private static QixiaHeroEntity hero(ServerLevel l){
        var h=QixiaHeroEntities.type(QixiaIdentity.HONGMAO).create(l);
        h.moveTo(9.5,l.getMaxBuildHeight()-12,5.5,0,0);
        QixiaNpcLoadout.ensure(h);
        QixiaNpcCultivation.setLevel(h,1);
        QixiaNpcCultivation.setQi(h,30);
        return h;
    }
    public static void run(ServerLevel level){
        long t=level.getGameTime();
        int y=level.getMaxBuildHeight()-12;
        level.getChunk(0,0);
        var p=Stage03ActionProbe.player(level,"Stroke11");
        var q=Stage03ActionProbe.player(level,"Guard11");
        p.setPos(9.5,y,5.5);q.setPos(9.5,y,5.5);
        String ice="bingpo.tiannvsanhua";
        long n=CombatStroke.sent();
        verify(QixiaArtCast.cast(p,ice,1) && last(p,ice,6)
                && !QixiaArtCast.cast(p,ice,1) && CombatStroke.sent()==n+1,"stroke11-admitted-once");
        verify(QixiaArtCast.cast(q,ice,1) && last(q,ice,6),"stroke11-independent-player");
        q.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        QixiaActions.tick(q,t+3);
        verify(last(q,ice,-1) && !CombatStroke.winding(q) && CombatStroke.winding(p),"stroke11-swap-interrupt");
        QixiaActions.tick(p,t+6);QixiaActions.tick(p,t+6);
        verify(last(p,ice,0) && CombatStroke.latest().power()<0 && CombatStroke.sent()==n+4,
                "stroke11-miss-release-once");
        var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),level.registryAccess(),
                net.neoforged.neoforge.network.connection.ConnectionType.OTHER);
        try{
            StrokePayload.CODEC.encode(buffer,CombatStroke.latest());
            verify(CombatStroke.latest().equals(StrokePayload.CODEC.decode(buffer)) && !buffer.isReadable(),
                    "stroke11-wire-round-trip");
        }finally{buffer.release();}
        QixiaActions.tick(p,t+14);
        var enemy=EntityType.ZOMBIE.create(level);
        enemy.setPos(9.5,y,7.5);
        enemy.setNoAi(true);
        verify(level.addFreshEntity(enemy),"stroke11-target-live");
        try{
            var legacy=Stage03ActionProbe.player(level,"Legacy11");
            legacy.setPos(9.5,y,5.5);
            int legacyContact=QixiaMotion.ultimate(QixiaIdentity.LANTU.ordinal()).contactTick();
            verify(QixiaArts.cast(legacy,QixiaArts.of(QixiaIdentity.LANTU),1)
                    && last(legacy,"bingpo.lantu_core",legacyContact),"stroke11-legacy-wind");
            QixiaActions.tick(legacy,t+legacyContact);
            verify(last(legacy,"bingpo.lantu_core",0) && CombatStroke.latest().power()>0
                    && CombatStroke.latest().end().distanceToSqr(enemy.getBoundingBox().getCenter())<.01,
                    "stroke11-confirmed-endpoint");
            QixiaActions.cancel(legacy);
        }finally{enemy.discard();}
        var m=hero(level);
        var victim=foe(level,QixiaFoeVariant.LOU_LUO,7);
        m.setTarget(victim);
        QixiaNpcArts.tick(m,level);
        verify(QixiaNpcArts.preparing(m) && last(m,"changhong.yizhaosanshi",14),"stroke11-npc-true-id");
        m.setTarget(null);
        QixiaNpcArts.tick(m,level);
        verify(!QixiaNpcArts.preparing(m) && last(m,"changhong.yizhaosanshi",-1),"stroke11-npc-target-lost");
        m.setTarget(victim);
        m.tickCount+=23;QixiaNpcArts.tick(m,level);
        for (int i=0;i<14;i++){m.tickCount++;QixiaNpcArts.tick(m,level);}
        verify(last(m,"changhong.yizhaosanshi",0) && !CombatStroke.winding(m)
                && QixiaNpcCultivation.qi(m)<30,"stroke11-npc-cast-and-spend");
        var boss=foe(level,QixiaFoeVariant.ZHU_WUJIE,7.5);
        var dance=new BossDance();
        boss.setTarget(m);dance.tick(boss,level);
        String art="mojiao.boss.5.0.mark";
        Vec3 spot=m.position();
        verify(last(boss,art,19) && spot.equals(CombatStroke.latest().end()),"stroke11-boss-mark");
        m.setPos(13.5,y,5.5);
        for(int i=0;i<19;i++){boss.tickCount++;dance.tick(boss,level);}
        verify(last(boss,art,0) && spot.equals(CombatStroke.latest().end())
                && CombatStroke.latest().power()<0,"stroke11-dodge-keeps-spot");
        for(int i=0;i<5;i++){boss.tickCount++;dance.tick(boss,level);}
        QixiaActions.pressure(boss,150);dance.tick(boss,level);
        verify(last(boss,"mojiao.boss.5.1.ring",-1),"stroke11-boss-break");
        var f=foe(level,QixiaFoeVariant.LOU_LUO,7.5);
        verify(level.addFreshEntity(f),"stroke11-finish-target-live");
        try{
            QixiaFoeGrade.setShield(f,0);
            QixiaActions.breakFor(f,30);
            p.setShiftKeyDown(true);
            verify(DuelFlow.begin(p,f,t) && last(p,"bingpo.finish",DuelFlow.CONTACT),"stroke11-finish-wind");
            n=CombatStroke.sent();
            DuelFlow.tick(p,t+DuelFlow.CONTACT);
            DuelFlow.tick(p,t+DuelFlow.CONTACT);
            verify(last(p,"bingpo.finish",0) && CombatStroke.sent()==n+1,"stroke11-finish-once");
        }finally{QixiaActions.cancel(p);f.discard();}
        QixiaArtGates.beginSeal(q,160);
        verify(last(q,QixiaArtGates.ID_SEAL,160),"stroke11-seal-duration");
        QixiaActions.cancel(q);
        verify(last(q,QixiaArtGates.ID_SEAL,-1),"stroke11-seal-cancel");
        q.getPersistentData().remove(QixiaPlayerData.IDENTITY);
        n=CombatStroke.sent();
        verify(!QixiaUltimate.cast(q) && CombatStroke.sent()==n,"stroke11-chorus-identity-gate");
        var chorus=Stage03ActionProbe.player(level,"Chorus11");
        chorus.setPos(9.5,y,5.5);
        QixiaPlayerData.setReputation(chorus,QixiaReputation.MAX);
        for(var id:QixiaIdentity.values())QixiaPlayerData.grantToken(chorus,id.tokenItemId("xinyin"));
        var ally=foe(level,QixiaFoeVariant.ZHENG_PAI_BING,7.5);
        var hostile=EntityType.ZOMBIE.create(level);
        hostile.setPos(9.5,y,8.5);hostile.setNoAi(true);
        var hidden=EntityType.ZOMBIE.create(level);
        hidden.setPos(12.5,y,5.5);hidden.setNoAi(true);
        BlockPos wall=new BlockPos(11,y+1,5);
        var air=level.getBlockState(wall);
        try{
            level.setBlockAndUpdate(wall,Blocks.STONE.defaultBlockState());
            verify(level.addFreshEntity(ally) && level.addFreshEntity(hostile) && level.addFreshEntity(hidden),
                    "stroke11-chorus-targets");
            float health=ally.getHealth();
            n=CombatStroke.sent();
            verify(QixiaUltimate.cast(chorus) && !QixiaUltimate.cast(chorus)
                    && last(chorus,"combo.qijianhebi",123) && CombatStroke.sent()==n+1
                    && ally.getHealth()==health && hostile.isAlive(),"stroke11-chorus-telegraph-and-cooldown");
            for(int i=0;i<170;i++) QixiaUltimate.tickPerformance(chorus);
            verify(ally.getHealth()==health && hostile.isDeadOrDying(),"stroke11-chorus-final-impact");
            verify(hidden.getHealth()==hidden.getMaxHealth() && hidden.getDeltaMovement().horizontalDistanceSqr()<.001,
                    "stroke11-chorus-wall");
        }finally{
            level.setBlockAndUpdate(wall,air);
            hostile.discard();hidden.discard();ally.discard();QixiaActions.cancel(chorus);
        }
        var stepper=hero(level);
        stepper.setTarget(victim);stepper.setOnGround(true);
        BlockPos floor=stepper.blockPosition().below();
        var prior=level.getBlockState(floor);
        try{
            Vec3 before=stepper.position();
            verify(!DuelFootwork.advance(stepper,victim,false) && stepper.position().equals(before),
                    "stroke11-no-ledge");
            level.setBlockAndUpdate(floor,Blocks.STONE.defaultBlockState());
            verify(DuelFootwork.advance(stepper,victim,false) && stepper.getZ()>before.z
                    && stepper.position().distanceTo(before)<=.181,"stroke11-short-step");
            stepper.hurtTime=6;
            verify(!DuelFootwork.advance(stepper,victim,false),"stroke11-preserve-knockback");
        }finally{level.setBlockAndUpdate(floor,prior);}
    }
}
