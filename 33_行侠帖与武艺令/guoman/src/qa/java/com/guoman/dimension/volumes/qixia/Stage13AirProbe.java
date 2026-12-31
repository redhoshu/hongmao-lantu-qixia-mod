package com.guoman.dimension.volumes.qixia;

import com.guoman.dimension.volumes.qixia.combat.*;
import com.guoman.dimension.volumes.qixia.npc.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import java.util.LinkedHashMap;
import static com.guoman.dimension.volumes.qixia.Stage03ServerProbe.verify;

/** Detached actors on a temporary platform. Use LivingEntity.travel, not a mocked trajectory. */
public final class Stage13AirProbe {
    private static Mob fighter(ServerLevel l,String id,double x,int y){
        var m=Stage08Probe.mob(l,id);
        m.moveTo(x,y,8.5,0,0);
        m.setNoGravity(false);
        m.setOnGround(true);
        m.tickCount=100;
        QixiaNpcLoadout.ensure(m);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(380);
        m.setHealth(350);
        QixiaNpcCultivation.setQi(m,30);
        return m;
    }
    public static void run(ServerLevel l){
        l.getChunk(0,0);
        int y=l.getMaxBuildHeight()-32;
        var before=new LinkedHashMap<BlockPos,BlockState>();
        var a=fighter(l,"hero_hongmao",6.5,y);
        var b=fighter(l,"lou_luo",10.5,y);
        try{
            for(int x=5;x<=11;x++)for(int z=6;z<=10;z++){
                var pos=new BlockPos(x,y-1,z);
                before.put(pos,l.getBlockState(pos));
                l.setBlock(pos,Blocks.STONE.defaultBlockState(),2);
            }
            a.setTarget(b);
            verify(!AirDuel.launch(a,b),"air13-mutual-only");
            b.setTarget(a);
            QixiaNpcCultivation.setQi(b,1);
            verify(!AirDuel.launch(a,b) && QixiaNpcCultivation.qi(a)==30,"air13-both-pay-or-neither");
            QixiaNpcCultivation.setQi(b,30);
            var roof=new BlockPos(6,y+3,8);
            before.put(roof,l.getBlockState(roof));
            l.setBlock(roof,Blocks.STONE.defaultBlockState(),2);
            verify(!AirDuel.launch(a,b) && QixiaNpcCultivation.qi(b)==30,"air13-low-roof");
            l.setBlock(roof,before.get(roof),2);
            a.tickCount+=14;b.tickCount+=14;
            verify(AirDuel.launch(a,b) && AirDuel.active(a) && AirDuel.active(b) &&
                    QixiaNpcCultivation.qi(a)==21 && QixiaNpcCultivation.qi(b)==21,"air13-double-launch");
            double apex=y,side=0;
            int held=0;
            for(int i=1;i<=23;i++){
                a.tickCount++;b.tickCount++;
                a.travel(Vec3.ZERO);b.travel(Vec3.ZERO);
                AirDuel.tick(a,l);AirDuel.tick(b,l);
                if(AirDuel.active(a) && AirDuel.active(b)){
                    held++;
                    QixiaNpcFlight.tick(a,l,null);
                    QixiaNpcArts.tick(a,l);
                    if(QixiaNpcArts.preparing(a) || a.isNoGravity() || b.isNoGravity())
                        throw new AssertionError("air13-overlap");
                }
                apex=Math.max(apex,Math.min(a.getY(),b.getY()));
                side=Math.max(side,Math.abs(a.getZ()-b.getZ()));
            }
            verify(held>=12 && apex>y+2 && side>.7 && a.getX()>b.getX(),"air13-cross-and-clear");
            verify(a.swinging && b.swinging && (a.getHealth()<350 || b.getHealth()<350),"air13-swing-and-contact");
            verify(a.onGround() && b.onGround() && !a.isNoGravity() && !b.isNoGravity()
                    && !AirDuel.active(a) && !AirDuel.active(b) && !AirDuel.launch(a,b),"air13-gravity-and-recovery");
        }finally{
            a.discard();b.discard();
            before.forEach((pos,state)->l.setBlock(pos,state,2));
        }
    }
}
